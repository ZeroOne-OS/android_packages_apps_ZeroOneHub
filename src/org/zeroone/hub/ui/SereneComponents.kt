/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.sin
import org.zeroone.hub.R
import org.zeroone.hub.screens.Routes
import org.zeroone.support.expressive.ExpressiveSwitch
import org.zeroone.support.expressive.LocalAnimationsEnabled
import org.zeroone.support.expressive.expressiveSpring

/**
 * Serene Editorial M3 Expressive surface & monotone Monet tokens shared across ZeroOne Hub,
 * matching ZeroDolby, ZeroEngine, and About Phone 1:1 in both dark and light mode.
 */
@Immutable
data class HubSerenePalette(
    val isDark: Boolean,
    val canvas: Color,
    val card: Color,
    val well: Color,
    val wellElevated: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val heroOnContent: Color,
    val heroPillBg: Color,
    val heroCardBg: Color,
    val heroCardSelectedBg: Color,
    val tonalActive: Color,
    val dockContainer: Color,
    val dockBorder: Color,
    val okDot: Color,
)

fun buildHubSerenePalette(scheme: ColorScheme, dark: Boolean): HubSerenePalette {
    return if (dark) {
        val canvas = lerp(Color(0xFF0A0C0E), scheme.surface, 0.25f)
        val card = lerp(Color(0xFF121619), scheme.surfaceContainerLow, 0.45f)
        val well = lerp(Color(0xFF181D21), scheme.surfaceContainerHigh, 0.45f)
        val wellElevated = lerp(Color(0xFF1F262B), scheme.surfaceContainerHighest, 0.45f)
        val heroStart = lerp(scheme.primaryContainer, canvas, 0.18f)
        val heroEnd = lerp(scheme.primaryContainer, canvas, 0.56f)
        val tonalActive = lerp(scheme.primaryContainer, card, 0.45f)
        HubSerenePalette(
            isDark = true,
            canvas = canvas,
            card = card,
            well = well,
            wellElevated = wellElevated,
            heroStart = heroStart,
            heroEnd = heroEnd,
            heroOnContent = Color(0xFFF0F4F5),
            heroPillBg = Color.Black.copy(alpha = 0.34f),
            heroCardBg = Color.Black.copy(alpha = 0.30f),
            heroCardSelectedBg = Color.Black.copy(alpha = 0.58f),
            tonalActive = tonalActive,
            dockContainer = lerp(card, well, 0.55f).copy(alpha = 0.94f),
            dockBorder = Color.White.copy(alpha = 0.08f),
            okDot = Color(0xFF6EE7A0),
        )
    } else {
        val canvas = scheme.surfaceContainer
        val card = scheme.surfaceContainerLowest
        val well = scheme.surfaceContainerLow
        val wellElevated = scheme.surfaceContainerHigh
        val heroStart = lerp(scheme.primaryContainer, Color.White, 0.08f)
        val heroEnd = lerp(scheme.primaryContainer, scheme.surfaceContainerLow, 0.28f)
        val tonalActive = scheme.primaryContainer.copy(alpha = 0.56f)
        HubSerenePalette(
            isDark = false,
            canvas = canvas,
            card = card,
            well = well,
            wellElevated = wellElevated,
            heroStart = heroStart,
            heroEnd = heroEnd,
            heroOnContent = scheme.onPrimaryContainer,
            heroPillBg = Color.White.copy(alpha = 0.66f),
            heroCardBg = Color.White.copy(alpha = 0.68f),
            heroCardSelectedBg = Color.White.copy(alpha = 0.96f),
            tonalActive = tonalActive,
            dockContainer = scheme.surfaceContainerLowest.copy(alpha = 0.95f),
            dockBorder = scheme.outlineVariant.copy(alpha = 0.28f),
            okDot = Color(0xFF15803D),
        )
    }
}

@Composable
fun rememberHubSerenePalette(): HubSerenePalette {
    val scheme = MaterialTheme.colorScheme
    val isDark = isSystemInDarkTheme()
    return remember(scheme, isDark) { buildHubSerenePalette(scheme, isDark) }
}

/** Three-layer luminous silk ribbon backdrop (translucent white veil in Light mode). */
@Composable
fun HubSilkWaveBackdrop(
    isDark: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val animationsEnabled = LocalAnimationsEnabled.current
    val phase = if (animationsEnabled) {
        val transition = rememberInfiniteTransition(label = "hub_silk_waves")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 8500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "hub_silk_phase",
        ).value
    } else {
        0f
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val drift1 = sin(phase) * h * 0.045f
        val drift2 = sin(phase + 2.1f) * h * 0.055f
        val drift3 = sin(phase + 4.2f) * h * 0.035f

        val strokeAlpha1 = if (isDark) 0.34f else 0.24f
        val strokeAlpha2 = if (isDark) 0.24f else 0.16f
        val veilColor = if (isDark) accentColor else Color.White
        val veilAlpha = if (isDark) 0.15f else 0.38f

        val strokeBrush1 = Brush.horizontalGradient(
            0f to Color.Transparent,
            0.5f to accentColor.copy(alpha = strokeAlpha1),
            1f to Color.Transparent,
        )
        val strokeBrush2 = Brush.horizontalGradient(
            0f to Color.Transparent,
            0.5f to accentColor.copy(alpha = strokeAlpha2),
            1f to Color.Transparent,
        )
        val veilBrush = Brush.horizontalGradient(
            0f to Color.Transparent,
            0.5f to veilColor.copy(alpha = veilAlpha),
            1f to Color.Transparent,
        )

        val p1 = Path().apply {
            moveTo(-w * 0.06f, h * 0.48f + drift1)
            cubicTo(
                w * 0.18f, h * 0.24f - drift1,
                w * 0.37f, h * 0.68f + drift2,
                w * 0.57f, h * 0.44f - drift1 * 0.6f,
            )
            cubicTo(
                w * 0.74f, h * 0.23f + drift2,
                w * 0.88f, h * 0.60f - drift1,
                w * 1.06f, h * 0.41f + drift1,
            )
        }
        val p2 = Path().apply {
            moveTo(-w * 0.06f, h * 0.54f + drift2)
            cubicTo(
                w * 0.22f, h * 0.72f - drift2,
                w * 0.41f, h * 0.24f + drift1,
                w * 0.63f, h * 0.52f - drift2 * 0.7f,
            )
            cubicTo(
                w * 0.80f, h * 0.70f + drift1,
                w * 0.92f, h * 0.35f - drift2,
                w * 1.06f, h * 0.49f + drift2,
            )
        }
        val veil = Path().apply {
            moveTo(-w * 0.06f, h * 0.43f + drift3)
            cubicTo(
                w * 0.25f, h * 0.62f - drift3,
                w * 0.46f, h * 0.33f + drift1 * 0.7f,
                w * 0.68f, h * 0.57f - drift3,
            )
            cubicTo(
                w * 0.84f, h * 0.70f + drift3,
                w * 0.95f, h * 0.44f - drift1 * 0.5f,
                w * 1.06f, h * 0.53f + drift3,
            )
            lineTo(w * 1.06f, h)
            lineTo(-w * 0.06f, h)
            close()
        }

        drawPath(veil, brush = veilBrush)
        drawPath(p2, brush = strokeBrush2, style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round))
        drawPath(p1, brush = strokeBrush1, style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round))
    }
}

/** 32dp rounded Silk-Wave Hero Card container. */
@Composable
fun HubSilkHeroCard(
    serene: HubSerenePalette,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(32.dp),
        color = Color.Transparent,
        contentColor = serene.heroOnContent,
        modifier = modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(serene.heroStart, serene.heroEnd))),
        ) {
            HubSilkWaveBackdrop(
                isDark = serene.isDark,
                accentColor = colors.primary,
                modifier = Modifier.matchParentSize(),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                content = content,
            )
        }
    }
}

/** Translucent frosted pill badge used inside Silk-Wave Hero cards. */
@Composable
fun HubGlassChip(
    serene: HubSerenePalette,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = serene.heroPillBg,
        contentColor = serene.heroOnContent,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            content = content,
        )
    }
}

/** Borderless 28dp Serene Section Card with circular tonal header orb & optional pill badge. */
@Composable
fun HubSereneSectionCard(
    title: String,
    icon: ImageVector,
    serene: HubSerenePalette,
    modifier: Modifier = Modifier,
    badge: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = serene.card,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(serene.tonalActive),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(17.dp),
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (!badge.isNullOrBlank()) {
                    Surface(
                        shape = CircleShape,
                        color = serene.tonalActive,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
                trailing?.invoke()
            }
            Spacer(Modifier.height(14.dp))
            content()
        }
    }
}

/** Borderless 20dp tonal well navigation row with circular tonal icon orb. */
@Composable
fun HubSereneWellRow(
    title: String,
    summary: String?,
    icon: ImageVector?,
    serene: HubSerenePalette,
    onClick: (() -> Unit)? = null,
    countBadge: String? = null,
    trailingValue: String? = null,
    showChevron: Boolean = onClick != null,
    monoSummary: Boolean = false,
) {
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)
    val clickMod = if (onClick != null) {
        Modifier
            .clip(shape)
            .clickable {
                haptic(Haptic.CLICK)
                onClick()
            }
    } else {
        Modifier
    }

    Surface(
        shape = shape,
        color = serene.well,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .fillMaxWidth()
            .then(clickMod),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 62.dp)
                .padding(horizontal = 15.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(serene.tonalActive),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(19.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (!countBadge.isNullOrBlank()) {
                        Text(
                            text = countBadge,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
                if (!summary.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = summary,
                        style = if (monoSummary) {
                            MaterialTheme.typography.bodySmall.copy(
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            )
                        } else {
                            MaterialTheme.typography.bodySmall
                        },
                        color = colors.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (!trailingValue.isNullOrBlank()) {
                Spacer(Modifier.width(10.dp))
                Text(
                    text = trailingValue,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (showChevron) {
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
}

/** Borderless split-action switch well row that shifts smoothly to tonalActive when enabled. */
@Composable
fun HubSereneSplitSwitchRow(
    title: String,
    summary: String?,
    icon: ImageVector,
    checked: Boolean,
    serene: HubSerenePalette,
    onCheckedChange: (Boolean) -> Unit,
    onOpenDetails: () -> Unit,
) {
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    val animationsEnabled = LocalAnimationsEnabled.current
    val shape = RoundedCornerShape(20.dp)
    val rowBg by animateColorAsState(
        targetValue = if (checked) serene.tonalActive else serene.well,
        animationSpec = expressiveSpring(animationsEnabled),
        label = "split_row_bg",
    )
    val orbBg by animateColorAsState(
        targetValue = if (checked) colors.primary else serene.tonalActive,
        animationSpec = expressiveSpring(animationsEnabled),
        label = "split_orb_bg",
    )
    val orbFg by animateColorAsState(
        targetValue = if (checked) colors.onPrimary else colors.primary,
        animationSpec = expressiveSpring(animationsEnabled),
        label = "split_orb_fg",
    )

    Surface(
        shape = shape,
        color = rowBg,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable {
                haptic(Haptic.CLICK)
                onOpenDetails()
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 62.dp)
                .padding(horizontal = 15.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(orbBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = orbFg,
                    modifier = Modifier.size(19.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!summary.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            ExpressiveSwitch(
                checked = checked,
                onCheckedChange = { next ->
                    haptic(if (next) Haptic.TOGGLE_ON else Haptic.TOGGLE_OFF)
                    onCheckedChange(next)
                },
            )
        }
    }
}

/**
 * Airy floating translucent capsule dock matching ZeroDolby & ZeroEngine 1:1.
 * Displayed across the 4 primary Hub tabs (Hub, Look, Privacy, System).
 */
@Composable
fun HubFloatingCapsuleDock(
    currentRoute: String?,
    onSelectRoute: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val serene = rememberHubSerenePalette()
    val haptic = rememberHaptic()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    0f to serene.canvas.copy(alpha = 0f),
                    0.75f to serene.canvas.copy(alpha = 0.96f),
                    1f to serene.canvas,
                ),
            )
            .navigationBarsPadding()
            .padding(top = 18.dp, bottom = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = serene.dockContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.dp, serene.dockBorder),
            modifier = Modifier.shadow(
                elevation = if (serene.isDark) 16.dp else 10.dp,
                shape = CircleShape,
                ambientColor = Color.Black.copy(alpha = if (serene.isDark) 0.45f else 0.12f),
                spotColor = Color.Black.copy(alpha = if (serene.isDark) 0.55f else 0.16f),
            ),
        ) {
            Row(
                modifier = Modifier.padding(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                HubDockItem(
                    icon = Icons.Rounded.GridView,
                    label = stringResource(R.string.hub_dock_home),
                    selected = currentRoute == Routes.HOME,
                    serene = serene,
                    onClick = {
                        haptic(Haptic.CLICK)
                        onSelectRoute(Routes.HOME)
                    },
                )
                HubDockItem(
                    icon = Icons.Rounded.Palette,
                    label = stringResource(R.string.hub_dock_look),
                    selected = currentRoute == Routes.CAT_INTERFACE,
                    serene = serene,
                    onClick = {
                        haptic(Haptic.CLICK)
                        onSelectRoute(Routes.CAT_INTERFACE)
                    },
                )
                HubDockItem(
                    icon = Icons.Rounded.Lock,
                    label = stringResource(R.string.hub_dock_privacy),
                    selected = currentRoute == Routes.CAT_PRIVACY,
                    serene = serene,
                    onClick = {
                        haptic(Haptic.CLICK)
                        onSelectRoute(Routes.CAT_PRIVACY)
                    },
                )
                HubDockItem(
                    icon = Icons.Rounded.Tune,
                    label = stringResource(R.string.hub_dock_system),
                    selected = currentRoute == Routes.CAT_SYSTEM,
                    serene = serene,
                    onClick = {
                        haptic(Haptic.CLICK)
                        onSelectRoute(Routes.CAT_SYSTEM)
                    },
                )
            }
        }
    }
}

@Composable
private fun HubDockItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    serene: HubSerenePalette,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val animationsEnabled = LocalAnimationsEnabled.current
    val pillBg by animateColorAsState(
        targetValue = if (selected) serene.tonalActive else Color.Transparent,
        animationSpec = expressiveSpring(animationsEnabled),
        label = "hub_dock_bg",
    )
    val pillFg by animateColorAsState(
        targetValue = if (selected) colors.primary else colors.onSurfaceVariant,
        animationSpec = expressiveSpring(animationsEnabled),
        label = "hub_dock_fg",
    )

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = pillBg,
        contentColor = pillFg,
        modifier = Modifier
            .height(46.dp)
            .squishable(scaleDown = 0.94f),
    ) {
        Row(
            modifier = Modifier
                .animateContentSize(animationSpec = expressiveSpring(animationsEnabled))
                .padding(horizontal = if (selected) 16.dp else 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(20.dp),
            )
            AnimatedVisibility(
                visible = selected,
                enter = expandHorizontally(expandFrom = Alignment.Start) + fadeIn(),
                exit = shrinkHorizontally(shrinkTowards = Alignment.Start) + fadeOut(),
                label = "hub_dock_label_$label",
            ) {
                Text(
                    text = label,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier.padding(start = 7.dp),
                )
            }
        }
    }
}
