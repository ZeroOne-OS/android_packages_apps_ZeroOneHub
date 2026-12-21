/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.BrightnessLow
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.zeroone.hub.R
import org.zeroone.hub.data.ManagedAppInfo
import org.zeroone.hub.data.ZeroOneAppLoader
import org.zeroone.hub.data.readSysInt
import org.zeroone.hub.data.readSysString
import org.zeroone.hub.data.writeSysInt
import org.zeroone.hub.data.writeSysString
import org.zeroone.hub.ui.Haptic
import org.zeroone.hub.ui.HubGlassChip
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.HubSereneSectionCard
import org.zeroone.hub.ui.HubSilkHeroCard
import org.zeroone.hub.ui.rememberHaptic
import org.zeroone.hub.ui.rememberHubSerenePalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DisplayAndAodStudioScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val haptic = rememberHaptic()
    val serene = rememberHubSerenePalette()
    val colors = MaterialTheme.colorScheme

    // #6 Smart AOD Schedule
    var aodMode by remember { mutableIntStateOf(readSysInt(context, "zeroone_aod_schedule_mode", 0)) }
    var aodWindow by remember { mutableStateOf(readSysString(context, "zeroone_aod_schedule_window", "07:00-23:00")) }

    // #7 Scheduled Extra Dim
    var extraDimSched by remember { mutableStateOf(readSysString(context, "zeroone_extra_dim_schedule", "")) }

    // #9 Minimalist Battery Bar / Punch-Hole Ring
    var barMode by remember { mutableIntStateOf(readSysInt(context, "zeroone_battery_bar_mode", 0)) }
    var barThickness by remember { mutableIntStateOf(readSysInt(context, "zeroone_battery_bar_thickness", 2)) }

    // #10 Smart Pixels AMOLED Extender
    var spMode by remember { mutableIntStateOf(readSysInt(context, "zeroone_smart_pixels_mode", 0)) }
    var spPct by remember { mutableIntStateOf(readSysInt(context, "zeroone_smart_pixels_pct", 25)) }

    // #8 Per-App Cutout & Orientation Lock
    var apps by remember { mutableStateOf<List<ManagedAppInfo>>(emptyList()) }
    var cutoutPkgs by remember {
        mutableStateOf(
            readSysString(context, "zeroone_app_cutout_packages")
                .split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        )
    }
    var orientMap by remember {
        mutableStateOf(parseOrientMap(readSysString(context, "zeroone_app_orientation_config")))
    }
    var query by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) { ZeroOneAppLoader.loadUserApps(context) }
    }

    HubPage(
        title = stringResource(R.string.daod_title),
        subtitle = stringResource(R.string.daod_subtitle),
        onBack = onBack,
    ) {
        item(key = "daod_hero") {
            HubSilkHeroCard(serene = serene) {
                HubGlassChip(serene = serene) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = colors.primary, modifier = Modifier.size(14.dp))
                    Text(
                        text = stringResource(R.string.daod_hero_chip),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = serene.heroOnContent,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.daod_hero_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = serene.heroOnContent,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.daod_hero_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = serene.heroOnContent.copy(alpha = 0.78f),
                )
            }
        }

        // #6 Smart AOD Schedule & Charge-Only AOD
        item(key = "daod_aod") {
            HubSereneSectionCard(
                title = stringResource(R.string.daod_aod_title),
                icon = Icons.Rounded.NightlightRound,
                serene = serene,
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        0 to stringResource(R.string.daod_aod_default),
                        1 to stringResource(R.string.daod_aod_scheduled),
                        2 to stringResource(R.string.daod_aod_charging_only),
                    ).forEach { (m, lbl) ->
                        val sel = aodMode == m
                        Surface(
                            onClick = {
                                haptic(Haptic.CLICK)
                                aodMode = m
                                writeSysInt(context, "zeroone_aod_schedule_mode", m)
                            },
                            shape = CircleShape,
                            color = if (sel) serene.tonalActive else serene.well,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = if (sel) BorderStroke(1.dp, colors.primary.copy(alpha = 0.5f)) else null,
                        ) {
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
                if (aodMode == 1) {
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf("06:30-22:30", "07:00-23:00", "08:00-23:30").forEach { win ->
                            val sel = aodWindow == win
                            Surface(
                                onClick = {
                                    haptic(Haptic.CLICK)
                                    aodWindow = win
                                    writeSysString(context, "zeroone_aod_schedule_window", win)
                                },
                                shape = CircleShape,
                                color = if (sel) serene.tonalActive else serene.well,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                border = if (sel) BorderStroke(1.dp, colors.primary.copy(alpha = 0.5f)) else null,
                            ) {
                                Text(
                                    text = win.replace("-", " – "),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // #7 Scheduled Extra Dim
        item(key = "daod_extradim") {
            HubSereneSectionCard(
                title = stringResource(R.string.daod_extradim_title),
                icon = Icons.Rounded.BrightnessLow,
                serene = serene,
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        "" to stringResource(R.string.state_off),
                        "21:30-06:00" to "21:30 – 06:00",
                        "22:00-06:00" to "22:00 – 06:00",
                        "23:00-06:30" to "23:00 – 06:30",
                    ).forEach { (win, lbl) ->
                        val sel = extraDimSched == win
                        Surface(
                            onClick = {
                                haptic(Haptic.CLICK)
                                extraDimSched = win
                                writeSysString(context, "zeroone_extra_dim_schedule", win)
                            },
                            shape = CircleShape,
                            color = if (sel) serene.tonalActive else serene.well,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = if (sel) BorderStroke(1.dp, colors.primary.copy(alpha = 0.5f)) else null,
                        ) {
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }
        }

        // #9 Minimalist Battery Bar & Punch-Hole Ring
        item(key = "daod_battbar") {
            HubSereneSectionCard(
                title = stringResource(R.string.daod_bar_title),
                icon = Icons.Rounded.BatteryFull,
                serene = serene,
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        0 to stringResource(R.string.state_off),
                        1 to stringResource(R.string.daod_bar_top),
                        2 to stringResource(R.string.daod_bar_ring),
                    ).forEach { (m, lbl) ->
                        val sel = barMode == m
                        Surface(
                            onClick = {
                                haptic(Haptic.CLICK)
                                barMode = m
                                writeSysInt(context, "zeroone_battery_bar_mode", m)
                            },
                            shape = CircleShape,
                            color = if (sel) serene.tonalActive else serene.well,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = if (sel) BorderStroke(1.dp, colors.primary.copy(alpha = 0.5f)) else null,
                        ) {
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
                if (barMode != 0) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.daod_bar_thickness, barThickness),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Slider(
                        value = barThickness.toFloat(),
                        onValueChange = {
                            val d = it.roundToInt().coerceIn(1, 5)
                            barThickness = d
                            writeSysInt(context, "zeroone_battery_bar_thickness", d)
                        },
                        valueRange = 1f..5f,
                        steps = 3,
                    )
                }
            }
        }

        // #10 Smart Pixels AMOLED Extender
        item(key = "daod_smartpixels") {
            HubSereneSectionCard(
                title = stringResource(R.string.daod_sp_title),
                icon = Icons.Rounded.GridOn,
                serene = serene,
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        0 to stringResource(R.string.state_off),
                        1 to stringResource(R.string.daod_sp_on),
                        2 to stringResource(R.string.daod_sp_auto_saver),
                    ).forEach { (m, lbl) ->
                        val sel = spMode == m
                        Surface(
                            onClick = {
                                haptic(Haptic.CLICK)
                                spMode = m
                                writeSysInt(context, "zeroone_smart_pixels_mode", m)
                            },
                            shape = CircleShape,
                            color = if (sel) serene.tonalActive else serene.well,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = if (sel) BorderStroke(1.dp, colors.primary.copy(alpha = 0.5f)) else null,
                        ) {
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
                if (spMode != 0) {
                    Spacer(Modifier.height(10.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(12, 25, 50).forEach { pct ->
                            val sel = spPct == pct
                            Surface(
                                onClick = {
                                    haptic(Haptic.CLICK)
                                    spPct = pct
                                    writeSysInt(context, "zeroone_smart_pixels_pct", pct)
                                },
                                shape = CircleShape,
                                color = if (sel) serene.tonalActive else serene.well,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                border = if (sel) BorderStroke(1.dp, colors.primary.copy(alpha = 0.5f)) else null,
                            ) {
                                Text(
                                    text = "$pct% pixels off",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // #8 Per-App Cutout & Orientation Lock
        item(key = "daod_cutout") {
            HubSereneSectionCard(
                title = stringResource(R.string.daod_cutout_title),
                icon = Icons.Rounded.Fullscreen,
                serene = serene,
            ) {
                HubAppSearchBar(query = query, onQueryChange = { query = it }, serene = serene)
                Spacer(Modifier.height(10.dp))
                val filtered = remember(apps, query, cutoutPkgs, orientMap) {
                    apps.filter {
                        query.isBlank() || it.label.contains(query, true) || it.packageName.contains(query, true)
                    }.sortedWith(
                        compareByDescending<ManagedAppInfo> {
                            it.packageName in cutoutPkgs || it.packageName in orientMap
                        }.thenBy { it.label.lowercase() }
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    filtered.take(35).forEach { app ->
                        val forceCutout = app.packageName in cutoutPkgs
                        val ori = orientMap[app.packageName] ?: 0
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = serene.well,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = if (forceCutout || ori != 0) BorderStroke(1.dp, colors.primary.copy(alpha = 0.45f)) else null,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                AppIconSmall(app)
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Surface(
                                    onClick = {
                                        haptic(Haptic.CLICK)
                                        val next = cutoutPkgs.toMutableSet()
                                        if (forceCutout) next.remove(app.packageName) else next.add(app.packageName)
                                        cutoutPkgs = next
                                        writeSysString(context, "zeroone_app_cutout_packages", next.sorted().joinToString(","))
                                    },
                                    shape = CircleShape,
                                    color = if (forceCutout) serene.tonalActive else serene.card,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                ) {
                                    Text(
                                        text = stringResource(R.string.daod_chip_cutout),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (forceCutout) colors.primary else colors.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    )
                                }
                                Surface(
                                    onClick = {
                                        haptic(Haptic.CLICK)
                                        val nextOri = (ori + 1) % 3
                                        val next = orientMap.toMutableMap()
                                        if (nextOri == 0) next.remove(app.packageName) else next[app.packageName] = nextOri
                                        orientMap = next
                                        writeSysString(
                                            context,
                                            "zeroone_app_orientation_config",
                                            next.entries.joinToString(",") { "${it.key}:${it.value}" },
                                        )
                                    },
                                    shape = CircleShape,
                                    color = if (ori != 0) serene.tonalActive else serene.card,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                ) {
                                    Text(
                                        text = when (ori) {
                                            1 -> stringResource(R.string.daod_ori_port)
                                            2 -> stringResource(R.string.daod_ori_land)
                                            else -> stringResource(R.string.daod_ori_auto)
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (ori != 0) colors.primary else colors.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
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

private fun parseOrientMap(raw: String): Map<String, Int> {
    if (raw.isBlank()) return emptyMap()
    val out = LinkedHashMap<String, Int>()
    raw.split(",").forEach { token ->
        val p = token.trim().split(":")
        if (p.size == 2 && p[0].isNotBlank()) {
            val o = p[1].toIntOrNull()
            if (o == 1 || o == 2) out[p[0]] = o
        }
    }
    return out
}
