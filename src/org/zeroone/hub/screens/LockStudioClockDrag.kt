/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.positionChanged
import kotlin.math.abs
import kotlin.math.cbrt
import org.zeroone.hub.data.LockStudioConfig

/**
 * The clock while a finger moves or pinches it. Only the clock's layer reads this, so a drag does
 * not recompose or redraw anything, and the config is written once, when the finger lifts.
 */
@Stable
class LockStudioClockDrag {
    var active by mutableStateOf(false)
        private set
    var x by mutableFloatStateOf(0f)
        private set
    var y by mutableFloatStateOf(0f)
        private set
    var scale by mutableFloatStateOf(1f)
        private set

    private var baseX = 0f
    private var baseY = 0f
    private var baseScale = 1f

    /** Where the finger is, before the pull toward the center. */
    private var fingerX = 0f

    val isCentered: Boolean get() = active && x == 0f

    fun start(config: LockStudioConfig) {
        baseX = config.offsetX
        baseY = config.offsetY
        baseScale = config.scale.coerceAtLeast(0.01f)
        x = baseX
        y = baseY
        scale = config.scale
        fingerX = unpull(baseX)
        active = true
    }

    /** [dx] and [dy] are fractions of the screen. Returns true when the clock reaches the center. */
    fun move(dx: Float, dy: Float, zoom: Float): Boolean {
        val wasCentered = isCentered
        // A clock that starts outside the limits, from Auto-fit or a preset, must not jump inside.
        fingerX = (fingerX + dx).coerceIn(minOf(-MAX_X, baseX), maxOf(MAX_X, baseX))
        x = pull(fingerX)
        y = (y + dy).coerceIn(minOf(MIN_Y, baseY), maxOf(MAX_Y, baseY))
        if (zoom != 1f) scale = (scale * zoom).coerceIn(minOf(MIN_SCALE, baseScale), maxOf(MAX_SCALE, baseScale))
        return isCentered && !wasCentered
    }

    fun end() {
        active = false
    }

    /** Moves a layer that was drawn with the config the drag started from. */
    fun GraphicsLayerScope.applyDrag(compactProgress: Float = 0f) {
        if (!active) return
        // The compact clock follows sideways moves only in part, see computePreviewClockPlacement
        val followX = 1f - compactProgress * 0.75f
        translationX += (x - baseX) * followX * size.width
        translationY += (y - baseY) * (1f - compactProgress) * size.height
        transformOrigin = TransformOrigin(0.5f + baseX * followX, 0.5f + baseY)
        scaleX = scale / baseScale
        scaleY = scaleX
    }

    private companion object {
        const val MAX_X = 0.42f
        const val MIN_Y = -0.38f
        const val MAX_Y = 0.40f
        const val MIN_SCALE = 0.50f
        const val MAX_SCALE = 2.0f

        /** Inside this distance the clock is drawn toward the center, without a jump at its edge. */
        const val PULL = 0.035f
        const val CENTERED = 0.0015f

        fun pull(v: Float): Float {
            if (abs(v) >= PULL) return v
            val eased = v * v * v / (PULL * PULL)
            return if (abs(eased) < CENTERED) 0f else eased
        }

        fun unpull(v: Float): Float = if (abs(v) >= PULL) v else cbrt(v * PULL * PULL)
    }
}

/**
 * Drag with one finger, pinch with two. Runs for the whole life of the gesture: [config] is read
 * when it starts, so placing the clock never interrupts it.
 */
suspend fun PointerInputScope.detectClockDrag(
    drag: LockStudioClockDrag,
    config: () -> LockStudioConfig,
    onCenter: () -> Unit,
    onPlaced: (x: Float, y: Float, scale: Float) -> Unit,
) = awaitEachGesture {
    awaitFirstDown(requireUnconsumed = false)
    var pan = Offset.Zero
    var zoom = 1f
    var taken = false
    try {
        do {
            val event = awaitPointerEvent()
            val lost = event.changes.any { it.isConsumed }
            if (!lost) {
                val p = event.calculatePan()
                val z = event.calculateZoom()
                if (!taken) {
                    pan += p
                    zoom *= z
                    val pinched = abs(1f - zoom) * event.calculateCentroidSize(useCurrent = false)
                    if (pan.getDistance() > viewConfiguration.touchSlop || pinched > viewConfiguration.touchSlop) {
                        taken = true
                        drag.start(config())
                    }
                } else if (p != Offset.Zero || z != 1f) {
                    val centered = drag.move(
                        p.x / size.width.coerceAtLeast(1),
                        p.y / size.height.coerceAtLeast(1),
                        z,
                    )
                    if (centered) onCenter()
                }
                if (taken) event.changes.forEach { if (it.positionChanged()) it.consume() }
            }
        } while (!lost && event.changes.any { it.pressed })
        if (taken) onPlaced(drag.x, drag.y, drag.scale)
    } finally {
        // Also when the gesture is cancelled halfway: the clock goes back to its place.
        drag.end()
    }
}
