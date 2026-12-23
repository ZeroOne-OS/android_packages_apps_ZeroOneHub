/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemProperties
import android.provider.Settings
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockPerson
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NetworkCell
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneIphone
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Rule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.SwipeLeft
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.ViewSidebar
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.zeroone.hub.R
import org.zeroone.hub.data.AdBlock
import org.zeroone.hub.data.HubSettings
import org.zeroone.hub.data.IconPackController
import org.zeroone.hub.data.Integrity
import org.zeroone.hub.data.KEY_FREEZE_PACKAGES
import org.zeroone.hub.data.RootSwitch
import org.zeroone.hub.data.readSysInt
import org.zeroone.hub.data.readSysString
import org.zeroone.hub.data.writeSysInt
import org.zeroone.hub.ui.HubGlassChip
import org.zeroone.hub.ui.HubGroup
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.HubSegmented
import org.zeroone.hub.ui.HubSereneSectionCard
import org.zeroone.hub.ui.HubSereneSplitSwitchRow
import org.zeroone.hub.ui.HubSereneWellRow
import org.zeroone.hub.ui.HubSilkHeroCard
import org.zeroone.hub.ui.HubTopBarCircleButton
import org.zeroone.hub.ui.HubValueRow
import org.zeroone.hub.ui.rememberHubSerenePalette
import org.zeroone.support.expressive.Haptic
import org.zeroone.support.expressive.rememberHaptic

private const val KEY_HOME_LAYOUT_SYS = "zeroone_settings_home_layout"

@Composable
fun InterfaceCategoryScreen(
    onOpen: (String) -> Unit,
    onSearch: () -> Unit,
    onBack: (() -> Unit)?,
) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = rememberHaptic()
    val serene = rememberHubSerenePalette()

    var resumeTick by remember { mutableIntStateOf(0) }
    var netSpeedEnabled by remember {
        mutableStateOf(
            runCatching {
                Settings.Secure.getInt(cr, Settings.Secure.STATUS_BAR_SHOW_NETWORK_SPEED, 1) != 0
            }.getOrDefault(false),
        )
    }

    DisposableEffect(lifecycleOwner, cr) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                netSpeedEnabled = runCatching {
                    Settings.Secure.getInt(cr, Settings.Secure.STATUS_BAR_SHOW_NETWORK_SPEED, 1) != 0
                }.getOrDefault(false)
                resumeTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val qsPreset = remember(resumeTick) {
        runCatching { Settings.Secure.getInt(cr, KEY_QS_CC_STYLE, 0) }.getOrDefault(0)
    }
    val qsLabel = stringResource(zeroOneCcPresetTitleRes(qsPreset))
    val backArrowStyleId = remember(resumeTick) {
        runCatching { Settings.Secure.getInt(cr, KEY_BACK_ARROW_STYLE, 0) }.getOrDefault(0)
    }
    val activeBackArrowLabel = stringResource(backArrowStyleTitleRes(backArrowStyleId))
    val recentsStyleId = remember(resumeTick) {
        runCatching { Settings.System.getInt(cr, KEY_RECENTS_CORNER_STYLE, 0) }.getOrDefault(0)
    }
    val activeRecentsStyleLabel = stringResource(recentsCornerStyleTitleRes(recentsStyleId))
    val activeIconPackLabel = remember(context, resumeTick) {
        IconPackController(context).activePackLabel()
    }
    val settingsLayoutMode = remember(resumeTick) {
        runCatching { Settings.System.getInt(cr, KEY_HOME_LAYOUT_SYS, 0) }.getOrDefault(0)
    }
    val settingsLayoutLabel = stringResource(
        when (settingsLayoutMode) {
            1 -> R.string.settings_layout_compact
            2 -> R.string.settings_layout_list
            else -> R.string.settings_layout_bento
        },
    )

    val statusBarIntent = remember(context) {
        Intent("com.android.settings.action.STATUS_BAR_TUNER").setPackage("com.android.systemui")
    }
    val hasStatusBarTuner = remember(context, statusBarIntent) {
        statusBarIntent.resolveActivity(context.packageManager) != null
    }

    HubPage(
        title = stringResource(R.string.home_section_interface),
        subtitle = stringResource(R.string.hub_cat_interface_summary),
        onBack = onBack,
        bottomContentPadding = 112.dp,
        actions = {
            HubTopBarCircleButton(
                icon = Icons.Rounded.Search,
                contentDescription = stringResource(R.string.search_title),
                onClick = {
                    haptic(Haptic.CLICK)
                    onSearch()
                },
            )
        },
    ) {
        // Serene Silk-Wave summary hero
        item(key = "cat_interface_hero") {
            HubSilkHeroCard(serene = serene) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HubGlassChip(serene = serene) {
                        Text(
                            text = qsLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = serene.heroOnContent,
                        )
                    }
                    HubGlassChip(serene = serene) {
                        Text(
                            text = settingsLayoutLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = serene.heroOnContent,
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.hub_look_hero_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = serene.heroOnContent,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = stringResource(R.string.hub_look_hero_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = serene.heroOnContent.copy(alpha = 0.72f),
                )
            }
        }

        // Group 1: SCREENS
        item(key = "cat_interface_screens") {
            HubSereneSectionCard(
                title = stringResource(R.string.hub_interface_sec_screens),
                icon = Icons.Rounded.AutoAwesome,
                serene = serene,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    HubSereneWellRow(
                        title = stringResource(R.string.lock_studio_title),
                        summary = stringResource(R.string.lock_studio_home_summary),
                        icon = Icons.Rounded.AutoAwesome,
                        serene = serene,
                        onClick = { onOpen(Routes.LOCK_STUDIO) },
                    )
                    HubSereneWellRow(
                        title = stringResource(R.string.home_lockscreen_title),
                        summary = stringResource(R.string.home_lockscreen_summary),
                        icon = Icons.Rounded.Lock,
                        serene = serene,
                        onClick = { onOpen(Routes.feature("lockscreen")) },
                    )
                    HubSereneWellRow(
                        title = stringResource(R.string.home_notifications_title),
                        summary = stringResource(R.string.home_notifications_summary),
                        icon = Icons.Rounded.NotificationsActive,
                        serene = serene,
                        onClick = { onOpen(Routes.feature("notifications")) },
                    )
                    HubSereneWellRow(
                        title = stringResource(R.string.nfilter_title),
                        summary = stringResource(R.string.nfilter_home_summary),
                        icon = Icons.Rounded.NotificationsOff,
                        serene = serene,
                        onClick = { onOpen(Routes.NOTIFICATION_FILTER) },
                    )
                    HubSereneWellRow(
                        title = stringResource(R.string.vol_style_title),
                        summary = stringResource(R.string.vol_style_summary),
                        icon = Icons.Rounded.VolumeUp,
                        serene = serene,
                        onClick = { onOpen(Routes.VOLUME_PANEL_STYLE) },
                    )
                    HubSereneWellRow(
                        title = stringResource(R.string.back_arrow_title),
                        summary = stringResource(R.string.back_arrow_home_summary),
                        icon = Icons.Rounded.SwipeLeft,
                        trailingValue = activeBackArrowLabel,
                        serene = serene,
                        onClick = { onOpen(Routes.BACK_ARROW_STYLE) },
                    )
                    HubSereneWellRow(
                        title = stringResource(R.string.recents_style_title),
                        summary = stringResource(R.string.recents_style_home_summary),
                        icon = Icons.Rounded.ViewCarousel,
                        trailingValue = activeRecentsStyleLabel,
                        serene = serene,
                        onClick = { onOpen(Routes.RECENTS_STYLE) },
                    )
                    HubSereneWellRow(
                        title = stringResource(R.string.disp2_title),
                        summary = stringResource(R.string.daod_home_summary),
                        icon = Icons.Rounded.NightlightRound,
                        serene = serene,
                        onClick = { onOpen(Routes.DISPLAY_AOD_STUDIO) },
                    )
                }
            }
        }

        // Group 2: STYLE
        item(key = "cat_interface_style") {
            HubSereneSectionCard(
                title = stringResource(R.string.hub_interface_sec_style),
                icon = Icons.Rounded.Palette,
                serene = serene,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    HubSereneWellRow(
                        title = stringResource(R.string.home_theme_colors_title),
                        summary = stringResource(R.string.home_theme_colors_summary),
                        icon = Icons.Rounded.Palette,
                        serene = serene,
                        onClick = { onOpen(Routes.MONET) },
                    )
                    HubSereneWellRow(
                        title = stringResource(R.string.icon_packs_title),
                        summary = stringResource(R.string.icon_packs_home_summary),
                        icon = Icons.Rounded.GridView,
                        trailingValue = activeIconPackLabel,
                        serene = serene,
                        onClick = { onOpen(Routes.ICON_PACKS) },
                    )
                    HubSereneWellRow(
                        title = stringResource(R.string.fonts_title),
                        summary = stringResource(R.string.fonts_summary),
                        icon = Icons.Rounded.FontDownload,
                        serene = serene,
                        onClick = { onOpen(Routes.FONTS) },
                    )
                    HubSereneWellRow(
                        title = stringResource(R.string.settings_style_title),
                        summary = stringResource(R.string.settings_style_summary),
                        icon = Icons.Rounded.Style,
                        trailingValue = settingsLayoutLabel,
                        serene = serene,
                        onClick = { onOpen(Routes.SETTINGS_STYLE) },
                    )
                }
            }
        }

        // Group 3: STATUS BAR (Network speed split-action row + Status bar tuner)
        item(key = "cat_interface_statusbar") {
            HubSereneSectionCard(
                title = stringResource(R.string.hub_interface_sec_statusbar),
                icon = Icons.Rounded.Speed,
                serene = serene,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    HubSereneSplitSwitchRow(
                        title = stringResource(R.string.net_speed_title),
                        summary = stringResource(R.string.net_speed_home_summary),
                        icon = Icons.Rounded.Speed,
                        checked = netSpeedEnabled,
                        serene = serene,
                        onCheckedChange = { next ->
                            netSpeedEnabled = next
                            runCatching {
                                Settings.Secure.putInt(
                                    cr,
                                    Settings.Secure.STATUS_BAR_SHOW_NETWORK_SPEED,
                                    if (next) 1 else 0,
                                )
                            }
                        },
                        onOpenDetails = { onOpen(Routes.NETWORK_SPEED) },
                    )
                    HubSereneWellRow(
                        title = stringResource(R.string.bat2_title),
                        summary = stringResource(R.string.bat_studio_home_summary),
                        icon = Icons.Rounded.BatteryChargingFull,
                        serene = serene,
                        onClick = { onOpen(Routes.BATTERY_ICON_STYLE) },
                    )
                    if (hasStatusBarTuner) {
                        HubSereneWellRow(
                            title = stringResource(R.string.home_status_bar_title),
                            summary = stringResource(R.string.home_status_bar_summary),
                            icon = Icons.Rounded.SignalCellularAlt,
                            serene = serene,
                            onClick = { runCatching { context.startActivity(statusBarIntent) } },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PrivacyCategoryScreen(
    onOpen: (String) -> Unit,
    onSearch: () -> Unit,
    onBack: (() -> Unit)?,
) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = rememberHaptic()
    val serene = rememberHubSerenePalette()
    var resumeTick by remember { mutableIntStateOf(0) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) resumeTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val sidebarIntent = remember(context) {
        Intent().setComponent(
            ComponentName(
                "com.libremobileos.sidebar",
                "com.libremobileos.sidebar.ui.sidebar.SidebarSettingsActivity",
            ),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).takeIf {
            it.resolveActivity(context.packageManager) != null
        }
    }
    val cloaxIntent = remember(context) {
        runCatching {
            context.packageManager.getLaunchIntentForPackage("com.android.axion.sandbox")
                ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }.getOrNull()
    }
    val adBlockLabel = stringResource(
        if (remember(resumeTick) { AdBlock.current(context).on }) R.string.state_on else R.string.state_off,
    )
    val hasRevanced = remember { HubSettings.revancedInstalled() }
    val revancedLabel = stringResource(
        if (remember(resumeTick) { HubSettings.revancedEnabled() }) R.string.state_on else R.string.state_off,
    )
    val integrityActive = remember(resumeTick) {
        HubSettings.propSwitch(HubSettings.PROP_PI_SPOOF) && Integrity.storedKeybox(cr) != null
    }

    HubPage(
        title = stringResource(R.string.home_section_privacy_apps),
        subtitle = stringResource(R.string.hub_cat_privacy_summary),
        onBack = onBack,
        bottomContentPadding = 112.dp,
        actions = {
            HubTopBarCircleButton(
                icon = Icons.Rounded.Search,
                contentDescription = stringResource(R.string.search_title),
                onClick = {
                    haptic(Haptic.CLICK)
                    onSearch()
                },
            )
        },
    ) {
        item(key = "cat_privacy_hero") {
            HubSilkHeroCard(serene = serene) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HubGlassChip(serene = serene) {
                        if (integrityActive) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(serene.okDot),
                            )
                        }
                        Text(
                            text = if (integrityActive) {
                                "${stringResource(R.string.integrity_title)} · ${stringResource(R.string.hub_integrity_active)}"
                            } else {
                                stringResource(R.string.integrity_title)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = serene.heroOnContent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (cloaxIntent != null) {
                        HubGlassChip(serene = serene) {
                            Text(
                                text = "Cloax",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = serene.heroOnContent,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.hub_privacy_hero_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = serene.heroOnContent,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = stringResource(R.string.hub_privacy_hero_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = serene.heroOnContent.copy(alpha = 0.72f),
                )
            }
        }

        item(key = "cat_privacy_security") {
            HubSereneSectionCard(
                title = stringResource(R.string.hub_privacy_sec_privacy),
                icon = Icons.Rounded.Lock,
                serene = serene,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    if (cloaxIntent != null) {
                        HubSereneWellRow(
                            title = stringResource(R.string.cloax_title),
                            summary = stringResource(R.string.cloax_summary),
                            icon = Icons.Rounded.LockPerson,
                            serene = serene,
                            onClick = { runCatching { context.startActivity(cloaxIntent) } },
                        )
                    }
                    HubSereneWellRow(
                        title = stringResource(R.string.ab_title),
                        summary = stringResource(R.string.ab_home_summary),
                        icon = Icons.Rounded.Shield,
                        trailingValue = adBlockLabel,
                        serene = serene,
                        onClick = { onOpen(Routes.AD_BLOCK) },
                    )
                    HubSereneWellRow(
                        title = stringResource(R.string.app_spoof_title),
                        summary = stringResource(R.string.app_spoof_summary),
                        icon = Icons.Rounded.Memory,
                        serene = serene,
                        onClick = { onOpen(Routes.APP_SPOOF) },
                    )
                    HubSereneWellRow(
                        title = stringResource(R.string.clip2_title),
                        summary = stringResource(R.string.clip_guard_home_summary),
                        icon = Icons.Rounded.ContentCopy,
                        serene = serene,
                        onClick = { onOpen(Routes.CLIPBOARD_GUARD) },
                    )
                    HubSereneWellRow(
                        title = stringResource(R.string.clip_hist_title),
                        summary = stringResource(R.string.clip_hist_home_summary),
                        icon = Icons.Rounded.ContentPaste,
                        serene = serene,
                        onClick = { onOpen(Routes.CLIPBOARD_HISTORY) },
                    )
                    HubSereneWellRow(
                        title = stringResource(R.string.nvault_title),
                        summary = stringResource(R.string.nvault_home_summary),
                        icon = Icons.Rounded.Notifications,
                        serene = serene,
                        onClick = { onOpen(Routes.NOTIF_VAULT) },
                    )
                    HubSereneWellRow(
                        title = stringResource(R.string.pradar_title),
                        summary = stringResource(R.string.pradar_home_summary),
                        icon = Icons.Rounded.Radar,
                        serene = serene,
                        onClick = { onOpen(Routes.PRIVACY_RADAR) },
                    )
                    HubSereneWellRow(
                        title = stringResource(R.string.sec2_title),
                        summary = stringResource(R.string.sec_studio_home_summary),
                        icon = Icons.Rounded.Security,
                        serene = serene,
                        onClick = { onOpen(Routes.SECURITY_GUARD) },
                    )
                }
            }
        }

        item(key = "cat_privacy_apps") {
            HubSereneSectionCard(
                title = stringResource(R.string.hub_privacy_sec_apps),
                icon = Icons.Rounded.ViewSidebar,
                serene = serene,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    HubSereneWellRow(
                        title = stringResource(R.string.rules_title),
                        summary = stringResource(R.string.priv2_rules_sub),
                        icon = Icons.Rounded.Rule,
                        serene = serene,
                        onClick = { onOpen(Routes.appRules()) },
                    )
                    HubSereneWellRow(
                        title = stringResource(R.string.freeze_title),
                        summary = stringResource(R.string.freeze_home_summary),
                        icon = Icons.Rounded.AcUnit,
                        serene = serene,
                        onClick = { onOpen(Routes.ZERO_FREEZE) },
                    )
                    if (sidebarIntent != null) {
                        HubSereneWellRow(
                            title = stringResource(R.string.sidebar_title),
                            summary = stringResource(R.string.sidebar_summary),
                            icon = Icons.Rounded.ViewSidebar,
                            serene = serene,
                            onClick = { runCatching { context.startActivity(sidebarIntent) } },
                        )
                    }
                    HubSereneWellRow(
                        title = stringResource(R.string.dual_apps_title),
                        summary = stringResource(R.string.dual_apps_summary),
                        icon = Icons.Rounded.ContentCopy,
                        serene = serene,
                        onClick = { onOpen(Routes.DUAL_APPS) },
                    )
                    if (hasRevanced) {
                        HubSereneWellRow(
                            title = stringResource(R.string.revanced_title),
                            summary = stringResource(R.string.revanced_home_summary),
                            icon = Icons.Rounded.PlayCircle,
                            trailingValue = revancedLabel,
                            serene = serene,
                            onClick = { onOpen(Routes.REVANCED) },
                        )
                    }
                }
            }
        }
    }
}

/** The main values of the pages listed under System, read again whenever the page is shown. */
private class SystemState(context: Context) {
    val profile = readSysInt(context, KEY_PERF_PROFILE, PERF_BALANCED)
    val sleep = readSysInt(context, "zeroone_sleep_mode_enabled", 0) == 1
    val smart5g = readSysInt(context, "zeroone_smart_5g_enabled", 0) == 1
    val freezing = readSysString(context, KEY_FREEZE_PACKAGES).split(",").count { it.isNotBlank() }
    val autoBrightness = runCatching {
        Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, 0) != 0
    }.getOrDefault(false)
    val rootAvailable = RootSwitch.available()
    val root = RootSwitch.now().started == RootSwitch.ON
    val saturation = readSysInt(context, KEY_COLOR_SATURATION, 100)
    val natural = saturation == 100 &&
        readSysString(context, KEY_COLOR_RGB).let { it.isBlank() || it == "100,100,100" }
}

/** The performance profile on top, then one compact row per page with what it is set to. */
@Composable
fun SystemCategoryScreen(
    onOpen: (String) -> Unit,
    onSearch: () -> Unit,
    onBack: (() -> Unit)?,
) {
    val context = LocalContext.current
    val haptic = rememberHaptic()
    var state by remember { mutableStateOf(SystemState(context)) }
    LifecycleResumeEffect(Unit) {
        state = SystemState(context)
        onPauseOrDispose { }
    }
    var profile by remember(state) { mutableIntStateOf(state.profile) }
    val bootStyle = remember(state) { currentBootStyle() }
    val version = SystemProperties.get("ro.zeroone.version").ifBlank { Build.VERSION.RELEASE }
    val on = stringResource(R.string.state_on)
    val off = stringResource(R.string.state_off)

    HubPage(
        title = stringResource(R.string.home_section_system),
        onBack = onBack,
        bottomContentPadding = 112.dp,
        actions = {
            HubTopBarCircleButton(
                icon = Icons.Rounded.Search,
                contentDescription = stringResource(R.string.search_title),
                onClick = {
                    haptic(Haptic.CLICK)
                    onSearch()
                },
            )
        },
    ) {
        item(key = "sys_profile") {
            HubGroup(stringResource(R.string.sys2_profile), note = stringResource(R.string.sys2_profile_sub)) {
                HubSegmented(
                    options = listOf(PERF_ECO, PERF_BALANCED, PERF_TURBO)
                        .map { it to stringResource(perfProfileTitle(it)) },
                    selected = profile,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    profile = it
                    writeSysInt(context, KEY_PERF_PROFILE, it)
                }
                HubValueRow(stringResource(R.string.sys2_profile_apps)) { onOpen(Routes.PERF_PROFILES) }
            }
        }
        item(key = "sys_battery") {
            HubGroup(stringResource(R.string.sys2_battery)) {
                HubValueRow(stringResource(R.string.ch_title), icon = Icons.Rounded.BatteryChargingFull) {
                    onOpen(Routes.CHARGING_HISTORY)
                }
                HubValueRow(stringResource(R.string.idle_title), icon = Icons.Rounded.Bedtime) {
                    onOpen(Routes.IDLE_DRAIN)
                }
                HubValueRow(
                    stringResource(R.string.sleep_title), if (state.sleep) on else off, Icons.Rounded.NightlightRound,
                ) { onOpen(Routes.SLEEP_MODE) }
                HubValueRow(
                    stringResource(R.string.freeze_title),
                    if (state.freezing == 0) off else stringResource(R.string.rules_apps_count, state.freezing),
                    Icons.Rounded.AcUnit,
                ) { onOpen(Routes.ZERO_FREEZE) }
            }
        }
        item(key = "sys_display") {
            HubGroup(stringResource(R.string.sys2_display)) {
                HubValueRow(
                    stringResource(R.string.dcolor_title),
                    if (state.natural) stringResource(R.string.dcolor_preset_natural) else null,
                    Icons.Rounded.Palette,
                ) { onOpen(Routes.DISPLAY_COLOR) }
                HubValueRow(
                    stringResource(R.string.abc_title),
                    if (state.autoBrightness) on else off,
                    Icons.Rounded.BrightnessAuto,
                ) { onOpen(Routes.AUTO_BRIGHTNESS_CURVE) }
                HubValueRow(stringResource(R.string.disp2_title), icon = Icons.Rounded.PhoneIphone) {
                    onOpen(Routes.DISPLAY_AOD_STUDIO)
                }
            }
        }
        item(key = "sys_sound") {
            HubGroup(stringResource(R.string.sys2_sound)) {
                HubValueRow(stringResource(R.string.snd2_title), icon = Icons.Rounded.GraphicEq) {
                    onOpen(Routes.SOUND_CALL_STUDIO)
                }
                HubValueRow(stringResource(R.string.gest2_title), icon = Icons.Rounded.Gesture) {
                    onOpen(Routes.GESTURES_STUDIO)
                }
                HubValueRow(stringResource(R.string.haptics_studio_title), icon = Icons.Rounded.Vibration) {
                    onOpen(Routes.HAPTICS_STUDIO)
                }
            }
        }
        item(key = "sys_apps") {
            HubGroup(stringResource(R.string.sys2_apps)) {
                HubValueRow(stringResource(R.string.rules_title), icon = Icons.Rounded.Rule) {
                    onOpen(Routes.appRules())
                }
                HubValueRow(
                    stringResource(R.string.s5g_title), if (state.smart5g) on else off, Icons.Rounded.NetworkCell,
                ) { onOpen(Routes.SMART_5G) }
                HubValueRow(stringResource(R.string.hs_title), icon = Icons.Rounded.WifiTethering) {
                    onOpen(Routes.HOTSPOT_GUARD)
                }
            }
        }
        item(key = "sys_phone") {
            HubGroup(stringResource(R.string.sys2_phone)) {
                HubValueRow(stringResource(R.string.care2_title), icon = Icons.Rounded.HealthAndSafety) {
                    onOpen(Routes.DEVICE_CARE)
                }
                HubValueRow(
                    stringResource(R.string.bootanim_title), stringResource(bootStyle.title), Icons.Rounded.RestartAlt,
                ) { onOpen(Routes.BOOT_ANIMATION) }
                HubValueRow(stringResource(R.string.profile_backup_title), icon = Icons.Rounded.Backup) {
                    onOpen(Routes.PROFILE_BACKUP)
                }
                if (state.rootAvailable) {
                    HubValueRow(stringResource(R.string.root_title), if (state.root) on else off, Icons.Rounded.Key) {
                        onOpen(Routes.ROOT)
                    }
                }
                HubValueRow(stringResource(R.string.home_misc_title), icon = Icons.Rounded.Tune) {
                    onOpen(Routes.feature("misc"))
                }
                HubValueRow(stringResource(R.string.home_about_changelog_title), version, Icons.Rounded.Info) {
                    onOpen(Routes.ABOUT)
                }
            }
        }
    }
}
