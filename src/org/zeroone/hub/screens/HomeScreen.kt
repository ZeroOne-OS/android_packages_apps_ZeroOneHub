/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import org.zeroone.hub.R
import org.zeroone.hub.data.HubSettings
import org.zeroone.hub.ui.HubCard
import org.zeroone.hub.ui.HubHeader
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.NavRow
import org.zeroone.hub.ui.SectionLabel

object Routes {
    const val HOME = "home"
    const val BOOT_ANIMATION = "boot_animation"
    const val INTEGRITY = "integrity"
    const val KEYBOX_EXCLUSIONS = "keybox_exclusions"
    const val ANIMATIONS = "animations"
    const val ABOUT = "about"
}

@Composable
fun HomeScreen(onOpen: (String) -> Unit, onBack: (() -> Unit)?) {
    HubPage(title = stringResource(R.string.app_name), onBack = onBack) {
        item { HubHeader(stringResource(R.string.home_tagline), HubSettings.buildVersion()) }
        item { SectionLabel(stringResource(R.string.home_section_look)) }
        item {
            HubCard {
                NavRow(
                    Icons.Filled.RestartAlt,
                    stringResource(R.string.bootanim_title),
                    stringResource(R.string.bootanim_summary),
                ) { onOpen(Routes.BOOT_ANIMATION) }
                NavRow(
                    Icons.Filled.Animation,
                    stringResource(R.string.anim_title),
                    stringResource(R.string.anim_summary),
                ) { onOpen(Routes.ANIMATIONS) }
            }
        }
        item { SectionLabel(stringResource(R.string.home_section_system)) }
        item {
            HubCard {
                NavRow(
                    Icons.Filled.VerifiedUser,
                    stringResource(R.string.integrity_title),
                    stringResource(R.string.integrity_summary),
                ) { onOpen(Routes.INTEGRITY) }
                NavRow(
                    Icons.Filled.Info,
                    stringResource(R.string.about_title),
                    stringResource(R.string.about_summary),
                ) { onOpen(Routes.ABOUT) }
            }
        }
    }
}
