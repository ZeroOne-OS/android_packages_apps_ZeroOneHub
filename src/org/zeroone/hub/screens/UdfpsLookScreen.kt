/*
 * SPDX-FileCopyrightText: 2027 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.content.Context
import android.graphics.Bitmap
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.zeroone.hub.R
import org.zeroone.hub.data.UdfpsLook
import org.zeroone.hub.data.readSysInt
import org.zeroone.hub.data.readSysString
import org.zeroone.hub.data.writeSysInt
import org.zeroone.hub.data.writeSysString
import org.zeroone.hub.ui.Haptic
import org.zeroone.hub.ui.HubGroup
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.HubSliderRow
import org.zeroone.hub.ui.HubToggleRow
import org.zeroone.hub.ui.HubValueRow
import org.zeroone.hub.ui.rememberHaptic
import org.zeroone.hub.ui.rememberHubSerenePalette
import org.zeroone.support.expressive.ConnectedSegmentedGroup

// Sizes of the real ones, in dp. The preview is smaller by PREVIEW_SCALE.
private const val ANIMATION_DP = 280
private const val SENSOR_DP = 64
private const val PREVIEW_SCALE = 0.72f

private const val ICONS_IN_ROW = 5
private const val ANIMATIONS_IN_ROW = 3

private const val TILE_PX = 160
private const val PREVIEW_PX = 480

private enum class LookTab { ICON, ANIMATION }

/** The icon of the fingerprint sensor under the screen, and what moves around the finger. */
@Composable
fun UdfpsLookScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val haptic = rememberHaptic()
    val scope = rememberCoroutineScope()
    val icons = remember { UdfpsLook.icons(context) }
    val animations = remember { UdfpsLook.animations(context) }
    val titles = remember { UdfpsLook.animationTitles(context) }
    val previews = remember { UdfpsLook.animationPreviews(context) }

    var tab by rememberSaveable { mutableStateOf(LookTab.ICON) }
    var icon by remember { mutableIntStateOf(readSysInt(context, UdfpsLook.KEY_ICON)) }
    var picture by remember { mutableStateOf(readSysString(context, UdfpsLook.KEY_ICON_PICTURE)) }
    var ambient by remember { mutableStateOf(readSysInt(context, UdfpsLook.KEY_ICON_AOD) == 1) }
    var animation by remember { mutableIntStateOf(readSysInt(context, UdfpsLook.KEY_ANIMATION)) }
    var size by remember { mutableIntStateOf(readSysInt(context, UdfpsLook.KEY_SIZE, 100).coerceIn(50, 150)) }
    var offset by remember { mutableIntStateOf(readSysInt(context, UdfpsLook.KEY_OFFSET).coerceIn(-50, 50)) }

    fun pickIcon(value: Int) {
        haptic(Haptic.CLICK)
        icon = value
        writeSysInt(context, UdfpsLook.KEY_ICON, value)
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val saved = withContext(Dispatchers.IO) { UdfpsLook.savePicture(context, uri) }
            if (saved == null) {
                Toast.makeText(context, R.string.ls_could_not_load_selected_image, Toast.LENGTH_SHORT).show()
            } else {
                picture = saved
                writeSysString(context, UdfpsLook.KEY_ICON_PICTURE, saved)
                pickIcon(UdfpsLook.OWN_PICTURE)
            }
        }
    }

    HubPage(title = stringResource(R.string.udfps_look_title), onBack = onBack) {
        item(key = "udfps_preview") {
            val iconImage by loaded(icon, picture) {
                if (icon == UdfpsLook.OWN_PICTURE) UdfpsLook.ownPicture(picture)
                else icons.getOrNull(icon)?.let { UdfpsLook.icon(context, it, TILE_PX * 2) }
            }
            val frame by playing(context, animations.getOrNull(animation))
            Preview(iconImage, frame, size, offset)
        }
        item(key = "udfps_tabs") {
            ConnectedSegmentedGroup(
                options = listOf(
                    LookTab.ICON to stringResource(R.string.udfps_look_icon),
                    LookTab.ANIMATION to stringResource(R.string.udfps_look_animation),
                ),
                selected = tab,
                onSelect = { haptic(Haptic.CLICK); tab = it },
            )
        }
        when (tab) {
            LookTab.ICON -> {
                item(key = "udfps_icon_options") {
                    HubGroup(title = null) {
                        HubValueRow(
                            title = stringResource(R.string.udfps_look_picture),
                            summary = stringResource(R.string.udfps_look_picture_sub),
                            value = if (icon == UdfpsLook.OWN_PICTURE) stringResource(R.string.state_on) else null,
                        ) { picker.launch(arrayOf("image/*")) }
                        HubToggleRow(
                            stringResource(R.string.udfps_look_ambient), ambient,
                            summary = stringResource(R.string.udfps_look_ambient_sub),
                            enabled = icon != 0,
                        ) {
                            ambient = it
                            writeSysInt(context, UdfpsLook.KEY_ICON_AOD, if (it) 1 else 0)
                        }
                    }
                }
                tiles("icon", icons.indices.toList(), ICONS_IN_ROW) { index, modifier ->
                    val image by loaded(index) { UdfpsLook.icon(context, icons[index], TILE_PX) }
                    Tile(
                        image, null, stringResource(R.string.udfps_look_icon_number, index + 1),
                        index == icon, modifier,
                    ) { pickIcon(index) }
                }
            }
            LookTab.ANIMATION -> {
                item(key = "udfps_animation_options") {
                    HubGroup(title = null) {
                        HubSliderRow(
                            title = stringResource(R.string.udfps_look_size),
                            valueText = "$size%",
                            value = size.toFloat(),
                            range = 50f..150f,
                            steps = 19,
                            enabled = animation != 0,
                            onFinished = { writeSysInt(context, UdfpsLook.KEY_SIZE, size) },
                        ) { size = it.roundToInt() }
                        HubSliderRow(
                            title = stringResource(R.string.udfps_look_offset),
                            summary = stringResource(R.string.udfps_look_offset_sub),
                            valueText = offset.toString(),
                            value = offset.toFloat(),
                            range = -50f..50f,
                            steps = 49,
                            enabled = animation != 0,
                            onFinished = { writeSysInt(context, UdfpsLook.KEY_OFFSET, offset) },
                        ) { offset = it.roundToInt() }
                    }
                }
                tiles("animation", animations.indices.toList(), ANIMATIONS_IN_ROW) { index, modifier ->
                    val image by loaded(index) {
                        if (index == 0) null
                        else previews.getOrNull(index)?.let { UdfpsLook.animationPreview(context, it, TILE_PX * 2) }
                    }
                    val title =
                        if (index == 0) stringResource(R.string.gest2_none) else titles.getOrNull(index) ?: animations[index]
                    Tile(image, title, title, index == animation, modifier) {
                        haptic(Haptic.CLICK)
                        animation = index
                        writeSysInt(context, UdfpsLook.KEY_ANIMATION, index)
                    }
                }
            }
        }
    }
}

/** What [load] gives, read off the main thread and again when one of the [keys] changes. */
@Composable
private fun loaded(vararg keys: Any, load: () -> Bitmap?): State<ImageBitmap?> =
    produceState<ImageBitmap?>(null, *keys) {
        value = withContext(Dispatchers.IO) { load()?.asImageBitmap() }
    }

/** The frames of an animation one after the other, for as long as the page is on the screen. */
@Composable
private fun playing(context: Context, name: String?): State<ImageBitmap?> {
    val owner = LocalLifecycleOwner.current
    return produceState<ImageBitmap?>(null, name, owner) {
        value = null
        val frames = withContext(Dispatchers.IO) { name?.let { UdfpsLook.frames(context, it) }.orEmpty() }
        // One frame is a picture that does not move
        if (frames.size < 2) return@produceState
        owner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            withContext(Dispatchers.IO) {
                var next = 0
                while (isActive) {
                    val start = SystemClock.uptimeMillis()
                    val frame = frames[next]
                    UdfpsLook.frame(context, frame, PREVIEW_PX)?.let { value = it.asImageBitmap() }
                    delay((frame.millis - (SystemClock.uptimeMillis() - start)).coerceAtLeast(1))
                    next = (next + 1) % frames.size
                }
            }
        }
    }
}

@Composable
private fun Preview(icon: ImageBitmap?, frame: ImageBitmap?, size: Int, offset: Int) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(232.dp)
            .clip(RoundedCornerShape(30.dp))
            .background(Color(0xFF06070A)),
        contentAlignment = Alignment.Center,
    ) {
        if (frame != null) {
            Image(
                frame, null,
                Modifier
                    .offset(y = (offset * PREVIEW_SCALE).dp)
                    .requiredSize((ANIMATION_DP * size / 100f * PREVIEW_SCALE).dp),
            )
        }
        if (icon != null) Image(icon, null, Modifier.requiredSize((SENSOR_DP * PREVIEW_SCALE).dp))
    }
}

/** A grid in a list: only the rows on the screen load their pictures. */
private fun LazyListScope.tiles(
    name: String,
    ids: List<Int>,
    inRow: Int,
    tile: @Composable (Int, Modifier) -> Unit,
) {
    ids.chunked(inRow).forEach { row ->
        item(key = "udfps_${name}_${row.first()}") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { tile(it, Modifier.weight(1f)) }
                repeat(inRow - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun Tile(
    image: ImageBitmap?,
    title: String?,
    description: String,
    chosen: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val serene = rememberHubSerenePalette()
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (chosen) serene.tonalActive else serene.card,
        contentColor = colors.onSurface,
        border = if (chosen) BorderStroke(2.dp, colors.primary) else null,
        modifier = modifier.semantics {
            role = Role.RadioButton
            selected = chosen
            contentDescription = description
        },
    ) {
        Column(Modifier.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            // Many of the pictures are white lines, which a light theme would hide
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(13.dp))
                    .background(Color(0xFF17181C)),
            ) {
                if (image != null) Image(image, null, Modifier.fillMaxSize().padding(6.dp))
            }
            if (title != null) {
                Text(
                    title,
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 5.dp, bottom = 2.dp),
                )
            }
        }
    }
}
