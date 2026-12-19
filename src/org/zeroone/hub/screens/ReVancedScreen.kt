/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.zeroone.hub.R
import org.zeroone.hub.data.HubSettings
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.InfoBannerCard
import org.zeroone.hub.ui.SettingSwitch
import org.zeroone.hub.ui.SettingsCard
import org.zeroone.support.expressive.CookieIconBadge
import org.zeroone.support.expressive.ExpressiveChip
import org.zeroone.support.expressive.ExpressiveTone
import org.zeroone.support.expressive.rememberTonePair

@Composable
fun ReVancedScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(HubSettings.revancedEnabled()) }
    var blockUpdates by remember { mutableStateOf(HubSettings.revancedBlockUpdates()) }
    val initialEnabled = remember { HubSettings.revancedEnabled() }
    val hasYouTube = remember { HubSettings.revancedYouTubeInstalled() }
    val hasMusic = remember { HubSettings.revancedMusicInstalled() }
    val rebootNeeded = enabled != initialEnabled

    HubPage(
        title = stringResource(R.string.revanced_title),
        subtitle = stringResource(R.string.revanced_subtitle),
        onBack = onBack,
    ) {
        item(key = "revanced_hero") {
            val tone = rememberTonePair(if (enabled) ExpressiveTone.CORAL else ExpressiveTone.PRIMARY)
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = tone.container,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    CookieIconBadge(
                        icon = Icons.Rounded.PlayCircle,
                        containerColor = tone.badge,
                        iconTint = tone.onBadge,
                        lobes = 9,
                        size = 52.dp,
                        iconSize = 26.dp,
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.revanced_hero_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = tone.onContainer,
                        )
                        Text(
                            text = stringResource(
                                if (enabled) R.string.revanced_hero_active else R.string.revanced_hero_disabled,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = tone.supporting,
                        )
                        ExpressiveChip(
                            label = stringResource(
                                if (rebootNeeded) {
                                    R.string.revanced_reboot_badge
                                } else if (enabled) {
                                    R.string.state_on
                                } else {
                                    R.string.state_off
                                },
                            ),
                            containerColor = tone.badge,
                            contentColor = tone.onBadge,
                        )
                    }
                }
            }
        }

        item(key = "revanced_toggle") {
            SettingsCard(title = stringResource(R.string.revanced_section_control)) {
                SettingSwitch(
                    title = stringResource(R.string.revanced_enable_title),
                    subtitle = stringResource(R.string.revanced_enable_summary),
                    checked = enabled,
                    icon = Icons.Rounded.PlayCircle,
                    onCheckedChange = { want ->
                        if (HubSettings.setRevancedEnabled(want)) {
                            enabled = want
                            Toast.makeText(
                                context,
                                R.string.revanced_reboot_toast,
                                Toast.LENGTH_SHORT,
                            ).show()
                        } else {
                            Toast.makeText(
                                context,
                                R.string.revanced_toggle_failed,
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    },
                )
                // Read by the package manager on each install: applies at once, no reboot
                SettingSwitch(
                    title = stringResource(R.string.revanced_playstore_guard_title),
                    subtitle = stringResource(R.string.revanced_playstore_guard_summary),
                    checked = blockUpdates,
                    icon = Icons.Rounded.Shield,
                    enabled = enabled,
                    onCheckedChange = { want ->
                        if (HubSettings.setRevancedBlockUpdates(want)) {
                            blockUpdates = want
                        } else {
                            Toast.makeText(
                                context,
                                R.string.revanced_toggle_failed,
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    },
                )
            }
        }

        item(key = "revanced_modules") {
            SettingsCard(title = stringResource(R.string.revanced_section_apps)) {
                ReVancedModuleRow(
                    icon = Icons.Rounded.SmartDisplay,
                    tone = ExpressiveTone.CORAL,
                    title = stringResource(R.string.revanced_app_youtube),
                    summary = stringResource(
                        if (hasYouTube) R.string.revanced_module_ready else R.string.revanced_module_missing,
                    ),
                    active = hasYouTube && enabled,
                )
                Spacer(Modifier.height(4.dp))
                ReVancedModuleRow(
                    icon = Icons.Rounded.MusicNote,
                    tone = ExpressiveTone.AMBER,
                    title = stringResource(R.string.revanced_app_ytmusic),
                    summary = stringResource(
                        if (hasMusic) R.string.revanced_module_ready else R.string.revanced_module_missing,
                    ),
                    active = hasMusic && enabled,
                )
            }
        }

        item(key = "revanced_hint") {
            InfoBannerCard(stringResource(R.string.revanced_hint))
        }
    }
}

@Composable
private fun ReVancedModuleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tone: ExpressiveTone,
    title: String,
    summary: String,
    active: Boolean,
) {
    val pair = rememberTonePair(tone)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        CookieIconBadge(
            icon = icon,
            containerColor = pair.badge,
            iconTint = pair.onBadge,
            lobes = 7,
            size = 40.dp,
            iconSize = 20.dp,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        ExpressiveChip(
            label = stringResource(if (active) R.string.state_on else R.string.state_off),
            containerColor = if (active) pair.badge else MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = if (active) pair.onBadge else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
