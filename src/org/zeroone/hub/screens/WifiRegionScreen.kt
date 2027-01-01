/*
 * SPDX-FileCopyrightText: 2027 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.zeroone.hub.R
import org.zeroone.hub.data.WifiRegion
import org.zeroone.hub.ui.HubGlassChip
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.HubSereneSectionCard
import org.zeroone.hub.ui.HubSilkHeroCard
import org.zeroone.hub.ui.InfoBannerCard
import org.zeroone.hub.ui.rememberHubSerenePalette
import org.zeroone.support.expressive.FieldText
import org.zeroone.support.expressive.FieldTitle
import org.zeroone.support.expressive.Haptic
import org.zeroone.support.expressive.rememberHaptic

private data class WifiRegionPreset(
    val code: String?,
    @StringRes val titleRes: Int,
    @StringRes val summaryRes: Int,
)

private val WIFI_REGION_PRESETS = listOf(
    WifiRegionPreset(null, R.string.wifi_reg_auto_title, R.string.wifi_reg_auto_summary),
    WifiRegionPreset("US", R.string.wifi_reg_us_title, R.string.wifi_reg_us_summary),
    WifiRegionPreset("SG", R.string.wifi_reg_sg_title, R.string.wifi_reg_sg_summary),
    WifiRegionPreset("MY", R.string.wifi_reg_my_title, R.string.wifi_reg_my_summary),
    WifiRegionPreset("ID", R.string.wifi_reg_id_title, R.string.wifi_reg_id_summary),
    WifiRegionPreset("DE", R.string.wifi_reg_de_title, R.string.wifi_reg_de_summary),
    WifiRegionPreset("GB", R.string.wifi_reg_gb_title, R.string.wifi_reg_gb_summary),
    WifiRegionPreset("JP", R.string.wifi_reg_jp_title, R.string.wifi_reg_jp_summary),
    WifiRegionPreset("AU", R.string.wifi_reg_au_title, R.string.wifi_reg_au_summary),
)

@Composable
fun WifiRegionScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    val serene = rememberHubSerenePalette()
    val scope = rememberCoroutineScope()

    var savedCode by remember { mutableStateOf(WifiRegion.readSaved(context)) }
    var activeCode by remember { mutableStateOf(WifiRegion.readActive(context)) }
    var customInput by remember {
        mutableStateOf(
            savedCode?.takeIf { c -> WIFI_REGION_PRESETS.none { it.code == c } }.orEmpty(),
        )
    }
    var restarting by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    LifecycleResumeEffect(Unit) {
        savedCode = WifiRegion.readSaved(context)
        activeCode = WifiRegion.readActive(context)
        onPauseOrDispose { }
    }

    fun applyRegion(code: String?) {
        haptic(Haptic.CLICK)
        scope.launch {
            val ok = withContext(Dispatchers.IO) { WifiRegion.apply(context, code) }
            savedCode = WifiRegion.readSaved(context)
            // WifiCountryCode applies asynchronously on WifiService's handler thread.
            delay(250L)
            activeCode = WifiRegion.readActive(context)
            statusMessage = if (ok) {
                true to if (code == null) {
                    context.getString(R.string.wifi_reg_status_auto)
                } else {
                    context.getString(R.string.wifi_reg_status_applied, code)
                }
            } else {
                false to context.getString(R.string.wifi_reg_status_failed)
            }
        }
    }

    val normalizedCustom = WifiRegion.normalize(customInput)

    HubPage(
        title = stringResource(R.string.wifi_reg_title),
        onBack = onBack,
        hero = {
            HubSilkHeroCard(serene = serene) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HubGlassChip(serene = serene) {
                        Icon(
                            imageVector = Icons.Rounded.Wifi,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = stringResource(
                                R.string.wifi_reg_active_chip,
                                activeCode ?: stringResource(R.string.wifi_reg_unknown),
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = serene.heroOnContent,
                        )
                    }
                    HubGlassChip(serene = serene) {
                        Text(
                            text = savedCode?.let {
                                stringResource(R.string.wifi_reg_mode_override, it)
                            } ?: stringResource(R.string.wifi_reg_mode_auto),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = serene.heroOnContent,
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                FieldTitle(stringResource(R.string.wifi_reg_hero_title))
                Spacer(Modifier.height(8.dp))
                FieldText(stringResource(R.string.wifi_reg_hero_subtitle))
            }
        },
        bottomContentPadding = 112.dp,
    ) {
        statusMessage?.let { (isOk, msg) ->
            item(key = "wifi_reg_status") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isOk) colors.primaryContainer else colors.errorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = if (isOk) Icons.Rounded.CheckCircle else Icons.Rounded.Info,
                            contentDescription = null,
                            tint = if (isOk) colors.primary else colors.error,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = if (isOk) colors.onPrimaryContainer else colors.onErrorContainer,
                        )
                    }
                }
            }
        }

        item(key = "wifi_reg_presets") {
            HubSereneSectionCard(
                title = stringResource(R.string.wifi_reg_presets_title),
                icon = Icons.Rounded.Wifi,
                serene = serene,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    WIFI_REGION_PRESETS.forEach { preset ->
                        val selected = savedCode == preset.code
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) serene.well else Color.Transparent,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) {
                                    colors.primary.copy(alpha = 0.45f)
                                } else {
                                    colors.outlineVariant.copy(alpha = 0.35f)
                                },
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (preset.code == null || WIFI_REGION_PRESETS.any { it.code == preset.code }) {
                                        customInput = ""
                                    }
                                    applyRegion(preset.code)
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(preset.titleRes),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.onSurface,
                                    )
                                    Text(
                                        text = stringResource(preset.summaryRes),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                RadioButton(
                                    selected = selected,
                                    onClick = {
                                        customInput = ""
                                        applyRegion(preset.code)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "wifi_reg_custom") {
            HubSereneSectionCard(
                title = stringResource(R.string.wifi_reg_custom_title),
                icon = Icons.Rounded.Tune,
                serene = serene,
            ) {
                Text(
                    text = stringResource(R.string.wifi_reg_custom_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = customInput,
                        onValueChange = { raw ->
                            customInput = raw.filter { it.isLetter() }.take(2).uppercase(Locale.US)
                        },
                        label = { Text(stringResource(R.string.wifi_reg_custom_label)) },
                        placeholder = { Text("US") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = { normalizedCustom?.let(::applyRegion) },
                        enabled = normalizedCustom != null && normalizedCustom != savedCode,
                    ) {
                        Text(stringResource(R.string.wifi_reg_custom_apply))
                    }
                }
            }
        }

        item(key = "wifi_reg_restart") {
            HubSereneSectionCard(
                title = stringResource(R.string.wifi_reg_restart_title),
                icon = Icons.Rounded.Refresh,
                serene = serene,
            ) {
                Text(
                    text = stringResource(R.string.wifi_reg_restart_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                FilledTonalButton(
                    onClick = {
                        haptic(Haptic.CLICK)
                        restarting = true
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) { WifiRegion.restartWifi(context) }
                            delay(900L)
                            activeCode = WifiRegion.readActive(context)
                            restarting = false
                            statusMessage = if (ok) {
                                true to context.getString(R.string.wifi_reg_status_restarted)
                            } else {
                                false to context.getString(R.string.wifi_reg_status_failed)
                            }
                        }
                    },
                    enabled = !restarting,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(
                        text = stringResource(
                            if (restarting) R.string.wifi_reg_restarting else R.string.wifi_reg_restart_button,
                        ),
                    )
                }
            }
        }

        item(key = "wifi_reg_note") {
            InfoBannerCard(summary = stringResource(R.string.wifi_reg_note))
        }
    }
}
