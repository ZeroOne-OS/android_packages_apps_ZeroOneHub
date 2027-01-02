/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemProperties
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BackHand
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.CopyAll
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockPerson
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MobileOff
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NetworkCell
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneDisabled
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.PictureInPicture
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Rule
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SmartButton
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.SwipeDown
import androidx.compose.material.icons.rounded.SwipeLeft
import androidx.compose.material.icons.rounded.SwipeUp
import androidx.compose.material.icons.rounded.SwipeVertical
import androidx.compose.material.icons.rounded.TimerOff
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.ViewSidebar
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.WbCloudy
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.android.internal.dualapps.AxDualAppsManager
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.zeroone.hub.R
import org.zeroone.hub.data.AdBlock
import org.zeroone.hub.data.AppRules
import org.zeroone.hub.data.CustomFontController
import org.zeroone.hub.data.FeatureSpec
import org.zeroone.hub.data.HubSettings
import org.zeroone.hub.data.WifiRegion
import org.zeroone.hub.data.IconPackController
import org.zeroone.hub.data.IdleDrainStore
import org.zeroone.hub.data.Integrity
import org.zeroone.hub.data.KEY_FREEZE_PACKAGES
import org.zeroone.hub.data.LockStudioStore
import org.zeroone.hub.data.QsLook
import org.zeroone.hub.data.RootSwitch
import org.zeroone.hub.data.UdfpsLook
import org.zeroone.hub.data.ZeroEngineGames
import org.zeroone.hub.data.readSysInt
import org.zeroone.hub.data.readSysString
import org.zeroone.hub.ui.HubGroup
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.HubValueRow
import org.zeroone.hub.ui.switchText
import org.zeroone.support.expressive.FieldTitle
import org.zeroone.support.expressive.SectionTitle
import org.zeroone.support.expressive.ZeroOneActionChip
import org.zeroone.support.expressive.ZeroOneSwitchRow
import org.zeroone.support.expressive.rememberUndoable

/** A group of rows. [keys] are the switches in it that a search result can point at. */
private class Part(@StringRes val title: Int?, vararg val keys: String, val rows: @Composable () -> Unit)

/**
 * A page about one [subject]: how things are now, as a sentence or as a picture of the phone, then
 * its settings, what is changed most often first. A setting that is on or off has its switch right
 * here; the others show what they are set to and open a page of their own.
 */
@Composable
internal fun SubjectScreen(subject: Subject, focus: String?, onOpen: (String) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val list = rememberLazyListState()
    val parts = when (subject) {
        Subject.BATTERY -> batteryParts(context, onOpen)
        Subject.SOUND -> soundParts(context, onOpen)
        Subject.DISPLAY -> displayParts(context, onOpen)
        Subject.NETWORK -> networkParts(context, onOpen)
        Subject.LOCK -> lockParts(context, onOpen)
        Subject.BAR -> barParts(context, onOpen)
        Subject.THEME -> themeParts(context, onOpen)
        Subject.NOTIFICATIONS -> notificationParts(context, onOpen)
        Subject.SHADE -> shadeParts(context, onOpen)
        Subject.MOTION -> motionParts(context, onOpen)
        Subject.GESTURES -> gestureParts(context, onOpen)
        Subject.APPS -> appParts(context, onOpen)
        Subject.PRIVACY -> privacyParts(context, onOpen)
        Subject.PHONE -> phoneParts(context, onOpen)
    }
    val scene = when (subject) {
        Subject.LOCK -> Scene.LOCK
        Subject.BAR -> Scene.BAR
        Subject.THEME -> Scene.HOME
        Subject.SHADE -> Scene.PANEL
        else -> null
    }
    // From the search: show the setting that was asked for. The field above is the first item.
    LaunchedEffect(focus) {
        val at = if (focus == null) -1 else parts.indexOfFirst { focus in it.keys }
        if (at > 0) list.animateScrollToItem(at + 1)
    }
    HubPage(
        title = stringResource(subject.title),
        onBack = onBack,
        listState = list,
        heroFlush = scene != null,
        hero = {
            if (scene == null) {
                FieldTitle(nowText(subject, context))
            } else {
                PhoneStage(scene, rememberFresh { StageLook.read(context) })
            }
        },
    ) {
        parts.forEachIndexed { index, part ->
            item(key = "part_$index") {
                HubGroup(part.title?.let { stringResource(it) }) { part.rows() }
            }
        }
        item(key = "also") { Also(ALSO.getValue(subject), onOpen) }
    }
}

// --- What a page starts with ------------------------------------------------------------------

/** How things are now, from the settings themselves. */
@Composable
private fun nowText(subject: Subject, context: Context): String {
    val cr = context.contentResolver
    return when (subject) {
        Subject.BATTERY -> {
            val engine = remember(context) { ZeroEngineGames.launchIntent(context) }
            val frozen = rememberFresh { frozenApps(context) }
            if (engine != null) {
                sentences(
                    stringResource(R.string.menu_say_zeroengine),
                    if (frozen > 0) pluralStringResource(R.plurals.menu_say_frozen, frozen, frozen) else null,
                )
            } else {
                val profile = rememberFresh { readSysInt(context, KEY_PERF_PROFILE, PERF_BALANCED) }
                sentences(
                    stringResource(R.string.menu_say_profile, stringResource(perfProfileTitle(profile))),
                    if (frozen > 0) pluralStringResource(R.plurals.menu_say_frozen, frozen, frozen) else null,
                )
            }
        }
        Subject.SOUND -> rememberFresh { mediaVolumeSteps() }.let {
            pluralStringResource(R.plurals.menu_say_volume, it, it)
        }
        Subject.DISPLAY -> {
            val auto = rememberFresh { autoBrightnessOn(context) }
            sentences(
                pair(R.string.menu_screen_colors, screenColorName(cr)),
                stringResource(if (auto) R.string.menu_say_brightness_auto else R.string.menu_say_brightness_own),
            )
        }
        Subject.NETWORK -> {
            val smart5g = rememberFresh { smart5gOn(context) }
            val wifiRegion = rememberFresh { WifiRegion.readSaved(context) }
            val dns = rememberFresh { privateDnsHosts(context) }
            sentences(
                pair(R.string.s5g_title, onOff(smart5g)),
                wifiRegion?.let { pair(R.string.wifi_reg_title, it) },
                if (dns.first.isEmpty() && dns.second.isEmpty()) null else pair(R.string.sec2_dns, dnsNames(dns)),
            )
        }
        Subject.NOTIFICATIONS -> {
            val on = rememberFresh { popUpsOn(context) }
            stringResource(if (on) R.string.menu_say_popups_on else R.string.menu_say_popups_off)
        }
        Subject.MOTION -> sentences(
            pair(R.string.menu_screen_off, screenOffName(cr)),
            pair(R.string.menu_app_animations, appOpenName(cr)),
        )
        Subject.GESTURES -> pair(R.string.back_arrow_title, backArrowName(context))
        Subject.APPS -> appsWithRules(context).let {
            when (it) {
                null -> stringResource(subject.text)
                0 -> stringResource(R.string.menu_say_no_rules)
                else -> pluralStringResource(R.plurals.menu_say_rules, it, it)
            }
        }
        Subject.PRIVACY -> {
            val blocking = remember { AdBlock.state(context) }.collectAsState().value?.on == true
            sentences(
                stringResource(if (blocking) R.string.menu_say_ads_blocked else R.string.menu_say_ads_shown),
                pair(R.string.integrity_title, rememberFresh { IntegrityState(context) }.name()),
            )
        }
        else -> stringResource(R.string.menu_say_free, freeStorage())
    }
}

private fun sentences(vararg parts: String?): String = parts.filterNotNull().joinToString(" ")

/** "Screen off: CRT." */
@Composable
private fun pair(@StringRes title: Int, value: String): String =
    stringResource(R.string.menu_say_pair, stringResource(title), value)

@Composable
private fun onOff(on: Boolean): String = stringResource(if (on) R.string.state_on else R.string.state_off)

/** "3 apps", or "None". */
@Composable
private fun appCount(count: Int): String =
    if (count == 0) stringResource(R.string.menu_none) else pluralStringResource(R.plurals.menu_apps_n, count, count)

// --- Rows -------------------------------------------------------------------------------------

/** A setting with a page of its own: what it is called, what it does and what it is set to. */
@Composable
private fun SettingRow(
    @StringRes title: Int,
    icon: ImageVector,
    @StringRes text: Int? = null,
    value: String? = null,
    onClick: () -> Unit,
) = HubValueRow(
    title = stringResource(title),
    summary = text?.let { stringResource(it) },
    icon = icon,
    value = value,
    onClick = onClick,
)

/** A setting that is on or off. With [onOpen] the rest of it is on a page of its own. */
@Composable
private fun SwitchRow(
    title: String,
    icon: ImageVector,
    text: String?,
    read: () -> Boolean,
    write: (Boolean) -> Boolean,
    onOpen: (() -> Unit)? = null,
) {
    var on by remember { mutableStateOf(read()) }
    LifecycleResumeEffect(Unit) {
        on = read()
        onPauseOrDispose { }
    }
    ZeroOneSwitchRow(
        title = title,
        summary = text,
        icon = icon,
        checked = on,
        onCheckedChange = rememberUndoable(on, { switchText(title, it) }) { if (write(it)) on = it },
        onOpen = onOpen,
    )
}

/** A switch of feature_pages.json; nothing on a system that does not have it. */
@Composable
private fun SpecSwitch(key: String, icon: ImageVector, onOpen: (() -> Unit)? = null) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val item = remember(key) { FeatureSpec.item(context, key) } ?: return
    SwitchRow(
        title = FeatureSpec.text(context, item.title).orEmpty(),
        icon = icon,
        text = FeatureSpec.text(context, item.summary),
        read = { FeatureSpec.switchValue(cr, item) },
        write = { FeatureSpec.setSwitch(cr, item, it) },
        onOpen = onOpen,
    )
}

/** A page of feature_pages.json; nothing on a system that has none of its settings. */
@Composable
private fun SpecPage(id: String, icon: ImageVector, onOpen: (String) -> Unit, value: String? = null) {
    val context = LocalContext.current
    val page = remember(id) { FeatureSpec.page(context, id) }
    if (page == null || page.sections.all { it.items.isEmpty() }) return
    HubValueRow(
        title = FeatureSpec.text(context, page.title).orEmpty(),
        summary = null,
        icon = icon,
        value = value,
        onClick = { onOpen(Routes.feature(id)) },
    )
}

/** What a list of feature_pages.json is set to. */
@Composable
private fun specChoice(key: String): String? {
    val context = LocalContext.current
    val item = remember(key) { FeatureSpec.item(context, key) } ?: return null
    val chosen = rememberFresh { FeatureSpec.listValue(context.contentResolver, item) }
    return FeatureSpec.array(context, item.entries).getOrNull(item.values.indexOf(chosen))
}

/** Whether a switch of feature_pages.json is on. */
private fun specOn(context: Context, key: String): Boolean =
    FeatureSpec.item(context, key)?.let { FeatureSpec.switchValue(context.contentResolver, it) } == true

/** A value shown on a page, read again whenever the page comes back. */
@Composable
private fun <T> rememberFresh(read: () -> T): T {
    var value by remember { mutableStateOf(read()) }
    val first = remember { booleanArrayOf(true) }
    LifecycleResumeEffect(Unit) {
        if (!first[0]) value = read()
        first[0] = false
        onPauseOrDispose { }
    }
    return value
}

/** Reads again whenever the page comes back; null until the first time is done. */
@Composable
private fun <T> loadFresh(load: () -> T): T? {
    val visit = rememberVisits()
    val value by produceState<T?>(null, visit) {
        value = withContext(Dispatchers.IO) { runCatching(load).getOrNull() }
    }
    return value
}

/** How often the page has come back. */
@Composable
private fun rememberVisits(): Int {
    var visits by remember { mutableStateOf(0) }
    val first = remember { booleanArrayOf(true) }
    LifecycleResumeEffect(Unit) {
        if (!first[0]) visits++
        first[0] = false
        onPauseOrDispose { }
    }
    return visits
}

private fun open(context: Context, intent: Intent) {
    runCatching { context.startActivity(intent) }
}

private fun Intent.orNull(context: Context): Intent? = takeIf { it.resolveActivity(context.packageManager) != null }

// --- How the phone runs -----------------------------------------------------------------------

private fun frozenApps(context: Context): Int =
    readSysString(context, KEY_FREEZE_PACKAGES).split(",").count { it.isNotBlank() }

/** How fast the battery emptied at the last look, "0.4% an hour"; null when nothing was measured yet. */
@Composable
private fun lastDrain(): String? =
    loadFresh { IdleDrainStore.load().firstOrNull() }?.let {
        stringResource(R.string.menu_per_hour, String.format(Locale.getDefault(), "%.1f", it.drainPerHourPct))
    }

@Composable
private fun alertLevels(context: Context): String {
    val (high, low) = rememberFresh { batteryAlertLevels(context) }
    val levels = listOf(high, low).filter { it > 0 }
    return if (levels.isEmpty()) onOff(false) else levels.joinToString(", ") { "$it%" }
}

@Composable
private fun batteryParts(context: Context, onOpen: (String) -> Unit): List<Part> = listOf(
    Part(R.string.menu_part_speed) {
        val engine = remember(context) { ZeroEngineGames.launchIntent(context) }
        if (engine != null) {
            SettingRow(
                R.string.menu_zeroengine_title,
                Icons.Rounded.Bolt,
                R.string.menu_zeroengine_text,
            ) { runCatching { context.startActivity(engine) } }
        } else {
            val profile = rememberFresh { readSysInt(context, KEY_PERF_PROFILE, PERF_BALANCED) }
            val apps = rememberFresh { perfAppCount(context) }
            SettingRow(
                R.string.sys2_profile, Icons.Rounded.Bolt, R.string.menu_profile_text,
                stringResource(perfProfileTitle(profile)),
            ) { onOpen(Routes.PERF_PROFILES) }
            SettingRow(R.string.sys2_profile_apps, Icons.Rounded.Speed, R.string.menu_profile_apps_text, appCount(apps)) {
                onOpen(Routes.PERF_APPS)
            }
        }
    },
    Part(R.string.menu_part_drain) {
        SettingRow(R.string.idle_title, Icons.Rounded.Bedtime, R.string.idle_home_summary, lastDrain()) {
            onOpen(Routes.IDLE_DRAIN)
        }
        SettingRow(R.string.ch_title, Icons.Rounded.BatteryChargingFull, R.string.ch_home_summary) {
            onOpen(Routes.CHARGING_HISTORY)
        }
    },
    Part(R.string.menu_part_save) {
        val frozen = rememberFresh { frozenApps(context) }
        val sleep = rememberFresh { readSysInt(context, "zeroone_sleep_mode_enabled", 0) == 1 }
        val wakelocks = rememberFresh { blockedWakelocks(context) }
        SettingRow(R.string.menu_freeze, Icons.Rounded.AcUnit, R.string.freeze_home_summary, appCount(frozen)) {
            onOpen(Routes.ZERO_FREEZE)
        }
        SettingRow(R.string.sleep_title, Icons.Rounded.Hotel, R.string.sleep_home_summary, onOff(sleep)) {
            onOpen(Routes.SLEEP_MODE)
        }
        SettingRow(R.string.care2_alerts, Icons.Rounded.NotificationsActive, R.string.menu_alerts_text, alertLevels(context)) {
            onOpen(Routes.BATTERY_ALERTS)
        }
        SettingRow(
            R.string.menu_wakelocks, Icons.Rounded.Block, R.string.menu_wakelocks_text,
            if (wakelocks == 0) onOff(false) else wakelocks.toString(),
        ) { onOpen(Routes.WAKELOCKS) }
    },
)

@Composable
private fun soundParts(context: Context, onOpen: (String) -> Unit): List<Part> = listOf(
    Part(R.string.menu_part_sound, "multi_audio_focus_enabled", "persist.sys.zeroone.capture_all_audio") {
        val steps = rememberFresh { mediaVolumeSteps() }
        val headphones = rememberFresh { headphonesDoSomething(context) }
        SettingRow(R.string.snd2_steps, Icons.Rounded.VolumeUp, R.string.menu_steps_text, steps.toString()) {
            onOpen(Routes.VOLUME_STEPS)
        }
        SpecSwitch("multi_audio_focus_enabled", Icons.Rounded.QueueMusic)
        SettingRow(R.string.snd2_headset, Icons.Rounded.Headphones, R.string.menu_headphones_text, onOff(headphones)) {
            onOpen(Routes.HEADPHONES)
        }
        SettingRow(
            R.string.menu_mono, Icons.Rounded.Hearing, R.string.menu_mono_text,
            monoOrBalance(context.contentResolver) ?: onOff(false),
        ) { onOpen(Routes.MONO_BALANCE) }
        if (FeatureSpec.frameworkHas("SEPARATE_APP_SOUND_ENABLED")) {
            val separate = rememberFresh { sysSwitchOn(context, KEY_SEPARATE_SOUND) }
            SettingRow(R.string.sepsound_title, Icons.Rounded.Headphones, R.string.sepsound_text, onOff(separate)) {
                onOpen(Routes.SEPARATE_SOUND)
            }
        }
        SpecSwitch("persist.sys.zeroone.capture_all_audio", Icons.Rounded.Mic)
    },
    Part(R.string.menu_part_calls) {
        val blocked = rememberFresh { blockedPrefixes(context).size }
        SettingRow(R.string.haptics_studio_title, Icons.Rounded.Vibration, R.string.haptics_studio_home_summary) {
            onOpen(Routes.HAPTICS_STUDIO)
        }
        SettingRow(R.string.snd2_calls, Icons.Rounded.Call, R.string.menu_calls_text) { onOpen(Routes.CALLS) }
        SettingRow(
            R.string.snd2_block, Icons.Rounded.PhoneDisabled, R.string.menu_block_text,
            if (blocked == 0) stringResource(R.string.menu_none) else blocked.toString(),
        ) { onOpen(Routes.BLOCKED_NUMBERS) }
    },
)

private fun autoBrightnessOn(context: Context): Boolean = runCatching {
    Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, 0) != 0
}.getOrDefault(false)

@Composable
private fun displayParts(context: Context, onOpen: (String) -> Unit): List<Part> {
    val cr = context.contentResolver
    return listOf(
        Part(R.string.menu_part_brightness) {
            val auto = rememberFresh { autoBrightnessOn(context) }
            SettingRow(R.string.abc_title, Icons.Rounded.BrightnessAuto, R.string.abc_home_summary, onOff(auto)) {
                onOpen(Routes.AUTO_BRIGHTNESS_CURVE)
            }
            SettingRow(R.string.disp2_dim, Icons.Rounded.DarkMode, R.string.menu_dim_text, extraDimName(context)) {
                onOpen(Routes.EXTRA_DIM)
            }
        },
        Part(R.string.menu_part_color) {
            SwitchRow(
                title = stringResource(R.string.dcolor_tone_title),
                icon = Icons.Rounded.WbTwilight,
                text = stringResource(R.string.menu_tone_text),
                read = { adaptiveToneOn(cr) },
                write = { setAdaptiveTone(cr, it) },
                onOpen = { onOpen(Routes.ADAPTIVE_TONE) },
            )
            SettingRow(R.string.menu_screen_colors, Icons.Rounded.Palette, R.string.menu_screen_colors_text, screenColorName(cr)) {
                onOpen(Routes.DISPLAY_COLOR)
            }
            SettingRow(R.string.rules_reading, Icons.Rounded.MenuBook, R.string.menu_reading_text) {
                onOpen(Routes.appRules("display"))
            }
        },
        Part(R.string.menu_part_comfort) {
            SwitchRow(
                title = stringResource(R.string.mc_title),
                icon = Icons.Rounded.DirectionsCar,
                text = stringResource(R.string.mc_home_summary),
                read = { motionCuesOn(context) },
                write = { setMotionCuesOn(context, it) },
                onOpen = { onOpen(Routes.MOTION_CUES) },
            )
        },
        Part(R.string.menu_part_save, "low_power_rr_switch") {
            SettingRow(R.string.disp2_sp, Icons.Rounded.GridOn, R.string.menu_pixels_text, smartPixelsName(context)) {
                onOpen(Routes.SMART_PIXELS)
            }
            SpecSwitch("low_power_rr_switch", Icons.Rounded.Speed)
        },
    )
}

private fun smart5gOn(context: Context): Boolean = readSysInt(context, "zeroone_smart_5g_enabled", 0) == 1

/** What private DNS is set to; both when Wi-Fi and mobile data differ. */
@Composable
private fun dnsNames(hosts: Pair<String, String>): String =
    if (hosts.first == hosts.second) dnsName(hosts.first) else dnsName(hosts.first) + ", " + dnsName(hosts.second)

@Composable
private fun networkParts(context: Context, onOpen: (String) -> Unit): List<Part> = listOf(
    Part(null) {
        val smart5g = rememberFresh { smart5gOn(context) }
        val wifiRegion = rememberFresh { WifiRegion.readSaved(context) }
        val dns = rememberFresh { privateDnsHosts(context) }
        val radios = rememberFresh { radiosTurnOff(context) }
        SettingRow(R.string.s5g_title, Icons.Rounded.NetworkCell, R.string.s5g_home_summary, onOff(smart5g)) {
            onOpen(Routes.SMART_5G)
        }
        SettingRow(
            R.string.wifi_reg_title,
            Icons.Rounded.Wifi,
            R.string.wifi_reg_home_summary,
            wifiRegion ?: stringResource(R.string.wifi_reg_mode_auto),
        ) {
            onOpen(Routes.WIFI_REGION)
        }
        SettingRow(R.string.hs_title, Icons.Rounded.WifiTethering, R.string.hs_home_summary) { onOpen(Routes.HOTSPOT_GUARD) }
        SettingRow(R.string.sec2_dns, Icons.Rounded.Dns, R.string.menu_dns_text, dnsNames(dns)) { onOpen(Routes.PRIVATE_DNS) }
        SettingRow(R.string.menu_radio_off, Icons.Rounded.TimerOff, R.string.menu_radio_off_text, onOff(radios)) {
            onOpen(Routes.RADIO_OFF)
        }
    },
)

// --- What you see -----------------------------------------------------------------------------

@Composable
private fun lockParts(context: Context, onOpen: (String) -> Unit): List<Part> {
    val cr = context.contentResolver
    return listOf(
        Part(R.string.menu_part_see, "hide_lockscreen_status_bar", "lockscreen_battery_info") {
            val studio = rememberFresh { LockStudioStore.loadConfig(context) }
            SettingRow(
                R.string.menu_lock_studio, Icons.Rounded.AutoAwesome, R.string.lock_studio_title,
                if (studio.enabled) studio.presetName else onOff(false),
            ) { onOpen(Routes.LOCK_STUDIO) }
            SettingRow(
                R.string.f_charging_animation_title, Icons.Rounded.Bolt, null,
                stringResource(chargingStyleTitle(rememberFresh { readChargingStyle(context) })),
            ) { onOpen(Routes.CHARGING_ANIMATION) }
            SettingRow(R.string.disp2_aod, Icons.Rounded.NightlightRound, null, alwaysOnName(context)) { onOpen(Routes.ALWAYS_ON) }
            if (FeatureSpec.frameworkHas("AMBIENT_PICTURE_STYLE")) {
                val picture = rememberFresh { ambientPictureTitle(context) }
                SettingRow(R.string.ambp_title, Icons.Rounded.Photo, R.string.ambp_text, stringResource(picture)) {
                    onOpen(Routes.AMBIENT_PICTURE)
                }
            }
            SettingRow(R.string.lock_info_title, Icons.Rounded.Info, R.string.menu_lock_info_text, lockInfoName(cr)) {
                onOpen(Routes.LOCK_INFO)
            }
            SwitchRow(
                title = stringResource(R.string.weather_title),
                icon = Icons.Rounded.WbCloudy,
                text = null,
                read = { secure(context, Settings.Secure.LOCK_SCREEN_WEATHER_ENABLED, 1) == 1 },
                write = { setSecure(context, Settings.Secure.LOCK_SCREEN_WEATHER_ENABLED, it) },
                onOpen = { onOpen(Routes.WEATHER) },
            )
            SettingRow(R.string.menu_lock_music, Icons.Rounded.MusicNote, R.string.menu_lock_music_text) {
                onOpen(Routes.feature("lock_music"))
            }
            if (FeatureSpec.frameworkHas("ONLINE_WALLPAPER_ENABLED")) {
                val online = rememberFresh { sysSwitchOn(context, KEY_ONLINE_WALLPAPER) }
                SettingRow(R.string.onwall_title, Icons.Rounded.Wallpaper, R.string.onwall_text, onOff(online)) {
                    onOpen(Routes.ONLINE_WALLPAPER)
                }
            }
            SpecSwitch("hide_lockscreen_status_bar", Icons.Rounded.VisibilityOff)
            SpecSwitch("lockscreen_battery_info", Icons.Rounded.BatteryChargingFull) {
                onOpen(Routes.feature("lock_charging_info"))
            }
        },
        Part(R.string.menu_part_unlock) {
            if (remember { UdfpsLook.available(context) }) {
                SettingRow(R.string.udfps_look_title, Icons.Rounded.Style, R.string.udfps_look_text) { onOpen(Routes.UDFPS_LOOK) }
                if (FeatureSpec.frameworkHas("FINGERPRINT_APPS")) {
                    val fingerApps = rememberFresh { sysSwitchOn(context, KEY_FINGERPRINT_APPS) }
                    SettingRow(R.string.fpapps_title, Icons.Rounded.Apps, R.string.fpapps_text, onOff(fingerApps)) {
                        onOpen(Routes.FINGERPRINT_APPS)
                    }
                }
            }
            SettingRow(R.string.menu_unlock, Icons.Rounded.Fingerprint, R.string.menu_unlock_text) { onOpen(Routes.feature("unlock")) }
            SettingRow(R.string.menu_locked, Icons.Rounded.Lock, R.string.menu_locked_text) { onOpen(Routes.feature("locked")) }
        },
    )
}

private fun secure(context: Context, key: String, def: Int): Int =
    runCatching { Settings.Secure.getInt(context.contentResolver, key, def) }.getOrDefault(def)

private fun setSecure(context: Context, key: String, on: Boolean): Boolean =
    runCatching { Settings.Secure.putInt(context.contentResolver, key, if (on) 1 else 0) }.getOrDefault(false)

private fun system(context: Context, key: String, def: Int): Int =
    runCatching { Settings.System.getInt(context.contentResolver, key, def) }.getOrDefault(def)

@Composable
private fun barParts(context: Context, onOpen: (String) -> Unit): List<Part> = listOf(
    Part(null) {
        val cr = context.contentResolver
        val look = rememberFresh { StageLook.read(context) }
        val lyrics = rememberFresh { secure(context, Settings.Secure.STATUS_BAR_SHOW_LYRIC, 0) != 0 }
        val tuner = remember(context) {
            Intent("com.android.settings.action.STATUS_BAR_TUNER").setPackage("com.android.systemui").orNull(context)
        }
        SettingRow(
            R.string.di_nav_title, Icons.Rounded.RadioButtonChecked, R.string.menu_island_text,
            if (look.islandOn) stringResource(dynamicIslandThemeTitleRes(look.islandTheme)) else onOff(false),
        ) { onOpen(Routes.DYNAMIC_ISLAND_STYLE) }
        SettingRow(
            R.string.bat2_title, Icons.Rounded.BatteryFull, R.string.bat_studio_home_summary,
            stringResource(batteryStyleTitle(look.batteryStyle)),
        ) { onOpen(Routes.BATTERY_ICON_STYLE) }
        SwitchRow(
            title = stringResource(R.string.net_speed_title),
            icon = Icons.Rounded.Speed,
            text = null,
            read = { secure(context, Settings.Secure.STATUS_BAR_SHOW_NETWORK_SPEED, 1) != 0 },
            write = { setSecure(context, Settings.Secure.STATUS_BAR_SHOW_NETWORK_SPEED, it) },
            onOpen = { onOpen(Routes.NETWORK_SPEED) },
        )
        if (tuner != null) {
            SettingRow(R.string.home_status_bar_title, Icons.Rounded.SignalCellularAlt, R.string.home_status_bar_summary) {
                open(context, tuner)
            }
        }
        SwitchRow(
            title = stringResource(R.string.colored_notif_icons_title),
            icon = Icons.Rounded.Notifications,
            text = null,
            read = { readColoredNotifIcons(context) },
            write = { writeColoredNotifIcons(context, it) },
        )
        SettingRow(R.string.lyrics_title, Icons.Rounded.MusicNote, R.string.menu_lyrics_text, onOff(lyrics)) { onOpen(Routes.LYRICS) }
        SettingRow(
            R.string.menu_battery_line, Icons.Rounded.HorizontalRule, R.string.menu_battery_line_text, batteryLineName(context),
        ) { onOpen(Routes.BATTERY_LINE) }
        val ring = rememberFresh { specOn(context, "camera_ring_downloads") || specOn(context, "camera_ring_music") }
        SpecPage("camera_ring", Icons.Rounded.DataUsage, onOpen, onOff(ring))
        SpecPage("bar_margins", Icons.Rounded.Tune, onOpen)
        SpecPage("bar_taps", Icons.Rounded.TouchApp, onOpen, specChoice("status_bar_triple_tap_action"))
    },
)

@Composable
private fun themeParts(context: Context, onOpen: (String) -> Unit): List<Part> {
    val cr = context.contentResolver
    return listOf(
        Part(R.string.menu_part_whole) {
            val iconPack = loadFresh { IconPackController(context).activePackLabel() }
            val font = loadFresh { CustomFontController(context).activeCustomFontName() }
            val appIcons = remember(context) { appIconShapeIntent(context) }
            SettingRow(R.string.hub_master_style_title, Icons.Rounded.Style, R.string.hub_master_style_subtitle, systemLookName(cr)) {
                onOpen(Routes.SYSTEM_LOOK)
            }
            SettingRow(R.string.home_theme_colors_title, Icons.Rounded.Palette, R.string.home_theme_colors_summary) {
                onOpen(Routes.MONET)
            }
            SettingRow(R.string.icon_packs_title, Icons.Rounded.GridView, R.string.icon_packs_home_summary, iconPack) {
                onOpen(Routes.ICON_PACKS)
            }
            if (appIcons != null) {
                SettingRow(R.string.settings_style_app_icons_title, Icons.Rounded.Apps, R.string.settings_style_app_icons_summary) {
                    open(context, appIcons)
                }
            }
            SettingRow(R.string.fonts_title, Icons.Rounded.FontDownload, R.string.fonts_summary, font) { onOpen(Routes.FONTS) }
            if (FeatureSpec.frameworkHas("POWER_MENU_STYLE")) {
                val menu = rememberFresh { powerMenuStyleTitle(context) }
                SettingRow(R.string.pmenu_title, Icons.Rounded.PowerSettingsNew, R.string.pmenu_text, stringResource(menu)) {
                    onOpen(Routes.POWER_MENU)
                }
            }
            SpecPage("wallpaper_fx", Icons.Rounded.Wallpaper, onOpen, specChoice("wallpaper_effects"))
        },
        Part(R.string.menu_part_start) {
            SettingRow(R.string.settings_style_title, Icons.Rounded.Settings, R.string.settings_style_summary) {
                onOpen(Routes.SETTINGS_STYLE)
            }
            SettingRow(
                R.string.bootanim_title, Icons.Rounded.Movie, null,
                stringResource(rememberFresh { currentBootStyle() }.title),
            ) { onOpen(Routes.BOOT_ANIMATION) }
        },
    )
}

private fun popUpsOn(context: Context): Boolean = runCatching {
    Settings.Global.getInt(context.contentResolver, Settings.Global.HEADS_UP_NOTIFICATIONS_ENABLED, 1) != 0
}.getOrDefault(true)

@Composable
private fun notificationParts(context: Context, onOpen: (String) -> Unit): List<Part> {
    val cr = context.contentResolver
    return listOf(
        Part(R.string.menu_part_look) {
            val popUps = rememberFresh { popUpsOn(context) }
            val island = rememberFresh { islandOn(cr) }
            val edge = rememberFresh { specOn(context, "edge_light_enabled") }
            SettingRow(R.string.notif_style_section_title, Icons.Rounded.ViewAgenda, null, notificationStyleName(cr)) {
                onOpen(Routes.NOTIFICATION_STYLE)
            }
            SpecPage("notif_opacity", Icons.Rounded.Gradient, onOpen, specChoice("notification_opacity"))
            SettingRow(R.string.headsup_title, Icons.Rounded.PictureInPicture, R.string.headsup_summary, onOff(popUps)) {
                onOpen(Routes.HEADS_UP)
            }
            if (island) {
                SwitchRow(
                    title = stringResource(R.string.menu_island_popups),
                    icon = Icons.Rounded.RadioButtonChecked,
                    text = null,
                    read = { islandPopUps(cr) },
                    write = { setIslandPopUps(cr, it) },
                    onOpen = { onOpen(Routes.DYNAMIC_ISLAND_STYLE) },
                )
            } else {
                SettingRow(
                    R.string.menu_island_popups, Icons.Rounded.RadioButtonChecked, R.string.menu_island_popups_off,
                    onOff(false),
                ) { onOpen(Routes.DYNAMIC_ISLAND_STYLE) }
            }
            SettingRow(R.string.f_edge_light_title, Icons.Rounded.LightMode, R.string.menu_edge_light_text, onOff(edge)) {
                onOpen(Routes.feature("edge_light"))
            }
        },
        Part(R.string.menu_part_when, "zeroone_push_keepalive", "disable_flash_sms") {
            val filter = rememberFresh { notificationFilterOn(cr) }
            val flash = rememberFresh { specOn(context, "flashlight_on_call") }
            SpecSwitch("zeroone_push_keepalive", Icons.Rounded.Schedule)
            SettingRow(R.string.nfilter_title, Icons.Rounded.NotificationsOff, R.string.nfilter_home_summary, onOff(filter)) {
                onOpen(Routes.NOTIFICATION_FILTER)
            }
            SettingRow(R.string.nvault_title, Icons.Rounded.Inbox, R.string.nvault_home_summary) { onOpen(Routes.NOTIF_VAULT) }
            SettingRow(R.string.menu_flash_calls, Icons.Rounded.FlashlightOn, null, onOff(flash)) {
                onOpen(Routes.feature("flash_calls"))
            }
            SpecPage("notif_hold", Icons.Rounded.Block, onOpen, specChoice("notification_guts_kill_app_button"))
            SpecSwitch("disable_flash_sms", Icons.Rounded.Sms)
        },
    )
}

@Composable
private fun shadeParts(context: Context, onOpen: (String) -> Unit): List<Part> {
    val cr = context.contentResolver
    return listOf(
        Part(R.string.menu_part_panel, "qs_show_data_usage") {
            val style = rememberFresh { QsLook.read(cr).style }
            val header = rememberFresh { qsHeaderOn(context) }
            val gradients = rememberFresh {
                specOn(context, "qs_tile_gradient_enabled") || specOn(context, "qs_brightness_gradient_enabled")
            }
            SettingRow(R.string.menu_qs_style, Icons.Rounded.Dashboard, null, stringResource(zeroOneCcPresetTitleRes(style))) {
                onOpen(Routes.QS_STYLE)
            }
            SettingRow(R.string.qst_title, Icons.Rounded.GridView, R.string.menu_tiles_text) { onOpen(Routes.QS_CUSTOMIZER) }
            SettingRow(R.string.menu_qs_opening, Icons.Rounded.SwipeDown, R.string.menu_qs_opening_text, qsOpeningName(cr)) {
                onOpen(Routes.QS_OPENING)
            }
            SettingRow(R.string.qsh_header, Icons.Rounded.Image, null, onOff(header)) { onOpen(Routes.QS_HEADER) }
            SettingRow(R.string.f_gradients_title, Icons.Rounded.Gradient, R.string.menu_gradients_text, onOff(gradients)) {
                onOpen(Routes.feature("gradients"))
            }
            SettingRow(R.string.menu_qs_footer, Icons.Rounded.SmartButton, R.string.menu_qs_footer_text) {
                onOpen(Routes.feature("qs_footer"))
            }
            SpecSwitch("qs_show_data_usage", Icons.Rounded.DataUsage) { onOpen(Routes.feature("qs_data")) }
        },
        Part(R.string.menu_part_volume) {
            val volume = rememberFresh { secure(context, KEY_VOLUME_PANEL_STYLE, 0).coerceIn(0, 5) }
            SettingRow(
                R.string.vol_style_title, Icons.Rounded.VolumeUp, R.string.vol_style_summary,
                stringResource(volumeStyleTitle(volume)),
            ) { onOpen(Routes.VOLUME_PANEL_STYLE) }
            SettingRow(R.string.menu_sliders, Icons.Rounded.Tune, R.string.menu_sliders_text) { onOpen(Routes.QS_SLIDERS) }
        },
    )
}

@Composable
private fun motionParts(context: Context, onOpen: (String) -> Unit): List<Part> {
    val cr = context.contentResolver
    return listOf(
        Part(R.string.menu_part_screen) {
            SettingRow(R.string.menu_screen_off, Icons.Rounded.MobileOff, null, screenOffName(cr)) { onOpen(Routes.ANIM_SCREEN_OFF) }
            SettingRow(R.string.menu_screen_on, Icons.Rounded.Smartphone, null, screenOnName(cr)) { onOpen(Routes.ANIM_SCREEN_ON) }
            SwitchRow(
                title = stringResource(R.string.menu_lock_sounds),
                icon = Icons.Rounded.VolumeUp,
                text = null,
                read = { HubSettings.lockscreenSoundsEnabled(cr) },
                write = { HubSettings.setLockscreenSoundsEnabled(cr, it) },
                onOpen = { onOpen(Routes.LOCK_SOUNDS) },
            )
        },
        Part(R.string.disp2_apps) {
            val recents = rememberFresh { system(context, KEY_RECENTS_CORNER_STYLE, RECENTS_STYLE_SYSTEM) }
            SettingRow(R.string.menu_app_animations, Icons.Rounded.OpenInNew, null, appOpenName(cr)) { onOpen(Routes.ANIM_APPS) }
            SettingRow(
                R.string.recents_style_title, Icons.Rounded.ViewCarousel, R.string.recents_style_home_summary,
                stringResource(recentsCornerStyleTitleRes(recents)),
            ) { onOpen(Routes.RECENTS_STYLE) }
            SettingRow(R.string.anim_tab_scrolling, Icons.Rounded.SwipeVertical, null, scrollAnimationName(cr)) {
                onOpen(Routes.ANIM_SCROLL)
            }
            SettingRow(R.string.menu_anim_speed, Icons.Rounded.Speed, null, animationSpeedName(cr)) { onOpen(Routes.ANIM_SPEED) }
        },
    )
}

@Composable
private fun backArrowName(context: Context): String =
    stringResource(backArrowStyleTitleRes(rememberFresh { secure(context, KEY_BACK_ARROW_STYLE, 0) }))

@Composable
private fun gestureParts(context: Context, onOpen: (String) -> Unit): List<Part> = listOf(
    Part(R.string.menu_part_swipes, "three_finger_gesture") {
        val edge = rememberFresh { edgeSwipesOn(context) }
        SettingRow(R.string.back_arrow_title, Icons.Rounded.SwipeLeft, R.string.back_arrow_home_summary, backArrowName(context)) {
            onOpen(Routes.BACK_ARROW_STYLE)
        }
        SettingRow(R.string.menu_navbar, Icons.Rounded.HorizontalRule, R.string.menu_navbar_text) { onOpen(Routes.feature("navbar")) }
        SettingRow(R.string.gest2_edge, Icons.Rounded.SwipeUp, R.string.menu_edge_text, onOff(edge)) { onOpen(Routes.EDGE_SWIPES) }
        SpecSwitch("three_finger_gesture", Icons.Rounded.SwipeDown) { onOpen(Routes.feature("three_finger")) }
    },
    Part(R.string.menu_part_taps, "double_tap_sleep_gesture", "doze_trigger_doubletap", "shake_gesture_enabled") {
        val tap = rememberFresh { backTapOn(context) }
        val motion = rememberFresh { motionOn(context) }
        SpecSwitch("double_tap_sleep_gesture", Icons.Rounded.TouchApp)
        SpecSwitch("doze_trigger_doubletap", Icons.Rounded.Bedtime)
        SettingRow(R.string.gest2_tap, Icons.Rounded.BackHand, R.string.menu_tap_text, onOff(tap)) { onOpen(Routes.BACK_TAP) }
        SettingRow(R.string.menu_face_down, Icons.Rounded.ScreenRotation, R.string.menu_face_down_text, onOff(motion)) {
            onOpen(Routes.MOTION_GESTURES)
        }
        SpecSwitch("shake_gesture_enabled", Icons.Rounded.Vibration) { onOpen(Routes.feature("shake")) }
    },
    Part(R.string.menu_part_buttons) {
        SettingRow(R.string.menu_buttons, Icons.Rounded.PowerSettingsNew, R.string.menu_buttons_text) {
            onOpen(Routes.HARDWARE_BUTTONS)
        }
        SettingRow(R.string.gest2_shots, Icons.Rounded.Screenshot, R.string.menu_shots_text) { onOpen(Routes.SCREENSHOTS) }
        SpecPage("recording", Icons.Rounded.PlayCircle, onOpen)
    },
)

// --- Apps and this phone ----------------------------------------------------------------------

/** How many apps have rules of their own; null while that is being counted. */
@Composable
private fun appsWithRules(context: Context): Int? = loadFresh {
    val apps = AppRules.cached ?: AppRules.loadApps(context)
    val rules = AppRules.load(context, apps)
    apps.count { rules.count(it) > 0 }
}

@Composable
private fun appParts(context: Context, onOpen: (String) -> Unit): List<Part> = listOf(
    Part(null, "persist.sys.zeroone.allow_downgrade") {
        val rules = appsWithRules(context)
        val dual = loadFresh { AxDualAppsManager.getInstance().queryAllowPackages().size }
        val sidebar = remember(context) {
            Intent().setComponent(
                ComponentName(
                    "com.libremobileos.sidebar",
                    "com.libremobileos.sidebar.ui.sidebar.SidebarSettingsActivity",
                ),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).orNull(context)
        }
        SettingRow(R.string.rules_title, Icons.Rounded.Rule, R.string.priv2_rules_sub, rules?.let { appCount(it) }) {
            onOpen(Routes.appRules())
        }
        SettingRow(R.string.dual_apps_title, Icons.Rounded.CopyAll, R.string.dual_apps_summary, dual?.let { appCount(it) }) {
            onOpen(Routes.DUAL_APPS)
        }
        if (sidebar != null) {
            SettingRow(R.string.sidebar_title, Icons.Rounded.ViewSidebar, R.string.sidebar_summary) { open(context, sidebar) }
        }
        SettingRow(R.string.app_spoof_title, Icons.Rounded.Memory, R.string.app_spoof_summary) { onOpen(Routes.APP_SPOOF) }
        if (remember { HubSettings.revancedInstalled() }) {
            val revanced = rememberFresh { HubSettings.revancedEnabled() }
            SettingRow(R.string.revanced_title, Icons.Rounded.PlayCircle, R.string.revanced_home_summary, onOff(revanced)) {
                onOpen(Routes.REVANCED)
            }
        }
        SpecSwitch("persist.sys.zeroone.allow_downgrade", Icons.Rounded.History)
    },
)

private class IntegrityState(context: Context) {
    val on = HubSettings.propSwitch(HubSettings.PROP_PI_SPOOF)
    val keybox = Integrity.storedKeybox(context.contentResolver) != null

    @Composable
    fun name(): String = if (on && keybox) stringResource(R.string.hub_integrity_active) else onOff(on)
}

@Composable
private fun privacyParts(context: Context, onOpen: (String) -> Unit): List<Part> = listOf(
    Part(R.string.menu_part_guard) {
        val integrity = rememberFresh { IntegrityState(context) }
        val cloax = remember(context) {
            runCatching { context.packageManager.getLaunchIntentForPackage("com.android.axion.sandbox") }.getOrNull()
                ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val block by remember { AdBlock.state(context) }.collectAsState()
        val blocking = block?.on == true
        val adTitle = stringResource(R.string.ab_title)
        SettingRow(R.string.integrity_title, Icons.Rounded.VerifiedUser, R.string.hub_integrity_text, integrity.name()) {
            onOpen(Routes.INTEGRITY)
        }
        if (cloax != null) {
            SettingRow(R.string.cloax_title, Icons.Rounded.LockPerson, R.string.cloax_summary) { open(context, cloax) }
        }
        ZeroOneSwitchRow(
            title = adTitle,
            summary = stringResource(R.string.ab_home_summary),
            icon = Icons.Rounded.Shield,
            checked = blocking,
            onCheckedChange = rememberUndoable(blocking, { switchText(adTitle, it) }) { AdBlock.setOn(context, it) },
            onOpen = { onOpen(Routes.AD_BLOCK) },
        )
        SettingRow(R.string.pradar_title, Icons.Rounded.Radar, R.string.pradar_home_summary) { onOpen(Routes.PRIVACY_RADAR) }
    },
    Part(R.string.menu_part_clips, "window_ignore_secure", "hide_screen_capture_status") {
        SettingRow(R.string.clip_hist_title, Icons.Rounded.ContentPaste, R.string.clip_hist_home_summary) {
            onOpen(Routes.CLIPBOARD_HISTORY)
        }
        SettingRow(
            R.string.menu_clip_clear, Icons.Rounded.CleaningServices, R.string.menu_clip_clear_text,
            clipboardClearName(context) ?: onOff(false),
        ) { onOpen(Routes.CLIPBOARD_GUARD) }
        val links = rememberFresh { specOn(context, "link_cleaner_enabled") }
        SpecPage("link_cleaner", Icons.Rounded.CleaningServices, onOpen, onOff(links))
        SpecSwitch("window_ignore_secure", Icons.Rounded.Screenshot)
        SpecSwitch("hide_screen_capture_status", Icons.Rounded.VisibilityOff)
    },
)

@Composable
private fun phoneParts(context: Context, onOpen: (String) -> Unit): List<Part> = listOf(
    Part(null) {
        val version = remember { SystemProperties.get("ro.zeroone.version").ifBlank { Build.VERSION.RELEASE } }
        SettingRow(R.string.care2_storage, Icons.Rounded.Storage, R.string.menu_storage_text) { onOpen(Routes.STORAGE) }
        SettingRow(R.string.profile_backup_title, Icons.Rounded.Backup, R.string.profile_backup_home_summary) {
            onOpen(Routes.PROFILE_BACKUP)
        }
        SettingRow(R.string.care2_restart, Icons.Rounded.RestartAlt, null, weeklyRestartName(context)) {
            onOpen(Routes.WEEKLY_RESTART)
        }
        if (remember { RootSwitch.available() }) {
            val root = rememberFresh { RootSwitch.now().started == RootSwitch.ON }
            SettingRow(R.string.root_title, Icons.Rounded.Key, R.string.hub_root_text, onOff(root)) { onOpen(Routes.ROOT) }
        }
        SettingRow(R.string.home_about_changelog_title, Icons.Rounded.Info, null, version) { onOpen(Routes.ABOUT) }
    },
)

// --- Looking for something else? --------------------------------------------------------------

/** A setting that some look for on this page and that is on another one. */
private class Link(@StringRes val title: Int, val route: String)

private val BATTERY_ICON = Link(R.string.bat2_title, Routes.BATTERY_ICON_STYLE)
private val CHARGING = Link(R.string.f_charging_animation_title, Routes.CHARGING_ANIMATION)
private val SOUNDS_OF_LOCK = Link(R.string.menu_lock_sounds, Routes.LOCK_SOUNDS)
private val STEPS = Link(R.string.snd2_steps, Routes.VOLUME_STEPS)
private val BOOT = Link(R.string.bootanim_title, Routes.BOOT_ANIMATION)
private val APP_LOCK = Link(R.string.cloax_title, Routes.subject(Subject.PRIVACY))
private val CURVE = Link(R.string.abc_title, Routes.AUTO_BRIGHTNESS_CURVE)

private val ALSO: Map<Subject, List<Link>> = mapOf(
    Subject.BATTERY to listOf(
        BATTERY_ICON, CHARGING,
        Link(R.string.f_low_power_rr_switch_title, Routes.subject(Subject.DISPLAY, "low_power_rr_switch")),
    ),
    Subject.SOUND to listOf(
        Link(R.string.vol_style_title, Routes.VOLUME_PANEL_STYLE), SOUNDS_OF_LOCK,
        Link(R.string.menu_also_fp_vibration, Routes.feature("unlock")),
    ),
    Subject.DISPLAY to listOf(
        Link(R.string.disp2_aod, Routes.ALWAYS_ON),
        Link(R.string.menu_also_slider, Routes.QS_SLIDERS),
        Link(R.string.menu_also_refresh, Routes.appRules("display")),
    ),
    Subject.NETWORK to listOf(
        Link(R.string.menu_also_speed, Routes.NETWORK_SPEED),
        Link(R.string.menu_also_push, Routes.subject(Subject.NOTIFICATIONS, "zeroone_push_keepalive")),
        Link(R.string.ab_title, Routes.AD_BLOCK),
    ),
    Subject.LOCK to listOf(
        Link(R.string.menu_also_screen_off, Routes.ANIM_SCREEN_OFF), APP_LOCK, SOUNDS_OF_LOCK,
    ),
    Subject.BAR to listOf(
        Link(R.string.menu_also_hide_bar, Routes.subject(Subject.LOCK, "hide_lockscreen_status_bar")),
        Link(R.string.gest2_dt2s, Routes.subject(Subject.GESTURES, "double_tap_sleep_gesture")),
    ),
    Subject.THEME to listOf(
        BATTERY_ICON,
        Link(R.string.menu_also_bar_icons, Routes.subject(Subject.BAR)),
        Link(R.string.f_gradients_title, Routes.feature("gradients")),
    ),
    Subject.NOTIFICATIONS to listOf(
        Link(R.string.colored_notif_icons_title, Routes.subject(Subject.BAR)),
        Link(R.string.di_nav_title, Routes.DYNAMIC_ISLAND_STYLE),
    ),
    Subject.SHADE to listOf(Link(R.string.menu_also_locked_qs, Routes.feature("locked")), CURVE, STEPS),
    Subject.MOTION to listOf(
        CHARGING, Link(R.string.menu_also_fp_animation, Routes.feature("unlock")), BOOT,
    ),
    Subject.GESTURES to listOf(
        STEPS, Link(R.string.pmenu_title, Routes.POWER_MENU),
        Link(R.string.menu_also_power_off, Routes.feature("locked")),
    ),
    Subject.APPS to listOf(
        Link(R.string.menu_freeze, Routes.ZERO_FREEZE), APP_LOCK,
        Link(R.string.sys2_profile_apps, Routes.PERF_APPS),
    ),
    Subject.PRIVACY to listOf(
        Link(R.string.menu_also_usb, Routes.feature("locked")),
        Link(R.string.f_lockscreen_scramble_pin_title, Routes.feature("unlock")),
        Link(R.string.sec2_dns, Routes.PRIVATE_DNS),
    ),
    Subject.PHONE to listOf(Link(R.string.sys2_profile, Routes.PERF_PROFILES), BOOT),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Also(links: List<Link>, onOpen: (String) -> Unit) {
    val context = LocalContext.current
    val engine = remember(context) { ZeroEngineGames.launchIntent(context) }
    Column {
        SectionTitle(stringResource(R.string.menu_also))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            var addedEngine = false
            links.forEach { link ->
                if (engine != null && (link.route == Routes.PERF_PROFILES || link.route == Routes.PERF_APPS)) {
                    if (!addedEngine) {
                        addedEngine = true
                        ZeroOneActionChip(label = stringResource(R.string.menu_zeroengine_title)) {
                            runCatching { context.startActivity(engine) }
                        }
                    }
                } else {
                    ZeroOneActionChip(label = stringResource(link.title)) { onOpen(link.route) }
                }
            }
        }
    }
}
