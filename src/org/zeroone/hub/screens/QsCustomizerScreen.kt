/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.provider.Settings
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.RoundedCorner
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import org.zeroone.hub.R
import org.zeroone.hub.ui.Haptic
import org.zeroone.hub.ui.HubSerenePalette
import org.zeroone.hub.ui.HubSereneSectionCard
import org.zeroone.hub.ui.HubTopBarCircleButton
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
private const val KEY_RIM_STYLE = "zeroone_qs_cc_rim_style"
private const val KEY_MORPH_STYLE = "zeroone_qs_cc_morph_style"
private const val KEY_TILE_SPACING = "zeroone_qs_cc_tile_spacing"

private const val MOD_MEDIA = "zeroone_qs_cc_show_media"
private const val MOD_SLIDERS = "zeroone_qs_cc_show_sliders"
private const val MOD_RINGER = "zeroone_qs_cc_show_ringer"
private const val MOD_WIDE = "zeroone_qs_cc_show_wide_row"
private const val MOD_SMARTHUB = "zeroone_qs_cc_show_smarthub"

private const val TAB_STYLE = 0
private const val TAB_TILES = 1
private const val TAB_LOOK = 2
private const val TAB_CARDS = 3

private data class ColorSwatchOption(
    val code: Int,
    val color: Color?,
    val nameRes: Int,
)

private data class PreviewTileItem(
    val icon: ImageVector,
    val label: String,
)

private val PREVIEW_TILE_ITEMS = listOf(
    PreviewTileItem(Icons.Rounded.FlashlightOn, "Torch"),
    PreviewTileItem(Icons.Rounded.AirplanemodeActive, "Aeroplane"),
    PreviewTileItem(Icons.Rounded.ScreenRotation, "Auto-rotate"),
    PreviewTileItem(Icons.Rounded.Alarm, "Alarm"),
    PreviewTileItem(Icons.Rounded.Home, "Controls"),
    PreviewTileItem(Icons.Rounded.Bluetooth, "Bluetooth"),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QsCustomizerScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val haptic = rememberHaptic()
    val serene = rememberHubSerenePalette()
    val colors = MaterialTheme.colorScheme

    fun getSecInt(key: String, def: Int) =
        runCatching { Settings.Secure.getInt(cr, key, def) }.getOrDefault(def)
    fun putSecInt(key: String, value: Int) {
        runCatching { Settings.Secure.putInt(cr, key, value) }
    }

    var selectedTab by remember { mutableIntStateOf(TAB_STYLE) }
    var activePreset by remember { mutableIntStateOf(getSecInt(KEY_QS_CC_STYLE, 0)) }
    var activeRecipeId by remember { mutableStateOf("") }
    var detailsExpanded by remember { mutableStateOf(false) }

    fun readModule(key: String, defOn: Boolean): Boolean {
        val perPreset = getSecInt("$key.$activePreset", -1)
        if (perPreset == 0) return false
        if (perPreset == 1) return true
        val legacy = getSecInt(key, -1)
        return when (legacy) {
            0 -> false
            1 -> true
            else -> defOn
        }
    }
    fun writeModule(key: String, enabled: Boolean) {
        putSecInt("$key.$activePreset", if (enabled) 1 else 0)
    }

    var columns by remember {
        mutableIntStateOf(
            runCatching { Settings.System.getInt(cr, Settings.System.QS_LAYOUT_COLUMNS, 4) }
                .getOrDefault(4).coerceIn(2, 5),
        )
    }
    var tileSize by remember { mutableIntStateOf(getSecInt(KEY_TILE_SIZE, 0)) }
    var tileSpacing by remember { mutableIntStateOf(getSecInt(KEY_TILE_SPACING, 0)) }
    var labelsMode by remember { mutableIntStateOf(getSecInt(KEY_QS_CC_SHOW_LABELS, -1)) }
    var tileShape by remember { mutableIntStateOf(getSecInt(KEY_TILE_SHAPE, 0)) }
    var tileRadius by remember { mutableIntStateOf(getSecInt(KEY_TILE_RADIUS, 20).coerceIn(0, 32)) }
    var cardRadius by remember { mutableIntStateOf(getSecInt(KEY_CARD_RADIUS, -1)) }
    var opacity by remember { mutableIntStateOf(getSecInt(KEY_OPACITY, 100).coerceIn(40, 100)) }
    var rimStyle by remember { mutableIntStateOf(getSecInt(KEY_RIM_STYLE, 0)) }
    var morphStyle by remember { mutableIntStateOf(getSecInt(KEY_MORPH_STYLE, 0)) }
    var activeColor by remember { mutableIntStateOf(getSecInt(KEY_ACTIVE_COLOR, 0)) }
    var inactiveColor by remember { mutableIntStateOf(getSecInt(KEY_INACTIVE_COLOR, 0)) }
    var sliderPct by remember { mutableIntStateOf(getSecInt(KEY_SLIDER_PCT, 0)) }
    var mediaStyle by remember { mutableIntStateOf(getSecInt(KEY_MEDIA_STYLE, 0)) }
    var mediaBar by remember { mutableIntStateOf(getSecInt(KEY_MEDIA_BAR, 0)) }
    var widgetMode by remember { mutableIntStateOf(getSecInt(KEY_SHOW_WIDGET, 0).coerceIn(0, 3)) }
    var footerTelem by remember { mutableIntStateOf(getSecInt(KEY_FOOTER_TELEM, 0)) }

    var modMedia by remember(activePreset) { mutableStateOf(readModule(MOD_MEDIA, activePreset != 10)) }
    var modSliders by remember(activePreset) { mutableStateOf(readModule(MOD_SLIDERS, true)) }
    var modRinger by remember(activePreset) { mutableStateOf(readModule(MOD_RINGER, activePreset in setOf(1, 2, 5, 8, 9, 11))) }
    var modWide by remember(activePreset) { mutableStateOf(readModule(MOD_WIDE, activePreset in setOf(1, 2, 5))) }
    var modSmartHub by remember(activePreset) { mutableStateOf(readModule(MOD_SMARTHUB, activePreset in setOf(3, 6))) }

    // Interactive preview toggles so user can tap tiles & hero pills to feel active/morph live
    var pvWifiOn by remember { mutableStateOf(true) }
    var pvDataOn by remember { mutableStateOf(false) }
    val pvTileStates = remember { mutableStateListOf(true, false, true, false, false, true) }

    val activeSwatches = remember(colors) {
        listOf(
            ColorSwatchOption(0, null, R.string.qsc_color_preset),
            ColorSwatchOption(1, colors.primary, R.string.qsc_color_monet_primary),
            ColorSwatchOption(2, colors.tertiary, R.string.qsc_color_monet_tertiary),
            ColorSwatchOption(0xFF0A84FF.toInt(), Color(0xFF0A84FF), R.string.qsc_color_blue),
            ColorSwatchOption(0xFF34C759.toInt(), Color(0xFF34C759), R.string.qsc_color_emerald),
            ColorSwatchOption(0xFFAF52DE.toInt(), Color(0xFFAF52DE), R.string.qsc_color_violet),
            ColorSwatchOption(0xFFFF453A.toInt(), Color(0xFFFF453A), R.string.qsc_color_coral),
            ColorSwatchOption(0xFFFF9F0A.toInt(), Color(0xFFFF9F0A), R.string.qsc_color_amber),
            ColorSwatchOption(0xFFF5F7FA.toInt(), Color(0xFFF5F7FA), R.string.qsc_color_white),
        )
    }
    val inactiveSwatches = remember(colors) {
        listOf(
            ColorSwatchOption(0, null, R.string.qsc_color_preset),
            ColorSwatchOption(1, colors.surfaceContainerHigh, R.string.qsc_color_monet_surface),
            ColorSwatchOption(0x6614161E.toInt(), Color(0xFF1A1D28), R.string.qsc_color_obsidian),
            ColorSwatchOption(0x88242938.toInt(), Color(0xFF2B3144), R.string.qsc_color_slate),
            ColorSwatchOption(0x88162926.toInt(), Color(0xFF1B332F), R.string.qsc_color_forest),
            ColorSwatchOption(0x882D1E30.toInt(), Color(0xFF36243A), R.string.qsc_color_plum),
            ColorSwatchOption(0xCCEEF2F8.toInt(), Color(0xFFE6ECF5), R.string.qsc_color_porcelain),
        )
    }

    val presetTitle = stringResource(zeroOneCcPresetTitleRes(activePreset))
    val presetMeta = remember(activePreset) {
        ZEROONE_CC_PRESETS.firstOrNull { it.id == activePreset } ?: ZEROONE_CC_PRESETS.first()
    }

    fun applyRecipe(
        id: String,
        cols: Int, sz: Int, sp: Int, lbl: Int, sh: Int, tr: Int, crDp: Int,
        op: Int, rim: Int, morph: Int, actCol: Int, inactCol: Int,
        sPct: Int, mStyle: Int, mBar: Int, wid: Int, fTelem: Int,
    ) {
        haptic(Haptic.CLICK)
        activeRecipeId = id
        if (activePreset == 0) {
            activePreset = 10
            putSecInt(KEY_QS_CC_STYLE, 10)
        }
        columns = cols
        runCatching { Settings.System.putInt(cr, Settings.System.QS_LAYOUT_COLUMNS, cols) }
        tileSize = sz; putSecInt(KEY_TILE_SIZE, sz)
        tileSpacing = sp; putSecInt(KEY_TILE_SPACING, sp)
        labelsMode = lbl; putSecInt(KEY_QS_CC_SHOW_LABELS, lbl)
        tileShape = sh; putSecInt(KEY_TILE_SHAPE, sh)
        tileRadius = tr; putSecInt(KEY_TILE_RADIUS, tr)
        cardRadius = crDp; putSecInt(KEY_CARD_RADIUS, crDp)
        opacity = op; putSecInt(KEY_OPACITY, op)
        rimStyle = rim; putSecInt(KEY_RIM_STYLE, rim)
        morphStyle = morph; putSecInt(KEY_MORPH_STYLE, morph)
        activeColor = actCol; putSecInt(KEY_ACTIVE_COLOR, actCol)
        inactiveColor = inactCol; putSecInt(KEY_INACTIVE_COLOR, inactCol)
        sliderPct = sPct; putSecInt(KEY_SLIDER_PCT, sPct)
        mediaStyle = mStyle; putSecInt(KEY_MEDIA_STYLE, mStyle)
        mediaBar = mBar; putSecInt(KEY_MEDIA_BAR, mBar)
        widgetMode = wid; putSecInt(KEY_SHOW_WIDGET, wid)
        footerTelem = fTelem; putSecInt(KEY_FOOTER_TELEM, fTelem)
    }

    fun resetAll() {
        haptic(Haptic.CLICK)
        activeRecipeId = ""
        columns = 4
        runCatching { Settings.System.putInt(cr, Settings.System.QS_LAYOUT_COLUMNS, 4) }
        tileSize = 0; tileSpacing = 0; labelsMode = -1
        tileShape = 0; tileRadius = 20; cardRadius = -1
        opacity = 100; rimStyle = 0; morphStyle = 0
        activeColor = 0; inactiveColor = 0
        sliderPct = 0; mediaStyle = 0; mediaBar = 0
        widgetMode = 0; footerTelem = 0
        listOf(
            KEY_TILE_SIZE to 0, KEY_TILE_SPACING to 0, KEY_QS_CC_SHOW_LABELS to -1,
            KEY_TILE_SHAPE to 0, KEY_TILE_RADIUS to 20, KEY_CARD_RADIUS to -1,
            KEY_OPACITY to 100, KEY_RIM_STYLE to 0, KEY_MORPH_STYLE to 0,
            KEY_ACTIVE_COLOR to 0, KEY_INACTIVE_COLOR to 0,
            KEY_SLIDER_PCT to 0, KEY_MEDIA_STYLE to 0, KEY_MEDIA_BAR to 0,
            KEY_SHOW_WIDGET to 0, KEY_FOOTER_TELEM to 0,
        ).forEach { (k, v) -> putSecInt(k, v) }
        listOf(MOD_MEDIA, MOD_SLIDERS, MOD_RINGER, MOD_WIDE, MOD_SMARTHUB).forEach { k ->
            runCatching { Settings.Secure.putString(cr, "$k.$activePreset", null) }
        }
        modMedia = activePreset != 10
        modSliders = true
        modRinger = activePreset in setOf(1, 2, 5, 8, 9, 11)
        modWide = activePreset in setOf(1, 2, 5)
        modSmartHub = activePreset in setOf(3, 6)
        Toast.makeText(context, R.string.qsc_reset, Toast.LENGTH_SHORT).show()
    }

    // Preview derived tokens
    val previewCardRadius = if (cardRadius in 4..36) cardRadius.dp else 20.dp
    val previewActiveBg = when (activeColor) {
        0 -> when (activePreset) {
            1, 2, 3, 4, 11 -> Color(0xFFF5F7FC)
            9 -> Color(0xFF3E4147)
            else -> colors.primary
        }
        1 -> colors.primary
        2 -> colors.tertiary
        else -> Color(activeColor)
    }
    val previewActiveInk = when {
        activeColor == 0 && activePreset in setOf(1, 2, 3, 4, 11) -> Color(0xFF0A84FF)
        0.299f * previewActiveBg.red + 0.587f * previewActiveBg.green + 0.114f * previewActiveBg.blue > 0.56f -> Color(0xFF12141A)
        else -> Color.White
    }
    val previewInactiveBase = when (inactiveColor) {
        0 -> if (rimStyle == 1) Color(0x9E2B3242) else Color(0x78252C3A)
        1 -> colors.surfaceContainerHigh
        else -> Color(inactiveColor)
    }
    val previewInactiveBg = previewInactiveBase.copy(
        alpha = (previewInactiveBase.alpha * (opacity / 100f)).coerceIn(0.22f, 1f),
    )
    val previewInactiveInk = if (
        inactiveColor == 0xCCEEF2F8.toInt()
    ) Color(0xFF141824) else Color(0xFFF2F5FC)

    val previewBorderColor: Color? = when (rimStyle) {
        1 -> null
        2 -> Color.White.copy(alpha = 0.34f)
        3 -> previewActiveBg.copy(alpha = 0.78f)
        else -> if (activePreset in setOf(1, 2, 4, 6, 10, 11)) Color.White.copy(alpha = 0.22f) else null
    }
    val effectiveShowLabels = when (labelsMode) {
        0 -> false
        1 -> true
        else -> presetMeta.defaultShowLabels
    }

    Scaffold(
        containerColor = serene.canvas,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // 1. Compact Studio Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    HubTopBarCircleButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.navigate_up),
                        onClick = onBack,
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.qsc_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(R.string.qsc_editing_preset, presetTitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Surface(
                    onClick = { resetAll() },
                    shape = CircleShape,
                    color = serene.well,
                    contentColor = colors.onSurface,
                    border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.45f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Rounded.RestartAlt, null, modifier = Modifier.size(14.dp))
                        Text(
                            text = stringResource(R.string.qsc_reset),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            // 2. PINNED LIVE PREVIEW (Always stays visible while switching tabs & tweaking controls)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                Color(0xFF1D2438),
                                Color(0xFF121623),
                            ),
                        ),
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(24.dp))
                    .padding(12.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Header row: Active preset chip + interactive hint
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            onClick = { haptic(Haptic.CLICK); selectedTab = TAB_STYLE },
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.11f),
                            contentColor = Color.White,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Rounded.DashboardCustomize, null, tint = colors.primary, modifier = Modifier.size(12.dp))
                                Text(presetTitle, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Text(
                            text = stringResource(R.string.qsc_tap_to_test),
                            fontSize = 10.sp,
                            color = Color.White.copy(alpha = 0.58f),
                        )
                    }

                    // Optional Glance Widget strip
                    if (widgetMode > 0) {
                        val (wTitle, wSub, wPill) = when (widgetMode) {
                            2 -> Triple("Team Sync", "Tue 09:00", "⏰ 06:30")
                            3 -> Triple("Wi-Fi · fakhrads", "866 Mbps · 5 GHz", "193 GB")
                            else -> Triple("⚡ Charging · +44W", "4.21V · Up 14h", "33.4°C · 5.4G")
                        }
                        val wShape = RoundedCornerShape(previewCardRadius.coerceAtMost(20.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(wShape)
                                .background(previewInactiveBg)
                                .then(
                                    if (previewBorderColor != null) Modifier.border(0.9.dp, previewBorderColor, wShape)
                                    else Modifier,
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                                Text(wTitle, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = previewInactiveInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(wSub, fontSize = 9.sp, color = previewInactiveInk.copy(alpha = 0.7f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(previewActiveBg.copy(alpha = 0.24f))
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                            ) {
                                Text(wPill, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1)
                            }
                        }
                    }

                    // 2 Interactive Hero Connectivity Pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val hShape = RoundedCornerShape(previewCardRadius)
                        listOf(
                            Triple(Icons.Rounded.Wifi, "Wi-Fi", pvWifiOn) to { pvWifiOn = !pvWifiOn },
                            Triple(Icons.Rounded.SignalCellularAlt, "Mobile data", pvDataOn) to { pvDataOn = !pvDataOn },
                        ).forEach { (item, onToggle) ->
                            val (ic, title, isOn) = item
                            val bg by animateColorAsState(if (isOn) previewActiveBg else previewInactiveBg, tween(160), label = "pvHeroBg")
                            val ink = if (isOn) previewActiveInk else previewInactiveInk
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(hShape)
                                    .background(bg)
                                    .then(
                                        if (previewBorderColor != null) Modifier.border(0.9.dp, previewBorderColor, hShape)
                                        else Modifier,
                                    )
                                    .clickable { haptic(Haptic.CLICK); onToggle() }
                                    .padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                Icon(ic, null, tint = ink, modifier = Modifier.size(16.dp))
                                Text(title, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }

                    // Compact Bento preview (Media + Slider)
                    if (modMedia || modSliders) {
                        val bentoShape = RoundedCornerShape(previewCardRadius.coerceAtMost(18.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (modMedia) {
                                Box(
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .height(34.dp)
                                        .clip(bentoShape)
                                        .background(
                                            if (mediaStyle == 0 || mediaStyle == 1) Color(0xAA293B6B)
                                            else previewInactiveBg,
                                        )
                                        .then(
                                            if (previewBorderColor != null) Modifier.border(0.9.dp, previewBorderColor, bentoShape)
                                            else Modifier,
                                        )
                                        .padding(horizontal = 9.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            if (mediaStyle == 2) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(20.dp)
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(previewActiveBg.copy(alpha = 0.35f)),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Icon(Icons.Rounded.MusicNote, null, tint = Color.White, modifier = Modifier.size(12.dp))
                                                }
                                            } else {
                                                Icon(Icons.Rounded.MusicNote, null, tint = Color.White, modifier = Modifier.size(13.dp))
                                            }
                                            Text(
                                                text = "Now Playing",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                    }
                                    // Mini progress bar
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .fillMaxWidth(0.62f)
                                            .height(2.dp)
                                            .clip(CircleShape)
                                            .background(previewActiveBg),
                                    )
                                }
                            }
                            if (modSliders) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp)
                                        .clip(bentoShape)
                                        .background(previewInactiveBg)
                                        .then(
                                            if (previewBorderColor != null) Modifier.border(0.9.dp, previewBorderColor, bentoShape)
                                            else Modifier,
                                        )
                                        .padding(3.dp),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth(0.68f)
                                            .height(28.dp)
                                            .clip(RoundedCornerShape((previewCardRadius - 3.dp).coerceAtLeast(8.dp)))
                                            .background(previewActiveBg)
                                            .padding(horizontal = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Icon(Icons.Rounded.BrightnessHigh, null, tint = previewActiveInk, modifier = Modifier.size(13.dp))
                                        if (sliderPct == 1) {
                                            Text("68%", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = previewActiveInk)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Interactive Tile Row Preview (exact columns, shape, in-pill, morph, spacing, labels)
                    val isPill = tileShape == 2
                    val previewInPill = effectiveShowLabels && ((isPill && columns <= 3) || columns <= 2)
                    val tileH = when (tileSize) {
                        1 -> if (previewInPill) 32.dp else if (isPill) 28.dp else 34.dp
                        2 -> if (previewInPill) 38.dp else if (isPill) 34.dp else 44.dp
                        else -> if (previewInPill) 35.dp else if (isPill) 31.dp else 38.dp
                    }
                    val previewGap = when (tileSpacing) {
                        1 -> 5.dp
                        2 -> 11.dp
                        else -> 8.dp
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(previewGap),
                    ) {
                        repeat(columns) { idx ->
                            val tileItem = PREVIEW_TILE_ITEMS[idx % PREVIEW_TILE_ITEMS.size]
                            val isActive = pvTileStates[idx % pvTileStates.size]
                            val baseCorner = when (tileShape) {
                                1, 2 -> tileH / 2f
                                3 -> 13.dp
                                4 -> 8.dp
                                5 -> (tileRadius * 0.65f).dp.coerceAtMost(tileH / 2f)
                                else -> if (activePreset in setOf(5, 8, 10)) 13.dp else tileH / 2f
                            }
                            val targetCorner = if (morphStyle == 1 && !isPill) {
                                if (isActive) 11.dp else tileH / 2f
                            } else {
                                baseCorner
                            }
                            val animatedCorner by animateDpAsState(
                                targetValue = targetCorner,
                                animationSpec = spring(dampingRatio = 0.68f, stiffness = 420f),
                                label = "pvTileCorner",
                            )
                            val tileBg by animateColorAsState(
                                targetValue = if (isActive) previewActiveBg else previewInactiveBg,
                                animationSpec = tween(160),
                                label = "pvTileBg",
                            )
                            val tileInk = if (isActive) previewActiveInk else previewInactiveInk
                            val shape = RoundedCornerShape(animatedCorner)

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        haptic(Haptic.CLICK)
                                        val i = idx % pvTileStates.size
                                        pvTileStates[i] = !pvTileStates[i]
                                    },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Box(
                                    modifier = (
                                        if (previewInPill || columns <= 2) Modifier.fillMaxWidth().height(tileH)
                                        else if (isPill) Modifier.width(tileH * 1.42f).height(tileH)
                                        else Modifier.size(tileH)
                                    )
                                        .clip(shape)
                                        .background(tileBg)
                                        .then(
                                            if (previewBorderColor != null) Modifier.border(0.9.dp, previewBorderColor, shape)
                                            else Modifier,
                                        ),
                                    contentAlignment = if (previewInPill) Alignment.CenterStart else Alignment.Center,
                                ) {
                                    if (previewInPill) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            Icon(tileItem.icon, null, tint = tileInk, modifier = Modifier.size(14.dp))
                                            Text(
                                                text = tileItem.label,
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = tileInk,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    } else {
                                        Icon(tileItem.icon, null, tint = tileInk, modifier = Modifier.size(16.dp))
                                    }
                                }
                                if (effectiveShowLabels && !previewInPill) {
                                    Text(
                                        text = tileItem.label,
                                        fontSize = 9.sp,
                                        color = Color.White.copy(alpha = 0.80f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    }

                    // Mini Footer telemetry + pager dots
                    if (footerTelem > 0) {
                        val telemLabel = when (footerTelem) {
                            1 -> "33.4°C"
                            2 -> "5.4 GB"
                            else -> "33.4°C · 5.4 GB"
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.11f))
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                            ) {
                                Text(telemLabel, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.85f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(Modifier.size(width = 12.dp, height = 4.dp).clip(CircleShape).background(previewActiveBg))
                                Box(Modifier.size(4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.30f)))
                            }
                            Text("Edit", fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.72f))
                        }
                    }
                }
            }

            // 3. 4 Segmented Pill Tabs (Style / Tiles / Look / Cards)
            Surface(
                shape = CircleShape,
                color = serene.card,
                border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf(
                        TAB_STYLE to stringResource(R.string.qsc_tab_style),
                        TAB_TILES to stringResource(R.string.qsc_tab_tiles),
                        TAB_LOOK to stringResource(R.string.qsc_tab_look),
                        TAB_CARDS to stringResource(R.string.qsc_tab_cards),
                    ).forEach { (tabId, label) ->
                        val selected = selectedTab == tabId
                        Surface(
                            onClick = { haptic(Haptic.CLICK); selectedTab = tabId },
                            shape = CircleShape,
                            color = if (selected) colors.primary else Color.Transparent,
                            contentColor = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            // 4. Focused Tab Content (Short & Clean — Preview stays pinned above!)
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (activePreset == 0) {
                    item(key = "qsc_default_warn") {
                        HubSereneSectionCard(
                            title = stringResource(R.string.qsc_default_warn_title),
                            icon = Icons.Rounded.AutoAwesome,
                            serene = serene,
                        ) {
                            Text(
                                text = stringResource(R.string.qsc_default_warn_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    haptic(Haptic.CLICK)
                                    activePreset = 10
                                    putSecInt(KEY_QS_CC_STYLE, 10)
                                },
                                shape = CircleShape,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(stringResource(R.string.qsc_enable_cc_btn))
                            }
                        }
                    }
                }

                when (selectedTab) {
                    TAB_STYLE -> {
                        // Base Control Center Style switcher right inside Studio
                        item(key = "tab_style_presets") {
                            HubSereneSectionCard(
                                title = stringResource(R.string.qsc_base_preset_title),
                                icon = Icons.Rounded.DashboardCustomize,
                                serene = serene,
                            ) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(ZEROONE_CC_PRESETS, key = { it.id }) { preset ->
                                        val sel = activePreset == preset.id
                                        StudioChip(
                                            label = stringResource(preset.titleRes),
                                            selected = sel,
                                            serene = serene,
                                        ) {
                                            haptic(Haptic.CLICK)
                                            activePreset = preset.id
                                            putSecInt(KEY_QS_CC_STYLE, preset.id)
                                        }
                                    }
                                }
                            }
                        }

                        // One-Tap Quick Looks (2x2 descriptive recipe cards)
                        item(key = "tab_style_recipes") {
                            HubSereneSectionCard(
                                title = stringResource(R.string.qsc_quick_looks_title),
                                icon = Icons.Rounded.AutoAwesome,
                                serene = serene,
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        RecipeCard(
                                            title = stringResource(R.string.qsc_recipe_crystal),
                                            desc = stringResource(R.string.qsc_recipe_crystal_desc),
                                            selected = activeRecipeId == "crystal",
                                            serene = serene,
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            applyRecipe("crystal", 4, 0, 0, -1, 3, 20, 24, 65, 2, 0, 0, 0, 1, 2, 0, 1, 1)
                                        }
                                        RecipeCard(
                                            title = stringResource(R.string.qsc_recipe_capsule),
                                            desc = stringResource(R.string.qsc_recipe_capsule_desc),
                                            selected = activeRecipeId == "capsule",
                                            serene = serene,
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            applyRecipe("capsule", 3, 0, 0, 1, 2, 24, 24, 85, 1, 0, 0, 0, 0, 3, 2, 0, 0)
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        RecipeCard(
                                            title = stringResource(R.string.qsc_recipe_compact),
                                            desc = stringResource(R.string.qsc_recipe_compact_desc),
                                            selected = activeRecipeId == "compact",
                                            serene = serene,
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            applyRecipe("compact", 5, 1, 1, 0, 4, 12, 16, 85, 2, 0, 0, 0, 1, 2, 2, 0, 3)
                                        }
                                        RecipeCard(
                                            title = stringResource(R.string.qsc_recipe_monet),
                                            desc = stringResource(R.string.qsc_recipe_monet_desc),
                                            selected = activeRecipeId == "monet",
                                            serene = serene,
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            applyRecipe("monet", 4, 2, 0, 1, 1, 20, 26, 90, 3, 1, 1, 1, 0, 1, 1, 1, 3)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    TAB_TILES -> {
                        item(key = "tab_tiles_grid") {
                            HubSereneSectionCard(
                                title = stringResource(R.string.qsc_cols_labels_title),
                                icon = Icons.Rounded.GridView,
                                serene = serene,
                            ) {
                                Text(stringResource(R.string.qsc_columns_label), style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                                Spacer(Modifier.height(6.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(2, 3, 4, 5).forEach { col ->
                                        StudioChip(
                                            label = stringResource(R.string.qsc_columns_chip, col),
                                            selected = columns == col,
                                            serene = serene,
                                        ) {
                                            haptic(Haptic.CLICK)
                                            activeRecipeId = ""
                                            columns = col
                                            runCatching { Settings.System.putInt(cr, Settings.System.QS_LAYOUT_COLUMNS, col) }
                                        }
                                    }
                                }

                                Spacer(Modifier.height(12.dp))
                                Text(stringResource(R.string.zeroone_qs_cc_labels_title), style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                                Spacer(Modifier.height(6.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(
                                        -1 to stringResource(R.string.qsc_preset_default),
                                        1 to stringResource(R.string.qsc_labels_show),
                                        0 to stringResource(R.string.qsc_labels_hide),
                                    ).forEach { (m, lbl) ->
                                        StudioChip(label = lbl, selected = labelsMode == m, serene = serene) {
                                            haptic(Haptic.CLICK); activeRecipeId = ""
                                            labelsMode = m; putSecInt(KEY_QS_CC_SHOW_LABELS, m)
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "tab_tiles_shape") {
                            HubSereneSectionCard(
                                title = stringResource(R.string.qsc_sec_shape),
                                icon = Icons.Rounded.RoundedCorner,
                                serene = serene,
                            ) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(
                                        0 to stringResource(R.string.qsc_preset_default),
                                        1 to stringResource(R.string.qsc_shape_circle),
                                        2 to stringResource(R.string.qsc_shape_pill),
                                        3 to stringResource(R.string.qsc_shape_squircle),
                                        4 to stringResource(R.string.qsc_shape_square),
                                        5 to stringResource(R.string.qsc_shape_custom),
                                    ).forEach { (id, lbl) ->
                                        StudioChip(label = lbl, selected = tileShape == id, serene = serene) {
                                            haptic(Haptic.CLICK); activeRecipeId = ""
                                            tileShape = id; putSecInt(KEY_TILE_SHAPE, id)
                                        }
                                    }
                                }

                                AnimatedVisibility(visible = tileShape == 5) {
                                    Column(modifier = Modifier.padding(top = 10.dp)) {
                                        Text(stringResource(R.string.qsc_tile_radius, tileRadius), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                        Slider(
                                            value = tileRadius.toFloat(),
                                            onValueChange = {
                                                activeRecipeId = ""
                                                tileRadius = it.roundToInt().coerceIn(0, 32)
                                                putSecInt(KEY_TILE_RADIUS, tileRadius)
                                            },
                                            valueRange = 0f..32f,
                                        )
                                    }
                                }

                                AnimatedVisibility(visible = tileShape != 2) {
                                    Box(modifier = Modifier.padding(top = 10.dp)) {
                                        SleepToggleRow(
                                            icon = Icons.Rounded.AutoAwesome,
                                            title = stringResource(R.string.qsc_morph_title),
                                            subtitle = stringResource(R.string.qsc_morph_sub),
                                            checked = morphStyle == 1,
                                            serene = serene,
                                        ) {
                                            activeRecipeId = ""
                                            morphStyle = if (it) 1 else 0
                                            putSecInt(KEY_MORPH_STYLE, morphStyle)
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "tab_tiles_size") {
                            HubSereneSectionCard(
                                title = stringResource(R.string.qsc_size_density_title),
                                icon = Icons.Rounded.Tune,
                                serene = serene,
                            ) {
                                Text(stringResource(R.string.qsc_size_label), style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                                Spacer(Modifier.height(6.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(
                                        1 to stringResource(R.string.qsc_size_compact),
                                        0 to stringResource(R.string.qsc_size_balanced),
                                        2 to stringResource(R.string.qsc_size_large),
                                    ).forEach { (sz, lbl) ->
                                        StudioChip(label = lbl, selected = tileSize == sz, serene = serene) {
                                            haptic(Haptic.CLICK); activeRecipeId = ""
                                            tileSize = sz; putSecInt(KEY_TILE_SIZE, sz)
                                        }
                                    }
                                }

                                Spacer(Modifier.height(12.dp))
                                Text(stringResource(R.string.qsc_spacing_label), style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                                Spacer(Modifier.height(6.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(
                                        1 to stringResource(R.string.qsc_spacing_tight),
                                        0 to stringResource(R.string.qsc_spacing_normal),
                                        2 to stringResource(R.string.qsc_spacing_spacious),
                                    ).forEach { (sp, lbl) ->
                                        StudioChip(label = lbl, selected = tileSpacing == sp, serene = serene) {
                                            haptic(Haptic.CLICK); activeRecipeId = ""
                                            tileSpacing = sp; putSecInt(KEY_TILE_SPACING, sp)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    TAB_LOOK -> {
                        item(key = "tab_look_colors") {
                            val activeName = stringResource(
                                activeSwatches.firstOrNull { it.code == activeColor }?.nameRes ?: R.string.qsc_color_preset,
                            )
                            val inactiveName = stringResource(
                                inactiveSwatches.firstOrNull { it.code == inactiveColor }?.nameRes ?: R.string.qsc_color_preset,
                            )
                            HubSereneSectionCard(
                                title = stringResource(R.string.qsc_sec_colors),
                                icon = Icons.Rounded.Palette,
                                serene = serene,
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(stringResource(R.string.qsc_active_color), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                    Text(activeName, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = colors.primary)
                                }
                                Spacer(Modifier.height(8.dp))
                                SwatchRow(
                                    swatches = activeSwatches,
                                    selectedCode = activeColor,
                                    serene = serene,
                                ) { code ->
                                    haptic(Haptic.CLICK); activeRecipeId = ""
                                    activeColor = code; putSecInt(KEY_ACTIVE_COLOR, code)
                                }

                                Spacer(Modifier.height(14.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(stringResource(R.string.qsc_inactive_color), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                    Text(inactiveName, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = colors.primary)
                                }
                                Spacer(Modifier.height(8.dp))
                                SwatchRow(
                                    swatches = inactiveSwatches,
                                    selectedCode = inactiveColor,
                                    serene = serene,
                                ) { code ->
                                    haptic(Haptic.CLICK); activeRecipeId = ""
                                    inactiveColor = code; putSecInt(KEY_INACTIVE_COLOR, code)
                                }
                            }
                        }

                        item(key = "tab_look_glass") {
                            HubSereneSectionCard(
                                title = stringResource(R.string.qsc_glass_borders_title),
                                icon = Icons.Rounded.RoundedCorner,
                                serene = serene,
                            ) {
                                Text(stringResource(R.string.qsc_rim_label), style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                                Spacer(Modifier.height(6.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(
                                        0 to stringResource(R.string.qsc_preset_default),
                                        1 to stringResource(R.string.qsc_rim_none),
                                        2 to stringResource(R.string.qsc_rim_glass),
                                        3 to stringResource(R.string.qsc_rim_glow),
                                    ).forEach { (r, lbl) ->
                                        StudioChip(label = lbl, selected = rimStyle == r, serene = serene) {
                                            haptic(Haptic.CLICK); activeRecipeId = ""
                                            rimStyle = r; putSecInt(KEY_RIM_STYLE, r)
                                        }
                                    }
                                }

                                Spacer(Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = if (cardRadius < 0) stringResource(R.string.qsc_card_radius_auto)
                                        else stringResource(R.string.qsc_card_radius, cardRadius),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    StudioChip(
                                        label = stringResource(R.string.qsc_card_auto_chip),
                                        selected = cardRadius < 0,
                                        serene = serene,
                                    ) {
                                        haptic(Haptic.CLICK); activeRecipeId = ""
                                        cardRadius = -1; putSecInt(KEY_CARD_RADIUS, -1)
                                    }
                                }
                                Slider(
                                    value = (if (cardRadius < 0) 22 else cardRadius).toFloat(),
                                    onValueChange = {
                                        activeRecipeId = ""
                                        cardRadius = it.roundToInt().coerceIn(8, 32)
                                        putSecInt(KEY_CARD_RADIUS, cardRadius)
                                    },
                                    valueRange = 8f..32f,
                                )

                                Spacer(Modifier.height(4.dp))
                                Text(stringResource(R.string.qsc_opacity, opacity), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                Slider(
                                    value = opacity.toFloat(),
                                    onValueChange = {
                                        activeRecipeId = ""
                                        opacity = ((it / 5f).roundToInt() * 5).coerceIn(40, 100)
                                        putSecInt(KEY_OPACITY, opacity)
                                    },
                                    valueRange = 40f..100f,
                                )
                            }
                        }
                    }

                    TAB_CARDS -> {
                        item(key = "tab_cards_widget") {
                            HubSereneSectionCard(
                                title = stringResource(R.string.qsc_widget_date_title),
                                icon = Icons.Rounded.Widgets,
                                serene = serene,
                            ) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(
                                        0 to stringResource(R.string.state_off),
                                        1 to stringResource(R.string.qsc_widget_mode_power),
                                        2 to stringResource(R.string.qsc_widget_mode_agenda),
                                        3 to stringResource(R.string.qsc_widget_mode_net),
                                    ).forEach { (m, lbl) ->
                                        StudioChip(label = lbl, selected = widgetMode == m, serene = serene) {
                                            haptic(Haptic.CLICK); widgetMode = m; putSecInt(KEY_SHOW_WIDGET, m)
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "tab_cards_modules") {
                            HubSereneSectionCard(
                                title = stringResource(R.string.qsc_modules_title),
                                icon = Icons.Rounded.ViewAgenda,
                                serene = serene,
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SleepToggleRow(
                                        icon = Icons.Rounded.MusicNote,
                                        title = stringResource(R.string.qsc_mod_media),
                                        subtitle = stringResource(R.string.qsc_mod_media_sub),
                                        checked = modMedia,
                                        serene = serene,
                                    ) { modMedia = it; writeModule(MOD_MEDIA, it) }
                                    SleepToggleRow(
                                        icon = Icons.Rounded.Tune,
                                        title = stringResource(R.string.qsc_mod_sliders),
                                        subtitle = stringResource(R.string.qsc_mod_sliders_sub),
                                        checked = modSliders,
                                        serene = serene,
                                    ) { modSliders = it; writeModule(MOD_SLIDERS, it) }
                                    SleepToggleRow(
                                        icon = Icons.Rounded.NotificationsActive,
                                        title = stringResource(R.string.qsc_mod_ringer),
                                        subtitle = stringResource(R.string.qsc_mod_ringer_sub),
                                        checked = modRinger,
                                        serene = serene,
                                    ) { modRinger = it; writeModule(MOD_RINGER, it) }
                                    SleepToggleRow(
                                        icon = Icons.Rounded.ViewAgenda,
                                        title = stringResource(R.string.qsc_mod_wide),
                                        subtitle = stringResource(R.string.qsc_mod_wide_sub),
                                        checked = modWide,
                                        serene = serene,
                                    ) { modWide = it; writeModule(MOD_WIDE, it) }
                                    SleepToggleRow(
                                        icon = Icons.Rounded.Devices,
                                        title = stringResource(R.string.qsc_mod_smarthub),
                                        subtitle = stringResource(R.string.qsc_mod_smarthub_sub),
                                        checked = modSmartHub,
                                        serene = serene,
                                    ) { modSmartHub = it; writeModule(MOD_SMARTHUB, it) }
                                }
                            }
                        }

                        // Collapsible Media / Slider / Footer details
                        item(key = "tab_cards_details") {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = serene.card,
                                contentColor = colors.onSurface,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { haptic(Haptic.CLICK); detailsExpanded = !detailsExpanded },
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = stringResource(R.string.qsc_more_details),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Icon(
                                            imageVector = if (detailsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                            contentDescription = null,
                                            tint = colors.onSurfaceVariant,
                                        )
                                    }

                                    AnimatedVisibility(visible = detailsExpanded) {
                                        Column(
                                            modifier = Modifier.padding(top = 12.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(stringResource(R.string.qsc_media_style_label), style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    listOf(
                                                        0 to stringResource(R.string.qsc_preset_default),
                                                        1 to stringResource(R.string.qsc_media_art),
                                                        2 to stringResource(R.string.qsc_media_thumb),
                                                        3 to stringResource(R.string.qsc_media_minimal),
                                                    ).forEach { (m, lbl) ->
                                                        StudioChip(label = lbl, selected = mediaStyle == m, serene = serene) {
                                                            haptic(Haptic.CLICK); mediaStyle = m; putSecInt(KEY_MEDIA_STYLE, m)
                                                        }
                                                    }
                                                }
                                            }
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(stringResource(R.string.qsc_media_bar_label), style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    listOf(
                                                        0 to stringResource(R.string.qsc_preset_default),
                                                        1 to stringResource(R.string.qsc_bar_squiggly),
                                                        2 to stringResource(R.string.qsc_bar_straight),
                                                    ).forEach { (m, lbl) ->
                                                        StudioChip(label = lbl, selected = mediaBar == m, serene = serene) {
                                                            haptic(Haptic.CLICK); mediaBar = m; putSecInt(KEY_MEDIA_BAR, m)
                                                        }
                                                    }
                                                }
                                            }
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(stringResource(R.string.qsc_slider_pct_label), style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    listOf(
                                                        0 to stringResource(R.string.qsc_slider_pct_drag),
                                                        1 to stringResource(R.string.qsc_slider_pct_always),
                                                        2 to stringResource(R.string.qsc_slider_pct_hide),
                                                    ).forEach { (m, lbl) ->
                                                        StudioChip(label = lbl, selected = sliderPct == m, serene = serene) {
                                                            haptic(Haptic.CLICK); sliderPct = m; putSecInt(KEY_SLIDER_PCT, m)
                                                        }
                                                    }
                                                }
                                            }
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(stringResource(R.string.qsc_footer_telem_label), style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    listOf(
                                                        0 to stringResource(R.string.state_off),
                                                        1 to stringResource(R.string.qsc_telem_temp),
                                                        2 to stringResource(R.string.qsc_telem_ram),
                                                        3 to stringResource(R.string.qsc_telem_both),
                                                    ).forEach { (m, lbl) ->
                                                        StudioChip(label = lbl, selected = footerTelem == m, serene = serene) {
                                                            haptic(Haptic.CLICK); footerTelem = m; putSecInt(KEY_FOOTER_TELEM, m)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioChip(
    label: String,
    selected: Boolean,
    serene: HubSerenePalette,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) serene.tonalActive else serene.well,
        contentColor = colors.onSurface,
        border = if (selected) BorderStroke(1.dp, colors.primary.copy(alpha = 0.55f)) else null,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
        )
    }
}

@Composable
private fun RecipeCard(
    title: String,
    desc: String,
    selected: Boolean,
    serene: HubSerenePalette,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) serene.tonalActive else serene.well,
        contentColor = colors.onSurface,
        border = if (selected) BorderStroke(1.2.dp, colors.primary.copy(alpha = 0.65f)) else null,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = desc,
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
                maxLines = 2,
                lineHeight = 14.sp,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SwatchRow(
    swatches: List<ColorSwatchOption>,
    selectedCode: Int,
    serene: HubSerenePalette,
    onSelect: (Int) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        swatches.forEach { sw ->
            val sel = selectedCode == sw.code
            Surface(
                onClick = { onSelect(sw.code) },
                shape = CircleShape,
                color = sw.color ?: serene.well,
                contentColor = colors.onSurface,
                border = if (sel) BorderStroke(2.dp, colors.primary) else BorderStroke(1.dp, colors.outlineVariant),
            ) {
                Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                    if (sw.color == null) {
                        Text("A", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    } else if (sel) {
                        val ink = if (0.299f * sw.color.red + 0.587f * sw.color.green + 0.114f * sw.color.blue > 0.56f) {
                            Color.Black
                        } else {
                            Color.White
                        }
                        Icon(Icons.Rounded.Check, null, tint = ink, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}
