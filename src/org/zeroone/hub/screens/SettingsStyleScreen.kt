/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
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
import org.zeroone.hub.R
import org.zeroone.hub.ui.Haptic
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.rememberHaptic
import org.zeroone.support.expressive.ConnectedGroup
import org.zeroone.support.expressive.CookieIconBadge
import org.zeroone.support.expressive.ExpressiveSwitch
import org.zeroone.support.expressive.IconBadgeShape
import org.zeroone.support.expressive.KEY_ICON_BADGE_SHAPE
import org.zeroone.support.expressive.LocalIconBadgeShape
import org.zeroone.support.expressive.connectedItemShape

private const val KEY_HOME_LAYOUT = "zeroone_settings_home_layout"
private const val KEY_SHOW_HERO = "zeroone_settings_show_hero"
private const val KEY_SHOW_HUB = "zeroone_settings_show_hub"
private const val KEY_BENTO_COLUMNS = "zeroone_settings_bento_columns"

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsStyleScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    val currentIconShape = LocalIconBadgeShape.current

    var layoutMode by remember {
        mutableIntStateOf(runCatching { Settings.System.getInt(cr, KEY_HOME_LAYOUT, 0) }.getOrDefault(0))
    }
    var columnsOverride by remember {
        mutableIntStateOf(runCatching { Settings.System.getInt(cr, KEY_BENTO_COLUMNS, 0) }.getOrDefault(0))
    }
    var showHero by remember {
        mutableStateOf(runCatching { Settings.System.getInt(cr, KEY_SHOW_HERO, 1) != 0 }.getOrDefault(true))
    }
    var showHub by remember {
        mutableStateOf(runCatching { Settings.System.getInt(cr, KEY_SHOW_HUB, 1) != 0 }.getOrDefault(true))
    }

    HubPage(
        title = stringResource(R.string.settings_style_title),
        subtitle = stringResource(R.string.settings_style_subtitle),
        onBack = onBack,
    ) {
        // 1. Icon Badge Shape Picker (affects Settings + ZeroOne Hub globally)
        item(key = "icon_badge_shape") {
            ConnectedGroup(label = stringResource(R.string.settings_style_icon_section)) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = colors.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val shapes = listOf(
                            IconBadgeShape.SCALLOP to R.string.icon_shape_scallop,
                            IconBadgeShape.CIRCLE to R.string.icon_shape_circle,
                            IconBadgeShape.SQUIRCLE to R.string.icon_shape_squircle,
                            IconBadgeShape.ROUNDED_SQUARE to R.string.icon_shape_rounded,
                            IconBadgeShape.NONE to R.string.icon_shape_none,
                        )
                        shapes.forEach { (shapeOpt, labelRes) ->
                            val selected = currentIconShape == shapeOpt
                            Surface(
                                onClick = {
                                    haptic(Haptic.CLICK)
                                    runCatching {
                                        Settings.System.putInt(cr, KEY_ICON_BADGE_SHAPE, shapeOpt.id)
                                    }
                                },
                                shape = RoundedCornerShape(20.dp),
                                color = if (selected) colors.primaryContainer else colors.surfaceContainerHighest,
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    CookieIconBadge(
                                        icon = Icons.Rounded.Palette,
                                        containerColor = if (selected) colors.primary else colors.surfaceContainerLow,
                                        iconTint = if (selected) colors.onPrimary else colors.onSurface,
                                        badgeStyle = shapeOpt,
                                        size = 42.dp,
                                        iconSize = 20.dp,
                                    )
                                    Text(
                                        text = stringResource(labelRes),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Settings Homepage Composition
        item(key = "home_composition") {
            ConnectedGroup(label = stringResource(R.string.settings_style_layout_section)) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = colors.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(
                                0 to R.string.settings_layout_bento,
                                1 to R.string.settings_layout_compact,
                                2 to R.string.settings_layout_list,
                            ).forEach { (mode, labelRes) ->
                                val selected = layoutMode == mode
                                Surface(
                                    onClick = {
                                        haptic(Haptic.CLICK)
                                        layoutMode = mode
                                        runCatching { Settings.System.putInt(cr, KEY_HOME_LAYOUT, mode) }
                                    },
                                    shape = CircleShape,
                                    color = if (selected) colors.primary else colors.surfaceContainerHighest,
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 44.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                        Text(
                                            text = stringResource(labelRes),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }

                        if (layoutMode != 2) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf(
                                    0 to R.string.settings_cols_auto,
                                    2 to R.string.settings_cols_two,
                                    3 to R.string.settings_cols_three,
                                ).forEach { (cols, labelRes) ->
                                    val selected = columnsOverride == cols
                                    Surface(
                                        onClick = {
                                            haptic(Haptic.CLICK)
                                            columnsOverride = cols
                                            runCatching { Settings.System.putInt(cr, KEY_BENTO_COLUMNS, cols) }
                                        },
                                        shape = CircleShape,
                                        color = if (selected) colors.secondaryContainer else colors.surfaceContainerHighest,
                                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 40.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                            Text(
                                                text = stringResource(labelRes),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant,
                                                maxLines = 1,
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

        // 3. Header Cards
        item(key = "home_cards") {
            ConnectedGroup(label = stringResource(R.string.settings_style_cards_section)) {
                Surface(
                    shape = connectedItemShape(0, 2),
                    color = colors.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_show_hero_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.settings_show_hero_summary),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                        ExpressiveSwitch(
                            checked = showHero,
                            onCheckedChange = { checked ->
                                haptic(if (checked) Haptic.TOGGLE_ON else Haptic.TOGGLE_OFF)
                                showHero = checked
                                runCatching { Settings.System.putInt(cr, KEY_SHOW_HERO, if (checked) 1 else 0) }
                            },
                        )
                    }
                }
                Surface(
                    shape = connectedItemShape(1, 2),
                    color = colors.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_show_hub_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.settings_show_hub_summary),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                        ExpressiveSwitch(
                            checked = showHub,
                            onCheckedChange = { checked ->
                                haptic(if (checked) Haptic.TOGGLE_ON else Haptic.TOGGLE_OFF)
                                showHub = checked
                                runCatching { Settings.System.putInt(cr, KEY_SHOW_HUB, if (checked) 1 else 0) }
                            },
                        )
                    }
                }
            }
        }
    }
}
