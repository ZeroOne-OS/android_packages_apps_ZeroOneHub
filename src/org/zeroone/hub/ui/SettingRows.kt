/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.zeroone.support.expressive.ExpressiveSwitch

/*
 * The compact rows of the redesigned pages: a quiet group label, one card per group, and rows
 * that show what a setting is set to instead of explaining it.
 */

/** A group of rows: [title] above one card. */
@Composable
fun HubGroup(
    title: String?,
    modifier: Modifier = Modifier,
    note: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val serene = rememberHubSerenePalette()
    Column(modifier = modifier.fillMaxWidth()) {
        if (title != null || trailing != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 6.dp, top = 4.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = title.orEmpty(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                trailing?.invoke()
            }
        }
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = serene.card,
            contentColor = colors.onSurface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(vertical = 6.dp), content = content)
        }
        if (!note.isNullOrBlank()) {
            Text(
                text = note,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 8.dp),
            )
        }
    }
}

@Composable
private fun RowIcon(icon: ImageVector) {
    val serene = rememberHubSerenePalette()
    Box(
        modifier = Modifier.size(34.dp).clip(CircleShape).background(serene.tonalActive),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun ColumnScope.RowTexts(title: String, summary: String?) {
    val colors = MaterialTheme.colorScheme
    Text(
        text = title,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.Medium,
        color = colors.onSurface,
    )
    if (!summary.isNullOrBlank()) {
        Text(
            text = summary,
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )
    }
}

/**
 * Opens a page or runs something; [value] is the current state, on the right. A row that opens more
 * rows under it passes whether they are shown as [expanded].
 */
@Composable
fun HubValueRow(
    title: String,
    value: String? = null,
    icon: ImageVector? = null,
    summary: String? = null,
    enabled: Boolean = true,
    chevron: Boolean = true,
    expanded: Boolean? = null,
    onClick: () -> Unit,
) {
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.45f)
            .clickable(enabled = enabled, role = Role.Button) { haptic(Haptic.CLICK); onClick() }
            .defaultMinSize(minHeight = 56.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (icon != null) RowIcon(icon)
        Column(modifier = Modifier.weight(1f)) { RowTexts(title, summary) }
        if (!value.isNullOrBlank()) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.End,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 150.dp),
            )
        }
        if (chevron) {
            Icon(
                when (expanded) {
                    true -> Icons.Rounded.KeyboardArrowUp
                    false -> Icons.Rounded.KeyboardArrowDown
                    null -> Icons.AutoMirrored.Rounded.KeyboardArrowRight
                },
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
fun HubToggleRow(
    title: String,
    checked: Boolean,
    icon: ImageVector? = null,
    summary: String? = null,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit,
) {
    val haptic = rememberHaptic()
    val change: (Boolean) -> Unit = {
        haptic(if (it) Haptic.TOGGLE_ON else Haptic.TOGGLE_OFF)
        onChange(it)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.45f)
            .clickable(enabled = enabled) { change(!checked) }
            .defaultMinSize(minHeight = 56.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (icon != null) RowIcon(icon)
        Column(modifier = Modifier.weight(1f)) { RowTexts(title, summary) }
        ExpressiveSwitch(checked = checked, onCheckedChange = change, enabled = enabled)
    }
}

/** One of two to four choices, side by side. */
@Composable
fun <T> HubSegmented(
    options: List<Pair<T, String>>,
    selected: T,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onSelect: (T) -> Unit,
) {
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    val serene = rememberHubSerenePalette()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .alpha(if (enabled) 1f else 0.45f)
            .clip(RoundedCornerShape(18.dp))
            .background(serene.well)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { (value, label) ->
            val sel = value == selected
            val bg by animateColorAsState(if (sel) colors.primary else Color.Transparent, label = "segment")
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(14.dp))
                    .background(bg)
                    .clickable(enabled = enabled) { if (!sel) { haptic(Haptic.CLICK); onSelect(value) } }
                    .semantics { role = Role.RadioButton; this.selected = sel }
                    .defaultMinSize(minHeight = 40.dp)
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (sel) colors.onPrimary else colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun HubChip(
    label: String,
    selected: Boolean,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    onClick: () -> Unit,
) {
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    val serene = rememberHubSerenePalette()
    Surface(
        onClick = { haptic(Haptic.CLICK); onClick() },
        enabled = enabled,
        shape = CircleShape,
        color = if (selected) colors.primary else serene.well,
        contentColor = if (selected) colors.onPrimary else colors.onSurface,
        border = if (selected) null else BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.4f)),
        modifier = Modifier.semantics { role = Role.RadioButton; this.selected = selected },
    ) {
        Row(
            modifier = Modifier.defaultMinSize(minHeight = 38.dp).padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (icon != null) Icon(icon, null, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

/** One of many choices, as chips that wrap. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> HubChips(
    options: List<Pair<T, String>>,
    selected: T,
    enabled: Boolean = true,
    onSelect: (T) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.alpha(if (enabled) 1f else 0.45f),
    ) {
        options.forEach { (value, label) ->
            HubChip(label, value == selected, enabled = enabled) { onSelect(value) }
        }
    }
}

/** A titled choice: segments for up to four options, wrapping chips for more. */
@Composable
fun <T> HubChoiceRow(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    icon: ImageVector? = null,
    summary: String? = null,
    enabled: Boolean = true,
    chips: Boolean = options.size > 4,
    onSelect: (T) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.alpha(if (enabled) 1f else 0.45f),
        ) {
            if (icon != null) RowIcon(icon)
            Column(modifier = Modifier.weight(1f)) { RowTexts(title, summary) }
        }
        if (chips) {
            HubChips(options, selected, enabled, onSelect)
        } else {
            HubSegmented(options, selected, enabled = enabled, onSelect = onSelect)
        }
    }
}

/** A slider with its value in words on the right of the title. */
@Composable
fun HubSliderRow(
    title: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    enabled: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
    onFinished: (() -> Unit)? = null,
    onChange: (Float) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.45f)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = colors.primary,
            )
            trailing?.invoke()
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            onValueChangeFinished = onFinished,
            valueRange = range,
            steps = steps,
            enabled = enabled,
        )
    }
}

/** A row of chips that scrolls sideways, for filters. */
@Composable
fun <T> HubFilterChips(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { (value, label) -> HubChip(label, value == selected) { onSelect(value) } }
    }
}

/** A plain sentence inside a group. */
@Composable
fun HubNoteRow(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
}
