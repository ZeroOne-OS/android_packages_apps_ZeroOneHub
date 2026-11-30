/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.zeroone.hub.R
import org.zeroone.hub.data.PifProfiles
import org.zeroone.hub.data.pixel.PixelDeviceRepository
import org.zeroone.hub.data.pixel.PixelDeviceRepository.PixelProfile
import org.zeroone.hub.ui.Haptic
import org.zeroone.hub.ui.Pill
import org.zeroone.hub.ui.rememberHaptic
import org.zeroone.hub.ui.squishable

/**
 * Picks the fingerprint: auto-updated, or one Pixel's current build. Shows the cached list at
 * once and fetches a fresh one behind it (monthly; the refresh icon forces it).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PifPickerSheet(
    selection: PifProfiles.Selection,
    onAuto: () -> Unit,
    onPick: (PixelProfile) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var profiles by remember { mutableStateOf(PifProfiles.sorted(PifProfiles.cachedProfiles(context))) }
    var loading by remember { mutableStateOf(true) }
    var fetchTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(fetchTick) {
        loading = true
        val fresh = withContext(Dispatchers.IO) { PifProfiles.profiles(context, force = fetchTick > 0) }
        profiles = PifProfiles.sorted(fresh)
        loading = false
    }
    val suggested = remember(profiles) { PifProfiles.suggested(profiles) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 24.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.pif_picker_title), style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.pif_picker_summary), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                if (loading) {
                    CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                } else {
                    IconButton(onClick = { fetchTick++ }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = stringResource(R.string.pif_picker_reload))
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                PickRow(
                    icon = Icons.Rounded.AutoMode,
                    title = stringResource(R.string.pif_mode_auto),
                    summary = stringResource(R.string.pif_mode_auto_summary),
                    badges = emptyList(),
                    selected = selection.mode == PifProfiles.Mode.AUTO,
                    onClick = onAuto,
                )
            }
            items(profiles, key = { it.codename }) { profile ->
                val badges = buildList {
                    if (profile.codename == PixelDeviceRepository.PIF_DEFAULT_CODENAME) {
                        add(stringResource(R.string.pif_badge_default))
                    }
                    if (profile.codename in suggested) add(stringResource(R.string.pif_badge_suggested))
                }
                PickRow(
                    icon = Icons.Rounded.Smartphone,
                    title = profile.model,
                    summary = profileSummary(profile),
                    badges = badges,
                    selected = selection.mode == PifProfiles.Mode.PIXEL && selection.codename == profile.codename,
                    onClick = { onPick(profile) },
                )
            }
        }
    }
}

/** "bluejay · Canary · patch 2026-11-05 · 23 days left" */
@Composable
private fun profileSummary(profile: PixelProfile): String {
    val parts = mutableListOf(profile.codename)
    parts += stringResource(if (profile.isCanary) R.string.pif_build_canary else R.string.pif_build_stable)
    if (profile.securityPatch.isNotEmpty()) parts += stringResource(R.string.pif_patch_short, profile.securityPatch)
    if (profile.isCanary) {
        PixelDeviceRepository.getDaysUntilExpiry(profile.canaryMonth, profile.releaseDate)?.let { days ->
            parts += if (days >= 0) {
                stringResource(R.string.pif_days_left, days)
            } else {
                stringResource(R.string.pif_expired)
            }
        }
    }
    return parts.joinToString(" · ")
}

@Composable
private fun PickRow(
    icon: ImageVector,
    title: String,
    summary: String,
    badges: List<String>,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    val container by animateColorAsState(
        if (selected) colors.primaryContainer else colors.surfaceBright,
        label = "pick",
    )
    Surface(
        onClick = {
            if (!selected) {
                haptic(Haptic.CLICK)
                onClick()
            }
        },
        modifier = Modifier.fillMaxWidth().squishable(),
        shape = if (selected) MaterialTheme.shapes.extraLarge else MaterialTheme.shapes.large,
        color = container,
        border = if (selected) BorderStroke(1.5.dp, colors.primary) else null,
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = CircleShape,
                color = if (selected) colors.primary else colors.secondaryContainer,
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null,
                        tint = if (selected) colors.onPrimary else colors.onSecondaryContainer,
                        modifier = Modifier.size(21.dp))
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (selected) colors.onPrimaryContainer else colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    badges.forEach {
                        Spacer(Modifier.width(6.dp))
                        Pill(it, container = colors.tertiaryContainer, content = colors.onTertiaryContainer)
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selected) colors.onPrimaryContainer.copy(alpha = 0.8f) else colors.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (selected) {
                Spacer(Modifier.width(8.dp))
                Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
            }
        }
    }
}
