/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.app.ActivityManager
import android.content.Context
import android.os.Environment
import android.os.StatFs
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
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
import org.zeroone.hub.ui.HubChoiceRow
import org.zeroone.hub.ui.HubGroup
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.HubToggleRow
import org.zeroone.hub.ui.rememberHaptic

private data class LargeFileItem(val name: String, val folder: String, val sizeMb: Long)

private const val GB = 1024.0 * 1024.0 * 1024.0

private class Space(val ramFree: Double, val ramTotal: Double, val dataFree: Double, val dataTotal: Double)

/** Storage and memory, battery alerts and the weekly restart. */
@Composable
fun DeviceCareScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = rememberHaptic()

    var space by remember { mutableStateOf<Space?>(null) }
    var largeFiles by remember { mutableStateOf<List<LargeFileItem>>(emptyList()) }
    var cleaning by remember { mutableStateOf(false) }

    val alert = remember {
        runCatching { JSONObject(readSysString(context, "zeroone_battery_alert_config", "{}")) }.getOrElse { JSONObject() }
    }
    var highPct by remember { mutableIntStateOf(alert.optInt("highPct", 0)) }
    var lowPct by remember { mutableIntStateOf(alert.optInt("lowPct", 0)) }
    var vibrateOnly by remember { mutableStateOf(alert.optBoolean("vibrateOnly", false)) }
    fun saveAlerts() = writeSysString(
        context,
        "zeroone_battery_alert_config",
        alert.put("highPct", highPct).put("lowPct", lowPct).put("vibrateOnly", vibrateOnly).toString(),
    )

    val reboot = remember {
        runCatching { JSONObject(readSysString(context, "zeroone_auto_reboot_config", "{}")) }.getOrElse { JSONObject() }
    }
    var rebootOn by remember { mutableStateOf(reboot.optBoolean("enabled", false)) }
    var rebootDay by remember { mutableIntStateOf(reboot.optInt("dayOfWeek", Calendar.SUNDAY)) }
    var rebootHour by remember { mutableIntStateOf(reboot.optInt("hour", 3)) }
    fun saveReboot() = writeSysString(
        context,
        "zeroone_auto_reboot_config",
        reboot.put("enabled", rebootOn).put("dayOfWeek", rebootDay).put("hour", rebootHour)
            .put("minBattery", 30).toString(),
    )

    LaunchedEffect(Unit) {
        space = withContext(Dispatchers.IO) { readSpace(context) }
        largeFiles = withContext(Dispatchers.IO) { findLargeFiles() }
    }
    val cleaned = stringResource(R.string.dcare_cache_done)
    val off = stringResource(R.string.disp2_off)
    fun gb(v: Double, digits: Int) = String.format(Locale.getDefault(), "%.${digits}f", v)

    HubPage(title = stringResource(R.string.care2_title), onBack = onBack) {
        item(key = "dc_space") {
            HubGroup(stringResource(R.string.care2_storage)) {
                space?.let { s ->
                    SpaceRow(
                        stringResource(R.string.care2_free_storage),
                        stringResource(R.string.care2_of, gb(s.dataFree, 1), gb(s.dataTotal, 0)),
                    )
                    SpaceRow(
                        stringResource(R.string.care2_free_ram),
                        stringResource(R.string.care2_of, gb(s.ramFree, 1), gb(s.ramTotal, 0)),
                    )
                }
                Button(
                    onClick = {
                        haptic(Haptic.CLICK)
                        cleaning = true
                        scope.launch {
                            withContext(Dispatchers.IO) {
                                runCatching { context.packageManager.freeStorageAndNotify(Long.MAX_VALUE / 2, null) }
                            }
                            space = withContext(Dispatchers.IO) { readSpace(context) }
                            cleaning = false
                            Toast.makeText(context, cleaned, Toast.LENGTH_SHORT).show()
                        }
                    },
                    enabled = !cleaning,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .defaultMinSize(minHeight = 48.dp),
                ) { Text(stringResource(if (cleaning) R.string.dcare_cleaning else R.string.care2_clean)) }
            }
        }
        item(key = "dc_alerts") {
            HubGroup(stringResource(R.string.care2_alerts)) {
                HubChoiceRow(
                    title = stringResource(R.string.care2_high),
                    options = listOf(0 to off) +
                        listOf(80, 85, 90, 95, 100).map { it to stringResource(R.string.rules_percent, it) },
                    selected = highPct,
                ) { highPct = it; saveAlerts() }
                HubChoiceRow(
                    title = stringResource(R.string.care2_low),
                    options = listOf(0 to off) +
                        listOf(15, 20, 25, 30).map { it to stringResource(R.string.rules_percent, it) },
                    selected = lowPct,
                ) { lowPct = it; saveAlerts() }
                HubToggleRow(
                    stringResource(R.string.care2_vib), vibrateOnly, enabled = highPct != 0 || lowPct != 0,
                ) { vibrateOnly = it; saveAlerts() }
            }
        }
        item(key = "dc_restart") {
            HubGroup(stringResource(R.string.care2_restart)) {
                HubToggleRow(
                    stringResource(R.string.care2_restart_on),
                    rebootOn,
                    summary = stringResource(R.string.care2_restart_sub),
                ) { rebootOn = it; saveReboot() }
                if (rebootOn) {
                    HubChoiceRow(
                        title = stringResource(R.string.care2_day),
                        options = listOf(
                            Calendar.SUNDAY to stringResource(R.string.dcare_day_sun),
                            Calendar.WEDNESDAY to stringResource(R.string.dcare_day_wed),
                            Calendar.SATURDAY to stringResource(R.string.dcare_day_sat),
                        ),
                        selected = rebootDay,
                    ) { rebootDay = it; saveReboot() }
                    HubChoiceRow(
                        title = stringResource(R.string.care2_time),
                        options = listOf(2, 3, 4).map { it to String.format(Locale.US, "%02d:00", it) },
                        selected = rebootHour,
                    ) { rebootHour = it; saveReboot() }
                }
            }
        }
        if (largeFiles.isNotEmpty()) {
            item(key = "dc_large") {
                HubGroup(stringResource(R.string.care2_large)) {
                    largeFiles.take(10).forEach { f ->
                        SpaceRow(f.name, stringResource(R.string.care2_mb, f.sizeMb.toInt()), f.folder)
                    }
                }
            }
        }
    }
}

/** A name and a figure; nothing to tap. */
@Composable
private fun SpaceRow(title: String, value: String, under: String? = null) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!under.isNullOrEmpty()) {
                Text(under, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
        }
        Text(value, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
    }
}

private fun readSpace(context: Context): Space {
    val mem = ActivityManager.MemoryInfo()
    context.getSystemService(ActivityManager::class.java)?.getMemoryInfo(mem)
    val data = StatFs(Environment.getDataDirectory().path)
    return Space(mem.availMem / GB, mem.totalMem / GB, data.availableBytes / GB, data.totalBytes / GB)
}

private fun findLargeFiles(): List<LargeFileItem> {
    val root = Environment.getExternalStorageDirectory() ?: return emptyList()
    val out = ArrayList<LargeFileItem>()
    fun scan(dir: File, depth: Int) {
        if (depth > 3 || !dir.isDirectory) return
        for (f in dir.listFiles() ?: return) {
            if (f.isDirectory) {
                scan(f, depth + 1)
            } else if (f.length() >= 50L * 1024L * 1024L) {
                out.add(LargeFileItem(f.name, f.parentFile?.name.orEmpty(), f.length() / (1024L * 1024L)))
            }
        }
    }
    listOf("Download", "Movies", "DCIM", "Documents").forEach { scan(File(root, it), 0) }
    return out.sortedByDescending { it.sizeMb }
}
