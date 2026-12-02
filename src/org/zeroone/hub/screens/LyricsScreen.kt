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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.zeroone.hub.R
import org.zeroone.hub.ui.Haptic
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.rememberHaptic
import org.zeroone.support.expressive.ConnectedGroup
import org.zeroone.support.expressive.ExpressiveSwitch
import org.zeroone.support.expressive.connectedItemShape

private val TRANSLATION_TARGETS = listOf(
    "system" to R.string.lyrics_lang_system,
    "id" to R.string.lyrics_lang_id,
    "en" to R.string.lyrics_lang_en,
    "ja" to R.string.lyrics_lang_ja,
    "ko" to R.string.lyrics_lang_ko,
    "zh-CN" to R.string.lyrics_lang_zh,
    "es" to R.string.lyrics_lang_es,
    "ar" to R.string.lyrics_lang_ar,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LyricsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme

    var enabled by remember {
        mutableStateOf(
            runCatching { Settings.Secure.getInt(cr, Settings.Secure.STATUS_BAR_SHOW_LYRIC, 0) != 0 }
                .getOrDefault(false),
        )
    }
    var position by remember {
        mutableIntStateOf(
            runCatching { Settings.Secure.getInt(cr, Settings.Secure.STATUS_BAR_LYRIC_POSITION, 0) }
                .getOrDefault(0),
        )
    }
    var hideIconClockRight by remember {
        mutableStateOf(
            runCatching {
                Settings.Secure.getInt(cr, Settings.Secure.STATUS_BAR_LYRIC_HIDE_ICON_CLOCK_RIGHT, 0) != 0
            }.getOrDefault(false),
        )
    }
    var wordTiming by remember {
        mutableStateOf(
            runCatching { Settings.Secure.getInt(cr, Settings.Secure.STATUS_BAR_LYRIC_WORD_TIMING, 1) != 0 }
                .getOrDefault(true),
        )
    }
    var showTranslation by remember {
        mutableStateOf(
            runCatching {
                Settings.Secure.getInt(cr, Settings.Secure.STATUS_BAR_LYRIC_SHOW_TRANSLATION, 0) != 0
            }.getOrDefault(false),
        )
    }
    var targetLang by remember {
        mutableStateOf(
            runCatching {
                Settings.Secure.getString(cr, Settings.Secure.STATUS_BAR_LYRIC_TRANSLATION_TARGET)
                    ?.takeIf { it.isNotBlank() } ?: "system"
            }.getOrDefault("system"),
        )
    }
    var wifiOnly by remember {
        mutableStateOf(
            runCatching {
                Settings.Secure.getInt(cr, Settings.Secure.STATUS_BAR_LYRIC_TRANSLATION_WIFI_ONLY, 1) != 0
            }.getOrDefault(true),
        )
    }

    HubPage(
        title = stringResource(R.string.lyrics_title),
        subtitle = stringResource(R.string.lyrics_subtitle),
        onBack = onBack,
    ) {
        // 1. Master & Display Options
        item(key = "lyrics_main") {
            ConnectedGroup(label = stringResource(R.string.lyrics_section_display)) {
                Surface(
                    shape = connectedItemShape(0, 3),
                    color = colors.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = stringResource(R.string.lyrics_enable_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.lyrics_enable_summary),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                        ExpressiveSwitch(
                            checked = enabled,
                            onCheckedChange = { v ->
                                haptic(if (v) Haptic.TOGGLE_ON else Haptic.TOGGLE_OFF)
                                enabled = v
                                runCatching {
                                    Settings.Secure.putInt(cr, Settings.Secure.STATUS_BAR_SHOW_LYRIC, if (v) 1 else 0)
                                }
                            },
                        )
                    }
                }

                // Position (Left / Right of Clock)
                Surface(
                    shape = connectedItemShape(1, 3),
                    color = colors.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.48f),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.lyrics_position_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(
                                0 to R.string.lyrics_position_left,
                                1 to R.string.lyrics_position_clock_right,
                            ).forEach { (pos, labelRes) ->
                                val selected = position == pos
                                Surface(
                                    enabled = enabled,
                                    onClick = {
                                        haptic(Haptic.CLICK)
                                        position = pos
                                        runCatching {
                                            Settings.Secure.putInt(cr, Settings.Secure.STATUS_BAR_LYRIC_POSITION, pos)
                                        }
                                    },
                                    shape = CircleShape,
                                    color = if (selected) colors.primary else colors.surfaceContainerHighest,
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 40.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = stringResource(labelRes),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Word-by-word karaoke timing
                Surface(
                    shape = connectedItemShape(2, 3),
                    color = colors.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.48f),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = stringResource(R.string.lyrics_word_timing_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.lyrics_word_timing_summary),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                        ExpressiveSwitch(
                            checked = wordTiming,
                            enabled = enabled,
                            onCheckedChange = { v ->
                                haptic(if (v) Haptic.TOGGLE_ON else Haptic.TOGGLE_OFF)
                                wordTiming = v
                                runCatching {
                                    Settings.Secure.putInt(
                                        cr,
                                        Settings.Secure.STATUS_BAR_LYRIC_WORD_TIMING,
                                        if (v) 1 else 0,
                                    )
                                }
                            },
                        )
                    }
                }
            }
        }

        if (position == 1) {
            item(key = "lyrics_clock_right_icon") {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = colors.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.48f),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = stringResource(R.string.lyrics_hide_icon_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.lyrics_hide_icon_summary),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                        ExpressiveSwitch(
                            checked = hideIconClockRight,
                            enabled = enabled,
                            onCheckedChange = { v ->
                                haptic(if (v) Haptic.TOGGLE_ON else Haptic.TOGGLE_OFF)
                                hideIconClockRight = v
                                runCatching {
                                    Settings.Secure.putInt(
                                        cr,
                                        Settings.Secure.STATUS_BAR_LYRIC_HIDE_ICON_CLOCK_RIGHT,
                                        if (v) 1 else 0,
                                    )
                                }
                            },
                        )
                    }
                }
            }
        }

        // 2. Auto Translation
        item(key = "lyrics_translation") {
            ConnectedGroup(label = stringResource(R.string.lyrics_section_translation)) {
                Surface(
                    shape = connectedItemShape(0, 3),
                    color = colors.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.48f),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = stringResource(R.string.lyrics_translate_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.lyrics_translate_summary),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                        ExpressiveSwitch(
                            checked = showTranslation,
                            enabled = enabled,
                            onCheckedChange = { v ->
                                haptic(if (v) Haptic.TOGGLE_ON else Haptic.TOGGLE_OFF)
                                showTranslation = v
                                runCatching {
                                    Settings.Secure.putInt(
                                        cr,
                                        Settings.Secure.STATUS_BAR_LYRIC_SHOW_TRANSLATION,
                                        if (v) 1 else 0,
                                    )
                                }
                            },
                        )
                    }
                }

                // Target Language
                Surface(
                    shape = connectedItemShape(1, 3),
                    color = colors.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth().alpha(if (enabled && showTranslation) 1f else 0.48f),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.lyrics_target_lang_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TRANSLATION_TARGETS.forEach { (code, labelRes) ->
                                val selected = targetLang == code
                                Surface(
                                    enabled = enabled && showTranslation,
                                    onClick = {
                                        haptic(Haptic.CLICK)
                                        targetLang = code
                                        runCatching {
                                            Settings.Secure.putString(
                                                cr,
                                                Settings.Secure.STATUS_BAR_LYRIC_TRANSLATION_TARGET,
                                                code,
                                            )
                                        }
                                    },
                                    shape = CircleShape,
                                    color = if (selected) colors.primary else colors.surfaceContainerHighest,
                                ) {
                                    Text(
                                        text = stringResource(labelRes),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Wi-Fi Only
                Surface(
                    shape = connectedItemShape(2, 3),
                    color = colors.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth().alpha(if (enabled && showTranslation) 1f else 0.48f),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = stringResource(R.string.lyrics_wifi_only_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.lyrics_wifi_only_summary),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                        ExpressiveSwitch(
                            checked = wifiOnly,
                            enabled = enabled && showTranslation,
                            onCheckedChange = { v ->
                                haptic(if (v) Haptic.TOGGLE_ON else Haptic.TOGGLE_OFF)
                                wifiOnly = v
                                runCatching {
                                    Settings.Secure.putInt(
                                        cr,
                                        Settings.Secure.STATUS_BAR_LYRIC_TRANSLATION_WIFI_ONLY,
                                        if (v) 1 else 0,
                                    )
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}
