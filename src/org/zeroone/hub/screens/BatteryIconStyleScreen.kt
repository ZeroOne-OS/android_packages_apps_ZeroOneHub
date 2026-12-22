/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import lineageos.providers.LineageSettings
import org.zeroone.hub.R
import org.zeroone.hub.ui.Haptic
import org.zeroone.hub.ui.HubChoiceRow
import org.zeroone.hub.ui.HubGroup
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.rememberHaptic
import org.zeroone.hub.ui.rememberHubSerenePalette

/** The values of STATUS_BAR_BATTERY_STYLE, best first. */
private val BATTERY_STYLES = listOf(
    0 to R.string.bat_style_default,
    6 to R.string.bat_style_ios,
    7 to R.string.bat_style_hyperos,
    8 to R.string.bat_style_oneui,
    12 to R.string.bat_style_prism,
    10 to R.string.bat_style_segments,
    11 to R.string.bat_style_gauge,
    13 to R.string.bat_style_squircle,
    9 to R.string.bat_style_portrait,
    1 to R.string.bat_style_circle,
    3 to R.string.bat_style_dotted,
    5 to R.string.bat_style_full_circle,
    STYLE_TEXT to R.string.bat_style_text,
)
private const val STYLE_TEXT = 2

private const val PERCENT_INSIDE = 1
private const val PERCENT_BESIDE = 2

/** Digits are round at the corners, so their box may stick out of the circle a little. */
private const val ROUND_FIT = 1.04f

private enum class PreviewState(val title: Int) {
    NORMAL(R.string.bat2_normal),
    CHARGING(R.string.bat_sim_charging),
    SAVER(R.string.bat2_saver),
}

/** The battery icon of the status bar: a large copy on top, every style below at the same level. */
@Composable
fun BatteryIconStyleScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val haptic = rememberHaptic()
    val serene = rememberHubSerenePalette()
    val colors = MaterialTheme.colorScheme
    fun read(key: String) = runCatching { LineageSettings.System.getInt(cr, key, 0) }.getOrDefault(0)
    fun save(key: String, value: Int) {
        runCatching { LineageSettings.System.putInt(cr, key, value) }
    }
    var style by remember { mutableIntStateOf(read(LineageSettings.System.STATUS_BAR_BATTERY_STYLE)) }
    var percent by remember {
        mutableIntStateOf(read(LineageSettings.System.STATUS_BAR_SHOW_BATTERY_PERCENT).coerceIn(0, 2))
    }
    var level by remember { mutableIntStateOf(72) }
    var state by remember { mutableStateOf(PreviewState.NORMAL) }

    HubPage(title = stringResource(R.string.bat2_title), onBack = onBack) {
        item(key = "bat_preview") {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = Color(0xFF1C2A31),
                contentColor = Color.White,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(64.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("9:41", fontSize = 26.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Icon(Icons.Rounded.SignalCellularAlt, null, modifier = Modifier.size(28.dp))
                        Icon(Icons.Rounded.Wifi, null, modifier = Modifier.size(28.dp))
                        if (percent == PERCENT_BESIDE && style != STYLE_TEXT) {
                            Text("$level%", fontSize = 21.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Box(Modifier.scaled(2.2f)) {
                            BatteryPreviewIcon(
                                styleId = style,
                                level = level,
                                showInside = percent == PERCENT_INSIDE,
                                charging = state == PreviewState.CHARGING,
                                powerSave = state == PreviewState.SAVER,
                                ink = Color.White,
                                heightDp = 17f,
                            )
                        }
                    }
                    val levelName = stringResource(R.string.bat2_level)
                    Slider(
                        value = level.toFloat(),
                        onValueChange = { level = it.roundToInt() },
                        valueRange = 1f..100f,
                        modifier = Modifier.semantics { contentDescription = levelName },
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(styleTitle(style)),
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.weight(1f),
                        )
                        Text("$level%", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
        item(key = "bat_gallery") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BATTERY_STYLES.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { (id, title) ->
                            val sel = style == id
                            Surface(
                                onClick = {
                                    haptic(Haptic.CLICK)
                                    style = id
                                    save(LineageSettings.System.STATUS_BAR_BATTERY_STYLE, id)
                                },
                                shape = RoundedCornerShape(22.dp),
                                color = if (sel) serene.tonalActive else serene.card,
                                contentColor = colors.onSurface,
                                border = if (sel) BorderStroke(2.dp, colors.primary) else null,
                                modifier = Modifier.weight(1f)
                                    .semantics { role = Role.RadioButton; selected = sel },
                            ) {
                                Column(
                                    modifier = Modifier.height(96.dp).padding(6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
                                ) {
                                    Box(Modifier.height(36.dp), contentAlignment = Alignment.Center) {
                                        Box(Modifier.scaled(if (id == STYLE_TEXT) 1.2f else 1.5f)) {
                                            BatteryPreviewIcon(
                                                styleId = id,
                                                level = level,
                                                showInside = percent == PERCENT_INSIDE,
                                                charging = state == PreviewState.CHARGING,
                                                powerSave = state == PreviewState.SAVER,
                                                ink = colors.onSurface,
                                                heightDp = 17f,
                                            )
                                        }
                                    }
                                    Text(
                                        stringResource(title),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
        item(key = "bat_percent") {
            HubGroup(title = null) {
                HubChoiceRow(
                    title = stringResource(R.string.bat2_percent),
                    options = listOf(
                        0 to stringResource(R.string.bat2_hidden),
                        PERCENT_INSIDE to stringResource(R.string.bat2_inside),
                        PERCENT_BESIDE to stringResource(R.string.bat2_beside),
                    ),
                    selected = percent,
                    enabled = style != STYLE_TEXT,
                ) {
                    percent = it
                    save(LineageSettings.System.STATUS_BAR_SHOW_BATTERY_PERCENT, it)
                }
            }
        }
        item(key = "bat_state") {
            HubGroup(title = null) {
                HubChoiceRow(
                    title = stringResource(R.string.bat2_preview),
                    options = PreviewState.entries.map { it to stringResource(it.title) },
                    selected = state,
                ) { state = it }
            }
        }
    }
}

private fun styleTitle(style: Int) =
    BATTERY_STYLES.firstOrNull { it.first == style }?.second ?: R.string.bat_style_default

/** Draws the icon as the status bar does, enlarged, so text and strokes keep their proportions. */
private fun Modifier.scaled(factor: Float) = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
    layout((placeable.width * factor).roundToInt(), (placeable.height * factor).roundToInt()) {
        placeable.placeWithLayer(0, 0) {
            scaleX = factor
            scaleY = factor
            transformOrigin = TransformOrigin(0f, 0f)
        }
    }
}

@Composable
private fun BatteryPreviewIcon(
    styleId: Int,
    level: Int,
    showInside: Boolean,
    charging: Boolean,
    powerSave: Boolean,
    ink: Color,
    heightDp: Float,
) {
    val levelText = remember { BatteryLevelText() }
    if (styleId == 2) {
        Text(
            text = "$level%",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            color = when {
                charging -> Color(0xFF34C759)
                powerSave -> Color(0xFFFFB020)
                level <= 20 -> Color(0xFFFF4F45)
                else -> ink
            },
        )
        return
    }

    val aspect = when (styleId) {
        9 -> (if (showInside) 10.4f else 8.6f) / 13f
        1, 3, 5, 11, 13 -> 1f
        else -> 2f
    }
    val w = (heightDp * aspect).dp
    val h = heightDp.dp

    val fillCol = when {
        charging -> Color(0xFF34C759)
        powerSave -> Color(0xFFFFB020)
        level <= 20 -> Color(0xFFFF4F45)
        else -> ink
    }
    val glyphOnFill = if (0.299f * fillCol.red + 0.587f * fillCol.green + 0.114f * fillCol.blue > 0.52f) {
        Color(0xFF10131A)
    } else {
        Color.White
    }
    val trackCol = ink.copy(alpha = 0.28f)
    val frac = level.coerceIn(0, 100) / 100f

    val levelInside = showInside && level < 100

    Canvas(
        modifier = Modifier.size(width = w, height = h)
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
    ) {
        fun drawCenteredLevel(
            bx: Float, by: Float, bw: Float, bh: Float,
            cx1: Float, cy1: Float, cx2: Float, cy2: Float,
            maxWidth: Float,
            maxHeight: Float = bh * LEVEL_HEIGHT,
            condense: Float = 1f,
        ) {
            levelText.fit(level, maxWidth, maxHeight, condense = condense)
            val cx = bx + bw / 2f
            val cy = by + bh / 2f
            levelText.draw(this, cx, cy, ink)
            if (cx2 > cx1 && cy2 > cy1) {
                clipRect(cx1, cy1, cx2, cy2) { levelText.draw(this, cx, cy, glyphOnFill) }
            }
        }

        fun drawRoundLevel(inner: Float) {
            levelText.fit(level, inner, inner, maxDiagonal = inner * ROUND_FIT)
            levelText.draw(this, size.width / 2f, size.height / 2f, ink)
        }

        when (styleId) {
            0 -> { // Default AOSP pill + cap
                val capW = size.width * 0.08f
                val gap = size.width * 0.04f
                val bw = size.width - capW - gap
                val cr = size.height * 0.25f
                drawRoundRect(trackCol, Offset.Zero, Size(bw, size.height), CornerRadius(cr, cr))
                val fw = bw * frac
                clipRect(0f, 0f, fw, size.height) {
                    drawRoundRect(fillCol, Offset.Zero, Size(bw, size.height), CornerRadius(cr, cr))
                }
                drawRoundRect(
                    ink.copy(alpha = 0.55f),
                    Offset(bw + gap, size.height * 0.30f),
                    Size(capW, size.height * 0.40f),
                    CornerRadius(capW / 2f, capW / 2f),
                )
                if (showInside) drawCenteredLevel(0f, 0f, bw, size.height, 0f, 0f, fw, size.height, bw * 0.8f)
            }
            1, 3 -> { // Circle / Dotted circle
                val sw = size.height / if (levelInside) 10f else 6.5f
                val r = size.minDimension / 2f - sw / 2f
                val c = Offset(size.width / 2f, size.height / 2f)
                drawCircle(trackCol, r, c, style = Stroke(sw))
                drawArc(
                    color = fillCol,
                    startAngle = 270f,
                    sweepAngle = 360f * frac,
                    useCenter = false,
                    topLeft = Offset(c.x - r, c.y - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(
                        sw,
                        pathEffect = if (styleId == 3) PathEffect.dashPathEffect(floatArrayOf(4f, 3f), 0f) else null,
                    ),
                )
                if (levelInside) drawRoundLevel((r - sw / 2f) * 2f)
            }
            5 -> { // Full filled circle
                val r = size.minDimension / 2f
                val c = Offset(size.width / 2f, size.height / 2f)
                drawCircle(trackCol, r, c)
                drawCircle(fillCol, r * frac, c)
                if (levelInside) {
                    levelText.fit(level, size.width, size.height, maxDiagonal = r * 2f * ROUND_FIT)
                    levelText.draw(this, c.x, c.y, fillCol)
                    clipPath(Path().apply { addOval(Rect(c, r * frac)) }) {
                        levelText.draw(this, c.x, c.y, glyphOnFill)
                    }
                }
            }
            6 -> { // iOS capsule
                val sw = (size.height * 0.085f).coerceAtLeast(1.2f)
                val capW = size.width * 0.07f
                val gap = size.width * 0.035f
                val bw = size.width - capW - gap
                val cr = size.height * 0.30f
                drawRoundRect(trackCol, Offset.Zero, Size(bw, size.height), CornerRadius(cr, cr))
                drawRoundRect(ink.copy(alpha = 0.48f), Offset(sw / 2f, sw / 2f), Size(bw - sw, size.height - sw), CornerRadius(cr, cr), style = Stroke(sw))
                drawRoundRect(ink.copy(alpha = 0.55f), Offset(bw + gap, size.height * 0.32f), Size(capW, size.height * 0.36f), CornerRadius(capW / 2f, capW / 2f))
                val pad = sw * 1.45f
                val iw = bw - pad * 2f
                val ih = size.height - pad * 2f
                val fw = iw * frac
                clipRect(pad, pad, pad + fw, pad + ih) {
                    drawRoundRect(fillCol, Offset(pad, pad), Size(iw, ih), CornerRadius((cr - pad).coerceAtLeast(1f)))
                }
                if (showInside) drawCenteredLevel(0f, 0f, bw, size.height, pad, pad, pad + fw, pad + ih, bw - pad * 3f)
            }
            7 -> { // HyperOS pill
                val sw = (size.height * 0.105f).coerceAtLeast(1.4f)
                val capW = size.width * 0.065f
                val gap = size.width * 0.03f
                val bw = size.width - capW - gap
                val cr = size.height * 0.44f
                drawRoundRect(trackCol, Offset.Zero, Size(bw, size.height), CornerRadius(cr, cr))
                val fw = bw * frac
                clipRect(0f, 0f, fw, size.height) {
                    drawRoundRect(fillCol, Offset.Zero, Size(bw, size.height), CornerRadius(cr, cr))
                }
                drawRoundRect(ink.copy(alpha = 0.72f), Offset(sw / 2f, sw / 2f), Size(bw - sw, size.height - sw), CornerRadius(cr, cr), style = Stroke(sw))
                drawRoundRect(ink.copy(alpha = 0.72f), Offset(bw + gap, size.height * 0.31f), Size(capW, size.height * 0.38f), CornerRadius(capW / 2f, capW / 2f))
                if (showInside) drawCenteredLevel(0f, 0f, bw, size.height, 0f, 0f, fw, size.height, bw - sw * 4f)
            }
            8 -> { // One UI 7 capless stadium pill
                val cr = size.height / 2f
                drawRoundRect(trackCol, Offset.Zero, size, CornerRadius(cr, cr))
                val fw = size.width * frac
                clipRect(0f, 0f, fw, size.height) {
                    drawRoundRect(fillCol, Offset.Zero, size, CornerRadius(cr, cr))
                }
                if (showInside) drawCenteredLevel(0f, 0f, size.width, size.height, 0f, 0f, fw, size.height, size.width - cr)
            }
            9 -> { // Classic portrait
                val capH = size.height * 0.10f
                val capW = size.width * 0.44f
                val bodyTop = capH + size.height * 0.03f
                val bh = size.height - bodyTop
                val cr = size.width * 0.22f
                val sw = (size.width * if (levelInside) 0.07f else 0.11f).coerceAtLeast(1.2f)
                drawRoundRect(ink.copy(alpha = 0.55f), Offset((size.width - capW) / 2f, 0f), Size(capW, capH), CornerRadius(capH / 2f, capH / 2f))
                drawRoundRect(trackCol, Offset(0f, bodyTop), Size(size.width, bh), CornerRadius(cr, cr))
                val fh = bh * frac
                val ft = bodyTop + (bh - fh)
                clipRect(0f, ft, size.width, bodyTop + bh) {
                    drawRoundRect(fillCol, Offset(0f, bodyTop), Size(size.width, bh), CornerRadius(cr, cr))
                }
                drawRoundRect(ink.copy(alpha = 0.55f), Offset(sw / 2f, bodyTop + sw / 2f), Size(size.width - sw, bh - sw), CornerRadius(cr, cr), style = Stroke(sw))
                if (levelInside) {
                    drawCenteredLevel(
                        0f, bodyTop, size.width, bh, 0f, ft, size.width, bodyTop + bh,
                        size.width - sw * 3f, condense = 0.88f,
                    )
                }
            }
            10 -> { // 5-bar segments
                val sw = (size.height * 0.09f).coerceAtLeast(1.2f)
                val capW = size.width * 0.065f
                val gap = size.width * 0.03f
                val bw = size.width - capW - gap
                val cr = size.height * 0.26f
                drawRoundRect(ink.copy(alpha = 0.55f), Offset(sw / 2f, sw / 2f), Size(bw - sw, size.height - sw), CornerRadius(cr, cr), style = Stroke(sw))
                drawRoundRect(ink.copy(alpha = 0.55f), Offset(bw + gap, size.height * 0.32f), Size(capW, size.height * 0.36f), CornerRadius(capW / 2f, capW / 2f))
                val px = sw * 1.9f
                val py = sw * 1.8f
                val segGap = size.width * 0.035f
                val segW = (bw - px * 2f - segGap * 4f) / 5f
                val segH = size.height - py * 2f
                val scr = (segW * 0.38f).coerceAtLeast(1f)
                // The segments step back behind a level
                val segAlpha = if (showInside) 0.45f else 1f
                for (i in 0 until 5) {
                    val sf = ((level - i * 20f) / 20f).coerceIn(0f, 1f)
                    val sx = px + i * (segW + segGap)
                    drawRoundRect(trackCol.copy(alpha = trackCol.alpha * segAlpha), Offset(sx, py), Size(segW, segH), CornerRadius(scr, scr))
                    if (sf > 0.05f) {
                        drawRoundRect(fillCol.copy(alpha = (0.35f + 0.65f * sf) * segAlpha), Offset(sx, py), Size(segW, segH), CornerRadius(scr, scr))
                    }
                }
                if (showInside) {
                    levelText.fit(level, bw - sw * 4f, size.height * LEVEL_HEIGHT)
                    levelText.clearRim(this, bw / 2f, size.height / 2f, sw)
                    levelText.draw(this, bw / 2f, size.height / 2f, ink)
                }
            }
            11 -> { // 270° Gauge Ring
                val sw = size.height / if (levelInside) 9f else 5.2f
                val r = size.minDimension / 2f - sw / 2f
                val c = Offset(size.width / 2f, size.height / 2f)
                drawArc(trackCol, 135f, 270f, false, Offset(c.x - r, c.y - r), Size(r * 2f, r * 2f), style = Stroke(sw, cap = StrokeCap.Round))
                drawArc(fillCol, 135f, 270f * frac, false, Offset(c.x - r, c.y - r), Size(r * 2f, r * 2f), style = Stroke(sw, cap = StrokeCap.Round))
                if (levelInside) drawRoundLevel((r - sw / 2f) * 2f)
            }
            12 -> { // ZeroOne Prism gloss pill
                val sw = (size.height * 0.085f).coerceAtLeast(1.2f)
                val capW = size.width * 0.06f
                val gap = size.width * 0.03f
                val bw = size.width - capW - gap
                val cr = size.height * 0.48f
                drawRoundRect(trackCol, Offset.Zero, Size(bw, size.height), CornerRadius(cr, cr))
                val fw = bw * frac
                clipRect(0f, 0f, fw, size.height) {
                    drawRoundRect(Brush.verticalGradient(listOf(fillCol, fillCol.copy(alpha = 0.78f))), Offset.Zero, Size(bw, size.height), CornerRadius(cr, cr))
                }
                drawRoundRect(
                    Brush.verticalGradient(listOf(ink.copy(alpha = 0.72f), ink.copy(alpha = 0.22f))),
                    Offset(sw / 2f, sw / 2f),
                    Size(bw - sw, size.height - sw),
                    CornerRadius(cr, cr),
                    style = Stroke(sw),
                )
                drawRoundRect(ink.copy(alpha = 0.65f), Offset(bw + gap, size.height * 0.33f), Size(capW, size.height * 0.34f), CornerRadius(capW / 2f, capW / 2f))
                if (showInside) drawCenteredLevel(0f, 0f, bw, size.height, 0f, 0f, fw, size.height, bw - sw * 4f)
            }
            13 -> { // Squircle tank
                val sw = (size.height * if (levelInside) 0.07f else 0.10f).coerceAtLeast(1.3f)
                val cr = size.minDimension * 0.30f
                drawRoundRect(trackCol, Offset.Zero, size, CornerRadius(cr, cr))
                val fh = size.height * frac
                val ft = size.height - fh
                clipRect(0f, ft, size.width, size.height) {
                    drawRoundRect(fillCol, Offset.Zero, size, CornerRadius(cr, cr))
                }
                drawRoundRect(ink.copy(alpha = 0.60f), Offset(sw / 2f, sw / 2f), Size(size.width - sw, size.height - sw), CornerRadius(cr, cr), style = Stroke(sw))
                if (levelInside) drawCenteredLevel(0f, 0f, size.width, size.height, 0f, ft, size.width, size.height, size.width - sw * 3.4f)
            }
        }
    }
}
