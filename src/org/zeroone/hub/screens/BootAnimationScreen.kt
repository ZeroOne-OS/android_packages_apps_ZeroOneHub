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
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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

    val effectiveDark = when (themeMode) {
        HubSettings.BOOTANIM_THEME_DARK -> true
        HubSettings.BOOTANIM_THEME_LIGHT -> false
        else -> systemDark
    }

    val initialIndex = remember(applied) { BOOT_STYLES.indexOfFirst { it.key == applied.key }.coerceAtLeast(0) }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
    val snapFling = rememberSnapFlingBehavior(lazyListState = listState)

    val focusedInstalled = HubSettings.bootAnimationInstalled(focused.key)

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
                    val installed = HubSettings.bootAnimationInstalled(style.key)
                    BootPreviewCarouselItem(
                        style = style,
                        dark = effectiveDark,
                        isFocused = isFocused,
                        isApplied = isApplied,
                        installed = installed,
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
                        if (focusedInstalled) focused.summary else R.string.bootanim_not_installed,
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
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.45f)),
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

private class PreviewFrames(val frames: List<ImageBitmap>, val introCount: Int, val fps: Int)

@Composable
private fun BootPreviewCarouselItem(
    style: BootStyle,
    dark: Boolean,
    isFocused: Boolean,
    isApplied: Boolean,
    installed: Boolean,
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

    val preview by produceState<PreviewFrames?>(null, style.key, dark, color0, color1, installed) {
        if (!installed) {
            value = PreviewFrames(emptyList(), 0, 30)
            return@produceState
        }
        value = null
        value = withContext(Dispatchers.IO) { loadPreviewFrames(style.file(dark), color0, color1) }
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
            } else {
                BorderStroke(1.5.dp, colors.outlineVariant.copy(alpha = 0.55f))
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

private fun loadPreviewFrames(file: File, color0: Int, color1: Int): PreviewFrames {
    if (!file.canRead()) return PreviewFrames(emptyList(), 0, 30)
    return try {
        ZipFile(file).use { zip ->
            val desc = zip.getEntry("desc.txt")?.let { e ->
                zip.getInputStream(e).bufferedReader().readLines()
            } ?: return PreviewFrames(emptyList(), 0, 30)
            val header = desc.firstOrNull()?.trim()?.split(Regex("\\s+")).orEmpty()
            val fps = header.getOrNull(2)?.toIntOrNull()?.coerceIn(1, 120) ?: 30
            val parts = desc.drop(1)
                .map { it.trim().split(Regex("\\s+")) }
                .filter { it.size >= 4 && (it[0] == "p" || it[0] == "c") }
                .map { it[3] }
                .take(2)
            val step = 2
            val opts = BitmapFactory.Options().apply {
                inSampleSize = 6
                inPremultiplied = false
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val tint = Tint(color0, color1)
            val frames = ArrayList<ImageBitmap>()
            var introCount = 0
            parts.forEachIndexed { partIndex, folder ->
                val names = zip.entries().asSequence()
                    .map { it.name }
                    .filter { it.startsWith("$folder/") && it.endsWith(".png") }
                    .sorted()
                    .toList()
                names.filterIndexed { i, _ -> i % step == 0 }.forEach { name ->
                    val raw = zip.getInputStream(zip.getEntry(name)).use {
                        BitmapFactory.decodeStream(it, null, opts)
                    } ?: return@forEach
                    frames += tint.apply(raw).asImageBitmap()
                    raw.recycle()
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
