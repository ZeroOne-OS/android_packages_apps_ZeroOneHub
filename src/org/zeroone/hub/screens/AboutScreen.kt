/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.os.Build
import android.os.SystemProperties
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.zeroone.hub.R
import org.zeroone.hub.data.HubSettings
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.HubSerenePalette
import org.zeroone.hub.ui.HubSereneSectionCard
import org.zeroone.hub.ui.HubSereneWellRow
import org.zeroone.hub.ui.HubSilkHeroCard
import org.zeroone.hub.ui.rememberHubSerenePalette

private data class Credit(val name: String, val what: String)

// Projects & contributors whose work ZeroOne OS carries. Names are not translated.
private val CREDITS: List<Credit>
    @Composable get() = listOf(
    Credit("LineageOS", stringResource(R.string.about_base_system_settings_recovery_and)),
    Credit("AxionOS", stringResource(R.string.about_cloax_private_space_app_lock)),
    Credit("LMODroid", stringResource(R.string.about_freeform_windows_and_lock_screen)),
    Credit("Paranoid Android", stringResource(R.string.about_paranoid_sense_face_unlock)),
    Credit("Kieron Quinn", "Smartspacer"),
    Credit("TheParasiteProject", "Columbus Quick Tap"),
    Credit("AOSP", "Android Open Source Project"),
    Credit("CodeLinaro (CLO)", stringResource(R.string.about_boostframework_and_qti_performance_hooks)),
    Credit("DerpFest", stringResource(R.string.about_clo_framework_port_propimitationhooks_keybox)),
    Credit("Infinity X", stringResource(R.string.about_play_integrity_alignment_and_zero)),
    Credit("PixelOS", "Pixel GMS"),
    Credit("LunarisAOSP", stringResource(R.string.about_dolby_atmos_integration)),
    Credit(
        stringResource(R.string.about_propimitationhooks_authors),
        "Adithya R, Jyotiraditya Panda, basamaryan, bheatleyyy, Abhay Singh Gill, aswin7469, " +
            "Simão Gomes Viana, Akash Srivastava, XiaoTong6666, uwu-gl, kenway214, tejas101k, " +
            "NurKeinNeid and others",
    ),
    Credit("Keystore2 keybox fallback", "XiaoTong6666, uwu-gl, WilliamSado, felix"),
    Credit("KernelSU-Next", stringResource(R.string.about_root)),
    Credit("Recovery slot switch", "Ethan Yonker (TeamWin), Anay Wadhera, Cyber Knight and others"),
)

@Composable
fun AboutScreen(
    onOpenChangelog: () -> Unit = {},
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val serene = rememberHubSerenePalette()
    val version = SystemProperties.get("ro.zeroone.version").ifBlank { Build.VERSION.RELEASE }
    val maintainer = SystemProperties.get("ro.zeroone.maintainer", "").trim()
    val middleStatValue = maintainer.ifBlank { Build.VERSION.RELEASE }
    val middleStatLabel = if (maintainer.isNotBlank()) stringResource(R.string.about_maintainer) else "Android"

    HubPage(title = "", onBack = onBack, showLargeTitle = false) {
        // 1. Serene Silk-Wave '0ne' Wordmark Hero + 3 Frosted Glass Stat Tiles
        item(key = "about_hero") {
            HubSilkHeroCard(serene = serene) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_zeroone_mark),
                            contentDescription = "0",
                            tint = colors.primary,
                            modifier = Modifier.size(40.dp),
                        )
                        Text(
                            text = "ne",
                            fontSize = 36.sp,
                            lineHeight = 36.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-1.4).sp,
                            color = serene.heroOnContent,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "ZeroOne OS $version",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = serene.heroOnContent,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = stringResource(R.string.hub_about_version_line, version, Build.VERSION.RELEASE),
                        style = MaterialTheme.typography.bodySmall,
                        color = serene.heroOnContent.copy(alpha = 0.72f),
                    )
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AboutHeroStat(
                        value = Build.DEVICE,
                        label = stringResource(R.string.about_device),
                        serene = serene,
                        modifier = Modifier.weight(1f),
                    )
                    AboutHeroStat(
                        value = middleStatValue,
                        label = middleStatLabel,
                        serene = serene,
                        modifier = Modifier.weight(1f),
                    )
                    AboutHeroStat(
                        value = stringResource(R.string.about_base_value),
                        label = stringResource(R.string.about_base),
                        serene = serene,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // 2. Release notes / Changelog
        item(key = "about_changelog") {
            HubSereneSectionCard(
                title = stringResource(R.string.about_changelog_section),
                icon = Icons.Rounded.NewReleases,
                serene = serene,
            ) {
                HubSereneWellRow(
                    title = stringResource(R.string.changelog_title),
                    summary = stringResource(R.string.changelog_summary),
                    icon = null,
                    serene = serene,
                    onClick = onOpenChangelog,
                )
            }
        }

        // 3. This build details
        item(key = "about_build") {
            HubSereneSectionCard(
                title = stringResource(R.string.about_this_build),
                icon = Icons.Rounded.Code,
                serene = serene,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    HubSereneWellRow(
                        title = stringResource(R.string.about_version),
                        summary = HubSettings.displayVersion(context),
                        icon = null,
                        serene = serene,
                    )
                    HubSereneWellRow(
                        title = stringResource(R.string.about_device),
                        summary = HubSettings.device(),
                        icon = null,
                        serene = serene,
                    )
                    HubSereneWellRow(
                        title = stringResource(R.string.about_base),
                        summary = stringResource(R.string.about_base_value),
                        icon = null,
                        serene = serene,
                    )
                    HubSereneWellRow(
                        title = stringResource(R.string.about_build),
                        summary = HubSettings.buildVersion(),
                        icon = null,
                        monoSummary = true,
                        serene = serene,
                    )
                }
            }
        }

        // 4. Built on the work of — clean monotone borderless credits
        item(key = "about_credits") {
            HubSereneSectionCard(
                title = stringResource(R.string.hub_about_built_on),
                icon = Icons.Rounded.Favorite,
                badge = CREDITS.size.toString(),
                serene = serene,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    CREDITS.forEach { credit ->
                        HubSereneWellRow(
                            title = credit.name,
                            summary = credit.what,
                            icon = null,
                            serene = serene,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutHeroStat(
    value: String,
    label: String,
    serene: HubSerenePalette,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = serene.heroPillBg,
        contentColor = serene.heroOnContent,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = serene.heroOnContent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = serene.heroOnContent.copy(alpha = 0.68f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
