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

private val LAYOUT_LABELS = listOf(
    "Stacked",
    "Horizontal",
    "Giant Bleed",
    "Diagonal",
    "Editorial",
    "Asymmetric",
    "Vertical",
    "Glass Pill",
    "Split Bar",
    "Analog",
    "Dot Matrix",
    "Word",
    "Magazine",
    "Orbit",
)

private val FONT_LABELS = listOf(
    "Sans",
    "Serif",
    "Condensed",
    "Mono",
    "Geometric",
    "Slab",
    "Script",
)

private val MATERIAL_LABELS = listOf(
    "Solid",
    "Liquid Glass",
    "Gyro Metal",
    "Prism Foil",
    "Hollow",
    "Neon Glow",
    "Duotone",
    "Gradient",
    "Mercury",
    "Aurora",
    "Frosted",
)

private val BACKDROP_LABELS = listOf(
    "Original",
    "Color-Pop B&W",
    "Cinema",
    "Poster",
    "Matte Frame",
)

private val AMBIENT_LABELS = listOf(
    "Off",
    "Bokeh",
    "Starlight",
    "Aurora",
    "Rain",
)

private fun materialHint(material: Int): String = when (material) {
    LockStudioConst.MATERIAL_LIQUID_GLASS -> "Crystalline frosted glass with live gyro specular rim"
    LockStudioConst.MATERIAL_GYRO_METALLIC -> "Brushed titanium/gold foil reflecting phone tilt"
    LockStudioConst.MATERIAL_IRIDESCENT -> "Optical thin-film rainbow prism driven by gyro"
    LockStudioConst.MATERIAL_HOLLOW -> "Crisp outline-only numerals with customizable stroke"
    LockStudioConst.MATERIAL_NEON -> "Bright white core with vivid outer neon aura"
    LockStudioConst.MATERIAL_DUOTONE -> "Solid hours paired with hollow accent minutes"
    LockStudioConst.MATERIAL_GRADIENT -> "Smooth two-tone diagonal gradient blend"
    LockStudioConst.MATERIAL_LIQUID_CHROME -> "Mirror-polished undulating liquid mercury horizon"
    LockStudioConst.MATERIAL_AURORA_SILK -> "Live animated northern-lights silk inside numerals"
    LockStudioConst.MATERIAL_FROSTED_GLASS -> "Milky VisionOS/HyperOS frosted acrylic bevel"
    else -> "Clean, sharp solid typography"
}

private fun backdropHint(style: Int): String = when (style) {
    LockStudioConst.BACKDROP_COLOR_POP_BW -> "Leica B&W background while your AI Depth subject stays in full vivid color!"
    LockStudioConst.BACKDROP_CINEMA -> "Warm cinema teal-and-amber film color grade with soft vignette."
    LockStudioConst.BACKDROP_POSTER -> "Bold editorial duotone poster tinted with your clock accent."
    LockStudioConst.BACKDROP_MATTE_FRAME -> "HyperOS Magazine gallery mat frame with crisp inner photo card."
    else -> "Unmodified original lockscreen wallpaper."
}

private fun ambientHint(effect: Int): String = when (effect) {
    LockStudioConst.AMBIENT_BOKEH -> "Dreamy floating depth-of-field light orbs reacting to phone tilt."
    LockStudioConst.AMBIENT_STARLIGHT -> "Gentle twinkling micro-sparks rising behind the clock."
    LockStudioConst.AMBIENT_AURORA -> "Flowing silky northern-lights waves gliding behind the subject."
    LockStudioConst.AMBIENT_RAIN -> "Subtle diagonal atmospheric rain-light streaks (auto-paused on AOD)."
    else -> "No atmospheric particle overlay."
}

private fun notifBehaviorHint(behavior: Int): String = when (behavior) {
    LockStudioConst.NOTIF_FADE_AND_COMPACT -> "Clock shrinks smoothly to the top header so notifications sit cleanly below."
    LockStudioConst.NOTIF_FADE_DEPTH_ONLY -> "Subject cutout fades out while the clock keeps its size and spacing."
    else -> "Depth cutout stays visible; notifications avoid colliding with the clock."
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
                Toast.makeText(context, "Depth cutout imported", Toast.LENGTH_SHORT).show()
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
                Toast.makeText(context, "Lockscreen wallpaper updated · Ready to style", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Could not apply selected wallpaper", Toast.LENGTH_SHORT).show()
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
                Toast.makeText(context, "Home & Lock wallpaper updated", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Could not apply selected wallpaper", Toast.LENGTH_SHORT).show()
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
                Toast.makeText(context, "Could not load selected image", Toast.LENGTH_SHORT).show()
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
                            "AI Cutout applied (${res.elapsedMs} ms)",
                            Toast.LENGTH_SHORT,
                        ).show()
                    } else {
                        Toast.makeText(context, "Failed to save AI cutout", Toast.LENGTH_SHORT).show()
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
            Toast.makeText(context, "Set or pick a wallpaper first", Toast.LENGTH_SHORT).show()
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
            Toast.makeText(context, "Matched palette from wallpaper", Toast.LENGTH_SHORT).show()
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
                        Toast.makeText(context, "Depth cutout saved", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Failed to save depth cutout", Toast.LENGTH_SHORT).show()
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
            title = { Text("Share Lock Studio Preset") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Copy this 0neClock code and share it with friends. Anyone on ZeroOne OS can paste it in Import.",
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
                    Toast.makeText(context, "Preset code copied", Toast.LENGTH_SHORT).show()
                    showShareDialog = false
                }) {
                    Icon(Icons.Rounded.ContentCopy, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy code")
                }
            },
            dismissButton = {
                TextButton(onClick = { showShareDialog = false }) { Text("Close") }
            },
        )
    }

    // Seamless In-Studio Wallpaper Picker Dialog
    if (showWallpaperDialog) {
        AlertDialog(
            onDismissRequest = { showWallpaperDialog = false },
            title = { Text("Change Lockscreen Wallpaper") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Pick a photo directly to stay in Lock Studio with instant live preview, or browse Wallpaper & Style (changes sync automatically when you return).",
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
                        Text("Pick Photo · Lockscreen Only")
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
                        Text("Pick Photo · Home & Lockscreen")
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
                        Text("Browse Wallpaper & Style")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showWallpaperDialog = false }) { Text("Close") }
            },
        )
    }

    // Import Preset Dialog
    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Import 0neClock Preset") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Paste a 0NE1:... code or raw JSON preset:",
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
                        Toast.makeText(context, "Imported \"${parsed.presetName}\"", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Invalid preset code", Toast.LENGTH_SHORT).show()
                    }
                }) {
                    Text("Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("Cancel") }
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
                        contentDescription = "Back",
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
                                label = "Simple",
                                selected = !advancedMode,
                                onClick = { setMode(false) },
                            )
                            ModeSegmentPill(
                                label = "Advanced",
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
                                contentDescription = "Undo",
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
                                    text = if (config.enabled) "Live" else "Off",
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
                                        contentDescription = "Fullscreen preview",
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
                                        text = "Tap to Enable",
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
                                        text = config.presetName,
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
                                        text = "Drag to move · Pinch to resize",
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
                                    label = "Notif",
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
                                    label = if (manualTiltMode) "Tilt" else "Gyro",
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
                                    label = "Center",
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
                                    label = "Wall",
                                    active = false,
                                    onClick = {
                                        haptic(Haptic.CLICK)
                                        showWallpaperDialog = true
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                PreviewToolPill(
                                    icon = Icons.Rounded.Share,
                                    label = "Share",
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
                                "3D Tilt",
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
                                            text = "New wallpaper synced",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        )
                                        Text(
                                            text = "Tap to refresh AI Depth & Match Colors",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f),
                                        )
                                    }
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "Dismiss",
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
                                            Text("Match Colors", fontSize = 12.sp)
                                        }
                                        FilledTonalButton(
                                            onClick = { applyMagicRemix() },
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Magic Remix", fontSize = 12.sp)
                                        }
                                    }
                                }

                                item(key = "simple_quick_tune") {
                                    StudioSectionCard(title = "Quick Customize") {
                                        StudioSlider(
                                            title = "Clock Size",
                                            hint = "Or pinch directly on preview · Tap value to reset",
                                            valueText = "${(config.scale * 100).toInt()}%",
                                            value = config.scale,
                                            range = 0.55f..1.80f,
                                            onReset = {
                                                haptic(Haptic.CLICK)
                                                updateConfig { it.copy(scale = 1.0f) }
                                            },
                                        ) { v -> updateConfig { it.copy(scale = v) } }

                                        ChipStrip("Material Finish", MATERIAL_LABELS, config.material) { idx ->
                                            haptic(Haptic.CLICK)
                                            updateConfig { it.copy(material = idx, presetName = "Custom") }
                                        }

                                        ChipStrip("Backdrop Art", BACKDROP_LABELS, config.backdropStyle) { idx ->
                                            haptic(Haptic.CLICK)
                                            updateConfig { it.copy(backdropStyle = idx) }
                                        }

                                        ChipStrip("Ambient FX", AMBIENT_LABELS, config.ambientEffect) { idx ->
                                            haptic(Haptic.CLICK)
                                            updateConfig { it.copy(ambientEffect = idx) }
                                        }

                                        ChipStrip("Color", listOf("Adaptive Monet", "Pure White", "Custom"), config.colorMode) { idx ->
                                            haptic(Haptic.CLICK)
                                            updateConfig { it.copy(colorMode = idx) }
                                        }
                                        if (config.colorMode == LockStudioConst.COLOR_CUSTOM) {
                                            ColorSwatchRow("Primary Color", config.primaryColor) { c ->
                                                updateConfig { it.copy(primaryColor = c) }
                                            }
                                            ColorSwatchRow("Accent / Glow", config.secondaryColor) { c ->
                                                updateConfig { it.copy(secondaryColor = c) }
                                            }
                                        }
                                    }
                                }

                                item(key = "simple_depth") {
                                    StudioSectionCard(title = "3D Depth Effect") {
                                        StudioSwitchRow(
                                            title = "Subject Over Clock",
                                            summary = if (subjectImg != null) "Depth cutout active over clock" else "Auto-cut wallpaper subject with on-device AI",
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
                                                Text("Cutting out subject...", fontSize = 13.sp)
                                            } else {
                                                Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(18.dp))
                                                Spacer(Modifier.width(8.dp))
                                                Text("1-Tap AI Depth Cutout", fontSize = 13.sp)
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
                                                Text(if (subjectImg != null) "Refine Brush" else "Brush Studio", fontSize = 12.sp)
                                            }
                                            FilledTonalButton(
                                                enabled = !aiBusy,
                                                onClick = { photoForMaskPicker.launch(arrayOf("image/*")) },
                                                modifier = Modifier.weight(1f),
                                            ) {
                                                Icon(Icons.Rounded.Image, null, Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Pick Photo", fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }

                                item(key = "simple_basics") {
                                    StudioSectionCard(title = "Basics") {
                                        StudioSwitchRow(
                                            title = "Show Date",
                                            summary = "Display styled date strip with clock",
                                            checked = config.showDate,
                                        ) { on -> updateConfig { it.copy(showDate = on) } }

                                        StudioSwitchRow(
                                            title = "Show Seconds",
                                            summary = "Live seconds counter while screen is awake",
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
                                                Text("Import Code", fontSize = 12.sp)
                                            }
                                            OutlinedButton(
                                                onClick = { setMode(true) },
                                                modifier = Modifier.weight(1f),
                                            ) {
                                                Icon(Icons.Rounded.Tune, null, Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Advanced", fontSize = 12.sp)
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
                                Triple(0, "Presets", Icons.Rounded.AutoAwesome),
                                Triple(1, "Type", Icons.Rounded.FontDownload),
                                Triple(2, "Finish", Icons.Rounded.Palette),
                                Triple(3, "Scene", Icons.Rounded.BlurOn),
                                Triple(4, "Depth", Icons.Rounded.Layers),
                                Triple(5, "Extras", Icons.Rounded.Tune),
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
                                            StudioSectionCard(title = "Magic Remix & 0neClock Recipes") {
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                                    FilledTonalButton(
                                                        onClick = { applyMagicRemix() },
                                                        modifier = Modifier.weight(1f),
                                                    ) {
                                                        Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(16.dp))
                                                        Spacer(Modifier.width(6.dp))
                                                        Text("Magic Remix", fontSize = 12.sp)
                                                    }
                                                    FilledTonalButton(
                                                        onClick = { matchWallpaperColors() },
                                                        modifier = Modifier.weight(1f),
                                                    ) {
                                                        Icon(Icons.Rounded.AutoFixHigh, null, Modifier.size(16.dp))
                                                        Spacer(Modifier.width(6.dp))
                                                        Text("Match Wall", fontSize = 12.sp)
                                                    }
                                                }
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                                    OutlinedButton(
                                                        onClick = { showShareDialog = true },
                                                        modifier = Modifier.weight(1f),
                                                    ) {
                                                        Icon(Icons.Rounded.Share, null, Modifier.size(16.dp))
                                                        Spacer(Modifier.width(6.dp))
                                                        Text("Share Code", fontSize = 12.sp)
                                                    }
                                                    OutlinedButton(
                                                        onClick = { showImportDialog = true },
                                                        modifier = Modifier.weight(1f),
                                                    ) {
                                                        Icon(Icons.Rounded.Download, null, Modifier.size(16.dp))
                                                        Spacer(Modifier.width(6.dp))
                                                        Text("Import Code", fontSize = 12.sp)
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // TAB 1: TYPOGRAPHY & GEOMETRY
                                    1 -> {
                                        item(key = "adv_type_layout") {
                                            StudioSectionCard(title = "Layout & Font") {
                                                ChipStrip("Clock Layout", LAYOUT_LABELS, config.layout) { idx ->
                                                    haptic(Haptic.CLICK)
                                                    updateConfig { it.copy(layout = idx, presetName = "Custom") }
                                                }
                                                ChipStrip("Font Family", FONT_LABELS, config.fontFamily) { idx ->
                                                    haptic(Haptic.CLICK)
                                                    updateConfig { it.copy(fontFamily = idx) }
                                                }
                                                ChipStrip("Alignment", listOf("Center", "Left", "Right"), config.alignment) { idx ->
                                                    haptic(Haptic.CLICK)
                                                    updateConfig { it.copy(alignment = idx) }
                                                }
                                                ChipStrip("Time Format", listOf("System", "24h", "12h"), config.use24h) { idx ->
                                                    haptic(Haptic.CLICK)
                                                    updateConfig { it.copy(use24h = idx) }
                                                }
                                                StudioSwitchRow("Show Seconds", "Live seconds on active lockscreen", config.showSeconds) { on ->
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
                                            StudioSectionCard(title = "Precision Typography (tap value to reset)") {
                                                StudioSlider(
                                                    title = "Scale",
                                                    hint = "Overall clock size",
                                                    valueText = "${(config.scale * 100).toInt()}%",
                                                    value = config.scale,
                                                    range = 0.50f..2.0f,
                                                    onReset = { updateConfig { it.copy(scale = 1.0f) } },
                                                ) { v -> updateConfig { it.copy(scale = v) } }

                                                StudioSlider(
                                                    title = "Weight",
                                                    hint = "Digit stroke thickness (100 thin – 900 black)",
                                                    valueText = "${config.fontWeight}",
                                                    value = config.fontWeight.toFloat(),
                                                    range = 100f..900f,
                                                    onReset = { updateConfig { it.copy(fontWeight = 700) } },
                                                ) { v -> updateConfig { it.copy(fontWeight = (v / 50f).toInt() * 50) } }

                                                StudioSlider(
                                                    title = "Hour Weight",
                                                    hint = "Contrast bold hours against lighter minutes",
                                                    valueText = if (config.hourWeight < 0) "Match" else "${config.hourWeight}",
                                                    value = if (config.hourWeight < 0) config.fontWeight.toFloat() else config.hourWeight.toFloat(),
                                                    range = 100f..900f,
                                                    onReset = { updateConfig { it.copy(hourWeight = -1) } },
                                                ) { v -> updateConfig { it.copy(hourWeight = (v / 50f).toInt() * 50) } }

                                                StudioSlider(
                                                    title = "Stretch X",
                                                    hint = "Condense or widen glyph width",
                                                    valueText = "${(config.stretchX * 100).toInt()}%",
                                                    value = config.stretchX,
                                                    range = 0.65f..1.45f,
                                                    onReset = { updateConfig { it.copy(stretchX = 1.0f) } },
                                                ) { v -> updateConfig { it.copy(stretchX = v) } }

                                                StudioSlider(
                                                    title = "Slant",
                                                    hint = "Italicize digits left or right",
                                                    valueText = "${config.slantDeg.toInt()}°",
                                                    value = config.slantDeg,
                                                    range = -18f..18f,
                                                    onReset = { updateConfig { it.copy(slantDeg = 0f) } },
                                                ) { v -> updateConfig { it.copy(slantDeg = v) } }

                                                StudioSlider(
                                                    title = "Rotation",
                                                    hint = "Tilt entire clock angle",
                                                    valueText = "${config.rotationDeg.toInt()}°",
                                                    value = config.rotationDeg,
                                                    range = -30f..30f,
                                                    onReset = { updateConfig { it.copy(rotationDeg = 0f) } },
                                                ) { v -> updateConfig { it.copy(rotationDeg = v) } }

                                                StudioSlider(
                                                    title = "Letter Spacing",
                                                    hint = "Horizontal tracking between characters",
                                                    valueText = "${config.letterSpacing.toInt()}",
                                                    value = config.letterSpacing,
                                                    range = -6f..22f,
                                                    onReset = { updateConfig { it.copy(letterSpacing = 0f) } },
                                                ) { v -> updateConfig { it.copy(letterSpacing = v) } }

                                                if (isMultiLine) {
                                                    StudioSlider(
                                                        title = "Line Tightness",
                                                        hint = "Vertical spacing between stacked rows",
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
                                            StudioSectionCard(title = "AGSL Material Shader") {
                                                ChipStrip("Surface Material", MATERIAL_LABELS, config.material) { idx ->
                                                    haptic(Haptic.CLICK)
                                                    updateConfig { it.copy(material = idx, presetName = "Custom") }
                                                }
                                                Text(
                                                    text = materialHint(config.material),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                                ChipStrip("Color Mode", listOf("Adaptive Monet", "Pure White", "Custom"), config.colorMode) { idx ->
                                                    haptic(Haptic.CLICK)
                                                    updateConfig { it.copy(colorMode = idx) }
                                                }
                                                if (config.colorMode == LockStudioConst.COLOR_CUSTOM) {
                                                    ColorSwatchRow("Primary Color", config.primaryColor) { c ->
                                                        updateConfig { it.copy(primaryColor = c) }
                                                    }
                                                    ColorSwatchRow("Accent / Glow Color", config.secondaryColor) { c ->
                                                        updateConfig { it.copy(secondaryColor = c) }
                                                    }
                                                }
                                                FilledTonalButton(
                                                    onClick = { matchWallpaperColors() },
                                                    modifier = Modifier.fillMaxWidth(),
                                                ) {
                                                    Icon(Icons.Rounded.AutoFixHigh, null, Modifier.size(16.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("Auto-Extract Colors from Wallpaper", fontSize = 12.sp)
                                                }
                                            }
                                        }

                                        item(key = "adv_finish_lighting") {
                                            StudioSectionCard(title = "Lighting, Stroke & AOD") {
                                                StudioSlider(
                                                    title = "Opacity",
                                                    hint = "Transparency over wallpaper",
                                                    valueText = "${(config.opacity * 100).toInt()}%",
                                                    value = config.opacity,
                                                    range = 0.25f..1.0f,
                                                    onReset = { updateConfig { it.copy(opacity = 0.96f) } },
                                                ) { v -> updateConfig { it.copy(opacity = v) } }

                                                if (config.material == LockStudioConst.MATERIAL_HOLLOW ||
                                                    config.material == LockStudioConst.MATERIAL_DUOTONE
                                                ) {
                                                    StudioSlider(
                                                        title = "Outline Width",
                                                        hint = "Border thickness for Hollow / Duotone digits",
                                                        valueText = "${config.strokeWidth.toInt()} dp",
                                                        value = config.strokeWidth,
                                                        range = 1.5f..10f,
                                                        onReset = { updateConfig { it.copy(strokeWidth = 3.5f) } },
                                                    ) { v -> updateConfig { it.copy(strokeWidth = v) } }
                                                }

                                                StudioSlider(
                                                    title = if (config.material == LockStudioConst.MATERIAL_NEON) "Neon Glow Radius" else "Drop Shadow Radius",
                                                    hint = "Soft separation from bright wallpapers",
                                                    valueText = "${config.shadowRadius.toInt()}",
                                                    value = config.shadowRadius,
                                                    range = 0f..32f,
                                                    onReset = { updateConfig { it.copy(shadowRadius = 12f) } },
                                                ) { v -> updateConfig { it.copy(shadowRadius = v) } }

                                                if (config.material != LockStudioConst.MATERIAL_NEON) {
                                                    StudioSlider(
                                                        title = "Shadow Strength",
                                                        hint = "Intensity of backdrop drop shadow",
                                                        valueText = "${(config.shadowOpacity * 100).toInt()}%",
                                                        value = config.shadowOpacity,
                                                        range = 0f..0.9f,
                                                        onReset = { updateConfig { it.copy(shadowOpacity = 0.36f) } },
                                                    ) { v -> updateConfig { it.copy(shadowOpacity = v) } }
                                                }

                                                StudioSwitchRow(
                                                    title = "AOD Outline Morph",
                                                    summary = "Morphs into thin anti-burn-in outline on Always-On Display",
                                                    checked = config.aodOutlineMorph,
                                                ) { on -> updateConfig { it.copy(aodOutlineMorph = on) } }
                                            }
                                        }
                                    }

                                    // TAB 3: SCENE ART (BACKDROP FILTERS + LIVE ATMOSPHERIC FX)
                                    3 -> {
                                        item(key = "adv_scene_backdrop") {
                                            StudioSectionCard(title = "Editorial Backdrop Art") {
                                                ChipStrip("Backdrop Style", BACKDROP_LABELS, config.backdropStyle) { idx ->
                                                    haptic(Haptic.CLICK)
                                                    updateConfig { it.copy(backdropStyle = idx) }
                                                }
                                                Text(
                                                    text = backdropHint(config.backdropStyle),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                                StudioSlider(
                                                    title = "Backdrop Bokeh Blur",
                                                    hint = "Blur background behind clock & depth subject",
                                                    valueText = "${config.bgBlur.toInt()}",
                                                    value = config.bgBlur,
                                                    range = 0f..22f,
                                                    onReset = { updateConfig { it.copy(bgBlur = 0f) } },
                                                ) { v -> updateConfig { it.copy(bgBlur = v) } }

                                                StudioSlider(
                                                    title = "Backdrop Dim",
                                                    hint = "Darken wallpaper for crisp clock legibility",
                                                    valueText = "${(config.bgDim * 100).toInt()}%",
                                                    value = config.bgDim,
                                                    range = 0f..0.60f,
                                                    onReset = { updateConfig { it.copy(bgDim = 0f) } },
                                                ) { v -> updateConfig { it.copy(bgDim = v) } }
                                            }
                                        }
                                        item(key = "adv_scene_ambient") {
                                            StudioSectionCard(title = "Live Atmospheric FX (120fps · 0% AOD drain)") {
                                                ChipStrip("Ambient Effect", AMBIENT_LABELS, config.ambientEffect) { idx ->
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
                                            StudioSectionCard(title = "Step 1 · Subject Cutout") {
                                                StudioSwitchRow(
                                                    title = "Enable Depth Layer",
                                                    summary = if (subjectImg != null) "Foreground subject active over clock" else "Generate or import a cutout below",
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
                                                        Text("Segmenting Wallpaper...", fontSize = 13.sp)
                                                    } else {
                                                        Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(18.dp))
                                                        Spacer(Modifier.width(8.dp))
                                                        Text("1-Tap AI Cutout (Current Wallpaper)", fontSize = 13.sp)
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
                                                        Text(if (subjectImg != null) "Refine Brush" else "Brush Studio", fontSize = 12.sp)
                                                    }
                                                    FilledTonalButton(
                                                        enabled = !aiBusy,
                                                        onClick = { photoForMaskPicker.launch(arrayOf("image/*")) },
                                                        modifier = Modifier.weight(1f),
                                                    ) {
                                                        Icon(Icons.Rounded.Image, null, Modifier.size(16.dp))
                                                        Spacer(Modifier.width(6.dp))
                                                        Text("AI Pick Photo", fontSize = 12.sp)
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
                                                        Text("Import PNG Cutout", fontSize = 12.sp)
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
                                            StudioSectionCard(title = "Step 2 · 3D Parallax & Atmosphere") {
                                                StudioSlider(
                                                    title = "3D Gyro Parallax",
                                                    hint = "How much subject & clock shift when tilting phone",
                                                    valueText = "${(config.parallaxStrength * 100).toInt()}%",
                                                    value = config.parallaxStrength,
                                                    range = 0f..1.0f,
                                                    onReset = { updateConfig { it.copy(parallaxStrength = 0.45f) } },
                                                ) { v -> updateConfig { it.copy(parallaxStrength = v) } }

                                                StudioSlider(
                                                    title = "Subject-Cast Shadow",
                                                    hint = "Soft ambient shadow dropped by subject onto clock",
                                                    valueText = "${(config.subjectCastShadow * 100).toInt()}%",
                                                    value = config.subjectCastShadow,
                                                    range = 0f..1.0f,
                                                    onReset = { updateConfig { it.copy(subjectCastShadow = 0.45f) } },
                                                ) { v -> updateConfig { it.copy(subjectCastShadow = v) } }

                                                StudioSlider(
                                                    title = "Edge Feather",
                                                    hint = "Soften cutout silhouette edges",
                                                    valueText = "${config.depthFeatherPx.toInt()} px",
                                                    value = config.depthFeatherPx,
                                                    range = 0f..12f,
                                                    onReset = { updateConfig { it.copy(depthFeatherPx = 2f) } },
                                                ) { v -> updateConfig { it.copy(depthFeatherPx = v) } }

                                                StudioSlider(
                                                    title = "Backdrop Bokeh",
                                                    hint = "Blur background behind clock & subject",
                                                    valueText = "${config.bgBlur.toInt()}",
                                                    value = config.bgBlur,
                                                    range = 0f..22f,
                                                    onReset = { updateConfig { it.copy(bgBlur = 0f) } },
                                                ) { v -> updateConfig { it.copy(bgBlur = v) } }

                                                StudioSlider(
                                                    title = "Backdrop Dim",
                                                    hint = "Darken wallpaper for better clock contrast",
                                                    valueText = "${(config.bgDim * 100).toInt()}%",
                                                    value = config.bgDim,
                                                    range = 0f..0.60f,
                                                    onReset = { updateConfig { it.copy(bgDim = 0f) } },
                                                ) { v -> updateConfig { it.copy(bgDim = v) } }
                                            }
                                        }

                                        item(key = "adv_depth_step3") {
                                            StudioSectionCard(title = "Step 3 · Cutout Alignment & Notifications") {
                                                if (subjectImg != null || config.depthEnabled) {
                                                    StudioSlider(
                                                        title = "Subject Scale",
                                                        hint = "Fine-match foreground cutout to wallpaper",
                                                        valueText = "${(config.depthScale * 100).toInt()}%",
                                                        value = config.depthScale,
                                                        range = 0.85f..1.25f,
                                                        onReset = { updateConfig { it.copy(depthScale = 1.0f) } },
                                                    ) { v -> updateConfig { it.copy(depthScale = v) } }

                                                    StudioSlider(
                                                        title = "Subject X Offset",
                                                        hint = "Horizontal cutout nudge",
                                                        valueText = "${(config.depthOffsetX * 100).toInt()}%",
                                                        value = config.depthOffsetX,
                                                        range = -0.20f..0.20f,
                                                        onReset = { updateConfig { it.copy(depthOffsetX = 0f) } },
                                                    ) { v -> updateConfig { it.copy(depthOffsetX = v) } }

                                                    StudioSlider(
                                                        title = "Subject Y Offset",
                                                        hint = "Vertical cutout nudge",
                                                        valueText = "${(config.depthOffsetY * 100).toInt()}%",
                                                        value = config.depthOffsetY,
                                                        range = -0.20f..0.20f,
                                                        onReset = { updateConfig { it.copy(depthOffsetY = 0f) } },
                                                    ) { v -> updateConfig { it.copy(depthOffsetY = v) } }

                                                    StudioSlider(
                                                        title = "Subject Opacity",
                                                        hint = "Blend cutout seamlessly",
                                                        valueText = "${(config.depthOpacity * 100).toInt()}%",
                                                        value = config.depthOpacity,
                                                        range = 0.35f..1.0f,
                                                        onReset = { updateConfig { it.copy(depthOpacity = 1.0f) } },
                                                    ) { v -> updateConfig { it.copy(depthOpacity = v) } }
                                                }

                                                ChipStrip(
                                                    "When Notifications Arrive",
                                                    listOf("Fade + Compact", "Fade Depth", "Keep Depth"),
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
                                            StudioSectionCard(title = "Date & Signature") {
                                                StudioSwitchRow("Show Date Strip", "Integrated custom-styled date on lockscreen", config.showDate) { on ->
                                                    updateConfig { it.copy(showDate = on) }
                                                }
                                                if (config.showDate) {
                                                    ChipStrip("Date Position", listOf("Above", "Below", "Editorial Rule"), config.datePosition) { idx ->
                                                        haptic(Haptic.CLICK)
                                                        updateConfig { it.copy(datePosition = idx) }
                                                    }
                                                    ChipStrip("Date Format", listOf("Thu, Dec 17", "EDITORIAL", "17.12.2026", "12/17 (Thu)"), config.dateFormat) { idx ->
                                                        haptic(Haptic.CLICK)
                                                        updateConfig { it.copy(dateFormat = idx) }
                                                    }
                                                }
                                                OutlinedTextField(
                                                    value = config.tagline,
                                                    onValueChange = { txt -> updateConfig { it.copy(tagline = txt.take(48)) } },
                                                    label = { Text("Signature Tagline (optional)") },
                                                    placeholder = { Text("e.g. 0NE EDITION · POCO F7") },
                                                    singleLine = true,
                                                    modifier = Modifier.fillMaxWidth(),
                                                )
                                            }
                                        }
                                        item(key = "adv_extras_reset") {
                                            StudioSectionCard(title = "Reset") {
                                                OutlinedButton(
                                                    onClick = {
                                                        haptic(Haptic.CLICK)
                                                        updateConfig { LockStudioConfig(enabled = it.enabled) }
                                                        Toast.makeText(context, "Clock settings reset", Toast.LENGTH_SHORT).show()
                                                    },
                                                    modifier = Modifier.fillMaxWidth(),
                                                ) {
                                                    Icon(Icons.Rounded.Refresh, null, Modifier.size(16.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("Reset Clock to Default")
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
                                text = config.presetName,
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Drag clock to position · Double-tap to recenter",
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
                                Icon(Icons.Rounded.Close, "Close preview", tint = Color.White, modifier = Modifier.size(20.dp))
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
                            label = { Text("AOD") },
                            leadingIcon = { Icon(Icons.Rounded.DarkMode, null, Modifier.size(16.dp)) },
                        )
                        FilterChip(
                            selected = notifPreview,
                            onClick = { notifPreview = !notifPreview },
                            label = { Text("Notif") },
                            leadingIcon = { Icon(Icons.Rounded.Notifications, null, Modifier.size(16.dp)) },
                        )
                        FilterChip(
                            selected = manualTiltMode,
                            onClick = {
                                manualTiltMode = !manualTiltMode
                                if (!manualTiltMode) { manualTiltX = 0f; manualTiltY = 0f }
                            },
                            label = { Text(if (manualTiltMode) "Manual Tilt" else "Live Gyro") },
                            leadingIcon = { Icon(Icons.Rounded.ScreenRotation, null, Modifier.size(16.dp)) },
                        )
                        FilterChip(
                            selected = config.enabled,
                            onClick = { updateConfig(recordUndo = false) { it.copy(enabled = !it.enabled) } },
                            label = { Text(if (config.enabled) "Applied Live" else "Apply Now") },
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
                "Clock Presets",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                "${visiblePresets.size} styles",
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
                    label = { Text("$cat ($count)", fontSize = 11.sp) },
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
