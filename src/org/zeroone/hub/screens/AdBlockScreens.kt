/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.content.Context
import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Rule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import java.text.NumberFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.zeroone.hub.R
import org.zeroone.hub.data.AdBlock
import org.zeroone.hub.data.AppRules
import org.zeroone.hub.data.HubSettings
import org.zeroone.hub.ui.Haptic
import org.zeroone.hub.ui.HubGlassChip
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.HubSilkHeroCard
import org.zeroone.hub.ui.rememberHaptic
import org.zeroone.hub.ui.rememberHubSerenePalette
import org.zeroone.support.expressive.ExpressiveSwitch

private const val RECENT_MS = 10 * DateUtils.MINUTE_IN_MILLIS

// --- State -----------------------------------------------------------------------------------

@Composable
private fun adBlockState(): AdBlock.State {
    val context = LocalContext.current
    val state by remember { AdBlock.state(context) }.collectAsState()
    return state ?: AdBlock.State()
}

/** netd's numbers, fresh every two seconds while the page is in front. */
@Composable
private fun adBlockStats(): State<AdBlock.Stats> {
    val owner = LocalLifecycleOwner.current
    return produceState(AdBlock.Stats(), owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                value = withContext(Dispatchers.IO) {
                    AdBlock.askStats()
                    delay(150)
                    AdBlock.readStats()
                }
                delay(2000)
            }
        }
    }
}

/** The time, for a pause that ends while the page is open. */
@Composable
private fun rememberNow(): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            now = System.currentTimeMillis()
        }
    }
    return now
}

/** Apps that use the internet. Null while they are being read. */
@Composable
private fun networkApps(): List<AppRules.App>? {
    val context = LocalContext.current
    val apps by produceState(AppRules.cached) {
        value = withContext(Dispatchers.IO) { AppRules.loadApps(context) }
    }
    return remember(apps) { apps?.filter { it.network } }
}

private fun nameOfUid(context: Context, uid: Int): String {
    val pm = context.packageManager
    val pkg = pm.getPackagesForUid(uid)?.firstOrNull() ?: return uid.toString()
    return runCatching { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg)
}

private fun clock(context: Context, time: Long): String = DateUtils.formatDateTime(
    context,
    time,
    DateUtils.FORMAT_SHOW_TIME or if (DateUtils.isToday(time)) 0 else DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH,
)

// --- Pieces ----------------------------------------------------------------------------------

@Composable
private fun WellCard(title: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = rememberHubSerenePalette().card,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            if (title != null) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp).semantics { heading() },
                )
            }
            content()
        }
    }
}

@Composable
private fun Well(
    modifier: Modifier = Modifier,
    color: Color = rememberHubSerenePalette().well,
    onClick: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val haptic = rememberHaptic()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(color)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button) { haptic(Haptic.CLICK); onClick() } else Modifier)
            .then(modifier)
            .defaultMinSize(minHeight = 60.dp)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

@Composable
private fun Orb(icon: ImageVector, strong: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier.size(38.dp).clip(CircleShape)
            .background(if (strong) colors.primary else rememberHubSerenePalette().tonalActive),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = if (strong) colors.onPrimary else colors.primary, modifier = Modifier.size(19.dp))
    }
}

@Composable
private fun RowScope.Texts(title: String, text: String?) {
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        if (!text.isNullOrBlank()) {
            Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Paragraph(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
    )
}

@Composable
private fun NavWell(
    icon: ImageVector,
    title: String,
    text: String,
    value: String? = null,
    strong: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val serene = rememberHubSerenePalette()
    Well(color = if (strong) serene.tonalActive else serene.well, onClick = onClick) {
        Orb(icon, strong)
        Texts(title, text)
        if (value != null) {
            Text(value, style = MaterialTheme.typography.labelLarge, color = colors.primary, maxLines = 1)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = colors.onSurfaceVariant, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun SwitchWell(icon: ImageVector, title: String, text: String, on: Boolean, onChange: (Boolean) -> Unit) {
    val haptic = rememberHaptic()
    Well {
        Orb(icon)
        Texts(title, text)
        ExpressiveSwitch(
            checked = on,
            onCheckedChange = {
                haptic(if (it) Haptic.TOGGLE_ON else Haptic.TOGGLE_OFF)
                onChange(it)
            },
        )
    }
}

@Composable
private fun PillButton(
    text: String,
    modifier: Modifier = Modifier,
    main: Boolean = false,
    enabled: Boolean = true,
    container: Color? = null,
    ink: Color? = null,
    onClick: () -> Unit,
) {
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = { haptic(Haptic.CLICK); onClick() },
        enabled = enabled,
        shape = CircleShape,
        color = container ?: if (main) colors.primary else rememberHubSerenePalette().wellElevated,
        contentColor = ink ?: if (main) colors.onPrimary else colors.onSurface,
        modifier = modifier,
    ) {
        Box(Modifier.defaultMinSize(minHeight = 44.dp).padding(horizontal = 16.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
            Text(text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun InputField(value: String, hint: String, link: Boolean, onChange: (String) -> Unit, onDone: () -> Unit) {
    val serene = rememberHubSerenePalette()
    TextField(
        value = value,
        onValueChange = onChange,
        placeholder = { Text(hint) },
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        keyboardOptions = KeyboardOptions(
            autoCorrectEnabled = false,
            keyboardType = if (link) KeyboardType.Uri else KeyboardType.Ascii,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = serene.well,
            unfocusedContainerColor = serene.well,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun Loading() {
    Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}

/** The last update did not work: what that means now, and another try. */
@Composable
private fun FailedCard(state: AdBlock.State, updating: Boolean) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = colors.errorContainer,
        contentColor = colors.onErrorContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.ab_failed), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(
                if (state.names == 0) {
                    stringResource(R.string.ab_failed_none)
                } else {
                    stringResource(R.string.ab_failed_old, clock(context, state.updated))
                },
                style = MaterialTheme.typography.bodyMedium,
            )
            PillButton(
                stringResource(if (updating) R.string.ab_updating else R.string.ab_try_now),
                enabled = !updating,
                container = colors.onErrorContainer,
                ink = colors.errorContainer,
            ) { AdBlock.update(context) }
        }
    }
}

/** One blocked address with a button that lets it through, or takes that back. */
@Composable
private fun BlockedWell(name: String, line: String, state: AdBlock.State) {
    val context = LocalContext.current
    val allowed = state.allowed(name)
    Well {
        Texts(name, line)
        PillButton(stringResource(if (allowed) R.string.ab_allowed else R.string.ab_allow), main = allowed) {
            if (allowed) AdBlock.removeRule(context, name) else AdBlock.setRule(context, name, false)
        }
    }
}

private val LEVELS = listOf(
    Triple(AdBlock.LIGHT, R.string.ab_light, R.string.ab_light_text),
    Triple(AdBlock.BALANCED, R.string.ab_balanced, R.string.ab_balanced_text),
    Triple(AdBlock.STRICT, R.string.ab_strict, R.string.ab_strict_text),
)

// --- Main page -------------------------------------------------------------------------------

@Composable
fun AdBlockScreen(onOpen: (String) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val s = adBlockState()
    val stats by adBlockStats()
    val updating by AdBlock.updating.collectAsState()
    val now = rememberNow()
    val hasRevanced = remember { HubSettings.revancedInstalled() }

    HubPage(title = stringResource(R.string.ab_title), subtitle = stringResource(R.string.ab_subtitle), onBack = onBack) {
        if (s.on && s.failed) item(key = "ab_failed") { FailedCard(s, updating) }
        item(key = "ab_hero") { Hero(s, stats, updating, now) }
        item(key = "ab_level") {
            WellCard(stringResource(R.string.ab_level)) {
                LEVELS.forEach { (level, title, text) -> LevelRow(s.level == level, title, text) { AdBlock.setLevel(context, level) } }
            }
        }
        item(key = "ab_more") {
            WellCard {
                NavWell(
                    Icons.Rounded.ReportProblem, stringResource(R.string.ab_fix), stringResource(R.string.ab_fix_row),
                    strong = true,
                ) { onOpen(Routes.AD_BLOCK_FIX) }
                NavWell(
                    Icons.Rounded.Apps, stringResource(R.string.ab_apps), stringResource(R.string.ab_apps_row),
                    s.exempt.size.toString(),
                ) { onOpen(Routes.AD_BLOCK_APPS) }
                NavWell(
                    Icons.Rounded.Rule, stringResource(R.string.ab_rules), stringResource(R.string.ab_rules_row),
                    s.rules.size.toString(),
                ) { onOpen(Routes.AD_BLOCK_RULES) }
                NavWell(
                    Icons.Rounded.History, stringResource(R.string.ab_log), stringResource(R.string.ab_log_row),
                    stringResource(if (s.record) R.string.state_on else R.string.state_off),
                ) { onOpen(Routes.AD_BLOCK_LOG) }
                NavWell(Icons.Rounded.Download, stringResource(R.string.ab_lists), listLine(s, updating)) {
                    onOpen(Routes.AD_BLOCK_LISTS)
                }
            }
        }
        item(key = "ab_extra") {
            WellCard {
                SwitchWell(Icons.Rounded.Lock, stringResource(R.string.ab_ways), stringResource(R.string.ab_ways_text), s.closeWays) { on ->
                    AdBlock.edit(context) { it.copy(closeWays = on) }
                }
                SwitchWell(Icons.Rounded.VpnKey, stringResource(R.string.ab_vpn), stringResource(R.string.ab_vpn_text), s.vpn) { on ->
                    AdBlock.edit(context) { it.copy(vpn = on) }
                }
            }
        }
        item(key = "ab_cannot") {
            WellCard(stringResource(R.string.ab_cannot)) {
                Paragraph(stringResource(R.string.ab_cannot_text))
                if (hasRevanced) PillButton(stringResource(R.string.ab_revanced)) { onOpen(Routes.REVANCED) }
            }
        }
    }
}

@Composable
private fun listLine(s: AdBlock.State, updating: Boolean): String = when {
    updating -> stringResource(R.string.ab_updating)
    s.names == 0 -> stringResource(R.string.ab_no_list)
    else -> stringResource(R.string.ab_updated, clock(LocalContext.current, s.updated))
}

@Composable
private fun LevelRow(selected: Boolean, title: Int, text: Int, onClick: () -> Unit) {
    val serene = rememberHubSerenePalette()
    Well(
        color = if (selected) serene.tonalActive else serene.well,
        modifier = Modifier.semantics { role = Role.RadioButton; this.selected = selected },
        onClick = onClick,
    ) {
        RadioButton(selected = selected, onClick = null)
        Texts(stringResource(title), stringResource(text))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Hero(s: AdBlock.State, stats: AdBlock.Stats, updating: Boolean, now: Long) {
    val context = LocalContext.current
    val haptic = rememberHaptic()
    val serene = rememberHubSerenePalette()
    val paused = s.paused(now)
    HubSilkHeroCard(serene) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            HubGlassChip(serene) {
                Icon(Icons.Rounded.Shield, null, tint = serene.heroOnContent, modifier = Modifier.size(15.dp))
                Text(
                    when {
                        !s.on -> stringResource(R.string.state_off)
                        paused -> stringResource(R.string.ab_paused_until, clock(context, s.pausedUntil))
                        else -> stringResource(R.string.state_on)
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = serene.heroOnContent,
                )
            }
            Spacer(Modifier.weight(1f))
            ExpressiveSwitch(
                checked = s.on,
                onCheckedChange = {
                    haptic(if (it) Haptic.TOGGLE_ON else Haptic.TOGGLE_OFF)
                    AdBlock.setOn(context, it)
                },
            )
        }
        Spacer(Modifier.height(18.dp))
        val waiting = s.on && s.names == 0
        Text(
            when {
                !s.on -> stringResource(R.string.state_off)
                waiting && updating -> stringResource(R.string.ab_loading_first)
                else -> NumberFormat.getIntegerInstance().format(stats.blocked)
            },
            style = if (waiting && updating) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.SemiBold,
            color = serene.heroOnContent,
        )
        Text(
            when {
                !s.on -> stringResource(R.string.ab_off_text)
                waiting && updating -> stringResource(R.string.ab_loading_first_text)
                paused || stats.total == 0L -> stringResource(R.string.ab_blocked_today)
                else -> stringResource(R.string.ab_blocked_share, (stats.blocked * 100 / stats.total).toInt())
            },
            style = MaterialTheme.typography.bodyMedium,
            color = serene.heroOnContent.copy(alpha = 0.8f),
        )
        if (s.on) {
            Spacer(Modifier.height(16.dp))
            if (paused) {
                PillButton(stringResource(R.string.ab_resume), main = true) { AdBlock.pause(context, 0) }
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        R.string.ab_pause_10 to { System.currentTimeMillis() + 10 * DateUtils.MINUTE_IN_MILLIS },
                        R.string.ab_pause_60 to { System.currentTimeMillis() + DateUtils.HOUR_IN_MILLIS },
                        R.string.ab_pause_day to { AdBlock.tomorrow() },
                    ).forEach { (label, until) ->
                        PillButton(stringResource(label), container = serene.heroPillBg, ink = serene.heroOnContent) {
                            AdBlock.pause(context, until())
                        }
                    }
                }
            }
        }
    }
}

// --- Something not working? ------------------------------------------------------------------

@Composable
fun AdBlockFixScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val s = adBlockState()
    val stats by adBlockStats()
    val now = rememberNow()
    val apps = networkApps()
    var query by rememberSaveable { mutableStateOf("") }
    var picked by rememberSaveable { mutableStateOf<String?>(null) }

    // What was blocked in the last minutes, by app
    val recent = stats.record.filter { it.time > now - RECENT_MS }
    val byUid = recent.groupBy { it.uid }
    val app = apps?.firstOrNull { it.packageName == picked }

    HubPage(title = stringResource(R.string.ab_fix), subtitle = stringResource(R.string.ab_fix_sub), onBack = onBack) {
        if (!s.record) {
            item(key = "fix_record") {
                WellCard {
                    Paragraph(stringResource(R.string.ab_fix_record))
                    PillButton(stringResource(R.string.ab_record_on), main = true) {
                        AdBlock.edit(context) { it.copy(record = true) }
                    }
                }
            }
        }
        if (apps == null) {
            item(key = "fix_loading") { Loading() }
            return@HubPage
        }
        if (app == null) {
            item(key = "fix_find") { AppSearchField(query) { query = it } }
            val q = query.trim()
            val shown = apps.filter { q.isEmpty() || it.label.contains(q, true) }.sortedByDescending { it.uid in byUid }
            items(shown, key = { it.packageName }) { a ->
                val n = byUid[a.uid]?.size ?: 0
                Well(color = rememberHubSerenePalette().card, onClick = { picked = a.packageName }) {
                    RuleAppIcon(a)
                    Texts(
                        a.label,
                        when {
                            a.packageName in s.exempt -> stringResource(R.string.ab_app_free)
                            n > 0 -> stringResource(R.string.ab_fix_count, n)
                            else -> stringResource(R.string.ab_fix_nothing)
                        },
                    )
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight, null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp),
                    )
                }
            }
            return@HubPage
        }

        val free = app.packageName in s.exempt
        val names = byUid[app.uid].orEmpty()
        item(key = "fix_app") {
            WellCard {
                Row(
                    Modifier.padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    RuleAppIcon(app)
                    Texts(app.label, stringResource(R.string.ab_fix_recent))
                }
                if (names.isEmpty()) Paragraph(stringResource(R.string.ab_fix_empty))
                names.forEach { BlockedWell(it.name, timesLine(context, it), s) }
            }
        }
        item(key = "fix_off") {
            WellCard {
                Paragraph(stringResource(if (free) R.string.ab_fix_free else R.string.ab_fix_hint))
                PillButton(
                    stringResource(if (free) R.string.ab_fix_block_again else R.string.ab_fix_off_here),
                    main = !free,
                ) { AdBlock.setExempt(context, app.packageName, !free) }
                PillButton(stringResource(R.string.ab_fix_other)) { picked = null }
            }
        }
    }
}

@Composable
private fun timesLine(context: Context, b: AdBlock.Blocked, app: String? = null): String {
    val time = clock(context, b.time)
    val line = if (b.count > 1) stringResource(R.string.ab_times, time, b.count) else time
    return if (app == null) line else "$app · $line"
}

// --- Apps ------------------------------------------------------------------------------------

@Composable
fun AdBlockAppsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val s = adBlockState()
    val apps = networkApps()
    var query by rememberSaveable { mutableStateOf("") }
    // The order stays while the switches are used
    val first = remember { s.exempt }

    HubPage(title = stringResource(R.string.ab_apps), subtitle = stringResource(R.string.ab_apps_sub), onBack = onBack) {
        item(key = "apps_find") { AppSearchField(query) { query = it } }
        if (apps == null) {
            item(key = "apps_loading") { Loading() }
            return@HubPage
        }
        val q = query.trim()
        val shown = apps.filter { q.isEmpty() || it.label.contains(q, true) || it.packageName.contains(q, true) }
            .sortedByDescending { it.packageName in first }
        if (shown.isEmpty()) item(key = "apps_none") { Paragraph(stringResource(R.string.rules_no_match)) }
        items(shown, key = { it.packageName }) { a ->
            val free = a.packageName in s.exempt
            Well(color = rememberHubSerenePalette().card) {
                RuleAppIcon(a)
                Texts(a.label, stringResource(if (free) R.string.ab_app_free else R.string.ab_app_filtered))
                ExpressiveSwitch(checked = !free, onCheckedChange = { AdBlock.setExempt(context, a.packageName, !it) })
            }
        }
    }
}

// --- Own rules -------------------------------------------------------------------------------

@Composable
fun AdBlockRulesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val s = adBlockState()
    var input by rememberSaveable { mutableStateOf("") }
    var bad by remember { mutableStateOf(false) }
    fun add(block: Boolean) {
        val name = AdBlock.nameOf(input)
        bad = name == null
        if (name != null) {
            AdBlock.setRule(context, name, block)
            input = ""
        }
    }

    HubPage(title = stringResource(R.string.ab_rules), subtitle = stringResource(R.string.ab_rules_sub), onBack = onBack) {
        item(key = "rules_add") {
            WellCard(stringResource(R.string.ab_address)) {
                InputField(input, "ads.example.com", link = false, onChange = { input = it; bad = false }, onDone = { add(true) })
                Text(
                    stringResource(if (bad) R.string.ab_address_bad else R.string.ab_address_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (bad) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillButton(stringResource(R.string.ab_always_block), Modifier.weight(1f), main = true) { add(true) }
                    PillButton(stringResource(R.string.ab_always_allow), Modifier.weight(1f)) { add(false) }
                }
            }
        }
        if (s.rules.isEmpty()) item(key = "rules_none") { Paragraph(stringResource(R.string.ab_rules_none)) }
        items(s.rules, key = { it.name }) { r ->
            Well(color = rememberHubSerenePalette().card) {
                Texts(r.name, stringResource(if (r.block) R.string.ab_rule_blocked else R.string.ab_rule_allowed))
                IconButton(onClick = { AdBlock.removeRule(context, r.name) }) {
                    Icon(Icons.Rounded.Close, stringResource(R.string.ab_remove, r.name))
                }
            }
        }
    }
}

// --- Record ----------------------------------------------------------------------------------

@Composable
fun AdBlockLogScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val s = adBlockState()
    val stats by adBlockStats()
    val labels = remember { HashMap<Int, String>() }

    HubPage(title = stringResource(R.string.ab_log), subtitle = stringResource(R.string.ab_log_sub), onBack = onBack) {
        item(key = "log_keep") {
            WellCard {
                SwitchWell(Icons.Rounded.History, stringResource(R.string.ab_keep), stringResource(R.string.ab_keep_text), s.record) { on ->
                    AdBlock.edit(context) { it.copy(record = on) }
                }
            }
        }
        if (!s.record) {
            item(key = "log_off") { Paragraph(stringResource(R.string.ab_log_off)) }
            return@HubPage
        }
        if (stats.record.isEmpty()) item(key = "log_none") { Paragraph(stringResource(R.string.ab_log_none)) }
        items(stats.record, key = { "${it.uid} ${it.name}" }) { b ->
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = rememberHubSerenePalette().card,
                modifier = Modifier.fillMaxWidth(),
            ) {
                BlockedWell(b.name, timesLine(context, b, labels.getOrPut(b.uid) { nameOfUid(context, b.uid) }), s)
            }
        }
    }
}

// --- Lists -----------------------------------------------------------------------------------

@Composable
fun AdBlockListsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val s = adBlockState()
    val updating by AdBlock.updating.collectAsState()
    var link by rememberSaveable { mutableStateOf("") }
    var bad by remember { mutableStateOf(false) }
    fun add() {
        val url = AdBlock.listUrl(link)
        bad = url == null
        if (url != null) {
            AdBlock.addList(context, url)
            link = ""
        }
    }

    HubPage(title = stringResource(R.string.ab_lists), subtitle = stringResource(R.string.ab_lists_sub), onBack = onBack) {
        if (s.failed) item(key = "lists_failed") { FailedCard(s, updating) }
        item(key = "lists_now") {
            WellCard {
                Row(Modifier.padding(horizontal = 4.dp)) {
                    Texts(
                        stringResource(LEVELS.first { it.first == s.level }.second),
                        if (s.names == 0) {
                            listLine(s, updating)
                        } else {
                            stringResource(R.string.ab_names, NumberFormat.getIntegerInstance().format(s.names)) +
                                " " + listLine(s, updating)
                        },
                    )
                }
                PillButton(stringResource(if (updating) R.string.ab_updating else R.string.ab_update_now), main = true, enabled = !updating) {
                    AdBlock.update(context)
                }
                Paragraph(stringResource(R.string.ab_lists_credit))
            }
        }
        item(key = "lists_auto") {
            WellCard {
                SwitchWell(Icons.Rounded.Download, stringResource(R.string.ab_auto), stringResource(R.string.ab_auto_text), s.auto) { on ->
                    AdBlock.edit(context) { it.copy(auto = on) }
                }
            }
        }
        item(key = "lists_own") {
            WellCard(stringResource(R.string.ab_own_list)) {
                Paragraph(stringResource(R.string.ab_own_list_text))
                s.lists.forEach { url ->
                    Well {
                        Texts(url.removePrefix("https://"), if (url in s.badLists) stringResource(R.string.ab_list_bad) else null)
                        IconButton(onClick = { AdBlock.removeList(context, url) }) {
                            Icon(Icons.Rounded.Close, stringResource(R.string.ab_remove, url))
                        }
                    }
                }
                InputField(link, "https://", link = true, onChange = { link = it; bad = false }, onDone = { add() })
                if (bad) {
                    Text(
                        stringResource(R.string.ab_link_bad),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
                PillButton(stringResource(R.string.ab_add), enabled = !updating) { add() }
            }
        }
    }
}
