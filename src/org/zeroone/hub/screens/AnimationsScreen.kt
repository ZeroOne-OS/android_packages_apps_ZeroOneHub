/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import org.zeroone.hub.R
import org.zeroone.hub.data.HubSettings
import org.zeroone.hub.ui.ChoiceGrid
import org.zeroone.hub.ui.ChoiceItem
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.InfoBannerCard
import org.zeroone.hub.ui.SettingsCard

@Composable
fun AnimationsScreen(onBack: () -> Unit) {
    val cr = LocalContext.current.contentResolver
    var selected by remember { mutableStateOf(animPreset(HubSettings.animationPreset(cr)).key) }
    HubPage(title = stringResource(R.string.anim_title), onBack = onBack) {
        item {
            SettingsCard(title = stringResource(R.string.anim_style), icon = Icons.Rounded.Animation) {
                ChoiceGrid(
                    choices = ANIM_PRESETS.map { ChoiceItem(it.key, stringResource(it.title), icon = it.icon) },
                    selected = selected,
                ) { key -> if (HubSettings.setAnimationPreset(cr, key)) selected = key }
            }
        }
        item { InfoBannerCard(stringResource(R.string.anim_hint)) }
    }
}
