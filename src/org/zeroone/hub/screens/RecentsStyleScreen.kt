/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.PhoneIphone
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RoundedCorner
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import org.zeroone.hub.R
import org.zeroone.hub.ui.HubGlassChip
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.HubSereneSectionCard
import org.zeroone.hub.ui.HubSilkHeroCard
import org.zeroone.hub.ui.InfoBannerCard
import org.zeroone.hub.ui.rememberHubSerenePalette
import org.zeroone.support.expressive.Haptic
import org.zeroone.support.expressive.rememberHaptic

internal const val KEY_RECENTS_CORNER_STYLE = "zeroone_recents_corner_style"
internal const val KEY_RECENTS_CORNER_RADIUS = "zeroone_recents_corner_radius"

internal const val RECENTS_STYLE_SYSTEM = 0
internal const val RECENTS_STYLE_IOS = 1
internal const val RECENTS_STYLE_HYPEROS = 2
internal const val RECENTS_STYLE_ONEUI = 3
internal const val RECENTS_STYLE_PIXEL = 4
internal const val RECENTS_STYLE_COMPACT = 5
internal const val RECENTS_STYLE_SHARP = 6
internal const val RECENTS_STYLE_CUSTOM = 7

private data class RecentsCornerPreset(
    val id: Int,
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
    val previewDp: Int,
    val icon: ImageVector,
)

private val RECENTS_CORNER_PRESETS = listOf(
    RecentsCornerPreset(
        id = RECENTS_STYLE_SYSTEM,
        titleRes = R.string.recents_corner_system,
        subtitleRes = R.string.recents_corner_system_desc,
        previewDp = 24,
        icon = Icons.Rounded.AutoAwesome,
    ),
    RecentsCornerPreset(
        id = RECENTS_STYLE_IOS,
        titleRes = R.string.recents_corner_ios,
        subtitleRes = R.string.recents_corner_ios_desc,
        previewDp = 36,
        icon = Icons.Rounded.PhoneIphone,
    ),
    RecentsCornerPreset(
        id = RECENTS_STYLE_HYPEROS,
        titleRes = R.string.recents_corner_hyperos,
        subtitleRes = R.string.recents_corner_hyperos_desc,
        previewDp = 26,
        icon = Icons.Rounded.RoundedCorner,
    ),
    RecentsCornerPreset(
        id = RECENTS_STYLE_ONEUI,
        titleRes = R.string.recents_corner_oneui,
        subtitleRes = R.string.recents_corner_oneui_desc,
        previewDp = 22,
        icon = Icons.Rounded.ViewCarousel,
    ),
    RecentsCornerPreset(
        id = RECENTS_STYLE_PIXEL,
        titleRes = R.string.recents_corner_pixel,
        subtitleRes = R.string.recents_corner_pixel_desc,
        previewDp = 18,
        icon = Icons.Rounded.RoundedCorner,
    ),
    RecentsCornerPreset(
        id = RECENTS_STYLE_COMPACT,
        titleRes = R.string.recents_corner_compact,
        subtitleRes = R.string.recents_corner_compact_desc,
        previewDp = 10,
        icon = Icons.Rounded.CropSquare,
    ),
    RecentsCornerPreset(
        id = RECENTS_STYLE_SHARP,
        titleRes = R.string.recents_corner_sharp,
        subtitleRes = R.string.recents_corner_sharp_desc,
        previewDp = 4,
        icon = Icons.Rounded.CropSquare,
    ),
    RecentsCornerPreset(
        id = RECENTS_STYLE_CUSTOM,
        titleRes = R.string.recents_corner_custom,
        subtitleRes = R.string.recents_corner_custom_desc,
        previewDp = 24,
        icon = Icons.Rounded.Tune,
    ),
)

@StringRes
internal fun recentsCornerStyleTitleRes(style: Int): Int =
    RECENTS_CORNER_PRESETS.firstOrNull { it.id == style }?.titleRes
        ?: R.string.recents_corner_system

@Composable
fun RecentsStyleScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    val serene = rememberHubSerenePalette()

    var selectedStyle by remember {
        mutableIntStateOf(
            runCatching {
                Settings.System.getInt(cr, KEY_RECENTS_CORNER_STYLE, RECENTS_STYLE_SYSTEM)
            }.getOrDefault(RECENTS_STYLE_SYSTEM).coerceIn(RECENTS_STYLE_SYSTEM, RECENTS_STYLE_CUSTOM),
        )
    }
    var customRadiusDp by remember {
        mutableIntStateOf(
            runCatching {
                Settings.System.getInt(cr, KEY_RECENTS_CORNER_RADIUS, 24)
            }.getOrDefault(24).coerceIn(0, 48),
        )
    }

    DisposableEffect(cr) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                selectedStyle = runCatching {
                    Settings.System.getInt(cr, KEY_RECENTS_CORNER_STYLE, RECENTS_STYLE_SYSTEM)
                }.getOrDefault(RECENTS_STYLE_SYSTEM).coerceIn(RECENTS_STYLE_SYSTEM, RECENTS_STYLE_CUSTOM)
                customRadiusDp = runCatching {
                    Settings.System.getInt(cr, KEY_RECENTS_CORNER_RADIUS, 24)
                }.getOrDefault(24).coerceIn(0, 48)
            }
        }
        runCatching {
            cr.registerContentObserver(Settings.System.getUriFor(KEY_RECENTS_CORNER_STYLE), false, observer)
            cr.registerContentObserver(Settings.System.getUriFor(KEY_RECENTS_CORNER_RADIUS), false, observer)
        }
        onDispose { cr.unregisterContentObserver(observer) }
    }

    val activePreset = RECENTS_CORNER_PRESETS.firstOrNull { it.id == selectedStyle }
        ?: RECENTS_CORNER_PRESETS.first()
    val effectivePreviewDp = if (selectedStyle == RECENTS_STYLE_CUSTOM) {
        customRadiusDp
    } else {
        activePreset.previewDp
    }

    val animatedPreviewRadius by animateDpAsState(
        targetValue = (effectivePreviewDp * 0.78f).dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "recents_corner_preview",
    )

    fun persist(style: Int, customDp: Int) {
        selectedStyle = style
        customRadiusDp = customDp
        runCatching {
            Settings.System.putInt(cr, KEY_RECENTS_CORNER_STYLE, style)
            Settings.System.putInt(cr, KEY_RECENTS_CORNER_RADIUS, customDp)
        }
    }

    HubPage(
        title = stringResource(R.string.recents_style_title),
        subtitle = stringResource(R.string.recents_style_subtitle),
        onBack = onBack,
        bottomContentPadding = 112.dp,
    ) {
        // 1. Live Interactive Recents Deck Preview
        item(key = "recents_preview_hero") {
            HubSilkHeroCard(serene = serene) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HubGlassChip(serene = serene) {
                        Icon(
                            imageVector = activePreset.icon,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "${stringResource(activePreset.titleRes)} · ${effectivePreviewDp} dp",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = serene.heroOnContent,
                        )
                    }

                    if (selectedStyle != RECENTS_STYLE_SYSTEM) {
                        Surface(
                            shape = CircleShape,
                            color = colors.primary.copy(alpha = 0.16f),
                            onClick = {
                                haptic(Haptic.CLICK)
                                persist(RECENTS_STYLE_SYSTEM, 24)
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

                Spacer(Modifier.height(16.dp))

                RecentsDeckPreview(
                    cornerRadius = animatedPreviewRadius,
                    accentColor = colors.primary,
                    secondaryColor = colors.tertiary,
                    surfaceColor = colors.surfaceContainerHigh,
                    onSurfaceColor = colors.onSurface,
                )
            }
        }

        // 2. Style Presets Grid
        item(key = "recents_presets") {
            HubSereneSectionCard(
                title = stringResource(R.string.recents_style_presets_title),
                icon = Icons.Rounded.ViewCarousel,
                serene = serene,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    RECENTS_CORNER_PRESETS.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            pair.forEach { preset ->
                                val selected = selectedStyle == preset.id
                                val radiusBadge = if (preset.id == RECENTS_STYLE_CUSTOM) {
                                    "${customRadiusDp} dp"
                                } else if (preset.id == RECENTS_STYLE_SYSTEM) {
                                    stringResource(R.string.recents_corner_auto_badge)
                                } else {
                                    "${preset.previewDp} dp"
                                }
                                RecentsPresetTile(
                                    title = stringResource(preset.titleRes),
                                    subtitle = stringResource(preset.subtitleRes),
                                    badge = radiusBadge,
                                    cornerDp = if (preset.id == RECENTS_STYLE_CUSTOM) {
                                        customRadiusDp
                                    } else {
                                        preset.previewDp
                                    },
                                    selected = selected,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        haptic(Haptic.CLICK)
                                        val nextCustom = if (preset.id == RECENTS_STYLE_CUSTOM) {
                                            customRadiusDp
                                        } else {
                                            preset.previewDp
                                        }
                                        persist(preset.id, nextCustom)
                                    },
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // 3. Custom Fine Slider
        item(key = "recents_custom_slider") {
            HubSereneSectionCard(
                title = stringResource(R.string.recents_style_custom_slider_title),
                icon = Icons.Rounded.Tune,
                serene = serene,
                trailing = {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colors.primaryContainer,
                    ) {
                        Text(
                            text = "${effectivePreviewDp} dp",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                },
            ) {
                Text(
                    text = stringResource(R.string.recents_style_custom_slider_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Slider(
                    value = effectivePreviewDp.toFloat(),
                    onValueChange = { raw ->
                        val dp = raw.roundToInt().coerceIn(0, 48)
                        if (dp != customRadiusDp || selectedStyle != RECENTS_STYLE_CUSTOM) {
                            persist(RECENTS_STYLE_CUSTOM, dp)
                        }
                    },
                    onValueChangeFinished = { haptic(Haptic.CLICK) },
                    valueRange = 0f..48f,
                    steps = 47,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "0 dp",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                    )
                    Text(
                        text = "24 dp",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                    )
                    Text(
                        text = "48 dp",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
        }

        // 4. Info Banner
        item(key = "recents_info") {
            InfoBannerCard(
                summary = stringResource(R.string.recents_style_info_banner),
            )
        }
    }
}

@Composable
private fun RecentsDeckPreview(
    cornerRadius: Dp,
    accentColor: Color,
    secondaryColor: Color,
    surfaceColor: Color,
    onSurfaceColor: Color,
) {
    val cardShape = RoundedCornerShape(cornerRadius)
    val sideCorner = (cornerRadius.value * 0.85f).dp
    val sideShape = RoundedCornerShape(sideCorner)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(206.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        accentColor.copy(alpha = 0.14f),
                        secondaryColor.copy(alpha = 0.10f),
                        Color.Black.copy(alpha = 0.16f),
                    ),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        // Left peeking Recents card
        Box(
            modifier = Modifier
                .offset(x = (-104).dp, y = 4.dp)
                .width(88.dp)
                .height(140.dp)
                .clip(sideShape)
                .background(surfaceColor.copy(alpha = 0.65f))
                .border(1.dp, onSurfaceColor.copy(alpha = 0.12f), sideShape),
        )

        // Right peeking Recents card
        Box(
            modifier = Modifier
                .offset(x = 104.dp, y = 4.dp)
                .width(88.dp)
                .height(140.dp)
                .clip(sideShape)
                .background(surfaceColor.copy(alpha = 0.65f))
                .border(1.dp, onSurfaceColor.copy(alpha = 0.12f), sideShape),
        )

        // Center primary Recents card with header chip
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(accentColor),
                )
                Text(
                    text = "ZeroOne Hub",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = onSurfaceColor.copy(alpha = 0.85f),
                )
            }

            Box(
                modifier = Modifier
                    .width(106.dp)
                    .height(158.dp)
                    .clip(cardShape)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                surfaceColor,
                                surfaceColor.copy(alpha = 0.88f),
                            ),
                        ),
                    )
                    .border(
                        width = 1.5.dp,
                        color = accentColor.copy(alpha = 0.65f),
                        shape = cardShape,
                    )
                    .padding(12.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.7f)
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.45f)),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(accentColor.copy(alpha = 0.18f)),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(secondaryColor.copy(alpha = 0.20f)),
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(onSurfaceColor.copy(alpha = 0.08f)),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(onSurfaceColor.copy(alpha = 0.16f)),
                    )
                }
            }
        }

        // Bottom gesture pill
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp)
                .width(56.dp)
                .height(3.5.dp)
                .clip(CircleShape)
                .background(onSurfaceColor.copy(alpha = 0.35f)),
        )
    }
}

@Composable
private fun RecentsPresetTile(
    title: String,
    subtitle: String,
    badge: String,
    cornerDp: Int,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val container = if (selected) colors.primaryContainer else colors.surfaceContainerLow
    val content = if (selected) colors.onPrimaryContainer else colors.onSurface
    val border = if (selected) {
        BorderStroke(1.5.dp, colors.primary)
    } else {
        BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.45f))
    }

    val miniCorner = (cornerDp * 0.42f).coerceIn(0f, 16f).dp
    val miniShape = RoundedCornerShape(miniCorner)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = container,
        border = border,
        modifier = modifier.clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Mini corner shape indicator
                Box(
                    modifier = Modifier
                        .size(width = 30.dp, height = 38.dp)
                        .clip(miniShape)
                        .background(
                            if (selected) colors.primary.copy(alpha = 0.22f)
                            else colors.onSurface.copy(alpha = 0.08f),
                        )
                        .border(
                            width = 1.5.dp,
                            color = if (selected) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.45f),
                            shape = miniShape,
                        ),
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (selected) colors.primary.copy(alpha = 0.16f) else colors.surfaceContainerHighest,
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) colors.primary else colors.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selected) content.copy(alpha = 0.78f) else colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
