/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DevicesOther
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import org.zeroone.hub.R
import org.zeroone.hub.ui.Haptic
import org.zeroone.hub.ui.rememberHaptic
import org.zeroone.hub.ui.squishable

internal const val KEY_QS_CC_STYLE = "zeroone_qs_cc_style"
internal const val KEY_QS_CC_SHOW_LABELS = "zeroone_qs_cc_show_labels"

@Immutable
internal data class ZeroOneCcPresetMeta(
    val id: Int,
    val titleRes: Int,
    val tagRes: Int,
    val defaultShowLabels: Boolean,
)

internal val ZEROONE_CC_PRESETS = listOf(
    ZeroOneCcPresetMeta(0, R.string.zeroone_qs_cc_preset_default, R.string.zeroone_qs_cc_preset_default_tag, true),
    ZeroOneCcPresetMeta(11, R.string.zeroone_qs_cc_preset_liquid_acrylic, R.string.zeroone_qs_cc_preset_liquid_acrylic_tag, true),
    ZeroOneCcPresetMeta(10, R.string.zeroone_qs_cc_preset_glass, R.string.zeroone_qs_cc_preset_glass_tag, true),
    ZeroOneCcPresetMeta(1, R.string.zeroone_qs_cc_preset_oxygen, R.string.zeroone_qs_cc_preset_oxygen_tag, true),
    ZeroOneCcPresetMeta(3, R.string.zeroone_qs_cc_preset_hyperos, R.string.zeroone_qs_cc_preset_hyperos_tag, false),
    ZeroOneCcPresetMeta(9, R.string.zeroone_qs_cc_preset_nothing, R.string.zeroone_qs_cc_preset_nothing_tag, false),
    ZeroOneCcPresetMeta(2, R.string.zeroone_qs_cc_preset_coloros, R.string.zeroone_qs_cc_preset_coloros_tag, true),
    ZeroOneCcPresetMeta(4, R.string.zeroone_qs_cc_preset_ios, R.string.zeroone_qs_cc_preset_ios_tag, false),
    ZeroOneCcPresetMeta(5, R.string.zeroone_qs_cc_preset_originos, R.string.zeroone_qs_cc_preset_originos_tag, true),
    ZeroOneCcPresetMeta(6, R.string.zeroone_qs_cc_preset_prism, R.string.zeroone_qs_cc_preset_prism_tag, true),
    ZeroOneCcPresetMeta(7, R.string.zeroone_qs_cc_preset_m3_expressive, R.string.zeroone_qs_cc_preset_m3_expressive_tag, true),
    ZeroOneCcPresetMeta(8, R.string.zeroone_qs_cc_preset_soft_depth, R.string.zeroone_qs_cc_preset_soft_depth_tag, true),
)

internal fun zeroOneCcPresetTitleRes(id: Int): Int =
    ZEROONE_CC_PRESETS.firstOrNull { it.id == id }?.titleRes
        ?: R.string.zeroone_qs_cc_preset_default

@Immutable
private data class PreviewPalette(
    val backdrop: List<Color>,
    val pillCorner: Dp,
    val mediaCorner: Dp,
    val sliderCorner: Dp,
    val tileShape: Shape,
    val heroUsesDisc: Boolean,
    val heroActiveBg: Color,
    val heroInactiveBg: Color,
    val heroDiscActive: Color,
    val heroIconActive: Color,
    val heroIconInactive: Color,
    val heroTitleActive: Color,
    val heroTitleInactive: Color,
    val sliderTrack: Color,
    val sliderFill: Color,
    val brightnessTint: Color,
    val volumeTint: Color,
    val tileActiveBg: Color,
    val tileInactiveBg: Color,
    val tileActiveIcon: Color,
    val tileInactiveIcon: Color,
    val borderBrush: Brush?,
    val labelColor: Color,
    val activeTileShape: Shape = tileShape,
    val volumeSliderFill: Color = sliderFill,
)

@Composable
private fun rememberPreviewPalette(presetId: Int): PreviewPalette {
    val isDark = isSystemInDarkTheme()
    val scheme = MaterialTheme.colorScheme
    val amber = Color(0xFFF5A623)
    val blue = Color(0xFF0A84FF)

    return when (presetId) {
        1 -> { // OxygenOS 16 (frosted smoked glass + white semantic discs)
            val card = if (isDark) Color(0x5C1B1E26) else Color.White.copy(alpha = 0.84f)
            val active = if (isDark) Color(0xFFF7FFFFFF) else Color(0xFF1A1C1E)
            val oxygenBlue = Color(0xFF2979FF)
            PreviewPalette(
                backdrop = if (isDark) listOf(Color(0xFF3E566E), Color(0xFF5A4E3C), Color(0xFF2A313D))
                else listOf(Color(0xFFDCE3EB), Color(0xFFCAD5DF)),
                pillCorner = 24.dp,
                mediaCorner = 18.dp,
                sliderCorner = 20.dp,
                tileShape = CircleShape,
                heroUsesDisc = true,
                heroActiveBg = if (isDark) Color(0x74242A36) else Color.White.copy(alpha = 0.92f),
                heroInactiveBg = card,
                heroDiscActive = active,
                heroIconActive = if (isDark) oxygenBlue else Color.White,
                heroIconInactive = if (isDark) Color.White else Color(0xFF1A1C1E),
                heroTitleActive = if (isDark) Color.White else Color(0xFF141517),
                heroTitleInactive = if (isDark) Color.White.copy(alpha = 0.84f) else Color(0xFF3A3E44),
                sliderTrack = if (isDark) Color(0x5C1B1E26) else Color(0xFFCFD6DE),
                sliderFill = if (isDark) Color(0xEBFFFFFF) else Color.White,
                brightnessTint = amber,
                volumeTint = oxygenBlue,
                tileActiveBg = active,
                tileInactiveBg = card,
                tileActiveIcon = if (isDark) oxygenBlue else Color.White,
                tileInactiveIcon = if (isDark) Color.White else Color(0xFF1E2024),
                borderBrush = SolidColor(if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.06f)),
                labelColor = if (isDark) Color.White.copy(alpha = 0.90f) else Color(0xFF1E2024),
            )
        }
        2 -> { // ColorOS 16
            val glass = if (isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.65f)
            PreviewPalette(
                backdrop = listOf(
                    lerp(scheme.primaryContainer, Color(0xFF1E2E42), 0.55f),
                    lerp(scheme.tertiaryContainer, Color(0xFF2B2435), 0.55f),
                ),
                pillCorner = 20.dp,
                mediaCorner = 18.dp,
                sliderCorner = 18.dp,
                tileShape = CircleShape,
                heroUsesDisc = false,
                heroActiveBg = scheme.primary.copy(alpha = 0.88f),
                heroInactiveBg = glass,
                heroDiscActive = Color.White.copy(alpha = 0.22f),
                heroIconActive = scheme.onPrimary,
                heroIconInactive = Color.White,
                heroTitleActive = scheme.onPrimary,
                heroTitleInactive = Color.White,
                sliderTrack = Color.Black.copy(alpha = 0.24f),
                sliderFill = Color.White.copy(alpha = 0.92f),
                brightnessTint = amber,
                volumeTint = lerp(scheme.primary, blue, 0.45f),
                tileActiveBg = Color.White.copy(alpha = 0.94f),
                tileInactiveBg = glass,
                tileActiveIcon = scheme.primary,
                tileInactiveIcon = Color.White,
                borderBrush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.42f), Color.White.copy(alpha = 0.08f)),
                ),
                labelColor = Color.White.copy(alpha = 0.92f),
            )
        }
        3 -> { // HyperOS 3 (authentic smoky dark squircle cards + pure white active + semantic accents)
            val smokedGlass = Color(0x52121318)
            val activeWhite = Color(0xF5F4F6FA)
            val hyperBlue = Color(0xFF3482FF)
            val hyperSun = Color(0xFFFF9F05)
            PreviewPalette(
                backdrop = listOf(Color(0xFFC27248), Color(0xFF7B4845), Color(0xFF8A7A3A)),
                pillCorner = 20.dp,
                mediaCorner = 20.dp,
                sliderCorner = 20.dp,
                tileShape = CircleShape,
                heroUsesDisc = false,
                heroActiveBg = activeWhite,
                heroInactiveBg = smokedGlass,
                heroDiscActive = Color.Transparent,
                heroIconActive = hyperBlue,
                heroIconInactive = Color.White.copy(alpha = 0.92f),
                heroTitleActive = Color(0xFF000000),
                heroTitleInactive = Color.White.copy(alpha = 0.92f),
                sliderTrack = smokedGlass,
                sliderFill = activeWhite,
                brightnessTint = hyperSun,
                volumeTint = hyperBlue,
                tileActiveBg = activeWhite,
                tileInactiveBg = smokedGlass,
                tileActiveIcon = hyperBlue,
                tileInactiveIcon = Color.White,
                borderBrush = null,
                labelColor = Color.White.copy(alpha = 0.90f),
            )
        }
        4 -> { // iOS 26 Liquid Glass
            val glass = Color.White.copy(alpha = 0.16f)
            PreviewPalette(
                backdrop = listOf(Color(0xFF14353C), Color(0xFF1E3236), Color(0xFF0E1D21)),
                pillCorner = 24.dp,
                mediaCorner = 20.dp,
                sliderCorner = 22.dp,
                tileShape = CircleShape,
                heroUsesDisc = false,
                heroActiveBg = Color.White.copy(alpha = 0.92f),
                heroInactiveBg = glass,
                heroDiscActive = blue.copy(alpha = 0.16f),
                heroIconActive = blue,
                heroIconInactive = Color.White,
                heroTitleActive = Color(0xFF111316),
                heroTitleInactive = Color.White,
                sliderTrack = glass,
                sliderFill = Color.White.copy(alpha = 0.92f),
                brightnessTint = amber,
                volumeTint = blue,
                tileActiveBg = Color.White.copy(alpha = 0.92f),
                tileInactiveBg = glass,
                tileActiveIcon = blue,
                tileInactiveIcon = Color.White,
                borderBrush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.62f),
                        Color.White.copy(alpha = 0.14f),
                        Color.White.copy(alpha = 0.36f),
                    ),
                ),
                labelColor = Color.White.copy(alpha = 0.92f),
            )
        }
        5 -> { // OriginOS 6
            val tinted = lerp(Color(0xFF202D44), scheme.primaryContainer, 0.32f).copy(alpha = 0.80f)
            PreviewPalette(
                backdrop = listOf(
                    lerp(Color(0xFF2457A6), scheme.primary, 0.35f),
                    lerp(Color(0xFF1A2847), scheme.tertiary, 0.25f),
                ),
                pillCorner = 16.dp,
                mediaCorner = 18.dp,
                sliderCorner = 17.dp,
                tileShape = RoundedCornerShape(13.dp),
                heroUsesDisc = true,
                heroActiveBg = scheme.primary,
                heroInactiveBg = tinted,
                heroDiscActive = Color.White.copy(alpha = 0.24f),
                heroIconActive = scheme.onPrimary,
                heroIconInactive = Color.White,
                heroTitleActive = scheme.onPrimary,
                heroTitleInactive = Color.White,
                sliderTrack = tinted,
                sliderFill = Color.White.copy(alpha = 0.95f),
                brightnessTint = amber,
                volumeTint = scheme.primary,
                tileActiveBg = Color.White.copy(alpha = 0.95f),
                tileInactiveBg = tinted,
                tileActiveIcon = scheme.primary,
                tileInactiveIcon = Color.White,
                borderBrush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.32f), Color.White.copy(alpha = 0.05f)),
                ),
                labelColor = Color.White.copy(alpha = 0.92f),
            )
        }
        6 -> { // ZeroOne Prism
            val obsidian = if (isDark) Color(0xFF0B0E16).copy(alpha = 0.84f) else Color.White.copy(alpha = 0.78f)
            val accent = lerp(scheme.primary, Color(0xFF5D94FA), 0.42f)
            val onAccent = if (isDark) Color(0xFF06101F) else Color.White
            PreviewPalette(
                backdrop = if (isDark) listOf(Color(0xFF0C1735), Color(0xFF191234), Color(0xFF080D1B))
                else listOf(Color(0xFFE0ECFF), Color(0xFFECEBFF), Color(0xFFD8E6FB)),
                pillCorner = 22.dp,
                mediaCorner = 20.dp,
                sliderCorner = 20.dp,
                tileShape = CircleShape,
                activeTileShape = RoundedCornerShape(14.dp),
                heroUsesDisc = true,
                heroActiveBg = if (isDark) lerp(obsidian, accent, 0.24f) else lerp(Color.White, accent, 0.14f),
                heroInactiveBg = obsidian,
                heroDiscActive = accent,
                heroIconActive = onAccent,
                heroIconInactive = if (isDark) Color(0xFFE2E8F0) else Color(0xFF1E293B),
                heroTitleActive = if (isDark) Color.White else Color(0xFF0F172A),
                heroTitleInactive = if (isDark) Color(0xFFE2E8F0) else Color(0xFF0F172A),
                sliderTrack = if (isDark) Color(0xFF0B0E16).copy(alpha = 0.86f) else Color(0xFF1E293B).copy(alpha = 0.14f),
                sliderFill = Color(0xFFFFE599),
                volumeSliderFill = Color(0xFFBAE0FF),
                brightnessTint = Color(0xFFB45309),
                volumeTint = Color(0xFF0F172A),
                tileActiveBg = accent,
                tileInactiveBg = obsidian,
                tileActiveIcon = onAccent,
                tileInactiveIcon = if (isDark) Color(0xFFE2E8F0) else Color(0xFF1E293B),
                borderBrush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = if (isDark) 0.34f else 0.92f),
                        Color.White.copy(alpha = if (isDark) 0.08f else 0.34f),
                    ),
                ),
                labelColor = if (isDark) Color(0xFFE2E8F0) else Color(0xFF1E293B),
            )
        }
        7 -> { // Material 3 Expressive
            val surface = if (isDark) scheme.surfaceContainerHigh else scheme.surfaceContainerLowest
            PreviewPalette(
                backdrop = if (isDark) listOf(Color(0xFF191523), Color(0xFF120F19))
                else listOf(Color(0xFFF6F1FA), Color(0xFFECE5F6)),
                pillCorner = 15.dp,
                mediaCorner = 20.dp,
                sliderCorner = 16.dp,
                tileShape = CircleShape,
                activeTileShape = RoundedCornerShape(12.dp),
                heroUsesDisc = true,
                heroActiveBg = scheme.primary,
                heroInactiveBg = surface,
                heroDiscActive = scheme.primaryContainer,
                heroIconActive = scheme.onPrimaryContainer,
                heroIconInactive = scheme.onSurface,
                heroTitleActive = scheme.onPrimary,
                heroTitleInactive = scheme.onSurface,
                sliderTrack = if (isDark) scheme.surfaceContainerHigh else scheme.surfaceContainerHighest,
                sliderFill = scheme.primary,
                volumeSliderFill = scheme.tertiary,
                brightnessTint = scheme.onPrimary,
                volumeTint = scheme.onTertiary,
                tileActiveBg = scheme.primary,
                tileInactiveBg = surface,
                tileActiveIcon = scheme.onPrimary,
                tileInactiveIcon = scheme.onSurface,
                borderBrush = null,
                labelColor = scheme.onSurface,
            )
        }
        8 -> { // Soft Depth Modern UI
            val surface = if (isDark) Color(0xFF1E2534) else Color(0xFFF9FBFE)
            val satin = lerp(Color(0xFF5AA8FA), scheme.primary, 0.32f)
            val onSatin = if (isDark) Color(0xFF082F49) else Color.White
            PreviewPalette(
                backdrop = if (isDark) listOf(Color(0xFF141923), Color(0xFF0D111A))
                else listOf(Color(0xFFEDF2F8), Color(0xFFDFE8F2)),
                pillCorner = 18.dp,
                mediaCorner = 20.dp,
                sliderCorner = 20.dp,
                tileShape = RoundedCornerShape(14.dp),
                activeTileShape = RoundedCornerShape(14.dp),
                heroUsesDisc = true,
                heroActiveBg = surface,
                heroInactiveBg = surface,
                heroDiscActive = satin,
                heroIconActive = onSatin,
                heroIconInactive = if (isDark) Color(0xFFCBD5E1) else Color(0xFF334155),
                heroTitleActive = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A),
                heroTitleInactive = if (isDark) Color(0xFFE2E8F0) else Color(0xFF0F172A),
                sliderTrack = if (isDark) Color(0xFF0C1018) else Color(0xFFD5E0EE),
                sliderFill = if (isDark) Color(0xFFFDE68A) else Color.White,
                volumeSliderFill = if (isDark) Color(0xFFBAE6FD) else Color.White,
                brightnessTint = if (isDark) Color(0xFF92400E) else Color(0xFFD97706),
                volumeTint = if (isDark) Color(0xFF0F172A) else Color(0xFF2563EB),
                tileActiveBg = satin,
                tileInactiveBg = surface,
                tileActiveIcon = onSatin,
                tileInactiveIcon = if (isDark) Color(0xFFCBD5E1) else Color(0xFF334155),
                borderBrush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (isDark) 0.16f else 0.96f),
                        Color.Black.copy(alpha = if (isDark) 0.24f else 0.06f),
                    ),
                ),
                labelColor = if (isDark) Color(0xFFCBD5E1) else Color(0xFF334155),
            )
        }
        9 -> { // Nothing OS 3.0 (Monochrome matte obsidian/concrete + selective Nothing Red #D71920)
            val matteInactive = if (isDark) Color(0xFF1F2124) else Color(0xFFC8CACD)
            val matteActive = if (isDark) Color(0xFF3E4147) else Color(0xFFFFFFFF)
            val onActive = if (isDark) Color.White else Color(0xFF141517)
            val onInactive = if (isDark) Color.White.copy(alpha = 0.88f) else Color(0xFF1E2023)
            PreviewPalette(
                backdrop = if (isDark) listOf(Color(0xFF0A0B0D), Color(0xFF131417))
                else listOf(Color(0xFFE5E6E8), Color(0xFFDADCDF)),
                pillCorner = 28.dp,
                mediaCorner = 20.dp,
                sliderCorner = 24.dp,
                tileShape = CircleShape,
                heroUsesDisc = false,
                heroActiveBg = matteActive,
                heroInactiveBg = matteInactive,
                heroDiscActive = Color.Transparent,
                heroIconActive = onActive,
                heroIconInactive = onInactive,
                heroTitleActive = onActive,
                heroTitleInactive = onInactive,
                sliderTrack = if (isDark) Color(0xFF1B1D20) else Color(0xFFC8CACD),
                sliderFill = if (isDark) Color(0xFF4A4D53) else Color(0xFFFFFFFF),
                brightnessTint = onActive,
                volumeTint = onActive,
                tileActiveBg = matteActive,
                tileInactiveBg = matteInactive,
                tileActiveIcon = onActive,
                tileInactiveIcon = onInactive,
                borderBrush = null,
                labelColor = onInactive,
            )
        }
        10 -> { // ZeroOne Glass (Frosted charcoal glass + lavender hero pills + horizontal glass deck)
            val glassCard = if (isDark) Color(0x661C222B) else Color(0xCCF4F7FC)
            val lavender = lerp(scheme.primaryContainer, Color(0xFFC2C0FF), 0.42f)
            val activePlate = if (isDark) lerp(Color(0xFFF0EEFF), scheme.primaryContainer, 0.30f) else lavender
            val darkInk = Color(0xFF141728)
            val lightInk = if (isDark) Color(0xFFF3F6FC) else Color(0xFF1A1F2B)
            PreviewPalette(
                backdrop = if (isDark) listOf(Color(0xFF1A252C), Color(0xFF222A36), Color(0xFF151C22))
                else listOf(Color(0xFFE7ECF6), Color(0xFFD9E1F2)),
                pillCorner = 22.dp,
                mediaCorner = 20.dp,
                sliderCorner = 22.dp,
                tileShape = RoundedCornerShape(16.dp),
                activeTileShape = RoundedCornerShape(16.dp),
                heroUsesDisc = false,
                heroActiveBg = lavender,
                heroInactiveBg = glassCard,
                heroDiscActive = Color.White.copy(alpha = 0.24f),
                heroIconActive = darkInk,
                heroIconInactive = lightInk,
                heroTitleActive = darkInk,
                heroTitleInactive = lightInk,
                sliderTrack = if (isDark) Color(0x70565978) else Color(0x528A8CB5),
                sliderFill = activePlate,
                volumeSliderFill = activePlate,
                brightnessTint = darkInk,
                volumeTint = darkInk,
                tileActiveBg = activePlate,
                tileInactiveBg = glassCard,
                tileActiveIcon = darkInk,
                tileInactiveIcon = lightInk,
                borderBrush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (isDark) 0.30f else 0.90f),
                        Color.White.copy(alpha = if (isDark) 0.08f else 0.16f),
                    ),
                ),
                labelColor = lightInk.copy(alpha = 0.90f),
            )
        }
        11 -> { // Liquid Acrylic (ColorOS 17 Living Flow + smoky acrylic + Contour Glow)
            val colorOsBlue = Color(0xFF0A84FF)
            val card = if (isDark) Color(0x6215161E) else Color(0xC6FFFFFF)
            val activeCard = if (isDark) Color(0x701B1D27) else Color(0xE0FFFFFF)
            val whitePlate = if (isDark) Color(0xFCFFFFFF) else Color(0xFF151822)
            PreviewPalette(
                backdrop = if (isDark) listOf(Color(0xFF17131E), Color(0xFF2E1E22), Color(0xFF15161F))
                else listOf(Color(0xFFE5ECFA), Color(0xFFF3E7F7), Color(0xFFFCE9DD)),
                pillCorner = 30.dp,
                mediaCorner = 24.dp,
                sliderCorner = 26.dp,
                tileShape = CircleShape,
                heroUsesDisc = true,
                heroActiveBg = activeCard,
                heroInactiveBg = card,
                heroDiscActive = whitePlate,
                heroIconActive = if (isDark) colorOsBlue else Color.White,
                heroIconInactive = if (isDark) Color.White.copy(alpha = 0.92f) else Color(0xFF191D26),
                heroTitleActive = if (isDark) Color.White else Color(0xFF12151E),
                heroTitleInactive = if (isDark) Color.White.copy(alpha = 0.88f) else Color(0xFF2B303C),
                sliderTrack = if (isDark) Color(0x6215161E) else Color(0x42000000),
                sliderFill = Color(0xFFFFFFFF),
                volumeSliderFill = Color(0xFFFFFFFF),
                brightnessTint = Color(0xFFFFA000),
                volumeTint = colorOsBlue,
                tileActiveBg = whitePlate,
                tileInactiveBg = card,
                tileActiveIcon = if (isDark) colorOsBlue else Color.White,
                tileInactiveIcon = if (isDark) Color.White.copy(alpha = 0.92f) else Color(0xFF191D26),
                borderBrush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (isDark) 0.34f else 0.96f),
                        Color.White.copy(alpha = if (isDark) 0.08f else 0.36f),
                        Color.White.copy(alpha = if (isDark) 0.24f else 0.68f),
                    ),
                ),
                labelColor = if (isDark) Color.White.copy(alpha = 0.92f) else Color(0xFF191D26),
            )
        }
        else -> { // Default
            PreviewPalette(
                backdrop = listOf(
                    scheme.primaryContainer.copy(alpha = 0.55f),
                    scheme.tertiaryContainer.copy(alpha = 0.42f),
                ),
                pillCorner = 16.dp,
                mediaCorner = 16.dp,
                sliderCorner = 14.dp,
                tileShape = RoundedCornerShape(14.dp),
                heroUsesDisc = false,
                heroActiveBg = scheme.primary,
                heroInactiveBg = scheme.surfaceContainerHigh,
                heroDiscActive = scheme.primary,
                heroIconActive = scheme.onPrimary,
                heroIconInactive = scheme.onSurface,
                heroTitleActive = scheme.onPrimary,
                heroTitleInactive = scheme.onSurface,
                sliderTrack = scheme.surfaceBright,
                sliderFill = scheme.primary,
                brightnessTint = scheme.onPrimary,
                volumeTint = scheme.onPrimary,
                tileActiveBg = scheme.primary,
                tileInactiveBg = scheme.surfaceBright,
                tileActiveIcon = scheme.onPrimary,
                tileInactiveIcon = scheme.onSurface,
                borderBrush = null,
                labelColor = scheme.onSurface,
            )
        }
    }
}

/**
 * Interactive Control Center Hero Preview rendered when preset 1..5 is selected.
 * Users can tap the hero pills, tap grid tiles, toggle media play/pause, and drag the vertical
 * brightness and volume capsule sliders live right inside Settings.
 */
@Composable
internal fun ZeroOneCcInteractiveHeroPreview(
    presetId: Int,
    labelOverride: Int,
    modifier: Modifier = Modifier,
) {
    val palette = rememberPreviewPalette(presetId)
    val meta = ZEROONE_CC_PRESETS.firstOrNull { it.id == presetId } ?: ZEROONE_CC_PRESETS[1]
    val showLabels = when (labelOverride) {
        0 -> false
        1 -> true
        else -> meta.defaultShowLabels
    }
    val haptic = rememberHaptic()

    var wifiOn by remember { mutableStateOf(true) }
    var btOn by remember { mutableStateOf(true) }
    var mediaPlaying by remember { mutableStateOf(true) }
    var brightness by remember { mutableFloatStateOf(0.68f) }
    var volume by remember { mutableFloatStateOf(0.54f) }
    val tileStates = remember {
        mutableStateListOf(true, false, true, false, false, true, false, false)
    }

    val sampleTiles = remember {
        listOf(
            Icons.Rounded.SignalCellularAlt to "Data",
            Icons.Rounded.FlashlightOn to "Torch",
            Icons.Rounded.LocationOn to "GPS",
            Icons.Rounded.AirplanemodeActive to "Flight",
            Icons.Rounded.ScreenRotation to "Rotate",
            Icons.Rounded.DarkMode to "Dark",
            Icons.Rounded.NotificationsOff to "DND",
            Icons.Rounded.Nfc to "NFC",
        )
    }

    val brightnessLabel = stringResource(R.string.qs_preview_brightness)
    val tileOrder = remember(presetId) { mutableStateListOf<Int>().apply { addAll(sampleTiles.indices) } }
    val tileBounds = remember(presetId) { mutableMapOf<Int, Rect>() }
    var draggedTile by remember(presetId) { mutableStateOf<Int?>(null) }
    var dragOffset by remember(presetId) { mutableStateOf(Offset.Zero) }

    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(palette.backdrop))
            .border(1.dp, colors.outlineVariant.copy(alpha = 0.28f), RoundedCornerShape(28.dp))
            .padding(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Top bar badge: Preset name + interactive hint
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.26f),
                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.18f)),
                ) {
                    Text(
                        text = stringResource(meta.titleRes),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                Text(
                    text = stringResource(R.string.qs_preview_drag_hint),
                    fontSize = 10.sp,
                    color = palette.labelColor.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (presetId == 9) {
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(palette.mediaCorner))
                        .background(palette.heroInactiveBg)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PreviewHeroPill(
                        icon = Icons.Rounded.Wifi,
                        title = "Wi-Fi",
                        subtitle = if (wifiOn) "Connected" else "Off",
                        active = wifiOn,
                        palette = palette,
                        modifier = Modifier.weight(1f),
                        onClick = { wifiOn = !wifiOn },
                    )
                    PreviewHeroPill(
                        icon = Icons.Rounded.DevicesOther,
                        title = "Devices",
                        subtitle = if (btOn) "Audio connected" else "Disconnected",
                        active = btOn,
                        palette = palette,
                        modifier = Modifier.weight(1f),
                        onClick = { btOn = !btOn },
                    )
                }
            } else {
                // 1. Two interactive hero connectivity pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PreviewHeroPill(
                        icon = Icons.Rounded.Wifi,
                        title = "Wi-Fi",
                        subtitle = if (wifiOn) "ZeroOne 5G" else "Off",
                        active = wifiOn,
                        palette = palette,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            haptic(Haptic.CLICK)
                            wifiOn = !wifiOn
                        },
                    )
                    PreviewHeroPill(
                        icon = Icons.Rounded.Bluetooth,
                        title = "Bluetooth",
                        subtitle = if (btOn) "Buds Pro" else "Off",
                        active = btOn,
                        palette = palette,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            haptic(Haptic.CLICK)
                            btOn = !btOn
                        },
                    )
                }
            }

            val controls: @Composable () -> Unit = {
                // 2. Signature 2x2 Media Card + 2 Live Vertical Capsule Sliders
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(114.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val media: @Composable () -> Unit = {
                        // Media card
                        val mediaShape = RoundedCornerShape(palette.mediaCorner)
                        Box(
                            modifier = Modifier
                                .weight(1.06f)
                                .fillMaxHeight()
                                .clip(mediaShape)
                                .background(palette.heroInactiveBg)
                                .then(
                                    if (palette.borderBrush != null) {
                                        Modifier.border(1.dp, palette.borderBrush, mediaShape)
                                    } else {
                                        Modifier
                                    },
                                )
                                .padding(10.dp),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(colors.primary, colors.tertiary),
                                                ),
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MusicNote,
                                            contentDescription = null,
                                            tint = colors.onPrimary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (mediaPlaying) "Blinding Lights" else "Not playing",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.labelColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = if (mediaPlaying) "The Weeknd" else "Tap play",
                                            fontSize = 9.sp,
                                            color = palette.labelColor.copy(alpha = 0.64f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipPrevious,
                                        contentDescription = null,
                                        tint = palette.labelColor.copy(alpha = 0.72f),
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(palette.labelColor.copy(alpha = 0.14f))
                                            .clickable {
                                                haptic(Haptic.CLICK)
                                                mediaPlaying = !mediaPlaying
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = if (mediaPlaying) Icons.Rounded.Pause
                                            else Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            tint = palette.labelColor,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.SkipNext,
                                        contentDescription = null,
                                        tint = palette.labelColor.copy(alpha = 0.72f),
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                    val sliders: @Composable () -> Unit = {
                        // Vertical Brightness + Volume Sliders (live draggable!)
                        Row(
                            modifier = Modifier
                                .weight(0.94f)
                                .fillMaxHeight(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            PreviewInteractiveVerticalSlider(
                                fraction = brightness,
                                icon = Icons.Rounded.BrightnessHigh,
                                iconTintOnFill = palette.brightnessTint,
                                fillColor = palette.sliderFill,
                                palette = palette,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                onFractionChange = { brightness = it },
                            )
                            PreviewInteractiveVerticalSlider(
                                fraction = volume,
                                icon = Icons.Rounded.VolumeUp,
                                iconTintOnFill = palette.volumeTint,
                                fillColor = palette.volumeSliderFill,
                                palette = palette,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                onFractionChange = { volume = it },
                            )
                        }
                    }
                    when (presetId) {
                        9 -> media() // Nothing's media card is full width.
                        2, 4, 5 -> {
                            sliders()
                            media()
                        }
                        else -> {
                            media()
                            sliders()
                        }
                    }
                }
            }
            val devices: @Composable () -> Unit = {
                // 2.5. HyperOS 3 Smart Hub strip preview (Audio Output, Smart Home, Cast, More)
                if (presetId == 3 || presetId == 6) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(palette.pillCorner))
                            .background(palette.heroInactiveBg)
                            .padding(horizontal = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        listOf(
                            Icons.Rounded.DevicesOther,
                            Icons.Rounded.Home,
                            Icons.Rounded.Cast,
                            Icons.Rounded.MoreHoriz,
                        ).forEach { hubIcon ->
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.08f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = hubIcon,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                        }
                    }
                }
            }
            val tiles: @Composable () -> Unit = {
                // 3. 4x2 Interactive Circular / Squircle Tile Grid (flush left-to-right!)
                tileOrder.chunked(4).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth().zIndex(
                            if (draggedTile?.let { it in row } == true) 1f else 0f,
                        ),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        row.forEach { index ->
                            key(index) {
                                val (icon, label) = sampleTiles[index]
                                val active = tileStates[index]
                                val bg by animateColorAsState(
                                    if (active) palette.tileActiveBg else palette.tileInactiveBg,
                                    tween(160),
                                    label = "PreviewTileBg",
                                )
                                val tint by animateColorAsState(
                                    if (active) palette.tileActiveIcon else palette.tileInactiveIcon,
                                    tween(160),
                                    label = "PreviewTileIcon",
                                )
                                val tileShape = if (active) palette.activeTileShape else palette.tileShape
                                Column(
                                    modifier = Modifier.width(50.dp)
                                        .zIndex(if (draggedTile == index) 1f else 0f)
                                        .onGloballyPositioned {
                                            if (draggedTile != index) tileBounds[index] = it.boundsInRoot()
                                        }
                                        .graphicsLayer {
                                            if (draggedTile == index) {
                                                translationX = dragOffset.x
                                                translationY = dragOffset.y
                                            } else {
                                                translationX = 0f
                                                translationY = 0f
                                            }
                                        }
                                        .pointerInput(index, presetId) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = {
                                                    draggedTile = index
                                                    dragOffset = Offset.Zero
                                                },
                                                onDragCancel = {
                                                    draggedTile = null
                                                    dragOffset = Offset.Zero
                                                },
                                                onDragEnd = {
                                                    val destination = tileBounds[index]?.center?.plus(dragOffset)
                                                    val target = tileBounds.entries.firstOrNull {
                                                        it.key != index && destination != null &&
                                                            it.value.contains(destination)
                                                    }?.key
                                                    val to = target?.let(tileOrder::indexOf) ?: -1
                                                    if (to >= 0) {
                                                        tileOrder.remove(index)
                                                        tileOrder.add(to, index)
                                                    }
                                                    draggedTile = null
                                                    dragOffset = Offset.Zero
                                                },
                                            ) { change, amount ->
                                                change.consume()
                                                dragOffset += amount
                                            }
                                        },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .squishable(scaleDown = 0.90f)
                                            .clip(tileShape)
                                            .background(bg)
                                            .then(
                                                if (palette.borderBrush != null) {
                                                    Modifier.border(0.9.dp, palette.borderBrush, tileShape)
                                                } else {
                                                    Modifier
                                                },
                                            )
                                            .clickable {
                                                haptic(Haptic.CLICK)
                                                tileStates[index] = !active
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = tint,
                                            modifier = Modifier.size(19.dp),
                                        )
                                    }
                                    if (showLabels) {
                                        Text(
                                            text = label,
                                            fontSize = 9.5.sp,
                                            color = palette.labelColor.copy(alpha = 0.88f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            when (presetId) {
                10 -> {
                    // ZeroOne Glass: Unified frosted horizontal Brightness + Volume slider deck
                    val deckShape = RoundedCornerShape(18.dp)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(deckShape)
                            .background(palette.heroInactiveBg, deckShape)
                            .then(
                                if (palette.borderBrush != null) {
                                    Modifier.border(0.85.dp, palette.borderBrush, deckShape)
                                } else {
                                    Modifier
                                },
                            )
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PreviewHorizontalGlassSlider(
                                fraction = brightness,
                                icon = Icons.Rounded.BrightnessHigh,
                                palette = palette,
                                modifier = Modifier.weight(1f),
                                onFractionChange = { brightness = it },
                            )
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(palette.heroInactiveBg, CircleShape)
                                    .then(
                                        if (palette.borderBrush != null) {
                                            Modifier.border(0.85.dp, palette.borderBrush, CircleShape)
                                        } else {
                                            Modifier
                                        },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "A",
                                    color = palette.labelColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        PreviewHorizontalGlassSlider(
                            fraction = volume,
                            icon = Icons.Rounded.VolumeUp,
                            palette = palette,
                            modifier = Modifier.fillMaxWidth(),
                            onFractionChange = { volume = it },
                        )
                    }
                    tiles()
                }
                9 -> {
                    tiles()
                    Slider(
                        value = brightness,
                        onValueChange = { brightness = it },
                        modifier = Modifier.fillMaxWidth().semantics {
                            contentDescription = brightnessLabel
                        },
                    )
                    controls()
                }
                7 -> {
                    tiles()
                    controls()
                }
                else -> {
                    controls()
                    devices()
                    tiles()
                }
            }
        }
    }
}

@Composable
private fun PreviewHorizontalGlassSlider(
    fraction: Float,
    icon: ImageVector,
    palette: PreviewPalette,
    modifier: Modifier = Modifier,
    onFractionChange: (Float) -> Unit,
) {
    var widthPx by remember { mutableFloatStateOf(1f) }
    val shape = CircleShape
    Box(
        modifier = modifier
            .height(34.dp)
            .clip(shape)
            .background(palette.sliderTrack, shape)
            .then(
                if (palette.borderBrush != null) {
                    Modifier.border(0.85.dp, palette.borderBrush, shape)
                } else {
                    Modifier
                },
            )
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    onFractionChange((offset.x / widthPx).coerceIn(0.15f, 1f))
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(fraction.coerceIn(0.22f, 1f))
                .clip(shape)
                .background(palette.sliderFill, shape),
        )
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.brightnessTint,
            modifier = Modifier.padding(start = 10.dp).size(16.dp),
        )
    }
}

@Composable
private fun PreviewHeroPill(
    icon: ImageVector,
    title: String,
    subtitle: String,
    active: Boolean,
    palette: PreviewPalette,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(palette.pillCorner)
    val bg by animateColorAsState(
        if (active) palette.heroActiveBg else palette.heroInactiveBg,
        tween(160),
        label = "PreviewHeroBg",
    )
    Row(
        modifier = modifier
            .height(48.dp)
            .squishable(scaleDown = 0.96f)
            .clip(shape)
            .background(bg)
            .then(
                if (palette.borderBrush != null) {
                    Modifier.border(0.9.dp, palette.borderBrush, shape)
                } else {
                    Modifier
                },
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(
                    when {
                        palette.heroUsesDisc && active -> palette.heroDiscActive
                        palette.heroUsesDisc -> palette.heroIconInactive.copy(alpha = 0.10f)
                        else -> Color.Transparent
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) palette.heroIconActive else palette.heroIconInactive,
                modifier = Modifier.size(16.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (active) palette.heroTitleActive else palette.heroTitleInactive,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                fontSize = 9.sp,
                color = (if (active) palette.heroTitleActive else palette.heroTitleInactive)
                    .copy(alpha = 0.65f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PreviewInteractiveVerticalSlider(
    fraction: Float,
    icon: ImageVector,
    iconTintOnFill: Color,
    fillColor: Color,
    palette: PreviewPalette,
    modifier: Modifier = Modifier,
    onFractionChange: (Float) -> Unit,
) {
    val shape = RoundedCornerShape(palette.sliderCorner)
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    val iconTint = if (fraction > 0.24f) iconTintOnFill else palette.labelColor

    Box(
        modifier = modifier
            .clip(shape)
            .background(palette.sliderTrack)
            .onSizeChanged { boxSize = it }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val h = boxSize.height.toFloat().coerceAtLeast(1f)
                    onFractionChange((1f - offset.y / h).coerceIn(0.08f, 1f))
                }
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures { change, dragAmount ->
                    change.consume()
                    val h = boxSize.height.toFloat().coerceAtLeast(1f)
                    onFractionChange((fraction - dragAmount / h).coerceIn(0.08f, 1f))
                }
            },
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(fraction.coerceIn(0f, 1f))
                .background(fillColor),
        )
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp)
                .size(16.dp),
        )
        if (palette.borderBrush != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(1.dp, palette.borderBrush, shape),
            )
        }
    }
}

/**
 * Flagship horizontal gallery of miniature Control Center preview cards (OxygenOS / iOS picker style).
 */
@Composable
internal fun ZeroOneCcPresetGallery(
    selectedPreset: Int,
    onSelectPreset: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(ZEROONE_CC_PRESETS, key = { it.id }) { preset ->
            val selected = preset.id == selectedPreset
            val borderWidth by animateDpAsState(
                targetValue = if (selected) 2.dp else 1.dp,
                label = "CcCardBorder",
            )
            val borderColor by animateColorAsState(
                targetValue = if (selected) colors.primary
                else colors.outlineVariant.copy(alpha = 0.35f),
                label = "CcCardBorderColor",
            )

            Surface(
                onClick = {
                    if (!selected) {
                        haptic(Haptic.CLICK)
                        onSelectPreset(preset.id)
                    }
                },
                shape = RoundedCornerShape(22.dp),
                color = if (selected) colors.primaryContainer.copy(alpha = 0.38f)
                else colors.surfaceContainerLow,
                border = BorderStroke(borderWidth, borderColor),
                modifier = Modifier
                    .width(124.dp)
                    .squishable(scaleDown = 0.95f),
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    // Miniature phone preview canvas
                    Box(modifier = Modifier.fillMaxWidth()) {
                        MiniControlCenterThumbnail(
                            preset = preset,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(132.dp),
                        )
                        if (selected) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(5.dp)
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
                        }
                    }

                    // Title + short aesthetic tagline
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(1.dp),
                    ) {
                        Text(
                            text = stringResource(preset.titleRes),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (selected) colors.primary else colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = stringResource(preset.tagRes),
                            fontSize = 10.sp,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniControlCenterThumbnail(
    preset: ZeroOneCcPresetMeta,
    modifier: Modifier = Modifier,
) {
    val palette = rememberPreviewPalette(preset.id)
    val thumbShape = RoundedCornerShape(15.dp)

    Box(
        modifier = modifier
            .clip(thumbShape)
            .background(Brush.linearGradient(palette.backdrop))
            .padding(7.dp),
    ) {
        if (preset.id == 0) {
            // Classic Android 17 Expressive schematic: horizontal slider + 2x2 rounded cards
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(CircleShape)
                        .background(palette.sliderTrack),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.66f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(palette.sliderFill),
                    )
                }
                repeat(3) { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        repeat(2) { col ->
                            val active = (row == 0) || (row == 1 && col == 0)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(22.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (active) palette.tileActiveBg
                                        else palette.tileInactiveBg,
                                    ),
                            )
                        }
                    }
                }
            }
        } else {
            // Flagship Bento Control Center schematic: 2 hero pills + Media/2 vertical sliders + 4-col grid
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                // Top 2 pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    repeat(2) { idx ->
                        val shape = RoundedCornerShape(palette.pillCorner / 2.2f)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(18.dp)
                                .clip(shape)
                                .background(
                                    if (idx == 0) palette.heroActiveBg else palette.heroInactiveBg,
                                )
                                .then(
                                    if (palette.borderBrush != null) {
                                        Modifier.border(0.6.dp, palette.borderBrush, shape)
                                    } else {
                                        Modifier
                                    },
                                ),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(start = 3.dp)
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (idx == 0) {
                                            if (palette.heroUsesDisc) palette.heroDiscActive
                                            else palette.heroIconActive
                                        } else {
                                            palette.heroIconInactive.copy(alpha = 0.55f)
                                        },
                                    ),
                            )
                        }
                    }
                }

                // Bento middle: Media + 2 Vertical Sliders
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val mediaShape = RoundedCornerShape(palette.mediaCorner / 2f)
                    Box(
                        modifier = Modifier
                            .weight(1.06f)
                            .fillMaxHeight()
                            .clip(mediaShape)
                            .background(palette.heroInactiveBg)
                            .then(
                                if (palette.borderBrush != null) {
                                    Modifier.border(0.6.dp, palette.borderBrush, mediaShape)
                                } else {
                                    Modifier
                                },
                            )
                            .padding(5.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(palette.brightnessTint.copy(alpha = 0.78f)),
                        )
                    }
                    Row(
                        modifier = Modifier
                            .weight(0.94f)
                            .fillMaxHeight(),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        listOf(
                            Triple(0.72f, palette.brightnessTint, palette.sliderFill),
                            Triple(0.50f, palette.volumeTint, palette.volumeSliderFill),
                        ).forEach { (fill, dot, fillColor) ->
                            val slShape = RoundedCornerShape(palette.sliderCorner / 2f)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(slShape)
                                    .background(palette.sliderTrack)
                                    .then(
                                        if (palette.borderBrush != null) {
                                            Modifier.border(0.6.dp, palette.borderBrush, slShape)
                                        } else {
                                            Modifier
                                        },
                                    ),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .fillMaxHeight(fill)
                                        .background(fillColor),
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = 3.dp)
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(dot),
                                )
                            }
                        }
                    }
                }

                // 4x2 circular / squircle tiles (morphs on active for Prism / M3 Expressive!)
                repeat(2) { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        repeat(4) { col ->
                            val active = (row == 0 && (col == 0 || col == 2)) || (row == 1 && col == 1)
                            val miniTileShape =
                                when {
                                    preset.id == 5 || preset.id == 8 -> RoundedCornerShape(5.dp)
                                    (preset.id == 6 || preset.id == 7) && active -> RoundedCornerShape(5.dp)
                                    else -> CircleShape
                                }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(17.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(miniTileShape)
                                        .background(
                                            if (active) palette.tileActiveBg
                                            else palette.tileInactiveBg,
                                        )
                                        .then(
                                            if (palette.borderBrush != null) {
                                                Modifier.border(0.5.dp, palette.borderBrush, miniTileShape)
                                            } else {
                                                Modifier
                                            },
                                        ),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
