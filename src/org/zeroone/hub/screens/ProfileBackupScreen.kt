/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.hardware.display.BrightnessConfiguration
import android.hardware.display.DisplayManager
import android.net.Uri
import android.os.Build
import android.os.SystemProperties
import android.provider.Settings
import android.view.Display
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TreeSet
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.zeroone.hub.R
import org.zeroone.hub.data.CustomFontController
import org.zeroone.hub.data.FeatureSpec
import org.zeroone.hub.data.HubSettings
import org.zeroone.hub.data.IconPackController
import org.zeroone.hub.data.WifiRegion
import org.zeroone.hub.data.KEY_APP_AUTO_ROTATE
import org.zeroone.hub.data.KEY_APP_KEEP_SCREEN_ON
import org.zeroone.hub.data.KEY_APP_READING_MODES
import org.zeroone.hub.data.KEY_APP_REFRESH_RATES
import org.zeroone.hub.data.KEY_HUB_MENU
import org.zeroone.hub.data.KEY_NOTIF_COOLDOWN_EXEMPT
import org.zeroone.hub.data.LockStudioConst
import org.zeroone.hub.ui.HubGlassChip
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.HubSereneSectionCard
import org.zeroone.hub.ui.HubSilkHeroCard
import org.zeroone.hub.ui.InfoBannerCard
import org.zeroone.hub.ui.rememberHubSerenePalette
import org.zeroone.support.charging.ChargingStyle
import org.zeroone.support.expressive.FieldText
import org.zeroone.support.expressive.FieldTitle
import org.zeroone.support.expressive.Haptic
import org.zeroone.support.expressive.KEY_APP_STYLE
import org.zeroone.support.expressive.KEY_ICON_BADGE_SHAPE
import org.zeroone.support.expressive.rememberHaptic
import org.zeroone.support.lockinfo.LockInfoLook
import org.zeroone.support.speed.SpeedLook

private const val PROFILE_FORMAT = "zeroone_profile"
private const val PROFILE_SCHEMA_VERSION = 1
private const val MAX_PROFILE_BYTES = 262_144 // 256 KB guard against accidental large file picks

private enum class ProfileCategory(
    val id: String,
    @StringRes val titleRes: Int,
    @StringRes val summaryRes: Int,
    val icon: ImageVector,
    val systemKeys: List<String>,
    val secureKeys: List<String>,
) {
    INTERFACE(
        id = "interface",
        titleRes = R.string.profile_cat_interface_title,
        summaryRes = R.string.profile_cat_interface_summary,
        icon = Icons.Rounded.Palette,
        systemKeys = listOf(
            KEY_RECENTS_CORNER_STYLE,
            KEY_RECENTS_CORNER_RADIUS,
            KEY_APP_STYLE,
            KEY_SETTINGS_HOME_LAYOUT,
            KEY_HUB_MENU,
            KEY_ICON_BADGE_SHAPE,
            Settings.System.SHOW_APP_VOLUME,
            KEY_NOTIF_COOLDOWN_SEC,
            KEY_NOTIF_MUTE_KEYWORDS,
            KEY_NOTIF_COOLDOWN_EXEMPT,
            KEY_CLIPBOARD_AUTO_CLEAR_SEC,
            Settings.System.STATUS_BAR_BATTERY_SIZE,
            "three_finger_gesture",
            "three_finger_gesture_action",
            "shake_gesture_enabled",
            "shake_gesture_action",
            "shake_gesture_strength",
            "shake_gesture_pause",
            "status_bar_triple_tap_action",
            "screenshot_clipboard_only",
            "screenshot_hide_status_bar",
            "screenshot_flash",
            "screenshot_format",
            "screenshot_preview_time",
            "screen_record_keep_awake",
            "screen_record_camera",
            "screen_record_camera_size",
            "screen_record_camera_shape",
            "link_cleaner_enabled",
            "link_cleaner_clipboard_action",
            "link_cleaner_open_in_browser",
            "link_cleaner_trackers",
            "link_cleaner_shorteners",
            "link_cleaner_builtin_rules",
            "link_cleaner_redirection",
            "motion_cues_enabled",
            "motion_cues_color",
            "motion_cues_size",
            "motion_cues_opacity",
            "motion_cues_density",
            "motion_cues_strength",
            "motion_cues_sensitivity",
            "status_bar_margin_start",
            "status_bar_margin_end",
            "status_bar_margin_top",
            "notification_opacity",
            "notification_opacity_lockscreen",
            "separate_app_sound_enabled",
            "separate_app_sound_apps",
            "udfps_icon",
            "udfps_icon_aod",
            "udfps_anim_style",
            "udfps_anim_size",
            "udfps_anim_offset",
            "camera_ring_downloads",
            "camera_ring_music",
            "camera_ring_colors",
            "camera_ring_own_color",
            "camera_ring_thickness",
            "camera_ring_track",
            "camera_ring_clockwise",
            "camera_ring_flash",
            "wallpaper_effects",
            "wallpaper_blur",
            "wallpaper_dim",
            "wallpaper_saturation",
            "wallpaper_contrast",
            "wallpaper_warmth",
            "wallpaper_style",
            "wallpaper_style_strength",
            "wallpaper_vignette",
            "wallpaper_grain",
            "notification_guts_kill_app_button",
            "disable_flash_sms",
        ),
        secureKeys = listOf(
            KEY_VOLUME_PANEL_STYLE,
            KEY_VOLUME_PERCENTAGE,
            "zeroone_back_arrow_style",
            "zeroone_back_arrow_color_mode",
            "zeroone_back_arrow_custom_color",
            "zeroone_notif_shade_style",
            Settings.Secure.STATUS_BAR_SHOW_NETWORK_SPEED,
            Settings.Secure.STATUS_BAR_NETWORK_SPEED_THRESHOLD,
            Settings.Secure.THEME_CUSTOMIZATION_OVERLAY_PACKAGES,
        ) + SpeedLook.KEYS,
    ),
    CONTROL_CENTER(
        id = "control_center",
        titleRes = R.string.profile_cat_cc_title,
        summaryRes = R.string.profile_cat_cc_summary,
        icon = Icons.Rounded.Dashboard,
        systemKeys = listOf(
            "status_bar_shade_split_percentage",
            Settings.System.QS_SLIDER_THICKNESS,
            Settings.System.QS_LAYOUT_COLUMNS,
            "status_bar_show_dynamic_island",
            "status_bar_dynamic_island_ongoing_activities",
            "status_bar_dynamic_island_media_controls",
            "status_bar_dynamic_island_lyrics",
            "status_bar_dynamic_island_calls",
            "status_bar_dynamic_island_screen_recording",
            "status_bar_dynamic_island_alarms",
            "status_bar_dynamic_island_stopwatch",
            "status_bar_dynamic_island_flashlight",
            "status_bar_dynamic_island_live_scores",
            "status_bar_dynamic_island_width",
            "status_bar_dynamic_island_height_scale",
            "status_bar_dynamic_island_vertical_offset",
        ),
        secureKeys = listOf(
            "zeroone_qs_cc_style",
            "zeroone_qs_cc_show_labels",
            "zeroone_qs_cc_tile_shape",
            "zeroone_qs_cc_tile_radius",
            "zeroone_qs_cc_card_radius",
            "zeroone_qs_cc_tile_size",
            "zeroone_qs_cc_tile_spacing",
            "zeroone_qs_cc_opacity",
            "zeroone_qs_cc_active_color",
            "zeroone_qs_cc_inactive_color",
            "zeroone_qs_cc_slider_percent",
            "zeroone_qs_cc_media_style",
            "zeroone_qs_cc_media_bar",
            "zeroone_qs_cc_show_widget",
            "zeroone_qs_cc_footer_telemetry",
            "zeroone_qs_cc_rim_style",
            "zeroone_qs_cc_morph_style",
            "zeroone_qs_cc_show_media",
            "zeroone_qs_cc_show_sliders",
            "zeroone_qs_cc_show_ringer",
            "zeroone_qs_cc_show_wide_row",
            "zeroone_qs_cc_show_smarthub",
            "zeroone_qs_tile_style",
            "dual_shade",
            "qs_panel_style",
            "qs_tile_label_hide",
            "qs_tile_icon_shape",
            "qs_tile_animation_style",
            "ax_dynamic_bar_enabled",
            "ax_dynamic_bar_theme",
            "zeroone_island_look",
            "zeroone_island_open_style",
            "zeroone_island_shadow",
            "ax_dynamic_bar_chip_style",
            "ax_dynamic_bar_events",
            "ax_dynamic_bar_compact_notifications",
            "ax_dynamic_bar_keyguard_enabled",
            "ax_dynamic_bar_excluded_apps",
            "ax_dynamic_bar_alert_timeout",
            "ax_dynamic_bar_notif_style",
            "ax_dynamic_bar_open_anim",
            "ax_dynamic_bar_media_gestures",
            "ax_dynamic_bar_torch_swipe",
            "ax_dynamic_bar_expressive_media",
            "ax_dynamic_bar_alert_corner_dp",
            "ax_dynamic_bar_alert_show_actions",
            "ax_dynamic_bar_alert_show_app_name",
        ) + (1..15).flatMap { id ->
            listOf(
                "zeroone_qs_cc_section_order.$id",
                "zeroone_qs_cc_show_media.$id",
                "zeroone_qs_cc_show_sliders.$id",
                "zeroone_qs_cc_show_ringer.$id",
                "zeroone_qs_cc_show_wide_row.$id",
                "zeroone_qs_cc_show_smarthub.$id",
            )
        },
    ),
    LOCK_STUDIO(
        id = "lock_studio",
        titleRes = R.string.profile_cat_lock_title,
        summaryRes = R.string.profile_cat_lock_summary,
        icon = Icons.Rounded.AutoAwesome,
        systemKeys = listOf(
            Settings.System.LOCKSCREEN_BATTERY_INFO,
            Settings.System.LOCKSCREEN_BATTERY_INFO_WATT,
            "lockscreen_display_timeout",
            "sim_pin_scramble_layout",
            "doze_trigger_doubletap",
            "fingerprint_apps_enabled",
            "fingerprint_apps",
            "fingerprint_apps_hold_time",
            "online_wallpaper_enabled",
            "online_wallpaper_source",
            "online_wallpaper_links",
            "online_wallpaper_interval",
            "online_wallpaper_unmetered_only",
        ),
        secureKeys = listOf(
            LockStudioConst.SECURE_CONFIG,
            LockStudioConst.SECURE_CUSTOM_CLOCK_FACE,
            Settings.Secure.LOCK_STUDIO_LONG_PRESS,
        ) + LockInfoLook.KEYS,
    ),
    DISPLAY_HAPTICS(
        id = "display_haptics",
        titleRes = R.string.profile_cat_display_haptics_title,
        summaryRes = R.string.profile_cat_display_haptics_summary,
        icon = Icons.Rounded.BrightnessAuto,
        systemKeys = listOf(
            KEY_HAPTIC_TOUCH_STRENGTH,
            KEY_HAPTIC_KEYBOARD_STRENGTH,
            KEY_HAPTIC_NOTIF_STRENGTH,
            KEY_HAPTIC_RING_STRENGTH,
            KEY_HAPTIC_ALARM_STRENGTH,
            KEY_HAPTIC_MEDIA_STRENGTH,
            Settings.System.VIBRATE_ON,
            Settings.System.HAPTIC_FEEDBACK_ENABLED,
            Settings.System.KEYBOARD_VIBRATION_ENABLED,
            Settings.System.HAPTIC_FEEDBACK_INTENSITY,
            Settings.System.KEYBOARD_VIBRATION_INTENSITY,
            Settings.System.NOTIFICATION_VIBRATION_INTENSITY,
            Settings.System.RING_VIBRATION_INTENSITY,
            Settings.System.ALARM_VIBRATION_INTENSITY,
            Settings.System.MEDIA_VIBRATION_INTENSITY,
            Settings.System.SCREEN_BRIGHTNESS_MODE,
            KEY_COLOR_RGB,
            KEY_COLOR_SATURATION,
            KEY_APP_READING_MODES,
            KEY_APP_AUTO_ROTATE,
            KEY_APP_KEEP_SCREEN_ON,
            Settings.System.VOLUME_KEY_CURSOR_CONTROL,
        ),
        secureKeys = emptyList(),
    ),
    ANIMATIONS(
        id = "animations",
        titleRes = R.string.profile_cat_anim_title,
        summaryRes = R.string.profile_cat_anim_summary,
        icon = Icons.Rounded.Animation,
        systemKeys = listOf(
            "zeroone_animation_preset",
            "screen_off_animation",
            "screen_on_animation",
            "zeroone_anim_app_open",
            "zeroone_anim_app_close",
            "zeroone_anim_activity",
            "listview_animation",
            "listview_interpolator",
        ),
        secureKeys = emptyList(),
    ),
    APP_REFRESH_RATES(
        id = "app_refresh_rates",
        titleRes = R.string.profile_cat_rr_title,
        summaryRes = R.string.profile_cat_rr_summary,
        icon = Icons.Rounded.Speed,
        systemKeys = listOf(KEY_APP_REFRESH_RATES),
        secureKeys = emptyList(),
    ),
}

private data class ParsedProfile(
    val name: String,
    val device: String,
    val version: String,
    val exportedAt: Long,
    val categories: Map<ProfileCategory, JSONObject>,
    val totalKeys: Int,
)

private fun exportProfileJson(
    context: Context,
    profileName: String,
    selectedCategories: Set<ProfileCategory>,
): String {
    val cr = context.contentResolver
    val root = JSONObject()
    root.put("format", PROFILE_FORMAT)
    root.put("schemaVersion", PROFILE_SCHEMA_VERSION)
    root.put("profileName", profileName.trim().ifEmpty { "${Build.MODEL} Setup" })
    root.put("exportedAt", System.currentTimeMillis())
    root.put("device", Build.DEVICE)
    root.put(
        "zeroOneVersion",
        SystemProperties.get("ro.zeroone.version").ifBlank { Build.VERSION.RELEASE },
    )

    val catsJson = JSONObject()
    selectedCategories.forEach { cat ->
        val catObj = JSONObject()
        val sysObj = JSONObject()
        cat.systemKeys.forEach { key ->
            val v = runCatching { Settings.System.getString(cr, key) }.getOrNull()
            if (v != null) sysObj.put(key, v)
        }
        val secObj = JSONObject()
        cat.secureKeys.forEach { key ->
            val v = runCatching { Settings.Secure.getString(cr, key) }.getOrNull()
            if (v != null) secObj.put(key, v)
        }
        if (sysObj.length() > 0) catObj.put("system", sysObj)
        if (secObj.length() > 0) catObj.put("secure", secObj)

        if (cat == ProfileCategory.DISPLAY_HAPTICS) {
            val dm = context.getSystemService(DisplayManager::class.java)
            val cfg = runCatching { dm?.brightnessConfiguration }.getOrNull()
            if (cfg != null && isOwnBrightnessCurve(cfg)) {
                val pair = cfg.curve
                val curveObj = JSONObject()
                val luxArr = JSONArray()
                val nitsArr = JSONArray()
                pair.first.forEach { luxArr.put(it.toDouble()) }
                pair.second.forEach { nitsArr.put(it.toDouble()) }
                curveObj.put("lux", luxArr)
                curveObj.put("nits", nitsArr)
                catObj.put("brightnessCurve", curveObj)
            } else {
                catObj.put("brightnessCurveStock", true)
            }
        }
        catsJson.put(cat.id, catObj)
    }
    root.put("categories", catsJson)
    return root.toString(2)
}

private fun parseProfileJson(raw: String): ParsedProfile? = runCatching {
    val root = JSONObject(raw)
    if (root.optString("format") != PROFILE_FORMAT) return null
    val catsJson = root.optJSONObject("categories") ?: return null
    val parsedCats = LinkedHashMap<ProfileCategory, JSONObject>()
    var keyCount = 0
    ProfileCategory.entries.forEach { cat ->
        val obj = catsJson.optJSONObject(cat.id) ?: return@forEach
        val sysCount = obj.optJSONObject("system")?.length() ?: 0
        val secCount = obj.optJSONObject("secure")?.length() ?: 0
        val curveCount = if (obj.has("brightnessCurve") || obj.optBoolean("brightnessCurveStock", false)) 1 else 0
        if (sysCount + secCount + curveCount > 0) {
            parsedCats[cat] = obj
            keyCount += sysCount + secCount + curveCount
        }
    }
    if (parsedCats.isEmpty()) return null
    ParsedProfile(
        name = root.optString("profileName").ifBlank { "ZeroOne Profile" },
        device = root.optString("device").ifBlank { "unknown" },
        version = root.optString("zeroOneVersion").ifBlank { "17" },
        exportedAt = root.optLong("exportedAt", 0L),
        categories = parsedCats,
        totalKeys = keyCount,
    )
}.getOrNull()

private fun applyParsedProfile(
    context: Context,
    profile: ParsedProfile,
    selectedCategories: Set<ProfileCategory>,
): Int {
    val cr: ContentResolver = context.contentResolver
    var applied = 0
    selectedCategories.forEach { cat ->
        val catObj = profile.categories[cat] ?: return@forEach
        val allowedSystem = cat.systemKeys.toSet()
        val allowedSecure = cat.secureKeys.toSet()

        catObj.optJSONObject("system")?.let { sysObj ->
            val keys = sysObj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                if (key !in allowedSystem) continue
                val rawValue = sysObj.optString(key, null) ?: continue
                val value = if (key == KEY_APP_REFRESH_RATES) {
                    sanitizeImportedRefreshRates(context, rawValue)
                } else {
                    rawValue
                }
                if (runCatching { Settings.System.putString(cr, key, value) }.getOrDefault(false)) {
                    applied++
                }
            }
        }
        catObj.optJSONObject("secure")?.let { secObj ->
            val keys = secObj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                if (key !in allowedSecure) continue
                val value = secObj.optString(key, null) ?: continue
                if (runCatching { Settings.Secure.putString(cr, key, value) }.getOrDefault(false)) {
                    applied++
                }
            }
        }

        if (cat == ProfileCategory.DISPLAY_HAPTICS) {
            if (catObj.has("brightnessCurve")) {
                val curveObj = catObj.optJSONObject("brightnessCurve")
                val luxArr = curveObj?.optJSONArray("lux")
                val nitsArr = curveObj?.optJSONArray("nits")
                if (luxArr != null && nitsArr != null && luxArr.length() >= 2 && luxArr.length() == nitsArr.length()) {
                    if (applyImportedBrightnessCurve(context, luxArr, nitsArr)) {
                        applied++
                    }
                }
            } else if (catObj.optBoolean("brightnessCurveStock", false)) {
                val dm = context.getSystemService(DisplayManager::class.java)
                val restored = runCatching {
                    // Leaves what the phone learned from the slider alone
                    if (isOwnBrightnessCurve(dm?.brightnessConfiguration)) dm?.setBrightnessConfiguration(null)
                    true
                }.getOrDefault(false)
                if (restored) {
                    applied++
                }
            }
        }
    }
    return applied
}

private fun applyImportedBrightnessCurve(
    context: Context,
    luxArr: JSONArray,
    nitsArr: JSONArray,
): Boolean {
    val dm = context.getSystemService(DisplayManager::class.java) ?: return false
    val defCfg = runCatching { dm.defaultBrightnessConfiguration }.getOrNull() ?: return false
    val defNits = defCfg.curve.second
    if (defNits.isEmpty()) return false
    val maxDeviceNits = max(defNits.last(), 100f)

    val minPair = runCatching { dm.minimumBrightnessCurve }.getOrNull()
    val minLux = minPair?.first ?: floatArrayOf(0f, 10000f)
    val minNits = minPair?.second ?: floatArrayOf(0f, 0f)
    val effectiveMaxNits = max(maxDeviceNits, (minNits.maxOrNull() ?: 0f) + 1.25f)

    val lux = FloatArray(luxArr.length()) { i -> luxArr.optDouble(i, 0.0).toFloat().coerceAtLeast(0f) }
    val rawNits = FloatArray(nitsArr.length()) { i -> nitsArr.optDouble(i, 0.0).toFloat().coerceAtLeast(0f) }
    lux[0] = 0f
    for (i in 1 until lux.size) {
        if (lux[i] <= lux[i - 1]) lux[i] = lux[i - 1] + 1f
    }

    val safeNits = FloatArray(rawNits.size)
    var prev = 0f
    for (i in rawNits.indices) {
        val floor = max(interpolateCurveLinear(minLux, minNits, lux[i]) + 0.25f, prev)
        val clamped = rawNits[i].coerceIn(floor, max(floor, effectiveMaxNits))
        safeNits[i] = clamped
        prev = clamped
    }

    return runCatching {
        val cfg = BrightnessConfiguration.Builder(lux, safeNits)
            .setDescription(IMPORTED_CURVE_DESCRIPTION)
            .build()
        dm.setBrightnessConfiguration(cfg)
        true
    }.getOrDefault(false)
}

private fun interpolateCurveLinear(xs: FloatArray, ys: FloatArray, x: Float): Float {
    if (xs.isEmpty() || ys.isEmpty()) return 0f
    if (x <= xs.first()) return ys.first()
    if (x >= xs.last()) return ys.last()
    for (i in 1 until xs.size) {
        if (x <= xs[i]) {
            val span = xs[i] - xs[i - 1]
            if (span <= 0f) return ys[i]
            val t = (x - xs[i - 1]) / span
            return ys[i - 1] + (ys[i] - ys[i - 1]) * t
        }
    }
    return ys.last()
}

private fun sanitizeImportedRefreshRates(context: Context, raw: String): String {
    if (raw.isBlank()) return ""
    val display = runCatching {
        context.getSystemService(DisplayManager::class.java)?.getDisplay(Display.DEFAULT_DISPLAY)
    }.getOrNull() ?: runCatching { context.display }.getOrNull()
    val supported = TreeSet<Int>()
    display?.supportedModes?.forEach { m ->
        val hz = m.refreshRate.roundToInt()
        if (hz > 0) supported.add(hz)
    }
    if (supported.isEmpty()) return raw
    val out = LinkedHashMap<String, Int>()
    raw.split(",").forEach { entry ->
        val split = entry.indexOf('=')
        if (split <= 0) return@forEach
        val pkg = entry.substring(0, split).trim()
        val desired = entry.substring(split + 1).trim().toFloatOrNull()?.roundToInt() ?: return@forEach
        if (pkg.isEmpty() || desired <= 0) return@forEach
        val nearest = supported.minByOrNull { abs(it - desired) } ?: desired
        out[pkg] = nearest
    }
    return out.entries.joinToString(",") { "${it.key}=${it.value}" }
}

private fun shareProfileIntent(context: Context, json: String, safeSlug: String): Boolean {
    return runCatching {
        context.cacheDir.listFiles { f -> f.isFile && f.name.endsWith(".zoprofile") }
            ?.forEach { runCatching { it.delete() } }
        val outFile = File(context.cacheDir, "$safeSlug.zoprofile")
        outFile.writeText(json, Charsets.UTF_8)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", outFile)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/octet-stream"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "$safeSlug.zoprofile")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, null))
        true
    }.getOrDefault(false)
}

private enum class ResetCategory(
    @StringRes val titleRes: Int,
    @StringRes val summaryRes: Int,
    val icon: ImageVector,
) {
    INTERFACE(
        titleRes = R.string.profile_cat_interface_title,
        summaryRes = R.string.profile_cat_interface_summary,
        icon = Icons.Rounded.Palette,
    ),
    CONTROL_CENTER(
        titleRes = R.string.profile_cat_cc_title,
        summaryRes = R.string.profile_cat_cc_summary,
        icon = Icons.Rounded.Dashboard,
    ),
    LOCK_SCREEN(
        titleRes = R.string.profile_cat_lock_title,
        summaryRes = R.string.profile_cat_lock_summary,
        icon = Icons.Rounded.AutoAwesome,
    ),
    DISPLAY_HAPTICS(
        titleRes = R.string.profile_cat_display_haptics_title,
        summaryRes = R.string.profile_cat_display_haptics_summary,
        icon = Icons.Rounded.BrightnessAuto,
    ),
    ANIMATIONS_SOUNDS(
        titleRes = R.string.profile_cat_anim_title,
        summaryRes = R.string.profile_cat_anim_summary,
        icon = Icons.Rounded.Animation,
    ),
    APP_RULES(
        titleRes = R.string.profile_reset_cat_apps_title,
        summaryRes = R.string.profile_reset_cat_apps_summary,
        icon = Icons.Rounded.Speed,
    ),
    FONTS_ICONS(
        titleRes = R.string.profile_reset_cat_fonts_icons_title,
        summaryRes = R.string.profile_reset_cat_fonts_icons_summary,
        icon = Icons.Rounded.FontDownload,
    ),
    FEATURE_TOGGLES(
        titleRes = R.string.profile_reset_cat_toggles_title,
        summaryRes = R.string.profile_reset_cat_toggles_summary,
        icon = Icons.Rounded.Tune,
    ),
}

private fun clearSystemKey(cr: ContentResolver, key: String): Boolean =
    runCatching { Settings.System.putString(cr, key, null) }.getOrDefault(false)

private fun clearSecureKey(cr: ContentResolver, key: String): Boolean =
    runCatching { Settings.Secure.putString(cr, key, null) }.getOrDefault(false)

/**
 * Resets selected ZeroOne Hub customizations to defaults without touching Root, Play Integrity,
 * AdBlock, AppLocker, Cloax, accounts, credentials, or core Android settings.
 */
private fun resetZeroOneDefaults(
    context: Context,
    selected: Set<ResetCategory>,
): Int {
    val cr = context.contentResolver
    var resetCount = 0

    if (ResetCategory.INTERFACE in selected) {
        ProfileCategory.INTERFACE.systemKeys.forEach { if (clearSystemKey(cr, it)) resetCount++ }
        ProfileCategory.INTERFACE.secureKeys
            .filter { it != Settings.Secure.THEME_CUSTOMIZATION_OVERLAY_PACKAGES }
            .forEach { if (clearSecureKey(cr, it)) resetCount++ }
    }

    if (ResetCategory.CONTROL_CENTER in selected) {
        ProfileCategory.CONTROL_CENTER.systemKeys.forEach { if (clearSystemKey(cr, it)) resetCount++ }
        ProfileCategory.CONTROL_CENTER.secureKeys.forEach { if (clearSecureKey(cr, it)) resetCount++ }
    }

    if (ResetCategory.LOCK_SCREEN in selected) {
        val lockSystem = listOf(
            Settings.System.LOCKSCREEN_BATTERY_INFO,
            Settings.System.LOCKSCREEN_BATTERY_INFO_WATT,
            "lockscreen_display_timeout",
            "sim_pin_scramble_layout",
            "doze_trigger_doubletap",
            "fingerprint_apps_enabled",
            "fingerprint_apps",
            "fingerprint_apps_hold_time",
            "online_wallpaper_enabled",
            "online_wallpaper_source",
            "online_wallpaper_links",
            "online_wallpaper_interval",
            "online_wallpaper_unmetered_only",
            ChargingStyle.SETTING,
        )
        val lockSecure = ProfileCategory.LOCK_STUDIO.secureKeys + listOf(
            Settings.Secure.LOCK_SCREEN_WEATHER_ENABLED,
        )
        lockSystem.forEach { if (clearSystemKey(cr, it)) resetCount++ }
        lockSecure.forEach { if (clearSecureKey(cr, it)) resetCount++ }
    }

    if (ResetCategory.DISPLAY_HAPTICS in selected) {
        val displayHapticsSystem = listOf(
            KEY_HAPTIC_TOUCH_STRENGTH,
            KEY_HAPTIC_KEYBOARD_STRENGTH,
            KEY_HAPTIC_NOTIF_STRENGTH,
            KEY_HAPTIC_RING_STRENGTH,
            KEY_HAPTIC_ALARM_STRENGTH,
            KEY_HAPTIC_MEDIA_STRENGTH,
            KEY_COLOR_RGB,
            KEY_COLOR_SATURATION,
            "zeroone_adaptive_tone",
            "zeroone_adaptive_tone_cct",
            Settings.System.VOLUME_KEY_CURSOR_CONTROL,
        )
        displayHapticsSystem.forEach { if (clearSystemKey(cr, it)) resetCount++ }
        val dm = context.getSystemService(DisplayManager::class.java)
        val clearedCurve = runCatching {
            if (isOwnBrightnessCurve(dm?.brightnessConfiguration)) {
                dm?.setBrightnessConfiguration(null)
                true
            } else {
                false
            }
        }.getOrDefault(false)
        if (clearedCurve) resetCount++
    }

    if (ResetCategory.ANIMATIONS_SOUNDS in selected) {
        if (HubSettings.setAnimationPreset(cr, HubSettings.PRESET_DEFAULT)) resetCount++
        (ProfileCategory.ANIMATIONS.systemKeys.filter { it != "zeroone_animation_preset" } + "zeroone_full_launcher_animations")
            .forEach { if (clearSystemKey(cr, it)) resetCount++ }
        if (HubSettings.setAnimationScale(cr, 1.0f)) resetCount++
        if (HubSettings.applySoundPreset(cr, HubSettings.LOCK_SOUND_PRESETS.first())) resetCount++
    }

    if (ResetCategory.APP_RULES in selected) {
        listOf(
            KEY_APP_REFRESH_RATES,
            KEY_APP_READING_MODES,
            KEY_APP_AUTO_ROTATE,
            KEY_APP_KEEP_SCREEN_ON,
        ).forEach { if (clearSystemKey(cr, it)) resetCount++ }
    }

    if (ResetCategory.FONTS_ICONS in selected) {
        if (runCatching { CustomFontController(context).applyFontOverlay(null) }.getOrDefault(false)) {
            resetCount++
        }
        if (runCatching { IconPackController(context).resetAll() }.getOrDefault(false)) resetCount++
    }

    if (ResetCategory.FEATURE_TOGGLES in selected) {
        FeatureSpec.pages(context).forEach { page ->
            page.sections.forEach { section ->
                section.items.forEach { item ->
                    val ns = item.ns ?: return@forEach
                    val key = item.key ?: return@forEach
                    val ok = when (item.type) {
                        FeatureSpec.Type.SWITCH ->
                            FeatureSpec.setSwitch(cr, item, item.default as? Boolean ?: false)
                        FeatureSpec.Type.FLAG -> {
                            if (item.also != null) FeatureSpec.putString(cr, "system", item.also, "1")
                            FeatureSpec.putString(cr, ns, key, "")
                        }
                        FeatureSpec.Type.SLIDER ->
                            FeatureSpec.putString(
                                cr,
                                ns,
                                key,
                                ((item.default as? Number)?.toInt() ?: item.min).toString(),
                            )
                        FeatureSpec.Type.LIST ->
                            FeatureSpec.putString(
                                cr,
                                ns,
                                key,
                                item.default?.toString() ?: item.values.firstOrNull().orEmpty(),
                            )
                        FeatureSpec.Type.COLOR -> {
                            val raw = item.default?.toString()?.trim()
                            val colorInt = when {
                                raw.isNullOrEmpty() -> 0
                                raw.startsWith("0x", ignoreCase = true) ->
                                    raw.substring(2).toLongOrNull(16)?.toInt() ?: 0
                                else -> raw.toLongOrNull()?.toInt()
                                    ?: runCatching { android.graphics.Color.parseColor(raw) }.getOrDefault(0)
                            }
                            FeatureSpec.putString(cr, ns, key, colorInt.toString())
                        }
                        FeatureSpec.Type.PAGE -> false
                    }
                    if (ok) resetCount++
                }
            }
        }
        if (WifiRegion.readSaved(context) != null && WifiRegion.apply(context, null)) resetCount++
    }

    return resetCount
}

@Composable
fun ProfileBackupScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    val serene = rememberHubSerenePalette()
    val scope = rememberCoroutineScope()

    val defaultName = remember { "${Build.MODEL} Setup" }
    var profileName by remember { mutableStateOf(defaultName) }
    var exportSelection by remember { mutableStateOf(ProfileCategory.entries.toSet()) }
    var resetSelection by remember { mutableStateOf(ResetCategory.entries.toSet()) }
    var confirmReset by remember { mutableStateOf(false) }
    var resetting by remember { mutableStateOf(false) }

    var importedProfile by remember { mutableStateOf<ParsedProfile?>(null) }
    var importSelection by remember { mutableStateOf<Set<ProfileCategory>>(emptySet()) }
    var statusMessage by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    val saveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val json = exportProfileJson(context, profileName, exportSelection)
        val ok = runCatching {
            context.contentResolver.openOutputStream(uri)?.use { os ->
                os.write(json.toByteArray(Charsets.UTF_8))
                os.flush()
            }
            true
        }.getOrDefault(false)
        statusMessage = if (ok) {
            true to context.getString(R.string.profile_status_exported)
        } else {
            false to context.getString(R.string.profile_status_export_failed)
        }
    }

    val openLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val raw = runCatching {
            context.contentResolver.openInputStream(uri)?.use { ins ->
                val buf = ByteArray(MAX_PROFILE_BYTES + 1)
                var total = 0
                while (total < buf.size) {
                    val read = ins.read(buf, total, buf.size - total)
                    if (read <= 0) break
                    total += read
                }
                if (total > MAX_PROFILE_BYTES) null else String(buf, 0, total, Charsets.UTF_8)
            }
        }.getOrNull()
        val parsed = raw?.let(::parseProfileJson)
        if (parsed == null) {
            importedProfile = null
            statusMessage = false to context.getString(R.string.profile_status_invalid_file)
        } else {
            importedProfile = parsed
            importSelection = parsed.categories.keys.toSet()
            statusMessage = null
        }
    }

    val slug = remember(profileName) {
        val cleaned = profileName.trim().lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .ifEmpty { "zeroone-profile" }
        val stamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
        "$cleaned-$stamp"
    }

    HubPage(
        title = stringResource(R.string.profile_backup_title),
        onBack = onBack,
        hero = {
            HubSilkHeroCard(serene = serene) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HubGlassChip(serene = serene) {
                        Icon(
                            imageVector = Icons.Rounded.Backup,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = ".zoprofile · v$PROFILE_SCHEMA_VERSION",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = serene.heroOnContent,
                        )
                    }
                    HubGlassChip(serene = serene) {
                        Text(
                            text = Build.DEVICE,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = serene.heroOnContent,
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                FieldTitle(stringResource(R.string.profile_hero_title))
                Spacer(Modifier.height(8.dp))
                FieldText(stringResource(R.string.profile_hero_subtitle))
            }
        },
        bottomContentPadding = 112.dp,
    ) {
        // Status Feedback Banner
        statusMessage?.let { (isOk, msg) ->
            item(key = "profile_status") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isOk) colors.primaryContainer else colors.errorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = if (isOk) Icons.Rounded.CheckCircle else Icons.Rounded.Info,
                            contentDescription = null,
                            tint = if (isOk) colors.primary else colors.error,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = if (isOk) colors.onPrimaryContainer else colors.onErrorContainer,
                        )
                    }
                }
            }
        }

        // 2. Import Preview Card (shown when a .zoprofile is picked)
        importedProfile?.let { parsed ->
            item(key = "profile_import_preview") {
                val dateText = remember(parsed.exportedAt) {
                    if (parsed.exportedAt > 0L) {
                        SimpleDateFormat("dd MMM yyyy · HH:mm", Locale.getDefault())
                            .format(Date(parsed.exportedAt))
                    } else {
                        "—"
                    }
                }
                HubSereneSectionCard(
                    title = stringResource(R.string.profile_import_preview_title),
                    icon = Icons.Rounded.Download,
                    serene = serene,
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = parsed.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.onPrimaryContainer,
                            )
                            Text(
                                text = stringResource(
                                    R.string.profile_import_meta,
                                    parsed.device,
                                    parsed.version,
                                    parsed.totalKeys,
                                    dateText,
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onPrimaryContainer.copy(alpha = 0.8f),
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        parsed.categories.keys.forEach { cat ->
                            val checked = cat in importSelection
                            ProfileCategoryCheckRow(
                                category = cat,
                                checked = checked,
                                onToggle = {
                                    haptic(Haptic.CLICK)
                                    importSelection = if (checked) {
                                        importSelection - cat
                                    } else {
                                        importSelection + cat
                                    }
                                },
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                haptic(Haptic.CLICK)
                                importedProfile = null
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(stringResource(android.R.string.cancel))
                        }
                        Button(
                            onClick = {
                                haptic(Haptic.CLICK)
                                val count = applyParsedProfile(context, parsed, importSelection)
                                importedProfile = null
                                statusMessage = true to context.getString(
                                    R.string.profile_status_imported,
                                    count,
                                )
                            },
                            enabled = importSelection.isNotEmpty(),
                            modifier = Modifier.weight(1.4f),
                        ) {
                            Text(stringResource(R.string.profile_import_apply))
                        }
                    }
                }
            }
        }

        // 3. Export & Share Section
        item(key = "profile_export") {
            HubSereneSectionCard(
                title = stringResource(R.string.profile_export_title),
                icon = Icons.Rounded.FileUpload,
                serene = serene,
            ) {
                OutlinedTextField(
                    value = profileName,
                    onValueChange = { profileName = it },
                    label = { Text(stringResource(R.string.profile_name_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(Modifier.height(12.dp))

                Text(
                    text = stringResource(R.string.profile_select_categories),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ProfileCategory.entries.forEach { cat ->
                        val checked = cat in exportSelection
                        ProfileCategoryCheckRow(
                            category = cat,
                            checked = checked,
                            onToggle = {
                                haptic(Haptic.CLICK)
                                exportSelection = if (checked) {
                                    exportSelection - cat
                                } else {
                                    exportSelection + cat
                                }
                            },
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = {
                            haptic(Haptic.CLICK)
                            saveLauncher.launch("$slug.zoprofile")
                        },
                        enabled = exportSelection.isNotEmpty(),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Backup,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.size(6.dp))
                        Text(
                            text = stringResource(R.string.profile_save_file),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    FilledTonalButton(
                        onClick = {
                            haptic(Haptic.CLICK)
                            val json = exportProfileJson(context, profileName, exportSelection)
                            val ok = shareProfileIntent(context, json, slug)
                            if (!ok) {
                                statusMessage = false to context.getString(R.string.profile_status_export_failed)
                            }
                        },
                        enabled = exportSelection.isNotEmpty(),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.size(6.dp))
                        Text(
                            text = stringResource(R.string.profile_share),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // 4. Import From File Section
        item(key = "profile_import_card") {
            HubSereneSectionCard(
                title = stringResource(R.string.profile_import_title),
                icon = Icons.Rounded.Download,
                serene = serene,
            ) {
                Text(
                    text = stringResource(R.string.profile_import_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                FilledTonalButton(
                    onClick = {
                        haptic(Haptic.CLICK)
                        openLauncher.launch(arrayOf("*/*"))
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(stringResource(R.string.profile_pick_file))
                }
            }
        }

        // 5. Reset ZeroOne Hub to Defaults Section
        item(key = "profile_reset_card") {
            HubSereneSectionCard(
                title = stringResource(R.string.profile_reset_title),
                icon = Icons.Rounded.RestartAlt,
                serene = serene,
            ) {
                Text(
                    text = stringResource(R.string.profile_reset_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ResetCategory.entries.forEach { cat ->
                        val checked = cat in resetSelection
                        ResetCategoryCheckRow(
                            category = cat,
                            checked = checked,
                            onToggle = {
                                haptic(Haptic.CLICK)
                                resetSelection = if (checked) {
                                    resetSelection - cat
                                } else {
                                    resetSelection + cat
                                }
                            },
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = {
                        haptic(Haptic.CLICK)
                        confirmReset = true
                    },
                    enabled = resetSelection.isNotEmpty() && !resetting,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.error,
                        contentColor = colors.onError,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(
                        text = stringResource(
                            if (resetting) R.string.profile_reset_working else R.string.profile_reset_button,
                        ),
                    )
                }
            }
        }

        // 6. Privacy Note
        item(key = "profile_privacy_info") {
            InfoBannerCard(summary = stringResource(R.string.profile_privacy_note))
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = colors.surfaceContainerHigh,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = null,
                    tint = colors.error,
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.profile_reset_confirm_title),
                    fontWeight = FontWeight.SemiBold,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.profile_reset_confirm_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptic(Haptic.CLICK)
                        confirmReset = false
                        val picked = resetSelection
                        resetting = true
                        scope.launch {
                            val count = withContext(Dispatchers.IO) {
                                resetZeroOneDefaults(context, picked)
                            }
                            resetting = false
                            statusMessage = true to context.getString(R.string.profile_status_reset, count)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.error,
                        contentColor = colors.onError,
                    ),
                ) {
                    Text(stringResource(R.string.profile_reset_confirm_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun ResetCategoryCheckRow(
    category: ResetCategory,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (checked) rememberHubSerenePalette().well else Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            color = if (checked) colors.error.copy(alpha = 0.45f) else colors.outlineVariant.copy(alpha = 0.35f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = category.icon,
                contentDescription = null,
                tint = if (checked) colors.error else colors.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(category.titleRes),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
                Text(
                    text = stringResource(category.summaryRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Checkbox(
                checked = checked,
                onCheckedChange = { onToggle() },
            )
        }
    }
}

@Composable
private fun ProfileCategoryCheckRow(
    category: ProfileCategory,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (checked) rememberHubSerenePalette().well else Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            color = if (checked) colors.primary.copy(alpha = 0.45f) else colors.outlineVariant.copy(alpha = 0.35f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = category.icon,
                contentDescription = null,
                tint = if (checked) colors.primary else colors.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(category.titleRes),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
                Text(
                    text = stringResource(category.summaryRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Checkbox(
                checked = checked,
                onCheckedChange = { onToggle() },
            )
        }
    }
}
