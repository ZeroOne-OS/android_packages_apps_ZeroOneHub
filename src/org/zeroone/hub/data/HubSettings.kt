/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.data

import android.app.ActivityManager
import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.os.SystemProperties
import android.provider.Settings
import android.util.Log
import androidx.annotation.StringRes
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipFile
import org.zeroone.hub.R

private const val TAG = "ZeroOneHub"

/** What ZeroOne Hub reads and writes: system properties and settings the framework acts on. */
object HubSettings {

    // --- Boot animation --------------------------------------------------------------------
    // bootanimation (frameworks/base cmds/bootanimation) plays
    // /product/media/bootanimation-<style>[-dark].zip (or /data/misc/zeroone_bootanim/bootanimation.zip
    // when style is "custom") for these properties; sepolicy lets system_app set both
    // (zeroone_bootanim_prop) and manage /data/misc/zeroone_bootanim (zeroone_bootanim_data_file).
    const val PROP_BOOTANIM_STYLE = "persist.bootanim.zeroone.style"
    const val PROP_BOOTANIM_THEME = "persist.bootanim.zeroone.theme"
    const val BOOTANIM_DEFAULT = "default"
    const val BOOTANIM_CUSTOM = "custom"
    const val BOOTANIM_THEME_AUTO = "auto"
    const val BOOTANIM_THEME_DARK = "dark"
    const val BOOTANIM_THEME_LIGHT = "light"

    private const val MAX_CUSTOM_BOOTANIM_BYTES = 150L * 1024L * 1024L
    val CUSTOM_BOOTANIM_DIR = File("/data/misc/zeroone_bootanim")
    val CUSTOM_BOOTANIM_FILE = File(CUSTOM_BOOTANIM_DIR, "bootanimation.zip")

    sealed class BootAnimImportResult {
        data class Ok(val width: Int, val height: Int, val fps: Int, val frameCount: Int) : BootAnimImportResult()
        data class Error(@StringRes val reasonRes: Int) : BootAnimImportResult()
    }

    fun bootAnimationStyle(): String =
        SystemProperties.get(PROP_BOOTANIM_STYLE, BOOTANIM_DEFAULT).ifEmpty { BOOTANIM_DEFAULT }

    fun bootAnimationTheme(): String =
        when (SystemProperties.get(PROP_BOOTANIM_THEME, BOOTANIM_THEME_AUTO)) {
            BOOTANIM_THEME_DARK -> BOOTANIM_THEME_DARK
            BOOTANIM_THEME_LIGHT -> BOOTANIM_THEME_LIGHT
            else -> BOOTANIM_THEME_AUTO
        }

    fun hasCustomBootAnimation(): Boolean =
        CUSTOM_BOOTANIM_FILE.isFile && CUSTOM_BOOTANIM_FILE.length() > 0L

    /** Whether the style's animation is available (the default always is). */
    fun bootAnimationInstalled(style: String): Boolean = when (style) {
        BOOTANIM_DEFAULT -> true
        BOOTANIM_CUSTOM -> hasCustomBootAnimation()
        else -> File("/product/media/bootanimation-$style.zip").exists()
    }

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

    /**
     * Validates a bootanimation.zip from another ROM and atomically installs it into
     * /data/misc/zeroone_bootanim/bootanimation.zip with world-readable (0644) permissions
     * so bootanim (uid graphics) can play it on the next boot.
     */
    fun importCustomBootAnimation(context: Context, uri: Uri): BootAnimImportResult {
        if (!CUSTOM_BOOTANIM_DIR.exists()) {
            CUSTOM_BOOTANIM_DIR.mkdirs()
        }
        CUSTOM_BOOTANIM_DIR.setReadable(true, false)
        CUSTOM_BOOTANIM_DIR.setExecutable(true, false)

        val tmpFile = File(CUSTOM_BOOTANIM_DIR, "bootanimation.zip.tmp")
        try {
            val input = context.contentResolver.openInputStream(uri)
                ?: return BootAnimImportResult.Error(R.string.bootanim_custom_read_failed)
            var total = 0L
            input.use { src ->
                FileOutputStream(tmpFile).use { dst ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = src.read(buf)
                        if (n < 0) break
                        total += n
                        if (total > MAX_CUSTOM_BOOTANIM_BYTES) {
                            tmpFile.delete()
                            return BootAnimImportResult.Error(R.string.bootanim_custom_too_large)
                        }
                        dst.write(buf, 0, n)
                    }
                    dst.fd.sync()
                }
            }
            if (total == 0L) {
                tmpFile.delete()
                return BootAnimImportResult.Error(R.string.bootanim_custom_invalid_zip)
            }

            // Validate archive structure, desc.txt header, part folders, and image frames.
            val (width, height, fps, frameCount) = ZipFile(tmpFile).use { zip ->
                val descEntry = zip.getEntry("desc.txt")
                    ?: return BootAnimImportResult.Error(R.string.bootanim_custom_missing_desc)
                        .also { tmpFile.delete() }
                val lines = zip.getInputStream(descEntry).bufferedReader()
                    .readLines()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() && !it.startsWith("#") }
                val header = lines.firstOrNull()?.split(Regex("\\s+")).orEmpty()
                val w = header.getOrNull(0)?.toIntOrNull() ?: 0
                val h = header.getOrNull(1)?.toIntOrNull() ?: 0
                val f = header.getOrNull(2)?.toIntOrNull() ?: 0
                if (w !in 64..4096 || h !in 64..4096 || f !in 1..120) {
                    tmpFile.delete()
                    return BootAnimImportResult.Error(R.string.bootanim_custom_invalid_desc)
                }
                val partFolders = lines.drop(1)
                    .map { it.split(Regex("\\s+")) }
                    .filter { it.size >= 4 && (it[0] == "p" || it[0] == "c") }
                    .map { it[3].trimEnd('/') }
                    .filter { it.isNotEmpty() && !it.contains("..") && !it.startsWith("/") }
                    .toSet()
                if (partFolders.isEmpty()) {
                    tmpFile.delete()
                    return BootAnimImportResult.Error(R.string.bootanim_custom_invalid_desc)
                }

                var frames = 0
                val entries = zip.entries()
                while (entries.hasMoreElements()) {
                    val name = entries.nextElement().name
                    if (name.contains("..") || name.startsWith("/")) {
                        tmpFile.delete()
                        return BootAnimImportResult.Error(R.string.bootanim_custom_invalid_zip)
                    }
                    val lower = name.lowercase(Locale.US)
                    val isImg = lower.endsWith(".png") || lower.endsWith(".jpg") ||
                        lower.endsWith(".jpeg") || lower.endsWith(".webp")
                    if (isImg && partFolders.any { folder -> name.startsWith("$folder/") }) {
                        frames++
                    }
                }
                if (frames == 0) {
                    tmpFile.delete()
                    return BootAnimImportResult.Error(R.string.bootanim_custom_no_frames)
                }
                intArrayOf(w, h, f, frames)
            }

            tmpFile.setReadable(true, false)
            if (CUSTOM_BOOTANIM_FILE.exists()) {
                CUSTOM_BOOTANIM_FILE.delete()
            }
            if (!tmpFile.renameTo(CUSTOM_BOOTANIM_FILE)) {
                tmpFile.delete()
                return BootAnimImportResult.Error(R.string.bootanim_custom_save_failed)
            }
            CUSTOM_BOOTANIM_FILE.setReadable(true, false)
            return BootAnimImportResult.Ok(width, height, fps, frameCount)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to import custom boot animation", e)
            tmpFile.delete()
            return BootAnimImportResult.Error(R.string.bootanim_custom_invalid_zip)
        }
    }

    fun removeCustomBootAnimation(): Boolean {
        File(CUSTOM_BOOTANIM_DIR, "bootanimation.zip.tmp").delete()
        val deleted = !CUSTOM_BOOTANIM_FILE.exists() || CUSTOM_BOOTANIM_FILE.delete()
        if (deleted && bootAnimationStyle() == BOOTANIM_CUSTOM) {
            setBootAnimationStyle(BOOTANIM_DEFAULT)
        }
        return deleted
    }

    // --- ReVanced (vendor/revanced rootless bind-mount) -------------------------------------
    const val PROP_REVANCED = "persist.sys.revan.mod"
    private val REVANCED_YT_APK = File("/product/etc/rv/YTPatched.apk")
    private val REVANCED_YTM_APK = File("/product/etc/rv/YTMusicPatched.apk")

    fun revancedYouTubeInstalled(): Boolean = REVANCED_YT_APK.isFile
    fun revancedMusicInstalled(): Boolean = REVANCED_YTM_APK.isFile
    fun revancedInstalled(): Boolean = revancedYouTubeInstalled() || revancedMusicInstalled()

    fun revancedEnabled(): Boolean = SystemProperties.getBoolean(PROP_REVANCED, true)

    fun setRevancedEnabled(enabled: Boolean): Boolean =
        runCatching { SystemProperties.set(PROP_REVANCED, if (enabled) "true" else "false") }
            .onFailure { Log.e(TAG, "Cannot set $PROP_REVANCED", it) }
            .isSuccess && revancedEnabled() == enabled

    // PackageInstallerService refuses YouTube/YT Music installs while this and ReVanced are on
    const val PROP_REVANCED_BLOCK_UPDATES = "persist.sys.revan.block_updates"

    fun revancedBlockUpdates(): Boolean = SystemProperties.getBoolean(PROP_REVANCED_BLOCK_UPDATES, true)

    fun setRevancedBlockUpdates(block: Boolean): Boolean =
        runCatching { SystemProperties.set(PROP_REVANCED_BLOCK_UPDATES, if (block) "true" else "false") }
            .onFailure { Log.e(TAG, "Cannot set $PROP_REVANCED_BLOCK_UPDATES", it) }
            .isSuccess && revancedBlockUpdates() == block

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
            runCatching { com.android.internal.util.VerifiedBootState.invalidateDerivedCache() }
            restartPlayServices(context, keybox = true)
        }
        return result
    }

    fun clearKeybox(context: Context) {
        put(context.contentResolver, KEYBOX_DATA, null, KEYBOX_DATA_TIMESTAMP)
        runCatching { com.android.internal.util.VerifiedBootState.invalidateDerivedCache() }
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

    // --- System animations & lock/unlock sounds --------------------------------------------
    // WMShell's DefaultTransitionHandler reads SYSTEM_ANIMATION_PRESET and the granular
    // ZEROONE_ANIM_* keys; ZeroOneScreenAnimator draws SCREEN_OFF/ON_ANIMATION;
    // AbsListView reads LISTVIEW_ANIMATION/INTERPOLATOR; KeyguardViewMediator live-reloads
    // Settings.Global.LOCK_SOUND and UNLOCK_SOUND.
    private const val SYSTEM_ANIMATION_PRESET = "system_animation_preset"
    private const val KEY_SCREEN_OFF_ANIMATION = "screen_off_animation"
    private const val LAST_SCREEN_OFF_ANIMATION = 22
    private const val KEY_SCREEN_ON_ANIMATION = "screen_on_animation"
    private const val KEY_APP_OPEN_ANIM = "zeroone_anim_app_open"
    private const val KEY_APP_CLOSE_ANIM = "zeroone_anim_app_close"
    private const val KEY_ACTIVITY_ANIM = "zeroone_anim_activity"
    private const val KEY_FULL_LAUNCHER_ANIMS = "zeroone_full_launcher_animations"
    private const val KEY_LISTVIEW_ANIM = "listview_animation"
    private const val KEY_LISTVIEW_INTERP = "listview_interpolator"
    const val PRESET_DEFAULT = "default"
    const val DEFAULT_LOCK_SOUND = "/product/media/audio/ui/Lock.ogg"
    const val DEFAULT_UNLOCK_SOUND = "/product/media/audio/ui/Unlock.ogg"

    data class SoundPreset(
        val key: String,
        val lockPath: String,
        val unlockPath: String,
    )

    val LOCK_SOUND_PRESETS = listOf(
        SoundPreset("default", DEFAULT_LOCK_SOUND, DEFAULT_UNLOCK_SOUND),
        SoundPreset("crystal", "/product/media/audio/ui/ZeroOne_Lock_Crystal.ogg", "/product/media/audio/ui/ZeroOne_Unlock_Crystal.ogg"),
        SoundPreset("water", "/product/media/audio/ui/ZeroOne_Lock_Water.ogg", "/product/media/audio/ui/ZeroOne_Unlock_Water.ogg"),
        SoundPreset("scifi", "/product/media/audio/ui/ZeroOne_Lock_SciFi.ogg", "/product/media/audio/ui/ZeroOne_Unlock_SciFi.ogg"),
        SoundPreset("mech", "/product/media/audio/ui/ZeroOne_Lock_Mech.ogg", "/product/media/audio/ui/ZeroOne_Unlock_Mech.ogg"),
        SoundPreset("zen", "/product/media/audio/ui/ZeroOne_Lock_Zen.ogg", "/product/media/audio/ui/ZeroOne_Unlock_Zen.ogg"),
        SoundPreset("glass", "/product/media/audio/ui/ZeroOne_Lock_Glass.ogg", "/product/media/audio/ui/ZeroOne_Unlock_Glass.ogg"),
        SoundPreset("bubble", "/product/media/audio/ui/ZeroOne_Lock_Bubble.ogg", "/product/media/audio/ui/ZeroOne_Unlock_Bubble.ogg"),
        SoundPreset("digital", "/product/media/audio/ui/ZeroOne_Lock_Digital.ogg", "/product/media/audio/ui/ZeroOne_Unlock_Digital.ogg"),
        SoundPreset("wood", "/product/media/audio/ui/ZeroOne_Lock_Wood.ogg", "/product/media/audio/ui/ZeroOne_Unlock_Wood.ogg"),
        SoundPreset("cyber", "/product/media/audio/ui/ZeroOne_Lock_Cyber.ogg", "/product/media/audio/ui/ZeroOne_Unlock_Cyber.ogg"),
    )

    fun animationPreset(cr: ContentResolver): String =
        Settings.System.getString(cr, SYSTEM_ANIMATION_PRESET).orEmpty().ifEmpty { PRESET_DEFAULT }

    fun setAnimationPreset(cr: ContentResolver, preset: String): Boolean =
        Settings.System.putString(cr, SYSTEM_ANIMATION_PRESET, preset)

    fun screenOffAnimation(cr: ContentResolver): Int =
        Settings.System.getInt(cr, KEY_SCREEN_OFF_ANIMATION, 0).coerceIn(0, LAST_SCREEN_OFF_ANIMATION)

    fun setScreenOffAnimation(cr: ContentResolver, style: Int): Boolean =
        Settings.System.putInt(cr, KEY_SCREEN_OFF_ANIMATION, style.coerceIn(0, LAST_SCREEN_OFF_ANIMATION))

    fun screenOnAnimation(cr: ContentResolver): Int =
        Settings.System.getInt(cr, KEY_SCREEN_ON_ANIMATION, 0).coerceIn(0, 11)

    fun setScreenOnAnimation(cr: ContentResolver, style: Int): Boolean =
        Settings.System.putInt(cr, KEY_SCREEN_ON_ANIMATION, style.coerceIn(0, 11))

    fun appOpenAnimation(cr: ContentResolver): Int =
        Settings.System.getInt(cr, KEY_APP_OPEN_ANIM, 0).coerceIn(0, 11)

    fun setAppOpenAnimation(cr: ContentResolver, style: Int): Boolean =
        Settings.System.putInt(cr, KEY_APP_OPEN_ANIM, style.coerceIn(0, 11))

    fun appCloseAnimation(cr: ContentResolver): Int =
        Settings.System.getInt(cr, KEY_APP_CLOSE_ANIM, 0).coerceIn(0, 11)

    fun setAppCloseAnimation(cr: ContentResolver, style: Int): Boolean =
        Settings.System.putInt(cr, KEY_APP_CLOSE_ANIM, style.coerceIn(0, 11))

    fun activityAnimation(cr: ContentResolver): Int =
        Settings.System.getInt(cr, KEY_ACTIVITY_ANIM, 0).coerceIn(0, 9)

    fun setActivityAnimation(cr: ContentResolver, style: Int): Boolean =
        Settings.System.putInt(cr, KEY_ACTIVITY_ANIM, style.coerceIn(0, 9))

    /** Whether the device asks for the switch: IS_DEVICE_SUPPORT_FULL_LAUNCHER_ANIMATIONS in its tree. */
    fun fullLauncherAnimationsSupported(): Boolean =
        SystemProperties.getBoolean("ro.zeroone.full_launcher_animations.supported", false)

    /** Whether the launcher draws its animations from start to end when frames come late. */
    fun fullLauncherAnimations(cr: ContentResolver): Boolean =
        Settings.System.getInt(cr, KEY_FULL_LAUNCHER_ANIMS, 0) == 1

    fun setFullLauncherAnimations(cr: ContentResolver, on: Boolean): Boolean =
        Settings.System.putInt(cr, KEY_FULL_LAUNCHER_ANIMS, if (on) 1 else 0)

    fun listViewAnimation(cr: ContentResolver): Int =
        Settings.System.getInt(cr, KEY_LISTVIEW_ANIM, 0).coerceIn(0, 11)

    fun setListViewAnimation(cr: ContentResolver, mode: Int): Boolean =
        Settings.System.putInt(cr, KEY_LISTVIEW_ANIM, mode.coerceIn(0, 11))

    fun listViewInterpolator(cr: ContentResolver): Int =
        Settings.System.getInt(cr, KEY_LISTVIEW_INTERP, 0).coerceIn(0, 7)

    fun setListViewInterpolator(cr: ContentResolver, interp: Int): Boolean =
        Settings.System.putInt(cr, KEY_LISTVIEW_INTERP, interp.coerceIn(0, 7))

    fun lockscreenSoundsEnabled(cr: ContentResolver): Boolean =
        Settings.System.getInt(cr, Settings.System.LOCKSCREEN_SOUNDS_ENABLED, 1) == 1

    fun setLockscreenSoundsEnabled(cr: ContentResolver, enabled: Boolean): Boolean =
        Settings.System.putInt(cr, Settings.System.LOCKSCREEN_SOUNDS_ENABLED, if (enabled) 1 else 0)

    fun lockSound(cr: ContentResolver): String =
        Settings.Global.getString(cr, Settings.Global.LOCK_SOUND).orEmpty().ifEmpty { DEFAULT_LOCK_SOUND }

    fun unlockSound(cr: ContentResolver): String =
        Settings.Global.getString(cr, Settings.Global.UNLOCK_SOUND).orEmpty().ifEmpty { DEFAULT_UNLOCK_SOUND }

    fun activeSoundPresetKey(cr: ContentResolver): String {
        val lock = lockSound(cr)
        val unlock = unlockSound(cr)
        return LOCK_SOUND_PRESETS.firstOrNull { it.lockPath == lock || it.unlockPath == unlock }?.key ?: "default"
    }

    fun applySoundPreset(cr: ContentResolver, preset: SoundPreset): Boolean {
        val ok1 = Settings.Global.putString(cr, Settings.Global.LOCK_SOUND, preset.lockPath)
        val ok2 = Settings.Global.putString(cr, Settings.Global.UNLOCK_SOUND, preset.unlockPath)
        return ok1 && ok2
    }

    fun animationScale(cr: ContentResolver): Float = runCatching {
        Settings.Global.getFloat(cr, Settings.Global.ANIMATOR_DURATION_SCALE, 1.0f)
    }.getOrDefault(1.0f).coerceIn(0f, 2.0f)

    fun windowAnimationScale(cr: ContentResolver): Float = runCatching {
        Settings.Global.getFloat(cr, Settings.Global.WINDOW_ANIMATION_SCALE, 1.0f)
    }.getOrDefault(1.0f).coerceIn(0f, 2.0f)

    fun transitionAnimationScale(cr: ContentResolver): Float = runCatching {
        Settings.Global.getFloat(cr, Settings.Global.TRANSITION_ANIMATION_SCALE, 1.0f)
    }.getOrDefault(1.0f).coerceIn(0f, 2.0f)

    fun setWindowAnimationScale(cr: ContentResolver, scale: Float): Boolean =
        Settings.Global.putFloat(cr, Settings.Global.WINDOW_ANIMATION_SCALE, scale.coerceIn(0f, 2.0f))

    fun setTransitionAnimationScale(cr: ContentResolver, scale: Float): Boolean =
        Settings.Global.putFloat(cr, Settings.Global.TRANSITION_ANIMATION_SCALE, scale.coerceIn(0f, 2.0f))

    fun setAnimatorDurationScale(cr: ContentResolver, scale: Float): Boolean =
        Settings.Global.putFloat(cr, Settings.Global.ANIMATOR_DURATION_SCALE, scale.coerceIn(0f, 2.0f))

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
