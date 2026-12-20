/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import lineageos.providers.LineageSettings
import org.zeroone.hub.R
import org.zeroone.hub.ui.HubGlassChip
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.HubSereneSectionCard
import org.zeroone.hub.ui.HubSilkHeroCard
import org.zeroone.hub.ui.rememberHubSerenePalette
import org.zeroone.support.expressive.ExpressiveSwitch
import org.zeroone.support.expressive.Haptic
import org.zeroone.support.expressive.rememberHaptic

private val CURSOR_MODES = listOf(
    0 to R.string.state_off,
    1 to R.string.btn_cursor_up_left,
    2 to R.string.btn_cursor_up_right,
)

private val TORCH_TIMEOUTS = listOf(
    0 to R.string.btn_torch_never,
    60 to R.string.btn_torch_1m,
    120 to R.string.btn_torch_2m,
    300 to R.string.btn_torch_5m,
    600 to R.string.btn_torch_10m,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ButtonActionsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    val serene = rememberHubSerenePalette()

    var volMusicSkip by remember {
        mutableStateOf(
            runCatching {
                LineageSettings.System.getInt(cr, LineageSettings.System.VOLBTN_MUSIC_CONTROLS, 1) != 0
            }.getOrDefault(true),
        )
    }
    var volWake by remember {
        mutableStateOf(
            runCatching {
                LineageSettings.System.getInt(cr, LineageSettings.System.VOLUME_WAKE_SCREEN, 0) != 0
            }.getOrDefault(false),
        )
    }
    var cursorControl by remember {
        mutableIntStateOf(
            runCatching {
                Settings.System.getInt(cr, Settings.System.VOLUME_KEY_CURSOR_CONTROL, 0)
            }.getOrDefault(0).coerceIn(0, 2),
        )
    }
    var powerTorch by remember {
        mutableStateOf(
            runCatching {
                LineageSettings.System.getInt(
                    cr,
                    LineageSettings.System.TORCH_LONG_PRESS_POWER_GESTURE,
                    0,
                ) != 0
            }.getOrDefault(false),
        )
    }
    var torchTimeout by remember {
        mutableIntStateOf(
            runCatching {
                LineageSettings.System.getInt(
                    cr,
                    LineageSettings.System.TORCH_LONG_PRESS_POWER_TIMEOUT,
                    0,
                )
            }.getOrDefault(0),
        )
    }
    var dt2Sleep by remember {
        mutableStateOf(
            runCatching {
                LineageSettings.System.getInt(cr, LineageSettings.System.DOUBLE_TAP_SLEEP_GESTURE, 1) != 0
            }.getOrDefault(true),
        )
    }

    HubPage(
        title = stringResource(R.string.btn_actions_title),
        subtitle = stringResource(R.string.btn_actions_subtitle),
        onBack = onBack,
        bottomContentPadding = 112.dp,
    ) {
        // 1. Hero
        item(key = "btn_hero") {
            HubSilkHeroCard(serene = serene) {
                HubGlassChip(serene = serene) {
                    Icon(
                        imageVector = Icons.Rounded.TouchApp,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = stringResource(R.string.btn_hero_chip),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = serene.heroOnContent,
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.btn_hero_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = serene.heroOnContent,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = stringResource(R.string.btn_hero_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = serene.heroOnContent.copy(alpha = 0.72f),
                )
            }
        }

        // 2. Volume Button Smart Actions
        item(key = "btn_volume") {
            HubSereneSectionCard(
                title = stringResource(R.string.btn_sec_volume),
                icon = Icons.Rounded.VolumeUp,
                serene = serene,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ButtonSwitchRow(
                        title = stringResource(R.string.btn_vol_music_title),
                        summary = stringResource(R.string.btn_vol_music_summary),
                        checked = volMusicSkip,
                        onCheckedChange = { on ->
                            haptic(if (on) Haptic.TOGGLE_ON else Haptic.TOGGLE_OFF)
                            volMusicSkip = on
                            runCatching {
                                LineageSettings.System.putInt(
                                    cr,
                                    LineageSettings.System.VOLBTN_MUSIC_CONTROLS,
                                    if (on) 1 else 0,
                                )
                            }
                        },
                    )
                    ButtonSwitchRow(
                        title = stringResource(R.string.btn_vol_wake_title),
                        summary = stringResource(R.string.btn_vol_wake_summary),
                        checked = volWake,
                        onCheckedChange = { on ->
                            haptic(if (on) Haptic.TOGGLE_ON else Haptic.TOGGLE_OFF)
                            volWake = on
                            runCatching {
                                LineageSettings.System.putInt(
                                    cr,
                                    LineageSettings.System.VOLUME_WAKE_SCREEN,
                                    if (on) 1 else 0,
                                )
                            }
                        },
                    )

                    // Volume Cursor Control
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Keyboard,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = stringResource(R.string.btn_cursor_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurface,
                            )
                        }
                        Text(
                            text = stringResource(R.string.btn_cursor_summary),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CURSOR_MODES.forEach { (mode, res) ->
                                val selected = cursorControl == mode
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) colors.primary else colors.surfaceContainerHighest,
                                    modifier = Modifier.clickable {
                                        haptic(Haptic.CLICK)
                                        cursorControl = mode
                                        runCatching {
                                            Settings.System.putInt(
                                                cr,
                                                Settings.System.VOLUME_KEY_CURSOR_CONTROL,
                                                mode,
                                            )
                                        }
                                    },
                                ) {
                                    Text(
                                        text = stringResource(res),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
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

        // 3. Power & Screen Gestures
        item(key = "btn_power") {
            HubSereneSectionCard(
                title = stringResource(R.string.btn_sec_power),
                icon = Icons.Rounded.PowerSettingsNew,
                serene = serene,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ButtonSwitchRow(
                        title = stringResource(R.string.btn_torch_title),
                        summary = stringResource(R.string.btn_torch_summary),
                        checked = powerTorch,
                        onCheckedChange = { on ->
                            haptic(if (on) Haptic.TOGGLE_ON else Haptic.TOGGLE_OFF)
                            powerTorch = on
                            runCatching {
                                LineageSettings.System.putInt(
                                    cr,
                                    LineageSettings.System.TORCH_LONG_PRESS_POWER_GESTURE,
                                    if (on) 1 else 0,
                                )
                            }
                        },
                    )

                    if (powerTorch) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FlashlightOn,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = stringResource(R.string.btn_torch_timeout_title),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onSurface,
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                TORCH_TIMEOUTS.forEach { (sec, res) ->
                                    val selected = torchTimeout == sec
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) colors.primary else colors.surfaceContainerHighest,
                                        modifier = Modifier.clickable {
                                            haptic(Haptic.CLICK)
                                            torchTimeout = sec
                                            runCatching {
                                                LineageSettings.System.putInt(
                                                    cr,
                                                    LineageSettings.System.TORCH_LONG_PRESS_POWER_TIMEOUT,
                                                    sec,
                                                )
                                            }
                                        },
                                    ) {
                                        Text(
                                            text = stringResource(res),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    ButtonSwitchRow(
                        title = stringResource(R.string.btn_dt2s_title),
                        summary = stringResource(R.string.btn_dt2s_summary),
                        checked = dt2Sleep,
                        onCheckedChange = { on ->
                            haptic(if (on) Haptic.TOGGLE_ON else Haptic.TOGGLE_OFF)
                            dt2Sleep = on
                            runCatching {
                                LineageSettings.System.putInt(
                                    cr,
                                    LineageSettings.System.DOUBLE_TAP_SLEEP_GESTURE,
                                    if (on) 1 else 0,
                                )
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ButtonSwitchRow(
    title: String,
    summary: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
            )
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
        ExpressiveSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}
