/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.data

import android.app.ActivityManager
import android.content.ContentResolver
import android.content.Context
import android.os.SystemProperties
import android.provider.Settings
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "ZeroOneHub"

/** What ZeroOne Hub reads and writes: system properties and settings the framework acts on. */
object HubSettings {

    // --- Boot animation --------------------------------------------------------------------
    // bootanimation (frameworks/base cmds/bootanimation) plays
    // /product/media/bootanimation-<style>[-dark].zip for these properties; sepolicy lets
    // system_app set both (zeroone_bootanim_prop).
    const val PROP_BOOTANIM_STYLE = "persist.bootanim.zeroone.style"
    const val PROP_BOOTANIM_THEME = "persist.bootanim.zeroone.theme"
    const val BOOTANIM_DEFAULT = "default"
    const val BOOTANIM_THEME_AUTO = "auto"
    const val BOOTANIM_THEME_DARK = "dark"
    const val BOOTANIM_THEME_LIGHT = "light"

    fun bootAnimationStyle(): String =
        SystemProperties.get(PROP_BOOTANIM_STYLE, BOOTANIM_DEFAULT).ifEmpty { BOOTANIM_DEFAULT }

    fun bootAnimationTheme(): String =
        when (SystemProperties.get(PROP_BOOTANIM_THEME, BOOTANIM_THEME_AUTO)) {
            BOOTANIM_THEME_DARK -> BOOTANIM_THEME_DARK
            BOOTANIM_THEME_LIGHT -> BOOTANIM_THEME_LIGHT
            else -> BOOTANIM_THEME_AUTO
        }

    /** Whether the style's animation is in this build (the default always is). */
    fun bootAnimationInstalled(style: String): Boolean =
        style == BOOTANIM_DEFAULT || File("/product/media/bootanimation-$style.zip").exists()

    fun setBootAnimationStyle(style: String): Boolean =
        runCatching { SystemProperties.set(PROP_BOOTANIM_STYLE, style) }
            .onFailure { Log.e(TAG, "Cannot set $PROP_BOOTANIM_STYLE", it) }
            .isSuccess && bootAnimationStyle() == style

    fun setBootAnimationTheme(theme: String): Boolean {
        val normalized = when (theme) {
            BOOTANIM_THEME_DARK, BOOTANIM_THEME_LIGHT -> theme
            else -> BOOTANIM_THEME_AUTO
        }
        return runCatching { SystemProperties.set(PROP_BOOTANIM_THEME, normalized) }
            .onFailure { Log.e(TAG, "Cannot set $PROP_BOOTANIM_THEME", it) }
            .isSuccess && bootAnimationTheme() == normalized
    }

    // --- Play Integrity (PropImitationHooks) ------------------------------------------------
    // PropImitationHooks reads both with default true.
    const val PROP_PI_SPOOF = "persist.sys.pihooks.pi"
    const val PROP_GPHOTOS_SPOOF = "persist.sys.pihooks.gphotos"

    fun propSwitch(prop: String): Boolean = SystemProperties.getBoolean(prop, true)

    fun setPropSwitch(context: Context, prop: String, on: Boolean): Boolean {
        val ok = runCatching { SystemProperties.set(prop, on.toString()) }
            .onFailure { Log.e(TAG, "Cannot set $prop", it) }
            .isSuccess
        if (ok) {
            if (prop == PROP_GPHOTOS_SPOOF) {
                forceStop(context, "com.google.android.apps.photos")
            } else {
                restartPlayServices(context, keybox = false)
            }
        }
        return ok
    }

    // Settings.Secure keys of PropImitationHooks / KeyboxImitationHooks (frameworks/base).
    // Written as strings with the same timestamp format the framework's DerpFest-era UI used.
    private const val PIF_DATA = "pif_data"
    private const val PIF_DATA_TIMESTAMP = "pif_data_timestamp"
    private const val KEYBOX_DATA = "keybox_data"
    private const val KEYBOX_DATA_TIMESTAMP = "keybox_data_timestamp"

    data class StoredData(val present: Boolean, val timestamp: String?)

    fun pifData(cr: ContentResolver) = stored(cr, PIF_DATA, PIF_DATA_TIMESTAMP)

    fun keyboxData(cr: ContentResolver) = stored(cr, KEYBOX_DATA, KEYBOX_DATA_TIMESTAMP)

    private fun stored(cr: ContentResolver, key: String, timestampKey: String): StoredData {
        val value = Settings.Secure.getString(cr, key)
        return StoredData(!value.isNullOrBlank(), Settings.Secure.getString(cr, timestampKey))
    }

    /** Stores a fingerprint JSON; false when the framework would use nothing of it. */
    fun storePif(context: Context, json: String): Boolean {
        if (Integrity.parsePif(json) == null) return false
        put(context.contentResolver, PIF_DATA, json.trim(), PIF_DATA_TIMESTAMP)
        restartPlayServices(context, keybox = false)
        return true
    }

    fun clearPif(context: Context) {
        put(context.contentResolver, PIF_DATA, null, PIF_DATA_TIMESTAMP)
        restartPlayServices(context, keybox = false)
    }

    /** Stores a keybox XML the framework accepts; otherwise returns why it would not. */
    fun storeKeybox(context: Context, xml: String): Integrity.KeyboxParse {
        val result = Integrity.parseKeybox(xml)
        if (result is Integrity.KeyboxParse.Ok) {
            put(context.contentResolver, KEYBOX_DATA, xml, KEYBOX_DATA_TIMESTAMP)
            restartPlayServices(context, keybox = true)
        }
        return result
    }

    fun clearKeybox(context: Context) {
        put(context.contentResolver, KEYBOX_DATA, null, KEYBOX_DATA_TIMESTAMP)
        restartPlayServices(context, keybox = true)
    }

    private fun put(cr: ContentResolver, key: String, value: String?, timestampKey: String) {
        Settings.Secure.putString(cr, key, value)
        val stamp = value?.let {
            SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
        }
        Settings.Secure.putString(cr, timestampKey, stamp)
    }

    /** Google Play services and the Play Store read the data when they start. */
    fun restartPlayServices(context: Context, keybox: Boolean) {
        forceStop(context, "com.google.android.gms")
        forceStop(context, "com.android.vending")
        if (keybox) forceStop(context, "com.google.android.rkpdapp")
    }

    private fun forceStop(context: Context, pkg: String) {
        runCatching { context.getSystemService(ActivityManager::class.java).forceStopPackage(pkg) }
            .onFailure { Log.e(TAG, "Cannot stop $pkg", it) }
    }

    // --- System animations -----------------------------------------------------------------
    // WMShell's DefaultTransitionHandler reads Settings.System.SYSTEM_ANIMATION_PRESET,
    // and Android's WindowManager/Animator scale lives in Settings.Global.
    private const val SYSTEM_ANIMATION_PRESET = "system_animation_preset"
    const val PRESET_DEFAULT = "default"

    fun animationPreset(cr: ContentResolver): String =
        Settings.System.getString(cr, SYSTEM_ANIMATION_PRESET).orEmpty().ifEmpty { PRESET_DEFAULT }

    fun setAnimationPreset(cr: ContentResolver, preset: String): Boolean =
        Settings.System.putString(cr, SYSTEM_ANIMATION_PRESET, preset)

    fun animationScale(cr: ContentResolver): Float = runCatching {
        Settings.Global.getFloat(cr, Settings.Global.ANIMATOR_DURATION_SCALE, 1.0f)
    }.getOrDefault(1.0f).coerceIn(0f, 2.0f)

    fun setAnimationScale(cr: ContentResolver, scale: Float): Boolean {
        val clamped = scale.coerceIn(0f, 2.0f)
        val ok1 = Settings.Global.putFloat(cr, Settings.Global.WINDOW_ANIMATION_SCALE, clamped)
        val ok2 = Settings.Global.putFloat(cr, Settings.Global.TRANSITION_ANIMATION_SCALE, clamped)
        val ok3 = Settings.Global.putFloat(cr, Settings.Global.ANIMATOR_DURATION_SCALE, clamped)
        return ok1 && ok2 && ok3
    }

    // --- Dark theme ------------------------------------------------------------------------
    // As Settings' dark theme switch: UiModeManager.setNightModeActivated (MODIFY_DAY_NIGHT_MODE,
    // which the system uid holds). Battery saver forces dark, so the switch is locked then.

    fun darkTheme(context: Context): Boolean =
        context.resources.configuration.uiMode and
            android.content.res.Configuration.UI_MODE_NIGHT_MASK ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES

    fun batterySaver(context: Context): Boolean =
        context.getSystemService(android.os.PowerManager::class.java).isPowerSaveMode

    fun setDarkTheme(context: Context, on: Boolean): Boolean =
        runCatching { context.getSystemService(android.app.UiModeManager::class.java).setNightModeActivated(on) }
            .onFailure { Log.e(TAG, "Cannot change the dark theme", it) }
            .getOrDefault(false)

    // --- About ------------------------------------------------------------------------------
    /** The full build name, e.g. ZeroOne-20261130-onyx-UNOFFICIAL. */
    fun buildVersion(): String =
        SystemProperties.get("ro.zeroone.build.version").ifEmpty { SystemProperties.get("ro.lineage.version") }

    /**
     * ZeroOne is a rolling release: the Android version with no minor numbers, told apart by the
     * build date. "17 · <build date>", as About phone shows it.
     */
    fun displayVersion(context: Context): String {
        val name = SystemProperties.get("ro.zeroone.version").ifEmpty { android.os.Build.VERSION.RELEASE }
        val utc = SystemProperties.getLong("ro.build.date.utc", 0L)
        if (utc <= 0L) return name
        val date = java.text.DateFormat.getDateInstance(java.text.DateFormat.LONG).format(Date(utc * 1000))
        return "$name · $date"
    }

    /** The build date as the OTA changelog names builds, yyyy-MM-dd (UTC), or null. */
    fun buildDate(): String? {
        val utc = SystemProperties.getLong("ro.build.date.utc", 0L)
        if (utc <= 0L) return null
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }.format(Date(utc * 1000))
    }

    fun device(): String = SystemProperties.get("ro.zeroone.device").ifEmpty { android.os.Build.DEVICE }
}
