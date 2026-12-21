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
import android.graphics.RectF
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.InvertColors
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.zeroone.hub.R
import org.zeroone.hub.data.LockStudioAiSegmenter

private const val TOOL_SMART = 0
private const val TOOL_KEEP = 1
private const val TOOL_REMOVE = 2
private const val TOOL_TAP_REMOVE = 3

/** Longest side of the mask while editing; saving snaps it to the photo at full size. */
private const val WORK_MAX_SIDE = 1024

private val PANEL_BG = Color(0xFF161B20)
private val WELL = Color(0xFF1F262B)
private val MUTED = Color(0xFFA9B6BC)

/**
 * Refine cutout: fixes the subject the AI found.
 * - Smart edge: brush over an edge and it snaps to the edge in the photo.
 * - Keep / Remove: paint what stays in front of the clock, or goes behind it.
 * - Tap to remove: one tap removes an area of similar colour, such as sky.
 * - Find subject again, invert, undo, and a view without the marks.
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
    val workBitmap = remember(sourceBitmap) {
        val scale = min(1f, WORK_MAX_SIDE.toFloat() / max(sourceBitmap.width, sourceBitmap.height).coerceAtLeast(1))
        val w = (sourceBitmap.width * scale).roundToInt().coerceAtLeast(64)
        val h = (sourceBitmap.height * scale).roundToInt().coerceAtLeast(64)
        if (w == sourceBitmap.width && h == sourceBitmap.height) sourceBitmap else Bitmap.createScaledBitmap(sourceBitmap, w, h, true)
    }
    // Luminance of the photo, the guide for Smart edge.
    val workLuma = remember(workBitmap) {
        val w = workBitmap.width
        val h = workBitmap.height
        val px = IntArray(w * h)
        workBitmap.getPixels(px, 0, w, 0, 0, w, h)
        FloatArray(px.size) {
            val p = px[it]
            (0.299f * ((p ushr 16) and 0xFF) + 0.587f * ((p ushr 8) and 0xFF) + 0.114f * (p and 0xFF)) / 255f
        }
    }

    val maskBitmap = remember(workBitmap, initialMask) {
        if (initialMask != null) {
            extractAlphaMask(initialMask, workBitmap.width, workBitmap.height)
        } else {
            Bitmap.createBitmap(workBitmap.width, workBitmap.height, Bitmap.Config.ARGB_8888).apply {
                eraseColor(if (autoRunAi) AndroidColor.TRANSPARENT else AndroidColor.WHITE)
            }
        }
    }

    val undoStack = remember { mutableStateListOf<Bitmap>() }
    var maskTick by remember { mutableIntStateOf(0) }
    var activeTool by remember { mutableIntStateOf(if (initialMask != null || autoRunAi) TOOL_SMART else TOOL_TAP_REMOVE) }
    var brushRadius by remember { mutableFloatStateOf(34f) }
    var showMarks by remember { mutableStateOf(true) }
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
        if (undoStack.size >= 12) {
            undoStack.removeAt(0).recycle()
        }
        undoStack.add(maskBitmap.copy(Bitmap.Config.ARGB_8888, false))
    }

    fun runAiSegmentation(recordUndo: Boolean) {
        if (busy) return
        if (recordUndo) pushUndo()
        busy = true
        statusText = context.getString(R.string.ls_finding_subject)
        scope.launch {
            val res = withContext(Dispatchers.Default) {
                // The model sees the whole photo; the mask comes back at the editing size.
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
                    statusText = context.getString(R.string.ls_subject_found_in, (res.elapsedMs + 50) / 100 / 10f)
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
        if (autoRunAi) runAiSegmentation(recordUndo = false)
    }

    fun toMask(pos: Offset): Offset {
        val cw = canvasSize.width.coerceAtLeast(1).toFloat()
        val ch = canvasSize.height.coerceAtLeast(1).toFloat()
        return Offset(pos.x / cw * maskBitmap.width, pos.y / ch * maskBitmap.height)
    }

    fun strokeWidthPx(): Float = brushRadius * 2f * (maskBitmap.width / canvasSize.width.coerceAtLeast(1).toFloat())

    // Smart edge: the stroke is drawn into its own layer, then the mask under it is snapped to
    // the photo's edges when the finger lifts.
    var smartStroke by remember { mutableStateOf<Bitmap?>(null) }
    val smartBounds = remember { RectF() }

    fun paintStroke(from: Offset, to: Offset) {
        val a = toMask(from)
        val b = toMask(to)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            strokeWidth = strokeWidthPx()
            color = AndroidColor.WHITE
        }
        when (activeTool) {
            TOOL_SMART -> {
                val layer = smartStroke ?: return
                AndroidCanvas(layer).drawLine(a.x, a.y, b.x, b.y, paint)
                val r = paint.strokeWidth
                smartBounds.union(min(a.x, b.x) - r, min(a.y, b.y) - r, max(a.x, b.x) + r, max(a.y, b.y) + r)
            }
            TOOL_REMOVE -> {
                paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
                AndroidCanvas(maskBitmap).drawLine(a.x, a.y, b.x, b.y, paint)
            }
            else -> AndroidCanvas(maskBitmap).drawLine(a.x, a.y, b.x, b.y, paint)
        }
        maskTick++
    }

    fun finishSmartStroke() {
        val layer = smartStroke ?: return
        smartStroke = null
        val bounds = RectF(smartBounds)
        smartBounds.setEmpty()
        if (bounds.isEmpty) {
            layer.recycle()
            return
        }
        val radius = (strokeWidthPx() / 6f).roundToInt().coerceIn(3, 12)
        busy = true
        scope.launch {
            withContext(Dispatchers.Default) {
                snapToEdges(maskBitmap, layer, workLuma, bounds, radius)
            }
            layer.recycle()
            maskTick++
            busy = false
        }
    }

    val cutoutImg = remember(maskTick, showMarks) {
        if (showMarks) {
            null
        } else {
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
    val smartOverlayImg = remember(maskTick, smartStroke) { smartStroke?.asImageBitmap() }
    val workImg = remember(workBitmap) { workBitmap.asImageBitmap() }

    val scheme = remember(context) { runCatching { dynamicDarkColorScheme(context) }.getOrElse { darkColorScheme() } }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        MaterialTheme(colorScheme = scheme) {
            val accent = MaterialTheme.colorScheme.primary
            Surface(color = Color.Black, contentColor = Color.White, modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                ) {
                    // Cancel · title · Save
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        EditorPill(stringResource(R.string.ls_cancel), enabled = true, onClick = onDismiss)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(stringResource(R.string.ls_refine_cutout), fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Text(
                                statusText ?: stringResource(R.string.ls_cut_at, sourceBitmap.width, sourceBitmap.height),
                                fontSize = 12.sp,
                                color = MUTED,
                                maxLines = 1,
                            )
                        }
                        EditorPill(
                            stringResource(R.string.ls_save),
                            enabled = !busy,
                            background = accent,
                            content = MaterialTheme.colorScheme.onPrimary,
                        ) {
                            onSave(maskBitmap.copy(Bitmap.Config.ARGB_8888, false), applyAsWallpaper)
                        }
                    }

                    // The photo
                    val aspect = workBitmap.width.toFloat() / workBitmap.height.coerceAtLeast(1)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .aspectRatio(aspect)
                                .clip(RoundedCornerShape(24.dp))
                                .background(Color(0xFF1A1D24))
                                .onSizeChanged { canvasSize = it }
                                .pointerInput(activeTool, brushRadius, busy) {
                                    if (activeTool == TOOL_TAP_REMOVE) {
                                        detectTapGestures { pos ->
                                            if (busy) return@detectTapGestures
                                            val m = toMask(pos)
                                            pushUndo()
                                            busy = true
                                            scope.launch {
                                                withContext(Dispatchers.Default) {
                                                    floodFillMask(workBitmap, maskBitmap, m.x.toInt(), m.y.toInt(), 34, keepSubject = false)
                                                }
                                                maskTick++
                                                busy = false
                                            }
                                        }
                                    } else {
                                        var last = Offset.Zero
                                        detectDragGestures(
                                            onDragStart = { start ->
                                                if (busy) return@detectDragGestures
                                                pushUndo()
                                                if (activeTool == TOOL_SMART) {
                                                    smartStroke?.recycle()
                                                    smartBounds.setEmpty()
                                                    smartStroke = Bitmap.createBitmap(maskBitmap.width, maskBitmap.height, Bitmap.Config.ALPHA_8)
                                                }
                                                last = start
                                                paintStroke(start, start)
                                            },
                                            onDrag = { change, _ ->
                                                change.consume()
                                                val cur = change.position
                                                paintStroke(last, cur)
                                                last = cur
                                            },
                                            onDragEnd = { if (activeTool == TOOL_SMART) finishSmartStroke() },
                                            onDragCancel = { if (activeTool == TOOL_SMART) finishSmartStroke() },
                                        )
                                    }
                                },
                        ) {
                            val cut = cutoutImg
                            if (cut != null) {
                                Checkerboard()
                                Image(cut, null, contentScale = ContentScale.FillBounds, modifier = Modifier.fillMaxSize())
                            } else {
                                Image(workImg, null, contentScale = ContentScale.FillBounds, modifier = Modifier.fillMaxSize())
                                // Accent tint: what stays in front of the clock.
                                Image(
                                    maskOverlayImg,
                                    null,
                                    contentScale = ContentScale.FillBounds,
                                    colorFilter = ColorFilter.tint(accent.copy(alpha = 0.42f)),
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            smartOverlayImg?.let {
                                Image(
                                    it,
                                    null,
                                    contentScale = ContentScale.FillBounds,
                                    colorFilter = ColorFilter.tint(Color.White.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            if (busy) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color(0x66000000)),
                                ) {
                                    CircularProgressIndicator(color = Color.White)
                                }
                            }
                        }
                    }

                    // Tools
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                            .background(PANEL_BG)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(WELL)
                                .padding(4.dp),
                        ) {
                            ToolSegment(Icons.Rounded.AutoFixHigh, stringResource(R.string.ls_smart_edge), activeTool == TOOL_SMART, Modifier.weight(1f)) { activeTool = TOOL_SMART }
                            ToolSegment(Icons.Rounded.Brush, stringResource(R.string.ls_keep), activeTool == TOOL_KEEP, Modifier.weight(1f)) { activeTool = TOOL_KEEP }
                            ToolSegment(Icons.Rounded.CleaningServices, stringResource(R.string.ls_remove), activeTool == TOOL_REMOVE, Modifier.weight(1f)) { activeTool = TOOL_REMOVE }
                            ToolSegment(Icons.Rounded.TouchApp, stringResource(R.string.ls_tap_remove), activeTool == TOOL_TAP_REMOVE, Modifier.weight(1f)) { activeTool = TOOL_TAP_REMOVE }
                        }
                        Text(
                            stringResource(
                                when (activeTool) {
                                    TOOL_SMART -> R.string.ls_smart_edge_help
                                    TOOL_KEEP -> R.string.ls_keep_help
                                    TOOL_REMOVE -> R.string.ls_remove_help
                                    else -> R.string.ls_tap_remove_help
                                }
                            ),
                            fontSize = 13.sp,
                            color = MUTED,
                        )
                        if (activeTool != TOOL_TAP_REMOVE) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(stringResource(R.string.ls_brush_size), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Slider(
                                    value = brushRadius,
                                    onValueChange = { brushRadius = it },
                                    valueRange = 8f..80f,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 12.dp),
                                )
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.size(40.dp),
                                ) {
                                    Box(
                                        Modifier
                                            .size((brushRadius / 2f).coerceIn(6f, 40f).dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.85f)),
                                    )
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            PanelButton(
                                icon = if (showMarks) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                label = stringResource(if (showMarks) R.string.ls_hide_marks else R.string.ls_show_marks),
                                enabled = true,
                                modifier = Modifier.weight(1f),
                            ) { showMarks = !showMarks }
                            PanelButton(
                                icon = Icons.Rounded.AutoAwesome,
                                label = stringResource(R.string.ls_find_subject_again),
                                enabled = !busy,
                                modifier = Modifier.weight(1f),
                            ) { runAiSegmentation(recordUndo = true) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            PanelButton(
                                icon = Icons.AutoMirrored.Rounded.Undo,
                                label = stringResource(R.string.ls_undo),
                                enabled = undoStack.isNotEmpty() && !busy,
                                modifier = Modifier.weight(1f),
                            ) {
                                val prev = undoStack.removeAt(undoStack.lastIndex)
                                val c = AndroidCanvas(maskBitmap)
                                c.drawColor(AndroidColor.TRANSPARENT, PorterDuff.Mode.CLEAR)
                                c.drawBitmap(prev, 0f, 0f, null)
                                prev.recycle()
                                maskTick++
                            }
                            PanelButton(
                                icon = Icons.Rounded.InvertColors,
                                label = stringResource(R.string.ls_invert),
                                enabled = !busy,
                                modifier = Modifier.weight(1f),
                            ) {
                                pushUndo()
                                invertAlphaMask(maskBitmap)
                                maskTick++
                            }
                        }
                        if (defaultApplyWallpaper) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(WELL)
                                    .clickable(role = Role.Switch) { applyAsWallpaper = !applyAsWallpaper }
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    stringResource(R.string.ls_set_photo_as_lock_wallpaper),
                                    fontSize = 14.sp,
                                    modifier = Modifier.weight(1f),
                                )
                                Switch(checked = applyAsWallpaper, onCheckedChange = { applyAsWallpaper = it })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorPill(
    text: String,
    enabled: Boolean,
    background: Color = Color(0xFF2A3338),
    content: Color = Color.White,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        color = background,
        contentColor = content,
        shape = CircleShape,
        modifier = Modifier.heightIn(min = 44.dp),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 18.dp, vertical = 11.dp)) {
            Text(text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ToolSegment(icon: ImageVector, label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    val fg = if (selected) MaterialTheme.colorScheme.onPrimary else Color.White
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) accent else Color.Transparent)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 7.dp, horizontal = 2.dp),
    ) {
        Icon(icon, null, tint = fg, modifier = Modifier.size(20.dp))
        Text(label, color = fg, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, textAlign = TextAlign.Center)
    }
}

@Composable
private fun PanelButton(icon: ImageVector, label: String, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        color = Color(0xFF2A3338),
        contentColor = if (enabled) Color.White else MUTED,
        shape = RoundedCornerShape(22.dp),
        modifier = modifier.heightIn(min = 46.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 11.dp),
        ) {
            Icon(icon, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
private fun Checkerboard() {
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
                    size = Size(tile, tile),
                )
                x += tile
                col++
            }
            y += tile
            row++
        }
    }
}

/**
 * Snaps the mask to the photo's edges under [stroke] (an ALPHA_8 layer the size of [mask]):
 * a guided filter of the mask, guided by [luma], blended in by the stroke's coverage.
 */
private fun snapToEdges(mask: Bitmap, stroke: Bitmap, luma: FloatArray, bounds: RectF, radius: Int) {
    val w = mask.width
    val h = mask.height
    val pad = radius * 2 + 2
    val x0 = (bounds.left.toInt() - pad).coerceIn(0, w - 1)
    val y0 = (bounds.top.toInt() - pad).coerceIn(0, h - 1)
    val x1 = (bounds.right.toInt() + pad).coerceIn(x0 + 1, w)
    val y1 = (bounds.bottom.toInt() + pad).coerceIn(y0 + 1, h)
    val bw = x1 - x0
    val bh = y1 - y0
    val maskPx = IntArray(bw * bh)
    mask.getPixels(maskPx, 0, bw, x0, y0, bw, bh)
    val strokePx = IntArray(bw * bh)
    stroke.copy(Bitmap.Config.ARGB_8888, false).let {
        it.getPixels(strokePx, 0, bw, x0, y0, bw, bh)
        it.recycle()
    }
    val guide = FloatArray(bw * bh)
    val src = FloatArray(bw * bh)
    for (y in 0 until bh) {
        for (x in 0 until bw) {
            val i = y * bw + x
            guide[i] = luma[(y + y0) * w + x + x0]
            src[i] = (maskPx[i] ushr 24) / 255f
        }
    }
    val snapped = LockStudioAiSegmenter.guidedFilter(guide, src, bw, bh, radius, 4e-4f)
    for (i in maskPx.indices) {
        val k = (strokePx[i] ushr 24) / 255f
        if (k <= 0f) continue
        val t = ((snapped[i] - 0.3f) / 0.4f).coerceIn(0f, 1f)
        val edge = t * t * (3f - 2f * t)
        val a = (src[i] * (1f - k) + edge * k).coerceIn(0f, 1f)
        maskPx[i] = ((a * 255f + 0.5f).toInt() shl 24) or 0x00FFFFFF
    }
    mask.setPixels(maskPx, 0, bw, x0, y0, bw, bh)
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
        pixels[i] = ((255 - a) shl 24) or 0x00FFFFFF
    }
    mask.setPixels(pixels, 0, w, 0, 0, w, h)
}

/** 4-neighbour flood fill of similar colour from a tap. */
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
    fun tryAdd(n: Int) {
        if (visited[n]) return
        val c = srcPx[n]
        if (abs(AndroidColor.red(c) - sr) <= tol && abs(AndroidColor.green(c) - sg) <= tol && abs(AndroidColor.blue(c) - sb) <= tol) {
            visited[n] = true
            queue[tail++] = n
        }
    }
    while (head < tail) {
        val idx = queue[head++]
        maskPx[idx] = targetMaskColor
        val x = idx % w
        if (x > 0) tryAdd(idx - 1)
        if (x + 1 < w) tryAdd(idx + 1)
        if (idx >= w) tryAdd(idx - w)
        if (idx + w < w * h) tryAdd(idx + w)
    }
    mask.setPixels(maskPx, 0, w, 0, 0, w, h)
}
