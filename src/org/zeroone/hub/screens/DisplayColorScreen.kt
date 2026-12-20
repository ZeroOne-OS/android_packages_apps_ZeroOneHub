/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.content.ContentResolver
import android.content.Intent
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.zeroone.hub.R
import org.zeroone.hub.ui.HubGlassChip
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.HubSereneSectionCard
import org.zeroone.hub.ui.HubSilkHeroCard
import org.zeroone.hub.ui.InfoBannerCard
import org.zeroone.hub.ui.rememberHubSerenePalette
import org.zeroone.support.expressive.Haptic
import org.zeroone.support.expressive.rememberHaptic

internal const val KEY_COLOR_RGB = "zeroone_color_rgb"
internal const val KEY_COLOR_SATURATION = "zeroone_color_saturation"
internal const val KEY_APP_READING_MODES = "zeroone_app_reading_modes"

private data class ColorPreset(
    val id: String,
    @StringRes val titleRes: Int,
    val r: Int,
    val g: Int,
    val b: Int,
    val sat: Int,
)

private val COLOR_PRESETS = listOf(
    ColorPreset("natural", R.string.dcolor_preset_natural, 100, 100, 100, 100),
    ColorPreset("cool", R.string.dcolor_preset_cool, 94, 98, 100, 104),
    ColorPreset("warm", R.string.dcolor_preset_warm, 100, 95, 86, 98),
    ColorPreset("vivid", R.string.dcolor_preset_vivid, 100, 100, 100, 122),
    ColorPreset("cinema", R.string.dcolor_preset_cinema, 100, 97, 92, 92),
)

private data class ReadingAppEntry(
    val packageName: String,
    val label: String,
    val icon: ImageBitmap?,
)

private fun parseRgbSetting(cr: ContentResolver): Triple<Int, Int, Int> {
    val raw = runCatching { Settings.System.getString(cr, KEY_COLOR_RGB) }.getOrNull()
    val parts = raw?.split(",")
    if (parts != null && parts.size == 3) {
        val r = parts[0].trim().toIntOrNull()?.coerceIn(50, 100)
        val g = parts[1].trim().toIntOrNull()?.coerceIn(50, 100)
        val b = parts[2].trim().toIntOrNull()?.coerceIn(50, 100)
        if (r != null && g != null && b != null) return Triple(r, g, b)
    }
    return Triple(100, 100, 100)
}

private fun readReadingModes(cr: ContentResolver): Map<String, Int> {
    val raw = runCatching { Settings.System.getString(cr, KEY_APP_READING_MODES) }.getOrNull()
        ?: return emptyMap()
    val out = LinkedHashMap<String, Int>()
    raw.split(",").forEach { entry ->
        val eq = entry.indexOf('=')
        if (eq > 0) {
            val pkg = entry.substring(0, eq).trim()
            val mode = entry.substring(eq + 1).trim().toIntOrNull()
            if (pkg.isNotEmpty() && (mode == 1 || mode == 2)) {
                out[pkg] = mode
            }
        }
    }
    return out
}

private fun writeReadingModes(cr: ContentResolver, map: Map<String, Int>) {
    val serialized = map.entries
        .filter { it.key.isNotBlank() && (it.value == 1 || it.value == 2) }
        .joinToString(",") { "${it.key}=${it.value}" }
    runCatching { Settings.System.putString(cr, KEY_APP_READING_MODES, serialized) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DisplayColorScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    val serene = rememberHubSerenePalette()

    val initRgb = remember { parseRgbSetting(cr) }
    var redPct by remember { mutableIntStateOf(initRgb.first) }
    var greenPct by remember { mutableIntStateOf(initRgb.second) }
    var bluePct by remember { mutableIntStateOf(initRgb.third) }
    var satPct by remember {
        mutableIntStateOf(
            runCatching { Settings.System.getInt(cr, KEY_COLOR_SATURATION, 100) }
                .getOrDefault(100).coerceIn(0, 150),
        )
    }
    var readingModes by remember { mutableStateOf(readReadingModes(cr)) }
    var apps by remember { mutableStateOf<List<ReadingAppEntry>?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var readingOnly by remember { mutableStateOf(false) }

    DisposableEffect(cr) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                val rgb = parseRgbSetting(cr)
                redPct = rgb.first
                greenPct = rgb.second
                bluePct = rgb.third
                satPct = runCatching { Settings.System.getInt(cr, KEY_COLOR_SATURATION, 100) }
                    .getOrDefault(100).coerceIn(0, 150)
                readingModes = readReadingModes(cr)
            }
        }
        runCatching {
            cr.registerContentObserver(Settings.System.getUriFor(KEY_COLOR_RGB), false, observer)
            cr.registerContentObserver(Settings.System.getUriFor(KEY_COLOR_SATURATION), false, observer)
            cr.registerContentObserver(Settings.System.getUriFor(KEY_APP_READING_MODES), false, observer)
        }
        onDispose { cr.unregisterContentObserver(observer) }
    }

    LaunchedEffect(context) {
        apps = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val resolved = pm.queryIntentActivities(intent, 0)
            val seen = HashSet<String>()
            val out = ArrayList<ReadingAppEntry>(resolved.size)
            for (ri in resolved) {
                val pkg = ri.activityInfo?.packageName ?: continue
                if (!seen.add(pkg)) continue
                val label = runCatching { ri.loadLabel(pm).toString() }.getOrDefault(pkg)
                val bmp = runCatching {
                    ri.loadIcon(pm).toBitmap(width = 96, height = 96).asImageBitmap()
                }.getOrNull()
                out.add(ReadingAppEntry(pkg, label, bmp))
            }
            out.sortWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
            out
        }
    }

    fun persistColor(r: Int, g: Int, b: Int, sat: Int) {
        redPct = r.coerceIn(50, 100)
        greenPct = g.coerceIn(50, 100)
        bluePct = b.coerceIn(50, 100)
        satPct = sat.coerceIn(0, 150)
        runCatching {
            Settings.System.putString(cr, KEY_COLOR_RGB, "$redPct,$greenPct,$bluePct")
            Settings.System.putInt(cr, KEY_COLOR_SATURATION, satPct)
        }
    }

    fun setAppReadingMode(pkg: String, mode: Int) {
        val installed = apps?.mapTo(HashSet()) { it.packageName }
        val next = LinkedHashMap<String, Int>()
        readingModes.forEach { (k, v) ->
            if (installed == null || k in installed) next[k] = v
        }
        if (mode == 0) next.remove(pkg) else next[pkg] = mode
        readingModes = next
        writeReadingModes(cr, next)
    }

    val isColorCustomized = redPct != 100 || greenPct != 100 || bluePct != 100 || satPct != 100
    val installedReadingCount = remember(apps, readingModes) {
        val list = apps ?: return@remember readingModes.size
        list.count { readingModes.containsKey(it.packageName) }
    }
    val filteredApps = remember(apps, readingModes, searchQuery, readingOnly) {
        val list = apps ?: return@remember emptyList()
        val q = searchQuery.trim().lowercase()
        list.filter { entry ->
            val matchFilter = !readingOnly || readingModes.containsKey(entry.packageName)
            val matchQuery = q.isEmpty() ||
                entry.label.lowercase().contains(q) ||
                entry.packageName.lowercase().contains(q)
            matchFilter && matchQuery
        }
    }

    HubPage(
        title = stringResource(R.string.dcolor_title),
        subtitle = stringResource(R.string.dcolor_subtitle),
        onBack = onBack,
        bottomContentPadding = 112.dp,
    ) {
        // 1. Hero with Color Reference Swatches
        item(key = "dcolor_hero") {
            HubSilkHeroCard(serene = serene) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HubGlassChip(serene = serene) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "RGB $redPct/$greenPct/$bluePct · ${satPct}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = serene.heroOnContent,
                            )
                        }
                    }
                    if (isColorCustomized) {
                        Surface(
                            shape = CircleShape,
                            color = colors.primary.copy(alpha = 0.16f),
                            onClick = {
                                haptic(Haptic.CLICK)
                                persistColor(100, 100, 100, 100)
                            },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = stringResource(R.string.haptics_reset),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.primary,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Color reference calibration strip (live hardware DPU reflects immediately)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xFFE53935),
                                    Color(0xFFFB8C00),
                                    Color(0xFFFDD835),
                                    Color(0xFF43A047),
                                    Color(0xFF00ACC1),
                                    Color(0xFF1E88E5),
                                    Color(0xFF8E24AA),
                                ),
                            ),
                        ),
                )
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xFF121212),
                                    Color(0xFF5A5A5A),
                                    Color(0xFFBDBDBD),
                                    Color(0xFFFFFFFF),
                                ),
                            ),
                        ),
                )
            }
        }

        // 2. Presets + RGB & Saturation Sliders
        item(key = "dcolor_calibration") {
            HubSereneSectionCard(
                title = stringResource(R.string.dcolor_calibration_title),
                icon = Icons.Rounded.Tune,
                serene = serene,
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    COLOR_PRESETS.forEach { p ->
                        val selected = redPct == p.r && greenPct == p.g && bluePct == p.b && satPct == p.sat
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) colors.primary else colors.surfaceContainerHighest,
                            modifier = Modifier.clickable {
                                haptic(Haptic.CLICK)
                                persistColor(p.r, p.g, p.b, p.sat)
                            },
                        ) {
                            Text(
                                text = stringResource(p.titleRes),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                RgbChannelSlider(
                    label = stringResource(R.string.dcolor_red),
                    value = redPct,
                    tint = Color(0xFFE53935),
                    onValueChange = { persistColor(it, greenPct, bluePct, satPct) },
                )
                RgbChannelSlider(
                    label = stringResource(R.string.dcolor_green),
                    value = greenPct,
                    tint = Color(0xFF43A047),
                    onValueChange = { persistColor(redPct, it, bluePct, satPct) },
                )
                RgbChannelSlider(
                    label = stringResource(R.string.dcolor_blue),
                    value = bluePct,
                    tint = Color(0xFF1E88E5),
                    onValueChange = { persistColor(redPct, greenPct, it, satPct) },
                )

                Spacer(Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(R.string.dcolor_saturation),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface,
                        )
                    }
                    Text(
                        text = "$satPct%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary,
                    )
                }
                Slider(
                    value = satPct.toFloat(),
                    onValueChange = { persistColor(redPct, greenPct, bluePct, it.roundToInt()) },
                    valueRange = 0f..150f,
                )
            }
        }

        // 3. Per-App Reading Mode Header
        item(key = "dcolor_reading_header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MenuBook,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(R.string.dcolor_reading_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                    )
                }
                Text(
                    text = stringResource(R.string.dcolor_reading_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.app_rr_search_hint)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = null)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ColorFilterPill(
                        label = stringResource(R.string.app_rr_filter_all),
                        selected = !readingOnly,
                        onClick = {
                            haptic(Haptic.CLICK)
                            readingOnly = false
                        },
                    )
                    ColorFilterPill(
                        label = stringResource(R.string.dcolor_filter_reading, installedReadingCount),
                        selected = readingOnly,
                        onClick = {
                            haptic(Haptic.CLICK)
                            readingOnly = true
                        },
                    )
                }
            }
        }

        // 4. Per-App Reading Mode List
        if (apps == null) {
            item(key = "dcolor_loading") {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
        } else if (filteredApps.isEmpty()) {
            item(key = "dcolor_empty") {
                InfoBannerCard(summary = stringResource(R.string.app_rr_empty))
            }
        } else {
            items(filteredApps, key = { it.packageName }) { app ->
                val mode = readingModes[app.packageName] ?: 0
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (mode != 0) colors.surfaceContainerHigh else colors.surfaceContainerLow,
                    border = if (mode != 0) BorderStroke(1.dp, colors.primary.copy(alpha = 0.4f)) else null,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (app.icon != null) {
                                Image(
                                    bitmap = app.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = app.packageName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                0 to R.string.state_off,
                                1 to R.string.dcolor_reading_eink,
                                2 to R.string.dcolor_reading_sepia,
                            ).forEach { (id, res) ->
                                val active = mode == id
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) colors.primary else colors.surfaceContainerHighest,
                                    modifier = Modifier.clickable {
                                        haptic(Haptic.CLICK)
                                        setAppReadingMode(app.packageName, id)
                                    },
                                ) {
                                    Text(
                                        text = stringResource(res),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (active) colors.onPrimary else colors.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RgbChannelSlider(
    label: String,
    value: Int,
    tint: Color,
    onValueChange: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = tint,
        )
        Text(
            text = "$value%",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = tint,
        )
    }
    Slider(
        value = value.toFloat(),
        onValueChange = { onValueChange(it.roundToInt()) },
        valueRange = 50f..100f,
        colors = SliderDefaults.colors(
            thumbColor = tint,
            activeTrackColor = tint,
        ),
    )
}

@Composable
private fun ColorFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) colors.primaryContainer else colors.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) colors.primary else colors.outlineVariant.copy(alpha = 0.5f),
        ),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
        )
    }
}
