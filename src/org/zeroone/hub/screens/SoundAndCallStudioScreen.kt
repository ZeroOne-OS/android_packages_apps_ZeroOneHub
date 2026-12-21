/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.os.SystemProperties
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.PhoneDisabled
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import org.json.JSONObject
import org.zeroone.hub.R
import org.zeroone.hub.data.readSysInt
import org.zeroone.hub.data.readSysString
import org.zeroone.hub.data.writeSysInt
import org.zeroone.hub.data.writeSysString
import org.zeroone.hub.ui.Haptic
import org.zeroone.hub.ui.HubGlassChip
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.HubSereneSectionCard
import org.zeroone.hub.ui.HubSilkHeroCard
import org.zeroone.hub.ui.rememberHaptic
import org.zeroone.hub.ui.rememberHubSerenePalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SoundAndCallStudioScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val haptic = rememberHaptic()
    val serene = rememberHubSerenePalette()
    val colors = MaterialTheme.colorScheme

    // #11 Multi-Sound / Dual Audio Focus
    var multiSound by remember {
        mutableStateOf(readSysInt(context, "zeroone_multi_sound_enabled", 0) == 1)
    }

    // #12 Fine Volume Steps
    var mediaSteps by remember {
        mutableIntStateOf(SystemProperties.getInt("persist.sys.zeroone.vol_steps_media", 25).coerceIn(15, 60))
    }
    var callSteps by remember {
        mutableIntStateOf(SystemProperties.getInt("persist.sys.zeroone.vol_steps_call", 7).coerceIn(5, 25))
    }
    var ringSteps by remember {
        mutableIntStateOf(SystemProperties.getInt("persist.sys.zeroone.vol_steps_ring", 15).coerceIn(7, 30))
    }
    var alarmSteps by remember {
        mutableIntStateOf(SystemProperties.getInt("persist.sys.zeroone.vol_steps_alarm", 15).coerceIn(7, 30))
    }

    // #13 Smart Call Haptics & Flip-to-Silence
    val initCall = remember {
        runCatching { JSONObject(readSysString(context, "zeroone_call_vibrate_config", "{}")) }
            .getOrElse { JSONObject() }
    }
    var vibConnect by remember { mutableStateOf(initCall.optBoolean("connect", false)) }
    var vibDisconnect by remember { mutableStateOf(initCall.optBoolean("disconnect", false)) }
    var flipSilence by remember { mutableStateOf(initCall.optBoolean("flipSilence", false)) }

    fun saveCall() {
        val j = JSONObject().apply {
            put("connect", vibConnect)
            put("disconnect", vibDisconnect)
            put("flipSilence", flipSilence)
        }
        writeSysString(context, "zeroone_call_vibrate_config", j.toString())
    }

    // #14 Headset / TWS Auto-Action & Safe Volume
    val initHs = remember {
        runCatching { JSONObject(readSysString(context, "zeroone_headset_auto_config", "{}")) }
            .getOrElse { JSONObject() }
    }
    var safeVolPct by remember { mutableIntStateOf(initHs.optInt("safeVolumePct", 0)) }
    var launchPkg by remember { mutableStateOf(initHs.optString("autoLaunchPkg", "")) }

    fun saveHs() {
        val j = JSONObject().apply {
            put("safeVolumePct", safeVolPct)
            put("autoLaunchPkg", launchPkg)
        }
        writeSysString(context, "zeroone_headset_auto_config", j.toString())
    }

    // One-Ear TWS Mono Audio & L/R Balance (native AudioService Settings.System)
    var monoAudio by remember {
        mutableStateOf(
            runCatching {
                Settings.System.getInt(context.contentResolver, Settings.System.MASTER_MONO, 0) == 1
            }.getOrDefault(false)
        )
    }
    var audioBalance by remember {
        mutableFloatStateOf(
            runCatching {
                Settings.System.getFloat(context.contentResolver, Settings.System.MASTER_BALANCE, 0f)
            }.getOrDefault(0f).coerceIn(-1f, 1f)
        )
    }

    // Headset Auto-Answer (Mode Berkendara) & Spam Prefix Blocker
    val initCallAuto = remember {
        runCatching { JSONObject(readSysString(context, "zeroone_call_automation_config", "{}")) }
            .getOrElse { JSONObject() }
    }
    var autoAnswerSec by remember { mutableIntStateOf(initCallAuto.optInt("autoAnswerSec", 0)) }
    var spamPrefixes by remember {
        mutableStateOf(
            initCallAuto.optString("spamPrefixes", "")
                .split(",").map { it.trim() }.filter { it.length >= 3 }
        )
    }
    var prefixInput by remember { mutableStateOf("") }

    fun saveCallAuto() {
        val j = JSONObject().apply {
            put("autoAnswerSec", autoAnswerSec)
            put("spamPrefixes", spamPrefixes.joinToString(","))
        }
        writeSysString(context, "zeroone_call_automation_config", j.toString())
    }

    HubPage(
        title = stringResource(R.string.snd_title),
        subtitle = stringResource(R.string.snd_subtitle),
        onBack = onBack,
    ) {
        item(key = "snd_hero") {
            HubSilkHeroCard(serene = serene) {
                HubGlassChip(serene = serene) {
                    Icon(Icons.Rounded.GraphicEq, null, tint = colors.primary, modifier = Modifier.size(14.dp))
                    Text(
                        text = stringResource(R.string.snd_hero_chip),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = serene.heroOnContent,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.snd_hero_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = serene.heroOnContent,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.snd_hero_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = serene.heroOnContent.copy(alpha = 0.78f),
                )
            }
        }

        // #11 Multi-Sound + #12 Fine Volume Steps
        item(key = "snd_multi_vol") {
            HubSereneSectionCard(
                title = stringResource(R.string.snd_sec_audio),
                icon = Icons.Rounded.VolumeUp,
                serene = serene,
            ) {
                SleepToggleRow(
                    icon = Icons.Rounded.GraphicEq,
                    title = stringResource(R.string.snd_multi_title),
                    subtitle = stringResource(R.string.snd_multi_sub),
                    checked = multiSound,
                    serene = serene,
                ) {
                    multiSound = it
                    writeSysInt(context, "zeroone_multi_sound_enabled", if (it) 1 else 0)
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.snd_steps_header),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(R.string.snd_steps_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))

                Text(stringResource(R.string.snd_steps_media, mediaSteps), style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = mediaSteps.toFloat(),
                    onValueChange = {
                        val v = (it / 5f).roundToInt() * 5
                        mediaSteps = v.coerceIn(15, 60)
                        runCatching { SystemProperties.set("persist.sys.zeroone.vol_steps_media", "$mediaSteps") }
                    },
                    valueRange = 15f..60f,
                    steps = 8,
                )

                Text(stringResource(R.string.snd_steps_call, callSteps), style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = callSteps.toFloat(),
                    onValueChange = {
                        callSteps = it.roundToInt().coerceIn(5, 25)
                        runCatching { SystemProperties.set("persist.sys.zeroone.vol_steps_call", "$callSteps") }
                    },
                    valueRange = 5f..25f,
                    steps = 19,
                )

                Text(stringResource(R.string.snd_steps_ring, ringSteps), style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = ringSteps.toFloat(),
                    onValueChange = {
                        ringSteps = it.roundToInt().coerceIn(7, 30)
                        runCatching { SystemProperties.set("persist.sys.zeroone.vol_steps_ring", "$ringSteps") }
                    },
                    valueRange = 7f..30f,
                )

                Text(stringResource(R.string.snd_steps_alarm, alarmSteps), style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = alarmSteps.toFloat(),
                    onValueChange = {
                        alarmSteps = it.roundToInt().coerceIn(7, 30)
                        runCatching { SystemProperties.set("persist.sys.zeroone.vol_steps_alarm", "$alarmSteps") }
                    },
                    valueRange = 7f..30f,
                )
            }
        }

        // #13 Smart Call Haptics & Flip-to-Silence
        item(key = "snd_call") {
            HubSereneSectionCard(
                title = stringResource(R.string.snd_sec_call),
                icon = Icons.Rounded.Call,
                serene = serene,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SleepToggleRow(
                        icon = Icons.Rounded.Vibration,
                        title = stringResource(R.string.snd_call_connect),
                        checked = vibConnect,
                        serene = serene,
                    ) { vibConnect = it; saveCall() }
                    SleepToggleRow(
                        icon = Icons.Rounded.PhoneDisabled,
                        title = stringResource(R.string.snd_call_disconnect),
                        checked = vibDisconnect,
                        serene = serene,
                    ) { vibDisconnect = it; saveCall() }
                    SleepToggleRow(
                        icon = Icons.Rounded.ScreenRotation,
                        title = stringResource(R.string.snd_call_flip),
                        subtitle = stringResource(R.string.snd_call_flip_sub),
                        checked = flipSilence,
                        serene = serene,
                    ) { flipSilence = it; saveCall() }
                }
            }
        }

        // #14 Headset / TWS Auto-Action & Safe Volume
        item(key = "snd_headset") {
            HubSereneSectionCard(
                title = stringResource(R.string.snd_sec_headset),
                icon = Icons.Rounded.Headphones,
                serene = serene,
            ) {
                Text(
                    text = stringResource(R.string.snd_safe_vol_label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(0, 40, 50, 60, 70, 80).forEach { pct ->
                        val sel = safeVolPct == pct
                        Surface(
                            onClick = {
                                haptic(Haptic.CLICK)
                                safeVolPct = pct
                                saveHs()
                            },
                            shape = CircleShape,
                            color = if (sel) serene.tonalActive else serene.well,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = if (sel) BorderStroke(1.dp, colors.primary.copy(alpha = 0.5f)) else null,
                        ) {
                            Text(
                                text = if (pct == 0) stringResource(R.string.state_off) else "$pct%",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.snd_auto_launch_label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(6.dp))
                val players = listOf(
                    "" to stringResource(R.string.state_off),
                    "com.spotify.music" to "Spotify",
                    "com.google.android.apps.youtube.music" to "YT Music",
                    "com.apple.android.music" to "Apple Music",
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    players.forEach { (pkg, label) ->
                        val sel = launchPkg == pkg
                        Surface(
                            onClick = {
                                haptic(Haptic.CLICK)
                                launchPkg = pkg
                                saveHs()
                            },
                            shape = CircleShape,
                            color = if (sel) serene.tonalActive else serene.well,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = if (sel) BorderStroke(1.dp, colors.primary.copy(alpha = 0.5f)) else null,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                SleepToggleRow(
                    icon = Icons.Rounded.Hearing,
                    title = stringResource(R.string.snd_mono_title),
                    subtitle = stringResource(R.string.snd_mono_sub),
                    checked = monoAudio,
                    serene = serene,
                ) { on ->
                    monoAudio = on
                    runCatching {
                        Settings.System.putInt(
                            context.contentResolver,
                            Settings.System.MASTER_MONO,
                            if (on) 1 else 0,
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.snd_balance_label, (audioBalance * 100f).roundToInt()),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Slider(
                    value = audioBalance,
                    onValueChange = { v ->
                        val snapped = if (kotlin.math.abs(v) < 0.08f) 0f else v.coerceIn(-1f, 1f)
                        audioBalance = snapped
                        runCatching {
                            Settings.System.putFloat(
                                context.contentResolver,
                                Settings.System.MASTER_BALANCE,
                                snapped,
                            )
                        }
                    },
                    valueRange = -1f..1f,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        -1f to stringResource(R.string.snd_bal_left),
                        0f to stringResource(R.string.snd_bal_center),
                        1f to stringResource(R.string.snd_bal_right),
                    ).forEach { (v, lbl) ->
                        val sel = kotlin.math.abs(audioBalance - v) < 0.05f
                        Surface(
                            onClick = {
                                haptic(Haptic.CLICK)
                                audioBalance = v
                                runCatching {
                                    Settings.System.putFloat(
                                        context.contentResolver,
                                        Settings.System.MASTER_BALANCE,
                                        v,
                                    )
                                }
                            },
                            shape = CircleShape,
                            color = if (sel) serene.tonalActive else serene.well,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = if (sel) BorderStroke(1.dp, colors.primary.copy(alpha = 0.5f)) else null,
                        ) {
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
            }
        }

        // Headset Auto-Answer (Mode Berkendara) & Spam Prefix Blocker
        item(key = "snd_call_auto") {
            HubSereneSectionCard(
                title = stringResource(R.string.snd_auto_answer_title),
                icon = Icons.Rounded.Block,
                serene = serene,
            ) {
                Text(
                    text = stringResource(R.string.snd_auto_answer_sub),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(0, 3, 5, 8).forEach { sec ->
                        val sel = autoAnswerSec == sec
                        Surface(
                            onClick = {
                                haptic(Haptic.CLICK)
                                autoAnswerSec = sec
                                saveCallAuto()
                            },
                            shape = CircleShape,
                            color = if (sel) serene.tonalActive else serene.well,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = if (sel) BorderStroke(1.dp, colors.primary.copy(alpha = 0.5f)) else null,
                        ) {
                            Text(
                                text = if (sec == 0) stringResource(R.string.state_off) else "${sec}s",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.snd_spam_title),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(R.string.snd_spam_sub),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = prefixInput,
                        onValueChange = { prefixInput = it.filter { ch -> ch.isDigit() || ch == '+' }.take(12) },
                        placeholder = { Text(stringResource(R.string.snd_spam_hint)) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = {
                            val clean = prefixInput.trim()
                            if (clean.length >= 3 && clean !in spamPrefixes) {
                                haptic(Haptic.CLICK)
                                spamPrefixes = spamPrefixes + clean
                                prefixInput = ""
                                saveCallAuto()
                            }
                        },
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = colors.primary)
                    }
                }
                if (spamPrefixes.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        spamPrefixes.forEach { p ->
                            Surface(
                                onClick = {
                                    haptic(Haptic.CLICK)
                                    spamPrefixes = spamPrefixes - p
                                    saveCallAuto()
                                },
                                shape = CircleShape,
                                color = serene.tonalActive,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 11.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(p, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                    Icon(Icons.Rounded.Close, null, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
