/*
 * SPDX-FileCopyrightText: 2027 bezke
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.Typeface
import android.provider.Settings
import android.text.format.DateFormat
import android.util.Size
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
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
import androidx.compose.ui.unit.sp
import com.android.internal.graphics.AmbientLook
import com.android.internal.graphics.AmbientPhoto
import com.android.internal.graphics.AmbientPicture
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.zeroone.hub.R
import org.zeroone.hub.data.AmbientPictures
import org.zeroone.hub.data.LockStudioAiSegmenter
import org.zeroone.hub.data.writeSysInt
import org.zeroone.hub.ui.Haptic
import org.zeroone.hub.ui.HubChoiceRow
import org.zeroone.hub.ui.HubGroup
import org.zeroone.hub.ui.HubNoteRow
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.HubSliderRow
import org.zeroone.hub.ui.HubToggleRow
import org.zeroone.hub.ui.HubValueRow
import org.zeroone.hub.ui.rememberHaptic
import org.zeroone.hub.ui.rememberHubSerenePalette

private val STYLES = listOf(
    AmbientLook.STYLE_OFF to R.string.ambp_system,
    AmbientLook.STYLE_PICTURE to R.string.ambp_picture,
    AmbientLook.STYLE_SUBJECT to R.string.ambp_subject,
    AmbientLook.STYLE_OUTLINE to R.string.ambp_outline,
    AmbientLook.STYLE_DOTS to R.string.ambp_dots,
    AmbientLook.STYLE_WINDOW to R.string.ambp_window,
    AmbientLook.STYLE_CLOCK to R.string.ambp_clock,
    AmbientLook.STYLE_STRIP to R.string.ambp_strip,
    AmbientLook.STYLE_STICKER to R.string.ambp_sticker,
)

/** How wide the pictures are made, in pixels: the large one and those on the tiles. */
private const val LARGE_WIDTH = 600
private const val SMALL_WIDTH = 330
private const val CLOCK_WEIGHT = 800
private const val ENTER_MS = 1300
private const val STEP_MS = 1600
private const val STEP_PAUSE_MS = 2200L

/** One picture at a time: a slider asks for many, and only the last one counts. */
private val maker = Mutex()

/** The name of the chosen style, for the row that opens this page. */
internal fun ambientPictureTitle(context: Context): Int {
    val style = AmbientLook.read(context.contentResolver).style
    return STYLES.first { it.first == style }.second
}

/** The photo that the pictures are made of. Another instance means that they have to be made anew. */
private class Photo(val bitmap: Bitmap, val subject: Bitmap?, val hasSubject: Boolean)

private enum class Cut { IDLE, RUNNING, FAILED }

/** The picture on the always-on display. SystemUI draws it with the same code as the previews. */
@Composable
fun AmbientPictureScreen(onOpenAlwaysOn: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val haptic = rememberHaptic()
    val scope = rememberCoroutineScope()
    val screen = remember { AmbientPictures.screenSize(context) }
    var look by remember { mutableStateOf(AmbientLook.read(context.contentResolver)) }
    var wallpapers by remember { mutableIntStateOf(0) }
    var photo by remember { mutableStateOf<Photo?>(null) }
    // What Android shows without any of the styles, null if that is turned off
    var wallpaper by remember { mutableStateOf<Bitmap?>(null) }
    var hasDimWallpaper by remember { mutableStateOf(AmbientPictures.hasDimWallpaper(context)) }
    var isLoaded by remember { mutableStateOf(false) }
    var cut by remember { mutableStateOf(Cut.IDLE) }

    fun refresh() {
        look = AmbientLook.read(context.contentResolver)
    }

    fun save(key: String, value: Int) {
        writeSysInt(context, key, value)
        refresh()
    }

    fun cutOut() {
        if (cut == Cut.RUNNING) return
        cut = Cut.RUNNING
        val wanted = look
        scope.launch {
            val isDone = withContext(Dispatchers.Default) { AmbientPictures.cutOutSubject(context, wanted) }
            cut = if (isDone) Cut.IDLE else Cut.FAILED
            refresh()
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val isDone = withContext(Dispatchers.IO) { AmbientPictures.useOwnPhoto(context, uri) }
            cut = Cut.IDLE
            refresh()
            when {
                !isDone -> Toast.makeText(context, R.string.ambp_pick_failed, Toast.LENGTH_SHORT).show()
                AmbientLook.wantsSubject(look.style) -> cutOut()
            }
        }
    }

    DisposableEffect(Unit) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                wallpapers++
            }
        }
        context.registerReceiver(
            receiver, IntentFilter(Intent.ACTION_WALLPAPER_CHANGED), Context.RECEIVER_NOT_EXPORTED,
        )
        onDispose {
            context.unregisterReceiver(receiver)
            LockStudioAiSegmenter.release()
        }
    }

    LaunchedEffect(look.source, look.subject, look.revision, wallpapers) {
        val height = screen.height * LARGE_WIDTH / screen.width
        photo = withContext(Dispatchers.IO) {
            AmbientPhoto.read(context, look.source, LARGE_WIDTH, height)?.let {
                val subject = AmbientPhoto.readSubject(context, look, LARGE_WIDTH, height)
                Photo(it, subject, subject != null)
            }
        }
        isLoaded = true
    }

    LaunchedEffect(hasDimWallpaper, wallpapers) {
        wallpaper = if (!hasDimWallpaper) null else withContext(Dispatchers.IO) {
            AmbientPhoto.read(
                context, AmbientLook.SOURCE_WALLPAPER, LARGE_WIDTH, screen.height * LARGE_WIDTH / screen.width,
            )
        }
    }

    val picture = rememberPicture(photo, look, LARGE_WIDTH, screen)
    val tiles = rememberTiles(photo, look, screen)

    HubPage(
        title = stringResource(R.string.ambp_title),
        onBack = onBack,
        hero = {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                AmbientScreen(
                    picture = picture,
                    look = look,
                    wallpaper = wallpaper,
                    isLarge = true,
                    modifier = Modifier.width(204.dp).aspectRatio(screen.width / screen.height.toFloat()),
                )
            }
        },
    ) {
        if (isLoaded && photo == null && look.style != AmbientLook.STYLE_OFF) {
            item(key = "ambp_no_photo") {
                HubGroup(title = null) { HubNoteRow(stringResource(R.string.ambp_no_photo)) }
            }
        }
        item(key = "ambp_styles") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                STYLES.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { (style, title) ->
                            StyleTile(
                                picture = tiles[style],
                                look = look.withStyle(style),
                                wallpaper = wallpaper,
                                screen = screen,
                                title = stringResource(title),
                                chosen = look.style == style,
                                modifier = Modifier.weight(1f),
                            ) {
                                haptic(Haptic.CLICK)
                                if (style != look.style) {
                                    // Each style has a brightness that suits it
                                    writeSysInt(context, Settings.System.AMBIENT_PICTURE_BRIGHTNESS, 0)
                                    save(Settings.System.AMBIENT_PICTURE_STYLE, style)
                                }
                                if (AmbientLook.wantsSubject(style) && photo?.hasSubject == false) cutOut()
                            }
                        }
                    }
                }
            }
        }
        item(key = "ambp_on") {
            AlwaysOnOptions(
                look = look,
                hasDimWallpaper = hasDimWallpaper,
                onDimWallpaper = {
                    AmbientPictures.setDimWallpaper(context, it)
                    hasDimWallpaper = it
                },
                onOpenAlwaysOn = onOpenAlwaysOn,
            )
        }
        if (look.style != AmbientLook.STYLE_OFF) {
            item(key = "ambp_photo") {
                PhotoOptions(
                    look = look,
                    hasSubject = photo?.hasSubject == true,
                    cut = cut,
                    onSource = { source ->
                        if (source == AmbientLook.SOURCE_OWN && !AmbientPictures.hasOwnPhoto()) {
                            picker.launch(arrayOf("image/*"))
                        } else {
                            cut = Cut.IDLE
                            save(Settings.System.AMBIENT_PICTURE_SOURCE, source)
                        }
                    },
                    onPick = { picker.launch(arrayOf("image/*")) },
                    onCut = ::cutOut,
                )
            }
            item(key = "ambp_look") { LookOptions(look, ::save) }
            item(key = "ambp_when") { WhenOptions(look, ::save) }
        }
    }
}

// --- Settings ---------------------------------------------------------------------------------

@Composable
private fun AlwaysOnOptions(
    look: AmbientLook,
    hasDimWallpaper: Boolean,
    onDimWallpaper: (Boolean) -> Unit,
    onOpenAlwaysOn: () -> Unit,
) {
    val context = LocalContext.current
    var isOn by remember { mutableStateOf(AmbientPictures.isAlwaysOn(context)) }
    HubGroup(title = null) {
        HubToggleRow(title = stringResource(R.string.ambp_on), checked = isOn) {
            AmbientPictures.setAlwaysOn(context, it)
            isOn = it
        }
        HubValueRow(title = stringResource(R.string.ambp_hours), value = alwaysOnName(context), onClick = onOpenAlwaysOn)
        if (look.style == AmbientLook.STYLE_OFF) {
            HubToggleRow(
                title = stringResource(R.string.ambp_dim_wallpaper),
                summary = stringResource(R.string.ambp_dim_wallpaper_sub),
                checked = hasDimWallpaper,
                onChange = onDimWallpaper,
            )
        }
    }
}

@Composable
private fun PhotoOptions(
    look: AmbientLook,
    hasSubject: Boolean,
    cut: Cut,
    onSource: (Int) -> Unit,
    onPick: () -> Unit,
    onCut: () -> Unit,
) {
    HubGroup(title = stringResource(R.string.ambp_photo)) {
        HubChoiceRow(
            title = stringResource(R.string.ambp_source),
            options = listOf(
                AmbientLook.SOURCE_WALLPAPER to stringResource(R.string.ambp_source_wallpaper),
                AmbientLook.SOURCE_OWN to stringResource(R.string.ambp_source_own),
            ),
            selected = look.source,
            onSelect = onSource,
        )
        if (look.source == AmbientLook.SOURCE_OWN) {
            HubValueRow(
                title = stringResource(R.string.ambp_pick),
                summary = stringResource(R.string.ambp_pick_sub),
                onClick = onPick,
            )
        }
        if (AmbientLook.wantsSubject(look.style)) {
            HubValueRow(
                title = stringResource(R.string.ambp_cut),
                summary = stringResource(if (cut == Cut.FAILED) R.string.ambp_cut_failed else R.string.ambp_cut_sub),
                value = when {
                    cut == Cut.RUNNING -> stringResource(R.string.ambp_cut_running)
                    hasSubject -> stringResource(R.string.ambp_cut_ready)
                    else -> null
                },
                enabled = cut != Cut.RUNNING,
                chevron = false,
                onClick = onCut,
            )
        }
    }
}

@Composable
private fun LookOptions(look: AmbientLook, save: (String, Int) -> Unit) {
    HubGroup(title = stringResource(R.string.ambp_look)) {
        HubChoiceRow(
            title = stringResource(R.string.ambp_color),
            options = listOf(
                AmbientLook.COLOR_ORIGINAL to stringResource(R.string.ambp_color_original),
                AmbientLook.COLOR_GREY to stringResource(R.string.ambp_color_grey),
                AmbientLook.COLOR_THEME to stringResource(R.string.ambp_color_theme),
            ),
            selected = look.color,
        ) { save(Settings.System.AMBIENT_PICTURE_COLOR, it) }
        HubSliderRow(
            title = stringResource(R.string.ambp_brightness),
            valueText = percent(look.brightness),
            value = look.brightness.toFloat(),
            range = AmbientLook.MIN_BRIGHTNESS.toFloat()..100f,
        ) {
            val value = it.roundToInt()
            if (value != look.brightness) save(Settings.System.AMBIENT_PICTURE_BRIGHTNESS, value)
        }
        when (look.style) {
            AmbientLook.STYLE_OUTLINE -> {
                HubChoiceRow(
                    title = stringResource(R.string.ambp_thickness),
                    options = listOf(
                        0 to stringResource(R.string.ambp_thin),
                        1 to stringResource(R.string.ambp_medium),
                        2 to stringResource(R.string.ambp_thick),
                    ),
                    selected = look.thickness,
                ) { save(Settings.System.AMBIENT_PICTURE_THICKNESS, it) }
                HubToggleRow(title = stringResource(R.string.ambp_detail), checked = look.detail) {
                    save(Settings.System.AMBIENT_PICTURE_DETAIL, if (it) 1 else 0)
                }
            }
            AmbientLook.STYLE_DOTS -> HubSliderRow(
                title = stringResource(R.string.ambp_spacing),
                valueText = stringResource(R.string.disp2_dp, look.spacing),
                value = look.spacing.toFloat(),
                range = AmbientLook.MIN_SPACING.toFloat()..AmbientLook.MAX_SPACING.toFloat(),
                steps = AmbientLook.MAX_SPACING - AmbientLook.MIN_SPACING - 1,
            ) {
                val value = it.roundToInt()
                if (value != look.spacing) save(Settings.System.AMBIENT_PICTURE_SPACING, value)
            }
            AmbientLook.STYLE_WINDOW -> HubChoiceRow(
                title = stringResource(R.string.ambp_shape),
                options = listOf(
                    AmbientLook.SHAPE_ARCH to stringResource(R.string.ambp_shape_arch),
                    AmbientLook.SHAPE_CIRCLE to stringResource(R.string.ambp_shape_circle),
                    AmbientLook.SHAPE_SQUIRCLE to stringResource(R.string.ambp_shape_soft),
                    AmbientLook.SHAPE_ZERO_ONE to stringResource(R.string.ambp_shape_01),
                ),
                selected = look.shape,
                chips = true,
            ) { save(Settings.System.AMBIENT_PICTURE_SHAPE, it) }
            AmbientLook.STYLE_STRIP -> HubSliderRow(
                title = stringResource(R.string.ambp_height),
                valueText = stringResource(R.string.disp2_dp, look.stripHeight),
                value = look.stripHeight.toFloat(),
                range = AmbientLook.MIN_STRIP.toFloat()..AmbientLook.MAX_STRIP.toFloat(),
            ) {
                val value = (it / 10f).roundToInt() * 10
                if (value != look.stripHeight) save(Settings.System.AMBIENT_PICTURE_STRIP_HEIGHT, value)
            }
        }
    }
}

@Composable
private fun WhenOptions(look: AmbientLook, save: (String, Int) -> Unit) {
    HubGroup(title = stringResource(R.string.ambp_when)) {
        HubChoiceRow(
            title = stringResource(R.string.ambp_when),
            options = listOf(
                AmbientLook.WHEN_ALWAYS to stringResource(R.string.ambp_when_always),
                AmbientLook.WHEN_CHARGING to stringResource(R.string.ambp_when_charging),
                AmbientLook.WHEN_BRIEFLY to stringResource(R.string.ambp_when_briefly),
            ),
            selected = look.`when`,
        ) { save(Settings.System.AMBIENT_PICTURE_WHEN, it) }
        HubToggleRow(
            title = stringResource(R.string.ambp_night),
            summary = stringResource(R.string.ambp_night_sub),
            checked = look.nightOff,
        ) { save(Settings.System.AMBIENT_PICTURE_NIGHT_OFF, if (it) 1 else 0) }
        HubToggleRow(
            title = stringResource(R.string.ambp_low),
            summary = stringResource(R.string.ambp_low_sub),
            checked = look.lowBatteryOff,
        ) { save(Settings.System.AMBIENT_PICTURE_LOW_BATTERY_OFF, if (it) 1 else 0) }
        HubNoteRow(stringResource(R.string.ambp_note))
    }
}

private fun percent(value: Int): String =
    java.text.NumberFormat.getPercentInstance(Locale.getDefault()).format(value / 100.0)

// --- Previews ---------------------------------------------------------------------------------

/** Light in both themes, as SystemUI takes it, since the screen is black in both. */
private fun accentOf(context: Context): Int = context.getColor(android.R.color.system_accent1_200)

private suspend fun make(
    context: Context,
    photo: Photo,
    look: AmbientLook,
    width: Int,
    screen: Size,
): AmbientPicture = maker.withLock {
    withContext(Dispatchers.Default) {
        AmbientPicture.make(
            look, photo.bitmap, photo.subject, accentOf(context), width, screen.height * width / screen.width,
        )
    }
}

/** The large picture of the chosen style. The one before it stays until the new one is ready. */
@Composable
private fun rememberPicture(photo: Photo?, look: AmbientLook, width: Int, screen: Size): AmbientPicture? {
    val context = LocalContext.current
    var madeOf by remember { mutableStateOf<Photo?>(null) }
    var picture by remember { mutableStateOf<AmbientPicture?>(null) }
    LaunchedEffect(photo, look) {
        val before = picture
        if (photo == null || look.style == AmbientLook.STYLE_OFF) {
            picture = null
        } else if (before == null || madeOf !== photo || look.needsNewPicture(before.look)) {
            picture = make(context, photo, look, width, screen)
            madeOf = photo
        }
    }
    return picture?.takeIf { it.look.style == look.style }
}

/** The small pictures of all styles, which come in one after the other. */
@Composable
private fun rememberTiles(photo: Photo?, look: AmbientLook, screen: Size): Map<Int, AmbientPicture> {
    val context = LocalContext.current
    val pictures = remember { mutableStateMapOf<Int, AmbientPicture>() }
    var madeOf by remember { mutableStateOf<Photo?>(null) }
    // What does not change any picture leaves this alone
    LaunchedEffect(
        photo, look.color, look.shape, look.thickness, look.detail, look.spacing, look.stripHeight,
    ) {
        if (madeOf !== photo) pictures.clear()
        madeOf = photo
        if (photo == null) return@LaunchedEffect
        STYLES.forEach { (style, _) ->
            if (style == AmbientLook.STYLE_OFF) return@forEach
            val wanted = look.withStyle(style)
            val before = pictures[style]
            if (before == null || wanted.needsNewPicture(before.look)) {
                pictures[style] = make(context, photo, wanted, SMALL_WIDTH, screen)
            }
        }
    }
    return pictures
}

/** A black screen with the picture and, where that does not tell the time itself, a clock. */
@Composable
private fun AmbientScreen(
    picture: AmbientPicture?,
    look: AmbientLook,
    wallpaper: Bitmap?,
    isLarge: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(if (isLarge) 26.dp else 15.dp)
    val shown = remember { Animatable(if (isLarge) 0f else 1f) }
    val minute = remember { Animatable(0f) }
    if (isLarge) {
        LaunchedEffect(look.style, picture != null) {
            shown.snapTo(0f)
            minute.snapTo(0f)
            if (picture == null) return@LaunchedEffect
            shown.animateTo(1f, tween(ENTER_MS))
            // What moves from minute to minute does so faster here
            val moves = look.style == AmbientLook.STYLE_STRIP || look.style == AmbientLook.STYLE_STICKER
            while (moves) {
                delay(STEP_PAUSE_MS)
                minute.animateTo(minute.value.roundToInt() + 1f, tween(STEP_MS))
            }
        }
    }
    val font = remember {
        val name = context.getString(com.android.internal.R.string.config_headlineFontFamily)
        Typeface.create(Typeface.create(name, Typeface.NORMAL), CLOCK_WEIGHT, false)
    }
    val (hour, minutes) = remember { timeNow(context) }
    val moment = remember { AmbientPicture.Moment() }
    Box(
        modifier.clip(shape).background(Color.Black)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape),
    ) {
        if (look.style == AmbientLook.STYLE_OFF && wallpaper != null) {
            Image(
                bitmap = remember(wallpaper) { wallpaper.asImageBitmap() },
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.34f,
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (picture != null) {
            Canvas(Modifier.fillMaxSize()) {
                moment.shown = shown.value
                moment.minute = minute.value
                moment.hour = hour
                moment.minutes = minutes
                drawIntoCanvas {
                    picture.draw(it.nativeCanvas, size.width, size.height, moment, font, look.brightness)
                }
            }
        }
        if (look.style != AmbientLook.STYLE_CLOCK) {
            Text(
                "$hour:$minutes",
                color = Color.White.copy(alpha = 0.9f),
                fontSize = if (isLarge) 40.sp else 18.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = if (isLarge) 44.dp else 20.dp),
            )
        }
    }
}

private fun timeNow(context: Context): Pair<String, String> {
    val now = Calendar.getInstance()
    val locale = Locale.getDefault()
    val hour = if (DateFormat.is24HourFormat(context)) {
        String.format(locale, "%02d", now.get(Calendar.HOUR_OF_DAY))
    } else {
        String.format(locale, "%d", now.get(Calendar.HOUR).let { if (it == 0) 12 else it })
    }
    return hour to String.format(locale, "%02d", now.get(Calendar.MINUTE))
}

@Composable
private fun StyleTile(
    picture: AmbientPicture?,
    look: AmbientLook,
    wallpaper: Bitmap?,
    screen: Size,
    title: String,
    chosen: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val serene = rememberHubSerenePalette()
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = if (chosen) serene.tonalActive else serene.card,
        contentColor = colors.onSurface,
        border = if (chosen) BorderStroke(2.dp, colors.primary) else null,
        modifier = modifier.semantics { role = Role.RadioButton; selected = chosen },
    ) {
        Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            AmbientScreen(
                picture = picture,
                look = look,
                wallpaper = wallpaper,
                isLarge = false,
                modifier = Modifier.fillMaxWidth().aspectRatio(screen.width / screen.height.toFloat()),
            )
            Text(
                title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 7.dp, bottom = 3.dp),
            )
        }
    }
}
