/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.data

import android.Manifest
import android.app.AppOpsManager
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.hardware.display.DisplayManager
import android.net.NetworkPolicyManager
import android.os.Process
import android.provider.Settings
import android.view.Display
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import java.util.TreeSet
import kotlin.math.roundToInt

internal const val KEY_APP_REFRESH_RATES = "zeroone_app_refresh_rates"
internal const val KEY_APP_AUTO_ROTATE = "zeroone_app_auto_rotate"
internal const val KEY_APP_KEEP_SCREEN_ON = "zeroone_app_keep_screen_on"
internal const val KEY_APP_READING_MODES = "zeroone_app_reading_modes"
internal const val KEY_NOTIF_COOLDOWN_EXEMPT = "zeroone_notif_cooldown_exempt"
internal const val KEY_FREEZE_PACKAGES = "zeroone_zerofreeze_packages"

/**
 * Everything the Hub can set for one app, in one place. Each rule stays in the setting (or app op,
 * or network policy) the framework already reads; this only gathers them per app. Every write reads
 * the setting again first, so a change made elsewhere is not lost.
 */
object AppRules {
    private const val KEY_ORIENTATION = "zeroone_app_orientation_config"
    private const val KEY_CUTOUT = "zeroone_app_cutout_packages"
    private const val KEY_SCALE = "zeroone_app_dpi_config"
    private const val KEY_VPN_BYPASS = "zeroone_vpn_bypass_packages"
    private const val KEY_SENSORS = "zeroone_sensor_block_packages"
    private const val KEY_RECENTS = "zeroone_recents_hide_packages"
    private const val KEY_INCOGNITO_IME = "zeroone_incognito_ime_packages"
    private const val KEY_EMPTY_DATA = "zeroone_fake_empty_packages"

    const val NET_ALL = NetworkPolicyManager.POLICY_REJECT_ALL
    const val NET_WIFI = NetworkPolicyManager.POLICY_REJECT_WIFI
    const val NET_DATA = NetworkPolicyManager.POLICY_REJECT_CELLULAR
    const val NET_BACKGROUND = NetworkPolicyManager.POLICY_REJECT_METERED_BACKGROUND
    private const val NET_MASK = NET_ALL or NET_WIFI or NET_DATA or NET_BACKGROUND

    enum class Group { DISPLAY, NETWORK, PRIVACY, BATTERY, NOTIFICATIONS }

    /** Rules that are simply on or off for a package, and the setting each list is in. */
    enum class Flag(val key: String, val group: Group) {
        AUTO_ROTATE(KEY_APP_AUTO_ROTATE, Group.DISPLAY),
        KEEP_AWAKE(KEY_APP_KEEP_SCREEN_ON, Group.DISPLAY),
        FILL_CUTOUT(KEY_CUTOUT, Group.DISPLAY),
        SKIP_VPN(KEY_VPN_BYPASS, Group.NETWORK),
        BLOCK_SENSORS(KEY_SENSORS, Group.PRIVACY),
        HIDE_RECENTS(KEY_RECENTS, Group.PRIVACY),
        PRIVATE_KEYBOARD(KEY_INCOGNITO_IME, Group.PRIVACY),
        EMPTY_DATA(KEY_EMPTY_DATA, Group.PRIVACY),
        FREEZE(KEY_FREEZE_PACKAGES, Group.BATTERY),
        ALWAYS_ALERT(KEY_NOTIF_COOLDOWN_EXEMPT, Group.NOTIFICATIONS),
    }

    @Immutable
    data class App(
        val packageName: String,
        val label: String,
        val uid: Int,
        val icon: ImageBitmap?,
        /** Whether network rules can apply: a normal app that asks for the internet. */
        val network: Boolean,
        /** Parts of the system itself: no network, privacy or battery rules for them. */
        val core: Boolean,
        /** Comes with the system and was never updated: ZeroFreeze leaves those running. */
        val preinstalled: Boolean,
        /** Comes with the system, updated or not. */
        val system: Boolean,
    )

    @Immutable
    data class Rules(
        val flags: Map<Flag, Set<String>> = emptyMap(),
        val refreshRates: Map<String, Int> = emptyMap(),
        /** 1 portrait, 2 landscape. */
        val orientation: Map<String, Int> = emptyMap(),
        /** 1 grayscale, 2 sepia. */
        val reading: Map<String, Int> = emptyMap(),
        /** App size and text size, in percent. */
        val scale: Map<String, Pair<Int, Int>> = emptyMap(),
        /** Network policy flags by uid. */
        val network: Map<Int, Int> = emptyMap(),
        val clipboardBlocked: Set<String> = emptySet(),
        val autostartBlocked: Set<String> = emptySet(),
    ) {
        fun has(flag: Flag, pkg: String) = pkg in flags[flag].orEmpty()

        fun net(app: App) = (network[app.uid] ?: 0) and NET_MASK

        fun count(app: App, group: Group): Int {
            val pkg = app.packageName
            val flagged = Flag.entries.count { it.group == group && has(it, pkg) }
            return flagged + when (group) {
                Group.DISPLAY -> {
                    val scaled = scale[pkg]
                    listOf(
                        pkg in refreshRates,
                        pkg in orientation,
                        pkg in reading,
                        scaled != null && scaled.first != 100,
                        scaled != null && scaled.second != 100,
                    ).count { it }
                }
                Group.NETWORK -> net(app).let { p -> if (p and NET_ALL != 0) 1 else Integer.bitCount(p) }
                Group.PRIVACY -> if (pkg in clipboardBlocked) 1 else 0
                Group.BATTERY -> if (pkg in autostartBlocked) 1 else 0
                Group.NOTIFICATIONS -> 0
            }
        }

        fun count(app: App) = Group.entries.sumOf { count(app, it) }
    }

    private val CORE = setOf(
        "android",
        "com.android.systemui",
        "com.android.settings",
        "com.android.launcher3",
        "com.android.phone",
    )

    /** The apps found last time, shown while the list is read again. */
    @Volatile
    var cached: List<App>? = null
        private set

    /** Installed apps and system apps with a launcher icon, by name. Slow: not on the main thread. */
    fun loadApps(context: Context): List<App> {
        val pm = context.packageManager
        val launchable = runCatching {
            pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
                .mapNotNullTo(HashSet()) { it.activityInfo?.packageName }
        }.getOrDefault(HashSet())
        val installed = runCatching {
            pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0L))
        }.getOrDefault(emptyList())
        return installed
            .filter { it.packageName in launchable || (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 }
            .map { loadApp(pm, it) }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
            .also { cached = it }
    }

    fun loadApp(context: Context, pkg: String): App? =
        cached?.firstOrNull { it.packageName == pkg } ?: runCatching {
            val pm = context.packageManager
            loadApp(pm, pm.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0L)))
        }.getOrNull()

    private fun loadApp(pm: PackageManager, ai: ApplicationInfo): App {
        val pkg = ai.packageName
        val normalUid = ai.uid >= Process.FIRST_APPLICATION_UID
        val core = pkg in CORE || !normalUid
        return App(
            packageName = pkg,
            label = runCatching { pm.getApplicationLabel(ai).toString() }.getOrDefault(pkg),
            uid = ai.uid,
            icon = runCatching { pm.getApplicationIcon(ai).toBitmap(96, 96).asImageBitmap() }.getOrNull(),
            network = !core &&
                pm.checkPermission(Manifest.permission.INTERNET, pkg) == PackageManager.PERMISSION_GRANTED,
            core = core,
            preinstalled = (ai.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                (ai.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0,
            system = (ai.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
        )
    }

    /** The rules of [apps]. Asks app ops and the network policy, so not on the main thread. */
    fun load(context: Context, apps: List<App>): Rules {
        val npm = NetworkPolicyManager.from(context)
        val ops = context.getSystemService(AppOpsManager::class.java)
        val own = apps.filter { !it.core }
        return Rules(
            flags = Flag.entries.associateWith { readSet(context, it.key) },
            refreshRates = readMap(context, KEY_APP_REFRESH_RATES, '=') { it.toFloatOrNull()?.roundToInt()?.takeIf { hz -> hz > 0 } },
            orientation = readMap(context, KEY_ORIENTATION, ':') { it.toIntOrNull()?.takeIf { o -> o in 1..2 } },
            reading = readMap(context, KEY_APP_READING_MODES, '=') { it.toIntOrNull()?.takeIf { m -> m in 1..2 } },
            scale = readScale(context),
            network = apps.filter { it.network }.map { it.uid }.distinct()
                .associateWith { runCatching { npm.getUidPolicy(it) }.getOrDefault(0) }
                .filterValues { it and NET_MASK != 0 },
            clipboardBlocked = own.filter {
                val mode = runCatching {
                    ops?.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_READ_CLIPBOARD, it.uid, it.packageName)
                }.getOrNull()
                mode == AppOpsManager.MODE_IGNORED || mode == AppOpsManager.MODE_ERRORED
            }.mapTo(HashSet()) { it.packageName },
            autostartBlocked = own.filter { AutoStartStore.isBackgroundRestricted(context, it.uid, it.packageName) }
                .mapTo(HashSet()) { it.packageName },
        )
    }

    // --- Changes: each writes one rule and returns the rules with it ----------------------------

    fun setFlag(context: Context, rules: Rules, flag: Flag, pkg: String, on: Boolean): Rules {
        val now = readSet(context, flag.key)
        val next = if (on) now + pkg else now - pkg
        if (next != now) writeSysString(context, flag.key, next.sorted().joinToString(","))
        return rules.copy(flags = rules.flags + (flag to next))
    }

    /** [hz] 0 lets the display choose. */
    fun setRefreshRate(context: Context, rules: Rules, pkg: String, hz: Int): Rules {
        val now = readMap(context, KEY_APP_REFRESH_RATES, '=') { it.toFloatOrNull()?.roundToInt()?.takeIf { r -> r > 0 } }
        val next = if (hz > 0) now + (pkg to hz) else now - pkg
        writeMap(context, KEY_APP_REFRESH_RATES, '=', next)
        return rules.copy(refreshRates = next)
    }

    fun setOrientation(context: Context, rules: Rules, pkg: String, mode: Int): Rules {
        val now = readMap(context, KEY_ORIENTATION, ':') { it.toIntOrNull()?.takeIf { o -> o in 1..2 } }
        val next = if (mode in 1..2) now + (pkg to mode) else now - pkg
        writeMap(context, KEY_ORIENTATION, ':', next)
        return rules.copy(orientation = next)
    }

    fun setReading(context: Context, rules: Rules, pkg: String, mode: Int): Rules {
        val now = readMap(context, KEY_APP_READING_MODES, '=') { it.toIntOrNull()?.takeIf { m -> m in 1..2 } }
        val next = if (mode in 1..2) now + (pkg to mode) else now - pkg
        writeMap(context, KEY_APP_READING_MODES, '=', next)
        return rules.copy(reading = next)
    }

    fun setScale(context: Context, rules: Rules, pkg: String, app: Int, text: Int): Rules {
        val now = readScale(context)
        val next = if (app == 100 && text == 100) now - pkg else now + (pkg to (app to text))
        writeSysString(
            context,
            KEY_SCALE,
            next.entries.joinToString(",") { "${it.key}:${it.value.first}:${it.value.second}" },
        )
        return rules.copy(scale = next)
    }

    fun setNetwork(context: Context, rules: Rules, app: App, flag: Int, blocked: Boolean): Rules {
        val npm = NetworkPolicyManager.from(context)
        runCatching {
            if (blocked) npm.addUidPolicy(app.uid, flag) else npm.removeUidPolicy(app.uid, flag)
        }
        val now = runCatching { npm.getUidPolicy(app.uid) }.getOrDefault(rules.network[app.uid] ?: 0)
        return rules.copy(network = rules.network + (app.uid to now))
    }

    fun setClipboard(context: Context, rules: Rules, app: App, blocked: Boolean): Rules {
        val mode = if (blocked) AppOpsManager.MODE_IGNORED else AppOpsManager.MODE_ALLOWED
        val done = runCatching {
            context.getSystemService(AppOpsManager::class.java)
                ?.setMode(AppOpsManager.OP_READ_CLIPBOARD, app.uid, app.packageName, mode)
        }.isSuccess
        if (!done) return rules
        val set = rules.clipboardBlocked
        return rules.copy(clipboardBlocked = if (blocked) set + app.packageName else set - app.packageName)
    }

    fun setAutostart(context: Context, rules: Rules, app: App, blocked: Boolean): Rules {
        AutoStartStore.setBackgroundRestricted(context, app.uid, app.packageName, blocked)
        val set = rules.autostartBlocked
        return rules.copy(autostartBlocked = if (blocked) set + app.packageName else set - app.packageName)
    }

    /** Takes away [app]'s rules, all of them or only those of [group]. */
    fun clear(context: Context, rules: Rules, app: App, group: Group? = null): Rules {
        val pkg = app.packageName
        var r = rules
        fun covers(g: Group) = group == null || group == g
        Flag.entries.filter { covers(it.group) && r.has(it, pkg) }.forEach { r = setFlag(context, r, it, pkg, false) }
        if (covers(Group.DISPLAY)) {
            if (pkg in r.refreshRates) r = setRefreshRate(context, r, pkg, 0)
            if (pkg in r.orientation) r = setOrientation(context, r, pkg, 0)
            if (pkg in r.reading) r = setReading(context, r, pkg, 0)
            if (pkg in r.scale) r = setScale(context, r, pkg, 100, 100)
        }
        if (covers(Group.NETWORK) && r.net(app) != 0) r = setNetwork(context, r, app, r.net(app), false)
        if (covers(Group.PRIVACY) && pkg in r.clipboardBlocked) r = setClipboard(context, r, app, false)
        if (covers(Group.BATTERY) && pkg in r.autostartBlocked) r = setAutostart(context, r, app, false)
        return r
    }

    // --- The display's refresh rates ------------------------------------------------------------

    fun supportedRefreshRates(context: Context): List<Int> {
        val display = runCatching {
            context.getSystemService(DisplayManager::class.java)?.getDisplay(Display.DEFAULT_DISPLAY)
        }.getOrNull()
        val rates = TreeSet<Int>()
        display?.supportedModes?.forEach { mode ->
            mode.refreshRate.roundToInt().takeIf { it > 0 }?.let(rates::add)
        }
        return rates.toList()
    }

    /** The display is held at one rate in Settings, so a rate per app cannot do anything. */
    fun refreshRateLocked(cr: ContentResolver): Boolean {
        fun rate(key: String) = runCatching { Settings.System.getFloat(cr, key, 0f) }.getOrDefault(0f)
        val min = rate(Settings.System.MIN_REFRESH_RATE)
        return min > 0f && min.isFinite() && min == rate(Settings.System.PEAK_REFRESH_RATE)
    }

    fun unlockRefreshRate(cr: ContentResolver, rates: List<Int>) {
        if (rates.isEmpty()) return
        runCatching {
            Settings.System.putFloat(cr, Settings.System.MIN_REFRESH_RATE, rates.first().toFloat())
            Settings.System.putFloat(cr, Settings.System.PEAK_REFRESH_RATE, rates.last().toFloat())
        }
    }

    // --- Formats --------------------------------------------------------------------------------

    private fun readSet(context: Context, key: String): Set<String> =
        readSysString(context, key).split(",").map { it.trim() }.filterTo(LinkedHashSet()) { it.isNotEmpty() }

    private fun readMap(context: Context, key: String, sep: Char, value: (String) -> Int?): Map<String, Int> {
        val out = LinkedHashMap<String, Int>()
        readSysString(context, key).split(",").forEach { token ->
            val at = token.indexOf(sep)
            if (at <= 0) return@forEach
            val pkg = token.substring(0, at).trim()
            val v = value(token.substring(at + 1).trim())
            if (pkg.isNotEmpty() && v != null) out[pkg] = v
        }
        return out
    }

    private fun writeMap(context: Context, key: String, sep: Char, map: Map<String, Int>) =
        writeSysString(context, key, map.entries.joinToString(",") { "${it.key}$sep${it.value}" })

    private fun readScale(context: Context): Map<String, Pair<Int, Int>> {
        val out = LinkedHashMap<String, Pair<Int, Int>>()
        readSysString(context, KEY_SCALE).split(",").forEach { token ->
            val p = token.trim().split(":")
            if (p.size < 3 || p[0].isBlank()) return@forEach
            val app = p[1].toIntOrNull()?.coerceIn(75, 135) ?: 100
            val text = p[2].toIntOrNull()?.coerceIn(75, 135) ?: 100
            if (app != 100 || text != 100) out[p[0]] = app to text
        }
        return out
    }
}

/** ZeroEngine's game list: a game's speed is set there, not in the performance profiles. */
object ZeroEngineGames {
    const val PACKAGE = "com.fakhrads.zeroengine"

    /** "pkg=mode;pkg=mode", as GameRegistry in ZeroEngine writes it. */
    fun load(cr: ContentResolver): Set<String> {
        val raw = runCatching { Settings.System.getString(cr, Settings.System.GAMESPACE_GAME_LIST) }.getOrNull()
        return raw.orEmpty().split(";").map { it.substringBefore('=').trim() }.filterTo(HashSet()) { it.isNotEmpty() }
    }

    fun launchIntent(context: Context): Intent? =
        runCatching { context.packageManager.getLaunchIntentForPackage(PACKAGE) }.getOrNull()
}
