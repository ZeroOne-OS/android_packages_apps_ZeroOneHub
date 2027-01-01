/*
 * SPDX-FileCopyrightText: 2026 bezke
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** The styles that ElectronBeam draws; the ones below are a part of the shader of ColorFade. */
internal const val FIRST_SCREEN_OFF_EFFECT = 12

// Where most phones have the power button: on the right, a bit above the middle
private const val POWER_BUTTON_Y = 0.38f

/**
 * A rough picture of the screen-off effects of ElectronBeam. All but the first start at the power
 * button.
 */
internal fun DrawScope.drawScreenOffEffectPreview(p: Float, style: Int, accent: Color, secondary: Color) {
    val w = size.width
    val h = size.height
    val button = Offset(w, h * POWER_BUTTON_Y)
    val far = hypot(w, h * (1f - POWER_BUTTON_Y))
    // Like the animator of the screen: slow, fast, slow
    val t = smoothstep(0f, 1f, p)
    val lv = 1f - t
    fun DrawScope.screen(alpha: Float = 1f) =
        drawMiniPhoneContent(accent, secondary, isLockscreen = false, alpha = alpha.coerceIn(0f, 1f))

    if (t >= 0.995f) return
    when (style) {
        12 -> { // Desaturate
            val color = ColorMatrix().apply { setToSaturation(smoothstep(0.35f, 1f, lv)) }
            withColors(color) { screen() }
            drawRect(Color.Black.copy(alpha = 1f - smoothstep(0f, 0.65f, lv)))
        }
        13 -> { // Power button black hole
            val s = (1f - t * (0.65f + 0.35f * t)).coerceAtLeast(0.01f)
            withTransform({
                rotate(-38f * smoothstep(0f, 0.85f, t), button)
                scale(s, s * (1f - 0.35f * t), button)
            }) { clipRect(0f, 0f, w, h) { screen() } }
            drawRect(Color.Black.copy(alpha = smoothstep(0.68f, 0.98f, t)))
            drawCircle(Color.Black, radius = w * 0.09f * smoothstep(0.15f, 0.9f, t), center = button)
        }
        14 -> { // Burn
            val r = far * 1.1f * t
            outsideOf(button, r) { screen() }
            val out = 1f - smoothstep(0.9f, 1f, t)
            if (t > 0.01f) {
                drawCircle(accent.copy(alpha = 0.35f * out), r, button, style = Stroke(w * 0.11f))
                drawCircle(accent.copy(alpha = out), r, button, style = Stroke(w * 0.035f))
                drawCircle(Color(0xFFFFF5E0).copy(alpha = 0.8f * out), r, button, style = Stroke(w * 0.01f))
            }
        }
        15 -> { // Particles
            val r = far * 1.35f * t
            outsideOf(button, r) { screen() }
            for (i in 0 until 260) {
                val from = Offset(w * random(i, 1), h * random(i, 2))
                val age = r - hypot(from.x - button.x, from.y - button.y)
                val life = age / (far * 0.3f)
                if (life <= 0f || life >= 1f) continue
                drawCircle(
                    color = (if (i % 3 == 0) accent else if (i % 3 == 1) secondary else Color.White).copy(alpha = 1f - life),
                    radius = w * 0.016f * (1f - 0.5f * life),
                    center = from + Offset(-w * 0.14f * life * random(i, 3), -h * 0.12f * life * random(i, 4)),
                )
            }
        }
        16 -> shatter(t, button, far, accent) { screen() }
        17 -> { // Neon outlines
            screen(1f - smoothstep(0f, 0.4f, t))
            val glow = smoothstep(0f, 0.25f, t) * (1f - smoothstep(0.55f, 1f, t))
            outlines(accent.copy(alpha = glow), w * 0.018f)
            outlines(Color.White.copy(alpha = 0.7f * glow), w * 0.005f)
        }
        18 -> { // Halftone
            screen(1f - smoothstep(0f, 0.3f, t))
            val cols = 13
            val step = w / cols
            for (row in 0..(h / step).toInt()) {
                for (col in 0 until cols) {
                    val at = Offset((col + 0.5f) * step, (row + 0.5f) * step)
                    val near = hypot(at.x - button.x, at.y - button.y) / far
                    val local = ((t - near * 0.4f) / 0.6f).coerceIn(0f, 1f)
                    val ink = smoothstep(0f, 0.3f, local)
                    val dot = step * 0.48f * (1f - smoothstep(0.35f, 1f, local)) * (0.6f + 0.4f * random(row, col))
                    if (ink > 0f && dot > 0.3f) drawCircle(accent.copy(alpha = ink), dot, at)
                }
            }
        }
        19 -> { // Flash
            screen()
            drawRect(Color.White.copy(alpha = smoothstep(0f, 0.4f, t)))
            drawRect(accent.copy(alpha = smoothstep(0.35f, 0.65f, t)))
            drawRect(Color.Black.copy(alpha = smoothstep(0.55f, 1f, t)))
        }
        20 -> { // Thermal camera: bright is hot, and everything cools down
            val heat = 1f - smoothstep(0.25f, 1f, t)
            val mix = smoothstep(0f, 0.3f, t)
            withColors(thermal(mix, heat)) { screen() }
        }
        21 -> peel(t, accent) { screen() }
        else -> { // 22: Ripple
            val r = far * 1.1f * t
            outsideOf(button, r) { screen() }
            val out = 1f - smoothstep(0.85f, 1f, t)
            for (ring in 0..3) {
                val wave = r + ring * w * 0.11f
                val alpha = (0.75f - 0.18f * ring) * out * smoothstep(0f, 0.1f, t)
                drawCircle(
                    color = (if (ring == 0) accent else Color.White).copy(alpha = alpha),
                    radius = wave,
                    center = button,
                    style = Stroke(w * (0.03f - 0.006f * ring)),
                )
            }
        }
    }
}

/** The same number between 0 and 1 for the same seed, so that a piece stays itself in every frame. */
private fun random(a: Int, b: Int): Float {
    var x = a * 73856093 xor b * 19349663
    x = x xor (x ushr 13)
    x *= 0x5bd1e995
    x = x xor (x ushr 15)
    return (x and 0xFFFF) / 65536f
}

private fun DrawScope.outsideOf(center: Offset, radius: Float, content: DrawScope.() -> Unit) {
    val hole = Path().apply {
        addOval(Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius))
    }
    clipPath(hole, ClipOp.Difference, content)
}

private fun DrawScope.withColors(matrix: ColorMatrix, content: DrawScope.() -> Unit) {
    val canvas = drawContext.canvas
    canvas.saveLayer(
        Rect(0f, 0f, size.width, size.height),
        Paint().apply { colorFilter = ColorFilter.colorMatrix(matrix) },
    )
    content()
    canvas.restore()
}

/** From the real colours ([mix] 0) to the ones of a thermal camera (1) that shows less and less [heat]. */
private fun thermal(mix: Float, heat: Float): ColorMatrix {
    val luma = floatArrayOf(0.2126f, 0.7152f, 0.0722f)
    // How much red, green and blue a bright spot gets, and what is there without any light
    val gain = floatArrayOf(1.9f, 1.5f, -0.3f)
    val base = floatArrayOf(20f, -75f, 110f)
    val values = FloatArray(20)
    for (out in 0..2) {
        for (from in 0..2) {
            values[out * 5 + from] = mix * heat * gain[out] * luma[from] + if (out == from) 1f - mix else 0f
        }
        values[out * 5 + 4] = mix * heat * base[out]
    }
    values[18] = 1f
    return ColorMatrix(values)
}

private fun DrawScope.shatter(
    t: Float,
    from: Offset,
    far: Float,
    accent: Color,
    content: DrawScope.() -> Unit,
) {
    val sectors = 12
    val rings = 4
    // Only the left half of the circle is on the screen
    fun corner(ring: Int, sector: Int): Offset {
        val loose = if (ring == 0 || ring == rings) 0f else random(ring, sector) - 0.5f
        val turn = if (sector == 0 || sector == sectors) 0f else loose * 0.5f
        val angle = PI.toFloat() * (0.5f + (sector + turn) / sectors)
        val radius = far * 1.3f * (ring.toFloat() / rings) * (1f + loose * 0.2f)
        return from + Offset(cos(angle) * radius, sin(angle) * radius)
    }
    for (ring in 0 until rings) {
        for (sector in 0 until sectors) {
            val corners = listOf(corner(ring, sector), corner(ring + 1, sector), corner(ring + 1, sector + 1), corner(ring, sector + 1))
            val middle = Offset(corners.sumOf { it.x.toDouble() }.toFloat() / 4f, corners.sumOf { it.y.toDouble() }.toFloat() / 4f)
            val delay = 0.45f * ring / rings
            val fall = ((t - delay) / (1f - delay)).coerceIn(0f, 1f)
            val piece = Path().apply {
                moveTo(corners[0].x, corners[0].y)
                corners.drop(1).forEach { lineTo(it.x, it.y) }
                close()
            }
            val turn = (random(ring, sector + 20) - 0.5f) * 150f * fall
            val s = (1f - 0.75f * fall).coerceAtLeast(0.01f)
            withTransform({
                translate((random(sector, ring + 40) - 0.7f) * size.width * 0.35f * fall, size.height * 0.5f * fall * fall)
                rotate(turn, middle)
                scale(s, s, middle)
            }) {
                clipPath(piece, ClipOp.Intersect, content)
                drawPath(piece, Color.Black.copy(alpha = smoothstep(0.2f, 1f, fall)))
                drawPath(piece, accent.copy(alpha = smoothstep(0f, 0.08f, t) * (1f - fall) * 0.8f), style = Stroke(1.5f))
            }
        }
    }
}

/** The edges that [drawMiniPhoneContent] has on the home screen. */
private fun DrawScope.outlines(color: Color, width: Float) {
    val w = size.width
    val h = size.height
    fun box(x: Float, y: Float, bw: Float, bh: Float) =
        drawRect(color, Offset(x, y), Size(bw, bh), style = Stroke(width))
    box(w * 0.10f, h * 0.14f, w * 0.80f, h * 0.20f)
    val icon = w * 0.145f
    val gap = (w * 0.80f - 4 * icon) / 3
    for (row in 0..1) {
        for (col in 0..3) box(w * 0.10f + col * (icon + gap), h * 0.44f + row * (icon + h * 0.055f), icon, icon)
    }
    box(w * 0.09f, h * 0.82f, w * 0.82f, h * 0.11f)
}

/** The picture is peeled off from the corner at the power button to the one across. */
private fun DrawScope.peel(t: Float, accent: Color, content: DrawScope.() -> Unit) {
    val w = size.width
    val h = size.height
    val length = hypot(w, h)
    val dir = Offset(-w / length, h / length)
    val side = Offset(-dir.y, dir.x)
    val curl = w * 0.2f
    val front = -curl + (length + 2f * curl) * t
    fun band(from: Float, to: Float) = Path().apply {
        fun point(along: Float, across: Float) =
            Offset(w, 0f) + dir * along + side * across
        val a = point(from, -length)
        val b = point(from, length)
        val c = point(to, length)
        val d = point(to, -length)
        moveTo(a.x, a.y)
        lineTo(b.x, b.y)
        lineTo(c.x, c.y)
        lineTo(d.x, d.y)
        close()
    }
    clipPath(band(front, length + 2f * curl), ClipOp.Intersect, content)
    drawPath(band(front, front + curl * 0.5f), Color.Black.copy(alpha = 0.3f))
    // The back of the picture, lighter where it bends
    drawPath(band(front - curl * 0.5f, front), accent)
    drawPath(band(front - curl * 0.32f, front - curl * 0.12f), Color.White.copy(alpha = 0.35f))
}
