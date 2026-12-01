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
import androidx.compose.material.icons.rounded.ViewModule
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import org.zeroone.hub.R
import org.zeroone.hub.ui.ChoiceItem
import org.zeroone.hub.ui.ChoiceList
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.SettingsCard

// SystemUI's QSTileStyles reads it
private const val KEY_QS_TILE_STYLE = "zeroone_qs_tile_style"

/** The Control Center presets and tile styles, from ZeroOne Customizations. */
@Composable
fun QsStyleScreen(onBack: () -> Unit) {
    val cr = LocalContext.current.contentResolver
    var preset by remember { mutableIntStateOf(Settings.Secure.getInt(cr, KEY_QS_CC_STYLE, 0)) }
    var labels by remember { mutableIntStateOf(Settings.Secure.getInt(cr, KEY_QS_CC_SHOW_LABELS, -1)) }
    var tileStyle by remember { mutableIntStateOf(Settings.Secure.getInt(cr, KEY_QS_TILE_STYLE, 0)) }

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
    }
}
