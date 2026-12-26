/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub

import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import org.zeroone.hub.screens.AUTO_START_TAB
import org.zeroone.hub.screens.AdBlockAppsScreen
import org.zeroone.hub.screens.AdBlockFixScreen
import org.zeroone.hub.screens.AdBlockListsScreen
import org.zeroone.hub.screens.AdBlockLogScreen
import org.zeroone.hub.screens.AdBlockRulesScreen
import org.zeroone.hub.screens.AdBlockScreen
import org.zeroone.hub.screens.AboutScreen
import org.zeroone.hub.screens.AppRulesAppScreen
import org.zeroone.hub.screens.AppRulesScreen
import org.zeroone.hub.screens.AppSpoofScreen
import org.zeroone.hub.screens.AutoBrightnessCurveScreen
import org.zeroone.hub.screens.BackArrowStyleScreen
import org.zeroone.hub.screens.BatteryIconStyleScreen
import org.zeroone.hub.screens.ChargingHistoryScreen
import org.zeroone.hub.screens.ClipboardGuardScreen
import org.zeroone.hub.screens.ClipboardHistoryScreen
import org.zeroone.hub.screens.DeviceCareScreen
import org.zeroone.hub.screens.DisplayAndAodStudioScreen
import org.zeroone.hub.screens.DisplayColorScreen
import org.zeroone.hub.screens.DualAppsScreen
import org.zeroone.hub.screens.RootScreen
import org.zeroone.hub.screens.DynamicIslandStyleScreen
import org.zeroone.hub.screens.FontsScreen
import org.zeroone.hub.screens.GesturesAndScreenshotScreen
import org.zeroone.hub.screens.HapticsStudioScreen
import org.zeroone.hub.screens.HeadsUpScreen
import org.zeroone.hub.screens.HotspotGuardScreen
import org.zeroone.hub.screens.IconPacksScreen
import org.zeroone.hub.screens.IdleDrainScreen
import org.zeroone.hub.screens.LockStudioScreen
import org.zeroone.hub.screens.LyricsScreen
import org.zeroone.hub.screens.MonetEngineScreen
import org.zeroone.hub.screens.NetworkSpeedScreen
import org.zeroone.hub.screens.NotificationFilterScreen
import org.zeroone.hub.screens.NotificationVaultScreen
import org.zeroone.hub.screens.PerfProfilesScreen
import org.zeroone.hub.screens.PrivacyRadarScreen
import org.zeroone.hub.screens.ProfileBackupScreen
import org.zeroone.hub.screens.QsCustomizerScreen
import org.zeroone.hub.screens.QsStyleScreen
import org.zeroone.hub.screens.RecentsStyleScreen
import org.zeroone.hub.screens.ReVancedScreen
import org.zeroone.hub.screens.SecurityGuardStudioScreen
import org.zeroone.hub.screens.SettingsStyleScreen
import org.zeroone.hub.screens.SleepModeScreen
import org.zeroone.hub.screens.Smart5gScreen
import org.zeroone.hub.screens.SoundAndCallStudioScreen
import org.zeroone.hub.screens.VolumePanelStyleScreen
import org.zeroone.hub.screens.ZeroFreezeScreen
import org.zeroone.hub.screens.AnimationsScreen
import org.zeroone.hub.screens.BootAnimationScreen
import org.zeroone.hub.screens.ChangelogScreen
import org.zeroone.hub.screens.FeaturePageScreen
import org.zeroone.hub.screens.HomeScreen
import org.zeroone.hub.screens.InterfaceCategoryScreen
import org.zeroone.hub.screens.PrivacyCategoryScreen
import org.zeroone.hub.screens.SystemCategoryScreen
import org.zeroone.hub.screens.IntegrityScreen
import org.zeroone.hub.screens.KeyboxExclusionsScreen
import org.zeroone.hub.screens.Routes
import org.zeroone.hub.screens.SearchScreen
import org.zeroone.hub.screens.WeatherScreen
import org.zeroone.hub.ui.HubFloatingCapsuleDock
import org.zeroone.hub.ui.ZeroOneHubTheme

class HubActivity : ComponentActivity() {
    companion object {
        const val EXTRA_PAGE = "org.zeroone.hub.extra.PAGE"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        PifRefreshJob.schedule(this)
        setContent {
            ZeroOneHubTheme {
                val nav = rememberNavController()
                val back: () -> Unit = { if (!nav.popBackStack()) finish() }
                // Settings opens a page directly (ZeroOneHubLink: org.zeroone.hub.extra.PAGE),
                // e.g. "feature/qs" or "integrity"; back from it returns to the Hub's home
                val tileRoute = remember {
                    val comp = intent?.getParcelableExtra(Intent.EXTRA_COMPONENT_NAME, ComponentName::class.java)
                    when (comp?.className) {
                        "org.zeroone.hub.tiles.SleepModeTileService" -> Routes.SLEEP_MODE
                        "org.zeroone.hub.tiles.ZeroFreezeTileService" -> Routes.ZERO_FREEZE
                        "org.zeroone.hub.tiles.PerfProfileTileService" -> Routes.PERF_PROFILES
                        "org.zeroone.hub.tiles.ClipboardHistoryTileService" -> Routes.CLIPBOARD_HISTORY
                        "org.zeroone.hub.tiles.AdBlockTileService" -> Routes.AD_BLOCK
                        "org.zeroone.hub.tiles.PrivateDnsTileService" -> Routes.SECURITY_GUARD
                        "org.zeroone.hub.tiles.NfcAutoOffTileService" -> Routes.SECURITY_GUARD
                        "org.zeroone.hub.tiles.SmartPixelsTileService" -> Routes.DISPLAY_AOD_STUDIO
                        "org.zeroone.hub.tiles.CaffeineTileService" -> Routes.DISPLAY_AOD_STUDIO
                        else -> null
                    }
                }
                val page = remember { tileRoute ?: intent?.getStringExtra(EXTRA_PAGE) }
                val startRoute = when (page) {
                    Routes.ICON_PACKS -> Routes.ICON_PACKS
                    Routes.LOCK_STUDIO -> Routes.LOCK_STUDIO
                    Routes.CHARGING_HISTORY -> Routes.CHARGING_HISTORY
                    Routes.IDLE_DRAIN -> Routes.IDLE_DRAIN
                    Routes.SLEEP_MODE -> Routes.SLEEP_MODE
                    Routes.ZERO_FREEZE -> Routes.ZERO_FREEZE
                    Routes.PERF_PROFILES -> Routes.PERF_PROFILES
                    Routes.CLIPBOARD_HISTORY -> Routes.CLIPBOARD_HISTORY
                    Routes.SECURITY_GUARD -> Routes.SECURITY_GUARD
                    Routes.DISPLAY_AOD_STUDIO -> Routes.DISPLAY_AOD_STUDIO
                    Routes.SOUND_CALL_STUDIO -> Routes.SOUND_CALL_STUDIO
                    Routes.GESTURES_STUDIO -> Routes.GESTURES_STUDIO
                    Routes.DEVICE_CARE -> Routes.DEVICE_CARE
                    else -> Routes.HOME
                }
                LaunchedEffect(page) {
                    if (page != null && page != Routes.HOME && page != startRoute) {
                        runCatching { nav.navigate(page) }
                    }
                }
                val dockRoutes = remember {
                    setOf(Routes.HOME, Routes.CAT_INTERFACE, Routes.CAT_PRIVACY, Routes.CAT_SYSTEM)
                }
                val currentEntry by nav.currentBackStackEntryAsState()
                val currentRoute = currentEntry?.destination?.route
                val navigateTopTab: (String) -> Unit = { target ->
                    if (target != currentRoute) {
                        nav.navigate(target) {
                            popUpTo(Routes.HOME) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                }
                val openRoute: (String) -> Unit = { target ->
                    if (target in dockRoutes) {
                        navigateTopTab(target)
                    } else {
                        nav.navigate(target)
                    }
                }
                val openRules: (String?) -> Unit = { nav.navigate(Routes.appRules(it)) }
                val openRulesFor: (String) -> Unit = { nav.navigate(Routes.appRulesApp(it)) }
                val openQsLink: (String) -> Unit = { target ->
                    when (target) {
                        Routes.QS_CUSTOMIZER -> nav.navigate(Routes.QS_CUSTOMIZER)
                        "heads_up" -> nav.navigate(Routes.HEADS_UP)
                        "monet" -> nav.navigate(Routes.MONET)
                        "dynamic_island_style" -> nav.navigate(Routes.DYNAMIC_ISLAND_STYLE)
                        else -> nav.navigate(Routes.feature(target))
                    }
                }
                Box(modifier = Modifier.fillMaxSize()) {
                    NavHost(navController = nav, startDestination = startRoute) {
                        // Opened from Settings: the arrow goes back there
                        composable(Routes.HOME) {
                            HomeScreen(
                                onOpen = openRoute,
                                onSearch = { nav.navigate(Routes.SEARCH) },
                                onBack = { finish() },
                            )
                        }
                        composable(Routes.CAT_INTERFACE) {
                            InterfaceCategoryScreen(
                                onOpen = openRoute,
                                onSearch = { nav.navigate(Routes.SEARCH) },
                                onBack = null,
                            )
                        }
                        composable(Routes.CAT_PRIVACY) {
                            PrivacyCategoryScreen(
                                onOpen = openRoute,
                                onSearch = { nav.navigate(Routes.SEARCH) },
                                onBack = null,
                            )
                        }
                        composable(Routes.CAT_SYSTEM) {
                            SystemCategoryScreen(
                                onOpen = openRoute,
                                onSearch = { nav.navigate(Routes.SEARCH) },
                                onBack = null,
                            )
                        }
                    composable(Routes.SEARCH) {
                        SearchScreen(
                            onOpen = { route, focus ->
                                val target = if (focus != null && route.startsWith("feature/")) {
                                    "$route?focus=${Uri.encode(focus)}"
                                } else {
                                    route
                                }
                                runCatching { nav.navigate(target) }
                            },
                            onBack = back,
                        )
                    }
                    composable(Routes.BOOT_ANIMATION) { BootAnimationScreen(onBack = back) }
                    composable(Routes.INTEGRITY) {
                        IntegrityScreen(
                            onBack = back,
                            onOpenExclusions = { nav.navigate(Routes.KEYBOX_EXCLUSIONS) },
                            onOpenAppSpoof = { nav.navigate(Routes.APP_SPOOF) },
                        )
                    }
                    composable(Routes.KEYBOX_EXCLUSIONS) { KeyboxExclusionsScreen(onBack = back) }
                    composable(Routes.ANIMATIONS) { AnimationsScreen(onBack = back) }
                    composable(Routes.ABOUT) {
                        AboutScreen(
                            onOpenChangelog = { nav.navigate(Routes.CHANGELOG) },
                            onBack = back,
                        )
                    }
                    composable(Routes.DUAL_APPS) { DualAppsScreen(onBack = back) }
                    composable(Routes.ROOT) { RootScreen(onBack = back) }
                    composable(Routes.QS_STYLE) { QsStyleScreen(onOpen = openQsLink, onBack = back) }
                    // Its settings are on the Quick Settings page now
                    composable(Routes.QS_ADVANCED) { QsStyleScreen(onOpen = openQsLink, onBack = back) }
                    composable(Routes.QS_CUSTOMIZER) { QsCustomizerScreen(onBack = back) }
                    composable(Routes.BATTERY_ICON_STYLE) { BatteryIconStyleScreen(onBack = back) }
                    composable(Routes.DYNAMIC_ISLAND_STYLE) {
                        DynamicIslandStyleScreen(
                            onOpenLiveStatus = { nav.navigate(Routes.feature("dynamic_bar")) },
                            onOpenLyrics = { nav.navigate(Routes.LYRICS) },
                            onBack = back,
                        )
                    }
                    composable(Routes.VOLUME_PANEL_STYLE) { VolumePanelStyleScreen(onBack = back) }
                    composable(Routes.BACK_ARROW_STYLE) { BackArrowStyleScreen(onBack = back) }
                    composable(Routes.LOCK_STUDIO) { LockStudioScreen(onBack = back) }
                    composable(Routes.FONTS) { FontsScreen(onBack = back) }
                    composable(Routes.ICON_PACKS) { IconPacksScreen(onBack = back) }
                    composable(Routes.SETTINGS_STYLE) {
                        SettingsStyleScreen(
                            onOpenIconPacks = { nav.navigate(Routes.ICON_PACKS) },
                            onBack = back,
                        )
                    }
                    composable(Routes.MONET) {
                        MonetEngineScreen(
                            onOpenGradients = { nav.navigate(Routes.feature("gradients")) },
                            onBack = back,
                        )
                    }
                    composable(Routes.LYRICS) { LyricsScreen(onBack = back) }
                    composable(Routes.HEADS_UP) { HeadsUpScreen(onBack = back) }
                    composable(Routes.NETWORK_SPEED) { NetworkSpeedScreen(onBack = back) }
                    composable(Routes.REVANCED) { ReVancedScreen(onBack = back) }
                    composable(Routes.AD_BLOCK) { AdBlockScreen(onOpen = { nav.navigate(it) }, onBack = back) }
                    composable(Routes.AD_BLOCK_FIX) { AdBlockFixScreen(onBack = back) }
                    composable(Routes.AD_BLOCK_APPS) { AdBlockAppsScreen(onBack = back) }
                    composable(Routes.AD_BLOCK_RULES) { AdBlockRulesScreen(onBack = back) }
                    composable(Routes.AD_BLOCK_LOG) { AdBlockLogScreen(onBack = back) }
                    composable(Routes.AD_BLOCK_LISTS) { AdBlockListsScreen(onBack = back) }
                    composable(Routes.APP_SPOOF) { AppSpoofScreen(onBack = back) }
                    composable(Routes.AUTO_BRIGHTNESS_CURVE) { AutoBrightnessCurveScreen(onBack = back) }
                    composable(Routes.HAPTICS_STUDIO) { HapticsStudioScreen(onBack = back) }
                    composable(Routes.RECENTS_STYLE) { RecentsStyleScreen(onBack = back) }
                    composable(Routes.APP_REFRESH_RATE) { AppRulesScreen("display", openRulesFor, back) }
                    composable(Routes.PROFILE_BACKUP) { ProfileBackupScreen(onBack = back) }
                    composable(Routes.NETWORK_FIREWALL) { AppRulesScreen("network", openRulesFor, back) }
                    composable(Routes.CLIPBOARD_GUARD) {
                        ClipboardGuardScreen(
                            onOpenAppRules = { openRules("privacy") },
                            onOpenHistory = { nav.navigate(Routes.CLIPBOARD_HISTORY) },
                            onBack = back,
                        )
                    }
                    composable(Routes.DISPLAY_COLOR) { DisplayColorScreen(onOpenAppRules = { openRules("display") }, onBack = back) }
                    composable(Routes.SMART_APP_DISPLAY) { AppRulesScreen("display", openRulesFor, back) }
                    composable(Routes.NOTIFICATION_FILTER) { NotificationFilterScreen(onOpenAppRules = { openRules("notifications") }, onBack = back) }
                    composable(Routes.BUTTON_ACTIONS) {
                        GesturesAndScreenshotScreen(
                            onOpenClipboardHistory = { nav.navigate(Routes.CLIPBOARD_HISTORY) },
                            onBack = back,
                        )
                    }
                    composable(Routes.CHARGING_HISTORY) { ChargingHistoryScreen(onBack = back) }
                    composable(Routes.IDLE_DRAIN) {
                        IdleDrainScreen(
                            onOpenChargingHistory = { nav.navigate(Routes.CHARGING_HISTORY) },
                            onBack = back,
                        )
                    }
                    composable(Routes.SLEEP_MODE) { SleepModeScreen(onBack = back) }
                    composable(Routes.SMART_5G) { Smart5gScreen(onBack = back) }
                    composable(Routes.HOTSPOT_GUARD) { HotspotGuardScreen(onBack = back) }
                    composable(Routes.AUTO_START) { AppRulesScreen(AUTO_START_TAB, openRulesFor, back) }
                    composable(Routes.ZERO_FREEZE) { ZeroFreezeScreen(onOpenAppRules = { openRules("battery") }, onBack = back) }
                    composable(Routes.APP_DPI) { AppRulesScreen("display", openRulesFor, back) }
                    composable(Routes.PERF_PROFILES) { PerfProfilesScreen(onBack = back) }
                    composable(Routes.SENSOR_BLOCKER) { AppRulesScreen("privacy", openRulesFor, back) }
                    composable(Routes.NOTIF_VAULT) { NotificationVaultScreen(onBack = back) }
                    composable(Routes.CLIPBOARD_HISTORY) { ClipboardHistoryScreen(onBack = back) }
                    composable(Routes.PRIVACY_RADAR) { PrivacyRadarScreen(onBack = back) }
                    composable(Routes.SECURITY_GUARD) { SecurityGuardStudioScreen(onOpenAppRules = { openRules(null) }, onBack = back) }
                    composable(Routes.DISPLAY_AOD_STUDIO) { DisplayAndAodStudioScreen(onOpenAppRules = { openRules("display") }, onBack = back) }
                    composable(Routes.SOUND_CALL_STUDIO) { SoundAndCallStudioScreen(onBack = back) }
                    composable(Routes.GESTURES_STUDIO) {
                        GesturesAndScreenshotScreen(
                            onOpenClipboardHistory = { nav.navigate(Routes.CLIPBOARD_HISTORY) },
                            onBack = back,
                        )
                    }
                    composable(Routes.DEVICE_CARE) { DeviceCareScreen(onBack = back) }
                    composable(
                        Routes.APP_RULES,
                        arguments = listOf(
                            navArgument("filter") {
                                type = NavType.StringType
                                nullable = true
                                defaultValue = null
                            },
                        ),
                    ) { entry -> AppRulesScreen(entry.arguments?.getString("filter"), openRulesFor, back) }
                    composable(
                        Routes.APP_RULES_APP,
                        arguments = listOf(navArgument("pkg") { type = NavType.StringType }),
                    ) { entry -> AppRulesAppScreen(entry.arguments?.getString("pkg").orEmpty(), back) }
                    composable(Routes.CHANGELOG) { ChangelogScreen(onBack = back) }
                    composable(
                        Routes.FEATURE,
                        arguments = listOf(
                            navArgument("id") { type = NavType.StringType },
                            navArgument("focus") {
                                type = NavType.StringType
                                nullable = true
                                defaultValue = null
                            },
                        ),
                    ) { entry ->
                        val id = entry.arguments?.getString("id").orEmpty()
                        val focus = entry.arguments?.getString("focus")
                        when (id) {
                            "heads_up" -> HeadsUpScreen(onBack = back)
                            "live_status", "dynamic_island" -> DynamicIslandStyleScreen(
                                onOpenLiveStatus = { nav.navigate(Routes.feature("dynamic_bar")) },
                                onOpenLyrics = { nav.navigate(Routes.LYRICS) },
                                onBack = back,
                            )
                            "network_speed" -> NetworkSpeedScreen(onBack = back)
                            "revanced" -> ReVancedScreen(onBack = back)
                            "icon_packs" -> IconPacksScreen(onBack = back)
                            "weather" -> WeatherScreen(onBack = back)
                            "monet" -> MonetEngineScreen(
                                onOpenGradients = { nav.navigate(Routes.feature("gradients")) },
                                onBack = back,
                            )
                            "qs" -> QsStyleScreen(onOpen = openQsLink, onBack = back)
                            else -> FeaturePageScreen(
                                pageId = id,
                                focus = focus,
                                onOpen = { target ->
                                    when (target) {
                                        "heads_up" -> nav.navigate(Routes.HEADS_UP)
                                        "monet" -> nav.navigate(Routes.MONET)
                                        "dynamic_island_style" -> nav.navigate(Routes.DYNAMIC_ISLAND_STYLE)
                                        else -> nav.navigate(Routes.feature(target))
                                    }
                                },
                                onBack = back,
                            )
                        }
                    }
                    }
                    if (currentRoute in dockRoutes) {
                        HubFloatingCapsuleDock(
                            currentRoute = currentRoute,
                            onSelectRoute = navigateTopTab,
                            modifier = Modifier.align(Alignment.BottomCenter),
                        )
                    }
                }
            }
        }
    }
}
