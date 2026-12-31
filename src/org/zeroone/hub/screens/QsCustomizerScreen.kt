/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.content.ContentResolver
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RoundedCorner
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlin.math.roundToInt
import org.zeroone.hub.R
import org.zeroone.hub.data.QsBlock
import org.zeroone.hub.data.QsLook
import org.zeroone.hub.data.QsSliders
import org.zeroone.hub.ui.Haptic
import org.zeroone.hub.ui.HubChoiceRow
import org.zeroone.hub.ui.HubNoteRow
import org.zeroone.hub.ui.HubSliderRow
import org.zeroone.hub.ui.HubToggleRow
import org.zeroone.hub.ui.rememberHaptic
import org.zeroone.hub.ui.rememberHubSerenePalette
import org.zeroone.support.expressive.StatusBarIcons

/** What a ready look is put on when the style in use cannot be edited. */
private const val STYLE_ZEROONE_GLASS = 10
private const val MAX_UNDO = 40

/** The look being edited. Every edit is saved at once and can be undone. */
@Stable
private class QsStudio(private val cr: ContentResolver) {
    var look by mutableStateOf(QsLook.read(cr))
        private set

    /** The preview shows the style without the edits, until the next one. */
    var showBefore by mutableStateOf(false)
    private val past = mutableStateListOf<QsLook>()
    private var dragging: String? = null
    val canUndo: Boolean get() = past.isNotEmpty()

    /** [drag] names a slider: all its steps until [endDrag] are undone as one. */
    fun edit(drag: String? = null, change: QsLook.() -> QsLook) {
        val next = look.change()
        if (next == look) return
        if (drag == null || drag != dragging) {
            past += look
            if (past.size > MAX_UNDO) past.removeAt(0)
        }
        dragging = drag
        next.write(cr, look)
        look = next
        showBefore = false
    }

    fun endDrag() {
        dragging = null
    }

    fun pickStyle(style: Int) = edit { withStyle(cr, style) }

    /** A ready look on this style, or on ZeroOne Glass when the style cannot be edited. */
    fun apply(ready: ReadyLook) = edit {
        val on = if (style == 0) withStyle(cr, STYLE_ZEROONE_GLASS) else this
        ready.change(on)
    }

    fun undo() {
        val before = past.removeLastOrNull() ?: return
        dragging = null
        before.write(cr, look)
        look = before
        showBefore = false
    }

    /** The panel's own edit mode changes some of these too. */
    fun reload() {
        val now = QsLook.read(cr)
        if (now != look) {
            look = now
            past.clear()
        }
    }
}

private class ReadyLook(val title: Int, val change: (QsLook) -> QsLook)

private val READY_LOOKS = listOf(
    ReadyLook(R.string.qst_look_crystal) {
        it.copy(
            columns = 4, tileSize = 0, tileSpacing = 0, labels = -1, tileShape = 3, tileRadius = 20, cardRadius = 24,
            opacity = 65, rim = 2, morph = 0, activeColor = 0, inactiveColor = 0, sliderPercent = 1, mediaStyle = 2,
            mediaBar = 0, info = 1, footer = 1,
        )
    },
    ReadyLook(R.string.qst_look_capsule) {
        it.copy(
            columns = 3, tileSize = 0, tileSpacing = 0, labels = 1, tileShape = 2, tileRadius = 24, cardRadius = 24,
            opacity = 85, rim = 1, morph = 0, activeColor = 0, inactiveColor = 0, sliderPercent = 0, mediaStyle = 3,
            mediaBar = 2, info = 0, footer = 0,
        )
    },
    ReadyLook(R.string.qst_look_compact) {
        it.copy(
            columns = 5, tileSize = 1, tileSpacing = 1, labels = 0, tileShape = 4, tileRadius = 12, cardRadius = 16,
            opacity = 85, rim = 2, morph = 0, activeColor = 0, inactiveColor = 0, sliderPercent = 1, mediaStyle = 2,
            mediaBar = 2, info = 0, footer = 3,
        )
    },
    ReadyLook(R.string.qst_look_monet) {
        it.copy(
            columns = 4, tileSize = 2, tileSpacing = 0, labels = 1, tileShape = 1, tileRadius = 20, cardRadius = 26,
            opacity = 90, rim = 3, morph = 1, activeColor = 1, inactiveColor = 1, sliderPercent = 0, mediaStyle = 1,
            mediaBar = 1, info = 1, footer = 3,
        )
    },
)

/** A live copy of the panel on top, the tools for its parts below. */
@Composable
fun QsCustomizerScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val studio = remember { QsStudio(context.contentResolver) }
    var sliders by remember { mutableStateOf(QsSliders.read(context.contentResolver)) }
    var tool by rememberSaveable { mutableStateOf(QsTool.LOOKS) }
    val wallpaper = rememberHomeWallpaper()
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    val serene = rememberHubSerenePalette()
    val look = studio.look

    LifecycleResumeEffect(Unit) {
        studio.reload()
        sliders = QsSliders.read(context.contentResolver)
        onPauseOrDispose { }
    }

    StatusBarIcons(serene.canvas)
    Column(
        Modifier.fillMaxSize().background(serene.canvas).statusBarsPadding().navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.navigate_up))
            }
            Column(Modifier.weight(1f).padding(start = 4.dp)) {
                Text(
                    stringResource(R.string.qst_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                val style = stringResource(zeroOneCcPresetTitleRes(look.style))
                Text(
                    if (look.isEdited) stringResource(R.string.qst_edited, style) else style,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(
                enabled = studio.canUndo,
                onClick = {
                    haptic(Haptic.CLICK)
                    studio.undo()
                },
            ) { Icon(Icons.AutoMirrored.Rounded.Undo, stringResource(R.string.qst_undo)) }
            val beforeState = stringResource(if (studio.showBefore) R.string.state_on else R.string.state_off)
            IconToggleButton(
                checked = studio.showBefore,
                enabled = look.isEdited || studio.showBefore,
                onCheckedChange = {
                    haptic(Haptic.CLICK)
                    studio.showBefore = it
                },
                modifier = Modifier.semantics { stateDescription = beforeState },
            ) {
                Icon(
                    Icons.Rounded.Compare,
                    stringResource(R.string.qst_before),
                    tint = if (studio.showBefore) colors.primary else LocalContentColor.current,
                )
            }
        }

        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 12.dp)
                .clip(RoundedCornerShape(28.dp)),
        ) {
            QsLookPreview(
                look = if (studio.showBefore) look.base else look,
                wallpaper = wallpaper,
                modifier = Modifier.fillMaxSize(),
                tool = tool.takeIf { !studio.showBefore },
                onPick = {
                    haptic(Haptic.CLICK)
                    tool = it
                },
                sliders = sliders,
            )
            if (studio.showBefore) {
                Surface(
                    shape = CircleShape,
                    color = colors.inverseSurface,
                    contentColor = colors.inverseOnSurface,
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 10.dp),
                ) {
                    Text(
                        stringResource(R.string.qst_before_note),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = serene.card,
            contentColor = colors.onSurface,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp).weight(0.95f),
        ) {
            Column {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(remember(tool) { ScrollState(0) })
                        .padding(top = 14.dp, bottom = 8.dp),
                ) {
                    when {
                        tool == QsTool.LOOKS -> LooksTool(studio)
                        tool == QsTool.GRID -> GridTool(studio)
                        look.style == 0 -> NeedsStyle(studio)
                        tool == QsTool.TILES -> TilesTool(studio)
                        tool == QsTool.COLOR -> ColorTool(studio)
                        else -> CardsTool(studio, sliders)
                    }
                }
                ToolBar(tool) { tool = it }
            }
        }
    }
}

@Composable
private fun ToolBar(tool: QsTool, onPick: (QsTool) -> Unit) {
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    val serene = rememberHubSerenePalette()
    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp)) {
        listOf(
            Triple(QsTool.LOOKS, Icons.Rounded.AutoAwesome, R.string.qst_tool_looks),
            Triple(QsTool.GRID, Icons.Rounded.GridView, R.string.qst_tool_grid),
            Triple(QsTool.TILES, Icons.Rounded.RoundedCorner, R.string.qst_tool_tiles),
            Triple(QsTool.COLOR, Icons.Rounded.Palette, R.string.qst_tool_color),
            Triple(QsTool.CARDS, Icons.Rounded.ViewAgenda, R.string.qst_tool_cards),
        ).forEach { (id: QsTool, icon: ImageVector, label: Int) ->
            val sel = id == tool
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { if (!sel) { haptic(Haptic.CLICK); onPick(id) } }
                    .semantics { role = Role.Tab; selected = sel }
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Box(
                    Modifier
                        .size(width = 52.dp, height = 30.dp)
                        .clip(CircleShape)
                        .background(if (sel) serene.tonalActive else Color.Transparent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        icon, null,
                        tint = if (sel) colors.primary else colors.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Text(
                    stringResource(label),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (sel) colors.onSurface else colors.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

/** ZeroOne keeps Android's layout, which has no shapes, colors or cards to edit. */
@Composable
private fun NeedsStyle(studio: QsStudio) {
    HubNoteRow(stringResource(R.string.qst_needs_style))
    Button(
        onClick = { studio.pickStyle(STYLE_ZEROONE_GLASS) },
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    ) { Text(stringResource(R.string.qst_use_glass)) }
}

@Composable
private fun ToolLabel(text: Int) = Text(
    stringResource(text),
    style = MaterialTheme.typography.titleSmall,
    fontWeight = FontWeight.SemiBold,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
)

@Composable
private fun LooksTool(studio: QsStudio) {
    val haptic = rememberHaptic()
    val look = studio.look
    ToolLabel(R.string.qst_style)
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ZEROONE_CC_PRESETS.forEach { preset ->
            StyleThumbnail(preset, preset.id == look.style, Modifier.width(92.dp)) {
                studio.pickStyle(preset.id)
            }
        }
    }
    ToolLabel(R.string.qst_ready)
    Column(
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        READY_LOOKS.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { ready ->
                    val base = if (look.style == 0) look.copy(style = STYLE_ZEROONE_GLASS) else look
                    val result = remember(base) { ready.change(base) }
                    val sel = result == look
                    val colors = MaterialTheme.colorScheme
                    Surface(
                        onClick = {
                            haptic(Haptic.CLICK)
                            studio.apply(ready)
                        },
                        shape = RoundedCornerShape(20.dp),
                        color = if (sel) rememberHubSerenePalette().tonalActive else rememberHubSerenePalette().well,
                        border = if (sel) BorderStroke(2.dp, colors.primary) else null,
                        modifier = Modifier.weight(1f).semantics { selected = sel },
                    ) {
                        Column {
                            QsLookPreview(result, null, Modifier.fillMaxWidth().height(116.dp))
                            Text(
                                stringResource(ready.title),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            )
                        }
                    }
                }
            }
        }
    }
    if (look.isEdited) {
        TextButton(
            onClick = {
                haptic(Haptic.CLICK)
                studio.edit { base }
            },
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
        ) { Text(stringResource(R.string.qst_remove_edits)) }
    }
}

/** A style to pick, drawn small, with its name. */
@Composable
internal fun StyleThumbnail(
    preset: ZeroOneCcPresetMeta,
    picked: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable { if (!picked) { haptic(Haptic.CLICK); onClick() } }
            .semantics { role = Role.RadioButton; selected = picked },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            Modifier
                .border(2.dp, if (picked) colors.primary else Color.Transparent, RoundedCornerShape(18.dp))
                .padding(4.dp),
        ) {
            MiniControlCenterThumbnail(preset, Modifier.fillMaxWidth().height(116.dp))
            if (picked) {
                Icon(
                    Icons.Rounded.Check, null,
                    tint = colors.onPrimary,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(colors.primary)
                        .padding(3.dp),
                )
            }
        }
        Text(
            stringResource(preset.titleRes),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (picked) FontWeight.SemiBold else FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(bottom = 4.dp),
        )
    }
}

@Composable
private fun GridTool(studio: QsStudio) {
    val look = studio.look
    HubChoiceRow(
        title = stringResource(R.string.qst_columns),
        options = (2..5).map { it to it.toString() },
        selected = look.columns,
    ) { v -> studio.edit { copy(columns = v) } }
    if (look.style == 0) {
        NeedsStyle(studio)
        return
    }
    HubChoiceRow(
        title = stringResource(R.string.qst_size),
        options = listOf(
            1 to stringResource(R.string.qst_size_small),
            0 to stringResource(R.string.qst_size_medium),
            2 to stringResource(R.string.qst_size_large),
        ),
        selected = look.tileSize,
    ) { v -> studio.edit { copy(tileSize = v) } }
    HubChoiceRow(
        title = stringResource(R.string.qst_spacing),
        options = listOf(
            1 to stringResource(R.string.qst_spacing_tight),
            0 to stringResource(R.string.qst_spacing_normal),
            2 to stringResource(R.string.qst_spacing_wide),
        ),
        selected = look.tileSpacing,
    ) { v -> studio.edit { copy(tileSpacing = v) } }
    HubChoiceRow(
        title = stringResource(R.string.qst_labels),
        options = listOf(
            -1 to stringResource(R.string.qst_auto),
            1 to stringResource(R.string.qst_show),
            0 to stringResource(R.string.qst_hide),
        ),
        selected = look.labels,
    ) { v -> studio.edit { copy(labels = v) } }
}

@Composable
private fun TilesTool(studio: QsStudio) {
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    val serene = rememberHubSerenePalette()
    val look = studio.look
    ToolLabel(R.string.qst_shape)
    Column(
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        listOf(
            Triple(0, R.string.qst_auto, null as Shape?),
            Triple(1, R.string.qst_shape_circle, CircleShape),
            Triple(2, R.string.qst_shape_pill, CircleShape),
            Triple(3, R.string.qst_shape_squircle, RoundedCornerShape(12.dp)),
            Triple(4, R.string.qst_shape_square, RoundedCornerShape(7.dp)),
            Triple(5, R.string.qst_shape_custom, RoundedCornerShape((look.tileRadius * 0.6f).dp)),
        ).chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (id, title, shape) ->
                    val sel = look.tileShape == id
                    Surface(
                        onClick = {
                            haptic(Haptic.CLICK)
                            studio.edit { copy(tileShape = id) }
                        },
                        shape = RoundedCornerShape(20.dp),
                        color = if (sel) serene.tonalActive else serene.well,
                        border = if (sel) BorderStroke(2.dp, colors.primary) else null,
                        modifier = Modifier.weight(1f).semantics { role = Role.RadioButton; selected = sel },
                    ) {
                        Column(
                            modifier = Modifier.height(84.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterVertically),
                        ) {
                            if (shape == null) {
                                Icon(
                                    Icons.Rounded.AutoAwesome, null,
                                    tint = colors.primary, modifier = Modifier.size(36.dp).padding(5.dp),
                                )
                            } else {
                                Box(
                                    Modifier.size(width = if (id == 2) 58.dp else 36.dp, height = 36.dp)
                                        .clip(shape).background(colors.primary),
                                )
                            }
                            Text(
                                stringResource(title),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
    if (look.tileShape == 5) {
        HubSliderRow(
            title = stringResource(R.string.qst_radius),
            valueText = stringResource(R.string.disp2_dp, look.tileRadius),
            value = look.tileRadius.toFloat(),
            range = 0f..32f,
            onFinished = studio::endDrag,
        ) { v -> studio.edit("tileRadius") { copy(tileRadius = v.roundToInt()) } }
    }
    HubToggleRow(
        title = stringResource(R.string.qst_morph),
        summary = stringResource(R.string.qst_morph_sub),
        checked = look.morph == 1 && look.tileShape != 2,
        enabled = look.tileShape != 2,
    ) { on -> studio.edit { copy(morph = if (on) 1 else 0) } }
}

private class Swatch(val code: Int, val color: Color?, val name: Int)

@Composable
private fun ColorTool(studio: QsStudio) {
    val look = studio.look
    val scheme = MaterialTheme.colorScheme
    val on = remember(scheme) {
        listOf(
            Swatch(0, null, R.string.qst_auto),
            Swatch(1, scheme.primary, R.string.qst_color_theme),
            Swatch(2, scheme.tertiary, R.string.qst_color_theme2),
        ) + listOf(
            0xFF0A84FF to R.string.qst_color_blue,
            0xFF34C759 to R.string.qst_color_green,
            0xFFAF52DE to R.string.qst_color_violet,
            0xFFFF453A to R.string.qst_color_red,
            0xFFFF9F0A to R.string.qst_color_amber,
            0xFFF5F7FA to R.string.qst_color_white,
        ).map { (argb, name) -> Swatch(argb.toInt(), Color(argb), name) }
    }
    val off = remember(scheme) {
        listOf(
            Swatch(0, null, R.string.qst_auto),
            Swatch(1, scheme.surfaceContainerHigh, R.string.qst_color_theme),
        ) + listOf(
            0x6614161EL to R.string.qst_color_black,
            0x88242938L to R.string.qst_color_slate,
            0x88162926L to R.string.qst_color_forest,
            0x882D1E30L to R.string.qst_color_plum,
            0xCCEEF2F8L to R.string.qst_color_white,
        ).map { (argb, name) -> Swatch(argb.toInt(), Color(argb).copy(alpha = 1f), name) }
    }
    ToolLabel(R.string.qst_color_on)
    Swatches(on, look.activeColor) { v -> studio.edit { copy(activeColor = v) } }
    ToolLabel(R.string.qst_color_off)
    Swatches(off, look.inactiveColor) { v -> studio.edit { copy(inactiveColor = v) } }
    HubSliderRow(
        title = stringResource(R.string.qst_opacity),
        valueText = stringResource(R.string.rules_percent, look.opacity),
        value = look.opacity.toFloat(),
        range = 40f..100f,
        onFinished = studio::endDrag,
    ) { v -> studio.edit("opacity") { copy(opacity = v.roundToInt()) } }
    HubChoiceRow(
        title = stringResource(R.string.qst_rim),
        options = listOf(
            0 to stringResource(R.string.qst_auto),
            1 to stringResource(R.string.qst_none),
            2 to stringResource(R.string.qst_rim_glass),
            3 to stringResource(R.string.qst_rim_glow),
        ),
        selected = look.rim,
    ) { v -> studio.edit { copy(rim = v) } }
}

@Composable
private fun Swatches(items: List<Swatch>, picked: Int, onPick: (Int) -> Unit) {
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
    ) {
        items.forEach { swatch ->
            val sel = swatch.code == picked
            val name = stringResource(swatch.name)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable { haptic(Haptic.CLICK); onPick(swatch.code) }
                    .semantics { role = Role.RadioButton; selected = sel; contentDescription = name }
                    .border(2.dp, if (sel) colors.primary else Color.Transparent, CircleShape)
                    .padding(6.dp)
                    .clip(CircleShape)
                    .background(swatch.color ?: colors.surfaceContainerHighest)
                    .border(1.dp, colors.outlineVariant, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (swatch.color == null) {
                    Icon(
                        Icons.Rounded.AutoAwesome, null,
                        tint = colors.onSurfaceVariant, modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CardsTool(studio: QsStudio, sliders: QsSliders) {
    val look = studio.look
    val auto = stringResource(R.string.qst_auto)
    HubToggleRow(stringResource(R.string.qst_card_media), look.media) { v ->
        studio.edit { copy(media = v) }
    }
    if (look.media) {
        HubChoiceRow(
            title = stringResource(R.string.qst_media_art),
            options = listOf(
                0 to auto,
                1 to stringResource(R.string.qst_media_full),
                2 to stringResource(R.string.qst_media_small),
                3 to stringResource(R.string.qst_none),
            ),
            selected = look.mediaStyle,
        ) { v -> studio.edit { copy(mediaStyle = v) } }
        HubChoiceRow(
            title = stringResource(R.string.qst_media_bar),
            options = listOf(
                0 to auto,
                1 to stringResource(R.string.qst_media_wavy),
                2 to stringResource(R.string.qst_media_straight),
            ),
            selected = look.mediaBar,
        ) { v -> studio.edit { copy(mediaBar = v) } }
    }
    HubToggleRow(stringResource(R.string.qst_card_sliders), look.sliders) { v ->
        studio.edit { copy(sliders = v) }
    }
    if (look.sliders) {
        HubChoiceRow(
            title = stringResource(R.string.qst_slider_percent),
            options = listOf(
                0 to stringResource(R.string.qst_slider_drag),
                1 to stringResource(R.string.qst_slider_always),
                2 to stringResource(R.string.sec2_never),
            ),
            selected = look.sliderPercent,
        ) { v -> studio.edit { copy(sliderPercent = v) } }
    }
    HubToggleRow(stringResource(R.string.qst_card_ringer), look.ringer) { v ->
        studio.edit { copy(ringer = v) }
    }
    // These styles do not have a separate wide-tile row
    if (look.style !in setOf(5, 9, 14, 15)) {
        HubToggleRow(stringResource(R.string.qst_card_wide), look.wide) { v ->
            studio.edit { copy(wide = v) }
        }
    }
    if (look.style != 9) {
        HubToggleRow(stringResource(R.string.qst_card_devices), look.devices) { v ->
            studio.edit { copy(devices = v) }
        }
    }
    HubChoiceRow(
        title = stringResource(R.string.qst_info),
        options = listOf(
            0 to stringResource(R.string.state_off),
            1 to stringResource(R.string.qst_info_power),
            2 to stringResource(R.string.qst_info_agenda),
            3 to stringResource(R.string.qst_info_network),
        ),
        selected = look.info,
        chips = true,
    ) { v -> studio.edit { copy(info = v) } }
    HubChoiceRow(
        title = stringResource(R.string.qst_footer),
        options = listOf(
            0 to stringResource(R.string.state_off),
            1 to stringResource(R.string.qst_footer_temp),
            2 to stringResource(R.string.qst_footer_ram),
            3 to stringResource(R.string.qst_footer_both),
        ),
        selected = look.footer,
        chips = true,
    ) { v -> studio.edit { copy(footer = v) } }
    BlockOrderEditor(studio, sliders)
    HubSliderRow(
        title = stringResource(R.string.qst_card_radius),
        valueText = if (look.cardRadius < 0) auto else stringResource(R.string.disp2_dp, look.cardRadius),
        value = if (look.cardRadius < 0) 20f else look.cardRadius.toFloat(),
        range = 8f..32f,
        trailing = {
            if (look.cardRadius >= 0) {
                TextButton(onClick = { studio.edit { copy(cardRadius = -1) } }) { Text(auto) }
            }
        },
        onFinished = studio::endDrag,
    ) { v -> studio.edit("cardRadius") { copy(cardRadius = v.roundToInt()) } }
}

private fun blockTitleRes(style: Int, block: QsBlock): Int = when (block) {
    QsBlock.INFO -> R.string.qst_info
    QsBlock.CONNECTIVITY -> when (style) {
        5 -> R.string.qst_block_conn_media
        12 -> R.string.qst_block_conn_sliders
        else -> R.string.qst_block_connectivity
    }
    QsBlock.CONTROLS -> when (style) {
        5 -> R.string.qst_block_sliders_ringer
        9, 13, 14, 15 -> R.string.qst_card_sliders
        else -> R.string.qst_block_media_sliders
    }
    QsBlock.MEDIA -> R.string.qst_card_media
    QsBlock.WIDE_TILES -> R.string.qst_card_wide
    QsBlock.RINGER -> if (style in setOf(1, 12, 13, 14, 15)) {
        R.string.qst_block_ringer_devices
    } else {
        R.string.qst_card_ringer
    }
    QsBlock.DEVICES -> R.string.qst_card_devices
    QsBlock.TILE_GRID -> R.string.qst_block_tile_grid
}

@Composable
private fun BlockOrderEditor(studio: QsStudio, sliders: QsSliders) {
    val look = studio.look
    val visible = look.visibleBlocks(sliders)
    if (visible.size <= 1) return
    val defaults = QsLook.defaultSectionOrder(look.style)
    val isCustom = look.sectionOrder.isNotEmpty() && look.sectionOrder != defaults
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    val serene = rememberHubSerenePalette()

    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.qst_order_title),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        if (isCustom) {
            TextButton(
                onClick = {
                    haptic(Haptic.CLICK)
                    studio.edit { copy(sectionOrder = defaults) }
                },
            ) {
                Text(stringResource(R.string.qst_auto))
            }
        }
    }
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        visible.forEachIndexed { idx, block ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = serene.well,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${idx + 1}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary,
                        modifier = Modifier.width(22.dp),
                    )
                    Text(
                        text = stringResource(blockTitleRes(look.style, block)),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        enabled = idx > 0,
                        onClick = {
                            haptic(Haptic.CLICK)
                            studio.edit { moveBlock(block, -1, sliders) }
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = stringResource(R.string.qst_order_up),
                        )
                    }
                    IconButton(
                        enabled = idx < visible.lastIndex,
                        onClick = {
                            haptic(Haptic.CLICK)
                            studio.edit { moveBlock(block, +1, sliders) }
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = stringResource(R.string.qst_order_down),
                        )
                    }
                }
            }
        }
    }
}
