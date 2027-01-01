/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.content.ContentResolver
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.FilterTiltShift
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhoneIphone
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RoundedCorner
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.SettingsOverscan
import androidx.compose.material.icons.rounded.ShutterSpeed
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.ViewDay
import androidx.compose.material.icons.rounded.Water
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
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
import org.zeroone.hub.ui.HubGroup
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.HubSliderRow
import org.zeroone.hub.ui.InfoBannerCard
import org.zeroone.hub.ui.SettingSwitch
import org.zeroone.hub.ui.SettingsCard
import org.zeroone.hub.ui.rememberHaptic
import org.zeroone.hub.ui.rememberHubSerenePalette
import org.zeroone.support.expressive.ConnectedSegmentedGroup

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
    // From FIRST_SCREEN_OFF_EFFECT on
    StyleOption(12, R.string.screen_off_anim_desaturate, Icons.Rounded.Contrast),
    StyleOption(13, R.string.screen_off_anim_blackhole, Icons.Rounded.RadioButtonChecked),
    StyleOption(14, R.string.screen_off_anim_burn, Icons.Rounded.LocalFireDepartment),
    StyleOption(15, R.string.screen_off_anim_particles, Icons.Rounded.Grain),
    StyleOption(16, R.string.screen_off_anim_shatter, Icons.Rounded.BrokenImage),
    StyleOption(17, R.string.screen_off_anim_neon, Icons.Rounded.AutoAwesome),
    StyleOption(18, R.string.screen_off_anim_halftone, Icons.Rounded.Apps),
    StyleOption(19, R.string.screen_off_anim_flash, Icons.Rounded.FlashOn),
    StyleOption(20, R.string.screen_off_anim_thermal, Icons.Rounded.Thermostat),
    StyleOption(21, R.string.screen_off_anim_peel, Icons.Rounded.Style),
    StyleOption(22, R.string.screen_off_anim_ripple, Icons.Rounded.Radar),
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

/** The name of a style; the first one when a setting holds something unknown. */
private fun nameOf(options: List<StyleOption>, id: Int): Int =
    (options.firstOrNull { it.id == id } ?: options.first()).titleRes

@Composable
internal fun screenOffName(cr: ContentResolver): String =
    stringResource(nameOf(SCREEN_OFF_OPTIONS, HubSettings.screenOffAnimation(cr)))

@Composable
internal fun screenOnName(cr: ContentResolver): String =
    stringResource(nameOf(SCREEN_ON_OPTIONS, HubSettings.screenOnAnimation(cr)))

@Composable
internal fun appOpenName(cr: ContentResolver): String =
    stringResource(nameOf(APP_OPEN_OPTIONS, HubSettings.appOpenAnimation(cr)))

@Composable
internal fun scrollAnimationName(cr: ContentResolver): String =
    stringResource(nameOf(SCROLL_ANIM_OPTIONS, HubSettings.listViewAnimation(cr)))

@Composable
internal fun animationSpeedName(cr: ContentResolver): String = speedName(HubSettings.animationScale(cr))

private fun speedName(scale: Float) = String.format("%.2g×", scale)

/** How the screen turns off, or how it turns on. */
@Composable
fun ScreenPowerScreen(isOn: Boolean, onBack: () -> Unit) {
    val cr = LocalContext.current.contentResolver
    val haptic = rememberHaptic()
    var curStyle by remember {
        mutableIntStateOf(if (isOn) HubSettings.screenOnAnimation(cr) else HubSettings.screenOffAnimation(cr))
    }
    var screenReplay by remember { mutableIntStateOf(0) }
    val curOptions = if (isOn) SCREEN_ON_OPTIONS else SCREEN_OFF_OPTIONS
    val curNameRes = nameOf(curOptions, curStyle)

    HubPage(title = stringResource(if (isOn) R.string.menu_screen_on else R.string.menu_screen_off), onBack = onBack) {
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

        item(key = "screen_picker") {
            SettingsCard(title = null) {
                ChoiceGrid(
                    choices = curOptions.map { ChoiceItem(it.id, stringResource(it.titleRes), icon = it.icon) },
                    selected = curStyle,
                ) { picked ->
                    val saved =
                        if (isOn) HubSettings.setScreenOnAnimation(cr, picked)
                        else HubSettings.setScreenOffAnimation(cr, picked)
                    if (saved) {
                        curStyle = picked
                        screenReplay++
                    }
                }
            }
        }

        item(key = "screen_hint") {
            InfoBannerCard(stringResource(R.string.anim_screen_hint))
        }
    }
}

/** How apps open, close and change pages. */
@Composable
fun AppAnimationsScreen(onBack: () -> Unit) {
    val cr = LocalContext.current.contentResolver
    val haptic = rememberHaptic()
    var appPreviewMode by remember { mutableStateOf(AppPreviewMode.OPEN) }
    var appOpenStyle by remember { mutableIntStateOf(HubSettings.appOpenAnimation(cr)) }
    var appCloseStyle by remember { mutableIntStateOf(HubSettings.appCloseAnimation(cr)) }
    var activityStyle by remember { mutableIntStateOf(HubSettings.activityAnimation(cr)) }
    var appReplay by remember { mutableIntStateOf(0) }
    var fullLauncherAnims by remember { mutableStateOf(HubSettings.fullLauncherAnimations(cr)) }
    val speed = remember { HubSettings.animationScale(cr) }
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
    val curNameRes = nameOf(curOptions, curStyle)

    HubPage(title = stringResource(R.string.menu_app_animations), onBack = onBack) {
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

        if (HubSettings.fullLauncherAnimationsSupported()) {
            item(key = "app_full") {
                SettingsCard(title = stringResource(R.string.anim_full_section)) {
                    SettingSwitch(
                        title = stringResource(R.string.anim_full_title),
                        subtitle = stringResource(R.string.anim_full_summary),
                        checked = fullLauncherAnims,
                        onCheckedChange = { on ->
                            haptic(Haptic.CLICK)
                            if (HubSettings.setFullLauncherAnimations(cr, on)) fullLauncherAnims = on
                        },
                    )
                }
            }
        }

        item(key = "app_hint") {
            InfoBannerCard(stringResource(R.string.anim_apps_hint))
        }
    }
}

/** How lists move while scrolling. */
@Composable
fun ScrollAnimationScreen(onBack: () -> Unit) {
    val cr = LocalContext.current.contentResolver
    val haptic = rememberHaptic()
    var scrollAnimMode by remember { mutableIntStateOf(HubSettings.listViewAnimation(cr)) }
    var scrollInterp by remember { mutableIntStateOf(HubSettings.listViewInterpolator(cr)) }
    var scrollReplay by remember { mutableIntStateOf(0) }

    HubPage(title = stringResource(R.string.anim_tab_scrolling), onBack = onBack) {
        item(key = "scroll_preview") {
            ScrollingPreviewStage(
                animMode = scrollAnimMode,
                interpolator = scrollInterp,
                animName = stringResource(nameOf(SCROLL_ANIM_OPTIONS, scrollAnimMode)),
                interpName = stringResource(nameOf(SCROLL_INTERP_OPTIONS, scrollInterp)),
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
}

/** The sounds of locking and unlocking. */
@Composable
fun LockSoundsScreen(onBack: () -> Unit) {
    val cr = LocalContext.current.contentResolver
    val haptic = rememberHaptic()
    var lockSoundsEnabled by remember { mutableStateOf(HubSettings.lockscreenSoundsEnabled(cr)) }
    var activeSoundKey by remember { mutableStateOf(HubSettings.activeSoundPresetKey(cr)) }
    var soundPulseToken by remember { mutableIntStateOf(0) }
    var lastPlayedUnlock by remember { mutableStateOf(false) }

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

    val activeSound = HubSettings.LOCK_SOUND_PRESETS.firstOrNull { it.key == activeSoundKey }
        ?: HubSettings.LOCK_SOUND_PRESETS.first()

    HubPage(title = stringResource(R.string.menu_lock_sounds), onBack = onBack) {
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
            HubGroup(title = stringResource(R.string.sound_section_presets)) {
                HubSettings.LOCK_SOUND_PRESETS.forEachIndexed { idx, sound ->
                    val selected = sound.key == activeSoundKey
                    Surface(
                        onClick = {
                            if (HubSettings.applySoundPreset(cr, sound)) {
                                activeSoundKey = sound.key
                            }
                            playPreviewAudio(sound.unlockPath, isUnlock = true)
                        },
                        shape = RoundedCornerShape(7.dp),
                        color = if (selected) colors.primaryContainer else Color.Transparent,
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
}

/** How fast everything moves, and how bouncy. */
@Composable
fun AnimationSpeedScreen(onBack: () -> Unit) {
    val cr = LocalContext.current.contentResolver
    val haptic = rememberHaptic()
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

    HubPage(title = stringResource(R.string.menu_anim_speed), onBack = onBack) {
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
            HubGroup(title = null) {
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

@Composable
private fun ScaleSliderRow(label: String, value: Float, onChange: (Float) -> Unit) = HubSliderRow(
    title = label,
    valueText = speedName(value),
    value = value,
    range = 0f..2f,
    steps = 7,
) { raw ->
    val snapped = (raw * 4f).roundToInt() / 4f
    if (snapped != value) onChange(snapped)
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
        color = rememberHubSerenePalette().card,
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
