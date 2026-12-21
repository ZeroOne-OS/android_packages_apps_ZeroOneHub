/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.content.Context
import android.os.SystemProperties
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.roundToInt
import org.json.JSONObject
import org.zeroone.hub.R
import org.zeroone.hub.data.readSysInt
import org.zeroone.hub.data.readSysString
import org.zeroone.hub.data.writeSysInt
import org.zeroone.hub.data.writeSysString
import org.zeroone.hub.ui.Haptic
import org.zeroone.hub.ui.HubChoiceRow
import org.zeroone.hub.ui.HubGroup
import org.zeroone.hub.ui.HubNoteRow
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.HubSliderRow
import org.zeroone.hub.ui.HubToggleRow
import org.zeroone.hub.ui.rememberHaptic

private fun json(context: Context, key: String): JSONObject =
    runCatching { JSONObject(readSysString(context, key, "{}")) }.getOrElse { JSONObject() }

@Composable
private fun VolumeStepsRow(title: Int, prop: String, default: Int, range: IntRange, by: Int = 1) {
    var steps by remember {
        mutableIntStateOf(SystemProperties.getInt(prop, default).coerceIn(range.first, range.last))
    }
    HubSliderRow(
        title = stringResource(title),
        valueText = stringResource(R.string.snd2_steps_value, steps),
        value = steps.toFloat(),
        range = range.first.toFloat()..range.last.toFloat(),
        onFinished = { runCatching { SystemProperties.set(prop, steps.toString()) } },
    ) { steps = ((it / by).roundToInt() * by).coerceIn(range.first, range.last) }
}

/** Playback, volume steps, headphones and calls. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SoundAndCallStudioScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val haptic = rememberHaptic()

    var multi by remember { mutableStateOf(readSysInt(context, "zeroone_multi_sound_enabled", 0) == 1) }
    var mono by remember {
        mutableStateOf(runCatching { Settings.System.getInt(cr, Settings.System.MASTER_MONO, 0) == 1 }.getOrDefault(false))
    }
    var balance by remember {
        mutableFloatStateOf(
            runCatching { Settings.System.getFloat(cr, Settings.System.MASTER_BALANCE, 0f) }
                .getOrDefault(0f).coerceIn(-1f, 1f),
        )
    }

    val call = remember { json(context, "zeroone_call_vibrate_config") }
    var vibConnect by remember { mutableStateOf(call.optBoolean("connect", false)) }
    var vibEnd by remember { mutableStateOf(call.optBoolean("disconnect", false)) }
    var flip by remember { mutableStateOf(call.optBoolean("flipSilence", false)) }
    fun saveCall() = writeSysString(
        context,
        "zeroone_call_vibrate_config",
        call.put("connect", vibConnect).put("disconnect", vibEnd).put("flipSilence", flip).toString(),
    )

    val headset = remember { json(context, "zeroone_headset_auto_config") }
    var safePct by remember { mutableIntStateOf(headset.optInt("safeVolumePct", 0)) }
    var openPkg by remember { mutableStateOf(headset.optString("autoLaunchPkg", "")) }
    fun saveHeadset() = writeSysString(
        context,
        "zeroone_headset_auto_config",
        headset.put("safeVolumePct", safePct).put("autoLaunchPkg", openPkg).toString(),
    )
    // Only music apps that are here; the chosen one stays listed so it can be turned off
    val off = stringResource(R.string.snd2_off)
    val players = remember(off) {
        listOf("" to off) + listOf(
            "com.spotify.music" to "Spotify",
            "com.google.android.apps.youtube.music" to "YouTube Music",
            "com.apple.android.music" to "Apple Music",
        ).filter { (pkg, _) ->
            pkg == openPkg || context.packageManager.getLaunchIntentForPackage(pkg) != null
        }
    }

    val auto = remember { json(context, "zeroone_call_automation_config") }
    var answerSec by remember { mutableIntStateOf(auto.optInt("autoAnswerSec", 0)) }
    var prefixes by remember {
        mutableStateOf(auto.optString("spamPrefixes", "").split(",").map { it.trim() }.filter { it.length >= 3 })
    }
    var draft by remember { mutableStateOf("") }
    fun saveAuto() = writeSysString(
        context,
        "zeroone_call_automation_config",
        auto.put("autoAnswerSec", answerSec).put("spamPrefixes", prefixes.joinToString(",")).toString(),
    )
    fun addPrefix() {
        val clean = draft.trim()
        if (clean.length < 3 || clean in prefixes) return
        haptic(Haptic.CLICK)
        prefixes = prefixes + clean
        draft = ""
        saveAuto()
    }

    HubPage(title = stringResource(R.string.snd2_title), onBack = onBack) {
        item(key = "snd_play") {
            HubGroup(stringResource(R.string.snd2_playback)) {
                HubToggleRow(
                    stringResource(R.string.snd2_multi), multi, summary = stringResource(R.string.snd2_multi_sub),
                ) {
                    multi = it
                    writeSysInt(context, "zeroone_multi_sound_enabled", if (it) 1 else 0)
                }
                HubToggleRow(
                    stringResource(R.string.snd2_mono), mono, summary = stringResource(R.string.snd2_mono_sub),
                ) {
                    mono = it
                    runCatching { Settings.System.putInt(cr, Settings.System.MASTER_MONO, if (it) 1 else 0) }
                }
                val pct = (abs(balance) * 100f).roundToInt()
                HubSliderRow(
                    title = stringResource(R.string.snd2_balance),
                    valueText = when {
                        pct == 0 -> stringResource(R.string.snd2_balance_center)
                        balance < 0f -> stringResource(R.string.snd2_balance_left, pct)
                        else -> stringResource(R.string.snd2_balance_right, pct)
                    },
                    value = balance,
                    range = -1f..1f,
                ) { v ->
                    balance = if (abs(v) < 0.08f) 0f else v.coerceIn(-1f, 1f)
                    runCatching { Settings.System.putFloat(cr, Settings.System.MASTER_BALANCE, balance) }
                }
            }
        }
        item(key = "snd_headset") {
            HubGroup(stringResource(R.string.snd2_headset)) {
                HubChoiceRow(
                    title = stringResource(R.string.snd2_safe),
                    options = listOf(0 to off) +
                        listOf(40, 50, 60, 70, 80).map { it to stringResource(R.string.rules_percent, it) },
                    selected = safePct,
                ) {
                    safePct = it
                    saveHeadset()
                }
                if (players.size > 1) {
                    HubChoiceRow(stringResource(R.string.snd2_open), players, openPkg, chips = true) {
                        openPkg = it
                        saveHeadset()
                    }
                }
            }
        }
        item(key = "snd_calls") {
            HubGroup(stringResource(R.string.snd2_calls)) {
                HubToggleRow(stringResource(R.string.snd2_vib_connect), vibConnect) { vibConnect = it; saveCall() }
                HubToggleRow(stringResource(R.string.snd2_vib_end), vibEnd) { vibEnd = it; saveCall() }
                HubToggleRow(stringResource(R.string.snd2_flip), flip) { flip = it; saveCall() }
                HubChoiceRow(
                    title = stringResource(R.string.snd2_answer),
                    options = listOf(0 to off) + listOf(3, 5, 8).map { it to stringResource(R.string.snd2_seconds, it) },
                    selected = answerSec,
                ) {
                    answerSec = it
                    saveAuto()
                }
            }
        }
        item(key = "snd_block") {
            HubGroup(stringResource(R.string.snd2_block)) {
                HubNoteRow(stringResource(R.string.snd2_block_sub))
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.filter { ch -> ch.isDigit() || ch == '+' }.take(12) },
                    placeholder = { Text(stringResource(R.string.snd2_block_hint)) },
                    trailingIcon = {
                        IconButton(onClick = { addPrefix() }, enabled = draft.length >= 3) {
                            Icon(Icons.Rounded.Add, stringResource(R.string.snd2_block_add))
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { addPrefix() }),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                )
                if (prefixes.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 16.dp),
                    ) {
                        prefixes.forEach { p ->
                            InputChip(
                                selected = false,
                                onClick = {
                                    haptic(Haptic.CLICK)
                                    prefixes = prefixes - p
                                    saveAuto()
                                },
                                label = { Text(p) },
                                trailingIcon = {
                                    Icon(
                                        Icons.Rounded.Close,
                                        stringResource(R.string.snd2_block_remove, p),
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }
        item(key = "snd_steps") {
            HubGroup(stringResource(R.string.snd2_steps), note = stringResource(R.string.snd2_steps_note)) {
                VolumeStepsRow(R.string.snd2_steps_media, "persist.sys.zeroone.vol_steps_media", 25, 15..60, by = 5)
                VolumeStepsRow(R.string.snd2_steps_call, "persist.sys.zeroone.vol_steps_call", 7, 5..25)
                VolumeStepsRow(R.string.snd2_steps_ring, "persist.sys.zeroone.vol_steps_ring", 15, 7..30)
                VolumeStepsRow(R.string.snd2_steps_alarm, "persist.sys.zeroone.vol_steps_alarm", 15, 7..30)
            }
        }
    }
}
