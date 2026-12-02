/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.os.Build
import android.os.SystemProperties
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.zeroone.hub.R
import org.zeroone.hub.data.HubSettings
import org.zeroone.hub.ui.HubPage
import org.zeroone.support.expressive.ConnectedGroup
import org.zeroone.support.expressive.ConnectedNavRow
import org.zeroone.support.expressive.CookieShape
import org.zeroone.support.expressive.ExpressiveTone

private data class Credit(val name: String, val what: String)

// Projects & contributors whose work ZeroOne OS carries. Names are not translated.
private val CREDITS = listOf(
    Credit("LineageOS", "Base system, Settings, recovery, and build system"),
    Credit("AxionOS", "Cloax private space, App lock, and Dual apps"),
    Credit("LMODroid", "Freeform windows and lock screen clock styles"),
    Credit("Paranoid Android", "Paranoid Sense face unlock"),
    Credit("Kieron Quinn", "Smartspacer"),
    Credit("TheParasiteProject", "Columbus Quick Tap"),
    Credit("AOSP", "Android Open Source Project"),
    Credit("CodeLinaro (CLO)", "BoostFramework and QTI performance hooks"),
    Credit("DerpFest", "CLO framework port, PropImitationHooks, keybox attestation, and Updater base"),
    Credit("Infinity X", "Play Integrity alignment and Zero Launcher base"),
    Credit("PixelOS", "Pixel GMS"),
    Credit("LunarisAOSP", "Dolby Atmos integration"),
    Credit(
        "PropImitationHooks authors",
        "Adithya R, Jyotiraditya Panda, basamaryan, bheatleyyy, Abhay Singh Gill, aswin7469, " +
            "Simão Gomes Viana, Akash Srivastava, XiaoTong6666, uwu-gl, kenway214, tejas101k, " +
            "NurKeinNeid and others",
    ),
    Credit("Keystore2 keybox fallback", "XiaoTong6666, uwu-gl, WilliamSado, felix"),
    Credit("Recovery slot switch", "Ethan Yonker (TeamWin), Anay Wadhera, Cyber Knight and others"),
)

@Composable
fun AboutScreen(
    onOpenChangelog: () -> Unit = {},
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val version = SystemProperties.get("ro.zeroone.version").ifBlank { Build.VERSION.RELEASE }
    val logoShape = remember { CookieShape(lobes = 10, depth = 0.08f) }

    HubPage(title = "", onBack = onBack, showLargeTitle = false) {
        // 1. Centered ZeroOne OS Brand Emblem + Version
        item(key = "about_hero") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(logoShape)
                        .background(colors.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "01",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Black,
                        color = colors.onPrimary,
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "ZeroOne OS",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.hub_about_version_line, version, Build.VERSION.RELEASE),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }

        // 2. Release notes / Changelog
        item(key = "about_changelog") {
            ConnectedGroup(label = stringResource(R.string.about_changelog_section)) {
                ConnectedNavRow(
                    title = stringResource(R.string.changelog_title),
                    summary = stringResource(R.string.changelog_summary),
                    icon = Icons.Rounded.NewReleases,
                    tone = ExpressiveTone.AMBER,
                    index = 0,
                    count = 1,
                    onClick = onOpenChangelog,
                )
            }
        }

        // 3. Built on the work of — connected credits list
        item(key = "about_credits") {
            ConnectedGroup(label = stringResource(R.string.hub_about_built_on)) {
                CREDITS.forEachIndexed { index, credit ->
                    ConnectedNavRow(
                        title = credit.name,
                        summary = credit.what,
                        icon = Icons.Rounded.Favorite,
                        tone = ExpressiveTone.forIndex(index),
                        showTrailing = false,
                        index = index,
                        count = CREDITS.size,
                    )
                }
            }
        }

        // 3. This build details
        item(key = "about_build") {
            ConnectedGroup(label = stringResource(R.string.about_this_build)) {
                ConnectedNavRow(
                    title = stringResource(R.string.about_version),
                    summary = HubSettings.displayVersion(context),
                    icon = Icons.Rounded.Info,
                    tone = ExpressiveTone.PRIMARY,
                    showTrailing = false,
                    index = 0,
                    count = 4,
                )
                ConnectedNavRow(
                    title = stringResource(R.string.about_device),
                    summary = HubSettings.device(),
                    icon = Icons.Rounded.PhoneAndroid,
                    tone = ExpressiveTone.TEAL,
                    showTrailing = false,
                    index = 1,
                    count = 4,
                )
                ConnectedNavRow(
                    title = stringResource(R.string.about_base),
                    summary = stringResource(R.string.about_base_value),
                    icon = Icons.Rounded.Code,
                    tone = ExpressiveTone.TERTIARY,
                    showTrailing = false,
                    index = 2,
                    count = 4,
                )
                ConnectedNavRow(
                    title = stringResource(R.string.about_build),
                    summary = HubSettings.buildVersion(),
                    icon = Icons.Rounded.Build,
                    tone = ExpressiveTone.MINT,
                    monoSummary = true,
                    showTrailing = false,
                    index = 3,
                    count = 4,
                )
            }
        }
    }
}
