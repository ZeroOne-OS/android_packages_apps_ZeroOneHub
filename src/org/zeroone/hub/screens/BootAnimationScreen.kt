/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.widget.Toast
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

private data class BootStyle(val key: String, @StringRes val title: Int, @StringRes val summary: Int)

// The styles vendor/lineage/bootanimation/zeroone installs (ZEROONE_BOOTANIMATION_STYLES)
private val STYLES = listOf(
    BootStyle(HubSettings.BOOTANIM_DEFAULT, R.string.bootanim_default, R.string.bootanim_default_summary),
    BootStyle("pulse", R.string.bootanim_pulse, R.string.bootanim_pulse_summary),
    BootStyle("orbit", R.string.bootanim_orbit, R.string.bootanim_orbit_summary),
    BootStyle("binary", R.string.bootanim_binary, R.string.bootanim_binary_summary),
)

@Composable
fun BootAnimationScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var selected by remember { mutableStateOf(HubSettings.bootAnimationStyle()) }
    HubPage(title = stringResource(R.string.bootanim_title), onBack = onBack) {
        item {
            HubCard {
                STYLES.forEach { style ->
                    val installed = HubSettings.bootAnimationInstalled(style.key)
                    RadioRow(
                        title = stringResource(style.title),
                        summary = stringResource(if (installed) style.summary else R.string.bootanim_not_installed),
                        selected = selected == style.key,
                        enabled = installed,
                    ) {
                        if (HubSettings.setBootAnimationStyle(style.key)) {
                            selected = style.key
                        } else {
                            Toast.makeText(context, R.string.bootanim_failed, Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
        item { HintText(stringResource(R.string.bootanim_hint)) }
    }
}
