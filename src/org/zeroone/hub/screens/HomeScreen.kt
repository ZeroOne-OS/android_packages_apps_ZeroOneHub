/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AppsOutage
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LockPerson
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.zeroone.hub.R
import org.zeroone.hub.data.FeatureSpec
import org.zeroone.hub.data.HubSettings
import org.zeroone.hub.data.Integrity
import org.zeroone.hub.ui.HubPage
import org.zeroone.support.expressive.ConnectedGroup
import org.zeroone.support.expressive.ConnectedNavRow
import org.zeroone.support.expressive.CookieIconBadge
import org.zeroone.support.expressive.ExpressiveChip
import org.zeroone.support.expressive.ExpressiveTone
import org.zeroone.support.expressive.Haptic
import org.zeroone.support.expressive.rememberExpressiveCardShape
import org.zeroone.support.expressive.rememberHaptic
import org.zeroone.support.expressive.rememberTonePair

private val HOME_FEATURES = listOf(
    "qs", "lockscreen", "notifications", "live_status", "edge_light", "pulse", "media_art",
    "gradients", "monet", "buttons", "misc",
)

private data class HubToolCardModel(
    val route: String,
    val title: String,
    val chipLabel: String,
    val icon: ImageVector,
    val tone: ExpressiveTone,
    val lobes: Int,
)

@Composable
fun HomeScreen(onOpen: (String) -> Unit, onBack: (() -> Unit)?) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val haptic = rememberHaptic()

    val bootStyle = currentBootStyle()
    val animScale = HubSettings.animationScale(cr)
    val animPresetItem = animPreset(HubSettings.animationPreset(cr))
    val spoof = HubSettings.propSwitch(HubSettings.PROP_PI_SPOOF)
    val keybox = Integrity.storedKeybox(cr)
    val excludedCount = Integrity.excludedPackages(cr).size

    val integrityChip = when {
        !spoof -> stringResource(R.string.state_off)
        keybox != null -> stringResource(R.string.hub_integrity_active)
        else -> stringResource(R.string.hub_integrity_not_checked)
    }
    val animChip = when {
        animScale <= 0.01f -> stringResource(R.string.hub_anim_mode_off)
        animScale <= 0.6f -> stringResource(R.string.hub_anim_mode_subtle)
        animPresetItem.key == HubSettings.PRESET_DEFAULT -> stringResource(R.string.hub_anim_mode_expressive)
        else -> stringResource(animPresetItem.title)
    }
    val versionChip = "v${android.os.SystemProperties.get("ro.zeroone.version").ifBlank { android.os.Build.VERSION.RELEASE }}"

    val primaryTools = listOf(
        HubToolCardModel(
            route = Routes.BOOT_ANIMATION,
            title = stringResource(R.string.bootanim_title),
            chipLabel = stringResource(bootStyle.title),
            icon = Icons.Rounded.RestartAlt,
            tone = ExpressiveTone.TERTIARY,
            lobes = 10,
        ),
        HubToolCardModel(
            route = Routes.INTEGRITY,
            title = stringResource(R.string.integrity_title),
            chipLabel = integrityChip,
            icon = Icons.Rounded.VerifiedUser,
            tone = ExpressiveTone.MINT,
            lobes = 9,
        ),
        HubToolCardModel(
            route = Routes.ANIMATIONS,
            title = stringResource(R.string.anim_title),
            chipLabel = animChip,
            icon = Icons.Rounded.Animation,
            tone = ExpressiveTone.CORAL,
            lobes = 7,
        ),
        HubToolCardModel(
            route = Routes.ABOUT,
            title = stringResource(R.string.about_title),
            chipLabel = versionChip,
            icon = Icons.Rounded.Info,
            tone = ExpressiveTone.TEAL,
            lobes = 6,
        ),
    )

    val features = FeatureSpec.pages(context)
        .filter { it.id in HOME_FEATURES }
        .sortedBy { HOME_FEATURES.indexOf(it.id) }

    HubPage(title = "", onBack = onBack, showLargeTitle = false) {
        // 1. Expressive Hub Hero Card
        item(key = "hub_hero") {
            HubHeroCard(
                title = stringResource(R.string.app_name),
                subtitle = stringResource(R.string.hub_hero_subtitle),
            )
        }

        // 2. 2x2 Expressive Tool Bento Grid (reflows to 4 columns on wide screens)
        item(key = "hub_tools_grid") {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val columns = if (maxWidth >= 680.dp) 4 else 2
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    primaryTools.chunked(columns).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            row.forEach { tool ->
                                HubToolCard(
                                    model = tool,
                                    onClick = {
                                        haptic(Haptic.CLICK)
                                        onOpen(tool.route)
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }

        // 3. Look & Apps (QS Style, Dynamic Island Theme, Volume Panel Style, QS Advanced, Monet Engine, Fonts, Settings Layout, Lyrics, Heads-Up)
        item(key = "hub_extras") {
            ConnectedGroup(label = stringResource(R.string.home_section_look)) {
                ConnectedNavRow(
                    title = stringResource(R.string.qs_style_title),
                    summary = stringResource(R.string.qs_style_summary),
                    icon = Icons.Rounded.Dashboard,
                    tone = ExpressiveTone.PRIMARY,
                    index = 0,
                    count = 9,
                    onClick = { onOpen(Routes.QS_STYLE) },
                )
                ConnectedNavRow(
                    title = stringResource(R.string.di_theme_title),
                    summary = stringResource(R.string.di_theme_summary),
                    icon = Icons.Rounded.RadioButtonChecked,
                    tone = ExpressiveTone.CORAL,
                    index = 1,
                    count = 9,
                    onClick = { onOpen(Routes.DYNAMIC_ISLAND_STYLE) },
                )
                ConnectedNavRow(
                    title = stringResource(R.string.vol_style_title),
                    summary = stringResource(R.string.vol_style_summary),
                    icon = Icons.Rounded.VolumeUp,
                    tone = ExpressiveTone.MINT,
                    index = 2,
                    count = 9,
                    onClick = { onOpen(Routes.VOLUME_PANEL_STYLE) },
                )
                ConnectedNavRow(
                    title = stringResource(R.string.qs_adv_title),
                    summary = stringResource(R.string.qs_adv_summary),
                    icon = Icons.Rounded.Tune,
                    tone = ExpressiveTone.TEAL,
                    index = 3,
                    count = 9,
                    onClick = { onOpen(Routes.QS_ADVANCED) },
                )
                ConnectedNavRow(
                    title = stringResource(R.string.monet_title),
                    summary = stringResource(R.string.monet_summary),
                    icon = Icons.Rounded.Palette,
                    tone = ExpressiveTone.TERTIARY,
                    index = 4,
                    count = 9,
                    onClick = { onOpen(Routes.MONET) },
                )
                ConnectedNavRow(
                    title = stringResource(R.string.fonts_title),
                    summary = stringResource(R.string.fonts_summary),
                    icon = Icons.Rounded.FontDownload,
                    tone = ExpressiveTone.AMBER,
                    index = 5,
                    count = 9,
                    onClick = { onOpen(Routes.FONTS) },
                )
                ConnectedNavRow(
                    title = stringResource(R.string.settings_style_title),
                    summary = stringResource(R.string.settings_style_summary),
                    icon = Icons.Rounded.Style,
                    tone = ExpressiveTone.CORAL,
                    index = 6,
                    count = 9,
                    onClick = { onOpen(Routes.SETTINGS_STYLE) },
                )
                ConnectedNavRow(
                    title = stringResource(R.string.lyrics_title),
                    summary = stringResource(R.string.lyrics_summary),
                    icon = Icons.Rounded.MusicNote,
                    tone = ExpressiveTone.MINT,
                    index = 7,
                    count = 9,
                    onClick = { onOpen(Routes.LYRICS) },
                )
                ConnectedNavRow(
                    title = stringResource(R.string.headsup_title),
                    summary = stringResource(R.string.headsup_summary),
                    icon = Icons.Rounded.NotificationsActive,
                    tone = ExpressiveTone.PRIMARY,
                    index = 8,
                    count = 9,
                    onClick = { onOpen(Routes.HEADS_UP) },
                )
            }
        }

        // 4. Privacy, Apps & Spoofing (Cloax/AppLocker shortcut, Per-App Game Spoofing, Dual apps, Exclusions, Changelog)
        item(key = "hub_privacy_apps") {
            val cloaxIntent = remember(context) {
                runCatching {
                    context.packageManager.getLaunchIntentForPackage("com.android.axion.sandbox")
                        ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }.getOrNull()
            }
            val totalPrivacyRows = if (cloaxIntent != null) 5 else 4
            var rowIdx = 0
            ConnectedGroup(label = stringResource(R.string.home_section_apps)) {
                if (cloaxIntent != null) {
                    ConnectedNavRow(
                        title = stringResource(R.string.cloax_title),
                        summary = stringResource(R.string.cloax_summary),
                        icon = Icons.Rounded.LockPerson,
                        tone = ExpressiveTone.PRIMARY,
                        index = rowIdx++,
                        count = totalPrivacyRows,
                        onClick = { runCatching { context.startActivity(cloaxIntent) } },
                    )
                }
                ConnectedNavRow(
                    title = stringResource(R.string.app_spoof_title),
                    summary = stringResource(R.string.app_spoof_summary),
                    icon = Icons.Rounded.Memory,
                    tone = ExpressiveTone.MINT,
                    index = rowIdx++,
                    count = totalPrivacyRows,
                    onClick = { onOpen(Routes.APP_SPOOF) },
                )
                ConnectedNavRow(
                    title = stringResource(R.string.dual_apps_title),
                    summary = stringResource(R.string.dual_apps_summary),
                    icon = Icons.Rounded.ContentCopy,
                    tone = ExpressiveTone.TEAL,
                    index = rowIdx++,
                    count = totalPrivacyRows,
                    onClick = { onOpen(Routes.DUAL_APPS) },
                )
                ConnectedNavRow(
                    title = stringResource(R.string.exclusions_title),
                    summary = stringResource(R.string.exclusions_summary),
                    icon = Icons.Rounded.AppsOutage,
                    tone = ExpressiveTone.CORAL,
                    badge = excludedCount.takeIf { it > 0 }?.toString(),
                    index = rowIdx++,
                    count = totalPrivacyRows,
                    onClick = { onOpen(Routes.KEYBOX_EXCLUSIONS) },
                )
                ConnectedNavRow(
                    title = stringResource(R.string.changelog_title),
                    summary = stringResource(R.string.changelog_summary),
                    icon = Icons.Rounded.NewReleases,
                    tone = ExpressiveTone.AMBER,
                    index = rowIdx,
                    count = totalPrivacyRows,
                    onClick = { onOpen(Routes.CHANGELOG) },
                )
            }
        }

        // 4. Framework Feature Pages (status bar, lock screen, notifications, monet, etc.)
        if (features.isNotEmpty()) {
            item(key = "hub_features") {
                ConnectedGroup(label = stringResource(R.string.home_section_features)) {
                    features.forEachIndexed { index, page ->
                        ConnectedNavRow(
                            title = FeatureSpec.text(context, page.title).orEmpty(),
                            icon = featureIcon(page.icon),
                            tone = ExpressiveTone.forIndex(index),
                            index = index,
                            count = features.size,
                            onClick = { onOpen(Routes.feature(page.id)) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HubHeroCard(title: String, subtitle: String) {
    val tone = rememberTonePair(ExpressiveTone.PRIMARY)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = tone.container,
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    color = tone.accent.copy(alpha = 0.16f),
                    radius = size.height * 0.62f,
                    center = Offset(size.width * 0.90f, size.height * 0.22f),
                )
                drawCircle(
                    color = tone.accent.copy(alpha = 0.09f),
                    radius = size.height * 0.36f,
                    center = Offset(size.width * 0.74f, size.height * 0.92f),
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 22.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = tone.onContainer,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = tone.supporting,
                )
            }
        }
    }
}

@Composable
private fun HubToolCard(
    model: HubToolCardModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tone = rememberTonePair(model.tone)
    val interactionSource = remember { MutableInteractionSource() }
    val (shape, scale) = rememberExpressiveCardShape(interactionSource, baseRadius = 32.dp)

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = shape,
        color = tone.container,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .semantics {
                contentDescription = "${model.title}, ${model.chipLabel}"
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 166.dp)
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            CookieIconBadge(
                icon = model.icon,
                containerColor = tone.badge,
                iconTint = tone.onBadge,
                lobes = model.lobes,
                size = 46.dp,
                iconSize = 22.dp,
            )
            Spacer(Modifier.height(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = model.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = tone.onContainer,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                ExpressiveChip(
                    label = model.chipLabel,
                    containerColor = tone.badge,
                    contentColor = tone.onBadge,
                )
            }
        }
    }
}
