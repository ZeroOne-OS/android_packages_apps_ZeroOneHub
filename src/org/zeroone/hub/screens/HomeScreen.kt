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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.ui.res.painterResource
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
import org.zeroone.hub.ui.HubGlassChip
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.HubSerenePalette
import org.zeroone.hub.ui.HubSereneSectionCard
import org.zeroone.hub.ui.HubSereneWellRow
import org.zeroone.hub.ui.HubSilkHeroCard
import org.zeroone.hub.ui.HubTopBarCircleButton
import org.zeroone.hub.ui.rememberHubSerenePalette
import org.zeroone.support.expressive.Haptic
import org.zeroone.support.expressive.rememberExpressiveCardShape
import org.zeroone.support.expressive.rememberHaptic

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
)

private data class MasterStyleChoice(
    val id: Int,
    val titleRes: Int,
    val tagRes: Int,
    val descRes: Int,
)

@Composable
fun HomeScreen(onOpen: (String) -> Unit, onSearch: () -> Unit, onBack: (() -> Unit)?) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = rememberHaptic()
    val serene = rememberHubSerenePalette()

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

    val interfaceCount = remember(context) { countInterfaceItems(context) }
    val privacyCount = remember(context) { countPrivacyItems(context) }
    val systemCount = 19
    val totalCount = interfaceCount + privacyCount + systemCount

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
        ),
        HubCategoryFolderModel(
            route = Routes.CAT_PRIVACY,
            title = stringResource(R.string.home_section_privacy_apps),
            summary = stringResource(R.string.hub_cat_privacy_summary),
            count = privacyCount,
            icon = Icons.Rounded.Lock,
        ),
        HubCategoryFolderModel(
            route = Routes.CAT_SYSTEM,
            title = stringResource(R.string.home_section_system),
            summary = stringResource(R.string.hub_cat_system_summary),
            count = systemCount,
            icon = Icons.Rounded.Tune,
        ),
    )

    HubPage(
        title = stringResource(R.string.hub_app_name),
        subtitle = stringResource(R.string.hub_hero_subtitle),
        onBack = onBack,
        showLargeTitle = true,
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
        // 1. Serene Silk-Wave System Look Hero with 1-tap mini wireframe presets
        item(key = "hub_master_style") {
            MasterSystemStyleSilkHero(
                activeStyle = activeMasterStyle,
                serene = serene,
                onSelect = ::applyMasterStyle,
            )
        }

        // 2. Active Now 2x2 Serene tonal grid inside a borderless 28dp card
        item(key = "hub_active_now") {
            HubSereneSectionCard(
                title = stringResource(R.string.hub_active_now),
                icon = Icons.Rounded.AutoAwesome,
                serene = serene,
            ) {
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
                                        serene = serene,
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

        // 3. All Hub Settings grouped inside a borderless 28dp Serene card
        item(key = "hub_all_categories") {
            HubSereneSectionCard(
                title = stringResource(R.string.hub_all_settings),
                icon = Icons.Rounded.GridView,
                badge = totalCount.toString(),
                serene = serene,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    categories.forEach { folder ->
                        HubSereneWellRow(
                            title = folder.title,
                            summary = folder.summary,
                            icon = folder.icon,
                            countBadge = folder.count.toString(),
                            serene = serene,
                            onClick = { onOpen(folder.route) },
                        )
                    }
                }
            }
        }
    }
}

internal fun countInterfaceItems(context: Context): Int {
    val tunerIntent = Intent("com.android.settings.action.STATUS_BAR_TUNER")
        .setPackage("com.android.systemui")
    val hasTuner = tunerIntent.resolveActivity(context.packageManager) != null
    return if (hasTuner) 15 else 14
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
    return 9 + (if (hasSidebar) 1 else 0) + (if (hasCloax) 1 else 0) + (if (hasRevanced) 1 else 0)
}

@Composable
private fun ActiveStatusTile(
    model: ActiveStatusTileModel,
    serene: HubSerenePalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val (shape, scale) = rememberExpressiveCardShape(interactionSource, baseRadius = 22.dp)
    val tileBg = if (model.isActiveGreen) serene.tonalActive else serene.well
    val orbBg = if (model.isActiveGreen) colors.primary else serene.wellElevated
    val orbFg = if (model.isActiveGreen) colors.onPrimary else colors.primary

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = shape,
        color = tileBg,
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
                .defaultMinSize(minHeight = 96.dp)
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(orbBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = model.icon,
                    contentDescription = null,
                    tint = orbFg,
                    modifier = Modifier.size(17.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = model.label,
                    style = MaterialTheme.typography.labelMedium,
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
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(serene.okDot),
                        )
                    }
                    Text(
                        text = model.value,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun MasterSystemStyleSilkHero(
    activeStyle: Int,
    serene: HubSerenePalette,
    onSelect: (Int) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val choices = listOf(
        MasterStyleChoice(
            id = 0,
            titleRes = R.string.hub_master_style_m3,
            tagRes = R.string.hub_master_style_m3_tag,
            descRes = R.string.hub_master_style_m3_desc,
        ),
        MasterStyleChoice(
            id = 1,
            titleRes = R.string.hub_master_style_glass,
            tagRes = R.string.hub_master_style_glass_tag,
            descRes = R.string.hub_master_style_glass_desc,
        ),
        MasterStyleChoice(
            id = 2,
            titleRes = R.string.hub_master_style_acrylic,
            tagRes = R.string.hub_master_style_acrylic_tag,
            descRes = R.string.hub_master_style_acrylic_desc,
        ),
    )
    val current = choices.firstOrNull { it.id == activeStyle }
    val heroTitle = current?.let { stringResource(it.titleRes) }
        ?: stringResource(R.string.hub_master_style_custom)
    val heroDesc = current?.let { stringResource(it.descRes) }
        ?: stringResource(R.string.hub_master_style_subtitle)
    val heroTag = current?.let { stringResource(it.tagRes) }
        ?: stringResource(R.string.hub_master_style_custom)

    HubSilkHeroCard(serene = serene) {
        // Top glass chips row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HubGlassChip(serene = serene) {
                Icon(
                    painter = painterResource(R.drawable.ic_zeroone_mark),
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = stringResource(R.string.hub_master_style_title),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = serene.heroOnContent,
                )
            }
            HubGlassChip(serene = serene) {
                Text(
                    text = heroTag,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = serene.heroOnContent,
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // Active system look title & calm description
        Text(
            text = heroTitle,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            color = serene.heroOnContent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = heroDesc,
            style = MaterialTheme.typography.bodySmall,
            color = serene.heroOnContent.copy(alpha = 0.72f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        Spacer(Modifier.height(16.dp))

        // 3 translucent frosted mini-wireframe preset cards inside the Silk Hero
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            choices.forEach { choice ->
                val selected = activeStyle == choice.id
                Surface(
                    onClick = { onSelect(choice.id) },
                    shape = RoundedCornerShape(20.dp),
                    color = if (selected) serene.heroCardSelectedBg else serene.heroCardBg,
                    contentColor = serene.heroOnContent,
                    border = if (selected) BorderStroke(1.6.dp, colors.primary) else null,
                    modifier = Modifier.weight(1f),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(9.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MasterStyleWireframePreview(styleId = choice.id, isDark = serene.isDark)
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = stringResource(choice.titleRes),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected && !serene.isDark) colors.onSurface else serene.heroOnContent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = stringResource(choice.tagRes),
                                style = MaterialTheme.typography.labelSmall,
                                color = (if (selected && !serene.isDark) colors.onSurface else serene.heroOnContent)
                                    .copy(alpha = 0.66f),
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

/** Mini QS-style preview thumbnail visually differentiating M3 Expressive, Liquid Glass & Liquid Acrylic. */
@Composable
private fun MasterStyleWireframePreview(styleId: Int, isDark: Boolean) {
    val colors = MaterialTheme.colorScheme
    val previewShape = RoundedCornerShape(12.dp)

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
                colors.surfaceContainerLowest.copy(alpha = 0.86f)
            }
            val pillActive = colors.primary
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .clip(previewShape)
                    .background(frameBg)
                    .padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(11.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(pillInactive),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(15.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(pillActive),
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(15.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(pillInactive),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.64f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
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
            val rimColor = if (isDark) Color.White.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.84f)
            val pillActive = if (isDark) Color.White.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.90f)
            val pillIdle = if (isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.50f)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .clip(previewShape)
                    .background(glassBrush)
                    .border(0.8.dp, rimColor, previewShape)
                    .padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(11.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(pillIdle)
                        .border(0.6.dp, rimColor, RoundedCornerShape(6.dp)),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(15.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(pillActive)
                            .border(0.6.dp, rimColor, RoundedCornerShape(8.dp)),
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(15.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(pillIdle)
                            .border(0.6.dp, rimColor, RoundedCornerShape(8.dp)),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.64f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(pillIdle)
                        .border(0.6.dp, rimColor, RoundedCornerShape(4.dp)),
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
                    .height(58.dp)
                    .clip(previewShape)
                    .background(frameBg)
                    .border(0.8.dp, rim, previewShape)
                    .padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(11.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(pillIdle),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(15.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(pillActive),
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(15.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(pillIdle),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.64f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(pillIdle),
                )
            }
        }
    }
}
