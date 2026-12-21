/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.content.Context
import android.content.Intent
import android.os.SystemProperties
import android.provider.MediaStore
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import lineageos.providers.LineageSettings
import org.json.JSONObject
import org.zeroone.hub.R
import org.zeroone.hub.data.readSysString
import org.zeroone.hub.data.writeSysString
import org.zeroone.hub.ui.Haptic
import org.zeroone.hub.ui.HubChoiceRow
import org.zeroone.hub.ui.HubGroup
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.HubToggleRow
import org.zeroone.hub.ui.HubValueRow
import org.zeroone.hub.ui.rememberHaptic
import org.zeroone.hub.ui.rememberHubSerenePalette

/** What a gesture can run, by the id ZeroOneOverlaysController and ZeroOneSmartSystemService know. */
private data class GestureAction(val id: String, val title: Int, val icon: ImageVector)

private val ACTIONS = listOf(
    GestureAction("back", R.string.gest_act_back, Icons.AutoMirrored.Rounded.ArrowBack),
    GestureAction("home", R.string.gest_act_home, Icons.Rounded.Home),
    GestureAction("recents", R.string.gest_act_recents, Icons.Rounded.ViewCarousel),
    GestureAction("notifications", R.string.gest_act_notif, Icons.Rounded.Notifications),
    GestureAction("screenshot", R.string.gest_act_screenshot, Icons.Rounded.Screenshot),
    GestureAction("torch", R.string.gest_act_torch, Icons.Rounded.FlashlightOn),
    GestureAction("camera", R.string.gest_act_camera, Icons.Rounded.PhotoCamera),
    GestureAction("play_pause", R.string.gest_act_play_pause, Icons.Rounded.PlayArrow),
    GestureAction("none", R.string.gest2_none, Icons.Rounded.Block),
)

/** Back tap calls notifications "notif". */
private fun actionOf(id: String) =
    ACTIONS.firstOrNull { it.id == if (id == "notif") "notifications" else id } ?: ACTIONS.last()

private enum class Trigger(val title: Int) {
    IN(R.string.gest2_in),
    UP(R.string.gest2_up),
    DOWN(R.string.gest2_down),
    TWO(R.string.gest2_two),
    THREE(R.string.gest2_three),
}

private fun config(context: Context, key: String): JSONObject =
    runCatching { JSONObject(readSysString(context, key, "{}")) }.getOrElse { JSONObject() }

/** Edge swipes, back tap, motion, the hardware buttons and screenshots. */
@Composable
fun GesturesAndScreenshotScreen(onOpenClipboardHistory: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val scope = rememberCoroutineScope()

    val edge = remember { config(context, "zeroone_edge_gestures_config") }
    val tap = remember { config(context, "zeroone_back_tap_config") }
    var edgeOn by remember { mutableStateOf(edge.optBoolean("enabled", false)) }
    var tapOn by remember { mutableStateOf(tap.optBoolean("enabled", false)) }
    var strength by remember { mutableIntStateOf(tap.optInt("sensitivity", 2)) }
    var chosen by remember {
        mutableStateOf(
            mapOf(
                Trigger.IN to edge.optString("rightStraight", "back"),
                Trigger.UP to edge.optString("rightUp", "notifications"),
                Trigger.DOWN to edge.optString("rightDown", "screenshot"),
                Trigger.TWO to tap.optString("doubleAction", "screenshot"),
                Trigger.THREE to tap.optString("tripleAction", "torch"),
            ),
        )
    }
    var edgePick by remember { mutableStateOf(Trigger.IN) }
    var tapPick by remember { mutableStateOf(Trigger.TWO) }

    fun saveEdge() {
        edge.put("enabled", edgeOn)
        for (side in listOf("left", "right")) {
            edge.put(side + "Straight", chosen[Trigger.IN])
            edge.put(side + "Up", chosen[Trigger.UP])
            edge.put(side + "Down", chosen[Trigger.DOWN])
        }
        writeSysString(context, "zeroone_edge_gestures_config", edge.toString())
    }
    fun saveTap() {
        tap.put("enabled", tapOn)
            .put("doubleAction", chosen[Trigger.TWO])
            .put("tripleAction", chosen[Trigger.THREE])
            .put("sensitivity", strength)
        writeSysString(context, "zeroone_back_tap_config", tap.toString())
    }

    val motion = remember { config(context, "zeroone_motion_gestures_config") }
    var flip by remember { mutableStateOf(motion.optBoolean("flipDnd", false)) }
    var chop by remember { mutableStateOf(motion.optBoolean("chopTorch", false)) }
    fun saveMotion() = writeSysString(
        context, "zeroone_motion_gestures_config", motion.put("flipDnd", flip).put("chopTorch", chop).toString(),
    )

    var shotSound by remember {
        mutableStateOf(SystemProperties.getBoolean("persist.sys.zeroone.screenshot_sound", true))
    }
    var askClean by remember { mutableStateOf(false) }
    val cleaned = stringResource(R.string.gest_shot_cleaned)

    HubPage(title = stringResource(R.string.gest2_title), onBack = onBack) {
        item(key = "gest_edge") {
            HubGroup(stringResource(R.string.gest2_edge)) {
                HubToggleRow(
                    stringResource(R.string.gest2_edge), edgeOn, summary = stringResource(R.string.gest2_edge_sub),
                ) { edgeOn = it; saveEdge() }
                if (edgeOn) {
                    TriggerPicker(
                        triggers = listOf(Trigger.UP, Trigger.IN, Trigger.DOWN),
                        picked = edgePick,
                        chosen = chosen,
                        onPick = { edgePick = it },
                        onAction = { chosen = chosen + (edgePick to it); saveEdge() },
                    )
                }
            }
        }
        item(key = "gest_tap") {
            HubGroup(stringResource(R.string.gest2_tap)) {
                HubToggleRow(
                    stringResource(R.string.gest2_tap), tapOn, summary = stringResource(R.string.gest2_tap_sub),
                ) { tapOn = it; saveTap() }
                if (tapOn) {
                    TriggerPicker(
                        triggers = listOf(Trigger.TWO, Trigger.THREE),
                        picked = tapPick,
                        chosen = chosen,
                        onPick = { tapPick = it },
                        onAction = {
                            chosen = chosen + (tapPick to if (it == "notifications") "notif" else it)
                            saveTap()
                        },
                    )
                    HubChoiceRow(
                        title = stringResource(R.string.gest2_strength),
                        options = listOf(
                            1 to stringResource(R.string.gest2_firm),
                            2 to stringResource(R.string.gest2_medium),
                            3 to stringResource(R.string.gest2_light),
                        ),
                        selected = strength,
                    ) { strength = it; saveTap() }
                }
            }
        }
        item(key = "gest_motion") {
            HubGroup(stringResource(R.string.gest2_motion)) {
                HubToggleRow(stringResource(R.string.gest2_flip), flip) { flip = it; saveMotion() }
                HubToggleRow(stringResource(R.string.gest2_chop), chop) { chop = it; saveMotion() }
            }
        }
        item(key = "gest_buttons") { ButtonsGroup() }
        item(key = "gest_shots") {
            HubGroup(stringResource(R.string.gest2_shots)) {
                HubToggleRow(stringResource(R.string.gest2_shot_sound), shotSound) {
                    shotSound = it
                    runCatching { SystemProperties.set("persist.sys.zeroone.screenshot_sound", it.toString()) }
                }
                HubValueRow(stringResource(R.string.gest2_shot_text)) {
                    runCatching { context.sendBroadcast(Intent("org.zeroone.action.TAKE_SCREENSHOT")) }
                    onOpenClipboardHistory()
                }
                HubValueRow(stringResource(R.string.gest2_shot_clean), chevron = false) { askClean = true }
            }
        }
    }

    if (askClean) {
        AlertDialog(
            onDismissRequest = { askClean = false },
            title = { Text(stringResource(R.string.gest2_shot_ask)) },
            text = { Text(stringResource(R.string.gest2_shot_ask_body)) },
            confirmButton = {
                TextButton(onClick = {
                    askClean = false
                    scope.launch {
                        val deleted = withContext(Dispatchers.IO) {
                            runCatching {
                                val before = (System.currentTimeMillis() - 7L * 86_400_000L) / 1000L
                                cr.delete(
                                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                                    "${MediaStore.Images.Media.RELATIVE_PATH} LIKE ? AND " +
                                        "${MediaStore.Images.Media.DATE_ADDED} < ?",
                                    arrayOf("%Screenshots%", before.toString()),
                                )
                            }.getOrDefault(0)
                        }
                        Toast.makeText(context, String.format(cleaned, deleted), Toast.LENGTH_SHORT).show()
                    }
                }) { Text(stringResource(R.string.gest2_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { askClean = false }) { Text(stringResource(R.string.rules_cancel)) }
            },
        )
    }
}

/** A drawing of the phone beside its gestures, and under them what the picked one runs. */
@Composable
private fun TriggerPicker(
    triggers: List<Trigger>,
    picked: Trigger,
    chosen: Map<Trigger, String>,
    onPick: (Trigger) -> Unit,
    onAction: (String) -> Unit,
) {
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    val serene = rememberHubSerenePalette()
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            GesturePhone(picked, Modifier.width(104.dp).aspectRatio(0.52f))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                triggers.forEach { t ->
                    val sel = t == picked
                    Surface(
                        onClick = { haptic(Haptic.CLICK); onPick(t) },
                        shape = RoundedCornerShape(18.dp),
                        color = if (sel) serene.tonalActive else serene.well,
                        contentColor = colors.onSurface,
                        border = if (sel) BorderStroke(1.5.dp, colors.primary) else null,
                        modifier = Modifier.fillMaxWidth().semantics { role = Role.RadioButton; selected = sel },
                    ) {
                        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Text(
                                stringResource(t.title),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onSurfaceVariant,
                            )
                            Text(
                                stringResource(actionOf(chosen[t].orEmpty()).title),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
        Text(
            stringResource(R.string.gest2_action, stringResource(picked.title)),
            style = MaterialTheme.typography.labelLarge,
            color = colors.onSurfaceVariant,
        )
        val now = actionOf(chosen[picked].orEmpty())
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ACTIONS.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { action ->
                        val sel = action == now
                        Surface(
                            onClick = { haptic(Haptic.CLICK); onAction(action.id) },
                            shape = RoundedCornerShape(18.dp),
                            color = if (sel) colors.primary else serene.well,
                            contentColor = if (sel) colors.onPrimary else colors.onSurface,
                            modifier = Modifier.weight(1f).semantics { role = Role.RadioButton; selected = sel },
                        ) {
                            Column(
                                modifier = Modifier.height(74.dp).padding(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterVertically),
                            ) {
                                Icon(action.icon, null, modifier = Modifier.size(22.dp))
                                Text(
                                    stringResource(action.title),
                                    style = MaterialTheme.typography.labelMedium,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GesturePhone(trigger: Trigger, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val serene = rememberHubSerenePalette()
    Canvas(modifier) {
        val line = 2.dp.toPx()
        val corner = CornerRadius(size.width * 0.17f)
        drawRoundRect(serene.well, cornerRadius = corner)
        drawRoundRect(
            colors.outline,
            topLeft = Offset(line / 2, line / 2),
            size = Size(size.width - line, size.height - line),
            cornerRadius = corner,
            style = Stroke(line),
        )
        if (trigger == Trigger.TWO || trigger == Trigger.THREE) {
            drawPhoneBack(colors.outline, colors.primary, if (trigger == Trigger.TWO) 2 else 3)
        } else {
            drawPhoneFront(colors.outline, colors.outlineVariant, colors.primary, trigger)
        }
    }
}

private fun DrawScope.drawPhoneFront(ink: Color, quiet: Color, accent: Color, trigger: Trigger) {
    val w = size.width
    val h = size.height
    drawCircle(ink, radius = w * 0.035f, center = Offset(w / 2, h * 0.055f))
    drawRoundRect(
        ink,
        topLeft = Offset(w * 0.36f, h * 0.955f),
        size = Size(w * 0.28f, 2.dp.toPx()),
        cornerRadius = CornerRadius(4f),
    )
    // The strip along each edge that answers to swipes
    for (x in listOf(0.03f, 0.92f)) {
        drawRoundRect(
            accent.copy(alpha = 0.28f),
            topLeft = Offset(w * x, h * 0.30f),
            size = Size(w * 0.05f, h * 0.40f),
            cornerRadius = CornerRadius(w * 0.03f),
        )
    }
    val from = Offset(w * 0.90f, h * 0.50f)
    listOf(Trigger.UP to 40.0, Trigger.IN to 0.0, Trigger.DOWN to -40.0).forEach { (t, degrees) ->
        val on = t == trigger
        val rad = Math.toRadians(degrees)
        val len = w * 0.52f
        val end = Offset(from.x - (len * cos(rad)).toFloat(), from.y - (len * sin(rad)).toFloat())
        arrow(from, end, if (on) accent else quiet, if (on) 3.5.dp.toPx() else 2.dp.toPx())
    }
}

private fun DrawScope.arrow(from: Offset, to: Offset, color: Color, width: Float) {
    drawLine(color, from, to, strokeWidth = width, cap = StrokeCap.Round)
    val dx = to.x - from.x
    val dy = to.y - from.y
    val len = kotlin.math.hypot(dx, dy)
    val ux = dx / len
    val uy = dy / len
    val head = width * 3f
    val path = Path().apply {
        moveTo(to.x - ux * head - uy * head, to.y - uy * head + ux * head)
        lineTo(to.x, to.y)
        lineTo(to.x - ux * head + uy * head, to.y - uy * head - ux * head)
    }
    drawPath(path, color, style = Stroke(width, cap = StrokeCap.Round))
}

private fun DrawScope.drawPhoneBack(ink: Color, accent: Color, taps: Int) {
    val w = size.width
    val h = size.height
    drawRoundRect(
        ink,
        topLeft = Offset(w * 0.12f, h * 0.06f),
        size = Size(w * 0.40f, h * 0.20f),
        cornerRadius = CornerRadius(w * 0.12f),
        style = Stroke(2.dp.toPx()),
    )
    drawCircle(ink, w * 0.065f, Offset(w * 0.24f, h * 0.12f), style = Stroke(2.dp.toPx()))
    drawCircle(ink, w * 0.065f, Offset(w * 0.24f, h * 0.20f), style = Stroke(2.dp.toPx()))
    val center = Offset(w / 2, h * 0.56f)
    drawCircle(accent, w * 0.07f, center)
    repeat(taps) { i ->
        drawCircle(
            accent.copy(alpha = 0.75f - i * 0.2f),
            radius = w * (0.15f + i * 0.09f),
            center = center,
            style = Stroke(2.5.dp.toPx()),
        )
    }
}

@Composable
private fun ButtonsGroup() {
    val context = LocalContext.current
    val cr = context.contentResolver
    fun lineage(key: String, def: Int) = runCatching { LineageSettings.System.getInt(cr, key, def) }.getOrDefault(def)
    fun save(key: String, value: Int) {
        runCatching { LineageSettings.System.putInt(cr, key, value) }
    }
    var skip by remember { mutableStateOf(lineage(LineageSettings.System.VOLBTN_MUSIC_CONTROLS, 1) != 0) }
    var wake by remember { mutableStateOf(lineage(LineageSettings.System.VOLUME_WAKE_SCREEN, 0) != 0) }
    var torch by remember { mutableStateOf(lineage(LineageSettings.System.TORCH_LONG_PRESS_POWER_GESTURE, 0) != 0) }
    var torchOff by remember { mutableIntStateOf(lineage(LineageSettings.System.TORCH_LONG_PRESS_POWER_TIMEOUT, 0)) }
    var dt2s by remember { mutableStateOf(lineage(LineageSettings.System.DOUBLE_TAP_SLEEP_GESTURE, 1) != 0) }
    var cursor by remember {
        mutableIntStateOf(
            runCatching { Settings.System.getInt(cr, Settings.System.VOLUME_KEY_CURSOR_CONTROL, 0) }
                .getOrDefault(0).coerceIn(0, 2),
        )
    }
    HubGroup(stringResource(R.string.gest2_buttons)) {
        HubToggleRow(stringResource(R.string.gest2_skip), skip, summary = stringResource(R.string.gest2_skip_sub)) {
            skip = it
            save(LineageSettings.System.VOLBTN_MUSIC_CONTROLS, if (it) 1 else 0)
        }
        HubToggleRow(stringResource(R.string.gest2_wake), wake) {
            wake = it
            save(LineageSettings.System.VOLUME_WAKE_SCREEN, if (it) 1 else 0)
        }
        HubChoiceRow(
            title = stringResource(R.string.gest2_cursor),
            options = listOf(
                0 to stringResource(R.string.disp2_off),
                1 to stringResource(R.string.gest2_cursor_a),
                2 to stringResource(R.string.gest2_cursor_b),
            ),
            selected = cursor,
        ) {
            cursor = it
            runCatching { Settings.System.putInt(cr, Settings.System.VOLUME_KEY_CURSOR_CONTROL, it) }
        }
        HubToggleRow(stringResource(R.string.gest2_torch), torch, summary = stringResource(R.string.gest2_skip_sub)) {
            torch = it
            save(LineageSettings.System.TORCH_LONG_PRESS_POWER_GESTURE, if (it) 1 else 0)
        }
        if (torch) {
            HubChoiceRow(
                title = stringResource(R.string.gest2_torch_off),
                options = listOf(0 to stringResource(R.string.sec2_never)) +
                    listOf(60, 120, 300, 600).map { it to stringResource(R.string.sec2_minutes, it / 60) },
                selected = torchOff,
            ) {
                torchOff = it
                save(LineageSettings.System.TORCH_LONG_PRESS_POWER_TIMEOUT, it)
            }
        }
        HubToggleRow(stringResource(R.string.gest2_dt2s), dt2s) {
            dt2s = it
            save(LineageSettings.System.DOUBLE_TAP_SLEEP_GESTURE, if (it) 1 else 0)
        }
    }
}
