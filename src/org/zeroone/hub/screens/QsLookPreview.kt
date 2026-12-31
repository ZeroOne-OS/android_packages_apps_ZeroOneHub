/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.zeroone.hub.R
import org.zeroone.hub.data.QsBlock
import org.zeroone.hub.data.QsLook
import org.zeroone.hub.data.QsSliders
import org.zeroone.hub.data.SliderShown
import org.zeroone.hub.data.hasQpr2Styles

/** The tools of QS Studio; each part of the preview belongs to one. */
internal enum class QsTool { LOOKS, GRID, TILES, COLOR, CARDS }

@Composable
internal fun rememberHomeWallpaper(): Bitmap? {
    val context: Context = LocalContext.current
    val bitmap by produceState<Bitmap?>(null) {
        value = withContext(Dispatchers.IO) { QsLook.wallpaper(context) }
    }
    return bitmap
}

/** The style's colors and shapes with the edits of a [QsLook] on top, as ZeroOneQsPreset does. */
@Immutable
private class LookColors(
    val palette: PreviewPalette,
    val active: Color,
    val activeInk: Color,
    val inactive: Color,
    val inactiveInk: Color,
    val heroActive: Color,
    val heroActiveInk: Color,
    val heroInactive: Color,
    val heroInactiveInk: Color,
    val track: Color,
    val fill: Color,
    val volumeFill: Color,
    val fillInk: Color?,
    val rimActive: Brush?,
    val rimInactive: Brush?,
    val card: Shape,
    val pill: Shape,
    val slider: Shape,
    val tileActive: Shape,
    val tileInactive: Shape,
)

private fun inkOn(c: Color): Color =
    if (0.299f * c.red + 0.587f * c.green + 0.114f * c.blue > 0.56f) Color(0xFF12141A) else Color.White

@Composable
private fun rememberLookColors(look: QsLook): LookColors {
    val p = rememberPreviewPalette(look.style)
    val scheme = MaterialTheme.colorScheme
    val on = when (look.activeColor) {
        0 -> null
        1 -> scheme.primary
        2 -> scheme.tertiary
        else -> Color(look.activeColor)
    }
    val off = when (look.inactiveColor) {
        0 -> null
        1 -> scheme.surfaceContainerHigh
        else -> Color(look.inactiveColor)
    }
    fun glass(c: Color) =
        if (look.opacity >= 100) c else c.copy(alpha = (c.alpha * look.opacity / 100f).coerceIn(0.18f, 1f))
    val active = on ?: p.tileActiveBg
    val glow = Brush.verticalGradient(listOf(active.copy(alpha = 0.85f), active.copy(alpha = 0.28f)))
    val softGlow = Brush.verticalGradient(listOf(active.copy(alpha = 0.55f), Color.Transparent))
    val rimGlass = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.5f), Color.White.copy(alpha = 0.12f)))
    val shape: Shape? = when (look.tileShape) {
        1, 2 -> CircleShape
        3 -> RoundedCornerShape(20.dp)
        4 -> RoundedCornerShape(12.dp)
        5 -> RoundedCornerShape(look.tileRadius.dp)
        else -> null
    }
    val morph = look.morph == 1 && look.tileShape != 2
    val corner: (Dp) -> Shape = { RoundedCornerShape(if (look.cardRadius >= 4) look.cardRadius.dp else it) }
    return LookColors(
        palette = p,
        active = active,
        activeInk = on?.let(::inkOn) ?: p.tileActiveIcon,
        inactive = glass(off ?: p.tileInactiveBg),
        inactiveInk = off?.let(::inkOn) ?: p.tileInactiveIcon,
        heroActive = on ?: p.heroActiveBg,
        heroActiveInk = on?.let(::inkOn) ?: p.heroTitleActive,
        heroInactive = glass(off ?: p.heroInactiveBg),
        heroInactiveInk = off?.let(::inkOn) ?: p.heroTitleInactive,
        track = glass(off ?: p.sliderTrack),
        fill = on ?: p.sliderFill,
        volumeFill = on ?: p.volumeSliderFill,
        fillInk = on?.let(::inkOn),
        rimActive = when (look.rim) { 1 -> null; 2 -> rimGlass; 3 -> glow; else -> p.borderBrush },
        rimInactive = when (look.rim) { 1 -> null; 2 -> rimGlass; 3 -> softGlow; else -> p.borderBrush },
        card = corner(p.mediaCorner),
        pill = corner(p.pillCorner),
        slider = corner(p.sliderCorner),
        tileActive = if (morph) RoundedCornerShape(16.dp) else shape ?: p.activeTileShape,
        tileInactive = if (morph) CircleShape else shape ?: p.tileShape,
    )
}

/** Lays the content out at its own height, then scales it down to at most the height there is. */
private fun Modifier.shrinkToFit() = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
    val scale = if (constraints.hasBoundedHeight && placeable.height > constraints.maxHeight) {
        constraints.maxHeight / placeable.height.toFloat()
    } else {
        1f
    }
    layout(placeable.width, (placeable.height * scale).roundToInt()) {
        placeable.placeWithLayer(0, 0) {
            scaleX = scale
            scaleY = scale
            transformOrigin = TransformOrigin(0.5f, 0f)
        }
    }
}

/**
 * The panel as [look] draws it, over the wallpaper. With [onPick], touching a part picks the tool
 * that changes it, and the parts of [tool] are outlined.
 */
@Composable
internal fun QsLookPreview(
    look: QsLook,
    wallpaper: Bitmap?,
    modifier: Modifier = Modifier,
    tool: QsTool? = null,
    onPick: ((QsTool) -> Unit)? = null,
    sliders: QsSliders = rememberSliders(),
) = CompositionLocalProvider(LocalSliders provides sliders) {
    val c = rememberLookColors(look)
    Box(modifier) {
        if (wallpaper != null) {
            Image(
                wallpaper.asImageBitmap(), null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.36f)))
        } else {
            Box(Modifier.fillMaxSize().background(Brush.linearGradient(c.palette.backdrop)))
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 14.dp)
                .then(if (onPick == null) Modifier.clearAndSetSemantics { } else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().shrinkToFit(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Without both sliders their card is gone as well
                val none = sliders.brightness == SliderShown.HIDDEN && sliders.volume == SliderShown.HIDDEN
                val drawn = if (none) look.copy(sliders = false) else look
                when {
                    look.style == 0 -> StandardPanel(drawn, c, tool, onPick)
                    look.style in STACKED_STYLES || (look.style == 5 && hasQpr2Styles) ->
                        StackedPanel(drawn, c, tool, onPick)
                    else -> StyledPanel(drawn, c, tool, onPick)
                }
            }
        }
    }
}

private val LocalSliders = compositionLocalOf { QsSliders() }

@Composable
private fun rememberSliders(): QsSliders {
    val cr = LocalContext.current.contentResolver
    return remember(cr) { QsSliders.read(cr) }
}

/** A part of the preview that picks [target] when touched. */
@Composable
private fun Part(
    target: QsTool,
    label: Int,
    tool: QsTool?,
    onPick: ((QsTool) -> Unit)?,
    modifier: Modifier = Modifier,
    corner: Dp = 24.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val picked = onPick != null && tool == target
    val gap by animateDpAsState(if (picked) 4.dp else 0.dp, label = "part")
    Box(
        modifier = modifier
            .drawBehind {
                if (gap > 0.dp) {
                    val g = gap.toPx()
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.85f),
                        topLeft = Offset(-g, -g),
                        size = Size(size.width + g * 2, size.height + g * 2),
                        cornerRadius = CornerRadius(corner.toPx()),
                        style = Stroke(1.5.dp.toPx()),
                    )
                }
            }
            .then(
                if (onPick == null) {
                    Modifier
                } else {
                    Modifier
                        .clip(RoundedCornerShape(corner))
                        .clickable(onClickLabel = stringResource(label)) { onPick(target) }
                },
            ),
        content = content,
    )
}

private fun Modifier.plate(color: Color, shape: Shape, rim: Brush?) =
    clip(shape).background(color).then(if (rim == null) Modifier else Modifier.border(1.dp, rim, shape))

/** Android's own layout: a flat slider and wide tiles; only the columns can be edited. */
@Composable
private fun StandardPanel(look: QsLook, c: LookColors, tool: QsTool?, onPick: ((QsTool) -> Unit)?) {
    val shown = LocalSliders.current
    listOfNotNull(
        (0.62f to Icons.Rounded.BrightnessHigh).takeIf { shown.brightness != SliderShown.HIDDEN },
        (0.42f to Icons.Rounded.VolumeUp).takeIf { shown.volume != SliderShown.HIDDEN },
    ).forEach { (level, icon) ->
        Row(
            modifier = Modifier.fillMaxWidth().height(44.dp * shown.scale(0)).plate(c.track, CircleShape, null),
        ) {
            Box(
                Modifier.fillMaxWidth(level).fillMaxHeight().clip(CircleShape).background(c.fill),
                contentAlignment = Alignment.CenterStart,
            ) {
                Icon(
                    icon, null,
                    tint = c.fillInk ?: inkOn(c.fill), modifier = Modifier.padding(start = 14.dp).size(20.dp),
                )
            }
        }
    }
    Part(QsTool.GRID, R.string.qst_tool_grid, tool, onPick, Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val wide = listOf(
                Triple(Icons.Rounded.Wifi, R.string.qst_pv_wifi, true),
                Triple(Icons.Rounded.SignalCellularAlt, R.string.qst_pv_data, false),
                Triple(Icons.Rounded.Bluetooth, R.string.qst_pv_bluetooth, true),
                Triple(Icons.Rounded.FlashlightOn, R.string.qst_pv_torch, false),
            )
            wide.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { (icon, text, on) ->
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(58.dp)
                                .plate(if (on) c.active else c.inactive, RoundedCornerShape(18.dp), null)
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            val ink = if (on) c.activeInk else c.inactiveInk
                            Icon(icon, null, tint = ink, modifier = Modifier.size(20.dp))
                            PreviewText(stringResource(text), ink)
                        }
                    }
                }
            }
            TILES.drop(2).take(look.columns * 2).chunked(look.columns).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { t ->
                        Box(
                            Modifier.weight(1f).height(48.dp)
                                .plate(if (t.on) c.active else c.inactive, RoundedCornerShape(16.dp), null),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                t.icon, null,
                                tint = if (t.on) c.activeInk else c.inactiveInk, modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    repeat(look.columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

private class PreviewTile(val icon: ImageVector, val label: Int, val on: Boolean)

private val TILES = listOf(
    PreviewTile(Icons.Rounded.FlashlightOn, R.string.qst_pv_torch, true),
    PreviewTile(Icons.Rounded.Bluetooth, R.string.qst_pv_bluetooth, false),
    PreviewTile(Icons.Rounded.ScreenRotation, R.string.qst_pv_rotate, true),
    PreviewTile(Icons.Rounded.DarkMode, R.string.qst_pv_dark, false),
    PreviewTile(Icons.Rounded.LocationOn, R.string.qst_pv_location, false),
    PreviewTile(Icons.Rounded.Cast, R.string.qst_pv_cast, false),
    PreviewTile(Icons.Rounded.DoNotDisturbOn, R.string.qst_pv_dnd, true),
    PreviewTile(Icons.Rounded.QrCodeScanner, R.string.qst_pv_qr, false),
    PreviewTile(Icons.Rounded.NetworkCheck, R.string.qst_pv_data, false),
    PreviewTile(Icons.Rounded.Headphones, R.string.qst_pv_sound, true),
)

@Composable
private fun PreviewText(text: String, color: Color, size: Int = 13, weight: FontWeight = FontWeight.SemiBold) {
    Text(
        text, color = color, fontSize = size.sp, fontWeight = weight, lineHeight = (size + 4).sp,
        maxLines = 1, overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun StyledPanel(look: QsLook, c: LookColors, tool: QsTool?, onPick: ((QsTool) -> Unit)?) {
    val gap = when (look.tileSpacing) { 1 -> 6.dp; 2 -> 16.dp; else -> 11.dp }
    val shown = LocalSliders.current
    val brightness = look.sliders && shown.brightness != SliderShown.HIDDEN
    val volume = look.sliders && shown.volume != SliderShown.HIDDEN
    val order = look.sectionOrder.ifEmpty { QsLook.defaultSectionOrder(look.style) }

    val infoBlock: @Composable () -> Unit = {
        if (look.info != 0) {
            Part(QsTool.CARDS, R.string.qst_tool_cards, tool, onPick, Modifier.fillMaxWidth()) { InfoCard(look.info, c) }
        }
    }
    val connectivityBlock: @Composable () -> Unit = {
        Part(QsTool.COLOR, R.string.qst_tool_color, tool, onPick, Modifier.fillMaxWidth()) {
            HeroRow(
                c,
                Triple(Icons.Rounded.Wifi, R.string.qst_pv_wifi, true),
                Triple(Icons.Rounded.SignalCellularAlt, R.string.qst_pv_data, false),
            )
        }
    }
    val wideTilesBlock: @Composable () -> Unit = {
        if (look.wide) {
            Part(QsTool.COLOR, R.string.qst_tool_color, tool, onPick, Modifier.fillMaxWidth()) {
                HeroRow(
                    c,
                    Triple(Icons.Rounded.Bluetooth, R.string.qst_pv_bluetooth, true),
                    Triple(Icons.Rounded.Cast, R.string.qst_pv_cast, false),
                )
            }
        }
    }
    val controlsBlock: @Composable () -> Unit = {
        if (look.style == 9) {
            if (brightness) {
                Part(QsTool.CARDS, R.string.qst_tool_cards, tool, onPick, Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(42.dp).plate(c.track, CircleShape, c.rimInactive),
                    ) {
                        Box(
                            Modifier.fillMaxWidth(0.64f).fillMaxHeight().clip(CircleShape).background(c.fill),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Icon(
                                Icons.Rounded.BrightnessHigh, null,
                                tint = c.fillInk ?: c.palette.brightnessTint,
                                modifier = Modifier.padding(start = 14.dp).size(18.dp),
                            )
                        }
                    }
                }
            }
        } else if (look.media || brightness || volume) {
            Part(QsTool.CARDS, R.string.qst_tool_cards, tool, onPick, Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(132.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (look.media) MediaCard(look, c, Modifier.weight(1f).fillMaxHeight())
                    if (brightness || volume) {
                        val half = brightness != volume && look.style !in QsSliders.LINED_UP
                        Row(
                            Modifier.weight(shown.scale(look.style) * if (half) 0.5f else 1f),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (brightness) {
                                SliderPlate(
                                    0.64f, Icons.Rounded.BrightnessHigh, c.fill, c.palette.brightnessTint, look, c,
                                    Modifier.weight(1f),
                                )
                            }
                            if (volume) {
                                SliderPlate(
                                    0.42f, Icons.Rounded.VolumeUp, c.volumeFill, c.palette.volumeTint, look, c,
                                    Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    val mediaBlock: @Composable () -> Unit = {
        if (look.media) {
            Part(QsTool.CARDS, R.string.qst_tool_cards, tool, onPick, Modifier.fillMaxWidth()) {
                MediaCard(look, c, Modifier.fillMaxWidth().height(116.dp))
            }
        }
    }
    val ringerBlock: @Composable () -> Unit = {
        if (look.style == 1) {
            if (look.ringer || look.devices) {
                Part(QsTool.CARDS, R.string.qst_tool_cards, tool, onPick, Modifier.fillMaxWidth()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (look.devices) DevicesPlate(c, Modifier.weight(1f))
                        if (look.ringer) RingerPlate(c, Modifier.weight(1f))
                    }
                }
            }
        } else if (look.ringer) {
            Part(QsTool.CARDS, R.string.qst_tool_cards, tool, onPick, Modifier.fillMaxWidth()) {
                RingerPlate(c, Modifier.fillMaxWidth())
            }
        }
    }
    val devicesBlock: @Composable () -> Unit = {
        if (look.devices && look.style != 1) {
            Part(QsTool.CARDS, R.string.qst_tool_cards, tool, onPick, Modifier.fillMaxWidth()) {
                DevicesPlate(c, Modifier.fillMaxWidth())
            }
        }
    }
    val gridBlock: @Composable () -> Unit = {
        Part(
            if (tool == QsTool.GRID) QsTool.GRID else QsTool.TILES, R.string.qst_tool_tiles, tool, onPick,
            Modifier.fillMaxWidth(),
        ) { TileGrid(look, c, gap) }
    }

    order.forEach { block ->
        when (block) {
            QsBlock.INFO -> infoBlock()
            QsBlock.CONNECTIVITY -> connectivityBlock()
            QsBlock.WIDE_TILES -> wideTilesBlock()
            QsBlock.CONTROLS -> controlsBlock()
            QsBlock.MEDIA -> mediaBlock()
            QsBlock.RINGER -> ringerBlock()
            QsBlock.DEVICES -> devicesBlock()
            QsBlock.TILE_GRID -> gridBlock()
        }
    }
    FooterRow(look, c, tool, onPick)
}

@Composable
private fun RingerPlate(c: LookColors, modifier: Modifier) {
    Row(
        modifier = modifier.height(44.dp).plate(c.heroInactive, c.pill, c.rimInactive).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        listOf(Icons.Rounded.NotificationsActive, Icons.Rounded.Vibration, Icons.Rounded.NotificationsOff)
            .forEachIndexed { i, icon ->
                Box(
                    Modifier.weight(1f).fillMaxHeight().clip(c.pill)
                        .background(if (i == 0) c.active else Color.Transparent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        icon, null,
                        tint = if (i == 0) c.activeInk else c.heroInactiveInk, modifier = Modifier.size(18.dp),
                    )
                }
            }
    }
}

/** Vibrate, which is on, and silent. */
@Composable
private fun RingerPair(c: LookColors, modifier: Modifier) {
    Row(
        modifier = modifier.plate(c.heroInactive, c.pill, c.rimInactive),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        listOf(Icons.Rounded.Vibration to true, Icons.Rounded.NotificationsOff to false).forEach { (icon, on) ->
            Box(
                Modifier.size(36.dp).clip(CircleShape)
                    .background(if (on) c.active else c.heroInactiveInk.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    icon, null,
                    tint = if (on) c.palette.brightnessTint else c.heroInactiveInk,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
}

@Composable
private fun DevicesPlate(c: LookColors, modifier: Modifier) {
    Row(
        modifier = modifier.height(44.dp).plate(c.heroInactive, c.pill, c.rimInactive)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(Icons.Rounded.Headphones, null, tint = c.heroInactiveInk, modifier = Modifier.size(20.dp))
        PreviewText(stringResource(R.string.qst_pv_devices), c.heroInactiveInk)
    }
}

/** What the panel shows below the tiles, and the buttons that sit above them on the phone. */
@Composable
private fun FooterRow(look: QsLook, c: LookColors, tool: QsTool?, onPick: ((QsTool) -> Unit)?) {
    Part(QsTool.CARDS, R.string.qst_tool_cards, tool.takeIf { look.footer != 0 }, onPick, Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Spacer(Modifier.weight(1f))
            if (look.footer != 0) {
                Box(
                    Modifier.height(32.dp).plate(c.heroInactive, CircleShape, c.rimInactive)
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    PreviewText(
                        when (look.footer) {
                            1 -> "34 °C"
                            2 -> "5.8 GB"
                            else -> "34 °C · 5.8 GB"
                        },
                        c.heroInactiveInk, 12,
                    )
                }
            }
            listOf(Icons.Rounded.Settings, Icons.Rounded.PowerSettingsNew).forEach { icon ->
                Box(
                    Modifier.size(32.dp).plate(c.heroInactive, CircleShape, c.rimInactive),
                    contentAlignment = Alignment.Center,
                ) { Icon(icon, null, tint = c.heroInactiveInk, modifier = Modifier.size(16.dp)) }
            }
        }
    }
}

@Composable
private fun HeroRow(c: LookColors, vararg items: Triple<ImageVector, Int, Boolean>) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items.forEach { (icon, text, on) ->
            HeroPill(c, icon, text, on, Modifier.weight(1f).height(56.dp))
        }
    }
}

@Composable
private fun HeroPill(c: LookColors, icon: ImageVector, text: Int, on: Boolean, modifier: Modifier) {
    Row(
        modifier = modifier
            .plate(if (on) c.heroActive else c.heroInactive, c.pill, if (on) c.rimActive else c.rimInactive)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        HeroDisc(c, icon, on)
        PreviewText(stringResource(text), if (on) c.heroActiveInk else c.heroInactiveInk)
    }
}

@Composable
private fun HeroDisc(c: LookColors, icon: ImageVector, on: Boolean) {
    val ink = if (on) c.heroActiveInk else c.heroInactiveInk
    val disc = c.palette.heroUsesDisc && on
    val discColor = if (c.fillInk != null) ink.copy(alpha = 0.14f) else c.palette.heroDiscActive
    Box(
        Modifier.size(32.dp).clip(CircleShape).background(if (disc) discColor else Color.Transparent),
        contentAlignment = Alignment.Center,
    ) {
        val tint = if (on && c.fillInk == null) c.palette.heroIconActive else ink
        Icon(icon, null, tint = tint, modifier = Modifier.size(19.dp))
    }
}

@Composable
private fun MediaCard(look: QsLook, c: LookColors, modifier: Modifier) {
    val smallArt = look.style in setOf(3, 9, 15) || (look.style == 5 && hasQpr2Styles)
    val fullArt = look.mediaStyle == 1 || (look.mediaStyle == 0 && !smallArt)
    val art = Brush.linearGradient(listOf(Color(0xFF6D4C7D), Color(0xFFB5654A), Color(0xFFD9A06A)))
    Box(
        modifier.plate(c.heroInactive, c.card, c.rimInactive)
            .then(if (fullArt) Modifier.background(art) else Modifier),
    ) {
        val ink = if (fullArt) Color.White else c.heroInactiveInk
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (!fullArt && look.mediaStyle != 3) {
                    Box(Modifier.size(34.dp).clip(RoundedCornerShape(9.dp)).background(art))
                }
                Column {
                    PreviewText(stringResource(R.string.qst_pv_song), ink)
                    PreviewText(stringResource(R.string.qst_pv_artist), ink.copy(alpha = 0.75f), 11, FontWeight.Normal)
                }
            }
            Spacer(Modifier.weight(1f))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
            ) {
                Icon(Icons.Rounded.Pause, null, tint = ink, modifier = Modifier.size(22.dp))
                Icon(Icons.Rounded.SkipNext, null, tint = ink, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.weight(1f))
            val wavy = look.mediaBar == 1 || (look.mediaBar == 0 && look.style in setOf(7, 11))
            Box(
                Modifier.fillMaxWidth().height(10.dp).drawBehind {
                    val y = size.height / 2
                    val at = size.width * 0.45f
                    val w = 3.dp.toPx()
                    drawLine(ink.copy(alpha = 0.3f), Offset(at, y), Offset(size.width, y), w, StrokeCap.Round)
                    if (wavy) {
                        val path = Path().apply {
                            moveTo(0f, y)
                            var x = 0f
                            while (x <= at) {
                                lineTo(x, y + sin(x / 9.dp.toPx() * PI).toFloat() * 3.dp.toPx())
                                x += 2f
                            }
                        }
                        drawPath(path, ink, style = Stroke(w, cap = StrokeCap.Round))
                    } else {
                        drawLine(ink, Offset(0f, y), Offset(at, y), w, StrokeCap.Round)
                    }
                },
            )
        }
    }
}

@Composable
private fun SliderPlate(
    level: Float,
    icon: ImageVector,
    fill: Color,
    tint: Color,
    look: QsLook,
    c: LookColors,
    modifier: Modifier,
) {
    Box(modifier.fillMaxHeight().plate(c.track, c.slider, c.rimInactive)) {
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(level).background(fill))
        Icon(
            icon, null,
            tint = c.fillInk ?: tint,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp).size(20.dp),
        )
        if (look.sliderPercent == 1) {
            Box(Modifier.align(Alignment.TopCenter).padding(top = 12.dp)) {
                PreviewText("${(level * 100).roundToInt()}%", c.heroInactiveInk, 12)
            }
        }
    }
}

@Composable
private fun InfoCard(info: Int, c: LookColors) {
    val (icon, title, value) = when (info) {
        1 -> Triple(Icons.Rounded.Thermostat, R.string.qst_info_power, "2.4 W · 34 °C")
        2 -> Triple(Icons.Rounded.Event, R.string.qst_info_agenda, "09:30")
        else -> Triple(Icons.Rounded.NetworkCheck, R.string.qst_info_network, "12 MB/s")
    }
    Row(
        modifier = Modifier.fillMaxWidth().height(54.dp).plate(c.heroInactive, c.card, c.rimInactive)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(icon, null, tint = c.heroInactiveInk, modifier = Modifier.size(20.dp))
        Column {
            PreviewText(stringResource(title), c.heroInactiveInk.copy(alpha = 0.75f), 11, FontWeight.Medium)
            PreviewText(value, c.heroInactiveInk)
        }
    }
}

@Composable
private fun TileGrid(
    look: QsLook,
    c: LookColors,
    gap: Dp,
    /** The name is in the tile, as long as the tile is not round. */
    inside: Boolean = false,
    skip: Int = 0,
    rows: Int = 2,
) {
    val meta = ZEROONE_CC_PRESETS.firstOrNull { it.id == look.style } ?: ZEROONE_CC_PRESETS.first()
    val labels = when (look.labels) { 0 -> false; 1 -> true; else -> meta.defaultShowLabels }
    val size = when (look.tileSize) { 1 -> 44.dp; 2 -> 58.dp; else -> 51.dp }
    val pill = look.tileShape == 2
    val named = inside && labels && look.morph == 0 && look.tileShape !in 1..2
    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
        TILES.drop(skip).take(look.columns * rows).chunked(look.columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                row.forEach { t ->
                    val ink = if (t.on) c.activeInk else c.inactiveInk
                    val plate = Modifier.plate(
                        if (t.on) c.active else c.inactive,
                        if (t.on) c.tileActive else c.tileInactive,
                        if (t.on) c.rimActive else c.rimInactive,
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (pill) {
                            Row(
                                Modifier.fillMaxWidth().height(size - 6.dp).then(plate).padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                            ) {
                                Icon(t.icon, null, tint = ink, modifier = Modifier.size(18.dp))
                                if (labels && look.columns <= 3) PreviewText(stringResource(t.label), ink, 11)
                            }
                        } else if (named) {
                            Column(
                                Modifier.fillMaxWidth().height(70.dp).then(plate).padding(horizontal = 5.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement =
                                    Arrangement.spacedBy(5.dp, Alignment.CenterVertically),
                            ) {
                                Icon(t.icon, null, tint = ink, modifier = Modifier.size(20.dp))
                                PreviewText(stringResource(t.label), ink, 11, FontWeight.Medium)
                            }
                        } else {
                            Box(Modifier.size(size).then(plate), contentAlignment = Alignment.Center) {
                                Icon(t.icon, null, tint = ink, modifier = Modifier.size(20.dp))
                            }
                            if (labels) {
                                PreviewText(stringResource(t.label), c.palette.labelColor, 11, FontWeight.Medium)
                            }
                        }
                    }
                }
                repeat(look.columns - row.size) { Spacer(Modifier.width(0.dp).weight(1f)) }
            }
        }
    }
}

/** The styles of SystemUI's ZeroOneStackedControlCenterLayout, with its parts in the same order. */
@Composable
private fun StackedPanel(look: QsLook, c: LookColors, tool: QsTool?, onPick: ((QsTool) -> Unit)?) {
    val gap = when (look.tileSpacing) { 1 -> 6.dp; 2 -> 16.dp; else -> 11.dp }
    val space = Arrangement.spacedBy(10.dp)
    val shown = LocalSliders.current
    val brightnessShown = shown.brightness != SliderShown.HIDDEN
    val volumeShown = shown.volume != SliderShown.HIDDEN
    val colors: @Composable (Modifier, @Composable BoxScope.() -> Unit) -> Unit = { modifier, content ->
        Part(QsTool.COLOR, R.string.qst_tool_color, tool, onPick, modifier, content = content)
    }
    val cards: @Composable (Modifier, @Composable BoxScope.() -> Unit) -> Unit = { modifier, content ->
        Part(QsTool.CARDS, R.string.qst_tool_cards, tool, onPick, modifier, content = content)
    }
    val tiles: @Composable (Modifier, @Composable BoxScope.() -> Unit) -> Unit = { modifier, content ->
        Part(
            if (tool == QsTool.GRID) QsTool.GRID else QsTool.TILES, R.string.qst_tool_tiles, tool, onPick,
            modifier, content = content,
        )
    }
    val sliders: @Composable (Boolean, Modifier) -> Unit = { volumeFirst, modifier ->
        val volume: @Composable (Modifier) -> Unit = {
            SliderPlate(0.72f, Icons.Rounded.VolumeUp, c.volumeFill, c.palette.volumeTint, look, c, it)
        }
        cards(modifier) {
            Row(horizontalArrangement = space) {
                if (volumeShown && volumeFirst) volume(Modifier.weight(1f))
                if (brightnessShown) {
                    SliderPlate(
                        0.62f, Icons.Rounded.BrightnessHigh, c.fill, c.palette.brightnessTint, look, c,
                        Modifier.weight(1f),
                    )
                }
                if (volumeShown && !volumeFirst) volume(Modifier.weight(1f))
            }
        }
    }
    val pills: @Composable (Modifier, List<Triple<ImageVector, Int, Boolean>>) -> Unit = { modifier, items ->
        colors(modifier) {
            Column(verticalArrangement = space) {
                items.forEach { (icon, text, on) ->
                    HeroPill(c, icon, text, on, Modifier.fillMaxWidth().weight(1f))
                }
            }
        }
    }
    val wifi = Triple(Icons.Rounded.Wifi, R.string.qst_pv_wifi, true)
    val data = Triple(Icons.Rounded.SignalCellularAlt, R.string.qst_pv_data, false)
    val bluetooth = Triple(Icons.Rounded.Bluetooth, R.string.qst_pv_bluetooth, false)
    val cast = Triple(Icons.Rounded.Cast, R.string.qst_pv_cast, false)
    val dnd = Triple(Icons.Rounded.DoNotDisturbOn, R.string.qst_pv_dnd, false)
    val torch = Triple(Icons.Rounded.FlashlightOn, R.string.qst_pv_torch, false)
    val ringerRow: @Composable () -> Unit = {
        if (look.ringer || look.devices) {
            cards(Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = space) {
                    if (look.devices) DevicesPlate(c, Modifier.weight(1f))
                    if (look.ringer) RingerPlate(c, Modifier.weight(1f))
                }
            }
        }
    }
    val wideRow: @Composable () -> Unit = {
        if (look.wide) colors(Modifier.fillMaxWidth()) { HeroRow(c, dnd, cast) }
    }

    val order = look.sectionOrder.ifEmpty { QsLook.defaultSectionOrder(look.style) }
    val infoBlock: @Composable () -> Unit = {
        if (look.info != 0) cards(Modifier.fillMaxWidth()) { InfoCard(look.info, c) }
    }
    when (look.style) {
        5 -> {
            val topRow: @Composable () -> Unit = {
                Row(Modifier.fillMaxWidth().height(126.dp), horizontalArrangement = space) {
                    colors(Modifier.weight(1f)) {
                        Column(
                            Modifier.fillMaxSize().plate(c.heroInactive, c.card, c.rimInactive).padding(12.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(9.dp),
                            ) {
                                HeroDisc(c, wifi.first, true)
                                PreviewText(stringResource(wifi.second), c.heroInactiveInk)
                            }
                            Box(
                                Modifier.fillMaxWidth().height(1.dp)
                                    .background(c.heroInactiveInk.copy(alpha = 0.22f)),
                            )
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                                listOf(bluetooth.first to true, cast.first to false).forEach { (icon, on) ->
                                    Box(
                                        Modifier.size(36.dp).clip(CircleShape).background(
                                            if (on) c.palette.heroDiscActive
                                            else c.heroInactiveInk.copy(alpha = 0.16f),
                                        ),
                                        contentAlignment = Alignment.Center,
                                    ) { Icon(icon, null, tint = Color.White, modifier = Modifier.size(19.dp)) }
                                }
                            }
                        }
                    }
                    if (look.media) cards(Modifier.weight(1f)) { MediaCard(look, c, Modifier.fillMaxSize()) }
                }
            }
            val controlsRow: @Composable () -> Unit = {
                Row(Modifier.fillMaxWidth().height(126.dp), horizontalArrangement = space) {
                    Column(Modifier.weight(1f), verticalArrangement = space) {
                        if (look.ringer) {
                            cards(Modifier.weight(1f)) { RingerPair(c, Modifier.fillMaxSize()) }
                        } else {
                            colors(Modifier.weight(1f)) {
                                HeroPill(c, torch.first, torch.second, torch.third, Modifier.fillMaxSize())
                            }
                        }
                        colors(Modifier.weight(1f)) {
                            HeroPill(c, dnd.first, dnd.second, dnd.third, Modifier.fillMaxSize())
                        }
                    }
                    if (look.sliders) sliders(true, Modifier.weight(1f))
                }
            }
            order.forEach { block ->
                when (block) {
                    QsBlock.INFO -> infoBlock()
                    QsBlock.CONNECTIVITY -> topRow()
                    QsBlock.CONTROLS -> controlsRow()
                    QsBlock.DEVICES -> if (look.devices) cards(Modifier.fillMaxWidth()) { DevicesPlate(c, Modifier.fillMaxWidth()) }
                    QsBlock.TILE_GRID -> tiles(Modifier.fillMaxWidth()) { TileGrid(look, c, gap) }
                    else -> Unit
                }
            }
        }
        12 -> {
            val topRow: @Composable () -> Unit = {
                Row(Modifier.fillMaxWidth().height(156.dp), horizontalArrangement = space) {
                    colors(Modifier.weight(1f)) {
                        Column(
                            Modifier.fillMaxSize().plate(c.heroInactive, c.card, c.rimInactive)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            listOf(wifi, data, bluetooth).forEach { (icon, text, on) ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                                ) {
                                    Box(
                                        Modifier.size(34.dp).clip(CircleShape)
                                            .background(
                                                if (on) c.active else c.heroInactiveInk.copy(alpha = 0.12f),
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            icon, null,
                                            tint = if (on) c.activeInk else c.heroInactiveInk,
                                            modifier = Modifier.size(19.dp),
                                        )
                                    }
                                    PreviewText(stringResource(text), c.heroInactiveInk)
                                }
                            }
                        }
                    }
                    if (look.sliders) sliders(true, Modifier.weight(1f))
                }
            }
            order.forEach { block ->
                when (block) {
                    QsBlock.INFO -> infoBlock()
                    QsBlock.CONNECTIVITY -> topRow()
                    QsBlock.MEDIA -> if (look.media) cards(Modifier.fillMaxWidth()) { MediaLine(c) }
                    QsBlock.RINGER -> ringerRow()
                    QsBlock.WIDE_TILES -> wideRow()
                    QsBlock.TILE_GRID -> tiles(Modifier.fillMaxWidth()) { TileGrid(look, c, gap, inside = true) }
                    else -> Unit
                }
            }
        }
        13 -> {
            val slidersRow: @Composable () -> Unit = {
                if (look.sliders) {
                    cards(Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = space) {
                            val height = 48.dp * shown.scale(look.style)
                            if (brightnessShown) {
                                WideSlider(0.62f, Icons.Rounded.BrightnessHigh, Icons.Rounded.DarkMode, c, height)
                            }
                            if (volumeShown) {
                                WideSlider(0.72f, Icons.Rounded.VolumeUp, Icons.Rounded.Vibration, c, height)
                            }
                        }
                    }
                }
            }
            order.forEach { block ->
                when (block) {
                    QsBlock.INFO -> infoBlock()
                    QsBlock.CONNECTIVITY -> colors(Modifier.fillMaxWidth()) { HeroRow(c, wifi, bluetooth) }
                    QsBlock.WIDE_TILES -> wideRow()
                    QsBlock.TILE_GRID -> TileCard(c) { tiles(Modifier.fillMaxWidth()) { TileGrid(look, c, gap) } }
                    QsBlock.CONTROLS -> slidersRow()
                    QsBlock.RINGER -> ringerRow()
                    QsBlock.MEDIA -> if (look.media) cards(Modifier.fillMaxWidth()) { MediaLine(c) }
                    else -> Unit
                }
            }
        }
        14 -> {
            val connRow: @Composable () -> Unit = {
                Row(Modifier.fillMaxWidth().height(122.dp), horizontalArrangement = space) {
                    pills(Modifier.weight(1f), listOf(wifi, data))
                    colors(Modifier.weight(1f)) {
                        Column(
                            Modifier.fillMaxSize().plate(c.heroInactive, c.card, c.rimInactive).padding(14.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            HeroDisc(c, bluetooth.first, false)
                            PreviewText(stringResource(bluetooth.second), c.heroInactiveInk)
                        }
                    }
                }
            }
            val slidersRow: @Composable () -> Unit = {
                if (look.sliders) {
                    Row(Modifier.fillMaxWidth().height(122.dp), horizontalArrangement = space) {
                        sliders(true, Modifier.weight(1f))
                        tiles(Modifier.weight(1f)) {
                            TileGrid(look.copy(columns = 2, labels = 0), c, 14.dp)
                        }
                    }
                }
            }
            order.forEach { block ->
                when (block) {
                    QsBlock.INFO -> infoBlock()
                    QsBlock.MEDIA -> if (look.media) {
                        cards(Modifier.fillMaxWidth()) { MediaCard(look, c, Modifier.fillMaxWidth().height(116.dp)) }
                    }
                    QsBlock.CONNECTIVITY -> connRow()
                    QsBlock.CONTROLS -> slidersRow()
                    QsBlock.RINGER -> ringerRow()
                    QsBlock.TILE_GRID -> tiles(Modifier.fillMaxWidth()) { TileGrid(look, c, gap, skip = 4, rows = 1) }
                    else -> Unit
                }
            }
        }
        else -> {
            val mediaRow: @Composable () -> Unit = {
                Row(Modifier.fillMaxWidth().height(122.dp), horizontalArrangement = space) {
                    if (look.media) {
                        cards(Modifier.weight(1f)) { MediaCard(look, c, Modifier.fillMaxSize()) }
                    }
                    pills(Modifier.weight(1f), listOf(wifi, bluetooth))
                }
            }
            val slidersRow: @Composable () -> Unit = {
                Row(Modifier.fillMaxWidth().height(122.dp), horizontalArrangement = space) {
                    pills(Modifier.weight(1f), listOf(dnd, torch))
                    if (look.sliders) sliders(false, Modifier.weight(1f))
                }
            }
            order.forEach { block ->
                when (block) {
                    QsBlock.INFO -> infoBlock()
                    QsBlock.MEDIA -> mediaRow()
                    QsBlock.CONTROLS -> slidersRow()
                    QsBlock.RINGER -> ringerRow()
                    QsBlock.TILE_GRID -> TileCard(c) { tiles(Modifier.fillMaxWidth()) { TileGrid(look, c, gap) } }
                    else -> Unit
                }
            }
        }
    }
    FooterRow(look, c, tool, onPick)
}

@Composable
private fun TileCard(c: LookColors, content: @Composable () -> Unit) {
    Box(
        Modifier.fillMaxWidth().plate(c.heroInactive, c.card, c.rimInactive)
            .padding(horizontal = 12.dp, vertical = 14.dp),
    ) { content() }
}

/** The player as one line. */
@Composable
private fun MediaLine(c: LookColors) {
    Row(
        Modifier.fillMaxWidth().height(52.dp).plate(c.heroInactive, c.card, c.rimInactive)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(Icons.Rounded.Headphones, null, tint = c.heroInactiveInk, modifier = Modifier.size(18.dp))
        PreviewText(stringResource(R.string.qst_pv_song), c.heroInactiveInk)
        Spacer(Modifier.weight(1f))
        Icon(Icons.Rounded.Pause, null, tint = c.heroInactiveInk, modifier = Modifier.size(22.dp))
        Icon(Icons.Rounded.SkipNext, null, tint = c.heroInactiveInk, modifier = Modifier.size(22.dp))
    }
}

/** A flat slider and the round button beside it. */
@Composable
private fun WideSlider(level: Float, icon: ImageVector, button: ImageVector, c: LookColors, height: Dp) {
    Row(Modifier.fillMaxWidth().height(height), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.weight(1f).fillMaxHeight().plate(c.track, CircleShape, c.rimInactive)) {
            Box(
                Modifier.fillMaxWidth(level).fillMaxHeight().clip(CircleShape).background(c.fill),
                contentAlignment = Alignment.CenterStart,
            ) {
                Icon(
                    icon, null,
                    tint = c.fillInk ?: c.palette.brightnessTint,
                    modifier = Modifier.padding(start = 16.dp).size(20.dp),
                )
            }
        }
        Box(Modifier.size(height).plate(c.active, CircleShape, c.rimActive), contentAlignment = Alignment.Center) {
            Icon(button, null, tint = c.activeInk, modifier = Modifier.size(20.dp))
        }
    }
}
