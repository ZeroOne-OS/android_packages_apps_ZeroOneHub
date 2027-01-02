/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.ui.graphics.vector.ImageVector
import org.zeroone.hub.R
import org.zeroone.support.expressive.FieldTone

/**
 * What the Hub is about: every setting belongs to one of these, and to one only. They are named
 * after what one sees or uses on the phone, not after how a feature works. Settings that are part
 * of another subject to some people are linked at the end of a subject's page.
 */
internal enum class Subject(
    val id: String,
    @StringRes val title: Int,
    /** A few of the things inside, which says more than a sentence about them. */
    @StringRes val text: Int,
    val icon: ImageVector,
    val tone: FieldTone,
) {
    BATTERY("battery", R.string.menu_battery, R.string.menu_battery_text, Icons.Rounded.BatteryChargingFull, FieldTone.COOL),
    SOUND("sound", R.string.menu_sound, R.string.menu_sound_text, Icons.Rounded.VolumeUp, FieldTone.TERTIARY),
    DISPLAY("display", R.string.sys2_display, R.string.menu_display_text, Icons.Rounded.Brightness6, FieldTone.WARM),
    NETWORK("network", R.string.hub_network, R.string.menu_network_text, Icons.Rounded.Wifi, FieldTone.PRIMARY),
    LOCK("lock", R.string.home_lockscreen_title, R.string.menu_lock_text, Icons.Rounded.Lock, FieldTone.TERTIARY),
    BAR("bar", R.string.menu_bar, R.string.menu_bar_text, Icons.Rounded.RadioButtonChecked, FieldTone.COOL),
    THEME("theme", R.string.menu_theme, R.string.menu_theme_text, Icons.Rounded.Palette, FieldTone.WARM),
    NOTIFICATIONS(
        "notifications", R.string.home_notifications_title, R.string.menu_notifications_text,
        Icons.Rounded.Notifications, FieldTone.PRIMARY,
    ),
    SHADE("shade", R.string.menu_shade, R.string.menu_shade_text, Icons.Rounded.Dashboard, FieldTone.TERTIARY),
    MOTION("motion", R.string.menu_motion, R.string.menu_motion_text, Icons.Rounded.Animation, FieldTone.COOL),
    GESTURES("gestures", R.string.gest2_title, R.string.menu_gestures_text, Icons.Rounded.Gesture, FieldTone.NEUTRAL),
    APPS("apps", R.string.disp2_apps, R.string.menu_apps_text, Icons.Rounded.Apps, FieldTone.PRIMARY),
    PRIVACY("privacy", R.string.menu_privacy, R.string.menu_privacy_text, Icons.Rounded.Shield, FieldTone.WARM),
    PHONE("phone", R.string.sys2_phone, R.string.menu_phone_text, Icons.Rounded.Smartphone, FieldTone.NEUTRAL),
    ;

    companion object {
        fun of(id: String?): Subject? = entries.firstOrNull { it.id == id }

        /** What a page of the Hub belongs to; its color goes on there. */
        fun ofPage(route: String): Subject? = PAGES.entries.firstOrNull { route in it.value }?.key
    }
}

/** The pages that need no more than their name to be opened. */
private val PAGES: Map<Subject, Set<String>> = mapOf(
    Subject.BATTERY to setOf(
        Routes.PERF_PROFILES, Routes.PERF_APPS, Routes.IDLE_DRAIN, Routes.CHARGING_HISTORY, Routes.ZERO_FREEZE,
        Routes.SLEEP_MODE, Routes.BATTERY_ALERTS, Routes.WAKELOCKS,
    ),
    Subject.SOUND to setOf(
        Routes.VOLUME_STEPS, Routes.HEADPHONES, Routes.MONO_BALANCE, Routes.HAPTICS_STUDIO, Routes.CALLS,
        Routes.BLOCKED_NUMBERS, Routes.SEPARATE_SOUND,
    ),
    Subject.DISPLAY to setOf(
        Routes.AUTO_BRIGHTNESS_CURVE, Routes.EXTRA_DIM, Routes.ADAPTIVE_TONE, Routes.DISPLAY_COLOR,
        Routes.MOTION_CUES, Routes.SMART_PIXELS,
    ),
    Subject.NETWORK to setOf(Routes.SMART_5G, Routes.WIFI_REGION, Routes.HOTSPOT_GUARD, Routes.PRIVATE_DNS, Routes.RADIO_OFF),
    Subject.LOCK to setOf(
        Routes.LOCK_STUDIO, Routes.CHARGING_ANIMATION, Routes.ALWAYS_ON, Routes.AMBIENT_PICTURE,
        Routes.LOCK_INFO, Routes.WEATHER,
        Routes.UDFPS_LOOK, Routes.FINGERPRINT_APPS, Routes.ONLINE_WALLPAPER,
    ),
    Subject.BAR to setOf(
        Routes.DYNAMIC_ISLAND_STYLE, Routes.BATTERY_ICON_STYLE, Routes.NETWORK_SPEED, Routes.LYRICS,
        Routes.BATTERY_LINE,
    ),
    Subject.THEME to setOf(
        Routes.SYSTEM_LOOK, Routes.MONET, Routes.ICON_PACKS, Routes.FONTS, Routes.SETTINGS_STYLE,
        Routes.BOOT_ANIMATION, Routes.POWER_MENU,
    ),
    Subject.NOTIFICATIONS to setOf(
        Routes.NOTIFICATION_STYLE, Routes.HEADS_UP, Routes.NOTIFICATION_FILTER, Routes.NOTIF_VAULT,
    ),
    Subject.SHADE to setOf(
        Routes.QS_STYLE, Routes.QS_CUSTOMIZER, Routes.QS_OPENING, Routes.QS_HEADER, Routes.QS_SLIDERS,
        Routes.VOLUME_PANEL_STYLE,
    ),
    Subject.MOTION to setOf(
        Routes.ANIM_SCREEN_OFF, Routes.ANIM_SCREEN_ON, Routes.LOCK_SOUNDS, Routes.ANIM_APPS, Routes.RECENTS_STYLE,
        Routes.ANIM_SCROLL, Routes.ANIM_SPEED,
    ),
    Subject.GESTURES to setOf(
        Routes.BACK_ARROW_STYLE, Routes.EDGE_SWIPES, Routes.BACK_TAP, Routes.MOTION_GESTURES,
        Routes.HARDWARE_BUTTONS, Routes.SCREENSHOTS,
    ),
    Subject.APPS to setOf(Routes.DUAL_APPS, Routes.APP_SPOOF, Routes.REVANCED),
    Subject.PRIVACY to setOf(
        Routes.INTEGRITY, Routes.KEYBOX_EXCLUSIONS, Routes.AD_BLOCK, Routes.AD_BLOCK_FIX, Routes.AD_BLOCK_APPS,
        Routes.AD_BLOCK_RULES, Routes.AD_BLOCK_LOG, Routes.AD_BLOCK_LISTS, Routes.PRIVACY_RADAR,
        Routes.CLIPBOARD_HISTORY, Routes.CLIPBOARD_GUARD,
    ),
    Subject.PHONE to setOf(
        Routes.STORAGE, Routes.PROFILE_BACKUP, Routes.WEEKLY_RESTART, Routes.ROOT, Routes.ABOUT, Routes.CHANGELOG,
        Routes.DEVICE_CHANGELOG,
    ),
)

/** [tab] and [icon] are for the bar at the bottom, which has no room for [title]. */
internal class SubjectGroup(
    val id: String,
    @StringRes val title: Int,
    @StringRes val tab: Int,
    val icon: ImageVector,
    val subjects: List<Subject>,
)

/**
 * The first page: what is needed most often comes first in its group. The order never changes by
 * itself, because what one has found once is looked for in the same place again.
 */
internal val SUBJECT_GROUPS = listOf(
    SubjectGroup(
        "system", R.string.menu_group_run, R.string.menu_tab_system, Icons.Rounded.Tune,
        listOf(Subject.BATTERY, Subject.SOUND, Subject.DISPLAY, Subject.NETWORK),
    ),
    SubjectGroup(
        "look", R.string.menu_group_see, R.string.menu_tab_look, Icons.Rounded.Palette,
        listOf(
            Subject.LOCK, Subject.BAR, Subject.THEME, Subject.NOTIFICATIONS, Subject.SHADE, Subject.MOTION,
            Subject.GESTURES,
        ),
    ),
    SubjectGroup(
        "apps", R.string.menu_group_apps, R.string.disp2_apps, Icons.Rounded.Apps,
        listOf(Subject.APPS, Subject.PRIVACY, Subject.PHONE),
    ),
)

/** The same groups for the bar at the bottom: what most people come for is the tab that is open. */
internal val SUBJECT_TABS = listOf("look", "system", "apps").map { id -> SUBJECT_GROUPS.first { it.id == id } }
