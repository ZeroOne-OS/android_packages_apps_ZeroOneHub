/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.content.Context
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.zeroone.hub.R
import org.zeroone.hub.ui.Haptic
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.rememberHaptic
import org.zeroone.support.expressive.ConnectedGroup
import org.zeroone.support.expressive.ExpressiveSwitch
import org.zeroone.support.expressive.connectedItemShape

private const val KEY_QS_PANEL_STYLE = "qs_panel_style"
private const val KEY_QS_TILE_LABEL_HIDE = "qs_tile_label_hide"
private const val KEY_QS_TILE_ICON_SHAPE = "qs_tile_icon_shape"
private const val KEY_QS_TILE_ANIMATION_STYLE = "qs_tile_animation_style"

private val QS_ICON_SHAPES = listOf(
    "circle" to "Circle",
    "squircle" to "Squircle",
    "ios_rounded_square" to "iOS Rounded",
    "rounded_rect" to "Rounded",
    "square" to "Square",
    "four_sided_cookie" to "Cookie 4",
    "seven_sided_cookie" to "Cookie 7",
    "arch" to "Arch",
    "pebble" to "Pebble",
    "teardrop" to "Teardrop",
    "hexagon" to "Hexagon",
    "flower" to "Flower",
    "heart" to "Heart",
    "leaf" to "Leaf",
    "cloudy" to "Cloudy",
    "just_icons" to "Icon Only",
    "outline_style" to "Outline",
    "dotted_circle" to "Dotted",
)

private val QS_TILE_ANIMATIONS = listOf(
    0 to R.string.qs_anim_none,
    1 to R.string.qs_anim_bounce,
    2 to R.string.qs_anim_ripple,
    3 to R.string.qs_anim_flip,
    4 to R.string.qs_anim_fade,
    5 to R.string.qs_anim_pulse,
    6 to R.string.qs_anim_shake,
    7 to R.string.qs_anim_wobble,
    8 to R.string.qs_anim_spin,
    9 to R.string.qs_anim_squish,
    10 to R.string.qs_anim_tilt,
    11 to R.string.qs_anim_heartbeat,
    12 to R.string.qs_anim_swing,
)

private fun saveCustomHeaderImage(context: Context, uri: Uri): String? {
    return runCatching {
        val dir = File(context.filesDir, "qs_headers").apply { mkdirs() }
        dir.setReadable(true, false)
        dir.setExecutable(true, false)
        context.filesDir.setExecutable(true, false)
        val outFile = File(dir, "custom_header_${System.currentTimeMillis()}.jpg")
        // Clean older header files
        dir.listFiles()?.filter { it != outFile }?.forEach { runCatching { it.delete() } }
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(outFile).use { output -> input.copyTo(output) }
        } ?: return null
        outFile.setReadable(true, false)
        outFile.absolutePath
    }.getOrNull()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QsAdvancedScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val haptic = rememberHaptic()
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme

    var classicStyle by remember {
        mutableStateOf(runCatching { Settings.Secure.getInt(cr, KEY_QS_PANEL_STYLE, 0) != 0 }.getOrDefault(false))
    }
    var hideLabel by remember {
        mutableStateOf(runCatching { Settings.Secure.getInt(cr, KEY_QS_TILE_LABEL_HIDE, 0) != 0 }.getOrDefault(false))
    }
    var iconShape by remember {
        mutableStateOf(
            runCatching { Settings.Secure.getString(cr, KEY_QS_TILE_ICON_SHAPE) }.getOrNull()
                ?.takeIf { it.isNotBlank() } ?: "circle",
        )
    }
    var animStyle by remember {
        mutableIntStateOf(runCatching { Settings.Secure.getInt(cr, KEY_QS_TILE_ANIMATION_STYLE, 0) }.getOrDefault(0))
    }

    val colKey = if (classicStyle) Settings.System.QS_LAYOUT_COLUMNS_CLASSIC else Settings.System.QS_LAYOUT_COLUMNS
    val colLandKey = if (classicStyle) Settings.System.QS_LAYOUT_COLUMNS_LANDSCAPE_CLASSIC else Settings.System.QS_LAYOUT_COLUMNS_LANDSCAPE
    val rowKey = if (classicStyle) Settings.System.QS_LAYOUT_ROWS_CLASSIC else Settings.System.QS_LAYOUT_ROWS
    val rowLandKey = if (classicStyle) Settings.System.QS_LAYOUT_ROWS_LANDSCAPE_CLASSIC else Settings.System.QS_LAYOUT_ROWS_LANDSCAPE
    val qqsRowKey = if (classicStyle) Settings.System.QQS_LAYOUT_ROWS_CLASSIC else Settings.System.QQS_LAYOUT_ROWS
    val qqsRowLandKey = if (classicStyle) Settings.System.QQS_LAYOUT_ROWS_LANDSCAPE_CLASSIC else Settings.System.QQS_LAYOUT_ROWS_LANDSCAPE

    var qsCols by remember(classicStyle) {
        mutableIntStateOf(runCatching { Settings.System.getInt(cr, colKey, 4) }.getOrDefault(4).coerceIn(2, 6))
    }
    var qsColsLand by remember(classicStyle) {
        mutableIntStateOf(runCatching { Settings.System.getInt(cr, colLandKey, 6) }.getOrDefault(6).coerceIn(4, 8))
    }
    var qsRows by remember(classicStyle) {
        mutableIntStateOf(runCatching { Settings.System.getInt(cr, rowKey, 4) }.getOrDefault(4).coerceIn(2, 6))
    }
    var qsRowsLand by remember(classicStyle) {
        mutableIntStateOf(runCatching { Settings.System.getInt(cr, rowLandKey, 2) }.getOrDefault(2).coerceIn(1, 4))
    }
    var qqsRows by remember(classicStyle) {
        mutableIntStateOf(runCatching { Settings.System.getInt(cr, qqsRowKey, 2) }.getOrDefault(2).coerceIn(1, 4))
    }
    var qqsRowsLand by remember(classicStyle) {
        mutableIntStateOf(runCatching { Settings.System.getInt(cr, qqsRowLandKey, 2) }.getOrDefault(2).coerceIn(1, 3))
    }

    var headerEnabled by remember {
        mutableStateOf(
            runCatching { Settings.System.getInt(cr, Settings.System.STATUS_BAR_CUSTOM_HEADER, 0) != 0 }
                .getOrDefault(false),
        )
    }
    var headerHeight by remember {
        mutableIntStateOf(
            runCatching { Settings.System.getInt(cr, Settings.System.STATUS_BAR_CUSTOM_HEADER_HEIGHT, 142) }
                .getOrDefault(142).coerceIn(80, 240),
        )
    }
    var headerShadow by remember {
        mutableIntStateOf(
            runCatching { Settings.System.getInt(cr, Settings.System.STATUS_BAR_CUSTOM_HEADER_SHADOW, 0) }
                .getOrDefault(0).coerceIn(0, 100),
        )
    }
    var headerPath by remember {
        mutableStateOf(
            runCatching { Settings.System.getString(cr, Settings.System.STATUS_BAR_FILE_HEADER_IMAGE) }.getOrNull(),
        )
    }

    val pickHeaderImage = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val saved = withContext(Dispatchers.IO) { saveCustomHeaderImage(context, uri) }
            if (saved != null) {
                headerPath = saved
                headerEnabled = true
                runCatching {
                    Settings.System.putString(cr, Settings.System.STATUS_BAR_CUSTOM_HEADER_PROVIDER, "file")
                    Settings.System.putString(cr, Settings.System.STATUS_BAR_FILE_HEADER_IMAGE, saved)
                    Settings.System.putInt(cr, Settings.System.STATUS_BAR_CUSTOM_HEADER, 1)
                }
                Toast.makeText(context, R.string.qs_adv_header_applied, Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, R.string.qs_adv_header_failed, Toast.LENGTH_SHORT).show()
            }
        }
    }

    HubPage(
        title = stringResource(R.string.qs_adv_title),
        subtitle = stringResource(R.string.qs_adv_subtitle),
        onBack = onBack,
    ) {
        // 1. Panel Style & Classic Tile Appearance
        item(key = "qs_adv_panel") {
            ConnectedGroup(label = stringResource(R.string.qs_adv_section_tiles)) {
                Surface(
                    shape = connectedItemShape(0, if (classicStyle) 3 else 2),
                    color = colors.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.qs_adv_panel_style),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(
                                false to R.string.qs_adv_style_card,
                                true to R.string.qs_adv_style_classic,
                            ).forEach { (isClassic, labelRes) ->
                                val selected = classicStyle == isClassic
                                Surface(
                                    onClick = {
                                        haptic(Haptic.CLICK)
                                        classicStyle = isClassic
                                        runCatching {
                                            Settings.Secure.putInt(cr, KEY_QS_PANEL_STYLE, if (isClassic) 1 else 0)
                                        }
                                    },
                                    shape = CircleShape,
                                    color = if (selected) colors.primary else colors.surfaceContainerHighest,
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 42.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = stringResource(labelRes),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (classicStyle) {
                    Surface(
                        shape = connectedItemShape(1, 3),
                        color = colors.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text(
                                    text = stringResource(R.string.qs_adv_hide_labels),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.onSurface,
                                )
                                Text(
                                    text = stringResource(R.string.qs_adv_hide_labels_summary),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                            ExpressiveSwitch(
                                checked = hideLabel,
                                onCheckedChange = { v ->
                                    haptic(if (v) Haptic.TOGGLE_ON else Haptic.TOGGLE_OFF)
                                    hideLabel = v
                                    runCatching {
                                        Settings.Secure.putInt(cr, KEY_QS_TILE_LABEL_HIDE, if (v) 1 else 0)
                                    }
                                },
                            )
                        }
                    }
                }

                Surface(
                    shape = connectedItemShape(if (classicStyle) 2 else 1, if (classicStyle) 3 else 2),
                    color = colors.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.qs_adv_icon_shape),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            QS_ICON_SHAPES.forEach { (key, label) ->
                                val selected = iconShape == key
                                Surface(
                                    onClick = {
                                        haptic(Haptic.CLICK)
                                        iconShape = key
                                        runCatching { Settings.Secure.putString(cr, KEY_QS_TILE_ICON_SHAPE, key) }
                                    },
                                    shape = CircleShape,
                                    color = if (selected) colors.primary else colors.surfaceContainerHighest,
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Tile Toggle Animation
        item(key = "qs_adv_anim") {
            ConnectedGroup(label = stringResource(R.string.qs_adv_section_anim)) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = colors.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        QS_TILE_ANIMATIONS.forEach { (id, labelRes) ->
                            val selected = animStyle == id
                            Surface(
                                onClick = {
                                    haptic(Haptic.CLICK)
                                    animStyle = id
                                    runCatching { Settings.Secure.putInt(cr, KEY_QS_TILE_ANIMATION_STYLE, id) }
                                },
                                shape = CircleShape,
                                color = if (selected) colors.primary else colors.surfaceContainerHighest,
                            ) {
                                Text(
                                    text = stringResource(labelRes),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Grid Columns & Rows (Portrait & Landscape)
        item(key = "qs_adv_grid") {
            ConnectedGroup(label = stringResource(R.string.qs_adv_section_grid)) {
                IntSliderRow(
                    title = stringResource(R.string.qs_adv_cols_portrait),
                    value = qsCols,
                    range = 2..6,
                    index = 0,
                    count = 6,
                ) { v ->
                    qsCols = v
                    runCatching { Settings.System.putInt(cr, colKey, v) }
                }
                IntSliderRow(
                    title = stringResource(R.string.qs_adv_rows_portrait),
                    value = qsRows,
                    range = 2..6,
                    index = 1,
                    count = 6,
                ) { v ->
                    qsRows = v
                    runCatching { Settings.System.putInt(cr, rowKey, v) }
                }
                IntSliderRow(
                    title = stringResource(R.string.qs_adv_qqs_rows_portrait),
                    value = qqsRows,
                    range = 1..4,
                    index = 2,
                    count = 6,
                ) { v ->
                    qqsRows = v
                    runCatching { Settings.System.putInt(cr, qqsRowKey, v) }
                }
                IntSliderRow(
                    title = stringResource(R.string.qs_adv_cols_landscape),
                    value = qsColsLand,
                    range = 4..8,
                    index = 3,
                    count = 6,
                ) { v ->
                    qsColsLand = v
                    runCatching { Settings.System.putInt(cr, colLandKey, v) }
                }
                IntSliderRow(
                    title = stringResource(R.string.qs_adv_rows_landscape),
                    value = qsRowsLand,
                    range = 1..4,
                    index = 4,
                    count = 6,
                ) { v ->
                    qsRowsLand = v
                    runCatching { Settings.System.putInt(cr, rowLandKey, v) }
                }
                IntSliderRow(
                    title = stringResource(R.string.qs_adv_qqs_rows_landscape),
                    value = qqsRowsLand,
                    range = 1..3,
                    index = 5,
                    count = 6,
                ) { v ->
                    qqsRowsLand = v
                    runCatching { Settings.System.putInt(cr, qqsRowLandKey, v) }
                }
            }
        }

        // 4. QS Custom Header Image
        item(key = "qs_adv_header") {
            ConnectedGroup(label = stringResource(R.string.qs_adv_section_header)) {
                Surface(
                    shape = connectedItemShape(0, 4),
                    color = colors.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = stringResource(R.string.qs_adv_header_enable),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface,
                            )
                            Text(
                                text = headerPath?.substringAfterLast('/')
                                    ?: stringResource(R.string.qs_adv_header_summary),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                        ExpressiveSwitch(
                            checked = headerEnabled,
                            onCheckedChange = { v ->
                                haptic(if (v) Haptic.TOGGLE_ON else Haptic.TOGGLE_OFF)
                                headerEnabled = v
                                runCatching {
                                    Settings.System.putInt(cr, Settings.System.STATUS_BAR_CUSTOM_HEADER, if (v) 1 else 0)
                                }
                            },
                        )
                    }
                }
                Surface(
                    shape = connectedItemShape(1, 4),
                    color = colors.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = {
                                haptic(Haptic.CLICK)
                                pickHeaderImage.launch(arrayOf("image/*"))
                            },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 44.dp),
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.qs_adv_header_pick))
                        }
                        if (headerPath != null) {
                            FilledTonalButton(
                                onClick = {
                                    haptic(Haptic.CLICK)
                                    headerPath = null
                                    headerEnabled = false
                                    runCatching {
                                        Settings.System.putInt(cr, Settings.System.STATUS_BAR_CUSTOM_HEADER, 0)
                                        Settings.System.putString(cr, Settings.System.STATUS_BAR_FILE_HEADER_IMAGE, "")
                                    }
                                },
                                shape = CircleShape,
                                modifier = Modifier.defaultMinSize(minHeight = 44.dp),
                            ) {
                                Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                IntSliderRow(
                    title = stringResource(R.string.qs_adv_header_height),
                    value = headerHeight,
                    range = 80..240,
                    suffix = " dp",
                    enabled = headerEnabled,
                    index = 2,
                    count = 4,
                ) { v ->
                    headerHeight = v
                    runCatching { Settings.System.putInt(cr, Settings.System.STATUS_BAR_CUSTOM_HEADER_HEIGHT, v) }
                }
                IntSliderRow(
                    title = stringResource(R.string.qs_adv_header_shadow),
                    value = headerShadow,
                    range = 0..100,
                    suffix = "%",
                    enabled = headerEnabled,
                    index = 3,
                    count = 4,
                ) { v ->
                    headerShadow = v
                    runCatching { Settings.System.putInt(cr, Settings.System.STATUS_BAR_CUSTOM_HEADER_SHADOW, v) }
                }
            }
        }
    }
}

@Composable
private fun IntSliderRow(
    title: String,
    value: Int,
    range: IntRange,
    index: Int,
    count: Int,
    suffix: String = "",
    enabled: Boolean = true,
    onChange: (Int) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val haptic = rememberHaptic()
    var draft by remember(value) { mutableIntStateOf(value) }
    Surface(
        shape = connectedItemShape(index, count),
        color = colors.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.48f),
    ) {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(text = title, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                Text(text = "$draft$suffix", style = MaterialTheme.typography.labelLarge, color = colors.primary)
            }
            Slider(
                value = draft.toFloat(),
                enabled = enabled,
                onValueChange = { draft = it.roundToInt().coerceIn(range.first, range.last) },
                onValueChangeFinished = {
                    haptic(Haptic.CLICK)
                    onChange(draft)
                },
                valueRange = range.first.toFloat()..range.last.toFloat(),
                steps = (range.last - range.first - 1).coerceAtLeast(0).coerceAtMost(32),
            )
        }
    }
}
