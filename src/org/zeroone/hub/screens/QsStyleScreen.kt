/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.app.StatusBarManager
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.view.CrossWindowBlurListeners
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.zeroone.hub.R
import org.zeroone.hub.data.FeatureSpec
import org.zeroone.hub.data.QsLook
import org.zeroone.hub.data.QsSliders
import org.zeroone.hub.data.SliderShown
import org.zeroone.hub.data.readSysInt
import org.zeroone.hub.data.readSysString
import org.zeroone.hub.data.writeSysInt
import org.zeroone.hub.data.writeSysString
import org.zeroone.hub.ui.Haptic
import org.zeroone.hub.ui.HubChips
import org.zeroone.hub.ui.HubChoiceRow
import org.zeroone.hub.ui.HubGroup
import org.zeroone.hub.ui.HubNoteRow
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.HubSliderRow
import org.zeroone.hub.ui.HubToggleRow
import org.zeroone.hub.ui.HubValueRow
import org.zeroone.hub.ui.rememberHaptic
import org.zeroone.hub.ui.rememberHubSerenePalette

// SystemUI's QSTileStyles reads it
private const val KEY_QS_TILE_STYLE = "zeroone_qs_tile_style"
private const val KEY_DUAL_SHADE = "dual_shade"
private const val KEY_SHADE_SPLIT_PERCENT = "status_bar_shade_split_percentage"
private const val DEFAULT_SHADE_SPLIT_PERCENT = 25
private const val KEY_QS_PANEL_STYLE = "qs_panel_style"
private const val KEY_QS_TILE_LABEL_HIDE = "qs_tile_label_hide"
private const val KEY_QS_TILE_ICON_SHAPE = "qs_tile_icon_shape"
private const val KEY_QS_TILE_ANIMATION_STYLE = "qs_tile_animation_style"

private val QS_ICON_SHAPES = listOf(
    "circle" to R.string.qsh_shape_circle,
    "squircle" to R.string.qsh_shape_squircle,
    "ios_rounded_square" to R.string.qsh_shape_ios,
    "rounded_rect" to R.string.qsh_shape_rounded,
    "square" to R.string.qsh_shape_square,
    "four_sided_cookie" to R.string.qsh_shape_cookie4,
    "seven_sided_cookie" to R.string.qsh_shape_cookie7,
    "arch" to R.string.qsh_shape_arch,
    "pebble" to R.string.qsh_shape_pebble,
    "teardrop" to R.string.qsh_shape_teardrop,
    "hexagon" to R.string.qsh_shape_hexagon,
    "flower" to R.string.qsh_shape_flower,
    "heart" to R.string.qsh_shape_heart,
    "leaf" to R.string.qsh_shape_leaf,
    "cloudy" to R.string.qsh_shape_cloud,
    "just_icons" to R.string.qsh_shape_none,
    "outline_style" to R.string.qsh_shape_outline,
    "dotted_circle" to R.string.qsh_shape_dotted,
)

private val QS_TILE_ANIMATIONS = listOf(
    R.string.qs_anim_none,
    R.string.qs_anim_bounce,
    R.string.qs_anim_ripple,
    R.string.qs_anim_flip,
    R.string.qs_anim_fade,
    R.string.qs_anim_pulse,
    R.string.qs_anim_shake,
    R.string.qs_anim_wobble,
    R.string.qs_anim_spin,
    R.string.qs_anim_squish,
    R.string.qs_anim_tilt,
    R.string.qs_anim_heartbeat,
    R.string.qs_anim_swing,
)

// The value of zeroone_qs_tile_style is the place in this list
private val QS_TILE_STYLES = listOf(
    R.string.zeroone_qs_tile_style_default,
    R.string.zeroone_qs_tile_style_glass,
    R.string.zeroone_qs_tile_style_outline,
    R.string.zeroone_qs_tile_style_aurora,
    R.string.zeroone_qs_tile_style_mono,
    R.string.zeroone_qs_tile_style_pastel,
)

/** The style of the panel. Its tiles and layout are edited in QS Studio. */
@Composable
fun QsStyleScreen(
    onOpen: (String) -> Unit = {},
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val cr = context.contentResolver
    var look by remember { mutableStateOf(QsLook.read(cr)) }
    var sliders by remember { mutableStateOf(QsSliders.read(cr)) }
    val wallpaper = rememberHomeWallpaper()

    // Back from the studio, or from the panel's edit mode
    LifecycleResumeEffect(Unit) {
        look = QsLook.read(cr)
        sliders = QsSliders.read(cr)
        onPauseOrDispose { }
    }
    fun pickStyle(style: Int) {
        val next = look.withStyle(cr, style)
        next.write(cr, look)
        look = next
    }

    HubPage(
        title = stringResource(R.string.menu_qs_style),
        onBack = onBack,
        hero = {
            val serene = rememberHubSerenePalette()
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = serene.card,
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    QsLookPreview(look, wallpaper, Modifier.fillMaxWidth().height(300.dp), sliders = sliders)
                    Column(Modifier.padding(16.dp)) {
                        val style = stringResource(zeroOneCcPresetTitleRes(look.style))
                        Text(
                            if (look.isEdited) stringResource(R.string.qst_edited, style) else style,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (look.style == 0) {
                            Text(
                                stringResource(R.string.qsh_standard_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { onOpen(Routes.QS_CUSTOMIZER) }, modifier = Modifier.weight(1f)) {
                                Text(stringResource(R.string.qsh_edit), textAlign = TextAlign.Center)
                            }
                            FilledTonalButton(
                                onClick = {
                                    context.getSystemService(StatusBarManager::class.java)?.expandSettingsPanel()
                                },
                                modifier = Modifier.weight(1f),
                            ) { Text(stringResource(R.string.qsh_open), textAlign = TextAlign.Center) }
                        }
                    }
                }
            }
        },
    ) {
        item(key = "qs_styles") {
            HubGroup(stringResource(R.string.qst_style)) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ZEROONE_CC_PRESETS.chunked(3).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { preset ->
                                StyleThumbnail(preset, preset.id == look.style, Modifier.weight(1f)) {
                                    pickStyle(preset.id)
                                }
                            }
                        }
                    }
                }
            }
        }
        item(key = "qs_standard") {
            if (look.style == 0) {
                StandardStyleGroup(look.columns) { look = QsLook.read(cr) }
            } else {
                HubGroup(stringResource(R.string.qsh_standard)) {
                    HubNoteRow(stringResource(R.string.qsh_standard_off))
                    TextButton(onClick = { pickStyle(0) }, modifier = Modifier.padding(horizontal = 8.dp)) {
                        Text(stringResource(R.string.qsh_standard_use))
                    }
                }
            }
        }
    }
}

/** Whether notifications and quick settings open on a side of their own. */
private fun opensSeparately(cr: ContentResolver): Boolean =
    runCatching { Settings.Secure.getInt(cr, KEY_DUAL_SHADE, 1) == 1 }.getOrDefault(true)

@Composable
internal fun qsOpeningName(cr: ContentResolver): String =
    stringResource(if (opensSeparately(cr)) R.string.qsh_separate else R.string.qsh_together)

/** Notifications and quick settings in one pull, or one on each side. */
@Composable
fun QsOpeningScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    val serene = rememberHubSerenePalette()
    var separate by remember { mutableStateOf(opensSeparately(cr)) }
    var side by remember {
        mutableIntStateOf(
            readSysInt(context, KEY_SHADE_SPLIT_PERCENT, DEFAULT_SHADE_SPLIT_PERCENT).coerceIn(10, 90),
        )
    }

    HubPage(title = stringResource(R.string.menu_qs_opening), onBack = onBack) {
        item(key = "qs_opening") {
            HubGroup(title = null) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    listOf(
                        Triple(false, R.string.qsh_together, R.string.qsh_together_sub),
                        Triple(true, R.string.qsh_separate, R.string.qsh_separate_sub),
                    ).forEach { (value, title, text) ->
                        val sel = separate == value
                        Surface(
                            onClick = {
                                haptic(Haptic.CLICK)
                                separate = value
                                runCatching { Settings.Secure.putInt(cr, KEY_DUAL_SHADE, if (value) 1 else 0) }
                            },
                            shape = RoundedCornerShape(22.dp),
                            color = if (sel) serene.tonalActive else serene.well,
                            contentColor = colors.onSurface,
                            border = if (sel) BorderStroke(2.dp, colors.primary) else null,
                            modifier = Modifier.weight(1f).semantics { role = Role.RadioButton; selected = sel },
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                ShadePhoneIllustration(value, sel, Modifier.width(78.dp).aspectRatio(0.56f))
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    stringResource(title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    stringResource(text),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
                if (separate) {
                    HubSliderRow(
                        title = stringResource(R.string.qsh_side),
                        valueText = stringResource(R.string.rules_percent, side),
                        value = side.toFloat(),
                        range = 10f..90f,
                        trailing = {
                            if (side != DEFAULT_SHADE_SPLIT_PERCENT) {
                                TextButton(
                                    onClick = {
                                        side = DEFAULT_SHADE_SPLIT_PERCENT
                                        writeSysInt(context, KEY_SHADE_SPLIT_PERCENT, side)
                                    },
                                ) { Text(stringResource(R.string.rules_default)) }
                            }
                        },
                    ) {
                        val next = (it / 5f).roundToInt() * 5
                        if (next != side) {
                            side = next
                            writeSysInt(context, KEY_SHADE_SPLIT_PERCENT, next)
                        }
                    }
                }
                SpecRow("qs_bouncy_motion_mechanics")
            }
        }
    }
}

/** The same choices as in the panel's edit mode, plus how thick the sliders are. */
@Composable
fun QsSlidersScreen(onBack: () -> Unit) {
    val cr = LocalContext.current.contentResolver
    var sliders by remember { mutableStateOf(QsSliders.read(cr)) }
    val style = remember { QsLook.read(cr).style }
    // There is no small panel then, so "always" means the same as "open"
    val separate = remember { opensSeparately(cr) }
    fun change(next: QsSliders) {
        next.write(cr, sliders)
        sliders = next
    }
    val hidden = SliderShown.HIDDEN to stringResource(R.string.qsh_slider_hidden)
    val options = if (separate) {
        listOf(SliderShown.OPEN to stringResource(R.string.qsh_slider_shown), hidden)
    } else {
        listOf(
            SliderShown.ALWAYS to stringResource(R.string.qsh_slider_always),
            SliderShown.OPEN to stringResource(R.string.qsh_slider_open),
            hidden,
        )
    }
    fun chosen(value: SliderShown) = if (separate && value == SliderShown.ALWAYS) SliderShown.OPEN else value
    val summary = if (separate) null else stringResource(R.string.qsh_slider_summary)
    val small = !separate && (sliders.brightness == SliderShown.ALWAYS || sliders.volume == SliderShown.ALWAYS)
    val linedUp = style in QsSliders.LINED_UP && !small

    HubPage(title = stringResource(R.string.menu_sliders), onBack = onBack) {
        item(key = "qs_sliders") {
            HubGroup(title = null) {
                HubChoiceRow(
                    title = stringResource(R.string.qsh_slider_brightness),
                    summary = summary,
                    options = options,
                    selected = chosen(sliders.brightness),
                ) { change(sliders.copy(brightness = it)) }
                HubChoiceRow(
                    title = stringResource(R.string.qsh_slider_volume),
                    options = options,
                    selected = chosen(sliders.volume),
                ) { change(sliders.copy(volume = it)) }
                HubChoiceRow(
                    title = stringResource(R.string.qsh_slider_size),
                    summary = if (linedUp) stringResource(R.string.qsh_slider_size_fixed) else null,
                    options = listOf(
                        1 to stringResource(R.string.qsh_slider_thin),
                        0 to stringResource(R.string.qsh_slider_normal),
                        2 to stringResource(R.string.qsh_slider_thick),
                    ),
                    selected = sliders.thickness,
                    enabled = !linedUp,
                ) { change(sliders.copy(thickness = it)) }
            }
        }
    }
}

/** A setting of feature_pages.json, where its texts have their translations. */
@Composable
private fun SpecRow(key: String) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val item = remember(key) { FeatureSpec.item(context, key) } ?: return
    val title = FeatureSpec.text(context, item.title) ?: return
    if (item.type == FeatureSpec.Type.SWITCH) {
        var on by remember(key) { mutableStateOf(FeatureSpec.switchValue(cr, item)) }
        HubToggleRow(title, on) {
            on = it
            FeatureSpec.setSwitch(cr, item, it)
        }
    } else {
        var value by remember(key) { mutableStateOf(FeatureSpec.listValue(cr, item)) }
        val names = remember(key) { FeatureSpec.array(context, item.entries) }
        HubChoiceRow(
            title = title,
            options = item.values.mapIndexed { i, v -> v to (names.getOrNull(i) ?: v) },
            selected = value,
            chips = true,
        ) {
            value = it
            FeatureSpec.putString(cr, item.ns.orEmpty(), key, it)
        }
    }
}

internal fun qsHeaderOn(context: Context): Boolean =
    readSysInt(context, Settings.System.STATUS_BAR_CUSTOM_HEADER, 0) != 0

/** A picture at the top of the panel. */
@Composable
fun QsHeaderScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var header by remember { mutableStateOf(qsHeaderOn(context)) }
    var path by remember { mutableStateOf(readSysString(context, Settings.System.STATUS_BAR_FILE_HEADER_IMAGE)) }
    var height by remember {
        mutableIntStateOf(
            readSysInt(context, Settings.System.STATUS_BAR_CUSTOM_HEADER_HEIGHT, 142).coerceIn(80, 240),
        )
    }
    var shadow by remember {
        mutableIntStateOf(readSysInt(context, Settings.System.STATUS_BAR_CUSTOM_HEADER_SHADOW, 0).coerceIn(0, 100))
    }
    fun showHeader(on: Boolean) {
        header = on
        writeSysInt(context, Settings.System.STATUS_BAR_CUSTOM_HEADER, if (on) 1 else 0)
    }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val saved = withContext(Dispatchers.IO) { saveHeaderImage(context, uri) }
            if (saved == null) {
                Toast.makeText(context, R.string.qs_adv_header_failed, Toast.LENGTH_SHORT).show()
            } else {
                path = saved
                writeSysString(context, Settings.System.STATUS_BAR_CUSTOM_HEADER_PROVIDER, "file")
                writeSysString(context, Settings.System.STATUS_BAR_FILE_HEADER_IMAGE, saved)
                showHeader(true)
            }
        }
    }

    HubPage(title = stringResource(R.string.qsh_header), onBack = onBack) {
        item(key = "qs_header") {
            HubGroup(title = null) {
                HubToggleRow(stringResource(R.string.qsh_header), header) {
                    if (it && path.isBlank()) pick.launch(arrayOf("image/*")) else showHeader(it)
                }
                if (header) {
                    HubValueRow(stringResource(R.string.qsh_header_change)) { pick.launch(arrayOf("image/*")) }
                    HubSliderRow(
                        title = stringResource(R.string.qsh_header_height),
                        valueText = stringResource(R.string.disp2_dp, height),
                        value = height.toFloat(),
                        range = 80f..240f,
                        onFinished = { writeSysInt(context, Settings.System.STATUS_BAR_CUSTOM_HEADER_HEIGHT, height) },
                    ) { height = it.roundToInt() }
                    HubSliderRow(
                        title = stringResource(R.string.qsh_header_dim),
                        valueText = stringResource(R.string.rules_percent, shadow),
                        value = shadow.toFloat(),
                        range = 0f..100f,
                        onFinished = { writeSysInt(context, Settings.System.STATUS_BAR_CUSTOM_HEADER_SHADOW, shadow) },
                    ) { shadow = it.roundToInt() }
                }
                SpecRow("qs_show_lunar_calendar")
            }
        }
    }
}

/** Settings that only Android's own layout reads; the other styles draw their own tiles. */
@Composable
private fun StandardStyleGroup(columns: Int, onColumns: () -> Unit) {
    val context = LocalContext.current
    val cr = context.contentResolver
    fun secure(key: String) = runCatching { Settings.Secure.getInt(cr, key, 0) }.getOrDefault(0)
    fun save(key: String, value: Int) {
        runCatching { Settings.Secure.putInt(cr, key, value) }
    }
    var classic by remember { mutableStateOf(secure(KEY_QS_PANEL_STYLE) != 0) }
    var hideLabels by remember { mutableStateOf(secure(KEY_QS_TILE_LABEL_HIDE) != 0) }
    var iconShape by remember {
        mutableStateOf(
            runCatching { Settings.Secure.getString(cr, KEY_QS_TILE_ICON_SHAPE) }.getOrNull()
                ?.takeIf { it.isNotBlank() } ?: "circle",
        )
    }
    var animation by remember { mutableIntStateOf(secure(KEY_QS_TILE_ANIMATION_STYLE)) }
    var tileStyle by remember { mutableIntStateOf(secure(KEY_QS_TILE_STYLE)) }
    var open by rememberSaveable { mutableStateOf("") }
    fun toggle(name: String) {
        open = if (open == name) "" else name
    }

    HubGroup(stringResource(R.string.qsh_standard)) {
        HubChoiceRow(
            title = stringResource(R.string.qsh_tiles),
            options = listOf(
                false to stringResource(R.string.qsh_tiles_cards),
                true to stringResource(R.string.qsh_tiles_icons),
            ),
            selected = classic,
        ) {
            classic = it
            save(KEY_QS_PANEL_STYLE, if (it) 1 else 0)
        }
        if (classic) {
            HubToggleRow(stringResource(R.string.qsh_hide_labels), hideLabels) {
                hideLabels = it
                save(KEY_QS_TILE_LABEL_HIDE, if (it) 1 else 0)
            }
        }
        ExpandRow(
            R.string.qsh_icon_shape,
            QS_ICON_SHAPES.firstOrNull { it.first == iconShape }?.let { stringResource(it.second) },
            open == "shape", { toggle("shape") },
        ) {
            ChipGrid(QS_ICON_SHAPES.map { it.first to stringResource(it.second) }, iconShape) {
                iconShape = it
                runCatching { Settings.Secure.putString(cr, KEY_QS_TILE_ICON_SHAPE, it) }
            }
        }
        ExpandRow(
            R.string.qsh_tile_style,
            QS_TILE_STYLES.getOrNull(tileStyle)?.let { stringResource(it) },
            open == "style", { toggle("style") },
        ) {
            ChipGrid(QS_TILE_STYLES.mapIndexed { i, t -> i to stringResource(t) }, tileStyle) {
                tileStyle = it
                save(KEY_QS_TILE_STYLE, it)
            }
        }
        ExpandRow(
            R.string.qsh_animation,
            QS_TILE_ANIMATIONS.getOrNull(animation)?.let { stringResource(it) },
            open == "animation", { toggle("animation") },
        ) {
            ChipGrid(QS_TILE_ANIMATIONS.mapIndexed { i, t -> i to stringResource(t) }, animation) {
                animation = it
                save(KEY_QS_TILE_ANIMATION_STYLE, it)
            }
        }
        ExpandRow(
            R.string.qsh_grid,
            if (classic) null else stringResource(R.string.qsh_columns_n, columns),
            open == "grid", { toggle("grid") },
        ) { GridSliders(classic, onColumns) }
        SpecRow("qs_tile_shape")
        SpecRow("qs_brightness_slider_shape")
        SpecRow("qs_show_auto_brightness")
        SpecRow("shade_hide_notification_scrim")
        if (CrossWindowBlurListeners.CROSS_WINDOW_BLUR_SUPPORTED) {
            WindowBlursRow()
        }
    }
}

@Composable
private fun WindowBlursRow() {
    val context = LocalContext.current
    val cr = context.contentResolver
    fun readState(): Pair<Boolean, Int> {
        val enabled = Settings.Global.getInt(cr, Settings.Global.DISABLE_WINDOW_BLURS, 0) == 0
        val intensity = Settings.System.getInt(cr, Settings.System.BLUR_INTENSITY, 100)
            .coerceIn(0, 200)
        return enabled to intensity
    }
    var state by remember { mutableStateOf(readState()) }
    LifecycleResumeEffect(Unit) {
        state = readState()
        onPauseOrDispose {}
    }
    val (enabled, intensity) = state
    val title = stringResource(R.string.qsh_window_blurs)
    HubValueRow(
        title = title,
        value = if (enabled) "$intensity%" else stringResource(R.string.state_off),
        summary = stringResource(R.string.qsh_window_blurs_sub),
    ) {
        runCatching {
            context.startActivity(
                Intent()
                    .setClassName("com.android.settings", "com.android.settings.SubSettings")
                    .putExtra(":settings:show_fragment", "com.android.settings.display.BlurSettings")
                    .putExtra(":settings:show_fragment_title", title)
            )
        }
    }
}

@Composable
private fun ExpandRow(
    @StringRes title: Int,
    value: String?,
    open: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit,
) {
    HubValueRow(stringResource(title), value, expanded = open, onClick = onToggle)
    if (open) content()
}

@Composable
private fun <T> ChipGrid(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 10.dp)) {
        HubChips(options, selected, onSelect = onSelect)
    }
}

/** The grid has one set of settings for wide tiles and one for the classic icons. */
@Composable
private fun GridSliders(classic: Boolean, onColumns: () -> Unit) {
    fun key(cards: String, icons: String) = if (classic) icons else cards
    GridSlider(
        R.string.qs_adv_cols_portrait, 4, 2..6,
        key(Settings.System.QS_LAYOUT_COLUMNS, Settings.System.QS_LAYOUT_COLUMNS_CLASSIC), onColumns,
    )
    GridSlider(
        R.string.qs_adv_rows_portrait, 4, 2..6,
        key(Settings.System.QS_LAYOUT_ROWS, Settings.System.QS_LAYOUT_ROWS_CLASSIC),
    )
    GridSlider(
        R.string.qs_adv_qqs_rows_portrait, 2, 1..4,
        key(Settings.System.QQS_LAYOUT_ROWS, Settings.System.QQS_LAYOUT_ROWS_CLASSIC),
    )
    GridSlider(
        R.string.qs_adv_cols_landscape, 6, 4..8,
        key(Settings.System.QS_LAYOUT_COLUMNS_LANDSCAPE, Settings.System.QS_LAYOUT_COLUMNS_LANDSCAPE_CLASSIC),
    )
    GridSlider(
        R.string.qs_adv_rows_landscape, 2, 1..4,
        key(Settings.System.QS_LAYOUT_ROWS_LANDSCAPE, Settings.System.QS_LAYOUT_ROWS_LANDSCAPE_CLASSIC),
    )
    GridSlider(
        R.string.qs_adv_qqs_rows_landscape, 2, 1..3,
        key(Settings.System.QQS_LAYOUT_ROWS_LANDSCAPE, Settings.System.QQS_LAYOUT_ROWS_LANDSCAPE_CLASSIC),
    )
}

@Composable
private fun GridSlider(@StringRes title: Int, default: Int, range: IntRange, key: String, onSaved: () -> Unit = {}) {
    val context = LocalContext.current
    var value by remember(key) {
        mutableIntStateOf(readSysInt(context, key, default).coerceIn(range.first, range.last))
    }
    HubSliderRow(
        title = stringResource(title),
        valueText = value.toString(),
        value = value.toFloat(),
        range = range.first.toFloat()..range.last.toFloat(),
        steps = range.last - range.first - 1,
        onFinished = {
            writeSysInt(context, key, value)
            onSaved()
        },
    ) { value = it.roundToInt() }
}

/** Copies the picture to where SystemUI can read it, and drops the one before. */
private fun saveHeaderImage(context: Context, uri: Uri): String? = runCatching {
    val dir = File(context.filesDir, "qs_headers").apply { mkdirs() }
    dir.setReadable(true, false)
    dir.setExecutable(true, false)
    context.filesDir.setExecutable(true, false)
    val file = File(dir, "custom_header_${System.currentTimeMillis()}.jpg")
    context.contentResolver.openInputStream(uri)?.use { input ->
        FileOutputStream(file).use { output -> input.copyTo(output) }
    } ?: return null
    file.setReadable(true, false)
    dir.listFiles()?.filter { it != file }?.forEach { it.delete() }
    file.absolutePath
}.getOrNull()
