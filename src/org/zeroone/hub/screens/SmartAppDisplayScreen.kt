/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.content.ContentResolver
import android.content.Intent
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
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
import org.zeroone.hub.ui.HubSilkHeroCard
import org.zeroone.hub.ui.InfoBannerCard
import org.zeroone.hub.ui.rememberHubSerenePalette
import org.zeroone.support.expressive.Haptic
import org.zeroone.support.expressive.rememberHaptic

internal const val KEY_APP_AUTO_ROTATE = "zeroone_app_auto_rotate"
internal const val KEY_APP_KEEP_SCREEN_ON = "zeroone_app_keep_screen_on"

private data class SmartDisplayAppEntry(
    val packageName: String,
    val label: String,
    val icon: ImageBitmap?,
)

private fun readPkgSet(cr: ContentResolver, key: String): Set<String> {
    val raw = runCatching { Settings.System.getString(cr, key) }.getOrNull().orEmpty()
    if (raw.isBlank()) return emptySet()
    return raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
}

private fun writePkgSet(cr: ContentResolver, key: String, set: Set<String>) {
    runCatching {
        Settings.System.putString(cr, key, set.sorted().joinToString(","))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmartAppDisplayScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    val serene = rememberHubSerenePalette()

    var rotateSet by remember { mutableStateOf(readPkgSet(cr, KEY_APP_AUTO_ROTATE)) }
    var keepOnSet by remember { mutableStateOf(readPkgSet(cr, KEY_APP_KEEP_SCREEN_ON)) }
    var apps by remember { mutableStateOf<List<SmartDisplayAppEntry>?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var activeOnly by remember { mutableStateOf(false) }

    DisposableEffect(cr) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                rotateSet = readPkgSet(cr, KEY_APP_AUTO_ROTATE)
                keepOnSet = readPkgSet(cr, KEY_APP_KEEP_SCREEN_ON)
            }
        }
        runCatching {
            cr.registerContentObserver(Settings.System.getUriFor(KEY_APP_AUTO_ROTATE), false, observer)
            cr.registerContentObserver(Settings.System.getUriFor(KEY_APP_KEEP_SCREEN_ON), false, observer)
        }
        onDispose { cr.unregisterContentObserver(observer) }
    }

    LaunchedEffect(context) {
        apps = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val resolved = pm.queryIntentActivities(intent, 0)
            val seen = HashSet<String>()
            val out = ArrayList<SmartDisplayAppEntry>(resolved.size)
            for (ri in resolved) {
                val pkg = ri.activityInfo?.packageName ?: continue
                if (!seen.add(pkg)) continue
                val label = runCatching { ri.loadLabel(pm).toString() }.getOrDefault(pkg)
                val bmp = runCatching {
                    ri.loadIcon(pm).toBitmap(width = 96, height = 96).asImageBitmap()
                }.getOrNull()
                out.add(SmartDisplayAppEntry(pkg, label, bmp))
            }
            out.sortWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
            out
        }
    }

    val installedActiveCount = remember(apps, rotateSet, keepOnSet) {
        val list = apps ?: return@remember (rotateSet + keepOnSet).size
        list.count { it.packageName in rotateSet || it.packageName in keepOnSet }
    }

    val filteredApps = remember(apps, rotateSet, keepOnSet, searchQuery, activeOnly) {
        val list = apps ?: return@remember emptyList()
        val q = searchQuery.trim().lowercase()
        list.filter { entry ->
            val active = entry.packageName in rotateSet || entry.packageName in keepOnSet
            val matchFilter = !activeOnly || active
            val matchQuery = q.isEmpty() ||
                entry.label.lowercase().contains(q) ||
                entry.packageName.lowercase().contains(q)
            matchFilter && matchQuery
        }
    }

    HubPage(
        title = stringResource(R.string.smart_disp_title),
        subtitle = stringResource(R.string.smart_disp_subtitle),
        onBack = onBack,
        bottomContentPadding = 112.dp,
    ) {
        // 1. Hero
        item(key = "sd_hero") {
            HubSilkHeroCard(serene = serene) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HubGlassChip(serene = serene) {
                            Icon(
                                imageVector = Icons.Rounded.ScreenRotation,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = stringResource(R.string.smart_disp_rot_chip, rotateSet.size),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = serene.heroOnContent,
                            )
                        }
                        HubGlassChip(serene = serene) {
                            Icon(
                                imageVector = Icons.Rounded.LightMode,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = stringResource(R.string.smart_disp_awake_chip, keepOnSet.size),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = serene.heroOnContent,
                            )
                        }
                    }

                    if (rotateSet.isNotEmpty() || keepOnSet.isNotEmpty()) {
                        Surface(
                            shape = CircleShape,
                            color = colors.primary.copy(alpha = 0.16f),
                            onClick = {
                                haptic(Haptic.CLICK)
                                rotateSet = emptySet()
                                keepOnSet = emptySet()
                                writePkgSet(cr, KEY_APP_AUTO_ROTATE, emptySet())
                                writePkgSet(cr, KEY_APP_KEEP_SCREEN_ON, emptySet())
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
                                    text = stringResource(R.string.app_rr_reset_all),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.primary,
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.smart_disp_hero_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = serene.heroOnContent,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = stringResource(R.string.smart_disp_hero_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = serene.heroOnContent.copy(alpha = 0.72f),
                )
            }
        }

        // 2. Search + Filter
        item(key = "sd_controls") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                    SmartDispFilterChip(
                        label = stringResource(R.string.app_rr_filter_all),
                        selected = !activeOnly,
                        onClick = {
                            haptic(Haptic.CLICK)
                            activeOnly = false
                        },
                    )
                    SmartDispFilterChip(
                        label = stringResource(R.string.app_rr_filter_custom, installedActiveCount),
                        selected = activeOnly,
                        onClick = {
                            haptic(Haptic.CLICK)
                            activeOnly = true
                        },
                    )
                }
            }
        }

        // 3. App List
        if (apps == null) {
            item(key = "sd_loading") {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
        } else if (filteredApps.isEmpty()) {
            item(key = "sd_empty") {
                InfoBannerCard(summary = stringResource(R.string.app_rr_empty))
            }
        } else {
            items(filteredApps, key = { it.packageName }) { app ->
                val rotOn = app.packageName in rotateSet
                val awakeOn = app.packageName in keepOnSet
                val anyOn = rotOn || awakeOn
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (anyOn) colors.surfaceContainerHigh else colors.surfaceContainerLow,
                    border = if (anyOn) BorderStroke(1.dp, colors.primary.copy(alpha = 0.4f)) else null,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (app.icon != null) {
                                Image(
                                    bitmap = app.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = app.packageName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            SmartDispPill(
                                label = stringResource(R.string.smart_disp_pill_rotate),
                                icon = Icons.Rounded.ScreenRotation,
                                active = rotOn,
                                onClick = {
                                    haptic(Haptic.CLICK)
                                    val next = if (rotOn) rotateSet - app.packageName else rotateSet + app.packageName
                                    rotateSet = next
                                    writePkgSet(cr, KEY_APP_AUTO_ROTATE, next)
                                },
                            )
                            SmartDispPill(
                                label = stringResource(R.string.smart_disp_pill_awake),
                                icon = Icons.Rounded.LightMode,
                                active = awakeOn,
                                onClick = {
                                    haptic(Haptic.CLICK)
                                    val next = if (awakeOn) keepOnSet - app.packageName else keepOnSet + app.packageName
                                    keepOnSet = next
                                    writePkgSet(cr, KEY_APP_KEEP_SCREEN_ON, next)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmartDispFilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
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

@Composable
private fun SmartDispPill(
    label: String,
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (active) colors.primary else colors.surfaceContainerHighest,
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) colors.onPrimary else colors.onSurfaceVariant,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (active) colors.onPrimary else colors.onSurfaceVariant,
            )
        }
    }
}
