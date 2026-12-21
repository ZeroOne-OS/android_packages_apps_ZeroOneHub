/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.InvertColors
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.zeroone.hub.R
import org.zeroone.hub.data.LockStudioAiSegmenter

private const val TOOL_BRUSH_KEEP = 0
private const val TOOL_BRUSH_ERASE = 1
private const val TOOL_WAND_ERASE = 2
private const val TOOL_WAND_KEEP = 3

/**
 * Full-screen interactive Depth Mask Studio:
 * - On-device Auto AI Subject Cutout (U2-Net-P TFLite, offline, works on any subject)
 * - Brush Keep / Brush Erase with adjustable size for fine edge refinement
 * - Smart Color Magic Wand (1-tap BFS flood-fill to erase sky/background or select subject)
 * - Invert Mask, Undo stack, Live Checkerboard Cutout Preview
 */
@Composable
fun DepthMaskEditorDialog(
    sourceBitmap: Bitmap,
    initialMask: Bitmap?,
    autoRunAi: Boolean = false,
    defaultApplyWallpaper: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (maskBitmap: Bitmap, applyToLockWallpaper: Boolean) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Work on a responsive <=720px mask grid for instant 120fps brush + magic-wand flood fill
    val workBitmap = remember(sourceBitmap) {
        val maxSide = 720
        val scale = minOf(1f, maxSide.toFloat() / maxOf(sourceBitmap.width, sourceBitmap.height).coerceAtLeast(1))
        val w = (sourceBitmap.width * scale).toInt().coerceAtLeast(64)
        val h = (sourceBitmap.height * scale).toInt().coerceAtLeast(64)
        Bitmap.createScaledBitmap(sourceBitmap, w, h, true)
    }

    val maskBitmap = remember(workBitmap, initialMask) {
        if (initialMask != null) {
            extractAlphaMask(initialMask, workBitmap.width, workBitmap.height)
        } else {
            // Start with fully opaque mask so 1-tap Magic Wand Erase or AI Auto immediately isolates subject
            Bitmap.createBitmap(workBitmap.width, workBitmap.height, Bitmap.Config.ARGB_8888).apply {
                eraseColor(AndroidColor.WHITE)
            }
        }
    }

    val undoStack = remember { mutableStateListOf<Bitmap>() }
    var maskTick by remember { mutableIntStateOf(0) }
    var activeTool by remember { mutableIntStateOf(if (initialMask != null || autoRunAi) TOOL_BRUSH_KEEP else TOOL_WAND_ERASE) }
    var brushRadiusPx by remember { mutableFloatStateOf(36f) }
    var wandTolerance by remember { mutableFloatStateOf(38f) }
    var previewCutoutOnly by remember { mutableStateOf(false) }
    var applyAsWallpaper by remember { mutableStateOf(defaultApplyWallpaper) }
    var busy by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }

    DisposableEffect(Unit) {
        onDispose {
            undoStack.forEach { runCatching { it.recycle() } }
            undoStack.clear()
        }
    }

    fun pushUndo() {
        if (undoStack.size >= 10) {
            undoStack.removeAt(0).recycle()
        }
        undoStack.add(maskBitmap.copy(Bitmap.Config.ARGB_8888, false))
    }

    fun runAiSegmentation(recordUndo: Boolean) {
        if (busy) return
        if (recordUndo) pushUndo()
        busy = true
        statusText = context.getString(R.string.ls_running_on_device_ai_cutout)
        scope.launch {
            val res = withContext(Dispatchers.Default) {
                LockStudioAiSegmenter.segmentSubject(
                    context = context,
                    source = workBitmap,
                    outWidth = maskBitmap.width,
                    outHeight = maskBitmap.height,
                )
            }
            when (res) {
                is LockStudioAiSegmenter.Result.Success -> {
                    val c = AndroidCanvas(maskBitmap)
                    c.drawColor(AndroidColor.TRANSPARENT, PorterDuff.Mode.CLEAR)
                    c.drawBitmap(res.maskBitmap, 0f, 0f, null)
                    res.maskBitmap.recycle()
                    maskTick++
                    statusText = context.getString(R.string.ls_ai_cutout_ready_ms_refine, res.elapsedMs)
                }
                is LockStudioAiSegmenter.Result.Failure -> {
                    statusText = null
                    Toast.makeText(context, res.message, Toast.LENGTH_LONG).show()
                }
            }
            busy = false
        }
    }

    LaunchedEffect(autoRunAi) {
        if (autoRunAi) {
            runAiSegmentation(recordUndo = false)
        }
    }

    fun mapOffsetToMask(pos: Offset): Pair<Float, Float> {
        val cw = canvasSize.width.coerceAtLeast(1).toFloat()
        val ch = canvasSize.height.coerceAtLeast(1).toFloat()
        return (pos.x / cw * maskBitmap.width) to (pos.y / ch * maskBitmap.height)
    }

    fun paintStroke(from: Offset, to: Offset, keep: Boolean) {
        val (x0, y0) = mapOffsetToMask(from)
        val (x1, y1) = mapOffsetToMask(to)
        val canvas = AndroidCanvas(maskBitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            strokeWidth = brushRadiusPx * (maskBitmap.width / 540f).coerceAtLeast(0.6f)
            if (keep) {
                color = AndroidColor.WHITE
            } else {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
            }
        }
        canvas.drawLine(x0, y0, x1, y1, paint)
        maskTick++
    }

    val previewComposite = remember(maskTick, previewCutoutOnly) {
        if (!previewCutoutOnly) null else {
            val out = Bitmap.createBitmap(workBitmap.width, workBitmap.height, Bitmap.Config.ARGB_8888)
            val c = AndroidCanvas(out)
            val p = Paint(Paint.ANTI_ALIAS_FLAG)
            c.drawBitmap(workBitmap, 0f, 0f, p)
            p.xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
            c.drawBitmap(maskBitmap, 0f, 0f, p)
            out.asImageBitmap()
        }
    }
    val maskOverlayImg = remember(maskTick) { maskBitmap.asImageBitmap() }
    val workImg = remember(workBitmap) { workBitmap.asImageBitmap() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxSize(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                // Top bar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.ls_close))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.ls_depth_mask_studio), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            statusText ?: if (activeTool == TOOL_WAND_ERASE || activeTool == TOOL_WAND_KEEP) {
                                stringResource(R.string.ls_tap_background_or_subject_to)
                            } else {
                                stringResource(R.string.ls_paint_green_keep_in_front)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    FilledTonalButton(
                        enabled = !busy,
                        onClick = { runAiSegmentation(recordUndo = true) },
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.ls_ai_cut), fontSize = 12.sp)
                    }
                    IconButton(
                        enabled = undoStack.isNotEmpty() && !busy,
                        onClick = {
                            val prev = undoStack.removeAt(undoStack.lastIndex)
                            val c = AndroidCanvas(maskBitmap)
                            c.drawColor(AndroidColor.TRANSPARENT, PorterDuff.Mode.CLEAR)
                            c.drawBitmap(prev, 0f, 0f, null)
                            prev.recycle()
                            maskTick++
                        },
                    ) {
                        Icon(Icons.Rounded.Undo, contentDescription = stringResource(R.string.ls_undo))
                    }
                    IconButton(
                        enabled = !busy,
                        onClick = {
                            pushUndo()
                            invertAlphaMask(maskBitmap)
                            maskTick++
                        },
                    ) {
                        Icon(Icons.Rounded.InvertColors, contentDescription = stringResource(R.string.ls_invert))
                    }
                    IconButton(onClick = { previewCutoutOnly = !previewCutoutOnly }) {
                        Icon(
                            Icons.Rounded.Visibility,
                            contentDescription = stringResource(R.string.ls_preview),
                            tint = if (previewCutoutOnly) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Interactive Canvas
                val aspect = (workBitmap.width.toFloat() / workBitmap.height.coerceAtLeast(1).toFloat()).coerceIn(0.42f, 0.85f)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .aspectRatio(aspect)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0xFF1A1D24))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
                            .onSizeChanged { canvasSize = it }
                            .pointerInput(activeTool, brushRadiusPx, wandTolerance, busy) {
                                if (activeTool == TOOL_WAND_ERASE || activeTool == TOOL_WAND_KEEP) {
                                    detectTapGestures { pos ->
                                        if (busy) return@detectTapGestures
                                        val (mx, my) = mapOffsetToMask(pos)
                                        val keep = activeTool == TOOL_WAND_KEEP
                                        pushUndo()
                                        busy = true
                                        scope.launch {
                                            withContext(Dispatchers.Default) {
                                                floodFillMask(
                                                    source = workBitmap,
                                                    mask = maskBitmap,
                                                    startX = mx.toInt(),
                                                    startY = my.toInt(),
                                                    tolerance = wandTolerance.toInt(),
                                                    keepSubject = keep,
                                                )
                                            }
                                            maskTick++
                                            busy = false
                                        }
                                    }
                                } else {
                                    var last = Offset.Zero
                                    detectDragGestures(
                                        onDragStart = { start ->
                                            pushUndo()
                                            last = start
                                            paintStroke(start, start, activeTool == TOOL_BRUSH_KEEP)
                                        },
                                        onDrag = { change, _ ->
                                            change.consume()
                                            val cur = change.position
                                            paintStroke(last, cur, activeTool == TOOL_BRUSH_KEEP)
                                            last = cur
                                        },
                                    )
                                }
                            },
                    ) {
                        if (previewCutoutOnly && previewComposite != null) {
                            // Checkerboard behind cutout
                            Canvas(Modifier.fillMaxSize()) {
                                val tile = 16.dp.toPx()
                                var y = 0f
                                var row = 0
                                while (y < size.height) {
                                    var x = 0f
                                    var col = row % 2
                                    while (x < size.width) {
                                        drawRect(
                                            if (col % 2 == 0) Color(0xFF282C34) else Color(0xFF1D2026),
                                            topLeft = Offset(x, y),
                                            size = androidx.compose.ui.geometry.Size(tile, tile),
                                        )
                                        x += tile
                                        col++
                                    }
                                    y += tile
                                    row++
                                }
                            }
                            Image(
                                bitmap = previewComposite,
                                contentDescription = null,
                                contentScale = ContentScale.FillBounds,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Image(
                                bitmap = workImg,
                                contentDescription = null,
                                contentScale = ContentScale.FillBounds,
                                modifier = Modifier.fillMaxSize(),
                            )
                            // Green translucent mask tint shows which area stays in FRONT of the clock
                            Image(
                                bitmap = maskOverlayImg,
                                contentDescription = null,
                                contentScale = ContentScale.FillBounds,
                                colorFilter = ColorFilter.tint(Color(0x6622C55E)),
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        if (busy) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color(0x88000000)),
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator(color = Color.White)
                                    Spacer(Modifier.height(10.dp))
                                    Text(stringResource(R.string.ls_segmenting_subject), color = Color.White, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Tool row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    FilterChip(
                        selected = activeTool == TOOL_WAND_ERASE,
                        onClick = { activeTool = TOOL_WAND_ERASE },
                        label = { Text(stringResource(R.string.ls_wand_bg), fontSize = 11.sp) },
                        leadingIcon = { Icon(Icons.Rounded.AutoFixHigh, null, Modifier.size(16.dp)) },
                        modifier = Modifier.weight(1f),
                    )
                    FilterChip(
                        selected = activeTool == TOOL_WAND_KEEP,
                        onClick = { activeTool = TOOL_WAND_KEEP },
                        label = { Text(stringResource(R.string.ls_wand_sub), fontSize = 11.sp) },
                        leadingIcon = { Icon(Icons.Rounded.AutoFixHigh, null, Modifier.size(16.dp)) },
                        modifier = Modifier.weight(1f),
                    )
                    FilterChip(
                        selected = activeTool == TOOL_BRUSH_KEEP,
                        onClick = { activeTool = TOOL_BRUSH_KEEP },
                        label = { Text(stringResource(R.string.ls_keep), fontSize = 11.sp) },
                        leadingIcon = { Icon(Icons.Rounded.Brush, null, Modifier.size(16.dp)) },
                        modifier = Modifier.weight(1f),
                    )
                    FilterChip(
                        selected = activeTool == TOOL_BRUSH_ERASE,
                        onClick = { activeTool = TOOL_BRUSH_ERASE },
                        label = { Text(stringResource(R.string.ls_erase), fontSize = 11.sp) },
                        leadingIcon = { Icon(Icons.Rounded.CleaningServices, null, Modifier.size(16.dp)) },
                        modifier = Modifier.weight(1f),
                    )
                }

                // Slider for Brush Size or Wand Tolerance
                val isWand = activeTool == TOOL_WAND_ERASE || activeTool == TOOL_WAND_KEEP
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        if (isWand) stringResource(R.string.ls_tolerance, wandTolerance.toInt()) else stringResource(R.string.ls_brush, brushRadiusPx.toInt()),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.width(86.dp),
                    )
                    Slider(
                        value = if (isWand) wandTolerance else brushRadiusPx,
                        onValueChange = { if (isWand) wandTolerance = it else brushRadiusPx = it },
                        valueRange = if (isWand) 8f..110f else 10f..96f,
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(checked = applyAsWallpaper, onCheckedChange = { applyAsWallpaper = it })
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.ls_set_photo_as_lock_wallpaper), style = MaterialTheme.typography.bodySmall)
                    }
                    Button(
                        enabled = !busy,
                        onClick = {
                            val result = maskBitmap.copy(Bitmap.Config.ARGB_8888, false)
                            onSave(result, applyAsWallpaper)
                        },
                    ) {
                        Icon(Icons.Rounded.Check, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.ls_save_mask))
                    }
                }
            }
        }
    }
}

private fun extractAlphaMask(input: Bitmap, targetW: Int, targetH: Int): Bitmap {
    val scaled = if (input.width == targetW && input.height == targetH) {
        input
    } else {
        Bitmap.createScaledBitmap(input, targetW, targetH, true)
    }
    val pixels = IntArray(targetW * targetH)
    scaled.getPixels(pixels, 0, targetW, 0, 0, targetW, targetH)
    if (scaled !== input) scaled.recycle()
    for (i in pixels.indices) {
        val a = pixels[i] ushr 24
        pixels[i] = AndroidColor.argb(a, 255, 255, 255)
    }
    return Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888).apply {
        setPixels(pixels, 0, targetW, 0, 0, targetW, targetH)
    }
}

private fun invertAlphaMask(mask: Bitmap) {
    val w = mask.width
    val h = mask.height
    val pixels = IntArray(w * h)
    mask.getPixels(pixels, 0, w, 0, 0, w, h)
    for (i in pixels.indices) {
        val a = pixels[i] ushr 24
        pixels[i] = if (a > 127) AndroidColor.TRANSPARENT else AndroidColor.WHITE
    }
    mask.setPixels(pixels, 0, w, 0, 0, w, h)
}

/** Fast 4-neighbor BFS color-tolerance flood fill for 1-tap background/subject selection. */
private fun floodFillMask(
    source: Bitmap,
    mask: Bitmap,
    startX: Int,
    startY: Int,
    tolerance: Int,
    keepSubject: Boolean,
) {
    val w = source.width
    val h = source.height
    if (startX !in 0 until w || startY !in 0 until h) return

    val srcPx = IntArray(w * h)
    val maskPx = IntArray(w * h)
    source.getPixels(srcPx, 0, w, 0, 0, w, h)
    mask.getPixels(maskPx, 0, w, 0, 0, w, h)

    val seed = srcPx[startY * w + startX]
    val sr = AndroidColor.red(seed)
    val sg = AndroidColor.green(seed)
    val sb = AndroidColor.blue(seed)
    val targetMaskColor = if (keepSubject) AndroidColor.WHITE else AndroidColor.TRANSPARENT

    val visited = BooleanArray(w * h)
    val queue = IntArray(w * h)
    var head = 0
    var tail = 0
    val startIdx = startY * w + startX
    visited[startIdx] = true
    queue[tail++] = startIdx

    val tol = tolerance.coerceIn(5, 140)
    while (head < tail) {
        val idx = queue[head++]
        maskPx[idx] = targetMaskColor
        val x = idx % w
        val y = idx / w
        val neighbors = intArrayOf(
            if (x > 0) idx - 1 else -1,
            if (x + 1 < w) idx + 1 else -1,
            if (y > 0) idx - w else -1,
            if (y + 1 < h) idx + w else -1,
        )
        for (n in neighbors) {
            if (n < 0 || visited[n]) continue
            val c = srcPx[n]
            val dr = abs(AndroidColor.red(c) - sr)
            val dg = abs(AndroidColor.green(c) - sg)
            val db = abs(AndroidColor.blue(c) - sb)
            if (dr <= tol && dg <= tol && db <= tol) {
                visited[n] = true
                queue[tail++] = n
            }
        }
    }
    mask.setPixels(maskPx, 0, w, 0, 0, w, h)
}
