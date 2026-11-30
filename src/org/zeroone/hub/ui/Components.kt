/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.zeroone.hub.R

// --- Feedback --------------------------------------------------------------------------------

object Haptic {
    const val CLICK = HapticFeedbackConstants.CONTEXT_CLICK
    const val TOGGLE_ON = HapticFeedbackConstants.TOGGLE_ON
    const val TOGGLE_OFF = HapticFeedbackConstants.TOGGLE_OFF
}

@Composable
fun rememberHaptic(): (Int) -> Unit {
    val view = LocalView.current
    return remember(view) { { type: Int -> view.performHapticFeedback(type) } }
}

/** Spring squish on press, as in ZeroEngine and Zero Launcher. */
@Composable
fun Modifier.squishable(enabled: Boolean = true, scaleDown: Float = 0.96f): Modifier {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) scaleDown else 1f,
        animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
        label = "squish",
    )
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(enabled) {
            if (!enabled) return@pointerInput
            awaitPointerEventScope {
                while (true) {
                    when (awaitPointerEvent().type) {
                        PointerEventType.Press -> pressed = true
                        PointerEventType.Release, PointerEventType.Exit -> pressed = false
                    }
                }
            }
        }
}

// --- Page ------------------------------------------------------------------------------------

/** A page: collapsing large title over the tonal background, then a column of cards. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HubPage(title: String, onBack: (() -> Unit)?, content: LazyListScope.() -> Unit) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val background = MaterialTheme.colorScheme.surfaceContainer
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = background,
        topBar = {
            LargeTopAppBar(
                title = { Text(title, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.navigate_up),
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = background,
                    scrolledContainerColor = background,
                ),
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = padding.calculateTopPadding() + 4.dp,
                bottom = padding.calculateBottomPadding() + 28.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content,
        )
    }
}

// --- Cards -----------------------------------------------------------------------------------

/** Bento section: a large rounded card with an icon header and its rows. */
@Composable
fun SettingsCard(
    title: String?,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceBright),
    ) {
        Column(Modifier.padding(if (title != null) 20.dp else 12.dp)) {
            if (title != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 16.dp),
                ) {
                    if (icon != null) {
                        IconBadge(
                            icon = icon,
                            container = MaterialTheme.colorScheme.primaryContainer,
                            content = MaterialTheme.colorScheme.onPrimaryContainer,
                            shapeSize = 40,
                            rounded = true,
                        )
                        Spacer(Modifier.width(12.dp))
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    trailing?.invoke()
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
        }
    }
}

@Composable
private fun IconBadge(icon: ImageVector, container: Color, content: Color, shapeSize: Int, rounded: Boolean = false) {
    Surface(
        modifier = Modifier.size(shapeSize.dp),
        shape = if (rounded) MaterialTheme.shapes.medium else CircleShape,
        color = container,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size((shapeSize * 0.53f).dp))
        }
    }
}

private fun contrastOver(ink: Color, background: Color): Float {
    val a = ink.compositeOver(background).luminance() + 0.05f
    val b = background.luminance() + 0.05f
    return maxOf(a, b) / minOf(a, b)
}

/** The gradient's end color, moved until the dimmed ink still reads on it (WCAG 4.5:1). */
private fun readableGradientEnd(start: Color, end: Color, ink: Color): Color {
    val dim = ink.copy(alpha = 0.78f)
    val target = minOf(4.5f, contrastOver(dim, start))
    val toward = if (ink.luminance() > 0.5f) Color.Black else Color.White
    for (step in 0..20) {
        val candidate = lerp(end, toward, step / 20f)
        if (contrastOver(dim, candidate) >= target) return candidate
    }
    return start
}

/** The one gradient card at the top of the home page: name, version, live metrics. */
@Composable
fun HeroCard(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    badge: @Composable () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
    metrics: (@Composable RowScope.() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val start = colors.primaryContainer
    val ink = colors.onPrimaryContainer
    val end = remember(start, colors.tertiaryContainer, ink) {
        readableGradientEnd(start, colors.tertiaryContainer, ink)
    }
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(start, end)))
                .padding(22.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                badge()
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = ink)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = ink.copy(alpha = 0.8f))
                }
                trailing?.invoke()
            }
            if (metrics != null) {
                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), content = metrics)
            }
        }
    }
}

/** The ZeroOne monogram badge of the hero card. */
@Composable
fun MonogramBadge() {
    val ink = MaterialTheme.colorScheme.onPrimaryContainer
    Surface(Modifier.size(48.dp), shape = MaterialTheme.shapes.large, color = ink.copy(alpha = 0.14f)) {
        Box(contentAlignment = Alignment.Center) {
            Text("01", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, color = ink)
        }
    }
}

/** A value with its label inside the hero card; tapping opens where it is set. */
@Composable
fun RowScope.MetricTile(
    label: String,
    value: String,
    icon: ImageVector? = null,
    highlight: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = {
            onClick?.let {
                haptic(Haptic.CLICK)
                it()
            }
        },
        enabled = onClick != null,
        modifier = Modifier.weight(1f).squishable(onClick != null),
        shape = MaterialTheme.shapes.medium,
        color = if (highlight) colors.primary.copy(alpha = 0.22f) else colors.onPrimaryContainer.copy(alpha = 0.11f),
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) {
                    Icon(icon, contentDescription = null, tint = colors.onPrimaryContainer, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    value,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.onPrimaryContainer.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** A capsule: on the hero card, or a tonal one elsewhere. */
@Composable
fun StatusChip(
    label: String,
    icon: ImageVector? = null,
    onHero: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    val bg = if (onHero) colors.onPrimaryContainer.copy(alpha = if (onClick != null) 0.16f else 0.11f)
    else colors.secondaryContainer
    val fg = if (onHero) colors.onPrimaryContainer else colors.onSecondaryContainer
    Surface(
        onClick = {
            onClick?.let {
                haptic(Haptic.CLICK)
                it()
            }
        },
        enabled = onClick != null,
        shape = CircleShape,
        color = bg,
        modifier = Modifier.squishable(onClick != null, 0.95f),
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = fg)
        }
    }
}

/** Half-width tile for the quick controls row. */
@Composable
fun QuickToggleTile(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    val on = checked && enabled
    val container by animateColorAsState(if (on) colors.primaryContainer else colors.surfaceBright, label = "tile")
    val ink by animateColorAsState(if (on) colors.onPrimaryContainer else colors.onSurface, label = "tile_ink")
    val sub by animateColorAsState(
        if (on) colors.onPrimaryContainer.copy(alpha = 0.78f) else colors.onSurfaceVariant,
        label = "tile_sub",
    )
    val badgeBg by animateColorAsState(if (on) colors.primary else colors.secondaryContainer, label = "tile_badge")
    val badgeFg by animateColorAsState(if (on) colors.onPrimary else colors.onSecondaryContainer, label = "tile_badge_fg")
    Surface(
        onClick = {
            haptic(if (!checked) Haptic.TOGGLE_ON else Haptic.TOGGLE_OFF)
            onCheckedChange(!checked)
        },
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .height(112.dp)
            .alpha(if (enabled) 1f else 0.5f)
            .squishable(enabled, 0.94f),
        shape = MaterialTheme.shapes.large,
        color = container,
        border = if (on) BorderStroke(1.5.dp, colors.primary.copy(alpha = 0.5f)) else null,
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconBadge(icon, badgeBg, badgeFg, 38)
                Surface(shape = CircleShape, color = if (on) colors.primary.copy(alpha = 0.18f) else colors.surfaceContainerHigh) {
                    Text(
                        stringResource(if (on) R.string.state_on else R.string.state_off),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (on) colors.primary else colors.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                }
            }
            Column {
                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = ink,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = sub,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

// --- Rows ------------------------------------------------------------------------------------

/** A pill row that opens a page; the badge shows its current value. */
@Composable
fun NavRow(
    icon: ImageVector,
    title: String,
    summary: String?,
    badge: String? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = {
            haptic(Haptic.CLICK)
            onClick()
        },
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.5f).squishable(enabled),
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainerHigh.copy(alpha = 0.7f),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon, colors.secondaryContainer, colors.onSecondaryContainer, 40)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (badge != null) {
                        Spacer(Modifier.width(8.dp))
                        Pill(badge)
                    }
                }
                if (!summary.isNullOrEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    Text(summary, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/** A small value capsule. */
@Composable
fun Pill(text: String, container: Color = MaterialTheme.colorScheme.primaryContainer,
         content: Color = MaterialTheme.colorScheme.onPrimaryContainer) {
    Surface(shape = CircleShape, color = container) {
        Text(
            text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp),
        )
    }
}

/** A switch row: the whole pill toggles, and turns tonal while on. */
@Composable
fun SettingSwitch(
    title: String,
    subtitle: String?,
    checked: Boolean,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    val on = checked && enabled
    val container by animateColorAsState(
        if (on) colors.primaryContainer.copy(alpha = 0.55f) else colors.surfaceContainerHigh.copy(alpha = 0.7f),
        label = "switch",
    )
    val toggle = { value: Boolean ->
        haptic(if (value) Haptic.TOGGLE_ON else Haptic.TOGGLE_OFF)
        onCheckedChange(value)
    }
    Surface(
        onClick = { toggle(!checked) },
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.5f).squishable(enabled, 0.98f),
        shape = MaterialTheme.shapes.large,
        color = container,
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                IconBadge(
                    icon,
                    if (on) colors.primary.copy(alpha = 0.18f) else colors.secondaryContainer.copy(alpha = 0.55f),
                    if (on) colors.primary else colors.onSecondaryContainer,
                    36,
                )
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                if (!subtitle.isNullOrEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
            }
            Spacer(Modifier.width(12.dp))
            Switch(
                checked = checked,
                enabled = enabled,
                onCheckedChange = toggle,
                thumbContent = {
                    Icon(if (checked) Icons.Rounded.Check else Icons.Rounded.Close, contentDescription = null,
                        modifier = Modifier.size(14.dp))
                },
            )
        }
    }
}

data class ChoiceItem<T>(val value: T, val title: String, val summary: String? = null, val icon: ImageVector? = null)

/** Single choice as a stack of pills; the chosen one turns tonal with a check. */
@Composable
fun <T> ChoiceList(
    choices: List<ChoiceItem<T>>,
    selected: T,
    enabled: (T) -> Boolean = { true },
    onSelect: (T) -> Unit,
) {
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        choices.forEach { choice ->
            val isSelected = choice.value == selected
            val can = enabled(choice.value)
            val container by animateColorAsState(
                if (isSelected) colors.primaryContainer else colors.surfaceContainerHigh.copy(alpha = 0.7f),
                label = "choice",
            )
            val ink by animateColorAsState(if (isSelected) colors.onPrimaryContainer else colors.onSurface, label = "choice_ink")
            Surface(
                onClick = {
                    if (!isSelected) {
                        haptic(Haptic.CLICK)
                        onSelect(choice.value)
                    }
                },
                enabled = can,
                modifier = Modifier.fillMaxWidth().alpha(if (can) 1f else 0.5f).squishable(can),
                shape = if (isSelected) MaterialTheme.shapes.extraLarge else MaterialTheme.shapes.large,
                color = container,
                border = if (isSelected) BorderStroke(1.5.dp, colors.primary) else null,
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (choice.icon != null) {
                        Box(
                            Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) colors.primary else colors.secondaryContainer.copy(alpha = 0.65f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(choice.icon, contentDescription = null,
                                tint = if (isSelected) colors.onPrimary else colors.onSecondaryContainer,
                                modifier = Modifier.size(19.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(choice.title, style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium, color = ink)
                        if (!choice.summary.isNullOrEmpty()) {
                            Spacer(Modifier.height(2.dp))
                            Text(choice.summary, style = MaterialTheme.typography.bodySmall,
                                color = if (isSelected) colors.onPrimaryContainer.copy(alpha = 0.8f) else colors.onSurfaceVariant)
                        }
                    }
                    if (isSelected) {
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

/** Two columns of choice tiles, for short labels (animation presets). */
@Composable
fun <T> ChoiceGrid(choices: List<ChoiceItem<T>>, selected: T, onSelect: (T) -> Unit) {
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        choices.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { choice ->
                    val isSelected = choice.value == selected
                    val bg by animateColorAsState(
                        if (isSelected) colors.primaryContainer else colors.surfaceContainerHigh.copy(alpha = 0.7f),
                        label = "grid",
                    )
                    Surface(
                        onClick = {
                            if (!isSelected) {
                                haptic(Haptic.CLICK)
                                onSelect(choice.value)
                            }
                        },
                        modifier = Modifier.weight(1f).squishable(true, 0.95f),
                        shape = MaterialTheme.shapes.large,
                        color = bg,
                        border = if (isSelected) BorderStroke(1.5.dp, colors.primary) else null,
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (choice.icon != null) {
                                    IconBadge(
                                        choice.icon,
                                        if (isSelected) colors.primary else colors.secondaryContainer.copy(alpha = 0.7f),
                                        if (isSelected) colors.onPrimary else colors.onSecondaryContainer,
                                        32,
                                    )
                                }
                                if (isSelected) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.primary,
                                        modifier = Modifier.size(18.dp))
                                }
                            }
                            Text(
                                choice.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (isSelected) colors.onPrimaryContainer else colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** A label and its value on one pill (About, keybox details). */
@Composable
fun InfoRow(label: String, value: String, mono: Boolean = false) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(2.dp))
            Text(
                value,
                style = if (mono) {
                    MaterialTheme.typography.bodySmall.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
                } else {
                    MaterialTheme.typography.bodyLarge
                },
                fontWeight = if (mono) FontWeight.Normal else FontWeight.SemiBold,
            )
        }
    }
}

/** A tonal note card. */
@Composable
fun InfoBannerCard(summary: String, title: String? = null, icon: ImageVector = Icons.Rounded.Info) {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = colors.secondaryContainer.copy(alpha = 0.72f)),
    ) {
        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.Top) {
            IconBadge(icon, colors.secondary.copy(alpha = 0.16f), colors.onSecondaryContainer, 36)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f).padding(top = if (title == null) 8.dp else 0.dp)) {
                if (title != null) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                        color = colors.onSecondaryContainer)
                    Spacer(Modifier.height(4.dp))
                }
                Text(summary, style = MaterialTheme.typography.bodySmall,
                    color = colors.onSecondaryContainer.copy(alpha = 0.85f))
            }
        }
    }
}

/** A short title over a group of cards on the home page. */
@Composable
fun GroupTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 4.dp, top = 4.dp),
    )
}
