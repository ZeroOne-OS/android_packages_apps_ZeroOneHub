/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.zeroone.hub.R
import org.zeroone.hub.data.IconPackController
import org.zeroone.hub.data.IconPackOption
import org.zeroone.hub.ui.Haptic
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.rememberHaptic
import org.zeroone.support.expressive.ConnectedGroup
import org.zeroone.support.expressive.CookieIconBadge
import org.zeroone.support.expressive.ExpressiveChip
import org.zeroone.support.expressive.ExpressiveTone
import org.zeroone.support.expressive.rememberExpressiveCardShape
import org.zeroone.support.expressive.rememberTonePair

private val FALLBACK_PREVIEW_ICONS: List<ImageVector> = listOf(
    Icons.Rounded.Wifi,
    Icons.Rounded.SignalCellularAlt,
    Icons.Rounded.Bluetooth,
    Icons.Rounded.Alarm,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IconPacksScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptic = rememberHaptic()
    val scope = rememberCoroutineScope()
    val controller = remember(context) { IconPackController(context) }
    val previewSizePx = remember(density) { with(density) { 28.dp.roundToPx() }.coerceAtLeast(48) }

    var packs by remember { mutableStateOf<List<IconPackOption>>(emptyList()) }
    var defaultPreviews by remember { mutableStateOf<List<ImageBitmap>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var applyingId by remember { mutableStateOf<String?>(null) }

    suspend fun reload() {
        val (loadedPacks, defPreviews) = withContext(Dispatchers.IO) {
            controller.availablePacks(previewSizePx) to controller.defaultPreviews(previewSizePx)
        }
        packs = loadedPacks
        defaultPreviews = defPreviews
        loading = false
    }

    LaunchedEffect(Unit) { reload() }

    val activePack = packs.firstOrNull { it.isActive }
    val isDefaultActive = activePack == null
    val activeLabel = activePack?.label ?: stringResource(R.string.icon_packs_default_name)

    fun selectPack(pack: IconPackOption?) {
        if (applyingId != null) return
        val targetId = pack?.id ?: DEFAULT_PACK_ID
        if ((pack == null && isDefaultActive) || (pack != null && pack.isActive)) return
        haptic(Haptic.CLICK)
        scope.launch {
            applyingId = targetId
            val ok = withContext(Dispatchers.IO) { controller.applyPack(pack) }
            reload()
            applyingId = null
            if (ok) {
                val msg = if (pack == null) {
                    context.getString(R.string.icon_packs_reset_done)
                } else {
                    context.getString(R.string.icon_packs_applied, pack.label)
                }
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, R.string.icon_packs_failed, Toast.LENGTH_SHORT).show()
            }
        }
    }

    HubPage(
        title = stringResource(R.string.icon_packs_title),
        subtitle = stringResource(R.string.icon_packs_subtitle),
        onBack = onBack,
    ) {
        // 1. Live Active Pack Hero Preview Card
        item(key = "icon_packs_hero") {
            val tone = rememberTonePair(ExpressiveTone.PRIMARY)
            Surface(
                shape = RoundedCornerShape(30.dp),
                color = tone.container,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        CookieIconBadge(
                            icon = Icons.Rounded.GridView,
                            containerColor = tone.badge,
                            iconTint = tone.onBadge,
                            lobes = 9,
                            size = 48.dp,
                            iconSize = 24.dp,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.icon_packs_active_label),
                                style = MaterialTheme.typography.labelMedium,
                                color = tone.supporting,
                            )
                            Text(
                                text = activeLabel,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = tone.onContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (!isDefaultActive) {
                            FilledTonalButton(
                                enabled = applyingId == null,
                                onClick = { selectPack(null) },
                                shape = CircleShape,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RestartAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.icon_packs_reset_action))
                            }
                        }
                    }

                    // Live preview bar showing 4 real glyphs from the active pack
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val activeGlyphs = activePack?.previews.orEmpty().ifEmpty { defaultPreviews }
                            val pillTones = listOf(
                                MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer,
                                MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer,
                                MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer,
                                MaterialTheme.colorScheme.surfaceContainerHighest to MaterialTheme.colorScheme.onSurface,
                            )
                            for (index in 0 until 4) {
                                val (bg, fg) = pillTones[index]
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = bg,
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        PreviewGlyph(
                                            bitmap = activeGlyphs.getOrNull(index),
                                            fallback = FALLBACK_PREVIEW_ICONS[index],
                                            tint = fg,
                                            sizeDp = 24,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Scope pills showing which areas the active pack themes
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val scopeLabels = buildScopeLabels(activePack)
                        scopeLabels.forEach { scopeText ->
                            ExpressiveChip(
                                label = scopeText,
                                containerColor = tone.badge.copy(alpha = 0.22f),
                                contentColor = tone.onContainer,
                            )
                        }
                    }
                }
            }
        }

        // 2. Installed System Icon Packs Gallery
        item(key = "icon_packs_gallery") {
            ConnectedGroup(
                label = stringResource(R.string.icon_packs_section_gallery, packs.size + 1),
            ) {
                if (loading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                } else {
                    val cards = buildList<IconPackCardEntry> {
                        add(
                            IconPackCardEntry(
                                id = DEFAULT_PACK_ID,
                                label = stringResource(R.string.icon_packs_default_name),
                                subtitle = stringResource(R.string.icon_packs_default_summary),
                                previews = defaultPreviews,
                                selected = isDefaultActive,
                                pack = null,
                            ),
                        )
                        packs.forEach { pack ->
                            add(
                                IconPackCardEntry(
                                    id = pack.id,
                                    label = pack.label,
                                    subtitle = scopeSummary(pack),
                                    previews = pack.previews,
                                    selected = pack.isActive,
                                    pack = pack,
                                ),
                            )
                        }
                    }

                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val columns = if (maxWidth >= 600.dp) 3 else 2
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            cards.chunked(columns).forEach { row ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    row.forEach { entry ->
                                        IconPackGalleryCard(
                                            entry = entry,
                                            applying = applyingId == entry.id,
                                            enabled = applyingId == null,
                                            onClick = { selectPack(entry.pack) },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Info Footer
        item(key = "icon_packs_footer") {
            Text(
                text = stringResource(R.string.icon_packs_footer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            )
        }
    }
}

private data class IconPackCardEntry(
    val id: String,
    val label: String,
    val subtitle: String,
    val previews: List<ImageBitmap>,
    val selected: Boolean,
    val pack: IconPackOption?,
)

@Composable
private fun IconPackGalleryCard(
    entry: IconPackCardEntry,
    applying: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val (shape, scale) = rememberExpressiveCardShape(interactionSource, baseRadius = 26.dp)

    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = shape,
        color = if (entry.selected) colors.primaryContainer else colors.surfaceContainerHigh,
        border = if (entry.selected) BorderStroke(2.dp, colors.primary) else null,
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 148.dp)
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top: 4-icon strip + active check or progress indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (entry.selected) {
                        colors.surface.copy(alpha = 0.55f)
                    } else {
                        colors.surfaceContainerHighest
                    },
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val tint = if (entry.selected) colors.onPrimaryContainer else colors.onSurface
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PreviewGlyph(entry.previews.getOrNull(0), FALLBACK_PREVIEW_ICONS[0], tint, 20)
                            PreviewGlyph(entry.previews.getOrNull(1), FALLBACK_PREVIEW_ICONS[1], tint, 20)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PreviewGlyph(entry.previews.getOrNull(2), FALLBACK_PREVIEW_ICONS[2], tint, 20)
                            PreviewGlyph(entry.previews.getOrNull(3), FALLBACK_PREVIEW_ICONS[3], tint, 20)
                        }
                    }
                }

                when {
                    applying -> CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.5.dp,
                    )
                    entry.selected -> Surface(
                        shape = CircleShape,
                        color = colors.primary,
                        modifier = Modifier.size(26.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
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

            Spacer(Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = entry.label,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (entry.selected) colors.onPrimaryContainer else colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = entry.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (entry.selected) {
                        colors.onPrimaryContainer.copy(alpha = 0.78f)
                    } else {
                        colors.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun PreviewGlyph(
    bitmap: ImageBitmap?,
    fallback: ImageVector,
    tint: Color,
    sizeDp: Int,
) {
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            colorFilter = ColorFilter.tint(tint),
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(sizeDp.dp),
        )
    } else {
        Icon(
            imageVector = fallback,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(sizeDp.dp),
        )
    }
}

@Composable
private fun buildScopeLabels(pack: IconPackOption?): List<String> {
    if (pack == null) {
        return listOf(
            stringResource(R.string.icon_packs_scope_system),
            stringResource(R.string.icon_packs_scope_status_bar),
            stringResource(R.string.icon_packs_scope_settings),
        )
    }
    val out = ArrayList<String>(4)
    if (pack.hasAndroid) out.add(stringResource(R.string.icon_packs_scope_system))
    if (pack.hasSystemUi) out.add(stringResource(R.string.icon_packs_scope_status_bar))
    if (pack.hasSettings) out.add(stringResource(R.string.icon_packs_scope_settings))
    if (pack.hasLauncher) out.add(stringResource(R.string.icon_packs_scope_launcher))
    return out
}

@Composable
private fun scopeSummary(pack: IconPackOption): String {
    val parts = buildScopeLabels(pack)
    return parts.joinToString(" · ")
}

private const val DEFAULT_PACK_ID = "__default__"
