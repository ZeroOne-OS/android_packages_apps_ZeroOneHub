/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AppsOutage
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.zeroone.hub.R
import org.zeroone.hub.data.HubSettings
import org.zeroone.hub.data.FeatureSpec
import org.zeroone.hub.data.Integrity
import org.zeroone.hub.data.PifProfiles
import org.zeroone.hub.ui.GroupTitle
import org.zeroone.hub.ui.HeroCard
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.MetricTile
import org.zeroone.hub.ui.MonogramBadge
import org.zeroone.hub.ui.NavRow
import org.zeroone.hub.ui.QuickToggleTile
import org.zeroone.hub.ui.SettingsCard
import org.zeroone.hub.ui.StatusChip

// Top-level feature pages on the home page, in this order; the others open from these
private val HOME_FEATURES = listOf(
    "qs", "lockscreen", "notifications", "live_status", "edge_light", "pulse", "media_art",
    "gradients", "monet", "buttons", "misc",
)

@Composable
fun HomeScreen(onOpen: (String) -> Unit, onBack: (() -> Unit)?) {
    val context = LocalContext.current
    val cr = context.contentResolver
    // Read each time the page shows again, so it follows what the pages below changed
    val bootStyle = currentBootStyle()
    val preset = animPreset(HubSettings.animationPreset(cr))
    val pif = Integrity.pifState(cr)
    val keybox = Integrity.storedKeybox(cr)
    var spoof by remember { mutableStateOf(HubSettings.propSwitch(HubSettings.PROP_PI_SPOOF)) }
    val batterySaver = HubSettings.batterySaver(context)
    val dark = HubSettings.darkTheme(context)

    val selection = PifProfiles.selection(context)
    val pifLabel = when (selection.mode) {
        PifProfiles.Mode.PIXEL -> pif.model ?: stringResource(R.string.pif_mode_pixel)
        PifProfiles.Mode.CUSTOM -> stringResource(R.string.integrity_status_pif_custom)
        PifProfiles.Mode.AUTO -> stringResource(
            if (pif.source == Integrity.PifSource.FETCHED) R.string.integrity_status_pif_fetched
            else R.string.integrity_status_pif_builtin,
        )
    }

    HubPage(title = stringResource(R.string.app_name), onBack = onBack) {
        item {
            HeroCard(
                title = stringResource(R.string.home_hero_title),
                subtitle = HubSettings.displayVersion(context),
                badge = { MonogramBadge() },
                trailing = { StatusChip(HubSettings.device()) },
                metrics = {
                    MetricTile(
                        label = stringResource(R.string.bootanim_title),
                        value = stringResource(bootStyle.title),
                        icon = Icons.Rounded.RestartAlt,
                        onClick = { onOpen(Routes.BOOT_ANIMATION) },
                    )
                    MetricTile(
                        label = stringResource(R.string.home_metric_motion),
                        value = stringResource(preset.title),
                        icon = Icons.Rounded.Animation,
                        onClick = { onOpen(Routes.ANIMATIONS) },
                    )
                    MetricTile(
                        label = stringResource(R.string.integrity_keybox_title),
                        value = stringResource(if (keybox != null) R.string.state_on else R.string.state_off),
                        icon = Icons.Rounded.Key,
                        highlight = keybox != null,
                        onClick = { onOpen(Routes.INTEGRITY) },
                    )
                },
            )
        }

        item { GroupTitle(stringResource(R.string.home_quick_controls)) }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickToggleTile(
                    title = stringResource(R.string.quick_dark_title),
                    subtitle = stringResource(
                        if (batterySaver) R.string.quick_dark_battery_saver else R.string.quick_dark_summary,
                    ),
                    checked = dark,
                    enabled = !batterySaver,
                    onCheckedChange = { HubSettings.setDarkTheme(context, it) },
                    icon = Icons.Rounded.DarkMode,
                    modifier = Modifier.weight(1f),
                )
                QuickToggleTile(
                    title = stringResource(R.string.integrity_title),
                    subtitle = if (spoof) pifLabel else stringResource(R.string.integrity_status_off),
                    checked = spoof,
                    onCheckedChange = { on ->
                        if (HubSettings.setPropSwitch(context, HubSettings.PROP_PI_SPOOF, on)) spoof = on
                    },
                    icon = Icons.Rounded.VerifiedUser,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            SettingsCard(title = stringResource(R.string.home_section_look), icon = Icons.Rounded.Palette) {
                NavRow(
                    Icons.Rounded.RestartAlt,
                    stringResource(R.string.bootanim_title),
                    stringResource(R.string.bootanim_summary),
                    badge = stringResource(bootStyle.title),
                ) { onOpen(Routes.BOOT_ANIMATION) }
                NavRow(
                    Icons.Rounded.Animation,
                    stringResource(R.string.anim_title),
                    stringResource(R.string.anim_summary),
                    badge = stringResource(preset.title),
                ) { onOpen(Routes.ANIMATIONS) }
            }
        }

        // The features of the framework (status bar, quick settings, lock screen, ...)
        val features = FeatureSpec.pages(context).filter { it.id in HOME_FEATURES }.sortedBy { HOME_FEATURES.indexOf(it.id) }
        if (features.isNotEmpty()) {
            item {
                SettingsCard(title = stringResource(R.string.home_section_features), icon = Icons.Rounded.Widgets) {
                    features.forEach { page ->
                        NavRow(featureIcon(page.icon), FeatureSpec.text(context, page.title).orEmpty(), null) {
                            onOpen(Routes.feature(page.id))
                        }
                    }
                }
            }
        }

        item {
            SettingsCard(title = stringResource(R.string.home_section_apps), icon = Icons.Rounded.ContentCopy) {
                NavRow(Icons.Rounded.Dashboard, stringResource(R.string.qs_style_title),
                    stringResource(R.string.qs_style_summary)) {
                    onOpen(Routes.QS_STYLE)
                }
                NavRow(Icons.Rounded.ContentCopy, stringResource(R.string.dual_apps_title),
                    stringResource(R.string.dual_apps_summary)) {
                    onOpen(Routes.DUAL_APPS)
                }
            }
        }

        item {
            SettingsCard(title = stringResource(R.string.home_section_integrity), icon = Icons.Rounded.Shield) {
                NavRow(
                    Icons.Rounded.VerifiedUser,
                    stringResource(R.string.integrity_title),
                    if (spoof) pifLabel else stringResource(R.string.integrity_status_off),
                    badge = if (keybox != null) stringResource(R.string.integrity_status_keybox_on) else null,
                ) { onOpen(Routes.INTEGRITY) }
                NavRow(
                    Icons.Rounded.AppsOutage,
                    stringResource(R.string.exclusions_title),
                    stringResource(R.string.exclusions_summary),
                    badge = Integrity.excludedPackages(cr).size.takeIf { it > 0 }?.toString(),
                ) { onOpen(Routes.KEYBOX_EXCLUSIONS) }
            }
        }

        item {
            SettingsCard(title = null) {
                NavRow(
                    Icons.Rounded.NewReleases,
                    stringResource(R.string.changelog_title),
                    stringResource(R.string.changelog_summary),
                ) { onOpen(Routes.CHANGELOG) }
                NavRow(
                    Icons.Rounded.Info,
                    stringResource(R.string.about_title),
                    stringResource(R.string.about_summary),
                ) { onOpen(Routes.ABOUT) }
            }
        }
    }
}
