/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.content.ComponentName
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockPerson
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.SwipeLeft
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.ViewSidebar
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.zeroone.hub.R
import org.zeroone.hub.data.HubSettings
import org.zeroone.hub.data.IconPackController
import org.zeroone.hub.data.Integrity
import org.zeroone.hub.ui.HubPage
import org.zeroone.support.expressive.ConnectedGroup
import org.zeroone.support.expressive.ConnectedNavRow
import org.zeroone.support.expressive.CookieIconBadge
import org.zeroone.support.expressive.ExpressiveChip
import org.zeroone.support.expressive.ExpressiveTone
import org.zeroone.support.expressive.Haptic
import org.zeroone.support.expressive.rememberExpressiveCardShape
import org.zeroone.support.expressive.rememberHaptic
import org.zeroone.support.expressive.rememberTonePair

private data class HubToolCardModel(
    val route: String,
    val title: String,
    val chipLabel: String,
    val icon: ImageVector,
    val tone: ExpressiveTone,
    val lobes: Int,
)

@Composable
fun HomeScreen(onOpen: (String) -> Unit, onSearch: () -> Unit, onBack: (() -> Unit)?) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val haptic = rememberHaptic()

    var qsPreset by remember { mutableIntStateOf(Settings.Secure.getInt(cr, KEY_QS_CC_STYLE, 0)) }
    val qsChip = stringResource(zeroOneCcPresetTitleRes(qsPreset))

    val islandEnabled = Settings.System.getInt(cr, KEY_DYNAMIC_ISLAND_ENABLED, 0) == 1
    val barEnabled = Settings.Secure.getInt(cr, KEY_DYNAMIC_BAR_ENABLED, 0) == 1
    var diTheme by remember {
        mutableIntStateOf(Settings.Secure.getInt(cr, KEY_DYNAMIC_BAR_THEME, 0).coerceIn(0, 6))
    }
    val diChip = if (islandEnabled || barEnabled) {
        stringResource(dynamicIslandThemeTitleRes(diTheme))
    } else {
        stringResource(R.string.state_off)
    }
    var notifStyle by remember {
        mutableIntStateOf(runCatching { Settings.Secure.getInt(cr, KEY_NOTIF_SHADE_STYLE, 0) }.getOrDefault(0))
    }
    val activeMasterStyle = when {
        qsPreset == 11 && notifStyle == 4 && diTheme == 6 -> 2 // Liquid Acrylic
        qsPreset == 10 && notifStyle == 1 && diTheme == 1 -> 1 // Liquid Glass
        (qsPreset == 7 || qsPreset == 0) && notifStyle == 0 && diTheme == 2 -> 0 // M3 Expressive
        else -> -1
    }
    fun applyMasterStyle(styleId: Int) {
        haptic(Haptic.CLICK)
        when (styleId) {
            0 -> { // M3 Expressive
                qsPreset = 7
                notifStyle = 0
                diTheme = 2
                runCatching {
                    Settings.Secure.putInt(cr, KEY_QS_CC_STYLE, 7)
                    Settings.Secure.putInt(cr, KEY_NOTIF_SHADE_STYLE, 0)
                    Settings.Secure.putInt(cr, KEY_DYNAMIC_BAR_THEME, 2)
                    Settings.Secure.putInt(cr, "zeroone_volume_panel_style", 0)
                    Settings.Secure.putInt(cr, "ax_dynamic_bar_lockscreen_media_enabled", 0)
                }
            }
            1 -> { // Liquid Glass
                qsPreset = 10
                notifStyle = 1
                diTheme = 1
                runCatching {
                    Settings.Secure.putInt(cr, KEY_QS_CC_STYLE, 10)
                    Settings.Secure.putInt(cr, KEY_NOTIF_SHADE_STYLE, 1)
                    Settings.Secure.putInt(cr, KEY_DYNAMIC_BAR_THEME, 1)
                    Settings.Secure.putInt(cr, "zeroone_volume_panel_style", 1)
                    Settings.Secure.putInt(cr, "ax_dynamic_bar_lockscreen_media_enabled", 1)
                }
            }
            2 -> { // Liquid Acrylic (ColorOS 17)
                qsPreset = 11
                notifStyle = 4
                diTheme = 6
                runCatching {
                    Settings.Secure.putInt(cr, KEY_QS_CC_STYLE, 11)
                    Settings.Secure.putInt(cr, KEY_NOTIF_SHADE_STYLE, 4)
                    Settings.Secure.putInt(cr, KEY_DYNAMIC_BAR_THEME, 6)
                    Settings.Secure.putInt(cr, "zeroone_volume_panel_style", 4)
                    Settings.Secure.putInt(cr, "ax_dynamic_bar_lockscreen_media_enabled", 1)
                }
            }
        }
    }

    val bootStyle = currentBootStyle()
    val animScale = HubSettings.animationScale(cr)
    val animPresetItem = animPreset(HubSettings.animationPreset(cr))
    val spoof = HubSettings.propSwitch(HubSettings.PROP_PI_SPOOF)
    val keybox = Integrity.storedKeybox(cr)

    val integrityChip = when {
        !spoof -> stringResource(R.string.state_off)
        keybox != null -> stringResource(R.string.hub_integrity_active)
        else -> stringResource(R.string.hub_integrity_not_checked)
    }
    val animChip = when {
        animScale <= 0.01f -> stringResource(R.string.hub_anim_mode_off)
        animScale <= 0.6f -> stringResource(R.string.hub_anim_mode_subtle)
        animPresetItem.key == HubSettings.PRESET_DEFAULT -> stringResource(R.string.hub_anim_mode_expressive)
        else -> stringResource(animPresetItem.title)
    }
    val versionChip = "v${android.os.SystemProperties.get("ro.zeroone.version").ifBlank { android.os.Build.VERSION.RELEASE }}"

    val statusBarIntent = remember(context) {
        Intent("com.android.settings.action.STATUS_BAR_TUNER").setPackage("com.android.systemui")
    }
    val hasStatusBarTuner = remember(context, statusBarIntent) {
        statusBarIntent.resolveActivity(context.packageManager) != null
    }
    val activeIconPackBadge = remember(context) {
        IconPackController(context).activePackLabel()
    }
    val backArrowStyleId = runCatching { Settings.Secure.getInt(cr, KEY_BACK_ARROW_STYLE, 0) }.getOrDefault(0)
    val activeBackArrowBadge = stringResource(backArrowStyleTitleRes(backArrowStyleId))

    val primaryTools = listOf(
        HubToolCardModel(
            route = Routes.QS_STYLE,
            title = stringResource(R.string.qs_style_title),
            chipLabel = qsChip,
            icon = Icons.Rounded.Dashboard,
            tone = ExpressiveTone.PRIMARY,
            lobes = 10,
        ),
        HubToolCardModel(
            route = Routes.DYNAMIC_ISLAND_STYLE,
            title = stringResource(R.string.di_nav_title),
            chipLabel = diChip,
            icon = Icons.Rounded.RadioButtonChecked,
            tone = ExpressiveTone.CORAL,
            lobes = 9,
        ),
        HubToolCardModel(
            route = Routes.ANIMATIONS,
            title = stringResource(R.string.anim_title),
            chipLabel = animChip,
            icon = Icons.Rounded.Animation,
            tone = ExpressiveTone.TERTIARY,
            lobes = 7,
        ),
        HubToolCardModel(
            route = Routes.INTEGRITY,
            title = stringResource(R.string.integrity_title),
            chipLabel = integrityChip,
            icon = Icons.Rounded.VerifiedUser,
            tone = ExpressiveTone.MINT,
            lobes = 6,
        ),
    )

    HubPage(
        title = "",
        onBack = onBack,
        showLargeTitle = false,
        actions = {
            IconButton(onClick = {
                haptic(Haptic.CLICK)
                onSearch()
            }) {
                Icon(Icons.Rounded.Search, contentDescription = stringResource(R.string.search_title))
            }
        },
    ) {
        // 1. Expressive Hub Hero Card
        item(key = "hub_hero") {
            HubHeroCard(
                title = stringResource(R.string.hub_app_name),
                subtitle = stringResource(R.string.hub_hero_subtitle),
            )
        }

        // 1b. 1-Tap System Look Master Style Switcher (M3 Expressive / Liquid Glass / Liquid Acrylic)
        item(key = "hub_master_style") {
            MasterSystemStyleCard(
                activeStyle = activeMasterStyle,
                onSelect = ::applyMasterStyle,
            )
        }

        // 2. 2x2 Expressive Tool Bento Grid (reflows to 4 columns on wide screens)
        item(key = "hub_tools_grid") {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val columns = if (maxWidth >= 680.dp) 4 else 2
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    primaryTools.chunked(columns).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            row.forEach { tool ->
                                HubToolCard(
                                    model = tool,
                                    onClick = {
                                        haptic(Haptic.CLICK)
                                        onOpen(tool.route)
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }

        // 3. Interface & look
        item(key = "hub_interface") {
            val count = if (hasStatusBarTuner) 10 else 9
            ConnectedGroup(label = stringResource(R.string.home_section_interface)) {
                ConnectedNavRow(
                    title = stringResource(R.string.home_lockscreen_title),
                    summary = stringResource(R.string.home_lockscreen_summary),
                    icon = Icons.Rounded.Lock,
                    tone = ExpressiveTone.PRIMARY,
                    index = 0,
                    count = count,
                    onClick = { onOpen(Routes.feature("lockscreen")) },
                )
                ConnectedNavRow(
                    title = stringResource(R.string.home_notifications_title),
                    summary = stringResource(R.string.home_notifications_summary),
                    icon = Icons.Rounded.NotificationsActive,
                    tone = ExpressiveTone.CORAL,
                    index = 1,
                    count = count,
                    onClick = { onOpen(Routes.feature("notifications")) },
                )
                ConnectedNavRow(
                    title = stringResource(R.string.vol_style_title),
                    summary = stringResource(R.string.vol_style_summary),
                    icon = Icons.Rounded.VolumeUp,
                    tone = ExpressiveTone.MINT,
                    index = 2,
                    count = count,
                    onClick = { onOpen(Routes.VOLUME_PANEL_STYLE) },
                )
                ConnectedNavRow(
                    title = stringResource(R.string.back_arrow_title),
                    summary = stringResource(R.string.back_arrow_home_summary),
                    icon = Icons.Rounded.SwipeLeft,
                    tone = ExpressiveTone.CORAL,
                    badge = activeBackArrowBadge,
                    index = 3,
                    count = count,
                    onClick = { onOpen(Routes.BACK_ARROW_STYLE) },
                )
                ConnectedNavRow(
                    title = stringResource(R.string.home_theme_colors_title),
                    summary = stringResource(R.string.home_theme_colors_summary),
                    icon = Icons.Rounded.Palette,
                    tone = ExpressiveTone.TERTIARY,
                    index = 4,
                    count = count,
                    onClick = { onOpen(Routes.MONET) },
                )
                ConnectedNavRow(
                    title = stringResource(R.string.icon_packs_title),
                    summary = stringResource(R.string.icon_packs_home_summary),
                    icon = Icons.Rounded.GridView,
                    tone = ExpressiveTone.PRIMARY,
                    badge = activeIconPackBadge,
                    index = 5,
                    count = count,
                    onClick = { onOpen(Routes.ICON_PACKS) },
                )
                ConnectedNavRow(
                    title = stringResource(R.string.fonts_title),
                    summary = stringResource(R.string.fonts_summary),
                    icon = Icons.Rounded.FontDownload,
                    tone = ExpressiveTone.AMBER,
                    index = 6,
                    count = count,
                    onClick = { onOpen(Routes.FONTS) },
                )
                ConnectedNavRow(
                    title = stringResource(R.string.settings_style_title),
                    summary = stringResource(R.string.settings_style_summary),
                    icon = Icons.Rounded.Style,
                    tone = ExpressiveTone.TEAL,
                    index = 7,
                    count = count,
                    onClick = { onOpen(Routes.SETTINGS_STYLE) },
                )
                ConnectedNavRow(
                    title = stringResource(R.string.net_speed_title),
                    summary = stringResource(R.string.net_speed_home_summary),
                    icon = Icons.Rounded.Speed,
                    tone = ExpressiveTone.AMBER,
                    index = 8,
                    count = count,
                    onClick = { onOpen(Routes.NETWORK_SPEED) },
                )
                if (hasStatusBarTuner) {
                    ConnectedNavRow(
                        title = stringResource(R.string.home_status_bar_title),
                        summary = stringResource(R.string.home_status_bar_summary),
                        icon = Icons.Rounded.SignalCellularAlt,
                        tone = ExpressiveTone.CORAL,
                        index = 9,
                        count = count,
                        onClick = { context.startActivity(statusBarIntent) },
                    )
                }
            }
        }

        // 4. Privacy & apps
        item(key = "hub_privacy_apps") {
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
            val revancedBadge = stringResource(
                if (HubSettings.revancedEnabled()) R.string.state_on else R.string.state_off,
            )
            val totalPrivacyRows = 2 +
                (if (sidebarIntent != null) 1 else 0) +
                (if (cloaxIntent != null) 1 else 0) +
                (if (hasRevanced) 1 else 0)
            var rowIdx = 0
            ConnectedGroup(label = stringResource(R.string.home_section_privacy_apps)) {
                if (sidebarIntent != null) {
                    ConnectedNavRow(
                        title = stringResource(R.string.sidebar_title),
                        summary = stringResource(R.string.sidebar_summary),
                        icon = Icons.Rounded.ViewSidebar,
                        tone = ExpressiveTone.CORAL,
                        index = rowIdx++,
                        count = totalPrivacyRows,
                        onClick = { runCatching { context.startActivity(sidebarIntent) } },
                    )
                }
                if (cloaxIntent != null) {
                    ConnectedNavRow(
                        title = stringResource(R.string.cloax_title),
                        summary = stringResource(R.string.cloax_summary),
                        icon = Icons.Rounded.LockPerson,
                        tone = ExpressiveTone.PRIMARY,
                        index = rowIdx++,
                        count = totalPrivacyRows,
                        onClick = { runCatching { context.startActivity(cloaxIntent) } },
                    )
                }
                ConnectedNavRow(
                    title = stringResource(R.string.app_spoof_title),
                    summary = stringResource(R.string.app_spoof_summary),
                    icon = Icons.Rounded.Memory,
                    tone = ExpressiveTone.MINT,
                    index = rowIdx++,
                    count = totalPrivacyRows,
                    onClick = { onOpen(Routes.APP_SPOOF) },
                )
                ConnectedNavRow(
                    title = stringResource(R.string.dual_apps_title),
                    summary = stringResource(R.string.dual_apps_summary),
                    icon = Icons.Rounded.ContentCopy,
                    tone = ExpressiveTone.TEAL,
                    index = rowIdx++,
                    count = totalPrivacyRows,
                    onClick = { onOpen(Routes.DUAL_APPS) },
                )
                if (hasRevanced) {
                    ConnectedNavRow(
                        title = stringResource(R.string.revanced_title),
                        summary = stringResource(R.string.revanced_home_summary),
                        icon = Icons.Rounded.PlayCircle,
                        tone = ExpressiveTone.AMBER,
                        badge = revancedBadge,
                        index = rowIdx,
                        count = totalPrivacyRows,
                        onClick = { onOpen(Routes.REVANCED) },
                    )
                }
            }
        }

        // 5. System & about
        item(key = "hub_system") {
            ConnectedGroup(label = stringResource(R.string.home_section_system)) {
                ConnectedNavRow(
                    title = stringResource(R.string.bootanim_title),
                    summary = stringResource(R.string.hub_boot_subtitle),
                    icon = Icons.Rounded.RestartAlt,
                    tone = ExpressiveTone.TERTIARY,
                    badge = stringResource(bootStyle.title),
                    index = 0,
                    count = 3,
                    onClick = { onOpen(Routes.BOOT_ANIMATION) },
                )
                ConnectedNavRow(
                    title = stringResource(R.string.home_misc_title),
                    summary = stringResource(R.string.home_misc_summary),
                    icon = Icons.Rounded.Tune,
                    tone = ExpressiveTone.AMBER,
                    index = 1,
                    count = 3,
                    onClick = { onOpen(Routes.feature("misc")) },
                )
                ConnectedNavRow(
                    title = stringResource(R.string.home_about_changelog_title),
                    summary = stringResource(R.string.home_about_changelog_summary),
                    icon = Icons.Rounded.Info,
                    tone = ExpressiveTone.TEAL,
                    badge = versionChip,
                    index = 2,
                    count = 3,
                    onClick = { onOpen(Routes.ABOUT) },
                )
            }
        }
    }
}

@Composable
private fun HubHeroCard(title: String, subtitle: String) {
    val tone = rememberTonePair(ExpressiveTone.PRIMARY)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = tone.container,
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    color = tone.accent.copy(alpha = 0.16f),
                    radius = size.height * 0.62f,
                    center = Offset(size.width * 0.90f, size.height * 0.22f),
                )
                drawCircle(
                    color = tone.accent.copy(alpha = 0.09f),
                    radius = size.height * 0.36f,
                    center = Offset(size.width * 0.74f, size.height * 0.92f),
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 22.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = tone.onContainer,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = tone.supporting,
                )
            }
        }
    }
}

@Composable
private fun HubToolCard(
    model: HubToolCardModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tone = rememberTonePair(model.tone)
    val interactionSource = remember { MutableInteractionSource() }
    val (shape, scale) = rememberExpressiveCardShape(interactionSource, baseRadius = 32.dp)

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = shape,
        color = tone.container,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .semantics {
                contentDescription = "${model.title}, ${model.chipLabel}"
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 166.dp)
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            CookieIconBadge(
                icon = model.icon,
                containerColor = tone.badge,
                iconTint = tone.onBadge,
                lobes = model.lobes,
                size = 46.dp,
                iconSize = 22.dp,
            )
            Spacer(Modifier.height(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = model.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = tone.onContainer,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                ExpressiveChip(
                    label = model.chipLabel,
                    containerColor = tone.badge,
                    contentColor = tone.onBadge,
                )
            }
        }
    }
}

private data class MasterStyleChoice(
    val id: Int,
    val titleRes: Int,
    val tagRes: Int,
    val icon: ImageVector,
    val tone: ExpressiveTone,
)

@Composable
private fun MasterSystemStyleCard(
    activeStyle: Int,
    onSelect: (Int) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val choices = listOf(
        MasterStyleChoice(
            id = 0,
            titleRes = R.string.hub_master_style_m3,
            tagRes = R.string.hub_master_style_m3_tag,
            icon = Icons.Rounded.AutoAwesome,
            tone = ExpressiveTone.PRIMARY,
        ),
        MasterStyleChoice(
            id = 1,
            titleRes = R.string.hub_master_style_glass,
            tagRes = R.string.hub_master_style_glass_tag,
            icon = Icons.Rounded.BlurOn,
            tone = ExpressiveTone.TEAL,
        ),
        MasterStyleChoice(
            id = 2,
            titleRes = R.string.hub_master_style_acrylic,
            tagRes = R.string.hub_master_style_acrylic_tag,
            icon = Icons.Rounded.WaterDrop,
            tone = ExpressiveTone.TERTIARY,
        ),
    )

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = colors.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.hub_master_style_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                )
                Text(
                    text = stringResource(R.string.hub_master_style_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                choices.forEach { choice ->
                    val selected = activeStyle == choice.id
                    val tone = rememberTonePair(choice.tone)
                    Surface(
                        onClick = { onSelect(choice.id) },
                        shape = RoundedCornerShape(20.dp),
                        color = if (selected) tone.container else colors.surfaceContainerHighest,
                        border = if (selected) {
                            BorderStroke(1.5.dp, tone.badge)
                        } else null,
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) tone.badge else colors.surfaceContainerLow,
                                modifier = Modifier.size(34.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = choice.icon,
                                        contentDescription = null,
                                        tint = if (selected) tone.onBadge else colors.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Text(
                                text = stringResource(choice.titleRes),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (selected) tone.onContainer else colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = stringResource(choice.tagRes),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) tone.onContainer.copy(alpha = 0.78f) else colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
