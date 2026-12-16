/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.zeroone.hub.R
import org.zeroone.hub.data.HubSettings
import org.zeroone.hub.data.Integrity
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.HubTopBarCircleButton
import org.zeroone.support.expressive.ConnectedGroup
import org.zeroone.support.expressive.CookieIconBadge
import org.zeroone.support.expressive.ExpressiveChip
import org.zeroone.support.expressive.ExpressiveSectionLabel
import org.zeroone.support.expressive.ExpressiveTone
import org.zeroone.support.expressive.Haptic
import org.zeroone.support.expressive.connectedItemShape
import org.zeroone.support.expressive.rememberExpressiveCardShape
import org.zeroone.support.expressive.rememberHaptic
import org.zeroone.support.expressive.rememberTonePair

private data class ActiveStatusTileModel(
    val route: String,
    val label: String,
    val value: String,
    val icon: ImageVector,
    val isActiveGreen: Boolean = false,
)

private data class HubCategoryFolderModel(
    val route: String,
    val title: String,
    val summary: String,
    val count: Int,
    val icon: ImageVector,
    val tone: ExpressiveTone,
)

@Composable
fun HomeScreen(onOpen: (String) -> Unit, onSearch: () -> Unit, onBack: (() -> Unit)?) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = rememberHaptic()

    var resumeTick by remember { mutableIntStateOf(0) }
    var qsPreset by remember { mutableIntStateOf(Settings.Secure.getInt(cr, KEY_QS_CC_STYLE, 0)) }
    var notifStyle by remember {
        mutableIntStateOf(runCatching { Settings.Secure.getInt(cr, KEY_NOTIF_SHADE_STYLE, 0) }.getOrDefault(0))
    }
    var diTheme by remember {
        mutableIntStateOf(Settings.Secure.getInt(cr, KEY_DYNAMIC_BAR_THEME, 0).coerceIn(0, 6))
    }

    DisposableEffect(lifecycleOwner, cr) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                qsPreset = runCatching { Settings.Secure.getInt(cr, KEY_QS_CC_STYLE, 0) }.getOrDefault(0)
                notifStyle = runCatching { Settings.Secure.getInt(cr, KEY_NOTIF_SHADE_STYLE, 0) }.getOrDefault(0)
                diTheme = runCatching { Settings.Secure.getInt(cr, KEY_DYNAMIC_BAR_THEME, 0) }
                    .getOrDefault(0).coerceIn(0, 6)
                resumeTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val qsChip = stringResource(zeroOneCcPresetTitleRes(qsPreset))
    val islandEnabled = remember(resumeTick) {
        Settings.System.getInt(cr, KEY_DYNAMIC_ISLAND_ENABLED, 0) == 1
    }
    val barEnabled = remember(resumeTick) {
        Settings.Secure.getInt(cr, KEY_DYNAMIC_BAR_ENABLED, 0) == 1
    }
    val diChip = if (islandEnabled || barEnabled) {
        stringResource(dynamicIslandThemeTitleRes(diTheme))
    } else {
        stringResource(R.string.state_off)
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
            2 -> { // Liquid Acrylic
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

    val animScale = remember(resumeTick) { HubSettings.animationScale(cr) }
    val animPresetItem = remember(resumeTick) { animPreset(HubSettings.animationPreset(cr)) }
    val spoof = remember(resumeTick) { HubSettings.propSwitch(HubSettings.PROP_PI_SPOOF) }
    val keybox = remember(resumeTick) { Integrity.storedKeybox(cr) }

    val integrityActive = spoof && keybox != null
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

    // Dynamic counts matching installed packages/features in each category screen
    val interfaceCount = remember(context) { countInterfaceItems(context) }
    val privacyCount = remember(context) { countPrivacyItems(context) }
    val systemCount = 3

    val activeTiles = listOf(
        ActiveStatusTileModel(
            route = Routes.QS_STYLE,
            label = stringResource(R.string.qs_style_title),
            value = qsChip,
            icon = Icons.Rounded.Dashboard,
        ),
        ActiveStatusTileModel(
            route = Routes.DYNAMIC_ISLAND_STYLE,
            label = stringResource(R.string.di_nav_title),
            value = diChip,
            icon = Icons.Rounded.RadioButtonChecked,
        ),
        ActiveStatusTileModel(
            route = Routes.ANIMATIONS,
            label = stringResource(R.string.anim_title),
            value = animChip,
            icon = Icons.Rounded.Animation,
        ),
        ActiveStatusTileModel(
            route = Routes.INTEGRITY,
            label = stringResource(R.string.integrity_title),
            value = integrityChip,
            icon = Icons.Rounded.VerifiedUser,
            isActiveGreen = integrityActive,
        ),
    )

    val categories = listOf(
        HubCategoryFolderModel(
            route = Routes.CAT_INTERFACE,
            title = stringResource(R.string.home_section_interface),
            summary = stringResource(R.string.hub_cat_interface_summary),
            count = interfaceCount,
            icon = Icons.Rounded.Palette,
            tone = ExpressiveTone.PRIMARY,
        ),
        HubCategoryFolderModel(
            route = Routes.CAT_PRIVACY,
            title = stringResource(R.string.home_section_privacy_apps),
            summary = stringResource(R.string.hub_cat_privacy_summary),
            count = privacyCount,
            icon = Icons.Rounded.Lock,
            tone = ExpressiveTone.PRIMARY,
        ),
        HubCategoryFolderModel(
            route = Routes.CAT_SYSTEM,
            title = stringResource(R.string.home_section_system),
            summary = stringResource(R.string.hub_cat_system_summary),
            count = systemCount,
            icon = Icons.Rounded.Settings,
            tone = ExpressiveTone.PRIMARY,
        ),
    )

    HubPage(
        title = stringResource(R.string.hub_app_name),
        subtitle = stringResource(R.string.hub_hero_subtitle),
        onBack = onBack,
        showLargeTitle = true,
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
        // 1. 1-Tap System Look Master Style Switcher with mini QS wireframes
        item(key = "hub_master_style") {
            MasterSystemStyleCard(
                activeStyle = activeMasterStyle,
                onSelect = ::applyMasterStyle,
            )
        }

        // 2. ACTIVE NOW compact 2x2 status grid (4 columns on tablets/landscape)
        item(key = "hub_active_now") {
            Column(modifier = Modifier.fillMaxWidth()) {
                ExpressiveSectionLabel(text = stringResource(R.string.hub_active_now))
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val columns = if (maxWidth >= 680.dp) 4 else 2
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        activeTiles.chunked(columns).forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                row.forEach { tile ->
                                    ActiveStatusTile(
                                        model = tile,
                                        onClick = {
                                            haptic(Haptic.CLICK)
                                            onOpen(tile.route)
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
        }

        // 3. ALL HUB SETTINGS grouped category folders
        item(key = "hub_all_categories") {
            ConnectedGroup(label = stringResource(R.string.hub_all_settings)) {
                categories.forEachIndexed { idx, folder ->
                    HubCategoryFolderRow(
                        folder = folder,
                        index = idx,
                        count = categories.size,
                        onClick = {
                            haptic(Haptic.CLICK)
                            onOpen(folder.route)
                        },
                    )
                }
            }
        }
    }
}

internal fun countInterfaceItems(context: Context): Int {
    val tunerIntent = Intent("com.android.settings.action.STATUS_BAR_TUNER")
        .setPackage("com.android.systemui")
    val hasTuner = tunerIntent.resolveActivity(context.packageManager) != null
    return if (hasTuner) 10 else 9
}

internal fun countPrivacyItems(context: Context): Int {
    val hasSidebar = Intent().setComponent(
        ComponentName(
            "com.libremobileos.sidebar",
            "com.libremobileos.sidebar.ui.sidebar.SidebarSettingsActivity",
        ),
    ).resolveActivity(context.packageManager) != null
    val hasCloax = runCatching {
        context.packageManager.getLaunchIntentForPackage("com.android.axion.sandbox") != null
    }.getOrDefault(false)
    val hasRevanced = HubSettings.revancedInstalled()
    return 2 + (if (hasSidebar) 1 else 0) + (if (hasCloax) 1 else 0) + (if (hasRevanced) 1 else 0)
}

@Composable
private fun ActiveStatusTile(
    model: ActiveStatusTileModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val isDark = isSystemInDarkTheme()
    val cardBg = if (isDark) colors.surfaceContainerHigh else colors.surfaceContainerLowest
    val activeGreen = if (isDark) Color(0xFF4ADE80) else Color(0xFF16A34A)
    val interactionSource = remember { MutableInteractionSource() }
    val (shape, scale) = rememberExpressiveCardShape(interactionSource, baseRadius = 22.dp)

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = shape,
        color = cardBg,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .semantics {
                contentDescription = "${model.label}, ${model.value}"
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 92.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Icon(
                imageVector = model.icon,
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = model.label,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (model.isActiveGreen) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(activeGreen),
                        )
                    }
                    Text(
                        text = model.value,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (model.isActiveGreen) activeGreen else colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun HubCategoryFolderRow(
    folder: HubCategoryFolderModel,
    index: Int,
    count: Int,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val isDark = isSystemInDarkTheme()
    val tonePair = rememberTonePair(folder.tone)
    val shape = connectedItemShape(index, count)
    val surfaceColor = if (isDark) colors.surfaceContainerHigh else colors.surfaceContainerLowest
    val badgeBg = if (isDark) tonePair.badge else tonePair.container
    val badgeFg = if (isDark) tonePair.onBadge else tonePair.onContainer

    Surface(
        onClick = onClick,
        shape = shape,
        color = surfaceColor,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 76.dp)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CookieIconBadge(
                icon = folder.icon,
                containerColor = badgeBg,
                iconTint = badgeFg,
                lobes = folder.tone.cookieLobes,
                size = 44.dp,
                iconSize = 21.dp,
            )
            Spacer(Modifier.width(14.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Text(
                        text = folder.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = folder.count.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = colors.onSurfaceVariant,
                    )
                }
                Text(
                    text = folder.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(10.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

private data class MasterStyleChoice(
    val id: Int,
    val titleRes: Int,
    val tagRes: Int,
)

@Composable
private fun MasterSystemStyleCard(
    activeStyle: Int,
    onSelect: (Int) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val isDark = isSystemInDarkTheme()
    val cardBg = if (isDark) colors.surfaceContainerHigh else colors.surfaceContainerLowest
    val choices = listOf(
        MasterStyleChoice(
            id = 0,
            titleRes = R.string.hub_master_style_m3,
            tagRes = R.string.hub_master_style_m3_tag,
        ),
        MasterStyleChoice(
            id = 1,
            titleRes = R.string.hub_master_style_glass,
            tagRes = R.string.hub_master_style_glass_tag,
        ),
        MasterStyleChoice(
            id = 2,
            titleRes = R.string.hub_master_style_acrylic,
            tagRes = R.string.hub_master_style_acrylic_tag,
        ),
    )

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = cardBg,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.hub_master_style_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                    )
                    if (activeStyle < 0) {
                        ExpressiveChip(
                            label = stringResource(R.string.hub_master_style_custom),
                            containerColor = colors.secondaryContainer,
                            contentColor = colors.onSecondaryContainer,
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.hub_master_style_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                choices.forEach { choice ->
                    val selected = activeStyle == choice.id
                    val tileBg = when {
                        selected && isDark -> colors.surfaceContainerHighest
                        selected -> colors.primaryContainer.copy(alpha = 0.42f)
                        isDark -> colors.surfaceContainer
                        else -> colors.surfaceContainerLow
                    }
                    Surface(
                        onClick = { onSelect(choice.id) },
                        shape = RoundedCornerShape(20.dp),
                        color = tileBg,
                        border = BorderStroke(
                            width = if (selected) 1.8.dp else 1.dp,
                            color = if (selected) {
                                colors.primary
                            } else {
                                colors.outlineVariant.copy(alpha = if (isDark) 0.40f else 0.55f)
                            },
                        ),
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            MasterStyleWireframePreview(styleId = choice.id)
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = stringResource(choice.titleRes),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = stringResource(choice.tagRes),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant,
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
}

/** Mini QS-style preview thumbnail visually differentiating M3 Expressive, Liquid Glass & Liquid Acrylic. */
@Composable
private fun MasterStyleWireframePreview(styleId: Int) {
    val colors = MaterialTheme.colorScheme
    val isDark = isSystemInDarkTheme()
    val previewShape = RoundedCornerShape(13.dp)

    when (styleId) {
        0 -> { // M3 Expressive (Monet tonal)
            val frameBg = if (isDark) {
                colors.primaryContainer.copy(alpha = 0.48f)
            } else {
                colors.primaryContainer.copy(alpha = 0.72f)
            }
            val pillInactive = if (isDark) {
                colors.primaryContainer.copy(alpha = 0.90f)
            } else {
                colors.surfaceContainerLowest.copy(alpha = 0.85f)
            }
            val pillActive = colors.primary
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .clip(previewShape)
                    .background(frameBg)
                    .padding(7.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(pillInactive),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(18.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(pillActive),
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(18.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(pillInactive),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.64f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(pillInactive),
                )
            }
        }

        1 -> { // Liquid Glass (frosted translucent glass with specular rim)
            val glassBrush = Brush.linearGradient(
                colors = if (isDark) {
                    listOf(Color(0xFF3E445A), Color(0xFF564463))
                } else {
                    listOf(Color(0xFFDCE2F2), Color(0xFFEBDFF2))
                },
            )
            val rimColor = if (isDark) Color.White.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.82f)
            val pillActive = if (isDark) Color.White.copy(alpha = 0.32f) else Color.White.copy(alpha = 0.88f)
            val pillIdle = if (isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.48f)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .clip(previewShape)
                    .background(glassBrush)
                    .border(0.8.dp, rimColor, previewShape)
                    .padding(7.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(pillIdle)
                        .border(0.6.dp, rimColor, RoundedCornerShape(7.dp)),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(18.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(pillActive)
                            .border(0.6.dp, rimColor, RoundedCornerShape(9.dp)),
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(18.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(pillIdle)
                            .border(0.6.dp, rimColor, RoundedCornerShape(9.dp)),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.64f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(pillIdle)
                        .border(0.6.dp, rimColor, RoundedCornerShape(5.dp)),
                )
            }
        }

        else -> { // Liquid Acrylic (smoky neutral acrylic)
            val frameBg = if (isDark) Color(0xFF2B2E36) else Color(0xFFE4E6EC)
            val pillActive = if (isDark) Color(0xFF6B707C) else Color(0xFF7B8190)
            val pillIdle = if (isDark) Color(0xFF3F434D) else Color(0xFFCFD3DC)
            val rim = if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.08f)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .clip(previewShape)
                    .background(frameBg)
                    .border(0.8.dp, rim, previewShape)
                    .padding(7.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(pillIdle),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(18.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(pillActive),
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(18.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(pillIdle),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.64f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(pillIdle),
                )
            }
        }
    }
}
