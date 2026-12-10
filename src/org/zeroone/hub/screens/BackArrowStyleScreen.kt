/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.graphics.Color as AndroidColor
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.max
import org.zeroone.hub.R
import org.zeroone.hub.ui.Haptic
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.rememberHaptic

internal const val KEY_BACK_ARROW_STYLE = "zeroone_back_arrow_style"
internal const val KEY_BACK_ARROW_COLOR_MODE = "zeroone_back_arrow_color_mode"
internal const val KEY_BACK_ARROW_CUSTOM_COLOR = "zeroone_back_arrow_custom_color"

private const val DEFAULT_CUSTOM_COLOR = 0xFF3959D6.toInt()

private enum class BackArrowCategory(@StringRes val labelRes: Int) {
    ALL(R.string.back_arrow_cat_all),
    STOCK_ROMS(R.string.back_arrow_cat_stock_roms),
    MINIMAL(R.string.back_arrow_cat_minimal),
    EXPRESSIVE(R.string.back_arrow_cat_expressive),
}

private data class BackArrowStyleOption(
    val id: Int,
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
    val category: BackArrowCategory,
)

private val BACK_ARROW_STYLES = listOf(
    // Iconic Stock OEM ROMs
    BackArrowStyleOption(0, R.string.back_arrow_style_stock, R.string.back_arrow_style_stock_desc, BackArrowCategory.STOCK_ROMS),
    BackArrowStyleOption(1, R.string.back_arrow_style_hyperos, R.string.back_arrow_style_hyperos_desc, BackArrowCategory.STOCK_ROMS),
    BackArrowStyleOption(2, R.string.back_arrow_style_oneui, R.string.back_arrow_style_oneui_desc, BackArrowCategory.STOCK_ROMS),
    BackArrowStyleOption(3, R.string.back_arrow_style_coloros, R.string.back_arrow_style_coloros_desc, BackArrowCategory.STOCK_ROMS),
    BackArrowStyleOption(4, R.string.back_arrow_style_nothing, R.string.back_arrow_style_nothing_desc, BackArrowCategory.STOCK_ROMS),
    BackArrowStyleOption(5, R.string.back_arrow_style_ios_glass, R.string.back_arrow_style_ios_glass_desc, BackArrowCategory.STOCK_ROMS),
    // Minimalist
    BackArrowStyleOption(6, R.string.back_arrow_style_classic, R.string.back_arrow_style_classic_desc, BackArrowCategory.MINIMAL),
    BackArrowStyleOption(7, R.string.back_arrow_style_hairline, R.string.back_arrow_style_hairline_desc, BackArrowCategory.MINIMAL),
    BackArrowStyleOption(8, R.string.back_arrow_style_wedge, R.string.back_arrow_style_wedge_desc, BackArrowCategory.MINIMAL),
    BackArrowStyleOption(9, R.string.back_arrow_style_dot_trail, R.string.back_arrow_style_dot_trail_desc, BackArrowCategory.MINIMAL),
    BackArrowStyleOption(10, R.string.back_arrow_style_none, R.string.back_arrow_style_none_desc, BackArrowCategory.MINIMAL),
    // Expressive & Flagship
    BackArrowStyleOption(11, R.string.back_arrow_style_ring, R.string.back_arrow_style_ring_desc, BackArrowCategory.EXPRESSIVE),
    BackArrowStyleOption(12, R.string.back_arrow_style_neon, R.string.back_arrow_style_neon_desc, BackArrowCategory.EXPRESSIVE),
    BackArrowStyleOption(13, R.string.back_arrow_style_arrow, R.string.back_arrow_style_arrow_desc, BackArrowCategory.EXPRESSIVE),
    BackArrowStyleOption(14, R.string.back_arrow_style_pulse, R.string.back_arrow_style_pulse_desc, BackArrowCategory.EXPRESSIVE),
    BackArrowStyleOption(15, R.string.back_arrow_style_blade, R.string.back_arrow_style_blade_desc, BackArrowCategory.EXPRESSIVE),
)

@StringRes
internal fun backArrowStyleTitleRes(styleId: Int): Int =
    BACK_ARROW_STYLES.firstOrNull { it.id == styleId }?.titleRes ?: R.string.back_arrow_style_stock

private val COLOR_SWATCHES = listOf(
    Color(0xFF3959D6), // ZeroOne Cobalt
    Color(0xFFE53935), // Crimson Red
    Color(0xFFFF6D00), // Hyper Orange
    Color(0xFF00C853), // Emerald
    Color(0xFF00BCD4), // Cyber Cyan
    Color(0xFF7C4DFF), // Electric Violet
    Color(0xFFFF2D78), // Neon Rose
    Color(0xFFFFC107), // Solar Gold
    Color(0xFF00E5A0), // Mint Neon
    Color(0xFFFFFFFF), // Pure White
)

private val RAINBOW_STOPS = listOf(
    Color(0xFFFF3B30),
    Color(0xFFFF9500),
    Color(0xFFFFCC00),
    Color(0xFF34C759),
    Color(0xFF00C7BE),
    Color(0xFF007AFF),
    Color(0xFF5856D6),
    Color(0xFFAF52DE),
    Color(0xFFFF2D55),
    Color(0xFFFF3B30),
)

private data class BackArrowPreviewPalette(
    val accent: Color,
    val onAccent: Color,
    val container: Color,
    val onContainer: Color,
    val isDark: Boolean,
    val colorMode: Int,
)

private fun contrastInkColor(color: Color): Color {
    val luma = 0.299f * color.red + 0.587f * color.green + 0.114f * color.blue
    return if (luma > 0.65f) Color(0xFF121214) else Color.White
}

private fun colorToHue(argb: Int): Float {
    val hsv = FloatArray(3)
    AndroidColor.colorToHSV(argb, hsv)
    return hsv[0].coerceIn(0f, 360f)
}

private fun hueToArgb(hue: Float): Int =
    AndroidColor.HSVToColor(floatArrayOf(hue.coerceIn(0f, 360f), 0.88f, 0.96f))

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BackArrowStyleScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val haptic = rememberHaptic()
    val isDark = isSystemInDarkTheme()

    var selectedStyle by remember {
        mutableIntStateOf(
            runCatching { Settings.Secure.getInt(cr, KEY_BACK_ARROW_STYLE, 0) }
                .getOrDefault(0)
                .coerceIn(0, BACK_ARROW_STYLES.last().id),
        )
    }
    var colorMode by remember {
        mutableIntStateOf(
            runCatching { Settings.Secure.getInt(cr, KEY_BACK_ARROW_COLOR_MODE, 0) }
                .getOrDefault(0)
                .coerceIn(0, 3),
        )
    }
    var customColorArgb by remember {
        mutableIntStateOf(
            runCatching { Settings.Secure.getInt(cr, KEY_BACK_ARROW_CUSTOM_COLOR, DEFAULT_CUSTOM_COLOR) }
                .getOrDefault(DEFAULT_CUSTOM_COLOR),
        )
    }
    var hueSlider by remember { mutableFloatStateOf(colorToHue(customColorArgb)) }

    var previewLeftEdge by remember { mutableStateOf(false) }
    var previewSlow by remember { mutableStateOf(false) }
    var previewHoldActive by remember { mutableStateOf(false) }
    var activeCategory by remember { mutableStateOf(BackArrowCategory.ALL) }

    val scheme = MaterialTheme.colorScheme
    val palette = remember(colorMode, customColorArgb, isDark, scheme) {
        when (colorMode) {
            1 -> BackArrowPreviewPalette(
                accent = scheme.primary,
                onAccent = scheme.onPrimary,
                container = scheme.primaryContainer,
                onContainer = scheme.onPrimaryContainer,
                isDark = isDark,
                colorMode = 1,
            )
            2 -> if (isDark) {
                BackArrowPreviewPalette(
                    accent = Color.White,
                    onAccent = Color(0xFF121214),
                    container = Color(0xFF1C1C1E),
                    onContainer = Color.White,
                    isDark = true,
                    colorMode = 2,
                )
            } else {
                BackArrowPreviewPalette(
                    accent = Color(0xFF141416),
                    onAccent = Color.White,
                    container = Color(0xFFF2F2F7),
                    onContainer = Color(0xFF141416),
                    isDark = false,
                    colorMode = 2,
                )
            }
            3 -> {
                val c = Color(customColorArgb or (0xFF shl 24))
                val ink = contrastInkColor(c)
                BackArrowPreviewPalette(
                    accent = c,
                    onAccent = ink,
                    container = c,
                    onContainer = ink,
                    isDark = isDark,
                    colorMode = 3,
                )
            }
            else -> BackArrowPreviewPalette(
                accent = scheme.primary,
                onAccent = scheme.onPrimary,
                container = scheme.secondaryContainer,
                onContainer = scheme.onSecondaryContainer,
                isDark = isDark,
                colorMode = 0,
            )
        }
    }

    val activeStyle = BACK_ARROW_STYLES.firstOrNull { it.id == selectedStyle } ?: BACK_ARROW_STYLES.first()
    val filteredStyles = remember(activeCategory) {
        if (activeCategory == BackArrowCategory.ALL) {
            BACK_ARROW_STYLES
        } else {
            BACK_ARROW_STYLES.filter { it.category == activeCategory }
        }
    }

    val animDuration = if (previewSlow) 3200 else 1550
    val infinite = rememberInfiniteTransition(label = "back_arrow_stage")
    val rawPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = animDuration, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "back_arrow_phase",
    )
    val previewProgress = if (previewHoldActive) 1f else rawPhase
    val previewActive = previewHoldActive || previewProgress > 0.62f

    fun applyStyle(id: Int) {
        selectedStyle = id
        runCatching { Settings.Secure.putInt(cr, KEY_BACK_ARROW_STYLE, id) }
    }

    fun applyColorMode(mode: Int) {
        colorMode = mode
        runCatching { Settings.Secure.putInt(cr, KEY_BACK_ARROW_COLOR_MODE, mode) }
    }

    fun applyCustomColor(argb: Int) {
        val opaque = argb or (0xFF shl 24)
        customColorArgb = opaque
        hueSlider = colorToHue(opaque)
        colorMode = 3
        runCatching {
            Settings.Secure.putInt(cr, KEY_BACK_ARROW_CUSTOM_COLOR, opaque)
            Settings.Secure.putInt(cr, KEY_BACK_ARROW_COLOR_MODE, 3)
        }
    }

    HubPage(title = stringResource(R.string.back_arrow_title), onBack = onBack) {
        // 1. Live Interactive Preview Stage
        item(key = "back_arrow_hero") {
            BackArrowLiveStage(
                style = activeStyle,
                palette = palette,
                leftEdge = previewLeftEdge,
                progress = previewProgress,
                isActive = previewActive,
            )
        }

        // 2. Stage Preview Controls
        item(key = "back_arrow_stage_controls") {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StageToggleChip(
                    label = stringResource(R.string.back_arrow_left_edge),
                    selected = previewLeftEdge,
                    onClick = {
                        haptic(Haptic.CLICK)
                        previewLeftEdge = true
                    },
                )
                StageToggleChip(
                    label = stringResource(R.string.back_arrow_right_edge),
                    selected = !previewLeftEdge,
                    onClick = {
                        haptic(Haptic.CLICK)
                        previewLeftEdge = false
                    },
                )
                StageToggleChip(
                    label = stringResource(R.string.back_arrow_slow),
                    selected = previewSlow,
                    onClick = {
                        haptic(Haptic.CLICK)
                        previewSlow = !previewSlow
                    },
                )
                StageToggleChip(
                    label = stringResource(R.string.back_arrow_hold_active),
                    selected = previewHoldActive,
                    onClick = {
                        haptic(Haptic.CLICK)
                        previewHoldActive = !previewHoldActive
                    },
                )
            }
        }

        // 3. Category Filter Strip
        item(key = "back_arrow_categories") {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp),
            ) {
                items(BackArrowCategory.entries, key = { it.name }) { cat ->
                    val count = if (cat == BackArrowCategory.ALL) {
                        BACK_ARROW_STYLES.size
                    } else {
                        BACK_ARROW_STYLES.count { it.category == cat }
                    }
                    StageToggleChip(
                        label = "${stringResource(cat.labelRes)} ($count)",
                        selected = activeCategory == cat,
                        accented = true,
                        onClick = {
                            haptic(Haptic.CLICK)
                            activeCategory = cat
                        },
                    )
                }
            }
        }

        // 4. 3-Column Style Grid
        item(key = "back_arrow_grid") {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                filteredStyles.chunked(3).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        row.forEach { option ->
                            BackArrowStyleTile(
                                option = option,
                                selected = option.id == selectedStyle,
                                palette = palette,
                                leftEdge = previewLeftEdge,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    haptic(Haptic.CLICK)
                                    applyStyle(option.id)
                                },
                            )
                        }
                        repeat(3 - row.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // 5. Color Studio Card
        item(key = "back_arrow_color_studio") {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = stringResource(R.string.back_arrow_color_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val modes = listOf(
                            0 to R.string.back_arrow_color_auto,
                            1 to R.string.back_arrow_color_wallpaper,
                            2 to R.string.back_arrow_color_mono,
                            3 to R.string.back_arrow_color_custom,
                        )
                        modes.forEach { (modeId, labelRes) ->
                            StageToggleChip(
                                label = stringResource(labelRes),
                                selected = colorMode == modeId,
                                accented = true,
                                onClick = {
                                    haptic(Haptic.CLICK)
                                    applyColorMode(modeId)
                                },
                            )
                        }
                    }

                    // Curated flagship color swatches (2 rows x 5)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        COLOR_SWATCHES.chunked(5).forEach { swatchRow ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                swatchRow.forEach { swatch ->
                                    val argb = swatch.toArgb()
                                    val isChosen = colorMode == 3 &&
                                        (customColorArgb and 0x00FFFFFF) == (argb and 0x00FFFFFF)
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(swatch)
                                            .border(
                                                width = if (isChosen) 3.dp else 1.dp,
                                                color = if (isChosen) {
                                                    MaterialTheme.colorScheme.onSurface
                                                } else {
                                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                                },
                                                shape = CircleShape,
                                            )
                                            .clickable {
                                                haptic(Haptic.CLICK)
                                                applyCustomColor(argb)
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (isChosen) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = contrastInkColor(swatch),
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Smooth full-spectrum Rainbow Hue Bar
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.back_arrow_hue_label),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = String.format("#%06X", customColorArgb and 0x00FFFFFF),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        RainbowHueBar(
                            hue = hueSlider,
                            onHueChange = { newHue ->
                                hueSlider = newHue
                                applyCustomColor(hueToArgb(newHue))
                            },
                        )
                    }
                }
            }
        }

        // 6. Live Hint & Reset Footer
        item(key = "back_arrow_footer") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.back_arrow_live_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f).padding(end = 12.dp),
                    )
                    FilledTonalButton(
                        onClick = {
                            haptic(Haptic.CLICK)
                            applyStyle(0)
                            applyColorMode(0)
                        },
                        enabled = selectedStyle != 0 || colorMode != 0,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.back_arrow_reset),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BackArrowLiveStage(
    style: BackArrowStyleOption,
    palette: BackArrowPreviewPalette,
    leftEdge: Boolean,
    progress: Float,
    isActive: Boolean,
) {
    val ambientColor by animateColorAsState(
        targetValue = palette.accent,
        animationSpec = tween(320),
        label = "stage_ambient",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(212.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        ambientColor.copy(alpha = 0.34f),
                        Color(0xFF14151B),
                        Color(0xFF0D0E12),
                    ),
                ),
            )
            .border(
                width = 1.dp,
                color = ambientColor.copy(alpha = 0.28f),
                shape = RoundedCornerShape(28.dp),
            ),
    ) {
        // Mock phone frame card aligned to active swipe side
        val phoneAlign = if (leftEdge) Alignment.BottomStart else Alignment.BottomEnd
        val infoAlign = if (leftEdge) Alignment.BottomEnd else Alignment.BottomStart

        // Mock phone bezel inside stage
        Box(
            modifier = Modifier
                .align(phoneAlign)
                .padding(top = 18.dp)
                .fillMaxWidth(0.56f)
                .fillMaxHeight(),
        ) {
            val bezelShape = if (leftEdge) {
                RoundedCornerShape(topEnd = 24.dp, bottomEnd = 0.dp)
            } else {
                RoundedCornerShape(topStart = 24.dp, bottomStart = 0.dp)
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(bezelShape)
                    .background(Color(0xFF191B22))
                    .border(
                        width = 1.2.dp,
                        color = Color.White.copy(alpha = 0.14f),
                        shape = bezelShape,
                    ),
            ) {
                // Subtle mock app content rows
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    repeat(4) { idx ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.08f)),
                            )
                            Box(
                                modifier = Modifier
                                    .height(9.dp)
                                    .fillMaxWidth(if (idx % 2 == 0) 0.72f else 0.54f)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(Color.White.copy(alpha = 0.08f)),
                            )
                        }
                    }
                }

                // Live animated Back Arrow drawn right at the mock screen edge
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawBackArrowPreview(
                        styleId = style.id,
                        palette = palette,
                        leftEdge = leftEdge,
                        progress = progress,
                        isActive = isActive,
                        mini = false,
                    )
                }
            }
        }

        // Style metadata badge + title + description on opposite side
        Column(
            modifier = Modifier
                .align(infoAlign)
                .fillMaxWidth(0.44f)
                .padding(horizontal = 16.dp, vertical = 18.dp),
            horizontalAlignment = if (leftEdge) Alignment.End else Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = ambientColor.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, ambientColor.copy(alpha = 0.45f)),
            ) {
                Text(
                    text = stringResource(style.category.labelRes),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                )
            }
            Text(
                text = stringResource(style.titleRes),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = if (leftEdge) TextAlign.End else TextAlign.Start,
            )
            Text(
                text = stringResource(style.subtitleRes),
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.72f),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                textAlign = if (leftEdge) TextAlign.End else TextAlign.Start,
            )
        }
    }
}

@Composable
private fun BackArrowStyleTile(
    option: BackArrowStyleOption,
    selected: Boolean,
    palette: BackArrowPreviewPalette,
    leftEdge: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val borderColor = if (selected) {
        palette.accent
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
    }
    val containerColor = if (selected) {
        palette.accent.copy(alpha = 0.14f)
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = containerColor,
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
        modifier = modifier
            .height(108.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Subtle dark preview well at top
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp)
                    .padding(start = 6.dp, end = 6.dp, top = 6.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF13151B)),
                contentAlignment = Alignment.Center,
            ) {
                if (option.id == 10) {
                    Icon(
                        imageVector = Icons.Rounded.Block,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.55f),
                        modifier = Modifier.size(22.dp),
                    )
                } else {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawBackArrowPreview(
                            styleId = option.id,
                            palette = palette,
                            leftEdge = leftEdge,
                            progress = 0.85f,
                            isActive = true,
                            mini = true,
                        )
                    }
                }
            }

            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(palette.accent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = palette.onAccent,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }

            Text(
                text = stringResource(option.titleRes),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 10.dp),
            )
        }
    }
}

@Composable
private fun StageToggleChip(
    label: String,
    selected: Boolean,
    accented: Boolean = false,
    onClick: () -> Unit,
) {
    val bg = when {
        selected && accented -> MaterialTheme.colorScheme.primaryContainer
        selected -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val fg = when {
        selected && accented -> MaterialTheme.colorScheme.onPrimaryContainer
        selected -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val border = if (selected) {
        BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = border,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(14.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = fg,
            )
        }
    }
}

@Composable
private fun RainbowHueBar(
    hue: Float,
    onHueChange: (Float) -> Unit,
) {
    val thumbColor = Color(hueToArgb(hue))
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val fraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    onHueChange(fraction * 360f)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val fraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                    onHueChange(fraction * 360f)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val barH = 14.dp.toPx()
            val top = (size.height - barH) * 0.5f
            val corner = barH * 0.5f
            drawRoundRect(
                brush = Brush.horizontalGradient(RAINBOW_STOPS),
                topLeft = Offset(0f, top),
                size = Size(size.width, barH),
                cornerRadius = CornerRadius(corner, corner),
            )
            val thumbR = 12.dp.toPx()
            val x = (hue / 360f).coerceIn(0f, 1f) * (size.width - thumbR * 2f) + thumbR
            val cy = size.height * 0.5f
            drawCircle(color = Color.White, radius = thumbR, center = Offset(x, cy))
            drawCircle(color = thumbColor, radius = thumbR - 3.dp.toPx(), center = Offset(x, cy))
        }
    }
}

/**
 * Faithful Compose Canvas mirror of SystemUI BackPanel.kt's 16 styles so both the
 * live hero stage and the 3-column mini-tiles match real swipe-back rendering 1:1.
 */
private fun DrawScope.drawBackArrowPreview(
    styleId: Int,
    palette: BackArrowPreviewPalette,
    leftEdge: Boolean,
    progress: Float,
    isActive: Boolean,
    mini: Boolean,
) {
    if (styleId == 10) return // None

    val p = progress.coerceIn(0f, 1f)
    val dir = if (leftEdge) 1f else -1f // points inward from active edge
    val cy = size.height * 0.5f
    val s = if (mini) 0.72f else 1.0f

    fun dpPx(v: Float) = v.dp.toPx() * s

    // Edge anchor x (0 on left edge, size.width on right edge)
    val edgeX = if (leftEdge) 0f else size.width
    val travel = if (mini) {
        size.width * 0.5f
    } else {
        val margin = dpPx(12f) + dpPx(26f) * p
        if (leftEdge) margin else size.width - margin
    }

    fun drawChevron(cx: Float, halfW: Float, halfH: Float, color: Color, strokePx: Float) {
        val path = Path().apply {
            moveTo(cx - dir * halfW, cy - halfH)
            lineTo(cx + dir * halfW, cy)
            lineTo(cx - dir * halfW, cy + halfH)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }

    val chevW = dpPx(4.5f) + dpPx(1.8f) * p
    val chevH = dpPx(7.5f) + dpPx(1.2f) * p
    val radius = dpPx(19f) * (0.78f + 0.22f * p)
    val alpha = if (mini) 1f else (0.20f + 0.80f * p).coerceIn(0f, 1f)

    when (styleId) {
        // 0: Stock AOSP Material pill
        0 -> {
            val w = dpPx(44f) * (0.75f + 0.25f * p)
            val h = dpPx(40f) * (0.82f + 0.18f * p)
            drawRoundRect(
                color = palette.container.copy(alpha = alpha),
                topLeft = Offset(travel - w * 0.5f, cy - h * 0.5f),
                size = Size(w, h),
                cornerRadius = CornerRadius(h * 0.5f, h * 0.5f),
            )
            drawChevron(travel, chevW, chevH, palette.onContainer.copy(alpha = alpha), dpPx(2.5f))
        }

        // 1: HyperOS curved edge swell
        1 -> {
            val anchor = if (mini) (if (leftEdge) dpPx(8f) else size.width - dpPx(8f)) else edgeX
            val peak = dpPx(28f) * (0.45f + 0.55f * p)
            val span = dpPx(52f)
            val path = Path().apply {
                moveTo(anchor, cy - span)
                cubicTo(anchor, cy - span * 0.42f, anchor + dir * peak, cy - span * 0.32f, anchor + dir * peak, cy)
                cubicTo(anchor + dir * peak, cy + span * 0.32f, anchor, cy + span * 0.42f, anchor, cy + span)
                close()
            }
            val fill = when (palette.colorMode) {
                3 -> palette.accent
                1 -> palette.container
                2 -> Color(0xFF141416)
                else -> Color(0xFF0A0A0D)
            }
            val ink = when (palette.colorMode) {
                3 -> palette.onAccent
                1 -> palette.onContainer
                else -> Color.White
            }
            drawPath(path, fill.copy(alpha = 0.92f * alpha))
            drawPath(path, ink.copy(alpha = 0.22f * alpha), style = Stroke(width = dpPx(1f)))
            drawChevron(anchor + dir * peak * 0.46f, chevW * 0.85f, chevH * 0.85f, ink.copy(alpha = alpha), dpPx(2.3f))
        }

        // 2: One UI floating halo
        2 -> {
            val fill = if (palette.colorMode == 0) Color(0xFF2B2B2E) else palette.container
            val ink = if (palette.colorMode == 0) Color.White else palette.onContainer
            drawCircle(fill.copy(alpha = 0.90f * alpha), radius, Offset(travel, cy))
            drawCircle(
                color = ink.copy(alpha = (if (isActive) 0.48f else 0.20f) * alpha),
                radius = radius - dpPx(0.8f),
                center = Offset(travel, cy),
                style = Stroke(dpPx(1.2f)),
            )
            drawChevron(travel, chevW * 0.9f, chevH * 0.9f, ink.copy(alpha = alpha), dpPx(2.3f))
        }

        // 3: ColorOS / OxygenOS vertical frosted capsule
        3 -> {
            val w = dpPx(28f)
            val h = dpPx(46f) * (0.84f + 0.16f * p)
            val fill = if (palette.colorMode == 0) Color(0xFF23252A) else palette.container
            val ink = if (palette.colorMode == 0) Color.White else palette.onContainer
            drawRoundRect(
                color = fill.copy(alpha = 0.94f * alpha),
                topLeft = Offset(travel - w * 0.5f, cy - h * 0.5f),
                size = Size(w, h),
                cornerRadius = CornerRadius(w * 0.5f, w * 0.5f),
            )
            drawRoundRect(
                color = (if (isActive) palette.accent else ink).copy(alpha = (if (isActive) 0.78f else 0.22f) * alpha),
                topLeft = Offset(travel - w * 0.5f, cy - h * 0.5f),
                size = Size(w, h),
                cornerRadius = CornerRadius(w * 0.5f, w * 0.5f),
                style = Stroke(dpPx(1.1f)),
            )
            drawChevron(travel, chevW * 0.85f, chevH * 0.85f, ink.copy(alpha = alpha), dpPx(2.4f))
        }

        // 4: Nothing OS dot-matrix LED chevron
        4 -> {
            drawCircle(Color(0xFF101012).copy(alpha = 0.95f * alpha), radius, Offset(travel, cy))
            val dotColor = when (palette.colorMode) {
                3, 1 -> palette.accent
                2 -> Color.White
                else -> if (isActive) Color(0xFFD71921) else Color.White
            }
            drawCircle(
                color = dotColor.copy(alpha = (if (isActive) 0.78f else 0.30f) * alpha),
                radius = radius - dpPx(0.8f),
                center = Offset(travel, cy),
                style = Stroke(dpPx(1.1f)),
            )
            drawSevenDots(travel, cy, dir, chevW * 0.9f, chevH * 0.9f, dpPx(1.7f), dotColor, alpha, p)
        }

        // 5: iOS / Liquid Glass specular bubble
        5 -> {
            val tint = if (palette.colorMode == 3 || palette.colorMode == 1) palette.accent else Color.White
            drawCircle(tint.copy(alpha = (if (palette.colorMode == 3) 0.30f else 0.22f) * alpha), radius, Offset(travel, cy))
            drawCircle(Color.White.copy(alpha = 0.16f * alpha), radius * 0.65f, Offset(travel - radius * 0.12f, cy - radius * 0.18f))
            drawCircle(tint.copy(alpha = 0.32f * alpha), radius - dpPx(0.8f), Offset(travel, cy), style = Stroke(dpPx(1.2f)))
            drawArc(
                color = Color.White.copy(alpha = 0.78f * alpha),
                startAngle = -155f,
                sweepAngle = 125f,
                useCenter = false,
                topLeft = Offset(travel - radius + dpPx(0.8f), cy - radius + dpPx(0.8f)),
                size = Size((radius - dpPx(0.8f)) * 2f, (radius - dpPx(0.8f)) * 2f),
                style = Stroke(width = dpPx(1.5f), cap = StrokeCap.Round),
            )
            drawChevron(travel, chevW * 0.95f, chevH * 0.95f, Color.White.copy(alpha = alpha), dpPx(2.4f))
        }

        // 6: Classic bare bending chevron
        6 -> {
            val col = if (palette.colorMode == 0) Color.White else palette.accent
            drawChevron(travel, chevW * 1.25f, chevH * 1.15f, col.copy(alpha = alpha), dpPx(2.8f))
        }

        // 7: Hairline architectural edge bow
        7 -> {
            val anchor = if (mini) (if (leftEdge) dpPx(12f) else size.width - dpPx(12f)) else (edgeX + dir * dpPx(4f))
            val pull = dpPx(20f) * (0.35f + 0.65f * p)
            val span = dpPx(28f)
            val col = if (palette.colorMode == 0) Color.White else palette.accent
            val path = Path().apply {
                moveTo(anchor, cy - span)
                cubicTo(
                    anchor + dir * pull * 0.9f, cy - span * 0.33f,
                    anchor + dir * pull * 0.9f, cy + span * 0.33f,
                    anchor, cy + span,
                )
            }
            drawPath(path, col.copy(alpha = 0.28f * alpha), style = Stroke(dpPx(4.8f), cap = StrokeCap.Round))
            drawPath(path, col.copy(alpha = alpha), style = Stroke(dpPx(2.2f), cap = StrokeCap.Round))
            if (isActive) {
                drawCircle(col.copy(alpha = alpha), dpPx(3.0f), Offset(anchor + dir * pull * 0.68f, cy))
            }
        }

        // 8: Crisp solid Wedge
        8 -> {
            val w = chevW * 1.45f
            val h = chevH * 1.15f
            val path = Path().apply {
                moveTo(travel + dir * w, cy)
                lineTo(travel - dir * w, cy - h)
                lineTo(travel - dir * w * 0.65f, cy)
                lineTo(travel - dir * w, cy + h)
                close()
            }
            drawPath(path, palette.accent.copy(alpha = alpha))
        }

        // 9: Seven Dot Trail
        9 -> {
            val col = if (palette.colorMode == 0) Color.White else palette.accent
            drawSevenDots(travel, cy, dir, chevW * 1.2f, chevH * 1.15f, dpPx(2.0f), col, alpha, p)
        }

        // 11: Ring that fills as you pull
        11 -> {
            val fill = if (isActive) palette.accent else Color(0xFF18181C)
            val ink = if (isActive) palette.onAccent else palette.accent
            drawCircle(fill.copy(alpha = (if (isActive) 0.96f else 0.80f) * alpha), radius, Offset(travel, cy))
            drawCircle(palette.accent.copy(alpha = 0.28f * alpha), radius - dpPx(1.3f), Offset(travel, cy), style = Stroke(dpPx(2.4f)))
            drawArc(
                color = palette.accent.copy(alpha = alpha),
                startAngle = -90f,
                sweepAngle = if (isActive) 360f else max(28f, p * 355f),
                useCenter = false,
                topLeft = Offset(travel - radius + dpPx(1.3f), cy - radius + dpPx(1.3f)),
                size = Size((radius - dpPx(1.3f)) * 2f, (radius - dpPx(1.3f)) * 2f),
                style = Stroke(width = dpPx(2.4f), cap = StrokeCap.Round),
            )
            drawChevron(travel, chevW * 0.9f, chevH * 0.9f, ink.copy(alpha = alpha), dpPx(2.3f))
        }

        // 12: Neon cyber glow
        12 -> {
            val w = chevW * 1.25f
            val h = chevH * 1.15f
            drawChevron(travel, w, h, palette.accent.copy(alpha = 0.18f * alpha), dpPx(12f))
            drawChevron(travel, w, h, palette.accent.copy(alpha = 0.35f * alpha), dpPx(7.5f))
            drawChevron(travel, w, h, palette.accent.copy(alpha = 0.74f * alpha), dpPx(4.2f))
            drawChevron(travel, w, h, Color.White.copy(alpha = alpha), dpPx(2.0f))
        }

        // 13: Elastic stretching Arrow pill
        13 -> {
            val pillH = dpPx(32f)
            val pillW = dpPx(42f) + dpPx(10f) * p
            drawRoundRect(
                color = palette.container.copy(alpha = alpha),
                topLeft = Offset(travel - pillW * 0.5f, cy - pillH * 0.5f),
                size = Size(pillW, pillH),
                cornerRadius = CornerRadius(pillH * 0.5f, pillH * 0.5f),
            )
            val shaftHalf = dpPx(5f) + dpPx(5.5f) * p
            val tipX = travel + dir * shaftHalf
            drawLine(
                color = palette.onContainer.copy(alpha = alpha),
                start = Offset(travel - dir * shaftHalf, cy),
                end = Offset(tipX, cy),
                strokeWidth = dpPx(2.3f),
                cap = StrokeCap.Round,
            )
            val headPath = Path().apply {
                moveTo(tipX - dir * chevW * 0.85f, cy - chevH * 0.78f)
                lineTo(tipX, cy)
                lineTo(tipX - dir * chevW * 0.85f, cy + chevH * 0.78f)
            }
            drawPath(
                path = headPath,
                color = palette.onContainer.copy(alpha = alpha),
                style = Stroke(dpPx(2.3f), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }

        // 14: Pulse expanding sonic ripple
        14 -> {
            val coreR = dpPx(13.5f)
            drawCircle(
                color = palette.accent.copy(alpha = (0.45f - 0.15f * p) * alpha),
                radius = coreR + dpPx(4.5f) + dpPx(6.5f) * p,
                center = Offset(travel, cy),
                style = Stroke(dpPx(1.5f)),
            )
            if (p > 0.35f || isActive) {
                drawCircle(
                    color = palette.accent.copy(alpha = 0.24f * alpha),
                    radius = coreR + dpPx(9.5f) + dpPx(8.5f) * p,
                    center = Offset(travel, cy),
                    style = Stroke(dpPx(1.1f)),
                )
            }
            drawCircle(palette.accent.copy(alpha = alpha), coreR, Offset(travel, cy))
            drawChevron(travel, chevW * 0.82f, chevH * 0.82f, palette.onAccent.copy(alpha = alpha), dpPx(2.2f))
        }

        // 15: Blade dual-layer cyber wing
        15 -> {
            val gap = dpPx(5.5f) + dpPx(3.0f) * p
            val w = chevW * 1.1f
            val h = chevH * 1.15f
            drawChevron(travel - dir * gap, w * 0.88f, h * 0.85f, palette.accent.copy(alpha = (0.38f + 0.22f * p) * alpha), dpPx(2.2f))
            drawChevron(travel + dir * (gap * 0.3f), w, h, palette.accent.copy(alpha = 0.26f * alpha), dpPx(6.0f))
            drawChevron(travel + dir * (gap * 0.3f), w, h, palette.accent.copy(alpha = alpha), dpPx(2.8f))
        }
    }
}

private fun DrawScope.drawSevenDots(
    cx: Float,
    cy: Float,
    dir: Float,
    chevW: Float,
    chevH: Float,
    dotR: Float,
    color: Color,
    alpha: Float,
    progress: Float,
) {
    for (i in 0..3) {
        val t = i / 3f
        val x = cx + dir * (chevW * (1f - 2f * t))
        val y = chevH * t
        val reveal = ((progress * 1.35f) - t * 0.35f).coerceIn(0.35f, 1f)
        val r = dotR * (0.75f + 0.35f * reveal)
        drawCircle(color.copy(alpha = alpha * reveal), r, Offset(x, cy - y))
        if (i > 0) {
            drawCircle(color.copy(alpha = alpha * reveal), r, Offset(x, cy + y))
        }
    }
}
