/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.content.Context
import android.database.ContentObserver
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.BrightnessConfiguration
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import org.zeroone.hub.R
import org.zeroone.hub.ui.HubGlassChip
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.HubSereneSectionCard
import org.zeroone.hub.ui.HubSilkHeroCard
import org.zeroone.hub.ui.InfoBannerCard
import org.zeroone.hub.ui.rememberHubSerenePalette
import org.zeroone.support.expressive.ExpressiveSwitch
import org.zeroone.support.expressive.Haptic
import org.zeroone.support.expressive.rememberHaptic

private const val CURVE_DESCRIPTION = "zeroone_custom_curve"
private const val MIN_FLOOR_EPSILON = 0.25f

private val ANCHOR_LUX_TARGETS = floatArrayOf(
    0f, 10f, 50f, 200f, 800f, 2500f, 8000f, 25000f,
)

private enum class BrightnessCurvePreset(val id: String) {
    STOCK("stock"),
    BATTERY("battery"),
    NIGHT("night"),
    BRIGHT("bright"),
    CUSTOM("custom"),
}

private data class BrightnessCurveModel(
    val supported: Boolean,
    val lux: FloatArray,
    val defaultNits: FloatArray,
    val activeNits: FloatArray,
    val minNits: FloatArray,
    val maxNits: Float,
    val isCustomActive: Boolean,
)

private fun interpolateLinear(xs: FloatArray, ys: FloatArray, x: Float): Float {
    if (xs.isEmpty() || ys.isEmpty()) return 0f
    if (x <= xs.first()) return ys.first()
    if (x >= xs.last()) return ys.last()
    for (i in 1 until xs.size) {
        if (x <= xs[i]) {
            val span = xs[i] - xs[i - 1]
            if (span <= 0f) return ys[i]
            val t = (x - xs[i - 1]) / span
            return ys[i - 1] + (ys[i] - ys[i - 1]) * t
        }
    }
    return ys.last()
}

private fun sanitizeNits(
    raw: FloatArray,
    minFloor: FloatArray,
    maxNits: Float,
): FloatArray {
    val out = FloatArray(raw.size)
    var prev = 0f
    for (i in raw.indices) {
        val floor = max(minFloor[i] + MIN_FLOOR_EPSILON, prev)
        val clamped = raw[i].coerceIn(floor, max(floor, maxNits))
        out[i] = clamped
        prev = clamped
    }
    return out
}

private fun loadBrightnessCurveModel(context: Context): BrightnessCurveModel {
    val dm = context.getSystemService(DisplayManager::class.java)
        ?: return BrightnessCurveModel(false, FloatArray(0), FloatArray(0), FloatArray(0), FloatArray(0), 1f, false)

    val defaultConfig = runCatching { dm.defaultBrightnessConfiguration }.getOrNull()
        ?: return BrightnessCurveModel(false, FloatArray(0), FloatArray(0), FloatArray(0), FloatArray(0), 1f, false)

    val defaultCurve = defaultConfig.curve
    val defLuxRaw = defaultCurve.first
    val defNitsRaw = defaultCurve.second
    if (defLuxRaw.size < 2 || defNitsRaw.size != defLuxRaw.size) {
        return BrightnessCurveModel(false, FloatArray(0), FloatArray(0), FloatArray(0), FloatArray(0), 1f, false)
    }

    val minPair = runCatching { dm.minimumBrightnessCurve }.getOrNull()
    val minLuxRaw = minPair?.first ?: floatArrayOf(0f, defLuxRaw.last())
    val minNitsRaw = minPair?.second ?: floatArrayOf(0f, 0f)

    val maxLux = max(defLuxRaw.last(), 1000f)
    val maxNits = max(defNitsRaw.last(), 100f)

    // Build 8 clean, strictly-increasing lux anchors spanning 0..maxLux
    val luxAnchors = buildList {
        add(0f)
        ANCHOR_LUX_TARGETS.drop(1).forEach { target ->
            if (target < maxLux * 0.88f) add(target)
        }
        add(maxLux)
    }.distinct().sorted().toFloatArray()

    val minFloor = FloatArray(luxAnchors.size) { i ->
        interpolateLinear(minLuxRaw, minNitsRaw, luxAnchors[i])
    }
    val safeMaxNits = max(maxNits, (minFloor.maxOrNull() ?: 0f) + MIN_FLOOR_EPSILON + 1f)
    val defNits = sanitizeNits(
        FloatArray(luxAnchors.size) { i -> interpolateLinear(defLuxRaw, defNitsRaw, luxAnchors[i]) },
        minFloor,
        safeMaxNits,
    )

    val activeConfig = runCatching { dm.brightnessConfiguration }.getOrNull()
    val hasCustom = activeConfig != null
    val activeNits = if (activeConfig != null) {
        val c = activeConfig.curve
        sanitizeNits(
            FloatArray(luxAnchors.size) { i -> interpolateLinear(c.first, c.second, luxAnchors[i]) },
            minFloor,
            safeMaxNits,
        )
    } else {
        defNits.copyOf()
    }

    return BrightnessCurveModel(
        supported = true,
        lux = luxAnchors,
        defaultNits = defNits,
        activeNits = activeNits,
        minNits = minFloor,
        maxNits = safeMaxNits,
        isCustomActive = hasCustom,
    )
}

private fun applyBrightnessCurve(
    context: Context,
    lux: FloatArray,
    nits: FloatArray,
    minFloor: FloatArray,
    maxNits: Float,
): Boolean {
    val dm = context.getSystemService(DisplayManager::class.java) ?: return false
    val safeNits = sanitizeNits(nits, minFloor, maxNits)
    return runCatching {
        val config = BrightnessConfiguration.Builder(lux, safeNits)
            .setDescription(CURVE_DESCRIPTION)
            .build()
        dm.setBrightnessConfiguration(config)
        true
    }.getOrDefault(false)
}

private fun resetBrightnessCurve(context: Context): Boolean {
    val dm = context.getSystemService(DisplayManager::class.java) ?: return false
    return runCatching {
        dm.setBrightnessConfiguration(null)
        true
    }.getOrDefault(false)
}

private fun buildPresetNits(
    preset: BrightnessCurvePreset,
    defaultNits: FloatArray,
    minFloor: FloatArray,
    maxNits: Float,
): FloatArray {
    if (preset == BrightnessCurvePreset.STOCK) return defaultNits.copyOf()
    val raw = FloatArray(defaultNits.size) { i ->
        val progress = if (defaultNits.size > 1) i.toFloat() / (defaultNits.size - 1) else 0f
        val mult = when (preset) {
            BrightnessCurvePreset.BATTERY -> 0.72f + 0.16f * progress
            BrightnessCurvePreset.NIGHT -> when {
                i == 0 -> 0.55f
                i == 1 -> 0.65f
                i == 2 -> 0.78f
                else -> 0.96f
            }
            BrightnessCurvePreset.BRIGHT -> 1.24f - 0.10f * progress
            else -> 1f
        }
        defaultNits[i] * mult
    }
    return sanitizeNits(raw, minFloor, maxNits)
}

private fun detectPreset(
    isCustom: Boolean,
    nits: FloatArray,
    defaultNits: FloatArray,
    minFloor: FloatArray,
    maxNits: Float,
): BrightnessCurvePreset {
    if (!isCustom) return BrightnessCurvePreset.STOCK
    for (p in listOf(BrightnessCurvePreset.BATTERY, BrightnessCurvePreset.NIGHT, BrightnessCurvePreset.BRIGHT)) {
        val target = buildPresetNits(p, defaultNits, minFloor, maxNits)
        if (target.size == nits.size && target.indices.all { abs(target[it] - nits[it]) <= max(2f, maxNits * 0.015f) }) {
            return p
        }
    }
    return BrightnessCurvePreset.CUSTOM
}

private fun formatLuxLabel(lux: Float): String = when {
    lux < 1f -> "0 lx"
    lux < 1000f -> "${lux.roundToInt()} lx"
    lux < 10000f -> String.format("%.1fk lx", lux / 1000f)
    else -> "${(lux / 1000f).roundToInt()}k lx"
}

private fun formatLuxScene(context: Context, lux: Float): String = when {
    lux <= 1f -> context.getString(R.string.abc_scene_dark)
    lux <= 25f -> context.getString(R.string.abc_scene_dim)
    lux <= 100f -> context.getString(R.string.abc_scene_indoor)
    lux <= 500f -> context.getString(R.string.abc_scene_office)
    lux <= 2000f -> context.getString(R.string.abc_scene_bright_indoor)
    lux <= 6000f -> context.getString(R.string.abc_scene_shade)
    lux <= 15000f -> context.getString(R.string.abc_scene_outdoor)
    else -> context.getString(R.string.abc_scene_sunlight)
}

private fun luxToNormalizedX(lux: Float, maxLux: Float): Float {
    val denom = ln(maxLux.coerceAtLeast(10f) + 1f)
    if (denom <= 0f) return 0f
    return (ln(lux.coerceAtLeast(0f) + 1f) / denom).coerceIn(0f, 1f)
}

/** Perceptual gamma display axis so low-nit indoor adjustments are easy to see and drag. */
private fun nitsToNormalizedY(nits: Float, maxNits: Float): Float {
    if (maxNits <= 0f) return 0f
    val lin = (nits / maxNits).coerceIn(0f, 1f)
    return kotlin.math.sqrt(lin)
}

private fun normalizedYToNits(normY: Float, maxNits: Float): Float {
    val y = normY.coerceIn(0f, 1f)
    return y * y * maxNits
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AutoBrightnessCurveScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    val serene = rememberHubSerenePalette()

    var autoBrightnessEnabled by remember {
        mutableStateOf(
            runCatching {
                Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE, 0) ==
                    Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
            }.getOrDefault(false),
        )
    }

    DisposableEffect(cr) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                autoBrightnessEnabled = runCatching {
                    Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE, 0) ==
                        Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
                }.getOrDefault(false)
            }
        }
        runCatching {
            cr.registerContentObserver(
                Settings.System.getUriFor(Settings.System.SCREEN_BRIGHTNESS_MODE),
                false,
                observer,
            )
        }
        onDispose { cr.unregisterContentObserver(observer) }
    }

    var liveLux by remember { mutableFloatStateOf(-1f) }
    DisposableEffect(context) {
        val sm = context.getSystemService(SensorManager::class.java)
        val lightSensor = sm?.getDefaultSensor(Sensor.TYPE_LIGHT)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val v = event.values.firstOrNull() ?: return
                if (v >= 0f) liveLux = v
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        if (lightSensor != null) {
            sm.registerListener(listener, lightSensor, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose { sm?.unregisterListener(listener) }
    }

    val initialModel = remember { loadBrightnessCurveModel(context) }
    var nitsPoints by remember { mutableStateOf(initialModel.activeNits.toList()) }
    var isCustomActive by remember { mutableStateOf(initialModel.isCustomActive) }
    var selectedIndex by remember { mutableIntStateOf(if (initialModel.lux.size > 2) 2 else 0) }
    var globalShiftPct by remember { mutableIntStateOf(0) }
    var applyStatus by remember { mutableStateOf<String?>(null) }

    val activePreset = remember(isCustomActive, nitsPoints) {
        if (!initialModel.supported) BrightnessCurvePreset.STOCK
        else detectPreset(
            isCustomActive,
            nitsPoints.toFloatArray(),
            initialModel.defaultNits,
            initialModel.minNits,
            initialModel.maxNits,
        )
    }

    fun commitCurve(next: FloatArray, custom: Boolean) {
        val safe = sanitizeNits(next, initialModel.minNits, initialModel.maxNits)
        nitsPoints = safe.toList()
        if (!custom) {
            val ok = resetBrightnessCurve(context)
            isCustomActive = !ok && isCustomActive
            applyStatus = if (ok) context.getString(R.string.abc_status_stock) else null
        } else {
            val ok = applyBrightnessCurve(
                context,
                initialModel.lux,
                safe,
                initialModel.minNits,
                initialModel.maxNits,
            )
            if (ok) {
                isCustomActive = true
                applyStatus = context.getString(R.string.abc_status_applied)
            } else {
                applyStatus = context.getString(R.string.abc_status_failed)
            }
        }
    }

    fun updateSinglePoint(idx: Int, desiredNits: Float, persist: Boolean) {
        if (idx !in nitsPoints.indices) return
        val arr = nitsPoints.toFloatArray()
        val floor = initialModel.minNits[idx] + MIN_FLOOR_EPSILON
        val clamped = desiredNits.coerceIn(floor, initialModel.maxNits)
        arr[idx] = clamped
        // Keep curve monotonically non-decreasing around the dragged point
        for (j in idx - 1 downTo 0) {
            if (arr[j] > arr[j + 1]) arr[j] = max(initialModel.minNits[j] + MIN_FLOOR_EPSILON, arr[j + 1])
        }
        for (j in idx + 1 until arr.size) {
            if (arr[j] < arr[j - 1]) arr[j] = min(initialModel.maxNits, arr[j - 1])
        }
        if (persist) {
            globalShiftPct = 0
            commitCurve(arr, custom = true)
        } else {
            nitsPoints = sanitizeNits(arr, initialModel.minNits, initialModel.maxNits).toList()
        }
    }

    val liveTargetNits = if (initialModel.supported && liveLux >= 0f && nitsPoints.isNotEmpty()) {
        interpolateLinear(initialModel.lux, nitsPoints.toFloatArray(), liveLux)
    } else -1f

    HubPage(
        title = stringResource(R.string.abc_title),
        subtitle = stringResource(R.string.abc_subtitle),
        onBack = onBack,
    ) {
        if (!initialModel.supported) {
            item(key = "abc_unsupported") {
                InfoBannerCard(summary = stringResource(R.string.abc_unsupported_device))
            }
            return@HubPage
        }

        // 1. Hero card with live ambient light telemetry + master adaptive toggle
        item(key = "abc_hero") {
            HubSilkHeroCard(serene = serene) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HubGlassChip(serene = serene) {
                        Icon(
                            imageVector = Icons.Rounded.WbSunny,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = if (liveLux >= 0f) {
                                "${formatLuxLabel(liveLux)} · ${formatLuxScene(context, liveLux)}"
                            } else {
                                stringResource(R.string.abc_sensor_waiting)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = serene.heroOnContent,
                        )
                    }
                    if (liveTargetNits >= 0f) {
                        HubGlassChip(serene = serene) {
                            Text(
                                text = "${liveTargetNits.roundToInt()} nits",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.primary,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = stringResource(R.string.abc_auto_enable_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = serene.heroOnContent,
                        )
                        Text(
                            text = applyStatus ?: stringResource(R.string.abc_auto_enable_summary),
                            style = MaterialTheme.typography.bodySmall,
                            color = serene.heroOnContent.copy(alpha = 0.72f),
                        )
                    }
                    ExpressiveSwitch(
                        checked = autoBrightnessEnabled,
                        onCheckedChange = { on ->
                            haptic(if (on) Haptic.TOGGLE_ON else Haptic.TOGGLE_OFF)
                            autoBrightnessEnabled = on
                            runCatching {
                                Settings.System.putInt(
                                    cr,
                                    Settings.System.SCREEN_BRIGHTNESS_MODE,
                                    if (on) Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
                                    else Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
                                )
                            }
                        },
                    )
                }
            }
        }

        // 2. Reminder when Adaptive Brightness is currently off
        if (!autoBrightnessEnabled) {
            item(key = "abc_off_hint") {
                InfoBannerCard(summary = stringResource(R.string.abc_off_hint))
            }
        }

        // 3. Interactive Curve Editor Canvas
        item(key = "abc_graph") {
            HubSereneSectionCard(
                title = stringResource(R.string.abc_curve_editor_title),
                icon = Icons.Rounded.BrightnessAuto,
                serene = serene,
                trailing = if (isCustomActive) {
                    {
                        Surface(
                            onClick = {
                                haptic(Haptic.CLICK)
                                globalShiftPct = 0
                                commitCurve(initialModel.defaultNits, custom = false)
                            },
                            shape = CircleShape,
                            color = colors.secondaryContainer,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    tint = colors.onSecondaryContainer,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = stringResource(R.string.abc_reset),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSecondaryContainer,
                                )
                            }
                        }
                    }
                } else null,
            ) {
                BrightnessCurveGraph(
                    lux = initialModel.lux,
                    activeNits = nitsPoints.toFloatArray(),
                    defaultNits = initialModel.defaultNits,
                    minFloorNits = initialModel.minNits,
                    maxNits = initialModel.maxNits,
                    liveLux = liveLux,
                    selectedIndex = selectedIndex,
                    accent = colors.primary,
                    stockColor = colors.onSurfaceVariant.copy(alpha = 0.45f),
                    floorColor = colors.error.copy(alpha = 0.14f),
                    gridColor = colors.outlineVariant.copy(alpha = 0.35f),
                    wellColor = serene.well,
                    onSelectPoint = { idx ->
                        if (selectedIndex != idx) {
                            selectedIndex = idx
                            haptic(Haptic.TICK)
                        }
                    },
                    onDragPoint = { idx, desiredNits ->
                        selectedIndex = idx
                        updateSinglePoint(idx, desiredNits, persist = false)
                    },
                    onDragFinished = {
                        globalShiftPct = 0
                        commitCurve(nitsPoints.toFloatArray(), custom = true)
                        haptic(Haptic.CLICK)
                    },
                )

                Spacer(Modifier.height(10.dp))

                // Selected point readout & fine slider
                val safeIdx = selectedIndex.coerceIn(0, nitsPoints.lastIndex)
                val pointLux = initialModel.lux[safeIdx]
                val pointNits = nitsPoints[safeIdx]
                val pointMin = initialModel.minNits[safeIdx] + MIN_FLOOR_EPSILON
                val pointPct = ((pointNits / initialModel.maxNits) * 100f).roundToInt().coerceIn(0, 100)

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = serene.well,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = "${formatLuxLabel(pointLux)} · ${formatLuxScene(context, pointLux)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onSurface,
                                )
                                Text(
                                    text = stringResource(R.string.abc_drag_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = "${pointNits.roundToInt()} nits ($pointPct%)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.primary,
                            )
                        }
                        val minNorm = nitsToNormalizedY(pointMin, initialModel.maxNits).coerceIn(0f, 0.98f)
                        Slider(
                            value = nitsToNormalizedY(pointNits, initialModel.maxNits).coerceIn(minNorm, 1f),
                            onValueChange = { normY ->
                                val desired = normalizedYToNits(normY, initialModel.maxNits)
                                updateSinglePoint(safeIdx, desired, persist = false)
                            },
                            onValueChangeFinished = {
                                globalShiftPct = 0
                                commitCurve(nitsPoints.toFloatArray(), custom = true)
                                haptic(Haptic.TICK)
                            },
                            valueRange = minNorm..1f,
                        )
                    }
                }
            }
        }

        // 3. One-tap Curve Presets + Global Shift
        item(key = "abc_presets") {
            HubSereneSectionCard(
                title = stringResource(R.string.abc_presets_section),
                icon = Icons.Rounded.AutoAwesome,
                serene = serene,
            ) {
                val presetSpecs = listOf(
                    Triple(BrightnessCurvePreset.STOCK, R.string.abc_preset_stock, Icons.Rounded.BrightnessAuto),
                    Triple(BrightnessCurvePreset.BATTERY, R.string.abc_preset_battery, Icons.Rounded.Tune),
                    Triple(BrightnessCurvePreset.NIGHT, R.string.abc_preset_night, Icons.Rounded.DarkMode),
                    Triple(BrightnessCurvePreset.BRIGHT, R.string.abc_preset_bright, Icons.Rounded.LightMode),
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    presetSpecs.forEach { (preset, labelRes, icon) ->
                        val selected = activePreset == preset
                        Surface(
                            onClick = {
                                haptic(Haptic.CLICK)
                                globalShiftPct = 0
                                val target = buildPresetNits(
                                    preset,
                                    initialModel.defaultNits,
                                    initialModel.minNits,
                                    initialModel.maxNits,
                                )
                                commitCurve(target, custom = preset != BrightnessCurvePreset.STOCK)
                            },
                            shape = CircleShape,
                            color = if (selected) colors.primary else serene.well,
                            contentColor = if (selected) colors.onPrimary else MaterialTheme.colorScheme.onSurface,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = stringResource(labelRes),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) colors.onPrimary else colors.onSurface,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = serene.well,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                Text(
                                    text = stringResource(R.string.abc_global_shift_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onSurface,
                                )
                                Text(
                                    text = stringResource(R.string.abc_global_shift_summary),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = if (globalShiftPct > 0) "+${globalShiftPct}%" else "${globalShiftPct}%",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.primary,
                            )
                        }
                        Slider(
                            value = globalShiftPct.toFloat(),
                            onValueChange = { raw ->
                                val pct = ((raw / 5f).roundToInt() * 5).coerceIn(-35, 35)
                                if (pct != globalShiftPct) {
                                    globalShiftPct = pct
                                    val mult = 1f + pct / 100f
                                    val shifted = FloatArray(initialModel.defaultNits.size) { i ->
                                        initialModel.defaultNits[i] * mult
                                    }
                                    nitsPoints = sanitizeNits(shifted, initialModel.minNits, initialModel.maxNits).toList()
                                }
                            },
                            onValueChangeFinished = {
                                if (globalShiftPct == 0) {
                                    commitCurve(initialModel.defaultNits, custom = false)
                                } else {
                                    commitCurve(nitsPoints.toFloatArray(), custom = true)
                                }
                                haptic(Haptic.CLICK)
                            },
                            valueRange = -35f..35f,
                        )
                    }
                }
            }
        }

        // 4. All anchor points quick selector chips
        item(key = "abc_anchors") {
            HubSereneSectionCard(
                title = stringResource(R.string.abc_points_section),
                icon = Icons.Rounded.Tune,
                serene = serene,
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    initialModel.lux.forEachIndexed { i, lx ->
                        val selected = i == selectedIndex
                        val nitsVal = nitsPoints.getOrElse(i) { 0f }.roundToInt()
                        Surface(
                            onClick = {
                                selectedIndex = i
                                haptic(Haptic.TICK)
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) colors.primaryContainer else serene.well,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = formatLuxLabel(lx),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) colors.onPrimaryContainer else colors.onSurface,
                                )
                                Text(
                                    text = "$nitsVal nits",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) colors.onPrimaryContainer.copy(alpha = 0.8f) else colors.onSurfaceVariant,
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
private fun BrightnessCurveGraph(
    lux: FloatArray,
    activeNits: FloatArray,
    defaultNits: FloatArray,
    minFloorNits: FloatArray,
    maxNits: Float,
    liveLux: Float,
    selectedIndex: Int,
    accent: Color,
    stockColor: Color,
    floorColor: Color,
    gridColor: Color,
    wellColor: Color,
    onSelectPoint: (Int) -> Unit,
    onDragPoint: (Int, Float) -> Unit,
    onDragFinished: () -> Unit,
) {
    val maxLux = max(lux.lastOrNull() ?: 10000f, 100f)
    var draggingIdx by remember { mutableIntStateOf(-1) }
    val latestActiveNits by rememberUpdatedState(activeNits)
    val latestOnSelect by rememberUpdatedState(onSelectPoint)
    val latestOnDrag by rememberUpdatedState(onDragPoint)
    val latestOnDragEnd by rememberUpdatedState(onDragFinished)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(wellColor),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 18.dp)
                .pointerInput(lux, maxNits) {
                    detectTapGestures { offset ->
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        val currentNits = latestActiveNits
                        var bestIdx = 0
                        var bestDist = Float.MAX_VALUE
                        for (i in lux.indices) {
                            val px = luxToNormalizedX(lux[i], maxLux) * w
                            val py = (1f - nitsToNormalizedY(currentNits[i], maxNits)) * h
                            val d = (offset.x - px) * (offset.x - px) + (offset.y - py) * (offset.y - py)
                            if (d < bestDist) {
                                bestDist = d
                                bestIdx = i
                            }
                        }
                        latestOnSelect(bestIdx)
                    }
                }
                .pointerInput(lux, maxNits) {
                    detectDragGestures(
                        onDragStart = { start ->
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val h = size.height.toFloat().coerceAtLeast(1f)
                            val currentNits = latestActiveNits
                            var bestIdx = 0
                            var bestDist = Float.MAX_VALUE
                            for (i in lux.indices) {
                                val px = luxToNormalizedX(lux[i], maxLux) * w
                                val py = (1f - nitsToNormalizedY(currentNits[i], maxNits)) * h
                                val d = (start.x - px) * (start.x - px) + (start.y - py) * (start.y - py)
                                if (d < bestDist) {
                                    bestDist = d
                                    bestIdx = i
                                }
                            }
                            draggingIdx = bestIdx
                            latestOnSelect(bestIdx)
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val idx = draggingIdx
                            if (idx in lux.indices) {
                                val h = size.height.toFloat().coerceAtLeast(1f)
                                val normY = (1f - change.position.y / h).coerceIn(0f, 1f)
                                latestOnDrag(idx, normalizedYToNits(normY, maxNits))
                            }
                        },
                        onDragEnd = {
                            if (draggingIdx >= 0) {
                                draggingIdx = -1
                                latestOnDragEnd()
                            }
                        },
                        onDragCancel = {
                            draggingIdx = -1
                        },
                    )
                },
        ) {
            val w = size.width
            val h = size.height
            if (lux.size < 2 || w <= 0f || h <= 0f) return@Canvas

            // Subtle horizontal & vertical grid lines
            for (step in 1..3) {
                val y = h * step / 4f
                drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
            }
            for (lx in floatArrayOf(10f, 100f, 1000f, 10000f)) {
                if (lx < maxLux) {
                    val x = luxToNormalizedX(lx, maxLux) * w
                    drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1.dp.toPx())
                }
            }

            // Minimum safe floor shaded region
            val floorPath = Path().apply {
                moveTo(0f, h)
                for (i in lux.indices) {
                    val px = luxToNormalizedX(lux[i], maxLux) * w
                    val py = (1f - nitsToNormalizedY(minFloorNits[i], maxNits)) * h
                    lineTo(px, py)
                }
                lineTo(w, h)
                close()
            }
            drawPath(floorPath, color = floorColor)

            // Stock default dashed reference curve
            val stockPath = Path()
            for (i in lux.indices) {
                val px = luxToNormalizedX(lux[i], maxLux) * w
                val py = (1f - nitsToNormalizedY(defaultNits[i], maxNits)) * h
                if (i == 0) stockPath.moveTo(px, py) else stockPath.lineTo(px, py)
            }
            drawPath(
                path = stockPath,
                color = stockColor,
                style = Stroke(
                    width = 1.6.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
                ),
            )

            // Active custom curve fill & stroke
            val pts = Array(lux.size) { i ->
                Offset(
                    luxToNormalizedX(lux[i], maxLux) * w,
                    (1f - nitsToNormalizedY(activeNits[i], maxNits)) * h,
                )
            }
            val curvePath = Path().apply {
                moveTo(pts[0].x, pts[0].y)
                for (i in 0 until pts.size - 1) {
                    val p0 = pts[i]
                    val p1 = pts[i + 1]
                    val midX = (p0.x + p1.x) * 0.5f
                    cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                }
            }
            val fillPath = Path().apply {
                addPath(curvePath)
                lineTo(pts.last().x, h)
                lineTo(pts.first().x, h)
                close()
            }
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(accent.copy(alpha = 0.28f), accent.copy(alpha = 0.02f)),
                    startY = 0f,
                    endY = h,
                ),
            )
            drawPath(
                path = curvePath,
                color = accent,
                style = Stroke(
                    width = 2.6.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )

            // Live ambient light vertical marker
            if (liveLux >= 0f) {
                val lx = luxToNormalizedX(liveLux, maxLux) * w
                val targetNits = interpolateLinear(lux, activeNits, liveLux)
                val ly = (1f - nitsToNormalizedY(targetNits, maxNits)) * h
                drawLine(
                    color = accent.copy(alpha = 0.55f),
                    start = Offset(lx, 0f),
                    end = Offset(lx, h),
                    strokeWidth = 1.4.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
                )
                drawCircle(color = accent.copy(alpha = 0.24f), radius = 11.dp.toPx(), center = Offset(lx, ly))
                drawCircle(color = accent, radius = 4.5.dp.toPx(), center = Offset(lx, ly))
            }

            // Draggable anchor nodes
            pts.forEachIndexed { idx, pt ->
                val isSel = idx == selectedIndex
                if (isSel) {
                    drawCircle(color = accent.copy(alpha = 0.22f), radius = 13.dp.toPx(), center = pt)
                }
                drawCircle(color = wellColor, radius = if (isSel) 7.5.dp.toPx() else 5.5.dp.toPx(), center = pt)
                drawCircle(
                    color = accent,
                    radius = if (isSel) 6.dp.toPx() else 4.dp.toPx(),
                    center = pt,
                    style = if (isSel) Stroke(width = 2.5.dp.toPx()) else Stroke(width = 2.dp.toPx()),
                )
                if (isSel) {
                    drawCircle(color = accent, radius = 3.dp.toPx(), center = pt)
                }
            }
        }
    }
}
