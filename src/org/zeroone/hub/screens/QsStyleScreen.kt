/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.app.StatusBarManager
import android.provider.Settings
import android.widget.Toast
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.LabelOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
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
import org.zeroone.hub.R
import org.zeroone.hub.data.FeatureSpec
import org.zeroone.hub.ui.ChoiceItem
import org.zeroone.hub.ui.ChoiceList
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.NavRow
import org.zeroone.hub.ui.SettingsCard

// SystemUI's QSTileStyles reads it
private const val KEY_QS_TILE_STYLE = "zeroone_qs_tile_style"
private const val KEY_DUAL_SHADE = "dual_shade"
private const val KEY_SHADE_SPLIT_PERCENT = "status_bar_shade_split_percentage"
private const val DEFAULT_SHADE_SPLIT_PERCENT = 25

/** Unified Quick Settings page: Control Center variants, Shade layout, tile styles, and all QS tweaks. */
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
    var dualShade by remember {
        mutableStateOf(Settings.Secure.getInt(cr, KEY_DUAL_SHADE, 1) == 1)
    }
    var splitPercent by remember {
        mutableIntStateOf(
            Settings.System.getInt(cr, KEY_SHADE_SPLIT_PERCENT, DEFAULT_SHADE_SPLIT_PERCENT)
                .coerceIn(10, 90),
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
        item(key = "qs_open_control_center") {
            NavRow(
                icon = Icons.Rounded.ViewModule,
                title = stringResource(R.string.qs_open_control_center),
                summary = stringResource(R.string.qs_open_control_center_summary),
                onClick = {
                    context.getSystemService(StatusBarManager::class.java)?.expandSettingsPanel()
                },
            )
        }
        item(key = "qs_customizer") {
            NavRow(
                icon = Icons.Rounded.DashboardCustomize,
                title = stringResource(R.string.qsc_title),
                summary = stringResource(R.string.qsc_home_summary),
                onClick = { onOpen(Routes.QS_CUSTOMIZER) },
            )
        }
        item(key = "qs_shade_layout") {
            ZeroOneShadeLayoutCard(
                isSplit = dualShade,
                splitPercent = splitPercent,
                onSplitChange = { split ->
                    dualShade = split
                    Settings.Secure.putInt(cr, KEY_DUAL_SHADE, if (split) 1 else 0)
                },
                onSplitPercentChange = { pct ->
                    splitPercent = pct
                    Settings.System.putInt(cr, KEY_SHADE_SPLIT_PERCENT, pct)
                },
                onResetSplitPercent = {
                    splitPercent = DEFAULT_SHADE_SPLIT_PERCENT
                    Settings.System.putInt(cr, KEY_SHADE_SPLIT_PERCENT, DEFAULT_SHADE_SPLIT_PERCENT)
                },
            )
        }
        item(key = "qs_notif_shade_style") {
            NotificationShadeStyleCard()
        }
        if (preset != 0) {
            item {
                SettingsCard(title = stringResource(R.string.zeroone_qs_cc_labels_title)) {
                    ChoiceList(labelChoices, labels, onSelect = {
                        labels = it
                        Settings.Secure.putInt(cr, KEY_QS_CC_SHOW_LABELS, it)
                    })
                    NavRow(
                        icon = Icons.Rounded.RestartAlt,
                        title = stringResource(R.string.zeroone_qs_cc_modular_reset_title),
                        summary = stringResource(R.string.zeroone_qs_cc_modular_reset_summary),
                        onClick = {
                            for (key in listOf(
                                "zeroone_qs_cc_show_media",
                                "zeroone_qs_cc_show_sliders",
                                "zeroone_qs_cc_show_ringer",
                                "zeroone_qs_cc_show_wide_row",
                                "zeroone_qs_cc_show_smarthub",
                            )) {
                                Settings.Secure.putString(cr, key, null)
                                ZEROONE_CC_PRESETS.forEach { style ->
                                    Settings.Secure.putString(cr, "$key.${style.id}", null)
                                }
                            }
                            Toast.makeText(
                                context,
                                R.string.zeroone_qs_cc_modular_reset_done,
                                Toast.LENGTH_SHORT,
                            ).show()
                        },
                    )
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
