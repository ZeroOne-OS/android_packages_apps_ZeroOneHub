/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import org.zeroone.hub.data.LockStudioConfig

/**
 * Keeps the clock readable over a depth subject, the way iOS and HyperOS do.
 *
 * The subject may cover at most [MAX_COVER] of the clock. When it covers more, the clock moves
 * up or down a little and, if needed, shrinks a little; when no nearby placement works, the
 * clock goes in front of the subject (depth off over the clock) instead of being hidden.
 */
object LockStudioDepthFit {
    const val MAX_COVER = 0.33f

    /** Past this coverage even the best placement leaves the clock hard to read. */
    private const val FRONT_COVER = 0.55f
    private const val GRID_W = 108
    private val SCALES = floatArrayOf(1f, 0.94f, 0.88f, 0.82f, 0.76f)
    private const val MAX_STEPS = 24
    private const val STEP = 0.01f

    /** The cutout's alpha on a small screen-shaped grid, placed as the lockscreen draws it. */
    class SubjectGrid(val w: Int, val h: Int, val alpha: FloatArray)

    data class Fit(val dy: Float, val scale: Float, val front: Boolean, val coverage: Float)

    /**
     * Draws [subject] the way the lockscreen does (ContentScale.Crop to the screen, then the
     * depth scale around the centre and the depth offset) onto a [GRID_W]-wide grid.
     */
    fun buildGrid(
        subject: Bitmap,
        screenW: Int,
        screenH: Int,
        depthScale: Float,
        depthOffsetX: Float,
        depthOffsetY: Float,
    ): SubjectGrid {
        val gw = GRID_W
        val gh = max(1, (GRID_W * screenH.toFloat() / screenW.coerceAtLeast(1)).roundToInt())
        val bw = subject.width.coerceAtLeast(1).toFloat()
        val bh = subject.height.coerceAtLeast(1).toFloat()
        val crop = max(gw / bw, gh / bh)
        val m = Matrix().apply {
            setScale(crop, crop)
            postTranslate((gw - bw * crop) / 2f, (gh - bh * crop) / 2f)
            postScale(depthScale, depthScale, gw / 2f, gh / 2f)
            postTranslate(gw * depthOffsetX, gh * depthOffsetY)
        }
        val small = Bitmap.createBitmap(gw, gh, Bitmap.Config.ARGB_8888)
        Canvas(small).drawBitmap(subject, m, Paint(Paint.FILTER_BITMAP_FLAG))
        val px = IntArray(gw * gh)
        small.getPixels(px, 0, gw, 0, 0, gw, gh)
        small.recycle()
        return SubjectGrid(gw, gh, FloatArray(px.size) { (px[it] ushr 24) / 255f })
    }

    /** Share of the clock box (0..1) the subject covers, for [config] as it is drawn. */
    fun coverage(config: LockStudioConfig, grid: SubjectGrid, screenW: Float, screenH: Float, density: Float): Float {
        val box = lockStudioClockBox(config, screenW, screenH, density)
        val sx = grid.w / screenW
        val sy = grid.h / screenH
        val x0 = (box.left * sx).toInt().coerceIn(0, grid.w - 1)
        val x1 = (box.right * sx).toInt().coerceIn(x0 + 1, grid.w)
        val y0 = (box.top * sy).toInt().coerceIn(0, grid.h - 1)
        val y1 = (box.bottom * sy).toInt().coerceIn(y0 + 1, grid.h)
        var covered = 0
        var total = 0
        for (y in y0 until y1) {
            val row = y * grid.w
            for (x in x0 until x1) {
                total++
                if (grid.alpha[row + x] >= 0.5f) covered++
            }
        }
        return if (total == 0) 0f else covered.toFloat() / total
    }

    /**
     * Finds the smallest move or shrink of the clock that keeps coverage at or under
     * [MAX_COVER]. [base] is the person's own placement (no fit applied).
     */
    fun fit(base: LockStudioConfig, grid: SubjectGrid, screenW: Float, screenH: Float, density: Float): Fit {
        val plain = base.copy(fitDy = 0f, fitScale = 1f, fitFront = false, fitManual = false)
        val start = coverage(plain, grid, screenW, screenH, density)
        if (start <= MAX_COVER) return Fit(0f, 1f, false, start)

        // Stay clear of the status bar and the notifications, unless the person put it there.
        val baseBox = lockStudioClockBox(plain, screenW, screenH, density)
        val topLimit = min(52f * density, baseBox.top)
        val bottomLimit = max(screenH * 0.70f, baseBox.bottom)
        var best: Fit? = null
        var bestCost = Float.MAX_VALUE
        var leastDy = 0f
        var leastScale = 1f
        var least = start
        for (s in SCALES) {
            for (step in 0..MAX_STEPS) {
                // Try up before down at each distance: subjects mostly rise from the bottom.
                for (sign in intArrayOf(-1, 1)) {
                    if (step == 0 && sign > 0) continue
                    val dy = sign * step * STEP
                    val y = base.offsetY + dy
                    if (y < -0.42f || y > 0.42f) continue
                    val cand = plain.copy(offsetY = y, scale = (base.scale * s).coerceIn(0.45f, 2.2f))
                    val box = lockStudioClockBox(cand, screenW, screenH, density)
                    if (box.top < topLimit || box.bottom > bottomLimit) continue
                    val c = coverage(cand, grid, screenW, screenH, density)
                    if (c < least) {
                        least = c
                        leastDy = dy
                        leastScale = s
                    }
                    if (c <= MAX_COVER) {
                        val cost = abs(dy) + (1f - s) * 0.6f
                        if (cost < bestCost) {
                            bestCost = cost
                            best = Fit(dy, s, false, c)
                        }
                    }
                }
            }
        }
        best?.let { return it }
        return if (least > FRONT_COVER) {
            Fit(0f, 1f, true, start)
        } else {
            Fit(leastDy, leastScale, false, least)
        }
    }
}
