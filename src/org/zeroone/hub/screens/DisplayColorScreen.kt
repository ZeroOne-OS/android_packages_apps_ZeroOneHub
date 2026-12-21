/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.content.ContentResolver
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import org.zeroone.hub.R
import org.zeroone.hub.ui.HubGlassChip
import org.zeroone.hub.ui.HubGroup
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.HubSereneSectionCard
import org.zeroone.hub.ui.HubSilkHeroCard
import org.zeroone.hub.ui.HubValueRow
import org.zeroone.hub.ui.rememberHubSerenePalette
import org.zeroone.support.expressive.Haptic
import org.zeroone.support.expressive.rememberHaptic

internal const val KEY_COLOR_RGB = "zeroone_color_rgb"
internal const val KEY_COLOR_SATURATION = "zeroone_color_saturation"

private data class ColorPreset(
    val id: String,
    @StringRes val titleRes: Int,
    val r: Int,
    val g: Int,
    val b: Int,
    val sat: Int,
)

private val COLOR_PRESETS = listOf(
    ColorPreset("natural", R.string.dcolor_preset_natural, 100, 100, 100, 100),
    ColorPreset("cool", R.string.dcolor_preset_cool, 94, 98, 100, 104),
    ColorPreset("warm", R.string.dcolor_preset_warm, 100, 95, 86, 98),
    ColorPreset("vivid", R.string.dcolor_preset_vivid, 100, 100, 100, 122),
    ColorPreset("cinema", R.string.dcolor_preset_cinema, 100, 97, 92, 92),
)

private fun parseRgbSetting(cr: ContentResolver): Triple<Int, Int, Int> {
    val raw = runCatching { Settings.System.getString(cr, KEY_COLOR_RGB) }.getOrNull()
    val parts = raw?.split(",")
    if (parts != null && parts.size == 3) {
        val r = parts[0].trim().toIntOrNull()?.coerceIn(50, 100)
        val g = parts[1].trim().toIntOrNull()?.coerceIn(50, 100)
        val b = parts[2].trim().toIntOrNull()?.coerceIn(50, 100)
        if (r != null && g != null && b != null) return Triple(r, g, b)
    }
    return Triple(100, 100, 100)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DisplayColorScreen(onOpenAppRules: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    val serene = rememberHubSerenePalette()

    val initRgb = remember { parseRgbSetting(cr) }
    var redPct by remember { mutableIntStateOf(initRgb.first) }
    var greenPct by remember { mutableIntStateOf(initRgb.second) }
    var bluePct by remember { mutableIntStateOf(initRgb.third) }
    var satPct by remember {
        mutableIntStateOf(
            runCatching { Settings.System.getInt(cr, KEY_COLOR_SATURATION, 100) }
                .getOrDefault(100).coerceIn(0, 150),
        )
    }

    DisposableEffect(cr) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                val rgb = parseRgbSetting(cr)
                redPct = rgb.first
                greenPct = rgb.second
                bluePct = rgb.third
                satPct = runCatching { Settings.System.getInt(cr, KEY_COLOR_SATURATION, 100) }
                    .getOrDefault(100).coerceIn(0, 150)
            }
        }
        runCatching {
            cr.registerContentObserver(Settings.System.getUriFor(KEY_COLOR_RGB), false, observer)
            cr.registerContentObserver(Settings.System.getUriFor(KEY_COLOR_SATURATION), false, observer)
        }
        onDispose { cr.unregisterContentObserver(observer) }
    }

    fun persistColor(r: Int, g: Int, b: Int, sat: Int) {
        redPct = r.coerceIn(50, 100)
        greenPct = g.coerceIn(50, 100)
        bluePct = b.coerceIn(50, 100)
        satPct = sat.coerceIn(0, 150)
        runCatching {
            Settings.System.putString(cr, KEY_COLOR_RGB, "$redPct,$greenPct,$bluePct")
            Settings.System.putInt(cr, KEY_COLOR_SATURATION, satPct)
        }
    }

    val isColorCustomized = redPct != 100 || greenPct != 100 || bluePct != 100 || satPct != 100

    HubPage(
        title = stringResource(R.string.dcolor_title),
        subtitle = stringResource(R.string.dcolor_subtitle),
        onBack = onBack,
        bottomContentPadding = 112.dp,
    ) {
        // 1. Hero with Color Reference Swatches
        item(key = "dcolor_hero") {
            HubSilkHeroCard(serene = serene) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HubGlassChip(serene = serene) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "RGB $redPct/$greenPct/$bluePct · ${satPct}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = serene.heroOnContent,
                            )
                        }
                    }
                    if (isColorCustomized) {
                        Surface(
                            shape = CircleShape,
                            color = colors.primary.copy(alpha = 0.16f),
                            onClick = {
                                haptic(Haptic.CLICK)
                                persistColor(100, 100, 100, 100)
                            },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = stringResource(R.string.haptics_reset),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.primary,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Color reference calibration strip (live hardware DPU reflects immediately)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xFFE53935),
                                    Color(0xFFFB8C00),
                                    Color(0xFFFDD835),
                                    Color(0xFF43A047),
                                    Color(0xFF00ACC1),
                                    Color(0xFF1E88E5),
                                    Color(0xFF8E24AA),
                                ),
                            ),
                        ),
                )
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xFF121212),
                                    Color(0xFF5A5A5A),
                                    Color(0xFFBDBDBD),
                                    Color(0xFFFFFFFF),
                                ),
                            ),
                        ),
                )
            }
        }

        // 2. Presets + RGB & Saturation Sliders
        item(key = "dcolor_calibration") {
            HubSereneSectionCard(
                title = stringResource(R.string.dcolor_calibration_title),
                icon = Icons.Rounded.Tune,
                serene = serene,
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    COLOR_PRESETS.forEach { p ->
                        val selected = redPct == p.r && greenPct == p.g && bluePct == p.b && satPct == p.sat
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) colors.primary else colors.surfaceContainerHighest,
                            modifier = Modifier.clickable {
                                haptic(Haptic.CLICK)
                                persistColor(p.r, p.g, p.b, p.sat)
                            },
                        ) {
                            Text(
                                text = stringResource(p.titleRes),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                RgbChannelSlider(
                    label = stringResource(R.string.dcolor_red),
                    value = redPct,
                    tint = Color(0xFFE53935),
                    onValueChange = { persistColor(it, greenPct, bluePct, satPct) },
                )
                RgbChannelSlider(
                    label = stringResource(R.string.dcolor_green),
                    value = greenPct,
                    tint = Color(0xFF43A047),
                    onValueChange = { persistColor(redPct, it, bluePct, satPct) },
                )
                RgbChannelSlider(
                    label = stringResource(R.string.dcolor_blue),
                    value = bluePct,
                    tint = Color(0xFF1E88E5),
                    onValueChange = { persistColor(redPct, greenPct, it, satPct) },
                )

                Spacer(Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(R.string.dcolor_saturation),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface,
                        )
                    }
                    Text(
                        text = "$satPct%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary,
                    )
                }
                Slider(
                    value = satPct.toFloat(),
                    onValueChange = { persistColor(redPct, greenPct, bluePct, it.roundToInt()) },
                    valueRange = 0f..150f,
                )
            }
        }

        item(key = "dcolor_reading") {
            HubGroup(title = null) {
                HubValueRow(
                    title = stringResource(R.string.dcolor2_reading),
                    summary = stringResource(R.string.dcolor2_reading_sub),
                    icon = Icons.Rounded.MenuBook,
                    onClick = onOpenAppRules,
                )
            }
        }
    }
}

@Composable
private fun RgbChannelSlider(
    label: String,
    value: Int,
    tint: Color,
    onValueChange: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = tint,
        )
        Text(
            text = "$value%",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = tint,
        )
    }
    Slider(
        value = value.toFloat(),
        onValueChange = { onValueChange(it.roundToInt()) },
        valueRange = 50f..100f,
        colors = SliderDefaults.colors(
            thumbColor = tint,
            activeTrackColor = tint,
        ),
    )
}
