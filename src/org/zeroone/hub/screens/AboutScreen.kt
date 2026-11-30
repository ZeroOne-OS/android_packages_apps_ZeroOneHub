/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.zeroone.hub.R
import org.zeroone.hub.data.HubSettings
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.InfoRow
import org.zeroone.hub.ui.SettingsCard

private data class Credit(val name: String, val what: String)

// Projects whose work ZeroOne OS carries, with what comes from them. Names are not translated.
private val CREDITS = listOf(
    Credit("LineageOS", "The base: frameworks, apps, recovery, build system"),
    Credit("AOSP", "Android Open Source Project"),
    Credit("CodeLinaro (CLO)", "BoostFramework and the QTI performance hooks"),
    Credit("DerpFest", "The CLO framework port, PropImitationHooks and keybox attestation " +
        "work, the recovery and Updater redesign bases and other features"),
    Credit("Infinity X", "Play Integrity alignment with native property and KeyMint checks; " +
        "the base of Zero Launcher"),
    Credit("PixelOS", "Pixel GMS"),
    Credit("PropImitationHooks authors", "Adithya R, Jyotiraditya Panda, basamaryan, " +
        "bheatleyyy, Abhay Singh Gill, aswin7469, Simão Gomes Viana, Akash Srivastava, " +
        "XiaoTong6666, uwu-gl, kenway214, tejas101k, NurKeinNeid and others"),
    Credit("Keystore2 keybox fallback", "XiaoTong6666, uwu-gl, WilliamSado, felix"),
    Credit("Recovery slot switch", "Ethan Yonker (TeamWin), Anay Wadhera, Cyber Knight and others"),
    Credit("LunarisAOSP", "Dolby"),
)

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    HubPage(title = stringResource(R.string.about_title), onBack = onBack) {
        item {
            SettingsCard(title = stringResource(R.string.about_this_build), icon = Icons.Rounded.PhoneAndroid) {
                InfoRow(stringResource(R.string.about_version), HubSettings.displayVersion(context))
                InfoRow(stringResource(R.string.about_device), HubSettings.device())
                InfoRow(stringResource(R.string.about_base), stringResource(R.string.about_base_value))
                InfoRow(stringResource(R.string.about_build), HubSettings.buildVersion(), mono = true)
            }
        }
        item {
            SettingsCard(title = stringResource(R.string.about_credits), icon = Icons.Rounded.Favorite) {
                Text(
                    stringResource(R.string.about_credits_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
                )
                CREDITS.forEach { credit ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f),
                    ) {
                        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Text(credit.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                credit.what,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
