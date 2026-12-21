/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.zeroone.hub.R
import org.zeroone.hub.data.AutoStartStore
import org.zeroone.hub.data.ManagedAppInfo
import org.zeroone.hub.data.ZeroFreezeStore
import org.zeroone.hub.data.ZeroOneAppLoader
import org.zeroone.hub.data.readSysInt
import org.zeroone.hub.data.readSysString
import org.zeroone.hub.data.writeSysInt
import org.zeroone.hub.data.writeSysString
import org.zeroone.hub.ui.Haptic
import org.zeroone.hub.ui.HubGlassChip
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.HubSerenePalette
import org.zeroone.hub.ui.HubSereneSectionCard
import org.zeroone.hub.ui.HubSilkHeroCard
import org.zeroone.hub.ui.rememberHaptic
import org.zeroone.hub.ui.rememberHubSerenePalette
import org.zeroone.support.expressive.ExpressiveSwitch

private const val KEY_FREEZE_PKGS = "zeroone_zerofreeze_packages"
private const val KEY_FREEZE_DELAY = "zeroone_zerofreeze_delay_min"
private const val KEY_FREEZE_TRIGGER = "zeroone_zerofreeze_trigger"
private const val KEY_DPI_CONFIG = "zeroone_app_dpi_config"
private const val KEY_PERF_PROFILE = "zeroone_perf_profile"
private const val KEY_PERF_APPS = "zeroone_perf_app_profiles"

// ==================== #5 AUTO-START & BACKGROUND MANAGER ====================

@Composable
fun AutoStartManagerScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val haptic = rememberHaptic()
    val serene = rememberHubSerenePalette()
    val colors = MaterialTheme.colorScheme

    var apps by remember { mutableStateOf<List<ManagedAppInfo>>(emptyList()) }
    var restrictedMap by remember { mutableStateOf<Map<String, Boolean>>(emptyMap()) }
    var query by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val loaded = withContext(Dispatchers.IO) { ZeroOneAppLoader.loadUserApps(context) }
        val state = withContext(Dispatchers.IO) {
            loaded.associate { it.packageName to AutoStartStore.isBackgroundRestricted(context, it.uid, it.packageName) }
        }
        apps = loaded
        restrictedMap = state
    }

    val restrictedCount = restrictedMap.values.count { it }
    val filtered = remember(apps, query, restrictedMap) {
        apps.filter {
            query.isBlank() || it.label.contains(query, ignoreCase = true) ||
                it.packageName.contains(query, ignoreCase = true)
        }.sortedWith(compareByDescending<ManagedAppInfo> { restrictedMap[it.packageName] == true }.thenBy { it.label.lowercase() })
    }

    HubPage(
        title = stringResource(R.string.autostart_title),
        subtitle = stringResource(R.string.autostart_subtitle),
        onBack = onBack,
    ) {
        item(key = "as_hero") {
            HubSilkHeroCard(serene = serene) {
                HubGlassChip(serene = serene) {
                    Icon(Icons.Rounded.PowerSettingsNew, null, tint = colors.primary, modifier = Modifier.size(14.dp))
                    Text(
                        text = stringResource(R.string.autostart_restricted_count, restrictedCount),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = serene.heroOnContent,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.autostart_hero_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = serene.heroOnContent,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.autostart_hero_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = serene.heroOnContent.copy(alpha = 0.78f),
                )
            }
        }

        item(key = "as_search") {
            HubAppSearchBar(query = query, onQueryChange = { query = it }, serene = serene)
        }

        item(key = "as_list") {
            HubSereneSectionCard(
                title = stringResource(R.string.autostart_sec_apps),
                icon = Icons.Rounded.PowerSettingsNew,
                serene = serene,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    filtered.forEach { app ->
                        val restricted = restrictedMap[app.packageName] == true
                        AppSwitchRow(
                            app = app,
                            subtitle = stringResource(
                                if (restricted) R.string.autostart_state_blocked else R.string.autostart_state_allowed
                            ),
                            checked = restricted,
                            serene = serene,
                            onCheckedChange = { on ->
                                haptic(if (on) Haptic.TOGGLE_ON else Haptic.TOGGLE_OFF)
                                AutoStartStore.setBackgroundRestricted(context, app.uid, app.packageName, on)
                                restrictedMap = restrictedMap.toMutableMap().apply { put(app.packageName, on) }
                            },
                        )
                    }
                }
            }
        }
    }
}

// ==================== #6 ZEROFREEZE AUTO-HIBERNATE ====================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ZeroFreezeScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val haptic = rememberHaptic()
    val serene = rememberHubSerenePalette()
    val colors = MaterialTheme.colorScheme

    var apps by remember { mutableStateOf<List<ManagedAppInfo>>(emptyList()) }
    var selectedPkgs by remember {
        mutableStateOf(
            readSysString(context, KEY_FREEZE_PKGS)
                .split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        )
    }
    var delayMin by remember { mutableIntStateOf(readSysInt(context, KEY_FREEZE_DELAY, 5)) }
    var query by remember { mutableStateOf("") }
    var lastStatus by remember { mutableStateOf<ZeroFreezeStore.FreezeStatus?>(null) }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) { ZeroOneAppLoader.loadUserApps(context) }
        lastStatus = withContext(Dispatchers.IO) { ZeroFreezeStore.loadStatus() }
    }

    fun persistPkgs(next: Set<String>) {
        selectedPkgs = next
        writeSysString(context, KEY_FREEZE_PKGS, next.sorted().joinToString(","))
    }

    val filtered = remember(apps, query, selectedPkgs) {
        apps.filter {
            query.isBlank() || it.label.contains(query, ignoreCase = true) ||
                it.packageName.contains(query, ignoreCase = true)
        }.sortedWith(compareByDescending<ManagedAppInfo> { it.packageName in selectedPkgs }.thenBy { it.label.lowercase() })
    }

    HubPage(
        title = stringResource(R.string.freeze_title),
        subtitle = stringResource(R.string.freeze_subtitle),
        onBack = onBack,
    ) {
        item(key = "zf_hero") {
            HubSilkHeroCard(serene = serene) {
                HubGlassChip(serene = serene) {
                    Icon(Icons.Rounded.AcUnit, null, tint = colors.primary, modifier = Modifier.size(14.dp))
                    Text(
                        text = stringResource(R.string.freeze_tile_count, selectedPkgs.size),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = serene.heroOnContent,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.freeze_hero_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = serene.heroOnContent,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.freeze_hero_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = serene.heroOnContent.copy(alpha = 0.78f),
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        haptic(Haptic.CLICK)
                        runCatching {
                            Settings.System.putLong(
                                context.contentResolver, KEY_FREEZE_TRIGGER, System.currentTimeMillis()
                            )
                        }
                    },
                    enabled = selectedPkgs.isNotEmpty(),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
                ) {
                    Icon(Icons.Rounded.AcUnit, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(stringResource(R.string.freeze_now_btn))
                }
                lastStatus?.let { st ->
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.freeze_last_run, st.lastFrozenCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = serene.heroOnContent.copy(alpha = 0.72f),
                    )
                }
            }
        }

        item(key = "zf_delay") {
            HubSereneSectionCard(
                title = stringResource(R.string.freeze_sec_delay),
                icon = Icons.Rounded.Tune,
                serene = serene,
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(0, 1, 3, 5, 10, 15, 30).forEach { m ->
                        val sel = delayMin == m
                        Surface(
                            onClick = {
                                haptic(Haptic.CLICK)
                                delayMin = m
                                writeSysInt(context, KEY_FREEZE_DELAY, m)
                            },
                            shape = CircleShape,
                            color = if (sel) serene.tonalActive else serene.well,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = if (sel) BorderStroke(1.dp, colors.primary.copy(alpha = 0.5f)) else null,
                        ) {
                            Text(
                                text = if (m == 0) stringResource(R.string.freeze_delay_manual) else "${m} min",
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

        item(key = "zf_search") {
            HubAppSearchBar(query = query, onQueryChange = { query = it }, serene = serene)
        }

        item(key = "zf_apps") {
            HubSereneSectionCard(
                title = stringResource(R.string.freeze_sec_apps),
                icon = Icons.Rounded.AcUnit,
                serene = serene,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    filtered.forEach { app ->
                        val checked = app.packageName in selectedPkgs
                        AppSwitchRow(
                            app = app,
                            subtitle = app.packageName,
                            checked = checked,
                            serene = serene,
                            onCheckedChange = { on ->
                                haptic(if (on) Haptic.TOGGLE_ON else Haptic.TOGGLE_OFF)
                                val next = selectedPkgs.toMutableSet()
                                if (on) next.add(app.packageName) else next.remove(app.packageName)
                                persistPkgs(next)
                            },
                        )
                    }
                }
            }
        }
    }
}

// ==================== #7 PER-APP DPI & FONT SCALE STUDIO ====================

@Composable
fun AppDpiStudioScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val haptic = rememberHaptic()
    val serene = rememberHubSerenePalette()
    val colors = MaterialTheme.colorScheme

    var apps by remember { mutableStateOf<List<ManagedAppInfo>>(emptyList()) }
    var overrides by remember { mutableStateOf(parseDpiMap(readSysString(context, KEY_DPI_CONFIG))) }
    var editingPkg by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) { ZeroOneAppLoader.loadUserApps(context) }
    }

    fun persist(next: Map<String, Pair<Int, Int>>) {
        overrides = next
        val serialized = next.entries
            .filter { it.value.first != 100 || it.value.second != 100 }
            .joinToString(",") { "${it.key}:${it.value.first}:${it.value.second}" }
        writeSysString(context, KEY_DPI_CONFIG, serialized)
    }

    val filtered = remember(apps, query, overrides) {
        apps.filter {
            query.isBlank() || it.label.contains(query, ignoreCase = true) ||
                it.packageName.contains(query, ignoreCase = true)
        }.sortedWith(compareByDescending<ManagedAppInfo> { it.packageName in overrides }.thenBy { it.label.lowercase() })
    }

    HubPage(
        title = stringResource(R.string.dpi_title),
        subtitle = stringResource(R.string.dpi_subtitle),
        onBack = onBack,
    ) {
        item(key = "dpi_hero") {
            HubSilkHeroCard(serene = serene) {
                HubGlassChip(serene = serene) {
                    Icon(Icons.Rounded.AspectRatio, null, tint = colors.primary, modifier = Modifier.size(14.dp))
                    Text(
                        text = stringResource(R.string.dpi_active_count, overrides.size),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = serene.heroOnContent,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.dpi_hero_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = serene.heroOnContent,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.dpi_hero_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = serene.heroOnContent.copy(alpha = 0.78f),
                )
            }
        }

        // Inline editor for selected app with live scale preview
        val activeApp = apps.firstOrNull { it.packageName == editingPkg }
        if (activeApp != null) {
            val pair = overrides[activeApp.packageName] ?: (100 to 100)
            item(key = "dpi_editor_${activeApp.packageName}") {
                HubSereneSectionCard(
                    title = activeApp.label,
                    icon = Icons.Rounded.AspectRatio,
                    serene = serene,
                ) {
                    // Live scaled text preview
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = serene.well,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            val combined = (pair.first / 100f) * (pair.second / 100f)
                            Text(
                                text = stringResource(R.string.dpi_preview_sample),
                                fontSize = (15f * combined).coerceIn(10f, 24f).sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.onSurface,
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.dpi_scale_label, pair.first),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Slider(
                        value = pair.first.toFloat(),
                        onValueChange = { v ->
                            val next = overrides.toMutableMap()
                            val d = (v / 5f).roundToInt() * 5
                            if (d == 100 && pair.second == 100) next.remove(activeApp.packageName)
                            else next[activeApp.packageName] = d to pair.second
                            persist(next)
                        },
                        valueRange = 75f..135f,
                        steps = 11,
                    )
                    Text(
                        text = stringResource(R.string.dpi_font_label, pair.second),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Slider(
                        value = pair.second.toFloat(),
                        onValueChange = { v ->
                            val next = overrides.toMutableMap()
                            val f = (v / 5f).roundToInt() * 5
                            if (pair.first == 100 && f == 100) next.remove(activeApp.packageName)
                            else next[activeApp.packageName] = pair.first to f
                            persist(next)
                        },
                        valueRange = 75f..135f,
                        steps = 11,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        Surface(
                            onClick = {
                                haptic(Haptic.CLICK)
                                val next = overrides.toMutableMap()
                                next.remove(activeApp.packageName)
                                persist(next)
                                editingPkg = null
                            },
                            shape = CircleShape,
                            color = serene.well,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ) {
                            Text(
                                text = stringResource(R.string.dpi_reset_app),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.primary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }
        }

        item(key = "dpi_search") {
            HubAppSearchBar(query = query, onQueryChange = { query = it }, serene = serene)
        }

        item(key = "dpi_apps") {
            HubSereneSectionCard(
                title = stringResource(R.string.dpi_sec_apps),
                icon = Icons.Rounded.Tune,
                serene = serene,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    filtered.forEach { app ->
                        val ov = overrides[app.packageName]
                        val isEditing = editingPkg == app.packageName
                        Surface(
                            onClick = {
                                haptic(Haptic.CLICK)
                                editingPkg = if (isEditing) null else app.packageName
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = if (isEditing) serene.tonalActive else serene.well,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = if (ov != null) BorderStroke(1.dp, colors.primary.copy(alpha = 0.45f)) else null,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                AppIconSmall(app)
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = if (ov != null) "DPI ${ov.first}% · Font ${ov.second}%" else stringResource(R.string.dpi_default_label),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (ov != null) colors.primary else colors.onSurfaceVariant,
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

private fun parseDpiMap(raw: String): Map<String, Pair<Int, Int>> {
    if (raw.isBlank()) return emptyMap()
    val out = LinkedHashMap<String, Pair<Int, Int>>()
    raw.split(",").forEach { token ->
        val p = token.trim().split(":")
        if (p.size >= 3 && p[0].isNotBlank()) {
            val d = p[1].toIntOrNull()?.coerceIn(75, 135) ?: 100
            val f = p[2].toIntOrNull()?.coerceIn(75, 135) ?: 100
            if (d != 100 || f != 100) out[p[0]] = d to f
        }
    }
    return out
}

// ==================== #8 QUICK PERFORMANCE / THERMAL PROFILES ====================

@Composable
fun PerfProfilesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val haptic = rememberHaptic()
    val serene = rememberHubSerenePalette()
    val colors = MaterialTheme.colorScheme

    var globalMode by remember { mutableIntStateOf(readSysInt(context, KEY_PERF_PROFILE, 0)) }
    var apps by remember { mutableStateOf<List<ManagedAppInfo>>(emptyList()) }
    var appModes by remember { mutableStateOf(parsePerfMap(readSysString(context, KEY_PERF_APPS))) }
    var query by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) { ZeroOneAppLoader.loadUserApps(context) }
    }

    fun persistAppModes(next: Map<String, Int>) {
        appModes = next
        val str = next.entries.filter { it.value != 0 }.joinToString(",") { "${it.key}:${it.value}" }
        writeSysString(context, KEY_PERF_APPS, str)
    }

    val filtered = remember(apps, query, appModes) {
        apps.filter {
            query.isBlank() || it.label.contains(query, ignoreCase = true) ||
                it.packageName.contains(query, ignoreCase = true)
        }.sortedWith(compareByDescending<ManagedAppInfo> { (appModes[it.packageName] ?: 0) != 0 }.thenBy { it.label.lowercase() })
    }

    HubPage(
        title = stringResource(R.string.perf_title),
        subtitle = stringResource(R.string.perf_subtitle),
        onBack = onBack,
    ) {
        item(key = "perf_hero") {
            HubSilkHeroCard(serene = serene) {
                HubGlassChip(serene = serene) {
                    Icon(Icons.Rounded.Speed, null, tint = colors.primary, modifier = Modifier.size(14.dp))
                    Text(
                        text = when (globalMode) {
                            1 -> stringResource(R.string.perf_mode_eco)
                            2 -> stringResource(R.string.perf_mode_turbo)
                            else -> stringResource(R.string.perf_mode_balanced)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = serene.heroOnContent,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.perf_hero_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = serene.heroOnContent,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.perf_hero_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = serene.heroOnContent.copy(alpha = 0.78f),
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val items = listOf(
                        Triple(1, R.string.perf_mode_eco, Icons.Rounded.Eco),
                        Triple(0, R.string.perf_mode_balanced, Icons.Rounded.Speed),
                        Triple(2, R.string.perf_mode_turbo, Icons.Rounded.Bolt),
                    )
                    items.forEach { (mode, titleRes, icon) ->
                        val sel = globalMode == mode
                        Surface(
                            onClick = {
                                haptic(Haptic.CLICK)
                                globalMode = mode
                                writeSysInt(context, KEY_PERF_PROFILE, mode)
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = if (sel) serene.heroCardSelectedBg else serene.heroCardBg,
                            contentColor = serene.heroOnContent,
                            border = if (sel) BorderStroke(1.2.dp, colors.primary.copy(alpha = 0.65f)) else null,
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(icon, null, tint = if (sel) colors.primary else serene.heroOnContent, modifier = Modifier.size(20.dp))
                                Text(
                                    text = stringResource(titleRes),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = serene.heroOnContent,
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "perf_search") {
            HubAppSearchBar(query = query, onQueryChange = { query = it }, serene = serene)
        }

        item(key = "perf_apps") {
            HubSereneSectionCard(
                title = stringResource(R.string.perf_sec_apps),
                icon = Icons.Rounded.Tune,
                serene = serene,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    filtered.forEach { app ->
                        val mode = appModes[app.packageName] ?: 0
                        Surface(
                            onClick = {
                                haptic(Haptic.CLICK)
                                val next = (mode + 1) % 3
                                val map = appModes.toMutableMap()
                                if (next == 0) map.remove(app.packageName) else map[app.packageName] = next
                                persistAppModes(map)
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = serene.well,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = if (mode != 0) BorderStroke(1.dp, colors.primary.copy(alpha = 0.45f)) else null,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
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
                                    shape = CircleShape,
                                    color = if (mode != 0) serene.tonalActive else serene.card,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                ) {
                                    Text(
                                        text = when (mode) {
                                            1 -> stringResource(R.string.perf_mode_eco)
                                            2 -> stringResource(R.string.perf_mode_turbo)
                                            else -> stringResource(R.string.perf_app_follow)
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (mode != 0) colors.primary else colors.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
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

private fun parsePerfMap(raw: String): Map<String, Int> {
    if (raw.isBlank()) return emptyMap()
    val out = LinkedHashMap<String, Int>()
    raw.split(",").forEach { token ->
        val p = token.trim().split(":")
        if (p.size == 2 && p[0].isNotBlank()) {
            val m = p[1].toIntOrNull()
            if (m == 1 || m == 2) out[p[0]] = m
        }
    }
    return out
}

// ==================== SHARED APP LIST COMPONENTS ====================

@Composable
internal fun HubAppSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    serene: HubSerenePalette,
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        placeholder = { Text(stringResource(R.string.search_title)) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
internal fun AppSwitchRow(
    app: ManagedAppInfo,
    subtitle: String,
    checked: Boolean,
    serene: HubSerenePalette,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = { onCheckedChange(!checked) },
        shape = RoundedCornerShape(16.dp),
        color = serene.well,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = if (checked) BorderStroke(1.dp, colors.primary.copy(alpha = 0.4f)) else null,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AppIconSmall(app)
            Column(Modifier.weight(1f)) {
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            ExpressiveSwitch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@Composable
internal fun AppIconSmall(app: ManagedAppInfo) {
    val bmp = remember(app.packageName) {
        runCatching { app.icon?.toBitmap(width = 72, height = 72)?.asImageBitmap() }.getOrNull()
    }
    if (bmp != null) {
        Image(bitmap = bmp, contentDescription = null, modifier = Modifier.size(34.dp))
    } else {
        Box(modifier = Modifier.size(34.dp))
    }
}
