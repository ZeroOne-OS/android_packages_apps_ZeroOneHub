/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.content.Context
import android.icu.text.MeasureFormat
import android.icu.util.Measure
import android.icu.util.MeasureUnit
import android.icu.util.ULocale
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import kotlin.math.roundToInt
import org.zeroone.hub.R
import org.zeroone.hub.data.readSysInt
import org.zeroone.hub.data.readSysString
import org.zeroone.hub.data.writeSysInt
import org.zeroone.hub.data.writeSysString
import org.zeroone.hub.ui.HubChoiceRow
import org.zeroone.hub.ui.HubGroup
import org.zeroone.hub.ui.HubNoteRow
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.HubSliderRow
import org.zeroone.hub.ui.HubToggleRow
import org.zeroone.hub.ui.HubValueRow

/** "2.5 mm" in the language of the phone. */
private fun millimetres(value: Float): String =
    MeasureFormat.getInstance(ULocale.getDefault(), MeasureFormat.FormatWidth.SHORT)
        .format(Measure(value, MeasureUnit.MILLIMETER))

/** Tenths of a millimetre, written as soon as they change: the ring on the screen follows. */
@Composable
private fun RingSlider(
    title: String,
    tenthsMm: Int,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Int) -> Unit,
) {
    HubSliderRow(
        title = title,
        valueText = millimetres(tenthsMm / 10f),
        value = tenthsMm.toFloat(),
        range = range,
    ) {
        val tenths = it.roundToInt()
        if (tenths != tenthsMm) onChange(tenths)
    }
}

private fun window(raw: String) = raw.replace("-", " – ")

private const val KEY_AOD_WHEN = "zeroone_aod_schedule_mode"
private const val KEY_AOD_HOURS = "zeroone_aod_schedule_window"
private const val KEY_DIM = "zeroone_extra_dim_schedule"
private const val KEY_BATTERY_LINE = "zeroone_battery_bar_mode"
private const val KEY_SMART_PIXELS = "zeroone_smart_pixels_mode"
private const val KEY_MC_ENABLED = "zeroone_motion_cues_enabled"
private const val KEY_MC_DENSITY = "zeroone_motion_cues_density"
private const val KEY_MC_SIZE = "zeroone_motion_cues_size"
private const val KEY_MC_OPACITY = "zeroone_motion_cues_opacity"
private const val KEY_MC_SENSITIVITY = "zeroone_motion_cues_sensitivity"
private const val KEY_MC_RANGE = "zeroone_motion_cues_range"
private const val KEY_MC_COLOR = "zeroone_motion_cues_color"
private const val KEY_MC_AUTO_HIDE = "zeroone_motion_cues_auto_hide"

/** What the always-on display is set to. */
@Composable
internal fun alwaysOnName(context: Context): String = when (readSysInt(context, KEY_AOD_WHEN, 0)) {
    1 -> window(readSysString(context, KEY_AOD_HOURS, "07:00-23:00"))
    2 -> stringResource(R.string.disp2_aod_charging)
    else -> stringResource(R.string.disp2_aod_system)
}

@Composable
fun AlwaysOnScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var aodMode by remember { mutableIntStateOf(readSysInt(context, KEY_AOD_WHEN, 0)) }
    var aodWindow by remember { mutableStateOf(readSysString(context, KEY_AOD_HOURS, "07:00-23:00")) }

    HubPage(title = stringResource(R.string.disp2_aod), onBack = onBack) {
        item(key = "always_on") {
            HubGroup(title = null) {
                HubChoiceRow(
                    title = stringResource(R.string.disp2_aod_when),
                    options = listOf(
                        0 to stringResource(R.string.disp2_aod_system),
                        1 to stringResource(R.string.disp2_aod_hours),
                        2 to stringResource(R.string.disp2_aod_charging),
                    ),
                    selected = aodMode,
                ) {
                    aodMode = it
                    writeSysInt(context, KEY_AOD_WHEN, it)
                }
                if (aodMode == 1) {
                    HubChoiceRow(
                        title = stringResource(R.string.disp2_aod_window),
                        options = (listOf("06:30-22:30", "07:00-23:00", "08:00-23:30") + aodWindow).distinct()
                            .map { it to window(it) },
                        selected = aodWindow,
                        chips = true,
                    ) {
                        aodWindow = it
                        writeSysString(context, KEY_AOD_HOURS, it)
                    }
                }
            }
        }
    }
}

/** The hours of extra dim, or that it is off. */
@Composable
internal fun extraDimName(context: Context): String =
    readSysString(context, KEY_DIM, "").let { if (it.isEmpty()) stringResource(R.string.state_off) else window(it) }

@Composable
fun ExtraDimScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var dimWindow by remember { mutableStateOf(readSysString(context, KEY_DIM, "")) }

    HubPage(title = stringResource(R.string.disp2_dim), onBack = onBack) {
        item(key = "extra_dim") {
            HubGroup(title = null) {
                HubChoiceRow(
                    title = stringResource(R.string.disp2_dim_when),
                    options = listOf("" to stringResource(R.string.disp2_off)) +
                        (listOf("21:30-06:00", "22:00-06:00", "23:00-06:30") + dimWindow)
                            .filter { it.isNotEmpty() }.distinct().map { it to window(it) },
                    selected = dimWindow,
                    chips = true,
                ) {
                    dimWindow = it
                    writeSysString(context, KEY_DIM, it)
                }
            }
        }
    }
}

/** Where the battery line is, or that it is off. */
@Composable
internal fun batteryLineName(context: Context): String = stringResource(
    when (readSysInt(context, KEY_BATTERY_LINE, 0)) {
        1 -> R.string.disp2_bar_top
        2 -> R.string.disp2_bar_ring
        else -> R.string.state_off
    },
)

/** The battery level as a line at the edge of the screen or a ring around the camera. */
@Composable
fun BatteryLineScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var barMode by remember { mutableIntStateOf(readSysInt(context, KEY_BATTERY_LINE, 0)) }
    var barTenthsMm by remember { mutableIntStateOf(readSysInt(context, "zeroone_battery_bar_tenths_mm", 5)) }
    var ringThickness by remember { mutableIntStateOf(readSysInt(context, "zeroone_battery_bar_thickness", 2)) }
    var ringSize by remember { mutableIntStateOf(readSysInt(context, "zeroone_battery_ring_size", 0)) }
    var ringX by remember { mutableIntStateOf(readSysInt(context, "zeroone_battery_ring_x", 0)) }
    var ringY by remember { mutableIntStateOf(readSysInt(context, "zeroone_battery_ring_y", 0)) }

    HubPage(title = stringResource(R.string.menu_battery_line), onBack = onBack) {
        item(key = "battery_line") {
            HubGroup(title = null) {
                HubChoiceRow(
                    title = stringResource(R.string.disp2_bar_where),
                    options = listOf(
                        0 to stringResource(R.string.disp2_off),
                        1 to stringResource(R.string.disp2_bar_top),
                        2 to stringResource(R.string.disp2_bar_ring),
                    ),
                    selected = barMode,
                ) {
                    barMode = it
                    writeSysInt(context, KEY_BATTERY_LINE, it)
                }
                when (barMode) {
                    // A real length: people ask for a bar they can see, not for a number of dp
                    1 -> HubSliderRow(
                        title = stringResource(R.string.disp2_bar_thick),
                        valueText = millimetres(barTenthsMm / 10f),
                        value = barTenthsMm.toFloat(),
                        range = 5f..50f,
                        steps = 8,
                    ) {
                        val tenths = (it / 5f).roundToInt() * 5
                        if (tenths != barTenthsMm) {
                            barTenthsMm = tenths
                            writeSysInt(context, "zeroone_battery_bar_tenths_mm", tenths)
                        }
                    }
                    2 -> {
                        HubSliderRow(
                            title = stringResource(R.string.disp2_bar_thick),
                            valueText = stringResource(R.string.disp2_dp, ringThickness),
                            value = ringThickness.toFloat(),
                            range = 1f..5f,
                            steps = 3,
                        ) {
                            val dp = it.roundToInt()
                            if (dp != ringThickness) {
                                ringThickness = dp
                                writeSysInt(context, "zeroone_battery_bar_thickness", dp)
                            }
                        }
                        HubNoteRow(stringResource(R.string.disp2_ring_note))
                        RingSlider(stringResource(R.string.disp2_ring_size), ringSize, -20f..40f) {
                            ringSize = it
                            writeSysInt(context, "zeroone_battery_ring_size", it)
                        }
                        RingSlider(stringResource(R.string.disp2_ring_x), ringX, -30f..30f) {
                            ringX = it
                            writeSysInt(context, "zeroone_battery_ring_x", it)
                        }
                        RingSlider(stringResource(R.string.disp2_ring_y), ringY, -30f..30f) {
                            ringY = it
                            writeSysInt(context, "zeroone_battery_ring_y", it)
                        }
                        HubValueRow(
                            title = stringResource(R.string.disp2_ring_reset),
                            enabled = ringSize != 0 || ringX != 0 || ringY != 0,
                            chevron = false,
                        ) {
                            ringSize = 0
                            ringX = 0
                            ringY = 0
                            writeSysInt(context, "zeroone_battery_ring_size", 0)
                            writeSysInt(context, "zeroone_battery_ring_x", 0)
                            writeSysInt(context, "zeroone_battery_ring_y", 0)
                        }
                    }
                }
            }
        }
    }
}

/** When Smart Pixels turns pixels off, or that it does not. */
@Composable
internal fun smartPixelsName(context: Context): String = stringResource(
    when (readSysInt(context, KEY_SMART_PIXELS, 0)) {
        1 -> R.string.state_on
        2 -> R.string.disp2_sp_saver
        else -> R.string.state_off
    },
)

@Composable
fun SmartPixelsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var spMode by remember { mutableIntStateOf(readSysInt(context, KEY_SMART_PIXELS, 0)) }
    var spPct by remember { mutableIntStateOf(readSysInt(context, "zeroone_smart_pixels_pct", 25)) }

    HubPage(title = stringResource(R.string.disp2_sp), onBack = onBack) {
        item(key = "smart_pixels") {
            HubGroup(title = null) {
                HubChoiceRow(
                    title = stringResource(R.string.disp2_sp_when),
                    summary = stringResource(R.string.disp2_sp_sub),
                    options = listOf(
                        0 to stringResource(R.string.disp2_off),
                        1 to stringResource(R.string.disp2_sp_on),
                        2 to stringResource(R.string.disp2_sp_saver),
                    ),
                    selected = spMode,
                ) {
                    spMode = it
                    writeSysInt(context, KEY_SMART_PIXELS, it)
                }
                if (spMode != 0) {
                    HubChoiceRow(
                        title = stringResource(R.string.disp2_sp_pct),
                        options = listOf(12, 25, 50).map { it to stringResource(R.string.rules_percent, it) },
                        selected = spPct,
                    ) {
                        spPct = it
                        writeSysInt(context, "zeroone_smart_pixels_pct", it)
                    }
                }
            }
        }
    }
}

internal fun motionCuesOn(context: Context): Boolean = readSysInt(context, KEY_MC_ENABLED, 0) == 1

internal fun setMotionCuesOn(context: Context, on: Boolean): Boolean =
    runCatching {
        Settings.System.putInt(context.contentResolver, KEY_MC_ENABLED, if (on) 1 else 0)
    }.getOrDefault(false)

/** Peripheral dots that mirror vehicle acceleration and turns to reduce motion sickness. */
@Composable
fun MotionCuesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(motionCuesOn(context)) }
    var autoHide by remember { mutableStateOf(readSysInt(context, KEY_MC_AUTO_HIDE, 1) == 1) }
    var density by remember { mutableIntStateOf(readSysInt(context, KEY_MC_DENSITY, 1).coerceIn(0, 2)) }
    var dotSize by remember { mutableIntStateOf(readSysInt(context, KEY_MC_SIZE, 8).coerceIn(6, 12)) }
    var opacity by remember { mutableIntStateOf(readSysInt(context, KEY_MC_OPACITY, 80).coerceIn(30, 100)) }
    var sensitivity by remember { mutableIntStateOf(readSysInt(context, KEY_MC_SENSITIVITY, 1).coerceIn(0, 2)) }
    var rangePct by remember { mutableIntStateOf(readSysInt(context, KEY_MC_RANGE, 100).coerceIn(50, 150)) }
    var colorMode by remember { mutableIntStateOf(readSysInt(context, KEY_MC_COLOR, 0).coerceIn(0, 1)) }

    HubPage(title = stringResource(R.string.mc_title), onBack = onBack) {
        item(key = "mc_main") {
            HubGroup(title = null) {
                HubToggleRow(
                    title = stringResource(R.string.mc_title),
                    summary = stringResource(R.string.mc_enable_summary),
                    checked = enabled,
                ) {
                    enabled = it
                    setMotionCuesOn(context, it)
                }
                HubNoteRow(stringResource(R.string.mc_note))
            }
        }
        if (enabled) {
            item(key = "mc_behavior") {
                HubGroup(title = stringResource(R.string.mc_sec_behavior)) {
                    HubToggleRow(
                        title = stringResource(R.string.mc_auto_hide_title),
                        summary = stringResource(R.string.mc_auto_hide_summary),
                        checked = autoHide,
                    ) {
                        autoHide = it
                        writeSysInt(context, KEY_MC_AUTO_HIDE, if (it) 1 else 0)
                    }
                    HubChoiceRow(
                        title = stringResource(R.string.mc_sensitivity_title),
                        options = listOf(
                            0 to stringResource(R.string.mc_sens_low),
                            1 to stringResource(R.string.mc_sens_balanced),
                            2 to stringResource(R.string.mc_sens_high),
                        ),
                        selected = sensitivity,
                    ) {
                        sensitivity = it
                        writeSysInt(context, KEY_MC_SENSITIVITY, it)
                    }
                    HubSliderRow(
                        title = stringResource(R.string.mc_range_title),
                        summary = stringResource(R.string.mc_range_summary),
                        valueText = stringResource(R.string.rules_percent, rangePct),
                        value = rangePct.toFloat(),
                        range = 50f..150f,
                        steps = 9,
                    ) {
                        val pct = (it / 10f).roundToInt() * 10
                        if (pct != rangePct) {
                            rangePct = pct
                            writeSysInt(context, KEY_MC_RANGE, pct)
                        }
                    }
                }
            }
            item(key = "mc_appearance") {
                HubGroup(title = stringResource(R.string.mc_sec_look)) {
                    HubChoiceRow(
                        title = stringResource(R.string.mc_density_title),
                        options = listOf(
                            0 to stringResource(R.string.mc_density_light),
                            1 to stringResource(R.string.mc_density_standard),
                            2 to stringResource(R.string.mc_density_dense),
                        ),
                        selected = density,
                    ) {
                        density = it
                        writeSysInt(context, KEY_MC_DENSITY, it)
                    }
                    HubSliderRow(
                        title = stringResource(R.string.mc_size_title),
                        valueText = stringResource(R.string.disp2_dp, dotSize),
                        value = dotSize.toFloat(),
                        range = 6f..12f,
                        steps = 5,
                    ) {
                        val dp = it.roundToInt()
                        if (dp != dotSize) {
                            dotSize = dp
                            writeSysInt(context, KEY_MC_SIZE, dp)
                        }
                    }
                    HubSliderRow(
                        title = stringResource(R.string.mc_opacity_title),
                        valueText = stringResource(R.string.rules_percent, opacity),
                        value = opacity.toFloat(),
                        range = 30f..100f,
                        steps = 13,
                    ) {
                        val pct = (it / 5f).roundToInt() * 5
                        if (pct != opacity) {
                            opacity = pct
                            writeSysInt(context, KEY_MC_OPACITY, pct)
                        }
                    }
                    HubChoiceRow(
                        title = stringResource(R.string.mc_color_title),
                        options = listOf(
                            0 to stringResource(R.string.mc_color_adaptive),
                            1 to stringResource(R.string.mc_color_accent),
                        ),
                        selected = colorMode,
                    ) {
                        colorMode = it
                        writeSysInt(context, KEY_MC_COLOR, it)
                    }
                }
            }
        }
    }
}
