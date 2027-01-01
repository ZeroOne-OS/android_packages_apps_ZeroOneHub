/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.AccelerateInterpolator
import android.view.animation.AnticipateInterpolator
import android.view.animation.AnticipateOvershootInterpolator
import android.view.animation.BounceInterpolator
import android.view.animation.DecelerateInterpolator
import android.view.animation.Interpolator
import android.view.animation.OvershootInterpolator
import android.view.animation.PathInterpolator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin
import kotlinx.coroutines.delay
import org.zeroone.hub.R
import org.zeroone.hub.ui.rememberHubSerenePalette

internal enum class AppPreviewMode { OPEN, CLOSE, ACTIVITY }

internal fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
    val t = ((x - edge0) / (edge1 - edge0).coerceAtLeast(1e-5f)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/**
 * Interactive mini-phone live preview for all 12 Screen-Off and 12 Screen-On shaders.
 * Tapping anywhere on the stage immediately replays the selected animation.
 */
@Composable
internal fun ScreenPowerPreviewStage(
    isScreenOn: Boolean,
    style: Int,
    styleName: String,
    replayToken: Int,
    onReplay: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val progress = remember { Animatable(0f) }

    LaunchedEffect(isScreenOn, style, replayToken) {
        while (true) {
            progress.snapTo(0f)
            delay(320)
            val dur = if (isScreenOn) {
                if (style == 0) 90 else 650
            } else {
                680
            }
            progress.animateTo(1f, tween(durationMillis = dur, easing = LinearEasing))
            delay(1150)
        }
    }

    val p = progress.value
    val accent = colors.primary
    val secondary = colors.tertiary

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(30.dp))
            .clickable(onClick = onReplay),
        shape = RoundedCornerShape(30.dp),
        color = rememberHubSerenePalette().card,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 18.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Mini phone bezel
            Box(
                modifier = Modifier
                    .width(124.dp)
                    .height(220.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFF06070A))
                    .border(2.5.dp, colors.outlineVariant.copy(alpha = 0.7f), RoundedCornerShape(24.dp)),
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(3.dp).clip(RoundedCornerShape(20.dp))) {
                    if (!isScreenOn) {
                        drawScreenOffPreview(p = p, style = style, accent = accent, secondary = secondary)
                    } else {
                        drawScreenOnPreview(p = p, style = style, accent = accent, secondary = secondary)
                    }
                }
                // Mini camera pill
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 7.dp)
                        .size(width = 24.dp, height = 6.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.85f)),
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = styleName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
                Text(
                    text = "·",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                Icon(
                    imageVector = Icons.Rounded.Replay,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = stringResource(R.string.anim_tap_replay),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.primary,
                )
            }
        }
    }
}

internal fun DrawScope.drawMiniPhoneContent(
    accent: Color,
    secondary: Color,
    isLockscreen: Boolean,
    alpha: Float = 1f,
) {
    val w = size.width
    val h = size.height
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(
                Color(0xFF192447).copy(alpha = alpha),
                accent.copy(alpha = 0.72f * alpha),
                secondary.copy(alpha = 0.65f * alpha),
                Color(0xFF141827).copy(alpha = alpha),
            ),
            start = Offset(0f, 0f),
            end = Offset(w, h),
        ),
    )
    // Ambient orbs
    drawCircle(
        color = Color.White.copy(alpha = 0.16f * alpha),
        radius = w * 0.45f,
        center = Offset(w * 0.25f, h * 0.26f),
    )
    drawCircle(
        color = accent.copy(alpha = 0.28f * alpha),
        radius = w * 0.38f,
        center = Offset(w * 0.82f, h * 0.68f),
    )

    if (isLockscreen) {
        // Stylized lockscreen clock bars
        val cx = w * 0.5f
        drawRoundRect(
            color = Color.White.copy(alpha = 0.92f * alpha),
            topLeft = Offset(cx - w * 0.26f, h * 0.18f),
            size = Size(w * 0.52f, h * 0.12f),
            cornerRadius = CornerRadius(10f, 10f),
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.60f * alpha),
            topLeft = Offset(cx - w * 0.18f, h * 0.33f),
            size = Size(w * 0.36f, h * 0.032f),
            cornerRadius = CornerRadius(6f, 6f),
        )
        // Lockscreen notification pill
        drawRoundRect(
            color = Color.White.copy(alpha = 0.22f * alpha),
            topLeft = Offset(w * 0.12f, h * 0.44f),
            size = Size(w * 0.76f, h * 0.14f),
            cornerRadius = CornerRadius(14f, 14f),
        )
        // Fingerprint ring at bottom
        drawCircle(
            color = Color.White.copy(alpha = 0.78f * alpha),
            radius = w * 0.09f,
            center = Offset(cx, h * 0.84f),
            style = Stroke(width = 2.4f),
        )
    } else {
        // Homescreen widget + colorful app icons
        drawRoundRect(
            color = Color.White.copy(alpha = 0.24f * alpha),
            topLeft = Offset(w * 0.10f, h * 0.14f),
            size = Size(w * 0.80f, h * 0.20f),
            cornerRadius = CornerRadius(16f, 16f),
        )
        val iconColors = listOf(
            Color(0xFF42A5F5), Color(0xFF66BB6A), Color(0xFFFFA726), Color(0xFFEF5350),
            Color(0xFFAB47BC), Color(0xFF26C6DA), Color(0xFFFFEE58), Color(0xFFEC407A),
        )
        val cols = 4
        val iconSz = w * 0.145f
        val gapX = (w - w * 0.20f - cols * iconSz) / (cols - 1)
        for (r in 0..1) {
            for (c in 0 until cols) {
                val ix = w * 0.10f + c * (iconSz + gapX)
                val iy = h * 0.44f + r * (iconSz + h * 0.055f)
                drawRoundRect(
                    color = iconColors[r * cols + c].copy(alpha = alpha),
                    topLeft = Offset(ix, iy),
                    size = Size(iconSz, iconSz),
                    cornerRadius = CornerRadius(iconSz * 0.30f, iconSz * 0.30f),
                )
            }
        }
        // Bottom dock
        drawRoundRect(
            color = Color.White.copy(alpha = 0.20f * alpha),
            topLeft = Offset(w * 0.09f, h * 0.82f),
            size = Size(w * 0.82f, h * 0.11f),
            cornerRadius = CornerRadius(16f, 16f),
        )
    }
}

private fun DrawScope.drawScreenOffPreview(p: Float, style: Int, accent: Color, secondary: Color) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f
    val cy = h * 0.5f
    val lv = (1f - p).coerceIn(0f, 1f)
    drawRect(Color.Black)

    if (style >= FIRST_SCREEN_OFF_EFFECT) {
        drawScreenOffEffectPreview(p, style, accent, secondary)
        return
    }
    when (style) {
        0 -> { // Smooth Fade
            drawMiniPhoneContent(accent, secondary, isLockscreen = false, alpha = lv * lv)
        }
        1 -> { // CRT TV Horizontal
            val sy = (1f - smoothstep(0f, 0.62f, p) * 0.985f).coerceIn(0.008f, 1f)
            val sx = (1f - smoothstep(0.55f, 0.96f, p) * 0.992f).coerceIn(0.006f, 1f)
            val fade = 1f - smoothstep(0.90f, 1f, p)
            withTransform({ scale(sx, sy, Offset(cx, cy)) }) {
                drawMiniPhoneContent(accent, secondary, isLockscreen = false, alpha = fade)
            }
            val lineGlow = smoothstep(0.42f, 0.68f, p) * (1f - smoothstep(0.75f, 1f, p))
            if (lineGlow > 0.01f) {
                val halfW = w * 0.5f * sx
                drawRect(
                    color = Color(0xFFEAF4FF).copy(alpha = (lineGlow * 0.95f).coerceIn(0f, 1f)),
                    topLeft = Offset(cx - halfW, cy - 2f),
                    size = Size(halfW * 2f, 4f),
                )
            }
            val dotGlow = smoothstep(0.65f, 0.85f, p) * (1f - smoothstep(0.88f, 1f, p))
            if (dotGlow > 0.01f) {
                drawCircle(
                    color = Color.White.copy(alpha = dotGlow.coerceIn(0f, 1f)),
                    radius = 8f * dotGlow,
                    center = Offset(cx, cy),
                )
            }
        }
        2 -> { // Scale Down
            val s = max(0.02f, lv * lv)
            withTransform({ scale(s, s, Offset(cx, cy)) }) {
                drawMiniPhoneContent(accent, secondary, isLockscreen = false, alpha = lv)
            }
        }
        3 -> { // CRT Vertical
            val sx = (1f - smoothstep(0f, 0.62f, p) * 0.985f).coerceIn(0.008f, 1f)
            val sy = (1f - smoothstep(0.55f, 0.96f, p) * 0.992f).coerceIn(0.006f, 1f)
            val fade = 1f - smoothstep(0.90f, 1f, p)
            withTransform({ scale(sx, sy, Offset(cx, cy)) }) {
                drawMiniPhoneContent(accent, secondary, isLockscreen = false, alpha = fade)
            }
            val beamGlow = smoothstep(0.42f, 0.68f, p) * (1f - smoothstep(0.78f, 1f, p))
            if (beamGlow > 0.01f) {
                val halfH = h * 0.5f * sy
                drawRect(
                    color = Color(0xFFEAF4FF).copy(alpha = beamGlow.coerceIn(0f, 1f)),
                    topLeft = Offset(cx - 2f, cy - halfH),
                    size = Size(4f, halfH * 2f),
                )
            }
        }
        4 -> { // Iris / Black Hole
            val maxR = hypot(cx, cy) + 4f
            val r = maxR * (1f - smoothstep(0f, 0.96f, p))
            if (r > 0.5f) {
                val circle = Path().apply {
                    addOval(Rect(cx - r, cy - r, cx + r, cy + r))
                }
                clipPath(circle) {
                    val pull = 1f - 0.12f * p
                    withTransform({ scale(pull, pull, Offset(cx, cy)) }) {
                        drawMiniPhoneContent(accent, secondary, isLockscreen = false)
                    }
                }
                val rimAlpha = smoothstep(0.05f, 0.35f, p) * (1f - smoothstep(0.85f, 1f, p)) * 0.7f
                drawCircle(
                    color = Color(0xFFA6CCFF).copy(alpha = rimAlpha),
                    radius = r,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.5f),
                )
            }
        }
        5 -> { // Horizontal Curtains
            val halfW = cx * (1f - smoothstep(0f, 0.95f, p))
            if (halfW > 0.5f) {
                clipRect(left = cx - halfW, top = 0f, right = cx + halfW, bottom = h) {
                    drawMiniPhoneContent(accent, secondary, isLockscreen = false, alpha = 0.35f + 0.65f * lv)
                }
            }
        }
        6 -> { // Vertical Shutters
            val halfH = cy * (1f - smoothstep(0f, 0.95f, p))
            if (halfH > 0.5f) {
                clipRect(left = 0f, top = cy - halfH, right = w, bottom = cy + halfH) {
                    drawMiniPhoneContent(accent, secondary, isLockscreen = false, alpha = 0.35f + 0.65f * lv)
                }
            }
        }
        7 -> { // Split Doors
            val shift = smoothstep(0f, 0.96f, p) * cx * 1.04f
            val a = 0.25f + 0.75f * lv
            clipRect(left = 0f, top = 0f, right = (cx - shift).coerceAtLeast(0f), bottom = h) {
                withTransform({ translate(left = -shift) }) {
                    drawMiniPhoneContent(accent, secondary, isLockscreen = false, alpha = a)
                }
            }
            clipRect(left = (cx + shift).coerceAtMost(w), top = 0f, right = w, bottom = h) {
                withTransform({ translate(left = shift) }) {
                    drawMiniPhoneContent(accent, secondary, isLockscreen = false, alpha = a)
                }
            }
        }
        8 -> { // Venetian Blinds (10 slats)
            val slats = 10
            val slatH = h / slats
            val openH = slatH * (1f - smoothstep(0f, 0.96f, p))
            val a = 0.3f + 0.7f * lv
            if (openH > 0.4f) {
                val path = Path()
                for (i in 0 until slats) {
                    val midY = i * slatH + slatH * 0.5f
                    path.addRect(Rect(0f, midY - openH * 0.5f, w, midY + openH * 0.5f))
                }
                clipPath(path) {
                    drawMiniPhoneContent(accent, secondary, isLockscreen = false, alpha = a)
                }
            }
        }
        9 -> { // Vortex Swirl
            val angle = p * p * 240f
            val s = max(0.04f, 1f - p * 0.92f)
            withTransform({
                rotate(angle, Offset(cx, cy))
                scale(s, s, Offset(cx, cy))
            }) {
                drawMiniPhoneContent(accent, secondary, isLockscreen = false, alpha = lv * lv)
            }
        }
        10 -> { // Diamond Collapse
            val maxD = cx + cy + 6f
            val r = maxD * (1f - smoothstep(0f, 0.96f, p))
            if (r > 0.5f) {
                val diamond = Path().apply {
                    moveTo(cx, cy - r)
                    lineTo(cx + r, cy)
                    lineTo(cx, cy + r)
                    lineTo(cx - r, cy)
                    close()
                }
                clipPath(diamond) {
                    drawMiniPhoneContent(accent, secondary, isLockscreen = false)
                }
                val rimAlpha = smoothstep(0.05f, 0.35f, p) * (1f - smoothstep(0.85f, 1f, p)) * 0.65f
                drawPath(diamond, color = Color(0xFFBBD8FF).copy(alpha = rimAlpha), style = Stroke(2.2f))
            }
        }
        else -> { // 11: Matrix / Glitch Scanlines
            val bands = 22
            val bh = h / bands
            for (i in 0 until bands) {
                val hash = abs(sin(i * 127.1f + 311.7f) * 43758.5453f) % 1f
                if (p * 1.15f < hash + 0.15f) {
                    val jitter = (hash - 0.5f) * w * 0.16f * smoothstep(0.15f, 0.9f, p)
                    val top = i * bh
                    clipRect(0f, top, w, top + bh * 0.82f) {
                        withTransform({ translate(left = jitter) }) {
                            drawMiniPhoneContent(accent, secondary, isLockscreen = false, alpha = lv)
                        }
                    }
                    if (p > 0.15f) {
                        drawRect(
                            color = Color(0xFF00E5FF).copy(alpha = 0.25f * p * lv),
                            topLeft = Offset((jitter + 4f).coerceIn(0f, w), top),
                            size = Size(w * 0.3f, 2f),
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawScreenOnPreview(p: Float, style: Int, accent: Color, secondary: Color) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f
    val cy = h * 0.5f

    // Live lockscreen underneath
    drawMiniPhoneContent(accent, secondary, isLockscreen = true, alpha = 1f)
    if (style == 0) {
        // Off / Instant
        if (p < 0.08f) drawRect(Color.Black)
        return
    }

    val fadeEnd = 1f - smoothstep(0.95f, 1f, p)
    val glowColor = Color(0xFFC7E0FF)

    when (style) {
        1 -> { // Soft Fade In
            drawRect(Color.Black.copy(alpha = (1f - p) * (1f - p)))
        }
        2 -> { // CRT Warm-Up
            val halfW = cx * smoothstep(0f, 0.42f, p)
            val halfH = cy * smoothstep(0.32f, 0.96f, p).coerceAtLeast(0.01f)
            val full = Path().apply { addRect(Rect(0f, 0f, w, h)) }
            val hole = Path().apply {
                addRect(Rect(cx - halfW, cy - halfH, cx + halfW, cy + halfH))
            }
            val mask = Path.combine(PathOperation.Difference, full, hole)
            drawPath(mask, Color.Black.copy(alpha = fadeEnd))
            val lineA = (1f - smoothstep(0.45f, 0.85f, p)) * 0.9f
            if (lineA > 0.01f) {
                drawRect(
                    color = glowColor.copy(alpha = lineA),
                    topLeft = Offset(cx - halfW, cy - 2f),
                    size = Size(halfW * 2f, 4f),
                )
            }
        }
        3 -> { // Iris Reveal
            val maxR = hypot(cx, cy) + 6f
            val r = maxR * smoothstep(0f, 0.96f, p)
            val full = Path().apply { addRect(Rect(0f, 0f, w, h)) }
            val hole = Path().apply { addOval(Rect(cx - r, cy - r, cx + r, cy + r)) }
            val mask = Path.combine(PathOperation.Difference, full, hole)
            drawPath(mask, Color.Black.copy(alpha = fadeEnd))
            val rimA = smoothstep(0.02f, 0.18f, p) * (1f - smoothstep(0.82f, 1f, p)) * 0.7f
            drawCircle(glowColor.copy(alpha = rimA), radius = r, center = Offset(cx, cy), style = Stroke(2.6f))
        }
        4 -> { // Radial Bloom
            val maxR = hypot(cx, cy) * 1.25f
            val r = (maxR * p).coerceAtLeast(1f)
            drawRect(
                brush = Brush.radialGradient(
                    0f to Color.Transparent,
                    0.75f to glowColor.copy(alpha = 0.25f * (1f - p)),
                    1f to Color.Black.copy(alpha = (1f - smoothstep(0.82f, 1f, p))),
                    center = Offset(cx, cy),
                    radius = r,
                ),
            )
        }
        5 -> { // Curtains Open
            val halfW = cx * smoothstep(0f, 0.96f, p)
            drawRect(Color.Black.copy(alpha = fadeEnd), Offset(0f, 0f), Size((cx - halfW).coerceAtLeast(0f), h))
            drawRect(Color.Black.copy(alpha = fadeEnd), Offset(cx + halfW, 0f), Size((cx - halfW).coerceAtLeast(0f), h))
            val edgeA = (1f - p) * 0.55f
            drawLine(glowColor.copy(alpha = edgeA), Offset(cx - halfW, 0f), Offset(cx - halfW, h), strokeWidth = 2.2f)
            drawLine(glowColor.copy(alpha = edgeA), Offset(cx + halfW, 0f), Offset(cx + halfW, h), strokeWidth = 2.2f)
        }
        6 -> { // Shutters Open
            val halfH = cy * smoothstep(0f, 0.96f, p)
            drawRect(Color.Black.copy(alpha = fadeEnd), Offset(0f, 0f), Size(w, (cy - halfH).coerceAtLeast(0f)))
            drawRect(Color.Black.copy(alpha = fadeEnd), Offset(0f, cy + halfH), Size(w, (cy - halfH).coerceAtLeast(0f)))
            val edgeA = (1f - p) * 0.55f
            drawLine(glowColor.copy(alpha = edgeA), Offset(0f, cy - halfH), Offset(w, cy - halfH), strokeWidth = 2.2f)
            drawLine(glowColor.copy(alpha = edgeA), Offset(0f, cy + halfH), Offset(w, cy + halfH), strokeWidth = 2.2f)
        }
        7 -> { // Diamond Reveal
            val maxD = cx + cy + 6f
            val r = maxD * smoothstep(0f, 0.96f, p)
            val full = Path().apply { addRect(Rect(0f, 0f, w, h)) }
            val diamond = Path().apply {
                moveTo(cx, cy - r)
                lineTo(cx + r, cy)
                lineTo(cx, cy + r)
                lineTo(cx - r, cy)
                close()
            }
            val mask = Path.combine(PathOperation.Difference, full, diamond)
            drawPath(mask, Color.Black.copy(alpha = fadeEnd))
            drawPath(diamond, glowColor.copy(alpha = (1f - p) * 0.65f), style = Stroke(2.4f))
        }
        8 -> { // Venetian Blinds Open
            val slats = 10
            val slatH = h / slats
            val closedHalf = slatH * 0.5f * (1f - smoothstep(0f, 0.96f, p))
            if (closedHalf > 0.3f) {
                for (i in 0 until slats) {
                    val top = i * slatH
                    val bot = top + slatH
                    drawRect(Color.Black.copy(alpha = fadeEnd), Offset(0f, top), Size(w, closedHalf))
                    drawRect(Color.Black.copy(alpha = fadeEnd), Offset(0f, bot - closedHalf), Size(w, closedHalf))
                }
            }
        }
        9 -> { // Diagonal Sweep
            val edge = (w + h) * (p * 1.15f - 0.08f)
            val cover = Path().apply {
                moveTo(edge, 0f)
                lineTo(w + h, 0f)
                lineTo(w + h, h)
                lineTo(0f, h)
                lineTo(0f, edge)
                close()
            }
            drawPath(cover, Color.Black.copy(alpha = fadeEnd))
            val glowA = (1f - smoothstep(0.85f, 1f, p)) * 0.65f
            drawLine(glowColor.copy(alpha = glowA), Offset(edge, 0f), Offset(0f, edge), strokeWidth = 3f)
        }
        10 -> { // Ripple Ring
            val maxR = hypot(cx, cy) + 12f
            val r = maxR * p
            val full = Path().apply { addRect(Rect(0f, 0f, w, h)) }
            val hole = Path().apply { addOval(Rect(cx - r, cy - r, cx + r, cy + r)) }
            val mask = Path.combine(PathOperation.Difference, full, hole)
            drawPath(mask, Color.Black.copy(alpha = fadeEnd))
            val ringA = (1f - p) * 0.75f
            drawCircle(glowColor.copy(alpha = ringA), radius = r, center = Offset(cx, cy), style = Stroke(3.2f))
            if (r > 12f) {
                drawCircle(glowColor.copy(alpha = ringA * 0.45f), radius = r - 9f, center = Offset(cx, cy), style = Stroke(1.8f))
            }
        }
        else -> { // 11: Waterfall Top-Down
            val edgeY = (h * (p * 1.15f - 0.08f)).coerceIn(0f, h)
            drawRect(Color.Black.copy(alpha = fadeEnd), Offset(0f, edgeY), Size(w, (h - edgeY).coerceAtLeast(0f)))
            val glowA = (1f - smoothstep(0.85f, 1f, p)) * 0.65f
            drawLine(glowColor.copy(alpha = glowA), Offset(0f, edgeY), Offset(w, edgeY), strokeWidth = 3f)
        }
    }
}

/**
 * Interactive mini-phone live preview for OEM App Opening (12), App Closing (12),
 * and Activity Transitions (10), using the exact framework interpolators & transforms.
 */
@Composable
internal fun AppTransitionPreviewStage(
    mode: AppPreviewMode,
    style: Int,
    styleName: String,
    speed: Float,
    replayToken: Int,
    onReplay: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val rawProgress = remember { Animatable(0f) }
    val scaleFactor = speed.coerceIn(0.25f, 2f)

    LaunchedEffect(mode, style, speed, replayToken) {
        while (true) {
            rawProgress.snapTo(0f)
            delay(360)
            val baseDur = when (style) {
                7 -> 280
                3 -> 380
                else -> 460
            }
            rawProgress.animateTo(
                1f,
                tween(durationMillis = (baseDur * scaleFactor).toInt().coerceIn(140, 1200), easing = LinearEasing),
            )
            delay(1100)
        }
    }

    val interp = remember(mode, style) { previewInterpolatorFor(mode, style) }
    val t = interp.getInterpolation(rawProgress.value)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(30.dp))
            .clickable(onClick = onReplay),
        shape = RoundedCornerShape(30.dp),
        color = rememberHubSerenePalette().card,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 18.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(128.dp)
                    .height(222.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFF10131C))
                    .border(2.5.dp, colors.outlineVariant.copy(alpha = 0.7f), RoundedCornerShape(24.dp)),
            ) {
                when (mode) {
                    AppPreviewMode.OPEN -> {
                        val (bgScale, bgTx, bgAlpha) = appOpenBgTransform(style, t)
                        val (fgScale, fgTx, fgTy, fgAlpha) = appOpenFgTransform(style, t)
                        MiniLauncherLayer(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = bgScale
                                    scaleY = bgScale
                                    translationX = bgTx * size.width
                                    alpha = bgAlpha
                                },
                        )
                        MiniAppWindowLayer(
                            title = "ZeroOne",
                            accent = colors.primary,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = fgScale
                                    scaleY = fgScale
                                    translationX = fgTx * size.width
                                    translationY = fgTy * size.height
                                    alpha = fgAlpha
                                },
                        )
                    }
                    AppPreviewMode.CLOSE -> {
                        val (bgScale, bgTx, bgAlpha) = appCloseBgTransform(style, t)
                        val (fgScale, fgTx, fgTy, fgAlpha) = appCloseFgTransform(style, t)
                        MiniLauncherLayer(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = bgScale
                                    scaleY = bgScale
                                    translationX = bgTx * size.width
                                    alpha = bgAlpha
                                },
                        )
                        MiniAppWindowLayer(
                            title = "ZeroOne",
                            accent = colors.primary,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = fgScale
                                    scaleY = fgScale
                                    translationX = fgTx * size.width
                                    translationY = fgTy * size.height
                                    alpha = fgAlpha
                                },
                        )
                    }
                    AppPreviewMode.ACTIVITY -> {
                        val (prevScale, prevTx, prevTy, prevAlpha) = activityExitTransform(style, t)
                        val (nextScale, nextTx, nextTy, nextAlpha) = activityEnterTransform(style, t)
                        MiniAppWindowLayer(
                            title = "Settings",
                            accent = colors.secondary,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = prevScale
                                    scaleY = prevScale
                                    translationX = prevTx * size.width
                                    translationY = prevTy * size.height
                                    alpha = prevAlpha
                                },
                        )
                        MiniAppWindowLayer(
                            title = "Details",
                            accent = colors.tertiary,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = nextScale
                                    scaleY = nextScale
                                    translationX = nextTx * size.width
                                    translationY = nextTy * size.height
                                    alpha = nextAlpha
                                },
                        )
                    }
                }
                // Mini camera pill
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 7.dp)
                        .size(width = 24.dp, height = 6.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.85f)),
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = styleName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
                Text("·", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                Icon(Icons.Rounded.Replay, contentDescription = null, tint = colors.primary, modifier = Modifier.size(14.dp))
                Text(
                    text = stringResource(R.string.anim_tap_replay),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.primary,
                )
            }
        }
    }
}

private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

private data class Quad(val scale: Float, val tx: Float, val ty: Float, val alpha: Float)

private fun previewInterpolatorFor(mode: AppPreviewMode, style: Int): Interpolator {
    val colorOs = PathInterpolator(0.18f, 0.90f, 0.14f, 1.00f)
    val ios = PathInterpolator(0.22f, 1.00f, 0.36f, 1.00f)
    val oneUi = PathInterpolator(0.22f, 0.88f, 0.18f, 1.00f)
    val pixelExp = PathInterpolator(0.05f, 0.70f, 0.10f, 1.00f)
    val nothingOs = PathInterpolator(0.20f, 0.00f, 0.00f, 1.00f)
    return when (mode) {
        AppPreviewMode.OPEN -> when (style) {
            1, 8, 9 -> colorOs
            2, 11 -> ios
            3 -> OvershootInterpolator(0.55f)
            4 -> oneUi
            5 -> OvershootInterpolator(0.85f)
            6 -> pixelExp
            7 -> nothingOs
            10 -> OvershootInterpolator(1.25f)
            else -> DecelerateInterpolator(1.5f)
        }
        AppPreviewMode.CLOSE -> when (style) {
            1, 5, 8, 9 -> colorOs
            2, 10, 11 -> ios
            3 -> PathInterpolator(0.20f, 0.94f, 0.22f, 1.00f)
            4 -> oneUi
            6 -> pixelExp
            7 -> nothingOs
            else -> DecelerateInterpolator(1.5f)
        }
        AppPreviewMode.ACTIVITY -> when (style) {
            2, 8 -> ios
            3 -> PathInterpolator(0.20f, 0.96f, 0.22f, 1.00f)
            4 -> oneUi
            9 -> OvershootInterpolator(0.75f)
            else -> colorOs
        }
    }
}

private fun appOpenBgTransform(style: Int, t: Float): Triple<Float, Float, Float> = when (style) {
    1 -> Triple(lerp(1f, 0.95f, t), 0f, lerp(1f, 0.85f, t))
    2 -> Triple(lerp(1f, 0.94f, t), 0f, lerp(1f, 0.82f, t))
    3 -> Triple(lerp(1f, 0.96f, t), 0f, lerp(1f, 0.88f, t))
    4 -> Triple(lerp(1f, 0.96f, t), 0f, lerp(1f, 0.88f, t))
    5 -> Triple(lerp(1f, 0.93f, t), 0f, lerp(1f, 0.82f, t))
    6 -> Triple(lerp(1f, 0.95f, t), 0f, lerp(1f, 0.85f, t))
    7 -> Triple(lerp(1f, 0.98f, t), 0f, lerp(1f, 0.90f, t))
    8 -> Triple(lerp(1f, 0.95f, t), 0f, lerp(1f, 0.80f, t))
    9 -> Triple(1f, lerp(0f, -0.28f, t), lerp(1f, 0.80f, t))
    10 -> Triple(lerp(1f, 0.94f, t), 0f, lerp(1f, 0.82f, t))
    11 -> Triple(lerp(1f, 0.90f, t), 0f, lerp(1f, 0.70f, t))
    else -> Triple(lerp(1f, 0.97f, t), 0f, lerp(1f, 0.90f, t))
}

private fun appOpenFgTransform(style: Int, t: Float): Quad = when (style) {
    1 -> Quad(lerp(0.86f, 1f, t), 0f, lerp(0.04f, 0f, t), lerp(0.20f, 1f, t).coerceIn(0f, 1f))
    2 -> Quad(lerp(0.82f, 1f, t), 0f, 0f, lerp(0.15f, 1f, t).coerceIn(0f, 1f))
    3 -> Quad(lerp(0.84f, 1f, t), 0f, lerp(0.03f, 0f, t), lerp(0.25f, 1f, t).coerceIn(0f, 1f))
    4 -> Quad(lerp(0.88f, 1f, t), 0f, lerp(0.05f, 0f, t), lerp(0.10f, 1f, t).coerceIn(0f, 1f))
    5 -> Quad(lerp(0.80f, 1f, t), 0f, lerp(0.07f, 0f, t), lerp(0.10f, 1f, t).coerceIn(0f, 1f))
    6 -> Quad(lerp(0.85f, 1f, t), 0f, lerp(0.06f, 0f, t), t.coerceIn(0f, 1f))
    7 -> Quad(lerp(0.93f, 1f, t), 0f, 0f, lerp(0.30f, 1f, t).coerceIn(0f, 1f))
    8 -> Quad(1f, 0f, lerp(1.0f, 0f, t), 1f)
    9 -> Quad(1f, lerp(1.0f, 0f, t), 0f, 1f)
    10 -> Quad(lerp(0.72f, 1f, t), 0f, 0f, t.coerceIn(0f, 1f))
    11 -> Quad(lerp(0.76f, 1f, t), 0f, lerp(0.18f, 0f, t), t.coerceIn(0f, 1f))
    else -> Quad(lerp(0.92f, 1f, t), 0f, lerp(0.04f, 0f, t), t.coerceIn(0f, 1f))
}

private fun appCloseBgTransform(style: Int, t: Float): Triple<Float, Float, Float> = when (style) {
    1 -> Triple(lerp(0.95f, 1f, t), 0f, lerp(0.85f, 1f, t))
    2 -> Triple(lerp(0.94f, 1f, t), 0f, lerp(0.82f, 1f, t))
    3 -> Triple(lerp(0.96f, 1f, t), 0f, lerp(0.88f, 1f, t))
    4 -> Triple(lerp(0.96f, 1f, t), 0f, lerp(0.88f, 1f, t))
    5 -> Triple(lerp(0.93f, 1f, t), 0f, lerp(0.82f, 1f, t))
    6 -> Triple(lerp(0.95f, 1f, t), 0f, lerp(0.85f, 1f, t))
    7 -> Triple(lerp(0.98f, 1f, t), 0f, lerp(0.90f, 1f, t))
    8 -> Triple(lerp(0.95f, 1f, t), 0f, lerp(0.80f, 1f, t))
    9 -> Triple(1f, lerp(-0.28f, 0f, t), lerp(0.80f, 1f, t))
    10 -> Triple(lerp(0.94f, 1f, t), 0f, lerp(0.80f, 1f, t))
    11 -> Triple(lerp(0.90f, 1f, t), 0f, lerp(0.70f, 1f, t))
    else -> Triple(lerp(0.97f, 1f, t), 0f, lerp(0.90f, 1f, t))
}

private fun appCloseFgTransform(style: Int, t: Float): Quad = when (style) {
    1 -> Quad(lerp(1f, 0.86f, t), 0f, lerp(0f, 0.04f, t), (1f - t).coerceIn(0f, 1f))
    2 -> Quad(lerp(1f, 0.82f, t), 0f, 0f, (1f - t).coerceIn(0f, 1f))
    3 -> Quad(lerp(1f, 0.84f, t), 0f, lerp(0f, 0.03f, t), (1f - t).coerceIn(0f, 1f))
    4 -> Quad(lerp(1f, 0.88f, t), 0f, lerp(0f, 0.05f, t), (1f - t).coerceIn(0f, 1f))
    5 -> Quad(lerp(1f, 0.80f, t), 0f, lerp(0f, 0.08f, t), (1f - t).coerceIn(0f, 1f))
    6 -> Quad(lerp(1f, 0.85f, t), 0f, lerp(0f, 0.06f, t), (1f - t).coerceIn(0f, 1f))
    7 -> Quad(lerp(1f, 0.92f, t), 0f, 0f, (1f - t).coerceIn(0f, 1f))
    8 -> Quad(1f, 0f, lerp(0f, 1.0f, t), 1f)
    9 -> Quad(1f, lerp(0f, 1.0f, t), 0f, 1f)
    10 -> Quad(lerp(1f, 0.65f, t), 0f, 0f, (1f - t).coerceIn(0f, 1f))
    11 -> Quad(lerp(1f, 0.74f, t), 0f, lerp(0f, 0.14f, t), (1f - t).coerceIn(0f, 1f))
    else -> Quad(lerp(1f, 0.92f, t), 0f, lerp(0f, 0.04f, t), (1f - t).coerceIn(0f, 1f))
}

private fun activityExitTransform(style: Int, t: Float): Quad = when (style) {
    1 -> Quad(lerp(1f, 0.97f, t), lerp(0f, -0.22f, t), 0f, lerp(1f, 0.82f, t))
    2 -> Quad(1f, lerp(0f, -0.30f, t), 0f, lerp(1f, 0.78f, t))
    3 -> Quad(lerp(1f, 0.96f, t), lerp(0f, -0.18f, t), 0f, lerp(1f, 0.84f, t))
    4 -> Quad(lerp(1f, 0.98f, t), lerp(0f, -0.25f, t), 0f, lerp(1f, 0.85f, t))
    5 -> Quad(lerp(1f, 0.96f, t), 0f, lerp(0f, -0.05f, t), lerp(1f, 0.82f, t))
    6 -> Quad(lerp(1f, 1.06f, t), 0f, 0f, (1f - t).coerceIn(0f, 1f))
    7 -> Quad(1f, 0f, 0f, (1f - t).coerceIn(0f, 1f))
    8 -> Quad(lerp(1f, 0.90f, t), 0f, 0f, lerp(1f, 0.65f, t))
    9 -> Quad(lerp(1f, 0.95f, t), lerp(0f, -0.20f, t), 0f, lerp(1f, 0.80f, t))
    else -> Quad(1f, lerp(0f, -0.15f, t), 0f, lerp(1f, 0.85f, t))
}

private fun activityEnterTransform(style: Int, t: Float): Quad = when (style) {
    1 -> Quad(1f, lerp(1.0f, 0f, t), 0f, 1f)
    2 -> Quad(1f, lerp(1.0f, 0f, t), 0f, 1f)
    3 -> Quad(lerp(0.98f, 1f, t), lerp(0.90f, 0f, t), 0f, lerp(0.35f, 1f, t).coerceIn(0f, 1f))
    4 -> Quad(1f, lerp(1.0f, 0f, t), 0f, lerp(0.50f, 1f, t).coerceIn(0f, 1f))
    5 -> Quad(1f, 0f, lerp(1.0f, 0f, t), 1f)
    6 -> Quad(lerp(0.88f, 1f, t), 0f, 0f, t.coerceIn(0f, 1f))
    7 -> Quad(1f, 0f, 0f, t.coerceIn(0f, 1f))
    8 -> Quad(1f, lerp(1.0f, 0f, t), 0f, 1f)
    9 -> Quad(lerp(0.92f, 1f, t), lerp(0.85f, 0f, t), 0f, lerp(0.20f, 1f, t).coerceIn(0f, 1f))
    else -> Quad(1f, lerp(0.30f, 0f, t), 0f, t.coerceIn(0f, 1f))
}

@Composable
private fun MiniLauncherLayer(modifier: Modifier = Modifier) {
    val accent = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.tertiary
    Canvas(modifier = modifier) {
        drawMiniPhoneContent(accent, secondary, isLockscreen = false, alpha = 1f)
    }
}

@Composable
private fun MiniAppWindowLayer(
    title: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surface)
            .padding(top = 22.dp, start = 10.dp, end = 10.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = colors.onSurface,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accent.copy(alpha = 0.22f)),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 10.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(accent),
            )
        }
        repeat(3) { idx ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.surfaceContainerHigh),
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 8.dp)
                        .width((44 + idx * 14).dp)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(colors.onSurfaceVariant.copy(alpha = 0.35f)),
                )
            }
        }
    }
}

/**
 * Interactive live preview for Resurrection Remix 8 Scrolling Animations (12 styles x 8 interpolators).
 * Continuously cascades 5 list cards using the exact chosen animation + interpolator.
 */
@Composable
internal fun ScrollingPreviewStage(
    animMode: Int,
    interpolator: Int,
    animName: String,
    interpName: String,
    replayToken: Int,
    onReplay: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val cycle = remember { Animatable(0f) }

    LaunchedEffect(animMode, interpolator, replayToken) {
        while (true) {
            cycle.snapTo(0f)
            delay(220)
            cycle.animateTo(1f, tween(durationMillis = 1250, easing = LinearEasing))
            delay(850)
        }
    }

    val androidInterp = remember(interpolator) {
        when (interpolator) {
            1 -> AccelerateInterpolator()
            2 -> DecelerateInterpolator()
            3 -> AccelerateDecelerateInterpolator()
            4 -> AnticipateInterpolator()
            5 -> OvershootInterpolator()
            6 -> AnticipateOvershootInterpolator()
            7 -> BounceInterpolator()
            else -> DecelerateInterpolator(1.5f)
        }
    }

    val badgeColors = listOf(
        colors.primary,
        colors.tertiary,
        colors.secondary,
        Color(0xFF42A5F5),
        Color(0xFF66BB6A),
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(30.dp))
            .clickable(onClick = onReplay),
        shape = RoundedCornerShape(30.dp),
        color = rememberHubSerenePalette().card,
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.surfaceContainerLow)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (i in 0 until 5) {
                    val start = i * 0.11f
                    val raw = ((cycle.value - start) / 0.48f).coerceIn(0f, 1f)
                    val t = if (animMode == 0) 1f else androidInterp.getInterpolation(raw)
                    val inv = 1f - t

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .graphicsLayer {
                                val w = size.width
                                val h = size.height
                                when (animMode) {
                                    0 -> Unit // Off
                                    1 -> { // Wave Left
                                        translationX = -w * 0.45f * inv
                                        alpha = lerp(0.25f, 1f, t).coerceIn(0f, 1f)
                                    }
                                    2 -> { // Wave Right
                                        translationX = w * 0.45f * inv
                                        alpha = lerp(0.25f, 1f, t).coerceIn(0f, 1f)
                                    }
                                    3 -> { // Scale
                                        val s = lerp(0.72f, 1f, t)
                                        scaleX = s
                                        scaleY = s
                                        alpha = lerp(0.20f, 1f, t).coerceIn(0f, 1f)
                                    }
                                    4 -> { // Alpha
                                        alpha = t.coerceIn(0f, 1f)
                                    }
                                    5 -> { // Stack Top
                                        translationY = -h * 1.15f * inv
                                        alpha = lerp(0.30f, 1f, t).coerceIn(0f, 1f)
                                    }
                                    6 -> { // Stack Bottom
                                        translationY = h * 1.15f * inv
                                        alpha = lerp(0.30f, 1f, t).coerceIn(0f, 1f)
                                    }
                                    7 -> { // Unfold
                                        transformOrigin = TransformOrigin(0.5f, 0f)
                                        scaleY = lerp(0.25f, 1f, t).coerceAtLeast(0.05f)
                                        alpha = lerp(0.20f, 1f, t).coerceIn(0f, 1f)
                                    }
                                    8 -> { // Fold
                                        scaleX = lerp(0.45f, 1f, t).coerceAtLeast(0.1f)
                                        scaleY = lerp(1.15f, 1f, t)
                                        alpha = lerp(0.20f, 1f, t).coerceIn(0f, 1f)
                                    }
                                    9 -> { // Translate Left
                                        translationX = -w * inv
                                    }
                                    10 -> { // Translate Right
                                        translationX = w * inv
                                    }
                                    else -> { // 11: Rotate
                                        rotationZ = 12f * inv
                                        translationY = h * 0.4f * inv
                                        alpha = lerp(0.30f, 1f, t).coerceIn(0f, 1f)
                                    }
                                }
                            }
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceContainerHigh)
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(badgeColors[i]),
                        )
                        Box(
                            modifier = Modifier
                                .width((84 + (i % 3) * 30).dp)
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(colors.onSurface.copy(alpha = 0.22f)),
                        )
                        Spacer(Modifier.weight(1f))
                        Box(
                            modifier = Modifier
                                .width(26.dp)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(colors.primary.copy(alpha = 0.35f)),
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = if (animMode == 0) animName else "$animName · $interpName",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
                Text("·", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                Icon(Icons.Rounded.Replay, contentDescription = null, tint = colors.primary, modifier = Modifier.size(14.dp))
                Text(
                    text = stringResource(R.string.anim_tap_replay),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.primary,
                )
            }
        }
    }
}

/**
 * Interactive acoustic waveform preview stage for Lock & Unlock sound presets.
 */
@Composable
internal fun SoundPreviewStage(
    presetName: String,
    pulseToken: Int,
    lastWasUnlock: Boolean,
    onPlayLock: () -> Unit,
    onPlayUnlock: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val wave = remember { Animatable(0f) }

    LaunchedEffect(pulseToken) {
        if (pulseToken == 0) return@LaunchedEffect
        wave.snapTo(1f)
        wave.animateTo(0f, tween(durationMillis = 520, easing = LinearEasing))
    }

    val amp = wave.value
    val primary = colors.primary
    val tertiary = colors.tertiary

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(30.dp),
        color = rememberHubSerenePalette().card,
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = presetName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface,
            )

            Canvas(modifier = Modifier.fillMaxWidth().height(54.dp)) {
                val bars = 25
                val barW = size.width / (bars * 1.9f)
                val gap = (size.width - bars * barW) / (bars - 1)
                val midY = size.height * 0.5f
                val activeColor = if (lastWasUnlock) tertiary else primary
                for (i in 0 until bars) {
                    val norm = (i.toFloat() / (bars - 1)) * 2f - 1f
                    val env = exp(-norm * norm * 3.2f)
                    val idleH = 6f + 10f * env
                    val ripple = sin((abs(norm) * 5f - (1f - amp) * 6f) * PI.toFloat())
                    val dynamicH = idleH + amp * env * (size.height * 0.65f) * (0.55f + 0.45f * abs(ripple))
                    val h = dynamicH.coerceIn(5f, size.height)
                    drawRoundRect(
                        color = activeColor.copy(alpha = (0.35f + 0.65f * amp * env).coerceIn(0.25f, 1f)),
                        topLeft = Offset(i * (barW + gap), midY - h * 0.5f),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(barW, barW),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FilledTonalButton(
                    onClick = onPlayLock,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.sound_preview_lock), fontSize = 13.sp, maxLines = 1)
                }
                FilledTonalButton(
                    onClick = onPlayUnlock,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.sound_preview_unlock), fontSize = 13.sp, maxLines = 1)
                }
            }
        }
    }
}
