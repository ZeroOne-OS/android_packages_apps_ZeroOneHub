/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.app.ActivityManager
import android.os.Environment
import android.os.StatFs
import android.widget.Toast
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
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.io.File
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.zeroone.hub.R
import org.zeroone.hub.data.readSysString
import org.zeroone.hub.data.writeSysString
import org.zeroone.hub.ui.Haptic
import org.zeroone.hub.ui.HubGlassChip
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.HubSereneSectionCard
import org.zeroone.hub.ui.HubSilkHeroCard
import org.zeroone.hub.ui.rememberHaptic
import org.zeroone.hub.ui.rememberHubSerenePalette
import org.zeroone.support.expressive.ExpressiveSwitch

private data class LargeFileItem(val name: String, val path: String, val sizeMb: Long)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeviceCareScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = rememberHaptic()
    val serene = rememberHubSerenePalette()
    val colors = MaterialTheme.colorScheme

    // Live RAM & Storage telemetry
    var ramAvailGb by remember { mutableStateOf(0.0) }
    var ramTotalGb by remember { mutableStateOf(0.0) }
    var storageFreeGb by remember { mutableStateOf(0.0) }
    var storageTotalGb by remember { mutableStateOf(0.0) }
    var largeFiles by remember { mutableStateOf<List<LargeFileItem>>(emptyList()) }
    var cleaning by remember { mutableStateOf(false) }

    // #20 Battery Target Chime & Alert
    val initAlert = remember {
        runCatching { JSONObject(readSysString(context, "zeroone_battery_alert_config", "{}")) }
            .getOrElse { JSONObject() }
    }
    var highPct by remember { mutableIntStateOf(initAlert.optInt("highPct", 0)) }
    var lowPct by remember { mutableIntStateOf(initAlert.optInt("lowPct", 0)) }
    var vibrateOnly by remember { mutableStateOf(initAlert.optBoolean("vibrateOnly", false)) }

    fun saveAlerts() {
        val j = JSONObject().apply {
            put("highPct", highPct)
            put("lowPct", lowPct)
            put("vibrateOnly", vibrateOnly)
        }
        writeSysString(context, "zeroone_battery_alert_config", j.toString())
    }

    // #21 Weekly Auto-Reboot Maintenance
    val initReboot = remember {
        runCatching { JSONObject(readSysString(context, "zeroone_auto_reboot_config", "{}")) }
            .getOrElse { JSONObject() }
    }
    var rebootEnabled by remember { mutableStateOf(initReboot.optBoolean("enabled", false)) }
    var rebootDay by remember { mutableIntStateOf(initReboot.optInt("dayOfWeek", Calendar.SUNDAY)) }
    var rebootHour by remember { mutableIntStateOf(initReboot.optInt("hour", 3)) }

    fun saveReboot() {
        val j = JSONObject().apply {
            put("enabled", rebootEnabled)
            put("dayOfWeek", rebootDay)
            put("hour", rebootHour)
            put("minBattery", 30)
        }
        writeSysString(context, "zeroone_auto_reboot_config", j.toString())
    }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            val am = context.getSystemService(ActivityManager::class.java)
            val mi = ActivityManager.MemoryInfo()
            am?.getMemoryInfo(mi)
            ramAvailGb = mi.availMem / (1024.0 * 1024.0 * 1024.0)
            ramTotalGb = mi.totalMem / (1024.0 * 1024.0 * 1024.0)

            val sf = StatFs(Environment.getDataDirectory().path)
            storageFreeGb = sf.availableBytes / (1024.0 * 1024.0 * 1024.0)
            storageTotalGb = sf.totalBytes / (1024.0 * 1024.0 * 1024.0)
            largeFiles = findLargeFiles()
        }
    }

    val cacheDoneToast = stringResource(R.string.dcare_cache_done)

    HubPage(
        title = stringResource(R.string.dcare_title),
        subtitle = stringResource(R.string.dcare_subtitle),
        onBack = onBack,
    ) {
        // #22 Device Care Hero + 1-Tap Safe Cache Sweep
        item(key = "dc_hero") {
            HubSilkHeroCard(serene = serene) {
                HubGlassChip(serene = serene) {
                    Icon(Icons.Rounded.HealthAndSafety, null, tint = serene.okDot, modifier = Modifier.size(14.dp))
                    Text(
                        text = stringResource(R.string.dcare_hero_chip),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = serene.heroOnContent,
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(shape = RoundedCornerShape(16.dp), color = serene.heroCardBg, contentColor = serene.heroOnContent, modifier = Modifier.weight(1f)) {
                        Column(Modifier.padding(12.dp)) {
                            Text(stringResource(R.string.dcare_ram_free), style = MaterialTheme.typography.labelSmall, color = serene.heroOnContent.copy(alpha = 0.72f))
                            Text(
                                text = String.format(Locale.US, "%.1f / %.0f GB", ramAvailGb, ramTotalGb),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = serene.heroOnContent,
                            )
                        }
                    }
                    Surface(shape = RoundedCornerShape(16.dp), color = serene.heroCardBg, contentColor = serene.heroOnContent, modifier = Modifier.weight(1f)) {
                        Column(Modifier.padding(12.dp)) {
                            Text(stringResource(R.string.dcare_storage_free), style = MaterialTheme.typography.labelSmall, color = serene.heroOnContent.copy(alpha = 0.72f))
                            Text(
                                text = String.format(Locale.US, "%.1f / %.0f GB", storageFreeGb, storageTotalGb),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.primary,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        if (cleaning) return@Button
                        haptic(Haptic.CLICK)
                        cleaning = true
                        scope.launch {
                            withContext(Dispatchers.IO) {
                                runCatching {
                                    // Safely trims all reclaimable app caches via official PackageManager API
                                    context.packageManager.freeStorageAndNotify(Long.MAX_VALUE / 2, null)
                                }
                            }
                            cleaning = false
                            Toast.makeText(context, cacheDoneToast, Toast.LENGTH_SHORT).show()
                        }
                    },
                    enabled = !cleaning,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.CleaningServices, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(stringResource(if (cleaning) R.string.dcare_cleaning else R.string.dcare_clean_btn))
                }
            }
        }

        // #20 Battery Target Chime & Low-Battery Alert
        item(key = "dc_alerts") {
            HubSereneSectionCard(
                title = stringResource(R.string.dcare_alert_title),
                icon = Icons.Rounded.NotificationsActive,
                serene = serene,
            ) {
                Text(stringResource(R.string.dcare_alert_high), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0, 80, 85, 90, 95, 100).forEach { pct ->
                        val sel = highPct == pct
                        Surface(
                            onClick = { haptic(Haptic.CLICK); highPct = pct; saveAlerts() },
                            shape = CircleShape,
                            color = if (sel) serene.tonalActive else serene.well,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = if (sel) BorderStroke(1.dp, colors.primary.copy(alpha = 0.5f)) else null,
                        ) {
                            Text(if (pct == 0) stringResource(R.string.state_off) else "$pct%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.dcare_alert_low), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0, 15, 20, 25, 30).forEach { pct ->
                        val sel = lowPct == pct
                        Surface(
                            onClick = { haptic(Haptic.CLICK); lowPct = pct; saveAlerts() },
                            shape = CircleShape,
                            color = if (sel) serene.tonalActive else serene.well,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = if (sel) BorderStroke(1.dp, colors.primary.copy(alpha = 0.5f)) else null,
                        ) {
                            Text(if (pct == 0) stringResource(R.string.state_off) else "$pct%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                SleepToggleRow(
                    icon = Icons.Rounded.Vibration,
                    title = stringResource(R.string.dcare_alert_vib_only),
                    checked = vibrateOnly,
                    serene = serene,
                ) { vibrateOnly = it; saveAlerts() }
            }
        }

        // #21 Weekly Auto-Reboot Maintenance
        item(key = "dc_reboot") {
            HubSereneSectionCard(
                title = stringResource(R.string.dcare_reboot_title),
                icon = Icons.Rounded.RestartAlt,
                serene = serene,
                trailing = {
                    ExpressiveSwitch(
                        checked = rebootEnabled,
                        onCheckedChange = {
                            haptic(if (it) Haptic.TOGGLE_ON else Haptic.TOGGLE_OFF)
                            rebootEnabled = it
                            saveReboot()
                        },
                    )
                },
            ) {
                Text(
                    text = stringResource(R.string.dcare_reboot_sub),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        Calendar.SUNDAY to stringResource(R.string.dcare_day_sun),
                        Calendar.WEDNESDAY to stringResource(R.string.dcare_day_wed),
                        Calendar.SATURDAY to stringResource(R.string.dcare_day_sat),
                    ).forEach { (d, lbl) ->
                        val sel = rebootDay == d
                        Surface(
                            onClick = { haptic(Haptic.CLICK); rebootDay = d; saveReboot() },
                            shape = CircleShape,
                            color = if (sel) serene.tonalActive else serene.well,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = if (sel) BorderStroke(1.dp, colors.primary.copy(alpha = 0.5f)) else null,
                        ) {
                            Text(lbl, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                        }
                    }
                    listOf(2, 3, 4).forEach { hr ->
                        val sel = rebootHour == hr
                        Surface(
                            onClick = { haptic(Haptic.CLICK); rebootHour = hr; saveReboot() },
                            shape = CircleShape,
                            color = if (sel) serene.tonalActive else serene.well,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = if (sel) BorderStroke(1.dp, colors.primary.copy(alpha = 0.5f)) else null,
                        ) {
                            Text(String.format(Locale.US, "%02d:00", hr), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                        }
                    }
                }
            }
        }

        // Large Files (> 50 MB)
        if (largeFiles.isNotEmpty()) {
            item(key = "dc_large") {
                HubSereneSectionCard(
                    title = stringResource(R.string.dcare_large_title),
                    icon = Icons.Rounded.FolderOpen,
                    serene = serene,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        largeFiles.take(10).forEach { lf ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = serene.well,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(lf.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(lf.path, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Text("${lf.sizeMb} MB", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = colors.primary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun findLargeFiles(): List<LargeFileItem> {
    val root = Environment.getExternalStorageDirectory() ?: return emptyList()
    val dirs = listOf("Download", "Movies", "DCIM", "Documents").map { File(root, it) }
    val out = ArrayList<LargeFileItem>()
    fun scan(dir: File, depth: Int) {
        if (depth > 3 || !dir.isDirectory) return
        val children = dir.listFiles() ?: return
        for (f in children) {
            if (f.isDirectory) {
                scan(f, depth + 1)
            } else if (f.length() >= 50L * 1024L * 1024L) {
                out.add(LargeFileItem(f.name, f.parentFile?.name.orEmpty(), f.length() / (1024L * 1024L)))
            }
        }
    }
    dirs.forEach { scan(it, 0) }
    return out.sortedByDescending { it.sizeMb }
}
