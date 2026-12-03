/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.zeroone.hub.R
import org.zeroone.hub.ui.Haptic
import org.zeroone.hub.ui.rememberHaptic

/**
 * Evolution X-inspired Shade Layout selector card (Combined vs Split with visual phone
 * illustrations) paired with the Quick Settings swipe zone percentage slider (- / + / reset).
 */
@Composable
internal fun ZeroOneShadeLayoutCard(
    isSplit: Boolean,
    splitPercent: Int,
    onSplitChange: (Boolean) -> Unit,
    onSplitPercentChange: (Int) -> Unit,
    onResetSplitPercent: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val haptic = rememberHaptic()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = scheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = stringResource(R.string.zeroone_shade_layout_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    ShadeLayoutOptionItem(
                        label = stringResource(R.string.zeroone_shade_layout_combined),
                        selected = !isSplit,
                        isSplitIllustration = false,
                        onClick = {
                            haptic(Haptic.CLICK)
                            onSplitChange(false)
                        },
                        modifier = Modifier.weight(1f),
                    )
                    ShadeLayoutOptionItem(
                        label = stringResource(R.string.zeroone_shade_layout_split),
                        selected = isSplit,
                        isSplitIllustration = true,
                        onClick = {
                            haptic(Haptic.CLICK)
                            onSplitChange(true)
                        },
                        modifier = Modifier.weight(1f),
                    )
                }

                Text(
                    text = stringResource(
                        if (isSplit) R.string.zeroone_shade_layout_split_desc
                        else R.string.zeroone_shade_layout_combined_desc,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
        }

        if (isSplit) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = scheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.zeroone_shade_swipe_zone_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.onSurface,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.zeroone_shade_swipe_zone_summary, splitPercent),
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = {
                                haptic(Haptic.CLICK)
                                onResetSplitPercent()
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Replay,
                                contentDescription = null,
                                tint = scheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(scheme.surfaceContainerHighest)
                                .clickable {
                                    haptic(Haptic.CLICK)
                                    onSplitPercentChange((splitPercent - 5).coerceIn(10, 90))
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = null,
                                tint = scheme.onSurface,
                                modifier = Modifier.size(16.dp),
                            )
                        }

                        Slider(
                            value = splitPercent.toFloat(),
                            onValueChange = { v ->
                                val snapped = ((v / 5f).toInt() * 5).coerceIn(10, 90)
                                if (snapped != splitPercent) {
                                    haptic(Haptic.CLICK)
                                    onSplitPercentChange(snapped)
                                }
                            },
                            valueRange = 10f..90f,
                            modifier = Modifier.weight(1f),
                        )

                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(scheme.surfaceContainerHighest)
                                .clickable {
                                    haptic(Haptic.CLICK)
                                    onSplitPercentChange((splitPercent + 5).coerceIn(10, 90))
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = scheme.onSurface,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShadeLayoutOptionItem(
    label: String,
    selected: Boolean,
    isSplitIllustration: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ShadePhoneIllustration(
            isSplit = isSplitIllustration,
            selected = selected,
            modifier = Modifier.fillMaxWidth(0.76f).aspectRatio(0.56f),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) scheme.primary else scheme.onSurface,
        )
        RadioButton(
            selected = selected,
            onClick = onClick,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun ShadePhoneIllustration(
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
