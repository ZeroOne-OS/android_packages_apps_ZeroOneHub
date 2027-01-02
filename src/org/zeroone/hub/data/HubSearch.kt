/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.data

import android.content.Context
import android.content.res.Configuration
import java.text.Normalizer
import java.util.Locale

/**
 * What the Hub's search looks through: every setting on the feature pages (feature_pages.json)
 * plus the hand-built screens and their main settings. Each entry also carries its English text,
 * so a search in English finds settings when the phone uses another language.
 */
object HubSearch {
    data class Entry(
        val title: String,
        val summary: String?,
        /** Where the setting is, e.g. "Sound and vibration · Calls". */
        val path: String,
        /** The page that opens it. */
        val route: String,
        /** A setting key on a feature page, to scroll to; null for a whole page. */
        val focus: String?,
        /** The feature page icon name (FeatureSpec), or a screen icon name. */
        val icon: String,
        internal val titleKey: String,
        internal val haystack: String,
    )

    /**
     * A page: its subject and title strings, the route, an icon name and the title strings of its
     * settings. A setting's summary is its "<name>_summary" or "<name>_sub" string when there is one.
     */
    private class Screen(
        val subject: String,
        val route: String,
        val title: String,
        val summary: String?,
        val icon: String,
        val settings: List<String> = emptyList(),
        /** The page this is a part of; then only its settings are listed. */
        val parent: String? = null,
        /** A constant of Settings.System; without it the system does not have this page. */
        val requires: String? = null,
    )

    private const val BATTERY = "menu_battery"
    private const val SOUND = "menu_sound"
    private const val DISPLAY = "sys2_display"
    private const val NETWORK = "hub_network"
    private const val LOCK = "home_lockscreen_title"
    private const val BAR = "menu_bar"
    private const val THEME = "menu_theme"
    private const val NOTIFICATIONS = "home_notifications_title"
    private const val SHADE = "menu_shade"
    private const val MOTION = "menu_motion"
    private const val GESTURES = "gest2_title"
    private const val APPS = "disp2_apps"
    private const val PRIVACY = "menu_privacy"
    private const val PHONE = "sys2_phone"

    // Routes as in screens/Catalog.kt and subjects as in screens/Subjects.kt (kept as strings here
    // so data/ does not depend on screens/)
    private val SUBJECTS = listOf(
        Screen(BATTERY, "subject/battery", BATTERY, "menu_battery_text", "BatteryChargingFull"),
        Screen(SOUND, "subject/sound", SOUND, "menu_sound_text", "VolumeUp"),
        Screen(DISPLAY, "subject/display", DISPLAY, "menu_display_text", "Brightness"),
        Screen(NETWORK, "subject/network", NETWORK, "menu_network_text", "Wifi"),
        Screen(LOCK, "subject/lock", LOCK, "menu_lock_text", "Lock"),
        Screen(BAR, "subject/bar", BAR, "menu_bar_text", "RadioButtonChecked"),
        Screen(THEME, "subject/theme", THEME, "menu_theme_text", "Palette"),
        Screen(NOTIFICATIONS, "subject/notifications", NOTIFICATIONS, "menu_notifications_text", "Notifications"),
        Screen(SHADE, "subject/shade", SHADE, "menu_shade_text", "Dashboard"),
        Screen(MOTION, "subject/motion", MOTION, "menu_motion_text", "Animation"),
        Screen(GESTURES, "subject/gestures", GESTURES, "menu_gestures_text", "Gesture"),
        Screen(APPS, "subject/apps", APPS, "menu_apps_text", "Apps"),
        Screen(PRIVACY, "subject/privacy", PRIVACY, "menu_privacy_text", "Shield"),
        Screen(PHONE, "subject/phone", PHONE, "menu_phone_text", "Smartphone"),
    )

    private val SCREENS = listOf(
        Screen(BATTERY, "perf_profiles", "sys2_profile", "menu_profile_text", "Bolt",
            listOf("perf_mode_eco", "perf_mode_balanced", "perf_mode_turbo")),
        Screen(BATTERY, "perf_apps", "sys2_profile_apps", "menu_profile_apps_text", "Speed"),
        Screen(BATTERY, "idle_drain", "idle_title", "idle_home_summary", "Bedtime",
            listOf("idle_curve_title", "idle_recent_title")),
        Screen(BATTERY, "charging_history", "ch_title", "ch_home_summary", "BatteryChargingFull",
            listOf("ch_curve_title", "ch_recent_title", "ch_insights_title")),
        Screen(BATTERY, "zero_freeze", "menu_freeze", "freeze_home_summary", "AcUnit",
            listOf("freeze_title", "freeze_after", "freeze_apps", "freeze_now")),
        Screen(BATTERY, "sleep_mode", "sleep_title", "sleep_home_summary", "Bedtime",
            listOf("sleep_sec_schedule", "sleep_sec_actions")),
        Screen(BATTERY, "battery_alerts", "care2_alerts", "menu_alerts_text", "NotificationsActive"),
        Screen(BATTERY, "wakelocks", "menu_wakelocks", "menu_wakelocks_text", "Bedtime", listOf("sec2_wl")),

        Screen(SOUND, "volume_steps", "snd2_steps", "menu_steps_text", "VolumeUp"),
        Screen(SOUND, "headphones", "snd2_headset", "menu_headphones_text", "Headphones",
            listOf("snd2_safe", "snd2_open")),
        Screen(SOUND, "mono_balance", "menu_mono", "menu_mono_text", "Headphones", listOf("snd2_mono", "snd2_balance")),
        Screen(SOUND, "separate_sound", "sepsound_title", "sepsound_text", "Headphones", listOf("sepsound_switch"),
            requires = "SEPARATE_APP_SOUND_ENABLED"),
        Screen(SOUND, "haptics_studio", "haptics_studio_title", "haptics_studio_home_summary", "Vibration",
            listOf("haptics_master_title", "haptics_cat_touch_title", "haptics_cat_keyboard_title",
                "haptics_cat_notif_title", "haptics_cat_ring_title", "haptics_cat_alarm_title",
                "haptics_cat_media_title")),
        Screen(SOUND, "calls", "snd2_calls", "menu_calls_text", "Call",
            listOf("snd2_vib_connect", "snd2_vib_end", "snd2_flip", "snd2_answer")),
        Screen(SOUND, "blocked_numbers", "snd2_block", "menu_block_text", "Call"),

        Screen(DISPLAY, "auto_brightness_curve", "abc_title", "abc_home_summary", "BrightnessAuto",
            listOf("abc_auto_enable_title", "abc_curve_editor_title", "abc_global_shift_title")),
        Screen(DISPLAY, "extra_dim", "disp2_dim", "menu_dim_text", "NightlightRound", listOf("disp2_dim_when")),
        Screen(DISPLAY, "adaptive_tone", "dcolor_tone_title", "menu_tone_text", "Brightness",
            listOf("dcolor_tone_warmth")),
        Screen(DISPLAY, "display_color", "menu_screen_colors", "menu_screen_colors_text", "Palette",
            listOf("dcolor_calibration_title")),
        Screen(DISPLAY, "motion_cues", "mc_title", "mc_home_summary", "Animation",
            listOf("mc_auto_hide_title", "mc_sensitivity_title", "mc_range_title", "mc_density_title",
                "mc_size_title", "mc_opacity_title", "mc_color_title")),
        Screen(DISPLAY, "smart_pixels", "disp2_sp", "menu_pixels_text", "GridView"),

        Screen(NETWORK, "smart_5g", "s5g_title", "s5g_home_summary", "NetworkCell",
            listOf("s5g_sec_rules", "s5g_keep_charging_title")),
        Screen(NETWORK, "wifi_region", "wifi_reg_title", "wifi_reg_home_summary", "Wifi",
            listOf("wifi_reg_hero_title", "wifi_reg_presets_title", "wifi_reg_custom_title")),
        Screen(NETWORK, "hotspot_guard", "hs_title", "hs_home_summary", "WifiTethering",
            listOf("hs_sec_data_limit", "hs_sec_idle_off")),
        Screen(NETWORK, "private_dns", "sec2_dns", "menu_dns_text", "Wifi",
            listOf("sec2_dns_wifi", "sec2_dns_mobile", "sec2_captive")),
        Screen(NETWORK, "radio_off", "menu_radio_off", "menu_radio_off_text", "Wifi",
            listOf("sec2_wifi_idle", "sec2_bt_idle", "sec2_nfc_off")),

        Screen(LOCK, "lock_studio", "lock_studio_title", "menu_lock_studio", "AutoAwesome",
            listOf("lock_studio_enable_title", "ls_long_press")),
        Screen(LOCK, "charging_animation", "f_charging_animation_title", "chg_summary", "BatteryChargingFull",
            listOf("chg_ripple", "chg_bolt", "chg_edge", "chg_liquid", "chg_orbit", "chg_bloom", "chg_particles",
                "chg_aurora", "chg_current", "chg_number", "chg_dots")),
        Screen(LOCK, "always_on", "disp2_aod", null, "NightlightRound"),
        Screen(LOCK, "ambient_picture", "ambp_title", "ambp_text", "Palette",
            listOf("ambp_picture", "ambp_subject", "ambp_outline", "ambp_dots", "ambp_window", "ambp_clock",
                "ambp_strip", "ambp_sticker", "ambp_source", "ambp_cut", "ambp_brightness", "ambp_when",
                "ambp_night", "ambp_dim_wallpaper"),
            requires = "AMBIENT_PICTURE_STYLE"),
        Screen(LOCK, "lock_info", "lock_info_title", "menu_lock_info_text", "Lock",
            listOf("lock_info_battery", "lock_info_volume", "lock_info_cpu", "lock_info_gpu",
                "lock_info_temperature", "lock_info_aod_title")),
        Screen(LOCK, "weather", "weather_title", null, "Tune", listOf("weather_on_lockscreen")),
        Screen(LOCK, "udfps_look", "udfps_look_title", "udfps_look_text", "Lock",
            listOf("udfps_look_icon", "udfps_look_animation", "udfps_look_picture", "udfps_look_ambient")),
        Screen(LOCK, "fingerprint_apps", "fpapps_title", "fpapps_text", "Lock", listOf("fpapps_switch", "fpapps_hold"),
            requires = "FINGERPRINT_APPS"),
        Screen(LOCK, "online_wallpaper", "onwall_title", "onwall_text", "Palette",
            listOf("onwall_switch", "onwall_interval", "onwall_unmetered", "onwall_source"),
            requires = "ONLINE_WALLPAPER_ENABLED"),

        Screen(BAR, "dynamic_island_style", "di_nav_title", "menu_island_text", "RadioButtonChecked",
            listOf("di_look_title", "di_open_title", "di_theme_title", "di_place_clock", "di_width_title",
                "di_notif_alerts_title", "di_compact_notif_title", "di_lockscreen_title", "di_excluded_apps_title")),
        Screen(BAR, "battery_icon_style", "bat2_title", "bat_studio_home_summary", "BatteryChargingFull",
            listOf("bat_style_ios", "bat_style_hyperos", "bat_style_oneui", "bat_style_prism",
                "bat_style_segments", "bat_style_gauge", "bat_style_squircle", "bat_style_portrait", "bat2_size")),
        Screen(BAR, "network_speed", "net_speed_title", "net_speed_home_summary", "Speed",
            listOf("net_speed_enable_title", "net_speed_style_two_way", "net_speed_style_capsule", "net_speed_style_bars",
                "net_speed_style_wave", "net_speed_side", "net_speed_count", "net_speed_unit", "net_speed_size",
                "net_speed_hide")),
        Screen(BAR, "subject/bar", "colored_notif_icons_title", "colored_notif_icons_summary", "Notifications", parent = BAR),
        Screen(BAR, "lyrics", "lyrics_title", "lyrics_summary", "Album",
            listOf("lyrics_enable_title", "lyrics_position_title", "lyrics_word_timing_title", "lyrics_hide_icon_title",
                "lyrics_translate_title", "lyrics_wifi_only_title")),
        Screen(BAR, "battery_line", "menu_battery_line", "menu_battery_line_text", "BatteryChargingFull"),

        Screen(THEME, "system_look", "hub_master_style_title", "hub_master_style_subtitle", "Style",
            listOf("hub_master_style_m3", "hub_master_style_glass", "hub_master_style_acrylic")),
        Screen(THEME, "monet", "home_theme_colors_title", "home_theme_colors_summary", "Palette",
            listOf("monet_title", "monet_luminance_title", "monet_chroma_title", "monet_whole_palette_title",
                "monet_tint_bg_title", "monet_custom_bg_title")),
        Screen(THEME, "icon_packs", "icon_packs_title", "icon_packs_home_summary", "GridView"),
        Screen(THEME, "subject/theme", "settings_style_app_icons_title", "settings_style_app_icons_summary", "Apps",
            parent = THEME),
        Screen(THEME, "fonts", "fonts_title", "fonts_summary", "FontDownload"),
        Screen(THEME, "settings_style", "settings_style_title", "settings_style_summary", "Style",
            listOf("hub_style_title", "settings_style_layout_section", "hub_menu_title", "settings_style_icon_section")),
        Screen(THEME, "boot_animation", "bootanim_title", "bootanim_summary", "RestartAlt",
            listOf("bootanim_custom_card_title")),
        Screen(THEME, "power_menu", "pmenu_title", "pmenu_text", "RestartAlt",
            listOf("pmenu_slider", "pmenu_dial", "pmenu_side", "pmenu_hold", "pmenu_sheet", "pmenu_letters",
                "pmenu_console", "pmenu_confirm", "pmenu_advanced", "pmenu_restart_ui"),
            requires = "POWER_MENU_STYLE"),

        Screen(NOTIFICATIONS, "notification_style", "notif_style_section_title", null, "Notifications"),
        Screen(NOTIFICATIONS, "heads_up", "headsup_title", "headsup_summary", "NotificationsActive",
            listOf("headsup_enable_title", "headsup_less_boring_title", "headsup_compact_title", "headsup_blur_title",
                "headsup_corner_radius_title", "headsup_timeout_title", "headsup_snooze_title",
                "headsup_blacklist_title", "headsup_stoplist_title")),
        Screen(NOTIFICATIONS, "subject/notifications", "menu_island_popups", null, "RadioButtonChecked",
            parent = NOTIFICATIONS),
        Screen(NOTIFICATIONS, "notification_filter", "nfilter_title", "nfilter_home_summary", "NotificationsOff",
            listOf("nfilter_cd_title", "nfilter_kw_title")),
        Screen(NOTIFICATIONS, "notif_vault", "nvault_title", "nvault_home_summary", "Notifications",
            listOf("nvault_tab_retracted", "nvault_tab_pinned")),

        Screen(SHADE, "qs_style", "menu_qs_style", "qs_style_summary", "Dashboard",
            listOf("qst_style", "qsh_icon_shape", "qsh_tile_style", "qsh_animation")),
        Screen(SHADE, "qs_customizer", "qst_title", "menu_tiles_text", "GridView",
            listOf("qst_ready", "qst_columns", "qst_size", "qst_labels", "qst_shape", "qst_morph", "qst_opacity",
                "qst_rim", "qst_card_media", "qst_card_sliders", "qst_card_ringer", "qst_info", "qst_footer",
                "qst_order_title")),
        Screen(SHADE, "qs_opening", "menu_qs_opening", "menu_qs_opening_text", "Dashboard", listOf("qsh_opening")),
        Screen(SHADE, "qs_header", "qsh_header", null, "Dashboard", listOf("qsh_show")),
        Screen(SHADE, "volume_panel_style", "vol_style_title", "vol_style_summary", "VolumeUp",
            listOf("vol_percentage_title", "vol_style_left_title", "vol_app_volume_title")),
        Screen(SHADE, "qs_sliders", "menu_sliders", "menu_sliders_text", "Tune",
            listOf("qsh_slider_brightness", "qsh_slider_volume", "qsh_slider_size")),

        Screen(MOTION, "anim_screen_off", "menu_screen_off", "anim_screen_off_title", "Animation"),
        Screen(MOTION, "anim_screen_on", "menu_screen_on", "anim_screen_on_title", "Animation"),
        Screen(MOTION, "lock_sounds", "menu_lock_sounds", "sound_enable_title", "VolumeUp", listOf("sound_section_presets")),
        Screen(MOTION, "anim_apps", "menu_app_animations", null, "Animation",
            listOf("anim_apps_open_title", "anim_apps_close_title", "anim_apps_activity_title")),
        Screen(MOTION, "recents_style", "recents_style_title", "recents_style_home_summary", "ViewCarousel",
            listOf("recents_corner_ios", "recents_corner_hyperos", "recents_corner_oneui",
                "recents_corner_pixel", "recents_style_custom_slider_title")),
        Screen(MOTION, "anim_scroll", "anim_tab_scrolling", "scroll_anim_title", "Animation", listOf("scroll_interp_title")),
        Screen(MOTION, "anim_speed", "menu_anim_speed", null, "Speed"),

        Screen(GESTURES, "back_arrow_style", "back_arrow_title", "back_arrow_home_summary", "Gesture",
            listOf("back_arrow_color_title", "back_arrow_style_hyperos", "back_arrow_style_oneui",
                "back_arrow_style_coloros", "back_arrow_style_nothing", "back_arrow_style_ios_glass")),
        Screen(GESTURES, "edge_swipes", "gest2_edge", "menu_edge_text", "Gesture"),
        Screen(GESTURES, "back_tap", "gest2_tap", "menu_tap_text", "Gesture"),
        Screen(GESTURES, "motion_gestures", "menu_face_down", "menu_face_down_text", "Gesture",
            listOf("gest2_flip", "gest2_chop")),
        Screen(GESTURES, "hardware_buttons", "menu_buttons", "menu_buttons_text", "VolumeUp",
            listOf("gest2_skip", "gest2_wake", "gest2_cursor", "gest2_torch")),
        Screen(GESTURES, "screenshots", "gest2_shots", "menu_shots_text", "Screenshot",
            listOf("gest2_shot_sound", "gest2_shot_clean")),

        Screen(APPS, "app_rules", "rules_title", "priv2_rules_sub", "Rule"),
        Screen(APPS, "app_rules?filter=display", "rules_filter_display", null, "Rule",
            listOf("rules_rate", "rules_rotate", "rules_awake", "rules_orientation", "rules_cutout", "rules_reading",
                "rules_app_size", "rules_text_size"), parent = "rules_title"),
        Screen(APPS, "app_rules?filter=network", "rules_filter_network", null, "Rule",
            listOf("rules_net_all", "rules_net_wifi", "rules_net_data", "rules_net_bg", "rules_net_vpn"),
            parent = "rules_title"),
        Screen(APPS, "app_rules?filter=privacy", "rules_filter_privacy", null, "Rule",
            listOf("rules_clipboard", "rules_sensors", "rules_recents", "rules_keyboard", "rules_empty"),
            parent = "rules_title"),
        Screen(APPS, "app_rules?filter=battery", "rules_filter_battery", null, "Rule",
            listOf("rules_freeze"), parent = "rules_title"),
        Screen(APPS, "app_rules?filter=autostart", "rules_auto_start", "rules_auto_start_sub", "Rule",
            listOf("rules_auto_start"), parent = "rules_title"),
        Screen(APPS, "app_rules?filter=notifications", "rules_filter_notifications", null, "Rule",
            listOf("rules_alert"), parent = "rules_title"),
        Screen(APPS, "dual_apps", "dual_apps_title", "dual_apps_summary", "ContentCopy"),
        Screen(APPS, "subject/apps", "sidebar_title", "sidebar_summary", "Apps", parent = APPS),
        Screen(APPS, "app_spoof", "app_spoof_title", "app_spoof_summary", "Memory", listOf("app_spoof_enable_title")),
        Screen(APPS, "revanced", "revanced_title", "revanced_home_summary", "PlayCircle", listOf("revanced_enable_title")),

        Screen(PRIVACY, "integrity", "integrity_title", "hub_integrity_text", "VerifiedUser",
            listOf("integrity_pi_title", "integrity_gphotos_title", "integrity_keybox_title", "duck_rkp_switch_title")),
        Screen(PRIVACY, "keybox_exclusions", "exclusions_title", "exclusions_summary", "VerifiedUser"),
        Screen(PRIVACY, "subject/privacy", "cloax_title", "cloax_summary", "Lock", parent = PRIVACY),
        Screen(PRIVACY, "ad_block", "ab_title", "ab_home_summary", "Shield", listOf("ab_level", "ab_ways", "ab_vpn")),
        Screen(PRIVACY, "ad_block_fix", "ab_fix", "ab_fix_row", "Shield", parent = "ab_title"),
        Screen(PRIVACY, "ad_block_apps", "ab_apps", "ab_apps_row", "Shield", parent = "ab_title"),
        Screen(PRIVACY, "ad_block_rules", "ab_rules", "ab_rules_row", "Shield", parent = "ab_title"),
        Screen(PRIVACY, "ad_block_log", "ab_log", "ab_log_row", "Shield", parent = "ab_title"),
        Screen(PRIVACY, "ad_block_lists", "ab_lists", "ab_lists_sub", "Shield", listOf("ab_auto", "ab_own_list"),
            parent = "ab_title"),
        Screen(PRIVACY, "privacy_radar", "pradar_title", "pradar_home_summary", "Radar"),
        Screen(PRIVACY, "clipboard_history", "clip_hist_title", "clip_hist_home_summary", "ContentPaste"),
        Screen(PRIVACY, "clipboard_guard", "menu_clip_clear", "menu_clip_clear_text", "ContentCopy",
            listOf("clip2_after", "clip_clear_now")),

        Screen(PHONE, "storage", "care2_storage", "menu_storage_text", "Storage", listOf("care2_clean", "care2_large")),
        Screen(PHONE, "profile_backup", "profile_backup_title", "profile_backup_home_summary", "Backup",
            listOf("profile_export_title", "profile_import_title", "profile_reset_title", "profile_reset_desc")),
        Screen(PHONE, "weekly_restart", "care2_restart", null, "RestartAlt"),
        Screen(PHONE, "root", "root_title", "root_summary", "Key", listOf("root_manager")),
        Screen(PHONE, "about", "home_about_changelog_title", "home_about_changelog_summary", "Info"),
        Screen(PHONE, "changelog", "changelog_source", "changelog_source_summary", "Info"),
        Screen(PHONE, "changelog/device", "changelog_device", "changelog_device_summary", "Info"),
    )

    /** What a page was called before, and short names people type; found but not shown. */
    private val OTHER_NAMES = mapOf(
        "idle_drain" to "Idle Drain Deep Sleep",
        "zero_freeze" to "ZeroFreeze",
        "haptics_studio" to "Haptics",
        "hotspot_guard" to "Hotspot Guard",
        "always_on" to "AOD",
        "ambient_picture" to "AOD wallpaper",
        "lyrics" to "Status bar lyrics",
        "battery_line" to "Battery indicator bar ring",
        "system_look" to "System look",
        "monet" to "Monet engine",
        "icon_packs" to "System icon packs",
        "fonts" to "System fonts",
        "heads_up" to "Heads-up notifications",
        "notification_filter" to "Smart cooldown Promo filter",
        "notif_vault" to "Notification Vault",
        "subject/shade" to "QS Control Center",
        "qs_customizer" to "QS Studio",
        "recents_style" to "Recents",
        "app_rules" to "Firewall sensors",
        "app_spoof" to "GPU CPU spoof",
        "motion_cues" to "Motion sickness Vehicle car travel mabuk perjalanan",
    )

    private const val SEP = " · "

    /** Builds the index; reads resources, so call it off the main thread. */
    fun build(context: Context): List<Entry> {
        val en = runCatching {
            context.createConfigurationContext(Configuration(context.resources.configuration).apply { setLocale(Locale.ENGLISH) })
        }.getOrDefault(context)
        val out = LinkedHashMap<String, Entry>()

        fun add(title: String?, summary: String?, path: String, route: String, focus: String?, icon: String, extra: List<String?>) {
            if (title.isNullOrBlank()) return
            // A page is listed once, however many places link to it
            val id = if (path.isEmpty()) route else "$route|${focus ?: title}"
            if (id in out) return
            out[id] = Entry(
                title = title,
                summary = summary?.takeIf { it.isNotBlank() },
                path = path,
                route = route,
                focus = focus,
                icon = icon,
                titleKey = normalize(title),
                haystack = normalize((listOf(title, summary, path, OTHER_NAMES[route]) + extra).filterNotNull().joinToString(" ")),
            )
        }

        SUBJECTS.forEach { s ->
            add(string(context, s.title), string(context, s.summary), "", s.route, null, s.icon,
                listOf(string(en, s.title), string(en, s.summary)))
        }

        // Hand-built screens and their main settings
        val revanced = HubSettings.revancedInstalled()
        val hasZeroEngine = ZeroEngineGames.launchIntent(context) != null
        SCREENS.forEach { s ->
            if (s.route == "revanced" && !revanced) return@forEach
            if (s.route == "root" && !RootSwitch.available()) return@forEach
            if (hasZeroEngine && (s.route == "perf_profiles" || s.route == "perf_apps")) return@forEach
            if ((s.route == "udfps_look" || s.route == "fingerprint_apps") && !UdfpsLook.available(context)) return@forEach
            if (s.requires != null && !FeatureSpec.frameworkHas(s.requires)) return@forEach
            val title = string(context, s.title) ?: return@forEach
            val subject = string(context, s.subject)
            val inSubject = s.parent == s.subject
            val path = listOfNotNull(
                subject, if (inSubject) null else string(context, s.parent), if (inSubject) null else title,
            ).joinToString(SEP)
            // A row on the subject's own page is a setting, not a page
            if (s.parent == null || inSubject) {
                add(title, string(context, s.summary), if (inSubject) path else "", s.route, null, s.icon,
                    listOf(string(en, s.title), string(en, s.summary)))
            }
            s.settings.forEach { t ->
                val summaryName = summaryNames(t).firstOrNull { string(en, it) != null }
                add(string(context, t), string(context, summaryName), path, s.route, null, s.icon,
                    listOf(string(en, t), string(en, summaryName)))
            }
        }

        if (hasZeroEngine) {
            val batteryPath = string(context, BATTERY).orEmpty()
            add(
                string(context, "menu_zeroengine_title"),
                string(context, "menu_zeroengine_text"),
                batteryPath,
                "subject/battery",
                null,
                "Bolt",
                listOf(
                    string(en, "menu_zeroengine_title"),
                    string(en, "menu_zeroengine_text"),
                    "performance profile speed thermal game",
                ),
            )
        }

        // Every setting on the feature pages
        FeatureSpec.pages(context).forEach { page ->
            val pageTitle = FeatureSpec.text(context, page.title) ?: return@forEach
            val subject = SUBJECTS.firstOrNull { it.route == "subject/${page.subject}" }?.let { string(context, it.title) }
            val route = page.route ?: "feature/${page.id}"
            // Those with a route of their own open a page listed above
            if (page.route == null) add(pageTitle, null, "", route, null, page.icon, listOf(FeatureSpec.text(en, page.title)))
            page.sections.forEach { section ->
                val sectionTitle = FeatureSpec.text(context, section.title)
                val path = listOfNotNull(subject, pageTitle, sectionTitle).distinct().joinToString(SEP)
                section.items.forEach { item ->
                    // A link to a page that is listed itself
                    if (item.type == FeatureSpec.Type.PAGE && item.key == null) return@forEach
                    val summary = FeatureSpec.text(context, item.summary)?.takeIf { '%' !in it }
                    val extra = listOf(FeatureSpec.text(en, item.title), FeatureSpec.text(en, item.summary), FeatureSpec.text(en, section.title)) +
                        FeatureSpec.array(context, item.entries) + FeatureSpec.array(en, item.entries)
                    val focus = item.key?.let { k -> item.flag?.let { "$k#$it" } ?: k }
                    add(FeatureSpec.text(context, item.title), summary, path, route, focus, page.icon, extra)
                }
            }
        }
        return out.values.toList()
    }

    private fun summaryNames(title: String) = listOf(title.removeSuffix("_title") + "_summary", title + "_sub")

    /** Entries holding every word of [query], best matches (in the title, at a word start) first. */
    fun search(index: List<Entry>, query: String): List<Entry> {
        val q = normalize(query)
        val words = q.split(' ').filter { it.isNotEmpty() }
        if (words.isEmpty()) return emptyList()
        return index.asSequence()
            .filter { e -> words.all { it in e.haystack } }
            .sortedBy { e ->
                when {
                    e.titleKey.startsWith(q) -> 0
                    e.titleKey.contains(" $q") -> 1
                    e.titleKey.contains(q) -> 2
                    words.all { it in e.titleKey } -> 3
                    else -> 4
                }
            }
            .take(80)
            .toList()
    }

    private fun string(context: Context, name: String?): String? {
        if (name == null) return null
        val id = context.resources.getIdentifier(name, "string", context.packageName)
        return if (id == 0) null else context.getString(id).takeIf { '%' !in it }
    }

    private val MARKS = "\\p{Mn}+".toRegex()
    private val NON_WORD = "[^\\p{L}\\p{N}]+".toRegex()

    /** Lower case, no accents, words split by single spaces. */
    private fun normalize(s: String): String =
        Normalizer.normalize(s.lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(MARKS, "")
            .replace(NON_WORD, " ")
            .trim()
}
