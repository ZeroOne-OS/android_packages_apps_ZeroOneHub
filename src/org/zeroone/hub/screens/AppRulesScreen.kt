/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.zeroone.hub.R
import org.zeroone.hub.data.AppRules
import org.zeroone.hub.data.AppRules.Flag
import org.zeroone.hub.data.AppRules.Group
import org.zeroone.hub.ui.Haptic
import org.zeroone.hub.ui.HubChoiceRow
import org.zeroone.hub.ui.HubFilterChips
import org.zeroone.hub.ui.HubGroup
import org.zeroone.hub.ui.HubNoteRow
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.HubSliderRow
import org.zeroone.hub.ui.HubToggleRow
import org.zeroone.hub.ui.HubValueRow
import org.zeroone.hub.ui.rememberHaptic
import org.zeroone.hub.ui.rememberHubSerenePalette
import org.zeroone.support.expressive.ExpressiveSwitch

private val GROUP_TITLES = mapOf(
    Group.DISPLAY to R.string.rules_filter_display,
    Group.NETWORK to R.string.rules_filter_network,
    Group.PRIVACY to R.string.rules_filter_privacy,
    Group.BATTERY to R.string.rules_filter_battery,
    Group.NOTIFICATIONS to R.string.rules_filter_notifications,
)

/** The tab with one switch per app, next to the groups of rules. */
internal const val AUTO_START_TAB = "autostart"

/** What an app's rules do, in a few words each, for the list. */
private fun ruleWords(context: Context, app: AppRules.App, rules: AppRules.Rules, group: Group?): String {
    val pkg = app.packageName
    val words = ArrayList<String>()
    fun add(g: Group, on: Boolean, res: Int, vararg args: Any) {
        if (on && (group == null || group == g)) words += context.getString(res, *args)
    }
    rules.refreshRates[pkg]?.let { add(Group.DISPLAY, true, R.string.rules_hz, it) }
    add(Group.DISPLAY, rules.has(Flag.AUTO_ROTATE, pkg), R.string.rules_s_rotate)
    add(Group.DISPLAY, rules.has(Flag.KEEP_AWAKE, pkg), R.string.rules_s_awake)
    add(Group.DISPLAY, rules.orientation[pkg] == 1, R.string.rules_orientation_portrait)
    add(Group.DISPLAY, rules.orientation[pkg] == 2, R.string.rules_orientation_landscape)
    add(Group.DISPLAY, rules.has(Flag.FILL_CUTOUT, pkg), R.string.rules_s_cutout)
    add(Group.DISPLAY, rules.reading[pkg] == 1, R.string.rules_reading_gray)
    add(Group.DISPLAY, rules.reading[pkg] == 2, R.string.rules_reading_sepia)
    rules.scale[pkg]?.let { (size, text) ->
        add(Group.DISPLAY, size != 100, R.string.rules_s_app, size)
        add(Group.DISPLAY, text != 100, R.string.rules_s_text, text)
    }
    val net = rules.net(app)
    val offline = net and AppRules.NET_ALL != 0
    add(Group.NETWORK, offline, R.string.rules_s_offline)
    add(Group.NETWORK, !offline && net and AppRules.NET_WIFI != 0, R.string.rules_s_wifi)
    add(Group.NETWORK, !offline && net and AppRules.NET_DATA != 0, R.string.rules_s_data)
    add(Group.NETWORK, !offline && net and AppRules.NET_BACKGROUND != 0, R.string.rules_s_bg)
    add(Group.NETWORK, rules.has(Flag.SKIP_VPN, pkg), R.string.rules_s_vpn)
    add(Group.PRIVACY, pkg in rules.clipboardBlocked, R.string.rules_s_clipboard)
    add(Group.PRIVACY, rules.has(Flag.BLOCK_SENSORS, pkg), R.string.rules_s_sensors)
    add(Group.PRIVACY, rules.has(Flag.HIDE_RECENTS, pkg), R.string.rules_s_recents)
    add(Group.PRIVACY, rules.has(Flag.PRIVATE_KEYBOARD, pkg), R.string.rules_s_keyboard)
    add(Group.PRIVACY, rules.has(Flag.EMPTY_DATA, pkg), R.string.rules_s_empty)
    add(Group.BATTERY, pkg in rules.autostartBlocked, R.string.rules_s_autostart)
    add(Group.BATTERY, rules.has(Flag.FREEZE, pkg), R.string.rules_s_freeze)
    add(Group.NOTIFICATIONS, rules.has(Flag.ALWAYS_ALERT, pkg), R.string.rules_s_alert)
    return words.joinToString(" · ")
}

@Composable
private fun ruleCount(count: Int): String = when (count) {
    0 -> stringResource(R.string.rules_count_none)
    1 -> stringResource(R.string.rules_count_one)
    else -> stringResource(R.string.rules_count_many, count)
}

/**
 * Every app and its rules; the ones with rules first. [filter] is a [Group] name, [AUTO_START_TAB],
 * or empty for all.
 */
@Composable
fun AppRulesScreen(filter: String?, onOpenApp: (String) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by rememberSaveable { mutableStateOf(filter?.lowercase(Locale.ROOT)) }
    val group = Group.entries.firstOrNull { it.name.equals(tab, ignoreCase = true) }
    var query by rememberSaveable { mutableStateOf("") }
    var apps by remember { mutableStateOf(AppRules.cached) }
    var rules by remember { mutableStateOf<AppRules.Rules?>(null) }
    var askClear by remember { mutableStateOf(false) }
    var resumes by remember { mutableIntStateOf(0) }

    LifecycleResumeEffect(Unit) {
        resumes++
        onPauseOrDispose { }
    }
    LaunchedEffect(resumes) {
        if (resumes == 0) return@LaunchedEffect
        // Known apps first, so coming back from an app shows its new rules at once
        apps?.let { known -> rules = withContext(Dispatchers.IO) { AppRules.load(context, known) } }
        val fresh = withContext(Dispatchers.IO) { AppRules.loadApps(context) }
        rules = withContext(Dispatchers.IO) { AppRules.load(context, fresh) }
        apps = fresh
    }

    val shownRules = rules ?: AppRules.Rules()
    fun ruleCountOf(app: AppRules.App) = group?.let { shownRules.count(app, it) } ?: shownRules.count(app)
    val matching = remember(apps, query) {
        val q = query.trim()
        apps.orEmpty().filter { q.isEmpty() || it.label.contains(q, true) || it.packageName.contains(q, true) }
    }
    val (with, without) = remember(matching, shownRules, group) {
        matching.partition { ruleCountOf(it) > 0 }
    }
    // Apps the user installed, and system apps already stopped from their own page. By name, and not
    // sorted again after a change: a row must not move away under the finger.
    val autoStartApps = remember(matching, rules == null) {
        matching.filter { !it.core && (!it.system || it.packageName in shownRules.autostartBlocked) }
    }
    val total = remember(apps, shownRules, group) { apps.orEmpty().count { ruleCountOf(it) > 0 } }

    HubPage(
        title = stringResource(R.string.rules_title),
        subtitle = stringResource(R.string.rules_subtitle),
        onBack = onBack,
    ) {
        item(key = "rules_find") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AppSearchField(query) { query = it }
                HubFilterChips(
                    options = listOf<Pair<String?, String>>(
                        null to stringResource(R.string.rules_filter_all),
                        AUTO_START_TAB to stringResource(R.string.rules_auto_start),
                    ) + GROUP_TITLES.map { (g, title) -> g.name.lowercase(Locale.ROOT) to stringResource(title) },
                    selected = if (group == null && tab != AUTO_START_TAB) null else tab,
                ) { tab = it }
            }
        }
        if (apps == null || rules == null) {
            item(key = "rules_loading") {
                Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            return@HubPage
        }
        if (tab == AUTO_START_TAB) {
            item(key = "auto_start_note") {
                HubGroup(title = null) { HubNoteRow(stringResource(R.string.rules_auto_start_note)) }
            }
            if (autoStartApps.isEmpty()) {
                item(key = "auto_start_empty") { HubNoteRow(stringResource(R.string.rules_no_match)) }
            }
            items(autoStartApps, key = { it.packageName }) { app ->
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = rememberHubSerenePalette().card,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    AutoStartRow(app, allowed = app.packageName !in shownRules.autostartBlocked) { allowed ->
                        rules = rules?.let { AppRules.setAutostart(context, it, app, !allowed) }
                    }
                }
            }
            return@HubPage
        }
        if (matching.isEmpty()) {
            item(key = "rules_empty") { HubNoteRow(stringResource(R.string.rules_no_match)) }
            return@HubPage
        }
        item(key = "rules_with") {
            HubGroup(
                title = stringResource(R.string.rules_with),
                trailing = {
                    if (total > 0) {
                        TextButton(onClick = { askClear = true }) { Text(stringResource(R.string.rules_clear_all)) }
                    }
                },
            ) {
                if (with.isEmpty()) {
                    HubNoteRow(stringResource(R.string.rules_none))
                }
                with.forEach { app ->
                    AppRuleRow(app, ruleWords(context, app, shownRules, group)) { onOpenApp(app.packageName) }
                }
            }
        }
        if (without.isNotEmpty()) {
            item(key = "rules_without_title") {
                Text(
                    text = stringResource(R.string.rules_without),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 6.dp, top = 4.dp),
                )
            }
            // One item each: there can be hundreds
            items(without, key = { it.packageName }) { app ->
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = rememberHubSerenePalette().card,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    AppRuleRow(app, null) { onOpenApp(app.packageName) }
                }
            }
        }
    }

    if (askClear) {
        val g = group
        AlertDialog(
            onDismissRequest = { askClear = false },
            title = {
                Text(
                    if (g == null) stringResource(R.string.rules_clear_all_title)
                    else stringResource(R.string.rules_clear_group_title, stringResource(GROUP_TITLES.getValue(g))),
                )
            },
            text = {
                Text(stringResource(if (g == null) R.string.rules_clear_all_body else R.string.rules_clear_group_body))
            },
            confirmButton = {
                TextButton(onClick = {
                    askClear = false
                    val now = shownRules
                    val all = apps.orEmpty()
                    scope.launch {
                        rules = withContext(Dispatchers.IO) {
                            all.filter { (g?.let { x -> now.count(it, x) } ?: now.count(it)) > 0 }
                                .fold(now) { r, app -> AppRules.clear(context, r, app, g) }
                        }
                    }
                }) { Text(stringResource(R.string.rules_clear)) }
            },
            dismissButton = {
                TextButton(onClick = { askClear = false }) { Text(stringResource(R.string.rules_cancel)) }
            },
        )
    }
}

@Composable
internal fun AppSearchField(query: String, onQuery: (String) -> Unit) {
    val serene = rememberHubSerenePalette()
    TextField(
        value = query,
        onValueChange = onQuery,
        placeholder = { Text(stringResource(R.string.rules_search_hint)) },
        leadingIcon = { Icon(Icons.Rounded.Search, null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQuery("") }) {
                    Icon(Icons.Rounded.Close, stringResource(R.string.search_clear))
                }
            }
        },
        singleLine = true,
        shape = CircleShape,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = serene.card,
            unfocusedContainerColor = serene.card,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
internal fun RuleAppIcon(app: AppRules.App, size: Dp = 40.dp) {
    if (app.icon != null) {
        Image(app.icon, null, modifier = Modifier.size(size).clip(RoundedCornerShape(size * 0.28f)))
    } else {
        Box(
            Modifier.size(size).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Rounded.Android, null, modifier = Modifier.size(size * 0.55f)) }
    }
}

@Composable
private fun AppRuleRow(app: AppRules.App, words: String?, onClick: () -> Unit) {
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { haptic(Haptic.CLICK); onClick() }
            .defaultMinSize(minHeight = 60.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        RuleAppIcon(app)
        Column(Modifier.weight(1f)) {
            Text(
                app.label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!words.isNullOrEmpty()) {
                Text(
                    words,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.primary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}

/** An app and whether it may start on its own. */
@Composable
private fun AutoStartRow(app: AppRules.App, allowed: Boolean, onChange: (Boolean) -> Unit) {
    val haptic = rememberHaptic()
    val change: (Boolean) -> Unit = {
        haptic(if (it) Haptic.TOGGLE_ON else Haptic.TOGGLE_OFF)
        onChange(it)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { change(!allowed) }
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
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        ExpressiveSwitch(checked = allowed, onCheckedChange = change)
    }
}

/** All the rules of one app. */
@Composable
fun AppRulesAppScreen(packageName: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val colors = MaterialTheme.colorScheme
    var app by remember { mutableStateOf(AppRules.cached?.firstOrNull { it.packageName == packageName }) }
    var rules by remember { mutableStateOf<AppRules.Rules?>(null) }
    var loaded by remember { mutableStateOf(false) }
    var rateLocked by remember { mutableStateOf(AppRules.refreshRateLocked(cr)) }
    val rates = remember { AppRules.supportedRefreshRates(context) }

    LaunchedEffect(packageName) {
        val found = withContext(Dispatchers.IO) { AppRules.loadApp(context, packageName) }
        rules = found?.let { withContext(Dispatchers.IO) { AppRules.load(context, listOf(it)) } }
        app = found
        loaded = true
    }

    val current = app
    val r = rules
    val count = if (current != null && r != null) r.count(current) else 0

    HubPage(
        title = current?.label ?: packageName,
        subtitle = if (r != null) ruleCount(count) else null,
        onBack = onBack,
        actions = {
            if (current != null && r != null && count > 0) {
                TextButton(onClick = { rules = AppRules.clear(context, r, current) }) {
                    Text(stringResource(R.string.rules_clear))
                }
            }
        },
    ) {
        if (current == null) {
            if (loaded) item(key = "rule_missing") { HubNoteRow(stringResource(R.string.rules_missing)) }
            return@HubPage
        }
        item(key = "rule_app") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(horizontal = 4.dp),
            ) {
                RuleAppIcon(current, 52.dp)
                Text(
                    current.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)),
                        )
                    }
                }) { Text(stringResource(R.string.rules_app_settings)) }
            }
        }
        if (r == null) return@HubPage
        val flagRow: @Composable (Flag, Int, Int?) -> Unit = { flag, title, summary ->
            HubToggleRow(
                title = stringResource(title),
                summary = summary?.let { stringResource(it) },
                checked = r.has(flag, packageName),
            ) { rules = AppRules.setFlag(context, r, flag, packageName, it) }
        }

        item(key = "rule_display") {
            HubGroup(stringResource(R.string.rules_filter_display)) {
                if (rates.size > 1) {
                    val auto = stringResource(R.string.rules_default)
                    val chosen = r.refreshRates[packageName] ?: 0
                    HubChoiceRow(
                        title = stringResource(R.string.rules_rate),
                        options = listOf(0 to auto) +
                            (rates + chosen).filter { it > 0 }.distinct().sorted()
                                .map { it to stringResource(R.string.rules_hz, it) },
                        selected = chosen,
                        chips = true,
                    ) { rules = AppRules.setRefreshRate(context, r, packageName, it) }
                    if (rateLocked) {
                        HubNoteRow(stringResource(R.string.rules_rate_locked))
                        HubValueRow(stringResource(R.string.rules_rate_unlock)) {
                            AppRules.unlockRefreshRate(cr, rates)
                            rateLocked = AppRules.refreshRateLocked(cr)
                        }
                    }
                }
                HubChoiceRow(
                    title = stringResource(R.string.rules_orientation),
                    options = listOf(
                        0 to stringResource(R.string.rules_default),
                        1 to stringResource(R.string.rules_orientation_portrait),
                        2 to stringResource(R.string.rules_orientation_landscape),
                    ),
                    selected = r.orientation[packageName] ?: 0,
                ) { rules = AppRules.setOrientation(context, r, packageName, it) }
                flagRow(Flag.AUTO_ROTATE, R.string.rules_rotate, null)
                flagRow(Flag.KEEP_AWAKE, R.string.rules_awake, null)
                flagRow(Flag.FILL_CUTOUT, R.string.rules_cutout, null)
                HubChoiceRow(
                    title = stringResource(R.string.rules_reading),
                    options = listOf(
                        0 to stringResource(R.string.rules_reading_off),
                        1 to stringResource(R.string.rules_reading_gray),
                        2 to stringResource(R.string.rules_reading_sepia),
                    ),
                    selected = r.reading[packageName] ?: 0,
                ) { rules = AppRules.setReading(context, r, packageName, it) }
                val (size, text) = r.scale[packageName] ?: (100 to 100)
                ScaleRow(R.string.rules_app_size, size) {
                    rules = AppRules.setScale(context, r, packageName, it, text)
                }
                ScaleRow(R.string.rules_text_size, text) {
                    rules = AppRules.setScale(context, r, packageName, size, it)
                }
            }
        }
        if (current.core) {
            item(key = "rule_core") { HubNoteRow(stringResource(R.string.rules_core_note)) }
            return@HubPage
        }
        item(key = "rule_network") {
            HubGroup(stringResource(R.string.rules_filter_network)) {
                if (!current.network) {
                    HubNoteRow(stringResource(R.string.rules_net_none))
                } else {
                    val net = r.net(current)
                    val offline = net and AppRules.NET_ALL != 0
                    val netRow: @Composable (Int, Int, Boolean) -> Unit = { flag, title, enabled ->
                        HubToggleRow(
                            title = stringResource(title),
                            checked = net and flag != 0 || (offline && flag != AppRules.NET_ALL),
                            enabled = enabled,
                        ) { rules = AppRules.setNetwork(context, r, current, flag, it) }
                    }
                    netRow(AppRules.NET_ALL, R.string.rules_net_all, true)
                    netRow(AppRules.NET_WIFI, R.string.rules_net_wifi, !offline)
                    netRow(AppRules.NET_DATA, R.string.rules_net_data, !offline)
                    netRow(AppRules.NET_BACKGROUND, R.string.rules_net_bg, !offline)
                    flagRow(Flag.SKIP_VPN, R.string.rules_net_vpn, null)
                }
            }
        }
        item(key = "rule_privacy") {
            HubGroup(stringResource(R.string.rules_filter_privacy)) {
                HubToggleRow(
                    title = stringResource(R.string.rules_clipboard),
                    checked = packageName in r.clipboardBlocked,
                ) { rules = AppRules.setClipboard(context, r, current, it) }
                flagRow(Flag.BLOCK_SENSORS, R.string.rules_sensors, R.string.rules_sensors_sub)
                flagRow(Flag.HIDE_RECENTS, R.string.rules_recents, null)
                flagRow(Flag.PRIVATE_KEYBOARD, R.string.rules_keyboard, R.string.rules_keyboard_sub)
                flagRow(Flag.EMPTY_DATA, R.string.rules_empty, R.string.rules_empty_sub)
            }
        }
        item(key = "rule_battery") {
            HubGroup(stringResource(R.string.rules_filter_battery)) {
                HubToggleRow(
                    title = stringResource(R.string.rules_auto_start),
                    summary = stringResource(R.string.rules_auto_start_sub),
                    checked = packageName !in r.autostartBlocked,
                ) { rules = AppRules.setAutostart(context, r, current, !it) }
                if (!current.preinstalled) flagRow(Flag.FREEZE, R.string.rules_freeze, null)
            }
        }
        item(key = "rule_notifications") {
            HubGroup(stringResource(R.string.rules_filter_notifications)) {
                flagRow(Flag.ALWAYS_ALERT, R.string.rules_alert, R.string.rules_alert_sub)
            }
        }
    }
}

/** 75 to 135 percent in steps of 5; saved when the finger lifts, as it restarts the app's layout. */
@Composable
private fun ScaleRow(title: Int, value: Int, onSave: (Int) -> Unit) {
    var draft by remember(value) { mutableIntStateOf(value) }
    HubSliderRow(
        title = stringResource(title),
        valueText = stringResource(R.string.rules_percent, draft),
        value = draft.toFloat(),
        range = 75f..135f,
        steps = 11,
        onFinished = { if (draft != value) onSave(draft) },
    ) { draft = (it / 5f).roundToInt() * 5 }
}
