/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.provider.Settings
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.LabelOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewModule
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import lineageos.providers.LineageSettings
import org.zeroone.hub.R
import org.zeroone.hub.data.FeatureSpec
import org.zeroone.hub.ui.ChoiceItem
import org.zeroone.hub.ui.ChoiceList
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.NavRow
import org.zeroone.hub.ui.SettingSwitch
import org.zeroone.hub.ui.SettingsCard

// SystemUI's QSTileStyles reads it
private const val KEY_QS_TILE_STYLE = "zeroone_qs_tile_style"

/** Unified Quick Settings page: Control Center variants, tile styles, and all QS tweaks. */
@Composable
fun QsStyleScreen(
    onOpen: (String) -> Unit = {},
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val qsFeaturePage = remember(context) { FeatureSpec.page(context, "qs") }
    var featureVersion by remember { mutableIntStateOf(0) }
    var preset by remember { mutableIntStateOf(Settings.Secure.getInt(cr, KEY_QS_CC_STYLE, 0)) }
    var labels by remember { mutableIntStateOf(Settings.Secure.getInt(cr, KEY_QS_CC_SHOW_LABELS, -1)) }
    var tileStyle by remember { mutableIntStateOf(Settings.Secure.getInt(cr, KEY_QS_TILE_STYLE, 0)) }
    var splitPullDown by remember {
        mutableStateOf(
            runCatching {
                LineageSettings.System.getInt(
                    cr,
                    LineageSettings.System.STATUS_BAR_QUICK_QS_PULLDOWN,
                    0,
                ) == 1
            }.getOrDefault(false),
        )
    }

    val labelChoices = listOf(
        ChoiceItem(-1, stringResource(R.string.zeroone_qs_cc_labels_auto), icon = Icons.Rounded.AutoAwesome),
        ChoiceItem(1, stringResource(R.string.zeroone_qs_cc_labels_show), icon = Icons.Rounded.ViewModule),
        ChoiceItem(0, stringResource(R.string.zeroone_qs_cc_labels_hide), icon = Icons.Rounded.LabelOff),
    )
    // Index = the value of zeroone_qs_tile_style
    val tileChoices = listOf(
        Triple(R.string.zeroone_qs_tile_style_default, R.string.zeroone_qs_tile_style_default_summary, Icons.Rounded.AutoAwesome),
        Triple(R.string.zeroone_qs_tile_style_glass, R.string.zeroone_qs_tile_style_glass_summary, Icons.Rounded.BlurOn),
        Triple(R.string.zeroone_qs_tile_style_outline, R.string.zeroone_qs_tile_style_outline_summary, Icons.Rounded.CropSquare),
        Triple(R.string.zeroone_qs_tile_style_aurora, R.string.zeroone_qs_tile_style_aurora_summary, Icons.Rounded.Gradient),
        Triple(R.string.zeroone_qs_tile_style_mono, R.string.zeroone_qs_tile_style_mono_summary, Icons.Rounded.Contrast),
        Triple(R.string.zeroone_qs_tile_style_pastel, R.string.zeroone_qs_tile_style_pastel_summary, Icons.Rounded.Palette),
    ).mapIndexed { index, (title, summary, icon) ->
        ChoiceItem(index, stringResource(title), stringResource(summary), icon)
    }

    HubPage(title = stringResource(R.string.qs_style_title), onBack = onBack) {
        if (preset != 0) {
            item { ZeroOneCcInteractiveHeroPreview(presetId = preset, labelOverride = labels) }
        }
        item {
            ZeroOneCcPresetGallery(
                selectedPreset = preset,
                onSelectPreset = {
                    preset = it
                    Settings.Secure.putInt(cr, KEY_QS_CC_STYLE, it)
                },
            )
        }
        if (preset != 0) {
            item {
                SettingsCard(title = stringResource(R.string.zeroone_qs_cc_behavior_title)) {
                    SettingSwitch(
                        title = stringResource(R.string.zeroone_qs_cc_split_pulldown_title),
                        subtitle = stringResource(R.string.zeroone_qs_cc_split_pulldown_summary),
                        checked = splitPullDown,
                        onCheckedChange = { enabled ->
                            splitPullDown = enabled
                            runCatching {
                                LineageSettings.System.putInt(
                                    cr,
                                    LineageSettings.System.STATUS_BAR_QUICK_QS_PULLDOWN,
                                    if (enabled) 1 else 0,
                                )
                            }
                        },
                    )
                }
            }
            item {
                SettingsCard(title = stringResource(R.string.zeroone_qs_cc_labels_title)) {
                    ChoiceList(labelChoices, labels, onSelect = {
                        labels = it
                        Settings.Secure.putInt(cr, KEY_QS_CC_SHOW_LABELS, it)
                    })
                }
            }
        }
        item {
            SettingsCard(title = stringResource(R.string.zeroone_qs_tile_style_title)) {
                ChoiceList(tileChoices, tileStyle, onSelect = {
                    tileStyle = it
                    Settings.Secure.putInt(cr, KEY_QS_TILE_STYLE, it)
                })
            }
        }
        item(key = "qs_advanced_shortcut") {
            SettingsCard(title = stringResource(R.string.qs_adv_title), icon = Icons.Rounded.Tune) {
                NavRow(
                    icon = Icons.Rounded.Tune,
                    title = stringResource(R.string.qs_adv_title),
                    summary = stringResource(R.string.qs_adv_summary),
                    onClick = { onOpen(Routes.QS_ADVANCED) },
                )
            }
        }
        if (qsFeaturePage != null) {
            featurePageSections(
                context = context,
                page = qsFeaturePage,
                version = featureVersion,
                onVersionBump = { featureVersion++ },
                onOpen = onOpen,
            )
        }
    }
}
