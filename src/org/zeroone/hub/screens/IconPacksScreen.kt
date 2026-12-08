/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.provider.Settings
import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.zeroone.hub.R
import org.zeroone.hub.data.ActiveIconSummary
import org.zeroone.hub.data.IconApplyScope
import org.zeroone.hub.data.IconPackController
import org.zeroone.hub.data.IconPackOption
import org.zeroone.hub.data.IconPackSource
import org.zeroone.hub.ui.SettingSwitch
import org.zeroone.hub.data.StoreCatalogResult
import org.zeroone.hub.data.StoreInstallResult
import org.zeroone.hub.data.StoreThemeItem
import org.zeroone.hub.data.ThemeStoreRepository
import org.zeroone.hub.ui.Haptic
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.rememberHaptic
import org.zeroone.support.expressive.ConnectedGroup
import org.zeroone.support.expressive.CookieIconBadge
import org.zeroone.support.expressive.ExpressiveChip
import org.zeroone.support.expressive.ExpressiveTone
import org.zeroone.support.expressive.rememberExpressiveCardShape
import org.zeroone.support.expressive.rememberTonePair

private val FALLBACK_PREVIEW_ICONS: List<ImageVector> = listOf(
    Icons.Rounded.Wifi,
    Icons.Rounded.SignalCellularAlt,
    Icons.Rounded.Bluetooth,
    Icons.Rounded.Alarm,
)

private const val TAB_INSTALLED = 0
private const val TAB_STORE = 1

private const val STORE_FILTER_ALL = 0
private const val STORE_FILTER_FULL = 1
private const val STORE_FILTER_STATUSBAR = 2
private const val STORE_FILTER_INSTALLED = 3

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IconPacksScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptic = rememberHaptic()
    val scope = rememberCoroutineScope()
    val controller = remember(context) { IconPackController(context) }
    val storeRepo = remember(context) { ThemeStoreRepository(context) }
    val previewSizePx = remember(density) { with(density) { 28.dp.roundToPx() }.coerceAtLeast(48) }

    var activeTab by remember { mutableIntStateOf(TAB_INSTALLED) }
    var packs by remember { mutableStateOf<List<IconPackOption>>(emptyList()) }
    var activeSummary by remember { mutableStateOf<ActiveIconSummary?>(null) }
    var loadingLocal by remember { mutableStateOf(true) }
    var busyId by remember { mutableStateOf<String?>(null) }
    var scopePickerPack by remember { mutableStateOf<IconPackOption?>(null) }

    // Online Axion Theme Store state
    var storeItems by remember { mutableStateOf<List<StoreThemeItem>>(emptyList()) }
    var storeLoading by remember { mutableStateOf(false) }
    var storeError by remember { mutableStateOf<String?>(null) }
    var storeLoadedOnce by remember { mutableStateOf(false) }
    var storeQuery by remember { mutableStateOf("") }
    var storeFilter by remember { mutableIntStateOf(STORE_FILTER_ALL) }
    var installingId by remember { mutableStateOf<String?>(null) }
    var installProgress by remember { mutableFloatStateOf(0f) }
    var coloredNotifIcons by remember { mutableStateOf(readColoredNotifIcons(context)) }

    suspend fun reloadLocal() {
        val (loaded, summary) = withContext(Dispatchers.IO) {
            val list = controller.availablePacks(previewSizePx)
            list to controller.activeSummary(list, previewSizePx)
        }
        packs = loaded
        activeSummary = summary
        loadingLocal = false
        // Sync installed flags in store list if already loaded
        if (storeItems.isNotEmpty()) {
            storeItems = withContext(Dispatchers.IO) {
                storeItems.map { it.copy(installed = storeRepo.isInstalled(it.packageName)) }
            }
        }
    }

    suspend fun loadStore(force: Boolean = false) {
        if (storeLoadedOnce && !force) return
        storeLoading = true
        storeError = null
        val res = withContext(Dispatchers.IO) { storeRepo.fetchCatalog() }
        when (res) {
            is StoreCatalogResult.Success -> {
                storeItems = res.items
                storeLoadedOnce = true
            }
            is StoreCatalogResult.Error -> {
                storeError = res.message
            }
        }
        storeLoading = false
    }

    LaunchedEffect(Unit) { reloadLocal() }
    LaunchedEffect(activeTab) {
        if (activeTab == TAB_STORE && !storeLoadedOnce) {
            loadStore(force = false)
        }
    }

    fun applyWithScope(pack: IconPackOption, applyScope: IconApplyScope) {
        if (busyId != null) return
        haptic(Haptic.CLICK)
        scope.launch {
            busyId = pack.id
            val ok = withContext(Dispatchers.IO) { controller.applyPack(pack, applyScope) }
            reloadLocal()
            busyId = null
            val msg = if (ok) {
                context.getString(R.string.icon_packs_applied, pack.label)
            } else {
                context.getString(R.string.icon_packs_failed)
            }
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    fun resetAll() {
        if (busyId != null) return
        haptic(Haptic.CLICK)
        scope.launch {
            busyId = "__reset__"
            val ok = withContext(Dispatchers.IO) { controller.resetAll() }
            reloadLocal()
            busyId = null
            Toast.makeText(
                context,
                if (ok) R.string.icon_packs_reset_done else R.string.icon_packs_failed,
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    fun installStoreItem(item: StoreThemeItem) {
        if (installingId != null) return
        haptic(Haptic.CLICK)
        scope.launch {
            installingId = item.id
            installProgress = 0.05f
            val result = withContext(Dispatchers.IO) {
                storeRepo.downloadAndInstall(item) { p -> installProgress = p }
            }
            installingId = null
            installProgress = 0f
            when (result) {
                StoreInstallResult.Success -> {
                    reloadLocal()
                    Toast.makeText(
                        context,
                        context.getString(R.string.theme_store_installed_toast, item.name),
                        Toast.LENGTH_SHORT,
                    ).show()
                    // Immediately offer scope picker for the freshly installed pack
                    packs.firstOrNull { it.unifiedPackage == item.packageName }?.let {
                        scopePickerPack = it
                    }
                }
                is StoreInstallResult.Failed -> {
                    Toast.makeText(
                        context,
                        context.getString(R.string.theme_store_install_failed, result.message),
                        Toast.LENGTH_LONG,
                    ).show()
                }
            }
        }
    }

    fun uninstallPack(pack: IconPackOption) {
        val pkg = pack.unifiedPackage ?: return
        if (busyId != null || installingId != null) return
        haptic(Haptic.CLICK)
        scope.launch {
            busyId = pack.id
            withContext(Dispatchers.IO) {
                controller.clearPackageIfActive(pkg)
                storeRepo.uninstall(pkg)
            }
            reloadLocal()
            busyId = null
            Toast.makeText(
                context,
                context.getString(R.string.theme_store_uninstalled_toast, pack.label),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    val zeroOnePacks = remember(packs) { packs.filter { it.source == IconPackSource.ZEROONE_BUILTIN } }
    val storeInstalledPacks = remember(packs) { packs.filter { it.source == IconPackSource.THEME_STORE_APK } }
    val rroPacks = remember(packs) { packs.filter { it.source == IconPackSource.SYSTEM_RRO } }

    val filteredStoreItems = remember(storeItems, storeQuery, storeFilter) {
        val q = storeQuery.trim().lowercase()
        storeItems.filter { item ->
            val matchFilter = when (storeFilter) {
                STORE_FILTER_FULL -> item.hasSystem
                STORE_FILTER_STATUSBAR -> (item.hasWifi || item.hasSignal) && !item.hasSystem
                STORE_FILTER_INSTALLED -> item.installed
                else -> true
            }
            val matchQuery = q.isEmpty() ||
                item.name.lowercase().contains(q) ||
                item.description.lowercase().contains(q) ||
                item.author.lowercase().contains(q)
            matchFilter && matchQuery
        }
    }

    HubPage(
        title = stringResource(R.string.icon_packs_title),
        subtitle = stringResource(R.string.icon_packs_subtitle),
        onBack = onBack,
    ) {
        // 1. Live Status Bar + System Active Preview Hero
        item(key = "icon_packs_hero") {
            ActiveStatusBarHeroCard(
                summary = activeSummary,
                busy = busyId != null,
                onResetAll = ::resetAll,
            )
        }

        // Colored (app) notification icons in the status bar, like HyperOS
        item(key = "icon_packs_colored_notif") {
            SettingSwitch(
                title = stringResource(R.string.colored_notif_icons_title),
                subtitle = stringResource(R.string.colored_notif_icons_summary),
                checked = coloredNotifIcons,
                icon = Icons.Rounded.Palette,
            ) { on ->
                if (writeColoredNotifIcons(context, on)) coloredNotifIcons = on
            }
        }

        // 2. Installed vs Online Theme Store Tab Bar
        item(key = "icon_packs_tabs") {
            val colors = MaterialTheme.colorScheme
            Surface(
                shape = CircleShape,
                color = colors.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    TabPill(
                        selected = activeTab == TAB_INSTALLED,
                        icon = Icons.Rounded.GridView,
                        label = stringResource(R.string.theme_store_tab_installed),
                        onClick = {
                            haptic(Haptic.CLICK)
                            activeTab = TAB_INSTALLED
                        },
                        modifier = Modifier.weight(1f),
                    )
                    TabPill(
                        selected = activeTab == TAB_STORE,
                        icon = Icons.Rounded.Storefront,
                        label = stringResource(R.string.theme_store_tab_online),
                        onClick = {
                            haptic(Haptic.CLICK)
                            activeTab = TAB_STORE
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        if (activeTab == TAB_INSTALLED) {
            if (loadingLocal) {
                item(key = "loading_local") {
                    Box(Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            } else {
                // Section A: 5 Built-in ZeroOne Status Bar Icon Packs
                if (zeroOnePacks.isNotEmpty()) {
                    item(key = "zeroone_builtin_section") {
                        ConnectedGroup(label = stringResource(R.string.theme_store_section_zeroone_statusbar)) {
                            PackGrid(
                                packs = zeroOnePacks,
                                busyId = busyId,
                                statusBarFocus = true,
                                onSelect = { scopePickerPack = it },
                            )
                        }
                    }
                }

                // Section B: Downloaded Store Packs (if any)
                if (storeInstalledPacks.isNotEmpty()) {
                    item(key = "store_installed_section") {
                        ConnectedGroup(label = stringResource(R.string.theme_store_section_downloaded, storeInstalledPacks.size)) {
                            PackGrid(
                                packs = storeInstalledPacks,
                                busyId = busyId,
                                statusBarFocus = false,
                                onSelect = { scopePickerPack = it },
                                onUninstall = ::uninstallPack,
                            )
                        }
                    }
                }

                // Section C: Built-in ROM System Icon Packs (17 RRO families)
                if (rroPacks.isNotEmpty()) {
                    item(key = "rro_packs_section") {
                        ConnectedGroup(label = stringResource(R.string.icon_packs_section_gallery, rroPacks.size)) {
                            PackGrid(
                                packs = rroPacks,
                                busyId = busyId,
                                statusBarFocus = false,
                                onSelect = { scopePickerPack = it },
                            )
                        }
                    }
                }
            }

            item(key = "icon_packs_footer") {
                Text(
                    text = stringResource(R.string.icon_packs_footer),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                )
            }
        } else {
            // Online Axion Theme Store Tab
            item(key = "store_search_and_filters") {
                val colors = MaterialTheme.colorScheme
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = storeQuery,
                        onValueChange = { storeQuery = it },
                        placeholder = { Text(stringResource(R.string.theme_store_search_hint)) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (storeQuery.isNotEmpty()) {
                                IconButton(onClick = { storeQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = null)
                                }
                            } else {
                                IconButton(
                                    enabled = !storeLoading,
                                    onClick = { scope.launch { loadStore(force = true) } },
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(
                            STORE_FILTER_ALL to R.string.theme_store_filter_all,
                            STORE_FILTER_FULL to R.string.theme_store_filter_full,
                            STORE_FILTER_STATUSBAR to R.string.theme_store_filter_statusbar,
                            STORE_FILTER_INSTALLED to R.string.theme_store_filter_installed,
                        ).forEach { (id, labelRes) ->
                            val selected = storeFilter == id
                            Surface(
                                onClick = {
                                    haptic(Haptic.CLICK)
                                    storeFilter = id
                                },
                                shape = CircleShape,
                                color = if (selected) colors.primary else colors.surfaceContainerHigh,
                            ) {
                                Text(
                                    text = stringResource(labelRes),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (storeLoading) {
                item(key = "store_loading") {
                    Box(Modifier.fillMaxWidth().padding(vertical = 36.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            } else if (storeError != null) {
                item(key = "store_error") {
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.theme_store_error_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = storeError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FilledTonalButton(
                                onClick = { scope.launch { loadStore(force = true) } },
                                shape = CircleShape,
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.theme_store_retry))
                            }
                        }
                    }
                }
            } else if (filteredStoreItems.isEmpty()) {
                item(key = "store_empty") {
                    Text(
                        text = stringResource(R.string.theme_store_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp, horizontal = 8.dp),
                    )
                }
            } else {
                item(key = "store_list") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        filteredStoreItems.forEach { item ->
                            StoreCatalogCard(
                                item = item,
                                isInstalling = installingId == item.id,
                                progress = if (installingId == item.id) installProgress else 0f,
                                actionsEnabled = installingId == null && busyId == null,
                                onInstall = { installStoreItem(item) },
                                onApply = {
                                    val installed = packs.firstOrNull { it.unifiedPackage == item.packageName }
                                    if (installed != null) {
                                        scopePickerPack = installed
                                    } else {
                                        scope.launch {
                                            reloadLocal()
                                            packs.firstOrNull { it.unifiedPackage == item.packageName }?.let {
                                                scopePickerPack = it
                                            }
                                        }
                                    }
                                },
                            )
                        }
                    }
                }
            }

            item(key = "store_footer") {
                Text(
                    text = stringResource(R.string.theme_store_source_footer),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                )
            }
        }
    }

    // Per-Scope Apply Dialog ("Apply everywhere", "Status bar only", "Wi-Fi only", "Signal only")
    val targetPack = scopePickerPack
    if (targetPack != null) {
        ApplyScopeDialog(
            pack = targetPack,
            onChoose = { chosenScope ->
                scopePickerPack = null
                applyWithScope(targetPack, chosenScope)
            },
            onUninstall = if (targetPack.isUserUninstallable) {
                {
                    scopePickerPack = null
                    uninstallPack(targetPack)
                }
            } else {
                null
            },
            onDismiss = { scopePickerPack = null },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActiveStatusBarHeroCard(
    summary: ActiveIconSummary?,
    busy: Boolean,
    onResetAll: () -> Unit,
) {
    val tone = rememberTonePair(ExpressiveTone.PRIMARY)
    val colors = MaterialTheme.colorScheme
    val defaultText = stringResource(R.string.icon_packs_default_name)

    Surface(
        shape = RoundedCornerShape(30.dp),
        color = tone.container,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                CookieIconBadge(
                    icon = Icons.Rounded.GridView,
                    containerColor = tone.badge,
                    iconTint = tone.onBadge,
                    lobes = 9,
                    size = 46.dp,
                    iconSize = 22.dp,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.icon_packs_active_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = tone.supporting,
                    )
                    Text(
                        text = summary?.systemLabel ?: summary?.wifiLabel ?: summary?.signalLabel ?: defaultText,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = tone.onContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (summary != null && !summary.isAllDefault) {
                    FilledTonalButton(
                        enabled = !busy,
                        onClick = onResetAll,
                        shape = CircleShape,
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.icon_packs_reset_action))
                    }
                }
            }

            // Realistic Mini Status Bar Preview
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.surface.copy(alpha = 0.80f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "12:30",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PreviewGlyph(summary?.extraPreviews?.getOrNull(2), Icons.Rounded.Bluetooth, colors.onSurface, 18)
                        PreviewGlyph(summary?.extraPreviews?.getOrNull(3), Icons.Rounded.Alarm, colors.onSurface, 18)
                        PreviewGlyph(summary?.wifiPreview, Icons.Rounded.Wifi, colors.primary, 20)
                        PreviewGlyph(summary?.signalPreview, Icons.Rounded.SignalCellularAlt, colors.primary, 20)
                    }
                }
            }

            // Independent slot chips (System / Wi-Fi / Signal)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ExpressiveChip(
                    label = stringResource(R.string.theme_store_slot_system, summary?.systemLabel ?: defaultText),
                    containerColor = tone.badge.copy(alpha = 0.22f),
                    contentColor = tone.onContainer,
                )
                ExpressiveChip(
                    label = stringResource(R.string.theme_store_slot_wifi, summary?.wifiLabel ?: defaultText),
                    containerColor = tone.badge.copy(alpha = 0.22f),
                    contentColor = tone.onContainer,
                )
                ExpressiveChip(
                    label = stringResource(R.string.theme_store_slot_signal, summary?.signalLabel ?: defaultText),
                    containerColor = tone.badge.copy(alpha = 0.22f),
                    contentColor = tone.onContainer,
                )
            }
        }
    }
}

@Composable
private fun TabPill(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) colors.primary else Color.Transparent,
        modifier = modifier.defaultMinSize(minHeight = 44.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PackGrid(
    packs: List<IconPackOption>,
    busyId: String?,
    statusBarFocus: Boolean,
    onSelect: (IconPackOption) -> Unit,
    onUninstall: ((IconPackOption) -> Unit)? = null,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val columns = if (maxWidth >= 600.dp) 3 else 2
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            packs.chunked(columns).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    row.forEach { pack ->
                        IconPackGalleryCard(
                            pack = pack,
                            statusBarFocus = statusBarFocus,
                            applying = busyId == pack.id,
                            enabled = busyId == null,
                            onClick = { onSelect(pack) },
                            onUninstall = if (pack.isUserUninstallable && onUninstall != null) {
                                { onUninstall(pack) }
                            } else {
                                null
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

@Composable
private fun IconPackGalleryCard(
    pack: IconPackOption,
    statusBarFocus: Boolean,
    applying: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    onUninstall: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val (shape, scale) = rememberExpressiveCardShape(interactionSource, baseRadius = 26.dp)
    val selected = pack.isActiveAnywhere

    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = shape,
        color = if (selected) colors.primaryContainer else colors.surfaceContainerHigh,
        border = if (selected) BorderStroke(2.dp, colors.primary) else null,
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = if (statusBarFocus) 126.dp else 148.dp)
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) colors.surface.copy(alpha = 0.55f) else colors.surfaceContainerHighest,
                ) {
                    val tint = if (selected) colors.onPrimaryContainer else colors.onSurface
                    if (statusBarFocus) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PreviewGlyph(pack.wifiPreview, Icons.Rounded.Wifi, tint, 24)
                            PreviewGlyph(pack.signalPreview, Icons.Rounded.SignalCellularAlt, tint, 24)
                        }
                    } else {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PreviewGlyph(pack.wifiPreview ?: pack.previews.getOrNull(0), FALLBACK_PREVIEW_ICONS[0], tint, 20)
                                PreviewGlyph(pack.signalPreview ?: pack.previews.getOrNull(1), FALLBACK_PREVIEW_ICONS[1], tint, 20)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PreviewGlyph(pack.previews.getOrNull(2), FALLBACK_PREVIEW_ICONS[2], tint, 20)
                                PreviewGlyph(pack.previews.getOrNull(3), FALLBACK_PREVIEW_ICONS[3], tint, 20)
                            }
                        }
                    }
                }

                when {
                    applying -> CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                    selected -> Surface(
                        shape = CircleShape,
                        color = colors.primary,
                        modifier = Modifier.size(26.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = colors.onPrimary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    onUninstall != null -> IconButton(
                        onClick = onUninstall,
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = pack.label,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) colors.onPrimaryContainer else colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = packScopeLine(pack),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) colors.onPrimaryContainer.copy(alpha = 0.78f) else colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StoreCatalogCard(
    item: StoreThemeItem,
    isInstalling: Boolean,
    progress: Float,
    actionsEnabled: Boolean,
    onInstall: () -> Unit,
    onApply: () -> Unit,
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val sizeText = remember(item.fileSizeBytes) {
        if (item.fileSizeBytes > 0) Formatter.formatShortFileSize(context, item.fileSizeBytes) else ""
    }

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = colors.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (item.installed) colors.primaryContainer else colors.surfaceContainerHighest,
                    modifier = Modifier.size(46.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (item.hasSystem) Icons.Rounded.Apps else Icons.Rounded.SignalCellularAlt,
                            contentDescription = null,
                            tint = if (item.installed) colors.onPrimaryContainer else colors.primary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val meta = buildList {
                        if (item.author.isNotBlank()) add(item.author)
                        if (sizeText.isNotBlank()) add(sizeText)
                    }.joinToString(" · ")
                    if (meta.isNotEmpty()) {
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (item.installed) {
                    FilledTonalButton(
                        enabled = actionsEnabled,
                        onClick = onApply,
                        shape = CircleShape,
                    ) {
                        Text(stringResource(R.string.theme_store_apply_btn))
                    }
                } else {
                    Button(
                        enabled = actionsEnabled && !isInstalling,
                        onClick = onInstall,
                        shape = CircleShape,
                    ) {
                        Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.theme_store_get_btn))
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (item.hasSystem) {
                    ExpressiveChip(
                        label = stringResource(R.string.icon_packs_scope_system),
                        containerColor = colors.secondaryContainer,
                        contentColor = colors.onSecondaryContainer,
                    )
                }
                if (item.hasWifi) {
                    ExpressiveChip(
                        label = "Wi-Fi",
                        containerColor = colors.tertiaryContainer,
                        contentColor = colors.onTertiaryContainer,
                    )
                }
                if (item.hasSignal) {
                    ExpressiveChip(
                        label = stringResource(R.string.theme_store_tag_signal),
                        containerColor = colors.tertiaryContainer,
                        contentColor = colors.onTertiaryContainer,
                    )
                }
            }

            if (isInstalling) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun ApplyScopeDialog(
    pack: IconPackOption,
    onChoose: (IconApplyScope) -> Unit,
    onUninstall: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val options = buildList {
        if (pack.supportsSystem) {
            add(Triple(IconApplyScope.EVERYWHERE, R.string.theme_store_scope_everywhere, R.string.theme_store_scope_everywhere_summary))
        }
        if (pack.supportsWifi && pack.supportsSignal) {
            add(Triple(IconApplyScope.STATUS_BAR_ONLY, R.string.theme_store_scope_statusbar, R.string.theme_store_scope_statusbar_summary))
        }
        if (pack.supportsWifi) {
            add(Triple(IconApplyScope.WIFI_ONLY, R.string.theme_store_scope_wifi, R.string.theme_store_scope_wifi_summary))
        }
        if (pack.supportsSignal) {
            add(Triple(IconApplyScope.SIGNAL_ONLY, R.string.theme_store_scope_signal, R.string.theme_store_scope_signal_summary))
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = { Text(pack.label, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.theme_store_scope_prompt),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                options.forEach { (scopeOpt, titleRes, summaryRes) ->
                    Surface(
                        onClick = { onChoose(scopeOpt) },
                        shape = RoundedCornerShape(18.dp),
                        color = colors.surfaceContainerHighest,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Text(
                                text = stringResource(titleRes),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurface,
                            )
                            Text(
                                text = stringResource(summaryRes),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
        dismissButton = {
            if (onUninstall != null) {
                TextButton(onClick = onUninstall) {
                    Text(stringResource(R.string.theme_store_uninstall_btn), color = colors.error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel))
            }
        },
    )
}

@Composable
private fun PreviewGlyph(
    bitmap: ImageBitmap?,
    fallback: ImageVector,
    tint: Color,
    sizeDp: Int,
) {
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            colorFilter = ColorFilter.tint(tint),
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(sizeDp.dp),
        )
    } else {
        Icon(
            imageVector = fallback,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(sizeDp.dp),
        )
    }
}

@Composable
private fun packScopeLine(pack: IconPackOption): String {
    val parts = ArrayList<String>(4)
    if (pack.supportsSystem) parts.add(stringResource(R.string.icon_packs_scope_system))
    if (pack.supportsWifi && pack.supportsSignal) {
        parts.add(stringResource(R.string.icon_packs_scope_status_bar))
    } else {
        if (pack.supportsWifi) parts.add("Wi-Fi")
        if (pack.supportsSignal) parts.add(stringResource(R.string.theme_store_tag_signal))
    }
    if (pack.supportsSettings) parts.add(stringResource(R.string.icon_packs_scope_settings))
    return parts.joinToString(" · ")
}

/**
 * SystemUI reads both the icon mode (IconManager.kt, NotificationIconsInteractor) and the legacy
 * statusbar_colored_icons switch (NotificationIconContainer, which skips the tint for app icons),
 * so keep them in step.
 */
private fun readColoredNotifIcons(context: android.content.Context): Boolean {
    val cr = context.contentResolver
    val mode = Settings.System.getInt(cr, Settings.System.STATUSBAR_NOTIFICATION_ICON_MODE, -1)
    if (mode >= 0) return mode == Settings.System.STATUSBAR_NOTIFICATION_ICON_MODE_APP_ICONS
    return Settings.System.getInt(cr, Settings.System.STATUSBAR_COLORED_ICONS, 0) == 1
}

private fun writeColoredNotifIcons(context: android.content.Context, on: Boolean): Boolean {
    val cr = context.contentResolver
    return runCatching {
        Settings.System.putInt(
            cr,
            Settings.System.STATUSBAR_NOTIFICATION_ICON_MODE,
            if (on) Settings.System.STATUSBAR_NOTIFICATION_ICON_MODE_APP_ICONS
            else Settings.System.STATUSBAR_NOTIFICATION_ICON_MODE_ICONS,
        )
        Settings.System.putInt(cr, Settings.System.STATUSBAR_COLORED_ICONS, if (on) 1 else 0)
    }.isSuccess
}
