/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.HapticFeedbackConstants
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.zeroone.hub.R
import org.zeroone.hub.data.LOCK_STUDIO_PRESET_CATALOG
import org.zeroone.hub.data.LOCK_STUDIO_PRESET_CATEGORIES
import org.zeroone.hub.data.LockStudioAiSegmenter
import org.zeroone.hub.data.LockStudioConfig
import org.zeroone.hub.data.LockStudioConst
import org.zeroone.hub.data.LockStudioStore
import org.zeroone.hub.ui.HubTopBarCircleButton
import org.zeroone.hub.ui.rememberHubSerenePalette
import org.zeroone.support.expressive.Haptic
import org.zeroone.support.expressive.rememberHaptic

private val STUDIO_SWATCHES = listOf(
    0xFFFFFFFF.toInt(),
    0xFFE2E8F0.toInt(),
    0xFF7DD3FC.toInt(),
    0xFF38BDF8.toInt(),
    0xFF818CF8.toInt(),
    0xFFC084FC.toInt(),
    0xFFFB7185.toInt(),
    0xFFFCA5A5.toInt(),
    0xFFFEF08A.toInt(),
    0xFFF59E0B.toInt(),
    0xFF4ADE80.toInt(),
    0xFF2DD4BF.toInt(),
    0xFF1E293B.toInt(),
)

/** The editor's chrome over the wallpaper, always dark like the lockscreen itself. */
private val SHEET_BG = Color(0xF2161B20)
private val CHROME_BG = Color(0x8C14181E)
private val WELL_BG = Color(0xFF1F262B)
private val MUTED = Color(0xFFA9B6BC)

private enum class StudioSheet { NONE, CLOCK, DEPTH, MORE }

private enum class MoreSection { PRESETS, LAYOUT_DATE, FINE_TYPE, FINISH, SCENE, SUBJECT, PREVIEW }

private val LAYOUT_LABELS: List<String>
    @Composable get() = listOf(
    stringResource(R.string.ls_stacked),
    stringResource(R.string.ls_horizontal),
    stringResource(R.string.ls_giant_bleed),
    stringResource(R.string.ls_diagonal),
    stringResource(R.string.ls_editorial),
    stringResource(R.string.ls_asymmetric),
    stringResource(R.string.ls_vertical),
    stringResource(R.string.ls_glass_pill),
    stringResource(R.string.ls_split_bar),
    stringResource(R.string.ls_analog),
    stringResource(R.string.ls_dot_matrix),
    stringResource(R.string.ls_word),
    stringResource(R.string.ls_magazine),
    stringResource(R.string.ls_orbit),
)

private val FONT_LABELS: List<String>
    @Composable get() = listOf(
    stringResource(R.string.ls_sans),
    stringResource(R.string.ls_serif),
    stringResource(R.string.ls_condensed),
    stringResource(R.string.ls_mono),
    stringResource(R.string.ls_geometric),
    stringResource(R.string.ls_slab),
    stringResource(R.string.ls_script),
)

private val MATERIAL_LABELS: List<String>
    @Composable get() = listOf(
    stringResource(R.string.ls_solid),
    stringResource(R.string.ls_liquid_glass),
    stringResource(R.string.ls_gyro_metal),
    stringResource(R.string.ls_prism_foil),
    stringResource(R.string.ls_hollow),
    stringResource(R.string.ls_neon_glow),
    stringResource(R.string.ls_duotone),
    stringResource(R.string.ls_gradient),
    stringResource(R.string.ls_mercury),
    stringResource(R.string.ls_aurora),
    stringResource(R.string.ls_frosted),
)

private val BACKDROP_LABELS: List<String>
    @Composable get() = listOf(
    stringResource(R.string.ls_original),
    stringResource(R.string.ls_color_pop_b_w),
    stringResource(R.string.ls_cinema),
    stringResource(R.string.ls_poster),
    stringResource(R.string.ls_matte_frame),
)

private val AMBIENT_LABELS: List<String>
    @Composable get() = listOf(
    stringResource(R.string.ls_off),
    stringResource(R.string.ls_bokeh),
    stringResource(R.string.ls_starlight),
    stringResource(R.string.ls_aurora),
    stringResource(R.string.ls_rain),
)

@Composable
private fun materialHint(material: Int): String = when (material) {
    LockStudioConst.MATERIAL_LIQUID_GLASS -> stringResource(R.string.ls_crystalline_frosted_glass_with_live)
    LockStudioConst.MATERIAL_GYRO_METALLIC -> stringResource(R.string.ls_brushed_titanium_gold_foil_reflecting)
    LockStudioConst.MATERIAL_IRIDESCENT -> stringResource(R.string.ls_optical_thin_film_rainbow_prism)
    LockStudioConst.MATERIAL_HOLLOW -> stringResource(R.string.ls_crisp_outline_only_numerals_with)
    LockStudioConst.MATERIAL_NEON -> stringResource(R.string.ls_bright_white_core_with_vivid)
    LockStudioConst.MATERIAL_DUOTONE -> stringResource(R.string.ls_solid_hours_paired_with_hollow)
    LockStudioConst.MATERIAL_GRADIENT -> stringResource(R.string.ls_smooth_two_tone_diagonal_gradient)
    LockStudioConst.MATERIAL_LIQUID_CHROME -> stringResource(R.string.ls_mirror_polished_undulating_liquid_mercury)
    LockStudioConst.MATERIAL_AURORA_SILK -> stringResource(R.string.ls_live_animated_northern_lights_silk)
    LockStudioConst.MATERIAL_FROSTED_GLASS -> stringResource(R.string.ls_milky_visionos_hyperos_frosted_acrylic)
    else -> stringResource(R.string.ls_clean_sharp_solid_typography)
}

@Composable
private fun ambientHint(effect: Int): String = when (effect) {
    LockStudioConst.AMBIENT_BOKEH -> stringResource(R.string.ls_dreamy_floating_depth_of_field)
    LockStudioConst.AMBIENT_STARLIGHT -> stringResource(R.string.ls_gentle_twinkling_micro_sparks_rising)
    LockStudioConst.AMBIENT_AURORA -> stringResource(R.string.ls_flowing_silky_northern_lights_waves)
    LockStudioConst.AMBIENT_RAIN -> stringResource(R.string.ls_subtle_diagonal_atmospheric_rain_light)
    else -> stringResource(R.string.ls_no_atmospheric_particle_overlay)
}

@Composable
private fun notifBehaviorHint(behavior: Int): String = when (behavior) {
    LockStudioConst.NOTIF_FADE_AND_COMPACT -> stringResource(R.string.ls_clock_shrinks_smoothly_to_the)
    LockStudioConst.NOTIF_FADE_DEPTH_ONLY -> stringResource(R.string.ls_subject_cutout_fades_out_while)
    else -> stringResource(R.string.ls_depth_cutout_stays_visible_notifications)
}

/**
 * Saves the config off the main thread, and only once a slider or a drag comes to rest. SystemUI
 * reads the whole config again after every save, so saving each step made both of them stutter.
 */
private class ConfigSaver(private val context: Context, private val scope: CoroutineScope) {
    private val lock = Any()
    private var latest: LockStudioConfig? = null
    private var job: Job? = null

    fun save(config: LockStudioConfig) {
        synchronized(lock) { latest = config }
        job?.cancel()
        job = scope.launch {
            delay(SAVE_DELAY_MS)
            withContext(Dispatchers.IO) { write() }
        }
    }

    /** Writes what is still waiting, now. For leaving the editor or the screen. */
    fun flush() {
        job?.cancel()
        write()
    }

    private fun write() = synchronized(lock) {
        latest?.let { LockStudioStore.saveConfig(context, it) }
        latest = null
    }

    private companion object {
        const val SAVE_DELAY_MS = 150L
    }
}

@Composable
private fun rememberLiveStudioGyro(active: Boolean): State<Offset> {
    val context = LocalContext.current
    val tilt = remember { mutableStateOf(Offset.Zero) }

    DisposableEffect(context, active) {
        if (!active) {
            tilt.value = Offset.Zero
            return@DisposableEffect onDispose {}
        }
        val sm = context.getSystemService(SensorManager::class.java)
        val sensor = sm?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (sm == null || sensor == null) {
            return@DisposableEffect onDispose {}
        }
        var smoothX = 0f
        var smoothY = 0f
        var refX = 0f
        var refY = 0f
        var initialized = false
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val gx = (event.values[0] / 9.81f).coerceIn(-1f, 1f)
                val gy = (event.values[1] / 9.81f).coerceIn(-1f, 1f)
                if (!initialized) {
                    refX = gx
                    refY = gy
                    initialized = true
                } else {
                    refX += (gx - refX) * 0.015f
                    refY += (gy - refY) * 0.015f
                }
                val dx = ((gx - refX) * 2.2f).coerceIn(-1f, 1f)
                val dy = ((gy - refY) * 2.2f).coerceIn(-1f, 1f)
                smoothX += (dx - smoothX) * 0.16f
                smoothY += (dy - smoothY) * 0.16f
                tilt.value = Offset(smoothX, smoothY)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        runCatching {
            sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose {
            runCatching { sm.unregisterListener(listener) }
        }
    }
    return tilt
}

/** Keeps the person's depth tuning when another clock style is applied. */
private fun LockStudioConfig.withStyleOf(preset: LockStudioConfig): LockStudioConfig = preset.copy(
    enabled = true,
    depthEnabled = depthEnabled,
    depthWallpaperId = depthWallpaperId,
    depthScale = depthScale,
    depthOffsetX = depthOffsetX,
    depthOffsetY = depthOffsetY,
    depthOpacity = depthOpacity,
    depthFeatherPx = depthFeatherPx,
    subjectCastShadow = subjectCastShadow,
    parallaxStrength = parallaxStrength,
    depthFit = depthFit,
    fitDy = 0f,
    fitScale = 1f,
    fitFront = false,
    fitManual = false,
)

/**
 * Lock Studio, laid out like the iOS lockscreen editor: a gallery of lock screens, then a
 * full-screen editor where the clock is tapped to change it, the photo style is swiped, and
 * Depth and More open as sheets over the live preview.
 */
@Composable
fun LockStudioScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = rememberHaptic()
    val view = LocalView.current
    val density = LocalDensity.current.density

    var config by remember { mutableStateOf(LockStudioStore.loadConfig(context)) }
    var undoStack by remember { mutableStateOf<List<LockStudioConfig>>(emptyList()) }
    var lastUndoPushMs by remember { mutableLongStateOf(0L) }

    var editing by remember { mutableStateOf(false) }
    var editSnapshot by remember { mutableStateOf<LockStudioConfig?>(null) }
    var sheet by remember { mutableStateOf(StudioSheet.NONE) }
    var moreSection by remember { mutableStateOf<MoreSection?>(null) }
    var selectedCategory by remember { mutableStateOf("All") }
    var aodPreview by remember { mutableStateOf(false) }
    var notifPreview by remember { mutableStateOf(false) }
    var manualTiltMode by remember { mutableStateOf(false) }
    var manualTiltX by remember { mutableFloatStateOf(0f) }
    var manualTiltY by remember { mutableFloatStateOf(0f) }
    var showShareDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showWallpaperDialog by remember { mutableStateOf(false) }
    var wallpaperStaleBanner by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }

    var wallpaperBmp by remember { mutableStateOf<Bitmap?>(null) }
    var wallpaperImg by remember { mutableStateOf<ImageBitmap?>(null) }
    var subjectBmp by remember { mutableStateOf<Bitmap?>(null) }
    var subjectImg by remember { mutableStateOf<ImageBitmap?>(null) }
    var maskEditorSource by remember { mutableStateOf<Bitmap?>(null) }
    var maskEditorInitialMask by remember { mutableStateOf<Bitmap?>(null) }
    var maskEditorAutoAi by remember { mutableStateOf(false) }
    var maskEditorDefaultWallpaper by remember { mutableStateOf(false) }
    var aiBusy by remember { mutableStateOf(false) }
    var reloadTick by remember { mutableIntStateOf(0) }

    // The lockscreen's own size: the preview, Auto-fit and the cutout all work in it.
    val screenSize = remember(context) {
        val b = context.getSystemService(WindowManager::class.java).maximumWindowMetrics.bounds
        IntSize(b.width().coerceAtLeast(1), b.height().coerceAtLeast(1))
    }
    val screenAspect = screenSize.width.toFloat() / screenSize.height

    // Never read here: the sensor would recompose the whole screen many times a second.
    val liveTilt = rememberLiveStudioGyro(active = editing && !manualTiltMode && !aodPreview)
    val clockDrag = remember { LockStudioClockDrag() }
    val saver = remember(context) { ConfigSaver(context.applicationContext, scope) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(context, lifecycleOwner) {
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                reloadTick++
            } else if (event == Lifecycle.Event.ON_PAUSE) {
                saver.flush()
            }
        }
        val wallpaperReceiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                reloadTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        runCatching {
            context.registerReceiver(
                wallpaperReceiver,
                IntentFilter(Intent.ACTION_WALLPAPER_CHANGED),
                Context.RECEIVER_NOT_EXPORTED,
            )
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            runCatching { context.unregisterReceiver(wallpaperReceiver) }
            saver.flush()
            LockStudioAiSegmenter.release()
        }
    }

    LaunchedEffect(reloadTick) {
        withContext(Dispatchers.IO) {
            val nativeDim = LockStudioStore.nativeMaxDim(context)
            val wp = LockStudioStore.loadLockscreenWallpaper(context, nativeDim)
            val stale = LockStudioStore.isCutoutStaleForCurrentWallpaper(context, config)
            val sub = if (stale) null else LockStudioStore.loadDepthSubjectBitmap(nativeDim)
            withContext(Dispatchers.Main) {
                wallpaperBmp = wp
                wallpaperImg = wp?.asImageBitmap()
                subjectBmp = sub
                subjectImg = sub?.asImageBitmap()
                wallpaperStaleBanner = stale
            }
        }
    }

    fun updateConfig(recordUndo: Boolean = true, transform: (LockStudioConfig) -> LockStudioConfig) {
        val prev = config
        val next = transform(prev)
        if (next == prev) return
        if (recordUndo) {
            val now = System.currentTimeMillis()
            // One slider drag is one undo step.
            if (now - lastUndoPushMs > 650L) {
                undoStack = (undoStack + prev).takeLast(20)
                lastUndoPushMs = now
            }
        }
        config = next
        saver.save(next)
    }

    fun performUndo() {
        val last = undoStack.lastOrNull() ?: return
        haptic(Haptic.CLICK)
        undoStack = undoStack.dropLast(1)
        lastUndoPushMs = 0L
        config = last
        saver.save(last)
    }

    // ---------------------------------------------------------------------------------------
    // Keep the clock readable: measure the subject over the clock and fit the clock around it.
    // ---------------------------------------------------------------------------------------
    var subjectGrid by remember { mutableStateOf<LockStudioDepthFit.SubjectGrid?>(null) }
    var coverage by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(subjectBmp, config.depthScale, config.depthOffsetX, config.depthOffsetY) {
        val sub = subjectBmp
        subjectGrid = if (sub == null) null else withContext(Dispatchers.Default) {
            LockStudioDepthFit.buildGrid(
                subject = sub,
                screenW = screenSize.width,
                screenH = screenSize.height,
                depthScale = config.depthScale,
                depthOffsetX = config.depthOffsetX,
                depthOffsetY = config.depthOffsetY,
            )
        }
    }
    val fitInputs = listOf<Any>(
        config.layout, config.scale, config.offsetX, config.offsetY, config.fontFamily,
        config.stretchX, config.lineHeightScale, config.showDate, config.datePosition,
        config.tagline.isNotBlank(), config.alignment, config.depthEnabled, config.depthFit,
        config.fitManual,
    )
    LaunchedEffect(subjectGrid, fitInputs) {
        val grid = subjectGrid
        if (grid == null || !config.depthEnabled) {
            coverage = 0f
            return@LaunchedEffect
        }
        delay(120)
        val base = config
        val w = screenSize.width.toFloat()
        val h = screenSize.height.toFloat()
        if (base.depthFit == LockStudioConst.FIT_AUTO && !base.fitManual) {
            val fit = withContext(Dispatchers.Default) { LockStudioDepthFit.fit(base, grid, w, h, density) }
            coverage = fit.coverage
            // A drag that started meanwhile decides the place itself.
            val changed = fit.dy != base.fitDy || fit.scale != base.fitScale || fit.front != base.fitFront
            if (changed && !clockDrag.active) {
                updateConfig(recordUndo = false) {
                    it.copy(fitDy = fit.dy, fitScale = fit.scale, fitFront = fit.front)
                }
            }
        } else {
            coverage = withContext(Dispatchers.Default) {
                LockStudioDepthFit.coverage(base.copy(depthFit = LockStudioConst.FIT_OFF), grid, w, h, density)
            }
        }
    }

    val pngCutoutPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val err = withContext(Dispatchers.IO) { LockStudioStore.importTransparentPng(context, uri) }
            if (err == null) {
                val wpId = withContext(Dispatchers.IO) { LockStudioStore.getCurrentLockWallpaperId(context) }
                updateConfig { it.copy(enabled = true, depthEnabled = true, depthWallpaperId = wpId, fitManual = false) }
                reloadTick++
                Toast.makeText(context, context.getString(R.string.ls_depth_cutout_imported), Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, err, Toast.LENGTH_LONG).show()
            }
        }
    }

    fun onWallpaperApplied(appliedBmp: Bitmap?, messageRes: Int) {
        if (appliedBmp != null) {
            wallpaperBmp = appliedBmp
            wallpaperImg = appliedBmp.asImageBitmap()
            subjectBmp = null
            subjectImg = null
            wallpaperStaleBanner = false
            scope.launch {
                val wpId = withContext(Dispatchers.IO) { LockStudioStore.getCurrentLockWallpaperId(context) }
                updateConfig { it.copy(enabled = true, depthEnabled = false, depthWallpaperId = wpId) }
            }
            Toast.makeText(context, context.getString(messageRes), Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, context.getString(R.string.ls_could_not_apply_selected_wallpaper), Toast.LENGTH_SHORT).show()
        }
    }

    val lockWallpaperPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val bmp = withContext(Dispatchers.IO) { LockStudioStore.applyWallpaperFromUri(context, uri, alsoHome = false) }
            onWallpaperApplied(bmp, R.string.ls_lockscreen_wallpaper_updated_ready_to)
        }
    }

    val bothWallpaperPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val bmp = withContext(Dispatchers.IO) { LockStudioStore.applyWallpaperFromUri(context, uri, alsoHome = true) }
            onWallpaperApplied(bmp, R.string.ls_home_lock_wallpaper_updated)
        }
    }

    val photoForMaskPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val bmp = withContext(Dispatchers.IO) {
                LockStudioStore.decodeUriBitmap(context, uri, LockStudioStore.nativeMaxDim(context))
            }
            if (bmp != null) {
                maskEditorInitialMask = null
                maskEditorAutoAi = true
                maskEditorDefaultWallpaper = true
                maskEditorSource = bmp
            } else {
                Toast.makeText(context, context.getString(R.string.ls_could_not_load_selected_image), Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun runOneTapAiCutout() {
        val wp = wallpaperBmp
        if (wp == null) {
            photoForMaskPicker.launch(arrayOf("image/*"))
            return
        }
        if (aiBusy) return
        haptic(Haptic.CLICK)
        aiBusy = true
        scope.launch {
            val res = withContext(Dispatchers.Default) {
                LockStudioAiSegmenter.segmentSubject(context, wp)
            }
            when (res) {
                is LockStudioAiSegmenter.Result.Success -> {
                    val saved = withContext(Dispatchers.IO) {
                        LockStudioStore.saveMaskedSubject(context, wp, res.maskBitmap, false)
                    }
                    res.maskBitmap.recycle()
                    if (saved) {
                        val wpId = withContext(Dispatchers.IO) { LockStudioStore.getCurrentLockWallpaperId(context) }
                        wallpaperStaleBanner = false
                        updateConfig { it.copy(enabled = true, depthEnabled = true, depthWallpaperId = wpId, fitManual = false) }
                        reloadTick++
                    } else {
                        Toast.makeText(context, context.getString(R.string.ls_failed_to_save_ai_cutout), Toast.LENGTH_SHORT).show()
                    }
                }
                is LockStudioAiSegmenter.Result.Failure -> {
                    Toast.makeText(context, res.message, Toast.LENGTH_LONG).show()
                }
            }
            aiBusy = false
        }
    }

    fun matchWallpaperColors() {
        val wp = wallpaperBmp
        if (wp == null) {
            Toast.makeText(context, context.getString(R.string.ls_set_or_pick_a_wallpaper), Toast.LENGTH_SHORT).show()
            return
        }
        haptic(Haptic.CLICK)
        scope.launch {
            val (pCol, sCol) = withContext(Dispatchers.Default) { LockStudioStore.extractWallpaperPalette(wp) }
            updateConfig {
                it.copy(enabled = true, colorMode = LockStudioConst.COLOR_CUSTOM, primaryColor = pCol, secondaryColor = sCol)
            }
        }
    }

    fun applyMagicRemix() {
        haptic(Haptic.CLICK)
        val pool = LOCK_STUDIO_PRESET_CATALOG.filter { it.config.presetName != config.presetName }
        val picked = pool.randomOrNull()?.config ?: return
        updateConfig { it.withStyleOf(picked) }
    }

    fun openBrushStudio() {
        val wp = wallpaperBmp
        if (wp != null) {
            maskEditorInitialMask = subjectBmp
            maskEditorAutoAi = subjectBmp == null
            maskEditorDefaultWallpaper = false
            maskEditorSource = wp
        } else {
            photoForMaskPicker.launch(arrayOf("image/*"))
        }
    }

    fun removeCutout() {
        LockStudioStore.clearDepthFiles(context)
        reloadTick++
        updateConfig { it.copy(depthEnabled = false) }
    }

    fun openEditor(preset: LockStudioConfig?) {
        // Snapshot first: Cancel also undoes a style picked in the gallery.
        editSnapshot = config
        if (preset != null) updateConfig { it.withStyleOf(preset) }
        sheet = StudioSheet.NONE
        moreSection = null
        editing = true
        if (!config.enabled) updateConfig(recordUndo = false) { it.copy(enabled = true) }
    }

    fun finishEditor(keep: Boolean) {
        val snap = editSnapshot
        if (!keep && snap != null && snap != config) {
            config = snap
            saver.save(snap)
        }
        saver.flush()
        editSnapshot = null
        sheet = StudioSheet.NONE
        moreSection = null
        aodPreview = false
        notifPreview = false
        manualTiltMode = false
        editing = false
    }

    // The brush editor, full screen over everything.
    val editSrc = maskEditorSource
    if (editSrc != null) {
        DepthMaskEditorDialog(
            sourceBitmap = editSrc,
            initialMask = maskEditorInitialMask,
            autoRunAi = maskEditorAutoAi,
            defaultApplyWallpaper = maskEditorDefaultWallpaper,
            onDismiss = {
                maskEditorSource = null
                maskEditorInitialMask = null
                maskEditorAutoAi = false
            },
            onSave = { mask, applyWallpaper ->
                maskEditorSource = null
                maskEditorInitialMask = null
                maskEditorAutoAi = false
                scope.launch {
                    val ok = withContext(Dispatchers.Default) {
                        // The brush works at about 720 px: snap its edges to the photo at full size.
                        val full = LockStudioAiSegmenter.refineMask(editSrc, mask)
                        mask.recycle()
                        val saved = LockStudioStore.saveMaskedSubject(context, editSrc, full, applyWallpaper)
                        full.recycle()
                        saved
                    }
                    if (ok) {
                        val wpId = withContext(Dispatchers.IO) { LockStudioStore.getCurrentLockWallpaperId(context) }
                        wallpaperStaleBanner = false
                        updateConfig { it.copy(enabled = true, depthEnabled = true, depthWallpaperId = wpId, fitManual = false) }
                        reloadTick++
                    } else {
                        Toast.makeText(context, context.getString(R.string.ls_failed_to_save_depth_cutout), Toast.LENGTH_SHORT).show()
                    }
                }
            },
        )
    }

    if (showShareDialog) {
        val code = remember(config) { config.encodeShareCode() }
        AlertDialog(
            onDismissRequest = { showShareDialog = false },
            title = { Text(stringResource(R.string.ls_share_lock_studio_preset)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        stringResource(R.string.ls_copy_this_0neclock_code_and),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Surface(color = MaterialTheme.colorScheme.surfaceContainerHighest, shape = RoundedCornerShape(14.dp)) {
                        Text(
                            text = code,
                            fontSize = 11.sp,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val cm = context.getSystemService(ClipboardManager::class.java)
                    cm?.setPrimaryClip(ClipData.newPlainText("ZeroOne Lock Studio Preset", code))
                    Toast.makeText(context, context.getString(R.string.ls_preset_code_copied), Toast.LENGTH_SHORT).show()
                    showShareDialog = false
                }) {
                    Icon(Icons.Rounded.ContentCopy, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.ls_copy_code))
                }
            },
            dismissButton = {
                TextButton(onClick = { showShareDialog = false }) { Text(stringResource(R.string.ls_close)) }
            },
        )
    }

    if (showWallpaperDialog) {
        AlertDialog(
            onDismissRequest = { showWallpaperDialog = false },
            title = { Text(stringResource(R.string.ls_change_lockscreen_wallpaper)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        stringResource(R.string.ls_pick_a_photo_directly_to),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = {
                            showWallpaperDialog = false
                            lockWallpaperPicker.launch(arrayOf("image/*"))
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.Image, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.ls_pick_photo_lockscreen_only))
                    }
                    FilledTonalButton(
                        onClick = {
                            showWallpaperDialog = false
                            bothWallpaperPicker.launch(arrayOf("image/*"))
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.Wallpaper, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.ls_pick_photo_home_lockscreen))
                    }
                    OutlinedButton(
                        onClick = {
                            showWallpaperDialog = false
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_SET_WALLPAPER)
                                        .setPackage("com.google.android.apps.wallpaper")
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }.onFailure {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_SET_WALLPAPER).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.ls_browse_wallpaper_style))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showWallpaperDialog = false }) { Text(stringResource(R.string.ls_close)) }
            },
        )
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text(stringResource(R.string.ls_import_0neclock_preset)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        stringResource(R.string.ls_paste_a_0ne1_code_or),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = importText,
                        onValueChange = { importText = it },
                        placeholder = { Text("0NE1:eyJ...") },
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val parsed = LockStudioConfig.decodeShareCode(
                        input = importText,
                        currentEnabled = true,
                        currentDepth = config.depthEnabled,
                    )
                    if (parsed != null) {
                        updateConfig { cur -> cur.withStyleOf(parsed).copy(presetName = parsed.presetName) }
                        importText = ""
                        showImportDialog = false
                        Toast.makeText(context, context.getString(R.string.ls_imported, parsed.presetName), Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, context.getString(R.string.ls_invalid_preset_code), Toast.LENGTH_SHORT).show()
                    }
                }) {
                    Text(stringResource(R.string.ls_apply))
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text(stringResource(R.string.ls_cancel)) }
            },
        )
    }

    BackHandler(enabled = editing) {
        when {
            moreSection != null -> moreSection = null
            sheet != StudioSheet.NONE -> sheet = StudioSheet.NONE
            else -> finishEditor(keep = true)
        }
    }

    if (!editing) {
        LockStudioGallery(
            config = config,
            wallpaperImg = wallpaperImg,
            subjectImg = subjectImg,
            screenAspect = screenAspect,
            selectedCategory = selectedCategory,
            onSelectCategory = {
                haptic(Haptic.CLICK)
                selectedCategory = it
            },
            staleBanner = wallpaperStaleBanner,
            onStaleRefresh = {
                wallpaperStaleBanner = false
                matchWallpaperColors()
                runOneTapAiCutout()
            },
            onStaleDismiss = {
                wallpaperStaleBanner = false
                LockStudioStore.clearDepthFiles(context)
                updateConfig { it.copy(depthEnabled = false) }
            },
            onToggleEnabled = { on ->
                haptic(Haptic.CLICK)
                updateConfig(recordUndo = false) { it.copy(enabled = on) }
            },
            onBack = onBack,
            onChangeWallpaper = { showWallpaperDialog = true },
            onCustomize = { preset ->
                haptic(Haptic.CLICK)
                openEditor(preset)
            },
        )
        return
    }

    // ---------------------------------------------------------------------------------------
    // The editor
    // ---------------------------------------------------------------------------------------
    val editorScheme = remember(context) {
        runCatching { dynamicDarkColorScheme(context) }.getOrElse { darkColorScheme() }
    }
    EditorTheme(editorScheme) {
        val accent = MaterialTheme.colorScheme.primary
        val onAccent = MaterialTheme.colorScheme.onPrimary
        val shown = config.effective()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            LockStudioPreviewCanvas(
                config = shown,
                wallpaper = wallpaperImg,
                subjectCutout = subjectImg,
                aodPreview = aodPreview,
                notifPreview = notifPreview,
                tilt = { if (manualTiltMode) Offset(manualTiltX, manualTiltY) else liveTilt.value },
                interactiveDrag = sheet == StudioSheet.NONE,
                drag = clockDrag,
                onClockPlaced = { x, y, scale ->
                    // Every drag is its own undo step.
                    lastUndoPushMs = 0L
                    // What the person sees becomes their own placement; Auto-fit then only reports.
                    updateConfig {
                        it.copy(
                            offsetX = x,
                            offsetY = y,
                            scale = scale,
                            fitDy = 0f,
                            fitScale = 1f,
                            fitFront = false,
                            fitManual = it.depthEnabled && it.depthFit == LockStudioConst.FIT_AUTO,
                        )
                    }
                },
                onClockCentered = { view.performHapticFeedback(HapticFeedbackConstants.SEGMENT_TICK) },
                onDoubleTapReset = {
                    haptic(Haptic.CLICK)
                    updateConfig { it.copy(offsetX = 0f, offsetY = -0.14f, fitManual = false) }
                },
                onTapAt = { x, y, w, h ->
                    if (sheet != StudioSheet.NONE) {
                        sheet = StudioSheet.NONE
                        moreSection = null
                    } else if (lockStudioClockBox(shown, w, h, density).contains(x, y)) {
                        haptic(Haptic.CLICK)
                        sheet = StudioSheet.CLOCK
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )

            // Dashed outline: the clock can be tapped.
            if (sheet == StudioSheet.NONE && !aodPreview) {
                Canvas(Modifier.fillMaxSize().graphicsLayer { clockDrag.run { applyDrag() } }) {
                    val box = lockStudioClockBox(shown, size.width, size.height, density)
                    val pad = 10.dp.toPx()
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.55f),
                        topLeft = Offset(box.left - pad, box.top - pad),
                        size = Size(box.width() + pad * 2, box.height() + pad * 2),
                        cornerRadius = CornerRadius(22.dp.toPx()),
                        style = Stroke(
                            width = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(9.dp.toPx(), 6.dp.toPx())),
                        ),
                    )
                }
            }

            // Cancel / Done
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                ChromePill(text = stringResource(R.string.ls_cancel), onClick = { finishEditor(keep = false) })
                Spacer(Modifier.weight(1f))
                if (undoStack.isNotEmpty()) {
                    ChromeIconButton(
                        icon = Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = stringResource(R.string.ls_undo),
                        onClick = { performUndo() },
                    )
                    Spacer(Modifier.width(8.dp))
                }
                ChromePill(
                    text = stringResource(R.string.ls_done),
                    onClick = {
                        haptic(Haptic.CLICK)
                        finishEditor(keep = true)
                    },
                    background = accent,
                    content = onAccent,
                )
            }

            // How much of the clock the subject covers
            val showChip = config.depthEnabled && subjectImg != null && sheet == StudioSheet.NONE &&
                config.depthFit != LockStudioConst.FIT_CLOCK_FRONT && !aodPreview
            if (showChip) {
                val pct = (coverage * 100).roundToInt()
                val front = config.depthFit == LockStudioConst.FIT_AUTO && config.fitFront && !config.fitManual
                val bad = !front && coverage > LockStudioDepthFit.MAX_COVER
                val canFix = bad && config.depthFit == LockStudioConst.FIT_AUTO && config.fitManual
                val text = when {
                    front -> stringResource(R.string.ls_cover_front)
                    canFix -> stringResource(R.string.ls_cover_bad_fix, pct)
                    bad -> stringResource(R.string.ls_cover_bad, pct)
                    else -> stringResource(R.string.ls_cover_ok, pct)
                }
                Surface(
                    color = if (bad || front) Color(0xF2FFC478) else accent.copy(alpha = 0.92f),
                    contentColor = if (bad || front) Color(0xFF3A2400) else onAccent,
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 64.dp)
                        .clip(CircleShape)
                        .then(
                            if (canFix) {
                                Modifier.clickable {
                                    haptic(Haptic.CLICK)
                                    updateConfig { it.copy(fitManual = false) }
                                }
                            } else {
                                Modifier
                            }
                        ),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    ) {
                        Icon(Icons.Rounded.Landscape, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (aiBusy && sheet != StudioSheet.DEPTH) {
                BusyPill(
                    text = stringResource(R.string.ls_finding_subject),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 108.dp),
                )
            }

            // Style switcher and toolbar
            AnimatedVisibility(
                visible = sheet == StudioSheet.NONE,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(bottom = 18.dp),
                ) {
                    val styles = BACKDROP_LABELS
                    val styleCount = styles.size
                    fun shiftStyle(by: Int) {
                        haptic(Haptic.CLICK)
                        updateConfig { it.copy(backdropStyle = (it.backdropStyle + by + styleCount) % styleCount) }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.pointerInput(Unit) {
                            var dragged = 0f
                            detectHorizontalDragGestures(
                                onDragStart = { dragged = 0f },
                                onDragEnd = {
                                    if (abs(dragged) > 48.dp.toPx()) shiftStyle(if (dragged < 0) 1 else -1)
                                },
                                onHorizontalDrag = { change, amount ->
                                    change.consume()
                                    dragged += amount
                                },
                            )
                        },
                    ) {
                        ChromeIconButton(
                            icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.ls_previous_style),
                            onClick = { shiftStyle(-1) },
                        )
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.width(180.dp),
                        ) {
                            Text(
                                styles.getOrElse(config.backdropStyle) { styles[0] },
                                color = Color.White,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(stringResource(R.string.ls_swipe_to_change_style), color = Color(0xFFD5DEE2), fontSize = 13.sp)
                        }
                        ChromeIconButton(
                            icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.ls_next_style),
                            onClick = { shiftStyle(1) },
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.padding(top = 8.dp)) {
                        repeat(styleCount) { i ->
                            Box(
                                Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (i == config.backdropStyle) Color.White else Color.White.copy(alpha = 0.35f)),
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(22.dp),
                        modifier = Modifier.padding(top = 20.dp),
                    ) {
                        ToolButton(Icons.Rounded.Image, stringResource(R.string.ls_tool_photo), active = false) {
                            haptic(Haptic.CLICK)
                            showWallpaperDialog = true
                        }
                        ToolButton(Icons.Rounded.Layers, stringResource(R.string.ls_depth), active = config.depthEnabled) {
                            haptic(Haptic.CLICK)
                            sheet = StudioSheet.DEPTH
                        }
                        ToolButton(Icons.Rounded.MoreHoriz, stringResource(R.string.ls_more), active = false) {
                            haptic(Haptic.CLICK)
                            moreSection = null
                            sheet = StudioSheet.MORE
                        }
                    }
                }
            }

            // Sheets
            val sheetModifier = Modifier.align(Alignment.BottomCenter)
            StudioSheetFrame(visible = sheet == StudioSheet.CLOCK, modifier = sheetModifier) {
                SheetHeader(stringResource(R.string.ls_font_and_color)) { sheet = StudioSheet.NONE }
                ClockSheetContent(
                    config = config,
                    update = { t -> updateConfig(transform = t) },
                    onMatchWallpaper = { matchWallpaperColors() },
                    click = { haptic(Haptic.CLICK) },
                )
            }
            StudioSheetFrame(visible = sheet == StudioSheet.DEPTH, modifier = sheetModifier) {
                SheetHeader(stringResource(R.string.ls_depth)) { sheet = StudioSheet.NONE }
                DepthSheetContent(
                    config = config,
                    hasSubject = subjectImg != null,
                    aiBusy = aiBusy,
                    update = { t -> updateConfig(transform = t) },
                    onToggleDepth = { on ->
                        haptic(Haptic.CLICK)
                        if (on && subjectImg == null) runOneTapAiCutout() else updateConfig { it.copy(depthEnabled = on) }
                    },
                    onFindSubject = { runOneTapAiCutout() },
                    onRefine = { openBrushStudio() },
                    onOtherPhoto = { photoForMaskPicker.launch(arrayOf("image/*")) },
                    onImportPng = { pngCutoutPicker.launch(arrayOf("image/png")) },
                    onRemove = { removeCutout() },
                    click = { haptic(Haptic.CLICK) },
                )
            }
            StudioSheetFrame(visible = sheet == StudioSheet.MORE, modifier = sheetModifier) {
                val section = moreSection
                if (section == null) {
                    SheetHeader(stringResource(R.string.ls_more)) { sheet = StudioSheet.NONE }
                    MoreSheetMenu(
                        config = config,
                        onOpen = {
                            haptic(Haptic.CLICK)
                            moreSection = it
                        },
                        onShare = { showShareDialog = true },
                        onImport = { showImportDialog = true },
                        onRemix = { applyMagicRemix() },
                        onReset = {
                            haptic(Haptic.CLICK)
                            updateConfig { LockStudioConfig(enabled = it.enabled).let { d -> it.withStyleOf(d) } }
                        },
                    )
                } else {
                    SheetHeader(stringResource(moreSectionTitle(section)), onBack = { moreSection = null }) {
                        sheet = StudioSheet.NONE
                        moreSection = null
                    }
                    when (section) {
                        MoreSection.PRESETS -> PresetGalleryBlock(
                            selectedCategory = selectedCategory,
                            onSelectCategory = {
                                haptic(Haptic.CLICK)
                                selectedCategory = it
                            },
                            currentPresetName = config.presetName,
                            wallpaperImg = wallpaperImg,
                            screenAspect = screenAspect,
                            onApplyPreset = { preset ->
                                haptic(Haptic.CLICK)
                                updateConfig { it.withStyleOf(preset) }
                            },
                        )
                        MoreSection.LAYOUT_DATE -> LayoutDateSection(config, { t -> updateConfig(transform = t) }) { haptic(Haptic.CLICK) }
                        MoreSection.FINE_TYPE -> FineTypeSection(config) { t -> updateConfig(transform = t) }
                        MoreSection.FINISH -> FinishSection(config, { t -> updateConfig(transform = t) }) { haptic(Haptic.CLICK) }
                        MoreSection.SCENE -> SceneSection(config, { t -> updateConfig(transform = t) }) { haptic(Haptic.CLICK) }
                        MoreSection.SUBJECT -> SubjectSection(config) { t -> updateConfig(transform = t) }
                        MoreSection.PREVIEW -> PreviewSection(
                            aod = aodPreview,
                            notif = notifPreview,
                            manualTilt = manualTiltMode,
                            tilt = manualTiltX,
                            onAod = { aodPreview = it },
                            onNotif = { notifPreview = it },
                            onManualTilt = {
                                manualTiltMode = it
                                if (!it) {
                                    manualTiltX = 0f
                                    manualTiltY = 0f
                                }
                            },
                            onTilt = {
                                manualTiltX = it
                                manualTiltY = it * 0.45f
                            },
                        )
                    }
                }
            }
        }
    }
}

private fun moreSectionTitle(section: MoreSection): Int = when (section) {
    MoreSection.PRESETS -> R.string.ls_presets
    MoreSection.LAYOUT_DATE -> R.string.ls_layout_and_date
    MoreSection.FINE_TYPE -> R.string.ls_fine_tune_type
    MoreSection.FINISH -> R.string.ls_finish_and_light
    MoreSection.SCENE -> R.string.ls_scene
    MoreSection.SUBJECT -> R.string.ls_subject_position
    MoreSection.PREVIEW -> R.string.ls_preview
}

// =============================================================================================
// Gallery
// =============================================================================================

/** The editor is dark in both themes, so its text and icons are light in both. */
@Composable
private fun EditorTheme(scheme: ColorScheme, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(LocalContentColor provides Color.White, content = content)
    }
}

@Composable
private fun LockStudioGallery(
    config: LockStudioConfig,
    wallpaperImg: ImageBitmap?,
    subjectImg: ImageBitmap?,
    screenAspect: Float,
    selectedCategory: String,
    onSelectCategory: (String) -> Unit,
    staleBanner: Boolean,
    onStaleRefresh: () -> Unit,
    onStaleDismiss: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onBack: () -> Unit,
    onChangeWallpaper: () -> Unit,
    onCustomize: (preset: LockStudioConfig?) -> Unit,
) {
    val serene = rememberHubSerenePalette()
    val scope = rememberCoroutineScope()
    val presets = remember(selectedCategory) {
        if (selectedCategory == "All") LOCK_STUDIO_PRESET_CATALOG
        else LOCK_STUDIO_PRESET_CATALOG.filter { it.category == selectedCategory }
    }
    // Page 0 is the lock screen in use; the presets follow, shown with the person's depth.
    val pageCount = presets.size + 1
    val pager = rememberPagerState(pageCount = { pageCount })
    fun pageConfig(page: Int): LockStudioConfig =
        if (page == 0) config.effective() else config.withStyleOf(presets[page - 1].config).effective()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(serene.canvas)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, top = 8.dp),
        ) {
            HubTopBarCircleButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.ls_back),
                onClick = onBack,
            )
            Text(
                stringResource(R.string.ls_lock_screens),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp),
            )
            HubTopBarCircleButton(
                icon = Icons.Rounded.Wallpaper,
                contentDescription = stringResource(R.string.ls_change_lockscreen_wallpaper),
                onClick = onChangeWallpaper,
            )
        }

        Surface(
            color = serene.card,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clickable(role = Role.Switch) { onToggleEnabled(!config.enabled) }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.ls_use_lock_studio), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    Text(
                        stringResource(R.string.ls_use_lock_studio_summary),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = config.enabled, onCheckedChange = onToggleEnabled)
            }
        }

        AnimatedVisibility(visible = staleBanner) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clickable(onClick = onStaleRefresh)
                        .padding(start = 14.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                ) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(18.dp))
                    Column(
                        Modifier
                            .weight(1f)
                            .padding(horizontal = 10.dp),
                    ) {
                        Text(
                            stringResource(R.string.ls_new_wallpaper_synced),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            stringResource(R.string.ls_tap_to_refresh_ai_depth),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                    androidx.compose.material3.IconButton(onClick = onStaleDismiss) {
                        Icon(Icons.Rounded.Close, stringResource(R.string.ls_dismiss), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
        ) {
            LOCK_STUDIO_PRESET_CATEGORIES.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = {
                        onSelectCategory(cat)
                        scope.launch { pager.scrollToPage(0) }
                    },
                    label = { Text(presetCategoryLabel(cat)) },
                )
            }
        }

        HorizontalPager(
            state = pager,
            contentPadding = PaddingValues(horizontal = 64.dp),
            pageSpacing = 14.dp,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 10.dp),
        ) { page ->
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                val cardConfig = pageConfig(page)
                LockStudioPreviewCanvas(
                    config = cardConfig,
                    wallpaper = wallpaperImg,
                    subjectCutout = subjectImg,
                    aodPreview = false,
                    notifPreview = false,
                    interactiveDrag = false,
                    modifier = Modifier
                        .aspectRatio(screenAspect)
                        .clip(RoundedCornerShape(30.dp))
                        .clickable { onCustomize(if (page == 0) null else presets[page - 1].config) },
                )
            }
        }

        val page = pager.currentPage.coerceIn(0, pageCount - 1)
        val name = if (page == 0) {
            if (config.presetName == "Custom") stringResource(R.string.ls_custom) else config.presetName
        } else {
            presets[page - 1].config.presetName
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
        ) {
            Text(name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(
                if (page == 0) stringResource(R.string.ls_in_use) else stringResource(R.string.ls_page_of, page, pageCount - 1),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(top = 12.dp),
            ) {
                HubTopBarCircleButton(
                    icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.ls_previous_lock_screen),
                    onClick = { scope.launch { pager.animateScrollToPage((page - 1).coerceAtLeast(0)) } },
                )
                Button(
                    onClick = { onCustomize(if (page == 0) null else presets[page - 1].config) },
                    modifier = Modifier.height(48.dp),
                ) {
                    Text(stringResource(R.string.ls_customize), fontWeight = FontWeight.Bold)
                }
                HubTopBarCircleButton(
                    icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.ls_next_lock_screen),
                    onClick = { scope.launch { pager.animateScrollToPage((page + 1).coerceAtMost(pageCount - 1)) } },
                )
            }
        }
    }
}

// =============================================================================================
// Editor chrome
// =============================================================================================

@Composable
private fun ChromePill(
    text: String,
    onClick: () -> Unit,
    background: Color = CHROME_BG,
    content: Color = Color.White,
) {
    Surface(
        onClick = onClick,
        color = background,
        contentColor = content,
        shape = CircleShape,
        modifier = Modifier.heightIn(min = 44.dp),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 20.dp, vertical = 11.dp)) {
            Text(text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ChromeIconButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = CHROME_BG,
        contentColor = Color.White,
        shape = CircleShape,
        modifier = Modifier.size(44.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun BusyPill(text: String, modifier: Modifier = Modifier) {
    Surface(color = CHROME_BG, contentColor = Color.White, shape = CircleShape, modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
            CircularProgressIndicator(strokeWidth = 2.dp, color = Color.White, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(8.dp))
            Text(text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun ToolButton(icon: ImageVector, label: String, active: Boolean, onClick: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(64.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(if (active) accent else CHROME_BG),
        ) {
            Icon(icon, null, tint = if (active) MaterialTheme.colorScheme.onPrimary else Color.White, modifier = Modifier.size(24.dp))
        }
        Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 6.dp))
    }
}

@Composable
private fun StudioSheetFrame(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut(),
        modifier = modifier,
    ) {
        Surface(
            color = SHEET_BG,
            contentColor = Color.White,
            shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 22.dp),
            ) {
                Box(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .size(width = 36.dp, height = 5.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.3f)),
                )
                content()
            }
        }
    }
}

@Composable
private fun SheetHeader(title: String, onBack: (() -> Unit)? = null, onClose: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) {
            SheetRoundButton(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.ls_back), onBack)
            Spacer(Modifier.width(10.dp))
        }
        Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        SheetRoundButton(Icons.Rounded.Close, stringResource(R.string.ls_close), onClose)
    }
}

@Composable
private fun SheetRoundButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit) {
    Surface(onClick = onClick, color = Color(0xFF2A3338), contentColor = Color.White, shape = CircleShape, modifier = Modifier.size(40.dp)) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, contentDescription, Modifier.size(18.dp)) }
    }
}

// =============================================================================================
// Sheet contents
// =============================================================================================

@Composable
private fun ClockSheetContent(
    config: LockStudioConfig,
    update: ((LockStudioConfig) -> LockStudioConfig) -> Unit,
    onMatchWallpaper: () -> Unit,
    click: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val fonts = FONT_LABELS
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        fonts.chunked(4).forEachIndexed { row, names ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                names.forEachIndexed { col, name ->
                    val idx = row * 4 + col
                    val selected = config.fontFamily == idx
                    val family = remember(idx) { FontFamily(lockStudioTypeface(idx, 700)) }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(WELL_BG)
                            .border(if (selected) 2.dp else 0.dp, if (selected) accent else Color.Transparent, RoundedCornerShape(16.dp))
                            .clickable(role = Role.RadioButton) {
                                click()
                                update { it.copy(fontFamily = idx, presetName = "Custom") }
                            },
                    ) {
                        Text("10", fontFamily = family, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        Text(name, fontSize = 11.sp, color = MUTED, maxLines = 1)
                    }
                }
                repeat(4 - names.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
    SheetSlider(
        title = stringResource(R.string.ls_weight),
        valueText = "${config.fontWeight}",
        value = config.fontWeight.toFloat(),
        range = 100f..900f,
    ) { v -> update { it.copy(fontWeight = (v / 50f).roundToInt() * 50, presetName = "Custom") } }

    SheetLabel(stringResource(R.string.ls_color))
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.horizontalScroll(rememberScrollState()),
    ) {
        SwatchChip(stringResource(R.string.ls_adaptive_monet), config.colorMode == LockStudioConst.COLOR_ADAPTIVE) {
            click()
            update { it.copy(colorMode = LockStudioConst.COLOR_ADAPTIVE) }
        }
        SwatchChip(stringResource(R.string.ls_wallpaper_colors), false) { onMatchWallpaper() }
        STUDIO_SWATCHES.forEach { argb ->
            val selected = config.colorMode == LockStudioConst.COLOR_CUSTOM && config.primaryColor == argb ||
                config.colorMode == LockStudioConst.COLOR_WHITE && argb == 0xFFFFFFFF.toInt()
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color(argb))
                    .border(if (selected) 3.dp else 1.dp, if (selected) accent else Color.White.copy(alpha = 0.25f), CircleShape)
                    .clickable(role = Role.RadioButton) {
                        click()
                        update { it.copy(colorMode = LockStudioConst.COLOR_CUSTOM, primaryColor = argb) }
                    },
            )
        }
    }

    SheetChips(stringResource(R.string.ls_material_finish), MATERIAL_LABELS, config.material) { idx ->
        click()
        update { it.copy(material = idx, presetName = "Custom") }
    }
    Text(materialHint(config.material), fontSize = 13.sp, color = MUTED)
    SheetChips(stringResource(R.string.ls_clock_layout), LAYOUT_LABELS, config.layout) { idx ->
        click()
        update { it.copy(layout = idx, presetName = "Custom") }
    }
    SheetSlider(
        title = stringResource(R.string.ls_clock_size),
        valueText = "${(config.scale * 100).roundToInt()}%",
        value = config.scale,
        range = 0.5f..2.0f,
    ) { v -> update { it.copy(scale = v, fitManual = false) } }
}

@Composable
private fun DepthSheetContent(
    config: LockStudioConfig,
    hasSubject: Boolean,
    aiBusy: Boolean,
    update: ((LockStudioConfig) -> LockStudioConfig) -> Unit,
    onToggleDepth: (Boolean) -> Unit,
    onFindSubject: () -> Unit,
    onRefine: () -> Unit,
    onOtherPhoto: () -> Unit,
    onImportPng: () -> Unit,
    onRemove: () -> Unit,
    click: () -> Unit,
) {
    SheetSwitch(
        title = stringResource(R.string.ls_depth_effect),
        summary = stringResource(R.string.ls_depth_effect_summary),
        checked = config.depthEnabled,
        onChange = onToggleDepth,
    )
    if (aiBusy) BusyPill(stringResource(R.string.ls_finding_subject))

    SheetLabel(stringResource(R.string.ls_keep_clock_readable))
    SheetSegments(
        labels = listOf(
            stringResource(R.string.ls_fit_auto),
            stringResource(R.string.ls_fit_front),
            stringResource(R.string.ls_off),
        ),
        selected = config.depthFit,
    ) { idx ->
        click()
        update { it.copy(depthFit = idx, fitManual = false) }
    }
    Text(
        stringResource(
            when (config.depthFit) {
                LockStudioConst.FIT_AUTO -> R.string.ls_fit_auto_help
                LockStudioConst.FIT_CLOCK_FRONT -> R.string.ls_fit_front_help
                else -> R.string.ls_fit_off_help
            }
        ),
        fontSize = 13.sp,
        color = MUTED,
    )

    SheetRow(
        icon = Icons.Rounded.Brush,
        title = stringResource(R.string.ls_refine_cutout),
        summary = stringResource(if (hasSubject) R.string.ls_refine_cutout_summary else R.string.ls_no_cutout_yet),
        enabled = !aiBusy,
        onClick = onRefine,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        SheetButton(stringResource(R.string.ls_find_subject_again), Icons.Rounded.AutoFixHigh, !aiBusy, Modifier.weight(1f), onFindSubject)
        SheetButton(stringResource(R.string.ls_other_photo), Icons.Rounded.Image, !aiBusy, Modifier.weight(1f), onOtherPhoto)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        SheetButton(stringResource(R.string.ls_import_png_cutout), Icons.Rounded.Download, !aiBusy, Modifier.weight(1f), onImportPng)
        if (hasSubject) {
            SheetButton(stringResource(R.string.ls_remove_cutout), Icons.Rounded.DeleteOutline, !aiBusy, Modifier.weight(1f), onRemove)
        }
    }

    SheetSlider(
        title = stringResource(R.string.ls_motion),
        valueText = "${(config.parallaxStrength * 100).roundToInt()}%",
        value = config.parallaxStrength,
        range = 0f..1f,
    ) { v -> update { it.copy(parallaxStrength = v) } }
    SheetSlider(
        title = stringResource(R.string.ls_subject_shadow),
        valueText = "${(config.subjectCastShadow * 100).roundToInt()}%",
        value = config.subjectCastShadow,
        range = 0f..1f,
    ) { v -> update { it.copy(subjectCastShadow = v) } }
    SheetSlider(
        title = stringResource(R.string.ls_edge_softness),
        valueText = "${config.depthFeatherPx.roundToInt()} px",
        value = config.depthFeatherPx,
        range = 0f..12f,
    ) { v -> update { it.copy(depthFeatherPx = v) } }
    SheetChips(
        stringResource(R.string.ls_when_notifications_arrive),
        listOf(stringResource(R.string.ls_fade_compact), stringResource(R.string.ls_fade_depth), stringResource(R.string.ls_keep_depth)),
        config.notifBehavior,
    ) { idx ->
        click()
        update { it.copy(notifBehavior = idx) }
    }
    Text(notifBehaviorHint(config.notifBehavior), fontSize = 13.sp, color = MUTED)
}

@Composable
private fun MoreSheetMenu(
    config: LockStudioConfig,
    onOpen: (MoreSection) -> Unit,
    onShare: () -> Unit,
    onImport: () -> Unit,
    onRemix: () -> Unit,
    onReset: () -> Unit,
) {
    val layout = LAYOUT_LABELS.getOrElse(config.layout) { "" }
    val ambient = AMBIENT_LABELS.getOrElse(config.ambientEffect) { "" }
    SheetGroup {
        SheetNavRow(stringResource(R.string.ls_presets), config.presetName.takeIf { it != "Custom" } ?: stringResource(R.string.ls_custom)) { onOpen(MoreSection.PRESETS) }
        SheetNavRow(stringResource(R.string.ls_layout_and_date), layout, divider = true) { onOpen(MoreSection.LAYOUT_DATE) }
        SheetNavRow(stringResource(R.string.ls_fine_tune_type), "", divider = true) { onOpen(MoreSection.FINE_TYPE) }
        SheetNavRow(stringResource(R.string.ls_finish_and_light), "", divider = true) { onOpen(MoreSection.FINISH) }
        SheetNavRow(stringResource(R.string.ls_scene), ambient, divider = true) { onOpen(MoreSection.SCENE) }
        SheetNavRow(stringResource(R.string.ls_subject_position), "", divider = true) { onOpen(MoreSection.SUBJECT) }
        SheetNavRow(stringResource(R.string.ls_preview), "", divider = true) { onOpen(MoreSection.PREVIEW) }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        SheetButton(stringResource(R.string.ls_magic_remix), Icons.Rounded.AutoAwesome, true, Modifier.weight(1f), onRemix)
        SheetButton(stringResource(R.string.ls_reset_clock_to_default), Icons.Rounded.Refresh, true, Modifier.weight(1f), onReset)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        SheetButton(stringResource(R.string.ls_share_code), Icons.Rounded.Share, true, Modifier.weight(1f), onShare)
        SheetButton(stringResource(R.string.ls_import_code), Icons.Rounded.Download, true, Modifier.weight(1f), onImport)
    }
}

@Composable
private fun LayoutDateSection(config: LockStudioConfig, update: ((LockStudioConfig) -> LockStudioConfig) -> Unit, click: () -> Unit) {
    SheetChips(stringResource(R.string.ls_clock_layout), LAYOUT_LABELS, config.layout) { idx ->
        click()
        update { it.copy(layout = idx, presetName = "Custom") }
    }
    SheetChips(
        stringResource(R.string.ls_alignment),
        listOf(stringResource(R.string.ls_center), stringResource(R.string.ls_left), stringResource(R.string.ls_right)),
        config.alignment,
    ) { idx ->
        click()
        update { it.copy(alignment = idx) }
    }
    SheetChips(stringResource(R.string.ls_time_format), listOf(stringResource(R.string.ls_system), "24h", "12h"), config.use24h) { idx ->
        click()
        update { it.copy(use24h = idx) }
    }
    SheetSwitch(stringResource(R.string.ls_show_seconds), stringResource(R.string.ls_live_seconds_on_active_lockscreen), config.showSeconds) { on ->
        update { it.copy(showSeconds = on) }
    }
    SheetSwitch(stringResource(R.string.ls_show_date_strip), stringResource(R.string.ls_integrated_custom_styled_date_on), config.showDate) { on ->
        update { it.copy(showDate = on) }
    }
    if (config.showDate) {
        SheetChips(
            stringResource(R.string.ls_date_position),
            listOf(stringResource(R.string.ls_above), stringResource(R.string.ls_below), stringResource(R.string.ls_editorial_rule)),
            config.datePosition,
        ) { idx ->
            click()
            update { it.copy(datePosition = idx) }
        }
        SheetChips(stringResource(R.string.ls_date_format), listOf("Thu, Dec 17", "EDITORIAL", "17.12.2026", "12/17 (Thu)"), config.dateFormat) { idx ->
            click()
            update { it.copy(dateFormat = idx) }
        }
    }
    OutlinedTextField(
        value = config.tagline,
        onValueChange = { txt -> update { it.copy(tagline = txt.take(48)) } },
        label = { Text(stringResource(R.string.ls_signature_tagline_optional)) },
        placeholder = { Text(stringResource(R.string.ls_e_g_0ne_edition_poco)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun FineTypeSection(config: LockStudioConfig, update: ((LockStudioConfig) -> LockStudioConfig) -> Unit) {
    SheetSlider(stringResource(R.string.ls_scale), "${(config.scale * 100).roundToInt()}%", config.scale, 0.5f..2.0f) { v ->
        update { it.copy(scale = v, fitManual = false) }
    }
    SheetSlider(
        stringResource(R.string.ls_hour_weight),
        if (config.hourWeight < 0) stringResource(R.string.ls_match) else "${config.hourWeight}",
        if (config.hourWeight < 0) config.fontWeight.toFloat() else config.hourWeight.toFloat(),
        100f..900f,
    ) { v -> update { it.copy(hourWeight = (v / 50f).roundToInt() * 50) } }
    SheetSlider(stringResource(R.string.ls_stretch_x), "${(config.stretchX * 100).roundToInt()}%", config.stretchX, 0.65f..1.45f) { v ->
        update { it.copy(stretchX = v) }
    }
    SheetSlider(stringResource(R.string.ls_slant), "${config.slantDeg.roundToInt()}°", config.slantDeg, -18f..18f) { v ->
        update { it.copy(slantDeg = v) }
    }
    SheetSlider(stringResource(R.string.ls_rotation), "${config.rotationDeg.roundToInt()}°", config.rotationDeg, -30f..30f) { v ->
        update { it.copy(rotationDeg = v) }
    }
    SheetSlider(stringResource(R.string.ls_letter_spacing), "${config.letterSpacing.roundToInt()}", config.letterSpacing, -6f..22f) { v ->
        update { it.copy(letterSpacing = v) }
    }
    val multiLine = config.layout in listOf(
        LockStudioConst.LAYOUT_STACKED,
        LockStudioConst.LAYOUT_GIANT_BLEED,
        LockStudioConst.LAYOUT_DIAGONAL,
        LockStudioConst.LAYOUT_EDITORIAL,
        LockStudioConst.LAYOUT_VERTICAL,
        LockStudioConst.LAYOUT_WORD_CLOCK,
    )
    if (multiLine) {
        SheetSlider(stringResource(R.string.ls_line_tightness), "${(config.lineHeightScale * 100).roundToInt()}%", config.lineHeightScale, 0.72f..1.20f) { v ->
            update { it.copy(lineHeightScale = v) }
        }
    }
}

@Composable
private fun FinishSection(config: LockStudioConfig, update: ((LockStudioConfig) -> LockStudioConfig) -> Unit, click: () -> Unit) {
    SheetChips(
        stringResource(R.string.ls_color_mode),
        listOf(stringResource(R.string.ls_adaptive_monet), stringResource(R.string.ls_pure_white), stringResource(R.string.ls_custom)),
        config.colorMode,
    ) { idx ->
        click()
        update { it.copy(colorMode = idx) }
    }
    if (config.colorMode == LockStudioConst.COLOR_CUSTOM) {
        SheetLabel(stringResource(R.string.ls_accent_glow_color))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            STUDIO_SWATCHES.forEach { argb ->
                val selected = config.secondaryColor == argb
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(if (selected) 3.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.25f), CircleShape)
                        .clickable(role = Role.RadioButton) { update { it.copy(secondaryColor = argb) } },
                )
            }
        }
    }
    SheetSlider(stringResource(R.string.ls_opacity), "${(config.opacity * 100).roundToInt()}%", config.opacity, 0.25f..1f) { v ->
        update { it.copy(opacity = v) }
    }
    if (config.material == LockStudioConst.MATERIAL_HOLLOW || config.material == LockStudioConst.MATERIAL_DUOTONE) {
        SheetSlider(stringResource(R.string.ls_outline_width), "${config.strokeWidth.roundToInt()} dp", config.strokeWidth, 1.5f..10f) { v ->
            update { it.copy(strokeWidth = v) }
        }
    }
    SheetSlider(
        if (config.material == LockStudioConst.MATERIAL_NEON) stringResource(R.string.ls_neon_glow_radius) else stringResource(R.string.ls_drop_shadow_radius),
        "${config.shadowRadius.roundToInt()}",
        config.shadowRadius,
        0f..32f,
    ) { v -> update { it.copy(shadowRadius = v) } }
    if (config.material != LockStudioConst.MATERIAL_NEON) {
        SheetSlider(stringResource(R.string.ls_shadow_strength), "${(config.shadowOpacity * 100).roundToInt()}%", config.shadowOpacity, 0f..0.9f) { v ->
            update { it.copy(shadowOpacity = v) }
        }
    }
    SheetSwitch(stringResource(R.string.ls_aod_outline_morph), stringResource(R.string.ls_morphs_into_thin_anti_burn), config.aodOutlineMorph) { on ->
        update { it.copy(aodOutlineMorph = on) }
    }
}

@Composable
private fun SceneSection(config: LockStudioConfig, update: ((LockStudioConfig) -> LockStudioConfig) -> Unit, click: () -> Unit) {
    SheetChips(stringResource(R.string.ls_ambient_effect), AMBIENT_LABELS, config.ambientEffect) { idx ->
        click()
        update { it.copy(ambientEffect = idx) }
    }
    Text(ambientHint(config.ambientEffect), fontSize = 13.sp, color = MUTED)
    SheetSlider(stringResource(R.string.ls_backdrop_bokeh_blur), "${config.bgBlur.roundToInt()}", config.bgBlur, 0f..22f) { v ->
        update { it.copy(bgBlur = v) }
    }
    SheetSlider(stringResource(R.string.ls_backdrop_dim), "${(config.bgDim * 100).roundToInt()}%", config.bgDim, 0f..0.6f) { v ->
        update { it.copy(bgDim = v) }
    }
}

@Composable
private fun SubjectSection(config: LockStudioConfig, update: ((LockStudioConfig) -> LockStudioConfig) -> Unit) {
    SheetSlider(stringResource(R.string.ls_subject_scale), "${(config.depthScale * 100).roundToInt()}%", config.depthScale, 0.85f..1.25f) { v ->
        update { it.copy(depthScale = v) }
    }
    SheetSlider(stringResource(R.string.ls_subject_x_offset), "${(config.depthOffsetX * 100).roundToInt()}%", config.depthOffsetX, -0.2f..0.2f) { v ->
        update { it.copy(depthOffsetX = v) }
    }
    SheetSlider(stringResource(R.string.ls_subject_y_offset), "${(config.depthOffsetY * 100).roundToInt()}%", config.depthOffsetY, -0.2f..0.2f) { v ->
        update { it.copy(depthOffsetY = v) }
    }
    SheetSlider(stringResource(R.string.ls_subject_opacity), "${(config.depthOpacity * 100).roundToInt()}%", config.depthOpacity, 0.35f..1f) { v ->
        update { it.copy(depthOpacity = v) }
    }
}

@Composable
private fun PreviewSection(
    aod: Boolean,
    notif: Boolean,
    manualTilt: Boolean,
    tilt: Float,
    onAod: (Boolean) -> Unit,
    onNotif: (Boolean) -> Unit,
    onManualTilt: (Boolean) -> Unit,
    onTilt: (Float) -> Unit,
) {
    SheetSwitch(stringResource(R.string.ls_preview_aod), stringResource(R.string.ls_preview_aod_summary), aod, onAod)
    SheetSwitch(stringResource(R.string.ls_preview_notification), stringResource(R.string.ls_preview_notification_summary), notif, onNotif)
    SheetSwitch(stringResource(R.string.ls_preview_tilt), stringResource(R.string.ls_preview_tilt_summary), manualTilt, onManualTilt)
    if (manualTilt) {
        Slider(value = tilt, onValueChange = onTilt, valueRange = -1f..1f)
    }
}

@Composable
private fun presetCategoryLabel(category: String): String = when (category) {
    "Signature" -> stringResource(R.string.ls_signature)
    "Glass" -> stringResource(R.string.ls_glass)
    "Editorial" -> stringResource(R.string.ls_editorial)
    "Minimal" -> stringResource(R.string.ls_minimal)
    "Tech" -> stringResource(R.string.ls_tech)
    else -> stringResource(R.string.ls_all)
}

@Composable
private fun PresetGalleryBlock(
    selectedCategory: String,
    onSelectCategory: (String) -> Unit,
    currentPresetName: String,
    wallpaperImg: ImageBitmap?,
    screenAspect: Float,
    onApplyPreset: (LockStudioConfig) -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val visible = remember(selectedCategory) {
        if (selectedCategory == "All") LOCK_STUDIO_PRESET_CATALOG
        else LOCK_STUDIO_PRESET_CATALOG.filter { it.category == selectedCategory }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
        LOCK_STUDIO_PRESET_CATEGORIES.forEach { cat ->
            SheetChip(presetCategoryLabel(cat), selectedCategory == cat) { onSelectCategory(cat) }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
        visible.forEach { item ->
            val preset = item.config
            val selected = currentPresetName == preset.presetName
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(96.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(if (selected) 2.dp else 0.dp, if (selected) accent else Color.Transparent, RoundedCornerShape(18.dp))
                    .clickable { onApplyPreset(preset) }
                    .padding(4.dp),
            ) {
                LockStudioPreviewCanvas(
                    config = preset,
                    wallpaper = wallpaperImg,
                    subjectCutout = null,
                    aodPreview = false,
                    notifPreview = false,
                    interactiveDrag = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(screenAspect),
                )
                Text(
                    preset.presetName,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    modifier = Modifier.padding(top = 5.dp),
                )
            }
        }
    }
}

// =============================================================================================
// Sheet controls
// =============================================================================================

@Composable
private fun SheetLabel(text: String) {
    Text(text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun SheetSlider(
    title: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text(valueText, fontSize = 14.sp, color = MUTED)
        }
        Slider(value = value.coerceIn(range.start, range.endInclusive), onValueChange = onChange, valueRange = range)
    }
}

@Composable
private fun SheetSwitch(title: String, summary: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(WELL_BG)
            .clickable(role = Role.Switch) { onChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(summary, fontSize = 13.sp, color = MUTED)
        }
        Spacer(Modifier.width(10.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun SheetChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    Surface(
        onClick = onClick,
        color = if (selected) accent else Color(0xFF2A3338),
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else Color.White,
        shape = CircleShape,
        modifier = Modifier.heightIn(min = 40.dp),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
private fun SheetChips(title: String, labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SheetLabel(title)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            labels.forEachIndexed { i, label -> SheetChip(label, i == selected) { onSelect(i) } }
        }
    }
}

@Composable
private fun SheetSegments(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(WELL_BG)
            .padding(4.dp),
    ) {
        labels.forEachIndexed { i, label ->
            val on = i == selected
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 40.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (on) accent else Color.Transparent)
                    .clickable(role = Role.RadioButton) { onSelect(i) }
                    .padding(horizontal = 6.dp, vertical = 8.dp),
            ) {
                Text(
                    label,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (on) MaterialTheme.colorScheme.onPrimary else Color.White,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun SwatchChip(label: String, selected: Boolean, onClick: () -> Unit) {
    SheetChip(label, selected, onClick)
}

@Composable
private fun SheetRow(icon: ImageVector, title: String, summary: String, enabled: Boolean, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(WELL_BG)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF2A3338)),
        ) {
            Icon(icon, null, Modifier.size(20.dp))
        }
        Column(
            Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
        ) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(summary, fontSize = 13.sp, color = MUTED)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MUTED)
    }
}

@Composable
private fun SheetButton(label: String, icon: ImageVector, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        color = Color(0xFF2A3338),
        contentColor = if (enabled) Color.White else MUTED,
        shape = RoundedCornerShape(22.dp),
        modifier = modifier.heightIn(min = 48.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
        ) {
            Icon(icon, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun SheetGroup(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(WELL_BG),
    ) {
        content()
    }
}

@Composable
private fun SheetNavRow(title: String, value: String, divider: Boolean = false, onClick: () -> Unit) {
    Column {
        if (divider) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.09f)),
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .heightIn(min = 52.dp)
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            if (value.isNotEmpty()) {
                Text(value, fontSize = 14.sp, color = MUTED, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 8.dp))
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MUTED, modifier = Modifier.padding(start = 4.dp))
        }
    }
}
