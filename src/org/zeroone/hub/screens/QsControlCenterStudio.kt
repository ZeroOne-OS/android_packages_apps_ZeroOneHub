/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.zeroone.hub.R
import org.zeroone.hub.data.hasQpr2Styles

internal const val KEY_QS_CC_STYLE = "zeroone_qs_cc_style"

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
    ZeroOneCcPresetMeta(12, R.string.zeroone_qs_cc_preset_blocks, R.string.zeroone_qs_cc_preset_blocks_tag, true),
    ZeroOneCcPresetMeta(13, R.string.zeroone_qs_cc_preset_oneui, R.string.zeroone_qs_cc_preset_oneui_tag, false),
    ZeroOneCcPresetMeta(1, R.string.zeroone_qs_cc_preset_oxygen, R.string.zeroone_qs_cc_preset_oxygen_tag, true),
    ZeroOneCcPresetMeta(3, R.string.zeroone_qs_cc_preset_hyperos, R.string.zeroone_qs_cc_preset_hyperos_tag, false),
    ZeroOneCcPresetMeta(15, R.string.zeroone_qs_cc_preset_hyper_stack, R.string.zeroone_qs_cc_preset_hyper_stack_tag, false),
    ZeroOneCcPresetMeta(9, R.string.zeroone_qs_cc_preset_nothing, R.string.zeroone_qs_cc_preset_nothing_tag, false),
    ZeroOneCcPresetMeta(14, R.string.zeroone_qs_cc_preset_nothing_stack, R.string.zeroone_qs_cc_preset_nothing_stack_tag, false),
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
internal data class PreviewPalette(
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
internal fun rememberPreviewPalette(presetId: Int): PreviewPalette {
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
        5 -> if (hasQpr2Styles) { // OriginOS 6: clear glass, white tiles with a blue icon
            stackedPalette(
                backdrop = listOf(Color(0xFF2B4A7A), Color(0xFF3B4560), Color(0xFF22324A)),
                surface = Color(0x29FFFFFF),
                tile = Color(0x29FFFFFF),
                ink = Color.White,
                active = Color(0xFFF3F7FC),
                onActive = Color(0xFF3D8BFF),
                sliderFill = Color(0xFFF1F3F6),
                onSliderFill = Color(0xFF3D8BFF),
                corner = 20.dp,
                pillCorner = 20.dp,
            ).copy(
                tileShape = RoundedCornerShape(15.dp),
                activeTileShape = RoundedCornerShape(15.dp),
                heroDiscActive = Color(0xFF3D8BFF),
                heroIconActive = Color.White,
                brightnessTint = Color(0xFFFFA62B),
                borderBrush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.36f), Color.White.copy(alpha = 0.10f)),
                ),
            )
        } else {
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
            val whiteWhenOn = isDark && hasQpr2Styles
            val matteInactive = when {
                whiteWhenOn -> Color(0xFF2B2C2F)
                isDark -> Color(0xFF1F2124)
                else -> Color(0xFFC8CACD)
            }
            val matteActive = when {
                whiteWhenOn -> Color(0xFFE4E4E4)
                isDark -> Color(0xFF3E4147)
                else -> Color(0xFFFFFFFF)
            }
            val onActive = if (isDark && !whiteWhenOn) Color.White else Color(0xFF141517)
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
                sliderFill = if (isDark && !whiteWhenOn) Color(0xFF4A4D53) else matteActive,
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
        12 -> { // Blocks
            val surface = if (isDark) Color(0x6614110F) else Color(0xB8FFFFFF)
            val active = if (isDark) Color(0xFFFFFAF6) else scheme.primary
            stackedPalette(
                backdrop = if (isDark) listOf(Color(0xFF4A3A2C), Color(0xFF2A2322), Color(0xFF3A2C1C))
                else listOf(Color(0xFFE9DDD0), Color(0xFFD6CCC4)),
                surface = surface,
                tile = surface,
                ink = if (isDark) Color.White else Color(0xFF1A1C1E),
                active = active,
                onActive = if (isDark) scheme.inversePrimary else scheme.onPrimary,
                sliderFill = active,
                onSliderFill = if (isDark) scheme.inversePrimary else scheme.onPrimary,
                corner = 24.dp,
                pillCorner = 22.dp,
                tileShape = RoundedCornerShape(18.dp),
            )
        }
        13 -> if (hasQpr2Styles) { // One UI 9: grey glass, white discs with a dark icon
            stackedPalette(
                backdrop = listOf(Color(0xFF7D6F98), Color(0xFF6B7393), Color(0xFF8A7386)),
                surface = Color(0x4D1B1C21),
                tile = Color(0x4D101114),
                ink = Color.White,
                active = Color(0xFFF7F8FA),
                onActive = Color(0xFF1A1C1E),
                sliderFill = Color(0xFFF7F8FA),
                onSliderFill = Color(0xFF1A1C1E),
                track = Color(0x47FFFFFF),
                corner = 30.dp,
                pillCorner = 28.dp,
            )
        } else {
            stackedPalette(
                backdrop = if (isDark) listOf(Color(0xFF3B302A), Color(0xFF241F22), Color(0xFF35291C))
                else listOf(Color(0xFFE6E9EF), Color(0xFFCFD6E0)),
                surface = if (isDark) Color(0x6614110F) else Color(0xB8FFFFFF),
                tile = if (isDark) Color(0x40000000) else Color(0x12000000),
                ink = if (isDark) Color.White else Color(0xFF1A1C1E),
                active = scheme.primary,
                onActive = scheme.onPrimary,
                sliderFill = Color(0xF0FFFFFF),
                onSliderFill = Color(0xFF1A1C1E),
                track = if (isDark) Color(0x6614110F) else Color(0x99C3CAD4),
                corner = 30.dp,
                pillCorner = 28.dp,
            )
        }
        14 -> { // Nothing Stack
            val surface = if (isDark) Color(0xFF1C1D1F) else Color(0xFFD3D5D8)
            val active = if (isDark) Color(0xFFE4E4E4) else Color(0xFF1A1C1E)
            val onActive = if (isDark) Color(0xFF101113) else Color.White
            stackedPalette(
                backdrop = if (isDark) listOf(Color(0xFF0C0C0D), Color(0xFF111213))
                else listOf(Color(0xFFEDEEF0), Color(0xFFE2E4E7)),
                surface = surface,
                tile = surface,
                ink = if (isDark) Color.White else Color(0xFF1A1C1E),
                active = active,
                onActive = onActive,
                sliderFill = active,
                onSliderFill = onActive,
                corner = 24.dp,
                pillCorner = 28.dp,
            )
        }
        15 -> { // HyperOS Stack
            stackedPalette(
                backdrop = listOf(Color(0xFF5B4636), Color(0xFF33282B), Color(0xFF4A3A22)),
                surface = Color(0x66121318),
                tile = Color(0x14FFFFFF),
                ink = Color.White,
                active = Color(0xFF1A66FF),
                onActive = Color.White,
                sliderFill = Color(0xF0F4F6FA),
                onSliderFill = Color(0xFF1A1C1E),
                corner = 26.dp,
                pillCorner = 28.dp,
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

/** SystemUI's stackedStyle: a few colors make up the whole style. */
private fun stackedPalette(
    backdrop: List<Color>,
    surface: Color,
    tile: Color,
    ink: Color,
    active: Color,
    onActive: Color,
    sliderFill: Color,
    onSliderFill: Color,
    corner: Dp,
    pillCorner: Dp,
    track: Color = surface,
    tileShape: Shape = CircleShape,
) = PreviewPalette(
    backdrop = backdrop,
    pillCorner = pillCorner,
    mediaCorner = corner,
    sliderCorner = pillCorner,
    tileShape = tileShape,
    heroUsesDisc = true,
    heroActiveBg = surface,
    heroInactiveBg = surface,
    heroDiscActive = active,
    heroIconActive = onActive,
    heroIconInactive = ink,
    heroTitleActive = ink,
    heroTitleInactive = ink,
    sliderTrack = track,
    sliderFill = sliderFill,
    brightnessTint = onSliderFill,
    volumeTint = onSliderFill,
    tileActiveBg = active,
    tileInactiveBg = tile,
    tileActiveIcon = onActive,
    tileInactiveIcon = ink,
    borderBrush = null,
    labelColor = ink,
)

/** A style in small, for the pickers. */
@Composable
internal fun MiniControlCenterThumbnail(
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
        } else if (preset.id in STACKED_STYLES) {
            StackedThumbnail(preset.id, palette)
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

/** The styles that SystemUI's ZeroOneStackedControlCenterLayout draws. */
internal val STACKED_STYLES = 12..15

@Composable
private fun StackedThumbnail(style: Int, p: PreviewPalette) {
    val gap = Arrangement.spacedBy(4.dp)
    val pill: @Composable (Boolean, Modifier) -> Unit = { on, modifier ->
        Box(
            modifier.height(17.dp).clip(CircleShape).background(p.heroInactiveBg),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                Modifier.padding(start = 3.dp).size(11.dp).clip(CircleShape)
                    .background(if (on) p.heroDiscActive else p.heroIconInactive.copy(alpha = 0.25f)),
            )
        }
    }
    val card: @Composable (Modifier) -> Unit = {
        Box(it.clip(RoundedCornerShape(9.dp)).background(p.heroInactiveBg))
    }
    val slider: @Composable (Float, Modifier) -> Unit = { level, modifier ->
        Box(modifier.clip(RoundedCornerShape(if (style == 12) 6.dp else 9.dp)).background(p.sliderTrack)) {
            Box(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(level)
                    .background(p.sliderFill),
            )
        }
    }
    val tiles: @Composable (Int, Int, Dp) -> Unit = { rows, columns, size ->
        Column(verticalArrangement = gap) {
            repeat(rows) { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = gap) {
                    repeat(columns) { column ->
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            val shape = if (style == 12) RoundedCornerShape(5.dp) else CircleShape
                            val on = (row + 1) * 2 == column + 1 || (row == 1 && column == 0)
                            Box(
                                Modifier.size(size).clip(shape)
                                    .background(if (on) p.tileActiveBg else p.tileInactiveBg),
                            )
                        }
                    }
                }
            }
        }
    }
    Column(verticalArrangement = gap) {
        when (style) {
            12 -> {
                Row(Modifier.fillMaxWidth().height(42.dp), horizontalArrangement = gap) {
                    Column(
                        Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(8.dp))
                            .background(p.heroInactiveBg).padding(4.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        repeat(3) { i ->
                            Box(
                                Modifier.size(9.dp).clip(CircleShape).background(
                                    if (i == 0) p.heroDiscActive else p.heroIconInactive.copy(alpha = 0.25f),
                                ),
                            )
                        }
                    }
                    Row(Modifier.weight(1f), horizontalArrangement = gap) {
                        slider(0.72f, Modifier.weight(1f).fillMaxHeight())
                        slider(0.6f, Modifier.weight(1f).fillMaxHeight())
                    }
                }
                card(Modifier.fillMaxWidth().height(14.dp))
                tiles(2, 4, 16.dp)
            }
            13 -> {
                Row(horizontalArrangement = gap) {
                    pill(true, Modifier.weight(1f))
                    pill(false, Modifier.weight(1f))
                }
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp)).background(p.heroInactiveBg)
                        .padding(4.dp),
                ) { tiles(2, 4, 11.dp) }
                listOf(0.62f, 0.72f).forEach { level ->
                    Row(horizontalArrangement = gap) {
                        Box(Modifier.weight(1f).height(13.dp).clip(CircleShape).background(p.sliderTrack)) {
                            Box(
                                Modifier.fillMaxWidth(level).fillMaxHeight().clip(CircleShape)
                                    .background(p.sliderFill),
                            )
                        }
                        Box(Modifier.size(13.dp).clip(CircleShape).background(p.tileActiveBg))
                    }
                }
            }
            14 -> {
                card(Modifier.fillMaxWidth().height(20.dp))
                Row(horizontalArrangement = gap) {
                    Column(Modifier.weight(1f), verticalArrangement = gap) {
                        pill(true, Modifier.fillMaxWidth())
                        pill(false, Modifier.fillMaxWidth())
                    }
                    card(Modifier.weight(1f).height(38.dp))
                }
                Row(horizontalArrangement = gap) {
                    Row(Modifier.weight(1f).height(36.dp), horizontalArrangement = gap) {
                        slider(0.7f, Modifier.weight(1f).fillMaxHeight())
                        slider(0.6f, Modifier.weight(1f).fillMaxHeight())
                    }
                    Box(Modifier.weight(1f)) { tiles(2, 2, 16.dp) }
                }
            }
            else -> {
                Row(horizontalArrangement = gap) {
                    card(Modifier.weight(1f).height(38.dp))
                    Column(Modifier.weight(1f), verticalArrangement = gap) {
                        pill(true, Modifier.fillMaxWidth())
                        pill(false, Modifier.fillMaxWidth())
                    }
                }
                Row(horizontalArrangement = gap) {
                    Column(Modifier.weight(1f), verticalArrangement = gap) {
                        pill(false, Modifier.fillMaxWidth())
                        pill(false, Modifier.fillMaxWidth())
                    }
                    Row(Modifier.weight(1f).height(38.dp), horizontalArrangement = gap) {
                        slider(0.62f, Modifier.weight(1f).fillMaxHeight())
                        slider(0.72f, Modifier.weight(1f).fillMaxHeight())
                    }
                }
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp)).background(p.heroInactiveBg)
                        .padding(3.dp),
                ) { tiles(1, 5, 11.dp) }
            }
        }
    }
}
