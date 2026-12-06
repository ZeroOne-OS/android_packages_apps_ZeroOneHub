/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.content.Intent
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import org.zeroone.hub.R
import org.zeroone.hub.ui.ChoiceItem
import org.zeroone.hub.ui.ChoiceList
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.NavRow
import org.zeroone.hub.ui.Pill
import org.zeroone.hub.ui.SettingSwitch
import org.zeroone.hub.ui.SettingsCard

private const val DEFAULT_THRESHOLD_KB = 1
private const val MAX_CUSTOM_THRESHOLD_KB = 200

@Composable
fun NetworkSpeedScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val showKey = Settings.Secure.STATUS_BAR_SHOW_NETWORK_SPEED
    val thresholdKey = Settings.Secure.STATUS_BAR_NETWORK_SPEED_THRESHOLD

    var enabled by remember(cr) {
        mutableStateOf(Settings.Secure.getInt(cr, showKey, 1) != 0)
    }
    var thresholdKb by remember(cr) {
        mutableIntStateOf(
            Settings.Secure.getInt(cr, thresholdKey, DEFAULT_THRESHOLD_KB).coerceAtLeast(0),
        )
    }

    DisposableEffect(cr) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                enabled = Settings.Secure.getInt(cr, showKey, 1) != 0
                thresholdKb = Settings.Secure.getInt(cr, thresholdKey, DEFAULT_THRESHOLD_KB)
                    .coerceAtLeast(0)
            }
        }
        cr.registerContentObserver(Settings.Secure.getUriFor(showKey), false, observer)
        cr.registerContentObserver(Settings.Secure.getUriFor(thresholdKey), false, observer)
        onDispose { cr.unregisterContentObserver(observer) }
    }

    val statusBarIntent = remember {
        Intent("com.android.systemui.action.STATUS_BAR_TUNER")
            .setPackage("com.android.systemui")
    }
    val hasStatusBarTuner = remember(context) {
        context.packageManager.resolveActivity(statusBarIntent, 0) != null
    }

    val presets = listOf(
        ChoiceItem(
            value = 0,
            title = stringResource(R.string.net_speed_threshold_always_title),
            summary = stringResource(R.string.net_speed_threshold_always_summary),
            icon = Icons.Rounded.Visibility,
        ),
        ChoiceItem(
            value = 1,
            title = stringResource(R.string.net_speed_threshold_1_title),
            summary = stringResource(R.string.net_speed_threshold_1_summary),
            icon = Icons.Rounded.Speed,
        ),
        ChoiceItem(
            value = 5,
            title = stringResource(R.string.net_speed_threshold_5_title),
            summary = stringResource(R.string.net_speed_threshold_5_summary),
            icon = Icons.Rounded.NetworkCheck,
        ),
        ChoiceItem(
            value = 10,
            title = stringResource(R.string.net_speed_threshold_10_title),
            summary = stringResource(R.string.net_speed_threshold_10_summary),
            icon = Icons.Rounded.NetworkCheck,
        ),
        ChoiceItem(
            value = 50,
            title = stringResource(R.string.net_speed_threshold_50_title),
            summary = stringResource(R.string.net_speed_threshold_50_summary),
            icon = Icons.Rounded.Bolt,
        ),
        ChoiceItem(
            value = 100,
            title = stringResource(R.string.net_speed_threshold_100_title),
            summary = stringResource(R.string.net_speed_threshold_100_summary),
            icon = Icons.Rounded.Bolt,
        ),
    )

    val writeThreshold: (Int) -> Unit = { next ->
        val clamped = next.coerceAtLeast(0)
        thresholdKb = clamped
        runCatching { Settings.Secure.putInt(cr, thresholdKey, clamped) }
    }

    HubPage(
        title = stringResource(R.string.net_speed_title),
        subtitle = stringResource(R.string.net_speed_subtitle),
        onBack = onBack,
    ) {
        item(key = "net_speed_preview") {
            NetworkSpeedPreviewCard(
                enabled = enabled,
                thresholdKb = thresholdKb,
            )
        }

        item(key = "net_speed_toggle") {
            SettingsCard(
                title = stringResource(R.string.net_speed_section_display),
                icon = Icons.Rounded.Speed,
            ) {
                SettingSwitch(
                    title = stringResource(R.string.net_speed_enable_title),
                    subtitle = stringResource(R.string.net_speed_enable_summary),
                    checked = enabled,
                    icon = Icons.Rounded.NetworkCheck,
                    onCheckedChange = { next ->
                        enabled = next
                        runCatching { Settings.Secure.putInt(cr, showKey, if (next) 1 else 0) }
                    },
                )
            }
        }

        item(key = "net_speed_threshold") {
            val badgeText = if (thresholdKb == 0) {
                stringResource(R.string.net_speed_badge_always)
            } else {
                stringResource(R.string.net_speed_badge_kb, thresholdKb)
            }
            SettingsCard(
                title = stringResource(R.string.net_speed_section_threshold),
                icon = Icons.Rounded.Tune,
                trailing = { Pill(text = badgeText) },
            ) {
                ChoiceList(
                    choices = presets,
                    selected = thresholdKb,
                    enabled = { enabled },
                    onSelect = writeThreshold,
                )
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.net_speed_custom_slider_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.net_speed_custom_slider_summary),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Slider(
                            value = thresholdKb.coerceIn(0, MAX_CUSTOM_THRESHOLD_KB).toFloat(),
                            onValueChange = { raw -> writeThreshold(raw.roundToInt()) },
                            valueRange = 0f..MAX_CUSTOM_THRESHOLD_KB.toFloat(),
                            enabled = enabled,
                        )
                    }
                }
            }
        }

        if (hasStatusBarTuner) {
            item(key = "net_speed_tuner_link") {
                SettingsCard(title = null) {
                    NavRow(
                        icon = Icons.Rounded.SignalCellularAlt,
                        title = stringResource(R.string.net_speed_open_tuner_title),
                        summary = stringResource(R.string.net_speed_open_tuner_summary),
                        onClick = { runCatching { context.startActivity(statusBarIntent) } },
                    )
                }
            }
        }
    }
}

@Composable
private fun NetworkSpeedPreviewCard(
    enabled: Boolean,
    thresholdKb: Int,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = colors.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.net_speed_preview_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold,
                )
                Pill(
                    text = when {
                        !enabled -> stringResource(R.string.net_speed_state_off)
                        thresholdKb == 0 -> stringResource(R.string.net_speed_badge_always)
                        else -> stringResource(R.string.net_speed_state_auto, thresholdKb)
                    },
                    container = if (enabled) colors.primaryContainer else colors.surfaceContainerHighest,
                    content = if (enabled) colors.onPrimaryContainer else colors.onSurfaceVariant,
                )
            }

            // Simulated status bar capsule
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "18.29",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AnimatedVisibility(
                            visible = enabled,
                            enter = fadeIn(),
                            exit = fadeOut(),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Text(
                                    text = if (thresholdKb == 0) "0.00" else "1.48",
                                    fontSize = 9.sp,
                                    lineHeight = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    color = colors.primary,
                                )
                                Text(
                                    text = if (thresholdKb == 0) "KB/s" else "MB/s",
                                    fontSize = 7.sp,
                                    lineHeight = 7.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = FontFamily.Monospace,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.Rounded.Wifi,
                            contentDescription = null,
                            tint = colors.onSurface,
                            modifier = Modifier.size(16.dp),
                        )
                        Icon(
                            imageVector = Icons.Rounded.SignalCellularAlt,
                            contentDescription = null,
                            tint = colors.onSurface,
                            modifier = Modifier.size(16.dp),
                        )
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.onSurface.copy(alpha = 0.14f))
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "84",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}
