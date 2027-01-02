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
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.PhoneIphone
import androidx.compose.material.icons.rounded.RoundedCorner
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.Water
import androidx.compose.ui.graphics.vector.ImageVector
import java.io.File
import org.zeroone.hub.R
import org.zeroone.hub.data.HubSettings

/** Where each page is in the navigation graph. */
object Routes {
    const val HOME = "home"
    const val SEARCH = "search"
    // focus: a setting key to scroll to (from search); "subject/<id>" alone still matches
    const val SUBJECT = "subject/{id}?focus={focus}"
    internal fun subject(subject: Subject, focus: String? = null) =
        "subject/${subject.id}" + if (focus == null) "" else "?focus=$focus"

    // Battery and performance
    const val PERF_PROFILES = "perf_profiles"
    const val PERF_APPS = "perf_apps"
    const val IDLE_DRAIN = "idle_drain"
    const val CHARGING_HISTORY = "charging_history"
    const val ZERO_FREEZE = "zero_freeze"
    const val SLEEP_MODE = "sleep_mode"
    const val BATTERY_ALERTS = "battery_alerts"
    const val WAKELOCKS = "wakelocks"

    // Sound and vibration
    const val VOLUME_STEPS = "volume_steps"
    const val HEADPHONES = "headphones"
    const val MONO_BALANCE = "mono_balance"
    const val HAPTICS_STUDIO = "haptics_studio"
    const val CALLS = "calls"
    const val BLOCKED_NUMBERS = "blocked_numbers"
    const val SEPARATE_SOUND = "separate_sound"

    // Display
    const val AUTO_BRIGHTNESS_CURVE = "auto_brightness_curve"
    const val EXTRA_DIM = "extra_dim"
    const val ADAPTIVE_TONE = "adaptive_tone"
    const val DISPLAY_COLOR = "display_color"
    const val MOTION_CUES = "motion_cues"
    const val SMART_PIXELS = "smart_pixels"

    // Network
    const val SMART_5G = "smart_5g"
    const val WIFI_REGION = "wifi_region"
    const val HOTSPOT_GUARD = "hotspot_guard"
    const val PRIVATE_DNS = "private_dns"
    const val RADIO_OFF = "radio_off"

    // Lock screen
    const val LOCK_STUDIO = "lock_studio"
    const val CHARGING_ANIMATION = "charging_animation"
    const val ALWAYS_ON = "always_on"
    const val AMBIENT_PICTURE = "ambient_picture"
    const val LOCK_INFO = "lock_info"
    const val WEATHER = "weather"
    const val UDFPS_LOOK = "udfps_look"
    const val FINGERPRINT_APPS = "fingerprint_apps"
    const val ONLINE_WALLPAPER = "online_wallpaper"

    // Status bar and Dynamic Island
    const val DYNAMIC_ISLAND_STYLE = "dynamic_island_style"
    const val BATTERY_ICON_STYLE = "battery_icon_style"
    const val NETWORK_SPEED = "network_speed"
    const val LYRICS = "lyrics"
    const val BATTERY_LINE = "battery_line"

    // Theme and icons
    const val SYSTEM_LOOK = "system_look"
    const val MONET = "monet"
    const val ICON_PACKS = "icon_packs"
    const val FONTS = "fonts"
    const val SETTINGS_STYLE = "settings_style"
    const val BOOT_ANIMATION = "boot_animation"
    const val POWER_MENU = "power_menu"

    // Notifications
    const val NOTIFICATION_STYLE = "notification_style"
    const val HEADS_UP = "heads_up"
    const val NOTIFICATION_FILTER = "notification_filter"
    const val NOTIF_VAULT = "notif_vault"

    // Quick Settings and volume
    const val QS_STYLE = "qs_style"
    const val QS_CUSTOMIZER = "qs_customizer"
    const val QS_OPENING = "qs_opening"
    const val QS_HEADER = "qs_header"
    const val QS_SLIDERS = "qs_sliders"
    const val VOLUME_PANEL_STYLE = "volume_panel_style"

    // Animations
    const val ANIM_SCREEN_OFF = "anim_screen_off"
    const val ANIM_SCREEN_ON = "anim_screen_on"
    const val LOCK_SOUNDS = "lock_sounds"
    const val ANIM_APPS = "anim_apps"
    const val RECENTS_STYLE = "recents_style"
    const val ANIM_SCROLL = "anim_scroll"
    const val ANIM_SPEED = "anim_speed"

    // Gestures and buttons
    const val BACK_ARROW_STYLE = "back_arrow_style"
    const val EDGE_SWIPES = "edge_swipes"
    const val BACK_TAP = "back_tap"
    const val MOTION_GESTURES = "motion_gestures"
    const val HARDWARE_BUTTONS = "hardware_buttons"
    const val SCREENSHOTS = "screenshots"

    // Apps
    // filter: a group of rules to show first (display, network, privacy, battery, notifications)
    const val APP_RULES = "app_rules?filter={filter}"
    fun appRules(filter: String? = null) = if (filter == null) "app_rules" else "app_rules?filter=$filter"
    const val APP_RULES_APP = "app_rules_app/{pkg}"
    fun appRulesApp(packageName: String) = "app_rules_app/$packageName"
    const val DUAL_APPS = "dual_apps"
    const val APP_SPOOF = "app_spoof"
    const val REVANCED = "revanced"

    // Privacy and security
    const val INTEGRITY = "integrity"
    const val KEYBOX_EXCLUSIONS = "keybox_exclusions"
    const val AD_BLOCK = "ad_block"
    const val AD_BLOCK_FIX = "ad_block_fix"
    const val AD_BLOCK_APPS = "ad_block_apps"
    const val AD_BLOCK_RULES = "ad_block_rules"
    const val AD_BLOCK_LOG = "ad_block_log"
    const val AD_BLOCK_LISTS = "ad_block_lists"
    const val PRIVACY_RADAR = "privacy_radar"
    const val CLIPBOARD_HISTORY = "clipboard_history"
    const val CLIPBOARD_GUARD = "clipboard_guard"

    // Phone
    const val STORAGE = "storage"
    const val PROFILE_BACKUP = "profile_backup"
    const val WEEKLY_RESTART = "weekly_restart"
    const val ROOT = "root"
    const val ABOUT = "about"
    const val CHANGELOG = "changelog"
    const val DEVICE_CHANGELOG = "changelog/device"

    /** A page of feature_pages.json; "feature/<id>" alone still matches. */
    const val FEATURE = "feature/{id}?focus={focus}"
    fun feature(id: String) = "feature/$id"

    /**
     * Pages earlier versions of the Hub had, and where their settings are now. Settings, tiles and
     * shortcuts made back then still ask for them.
     */
    private val MOVED = mapOf(
        "cat_interface" to HOME,
        "cat_privacy" to subject(Subject.PRIVACY),
        "cat_system" to HOME,
        "security_guard" to subject(Subject.PRIVACY),
        "display_aod_studio" to subject(Subject.DISPLAY),
        "sound_call_studio" to subject(Subject.SOUND),
        "gestures_studio" to subject(Subject.GESTURES),
        "button_actions" to subject(Subject.GESTURES),
        "device_care" to subject(Subject.PHONE),
        "animations" to subject(Subject.MOTION),
        "qs_advanced" to subject(Subject.SHADE),
        "app_refresh_rate" to appRules("display"),
        "smart_app_display" to appRules("display"),
        "app_dpi" to appRules("display"),
        "network_firewall" to appRules("network"),
        "sensor_blocker" to appRules("privacy"),
        "auto_start" to appRules(AUTO_START_TAB),
        feature("lockscreen") to subject(Subject.LOCK),
        feature("notifications") to subject(Subject.NOTIFICATIONS),
        feature("qs") to subject(Subject.SHADE),
        feature("misc") to HOME,
        feature("heads_up") to HEADS_UP,
        feature("live_status") to DYNAMIC_ISLAND_STYLE,
        feature("dynamic_island") to DYNAMIC_ISLAND_STYLE,
        feature("network_speed") to NETWORK_SPEED,
        feature("revanced") to REVANCED,
        feature("icon_packs") to ICON_PACKS,
        feature("weather") to WEATHER,
        feature("charging_animation") to CHARGING_ANIMATION,
        feature("lock_info") to LOCK_INFO,
        feature("monet") to MONET,
    )

    /** Where [page] is now. */
    fun now(page: String): String = MOVED[page] ?: page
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
