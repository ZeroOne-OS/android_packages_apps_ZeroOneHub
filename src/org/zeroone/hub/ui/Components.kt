/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.zeroone.hub.R
import org.zeroone.support.expressive.CookieIconBadge
import org.zeroone.support.expressive.ExpressiveSectionLabel
import org.zeroone.support.expressive.ExpressiveSwitch
import org.zeroone.support.expressive.ExpressiveTone
import org.zeroone.support.expressive.LocalAnimationsEnabled
import org.zeroone.support.expressive.connectedItemShape
import org.zeroone.support.expressive.expressiveSpring
import org.zeroone.support.expressive.expressiveSquish
import org.zeroone.support.expressive.rememberTonePair

// --- Re-exported feedback primitives from ZeroOneExpressiveUI --------------------------------

object Haptic {
    const val CLICK = org.zeroone.support.expressive.Haptic.CLICK
    const val TOGGLE_ON = org.zeroone.support.expressive.Haptic.TOGGLE_ON
    const val TOGGLE_OFF = org.zeroone.support.expressive.Haptic.TOGGLE_OFF
}

@Composable
fun rememberHaptic(): (Int) -> Unit = org.zeroone.support.expressive.rememberHaptic()

fun Modifier.squishable(enabled: Boolean = true, scaleDown: Float = 0.96f): Modifier =
    expressiveSquish(enabled = enabled, scaleDown = scaleDown)

// --- Page chrome -----------------------------------------------------------------------------

/** Circular tonal top-bar icon button matching ZeroOne Serene Editorial chrome. */
@Composable
fun HubTopBarCircleButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val serene = rememberHubSerenePalette()
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (serene.isDark) serene.well else serene.card,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier
            .size(40.dp)
            .squishable(scaleDown = 0.92f),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

/** Expressive Hub page: clean circular back arrow, optional eyebrow + large header + subtitle, and scrollable content. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HubPage(
    title: String,
    onBack: (() -> Unit)?,
    subtitle: String? = null,
    eyebrow: String? = null,
    showLargeTitle: Boolean = true,
    bottomContentPadding: Dp = 28.dp,
    listState: LazyListState = rememberLazyListState(),
    actions: @Composable RowScope.() -> Unit = {},
    content: LazyListScope.() -> Unit,
) {
    val serene = rememberHubSerenePalette()
    val background = serene.canvas
    Scaffold(
        containerColor = background,
        topBar = {
            TopAppBar(
                title = {
                    if (!showLargeTitle && title.isNotBlank()) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                navigationIcon = {
                    if (onBack != null) {
                        Box(modifier = Modifier.padding(start = 12.dp)) {
                            HubTopBarCircleButton(
                                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.navigate_up),
                                onClick = onBack,
                            )
                        }
                    }
                },
                actions = {
                    Row(
                        modifier = Modifier.padding(end = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        content = actions,
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = background,
                    scrolledContainerColor = background,
                ),
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = padding.calculateTopPadding() + 4.dp,
                bottom = padding.calculateBottomPadding() + bottomContentPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (showLargeTitle && title.isNotBlank()) {
                item(key = "__header__") {
                    Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)) {
                        if (!eyebrow.isNullOrBlank()) {
                            Text(
                                text = eyebrow.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(4.dp))
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            content()
        }
    }
}

// --- Expressive cards & rows (shared by feature sub-pages) -----------------------------------

@Composable
fun SettingsCard(
    title: String?,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (!title.isNullOrBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                trailing?.invoke()
            }
            Spacer(Modifier.height(4.dp))
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = if (isSystemInDarkTheme()) {
                MaterialTheme.colorScheme.surfaceContainerHigh
            } else {
                MaterialTheme.colorScheme.surfaceContainerLowest
            },
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                content = content,
            )
        }
    }
}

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
    val tone = rememberTonePair(ExpressiveTone.PRIMARY)
    Surface(
        onClick = {
            haptic(Haptic.CLICK)
            onClick()
        },
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.48f)
            .squishable(enabled, 0.97f),
        shape = RoundedCornerShape(20.dp),
        color = colors.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .defaultMinSize(minHeight = 60.dp)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CookieIconBadge(
                icon = icon,
                containerColor = tone.container,
                iconTint = tone.onContainer,
                lobes = 8,
                size = 38.dp,
                iconSize = 19.dp,
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface,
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
                    Text(
                        summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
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

@Composable
fun Pill(
    text: String,
    container: Color = MaterialTheme.colorScheme.primaryContainer,
    content: Color = MaterialTheme.colorScheme.onPrimaryContainer,
) {
    Surface(shape = CircleShape, color = container) {
        Text(
            text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
        )
    }
}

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
    val animationsEnabled = LocalAnimationsEnabled.current
    val on = checked && enabled
    val container by animateColorAsState(
        targetValue = if (on) colors.primaryContainer.copy(alpha = 0.45f) else colors.surfaceContainerLow,
        animationSpec = expressiveSpring(animationsEnabled),
        label = "switch_row",
    )
    val toggle = { value: Boolean ->
        haptic(if (value) Haptic.TOGGLE_ON else Haptic.TOGGLE_OFF)
        onCheckedChange(value)
    }
    Surface(
        onClick = { toggle(!checked) },
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.48f)
            .squishable(enabled, 0.98f),
        shape = RoundedCornerShape(20.dp),
        color = container,
    ) {
        Row(
            modifier = Modifier
                .defaultMinSize(minHeight = 60.dp)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                CookieIconBadge(
                    icon = icon,
                    containerColor = if (on) colors.primaryContainer else colors.surfaceContainerHigh,
                    iconTint = if (on) colors.onPrimaryContainer else colors.onSurfaceVariant,
                    lobes = 8,
                    size = 38.dp,
                    iconSize = 19.dp,
                )
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                if (!subtitle.isNullOrEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
            }
            Spacer(Modifier.width(12.dp))
            ExpressiveSwitch(checked = checked, enabled = enabled, onCheckedChange = toggle)
        }
    }
}

data class ChoiceItem<T>(
    val value: T,
    val title: String,
    val summary: String? = null,
    val icon: ImageVector? = null,
)

@Composable
fun <T> ChoiceList(
    choices: List<ChoiceItem<T>>,
    selected: T,
    enabled: (T) -> Boolean = { true },
    onSelect: (T) -> Unit,
) {
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    val animationsEnabled = LocalAnimationsEnabled.current
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        choices.forEachIndexed { index, choice ->
            val isSelected = choice.value == selected
            val can = enabled(choice.value)
            val container by animateColorAsState(
                targetValue = if (isSelected) colors.primaryContainer else colors.surfaceContainerLow,
                animationSpec = expressiveSpring(animationsEnabled),
                label = "choice_bg",
            )
            val ink by animateColorAsState(
                targetValue = if (isSelected) colors.onPrimaryContainer else colors.onSurface,
                animationSpec = expressiveSpring(animationsEnabled),
                label = "choice_ink",
            )
            val shape = connectedItemShape(index, choices.size, outer = 22.dp, inner = 8.dp)
            Surface(
                onClick = {
                    if (!isSelected) {
                        haptic(Haptic.CLICK)
                        onSelect(choice.value)
                    }
                },
                enabled = can,
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (can) 1f else 0.48f)
                    .squishable(can, 0.98f),
                shape = shape,
                color = container,
                border = if (isSelected) BorderStroke(1.5.dp, colors.primary) else null,
            ) {
                Row(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 56.dp)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (choice.icon != null) {
                        CookieIconBadge(
                            icon = choice.icon,
                            containerColor = if (isSelected) colors.primary else colors.surfaceContainerHigh,
                            iconTint = if (isSelected) colors.onPrimary else colors.onSurfaceVariant,
                            lobes = 8,
                            size = 36.dp,
                            iconSize = 18.dp,
                        )
                        Spacer(Modifier.width(12.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            choice.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = ink,
                        )
                        if (!choice.summary.isNullOrEmpty()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                choice.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isSelected) colors.onPrimaryContainer.copy(alpha = 0.82f)
                                else colors.onSurfaceVariant,
                            )
                        }
                    }
                    if (isSelected) {
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun <T> ChoiceGrid(choices: List<ChoiceItem<T>>, selected: T, onSelect: (T) -> Unit) {
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    val animationsEnabled = LocalAnimationsEnabled.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        choices.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { choice ->
                    val isSelected = choice.value == selected
                    val bg by animateColorAsState(
                        targetValue = if (isSelected) colors.primaryContainer else colors.surfaceContainerLow,
                        animationSpec = expressiveSpring(animationsEnabled),
                        label = "grid_bg",
                    )
                    Surface(
                        onClick = {
                            if (!isSelected) {
                                haptic(Haptic.CLICK)
                                onSelect(choice.value)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 84.dp)
                            .squishable(true, 0.96f),
                        shape = RoundedCornerShape(22.dp),
                        color = bg,
                        border = if (isSelected) BorderStroke(1.5.dp, colors.primary) else null,
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (choice.icon != null) {
                                    CookieIconBadge(
                                        icon = choice.icon,
                                        containerColor = if (isSelected) colors.primary else colors.surfaceContainerHigh,
                                        iconTint = if (isSelected) colors.onPrimary else colors.onSurfaceVariant,
                                        lobes = 8,
                                        size = 34.dp,
                                        iconSize = 17.dp,
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = colors.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Text(
                                choice.title,
                                style = MaterialTheme.typography.titleSmall,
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

@Composable
fun InfoRow(label: String, value: String, mono: Boolean = false) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 11.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(2.dp))
            Text(
                value,
                style = if (mono) {
                    MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                } else {
                    MaterialTheme.typography.bodyLarge
                },
                fontWeight = if (mono) FontWeight.Normal else FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
fun InfoBannerCard(summary: String, title: String? = null, icon: ImageVector = Icons.Rounded.Info) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = colors.secondaryContainer.copy(alpha = 0.72f),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
            CookieIconBadge(
                icon = icon,
                containerColor = colors.secondary.copy(alpha = 0.16f),
                iconTint = colors.onSecondaryContainer,
                lobes = 8,
                size = 36.dp,
                iconSize = 18.dp,
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f).padding(top = if (title == null) 6.dp else 0.dp)) {
                if (title != null) {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSecondaryContainer,
                    )
                    Spacer(Modifier.height(4.dp))
                }
                Text(
                    summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSecondaryContainer.copy(alpha = 0.88f),
                )
            }
        }
    }
}

@Composable
fun GroupTitle(text: String) {
    ExpressiveSectionLabel(text = text)
}
