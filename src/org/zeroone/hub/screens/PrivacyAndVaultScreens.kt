/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.SensorsOff
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.zeroone.hub.R
import org.zeroone.hub.data.ChargingHistoryStore
import org.zeroone.hub.data.ClipboardHistoryStore
import org.zeroone.hub.data.ClipboardHistoryStore.ClipItem
import org.zeroone.hub.data.ManagedAppInfo
import org.zeroone.hub.data.NotifVaultStore
import org.zeroone.hub.data.PrivacyRadarStore
import org.zeroone.hub.data.PrivacyRadarStore.Category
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
import org.zeroone.hub.ui.HubTopBarCircleButton
import org.zeroone.hub.ui.rememberHaptic
import org.zeroone.hub.ui.rememberHubSerenePalette
import org.zeroone.support.expressive.ExpressiveSwitch

private const val KEY_SENSOR_BLOCK = "zeroone_sensor_block_packages"
private const val KEY_VAULT_ENABLED = "zeroone_notif_vault_enabled"
private const val KEY_VAULT_DAYS = "zeroone_notif_vault_retention_days"
private const val KEY_CLIP_HIST_ENABLED = "zeroone_clipboard_history_enabled"

// ==================== #9 PER-APP SENSOR BLOCKER (ANTI SHAKE-TO-OPEN ADS) ====================

@Composable
fun SensorBlockerScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val haptic = rememberHaptic()
    val serene = rememberHubSerenePalette()
    val colors = MaterialTheme.colorScheme

    var apps by remember { mutableStateOf<List<ManagedAppInfo>>(emptyList()) }
    var blockedPkgs by remember {
        mutableStateOf(
            readSysString(context, KEY_SENSOR_BLOCK)
                .split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        )
    }
    var query by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) { ZeroOneAppLoader.loadUserApps(context) }
    }

    fun persist(next: Set<String>) {
        blockedPkgs = next
        writeSysString(context, KEY_SENSOR_BLOCK, next.sorted().joinToString(","))
    }

    val filtered = remember(apps, query, blockedPkgs) {
        apps.filter {
            query.isBlank() || it.label.contains(query, ignoreCase = true) ||
                it.packageName.contains(query, ignoreCase = true)
        }.sortedWith(compareByDescending<ManagedAppInfo> { it.packageName in blockedPkgs }.thenBy { it.label.lowercase() })
    }

    HubPage(
        title = stringResource(R.string.sblock_title),
        subtitle = stringResource(R.string.sblock_subtitle),
        onBack = onBack,
    ) {
        item(key = "sb_hero") {
            HubSilkHeroCard(serene = serene) {
                HubGlassChip(serene = serene) {
                    Icon(Icons.Rounded.SensorsOff, null, tint = colors.primary, modifier = Modifier.size(14.dp))
                    Text(
                        text = stringResource(R.string.sblock_count_chip, blockedPkgs.size),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = serene.heroOnContent,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.sblock_hero_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = serene.heroOnContent,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.sblock_hero_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = serene.heroOnContent.copy(alpha = 0.78f),
                )
            }
        }

        item(key = "sb_search") {
            HubAppSearchBar(query = query, onQueryChange = { query = it }, serene = serene)
        }

        item(key = "sb_list") {
            HubSereneSectionCard(
                title = stringResource(R.string.sblock_sec_apps),
                icon = Icons.Rounded.SensorsOff,
                serene = serene,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    filtered.forEach { app ->
                        val blocked = app.packageName in blockedPkgs
                        AppSwitchRow(
                            app = app,
                            subtitle = stringResource(
                                if (blocked) R.string.sblock_state_blocked else R.string.sblock_state_allowed
                            ),
                            checked = blocked,
                            serene = serene,
                            onCheckedChange = { on ->
                                haptic(if (on) Haptic.TOGGLE_ON else Haptic.TOGGLE_OFF)
                                val next = blockedPkgs.toMutableSet()
                                if (on) next.add(app.packageName) else next.remove(app.packageName)
                                persist(next)
                            },
                        )
                    }
                }
            }
        }
    }
}

// ==================== #10 NOTIFICATION VAULT ====================

private enum class VaultTab { ALL, RETRACTED, PINNED }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotificationVaultScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = rememberHaptic()
    val serene = rememberHubSerenePalette()
    val colors = MaterialTheme.colorScheme

    var enabled by remember { mutableStateOf(readSysInt(context, KEY_VAULT_ENABLED, 1) == 1) }
    var retentionDays by remember { mutableIntStateOf(readSysInt(context, KEY_VAULT_DAYS, 14)) }
    var entries by remember { mutableStateOf<List<NotifVaultStore.Entry>>(emptyList()) }
    var tab by remember { mutableStateOf(VaultTab.ALL) }
    var query by remember { mutableStateOf("") }
    var showClear by remember { mutableStateOf(false) }

    val pm = context.packageManager
    val labelCache = remember { HashMap<String, String>() }
    fun appName(pkg: String): String = labelCache.getOrPut(pkg) {
        runCatching { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg)
    }

    LaunchedEffect(Unit) {
        entries = withContext(Dispatchers.IO) { NotifVaultStore.load() }
    }

    val filtered = remember(entries, tab, query) {
        entries.filter { e ->
            val tabOk = when (tab) {
                VaultTab.ALL -> true
                VaultTab.RETRACTED -> e.retracted
                VaultTab.PINNED -> e.pinned
            }
            val qOk = query.isBlank() || e.title.contains(query, true) ||
                e.text.contains(query, true) || appName(e.pkg).contains(query, true)
            tabOk && qOk
        }
    }
    val retractedCount = entries.count { it.retracted }
    val todayWord = stringResource(R.string.ch_today)
    val yesterdayWord = stringResource(R.string.ch_yesterday)

    HubPage(
        title = stringResource(R.string.nvault_title),
        subtitle = stringResource(R.string.nvault_subtitle),
        onBack = onBack,
        actions = {
            if (entries.isNotEmpty()) {
                HubTopBarCircleButton(
                    icon = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.ch_clear_history),
                    onClick = {
                        haptic(Haptic.CLICK)
                        showClear = true
                    },
                )
            }
        },
    ) {
        item(key = "nv_hero") {
            HubSilkHeroCard(serene = serene) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HubGlassChip(serene = serene) {
                        Icon(Icons.Rounded.Notifications, null, tint = colors.primary, modifier = Modifier.size(14.dp))
                        Text(
                            text = stringResource(R.string.nvault_count_chip, entries.size, retractedCount),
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
                            writeSysInt(context, KEY_VAULT_ENABLED, if (on) 1 else 0)
                        },
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.nvault_hero_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = serene.heroOnContent,
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(7, 14, 30).forEach { d ->
                        val sel = retentionDays == d
                        Surface(
                            onClick = {
                                haptic(Haptic.CLICK)
                                retentionDays = d
                                writeSysInt(context, KEY_VAULT_DAYS, d)
                            },
                            shape = CircleShape,
                            color = if (sel) serene.heroCardSelectedBg else serene.heroCardBg,
                            contentColor = serene.heroOnContent,
                            border = if (sel) BorderStroke(1.dp, colors.primary.copy(alpha = 0.6f)) else null,
                        ) {
                            Text(
                                text = stringResource(R.string.nvault_keep_days, d),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = serene.heroOnContent,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }
        }

        item(key = "nv_controls") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HubAppSearchBar(query = query, onQueryChange = { query = it }, serene = serene)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        VaultTab.ALL to stringResource(R.string.ch_filter_all),
                        VaultTab.RETRACTED to stringResource(R.string.nvault_tab_retracted),
                        VaultTab.PINNED to stringResource(R.string.nvault_tab_pinned),
                    ).forEach { (t, lbl) ->
                        val sel = tab == t
                        Surface(
                            onClick = {
                                haptic(Haptic.CLICK)
                                tab = t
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
                                color = if (sel) colors.onSurface else colors.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
            }
        }

        item(key = "nv_list") {
            HubSereneSectionCard(
                title = stringResource(R.string.nvault_sec_entries),
                icon = Icons.Rounded.Notifications,
                serene = serene,
            ) {
                if (filtered.isEmpty()) {
                    Text(
                        text = stringResource(R.string.nvault_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        filtered.take(80).forEach { e ->
                            val ts = ChargingHistoryStore.formatSessionTimestamp(
                                context, e.timestamp, todayWord, yesterdayWord
                            )
                            val retractCol = if (serene.isDark) Color(0xFFF38BA8) else Color(0xFFDC2626)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = serene.well,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                border = if (e.retracted) BorderStroke(1.dp, retractCol.copy(alpha = 0.45f)) else null,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = "${appName(e.pkg)} · $ts",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (e.retracted) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = retractCol.copy(alpha = 0.18f),
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.nvault_badge_retracted),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = retractCol,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = {
                                                    haptic(Haptic.CLICK)
                                                    scope.launch {
                                                        entries = withContext(Dispatchers.IO) { NotifVaultStore.togglePin(e.id) }
                                                    }
                                                },
                                                modifier = Modifier.size(30.dp),
                                            ) {
                                                Icon(
                                                    Icons.Rounded.PushPin,
                                                    contentDescription = null,
                                                    tint = if (e.pinned) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.55f),
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                    }
                                    if (e.title.isNotBlank()) {
                                        Text(
                                            text = e.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.onSurface,
                                        )
                                    }
                                    if (e.text.isNotBlank()) {
                                        Text(
                                            text = e.text,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onSurfaceVariant,
                                            maxLines = 4,
                                            overflow = TextOverflow.Ellipsis,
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

    if (showClear) {
        AlertDialog(
            onDismissRequest = { showClear = false },
            containerColor = serene.card,
            title = { Text(stringResource(R.string.nvault_clear_title)) },
            text = { Text(stringResource(R.string.nvault_clear_msg)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClear = false
                        scope.launch {
                            entries = withContext(Dispatchers.IO) { NotifVaultStore.clearUnpinned() }
                        }
                    }
                ) { Text(stringResource(R.string.ch_clear_confirm), color = colors.error) }
            },
            dismissButton = {
                TextButton(onClick = { showClear = false }) { Text(stringResource(android.R.string.cancel)) }
            },
        )
    }
}

// ==================== #11 SMART CLIPBOARD HISTORY & QUICK PASTE ====================

@Composable
fun ClipboardHistoryScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = rememberHaptic()
    val serene = rememberHubSerenePalette()
    val colors = MaterialTheme.colorScheme

    var enabled by remember { mutableStateOf(readSysInt(context, KEY_CLIP_HIST_ENABLED, 1) == 1) }
    var items by remember { mutableStateOf<List<ClipItem>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    var newTemplate by remember { mutableStateOf("") }
    val copiedToast = stringResource(R.string.clip_hist_copied)

    LaunchedEffect(Unit) {
        items = withContext(Dispatchers.IO) { ClipboardHistoryStore.load() }
    }

    val filtered = remember(items, query) {
        items.filter { query.isBlank() || it.text.contains(query, ignoreCase = true) }
            .sortedWith(compareByDescending<ClipItem> { it.pinned }.thenByDescending { it.timestamp })
    }

    HubPage(
        title = stringResource(R.string.clip_hist_title),
        subtitle = stringResource(R.string.clip_hist_subtitle),
        onBack = onBack,
        actions = {
            HubTopBarCircleButton(
                icon = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.clip_hist_add_template),
                onClick = {
                    haptic(Haptic.CLICK)
                    newTemplate = ""
                    showAddDialog = true
                },
            )
            if (items.any { !it.pinned }) {
                HubTopBarCircleButton(
                    icon = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.ch_clear_history),
                    onClick = {
                        haptic(Haptic.CLICK)
                        scope.launch {
                            items = withContext(Dispatchers.IO) { ClipboardHistoryStore.clearUnpinned() }
                        }
                    },
                )
            }
        },
    ) {
        item(key = "chist_hero") {
            HubSilkHeroCard(serene = serene) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HubGlassChip(serene = serene) {
                        Icon(Icons.Rounded.ContentPaste, null, tint = colors.primary, modifier = Modifier.size(14.dp))
                        Text(
                            text = stringResource(R.string.clip_hist_count_chip, items.size),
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
                            writeSysInt(context, KEY_CLIP_HIST_ENABLED, if (on) 1 else 0)
                        },
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.clip_hist_hero_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = serene.heroOnContent,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.clip_hist_hero_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = serene.heroOnContent.copy(alpha = 0.78f),
                )
            }
        }

        item(key = "chist_search") {
            HubAppSearchBar(query = query, onQueryChange = { query = it }, serene = serene)
        }

        item(key = "chist_list") {
            HubSereneSectionCard(
                title = stringResource(R.string.clip_hist_sec_clips),
                icon = Icons.Rounded.ContentCopy,
                serene = serene,
            ) {
                if (filtered.isEmpty()) {
                    Text(
                        text = stringResource(R.string.clip_hist_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        filtered.forEach { clip ->
                            Surface(
                                onClick = {
                                    haptic(Haptic.CLICK)
                                    ClipboardHistoryStore.copyToClipboard(context, clip.text)
                                    Toast.makeText(context, copiedToast, Toast.LENGTH_SHORT).show()
                                },
                                shape = RoundedCornerShape(16.dp),
                                color = serene.well,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                border = if (clip.pinned) BorderStroke(1.dp, colors.primary.copy(alpha = 0.45f)) else null,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = clip.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.onSurface,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(
                                        onClick = {
                                            haptic(Haptic.CLICK)
                                            scope.launch {
                                                items = withContext(Dispatchers.IO) { ClipboardHistoryStore.togglePin(clip.id) }
                                            }
                                        },
                                        modifier = Modifier.size(32.dp),
                                    ) {
                                        Icon(
                                            Icons.Rounded.PushPin,
                                            contentDescription = null,
                                            tint = if (clip.pinned) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.55f),
                                            modifier = Modifier.size(17.dp),
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            haptic(Haptic.CLICK)
                                            scope.launch {
                                                items = withContext(Dispatchers.IO) { ClipboardHistoryStore.delete(clip.id) }
                                            }
                                        },
                                        modifier = Modifier.size(32.dp),
                                    ) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = null,
                                            tint = colors.onSurfaceVariant,
                                            modifier = Modifier.size(17.dp),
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

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = serene.card,
            title = { Text(stringResource(R.string.clip_hist_add_template)) },
            text = {
                OutlinedTextField(
                    value = newTemplate,
                    onValueChange = { newTemplate = it },
                    placeholder = { Text(stringResource(R.string.clip_hist_template_hint)) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showAddDialog = false
                        val txt = newTemplate
                        scope.launch {
                            items = withContext(Dispatchers.IO) { ClipboardHistoryStore.addPinnedTemplate(txt) }
                        }
                    }
                ) { Text(stringResource(R.string.clip_hist_save_pin)) }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text(stringResource(android.R.string.cancel)) }
            },
        )
    }
}

// ==================== #12 PRIVACY RADAR (24H LIVE ACCESS TIMELINE) ====================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrivacyRadarScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val haptic = rememberHaptic()
    val serene = rememberHubSerenePalette()
    val colors = MaterialTheme.colorScheme

    var events by remember { mutableStateOf<List<PrivacyRadarStore.AccessEvent>>(emptyList()) }
    var filterCat by remember { mutableStateOf<Category?>(null) }

    LaunchedEffect(Unit) {
        events = withContext(Dispatchers.IO) { PrivacyRadarStore.loadRecent24h(context) }
    }

    val filtered = remember(events, filterCat) {
        if (filterCat == null) events else events.filter { it.category == filterCat }
    }
    val todayWord = stringResource(R.string.ch_today)
    val yesterdayWord = stringResource(R.string.ch_yesterday)

    HubPage(
        title = stringResource(R.string.pradar_title),
        subtitle = stringResource(R.string.pradar_subtitle),
        onBack = onBack,
    ) {
        item(key = "pr_hero") {
            HubSilkHeroCard(serene = serene) {
                HubGlassChip(serene = serene) {
                    Icon(Icons.Rounded.Radar, null, tint = colors.primary, modifier = Modifier.size(14.dp))
                    Text(
                        text = stringResource(R.string.pradar_count_chip, events.size),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = serene.heroOnContent,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.pradar_hero_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = serene.heroOnContent,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.pradar_hero_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = serene.heroOnContent.copy(alpha = 0.78f),
                )
            }
        }

        item(key = "pr_filters") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val cats: List<Pair<Category?, Int>> = listOf(
                    null to R.string.ch_filter_all,
                    Category.CAMERA to R.string.pradar_cat_camera,
                    Category.MIC to R.string.pradar_cat_mic,
                    Category.LOCATION to R.string.pradar_cat_location,
                    Category.CLIPBOARD to R.string.pradar_cat_clipboard,
                    Category.CONTACTS to R.string.pradar_cat_contacts,
                    Category.SMS to R.string.pradar_cat_sms,
                )
                cats.forEach { (cat, lblRes) ->
                    val sel = filterCat == cat
                    Surface(
                        onClick = {
                            haptic(Haptic.CLICK)
                            filterCat = cat
                        },
                        shape = CircleShape,
                        color = if (sel) serene.tonalActive else serene.well,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        border = if (sel) BorderStroke(1.dp, colors.primary.copy(alpha = 0.5f)) else null,
                    ) {
                        Text(
                            text = stringResource(lblRes),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (sel) colors.onSurface else colors.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                    }
                }
            }
        }

        item(key = "pr_timeline") {
            HubSereneSectionCard(
                title = stringResource(R.string.pradar_sec_timeline),
                icon = Icons.Rounded.Radar,
                serene = serene,
            ) {
                if (filtered.isEmpty()) {
                    Text(
                        text = stringResource(R.string.pradar_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        filtered.forEach { ev ->
                            val icon = when (ev.category) {
                                Category.CAMERA -> Icons.Rounded.CameraAlt
                                Category.MIC -> Icons.Rounded.Mic
                                Category.LOCATION -> Icons.Rounded.LocationOn
                                Category.CLIPBOARD -> Icons.Rounded.ContentCopy
                                Category.CONTACTS -> Icons.Rounded.Contacts
                                Category.SMS -> Icons.Rounded.Sms
                            }
                            val ts = ChargingHistoryStore.formatSessionTimestamp(
                                context, ev.lastAccessMs, todayWord, yesterdayWord
                            )
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = serene.well,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Icon(icon, null, tint = colors.primary, modifier = Modifier.size(20.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = ev.appLabel,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${categoryLabel(ev.category)} · $ts",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onSurfaceVariant,
                                        )
                                    }
                                    Surface(
                                        onClick = {
                                            haptic(Haptic.CLICK)
                                            val next = !ev.isRestricted
                                            PrivacyRadarStore.setOpRestricted(
                                                context, ev.uid, ev.packageName, ev.opStr, next
                                            )
                                            events = events.map {
                                                if (it.packageName == ev.packageName && it.opStr == ev.opStr) {
                                                    it.copy(isRestricted = next)
                                                } else it
                                            }
                                        },
                                        shape = CircleShape,
                                        color = if (ev.isRestricted) colors.errorContainer else serene.card,
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                    ) {
                                        Text(
                                            text = stringResource(
                                                if (ev.isRestricted) R.string.pradar_blocked else R.string.pradar_restrict
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (ev.isRestricted) colors.onErrorContainer else colors.primary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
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

@Composable
private fun categoryLabel(cat: Category): String = stringResource(
    when (cat) {
        Category.CAMERA -> R.string.pradar_cat_camera
        Category.MIC -> R.string.pradar_cat_mic
        Category.LOCATION -> R.string.pradar_cat_location
        Category.CLIPBOARD -> R.string.pradar_cat_clipboard
        Category.CONTACTS -> R.string.pradar_cat_contacts
        Category.SMS -> R.string.pradar_cat_sms
    }
)
