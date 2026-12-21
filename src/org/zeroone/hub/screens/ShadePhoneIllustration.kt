/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/** A phone with its shade pulled down: all in one, or quick settings alone. */
@Composable
internal fun ShadePhoneIllustration(
    isSplit: Boolean,
    selected: Boolean,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val frameColor = if (selected) scheme.primary else scheme.outline
    val screenBg = if (selected) scheme.primaryContainer else scheme.surfaceContainerHighest
    val cardDark = if (selected) scheme.onPrimaryContainer.copy(alpha = 0.24f) else scheme.onSurface.copy(alpha = 0.16f)
    val cardActive = if (selected) scheme.primary else scheme.onSurface.copy(alpha = 0.42f)
    val dotLight = if (selected) scheme.surface else scheme.surfaceContainerLowest

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val outerR = w * 0.18f
        val pad = w * 0.08f
        val innerW = w - pad * 2f

        drawRoundRect(
            color = screenBg,
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = CornerRadius(outerR, outerR),
        )
        drawRoundRect(
            color = frameColor,
            topLeft = Offset(1.5.dp.toPx(), 1.5.dp.toPx()),
            size = Size(w - 3.dp.toPx(), h - 3.dp.toPx()),
            cornerRadius = CornerRadius(outerR, outerR),
            style = Stroke(width = if (selected) 2.5.dp.toPx() else 1.5.dp.toPx()),
        )

        val topY = h * 0.10f
        val pillH = h * 0.085f
        val gap = w * 0.05f
        val pillW = (innerW - gap) / 2f
        drawRoundRect(
            color = cardActive,
            topLeft = Offset(pad, topY),
            size = Size(pillW, pillH),
            cornerRadius = CornerRadius(pillH / 2f, pillH / 2f),
        )
        drawRoundRect(
            color = cardDark,
            topLeft = Offset(pad + pillW + gap, topY),
            size = Size(pillW, pillH),
            cornerRadius = CornerRadius(pillH / 2f, pillH / 2f),
        )

        if (!isSplit) {
            val circleY = topY + pillH + h * 0.04f
            val r = (innerW - gap * 3f) / 8f
            for (i in 0 until 4) {
                val cx = pad + r + i * (r * 2f + gap)
                drawCircle(color = cardDark, radius = r, center = Offset(cx, circleY + r))
                drawCircle(color = dotLight, radius = r * 0.35f, center = Offset(cx, circleY + r))
            }
            var cardY = circleY + r * 2f + h * 0.05f
            val notifH = h * 0.14f
            for (n in 0 until 3) {
                drawRoundRect(
                    color = cardDark,
                    topLeft = Offset(pad, cardY),
                    size = Size(innerW, notifH),
                    cornerRadius = CornerRadius(w * 0.09f, w * 0.09f),
                )
                drawCircle(
                    color = dotLight,
                    radius = notifH * 0.22f,
                    center = Offset(pad + notifH * 0.45f, cardY + notifH * 0.5f),
                )
                cardY += notifH + h * 0.03f
            }
        } else {
            val gridStartY = topY + pillH + h * 0.045f
            val r = (innerW - gap * 3f) / 8f
            for (row in 0 until 3) {
                val cy = gridStartY + r + row * (r * 2f + h * 0.03f)
                for (col in 0 until 4) {
                    val cx = pad + r + col * (r * 2f + gap)
                    val isLit = (row == 0 && col < 2) || (row == 1 && col == 2)
                    drawCircle(
                        color = if (isLit) cardActive else cardDark,
                        radius = r,
                        center = Offset(cx, cy),
                    )
                    drawCircle(color = dotLight, radius = r * 0.32f, center = Offset(cx, cy))
                }
            }
            val sliderY = gridStartY + 3f * (r * 2f + h * 0.03f) + h * 0.04f
            val sliderH = h * 0.065f
            drawRoundRect(
                color = cardDark,
                topLeft = Offset(pad, sliderY),
                size = Size(innerW, sliderH),
                cornerRadius = CornerRadius(sliderH / 2f, sliderH / 2f),
            )
            drawRoundRect(
                color = dotLight,
                topLeft = Offset(pad, sliderY),
                size = Size(innerW * 0.55f, sliderH),
                cornerRadius = CornerRadius(sliderH / 2f, sliderH / 2f),
            )
        }
    }
}
