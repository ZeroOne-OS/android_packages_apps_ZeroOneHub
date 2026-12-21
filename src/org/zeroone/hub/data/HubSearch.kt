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
        /** Where the setting is, e.g. "Miscellaneous · Security". */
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
     * A hand-built screen: its title and summary strings, the route, an icon name and the title
     * strings of its settings. A setting's summary is its "<name>_summary" string when there is one.
     */
    private class Screen(
        val route: String,
        val title: String,
        val summary: String?,
        val icon: String,
        val settings: List<String> = emptyList(),
    )

    // Routes as in screens/Catalog.kt (kept as strings here so data/ does not depend on screens/)
    private val SCREENS = listOf(
        Screen("qs_style", "qs_style_title", "qs_style_summary", "Dashboard",
            listOf("zeroone_qs_tile_style_title", "zeroone_shade_layout_title", "zeroone_qs_cc_split_pulldown_title", "zeroone_qs_cc_labels_title")),
        Screen("qs_advanced", "qs_adv_title", "qs_adv_summary", "Dashboard"),
        Screen("qs_customizer", "qsc_title", "qsc_home_summary", "Dashboard",
            listOf("qsc_sec_grid", "qsc_sec_shape", "qsc_sec_colors", "qsc_sec_widgets", "qsc_widget_date_title")),
        Screen("dynamic_island_style", "di_nav_title", null, "RadioButtonChecked",
            listOf("di_theme_title", "di_enable_island_title", "di_enable_title", "di_manage_events_title",
                "di_notif_alerts_title", "di_compact_notif_title", "di_ongoing_title", "di_lockscreen_title", "di_excluded_apps_title")),
        Screen("animations", "anim_title", "hub_anim_studio_subtitle", "Animation",
            listOf("anim_screen_off_title", "anim_screen_on_title", "anim_apps_open_title",
                "anim_apps_close_title", "anim_apps_activity_title", "scroll_anim_title",
                "scroll_interp_title", "sound_enable_title", "sound_section_presets")),
        Screen("integrity", "integrity_title", null, "VerifiedUser",
            listOf("integrity_pi_title", "integrity_gphotos_title", "integrity_keybox_title", "duck_rkp_switch_title")),
        Screen("keybox_exclusions", "exclusions_title", "exclusions_summary", "VerifiedUser"),
        Screen("lock_studio", "lock_studio_title", "lock_studio_home_summary", "AutoAwesome",
            listOf("lock_studio_enable_title")),
        Screen("feature/lockscreen", "home_lockscreen_title", "home_lockscreen_summary", "Lock"),
        Screen("feature/notifications", "home_notifications_title", "home_notifications_summary", "NotificationsActive",
            listOf("notif_style_section_title")),
        Screen("heads_up", "headsup_title", "headsup_summary", "NotificationsActive",
            listOf("headsup_enable_title", "headsup_less_boring_title", "headsup_compact_title", "headsup_blur_title",
                "headsup_corner_radius_title", "headsup_timeout_title", "headsup_snooze_title", "headsup_blacklist_title", "headsup_stoplist_title")),
        Screen("volume_panel_style", "vol_style_title", "vol_style_summary", "VolumeUp",
            listOf("vol_style_left_title", "vol_app_volume_title")),
        Screen("back_arrow_style", "back_arrow_title", "back_arrow_home_summary", "Tune",
            listOf("back_arrow_color_title", "back_arrow_style_hyperos", "back_arrow_style_oneui",
                "back_arrow_style_coloros", "back_arrow_style_nothing", "back_arrow_style_ios_glass")),
        Screen("monet", "monet_title", "monet_summary", "Palette",
            listOf("monet_luminance_title", "monet_chroma_title", "monet_whole_palette_title", "monet_tint_bg_title",
                "monet_custom_bg_title", "monet_gradients_title")),
        Screen("icon_packs", "icon_packs_title", "icon_packs_home_summary", "GridView", listOf("colored_notif_icons_title")),
        Screen("fonts", "fonts_title", "fonts_summary", "FontDownload"),
        Screen("settings_style", "settings_style_title", "settings_style_summary", "Style",
            listOf("settings_show_hero_title", "settings_show_hub_title")),
        Screen("network_speed", "net_speed_title", "net_speed_home_summary", "Speed", listOf("net_speed_enable_title")),
        Screen("battery_icon_style", "bat_studio_title", "bat_studio_home_summary", "BatteryChargingFull",
            listOf("bat_style_ios", "bat_style_hyperos", "bat_style_oneui", "bat_style_prism",
                "bat_style_segments", "bat_style_gauge", "bat_style_squircle", "bat_style_portrait")),
        Screen("lyrics", "lyrics_title", "lyrics_summary", "Album",
            listOf("lyrics_enable_title", "lyrics_position_title", "lyrics_word_timing_title", "lyrics_hide_icon_title",
                "lyrics_translate_title", "lyrics_wifi_only_title")),
        Screen("feature/weather", "weather_title", null, "Tune"),
        Screen("boot_animation", "bootanim_title", "bootanim_summary", "RestartAlt", listOf("bootanim_custom_card_title")),
        Screen("auto_brightness_curve", "abc_title", "abc_home_summary", "BrightnessAuto",
            listOf("abc_auto_enable_title", "abc_curve_editor_title", "abc_global_shift_title")),
        Screen("haptics_studio", "haptics_studio_title", "haptics_studio_home_summary", "Vibration",
            listOf("haptics_master_title", "haptics_cat_touch_title", "haptics_cat_keyboard_title",
                "haptics_cat_notif_title", "haptics_cat_ring_title", "haptics_cat_alarm_title",
                "haptics_cat_media_title")),
        Screen("recents_style", "recents_style_title", "recents_style_home_summary", "ViewCarousel",
            listOf("recents_corner_ios", "recents_corner_hyperos", "recents_corner_oneui",
                "recents_corner_pixel", "recents_style_custom_slider_title")),
        Screen("app_refresh_rate", "app_rr_title", "app_rr_home_summary", "Speed"),
        Screen("display_color", "dcolor_title", "dcolor_home_summary", "Palette",
            listOf("dcolor_calibration_title", "dcolor_reading_title")),
        Screen("smart_app_display", "smart_disp_title", "smart_disp_home_summary", "ScreenRotation",
            listOf("smart_disp_pill_rotate", "smart_disp_pill_awake")),
        Screen("notification_filter", "nfilter_title", "nfilter_home_summary", "NotificationsOff",
            listOf("nfilter_cd_title", "nfilter_kw_title")),
        Screen("button_actions", "btn_actions_title", "btn_actions_home_summary", "TouchApp",
            listOf("btn_vol_music_title", "btn_cursor_title", "btn_torch_title")),
        Screen("charging_history", "ch_title", "ch_home_summary", "BatteryChargingFull",
            listOf("ch_curve_title", "ch_recent_title", "ch_insights_title")),
        Screen("idle_drain", "idle_title", "idle_home_summary", "Bedtime",
            listOf("idle_curve_title", "idle_recent_title")),
        Screen("sleep_mode", "sleep_title", "sleep_home_summary", "Bedtime",
            listOf("sleep_sec_schedule", "sleep_sec_actions")),
        Screen("smart_5g", "s5g_title", "s5g_home_summary", "NetworkCell",
            listOf("s5g_sec_rules", "s5g_keep_charging_title")),
        Screen("hotspot_guard", "hs_title", "hs_home_summary", "WifiTethering",
            listOf("hs_sec_data_limit", "hs_sec_idle_off")),
        Screen("auto_start", "autostart_title", "autostart_home_summary", "PowerSettingsNew"),
        Screen("zero_freeze", "freeze_title", "freeze_home_summary", "AcUnit",
            listOf("freeze_sec_delay", "freeze_sec_apps")),
        Screen("app_dpi", "dpi_title", "dpi_home_summary", "AspectRatio"),
        Screen("perf_profiles", "perf_title", "perf_home_summary", "Speed",
            listOf("perf_mode_eco", "perf_mode_balanced", "perf_mode_turbo")),
        Screen("sensor_blocker", "sblock_title", "sblock_home_summary", "SensorsOff"),
        Screen("notif_vault", "nvault_title", "nvault_home_summary", "Notifications",
            listOf("nvault_tab_retracted", "nvault_tab_pinned")),
        Screen("clipboard_history", "clip_hist_title", "clip_hist_home_summary", "ContentPaste"),
        Screen("privacy_radar", "pradar_title", "pradar_home_summary", "Radar"),
        Screen("security_guard", "sec_studio_title", "sec_studio_home_summary", "Security",
            listOf("sec_power_verify_title", "sec_usb_guard_title", "sec_downgrade_title",
                "sec_dns_title", "sec_radio_title", "sec_nfc_title", "sec_wl_title",
                "sec_tab_sandbox", "sec_tab_vpn", "sec_tab_recents", "sec_tab_incognito")),
        Screen("display_aod_studio", "daod_title", "daod_home_summary", "NightlightRound",
            listOf("daod_aod_title", "daod_extradim_title", "daod_bar_title",
                "daod_sp_title", "daod_cutout_title", "caff_tile_title")),
        Screen("sound_call_studio", "snd_title", "snd_home_summary", "GraphicEq",
            listOf("snd_multi_title", "snd_steps_header", "snd_sec_call", "snd_sec_headset",
                "snd_mono_title", "snd_auto_answer_title", "snd_spam_title")),
        Screen("gestures_studio", "gest_title", "gest_home_summary", "Gesture",
            listOf("gest_edge_title", "gest_bt_title", "gest_flip_dnd_title",
                "gest_chop_torch_title", "gest_shot_title")),
        Screen("device_care", "dcare_title", "dcare_home_summary", "HealthAndSafety",
            listOf("dcare_alert_title", "dcare_reboot_title", "dcare_large_title")),
        Screen("network_firewall", "firewall_title", "firewall_home_summary", "Security",
            listOf("firewall_pill_ghost", "firewall_pill_wifi", "firewall_pill_data")),
        Screen("clipboard_guard", "clip_guard_title", "clip_guard_home_summary", "ContentCopy",
            listOf("clip_auto_clear_title", "clip_per_app_title")),
        Screen("profile_backup", "profile_backup_title", "profile_backup_home_summary", "Backup",
            listOf("profile_export_title", "profile_import_title")),
        Screen("feature/misc", "home_misc_title", "home_misc_summary", "Tune"),
        Screen("app_spoof", "app_spoof_title", "app_spoof_summary", "Memory", listOf("app_spoof_enable_title")),
        Screen("dual_apps", "dual_apps_title", "dual_apps_summary", "ContentCopy"),
        Screen("revanced", "revanced_title", "revanced_home_summary", "PlayCircle", listOf("revanced_enable_title")),
        Screen("about", "home_about_changelog_title", "home_about_changelog_summary", "Info"),
        Screen("changelog", "changelog_title", "changelog_summary", "Info"),
    )

    private val SCREEN_PAGES = setOf("qs", "heads_up", "live_status", "dynamic_island")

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
                haystack = normalize((listOf(title, summary, path) + extra).filterNotNull().joinToString(" ")),
            )
        }

        // Hand-built screens and their main settings
        val revanced = HubSettings.revancedInstalled()
        SCREENS.forEach { s ->
            if (s.route == "revanced" && !revanced) return@forEach
            val title = string(context, s.title) ?: return@forEach
            add(title, string(context, s.summary), "", s.route, null, s.icon, listOf(string(en, s.title), string(en, s.summary)))
            s.settings.forEach { t ->
                val summaryName = t.removeSuffix("_title") + "_summary"
                add(string(context, t), string(context, summaryName), title, s.route, null, s.icon,
                    listOf(string(en, t), string(en, summaryName)))
            }
        }

        // Every setting on the feature pages
        FeatureSpec.pages(context).forEach { page ->
            val pageTitle = FeatureSpec.text(context, page.title) ?: return@forEach
            val route = if (page.id == "qs") "qs_style" else "feature/${page.id}"
            // qs and heads_up open their hand-built screens, already listed above
            if (page.id !in SCREEN_PAGES) add(pageTitle, null, "", route, null, page.icon, listOf(FeatureSpec.text(en, page.title)))
            page.sections.forEach { section ->
                val sectionTitle = FeatureSpec.text(context, section.title)
                val path = listOfNotNull(pageTitle, sectionTitle).joinToString(SEP)
                section.items.forEach { item ->
                    val title = FeatureSpec.text(context, item.title)
                    val summary = FeatureSpec.text(context, item.summary)?.takeIf { '%' !in it }
                    val extra = listOf(FeatureSpec.text(en, item.title), FeatureSpec.text(en, item.summary), FeatureSpec.text(en, section.title)) +
                        FeatureSpec.array(context, item.entries) + FeatureSpec.array(en, item.entries)
                    if (item.type == FeatureSpec.Type.PAGE) {
                        item.page?.let { target ->
                            val targetRoute = if (target == "heads_up") "heads_up" else "feature/$target"
                            add(title, summary, path, targetRoute, null, page.icon, extra)
                        }
                    } else {
                        val focusKey = if (page.id == "qs") null else item.key?.let { k -> item.flag?.let { "$k#$it" } ?: k }
                        add(title, summary, path, route, focusKey, page.icon, extra)
                    }
                }
            }
        }
        return out.values.toList()
    }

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
