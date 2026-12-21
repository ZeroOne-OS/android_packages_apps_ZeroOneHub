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
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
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

private const val STUDIO_PREFS = "zeroone_lock_studio_ui"
private const val PREF_ADVANCED_MODE = "advanced_mode"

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
private fun backdropHint(style: Int): String = when (style) {
    LockStudioConst.BACKDROP_COLOR_POP_BW -> stringResource(R.string.ls_leica_b_w_background_while)
    LockStudioConst.BACKDROP_CINEMA -> stringResource(R.string.ls_warm_cinema_teal_and_amber)
    LockStudioConst.BACKDROP_POSTER -> stringResource(R.string.ls_bold_editorial_duotone_poster_tinted)
    LockStudioConst.BACKDROP_MATTE_FRAME -> stringResource(R.string.ls_hyperos_magazine_gallery_mat_frame)
    else -> stringResource(R.string.ls_unmodified_original_lockscreen_wallpaper)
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

@Composable
private fun rememberLiveStudioGyro(active: Boolean): Pair<Float, Float> {
    val context = LocalContext.current
    var tiltX by remember { mutableFloatStateOf(0f) }
    var tiltY by remember { mutableFloatStateOf(0f) }

    DisposableEffect(context, active) {
        if (!active) {
            tiltX = 0f
            tiltY = 0f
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
                tiltX = smoothX
                tiltY = smoothY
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
    return tiltX to tiltY
}

@Composable
fun LockStudioScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = rememberHaptic()
    val serene = rememberHubSerenePalette()

    val prefs = remember(context) { context.getSharedPreferences(STUDIO_PREFS, Context.MODE_PRIVATE) }
    var advancedMode by remember { mutableStateOf(prefs.getBoolean(PREF_ADVANCED_MODE, false)) }

    var config by remember { mutableStateOf(LockStudioStore.loadConfig(context)) }
    var undoStack by remember { mutableStateOf<List<LockStudioConfig>>(emptyList()) }
    var lastUndoPushMs by remember { mutableLongStateOf(0L) }

    var activeTab by remember { mutableIntStateOf(0) } // 0 Presets, 1 Type, 2 Finish, 3 Depth, 4 Extras
    var selectedCategory by remember { mutableStateOf("All") }
    var aodPreview by remember { mutableStateOf(false) }
    var notifPreview by remember { mutableStateOf(false) }
    var manualTiltMode by remember { mutableStateOf(false) }
    var manualTiltX by remember { mutableFloatStateOf(0f) }
    var manualTiltY by remember { mutableFloatStateOf(0f) }
    var fullscreenPreview by remember { mutableStateOf(false) }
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

    // Live hardware gyro drives real-time glass/metallic/depth shimmer unless manual tilt or AOD is active
    val (liveGyroX, liveGyroY) = rememberLiveStudioGyro(active = !manualTiltMode && !aodPreview)
    val effectiveTiltX = if (manualTiltMode) manualTiltX else liveGyroX
    val effectiveTiltY = if (manualTiltMode) manualTiltY else liveGyroY

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(context, lifecycleOwner) {
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                reloadTick++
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

    fun setMode(isAdvanced: Boolean) {
        if (advancedMode == isAdvanced) return
        haptic(Haptic.CLICK)
        advancedMode = isAdvanced
        prefs.edit().putBoolean(PREF_ADVANCED_MODE, isAdvanced).apply()
    }

    fun updateConfig(recordUndo: Boolean = true, transform: (LockStudioConfig) -> LockStudioConfig) {
        val prev = config
        val next = transform(prev)
        if (next == prev) return
        if (recordUndo) {
            val now = System.currentTimeMillis()
            // Debounce continuous slider drags so one drag = one clean Undo step
            if (now - lastUndoPushMs > 650L) {
                undoStack = (undoStack + prev).takeLast(20)
                lastUndoPushMs = now
            }
        }
        config = next
        LockStudioStore.saveConfig(context, next)
    }

    fun performUndo() {
        val last = undoStack.lastOrNull() ?: return
        haptic(Haptic.CLICK)
        undoStack = undoStack.dropLast(1)
        lastUndoPushMs = 0L
        config = last
        LockStudioStore.saveConfig(context, last)
    }

    val pngCutoutPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val err = withContext(Dispatchers.IO) { LockStudioStore.importTransparentPng(context, uri) }
            if (err == null) {
                val wpId = withContext(Dispatchers.IO) { LockStudioStore.getCurrentLockWallpaperId(context) }
                updateConfig { it.copy(enabled = true, depthEnabled = true, depthWallpaperId = wpId) }
                reloadTick++
                Toast.makeText(context, context.getString(R.string.ls_depth_cutout_imported), Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, err, Toast.LENGTH_LONG).show()
            }
        }
    }

    // Direct 1-flow Wallpaper Pickers (Lockscreen only OR Lock + Home) right inside Lock Studio
    val lockWallpaperPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val appliedBmp = withContext(Dispatchers.IO) {
                LockStudioStore.applyWallpaperFromUri(context, uri, alsoHome = false)
            }
            if (appliedBmp != null) {
                wallpaperBmp = appliedBmp
                wallpaperImg = appliedBmp.asImageBitmap()
                subjectBmp = null
                subjectImg = null
                wallpaperStaleBanner = false
                val wpId = withContext(Dispatchers.IO) { LockStudioStore.getCurrentLockWallpaperId(context) }
                updateConfig { it.copy(enabled = true, depthEnabled = false, depthWallpaperId = wpId) }
                Toast.makeText(context, context.getString(R.string.ls_lockscreen_wallpaper_updated_ready_to), Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, context.getString(R.string.ls_could_not_apply_selected_wallpaper), Toast.LENGTH_SHORT).show()
            }
        }
    }

    val bothWallpaperPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val appliedBmp = withContext(Dispatchers.IO) {
                LockStudioStore.applyWallpaperFromUri(context, uri, alsoHome = true)
            }
            if (appliedBmp != null) {
                wallpaperBmp = appliedBmp
                wallpaperImg = appliedBmp.asImageBitmap()
                subjectBmp = null
                subjectImg = null
                wallpaperStaleBanner = false
                val wpId = withContext(Dispatchers.IO) { LockStudioStore.getCurrentLockWallpaperId(context) }
                updateConfig { it.copy(enabled = true, depthEnabled = false, depthWallpaperId = wpId) }
                Toast.makeText(context, context.getString(R.string.ls_home_lock_wallpaper_updated), Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, context.getString(R.string.ls_could_not_apply_selected_wallpaper), Toast.LENGTH_SHORT).show()
            }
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
                        updateConfig { it.copy(enabled = true, depthEnabled = true, depthWallpaperId = wpId) }
                        reloadTick++
                        Toast.makeText(
                            context,
                            context.getString(R.string.ls_ai_cutout_applied_ms, res.elapsedMs),
                            Toast.LENGTH_SHORT,
                        ).show()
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
            val (pCol, sCol) = withContext(Dispatchers.Default) {
                LockStudioStore.extractWallpaperPalette(wp)
            }
            updateConfig {
                it.copy(
                    enabled = true,
                    colorMode = LockStudioConst.COLOR_CUSTOM,
                    primaryColor = pCol,
                    secondaryColor = sCol,
                )
            }
            Toast.makeText(context, context.getString(R.string.ls_matched_palette_from_wallpaper), Toast.LENGTH_SHORT).show()
        }
    }

    fun applyMagicRemix() {
        haptic(Haptic.CLICK)
        val pool = LOCK_STUDIO_PRESET_CATALOG.filter { it.config.presetName != config.presetName }
        val picked = pool.randomOrNull()?.config ?: return
        updateConfig {
            picked.copy(
                enabled = true,
                depthEnabled = it.depthEnabled,
                depthScale = it.depthScale,
                depthOffsetX = it.depthOffsetX,
                depthOffsetY = it.depthOffsetY,
                depthOpacity = it.depthOpacity,
                depthFeatherPx = it.depthFeatherPx,
                subjectCastShadow = it.subjectCastShadow,
                parallaxStrength = it.parallaxStrength,
            )
        }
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

    // Full-screen interactive AI + Mask Brush editor dialog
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
                    val ok = withContext(Dispatchers.IO) {
                        LockStudioStore.saveMaskedSubject(context, editSrc, mask, applyWallpaper)
                    }
                    mask.recycle()
                    if (ok) {
                        val wpId = withContext(Dispatchers.IO) { LockStudioStore.getCurrentLockWallpaperId(context) }
                        wallpaperStaleBanner = false
                        updateConfig { it.copy(enabled = true, depthEnabled = true, depthWallpaperId = wpId) }
                        reloadTick++
                        Toast.makeText(context, context.getString(R.string.ls_depth_cutout_saved), Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, context.getString(R.string.ls_failed_to_save_depth_cutout), Toast.LENGTH_SHORT).show()
                    }
                }
            },
        )
    }

    // Share / Export Preset Dialog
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
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        shape = RoundedCornerShape(14.dp),
                    ) {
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

    // Seamless In-Studio Wallpaper Picker Dialog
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
                                val intent = Intent(Intent.ACTION_SET_WALLPAPER)
                                    .setPackage("com.google.android.apps.wallpaper")
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                context.startActivity(intent)
                            }.onFailure {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_SET_WALLPAPER).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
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

    // Import Preset Dialog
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
                        updateConfig { parsed }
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

    val visiblePresets = remember(selectedCategory) {
        if (selectedCategory == "All") {
            LOCK_STUDIO_PRESET_CATALOG
        } else {
            LOCK_STUDIO_PRESET_CATALOG.filter { it.category == selectedCategory }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = serene.canvas,
            modifier = Modifier.fillMaxSize(),
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(bottom = innerPadding.calculateBottomPadding()),
            ) {
                // =============================================================
                // 1. COMPACT STUDIO TOP BAR: Back · Simple/Advanced · Undo · Live
                // =============================================================
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    HubTopBarCircleButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.ls_back),
                        onClick = onBack,
                    )

                    // Sleek Simple / Advanced Mode Segmented Pill
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = CircleShape,
                        modifier = Modifier.height(38.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(3.dp),
                        ) {
                            ModeSegmentPill(
                                label = stringResource(R.string.ls_simple),
                                selected = !advancedMode,
                                onClick = { setMode(false) },
                            )
                            ModeSegmentPill(
                                label = stringResource(R.string.ls_advanced),
                                selected = advancedMode,
                                onClick = { setMode(true) },
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (advancedMode && undoStack.isNotEmpty()) {
                            HubTopBarCircleButton(
                                icon = Icons.Rounded.Undo,
                                contentDescription = stringResource(R.string.ls_undo),
                                onClick = { performUndo() },
                            )
                        }

                        // Compact Live / Off Master Toggle Pill
                        Surface(
                            color = if (config.enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = CircleShape,
                            modifier = Modifier
                                .height(36.dp)
                                .clip(CircleShape)
                                .clickable {
                                    haptic(Haptic.CLICK)
                                    updateConfig(recordUndo = false) { it.copy(enabled = !it.enabled) }
                                },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (config.enabled) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                        ),
                                )
                                Text(
                                    text = if (config.enabled) stringResource(R.string.ls_live) else stringResource(R.string.ls_off),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (config.enabled) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                // =============================================================
                // 2. PINNED LIVE INTERACTIVE PREVIEW STAGE (Always Visible!)
                // =============================================================
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.42f)
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxWidth().weight(1f),
                    ) {
                        // Left: Interactive WYSIWYG Live Phone Canvas
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxHeight()
                                .aspectRatio(9f / 19.5f)
                                .border(
                                    width = 2.dp,
                                    color = if (config.enabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                    else MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(28.dp),
                                ),
                        ) {
                            LockStudioPreviewCanvas(
                                config = config,
                                wallpaper = wallpaperImg,
                                subjectCutout = subjectImg,
                                aodPreview = aodPreview,
                                notifPreview = notifPreview,
                                tiltX = effectiveTiltX,
                                tiltY = effectiveTiltY,
                                interactiveDrag = true,
                                onDragOffset = { nx, ny ->
                                    updateConfig { it.copy(offsetX = nx, offsetY = ny) }
                                },
                                onPinchScale = { ns ->
                                    updateConfig { it.copy(scale = ns) }
                                },
                                onDoubleTapReset = {
                                    haptic(Haptic.CLICK)
                                    updateConfig { it.copy(offsetX = 0f, offsetY = -0.14f) }
                                },
                                modifier = Modifier.fillMaxSize(),
                            )

                            // Top-right fullscreen expand button
                            Surface(
                                color = Color(0x8810131C),
                                shape = CircleShape,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        haptic(Haptic.CLICK)
                                        fullscreenPreview = true
                                    },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.OpenInFull,
                                        contentDescription = stringResource(R.string.ls_fullscreen_preview),
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }

                            if (!config.enabled) {
                                Surface(
                                    color = Color(0xB810131C),
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .padding(top = 8.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            haptic(Haptic.CLICK)
                                            updateConfig(recordUndo = false) { it.copy(enabled = true) }
                                        },
                                ) {
                                    Text(
                                        text = stringResource(R.string.ls_tap_to_enable),
                                        color = Color.White,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }

                        // Right: Compact Live Telemetry & Preview Controls Rail
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            // Active Style Summary Badge
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                ) {
                                    Text(
                                        text = if (config.presetName == "Custom") stringResource(R.string.ls_custom) else config.presetName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${LAYOUT_LABELS.getOrElse(config.layout) { "Clock" }} · ${MATERIAL_LABELS.getOrElse(config.material) { "Style" }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = stringResource(R.string.ls_drag_to_move_pinch_to),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            // Live Preview Environment Toggles (AOD, Notif, 3D Tilt)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                PreviewToolPill(
                                    icon = Icons.Rounded.DarkMode,
                                    label = "AOD",
                                    active = aodPreview,
                                    onClick = {
                                        haptic(Haptic.CLICK)
                                        aodPreview = !aodPreview
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                PreviewToolPill(
                                    icon = Icons.Rounded.Notifications,
                                    label = stringResource(R.string.ls_notif),
                                    active = notifPreview,
                                    onClick = {
                                        haptic(Haptic.CLICK)
                                        notifPreview = !notifPreview
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                PreviewToolPill(
                                    icon = Icons.Rounded.ScreenRotation,
                                    label = if (manualTiltMode) stringResource(R.string.ls_tilt) else stringResource(R.string.ls_gyro),
                                    active = manualTiltMode,
                                    onClick = {
                                        haptic(Haptic.CLICK)
                                        manualTiltMode = !manualTiltMode
                                        if (!manualTiltMode) {
                                            manualTiltX = 0f
                                            manualTiltY = 0f
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                PreviewToolPill(
                                    icon = Icons.Rounded.RestartAlt,
                                    label = stringResource(R.string.ls_center),
                                    active = false,
                                    onClick = {
                                        haptic(Haptic.CLICK)
                                        updateConfig { it.copy(offsetX = 0f, offsetY = -0.14f) }
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            // Wallpaper & Share Quick Row
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                PreviewToolPill(
                                    icon = Icons.Rounded.Wallpaper,
                                    label = stringResource(R.string.ls_wall),
                                    active = false,
                                    onClick = {
                                        haptic(Haptic.CLICK)
                                        showWallpaperDialog = true
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                PreviewToolPill(
                                    icon = Icons.Rounded.Share,
                                    label = stringResource(R.string.ls_share),
                                    active = false,
                                    onClick = {
                                        haptic(Haptic.CLICK)
                                        showShareDialog = true
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }

                    // Slim inline 3D Tilt Scrubber when manual tilt testing is toggled on
                    AnimatedVisibility(visible = manualTiltMode) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                        ) {
                            Text(
                                stringResource(R.string.ls_3d_tilt),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.width(48.dp),
                            )
                            Slider(
                                value = manualTiltX,
                                onValueChange = {
                                    manualTiltX = it
                                    manualTiltY = it * 0.45f
                                },
                                valueRange = -1f..1f,
                                modifier = Modifier.weight(1f).height(28.dp),
                            )
                        }
                    }
                }

                // =============================================================
                // 3. SCROLLABLE CONTROL SHEET (Simple Mode OR Advanced Mode)
                // =============================================================
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    tonalElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.58f),
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Subtle sheet grab handle
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp, bottom = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(36.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.outlineVariant),
                            )
                        }

                        // Seamless sync banner when user picked a new wallpaper in Wallpaper & Style
                        AnimatedVisibility(visible = wallpaperStaleBanner) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 4.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        wallpaperStaleBanner = false
                                        matchWallpaperColors()
                                        runOneTapAiCutout()
                                    },
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.ls_new_wallpaper_synced),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        )
                                        Text(
                                            text = stringResource(R.string.ls_tap_to_refresh_ai_depth),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f),
                                        )
                                    }
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.ls_dismiss),
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clickable {
                                                wallpaperStaleBanner = false
                                                LockStudioStore.clearDepthFiles(context)
                                                updateConfig { it.copy(depthEnabled = false) }
                                            },
                                    )
                                }
                            }
                        }

                        if (!advancedMode) {
                            // -------------------------------------------------
                            // SIMPLE MODE: Effortless Presets + 5 Essentials
                            // -------------------------------------------------
                            LazyColumn(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                item(key = "simple_presets") {
                                    PresetGalleryBlock(
                                        selectedCategory = selectedCategory,
                                        onSelectCategory = {
                                            haptic(Haptic.CLICK)
                                            selectedCategory = it
                                        },
                                        visiblePresets = visiblePresets,
                                        currentPresetName = config.presetName,
                                        wallpaperImg = wallpaperImg,
                                        onApplyPreset = { preset ->
                                            haptic(Haptic.CLICK)
                                            updateConfig {
                                                preset.copy(
                                                    enabled = true,
                                                    depthEnabled = it.depthEnabled,
                                                    depthScale = it.depthScale,
                                                    depthOffsetX = it.depthOffsetX,
                                                    depthOffsetY = it.depthOffsetY,
                                                    depthOpacity = it.depthOpacity,
                                                    depthFeatherPx = it.depthFeatherPx,
                                                    subjectCastShadow = it.subjectCastShadow,
                                                    parallaxStrength = it.parallaxStrength,
                                                )
                                            }
                                        },
                                    )
                                }

                                item(key = "simple_magic_bar") {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        FilledTonalButton(
                                            onClick = { matchWallpaperColors() },
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Icon(Icons.Rounded.AutoFixHigh, null, Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(stringResource(R.string.ls_match_colors), fontSize = 12.sp)
                                        }
                                        FilledTonalButton(
                                            onClick = { applyMagicRemix() },
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(stringResource(R.string.ls_magic_remix), fontSize = 12.sp)
                                        }
                                    }
                                }

                                item(key = "simple_quick_tune") {
                                    StudioSectionCard(title = stringResource(R.string.ls_quick_customize)) {
                                        StudioSlider(
                                            title = stringResource(R.string.ls_clock_size),
                                            hint = stringResource(R.string.ls_or_pinch_directly_on_preview),
                                            valueText = "${(config.scale * 100).toInt()}%",
                                            value = config.scale,
                                            range = 0.55f..1.80f,
                                            onReset = {
                                                haptic(Haptic.CLICK)
                                                updateConfig { it.copy(scale = 1.0f) }
                                            },
                                        ) { v -> updateConfig { it.copy(scale = v) } }

                                        ChipStrip(stringResource(R.string.ls_material_finish), MATERIAL_LABELS, config.material) { idx ->
                                            haptic(Haptic.CLICK)
                                            updateConfig { it.copy(material = idx, presetName = "Custom") }
                                        }

                                        ChipStrip(stringResource(R.string.ls_backdrop_art), BACKDROP_LABELS, config.backdropStyle) { idx ->
                                            haptic(Haptic.CLICK)
                                            updateConfig { it.copy(backdropStyle = idx) }
                                        }

                                        ChipStrip(stringResource(R.string.ls_ambient_fx), AMBIENT_LABELS, config.ambientEffect) { idx ->
                                            haptic(Haptic.CLICK)
                                            updateConfig { it.copy(ambientEffect = idx) }
                                        }

                                        ChipStrip(stringResource(R.string.ls_color), listOf(stringResource(R.string.ls_adaptive_monet), stringResource(R.string.ls_pure_white), stringResource(R.string.ls_custom)), config.colorMode) { idx ->
                                            haptic(Haptic.CLICK)
                                            updateConfig { it.copy(colorMode = idx) }
                                        }
                                        if (config.colorMode == LockStudioConst.COLOR_CUSTOM) {
                                            ColorSwatchRow(stringResource(R.string.ls_primary_color), config.primaryColor) { c ->
                                                updateConfig { it.copy(primaryColor = c) }
                                            }
                                            ColorSwatchRow(stringResource(R.string.ls_accent_glow), config.secondaryColor) { c ->
                                                updateConfig { it.copy(secondaryColor = c) }
                                            }
                                        }
                                    }
                                }

                                item(key = "simple_depth") {
                                    StudioSectionCard(title = stringResource(R.string.ls_3d_depth_effect)) {
                                        StudioSwitchRow(
                                            title = stringResource(R.string.ls_subject_over_clock),
                                            summary = if (subjectImg != null) stringResource(R.string.ls_depth_cutout_active_over_clock) else stringResource(R.string.ls_auto_cut_wallpaper_subject_with),
                                            checked = config.depthEnabled,
                                        ) { on ->
                                            if (on && subjectImg == null && !aiBusy) {
                                                runOneTapAiCutout()
                                            } else {
                                                updateConfig { it.copy(depthEnabled = on) }
                                            }
                                        }

                                        Button(
                                            enabled = !aiBusy,
                                            onClick = { runOneTapAiCutout() },
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            if (aiBusy) {
                                                CircularProgressIndicator(
                                                    strokeWidth = 2.dp,
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(stringResource(R.string.ls_cutting_out_subject), fontSize = 13.sp)
                                            } else {
                                                Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(18.dp))
                                                Spacer(Modifier.width(8.dp))
                                                Text(stringResource(R.string.ls_1_tap_ai_depth_cutout), fontSize = 13.sp)
                                            }
                                        }

                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                            FilledTonalButton(
                                                enabled = !aiBusy,
                                                onClick = { openBrushStudio() },
                                                modifier = Modifier.weight(1f),
                                            ) {
                                                Icon(Icons.Rounded.Brush, null, Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(if (subjectImg != null) stringResource(R.string.ls_refine_brush) else stringResource(R.string.ls_brush_studio), fontSize = 12.sp)
                                            }
                                            FilledTonalButton(
                                                enabled = !aiBusy,
                                                onClick = { photoForMaskPicker.launch(arrayOf("image/*")) },
                                                modifier = Modifier.weight(1f),
                                            ) {
                                                Icon(Icons.Rounded.Image, null, Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(stringResource(R.string.ls_pick_photo), fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }

                                item(key = "simple_basics") {
                                    StudioSectionCard(title = stringResource(R.string.ls_basics)) {
                                        StudioSwitchRow(
                                            title = stringResource(R.string.ls_show_date),
                                            summary = stringResource(R.string.ls_display_styled_date_strip_with),
                                            checked = config.showDate,
                                        ) { on -> updateConfig { it.copy(showDate = on) } }

                                        StudioSwitchRow(
                                            title = stringResource(R.string.ls_show_seconds),
                                            summary = stringResource(R.string.ls_live_seconds_counter_while_screen),
                                            checked = config.showSeconds,
                                        ) { on -> updateConfig { it.copy(showSeconds = on) } }

                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                            FilledTonalButton(
                                                onClick = { showImportDialog = true },
                                                modifier = Modifier.weight(1f),
                                            ) {
                                                Icon(Icons.Rounded.Download, null, Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(stringResource(R.string.ls_import_code), fontSize = 12.sp)
                                            }
                                            OutlinedButton(
                                                onClick = { setMode(true) },
                                                modifier = Modifier.weight(1f),
                                            ) {
                                                Icon(Icons.Rounded.Tune, null, Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(stringResource(R.string.ls_advanced), fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }

                                item(key = "simple_end_pad") { Spacer(Modifier.height(12.dp)) }
                            }
                        } else {
                            // -------------------------------------------------
                            // ADVANCED MODE: Pinned 6-Icon Dock + Guided Pro Tools
                            // -------------------------------------------------
                            val advTabs = listOf(
                                Triple(0, stringResource(R.string.ls_presets), Icons.Rounded.AutoAwesome),
                                Triple(1, stringResource(R.string.ls_type), Icons.Rounded.FontDownload),
                                Triple(2, stringResource(R.string.ls_finish), Icons.Rounded.Palette),
                                Triple(3, stringResource(R.string.ls_scene), Icons.Rounded.BlurOn),
                                Triple(4, stringResource(R.string.ls_depth), Icons.Rounded.Layers),
                                Triple(5, stringResource(R.string.ls_extras), Icons.Rounded.Tune),
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                            ) {
                                advTabs.forEach { (id, label, icon) ->
                                    val selected = activeTab == id
                                    Surface(
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable {
                                                haptic(Haptic.CLICK)
                                                activeTab = id
                                            },
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                            modifier = Modifier.padding(vertical = 7.dp, horizontal = 2.dp),
                                        ) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = label,
                                                tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Text(
                                                text = label,
                                                fontSize = 10.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                modifier = Modifier.padding(top = 2.dp),
                            )

                            LazyColumn(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                when (activeTab) {
                                    // TAB 0: PRESETS & RECIPES
                                    0 -> {
                                        item(key = "adv_presets") {
                                            PresetGalleryBlock(
                                                selectedCategory = selectedCategory,
                                                onSelectCategory = {
                                                    haptic(Haptic.CLICK)
                                                    selectedCategory = it
                                                },
                                                visiblePresets = visiblePresets,
                                                currentPresetName = config.presetName,
                                                wallpaperImg = wallpaperImg,
                                                onApplyPreset = { preset ->
                                                    haptic(Haptic.CLICK)
                                                    updateConfig {
                                                        preset.copy(
                                                            enabled = true,
                                                            depthEnabled = it.depthEnabled,
                                                            depthScale = it.depthScale,
                                                            depthOffsetX = it.depthOffsetX,
                                                            depthOffsetY = it.depthOffsetY,
                                                            depthOpacity = it.depthOpacity,
                                                            depthFeatherPx = it.depthFeatherPx,
                                                            subjectCastShadow = it.subjectCastShadow,
                                                            parallaxStrength = it.parallaxStrength,
                                                        )
                                                    }
                                                },
                                            )
                                        }
                                        item(key = "adv_share_import") {
                                            StudioSectionCard(title = stringResource(R.string.ls_magic_remix_0neclock_recipes)) {
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                                    FilledTonalButton(
                                                        onClick = { applyMagicRemix() },
                                                        modifier = Modifier.weight(1f),
                                                    ) {
                                                        Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(16.dp))
                                                        Spacer(Modifier.width(6.dp))
                                                        Text(stringResource(R.string.ls_magic_remix), fontSize = 12.sp)
                                                    }
                                                    FilledTonalButton(
                                                        onClick = { matchWallpaperColors() },
                                                        modifier = Modifier.weight(1f),
                                                    ) {
                                                        Icon(Icons.Rounded.AutoFixHigh, null, Modifier.size(16.dp))
                                                        Spacer(Modifier.width(6.dp))
                                                        Text(stringResource(R.string.ls_match_wall), fontSize = 12.sp)
                                                    }
                                                }
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                                    OutlinedButton(
                                                        onClick = { showShareDialog = true },
                                                        modifier = Modifier.weight(1f),
                                                    ) {
                                                        Icon(Icons.Rounded.Share, null, Modifier.size(16.dp))
                                                        Spacer(Modifier.width(6.dp))
                                                        Text(stringResource(R.string.ls_share_code), fontSize = 12.sp)
                                                    }
                                                    OutlinedButton(
                                                        onClick = { showImportDialog = true },
                                                        modifier = Modifier.weight(1f),
                                                    ) {
                                                        Icon(Icons.Rounded.Download, null, Modifier.size(16.dp))
                                                        Spacer(Modifier.width(6.dp))
                                                        Text(stringResource(R.string.ls_import_code), fontSize = 12.sp)
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // TAB 1: TYPOGRAPHY & GEOMETRY
                                    1 -> {
                                        item(key = "adv_type_layout") {
                                            StudioSectionCard(title = stringResource(R.string.ls_layout_font)) {
                                                ChipStrip(stringResource(R.string.ls_clock_layout), LAYOUT_LABELS, config.layout) { idx ->
                                                    haptic(Haptic.CLICK)
                                                    updateConfig { it.copy(layout = idx, presetName = "Custom") }
                                                }
                                                ChipStrip(stringResource(R.string.ls_font_family), FONT_LABELS, config.fontFamily) { idx ->
                                                    haptic(Haptic.CLICK)
                                                    updateConfig { it.copy(fontFamily = idx) }
                                                }
                                                ChipStrip(stringResource(R.string.ls_alignment), listOf(stringResource(R.string.ls_center), stringResource(R.string.ls_left), stringResource(R.string.ls_right)), config.alignment) { idx ->
                                                    haptic(Haptic.CLICK)
                                                    updateConfig { it.copy(alignment = idx) }
                                                }
                                                ChipStrip(stringResource(R.string.ls_time_format), listOf(stringResource(R.string.ls_system), "24h", "12h"), config.use24h) { idx ->
                                                    haptic(Haptic.CLICK)
                                                    updateConfig { it.copy(use24h = idx) }
                                                }
                                                StudioSwitchRow(stringResource(R.string.ls_show_seconds), stringResource(R.string.ls_live_seconds_on_active_lockscreen), config.showSeconds) { on ->
                                                    updateConfig { it.copy(showSeconds = on) }
                                                }
                                            }
                                        }

                                        item(key = "adv_type_geometry") {
                                            val isMultiLine = config.layout in listOf(
                                                LockStudioConst.LAYOUT_STACKED,
                                                LockStudioConst.LAYOUT_GIANT_BLEED,
                                                LockStudioConst.LAYOUT_DIAGONAL,
                                                LockStudioConst.LAYOUT_EDITORIAL,
                                                LockStudioConst.LAYOUT_VERTICAL,
                                                LockStudioConst.LAYOUT_WORD_CLOCK,
                                            )
                                            StudioSectionCard(title = stringResource(R.string.ls_precision_typography_tap_value_to)) {
                                                StudioSlider(
                                                    title = stringResource(R.string.ls_scale),
                                                    hint = stringResource(R.string.ls_overall_clock_size),
                                                    valueText = "${(config.scale * 100).toInt()}%",
                                                    value = config.scale,
                                                    range = 0.50f..2.0f,
                                                    onReset = { updateConfig { it.copy(scale = 1.0f) } },
                                                ) { v -> updateConfig { it.copy(scale = v) } }

                                                StudioSlider(
                                                    title = stringResource(R.string.ls_weight),
                                                    hint = stringResource(R.string.ls_digit_stroke_thickness_100_thin),
                                                    valueText = "${config.fontWeight}",
                                                    value = config.fontWeight.toFloat(),
                                                    range = 100f..900f,
                                                    onReset = { updateConfig { it.copy(fontWeight = 700) } },
                                                ) { v -> updateConfig { it.copy(fontWeight = (v / 50f).toInt() * 50) } }

                                                StudioSlider(
                                                    title = stringResource(R.string.ls_hour_weight),
                                                    hint = stringResource(R.string.ls_contrast_bold_hours_against_lighter),
                                                    valueText = if (config.hourWeight < 0) stringResource(R.string.ls_match) else "${config.hourWeight}",
                                                    value = if (config.hourWeight < 0) config.fontWeight.toFloat() else config.hourWeight.toFloat(),
                                                    range = 100f..900f,
                                                    onReset = { updateConfig { it.copy(hourWeight = -1) } },
                                                ) { v -> updateConfig { it.copy(hourWeight = (v / 50f).toInt() * 50) } }

                                                StudioSlider(
                                                    title = stringResource(R.string.ls_stretch_x),
                                                    hint = stringResource(R.string.ls_condense_or_widen_glyph_width),
                                                    valueText = "${(config.stretchX * 100).toInt()}%",
                                                    value = config.stretchX,
                                                    range = 0.65f..1.45f,
                                                    onReset = { updateConfig { it.copy(stretchX = 1.0f) } },
                                                ) { v -> updateConfig { it.copy(stretchX = v) } }

                                                StudioSlider(
                                                    title = stringResource(R.string.ls_slant),
                                                    hint = stringResource(R.string.ls_italicize_digits_left_or_right),
                                                    valueText = "${config.slantDeg.toInt()}°",
                                                    value = config.slantDeg,
                                                    range = -18f..18f,
                                                    onReset = { updateConfig { it.copy(slantDeg = 0f) } },
                                                ) { v -> updateConfig { it.copy(slantDeg = v) } }

                                                StudioSlider(
                                                    title = stringResource(R.string.ls_rotation),
                                                    hint = stringResource(R.string.ls_tilt_entire_clock_angle),
                                                    valueText = "${config.rotationDeg.toInt()}°",
                                                    value = config.rotationDeg,
                                                    range = -30f..30f,
                                                    onReset = { updateConfig { it.copy(rotationDeg = 0f) } },
                                                ) { v -> updateConfig { it.copy(rotationDeg = v) } }

                                                StudioSlider(
                                                    title = stringResource(R.string.ls_letter_spacing),
                                                    hint = stringResource(R.string.ls_horizontal_tracking_between_characters),
                                                    valueText = "${config.letterSpacing.toInt()}",
                                                    value = config.letterSpacing,
                                                    range = -6f..22f,
                                                    onReset = { updateConfig { it.copy(letterSpacing = 0f) } },
                                                ) { v -> updateConfig { it.copy(letterSpacing = v) } }

                                                if (isMultiLine) {
                                                    StudioSlider(
                                                        title = stringResource(R.string.ls_line_tightness),
                                                        hint = stringResource(R.string.ls_vertical_spacing_between_stacked_rows),
                                                        valueText = "${(config.lineHeightScale * 100).toInt()}%",
                                                        value = config.lineHeightScale,
                                                        range = 0.72f..1.20f,
                                                        onReset = { updateConfig { it.copy(lineHeightScale = 0.86f) } },
                                                    ) { v -> updateConfig { it.copy(lineHeightScale = v) } }
                                                }
                                            }
                                        }
                                    }

                                    // TAB 2: AGSL FINISH, COLOR & LIGHTING
                                    2 -> {
                                        item(key = "adv_finish_mat") {
                                            StudioSectionCard(title = stringResource(R.string.ls_agsl_material_shader)) {
                                                ChipStrip(stringResource(R.string.ls_surface_material), MATERIAL_LABELS, config.material) { idx ->
                                                    haptic(Haptic.CLICK)
                                                    updateConfig { it.copy(material = idx, presetName = "Custom") }
                                                }
                                                Text(
                                                    text = materialHint(config.material),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                                ChipStrip(stringResource(R.string.ls_color_mode), listOf(stringResource(R.string.ls_adaptive_monet), stringResource(R.string.ls_pure_white), stringResource(R.string.ls_custom)), config.colorMode) { idx ->
                                                    haptic(Haptic.CLICK)
                                                    updateConfig { it.copy(colorMode = idx) }
                                                }
                                                if (config.colorMode == LockStudioConst.COLOR_CUSTOM) {
                                                    ColorSwatchRow(stringResource(R.string.ls_primary_color), config.primaryColor) { c ->
                                                        updateConfig { it.copy(primaryColor = c) }
                                                    }
                                                    ColorSwatchRow(stringResource(R.string.ls_accent_glow_color), config.secondaryColor) { c ->
                                                        updateConfig { it.copy(secondaryColor = c) }
                                                    }
                                                }
                                                FilledTonalButton(
                                                    onClick = { matchWallpaperColors() },
                                                    modifier = Modifier.fillMaxWidth(),
                                                ) {
                                                    Icon(Icons.Rounded.AutoFixHigh, null, Modifier.size(16.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(stringResource(R.string.ls_auto_extract_colors_from_wallpaper), fontSize = 12.sp)
                                                }
                                            }
                                        }

                                        item(key = "adv_finish_lighting") {
                                            StudioSectionCard(title = stringResource(R.string.ls_lighting_stroke_aod)) {
                                                StudioSlider(
                                                    title = stringResource(R.string.ls_opacity),
                                                    hint = stringResource(R.string.ls_transparency_over_wallpaper),
                                                    valueText = "${(config.opacity * 100).toInt()}%",
                                                    value = config.opacity,
                                                    range = 0.25f..1.0f,
                                                    onReset = { updateConfig { it.copy(opacity = 0.96f) } },
                                                ) { v -> updateConfig { it.copy(opacity = v) } }

                                                if (config.material == LockStudioConst.MATERIAL_HOLLOW ||
                                                    config.material == LockStudioConst.MATERIAL_DUOTONE
                                                ) {
                                                    StudioSlider(
                                                        title = stringResource(R.string.ls_outline_width),
                                                        hint = stringResource(R.string.ls_border_thickness_for_hollow_duotone),
                                                        valueText = "${config.strokeWidth.toInt()} dp",
                                                        value = config.strokeWidth,
                                                        range = 1.5f..10f,
                                                        onReset = { updateConfig { it.copy(strokeWidth = 3.5f) } },
                                                    ) { v -> updateConfig { it.copy(strokeWidth = v) } }
                                                }

                                                StudioSlider(
                                                    title = if (config.material == LockStudioConst.MATERIAL_NEON) stringResource(R.string.ls_neon_glow_radius) else stringResource(R.string.ls_drop_shadow_radius),
                                                    hint = stringResource(R.string.ls_soft_separation_from_bright_wallpapers),
                                                    valueText = "${config.shadowRadius.toInt()}",
                                                    value = config.shadowRadius,
                                                    range = 0f..32f,
                                                    onReset = { updateConfig { it.copy(shadowRadius = 12f) } },
                                                ) { v -> updateConfig { it.copy(shadowRadius = v) } }

                                                if (config.material != LockStudioConst.MATERIAL_NEON) {
                                                    StudioSlider(
                                                        title = stringResource(R.string.ls_shadow_strength),
                                                        hint = stringResource(R.string.ls_intensity_of_backdrop_drop_shadow),
                                                        valueText = "${(config.shadowOpacity * 100).toInt()}%",
                                                        value = config.shadowOpacity,
                                                        range = 0f..0.9f,
                                                        onReset = { updateConfig { it.copy(shadowOpacity = 0.36f) } },
                                                    ) { v -> updateConfig { it.copy(shadowOpacity = v) } }
                                                }

                                                StudioSwitchRow(
                                                    title = stringResource(R.string.ls_aod_outline_morph),
                                                    summary = stringResource(R.string.ls_morphs_into_thin_anti_burn),
                                                    checked = config.aodOutlineMorph,
                                                ) { on -> updateConfig { it.copy(aodOutlineMorph = on) } }
                                            }
                                        }
                                    }

                                    // TAB 3: SCENE ART (BACKDROP FILTERS + LIVE ATMOSPHERIC FX)
                                    3 -> {
                                        item(key = "adv_scene_backdrop") {
                                            StudioSectionCard(title = stringResource(R.string.ls_editorial_backdrop_art)) {
                                                ChipStrip(stringResource(R.string.ls_backdrop_style), BACKDROP_LABELS, config.backdropStyle) { idx ->
                                                    haptic(Haptic.CLICK)
                                                    updateConfig { it.copy(backdropStyle = idx) }
                                                }
                                                Text(
                                                    text = backdropHint(config.backdropStyle),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                                StudioSlider(
                                                    title = stringResource(R.string.ls_backdrop_bokeh_blur),
                                                    hint = stringResource(R.string.ls_blur_background_behind_clock_depth),
                                                    valueText = "${config.bgBlur.toInt()}",
                                                    value = config.bgBlur,
                                                    range = 0f..22f,
                                                    onReset = { updateConfig { it.copy(bgBlur = 0f) } },
                                                ) { v -> updateConfig { it.copy(bgBlur = v) } }

                                                StudioSlider(
                                                    title = stringResource(R.string.ls_backdrop_dim),
                                                    hint = stringResource(R.string.ls_darken_wallpaper_for_crisp_clock),
                                                    valueText = "${(config.bgDim * 100).toInt()}%",
                                                    value = config.bgDim,
                                                    range = 0f..0.60f,
                                                    onReset = { updateConfig { it.copy(bgDim = 0f) } },
                                                ) { v -> updateConfig { it.copy(bgDim = v) } }
                                            }
                                        }
                                        item(key = "adv_scene_ambient") {
                                            StudioSectionCard(title = stringResource(R.string.ls_live_atmospheric_fx_120fps_0)) {
                                                ChipStrip(stringResource(R.string.ls_ambient_effect), AMBIENT_LABELS, config.ambientEffect) { idx ->
                                                    haptic(Haptic.CLICK)
                                                    updateConfig { it.copy(ambientEffect = idx) }
                                                }
                                                Text(
                                                    text = ambientHint(config.ambientEffect),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }

                                    // TAB 4: GUIDED 3-STEP DEPTH & 3D PARALLAX
                                    4 -> {
                                        item(key = "adv_depth_step1") {
                                            StudioSectionCard(title = stringResource(R.string.ls_step_1_subject_cutout)) {
                                                StudioSwitchRow(
                                                    title = stringResource(R.string.ls_enable_depth_layer),
                                                    summary = if (subjectImg != null) stringResource(R.string.ls_foreground_subject_active_over_clock) else stringResource(R.string.ls_generate_or_import_a_cutout),
                                                    checked = config.depthEnabled,
                                                ) { on ->
                                                    if (on && subjectImg == null && !aiBusy) {
                                                        runOneTapAiCutout()
                                                    } else {
                                                        updateConfig { it.copy(depthEnabled = on) }
                                                    }
                                                }

                                                Button(
                                                    enabled = !aiBusy,
                                                    onClick = { runOneTapAiCutout() },
                                                    modifier = Modifier.fillMaxWidth(),
                                                ) {
                                                    if (aiBusy) {
                                                        CircularProgressIndicator(
                                                            strokeWidth = 2.dp,
                                                            color = MaterialTheme.colorScheme.onPrimary,
                                                            modifier = Modifier.size(16.dp),
                                                        )
                                                        Spacer(Modifier.width(8.dp))
                                                        Text(stringResource(R.string.ls_segmenting_wallpaper), fontSize = 13.sp)
                                                    } else {
                                                        Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(18.dp))
                                                        Spacer(Modifier.width(8.dp))
                                                        Text(stringResource(R.string.ls_1_tap_ai_cutout_current), fontSize = 13.sp)
                                                    }
                                                }

                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                                    FilledTonalButton(
                                                        enabled = !aiBusy,
                                                        onClick = { openBrushStudio() },
                                                        modifier = Modifier.weight(1f),
                                                    ) {
                                                        Icon(Icons.Rounded.Brush, null, Modifier.size(16.dp))
                                                        Spacer(Modifier.width(6.dp))
                                                        Text(if (subjectImg != null) stringResource(R.string.ls_refine_brush) else stringResource(R.string.ls_brush_studio), fontSize = 12.sp)
                                                    }
                                                    FilledTonalButton(
                                                        enabled = !aiBusy,
                                                        onClick = { photoForMaskPicker.launch(arrayOf("image/*")) },
                                                        modifier = Modifier.weight(1f),
                                                    ) {
                                                        Icon(Icons.Rounded.Image, null, Modifier.size(16.dp))
                                                        Spacer(Modifier.width(6.dp))
                                                        Text(stringResource(R.string.ls_ai_pick_photo), fontSize = 12.sp)
                                                    }
                                                }

                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                                    OutlinedButton(
                                                        enabled = !aiBusy,
                                                        onClick = { pngCutoutPicker.launch(arrayOf("image/png")) },
                                                        modifier = Modifier.weight(1f),
                                                    ) {
                                                        Icon(Icons.Rounded.Layers, null, Modifier.size(16.dp))
                                                        Spacer(Modifier.width(6.dp))
                                                        Text(stringResource(R.string.ls_import_png_cutout), fontSize = 12.sp)
                                                    }
                                                    if (subjectImg != null) {
                                                        OutlinedButton(
                                                            enabled = !aiBusy,
                                                            onClick = {
                                                                LockStudioStore.clearDepthFiles(context)
                                                                reloadTick++
                                                                updateConfig { it.copy(depthEnabled = false) }
                                                            },
                                                        ) {
                                                            Icon(Icons.Rounded.DeleteOutline, null, Modifier.size(18.dp))
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        item(key = "adv_depth_step2") {
                                            StudioSectionCard(title = stringResource(R.string.ls_step_2_3d_parallax_atmosphere)) {
                                                StudioSlider(
                                                    title = stringResource(R.string.ls_3d_gyro_parallax),
                                                    hint = stringResource(R.string.ls_how_much_subject_clock_shift),
                                                    valueText = "${(config.parallaxStrength * 100).toInt()}%",
                                                    value = config.parallaxStrength,
                                                    range = 0f..1.0f,
                                                    onReset = { updateConfig { it.copy(parallaxStrength = 0.45f) } },
                                                ) { v -> updateConfig { it.copy(parallaxStrength = v) } }

                                                StudioSlider(
                                                    title = stringResource(R.string.ls_subject_cast_shadow),
                                                    hint = stringResource(R.string.ls_soft_ambient_shadow_dropped_by),
                                                    valueText = "${(config.subjectCastShadow * 100).toInt()}%",
                                                    value = config.subjectCastShadow,
                                                    range = 0f..1.0f,
                                                    onReset = { updateConfig { it.copy(subjectCastShadow = 0.45f) } },
                                                ) { v -> updateConfig { it.copy(subjectCastShadow = v) } }

                                                StudioSlider(
                                                    title = stringResource(R.string.ls_edge_feather),
                                                    hint = stringResource(R.string.ls_soften_cutout_silhouette_edges),
                                                    valueText = "${config.depthFeatherPx.toInt()} px",
                                                    value = config.depthFeatherPx,
                                                    range = 0f..12f,
                                                    onReset = { updateConfig { it.copy(depthFeatherPx = 2f) } },
                                                ) { v -> updateConfig { it.copy(depthFeatherPx = v) } }

                                                StudioSlider(
                                                    title = stringResource(R.string.ls_backdrop_bokeh),
                                                    hint = stringResource(R.string.ls_blur_background_behind_clock_subject),
                                                    valueText = "${config.bgBlur.toInt()}",
                                                    value = config.bgBlur,
                                                    range = 0f..22f,
                                                    onReset = { updateConfig { it.copy(bgBlur = 0f) } },
                                                ) { v -> updateConfig { it.copy(bgBlur = v) } }

                                                StudioSlider(
                                                    title = stringResource(R.string.ls_backdrop_dim),
                                                    hint = stringResource(R.string.ls_darken_wallpaper_for_better_clock),
                                                    valueText = "${(config.bgDim * 100).toInt()}%",
                                                    value = config.bgDim,
                                                    range = 0f..0.60f,
                                                    onReset = { updateConfig { it.copy(bgDim = 0f) } },
                                                ) { v -> updateConfig { it.copy(bgDim = v) } }
                                            }
                                        }

                                        item(key = "adv_depth_step3") {
                                            StudioSectionCard(title = stringResource(R.string.ls_step_3_cutout_alignment_notifications)) {
                                                if (subjectImg != null || config.depthEnabled) {
                                                    StudioSlider(
                                                        title = stringResource(R.string.ls_subject_scale),
                                                        hint = stringResource(R.string.ls_fine_match_foreground_cutout_to),
                                                        valueText = "${(config.depthScale * 100).toInt()}%",
                                                        value = config.depthScale,
                                                        range = 0.85f..1.25f,
                                                        onReset = { updateConfig { it.copy(depthScale = 1.0f) } },
                                                    ) { v -> updateConfig { it.copy(depthScale = v) } }

                                                    StudioSlider(
                                                        title = stringResource(R.string.ls_subject_x_offset),
                                                        hint = stringResource(R.string.ls_horizontal_cutout_nudge),
                                                        valueText = "${(config.depthOffsetX * 100).toInt()}%",
                                                        value = config.depthOffsetX,
                                                        range = -0.20f..0.20f,
                                                        onReset = { updateConfig { it.copy(depthOffsetX = 0f) } },
                                                    ) { v -> updateConfig { it.copy(depthOffsetX = v) } }

                                                    StudioSlider(
                                                        title = stringResource(R.string.ls_subject_y_offset),
                                                        hint = stringResource(R.string.ls_vertical_cutout_nudge),
                                                        valueText = "${(config.depthOffsetY * 100).toInt()}%",
                                                        value = config.depthOffsetY,
                                                        range = -0.20f..0.20f,
                                                        onReset = { updateConfig { it.copy(depthOffsetY = 0f) } },
                                                    ) { v -> updateConfig { it.copy(depthOffsetY = v) } }

                                                    StudioSlider(
                                                        title = stringResource(R.string.ls_subject_opacity),
                                                        hint = stringResource(R.string.ls_blend_cutout_seamlessly),
                                                        valueText = "${(config.depthOpacity * 100).toInt()}%",
                                                        value = config.depthOpacity,
                                                        range = 0.35f..1.0f,
                                                        onReset = { updateConfig { it.copy(depthOpacity = 1.0f) } },
                                                    ) { v -> updateConfig { it.copy(depthOpacity = v) } }
                                                }

                                                ChipStrip(
                                                    stringResource(R.string.ls_when_notifications_arrive),
                                                    listOf(stringResource(R.string.ls_fade_compact), stringResource(R.string.ls_fade_depth), stringResource(R.string.ls_keep_depth)),
                                                    config.notifBehavior,
                                                ) { idx ->
                                                    haptic(Haptic.CLICK)
                                                    updateConfig { it.copy(notifBehavior = idx) }
                                                }
                                                Text(
                                                    text = notifBehaviorHint(config.notifBehavior),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }

                                    // TAB 4: DATE, TAGLINE & MAINTENANCE
                                    else -> {
                                        item(key = "adv_extras_date") {
                                            StudioSectionCard(title = stringResource(R.string.ls_date_signature)) {
                                                StudioSwitchRow(stringResource(R.string.ls_show_date_strip), stringResource(R.string.ls_integrated_custom_styled_date_on), config.showDate) { on ->
                                                    updateConfig { it.copy(showDate = on) }
                                                }
                                                if (config.showDate) {
                                                    ChipStrip(stringResource(R.string.ls_date_position), listOf(stringResource(R.string.ls_above), stringResource(R.string.ls_below), stringResource(R.string.ls_editorial_rule)), config.datePosition) { idx ->
                                                        haptic(Haptic.CLICK)
                                                        updateConfig { it.copy(datePosition = idx) }
                                                    }
                                                    ChipStrip(stringResource(R.string.ls_date_format), listOf("Thu, Dec 17", "EDITORIAL", "17.12.2026", "12/17 (Thu)"), config.dateFormat) { idx ->
                                                        haptic(Haptic.CLICK)
                                                        updateConfig { it.copy(dateFormat = idx) }
                                                    }
                                                }
                                                OutlinedTextField(
                                                    value = config.tagline,
                                                    onValueChange = { txt -> updateConfig { it.copy(tagline = txt.take(48)) } },
                                                    label = { Text(stringResource(R.string.ls_signature_tagline_optional)) },
                                                    placeholder = { Text(stringResource(R.string.ls_e_g_0ne_edition_poco)) },
                                                    singleLine = true,
                                                    modifier = Modifier.fillMaxWidth(),
                                                )
                                            }
                                        }
                                        item(key = "adv_extras_reset") {
                                            StudioSectionCard(title = stringResource(R.string.ls_reset)) {
                                                OutlinedButton(
                                                    onClick = {
                                                        haptic(Haptic.CLICK)
                                                        updateConfig { LockStudioConfig(enabled = it.enabled) }
                                                        Toast.makeText(context, context.getString(R.string.ls_clock_settings_reset), Toast.LENGTH_SHORT).show()
                                                    },
                                                    modifier = Modifier.fillMaxWidth(),
                                                ) {
                                                    Icon(Icons.Rounded.Refresh, null, Modifier.size(16.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(stringResource(R.string.ls_reset_clock_to_default))
                                                }
                                            }
                                        }
                                    }
                                }

                                item(key = "adv_end_pad") { Spacer(Modifier.height(12.dp)) }
                            }
                        }
                    }
                }
            }
        }

        // =====================================================================
        // 4. FULLSCREEN LIVE PREVIEW INSPECTION OVERLAY
        // =====================================================================
        BackHandler(enabled = fullscreenPreview) {
            fullscreenPreview = false
        }
        if (fullscreenPreview) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xF007090F))
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column {
                            Text(
                                text = if (config.presetName == "Custom") stringResource(R.string.ls_custom) else config.presetName,
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = stringResource(R.string.ls_drag_clock_to_position_double),
                                color = Color.White.copy(alpha = 0.7f),
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                        Surface(
                            color = Color.White.copy(alpha = 0.16f),
                            shape = CircleShape,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .clickable {
                                    haptic(Haptic.CLICK)
                                    fullscreenPreview = false
                                },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Close, stringResource(R.string.ls_close_preview), tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(9f / 19.5f)
                            .border(2.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(32.dp)),
                    ) {
                        LockStudioPreviewCanvas(
                            config = config,
                            wallpaper = wallpaperImg,
                            subjectCutout = subjectImg,
                            aodPreview = aodPreview,
                            notifPreview = notifPreview,
                            tiltX = effectiveTiltX,
                            tiltY = effectiveTiltY,
                            interactiveDrag = true,
                            onDragOffset = { nx, ny -> updateConfig { it.copy(offsetX = nx, offsetY = ny) } },
                            onPinchScale = { ns -> updateConfig { it.copy(scale = ns) } },
                            onDoubleTapReset = {
                                haptic(Haptic.CLICK)
                                updateConfig { it.copy(offsetX = 0f, offsetY = -0.14f) }
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                    ) {
                        FilterChip(
                            selected = aodPreview,
                            onClick = { aodPreview = !aodPreview },
                            label = { Text(stringResource(R.string.ls_aod)) },
                            leadingIcon = { Icon(Icons.Rounded.DarkMode, null, Modifier.size(16.dp)) },
                        )
                        FilterChip(
                            selected = notifPreview,
                            onClick = { notifPreview = !notifPreview },
                            label = { Text(stringResource(R.string.ls_notif)) },
                            leadingIcon = { Icon(Icons.Rounded.Notifications, null, Modifier.size(16.dp)) },
                        )
                        FilterChip(
                            selected = manualTiltMode,
                            onClick = {
                                manualTiltMode = !manualTiltMode
                                if (!manualTiltMode) { manualTiltX = 0f; manualTiltY = 0f }
                            },
                            label = { Text(if (manualTiltMode) stringResource(R.string.ls_manual_tilt) else stringResource(R.string.ls_live_gyro)) },
                            leadingIcon = { Icon(Icons.Rounded.ScreenRotation, null, Modifier.size(16.dp)) },
                        )
                        FilterChip(
                            selected = config.enabled,
                            onClick = { updateConfig(recordUndo = false) { it.copy(enabled = !it.enabled) } },
                            label = { Text(if (config.enabled) stringResource(R.string.ls_applied_live) else stringResource(R.string.ls_apply_now)) },
                            leadingIcon = { Icon(Icons.Rounded.Check, null, Modifier.size(16.dp)) },
                        )
                    }

                    if (manualTiltMode) {
                        Slider(
                            value = manualTiltX,
                            onValueChange = {
                                manualTiltX = it
                                manualTiltY = it * 0.45f
                            },
                            valueRange = -1f..1f,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeSegmentPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        shape = CircleShape,
        modifier = Modifier
            .fillMaxHeight()
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PreviewToolPill(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = if (active) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                color = if (active) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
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
    visiblePresets: List<org.zeroone.hub.data.LockStudioPreset>,
    currentPresetName: String,
    wallpaperImg: ImageBitmap?,
    onApplyPreset: (LockStudioConfig) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                stringResource(R.string.ls_clock_presets),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                stringResource(R.string.ls_styles, visiblePresets.size),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        ) {
            LOCK_STUDIO_PRESET_CATEGORIES.forEach { cat ->
                val count = if (cat == "All") LOCK_STUDIO_PRESET_CATALOG.size else {
                    LOCK_STUDIO_PRESET_CATALOG.count { it.category == cat }
                }
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { onSelectCategory(cat) },
                    label = { Text("${presetCategoryLabel(cat)} ($count)", fontSize = 11.sp) },
                )
            }
        }
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(visiblePresets, key = { it.config.presetName }) { item ->
                val preset = item.config
                val selected = currentPresetName == preset.presetName
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(96.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.surfaceContainer
                        )
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(18.dp),
                        )
                        .clickable { onApplyPreset(preset) }
                        .padding(6.dp),
                ) {
                    LockStudioPreviewCanvas(
                        config = preset,
                        wallpaper = wallpaperImg,
                        subjectCutout = null,
                        aodPreview = false,
                        notifPreview = false,
                        tiltX = 0.25f,
                        tiltY = 0.1f,
                        interactiveDrag = false,
                        modifier = Modifier.fillMaxWidth().aspectRatio(9f / 16f),
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(
                        preset.presetName,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioSectionCard(
    title: String? = null,
    content: @Composable () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(14.dp),
        ) {
            if (!title.isNullOrBlank()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            content()
        }
    }
}

@Composable
private fun ChipStrip(
    title: String,
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        ) {
            labels.forEachIndexed { idx, label ->
                FilterChip(
                    selected = idx == selectedIndex,
                    onClick = { onSelect(idx) },
                    label = { Text(label, fontSize = 12.sp) },
                )
            }
        }
    }
}

@Composable
private fun StudioSlider(
    title: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    hint: String? = null,
    onReset: (() -> Unit)? = null,
    onChange: (Float) -> Unit,
) {
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                if (!hint.isNullOrBlank()) {
                    Text(
                        text = hint,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = CircleShape,
                modifier = Modifier
                    .clip(CircleShape)
                    .then(if (onReset != null) Modifier.clickable(onClick = onReset) else Modifier),
            ) {
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                )
            }
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
        )
    }
}

@Composable
private fun StudioSwitchRow(
    title: String,
    summary: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(10.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ColorSwatchRow(
    title: String,
    selectedArgb: Int,
    onSelect: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        ) {
            STUDIO_SWATCHES.forEach { argb ->
                val isSelected = argb == selectedArgb
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(
                            width = if (isSelected) 3.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            shape = CircleShape,
                        )
                        .clickable { onSelect(argb) },
                )
            }
        }
    }
}
