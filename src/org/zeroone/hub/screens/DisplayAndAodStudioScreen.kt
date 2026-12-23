/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.icu.text.MeasureFormat
import android.icu.util.Measure
import android.icu.util.MeasureUnit
import android.icu.util.ULocale
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Rule
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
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

/** Always-on display hours, extra dim, the battery line and Smart Pixels. */
@Composable
fun DisplayAndAodStudioScreen(onOpenAppRules: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    var aodMode by remember { mutableIntStateOf(readSysInt(context, "zeroone_aod_schedule_mode", 0)) }
    var aodWindow by remember { mutableStateOf(readSysString(context, "zeroone_aod_schedule_window", "07:00-23:00")) }
    var dimWindow by remember { mutableStateOf(readSysString(context, "zeroone_extra_dim_schedule", "")) }
    var barMode by remember { mutableIntStateOf(readSysInt(context, "zeroone_battery_bar_mode", 0)) }
    var barTenthsMm by remember { mutableIntStateOf(readSysInt(context, "zeroone_battery_bar_tenths_mm", 5)) }
    var ringThickness by remember { mutableIntStateOf(readSysInt(context, "zeroone_battery_bar_thickness", 2)) }
    var ringSize by remember { mutableIntStateOf(readSysInt(context, "zeroone_battery_ring_size", 0)) }
    var ringX by remember { mutableIntStateOf(readSysInt(context, "zeroone_battery_ring_x", 0)) }
    var ringY by remember { mutableIntStateOf(readSysInt(context, "zeroone_battery_ring_y", 0)) }
    var spMode by remember { mutableIntStateOf(readSysInt(context, "zeroone_smart_pixels_mode", 0)) }
    var spPct by remember { mutableIntStateOf(readSysInt(context, "zeroone_smart_pixels_pct", 25)) }

    HubPage(title = stringResource(R.string.disp2_title), onBack = onBack) {
        item(key = "daod_aod") {
            HubGroup(stringResource(R.string.disp2_aod)) {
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
                    writeSysInt(context, "zeroone_aod_schedule_mode", it)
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
                        writeSysString(context, "zeroone_aod_schedule_window", it)
                    }
                }
            }
        }
        item(key = "daod_dim") {
            HubGroup(stringResource(R.string.disp2_dim)) {
                HubChoiceRow(
                    title = stringResource(R.string.disp2_dim_when),
                    options = listOf("" to stringResource(R.string.disp2_off)) +
                        (listOf("21:30-06:00", "22:00-06:00", "23:00-06:30") + dimWindow)
                            .filter { it.isNotEmpty() }.distinct().map { it to window(it) },
                    selected = dimWindow,
                    chips = true,
                ) {
                    dimWindow = it
                    writeSysString(context, "zeroone_extra_dim_schedule", it)
                }
            }
        }
        item(key = "daod_bar") {
            HubGroup(stringResource(R.string.disp2_bar)) {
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
                    writeSysInt(context, "zeroone_battery_bar_mode", it)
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
        item(key = "daod_pixels") {
            HubGroup(stringResource(R.string.disp2_sp)) {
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
                    writeSysInt(context, "zeroone_smart_pixels_mode", it)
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
        item(key = "daod_apps") {
            HubGroup(stringResource(R.string.disp2_apps)) {
                HubValueRow(
                    title = stringResource(R.string.sec2_rules),
                    summary = stringResource(R.string.disp2_rules_sub),
                    icon = Icons.Rounded.Rule,
                    onClick = onOpenAppRules,
                )
            }
        }
    }
}
