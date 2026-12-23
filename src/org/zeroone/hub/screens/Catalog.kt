/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DataArray
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.PhoneIphone
import androidx.compose.material.icons.rounded.RoundedCorner
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Crop75
import androidx.compose.material.icons.rounded.Crop169
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.SmartButton
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ViewQuilt
import androidx.compose.material.icons.rounded.ViewModule
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.Water
import androidx.compose.ui.graphics.vector.ImageVector
import java.io.File
import org.zeroone.hub.R
import org.zeroone.hub.data.HubSettings

/** Where each page is in the navigation graph. */
object Routes {
    const val HOME = "home"
    const val CAT_INTERFACE = "cat_interface"
    const val CAT_PRIVACY = "cat_privacy"
    const val CAT_SYSTEM = "cat_system"
    const val BOOT_ANIMATION = "boot_animation"
    const val INTEGRITY = "integrity"
    const val KEYBOX_EXCLUSIONS = "keybox_exclusions"
    const val ANIMATIONS = "animations"
    const val ABOUT = "about"
    const val DUAL_APPS = "dual_apps"
    const val ROOT = "root"
    const val QS_STYLE = "qs_style"
    const val QS_ADVANCED = "qs_advanced"
    const val QS_CUSTOMIZER = "qs_customizer"
    const val DYNAMIC_ISLAND_STYLE = "dynamic_island_style"
    const val VOLUME_PANEL_STYLE = "volume_panel_style"
    const val BACK_ARROW_STYLE = "back_arrow_style"
    const val LOCK_STUDIO = "lock_studio"
    const val FONTS = "fonts"
    const val ICON_PACKS = "icon_packs"
    const val SETTINGS_STYLE = "settings_style"
    const val MONET = "monet"
    const val LYRICS = "lyrics"
    const val HEADS_UP = "heads_up"
    const val NETWORK_SPEED = "network_speed"
    const val BATTERY_ICON_STYLE = "battery_icon_style"
    const val REVANCED = "revanced"
    const val APP_SPOOF = "app_spoof"
    const val AUTO_BRIGHTNESS_CURVE = "auto_brightness_curve"
    const val HAPTICS_STUDIO = "haptics_studio"
    const val RECENTS_STYLE = "recents_style"
    const val APP_REFRESH_RATE = "app_refresh_rate"
    const val PROFILE_BACKUP = "profile_backup"
    const val NETWORK_FIREWALL = "network_firewall"
    const val CLIPBOARD_GUARD = "clipboard_guard"
    const val DISPLAY_COLOR = "display_color"
    const val SMART_APP_DISPLAY = "smart_app_display"
    const val NOTIFICATION_FILTER = "notification_filter"
    const val BUTTON_ACTIONS = "button_actions"
    const val CHARGING_HISTORY = "charging_history"
    const val IDLE_DRAIN = "idle_drain"
    const val SLEEP_MODE = "sleep_mode"
    const val SMART_5G = "smart_5g"
    const val HOTSPOT_GUARD = "hotspot_guard"
    const val AUTO_START = "auto_start"
    const val ZERO_FREEZE = "zero_freeze"
    const val APP_DPI = "app_dpi"
    const val PERF_PROFILES = "perf_profiles"
    const val SENSOR_BLOCKER = "sensor_blocker"
    const val NOTIF_VAULT = "notif_vault"
    const val CLIPBOARD_HISTORY = "clipboard_history"
    const val PRIVACY_RADAR = "privacy_radar"
    const val SECURITY_GUARD = "security_guard"
    const val DISPLAY_AOD_STUDIO = "display_aod_studio"
    const val SOUND_CALL_STUDIO = "sound_call_studio"
    const val GESTURES_STUDIO = "gestures_studio"
    const val DEVICE_CARE = "device_care"
    const val AD_BLOCK = "ad_block"
    const val AD_BLOCK_FIX = "ad_block_fix"
    const val AD_BLOCK_APPS = "ad_block_apps"
    const val AD_BLOCK_RULES = "ad_block_rules"
    const val AD_BLOCK_LOG = "ad_block_log"
    const val AD_BLOCK_LISTS = "ad_block_lists"
    // filter: a group of rules to show first (display, network, privacy, battery, notifications)
    const val APP_RULES = "app_rules?filter={filter}"
    fun appRules(filter: String? = null) = if (filter == null) "app_rules" else "app_rules?filter=$filter"
    const val APP_RULES_APP = "app_rules_app/{pkg}"
    fun appRulesApp(packageName: String) = "app_rules_app/$packageName"
    const val CHANGELOG = "changelog"
    const val SEARCH = "search"
    // focus: a setting key to scroll to (from search); "feature/<id>" alone still matches
    const val FEATURE = "feature/{id}?focus={focus}"
    fun feature(id: String) = "feature/$id"
}

private const val MEDIA_DIR = "/product/media"

data class BootStyle(
    val key: String,
    @StringRes val title: Int,
    @StringRes val summary: Int,
    val icon: ImageVector,
) {
    val isCustom: Boolean get() = key == HubSettings.BOOTANIM_CUSTOM

    /** The zip bootanimation plays for this style in the light or dark theme. */
    fun file(dark: Boolean): File {
        if (isCustom) return HubSettings.CUSTOM_BOOTANIM_FILE
        val stem = if (key == HubSettings.BOOTANIM_DEFAULT) "bootanimation" else "bootanimation-$key"
        val darkFile = File(MEDIA_DIR, "$stem-dark.zip")
        return if (dark && darkFile.exists()) darkFile else File(MEDIA_DIR, "$stem.zip")
    }
}

// The styles vendor/lineage/bootanimation/zeroone installs (ZEROONE_BOOTANIMATION_STYLES)
// plus the user-imported custom ZIP slot.
val BOOT_STYLES = listOf(
    BootStyle(HubSettings.BOOTANIM_DEFAULT, R.string.bootanim_default, R.string.bootanim_default_summary, Icons.Rounded.AutoAwesome),
    BootStyle("prism", R.string.bootanim_prism, R.string.bootanim_prism_summary, Icons.Rounded.Gradient),
    BootStyle("bloom", R.string.bootanim_bloom, R.string.bootanim_bloom_summary, Icons.Rounded.BlurOn),
    BootStyle("pulse", R.string.bootanim_pulse, R.string.bootanim_pulse_summary, Icons.Rounded.FavoriteBorder),
    BootStyle(HubSettings.BOOTANIM_CUSTOM, R.string.bootanim_custom, R.string.bootanim_custom_summary, Icons.Rounded.FolderZip),
)

/** The style bootanimation plays: the chosen one, or the default when it is not installed. */
fun currentBootStyle(): BootStyle {
    val key = HubSettings.bootAnimationStyle()
    return BOOT_STYLES.firstOrNull { it.key == key && HubSettings.bootAnimationInstalled(it.key) } ?: BOOT_STYLES.first()
}

data class AnimPreset(val key: String, @StringRes val title: Int, val icon: ImageVector)

// The presets WMShell's DefaultTransitionHandler knows
val ANIM_PRESETS = listOf(
    AnimPreset(HubSettings.PRESET_DEFAULT, R.string.anim_default, Icons.Rounded.Tune),
    AnimPreset("coloros", R.string.anim_coloros, Icons.Rounded.Waves),
    AnimPreset("ios", R.string.anim_ios, Icons.Rounded.PhoneIphone),
    AnimPreset("hyperos", R.string.anim_hyperos, Icons.Rounded.Water),
    AnimPreset("oneui", R.string.anim_oneui, Icons.Rounded.RoundedCorner),
    AnimPreset("turbo", R.string.anim_turbo, Icons.Rounded.Bolt),
)

fun animPreset(key: String): AnimPreset = ANIM_PRESETS.firstOrNull { it.key == key } ?: ANIM_PRESETS.first()

/** The icon of a feature page, by the name gen_hub_pages.py gives it. */
fun featureIcon(name: String): androidx.compose.ui.graphics.vector.ImageVector = when (name) {
    "GridView" -> Icons.Rounded.GridView
    "ViewModule" -> Icons.Rounded.ViewModule
    "ViewQuilt" -> Icons.Rounded.ViewQuilt
    "Lock" -> Icons.Rounded.Lock
    "Notifications" -> Icons.Rounded.Notifications
    "NotificationsActive" -> Icons.Rounded.NotificationsActive
    "AutoAwesome" -> Icons.Rounded.AutoAwesome
    "GraphicEq" -> Icons.Rounded.GraphicEq
    "Album" -> Icons.Rounded.Album
    "SmartButton" -> Icons.Rounded.SmartButton
    "Gradient" -> Icons.Rounded.Gradient
    "RadioButtonChecked" -> Icons.Rounded.RadioButtonChecked
    "Crop169" -> Icons.Rounded.Crop169
    "Crop75" -> Icons.Rounded.Crop75
    "Palette" -> Icons.Rounded.Palette
    else -> Icons.Rounded.Tune
}
