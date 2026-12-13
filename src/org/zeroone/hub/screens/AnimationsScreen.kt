/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.FilterTiltShift
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhoneIphone
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.RoundedCorner
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.SettingsOverscan
import androidx.compose.material.icons.rounded.ShutterSpeed
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.ViewDay
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Water
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.io.File
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import org.zeroone.hub.R
import org.zeroone.hub.data.HubSettings
import org.zeroone.hub.ui.ChoiceGrid
import org.zeroone.hub.ui.ChoiceItem
import org.zeroone.hub.ui.Haptic
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.InfoBannerCard
import org.zeroone.hub.ui.SettingSwitch
import org.zeroone.hub.ui.SettingsCard
import org.zeroone.hub.ui.rememberHaptic
import org.zeroone.support.expressive.ConnectedGroup
import org.zeroone.support.expressive.ConnectedSegmentedGroup
import org.zeroone.support.expressive.connectedItemShape

private enum class StudioTab(val labelRes: Int, val icon: ImageVector) {
    SCREEN(R.string.anim_tab_screen, Icons.Rounded.PowerSettingsNew),
    APPS(R.string.anim_tab_apps, Icons.Rounded.Apps),
    SCROLLING(R.string.anim_tab_scrolling, Icons.Rounded.SwapVert),
    SOUNDS(R.string.anim_tab_sounds, Icons.Rounded.VolumeUp),
    SPEED(R.string.anim_tab_speed, Icons.Rounded.Speed),
}

private enum class ScreenAnimSubTab { OFF, ON }

private enum class AnimStyleMode { OFF, SUBTLE, EXPRESSIVE }

private data class StyleOption(val id: Int, val titleRes: Int, val icon: ImageVector)

private val SCREEN_OFF_OPTIONS = listOf(
    StyleOption(0, R.string.screen_off_anim_fade, Icons.Rounded.BlurOn),
    StyleOption(1, R.string.screen_off_anim_crt_h, Icons.Rounded.Tv),
    StyleOption(2, R.string.screen_off_anim_scale, Icons.Rounded.OpenInFull),
    StyleOption(3, R.string.screen_off_anim_crt_v, Icons.Rounded.ScreenLockPortrait),
    StyleOption(4, R.string.screen_off_anim_iris, Icons.Rounded.ShutterSpeed),
    StyleOption(5, R.string.screen_off_anim_curtains, Icons.Rounded.Flip),
    StyleOption(6, R.string.screen_off_anim_shutters, Icons.Rounded.UnfoldMore),
    StyleOption(7, R.string.screen_off_anim_split, Icons.Rounded.CropFree),
    StyleOption(8, R.string.screen_off_anim_blinds, Icons.Rounded.ViewDay),
    StyleOption(9, R.string.screen_off_anim_vortex, Icons.Rounded.FilterTiltShift),
    StyleOption(10, R.string.screen_off_anim_diamond, Icons.Rounded.Diamond),
    StyleOption(11, R.string.screen_off_anim_glitch, Icons.Rounded.Bolt),
)

private val SCREEN_ON_OPTIONS = listOf(
    StyleOption(0, R.string.screen_on_anim_off, Icons.Rounded.PowerSettingsNew),
    StyleOption(1, R.string.screen_on_anim_fade, Icons.Rounded.WbSunny),
    StyleOption(2, R.string.screen_on_anim_crt, Icons.Rounded.Tv),
    StyleOption(3, R.string.screen_on_anim_iris, Icons.Rounded.ShutterSpeed),
    StyleOption(4, R.string.screen_on_anim_bloom, Icons.Rounded.AutoAwesome),
    StyleOption(5, R.string.screen_on_anim_curtains, Icons.Rounded.Flip),
    StyleOption(6, R.string.screen_on_anim_shutters, Icons.Rounded.UnfoldMore),
    StyleOption(7, R.string.screen_on_anim_diamond, Icons.Rounded.Diamond),
    StyleOption(8, R.string.screen_on_anim_blinds, Icons.Rounded.ViewDay),
    StyleOption(9, R.string.screen_on_anim_diagonal, Icons.Rounded.Swipe),
    StyleOption(10, R.string.screen_on_anim_ripple, Icons.Rounded.Radar),
    StyleOption(11, R.string.screen_on_anim_waterfall, Icons.Rounded.Water),
)

private val APP_OPEN_OPTIONS = listOf(
    StyleOption(0, R.string.anim_opt_default, Icons.Rounded.Tune),
    StyleOption(1, R.string.anim_oem_coloros, Icons.Rounded.Waves),
    StyleOption(2, R.string.anim_oem_ios, Icons.Rounded.PhoneIphone),
    StyleOption(3, R.string.anim_oem_hyperos, Icons.Rounded.Water),
    StyleOption(4, R.string.anim_oem_oneui, Icons.Rounded.RoundedCorner),
    StyleOption(5, R.string.anim_oem_originos, Icons.Rounded.AutoAwesome),
    StyleOption(6, R.string.anim_oem_pixel, Icons.Rounded.PhoneAndroid),
    StyleOption(7, R.string.anim_oem_nothing, Icons.Rounded.GridView),
    StyleOption(8, R.string.anim_open_slide_up, Icons.Rounded.UnfoldMore),
    StyleOption(9, R.string.anim_open_slide_left, Icons.Rounded.Swipe),
    StyleOption(10, R.string.anim_open_pop_bounce, Icons.Rounded.ZoomIn),
    StyleOption(11, R.string.anim_open_depth_rise, Icons.Rounded.Layers),
)

private val APP_CLOSE_OPTIONS = listOf(
    StyleOption(0, R.string.anim_opt_default, Icons.Rounded.Tune),
    StyleOption(1, R.string.anim_oem_coloros, Icons.Rounded.Waves),
    StyleOption(2, R.string.anim_oem_ios, Icons.Rounded.PhoneIphone),
    StyleOption(3, R.string.anim_oem_hyperos, Icons.Rounded.Water),
    StyleOption(4, R.string.anim_oem_oneui, Icons.Rounded.RoundedCorner),
    StyleOption(5, R.string.anim_oem_originos, Icons.Rounded.AutoAwesome),
    StyleOption(6, R.string.anim_oem_pixel, Icons.Rounded.PhoneAndroid),
    StyleOption(7, R.string.anim_oem_nothing, Icons.Rounded.GridView),
    StyleOption(8, R.string.anim_close_slide_down, Icons.Rounded.UnfoldMore),
    StyleOption(9, R.string.anim_close_slide_right, Icons.Rounded.Swipe),
    StyleOption(10, R.string.anim_close_shrink_fade, Icons.Rounded.OpenInFull),
    StyleOption(11, R.string.anim_close_depth_sink, Icons.Rounded.Layers),
)

private val ACTIVITY_OPTIONS = listOf(
    StyleOption(0, R.string.anim_opt_default, Icons.Rounded.Tune),
    StyleOption(1, R.string.anim_act_coloros, Icons.Rounded.Waves),
    StyleOption(2, R.string.anim_act_ios, Icons.Rounded.PhoneIphone),
    StyleOption(3, R.string.anim_act_hyperos, Icons.Rounded.Water),
    StyleOption(4, R.string.anim_act_oneui, Icons.Rounded.RoundedCorner),
    StyleOption(5, R.string.anim_act_vertical, Icons.Rounded.SwapVert),
    StyleOption(6, R.string.anim_act_cross_zoom, Icons.Rounded.ZoomIn),
    StyleOption(7, R.string.anim_act_fade, Icons.Rounded.BlurOn),
    StyleOption(8, R.string.anim_act_push_depth, Icons.Rounded.Layers),
    StyleOption(9, R.string.anim_act_fly_in, Icons.Rounded.Bolt),
)

private val SCROLL_ANIM_OPTIONS = listOf(
    StyleOption(0, R.string.scroll_anim_off, Icons.Rounded.PowerSettingsNew),
    StyleOption(1, R.string.scroll_anim_wave_left, Icons.Rounded.Waves),
    StyleOption(2, R.string.scroll_anim_wave_right, Icons.Rounded.Waves),
    StyleOption(3, R.string.scroll_anim_scale, Icons.Rounded.ZoomIn),
    StyleOption(4, R.string.scroll_anim_alpha, Icons.Rounded.BlurOn),
    StyleOption(5, R.string.scroll_anim_stack_top, Icons.Rounded.Layers),
    StyleOption(6, R.string.scroll_anim_stack_bottom, Icons.Rounded.Layers),
    StyleOption(7, R.string.scroll_anim_unfold, Icons.Rounded.UnfoldMore),
    StyleOption(8, R.string.scroll_anim_fold, Icons.Rounded.SettingsOverscan),
    StyleOption(9, R.string.scroll_anim_translate_left, Icons.Rounded.Swipe),
    StyleOption(10, R.string.scroll_anim_translate_right, Icons.Rounded.Swipe),
    StyleOption(11, R.string.scroll_anim_rotate, Icons.Rounded.FilterTiltShift),
)

private val SCROLL_INTERP_OPTIONS = listOf(
    StyleOption(0, R.string.scroll_interp_default, Icons.Rounded.Tune),
    StyleOption(1, R.string.scroll_interp_accelerate, Icons.Rounded.Bolt),
    StyleOption(2, R.string.scroll_interp_decelerate, Icons.Rounded.Waves),
    StyleOption(3, R.string.scroll_interp_accel_decel, Icons.Rounded.Animation),
    StyleOption(4, R.string.scroll_interp_anticipate, Icons.Rounded.Flip),
    StyleOption(5, R.string.scroll_interp_overshoot, Icons.Rounded.AutoAwesome),
    StyleOption(6, R.string.scroll_interp_anticipate_overshoot, Icons.Rounded.Radar),
    StyleOption(7, R.string.scroll_interp_bounce, Icons.Rounded.Water),
)

private fun soundTitleRes(key: String): Int = when (key) {
    "crystal" -> R.string.sound_preset_crystal
    "water" -> R.string.sound_preset_water
    "scifi" -> R.string.sound_preset_scifi
    "mech" -> R.string.sound_preset_mech
    "zen" -> R.string.sound_preset_zen
    "glass" -> R.string.sound_preset_glass
    "bubble" -> R.string.sound_preset_bubble
    "digital" -> R.string.sound_preset_digital
    "wood" -> R.string.sound_preset_wood
    "cyber" -> R.string.sound_preset_cyber
    else -> R.string.sound_preset_default
}

private fun soundSummaryRes(key: String): Int = when (key) {
    "crystal" -> R.string.sound_preset_crystal_desc
    "water" -> R.string.sound_preset_water_desc
    "scifi" -> R.string.sound_preset_scifi_desc
    "mech" -> R.string.sound_preset_mech_desc
    "zen" -> R.string.sound_preset_zen_desc
    "glass" -> R.string.sound_preset_glass_desc
    "bubble" -> R.string.sound_preset_bubble_desc
    "digital" -> R.string.sound_preset_digital_desc
    "wood" -> R.string.sound_preset_wood_desc
    "cyber" -> R.string.sound_preset_cyber_desc
    else -> R.string.sound_preset_default_desc
}

@Composable
fun AnimationsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val haptic = rememberHaptic()

    var activeTab by remember { mutableStateOf(StudioTab.SCREEN) }
    var screenSubTab by remember { mutableStateOf(ScreenAnimSubTab.OFF) }
    var appPreviewMode by remember { mutableStateOf(AppPreviewMode.OPEN) }

    // Screen-off & Screen-on states
    var screenOffStyle by remember { mutableIntStateOf(HubSettings.screenOffAnimation(cr)) }
    var screenOnStyle by remember { mutableIntStateOf(HubSettings.screenOnAnimation(cr)) }
    var screenReplay by remember { mutableIntStateOf(0) }

    // App open / close / activity states
    var appOpenStyle by remember { mutableIntStateOf(HubSettings.appOpenAnimation(cr)) }
    var appCloseStyle by remember { mutableIntStateOf(HubSettings.appCloseAnimation(cr)) }
    var activityStyle by remember { mutableIntStateOf(HubSettings.activityAnimation(cr)) }
    var appReplay by remember { mutableIntStateOf(0) }

    // RR8 Scrolling animation states
    var scrollAnimMode by remember { mutableIntStateOf(HubSettings.listViewAnimation(cr)) }
    var scrollInterp by remember { mutableIntStateOf(HubSettings.listViewInterpolator(cr)) }
    var scrollReplay by remember { mutableIntStateOf(0) }

    // Lock/Unlock sound states
    var lockSoundsEnabled by remember { mutableStateOf(HubSettings.lockscreenSoundsEnabled(cr)) }
    var activeSoundKey by remember { mutableStateOf(HubSettings.activeSoundPresetKey(cr)) }
    var soundPulseToken by remember { mutableIntStateOf(0) }
    var lastPlayedUnlock by remember { mutableStateOf(false) }

    // Physics & Speed states
    var preset by remember { mutableStateOf(animPreset(HubSettings.animationPreset(cr)).key) }
    var speed by remember { mutableFloatStateOf(HubSettings.animationScale(cr)) }
    var windowScale by remember { mutableFloatStateOf(HubSettings.windowAnimationScale(cr)) }
    var transitionScale by remember { mutableFloatStateOf(HubSettings.transitionAnimationScale(cr)) }
    var animatorScale by remember { mutableFloatStateOf(HubSettings.animationScale(cr)) }
    var mode by remember {
        mutableStateOf(
            when {
                speed <= 0.01f -> AnimStyleMode.OFF
                speed <= 0.6f -> AnimStyleMode.SUBTLE
                else -> AnimStyleMode.EXPRESSIVE
            },
        )
    }

    // Managed MediaPlayer for live lock/unlock sound preview
    val playerHolder = remember { arrayOfNulls<MediaPlayer>(1) }
    DisposableEffect(Unit) {
        onDispose {
            runCatching { playerHolder[0]?.release() }
            playerHolder[0] = null
        }
    }

    fun playPreviewAudio(path: String, isUnlock: Boolean) {
        haptic(Haptic.CLICK)
        lastPlayedUnlock = isUnlock
        soundPulseToken++
        runCatching {
            playerHolder[0]?.release()
            playerHolder[0] = null
            if (!File(path).exists()) return
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                setDataSource(path)
                setOnCompletionListener { p ->
                    runCatching { p.release() }
                    if (playerHolder[0] === p) playerHolder[0] = null
                }
                prepare()
                start()
            }
            playerHolder[0] = mp
        }.onFailure { Log.w("AnimationsScreen", "Failed to preview sound $path", it) }
    }

    HubPage(
        title = stringResource(R.string.anim_title),
        subtitle = stringResource(R.string.hub_anim_studio_subtitle),
        onBack = onBack,
    ) {
        // Category Studio Switcher
        item(key = "studio_tabs") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StudioTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    FilterChip(
                        selected = selected,
                        onClick = {
                            haptic(Haptic.CLICK)
                            activeTab = tab
                        },
                        label = { Text(stringResource(tab.labelRes)) },
                        leadingIcon = {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        shape = CircleShape,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                    )
                }
            }
        }

        when (activeTab) {
            StudioTab.SCREEN -> {
                val isOn = screenSubTab == ScreenAnimSubTab.ON
                val curStyle = if (isOn) screenOnStyle else screenOffStyle
                val curOptions = if (isOn) SCREEN_ON_OPTIONS else SCREEN_OFF_OPTIONS
                val curNameRes = curOptions.firstOrNull { it.id == curStyle }?.titleRes ?: curOptions.first().titleRes

                item(key = "screen_preview") {
                    ScreenPowerPreviewStage(
                        isScreenOn = isOn,
                        style = curStyle,
                        styleName = stringResource(curNameRes),
                        replayToken = screenReplay,
                        onReplay = {
                            haptic(Haptic.CLICK)
                            screenReplay++
                        },
                    )
                }

                item(key = "screen_subtab") {
                    ConnectedSegmentedGroup(
                        options = listOf(
                            ScreenAnimSubTab.OFF to stringResource(R.string.anim_screen_off_tab),
                            ScreenAnimSubTab.ON to stringResource(R.string.anim_screen_on_tab),
                        ),
                        selected = screenSubTab,
                        onSelect = {
                            haptic(Haptic.CLICK)
                            screenSubTab = it
                            screenReplay++
                        },
                    )
                }

                item(key = "screen_picker") {
                    SettingsCard(
                        title = stringResource(
                            if (isOn) R.string.anim_screen_on_title else R.string.anim_screen_off_title,
                        ),
                    ) {
                        ChoiceGrid(
                            choices = curOptions.map { ChoiceItem(it.id, stringResource(it.titleRes), icon = it.icon) },
                            selected = curStyle,
                        ) { picked ->
                            if (isOn) {
                                if (HubSettings.setScreenOnAnimation(cr, picked)) {
                                    screenOnStyle = picked
                                    screenReplay++
                                }
                            } else {
                                if (HubSettings.setScreenOffAnimation(cr, picked)) {
                                    screenOffStyle = picked
                                    screenReplay++
                                }
                            }
                        }
                    }
                }

                item(key = "screen_hint") {
                    InfoBannerCard(stringResource(R.string.anim_screen_hint))
                }
            }

            StudioTab.APPS -> {
                val curStyle = when (appPreviewMode) {
                    AppPreviewMode.OPEN -> appOpenStyle
                    AppPreviewMode.CLOSE -> appCloseStyle
                    AppPreviewMode.ACTIVITY -> activityStyle
                }
                val curOptions = when (appPreviewMode) {
                    AppPreviewMode.OPEN -> APP_OPEN_OPTIONS
                    AppPreviewMode.CLOSE -> APP_CLOSE_OPTIONS
                    AppPreviewMode.ACTIVITY -> ACTIVITY_OPTIONS
                }
                val curNameRes = curOptions.firstOrNull { it.id == curStyle }?.titleRes ?: curOptions.first().titleRes

                item(key = "app_preview") {
                    AppTransitionPreviewStage(
                        mode = appPreviewMode,
                        style = curStyle,
                        styleName = stringResource(curNameRes),
                        speed = speed,
                        replayToken = appReplay,
                        onReplay = {
                            haptic(Haptic.CLICK)
                            appReplay++
                        },
                    )
                }

                item(key = "app_subtab") {
                    ConnectedSegmentedGroup(
                        options = listOf(
                            AppPreviewMode.OPEN to stringResource(R.string.anim_apps_open_tab),
                            AppPreviewMode.CLOSE to stringResource(R.string.anim_apps_close_tab),
                            AppPreviewMode.ACTIVITY to stringResource(R.string.anim_apps_activity_tab),
                        ),
                        selected = appPreviewMode,
                        onSelect = {
                            haptic(Haptic.CLICK)
                            appPreviewMode = it
                            appReplay++
                        },
                    )
                }

                item(key = "app_picker") {
                    SettingsCard(
                        title = stringResource(
                            when (appPreviewMode) {
                                AppPreviewMode.OPEN -> R.string.anim_apps_open_title
                                AppPreviewMode.CLOSE -> R.string.anim_apps_close_title
                                AppPreviewMode.ACTIVITY -> R.string.anim_apps_activity_title
                            },
                        ),
                    ) {
                        ChoiceGrid(
                            choices = curOptions.map { ChoiceItem(it.id, stringResource(it.titleRes), icon = it.icon) },
                            selected = curStyle,
                        ) { picked ->
                            val ok = when (appPreviewMode) {
                                AppPreviewMode.OPEN -> HubSettings.setAppOpenAnimation(cr, picked).also { if (it) appOpenStyle = picked }
                                AppPreviewMode.CLOSE -> HubSettings.setAppCloseAnimation(cr, picked).also { if (it) appCloseStyle = picked }
                                AppPreviewMode.ACTIVITY -> HubSettings.setActivityAnimation(cr, picked).also { if (it) activityStyle = picked }
                            }
                            if (ok) appReplay++
                        }
                    }
                }

                item(key = "app_hint") {
                    InfoBannerCard(stringResource(R.string.anim_apps_hint))
                }
            }

            StudioTab.SCROLLING -> {
                val animNameRes = SCROLL_ANIM_OPTIONS.firstOrNull { it.id == scrollAnimMode }?.titleRes
                    ?: R.string.scroll_anim_off
                val interpNameRes = SCROLL_INTERP_OPTIONS.firstOrNull { it.id == scrollInterp }?.titleRes
                    ?: R.string.scroll_interp_default

                item(key = "scroll_preview") {
                    ScrollingPreviewStage(
                        animMode = scrollAnimMode,
                        interpolator = scrollInterp,
                        animName = stringResource(animNameRes),
                        interpName = stringResource(interpNameRes),
                        replayToken = scrollReplay,
                        onReplay = {
                            haptic(Haptic.CLICK)
                            scrollReplay++
                        },
                    )
                }

                item(key = "scroll_style") {
                    SettingsCard(title = stringResource(R.string.scroll_anim_title)) {
                        ChoiceGrid(
                            choices = SCROLL_ANIM_OPTIONS.map { ChoiceItem(it.id, stringResource(it.titleRes), icon = it.icon) },
                            selected = scrollAnimMode,
                        ) { picked ->
                            if (HubSettings.setListViewAnimation(cr, picked)) {
                                scrollAnimMode = picked
                                scrollReplay++
                            }
                        }
                    }
                }

                item(key = "scroll_interp") {
                    SettingsCard(title = stringResource(R.string.scroll_interp_title)) {
                        ChoiceGrid(
                            choices = SCROLL_INTERP_OPTIONS.map { ChoiceItem(it.id, stringResource(it.titleRes), icon = it.icon) },
                            selected = scrollInterp,
                        ) { picked ->
                            if (HubSettings.setListViewInterpolator(cr, picked)) {
                                scrollInterp = picked
                                scrollReplay++
                            }
                        }
                    }
                }

                item(key = "scroll_hint") {
                    InfoBannerCard(stringResource(R.string.scroll_anim_hint))
                }
            }

            StudioTab.SOUNDS -> {
                val activeSound = HubSettings.LOCK_SOUND_PRESETS.firstOrNull { it.key == activeSoundKey }
                    ?: HubSettings.LOCK_SOUND_PRESETS.first()

                item(key = "sound_preview") {
                    SoundPreviewStage(
                        presetName = stringResource(soundTitleRes(activeSound.key)),
                        pulseToken = soundPulseToken,
                        lastWasUnlock = lastPlayedUnlock,
                        onPlayLock = { playPreviewAudio(activeSound.lockPath, isUnlock = false) },
                        onPlayUnlock = { playPreviewAudio(activeSound.unlockPath, isUnlock = true) },
                    )
                }

                item(key = "sound_master") {
                    SettingsCard(title = stringResource(R.string.sound_section_control)) {
                        SettingSwitch(
                            title = stringResource(R.string.sound_enable_title),
                            subtitle = stringResource(R.string.sound_enable_summary),
                            checked = lockSoundsEnabled,
                            onCheckedChange = { on ->
                                haptic(Haptic.CLICK)
                                if (HubSettings.setLockscreenSoundsEnabled(cr, on)) {
                                    lockSoundsEnabled = on
                                }
                            },
                        )
                    }
                }

                item(key = "sound_presets") {
                    val colors = MaterialTheme.colorScheme
                    ConnectedGroup(label = stringResource(R.string.sound_section_presets)) {
                        HubSettings.LOCK_SOUND_PRESETS.forEachIndexed { idx, sound ->
                            val selected = sound.key == activeSoundKey
                            Surface(
                                onClick = {
                                    if (HubSettings.applySoundPreset(cr, sound)) {
                                        activeSoundKey = sound.key
                                    }
                                    playPreviewAudio(sound.unlockPath, isUnlock = true)
                                },
                                shape = connectedItemShape(idx, HubSettings.LOCK_SOUND_PRESETS.size),
                                color = if (selected) colors.primaryContainer else colors.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 68.dp)
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (selected) colors.primary else colors.surfaceContainerHighest,
                                        modifier = Modifier.size(40.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (selected) Icons.Rounded.Check else Icons.Rounded.MusicNote,
                                                contentDescription = null,
                                                tint = if (selected) colors.onPrimary else colors.primary,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(soundTitleRes(sound.key)),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (selected) colors.onPrimaryContainer else colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = stringResource(soundSummaryRes(sound.key)),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (selected) {
                                                colors.onPrimaryContainer.copy(alpha = 0.8f)
                                            } else {
                                                colors.onSurfaceVariant
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    IconButton(
                                        onClick = { playPreviewAudio(sound.lockPath, isUnlock = false) },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = stringResource(R.string.sound_preview_lock),
                                            tint = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                                            modifier = Modifier.size(19.dp),
                                        )
                                    }
                                    IconButton(
                                        onClick = { playPreviewAudio(sound.unlockPath, isUnlock = true) },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LockOpen,
                                            contentDescription = stringResource(R.string.sound_preview_unlock),
                                            tint = if (selected) colors.onPrimaryContainer else colors.primary,
                                            modifier = Modifier.size(19.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "sound_hint") {
                    InfoBannerCard(stringResource(R.string.sound_hint))
                }
            }

            StudioTab.SPEED -> {
                item(key = "anim_stage") {
                    LiveAnimationStage(mode = mode, speed = speed)
                }

                item(key = "anim_mode_group") {
                    ConnectedSegmentedGroup(
                        options = listOf(
                            AnimStyleMode.OFF to stringResource(R.string.hub_anim_mode_off),
                            AnimStyleMode.SUBTLE to stringResource(R.string.hub_anim_mode_subtle),
                            AnimStyleMode.EXPRESSIVE to stringResource(R.string.hub_anim_mode_expressive),
                        ),
                        selected = mode,
                        onSelect = { next ->
                            mode = next
                            val targetScale = when (next) {
                                AnimStyleMode.OFF -> 0f
                                AnimStyleMode.SUBTLE -> 0.5f
                                AnimStyleMode.EXPRESSIVE -> if (speed <= 0.6f) 1.0f else speed
                            }
                            if (HubSettings.setAnimationScale(cr, targetScale)) {
                                speed = targetScale
                                windowScale = targetScale
                                transitionScale = targetScale
                                animatorScale = targetScale
                            }
                            if (next == AnimStyleMode.SUBTLE && preset != HubSettings.PRESET_DEFAULT) {
                                if (HubSettings.setAnimationPreset(cr, HubSettings.PRESET_DEFAULT)) {
                                    preset = HubSettings.PRESET_DEFAULT
                                }
                            }
                        },
                    )
                }

                item(key = "anim_speed") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            ScaleSliderRow(
                                label = stringResource(R.string.hub_anim_speed),
                                value = speed,
                                onChange = { snapped ->
                                    haptic(Haptic.CLICK)
                                    speed = snapped
                                    windowScale = snapped
                                    transitionScale = snapped
                                    animatorScale = snapped
                                    mode = when {
                                        snapped <= 0.01f -> AnimStyleMode.OFF
                                        snapped <= 0.6f -> AnimStyleMode.SUBTLE
                                        else -> AnimStyleMode.EXPRESSIVE
                                    }
                                    HubSettings.setAnimationScale(cr, snapped)
                                },
                            )
                            ScaleSliderRow(
                                label = stringResource(R.string.anim_scale_window),
                                value = windowScale,
                                onChange = { snapped ->
                                    haptic(Haptic.CLICK)
                                    windowScale = snapped
                                    HubSettings.setWindowAnimationScale(cr, snapped)
                                },
                            )
                            ScaleSliderRow(
                                label = stringResource(R.string.anim_scale_transition),
                                value = transitionScale,
                                onChange = { snapped ->
                                    haptic(Haptic.CLICK)
                                    transitionScale = snapped
                                    HubSettings.setTransitionAnimationScale(cr, snapped)
                                },
                            )
                            ScaleSliderRow(
                                label = stringResource(R.string.anim_scale_animator),
                                value = animatorScale,
                                onChange = { snapped ->
                                    haptic(Haptic.CLICK)
                                    animatorScale = snapped
                                    speed = snapped
                                    HubSettings.setAnimatorDurationScale(cr, snapped)
                                },
                            )
                        }
                    }
                }

                item(key = "anim_presets") {
                    SettingsCard(title = stringResource(R.string.anim_style)) {
                        ChoiceGrid(
                            choices = ANIM_PRESETS.map { ChoiceItem(it.key, stringResource(it.title), icon = it.icon) },
                            selected = preset,
                        ) { key ->
                            if (HubSettings.setAnimationPreset(cr, key)) {
                                preset = key
                            }
                        }
                    }
                }

                item(key = "anim_hint") {
                    InfoBannerCard(stringResource(R.string.anim_hint))
                }
            }
        }
    }
}

@Composable
private fun ScaleSliderRow(
    label: String,
    value: Float,
    onChange: (Float) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = String.format("%.2g×", value),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(
            value = value,
            onValueChange = { raw ->
                val snapped = (raw * 4f).roundToInt() / 4f
                if (snapped != value) onChange(snapped)
            },
            valueRange = 0f..2f,
            steps = 7,
        )
    }
}

@Composable
private fun LiveAnimationStage(mode: AnimStyleMode, speed: Float) {
    val colors = MaterialTheme.colorScheme
    val haptic = rememberHaptic()
    var step by remember { mutableIntStateOf(0) }
    val active = mode != AnimStyleMode.OFF && speed > 0.01f

    LaunchedEffect(active, speed, mode) {
        if (!active) {
            step = 0
            return@LaunchedEffect
        }
        val baseMs = (1100f * speed.coerceAtLeast(0.25f)).toLong().coerceIn(350L, 2200L)
        while (true) {
            delay(baseMs)
            step = (step + 1) % 3
        }
    }

    val damping = when (mode) {
        AnimStyleMode.EXPRESSIVE -> Spring.DampingRatioLowBouncy
        AnimStyleMode.SUBTLE -> Spring.DampingRatioNoBouncy
        AnimStyleMode.OFF -> Spring.DampingRatioNoBouncy
    }
    val stiffness = (Spring.StiffnessMediumLow / speed.coerceAtLeast(0.25f)).coerceIn(80f, 1200f)

    val rotation by animateFloatAsState(
        targetValue = when (step) {
            0 -> 45f
            1 -> 135f
            else -> 225f
        },
        animationSpec = if (active) spring(damping, stiffness) else snap(),
        label = "stage_rot",
    )
    val scale by animateFloatAsState(
        targetValue = when (step) {
            1 -> if (mode == AnimStyleMode.EXPRESSIVE) 1.12f else 1.04f
            2 -> if (mode == AnimStyleMode.EXPRESSIVE) 0.90f else 0.97f
            else -> 1f
        },
        animationSpec = if (active) spring(damping, stiffness) else snap(),
        label = "stage_scale",
    )
    val corner by animateDpAsState(
        targetValue = when (step) {
            0 -> 28.dp
            1 -> 44.dp
            else -> 18.dp
        },
        animationSpec = if (active) spring(damping, stiffness) else snap(),
        label = "stage_corner",
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(190.dp)
            .clip(RoundedCornerShape(32.dp))
            .clickable {
                haptic(Haptic.CLICK)
                if (active) step = (step + 1) % 3
            },
        shape = RoundedCornerShape(32.dp),
        color = colors.surfaceContainerLowest,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .graphicsLayer {
                        rotationZ = rotation
                        scaleX = scale
                        scaleY = scale
                    }
                    .clip(RoundedCornerShape(corner))
                    .background(colors.primary),
            )
        }
    }
}
