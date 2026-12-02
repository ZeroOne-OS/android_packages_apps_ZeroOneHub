/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.zeroone.hub.R
import org.zeroone.hub.ui.Haptic
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.rememberHaptic
import org.zeroone.support.expressive.ConnectedGroup
import org.zeroone.support.expressive.ExpressiveSwitch
import org.zeroone.support.expressive.connectedItemShape

private val TIMEOUT_OPTIONS = listOf(
    2000 to "2s",
    3000 to "3s",
    4000 to "4s",
    5000 to "5s",
    7000 to "7s",
    10000 to "10s",
)

private val SNOOZE_OPTIONS = listOf(
    0 to "Off",
    60_000 to "1m",
    180_000 to "3m",
    300_000 to "5m",
    600_000 to "10m",
    900_000 to "15m",
    1_200_000 to "20m",
)

private data class SimpleAppInfo(
    val packageName: String,
    val label: String,
)

private fun parsePipeList(raw: String?): Set<String> =
    raw.orEmpty().split('|').map { it.trim() }.filter { it.isNotEmpty() }.toSet()

private fun serializePipeList(items: Set<String>): String = items.sorted().joinToString("|")

private fun loadInstalledUserApps(context: Context): List<SimpleAppInfo> {
    val pm = context.packageManager
    return runCatching {
        pm.getInstalledApplications(PackageManager.GET_META_DATA)
            .filter { info ->
                (info.flags and ApplicationInfo.FLAG_SYSTEM) == 0 ||
                    pm.getLaunchIntentForPackage(info.packageName) != null
            }
            .map { info ->
                SimpleAppInfo(
                    packageName = info.packageName,
                    label = pm.getApplicationLabel(info).toString().ifBlank { info.packageName },
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase(Locale.ROOT) }
    }.getOrDefault(emptyList())
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HeadsUpScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme

    var enabled by remember {
        mutableStateOf(
            runCatching { Settings.Global.getInt(cr, Settings.Global.HEADS_UP_NOTIFICATIONS_ENABLED, 1) != 0 }
                .getOrDefault(true),
        )
    }
    var lessBoring by remember {
        mutableStateOf(
            runCatching { Settings.System.getInt(cr, Settings.System.LESS_BORING_HEADS_UP, 0) != 0 }
                .getOrDefault(false),
        )
    }
    var timeoutMs by remember {
        mutableIntStateOf(
            runCatching { Settings.System.getInt(cr, Settings.System.HEADS_UP_TIMEOUT, 5000) }
                .getOrDefault(5000),
        )
    }
    var snoozeMs by remember {
        mutableIntStateOf(
            runCatching { Settings.System.getInt(cr, Settings.System.HEADS_UP_NOTIFICATION_SNOOZE, 0) }
                .getOrDefault(0),
        )
    }
    var blacklist by remember {
        mutableStateOf(
            parsePipeList(runCatching { Settings.System.getString(cr, Settings.System.HEADS_UP_BLACKLIST_VALUES) }.getOrNull()),
        )
    }
    var stoplist by remember {
        mutableStateOf(
            parsePipeList(runCatching { Settings.System.getString(cr, Settings.System.HEADS_UP_STOPLIST_VALUES) }.getOrNull()),
        )
    }

    var allApps by remember { mutableStateOf<List<SimpleAppInfo>>(emptyList()) }
    var pickingMode by remember { mutableStateOf<String?>(null) } // "blacklist" or "stoplist"

    LaunchedEffect(Unit) {
        allApps = withContext(Dispatchers.IO) { loadInstalledUserApps(context) }
    }
    val labelByPkg = remember(allApps) { allApps.associate { it.packageName to it.label } }

    fun updateBlacklist(next: Set<String>) {
        blacklist = next
        runCatching {
            Settings.System.putString(cr, Settings.System.HEADS_UP_BLACKLIST_VALUES, serializePipeList(next))
        }
    }

    fun updateStoplist(next: Set<String>) {
        stoplist = next
        runCatching {
            Settings.System.putString(cr, Settings.System.HEADS_UP_STOPLIST_VALUES, serializePipeList(next))
        }
    }

    HubPage(
        title = stringResource(R.string.headsup_title),
        subtitle = stringResource(R.string.headsup_subtitle),
        onBack = onBack,
    ) {
        // 1. Core Switches
        item(key = "headsup_core") {
            ConnectedGroup(label = stringResource(R.string.headsup_section_general)) {
                Surface(
                    shape = connectedItemShape(0, 2),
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
                                text = stringResource(R.string.headsup_enable_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.headsup_enable_summary),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                        ExpressiveSwitch(
                            checked = enabled,
                            onCheckedChange = { v ->
                                haptic(if (v) Haptic.TOGGLE_ON else Haptic.TOGGLE_OFF)
                                enabled = v
                                runCatching {
                                    Settings.Global.putInt(
                                        cr,
                                        Settings.Global.HEADS_UP_NOTIFICATIONS_ENABLED,
                                        if (v) 1 else 0,
                                    )
                                }
                            },
                        )
                    }
                }
                Surface(
                    shape = connectedItemShape(1, 2),
                    color = colors.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.48f),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = stringResource(R.string.headsup_less_boring_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.headsup_less_boring_summary),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                        ExpressiveSwitch(
                            checked = lessBoring,
                            enabled = enabled,
                            onCheckedChange = { v ->
                                haptic(if (v) Haptic.TOGGLE_ON else Haptic.TOGGLE_OFF)
                                lessBoring = v
                                runCatching {
                                    Settings.System.putInt(cr, Settings.System.LESS_BORING_HEADS_UP, if (v) 1 else 0)
                                }
                            },
                        )
                    }
                }
            }
        }

        // 2. Timeout & Snooze
        item(key = "headsup_timing") {
            ConnectedGroup(label = stringResource(R.string.headsup_section_timing)) {
                Surface(
                    shape = connectedItemShape(0, 2),
                    color = colors.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.48f),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.headsup_timeout_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TIMEOUT_OPTIONS.forEach { (ms, label) ->
                                val selected = timeoutMs == ms
                                Surface(
                                    enabled = enabled,
                                    onClick = {
                                        haptic(Haptic.CLICK)
                                        timeoutMs = ms
                                        runCatching {
                                            Settings.System.putInt(cr, Settings.System.HEADS_UP_TIMEOUT, ms)
                                        }
                                    },
                                    shape = CircleShape,
                                    color = if (selected) colors.primary else colors.surfaceContainerHighest,
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                Surface(
                    shape = connectedItemShape(1, 2),
                    color = colors.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.48f),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.headsup_snooze_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.headsup_snooze_summary),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SNOOZE_OPTIONS.forEach { (ms, label) ->
                                val selected = snoozeMs == ms
                                Surface(
                                    enabled = enabled,
                                    onClick = {
                                        haptic(Haptic.CLICK)
                                        snoozeMs = ms
                                        runCatching {
                                            Settings.System.putInt(
                                                cr,
                                                Settings.System.HEADS_UP_NOTIFICATION_SNOOZE,
                                                ms,
                                            )
                                        }
                                    },
                                    shape = CircleShape,
                                    color = if (selected) colors.primary else colors.surfaceContainerHighest,
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Per-App Blacklist (never peek from these apps)
        item(key = "headsup_blacklist") {
            AppPackageFilterCard(
                sectionLabel = stringResource(R.string.headsup_blacklist_title),
                description = stringResource(R.string.headsup_blacklist_summary),
                packages = blacklist,
                labelByPkg = labelByPkg,
                enabled = enabled,
                onAddClick = { pickingMode = "blacklist" },
                onRemove = { pkg -> updateBlacklist(blacklist - pkg) },
            )
        }

        // 4. Per-App Stoplist (suppress heads-up while in these apps)
        item(key = "headsup_stoplist") {
            AppPackageFilterCard(
                sectionLabel = stringResource(R.string.headsup_stoplist_title),
                description = stringResource(R.string.headsup_stoplist_summary),
                packages = stoplist,
                labelByPkg = labelByPkg,
                enabled = enabled,
                onAddClick = { pickingMode = "stoplist" },
                onRemove = { pkg -> updateStoplist(stoplist - pkg) },
            )
        }
    }

    val mode = pickingMode
    if (mode != null) {
        val currentSelection = if (mode == "blacklist") blacklist else stoplist
        MultiAppPickerDialog(
            title = stringResource(
                if (mode == "blacklist") R.string.headsup_blacklist_title else R.string.headsup_stoplist_title,
            ),
            apps = allApps,
            selected = currentSelection,
            onToggle = { pkg ->
                val next = if (pkg in currentSelection) currentSelection - pkg else currentSelection + pkg
                if (mode == "blacklist") updateBlacklist(next) else updateStoplist(next)
            },
            onDismiss = { pickingMode = null },
        )
    }
}

@Composable
private fun AppPackageFilterCard(
    sectionLabel: String,
    description: String,
    packages: Set<String>,
    labelByPkg: Map<String, String>,
    enabled: Boolean,
    onAddClick: () -> Unit,
    onRemove: (String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val haptic = rememberHaptic()
    ConnectedGroup(label = sectionLabel) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = colors.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.48f),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                    )
                    Surface(
                        enabled = enabled,
                        onClick = {
                            haptic(Haptic.CLICK)
                            onAddClick()
                        },
                        shape = CircleShape,
                        color = colors.primaryContainer,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = colors.onPrimaryContainer,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = stringResource(R.string.headsup_manage_apps),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onPrimaryContainer,
                            )
                        }
                    }
                }

                if (packages.isEmpty()) {
                    Text(
                        text = stringResource(R.string.headsup_no_apps),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant.copy(alpha = 0.72f),
                    )
                } else {
                    packages.sorted().forEach { pkg ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = colors.surfaceContainerHighest,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = labelByPkg[pkg] ?: pkg,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = pkg,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                IconButton(
                                    enabled = enabled,
                                    onClick = {
                                        haptic(Haptic.CLICK)
                                        onRemove(pkg)
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = null,
                                        tint = colors.onSurfaceVariant,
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

@Composable
private fun MultiAppPickerDialog(
    title: String,
    apps: List<SimpleAppInfo>,
    selected: Set<String>,
    onToggle: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var query by remember { mutableStateOf("") }
    val filtered = remember(apps, query) {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) apps
        else apps.filter { it.label.lowercase(Locale.ROOT).contains(q) || it.packageName.lowercase(Locale.ROOT).contains(q) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = colors.surfaceContainerHigh,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(R.string.exclusions_search)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                    items(filtered, key = { it.packageName }) { app ->
                        val checked = app.packageName in selected
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable { onToggle(app.packageName) }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = checked, onCheckedChange = { onToggle(app.packageName) })
                            Column(modifier = Modifier.weight(1f).padding(start = 6.dp)) {
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = app.packageName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.app_spoof_done))
            }
        },
    )
}
