/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.content.ComponentName
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockPerson
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.SwipeLeft
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewSidebar
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.zeroone.hub.R
import org.zeroone.hub.data.HubSettings
import org.zeroone.hub.data.IconPackController
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.HubTopBarCircleButton
import org.zeroone.support.expressive.ConnectedGroup
import org.zeroone.support.expressive.CookieIconBadge
import org.zeroone.support.expressive.ExpressiveSwitch
import org.zeroone.support.expressive.ExpressiveTone
import org.zeroone.support.expressive.Haptic
import org.zeroone.support.expressive.connectedItemShape
import org.zeroone.support.expressive.rememberHaptic
import org.zeroone.support.expressive.rememberTonePair

private const val KEY_HOME_LAYOUT_SYS = "zeroone_settings_home_layout"

@Composable
fun InterfaceCategoryScreen(
    onOpen: (String) -> Unit,
    onSearch: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = rememberHaptic()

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

    val backArrowStyleId = remember(resumeTick) {
        runCatching { Settings.Secure.getInt(cr, KEY_BACK_ARROW_STYLE, 0) }.getOrDefault(0)
    }
    val activeBackArrowLabel = stringResource(backArrowStyleTitleRes(backArrowStyleId))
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
        eyebrow = stringResource(R.string.hub_app_name),
        title = stringResource(R.string.home_section_interface),
        onBack = onBack,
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
        // Group 1: SCREENS
        item(key = "cat_interface_screens") {
            ConnectedGroup(label = stringResource(R.string.hub_interface_sec_screens)) {
                CategoryNavRow(
                    title = stringResource(R.string.lock_studio_title),
                    summary = stringResource(R.string.lock_studio_home_summary),
                    icon = Icons.Rounded.AutoAwesome,
                    tone = ExpressiveTone.PRIMARY,
                    index = 0,
                    count = 5,
                    onClick = { onOpen(Routes.LOCK_STUDIO) },
                )
                CategoryNavRow(
                    title = stringResource(R.string.home_lockscreen_title),
                    summary = stringResource(R.string.home_lockscreen_summary),
                    icon = Icons.Rounded.Lock,
                    tone = ExpressiveTone.PRIMARY,
                    index = 1,
                    count = 5,
                    onClick = { onOpen(Routes.feature("lockscreen")) },
                )
                CategoryNavRow(
                    title = stringResource(R.string.home_notifications_title),
                    summary = stringResource(R.string.home_notifications_summary),
                    icon = Icons.Rounded.NotificationsActive,
                    tone = ExpressiveTone.PRIMARY,
                    index = 2,
                    count = 5,
                    onClick = { onOpen(Routes.feature("notifications")) },
                )
                CategoryNavRow(
                    title = stringResource(R.string.vol_style_title),
                    summary = stringResource(R.string.vol_style_summary),
                    icon = Icons.Rounded.VolumeUp,
                    tone = ExpressiveTone.PRIMARY,
                    index = 3,
                    count = 5,
                    onClick = { onOpen(Routes.VOLUME_PANEL_STYLE) },
                )
                CategoryNavRow(
                    title = stringResource(R.string.back_arrow_title),
                    summary = stringResource(R.string.back_arrow_home_summary),
                    icon = Icons.Rounded.SwipeLeft,
                    tone = ExpressiveTone.PRIMARY,
                    trailingValue = activeBackArrowLabel,
                    index = 4,
                    count = 5,
                    onClick = { onOpen(Routes.BACK_ARROW_STYLE) },
                )
            }
        }

        // Group 2: STYLE
        item(key = "cat_interface_style") {
            ConnectedGroup(label = stringResource(R.string.hub_interface_sec_style)) {
                CategoryNavRow(
                    title = stringResource(R.string.home_theme_colors_title),
                    summary = stringResource(R.string.home_theme_colors_summary),
                    icon = Icons.Rounded.Palette,
                    tone = ExpressiveTone.PRIMARY,
                    index = 0,
                    count = 4,
                    onClick = { onOpen(Routes.MONET) },
                )
                CategoryNavRow(
                    title = stringResource(R.string.icon_packs_title),
                    summary = stringResource(R.string.icon_packs_home_summary),
                    icon = Icons.Rounded.GridView,
                    tone = ExpressiveTone.PRIMARY,
                    trailingValue = activeIconPackLabel,
                    index = 1,
                    count = 4,
                    onClick = { onOpen(Routes.ICON_PACKS) },
                )
                CategoryNavRow(
                    title = stringResource(R.string.fonts_title),
                    summary = stringResource(R.string.fonts_summary),
                    icon = Icons.Rounded.FontDownload,
                    tone = ExpressiveTone.PRIMARY,
                    index = 2,
                    count = 4,
                    onClick = { onOpen(Routes.FONTS) },
                )
                CategoryNavRow(
                    title = stringResource(R.string.settings_style_title),
                    summary = stringResource(R.string.settings_style_summary),
                    icon = Icons.Rounded.Style,
                    tone = ExpressiveTone.PRIMARY,
                    trailingValue = settingsLayoutLabel,
                    index = 3,
                    count = 4,
                    onClick = { onOpen(Routes.SETTINGS_STYLE) },
                )
            }
        }

        // Group 3: STATUS BAR (Network speed split-action row + Status bar tuner)
        item(key = "cat_interface_statusbar") {
            val statusCount = if (hasStatusBarTuner) 2 else 1
            ConnectedGroup(label = stringResource(R.string.hub_interface_sec_statusbar)) {
                CategorySplitSwitchRow(
                    title = stringResource(R.string.net_speed_title),
                    summary = stringResource(R.string.net_speed_home_summary),
                    icon = Icons.Rounded.Speed,
                    tone = ExpressiveTone.PRIMARY,
                    checked = netSpeedEnabled,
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
                    index = 0,
                    count = statusCount,
                )
                if (hasStatusBarTuner) {
                    CategoryNavRow(
                        title = stringResource(R.string.home_status_bar_title),
                        summary = stringResource(R.string.home_status_bar_summary),
                        icon = Icons.Rounded.SignalCellularAlt,
                        tone = ExpressiveTone.PRIMARY,
                        index = 1,
                        count = statusCount,
                        onClick = { runCatching { context.startActivity(statusBarIntent) } },
                    )
                }
            }
        }
    }
}

@Composable
fun PrivacyCategoryScreen(
    onOpen: (String) -> Unit,
    onSearch: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = rememberHaptic()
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
    val hasRevanced = remember { HubSettings.revancedInstalled() }
    val revancedLabel = stringResource(
        if (remember(resumeTick) { HubSettings.revancedEnabled() }) R.string.state_on else R.string.state_off,
    )

    HubPage(
        eyebrow = stringResource(R.string.hub_app_name),
        title = stringResource(R.string.home_section_privacy_apps),
        onBack = onBack,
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
        item(key = "cat_privacy_security") {
            val privacyCount = 1 + (if (cloaxIntent != null) 1 else 0)
            var idx = 0
            ConnectedGroup(label = stringResource(R.string.hub_privacy_sec_privacy)) {
                if (cloaxIntent != null) {
                    CategoryNavRow(
                        title = stringResource(R.string.cloax_title),
                        summary = stringResource(R.string.cloax_summary),
                        icon = Icons.Rounded.LockPerson,
                        tone = ExpressiveTone.PRIMARY,
                        index = idx++,
                        count = privacyCount,
                        onClick = { runCatching { context.startActivity(cloaxIntent) } },
                    )
                }
                CategoryNavRow(
                    title = stringResource(R.string.app_spoof_title),
                    summary = stringResource(R.string.app_spoof_summary),
                    icon = Icons.Rounded.Memory,
                    tone = ExpressiveTone.PRIMARY,
                    index = idx,
                    count = privacyCount,
                    onClick = { onOpen(Routes.APP_SPOOF) },
                )
            }
        }

        item(key = "cat_privacy_apps") {
            val appsCount = 1 + (if (sidebarIntent != null) 1 else 0) + (if (hasRevanced) 1 else 0)
            var idx = 0
            ConnectedGroup(label = stringResource(R.string.hub_privacy_sec_apps)) {
                if (sidebarIntent != null) {
                    CategoryNavRow(
                        title = stringResource(R.string.sidebar_title),
                        summary = stringResource(R.string.sidebar_summary),
                        icon = Icons.Rounded.ViewSidebar,
                        tone = ExpressiveTone.PRIMARY,
                        index = idx++,
                        count = appsCount,
                        onClick = { runCatching { context.startActivity(sidebarIntent) } },
                    )
                }
                CategoryNavRow(
                    title = stringResource(R.string.dual_apps_title),
                    summary = stringResource(R.string.dual_apps_summary),
                    icon = Icons.Rounded.ContentCopy,
                    tone = ExpressiveTone.PRIMARY,
                    index = idx++,
                    count = appsCount,
                    onClick = { onOpen(Routes.DUAL_APPS) },
                )
                if (hasRevanced) {
                    CategoryNavRow(
                        title = stringResource(R.string.revanced_title),
                        summary = stringResource(R.string.revanced_home_summary),
                        icon = Icons.Rounded.PlayCircle,
                        tone = ExpressiveTone.PRIMARY,
                        trailingValue = revancedLabel,
                        index = idx,
                        count = appsCount,
                        onClick = { onOpen(Routes.REVANCED) },
                    )
                }
            }
        }
    }
}

@Composable
fun SystemCategoryScreen(
    onOpen: (String) -> Unit,
    onSearch: () -> Unit,
    onBack: () -> Unit,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = rememberHaptic()
    var resumeTick by remember { mutableIntStateOf(0) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) resumeTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val bootStyle = remember(resumeTick) { currentBootStyle() }
    val versionChip = "v${android.os.SystemProperties.get("ro.zeroone.version").ifBlank { android.os.Build.VERSION.RELEASE }}"

    HubPage(
        eyebrow = stringResource(R.string.hub_app_name),
        title = stringResource(R.string.home_section_system),
        onBack = onBack,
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
        item(key = "cat_system_tweaks") {
            ConnectedGroup(label = stringResource(R.string.hub_system_sec_system)) {
                CategoryNavRow(
                    title = stringResource(R.string.bootanim_title),
                    summary = stringResource(R.string.hub_boot_subtitle),
                    icon = Icons.Rounded.RestartAlt,
                    tone = ExpressiveTone.PRIMARY,
                    trailingValue = stringResource(bootStyle.title),
                    index = 0,
                    count = 2,
                    onClick = { onOpen(Routes.BOOT_ANIMATION) },
                )
                CategoryNavRow(
                    title = stringResource(R.string.home_misc_title),
                    summary = stringResource(R.string.home_misc_summary),
                    icon = Icons.Rounded.Tune,
                    tone = ExpressiveTone.PRIMARY,
                    index = 1,
                    count = 2,
                    onClick = { onOpen(Routes.feature("misc")) },
                )
            }
        }

        item(key = "cat_system_about") {
            ConnectedGroup(label = stringResource(R.string.hub_system_sec_about)) {
                CategoryNavRow(
                    title = stringResource(R.string.home_about_changelog_title),
                    summary = stringResource(R.string.home_about_changelog_summary),
                    icon = Icons.Rounded.Info,
                    tone = ExpressiveTone.PRIMARY,
                    trailingValue = versionChip,
                    index = 0,
                    count = 1,
                    onClick = { onOpen(Routes.ABOUT) },
                )
            }
        }
    }
}

/** Category navigation row matching Page 3: cookie badge + text + optional right-side accent active value + chevron. */
@Composable
private fun CategoryNavRow(
    title: String,
    summary: String?,
    icon: ImageVector,
    tone: ExpressiveTone,
    index: Int,
    count: Int,
    onClick: () -> Unit,
    trailingValue: String? = null,
) {
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    val isDark = isSystemInDarkTheme()
    val tonePair = rememberTonePair(tone)
    val shape = connectedItemShape(index, count)
    val surfaceColor = if (isDark) colors.surfaceContainerHigh else colors.surfaceContainerLowest
    val badgeBg = if (isDark) tonePair.badge else tonePair.container
    val badgeFg = if (isDark) tonePair.onBadge else tonePair.onContainer

    Surface(
        onClick = {
            haptic(Haptic.CLICK)
            onClick()
        },
        shape = shape,
        color = surfaceColor,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 68.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CookieIconBadge(
                icon = icon,
                containerColor = badgeBg,
                iconTint = badgeFg,
                lobes = tone.cookieLobes,
                size = 40.dp,
                iconSize = 20.dp,
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!summary.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (!trailingValue.isNullOrBlank()) {
                Spacer(Modifier.width(10.dp))
                Text(
                    text = trailingValue,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(6.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/** Split-action row: tapping the row opens detailed settings, tapping the switch toggles quickly. */
@Composable
private fun CategorySplitSwitchRow(
    title: String,
    summary: String?,
    icon: ImageVector,
    tone: ExpressiveTone,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onOpenDetails: () -> Unit,
    index: Int,
    count: Int,
) {
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    val isDark = isSystemInDarkTheme()
    val tonePair = rememberTonePair(tone)
    val shape = connectedItemShape(index, count)
    val surfaceColor = if (isDark) colors.surfaceContainerHigh else colors.surfaceContainerLowest
    val badgeBg = if (isDark) tonePair.badge else tonePair.container
    val badgeFg = if (isDark) tonePair.onBadge else tonePair.onContainer

    Surface(
        shape = shape,
        color = surfaceColor,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable {
                haptic(Haptic.CLICK)
                onOpenDetails()
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 68.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CookieIconBadge(
                icon = icon,
                containerColor = badgeBg,
                iconTint = badgeFg,
                lobes = tone.cookieLobes,
                size = 40.dp,
                iconSize = 20.dp,
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!summary.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            ExpressiveSwitch(
                checked = checked,
                onCheckedChange = { next ->
                    haptic(if (next) Haptic.TOGGLE_ON else Haptic.TOGGLE_OFF)
                    onCheckedChange(next)
                },
            )
        }
    }
}
