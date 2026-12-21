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
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.NetworkCell
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.zeroone.hub.R
import org.zeroone.hub.data.HotspotGuardStore
import org.zeroone.hub.data.HotspotGuardStore.LiveHotspotState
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
import org.zeroone.support.expressive.ExpressiveSwitch

private const val KEY_SMART5G_ENABLED = "zeroone_smart_5g_enabled"
private const val KEY_SMART5G_DOWNSHIFTED = "zeroone_smart_5g_downshifted"
private const val KEY_SMART5G_CONFIG = "zeroone_smart_5g_config"
private const val KEY_HOTSPOT_CONFIG = "zeroone_hotspot_guard_config"

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Smart5gScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val haptic = rememberHaptic()
    val serene = rememberHubSerenePalette()
    val colors = MaterialTheme.colorScheme

    var enabled by remember { mutableStateOf(readSysInt(context, KEY_SMART5G_ENABLED, 0) == 1) }
    val downshifted = remember(enabled) { readSysInt(context, KEY_SMART5G_DOWNSHIFTED, 0) == 1 }
    val initCfg = remember {
        runCatching { JSONObject(readSysString(context, KEY_SMART5G_CONFIG, "{}")) }
            .getOrElse { JSONObject() }
    }
    var screenOffMin by remember { mutableIntStateOf(initCfg.optInt("screenOffMin", 2)) }
    var lowBatteryPct by remember { mutableIntStateOf(initCfg.optInt("lowBatteryPct", 25)) }
    var keepOnCharging by remember { mutableStateOf(initCfg.optBoolean("keepOnCharging", true)) }

    fun saveCfg() {
        val j = JSONObject().apply {
            put("screenOffMin", screenOffMin)
            put("lowBatteryPct", lowBatteryPct)
            put("keepOnCharging", keepOnCharging)
        }
        writeSysString(context, KEY_SMART5G_CONFIG, j.toString())
    }

    HubPage(
        title = stringResource(R.string.s5g_title),
        subtitle = stringResource(R.string.s5g_subtitle),
        onBack = onBack,
    ) {
        item(key = "s5g_hero") {
            HubSilkHeroCard(serene = serene) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HubGlassChip(serene = serene) {
                        Icon(
                            imageVector = Icons.Rounded.NetworkCell,
                            contentDescription = null,
                            tint = if (enabled) serene.okDot else colors.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = when {
                                !enabled -> stringResource(R.string.state_off)
                                downshifted -> stringResource(R.string.s5g_status_4g)
                                else -> stringResource(R.string.s5g_status_active)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = serene.heroOnContent,
                        )
                    }
                    ExpressiveSwitch(
                        checked = enabled,
                        onCheckedChange = { on ->
                            haptic(if (on) Haptic.TOGGLE_ON else Haptic.TOGGLE_OFF)
                            enabled = on
                            writeSysInt(context, KEY_SMART5G_ENABLED, if (on) 1 else 0)
                        },
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.s5g_hero_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = serene.heroOnContent,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.s5g_hero_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = serene.heroOnContent.copy(alpha = 0.78f),
                )
            }
        }

        item(key = "s5g_rules") {
            HubSereneSectionCard(
                title = stringResource(R.string.s5g_sec_rules),
                icon = Icons.Rounded.Tune,
                serene = serene,
            ) {
                Text(
                    text = stringResource(R.string.s5g_screen_off_label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(0, 1, 2, 5, 10).forEach { m ->
                        val sel = screenOffMin == m
                        Surface(
                            onClick = {
                                haptic(Haptic.CLICK)
                                screenOffMin = m
                                saveCfg()
                            },
                            shape = CircleShape,
                            color = if (sel) serene.tonalActive else serene.well,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = if (sel) BorderStroke(1.dp, colors.primary.copy(alpha = 0.5f)) else null,
                        ) {
                            Text(
                                text = if (m == 0) stringResource(R.string.sleep_delay_instant) else "${m}m",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (sel) colors.onSurface else colors.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.s5g_low_batt_label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(0, 15, 20, 25, 30, 40).forEach { pct ->
                        val sel = lowBatteryPct == pct
                        Surface(
                            onClick = {
                                haptic(Haptic.CLICK)
                                lowBatteryPct = pct
                                saveCfg()
                            },
                            shape = CircleShape,
                            color = if (sel) serene.tonalActive else serene.well,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = if (sel) BorderStroke(1.dp, colors.primary.copy(alpha = 0.5f)) else null,
                        ) {
                            Text(
                                text = if (pct == 0) stringResource(R.string.state_off) else "≤ $pct%",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (sel) colors.onSurface else colors.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                SleepToggleRow(
                    icon = Icons.Rounded.BatteryChargingFull,
                    title = stringResource(R.string.s5g_keep_charging_title),
                    subtitle = stringResource(R.string.s5g_keep_charging_sub),
                    checked = keepOnCharging,
                    serene = serene,
                ) {
                    keepOnCharging = it
                    saveCfg()
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HotspotGuardScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val haptic = rememberHaptic()
    val serene = rememberHubSerenePalette()
    val colors = MaterialTheme.colorScheme

    val initCfg = remember {
        runCatching { JSONObject(readSysString(context, KEY_HOTSPOT_CONFIG, "{}")) }
            .getOrElse { JSONObject() }
    }
    var dataLimitMb by remember { mutableIntStateOf(initCfg.optInt("dataLimitMb", 0)) }
    var idleOffMin by remember { mutableIntStateOf(initCfg.optInt("idleOffMin", 5)) }
    var live by remember { mutableStateOf(LiveHotspotState(false, 0L, 0L, 0, emptyList())) }

    LaunchedEffect(Unit) {
        while (true) {
            live = withContext(Dispatchers.IO) { HotspotGuardStore.loadLive() }
            delay(if (live.active) 3000L else 6000L)
        }
    }

    fun saveCfg() {
        val j = JSONObject().apply {
            put("dataLimitMb", dataLimitMb)
            put("idleOffMin", idleOffMin)
        }
        writeSysString(context, KEY_HOTSPOT_CONFIG, j.toString())
    }

    HubPage(
        title = stringResource(R.string.hs_title),
        subtitle = stringResource(R.string.hs_subtitle),
        onBack = onBack,
    ) {
        item(key = "hs_hero") {
            HubSilkHeroCard(serene = serene) {
                HubGlassChip(serene = serene) {
                    Icon(
                        imageVector = Icons.Rounded.WifiTethering,
                        contentDescription = null,
                        tint = if (live.active) serene.okDot else colors.primary,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = stringResource(
                            if (live.active) R.string.hs_status_active else R.string.hs_status_standby
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = serene.heroOnContent,
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.hs_hero_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = serene.heroOnContent,
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = serene.heroCardBg,
                        contentColor = serene.heroOnContent,
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(
                                text = stringResource(R.string.hs_metric_clients),
                                style = MaterialTheme.typography.labelSmall,
                                color = serene.heroOnContent.copy(alpha = 0.72f),
                            )
                            Text(
                                text = "${live.clientCount}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = serene.heroOnContent,
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = serene.heroCardBg,
                        contentColor = serene.heroOnContent,
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(
                                text = stringResource(R.string.hs_metric_session_data),
                                style = MaterialTheme.typography.labelSmall,
                                color = serene.heroOnContent.copy(alpha = 0.72f),
                            )
                            Text(
                                text = formatBytesCompact(live.sessionBytes),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = colors.primary,
                            )
                        }
                    }
                }
            }
        }

        // Data limit
        item(key = "hs_data_limit") {
            HubSereneSectionCard(
                title = stringResource(R.string.hs_sec_data_limit),
                icon = Icons.Rounded.DataUsage,
                serene = serene,
            ) {
                val options = listOf(
                    0 to stringResource(R.string.hs_unlimited),
                    200 to "200 MB",
                    500 to "500 MB",
                    1024 to "1 GB",
                    2048 to "2 GB",
                    5120 to "5 GB",
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    options.forEach { (mb, label) ->
                        val sel = dataLimitMb == mb
                        Surface(
                            onClick = {
                                haptic(Haptic.CLICK)
                                dataLimitMb = mb
                                saveCfg()
                            },
                            shape = CircleShape,
                            color = if (sel) serene.tonalActive else serene.well,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = if (sel) BorderStroke(1.dp, colors.primary.copy(alpha = 0.5f)) else null,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (sel) colors.onSurface else colors.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }
        }

        // Idle Auto-Off
        item(key = "hs_idle_off") {
            HubSereneSectionCard(
                title = stringResource(R.string.hs_sec_idle_off),
                icon = Icons.Rounded.Schedule,
                serene = serene,
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(0, 3, 5, 10, 15, 30).forEach { m ->
                        val sel = idleOffMin == m
                        Surface(
                            onClick = {
                                haptic(Haptic.CLICK)
                                idleOffMin = m
                                saveCfg()
                            },
                            shape = CircleShape,
                            color = if (sel) serene.tonalActive else serene.well,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = if (sel) BorderStroke(1.dp, colors.primary.copy(alpha = 0.5f)) else null,
                        ) {
                            Text(
                                text = if (m == 0) stringResource(R.string.state_off) else "${m} min",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (sel) colors.onSurface else colors.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }
        }

        // Connected Clients list (when active)
        if (live.clients.isNotEmpty()) {
            item(key = "hs_clients") {
                HubSereneSectionCard(
                    title = stringResource(R.string.hs_sec_clients),
                    icon = Icons.Rounded.Devices,
                    serene = serene,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        live.clients.forEachIndexed { idx, mac ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = serene.well,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = stringResource(R.string.hs_client_label, idx + 1),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    Text(
                                        text = mac.uppercase(Locale.US),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceVariant,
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

private fun formatBytesCompact(bytes: Long): String = when {
    bytes >= 1024L * 1024L * 1024L -> String.format(Locale.US, "%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
    bytes >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> "${bytes / 1024L} KB"
    else -> "0 MB"
}
