/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.SystemProperties
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.io.File
import java.util.Locale
import java.util.zip.ZipFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.zeroone.hub.R
import org.zeroone.hub.data.HubSettings
import org.zeroone.hub.ui.Haptic
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.InfoBannerCard
import org.zeroone.hub.ui.rememberHaptic
import org.zeroone.hub.ui.squishable
import org.zeroone.support.expressive.LocalAnimationsEnabled

private const val TAG = "ZeroOneHubBootAnim"

@Composable
fun BootAnimationScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val haptic = rememberHaptic()
    val scope = rememberCoroutineScope()
    val systemDark = isSystemInDarkTheme()
    var applied by remember { mutableStateOf(currentBootStyle()) }
    var focused by remember { mutableStateOf(applied) }
    var themeMode by remember { mutableStateOf(HubSettings.bootAnimationTheme()) }
    var replayTick by remember { mutableIntStateOf(0) }
    var customRevision by remember { mutableIntStateOf(0) }
    var importing by remember { mutableStateOf(false) }

    val effectiveDark = when (themeMode) {
        HubSettings.BOOTANIM_THEME_DARK -> true
        HubSettings.BOOTANIM_THEME_LIGHT -> false
        else -> systemDark
    }

    val initialIndex = remember(applied) { BOOT_STYLES.indexOfFirst { it.key == applied.key }.coerceAtLeast(0) }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
    val snapFling = rememberSnapFlingBehavior(lazyListState = listState)

    val hasCustomZip = remember(customRevision) { HubSettings.hasCustomBootAnimation() }
    val customSizeMb = remember(customRevision) {
        if (hasCustomZip) HubSettings.CUSTOM_BOOTANIM_FILE.length() / (1024.0 * 1024.0) else 0.0
    }
    val focusedInstalled = remember(focused.key, customRevision) {
        HubSettings.bootAnimationInstalled(focused.key)
    }

    val pickCustomZip = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        importing = true
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                HubSettings.importCustomBootAnimation(context, uri)
            }
            importing = false
            when (result) {
                is HubSettings.BootAnimImportResult.Ok -> {
                    customRevision++
                    val customStyle = BOOT_STYLES.first { it.isCustom }
                    val customIndex = BOOT_STYLES.indexOf(customStyle)
                    focused = customStyle
                    if (HubSettings.setBootAnimationStyle(HubSettings.BOOTANIM_CUSTOM)) {
                        applied = customStyle
                    }
                    replayTick++
                    if (customIndex >= 0) {
                        listState.animateScrollToItem(customIndex)
                    }
                    Toast.makeText(
                        context,
                        context.getString(
                            R.string.bootanim_custom_imported_toast,
                            result.width,
                            result.height,
                            result.fps,
                        ),
                        Toast.LENGTH_LONG,
                    ).show()
                }
                is HubSettings.BootAnimImportResult.Error -> {
                    Toast.makeText(context, result.reasonRes, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    HubPage(
        title = stringResource(R.string.bootanim_title),
        subtitle = stringResource(R.string.hub_boot_subtitle),
        onBack = onBack,
    ) {
        // Background mode selector: Follow System / AMOLED Black / White
        item(key = "boot_bg_mode") {
            BootBackgroundSelectorCard(
                selectedMode = themeMode,
                onSelectMode = { mode ->
                    haptic(Haptic.CLICK)
                    themeMode = mode
                    if (!HubSettings.setBootAnimationTheme(mode)) {
                        Toast.makeText(context, R.string.bootanim_failed, Toast.LENGTH_SHORT).show()
                    }
                    replayTick++
                },
            )
        }

        // Horizontal snap carousel of live animated boot-screen previews
        item(key = "boot_carousel") {
            LazyRow(
                state = listState,
                flingBehavior = snapFling,
                contentPadding = PaddingValues(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                itemsIndexed(BOOT_STYLES, key = { _, style -> style.key }) { index, style ->
                    val isFocused = style.key == focused.key
                    val isApplied = style.key == applied.key
                    val installed = if (style.isCustom) hasCustomZip else HubSettings.bootAnimationInstalled(style.key)
                    BootPreviewCarouselItem(
                        style = style,
                        dark = if (style.isCustom) true else effectiveDark,
                        isFocused = isFocused,
                        isApplied = isApplied,
                        installed = installed,
                        revision = if (style.isCustom) customRevision else 0,
                        replayTick = if (isFocused) replayTick else 0,
                        onSelect = {
                            haptic(Haptic.CLICK)
                            focused = style
                            replayTick++
                            scope.launch { listState.animateScrollToItem(index) }
                        },
                    )
                }
            }
        }

        // Active style summary + Preview & Apply action buttons
        item(key = "boot_actions") {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(
                        when {
                            focusedInstalled -> focused.summary
                            focused.isCustom -> R.string.bootanim_custom_empty_summary
                            else -> R.string.bootanim_not_installed
                        },
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FilledTonalButton(
                        onClick = {
                            haptic(Haptic.CLICK)
                            replayTick++
                        },
                        enabled = focusedInstalled,
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 52.dp)
                            .squishable(focusedInstalled, 0.96f),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.bootanim_preview))
                    }

                    Button(
                        onClick = {
                            haptic(Haptic.CLICK)
                            val styleOk = HubSettings.setBootAnimationStyle(focused.key)
                            val themeOk = HubSettings.setBootAnimationTheme(themeMode)
                            if (styleOk && themeOk) {
                                applied = focused
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.hub_boot_applied, context.getString(focused.title)),
                                    Toast.LENGTH_SHORT,
                                ).show()
                            } else {
                                Toast.makeText(context, R.string.bootanim_failed, Toast.LENGTH_SHORT).show()
                            }
                        },
                        enabled = focusedInstalled,
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 52.dp)
                            .squishable(focusedInstalled, 0.96f),
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.hub_boot_apply))
                    }
                }
            }
        }

        // Import / manage custom bootanimation.zip from any other ROM
        item(key = "boot_custom_zip") {
            CustomBootZipCard(
                hasCustomZip = hasCustomZip,
                sizeMb = customSizeMb,
                importing = importing,
                onImport = {
                    haptic(Haptic.CLICK)
                    pickCustomZip.launch(
                        arrayOf(
                            "application/zip",
                            "application/x-zip-compressed",
                            "application/octet-stream",
                        ),
                    )
                },
                onRemove = {
                    haptic(Haptic.CLICK)
                    scope.launch {
                        val removed = withContext(Dispatchers.IO) {
                            HubSettings.removeCustomBootAnimation()
                        }
                        if (removed) {
                            customRevision++
                            if (applied.isCustom) {
                                applied = BOOT_STYLES.first()
                            }
                            if (focused.isCustom) {
                                focused = applied
                            }
                            Toast.makeText(
                                context,
                                R.string.bootanim_custom_removed_toast,
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    }
                },
            )
        }

        item(key = "boot_hint") {
            InfoBannerCard(stringResource(R.string.bootanim_hint))
        }
    }
}

@Composable
private fun BootBackgroundSelectorCard(
    selectedMode: String,
    onSelectMode: (String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val options = listOf(
        HubSettings.BOOTANIM_THEME_AUTO to R.string.bootanim_bg_auto,
        HubSettings.BOOTANIM_THEME_DARK to R.string.bootanim_bg_dark,
        HubSettings.BOOTANIM_THEME_LIGHT to R.string.bootanim_bg_light,
    )
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = colors.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.bootanim_bg_title),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            Surface(
                shape = CircleShape,
                color = colors.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    options.forEach { (mode, labelRes) ->
                        val selected = selectedMode == mode
                        Surface(
                            onClick = { onSelectMode(mode) },
                            shape = CircleShape,
                            color = if (selected) colors.primary else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 40.dp)
                                .squishable(true, 0.96f),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = stringResource(labelRes),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                                    maxLines = 1,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomBootZipCard(
    hasCustomZip: Boolean,
    sizeMb: Double,
    importing: Boolean,
    onImport: () -> Unit,
    onRemove: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = colors.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(colors.secondaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderZip,
                        contentDescription = null,
                        tint = colors.onSecondaryContainer,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.bootanim_custom_card_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                    )
                    Text(
                        text = if (hasCustomZip) {
                            stringResource(R.string.bootanim_custom_installed_info, sizeMb)
                        } else {
                            stringResource(R.string.bootanim_custom_card_summary)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FilledTonalButton(
                    onClick = onImport,
                    enabled = !importing,
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 46.dp)
                        .squishable(!importing, 0.96f),
                ) {
                    if (importing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.UploadFile,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(
                            if (importing) {
                                R.string.bootanim_custom_importing
                            } else if (hasCustomZip) {
                                R.string.bootanim_custom_replace
                            } else {
                                R.string.bootanim_custom_import
                            },
                        ),
                    )
                }

                if (hasCustomZip) {
                    OutlinedButton(
                        onClick = onRemove,
                        enabled = !importing,
                        shape = CircleShape,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 46.dp)
                            .squishable(!importing, 0.96f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.bootanim_custom_remove))
                    }
                }
            }
        }
    }
}

private class PreviewFrames(val frames: List<ImageBitmap>, val introCount: Int, val fps: Int)

@Composable
private fun BootPreviewCarouselItem(
    style: BootStyle,
    dark: Boolean,
    isFocused: Boolean,
    isApplied: Boolean,
    installed: Boolean,
    revision: Int,
    replayTick: Int,
    onSelect: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val animationsEnabled = LocalAnimationsEnabled.current
    val title = stringResource(style.title)

    val color0 = remember(colors.primary) {
        SystemProperties.getInt("persist.bootanim.color1", 0).takeIf { it != 0 } ?: colors.primary.toArgb()
    }
    val color1 = remember(colors.tertiary) {
        SystemProperties.getInt("persist.bootanim.color2", 0).takeIf { it != 0 } ?: colors.tertiary.toArgb()
    }

    val preview by produceState<PreviewFrames?>(null, style.key, dark, color0, color1, installed, revision) {
        if (!installed) {
            value = PreviewFrames(emptyList(), 0, 30)
            return@produceState
        }
        value = null
        value = withContext(Dispatchers.IO) {
            loadPreviewFrames(
                file = style.file(dark),
                color0 = color0,
                color1 = color1,
                applyMonetTint = !style.isCustom,
            )
        }
    }

    var frameIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(preview, replayTick, isFocused, animationsEnabled) {
        val p = preview ?: return@LaunchedEffect
        if (p.frames.isEmpty()) return@LaunchedEffect
        if (!animationsEnabled || !isFocused) {
            // Show a crisp keyframe when paused or not focused to save CPU
            frameIndex = (p.introCount.coerceAtLeast(p.frames.size / 2)).coerceIn(0, p.frames.lastIndex)
            return@LaunchedEffect
        }
        val frameMs = (1000L / p.fps).coerceAtLeast(16L)
        frameIndex = 0
        while (true) {
            delay(frameMs)
            val next = frameIndex + 1
            frameIndex = if (next < p.frames.size) next else p.introCount.coerceAtMost(p.frames.size - 1)
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .width(168.dp)
            .alpha(if (installed) 1f else 0.48f),
    ) {
        Surface(
            onClick = onSelect,
            shape = RoundedCornerShape(28.dp),
            color = if (dark) Color.Black else Color.White,
            border = if (isFocused) {
                BorderStroke(3.dp, colors.primary)
            } else if (!dark) {
                BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.45f))
            } else {
                null
            },
            modifier = Modifier
                .width(168.dp)
                .height(308.dp)
                .squishable(true, 0.97f)
                .semantics { contentDescription = title },
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                val p = preview
                when {
                    p == null -> CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        color = colors.primary,
                    )
                    p.frames.isEmpty() -> Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(16.dp),
                    ) {
                        Text(
                            text = "01",
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                        )
                        Icon(
                            imageVector = style.icon,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    else -> Image(
                        bitmap = p.frames[frameIndex.coerceIn(0, p.frames.lastIndex)],
                        contentDescription = title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                // Selected / Applied checkmark badge in top-right corner
                if (isApplied) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(colors.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = colors.onPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }

        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Medium,
            color = if (isFocused) colors.primary else colors.onSurface,
            textAlign = TextAlign.Center,
        )
    }
}

private fun loadPreviewFrames(
    file: File,
    color0: Int,
    color1: Int,
    applyMonetTint: Boolean = true,
): PreviewFrames {
    if (!file.canRead()) return PreviewFrames(emptyList(), 0, 30)
    return try {
        ZipFile(file).use { zip ->
            val desc = zip.getEntry("desc.txt")?.let { e ->
                zip.getInputStream(e).bufferedReader()
                    .readLines()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() && !it.startsWith("#") }
            } ?: return PreviewFrames(emptyList(), 0, 30)
            val header = desc.firstOrNull()?.split(Regex("\\s+")).orEmpty()
            val width = header.getOrNull(0)?.toIntOrNull() ?: 1080
            val fps = header.getOrNull(2)?.toIntOrNull()?.coerceIn(1, 120) ?: 30
            val parts = desc.drop(1)
                .map { it.split(Regex("\\s+")) }
                .filter { it.size >= 4 && (it[0] == "p" || it[0] == "c") }
                .map { it[3].trimEnd('/') }
                .filter { it.isNotEmpty() }
                .take(2)

            val allPartNames = parts.map { folder ->
                zip.entries().asSequence()
                    .map { it.name }
                    .filter { name ->
                        val lower = name.lowercase(Locale.US)
                        name.startsWith("$folder/") && (
                            lower.endsWith(".png") ||
                                (!applyMonetTint && (lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".webp")))
                        )
                    }
                    .sorted()
                    .toList()
            }
            val totalCandidateFrames = allPartNames.sumOf { it.size }
            val step = if (applyMonetTint) {
                2
            } else {
                // Keep custom bootanimation previews smooth and OOM-free (~48 frames max).
                (totalCandidateFrames / 48).coerceAtLeast(1)
            }
            val sampleSize = if (applyMonetTint) {
                6
            } else {
                // Target ~240px wide preview thumbnail for any custom resolution.
                (width / 240).coerceIn(1, 8)
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPremultiplied = !applyMonetTint
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val tint = if (applyMonetTint) Tint(color0, color1) else null
            val frames = ArrayList<ImageBitmap>()
            var introCount = 0
            allPartNames.forEachIndexed { partIndex, names ->
                names.filterIndexed { i, _ -> i % step == 0 }.forEach { name ->
                    val entry = zip.getEntry(name) ?: return@forEach
                    val raw = zip.getInputStream(entry).use {
                        BitmapFactory.decodeStream(it, null, opts)
                    } ?: return@forEach
                    if (tint != null) {
                        frames += tint.apply(raw).asImageBitmap()
                        raw.recycle()
                    } else {
                        frames += raw.asImageBitmap()
                    }
                }
                if (partIndex == 0) introCount = frames.size
            }
            PreviewFrames(frames, if (parts.size > 1) introCount else 0, (fps / step).coerceAtLeast(1))
        }
    } catch (e: Exception) {
        Log.w(TAG, "Unable to load the preview of $file", e)
        PreviewFrames(emptyList(), 0, 30)
    }
}

private class Tint(color0: Int, color1: Int) {
    private val r0 = (color0 shr 16 and 0xff) / 255f
    private val g0 = (color0 shr 8 and 0xff) / 255f
    private val b0 = (color0 and 0xff) / 255f
    private val r1 = (color1 shr 16 and 0xff) / 255f
    private val g1 = (color1 shr 8 and 0xff) / 255f
    private val b1 = (color1 and 0xff) / 255f

    fun apply(mask: Bitmap): Bitmap {
        val w = mask.width
        val h = mask.height
        val px = IntArray(w * h)
        mask.getPixels(px, 0, w, 0, 0, w, h)
        val threshold = 13
        for (i in px.indices) {
            val c = px[i]
            val a = c ushr 24
            val r = c shr 16 and 0xff
            val g = c shr 8 and 0xff
            val b = c and 0xff
            px[i] = if (r >= threshold && g >= threshold && b >= threshold && a >= threshold) {
                val v = (r + g + b + a) / 4
                (0xff shl 24) or (v shl 16) or (v shl 8) or v
            } else {
                val fr = r / 255f
                val fg = g / 255f
                val outR = ((fr * r0 + fg * r1).coerceAtMost(1f) * 255f).toInt()
                val outG = ((fr * g0 + fg * g1).coerceAtMost(1f) * 255f).toInt()
                val outB = ((fr * b0 + fg * b1).coerceAtMost(1f) * 255f).toInt()
                (0xff shl 24) or (outR shl 16) or (outG shl 8) or outB
            }
        }
        return Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888)
    }
}
