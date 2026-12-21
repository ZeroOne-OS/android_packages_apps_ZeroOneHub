/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.content.ContentResolver
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.util.Locale
import org.zeroone.hub.R
import org.zeroone.hub.ui.HubGlassChip
import org.zeroone.hub.ui.HubGroup
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.HubSereneSectionCard
import org.zeroone.hub.ui.HubSilkHeroCard
import org.zeroone.hub.ui.HubValueRow
import org.zeroone.hub.ui.InfoBannerCard
import org.zeroone.hub.ui.rememberHubSerenePalette
import org.zeroone.support.expressive.Haptic
import org.zeroone.support.expressive.rememberHaptic

internal const val KEY_NOTIF_COOLDOWN_SEC = "zeroone_notif_cooldown_sec"
internal const val KEY_NOTIF_MUTE_KEYWORDS = "zeroone_notif_mute_keywords"

private val COOLDOWN_OPTIONS = listOf(
    0 to R.string.state_off,
    5 to R.string.nfilter_cd_5s,
    15 to R.string.nfilter_cd_15s,
    30 to R.string.nfilter_cd_30s,
    60 to R.string.nfilter_cd_60s,
)

private val STARTER_PROMO_KEYWORDS = listOf(
    "promo", "flash sale", "voucher", "diskon", "cashback", "gratis ongkir",
)

private fun readKeywords(cr: ContentResolver): List<String> {
    val raw = runCatching { Settings.System.getString(cr, KEY_NOTIF_MUTE_KEYWORDS) }.getOrNull().orEmpty()
    if (raw.isBlank()) return emptyList()
    return raw.split("|").map { it.trim().lowercase(Locale.ROOT) }.filter { it.length >= 2 }.distinct()
}

private fun writeKeywords(cr: ContentResolver, list: List<String>) {
    val clean = list.map { it.trim().lowercase(Locale.ROOT).replace("|", "") }
        .filter { it.length >= 2 }.distinct()
    runCatching { Settings.System.putString(cr, KEY_NOTIF_MUTE_KEYWORDS, clean.joinToString("|")) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotificationFilterScreen(onOpenAppRules: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    val serene = rememberHubSerenePalette()

    var cooldownSec by remember {
        mutableIntStateOf(
            runCatching { Settings.System.getInt(cr, KEY_NOTIF_COOLDOWN_SEC, 0) }.getOrDefault(0),
        )
    }
    var keywords by remember { mutableStateOf(readKeywords(cr)) }
    var keywordInput by remember { mutableStateOf("") }

    DisposableEffect(cr) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                cooldownSec = runCatching {
                    Settings.System.getInt(cr, KEY_NOTIF_COOLDOWN_SEC, 0)
                }.getOrDefault(0)
                keywords = readKeywords(cr)
            }
        }
        runCatching {
            cr.registerContentObserver(Settings.System.getUriFor(KEY_NOTIF_COOLDOWN_SEC), false, observer)
            cr.registerContentObserver(Settings.System.getUriFor(KEY_NOTIF_MUTE_KEYWORDS), false, observer)
        }
        onDispose { cr.unregisterContentObserver(observer) }
    }

    val activeCdRes = COOLDOWN_OPTIONS.firstOrNull { it.first == cooldownSec }?.second ?: R.string.state_off

    HubPage(
        title = stringResource(R.string.nfilter_title),
        subtitle = stringResource(R.string.nfilter_subtitle),
        onBack = onBack,
        bottomContentPadding = 112.dp,
    ) {
        // 1. Hero
        item(key = "nf_hero") {
            HubSilkHeroCard(serene = serene) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HubGlassChip(serene = serene) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "${stringResource(R.string.nfilter_cd_short)}: ${stringResource(activeCdRes)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = serene.heroOnContent,
                        )
                    }
                    HubGlassChip(serene = serene) {
                        Text(
                            text = stringResource(R.string.nfilter_kw_chip, keywords.size),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = serene.heroOnContent,
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.nfilter_hero_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = serene.heroOnContent,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = stringResource(R.string.nfilter_hero_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = serene.heroOnContent.copy(alpha = 0.72f),
                )
            }
        }

        // 2. Cooldown Window Card
        item(key = "nf_cooldown") {
            HubSereneSectionCard(
                title = stringResource(R.string.nfilter_cd_title),
                icon = Icons.Rounded.Timer,
                serene = serene,
            ) {
                Text(
                    text = stringResource(R.string.nfilter_cd_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    COOLDOWN_OPTIONS.forEach { (sec, res) ->
                        val selected = cooldownSec == sec
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) colors.primary else colors.surfaceContainerHighest,
                            modifier = Modifier.clickable {
                                haptic(Haptic.CLICK)
                                cooldownSec = sec
                                runCatching { Settings.System.putInt(cr, KEY_NOTIF_COOLDOWN_SEC, sec) }
                            },
                        ) {
                            Text(
                                text = stringResource(res),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }
        }

        // 3. Promo Keyword Mute Card
        item(key = "nf_keywords") {
            HubSereneSectionCard(
                title = stringResource(R.string.nfilter_kw_title),
                icon = Icons.Rounded.NotificationsOff,
                serene = serene,
            ) {
                Text(
                    text = stringResource(R.string.nfilter_kw_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = keywordInput,
                        onValueChange = { keywordInput = it },
                        placeholder = { Text(stringResource(R.string.nfilter_kw_hint)) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f),
                    )
                    FilledTonalButton(
                        onClick = {
                            val token = keywordInput.trim().lowercase(Locale.ROOT).replace("|", "")
                            if (token.length >= 2) {
                                haptic(Haptic.CLICK)
                                val next = (keywords + token).distinct()
                                keywords = next
                                writeKeywords(cr, next)
                                keywordInput = ""
                            }
                        },
                        enabled = keywordInput.trim().length >= 2,
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Quick Starter Pack button
                val missingStarters = STARTER_PROMO_KEYWORDS.filter { it !in keywords }
                if (missingStarters.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.secondaryContainer,
                        onClick = {
                            haptic(Haptic.CLICK)
                            val next = (keywords + STARTER_PROMO_KEYWORDS).distinct()
                            keywords = next
                            writeKeywords(cr, next)
                        },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = colors.onSecondaryContainer,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = stringResource(R.string.nfilter_kw_starter),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSecondaryContainer,
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                if (keywords.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        keywords.forEach { kw ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = colors.primaryContainer,
                                onClick = {
                                    haptic(Haptic.CLICK)
                                    val next = keywords - kw
                                    keywords = next
                                    writeKeywords(cr, next)
                                },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = kw,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.onPrimaryContainer,
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = null,
                                        tint = colors.onPrimaryContainer,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Safety note
        item(key = "nf_safety") {
            InfoBannerCard(summary = stringResource(R.string.nfilter_safety_note))
        }

        if (cooldownSec > 0) {
            item(key = "nf_exempt") {
                HubGroup(title = null) {
                    HubValueRow(
                        title = stringResource(R.string.nfilter2_exempt),
                        summary = stringResource(R.string.nfilter2_exempt_sub),
                        icon = Icons.Rounded.NotificationsActive,
                        onClick = onOpenAppRules,
                    )
                }
            }
        }
    }
}
