/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.content.Intent
import android.os.SystemProperties
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.zeroone.hub.R
import org.zeroone.hub.data.readSysString
import org.zeroone.hub.data.writeSysString
import org.zeroone.hub.ui.Haptic
import org.zeroone.hub.ui.HubGlassChip
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.HubSereneSectionCard
import org.zeroone.hub.ui.HubSilkHeroCard
import org.zeroone.hub.ui.rememberHaptic
import org.zeroone.hub.ui.rememberHubSerenePalette
import org.zeroone.support.expressive.ExpressiveSwitch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GesturesAndScreenshotScreen(
    onOpenClipboardHistory: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = rememberHaptic()
    val serene = rememberHubSerenePalette()
    val colors = MaterialTheme.colorScheme

    // #15 One-Handed Edge Gestures (OHO+)
    val initEdge = remember {
        runCatching { JSONObject(readSysString(context, "zeroone_edge_gestures_config", "{}")) }
            .getOrElse { JSONObject() }
    }
    var edgeEnabled by remember { mutableStateOf(initEdge.optBoolean("enabled", false)) }
    var edgeStraight by remember { mutableStateOf(initEdge.optString("rightStraight", "back")) }
    var edgeUp by remember { mutableStateOf(initEdge.optString("rightUp", "notifications")) }
    var edgeDown by remember { mutableStateOf(initEdge.optString("rightDown", "screenshot")) }

    fun saveEdge() {
        val j = JSONObject().apply {
            put("enabled", edgeEnabled)
            put("leftStraight", edgeStraight)
            put("leftUp", edgeUp)
            put("leftDown", edgeDown)
            put("rightStraight", edgeStraight)
            put("rightUp", edgeUp)
            put("rightDown", edgeDown)
        }
        writeSysString(context, "zeroone_edge_gestures_config", j.toString())
    }

    // #16 Back Tap (Quick Tap 2x / 3x)
    val initBackTap = remember {
        runCatching { JSONObject(readSysString(context, "zeroone_back_tap_config", "{}")) }
            .getOrElse { JSONObject() }
    }
    var btEnabled by remember { mutableStateOf(initBackTap.optBoolean("enabled", false)) }
    var btDouble by remember { mutableStateOf(initBackTap.optString("doubleAction", "screenshot")) }
    var btTriple by remember { mutableStateOf(initBackTap.optString("tripleAction", "torch")) }
    var btSens by remember { mutableIntStateOf(initBackTap.optInt("sensitivity", 2)) }

    fun saveBackTap() {
        val j = JSONObject().apply {
            put("enabled", btEnabled)
            put("doubleAction", btDouble)
            put("tripleAction", btTriple)
            put("sensitivity", btSens)
        }
        writeSysString(context, "zeroone_back_tap_config", j.toString())
    }

    // #17 Flip-to-Shhh & Chop-Chop Torch
    val initMotion = remember {
        runCatching { JSONObject(readSysString(context, "zeroone_motion_gestures_config", "{}")) }
            .getOrElse { JSONObject() }
    }
    var flipDnd by remember { mutableStateOf(initMotion.optBoolean("flipDnd", false)) }
    var chopTorch by remember { mutableStateOf(initMotion.optBoolean("chopTorch", false)) }

    fun saveMotion() {
        val j = JSONObject().apply {
            put("flipDnd", flipDnd)
            put("chopTorch", chopTorch)
        }
        writeSysString(context, "zeroone_motion_gestures_config", j.toString())
    }

    // #18 Smart Screenshot Studio
    var screenshotSound by remember {
        mutableStateOf(SystemProperties.getBoolean("persist.sys.zeroone.screenshot_sound", true))
    }

    val edgeActions = listOf(
        "back" to stringResource(R.string.gest_act_back),
        "recents" to stringResource(R.string.gest_act_recents),
        "notifications" to stringResource(R.string.gest_act_notif),
        "screenshot" to stringResource(R.string.gest_act_screenshot),
        "torch" to stringResource(R.string.gest_act_torch),
        "home" to stringResource(R.string.gest_act_home),
    )

    val btActions = listOf(
        "none" to stringResource(R.string.state_off),
        "screenshot" to stringResource(R.string.gest_act_screenshot),
        "torch" to stringResource(R.string.gest_act_torch),
        "camera" to stringResource(R.string.gest_act_camera),
        "play_pause" to stringResource(R.string.gest_act_play_pause),
        "notif" to stringResource(R.string.gest_act_notif),
    )

    HubPage(
        title = stringResource(R.string.gest_title),
        subtitle = stringResource(R.string.gest_subtitle),
        onBack = onBack,
    ) {
        item(key = "gest_hero") {
            HubSilkHeroCard(serene = serene) {
                HubGlassChip(serene = serene) {
                    Icon(Icons.Rounded.Gesture, null, tint = colors.primary, modifier = Modifier.size(14.dp))
                    Text(
                        text = stringResource(R.string.gest_hero_chip),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = serene.heroOnContent,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.gest_hero_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = serene.heroOnContent,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.gest_hero_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = serene.heroOnContent.copy(alpha = 0.78f),
                )
            }
        }

        // #15 One-Handed Edge Gestures (OHO+)
        item(key = "gest_edge") {
            HubSereneSectionCard(
                title = stringResource(R.string.gest_edge_title),
                icon = Icons.Rounded.Swipe,
                serene = serene,
                trailing = {
                    ExpressiveSwitch(
                        checked = edgeEnabled,
                        onCheckedChange = {
                            haptic(if (it) Haptic.TOGGLE_ON else Haptic.TOGGLE_OFF)
                            edgeEnabled = it
                            saveEdge()
                        },
                    )
                },
            ) {
                ActionPickerRow(stringResource(R.string.gest_dir_straight), edgeActions, edgeStraight, serene) {
                    edgeStraight = it; saveEdge()
                }
                Spacer(Modifier.height(10.dp))
                ActionPickerRow(stringResource(R.string.gest_dir_up), edgeActions, edgeUp, serene) {
                    edgeUp = it; saveEdge()
                }
                Spacer(Modifier.height(10.dp))
                ActionPickerRow(stringResource(R.string.gest_dir_down), edgeActions, edgeDown, serene) {
                    edgeDown = it; saveEdge()
                }
            }
        }

        // #16 Back Tap (Quick Tap 2x / 3x)
        item(key = "gest_backtap") {
            HubSereneSectionCard(
                title = stringResource(R.string.gest_bt_title),
                icon = Icons.Rounded.TouchApp,
                serene = serene,
                trailing = {
                    ExpressiveSwitch(
                        checked = btEnabled,
                        onCheckedChange = {
                            haptic(if (it) Haptic.TOGGLE_ON else Haptic.TOGGLE_OFF)
                            btEnabled = it
                            saveBackTap()
                        },
                    )
                },
            ) {
                ActionPickerRow(stringResource(R.string.gest_bt_double), btActions, btDouble, serene) {
                    btDouble = it; saveBackTap()
                }
                Spacer(Modifier.height(10.dp))
                ActionPickerRow(stringResource(R.string.gest_bt_triple), btActions, btTriple, serene) {
                    btTriple = it; saveBackTap()
                }
                Spacer(Modifier.height(10.dp))
                Text(stringResource(R.string.gest_bt_sens), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        1 to stringResource(R.string.gest_sens_low),
                        2 to stringResource(R.string.gest_sens_med),
                        3 to stringResource(R.string.gest_sens_high),
                    ).forEach { (s, lbl) ->
                        val sel = btSens == s
                        Surface(
                            onClick = {
                                haptic(Haptic.CLICK)
                                btSens = s
                                saveBackTap()
                            },
                            shape = CircleShape,
                            color = if (sel) serene.tonalActive else serene.well,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = if (sel) BorderStroke(1.dp, colors.primary.copy(alpha = 0.5f)) else null,
                        ) {
                            Text(lbl, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                        }
                    }
                }
            }
        }

        // #17 Flip-to-Shhh & Chop-Chop Flashlight
        item(key = "gest_motion") {
            HubSereneSectionCard(
                title = stringResource(R.string.gest_motion_title),
                icon = Icons.Rounded.DoNotDisturbOn,
                serene = serene,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SleepToggleRow(
                        icon = Icons.Rounded.DoNotDisturbOn,
                        title = stringResource(R.string.gest_flip_dnd_title),
                        subtitle = stringResource(R.string.gest_flip_dnd_sub),
                        checked = flipDnd,
                        serene = serene,
                    ) { flipDnd = it; saveMotion() }
                    SleepToggleRow(
                        icon = Icons.Rounded.FlashlightOn,
                        title = stringResource(R.string.gest_chop_torch_title),
                        subtitle = stringResource(R.string.gest_chop_torch_sub),
                        checked = chopTorch,
                        serene = serene,
                    ) { chopTorch = it; saveMotion() }
                }
            }
        }

        // #18 Smart Screenshot Studio & #23 Quick Screen Text Helper
        item(key = "gest_screenshot") {
            HubSereneSectionCard(
                title = stringResource(R.string.gest_shot_title),
                icon = Icons.Rounded.Screenshot,
                serene = serene,
            ) {
                SleepToggleRow(
                    icon = Icons.Rounded.VolumeOff,
                    title = stringResource(R.string.gest_shot_sound_title),
                    subtitle = stringResource(R.string.gest_shot_sound_sub),
                    checked = screenshotSound,
                    serene = serene,
                ) {
                    screenshotSound = it
                    runCatching { SystemProperties.set("persist.sys.zeroone.screenshot_sound", if (it) "true" else "false") }
                }
                Spacer(Modifier.height(10.dp))
                val cleanedMsg = stringResource(R.string.gest_shot_cleaned)
                Button(
                    onClick = {
                        haptic(Haptic.CLICK)
                        scope.launch {
                            val deleted = withContext(Dispatchers.IO) {
                                runCatching {
                                    val cutoff = (System.currentTimeMillis() - 7L * 86_400_000L) / 1000L
                                    context.contentResolver.delete(
                                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                                        "${MediaStore.Images.Media.RELATIVE_PATH} LIKE ? AND ${MediaStore.Images.Media.DATE_ADDED} < ?",
                                        arrayOf("%Screenshots%", cutoff.toString()),
                                    )
                                }.getOrDefault(0)
                            }
                            Toast.makeText(context, String.format(cleanedMsg, deleted), Toast.LENGTH_SHORT).show()
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.gest_shot_clean_btn))
                }
                Spacer(Modifier.height(8.dp))
                Surface(
                    onClick = {
                        haptic(Haptic.CLICK)
                        runCatching { context.sendBroadcast(Intent("org.zeroone.action.TAKE_SCREENSHOT")) }
                        onOpenClipboardHistory()
                    },
                    shape = CircleShape,
                    color = serene.well,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.gest_text_extract_btn),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.primary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActionPickerRow(
    label: String,
    options: List<Pair<String, String>>,
    selected: String,
    serene: org.zeroone.hub.ui.HubSerenePalette,
    onSelect: (String) -> Unit,
) {
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    Text(text = label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(6.dp))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { (key, title) ->
            val sel = selected == key
            Surface(
                onClick = {
                    haptic(Haptic.CLICK)
                    onSelect(key)
                },
                shape = CircleShape,
                color = if (sel) serene.tonalActive else serene.well,
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = if (sel) BorderStroke(1.dp, colors.primary.copy(alpha = 0.5f)) else null,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                )
            }
        }
    }
}
