/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import org.zeroone.hub.R
import org.zeroone.hub.data.HubSettings
import org.zeroone.hub.ui.HintText
import org.zeroone.hub.ui.HubCard
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.RadioRow

private data class Preset(val key: String, @StringRes val title: Int)

// The presets WMShell's DefaultTransitionHandler knows
private val PRESETS = listOf(
    Preset(HubSettings.PRESET_DEFAULT, R.string.anim_default),
    Preset("coloros", R.string.anim_coloros),
    Preset("ios", R.string.anim_ios),
    Preset("hyperos", R.string.anim_hyperos),
    Preset("oneui", R.string.anim_oneui),
    Preset("turbo", R.string.anim_turbo),
)

@Composable
fun AnimationsScreen(onBack: () -> Unit) {
    val cr = LocalContext.current.contentResolver
    var selected by remember { mutableStateOf(HubSettings.animationPreset(cr)) }
    HubPage(title = stringResource(R.string.anim_title), onBack = onBack) {
        item {
            HubCard {
                PRESETS.forEach { preset ->
                    RadioRow(
                        title = stringResource(preset.title),
                        summary = null,
                        selected = selected == preset.key,
                    ) {
                        if (HubSettings.setAnimationPreset(cr, preset.key)) selected = preset.key
                    }
                }
            }
        }
        item { HintText(stringResource(R.string.anim_hint)) }
    }
}
