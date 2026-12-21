/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.RoundedCorner
import androidx.compose.material.icons.rounded.Widgets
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import org.zeroone.hub.R
import org.zeroone.hub.ui.Haptic
import org.zeroone.hub.ui.HubGlassChip
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.HubSereneSectionCard
import org.zeroone.hub.ui.HubSilkHeroCard
import org.zeroone.hub.ui.rememberHaptic
import org.zeroone.hub.ui.rememberHubSerenePalette

private const val KEY_TILE_SHAPE = "zeroone_qs_cc_tile_shape"
private const val KEY_TILE_RADIUS = "zeroone_qs_cc_tile_radius"
private const val KEY_CARD_RADIUS = "zeroone_qs_cc_card_radius"
private const val KEY_TILE_SIZE = "zeroone_qs_cc_tile_size"
private const val KEY_OPACITY = "zeroone_qs_cc_opacity"
private const val KEY_ACTIVE_COLOR = "zeroone_qs_cc_active_color"
private const val KEY_INACTIVE_COLOR = "zeroone_qs_cc_inactive_color"
private const val KEY_SLIDER_PCT = "zeroone_qs_cc_slider_percent"
private const val KEY_MEDIA_STYLE = "zeroone_qs_cc_media_style"
private const val KEY_MEDIA_BAR = "zeroone_qs_cc_media_bar"
private const val KEY_SHOW_WIDGET = "zeroone_qs_cc_show_widget"
private const val KEY_FOOTER_TELEM = "zeroone_qs_cc_footer_telemetry"

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QsCustomizerScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val haptic = rememberHaptic()
    val serene = rememberHubSerenePalette()
    val colors = MaterialTheme.colorScheme

    fun getSecInt(key: String, def: Int) = runCatching { Settings.Secure.getInt(cr, key, def) }.getOrDefault(def)
    fun putSecInt(key: String, value: Int) { runCatching { Settings.Secure.putInt(cr, key, value) } }

    var columns by remember {
        mutableIntStateOf(
            runCatching { Settings.System.getInt(cr, Settings.System.QS_LAYOUT_COLUMNS, 4) }
                .getOrDefault(4).coerceIn(3, 5)
        )
    }
    var tileSize by remember { mutableIntStateOf(getSecInt(KEY_TILE_SIZE, 0)) }
    var tileShape by remember { mutableIntStateOf(getSecInt(KEY_TILE_SHAPE, 0)) }
    var tileRadius by remember { mutableIntStateOf(getSecInt(KEY_TILE_RADIUS, 20).coerceIn(0, 32)) }
    var cardRadius by remember { mutableIntStateOf(getSecInt(KEY_CARD_RADIUS, -1)) }
    var opacity by remember { mutableIntStateOf(getSecInt(KEY_OPACITY, 100).coerceIn(40, 100)) }
    var activeColor by remember { mutableIntStateOf(getSecInt(KEY_ACTIVE_COLOR, 0)) }
    var inactiveColor by remember { mutableIntStateOf(getSecInt(KEY_INACTIVE_COLOR, 0)) }
    var sliderPct by remember { mutableIntStateOf(getSecInt(KEY_SLIDER_PCT, 0)) }
    var mediaStyle by remember { mutableIntStateOf(getSecInt(KEY_MEDIA_STYLE, 0)) }
    var mediaBar by remember { mutableIntStateOf(getSecInt(KEY_MEDIA_BAR, 0)) }
    var showWidget by remember { mutableStateOf(getSecInt(KEY_SHOW_WIDGET, 0) == 1) }
    var footerTelem by remember { mutableIntStateOf(getSecInt(KEY_FOOTER_TELEM, 0)) }

    val previewTileRadius = when (tileShape) {
        1, 2 -> 99.dp
        3 -> 18.dp
        4 -> 10.dp
        5 -> tileRadius.dp
        else -> 20.dp
    }
    val previewCardRadius = if (cardRadius in 4..36) cardRadius.dp else 20.dp
    val previewActiveBg = when (activeColor) {
        0, 1 -> colors.primary
        2 -> colors.tertiary
        else -> Color(activeColor)
    }
    val previewInactiveBase = when (inactiveColor) {
        0, 1 -> serene.heroCardBg
        else -> Color(inactiveColor)
    }
    val previewInactiveBg = previewInactiveBase.copy(alpha = (previewInactiveBase.alpha * (opacity / 100f)).coerceIn(0.14f, 1f))
    val previewActiveInk = if (0.299f * previewActiveBg.red + 0.587f * previewActiveBg.green + 0.114f * previewActiveBg.blue > 0.56f) {
        Color(0xFF12141A)
    } else {
        Color.White
    }

    HubPage(
        title = stringResource(R.string.qsc_title),
        subtitle = stringResource(R.string.qsc_subtitle),
        onBack = onBack,
    ) {
        // Live Mini Control Center Preview Hero
        item(key = "qsc_preview") {
            HubSilkHeroCard(serene = serene) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HubGlassChip(serene = serene) {
                        Icon(Icons.Rounded.DashboardCustomize, null, tint = colors.primary, modifier = Modifier.size(14.dp))
                        Text(
                            text = stringResource(R.string.qsc_hero_chip),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = serene.heroOnContent,
                        )
                    }
                    Surface(
                        onClick = {
                            haptic(Haptic.CLICK)
                            tileSize = 0; tileShape = 0; tileRadius = 20; cardRadius = -1
                            opacity = 100; activeColor = 0; inactiveColor = 0
                            sliderPct = 0; mediaStyle = 0; mediaBar = 0
                            showWidget = false; footerTelem = 0
                            listOf(
                                KEY_TILE_SIZE to 0, KEY_TILE_SHAPE to 0, KEY_TILE_RADIUS to 20,
                                KEY_CARD_RADIUS to -1, KEY_OPACITY to 100, KEY_ACTIVE_COLOR to 0,
                                KEY_INACTIVE_COLOR to 0, KEY_SLIDER_PCT to 0, KEY_MEDIA_STYLE to 0,
                                KEY_MEDIA_BAR to 0, KEY_SHOW_WIDGET to 0, KEY_FOOTER_TELEM to 0,
                            ).forEach { (k, v) -> putSecInt(k, v) }
                        },
                        shape = CircleShape,
                        color = serene.heroPillBg,
                        contentColor = serene.heroOnContent,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Rounded.RestartAlt, null, modifier = Modifier.size(14.dp))
                            Text(stringResource(R.string.qsc_reset), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Optional mini widget card preview
                if (showWidget) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(previewCardRadius))
                            .background(previewInactiveBg)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("Mon, 21 Dec", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = serene.heroOnContent)
                            Text("⏰ 06:30", style = MaterialTheme.typography.labelSmall, color = serene.heroOnContent.copy(alpha = 0.72f))
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(previewActiveBg.copy(alpha = 0.25f))
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                        ) {
                            Text("82% · 33.4°C", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = serene.heroOnContent)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                // Mini hero pills preview
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(previewCardRadius))
                            .background(previewActiveBg)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Wifi, null, tint = previewActiveInk, modifier = Modifier.size(18.dp))
                        Text("Wi-Fi", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = previewActiveInk)
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(previewCardRadius))
                            .background(previewInactiveBg)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Bluetooth, null, tint = serene.heroOnContent, modifier = Modifier.size(18.dp))
                        Text("Bluetooth", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = serene.heroOnContent)
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Mini tile grid preview reflecting columns, size & shape
                val tilePreviewDp = when (tileSize) {
                    1 -> 38.dp
                    2 -> 50.dp
                    else -> 44.dp
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    repeat(columns) { idx ->
                        val active = idx == 0 || idx == 2
                        Box(
                            modifier = Modifier
                                .size(tilePreviewDp)
                                .clip(RoundedCornerShape(previewTileRadius))
                                .background(if (active) previewActiveBg else previewInactiveBg),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (idx % 2 == 0) Icons.Rounded.FlashlightOn else Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = if (active) previewActiveInk else serene.heroOnContent,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }

        // 1. Grid Columns & Tile Size
        item(key = "qsc_grid") {
            HubSereneSectionCard(
                title = stringResource(R.string.qsc_sec_grid),
                icon = Icons.Rounded.GridView,
                serene = serene,
            ) {
                Text(stringResource(R.string.qsc_columns_label), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(3, 4, 5).forEach { col ->
                        val sel = columns == col
                        Surface(
                            onClick = {
                                haptic(Haptic.CLICK)
                                columns = col
                                runCatching { Settings.System.putInt(cr, Settings.System.QS_LAYOUT_COLUMNS, col) }
                            },
                            shape = CircleShape,
                            color = if (sel) serene.tonalActive else serene.well,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = if (sel) BorderStroke(1.dp, colors.primary.copy(alpha = 0.5f)) else null,
                        ) {
                            Text(
                                text = stringResource(R.string.qsc_columns_chip, col),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.qsc_size_label), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        1 to stringResource(R.string.qsc_size_compact),
                        0 to stringResource(R.string.qsc_size_balanced),
                        2 to stringResource(R.string.qsc_size_large),
                    ).forEach { (sz, lbl) ->
                        val sel = tileSize == sz
                        Surface(
                            onClick = { haptic(Haptic.CLICK); tileSize = sz; putSecInt(KEY_TILE_SIZE, sz) },
                            shape = CircleShape,
                            color = if (sel) serene.tonalActive else serene.well,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = if (sel) BorderStroke(1.dp, colors.primary.copy(alpha = 0.5f)) else null,
                        ) {
                            Text(lbl, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp))
                        }
                    }
                }
            }
        }

        // 2. Tile Shape, Corner Radius & Glass Opacity
        item(key = "qsc_shape") {
            HubSereneSectionCard(
                title = stringResource(R.string.qsc_sec_shape),
                icon = Icons.Rounded.RoundedCorner,
                serene = serene,
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        0 to stringResource(R.string.qsc_preset_default),
                        1 to stringResource(R.string.qsc_shape_circle),
                        2 to stringResource(R.string.qsc_shape_pill),
                        3 to stringResource(R.string.qsc_shape_squircle),
                        4 to stringResource(R.string.qsc_shape_square),
                        5 to stringResource(R.string.qsc_shape_custom),
                    ).forEach { (id, lbl) ->
                        val sel = tileShape == id
                        Surface(
                            onClick = { haptic(Haptic.CLICK); tileShape = id; putSecInt(KEY_TILE_SHAPE, id) },
                            shape = CircleShape,
                            color = if (sel) serene.tonalActive else serene.well,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = if (sel) BorderStroke(1.dp, colors.primary.copy(alpha = 0.5f)) else null,
                        ) {
                            Text(lbl, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                        }
                    }
                }

                if (tileShape == 5) {
                    Spacer(Modifier.height(10.dp))
                    Text(stringResource(R.string.qsc_tile_radius, tileRadius), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    Slider(
                        value = tileRadius.toFloat(),
                        onValueChange = {
                            tileRadius = it.roundToInt().coerceIn(0, 32)
                            putSecInt(KEY_TILE_RADIUS, tileRadius)
                        },
                        valueRange = 0f..32f,
                    )
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    text = if (cardRadius < 0) stringResource(R.string.qsc_card_radius_auto)
                    else stringResource(R.string.qsc_card_radius, cardRadius),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Slider(
                    value = (if (cardRadius < 0) 24 else cardRadius).toFloat(),
                    onValueChange = {
                        cardRadius = it.roundToInt().coerceIn(8, 32)
                        putSecInt(KEY_CARD_RADIUS, cardRadius)
                    },
                    valueRange = 8f..32f,
                )

                Spacer(Modifier.height(6.dp))
                Text(stringResource(R.string.qsc_opacity, opacity), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Slider(
                    value = opacity.toFloat(),
                    onValueChange = {
                        opacity = ((it / 5f).roundToInt() * 5).coerceIn(40, 100)
                        putSecInt(KEY_OPACITY, opacity)
                    },
                    valueRange = 40f..100f,
                )
            }
        }

        // 3. Active & Inactive Tile Colors
        item(key = "qsc_colors") {
            HubSereneSectionCard(
                title = stringResource(R.string.qsc_sec_colors),
                icon = Icons.Rounded.Palette,
                serene = serene,
            ) {
                Text(stringResource(R.string.qsc_active_color), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                val activeSwatches = listOf(
                    0 to null,
                    1 to colors.primary,
                    2 to colors.tertiary,
                    0xFF0A84FF.toInt() to Color(0xFF0A84FF),
                    0xFF34C759.toInt() to Color(0xFF34C759),
                    0xFFAF52DE.toInt() to Color(0xFFAF52DE),
                    0xFFFF453A.toInt() to Color(0xFFFF453A),
                    0xFFFF9F0A.toInt() to Color(0xFFFF9F0A),
                    0xFFF5F7FA.toInt() to Color(0xFFF5F7FA),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    activeSwatches.forEach { (code, col) ->
                        val sel = activeColor == code
                        Surface(
                            onClick = { haptic(Haptic.CLICK); activeColor = code; putSecInt(KEY_ACTIVE_COLOR, code) },
                            shape = CircleShape,
                            color = col ?: serene.well,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = if (sel) BorderStroke(2.dp, colors.primary) else BorderStroke(1.dp, colors.outlineVariant),
                        ) {
                            Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                                if (col == null) {
                                    Text("A", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                } else if (sel) {
                                    val ink = if (0.299f * col.red + 0.587f * col.green + 0.114f * col.blue > 0.56f) Color.Black else Color.White
                                    Icon(Icons.Rounded.Check, null, tint = ink, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text(stringResource(R.string.qsc_inactive_color), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                val inactiveSwatches = listOf(
                    0 to null,
                    1 to colors.surfaceContainerHigh,
                    0x6614161E.toInt() to Color(0xFF1A1D28),
                    0x88242938.toInt() to Color(0xFF2B3144),
                    0x88162926.toInt() to Color(0xFF1B332F),
                    0x882D1E30.toInt() to Color(0xFF36243A),
                    0xCCEEF2F8.toInt() to Color(0xFFE6ECF5),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    inactiveSwatches.forEach { (code, col) ->
                        val sel = inactiveColor == code
                        Surface(
                            onClick = { haptic(Haptic.CLICK); inactiveColor = code; putSecInt(KEY_INACTIVE_COLOR, code) },
                            shape = CircleShape,
                            color = col ?: serene.well,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = if (sel) BorderStroke(2.dp, colors.primary) else BorderStroke(1.dp, colors.outlineVariant),
                        ) {
                            Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                                if (col == null) {
                                    Text("A", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                } else if (sel) {
                                    val ink = if (0.299f * col.red + 0.587f * col.green + 0.114f * col.blue > 0.56f) Color.Black else Color.White
                                    Icon(Icons.Rounded.Check, null, tint = ink, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Native QS Widgets, Sliders & Media Styling
        item(key = "qsc_widgets") {
            HubSereneSectionCard(
                title = stringResource(R.string.qsc_sec_widgets),
                icon = Icons.Rounded.Widgets,
                serene = serene,
            ) {
                SleepToggleRow(
                    icon = Icons.Rounded.Widgets,
                    title = stringResource(R.string.qsc_widget_date_title),
                    subtitle = stringResource(R.string.qsc_widget_date_sub),
                    checked = showWidget,
                    serene = serene,
                ) {
                    showWidget = it
                    putSecInt(KEY_SHOW_WIDGET, if (it) 1 else 0)
                }

                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.qsc_footer_telem_label), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        0 to stringResource(R.string.state_off),
                        1 to stringResource(R.string.qsc_telem_temp),
                        2 to stringResource(R.string.qsc_telem_ram),
                        3 to stringResource(R.string.qsc_telem_both),
                    ).forEach { (m, lbl) ->
                        val sel = footerTelem == m
                        Surface(
                            onClick = { haptic(Haptic.CLICK); footerTelem = m; putSecInt(KEY_FOOTER_TELEM, m) },
                            shape = CircleShape,
                            color = if (sel) serene.tonalActive else serene.well,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = if (sel) BorderStroke(1.dp, colors.primary.copy(alpha = 0.5f)) else null,
                        ) {
                            Text(lbl, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.qsc_slider_pct_label), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        0 to stringResource(R.string.qsc_slider_pct_drag),
                        1 to stringResource(R.string.qsc_slider_pct_always),
                        2 to stringResource(R.string.qsc_slider_pct_hide),
                    ).forEach { (m, lbl) ->
                        val sel = sliderPct == m
                        Surface(
                            onClick = { haptic(Haptic.CLICK); sliderPct = m; putSecInt(KEY_SLIDER_PCT, m) },
                            shape = CircleShape,
                            color = if (sel) serene.tonalActive else serene.well,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = if (sel) BorderStroke(1.dp, colors.primary.copy(alpha = 0.5f)) else null,
                        ) {
                            Text(lbl, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.qsc_media_style_label), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        0 to stringResource(R.string.qsc_preset_default),
                        1 to stringResource(R.string.qsc_media_art),
                        2 to stringResource(R.string.qsc_media_thumb),
                        3 to stringResource(R.string.qsc_media_minimal),
                    ).forEach { (m, lbl) ->
                        val sel = mediaStyle == m
                        Surface(
                            onClick = { haptic(Haptic.CLICK); mediaStyle = m; putSecInt(KEY_MEDIA_STYLE, m) },
                            shape = CircleShape,
                            color = if (sel) serene.tonalActive else serene.well,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = if (sel) BorderStroke(1.dp, colors.primary.copy(alpha = 0.5f)) else null,
                        ) {
                            Text(lbl, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.qsc_media_bar_label), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        0 to stringResource(R.string.qsc_preset_default),
                        1 to stringResource(R.string.qsc_bar_squiggly),
                        2 to stringResource(R.string.qsc_bar_straight),
                    ).forEach { (m, lbl) ->
                        val sel = mediaBar == m
                        Surface(
                            onClick = { haptic(Haptic.CLICK); mediaBar = m; putSecInt(KEY_MEDIA_BAR, m) },
                            shape = CircleShape,
                            color = if (sel) serene.tonalActive else serene.well,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = if (sel) BorderStroke(1.dp, colors.primary.copy(alpha = 0.5f)) else null,
                        ) {
                            Text(lbl, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                        }
                    }
                }
            }
        }
    }
}
