/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.zeroone.hub.R
import org.zeroone.hub.data.AppRules
import org.zeroone.hub.data.KEY_FREEZE_PACKAGES
import org.zeroone.hub.data.ZeroEngineGames
import org.zeroone.hub.data.ZeroFreezeStore
import org.zeroone.hub.data.readSysInt
import org.zeroone.hub.data.readSysString
import org.zeroone.hub.data.writeSysInt
import org.zeroone.hub.data.writeSysString
import org.zeroone.hub.ui.Haptic
import org.zeroone.hub.ui.HubChoiceRow
import org.zeroone.hub.ui.HubGroup
import org.zeroone.hub.ui.HubNoteRow
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.HubSegmented
import org.zeroone.hub.ui.HubValueRow
import org.zeroone.hub.ui.rememberHaptic
import org.zeroone.hub.ui.rememberHubSerenePalette

private const val KEY_FREEZE_DELAY = "zeroone_zerofreeze_delay_min"
private const val KEY_FREEZE_TRIGGER = "zeroone_zerofreeze_trigger"
internal const val KEY_PERF_PROFILE = "zeroone_perf_profile"
private const val KEY_PERF_APPS = "zeroone_perf_app_profiles"

internal const val PERF_BALANCED = 0
internal const val PERF_ECO = 1
internal const val PERF_TURBO = 2

/** For an app: no profile of its own. */
private const val PERF_SAME = -1

// ==================== ZEROFREEZE ====================

/** When chosen apps are frozen; which apps is one of the app rules. */
@Composable
fun ZeroFreezeScreen(onOpenAppRules: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val haptic = rememberHaptic()
    var chosen by remember { mutableIntStateOf(0) }
    var delayMin by remember { mutableIntStateOf(readSysInt(context, KEY_FREEZE_DELAY, 5)) }
    var lastStatus by remember { mutableStateOf<ZeroFreezeStore.FreezeStatus?>(null) }

    LifecycleResumeEffect(Unit) {
        chosen = readSysString(context, KEY_FREEZE_PACKAGES).split(",").count { it.isNotBlank() }
        onPauseOrDispose { }
    }
    LaunchedEffect(Unit) {
        lastStatus = withContext(Dispatchers.IO) { ZeroFreezeStore.loadStatus() }
    }

    HubPage(
        title = stringResource(R.string.freeze_title),
        subtitle = stringResource(R.string.freeze_subtitle),
        onBack = onBack,
    ) {
        item(key = "zf_apps") {
            HubGroup(stringResource(R.string.freeze_apps), note = stringResource(R.string.freeze_safe)) {
                HubValueRow(
                    title = stringResource(R.string.freeze_pick),
                    value = stringResource(R.string.rules_apps_count, chosen),
                    icon = Icons.Rounded.AcUnit,
                    summary = lastStatus?.let { stringResource(R.string.freeze_last_run, it.lastFrozenCount) },
                    onClick = onOpenAppRules,
                )
                HubChoiceRow(
                    title = stringResource(R.string.freeze_after),
                    options = listOf(0, 1, 3, 5, 10, 15, 30).map { m ->
                        m to if (m == 0) stringResource(R.string.freeze_delay_manual)
                        else stringResource(R.string.freeze_minutes, m)
                    },
                    selected = delayMin,
                ) { m ->
                    delayMin = m
                    writeSysInt(context, KEY_FREEZE_DELAY, m)
                }
            }
        }
        item(key = "zf_now") {
            Button(
                onClick = {
                    haptic(Haptic.CLICK)
                    runCatching {
                        Settings.System.putLong(context.contentResolver, KEY_FREEZE_TRIGGER, System.currentTimeMillis())
                    }
                },
                enabled = chosen > 0,
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 52.dp),
            ) { Text(stringResource(R.string.freeze_now)) }
        }
    }
}

// ==================== PERFORMANCE PROFILES ====================

internal fun perfProfileTitle(mode: Int): Int = when (mode) {
    PERF_ECO -> R.string.perf_mode_eco
    PERF_TURBO -> R.string.perf_mode_turbo
    else -> R.string.perf_mode_balanced
}

/**
 * The speed profile of the whole phone and of single apps. Games are left out: ZeroEngine sets
 * them, and ZeroOnePowerOpsService lets go of these profiles while a game is on screen.
 */
@Composable
fun PerfProfilesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    val serene = rememberHubSerenePalette()

    var globalMode by remember { mutableIntStateOf(readSysInt(context, KEY_PERF_PROFILE, PERF_BALANCED)) }
    var appModes by remember { mutableStateOf(parsePerfMap(readSysString(context, KEY_PERF_APPS))) }
    var games by remember { mutableStateOf(ZeroEngineGames.load(cr)) }
    var apps by remember { mutableStateOf(AppRules.cached) }
    var query by rememberSaveable { mutableStateOf("") }
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    val engine = remember { ZeroEngineGames.launchIntent(context) }

    fun saveAppModes(next: Map<String, Int>) {
        appModes = next
        writeSysString(context, KEY_PERF_APPS, next.entries.joinToString(",") { "${it.key}:${it.value}" })
    }

    // A game added in ZeroEngine leaves this list at once
    DisposableEffect(cr) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                games = ZeroEngineGames.load(cr)
                globalMode = readSysInt(context, KEY_PERF_PROFILE, PERF_BALANCED)
            }
        }
        runCatching {
            cr.registerContentObserver(
                Settings.System.getUriFor(Settings.System.GAMESPACE_GAME_LIST), false, observer,
            )
            cr.registerContentObserver(Settings.System.getUriFor(KEY_PERF_PROFILE), false, observer)
        }
        onDispose { cr.unregisterContentObserver(observer) }
    }
    LaunchedEffect(Unit) { apps = withContext(Dispatchers.IO) { AppRules.loadApps(context) } }
    // A profile set before the app became a game would come back once it is no longer one
    LaunchedEffect(games) {
        if (appModes.keys.any { it in games }) saveAppModes(appModes.filterKeys { it !in games })
    }

    val installedGames = remember(apps, games) { apps.orEmpty().count { it.packageName in games } }
    val shown = remember(apps, games, query) {
        val q = query.trim()
        apps.orEmpty().filter { app ->
            !app.core && app.packageName !in games && app.packageName != ZeroEngineGames.PACKAGE &&
                (q.isEmpty() || app.label.contains(q, true) || app.packageName.contains(q, true))
        }
    }
    // Sorted once per visit: a row must not jump away while its profile is chosen
    val first = remember(apps) { appModes.keys }
    val ordered = remember(shown, first) { shown.sortedByDescending { it.packageName in first } }

    HubPage(
        title = stringResource(R.string.perf_title),
        onBack = onBack,
    ) {
        item(key = "perf_phone") {
            HubGroup(stringResource(R.string.perf_whole_phone)) {
                listOf(
                    Triple(PERF_ECO, Icons.Rounded.Eco, R.string.perf_eco_desc),
                    Triple(PERF_BALANCED, Icons.Rounded.Speed, R.string.perf_balanced_desc),
                    Triple(PERF_TURBO, Icons.Rounded.Bolt, R.string.perf_turbo_desc),
                ).forEach { (mode, icon, desc) ->
                    val sel = globalMode == mode
                    Surface(
                        onClick = {
                            haptic(Haptic.CLICK)
                            globalMode = mode
                            writeSysInt(context, KEY_PERF_PROFILE, mode)
                        },
                        shape = RoundedCornerShape(20.dp),
                        color = if (sel) serene.tonalActive else serene.card,
                        contentColor = colors.onSurface,
                        border = if (sel) BorderStroke(1.5.dp, colors.primary) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                            .semantics { role = Role.RadioButton; selected = sel },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Icon(icon, null, tint = if (sel) colors.primary else colors.onSurfaceVariant)
                            Column(Modifier.weight(1f)) {
                                Text(
                                    stringResource(perfProfileTitle(mode)),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    stringResource(desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
        if (engine != null) {
            item(key = "perf_games") {
                HubGroup(stringResource(R.string.perf_games)) {
                    HubValueRow(
                        title = stringResource(R.string.perf_games_row),
                        summary = stringResource(R.string.perf_games_sub),
                        value = when (installedGames) {
                            0 -> stringResource(R.string.perf_games_none)
                            1 -> stringResource(R.string.perf_games_one)
                            else -> stringResource(R.string.perf_games_many, installedGames)
                        },
                        icon = Icons.Rounded.SportsEsports,
                    ) { runCatching { context.startActivity(engine) } }
                }
            }
        }
        item(key = "perf_apps_title") {
            HubSectionLabel(stringResource(R.string.perf_apps), stringResource(R.string.perf_apps_note))
        }
        item(key = "perf_find") { AppSearchField(query) { query = it } }
        if (apps == null) {
            item(key = "perf_loading") {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        } else if (ordered.isEmpty()) {
            item(key = "perf_empty") { HubNoteRow(stringResource(R.string.rules_no_match)) }
        }
        items(ordered, key = { it.packageName }) { app ->
            val mode = appModes[app.packageName] ?: PERF_SAME
            val expanded = open == app.packageName
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = serene.card,
                contentColor = colors.onSurface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptic(Haptic.CLICK)
                                open = if (expanded) null else app.packageName
                            }
                            .defaultMinSize(minHeight = 60.dp)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        RuleAppIcon(app)
                        Text(
                            app.label,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            stringResource(if (mode == PERF_SAME) R.string.perf_app_same else perfProfileTitle(mode)),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (mode == PERF_SAME) FontWeight.Normal else FontWeight.SemiBold,
                            color = if (mode == PERF_SAME) colors.onSurfaceVariant else colors.primary,
                        )
                    }
                    AnimatedVisibility(expanded) {
                        HubSegmented(
                            options = listOf(
                                PERF_SAME to stringResource(R.string.perf_app_same),
                                PERF_ECO to stringResource(R.string.perf_mode_eco),
                                PERF_BALANCED to stringResource(R.string.perf_mode_balanced),
                                PERF_TURBO to stringResource(R.string.perf_mode_turbo),
                            ),
                            selected = mode,
                            modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                        ) { next ->
                            saveAppModes(
                                if (next == PERF_SAME) appModes - app.packageName
                                else appModes + (app.packageName to next),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** A group title for lists that are not in one card. */
@Composable
internal fun HubSectionLabel(title: String, note: String? = null) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurfaceVariant,
        )
        if (note != null) Text(note, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
    }
}

/** "pkg:mode,", as ZeroOnePowerOpsService reads it: an app here has that profile, even Balanced. */
private fun parsePerfMap(raw: String): Map<String, Int> {
    val out = LinkedHashMap<String, Int>()
    raw.split(",").forEach { token ->
        val p = token.trim().split(":")
        if (p.size == 2 && p[0].isNotBlank()) {
            p[1].toIntOrNull()?.takeIf { it in PERF_BALANCED..PERF_TURBO }?.let { out[p[0]] = it }
        }
    }
    return out
}
