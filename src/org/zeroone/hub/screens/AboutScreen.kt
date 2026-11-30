/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.zeroone.hub.R
import org.zeroone.hub.data.HubSettings
import org.zeroone.hub.ui.HintText
import org.zeroone.hub.ui.HubCard
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.InfoRow
import org.zeroone.hub.ui.SectionLabel

private data class Credit(val name: String, val what: String)

// Projects whose work ZeroOne OS carries, with what comes from them. Names are not translated.
private val CREDITS = listOf(
    Credit("LineageOS", "The base: frameworks, apps, recovery, build system"),
    Credit("AOSP", "Android Open Source Project"),
    Credit("CodeLinaro (CLO)", "BoostFramework and the QTI performance hooks"),
    Credit("DerpFest", "The CLO framework port, PropImitationHooks and keybox attestation " +
        "work, the Updater redesign base and other features"),
    Credit("Infinity X", "Play Integrity alignment with native property and KeyMint checks; " +
        "the base of Zero Launcher"),
    Credit("PixelOS", "Pixel GMS"),
    Credit("PropImitationHooks authors", "Adithya R, Jyotiraditya Panda, basamaryan, " +
        "bheatleyyy, Abhay Singh Gill, aswin7469, Simão Gomes Viana, Akash Srivastava, " +
        "XiaoTong6666, uwu-gl, kenway214, tejas101k, NurKeinNeid and others"),
    Credit("Keystore2 keybox fallback", "XiaoTong6666, uwu-gl, WilliamSado, felix"),
    Credit("LunarisAOSP", "Dolby"),
)

@Composable
fun AboutScreen(onBack: () -> Unit) {
    HubPage(title = stringResource(R.string.about_title), onBack = onBack) {
        item {
            HubCard {
                InfoRow(stringResource(R.string.about_version), HubSettings.displayVersion(LocalContext.current))
                InfoRow(stringResource(R.string.about_build), HubSettings.buildVersion())
                InfoRow(stringResource(R.string.about_device), HubSettings.device())
                InfoRow(stringResource(R.string.about_base), stringResource(R.string.about_base_value))
            }
        }
        item { SectionLabel(stringResource(R.string.about_credits)) }
        item { HintText(stringResource(R.string.about_credits_intro)) }
        item {
            HubCard {
                CREDITS.forEach { credit ->
                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                        Text(credit.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            credit.what,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
