/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.content.ContentResolver
import android.content.Context
import android.database.ContentObserver
import android.os.CombinedVibration
import android.os.Handler
import android.os.Looper
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import org.zeroone.hub.R
import org.zeroone.hub.ui.HubGlassChip
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.HubSereneSectionCard
import org.zeroone.hub.ui.HubSilkHeroCard
import org.zeroone.hub.ui.InfoBannerCard
import org.zeroone.hub.ui.rememberHubSerenePalette
import org.zeroone.support.expressive.ExpressiveSwitch
import org.zeroone.support.expressive.Haptic
import org.zeroone.support.expressive.rememberHaptic

internal const val KEY_HAPTIC_TOUCH_STRENGTH = "zeroone_haptic_touch_strength"
internal const val KEY_HAPTIC_KEYBOARD_STRENGTH = "zeroone_haptic_keyboard_strength"
internal const val KEY_HAPTIC_NOTIF_STRENGTH = "zeroone_haptic_notification_strength"
internal const val KEY_HAPTIC_RING_STRENGTH = "zeroone_haptic_ring_strength"
internal const val KEY_HAPTIC_ALARM_STRENGTH = "zeroone_haptic_alarm_strength"
internal const val KEY_HAPTIC_MEDIA_STRENGTH = "zeroone_haptic_media_strength"

private const val DEFAULT_STOCK_SENTINEL = -1
private const val MAX_STRENGTH_PCT = 150

private enum class HapticChannel(
    val customKey: String,
    val legacyIntensityKey: String,
    val usage: Int,
    @StringRes val titleRes: Int,
    @StringRes val summaryRes: Int,
    val icon: ImageVector,
) {
    TOUCH(
        customKey = KEY_HAPTIC_TOUCH_STRENGTH,
        legacyIntensityKey = Settings.System.HAPTIC_FEEDBACK_INTENSITY,
        usage = VibrationAttributes.USAGE_TOUCH,
        titleRes = R.string.haptics_cat_touch_title,
        summaryRes = R.string.haptics_cat_touch_summary,
        icon = Icons.Rounded.TouchApp,
    ),
    KEYBOARD(
        customKey = KEY_HAPTIC_KEYBOARD_STRENGTH,
        legacyIntensityKey = Settings.System.KEYBOARD_VIBRATION_INTENSITY,
        usage = VibrationAttributes.USAGE_IME_FEEDBACK,
        titleRes = R.string.haptics_cat_keyboard_title,
        summaryRes = R.string.haptics_cat_keyboard_summary,
        icon = Icons.Rounded.Keyboard,
    ),
    NOTIFICATION(
        customKey = KEY_HAPTIC_NOTIF_STRENGTH,
        legacyIntensityKey = Settings.System.NOTIFICATION_VIBRATION_INTENSITY,
        usage = VibrationAttributes.USAGE_NOTIFICATION,
        titleRes = R.string.haptics_cat_notif_title,
        summaryRes = R.string.haptics_cat_notif_summary,
        icon = Icons.Rounded.NotificationsActive,
    ),
    RING(
        customKey = KEY_HAPTIC_RING_STRENGTH,
        legacyIntensityKey = Settings.System.RING_VIBRATION_INTENSITY,
        usage = VibrationAttributes.USAGE_RINGTONE,
        titleRes = R.string.haptics_cat_ring_title,
        summaryRes = R.string.haptics_cat_ring_summary,
        icon = Icons.Rounded.Call,
    ),
    ALARM(
        customKey = KEY_HAPTIC_ALARM_STRENGTH,
        legacyIntensityKey = Settings.System.ALARM_VIBRATION_INTENSITY,
        usage = VibrationAttributes.USAGE_ALARM,
        titleRes = R.string.haptics_cat_alarm_title,
        summaryRes = R.string.haptics_cat_alarm_summary,
        icon = Icons.Rounded.Alarm,
    ),
    MEDIA(
        customKey = KEY_HAPTIC_MEDIA_STRENGTH,
        legacyIntensityKey = Settings.System.MEDIA_VIBRATION_INTENSITY,
        usage = VibrationAttributes.USAGE_MEDIA,
        titleRes = R.string.haptics_cat_media_title,
        summaryRes = R.string.haptics_cat_media_summary,
        icon = Icons.Rounded.SportsEsports,
    ),
}

private data class HapticsPreset(
    val id: String,
    @StringRes val titleRes: Int,
    val icon: ImageVector,
    val isResetDefault: Boolean = false,
    val values: Map<HapticChannel, Int>,
)

private val HAPTICS_PRESETS = listOf(
    HapticsPreset(
        id = "soft",
        titleRes = R.string.haptics_preset_soft,
        icon = Icons.Rounded.AutoAwesome,
        values = mapOf(
            HapticChannel.TOUCH to 45,
            HapticChannel.KEYBOARD to 40,
            HapticChannel.NOTIFICATION to 60,
            HapticChannel.RING to 70,
            HapticChannel.ALARM to 85,
            HapticChannel.MEDIA to 50,
        ),
    ),
    HapticsPreset(
        id = "crisp",
        titleRes = R.string.haptics_preset_crisp,
        icon = Icons.Rounded.Tune,
        values = mapOf(
            HapticChannel.TOUCH to 80,
            HapticChannel.KEYBOARD to 70,
            HapticChannel.NOTIFICATION to 95,
            HapticChannel.RING to 100,
            HapticChannel.ALARM to 100,
            HapticChannel.MEDIA to 85,
        ),
    ),
    HapticsPreset(
        id = "default",
        titleRes = R.string.haptics_preset_default,
        icon = Icons.Rounded.Vibration,
        isResetDefault = true,
        values = HapticChannel.entries.associateWith { 100 },
    ),
    HapticsPreset(
        id = "punchy",
        titleRes = R.string.haptics_preset_punchy,
        icon = Icons.Rounded.Bolt,
        values = mapOf(
            HapticChannel.TOUCH to 130,
            HapticChannel.KEYBOARD to 120,
            HapticChannel.NOTIFICATION to 135,
            HapticChannel.RING to 140,
            HapticChannel.ALARM to 145,
            HapticChannel.MEDIA to 125,
        ),
    ),
)

private fun readChannelStrength(cr: ContentResolver, channel: HapticChannel): Int {
    // Respect stock Android Settings mute state first so changes made in
    // Settings -> Sound & vibration are always reflected accurately here.
    if (channel == HapticChannel.TOUCH) {
        val touchEnabled = runCatching {
            Settings.System.getInt(cr, Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) != 0
        }.getOrDefault(true)
        if (!touchEnabled) return 0
    }
    if (channel == HapticChannel.KEYBOARD) {
        val kbEnabled = runCatching {
            Settings.System.getInt(cr, Settings.System.KEYBOARD_VIBRATION_ENABLED, 1) != 0
        }.getOrDefault(true)
        if (!kbEnabled) return 0
    }
    val legacy = runCatching {
        Settings.System.getInt(cr, channel.legacyIntensityKey, Vibrator.VIBRATION_INTENSITY_MEDIUM)
    }.getOrDefault(Vibrator.VIBRATION_INTENSITY_MEDIUM)
    if (legacy == Vibrator.VIBRATION_INTENSITY_OFF) return 0

    val raw = runCatching {
        Settings.System.getInt(cr, channel.customKey, DEFAULT_STOCK_SENTINEL)
    }.getOrDefault(DEFAULT_STOCK_SENTINEL)
    if (raw in 0..MAX_STRENGTH_PCT) return raw

    return when (legacy) {
        Vibrator.VIBRATION_INTENSITY_LOW -> 50
        Vibrator.VIBRATION_INTENSITY_HIGH -> 125
        else -> 100
    }
}

private fun hasAnyCustomHaptic(cr: ContentResolver): Boolean =
    HapticChannel.entries.any { ch ->
        runCatching { Settings.System.getInt(cr, ch.customKey, DEFAULT_STOCK_SENTINEL) }
            .getOrDefault(DEFAULT_STOCK_SENTINEL) >= 0
    }

private fun writeChannelStrength(cr: ContentResolver, channel: HapticChannel, pct: Int) {
    val clamped = pct.coerceIn(0, MAX_STRENGTH_PCT)
    runCatching {
        Settings.System.putInt(cr, channel.customKey, clamped)
        val tier = when {
            clamped == 0 -> Vibrator.VIBRATION_INTENSITY_OFF
            clamped <= 55 -> Vibrator.VIBRATION_INTENSITY_LOW
            clamped <= 115 -> Vibrator.VIBRATION_INTENSITY_MEDIUM
            else -> Vibrator.VIBRATION_INTENSITY_HIGH
        }
        Settings.System.putInt(cr, channel.legacyIntensityKey, tier)
        if (channel == HapticChannel.TOUCH) {
            Settings.System.putInt(cr, Settings.System.HAPTIC_FEEDBACK_ENABLED, if (clamped > 0) 1 else 0)
        } else if (channel == HapticChannel.KEYBOARD) {
            Settings.System.putInt(cr, Settings.System.KEYBOARD_VIBRATION_ENABLED, if (clamped > 0) 1 else 0)
        }
    }
}

private fun resetAllHapticStrengths(cr: ContentResolver) {
    runCatching {
        HapticChannel.entries.forEach { ch ->
            Settings.System.putInt(cr, ch.customKey, DEFAULT_STOCK_SENTINEL)
            Settings.System.putInt(cr, ch.legacyIntensityKey, Vibrator.VIBRATION_INTENSITY_MEDIUM)
        }
        Settings.System.putInt(cr, Settings.System.HAPTIC_FEEDBACK_ENABLED, 1)
        Settings.System.putInt(cr, Settings.System.KEYBOARD_VIBRATION_ENABLED, 1)
    }
}

private val mainHapticHandler = Handler(Looper.getMainLooper())

private fun playChannelTestPulseDelayed(context: Context, channel: HapticChannel, delayMs: Long = 70L) {
    val appCtx = context.applicationContext
    mainHapticHandler.postDelayed({ playChannelTestPulse(appCtx, channel) }, delayMs)
}

private fun playChannelTestPulse(context: Context, channel: HapticChannel) {
    val vm = context.getSystemService(VibratorManager::class.java) ?: return
    val vib = vm.defaultVibrator
    if (!vib.hasVibrator()) return

    val supportsPrimitives = runCatching {
        vib.areAllPrimitivesSupported(
            VibrationEffect.Composition.PRIMITIVE_CLICK,
            VibrationEffect.Composition.PRIMITIVE_LOW_TICK,
            VibrationEffect.Composition.PRIMITIVE_THUD,
        )
    }.getOrDefault(false)

    val effect = when (channel) {
        HapticChannel.TOUCH ->
            if (supportsPrimitives) {
                VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.72f)
                    .compose()
            } else {
                VibrationEffect.createOneShot(18L, 190)
            }
        HapticChannel.KEYBOARD ->
            if (supportsPrimitives) {
                VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.55f)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.55f, 48)
                    .compose()
            } else {
                VibrationEffect.createWaveform(longArrayOf(0, 12, 42, 12), intArrayOf(0, 165, 0, 165), -1)
            }
        HapticChannel.NOTIFICATION ->
            VibrationEffect.createWaveform(
                longArrayOf(0, 26, 52, 34),
                intArrayOf(0, 185, 0, 225),
                -1,
            )
        HapticChannel.RING ->
            VibrationEffect.createWaveform(
                longArrayOf(0, 110, 80, 145),
                intArrayOf(0, 195, 0, 235),
                -1,
            )
        HapticChannel.ALARM ->
            VibrationEffect.createWaveform(
                longArrayOf(0, 85, 55, 85, 55, 110),
                intArrayOf(0, 210, 0, 210, 0, 240),
                -1,
            )
        HapticChannel.MEDIA ->
            if (supportsPrimitives) {
                VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.78f)
                    .compose()
            } else {
                VibrationEffect.createOneShot(42L, 210)
            }
    }

    val attrs = VibrationAttributes.Builder()
        .setUsage(channel.usage)
        .build()
    runCatching {
        vm.vibrate(CombinedVibration.createParallel(effect), attrs)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HapticsStudioScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    val serene = rememberHubSerenePalette()

    val hasVibrator = remember(context) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator?.hasVibrator() == true
    }

    var masterVibrateOn by remember {
        mutableStateOf(
            runCatching { Settings.System.getInt(cr, Settings.System.VIBRATE_ON, 1) != 0 }
                .getOrDefault(true),
        )
    }
    var channelValues by remember {
        mutableStateOf(HapticChannel.entries.associateWith { readChannelStrength(cr, it) })
    }
    var customActive by remember { mutableStateOf(hasAnyCustomHaptic(cr)) }

    DisposableEffect(cr) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                masterVibrateOn = runCatching {
                    Settings.System.getInt(cr, Settings.System.VIBRATE_ON, 1) != 0
                }.getOrDefault(true)
                channelValues = HapticChannel.entries.associateWith { readChannelStrength(cr, it) }
                customActive = hasAnyCustomHaptic(cr)
            }
        }
        val uris = buildList {
            add(Settings.System.getUriFor(Settings.System.VIBRATE_ON))
            add(Settings.System.getUriFor(Settings.System.HAPTIC_FEEDBACK_ENABLED))
            add(Settings.System.getUriFor(Settings.System.KEYBOARD_VIBRATION_ENABLED))
            HapticChannel.entries.forEach { ch ->
                add(Settings.System.getUriFor(ch.customKey))
                add(Settings.System.getUriFor(ch.legacyIntensityKey))
            }
        }
        uris.forEach { uri -> runCatching { cr.registerContentObserver(uri, false, observer) } }
        onDispose { cr.unregisterContentObserver(observer) }
    }

    val activePresetId = remember(channelValues, customActive) {
        if (!customActive) {
            "default"
        } else {
            HAPTICS_PRESETS.firstOrNull { preset ->
                !preset.isResetDefault && preset.values.all { (ch, v) -> channelValues[ch] == v }
            }?.id ?: "custom"
        }
    }

    val activeProfileLabel = stringResource(
        when (activePresetId) {
            "soft" -> R.string.haptics_preset_soft
            "crisp" -> R.string.haptics_preset_crisp
            "default" -> R.string.haptics_preset_default
            "punchy" -> R.string.haptics_preset_punchy
            else -> R.string.haptics_preset_custom
        },
    )

    HubPage(
        title = stringResource(R.string.haptics_studio_title),
        subtitle = stringResource(R.string.haptics_studio_subtitle),
        onBack = onBack,
    ) {
        if (!hasVibrator) {
            item(key = "haptics_unsupported") {
                InfoBannerCard(summary = stringResource(R.string.haptics_unsupported))
            }
            return@HubPage
        }

        // 1. Hero Card with master switch + Live Test Pad
        item(key = "haptics_hero") {
            HubSilkHeroCard(serene = serene) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HubGlassChip(serene = serene) {
                        Icon(
                            imageVector = Icons.Rounded.Vibration,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = activeProfileLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = serene.heroOnContent,
                        )
                    }
                    HubGlassChip(serene = serene) {
                        Text(
                            text = "${channelValues[HapticChannel.TOUCH] ?: 100}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.primary,
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = stringResource(R.string.haptics_master_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = serene.heroOnContent,
                        )
                        Text(
                            text = stringResource(R.string.haptics_master_summary),
                            style = MaterialTheme.typography.bodySmall,
                            color = serene.heroOnContent.copy(alpha = 0.72f),
                        )
                    }
                    ExpressiveSwitch(
                        checked = masterVibrateOn,
                        onCheckedChange = { on ->
                            masterVibrateOn = on
                            runCatching {
                                Settings.System.putInt(cr, Settings.System.VIBRATE_ON, if (on) 1 else 0)
                            }
                            if (on) playChannelTestPulseDelayed(context, HapticChannel.TOUCH)
                        },
                    )
                }

                Spacer(Modifier.height(14.dp))

                // 4-button Live Haptic Test Pad
                val quickTests = listOf(
                    HapticChannel.TOUCH to R.string.haptics_test_tap,
                    HapticChannel.KEYBOARD to R.string.haptics_test_keys,
                    HapticChannel.NOTIFICATION to R.string.haptics_test_notif,
                    HapticChannel.RING to R.string.haptics_test_ring,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (masterVibrateOn) 1f else 0.45f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    quickTests.forEach { (channel, labelRes) ->
                        val chActive = masterVibrateOn && (channelValues[channel] ?: 100) > 0
                        Surface(
                            enabled = chActive,
                            onClick = { playChannelTestPulse(context, channel) },
                            shape = RoundedCornerShape(14.dp),
                            color = serene.heroCardBg,
                            contentColor = serene.heroOnContent,
                            modifier = Modifier
                                .weight(1f)
                                .alpha(if (chActive) 1f else 0.45f),
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = channel.icon,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = stringResource(labelRes),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = serene.heroOnContent,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Quick Feel Presets
        item(key = "haptics_presets") {
            HubSereneSectionCard(
                title = stringResource(R.string.haptics_presets_section),
                icon = Icons.Rounded.AutoAwesome,
                serene = serene,
                trailing = if (customActive) {
                    {
                        Surface(
                            onClick = {
                                resetAllHapticStrengths(cr)
                                channelValues = HapticChannel.entries.associateWith { 100 }
                                customActive = false
                                playChannelTestPulseDelayed(context, HapticChannel.TOUCH)
                            },
                            shape = CircleShape,
                            color = colors.secondaryContainer,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    tint = colors.onSecondaryContainer,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = stringResource(R.string.haptics_reset),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSecondaryContainer,
                                )
                            }
                        }
                    }
                } else null,
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (masterVibrateOn) 1f else 0.45f),
                ) {
                    HAPTICS_PRESETS.forEach { preset ->
                        val selected = activePresetId == preset.id
                        Surface(
                            enabled = masterVibrateOn,
                            onClick = {
                                if (preset.isResetDefault) {
                                    resetAllHapticStrengths(cr)
                                    channelValues = preset.values
                                    customActive = false
                                } else {
                                    preset.values.forEach { (ch, v) -> writeChannelStrength(cr, ch, v) }
                                    channelValues = preset.values
                                    customActive = true
                                }
                                playChannelTestPulseDelayed(context, HapticChannel.TOUCH)
                            },
                            shape = CircleShape,
                            color = if (selected) colors.primary else serene.well,
                            contentColor = if (selected) colors.onPrimary else MaterialTheme.colorScheme.onSurface,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = preset.icon,
                                    contentDescription = null,
                                    tint = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = stringResource(preset.titleRes),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) colors.onPrimary else colors.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Per-Category Granular Sliders (0% - 150%)
        item(key = "haptics_channels") {
            HubSereneSectionCard(
                title = stringResource(R.string.haptics_channels_section),
                icon = Icons.Rounded.Tune,
                serene = serene,
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.alpha(if (masterVibrateOn) 1f else 0.45f),
                ) {
                    HapticChannel.entries.forEach { channel ->
                        val pct = channelValues[channel] ?: 100
                        var sliderVal by remember(pct) { mutableIntStateOf(pct) }

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = serene.well,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = if (sliderVal > 0) colors.primaryContainer else colors.surfaceContainerHighest,
                                            modifier = Modifier.size(34.dp),
                                        ) {
                                            Icon(
                                                imageVector = channel.icon,
                                                contentDescription = null,
                                                tint = if (sliderVal > 0) colors.onPrimaryContainer else colors.onSurfaceVariant,
                                                modifier = Modifier.padding(8.dp),
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = stringResource(channel.titleRes),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.onSurface,
                                            )
                                            Text(
                                                text = stringResource(channel.summaryRes),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = if (sliderVal == 0) {
                                                stringResource(R.string.state_off)
                                            } else {
                                                "$sliderVal%"
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (sliderVal == 0) colors.onSurfaceVariant else colors.primary,
                                        )
                                        IconButton(
                                            enabled = masterVibrateOn && sliderVal > 0,
                                            onClick = { playChannelTestPulse(context, channel) },
                                            modifier = Modifier.size(32.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = stringResource(R.string.haptics_test_button),
                                                tint = colors.primary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }

                                Slider(
                                    value = sliderVal.toFloat(),
                                    onValueChange = { raw ->
                                        sliderVal = ((raw / 5f).roundToInt() * 5).coerceIn(0, MAX_STRENGTH_PCT)
                                    },
                                    onValueChangeFinished = {
                                        writeChannelStrength(cr, channel, sliderVal)
                                        channelValues = channelValues + (channel to sliderVal)
                                        customActive = true
                                        if (sliderVal > 0) {
                                            playChannelTestPulseDelayed(context, channel)
                                        } else {
                                            haptic(Haptic.TOGGLE_OFF)
                                        }
                                    },
                                    valueRange = 0f..MAX_STRENGTH_PCT.toFloat(),
                                    enabled = masterVibrateOn,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
