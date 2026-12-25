/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.content.ContentResolver
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import org.json.JSONObject
import org.zeroone.hub.R
import org.zeroone.hub.ui.Haptic
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.rememberHaptic
import org.zeroone.support.expressive.ConnectedGroup
import org.zeroone.support.expressive.ConnectedNavRow
import org.zeroone.support.expressive.ExpressiveSwitch
import org.zeroone.support.expressive.ExpressiveTone
import org.zeroone.support.expressive.connectedItemShape

private const val KEY_THEME_STYLE = "android.theme.customization.theme_style"
private const val KEY_COLOR_SOURCE = "android.theme.customization.color_source"
private const val KEY_SYSTEM_PALETTE = "android.theme.customization.system_palette"
private const val KEY_ACCENT_COLOR = "android.theme.customization.accent_color"
private const val KEY_SEED_COLORS = "android.theme.customization.seed_color_list"
private const val KEY_BG_COLOR = "android.theme.customization.bg_color"
private const val KEY_LUMINANCE = "android.theme.customization.luminance_factor"
private const val KEY_CHROMA = "android.theme.customization.chroma_factor"
private const val KEY_WHOLE_PALETTE = "android.theme.customization.whole_palette"
private const val KEY_TINT_BG = "android.theme.customization.tint_background"
private const val KEY_TIMESTAMP = "_applied_timestamp"

private data class MonetState(
    val themeStyle: String = "TONAL_SPOT",
    val customAccentHex: String? = null,
    val customBgColor: Int? = null,
    val luminance: Float = 1.0f,
    val chroma: Float = 1.0f,
    val wholePalette: Boolean = false,
    val tintBackground: Boolean = false,
)

private val THEME_STYLES = listOf(
    "TONAL_SPOT" to R.string.monet_style_tonal_spot,
    "VIBRANT" to R.string.monet_style_vibrant,
    "EXPRESSIVE" to R.string.monet_style_expressive,
    "SPRITZ" to R.string.monet_style_spritz,
    "RAINBOW" to R.string.monet_style_rainbow,
    "FRUIT_SALAD" to R.string.monet_style_fruit_salad,
    "MONOCHROMATIC" to R.string.monet_style_monochrome,
    "FIDELITY" to R.string.monet_style_fidelity,
    "CMF" to R.string.monet_style_cmf,
)

private val ACCENT_SWATCHES = listOf(
    Color(0xFF3959D6), // ZeroOne Cobalt
    Color(0xFF0A84FF), // iOS Blue
    Color(0xFF00A896), // Teal Mint
    Color(0xFF2E7D32), // Emerald
    Color(0xFF7B4DFF), // Electric Violet
    Color(0xFFD81B60), // Berry Pink
    Color(0xFFE65100), // Sunset Orange
    Color(0xFFE53935), // Crimson
    Color(0xFFF9A825), // Solar Amber
    Color(0xFF546E7A), // Slate Steel
)

private val BG_SWATCHES = listOf(
    Color(0xFF000000), // Pure AMOLED
    Color(0xFF0F131C), // Midnight Slate
    Color(0xFF141218), // Obsidian Violet
    Color(0xFF0D1716), // Deep Pine
    Color(0xFF1A1412), // Espresso
    Color(0xFF111827), // Ink Navy
)

private fun readMonetJson(cr: ContentResolver, userId: Int): JSONObject {
    val raw = Settings.Secure.getStringForUser(
        cr,
        Settings.Secure.THEME_CUSTOMIZATION_OVERLAY_PACKAGES,
        userId,
    )
    return runCatching {
        if (raw.isNullOrBlank()) JSONObject() else JSONObject(raw)
    }.getOrElse { JSONObject() }
}

private fun loadMonetState(cr: ContentResolver, userId: Int): MonetState {
    val obj = readMonetJson(cr, userId)
    val source = obj.optString(KEY_COLOR_SOURCE, "home_wallpaper")
    val hex = if (source == "preset") {
        obj.optString(KEY_ACCENT_COLOR, "").ifBlank { obj.optString(KEY_SYSTEM_PALETTE, "") }
            .takeIf { it.isNotBlank() }
    } else {
        null
    }
    val bg = obj.optInt(KEY_BG_COLOR, 0).takeIf { it != 0 }
    return MonetState(
        themeStyle = obj.optString(KEY_THEME_STYLE, "TONAL_SPOT").ifBlank { "TONAL_SPOT" },
        customAccentHex = hex,
        customBgColor = bg,
        luminance = obj.optDouble(KEY_LUMINANCE, 1.0).toFloat().coerceIn(0.5f, 1.5f),
        chroma = obj.optDouble(KEY_CHROMA, 1.0).toFloat().coerceIn(0.5f, 2.0f),
        wholePalette = obj.optInt(KEY_WHOLE_PALETTE, 0) == 1,
        tintBackground = obj.optInt(KEY_TINT_BG, 0) == 1,
    )
}

private fun saveMonetState(cr: ContentResolver, userId: Int, state: MonetState) {
    val obj = readMonetJson(cr, userId)
    obj.put(KEY_THEME_STYLE, state.themeStyle)
    if (state.customAccentHex != null) {
        obj.put(KEY_COLOR_SOURCE, "preset")
        obj.put(KEY_SYSTEM_PALETTE, state.customAccentHex)
        obj.put(KEY_ACCENT_COLOR, state.customAccentHex)
    } else {
        obj.put(KEY_COLOR_SOURCE, "home_wallpaper")
        obj.remove(KEY_SYSTEM_PALETTE)
        obj.remove(KEY_ACCENT_COLOR)
        // Android 17 QPR2 keeps the seeds here. Without the list it takes the wallpaper's.
        obj.remove(KEY_SEED_COLORS)
    }
    if (state.customBgColor != null) {
        obj.put(KEY_BG_COLOR, state.customBgColor)
    } else {
        obj.remove(KEY_BG_COLOR)
    }
    obj.put(KEY_LUMINANCE, state.luminance.toDouble())
    obj.put(KEY_CHROMA, state.chroma.toDouble())
    obj.put(KEY_WHOLE_PALETTE, if (state.wholePalette) 1 else 0)
    obj.put(KEY_TINT_BG, if (state.tintBackground) 1 else 0)
    obj.put(KEY_TIMESTAMP, System.currentTimeMillis())
    Settings.Secure.putStringForUser(
        cr,
        Settings.Secure.THEME_CUSTOMIZATION_OVERLAY_PACKAGES,
        obj.toString(),
        userId,
    )
}

private fun colorToHex6(color: Color): String = String.format("%06X", color.toArgb() and 0xFFFFFF)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MonetEngineScreen(
    onOpenGradients: () -> Unit = {},
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val userId = context.userId
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme

    var state by remember { mutableStateOf(loadMonetState(cr, userId)) }
    var lumDraft by remember(state.luminance) { mutableFloatStateOf(state.luminance) }
    var chromaDraft by remember(state.chroma) { mutableFloatStateOf(state.chroma) }

    fun update(next: MonetState) {
        state = next
        saveMonetState(cr, userId, next)
    }

    HubPage(
        title = stringResource(R.string.home_theme_colors_title),
        subtitle = stringResource(R.string.monet_subtitle),
        onBack = onBack,
    ) {
        // 1. Live Monet Palette Preview
        item(key = "monet_preview") {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = colors.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = stringResource(R.string.monet_live_palette),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(
                            colors.primary to colors.onPrimary,
                            colors.primaryContainer to colors.onPrimaryContainer,
                            colors.secondary to colors.onSecondary,
                            colors.tertiary to colors.onTertiary,
                            colors.tertiaryContainer to colors.onTertiaryContainer,
                        ).forEachIndexed { idx, (bg, fg) ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(bg),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = listOf("P", "PC", "S", "T", "TC")[idx],
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = fg,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Theme Style (Algorithm)
        item(key = "monet_styles") {
            ConnectedGroup(label = stringResource(R.string.monet_section_style)) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = colors.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        THEME_STYLES.forEach { (styleKey, labelRes) ->
                            val selected = state.themeStyle == styleKey
                            Surface(
                                onClick = {
                                    haptic(Haptic.CLICK)
                                    update(state.copy(themeStyle = styleKey))
                                },
                                shape = CircleShape,
                                color = if (selected) colors.primary else colors.surfaceContainerHighest,
                            ) {
                                Text(
                                    text = stringResource(labelRes),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Accent Color Source (Wallpaper vs Custom Swatch)
        item(key = "monet_accent") {
            ConnectedGroup(label = stringResource(R.string.monet_section_accent)) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = colors.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            val isWallpaper = state.customAccentHex == null
                            Surface(
                                onClick = {
                                    haptic(Haptic.CLICK)
                                    update(state.copy(customAccentHex = null))
                                },
                                shape = CircleShape,
                                color = if (isWallpaper) colors.primary else colors.surfaceContainerHighest,
                                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 42.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = stringResource(R.string.monet_source_wallpaper),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isWallpaper) colors.onPrimary else colors.onSurfaceVariant,
                                    )
                                }
                            }
                            Surface(
                                onClick = {
                                    haptic(Haptic.CLICK)
                                    val fallback = state.customAccentHex ?: colorToHex6(ACCENT_SWATCHES.first())
                                    update(state.copy(customAccentHex = fallback))
                                },
                                shape = CircleShape,
                                color = if (!isWallpaper) colors.primary else colors.surfaceContainerHighest,
                                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 42.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = stringResource(R.string.monet_source_custom),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (!isWallpaper) colors.onPrimary else colors.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ACCENT_SWATCHES.forEach { swatch ->
                                val hex = colorToHex6(swatch)
                                val selected = state.customAccentHex.equals(hex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(swatch)
                                        .clickable {
                                            haptic(Haptic.CLICK)
                                            update(state.copy(customAccentHex = hex))
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Luminance & Chroma Tuning
        item(key = "monet_tuning") {
            ConnectedGroup(label = stringResource(R.string.monet_section_tuning)) {
                Surface(
                    shape = connectedItemShape(0, 4),
                    color = colors.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.monet_luminance_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface,
                            )
                            Text(
                                text = "${(lumDraft * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.primary,
                            )
                        }
                        Slider(
                            value = lumDraft,
                            onValueChange = { lumDraft = it },
                            onValueChangeFinished = {
                                haptic(Haptic.CLICK)
                                update(state.copy(luminance = (lumDraft * 20f).roundToInt() / 20f))
                            },
                            valueRange = 0.5f..1.5f,
                            steps = 19,
                        )
                    }
                }
                Surface(
                    shape = connectedItemShape(1, 4),
                    color = colors.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.monet_chroma_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface,
                            )
                            Text(
                                text = "${(chromaDraft * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.primary,
                            )
                        }
                        Slider(
                            value = chromaDraft,
                            onValueChange = { chromaDraft = it },
                            onValueChangeFinished = {
                                haptic(Haptic.CLICK)
                                update(state.copy(chroma = (chromaDraft * 20f).roundToInt() / 20f))
                            },
                            valueRange = 0.5f..2.0f,
                            steps = 29,
                        )
                    }
                }
                Surface(
                    shape = connectedItemShape(2, 4),
                    color = colors.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = stringResource(R.string.monet_whole_palette_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.monet_whole_palette_summary),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                        ExpressiveSwitch(
                            checked = state.wholePalette,
                            onCheckedChange = { checked ->
                                haptic(if (checked) Haptic.TOGGLE_ON else Haptic.TOGGLE_OFF)
                                update(state.copy(wholePalette = checked))
                            },
                        )
                    }
                }
                Surface(
                    shape = connectedItemShape(3, 4),
                    color = colors.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = stringResource(R.string.monet_tint_bg_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.monet_tint_bg_summary),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                        ExpressiveSwitch(
                            checked = state.tintBackground,
                            onCheckedChange = { checked ->
                                haptic(if (checked) Haptic.TOGGLE_ON else Haptic.TOGGLE_OFF)
                                update(state.copy(tintBackground = checked))
                            },
                        )
                    }
                }
            }
        }

        // 5. Optional Custom Background Color
        item(key = "monet_bg") {
            ConnectedGroup(label = stringResource(R.string.monet_section_bg)) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = colors.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.monet_custom_bg_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface,
                            )
                            ExpressiveSwitch(
                                checked = state.customBgColor != null,
                                onCheckedChange = { checked ->
                                    haptic(if (checked) Haptic.TOGGLE_ON else Haptic.TOGGLE_OFF)
                                    update(
                                        state.copy(
                                            customBgColor = if (checked) BG_SWATCHES.first().toArgb() else null,
                                        ),
                                    )
                                },
                            )
                        }
                        if (state.customBgColor != null) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                BG_SWATCHES.forEach { swatch ->
                                    val argb = swatch.toArgb()
                                    val selected = state.customBgColor == argb
                                    Surface(
                                        onClick = {
                                            haptic(Haptic.CLICK)
                                            update(state.copy(customBgColor = argb))
                                        },
                                        shape = CircleShape,
                                        color = swatch,
                                        border = if (selected) BorderStroke(2.5.dp, colors.primary) else null,
                                        modifier = Modifier.size(40.dp),
                                    ) {
                                        if (selected) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(18.dp),
                                                )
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

        // 6. UI Gradients sub-page
        item(key = "monet_gradients") {
            ConnectedGroup(label = stringResource(R.string.monet_gradients_section)) {
                ConnectedNavRow(
                    title = stringResource(R.string.monet_gradients_title),
                    summary = stringResource(R.string.monet_gradients_summary),
                    icon = Icons.Rounded.Gradient,
                    tone = ExpressiveTone.CORAL,
                    index = 0,
                    count = 1,
                    onClick = onOpenGradients,
                )
            }
        }

        // 7. Reset to Default
        item(key = "monet_reset") {
            FilledTonalButton(
                onClick = {
                    haptic(Haptic.CLICK)
                    val defaults = MonetState()
                    update(defaults)
                    Toast.makeText(context, R.string.monet_reset_done, Toast.LENGTH_SHORT).show()
                },
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
            ) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.monet_reset_action))
            }
        }
    }
}
