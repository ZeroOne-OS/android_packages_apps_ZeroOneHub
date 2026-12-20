/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.database.ContentObserver
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Display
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
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import java.util.TreeSet
import kotlin.math.roundToInt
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

internal const val KEY_APP_REFRESH_RATES = "zeroone_app_refresh_rates"

private data class LaunchableAppEntry(
    val packageName: String,
    val label: String,
    val icon: ImageBitmap?,
)

private fun readAppRefreshRates(cr: ContentResolver): Map<String, Int> {
    val raw = runCatching { Settings.System.getString(cr, KEY_APP_REFRESH_RATES) }.getOrNull()
        ?: return emptyMap()
    val map = LinkedHashMap<String, Int>()
    raw.split(",").forEach { entry ->
        val split = entry.indexOf('=')
        if (split > 0) {
            val pkg = entry.substring(0, split).trim()
            val hz = entry.substring(split + 1).trim().toFloatOrNull()?.roundToInt()
            if (pkg.isNotEmpty() && hz != null && hz > 0) {
                map[pkg] = hz
            }
        }
    }
    return map
}

private fun writeAppRefreshRates(cr: ContentResolver, map: Map<String, Int>) {
    val serialized = map.entries
        .filter { it.key.isNotBlank() && it.value > 0 }
        .joinToString(",") { "${it.key}=${it.value}" }
    runCatching {
        Settings.System.putString(cr, KEY_APP_REFRESH_RATES, serialized)
    }
}

private fun querySupportedRefreshRates(context: Context): List<Int> {
    val display = runCatching {
        context.getSystemService(DisplayManager::class.java)?.getDisplay(Display.DEFAULT_DISPLAY)
    }.getOrNull() ?: runCatching { context.display }.getOrNull()
    val rates = TreeSet<Int>()
    display?.supportedModes?.forEach { mode ->
        val hz = mode.refreshRate.roundToInt()
        if (hz > 0) rates.add(hz)
    }
    return rates.toList()
}

private fun isFixedRefreshRateLocked(cr: ContentResolver): Boolean {
    val minRate = runCatching {
        Settings.System.getFloat(cr, Settings.System.MIN_REFRESH_RATE, 0f)
    }.getOrDefault(0f)
    val peakRate = runCatching {
        Settings.System.getFloat(cr, Settings.System.PEAK_REFRESH_RATE, 0f)
    }.getOrDefault(0f)
    return minRate > 0f && minRate.isFinite() && minRate == peakRate
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppRefreshRateScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    val serene = rememberHubSerenePalette()

    val supportedRates = remember(context) { querySupportedRefreshRates(context) }
    var appRates by remember { mutableStateOf(readAppRefreshRates(cr)) }
    var fixedRateLocked by remember { mutableStateOf(isFixedRefreshRateLocked(cr)) }
    var searchQuery by remember { mutableStateOf("") }
    var customizedOnly by remember { mutableStateOf(false) }
    var apps by remember { mutableStateOf<List<LaunchableAppEntry>?>(null) }

    DisposableEffect(cr) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                appRates = readAppRefreshRates(cr)
                fixedRateLocked = isFixedRefreshRateLocked(cr)
            }
        }
        runCatching {
            cr.registerContentObserver(Settings.System.getUriFor(KEY_APP_REFRESH_RATES), false, observer)
            cr.registerContentObserver(Settings.System.getUriFor(Settings.System.MIN_REFRESH_RATE), false, observer)
            cr.registerContentObserver(Settings.System.getUriFor(Settings.System.PEAK_REFRESH_RATE), false, observer)
        }
        onDispose { cr.unregisterContentObserver(observer) }
    }

    LaunchedEffect(context) {
        apps = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val resolved = pm.queryIntentActivities(intent, 0)
            val seen = HashSet<String>()
            val out = ArrayList<LaunchableAppEntry>(resolved.size)
            for (ri in resolved) {
                val pkg = ri.activityInfo?.packageName ?: continue
                if (!seen.add(pkg)) continue
                val label = runCatching { ri.loadLabel(pm).toString() }.getOrDefault(pkg)
                val bmp = runCatching {
                    ri.loadIcon(pm).toBitmap(width = 96, height = 96).asImageBitmap()
                }.getOrNull()
                out.add(LaunchableAppEntry(pkg, label, bmp))
            }
            out.sortWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
            out
        }
    }

    val installedCustomCount = remember(apps, appRates) {
        val list = apps ?: return@remember appRates.size
        list.count { appRates.containsKey(it.packageName) }
    }

    fun updateRate(pkg: String, hz: Int?) {
        val installedPkgs = apps?.mapTo(HashSet()) { it.packageName }
        val next = LinkedHashMap<String, Int>()
        appRates.forEach { (k, v) ->
            if (installedPkgs == null || k in installedPkgs) next[k] = v
        }
        if (hz == null || hz <= 0) {
            next.remove(pkg)
        } else {
            next[pkg] = hz
        }
        appRates = next
        writeAppRefreshRates(cr, next)
    }

    val filteredApps = remember(apps, searchQuery, customizedOnly, appRates) {
        val list = apps ?: return@remember emptyList()
        val q = searchQuery.trim().lowercase()
        list.filter { entry ->
            val matchFilter = !customizedOnly || appRates.containsKey(entry.packageName)
            val matchQuery = q.isEmpty() ||
                entry.label.lowercase().contains(q) ||
                entry.packageName.lowercase().contains(q)
            matchFilter && matchQuery
        }
    }

    val rangeLabel = if (supportedRates.size >= 2) {
        "${supportedRates.first()} – ${supportedRates.last()} Hz"
    } else if (supportedRates.size == 1) {
        "${supportedRates.first()} Hz"
    } else {
        "60 Hz"
    }

    HubPage(
        title = stringResource(R.string.app_rr_title),
        subtitle = stringResource(R.string.app_rr_subtitle),
        onBack = onBack,
        bottomContentPadding = 112.dp,
    ) {
        // 1. Hero Card
        item(key = "app_rr_hero") {
            HubSilkHeroCard(serene = serene) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HubGlassChip(serene = serene) {
                            Icon(
                                imageVector = Icons.Rounded.Speed,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = rangeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = serene.heroOnContent,
                            )
                        }
                        HubGlassChip(serene = serene) {
                            Text(
                                text = stringResource(R.string.app_rr_count_chip, installedCustomCount),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = serene.heroOnContent,
                            )
                        }
                    }

                    if (installedCustomCount > 0 || appRates.isNotEmpty()) {
                        Surface(
                            shape = CircleShape,
                            color = colors.primary.copy(alpha = 0.16f),
                            onClick = {
                                haptic(Haptic.CLICK)
                                appRates = emptyMap()
                                writeAppRefreshRates(cr, emptyMap())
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
                    text = stringResource(R.string.app_rr_hero_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = serene.heroOnContent,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = stringResource(R.string.app_rr_hero_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = serene.heroOnContent.copy(alpha = 0.72f),
                )
            }
        }

        // 2. Warning if panel only supports 1 refresh rate
        if (supportedRates.size < 2) {
            item(key = "app_rr_single_mode") {
                InfoBannerCard(summary = stringResource(R.string.app_rr_unsupported))
            }
            return@HubPage
        }

        // 3. Warning banner if Fixed Refresh Rate is currently locked (min == peak)
        if (fixedRateLocked) {
            item(key = "app_rr_fixed_warn") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.tertiaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.app_rr_fixed_warning),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onTertiaryContainer,
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = colors.tertiary,
                            onClick = {
                                haptic(Haptic.CLICK)
                                runCatching {
                                    Settings.System.putFloat(
                                        cr,
                                        Settings.System.MIN_REFRESH_RATE,
                                        supportedRates.first().toFloat(),
                                    )
                                    Settings.System.putFloat(
                                        cr,
                                        Settings.System.PEAK_REFRESH_RATE,
                                        supportedRates.last().toFloat(),
                                    )
                                }
                                fixedRateLocked = isFixedRefreshRateLocked(cr)
                            },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = null,
                                    tint = colors.onTertiary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = stringResource(R.string.app_rr_unlock_variable),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onTertiary,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Search & Filter bar
        item(key = "app_rr_search") {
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
                    RefreshFilterChip(
                        label = stringResource(R.string.app_rr_filter_all),
                        selected = !customizedOnly,
                        onClick = {
                            haptic(Haptic.CLICK)
                            customizedOnly = false
                        },
                    )
                    RefreshFilterChip(
                        label = stringResource(R.string.app_rr_filter_custom, installedCustomCount),
                        selected = customizedOnly,
                        onClick = {
                            haptic(Haptic.CLICK)
                            customizedOnly = true
                        },
                    )
                }
            }
        }

        // 5. Loading or App List
        if (apps == null) {
            item(key = "app_rr_loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
        } else if (filteredApps.isEmpty()) {
            item(key = "app_rr_empty") {
                InfoBannerCard(summary = stringResource(R.string.app_rr_empty))
            }
        } else {
            items(filteredApps, key = { it.packageName }) { app ->
                val currentHz = appRates[app.packageName]
                AppRefreshRateRowCard(
                    app = app,
                    supportedRates = supportedRates,
                    selectedHz = currentHz,
                    onSelectHz = { hz ->
                        haptic(Haptic.CLICK)
                        updateRate(app.packageName, hz)
                    },
                )
            }
        }
    }
}

@Composable
private fun RefreshFilterChip(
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppRefreshRateRowCard(
    app: LaunchableAppEntry,
    supportedRates: List<Int>,
    selectedHz: Int?,
    onSelectHz: (Int?) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val isCustom = selectedHz != null

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (isCustom) {
            colors.surfaceContainerHigh
        } else {
            colors.surfaceContainerLow
        },
        border = if (isCustom) {
            BorderStroke(1.dp, colors.primary.copy(alpha = 0.45f))
        } else {
            null
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (app.icon != null) {
                    Image(
                        bitmap = app.icon,
                        contentDescription = null,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.primaryContainer,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Speed,
                                contentDescription = null,
                                tint = colors.onPrimaryContainer,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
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

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isCustom) colors.primaryContainer else colors.surfaceContainerHighest,
                ) {
                    Text(
                        text = if (selectedHz != null) "${selectedHz} Hz" else stringResource(R.string.app_rr_auto),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isCustom) colors.onPrimaryContainer else colors.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                RateOptionChip(
                    label = stringResource(R.string.app_rr_auto),
                    selected = selectedHz == null,
                    onClick = { onSelectHz(null) },
                )
                supportedRates.forEach { hz ->
                    RateOptionChip(
                        label = "${hz} Hz",
                        selected = selectedHz == hz,
                        onClick = { onSelectHz(hz) },
                    )
                }
            }
        }
    }
}

@Composable
private fun RateOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) colors.primary else colors.surfaceContainerHighest,
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}
