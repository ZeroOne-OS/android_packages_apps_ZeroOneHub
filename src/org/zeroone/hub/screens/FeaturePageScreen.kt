/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import org.zeroone.hub.R
import org.zeroone.hub.data.FeatureSpec
import org.zeroone.hub.data.FeatureSpec.Item
import org.zeroone.hub.data.FeatureSpec.Type
import org.zeroone.hub.ui.ChoiceItem
import org.zeroone.hub.ui.ChoiceList
import org.zeroone.hub.ui.Haptic
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.NavRow
import org.zeroone.hub.ui.Pill
import org.zeroone.hub.ui.SettingSwitch
import org.zeroone.hub.ui.SettingsCard
import org.zeroone.hub.ui.rememberHaptic
import org.zeroone.hub.ui.squishable

/** A feature page from FeatureSpec: its sections as cards, each setting in our row styles. */
@Composable
fun FeaturePageScreen(pageId: String, onOpen: (String) -> Unit, onBack: () -> Unit, focus: String? = null) {
    val context = LocalContext.current
    val page = remember(pageId) { FeatureSpec.page(context, pageId) }
    // Bumped on every change, so dependent rows read their switch again
    var version by remember { mutableIntStateOf(0) }
    val title = page?.let { FeatureSpec.text(context, it.title) } ?: ""
    val listState = rememberLazyListState()

    // Opened from search: bring the setting's card into view (once, not again on rotation)
    var scrolled by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(page, focus) {
        if (scrolled || page == null || focus == null) return@LaunchedEffect
        val section = page.sections.indexOfFirst { s -> s.items.any { focusId(it) == focus } }
        if (section < 0) return@LaunchedEffect
        // Items before the sections: the large title, then the page's extra card
        val before = (if (title.isNotBlank()) 1 else 0) +
            (if (pageId == "notifications" || pageId == "live_status") 1 else 0)
        scrolled = true
        listState.animateScrollToItem(before + section)
    }

    HubPage(title = title, onBack = onBack, listState = listState) {
        page ?: return@HubPage
        if (pageId == "notifications") {
            item(key = "notifications_shade_style_card") {
                NotificationShadeStyleCard()
            }
        }
        if (pageId == "live_status") {
            item(key = "live_status_theme_shortcut") {
                SettingsCard(title = stringResource(R.string.di_theme_section), icon = Icons.Rounded.Palette) {
                    NavRow(
                        icon = Icons.Rounded.Palette,
                        title = stringResource(R.string.di_theme_title),
                        summary = stringResource(R.string.di_theme_summary),
                        onClick = { onOpen("dynamic_island_style") },
                    )
                }
            }
        }
        featurePageSections(
            context = context,
            page = page,
            version = version,
            onVersionBump = { version++ },
            onOpen = onOpen,
        )
    }
}

/** How search names a setting: its key, and for FLAG items "key#flag". */
internal fun focusId(item: Item): String? = item.key?.let { k -> item.flag?.let { "$k#$it" } ?: k }

/** Appends all sections of a [FeatureSpec.Page] into a [HubPage] LazyColumn. */
internal fun LazyListScope.featurePageSections(
    context: Context,
    page: FeatureSpec.Page,
    version: Int,
    onVersionBump: () -> Unit,
    onOpen: (String) -> Unit,
) {
    val cr = context.contentResolver
    val byKey = page.sections.flatMap { it.items }.filter { it.key != null }.associateBy { it.key!! }
    page.sections.forEach { section ->
        item(key = "spec-${page.id}-${section.title}-${section.items.firstOrNull()?.key}") {
            @Suppress("UNUSED_EXPRESSION") version
            SettingsCard(
                title = FeatureSpec.text(context, section.title),
                icon = if (section.title != null) Icons.Rounded.Tune else null,
            ) {
                section.items.forEach { item ->
                    val dep = item.dependency?.let { byKey[it] }
                    val enabled = dep == null || FeatureSpec.switchValue(cr, dep)
                    FeatureRow(item, enabled, onOpen, onVersionBump)
                }
            }
        }
    }
}

@Composable
private fun FeatureRow(item: Item, enabled: Boolean, onOpen: (String) -> Unit, onChanged: () -> Unit) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val title = FeatureSpec.text(context, item.title) ?: return
    val summary = FeatureSpec.text(context, item.summary)
    when (item.type) {
        Type.SWITCH -> {
            var on by remember(item.key) { mutableStateOf(FeatureSpec.switchValue(cr, item)) }
            SettingSwitch(title, summary, on, enabled = enabled) {
                if (FeatureSpec.setSwitch(cr, item, it)) { on = it; onChanged() }
            }
        }
        Type.FLAG -> {
            var on by remember(item.key, item.flag) { mutableStateOf(FeatureSpec.flagValue(cr, item)) }
            SettingSwitch(title, summary, on, enabled = enabled) {
                if (FeatureSpec.setFlag(cr, item, it)) { on = it; onChanged() }
            }
        }
        Type.SLIDER -> SliderRow(item, title, summary, enabled, onChanged)
        Type.LIST -> ListRow(item, title, summary, enabled, onChanged)
        Type.COLOR -> ColorRow(item, title, summary, enabled, onChanged)
        Type.PAGE -> NavRow(Icons.Rounded.ChevronRight, title, summary, enabled = enabled) { item.page?.let(onOpen) }
    }
}

@Composable
private fun SliderRow(item: Item, title: String, summary: String?, enabled: Boolean, onChanged: () -> Unit) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val haptic = rememberHaptic()
    var value by remember(item.key) { mutableIntStateOf(FeatureSpec.intValue(cr, item).coerceIn(item.min, item.max)) }
    var dragging by remember { mutableStateOf<Float?>(null) }
    val shown = dragging?.let { snap(it, item) } ?: value
    val unit = FeatureSpec.text(context, item.unit).orEmpty()
    Surface(
        modifier = Modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.5f),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                    if (!summary.isNullOrEmpty()) {
                        Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.width(8.dp))
                Pill("$shown$unit")
            }
            Slider(
                value = (dragging ?: value.toFloat()),
                onValueChange = {
                    if (snap(it, item) != shown) haptic(Haptic.CLICK)
                    dragging = it
                },
                onValueChangeFinished = {
                    val v = shown
                    dragging = null
                    if (FeatureSpec.putString(cr, item.ns ?: return@Slider, item.key ?: return@Slider, v.toString())) {
                        value = v
                        onChanged()
                    }
                },
                valueRange = item.min.toFloat()..item.max.toFloat(),
                steps = (((item.max - item.min) / item.step) - 1).coerceIn(0, 200),
                enabled = enabled,
            )
        }
    }
}

private fun snap(raw: Float, item: Item): Int =
    (item.min + ((raw - item.min) / item.step).roundToInt() * item.step).coerceIn(item.min, item.max)

@Composable
private fun ListRow(item: Item, title: String, summary: String?, enabled: Boolean, onChanged: () -> Unit) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val entries = remember(item.entries) { FeatureSpec.array(context, item.entries) }
    var current by remember(item.key) { mutableStateOf(FeatureSpec.listValue(cr, item)) }
    var open by remember { mutableStateOf(false) }
    val label = entries.getOrNull(item.values.indexOf(current))
    NavRow(Icons.Rounded.Tune, title, summary ?: label, badge = label, enabled = enabled) { open = true }
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(title, fontWeight = FontWeight.Bold) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    ChoiceList(
                        choices = item.values.mapIndexed { i, v -> ChoiceItem(v, entries.getOrNull(i) ?: v) },
                        selected = current,
                    ) { v ->
                        if (FeatureSpec.putString(cr, item.ns ?: return@ChoiceList, item.key ?: return@ChoiceList, v)) {
                            current = v
                            onChanged()
                        }
                        open = false
                    }
                }
            },
            confirmButton = { TextButton(onClick = { open = false }) { Text(stringResource(android.R.string.cancel)) } },
        )
    }
}

// The accents offered for color settings: Material-ish hues that read on light and dark
private val SWATCHES = listOf(
    0xFF4285F4, 0xFF00BCD4, 0xFF009688, 0xFF4CAF50, 0xFF8BC34A, 0xFFFFC107,
    0xFFFF9800, 0xFFFF5722, 0xFFF44336, 0xFFE91E63, 0xFF9C27B0, 0xFF673AB7,
    0xFF3F51B5, 0xFF607D8B, 0xFFFFFFFF, 0xFF000000,
).map { it.toInt() }

@Composable
private fun ColorRow(item: Item, title: String, summary: String?, enabled: Boolean, onChanged: () -> Unit) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val haptic = rememberHaptic()
    var color by remember(item.key) {
        mutableStateOf(FeatureSpec.getString(cr, item.ns ?: "system", item.key ?: "")?.let { parseColor(it) } ?: parseColor(item.default?.toString()))
    }
    var open by remember { mutableStateOf(false) }
    NavRow(Icons.Rounded.Palette, title, summary, badge = color?.let { "#%06X".format(it and 0xFFFFFF) }, enabled = enabled) { open = true }
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(title, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SWATCHES.chunked(4).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            row.forEach { c ->
                                Box(
                                    Modifier
                                        .size(48.dp)
                                        .squishable()
                                        .background(Color(c), CircleShape)
                                        .border(
                                            if (c == color) 3.dp else 1.dp,
                                            if (c == color) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                            CircleShape,
                                        )
                                        .clickable {
                                            haptic(Haptic.CLICK)
                                            if (FeatureSpec.putString(cr, item.ns ?: return@clickable, item.key ?: return@clickable, c.toString())) {
                                                color = c
                                                onChanged()
                                            }
                                            open = false
                                        },
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                }
            },
            confirmButton = { TextButton(onClick = { open = false }) { Text(stringResource(android.R.string.cancel)) } },
        )
    }
}

private fun parseColor(s: String?): Int? {
    if (s.isNullOrBlank()) return null
    return s.trim().toLongOrNull()?.toInt()
        ?: runCatching { android.graphics.Color.parseColor(s.trim()) }.getOrNull()
}
