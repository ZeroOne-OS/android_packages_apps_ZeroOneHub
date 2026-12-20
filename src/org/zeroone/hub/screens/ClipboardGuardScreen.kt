/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.app.AppOpsManager
import android.content.ClipboardManager
import android.content.Intent
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.zeroone.hub.R
import org.zeroone.hub.ui.HubGlassChip
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.HubSereneSectionCard
import org.zeroone.hub.ui.HubSilkHeroCard
import org.zeroone.hub.ui.InfoBannerCard
import org.zeroone.hub.ui.rememberHubSerenePalette
import org.zeroone.support.expressive.ExpressiveSwitch
import org.zeroone.support.expressive.Haptic
import org.zeroone.support.expressive.rememberHaptic

internal const val KEY_CLIPBOARD_AUTO_CLEAR_SEC = "zeroone_clipboard_auto_clear_sec"

private val CLIPBOARD_TIMEOUT_OPTIONS = listOf(
    0 to R.string.state_off,
    30 to R.string.clip_timeout_30s,
    60 to R.string.clip_timeout_60s,
    180 to R.string.clip_timeout_3m,
    300 to R.string.clip_timeout_5m,
)

private data class ClipboardAppEntry(
    val uid: Int,
    val packageName: String,
    val label: String,
    val icon: ImageBitmap?,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClipboardGuardScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    val serene = rememberHubSerenePalette()

    val appOps = remember(context) { context.getSystemService(AppOpsManager::class.java) }
    val clipboardManager = remember(context) { context.getSystemService(ClipboardManager::class.java) }

    var autoClearSec by remember {
        mutableIntStateOf(
            runCatching { Settings.System.getInt(cr, KEY_CLIPBOARD_AUTO_CLEAR_SEC, 0) }.getOrDefault(0),
        )
    }
    var clearedFeedback by remember { mutableStateOf(false) }
    var apps by remember { mutableStateOf<List<ClipboardAppEntry>?>(null) }
    var blockedUids by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var searchQuery by remember { mutableStateOf("") }
    var blockedOnly by remember { mutableStateOf(false) }

    DisposableEffect(cr) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                autoClearSec = runCatching {
                    Settings.System.getInt(cr, KEY_CLIPBOARD_AUTO_CLEAR_SEC, 0)
                }.getOrDefault(0)
            }
        }
        runCatching {
            cr.registerContentObserver(
                Settings.System.getUriFor(KEY_CLIPBOARD_AUTO_CLEAR_SEC),
                false,
                observer,
            )
        }
        onDispose { cr.unregisterContentObserver(observer) }
    }

    LaunchedEffect(context) {
        val (loadedApps, loadedBlocked) = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val resolved = pm.queryIntentActivities(intent, 0)
            val seen = HashSet<String>()
            val out = ArrayList<ClipboardAppEntry>(resolved.size)
            val blocked = HashSet<Int>()
            for (ri in resolved) {
                val ai = ri.activityInfo?.applicationInfo ?: continue
                val pkg = ai.packageName ?: continue
                val uid = ai.uid
                if (uid < Process.FIRST_APPLICATION_UID || pkg == context.packageName) continue
                if (!seen.add(pkg)) continue
                val label = runCatching { ri.loadLabel(pm).toString() }.getOrDefault(pkg)
                val bmp = runCatching {
                    ri.loadIcon(pm).toBitmap(width = 96, height = 96).asImageBitmap()
                }.getOrNull()
                val mode = runCatching {
                    appOps?.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_READ_CLIPBOARD, uid, pkg)
                }.getOrNull()
                if (mode == AppOpsManager.MODE_IGNORED || mode == AppOpsManager.MODE_ERRORED) {
                    blocked.add(uid)
                }
                out.add(ClipboardAppEntry(uid, pkg, label, bmp))
            }
            out.sortWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
            out to blocked
        }
        apps = loadedApps
        blockedUids = loadedBlocked
    }

    fun setAppClipboardBlocked(entry: ClipboardAppEntry, block: Boolean) {
        val mode = if (block) AppOpsManager.MODE_IGNORED else AppOpsManager.MODE_ALLOWED
        val ok = runCatching {
            appOps?.setMode(AppOpsManager.OP_READ_CLIPBOARD, entry.uid, entry.packageName, mode)
            true
        }.getOrDefault(false)
        if (ok) {
            blockedUids = if (block) blockedUids + entry.uid else blockedUids - entry.uid
        }
    }

    val filteredApps = remember(apps, blockedUids, searchQuery, blockedOnly) {
        val list = apps ?: return@remember emptyList()
        val q = searchQuery.trim().lowercase()
        list.filter { entry ->
            val matchFilter = !blockedOnly || entry.uid in blockedUids
            val matchQuery = q.isEmpty() ||
                entry.label.lowercase().contains(q) ||
                entry.packageName.lowercase().contains(q)
            matchFilter && matchQuery
        }
    }

    val activeTimerRes = CLIPBOARD_TIMEOUT_OPTIONS.firstOrNull { it.first == autoClearSec }?.second
        ?: R.string.state_off

    HubPage(
        title = stringResource(R.string.clip_guard_title),
        subtitle = stringResource(R.string.clip_guard_subtitle),
        onBack = onBack,
        bottomContentPadding = 112.dp,
    ) {
        // 1. Hero
        item(key = "clip_hero") {
            HubSilkHeroCard(serene = serene) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HubGlassChip(serene = serene) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "${stringResource(R.string.clip_auto_clear_short)}: ${stringResource(activeTimerRes)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = serene.heroOnContent,
                        )
                    }
                    if (blockedUids.isNotEmpty()) {
                        HubGlassChip(serene = serene) {
                            Text(
                                text = stringResource(R.string.clip_blocked_chip, blockedUids.size),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = serene.heroOnContent,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.clip_hero_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = serene.heroOnContent,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = stringResource(R.string.clip_hero_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = serene.heroOnContent.copy(alpha = 0.72f),
                )
            }
        }

        // 2. Auto-Clear Timer Card
        item(key = "clip_timer") {
            HubSereneSectionCard(
                title = stringResource(R.string.clip_auto_clear_title),
                icon = Icons.Rounded.Timer,
                serene = serene,
            ) {
                Text(
                    text = stringResource(R.string.clip_auto_clear_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CLIPBOARD_TIMEOUT_OPTIONS.forEach { (sec, labelRes) ->
                        val selected = autoClearSec == sec
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) colors.primary else colors.surfaceContainerHighest,
                            modifier = Modifier.clickable {
                                haptic(Haptic.CLICK)
                                autoClearSec = sec
                                runCatching {
                                    Settings.System.putInt(cr, KEY_CLIPBOARD_AUTO_CLEAR_SEC, sec)
                                }
                            },
                        ) {
                            Text(
                                text = stringResource(labelRes),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                FilledTonalButton(
                    onClick = {
                        haptic(Haptic.CLICK)
                        runCatching { clipboardManager?.clearPrimaryClip() }
                        clearedFeedback = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(
                        text = if (clearedFeedback) {
                            stringResource(R.string.clip_cleared_now)
                        } else {
                            stringResource(R.string.clip_clear_now)
                        },
                    )
                }
            }
        }

        // 3. Per-App Clipboard Blocker Header + Search
        item(key = "clip_apps_header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.clip_per_app_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                    )
                }
                Text(
                    text = stringResource(R.string.clip_per_app_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.app_rr_search_hint)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = null)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ClipFilterPill(
                        label = stringResource(R.string.app_rr_filter_all),
                        selected = !blockedOnly,
                        onClick = {
                            haptic(Haptic.CLICK)
                            blockedOnly = false
                        },
                    )
                    ClipFilterPill(
                        label = stringResource(R.string.clip_filter_blocked, blockedUids.size),
                        selected = blockedOnly,
                        onClick = {
                            haptic(Haptic.CLICK)
                            blockedOnly = true
                        },
                    )
                }
            }
        }

        // 4. App List
        if (apps == null) {
            item(key = "clip_loading") {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
        } else if (filteredApps.isEmpty()) {
            item(key = "clip_empty") {
                InfoBannerCard(summary = stringResource(R.string.app_rr_empty))
            }
        } else {
            items(filteredApps, key = { it.packageName }) { entry ->
                val isBlocked = entry.uid in blockedUids
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isBlocked) colors.surfaceContainerHigh else colors.surfaceContainerLow,
                    border = if (isBlocked) BorderStroke(1.dp, colors.primary.copy(alpha = 0.4f)) else null,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (entry.icon != null) {
                            Image(
                                bitmap = entry.icon,
                                contentDescription = null,
                                modifier = Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)),
                            )
                        } else {
                            Surface(
                                shape = RoundedCornerShape(11.dp),
                                color = colors.primaryContainer,
                                modifier = Modifier.size(38.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = null,
                                        tint = colors.onPrimaryContainer,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (isBlocked) {
                                    stringResource(R.string.clip_app_blocked_state)
                                } else {
                                    entry.packageName
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isBlocked) colors.primary else colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        ExpressiveSwitch(
                            checked = isBlocked,
                            onCheckedChange = { block ->
                                haptic(if (block) Haptic.TOGGLE_ON else Haptic.TOGGLE_OFF)
                                setAppClipboardBlocked(entry, block)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ClipFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) colors.primaryContainer else colors.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) colors.primary else colors.outlineVariant.copy(alpha = 0.5f),
        ),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
        )
    }
}
