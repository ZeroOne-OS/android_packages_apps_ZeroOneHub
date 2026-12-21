/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Percent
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import lineageos.providers.LineageSettings
import org.zeroone.hub.R
import org.zeroone.hub.ui.Haptic
import org.zeroone.hub.ui.HubGlassChip
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.HubSereneSectionCard
import org.zeroone.hub.ui.HubSilkHeroCard
import org.zeroone.hub.ui.rememberHaptic
import org.zeroone.hub.ui.rememberHubSerenePalette

private data class BatteryStyleItem(
    val id: Int,
    val titleRes: Int,
    val tagRes: Int,
    val isNew: Boolean = false,
)

private val BATTERY_STYLE_ITEMS = listOf(
    BatteryStyleItem(0, R.string.bat_style_default, R.string.bat_tag_aosp),
    BatteryStyleItem(6, R.string.bat_style_ios, R.string.bat_tag_capsule, isNew = true),
    BatteryStyleItem(7, R.string.bat_style_hyperos, R.string.bat_tag_pill, isNew = true),
    BatteryStyleItem(8, R.string.bat_style_oneui, R.string.bat_tag_capless, isNew = true),
    BatteryStyleItem(12, R.string.bat_style_prism, R.string.bat_tag_zeroone, isNew = true),
    BatteryStyleItem(10, R.string.bat_style_segments, R.string.bat_tag_minimal, isNew = true),
    BatteryStyleItem(11, R.string.bat_style_gauge, R.string.bat_tag_ring, isNew = true),
    BatteryStyleItem(13, R.string.bat_style_squircle, R.string.bat_tag_tank, isNew = true),
    BatteryStyleItem(9, R.string.bat_style_portrait, R.string.bat_tag_classic, isNew = true),
    BatteryStyleItem(1, R.string.bat_style_circle, R.string.bat_tag_ring),
    BatteryStyleItem(3, R.string.bat_style_dotted, R.string.bat_tag_ring),
    BatteryStyleItem(5, R.string.bat_style_full_circle, R.string.bat_tag_filled),
    BatteryStyleItem(2, R.string.bat_style_text, R.string.bat_tag_clean),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BatteryIconStyleScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val haptic = rememberHaptic()
    val serene = rememberHubSerenePalette()
    val colors = MaterialTheme.colorScheme

    var selectedStyle by remember {
        mutableIntStateOf(
            runCatching {
                LineageSettings.System.getInt(cr, LineageSettings.System.STATUS_BAR_BATTERY_STYLE, 0)
            }.getOrDefault(0),
        )
    }
    var percentMode by remember {
        mutableIntStateOf(
            runCatching {
                LineageSettings.System.getInt(cr, LineageSettings.System.STATUS_BAR_SHOW_BATTERY_PERCENT, 0)
            }.getOrDefault(0).coerceIn(0, 2),
        )
    }

    // Interactive preview simulator controls
    var previewLevel by remember { mutableIntStateOf(78) }
    var previewCharging by remember { mutableStateOf(false) }
    var previewSaver by remember { mutableStateOf(false) }

    fun saveStyle(style: Int) {
        haptic(Haptic.CLICK)
        selectedStyle = style
        runCatching {
            LineageSettings.System.putInt(cr, LineageSettings.System.STATUS_BAR_BATTERY_STYLE, style)
        }
    }

    fun savePercent(mode: Int) {
        haptic(Haptic.CLICK)
        percentMode = mode
        runCatching {
            LineageSettings.System.putInt(cr, LineageSettings.System.STATUS_BAR_SHOW_BATTERY_PERCENT, mode)
        }
    }

    HubPage(
        title = stringResource(R.string.bat_studio_title),
        subtitle = stringResource(R.string.bat_studio_subtitle),
        onBack = onBack,
    ) {
        // 1. Live Interactive Status Bar Preview
        item(key = "bat_preview") {
            HubSilkHeroCard(serene = serene) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HubGlassChip(serene = serene) {
                        Icon(Icons.Rounded.BatteryChargingFull, null, tint = colors.primary, modifier = Modifier.size(14.dp))
                        Text(
                            text = stringResource(R.string.qsc_hero_chip),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = serene.heroOnContent,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            onClick = {
                                haptic(Haptic.CLICK)
                                previewCharging = !previewCharging
                                if (previewCharging) previewSaver = false
                            },
                            shape = CircleShape,
                            color = if (previewCharging) Color(0xFF34C759).copy(alpha = 0.25f) else serene.heroPillBg,
                            contentColor = serene.heroOnContent,
                            border = if (previewCharging) BorderStroke(1.dp, Color(0xFF34C759)) else null,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(Icons.Rounded.Bolt, null, modifier = Modifier.size(13.dp))
                                Text(stringResource(R.string.bat_sim_charging), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Surface(
                            onClick = {
                                haptic(Haptic.CLICK)
                                previewSaver = !previewSaver
                                if (previewSaver) previewCharging = false
                            },
                            shape = CircleShape,
                            color = if (previewSaver) Color(0xFFFFB020).copy(alpha = 0.25f) else serene.heroPillBg,
                            contentColor = serene.heroOnContent,
                            border = if (previewSaver) BorderStroke(1.dp, Color(0xFFFFB020)) else null,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(Icons.Rounded.BatterySaver, null, modifier = Modifier.size(13.dp))
                                Text(stringResource(R.string.bat_sim_saver), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Simulated status bar pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF0E121B))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "20:46",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text("5G", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.85f))
                        Icon(Icons.Rounded.SignalCellularAlt, null, tint = Color.White, modifier = Modifier.size(15.dp))
                        Icon(Icons.Rounded.Wifi, null, tint = Color.White, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(2.dp))
                        BatteryPreviewIcon(
                            styleId = selectedStyle,
                            level = previewLevel,
                            showInside = percentMode == 1,
                            charging = previewCharging,
                            powerSave = previewSaver,
                            ink = Color.White,
                            heightDp = 17f,
                        )
                        if (selectedStyle == 2 || percentMode == 2) {
                            Text(
                                text = "$previewLevel%",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    previewCharging -> Color(0xFF34C759)
                                    previewSaver -> Color(0xFFFFB020)
                                    previewLevel <= 20 -> Color(0xFFFF4F45)
                                    else -> Color.White
                                },
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "$previewLevel%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = serene.heroOnContent,
                        modifier = Modifier.width(38.dp),
                    )
                    Slider(
                        value = previewLevel.toFloat(),
                        onValueChange = { previewLevel = it.roundToInt().coerceIn(5, 100) },
                        valueRange = 5f..100f,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // 2. Percentage Display Mode
        item(key = "bat_percent") {
            HubSereneSectionCard(
                title = stringResource(R.string.bat_percent_title),
                icon = Icons.Rounded.Percent,
                serene = serene,
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        0 to stringResource(R.string.bat_percent_hidden),
                        1 to stringResource(R.string.bat_percent_inside),
                        2 to stringResource(R.string.bat_percent_next),
                    ).forEach { (mode, label) ->
                        val sel = percentMode == mode
                        Surface(
                            onClick = { savePercent(mode) },
                            shape = CircleShape,
                            color = if (sel) serene.tonalActive else serene.well,
                            contentColor = colors.onSurface,
                            border = if (sel) BorderStroke(1.dp, colors.primary.copy(alpha = 0.55f)) else null,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }
        }

        // 3. Visual Battery Icon Gallery (2-column cards)
        item(key = "bat_gallery") {
            HubSereneSectionCard(
                title = stringResource(R.string.bat_gallery_title),
                icon = Icons.Rounded.BatteryFull,
                serene = serene,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    BATTERY_STYLE_ITEMS.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            pair.forEach { item ->
                                val selected = selectedStyle == item.id
                                Surface(
                                    onClick = { saveStyle(item.id) },
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (selected) serene.tonalActive else serene.well,
                                    contentColor = colors.onSurface,
                                    border = if (selected) BorderStroke(1.5.dp, colors.primary) else null,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Box(
                                                modifier = Modifier.height(26.dp),
                                                contentAlignment = Alignment.CenterStart,
                                            ) {
                                                BatteryPreviewIcon(
                                                    styleId = item.id,
                                                    level = previewLevel,
                                                    showInside = percentMode == 1,
                                                    charging = previewCharging,
                                                    powerSave = previewSaver,
                                                    ink = colors.onSurface,
                                                    heightDp = 18f,
                                                )
                                            }
                                            if (selected) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(20.dp)
                                                        .clip(CircleShape)
                                                        .background(colors.primary),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        tint = colors.onPrimary,
                                                        modifier = Modifier.size(13.dp),
                                                    )
                                                }
                                            } else if (item.isNew) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .background(colors.primary.copy(alpha = 0.16f))
                                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                                ) {
                                                    Text(
                                                        text = "NEW",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = colors.primary,
                                                    )
                                                }
                                            }
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                            Text(
                                                text = stringResource(item.titleRes),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = stringResource(item.tagRes),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.onSurfaceVariant,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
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
    val textMeasurer = rememberTextMeasurer()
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
        9 -> 8.6f / 13f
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

    Canvas(modifier = Modifier.size(width = w, height = h)) {
        fun drawCenteredLevel(
            bx: Float, by: Float, bw: Float, bh: Float,
            cx1: Float, cy1: Float, cx2: Float, cy2: Float,
            spSize: Float,
        ) {
            val res = textMeasurer.measure(
                text = level.toString(),
                style = TextStyle(fontSize = spSize.sp, fontWeight = FontWeight.ExtraBold),
            )
            val tx = bx + (bw - res.size.width) / 2f
            val ty = by + (bh - res.size.height) / 2f
            drawText(res, color = ink, topLeft = Offset(tx, ty))
            if (cx2 > cx1 && cy2 > cy1) {
                clipRect(cx1, cy1, cx2, cy2) {
                    drawText(res, color = glyphOnFill, topLeft = Offset(tx, ty))
                }
            }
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
                if (showInside) drawCenteredLevel(0f, 0f, bw, size.height, 0f, 0f, fw, size.height, 8.5f)
            }
            1, 3 -> { // Circle / Dotted circle
                val sw = size.height / 6f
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
                if (showInside && level < 100) {
                    val res = textMeasurer.measure(level.toString(), TextStyle(fontSize = 7.sp, fontWeight = FontWeight.Bold, color = ink))
                    drawText(res, topLeft = Offset(c.x - res.size.width / 2f, c.y - res.size.height / 2f))
                }
            }
            5 -> { // Full filled circle
                val r = size.minDimension / 2f
                val c = Offset(size.width / 2f, size.height / 2f)
                drawCircle(trackCol, r, c)
                drawCircle(fillCol, r * frac, c)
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
                if (showInside) drawCenteredLevel(0f, 0f, bw, size.height, pad, pad, pad + fw, pad + ih, 8.5f)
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
                if (showInside) drawCenteredLevel(0f, 0f, bw, size.height, 0f, 0f, fw, size.height, 8.5f)
            }
            8 -> { // One UI 7 capless stadium pill
                val cr = size.height / 2f
                drawRoundRect(trackCol, Offset.Zero, size, CornerRadius(cr, cr))
                val fw = size.width * frac
                clipRect(0f, 0f, fw, size.height) {
                    drawRoundRect(fillCol, Offset.Zero, size, CornerRadius(cr, cr))
                }
                if (showInside) drawCenteredLevel(0f, 0f, size.width, size.height, 0f, 0f, fw, size.height, 9f)
            }
            9 -> { // Classic portrait
                val capH = size.height * 0.10f
                val capW = size.width * 0.44f
                val bodyTop = capH + size.height * 0.03f
                val bh = size.height - bodyTop
                val cr = size.width * 0.22f
                val sw = (size.width * 0.11f).coerceAtLeast(1.2f)
                drawRoundRect(ink.copy(alpha = 0.55f), Offset((size.width - capW) / 2f, 0f), Size(capW, capH), CornerRadius(capH / 2f, capH / 2f))
                drawRoundRect(trackCol, Offset(0f, bodyTop), Size(size.width, bh), CornerRadius(cr, cr))
                val fh = bh * frac
                val ft = bodyTop + (bh - fh)
                clipRect(0f, ft, size.width, bodyTop + bh) {
                    drawRoundRect(fillCol, Offset(0f, bodyTop), Size(size.width, bh), CornerRadius(cr, cr))
                }
                drawRoundRect(ink.copy(alpha = 0.55f), Offset(sw / 2f, bodyTop + sw / 2f), Size(size.width - sw, bh - sw), CornerRadius(cr, cr), style = Stroke(sw))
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
                for (i in 0 until 5) {
                    val sf = ((level - i * 20f) / 20f).coerceIn(0f, 1f)
                    val sx = px + i * (segW + segGap)
                    drawRoundRect(trackCol, Offset(sx, py), Size(segW, segH), CornerRadius(scr, scr))
                    if (sf > 0.05f) {
                        drawRoundRect(fillCol.copy(alpha = 0.35f + 0.65f * sf), Offset(sx, py), Size(segW, segH), CornerRadius(scr, scr))
                    }
                }
            }
            11 -> { // 270° Gauge Ring
                val sw = size.height / 5.2f
                val r = size.minDimension / 2f - sw / 2f
                val c = Offset(size.width / 2f, size.height / 2f)
                drawArc(trackCol, 135f, 270f, false, Offset(c.x - r, c.y - r), Size(r * 2f, r * 2f), style = Stroke(sw, cap = StrokeCap.Round))
                drawArc(fillCol, 135f, 270f * frac, false, Offset(c.x - r, c.y - r), Size(r * 2f, r * 2f), style = Stroke(sw, cap = StrokeCap.Round))
                if (showInside && level < 100) {
                    val res = textMeasurer.measure(level.toString(), TextStyle(fontSize = 7.sp, fontWeight = FontWeight.ExtraBold, color = ink))
                    drawText(res, topLeft = Offset(c.x - res.size.width / 2f, c.y - res.size.height / 2f))
                }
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
                if (showInside) drawCenteredLevel(0f, 0f, bw, size.height, 0f, 0f, fw, size.height, 8.5f)
            }
            13 -> { // Squircle tank
                val sw = (size.height * 0.10f).coerceAtLeast(1.3f)
                val cr = size.minDimension * 0.30f
                drawRoundRect(trackCol, Offset.Zero, size, CornerRadius(cr, cr))
                val fh = size.height * frac
                val ft = size.height - fh
                clipRect(0f, ft, size.width, size.height) {
                    drawRoundRect(fillCol, Offset.Zero, size, CornerRadius(cr, cr))
                }
                drawRoundRect(ink.copy(alpha = 0.60f), Offset(sw / 2f, sw / 2f), Size(size.width - sw, size.height - sw), CornerRadius(cr, cr), style = Stroke(sw))
                if (showInside && level < 100) drawCenteredLevel(0f, 0f, size.width, size.height, 0f, ft, size.width, size.height, 7.5f)
            }
        }
    }
}
