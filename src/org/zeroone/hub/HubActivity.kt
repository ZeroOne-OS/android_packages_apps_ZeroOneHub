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
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import org.zeroone.hub.data.FeatureSpec
import org.zeroone.hub.data.HubMenu
import org.zeroone.hub.data.rememberHubMenu
import org.zeroone.hub.screens.AboutScreen
import org.zeroone.hub.screens.AdBlockAppsScreen
import org.zeroone.hub.screens.AdBlockFixScreen
import org.zeroone.hub.screens.AdBlockListsScreen
import org.zeroone.hub.screens.AdBlockLogScreen
import org.zeroone.hub.screens.AdBlockRulesScreen
import org.zeroone.hub.screens.AdBlockScreen
import org.zeroone.hub.screens.AdaptiveToneScreen
import org.zeroone.hub.screens.AlwaysOnScreen
import org.zeroone.hub.screens.AmbientPictureScreen
import org.zeroone.hub.screens.AnimationSpeedScreen
import org.zeroone.hub.screens.AppAnimationsScreen
import org.zeroone.hub.screens.AppRulesAppScreen
import org.zeroone.hub.screens.AppRulesScreen
import org.zeroone.hub.screens.AppSpoofScreen
import org.zeroone.hub.screens.AutoBrightnessCurveScreen
import org.zeroone.hub.screens.BackArrowStyleScreen
import org.zeroone.hub.screens.BackTapScreen
import org.zeroone.hub.screens.BatteryAlertsScreen
import org.zeroone.hub.screens.BatteryIconStyleScreen
import org.zeroone.hub.screens.BatteryLineScreen
import org.zeroone.hub.screens.BlockedNumbersScreen
import org.zeroone.hub.screens.BootAnimationScreen
import org.zeroone.hub.screens.CallsScreen
import org.zeroone.hub.screens.Changelog
import org.zeroone.hub.screens.ChangelogScreen
import org.zeroone.hub.screens.ChargingAnimationScreen
import org.zeroone.hub.screens.ChargingHistoryScreen
import org.zeroone.hub.screens.ClipboardGuardScreen
import org.zeroone.hub.screens.ClipboardHistoryScreen
import org.zeroone.hub.screens.DisplayColorScreen
import org.zeroone.hub.screens.DualAppsScreen
import org.zeroone.hub.screens.DynamicIslandStyleScreen
import org.zeroone.hub.screens.EdgeSwipesScreen
import org.zeroone.hub.screens.ExtraDimScreen
import org.zeroone.hub.screens.FeaturePageScreen
import org.zeroone.hub.screens.FontsScreen
import org.zeroone.hub.screens.HapticsStudioScreen
import org.zeroone.hub.screens.HardwareButtonsScreen
import org.zeroone.hub.screens.HeadphonesScreen
import org.zeroone.hub.screens.HeadsUpScreen
import org.zeroone.hub.screens.FIRST_TAB
import org.zeroone.hub.screens.HomeBar
import org.zeroone.hub.screens.HomeScreen
import org.zeroone.hub.screens.WifiRegionScreen
import org.zeroone.hub.screens.HotspotGuardScreen
import org.zeroone.hub.screens.IconPacksScreen
import org.zeroone.hub.screens.IdleDrainScreen
import org.zeroone.hub.screens.IntegrityScreen
import org.zeroone.hub.screens.KeyboxExclusionsScreen
import org.zeroone.hub.screens.LockInfoScreen
import org.zeroone.hub.screens.LockSoundsScreen
import org.zeroone.hub.screens.LockStudioScreen
import org.zeroone.hub.screens.LyricsScreen
import org.zeroone.hub.screens.MonetEngineScreen
import org.zeroone.hub.screens.MonoBalanceScreen
import org.zeroone.hub.screens.MotionCuesScreen
import org.zeroone.hub.screens.MotionGesturesScreen
import org.zeroone.hub.screens.NetworkSpeedScreen
import org.zeroone.hub.screens.NotificationFilterScreen
import org.zeroone.hub.screens.NotificationStyleScreen
import org.zeroone.hub.screens.NotificationVaultScreen
import org.zeroone.hub.screens.PerfAppsScreen
import org.zeroone.hub.screens.PerfProfilesScreen
import org.zeroone.hub.screens.PrivacyRadarScreen
import org.zeroone.hub.screens.PrivateDnsScreen
import org.zeroone.hub.screens.ProfileBackupScreen
import org.zeroone.hub.screens.QsCustomizerScreen
import org.zeroone.hub.screens.QsHeaderScreen
import org.zeroone.hub.screens.QsOpeningScreen
import org.zeroone.hub.screens.QsSlidersScreen
import org.zeroone.hub.screens.QsStyleScreen
import org.zeroone.hub.screens.RadioOffScreen
import org.zeroone.hub.screens.ReVancedScreen
import org.zeroone.hub.screens.RecentsStyleScreen
import org.zeroone.hub.screens.RootScreen
import org.zeroone.hub.screens.Routes
import org.zeroone.hub.screens.ScreenPowerScreen
import org.zeroone.hub.screens.ScreenshotsScreen
import org.zeroone.hub.screens.ScrollAnimationScreen
import org.zeroone.hub.screens.SearchScreen
import org.zeroone.hub.screens.SettingsStyleScreen
import org.zeroone.hub.screens.SleepModeScreen
import org.zeroone.hub.screens.Smart5gScreen
import org.zeroone.hub.screens.SmartPixelsScreen
import org.zeroone.hub.screens.StorageScreen
import org.zeroone.hub.screens.Subject
import org.zeroone.hub.screens.SubjectScreen
import org.zeroone.hub.screens.SystemLookScreen
import org.zeroone.hub.screens.VolumePanelStyleScreen
import org.zeroone.hub.screens.VolumeStepsScreen
import org.zeroone.hub.screens.WakelocksScreen
import org.zeroone.hub.screens.FingerprintAppsScreen
import org.zeroone.hub.screens.PowerMenuScreen
import org.zeroone.hub.screens.OnlineWallpaperScreen
import org.zeroone.hub.screens.SeparateSoundScreen
import org.zeroone.hub.screens.UdfpsLookScreen
import org.zeroone.hub.screens.WeatherScreen
import org.zeroone.hub.screens.WeeklyRestartScreen
import org.zeroone.hub.screens.ZeroFreezeScreen
import org.zeroone.hub.ui.ZeroOneHubTheme
import org.zeroone.support.expressive.LocalAnimationsEnabled
import org.zeroone.support.expressive.LocalFieldTone
import org.zeroone.support.expressive.ZeroOneFrame
import org.zeroone.support.expressive.rememberGrounds

private val NavSlideSpec = tween<IntOffset>(durationMillis = 260, easing = FastOutSlowInEasing)
private val NavFadeSpec = tween<Float>(durationMillis = 260, easing = FastOutSlowInEasing)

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
                // Settings, a tile or a notification can ask for a page (ZeroOneHubLink:
                // org.zeroone.hub.extra.PAGE), e.g. "subject/shade" or "integrity"; back from it
                // returns to where it was opened
                val asked = remember {
                    (tilePage() ?: intent?.getStringExtra(EXTRA_PAGE))?.let { Routes.now(it) }
                        ?.takeIf { it != Routes.HOME }
                }
                val start = if (asked != null && Subject.ofPage(asked) != null) asked else Routes.HOME
                // Only once: when the activity is made anew, the pages opened since come back
                var arrived by rememberSaveable { mutableStateOf(asked == null || start == asked) }
                LaunchedEffect(Unit) {
                    if (!arrived && asked != null) {
                        arrived = true
                        runCatching { nav.navigate(asked) { popUpTo(Routes.HOME) { inclusive = true } } }
                    }
                }
                val entry by nav.currentBackStackEntryAsState()
                var tab by rememberSaveable { mutableStateOf(FIRST_TAB) }
                val hasTabs = rememberHubMenu() == HubMenu.TABS
                val bar: (@Composable () -> Unit)? = if (hasTabs && entry?.destination?.route == Routes.HOME) {
                    { HomeBar(tab, onTab = { tab = it }) }
                } else {
                    null
                }
                val animate = LocalAnimationsEnabled.current
                val pageGround = rememberGrounds().page
                ZeroOneFrame(key = entry?.id, bottomBar = bar) {
                    NavHost(
                        navController = nav,
                        startDestination = start,
                        modifier = Modifier.background(pageGround),
                        enterTransition = {
                            if (animate) {
                                slideIntoContainer(
                                    towards = AnimatedContentTransitionScope.SlideDirection.Start,
                                    animationSpec = NavSlideSpec,
                                )
                            } else {
                                EnterTransition.None
                            }
                        },
                        exitTransition = {
                            if (animate) {
                                slideOutOfContainer(
                                    towards = AnimatedContentTransitionScope.SlideDirection.Start,
                                    animationSpec = NavSlideSpec,
                                    targetOffset = { it / 4 },
                                ) + fadeOut(animationSpec = NavFadeSpec, targetAlpha = 0.65f)
                            } else {
                                ExitTransition.None
                            }
                        },
                        popEnterTransition = {
                            if (animate) {
                                slideIntoContainer(
                                    towards = AnimatedContentTransitionScope.SlideDirection.End,
                                    animationSpec = NavSlideSpec,
                                    initialOffset = { it / 4 },
                                ) + fadeIn(animationSpec = NavFadeSpec, initialAlpha = 0.65f)
                            } else {
                                EnterTransition.None
                            }
                        },
                        popExitTransition = {
                            if (animate) {
                                slideOutOfContainer(
                                    towards = AnimatedContentTransitionScope.SlideDirection.End,
                                    animationSpec = NavSlideSpec,
                                )
                            } else {
                                ExitTransition.None
                            }
                        },
                    ) {
                        page(Routes.HOME) {
                            HomeScreen(
                                onOpen = { nav.navigate(it) },
                                onSearch = { nav.navigate(Routes.SEARCH) },
                                onBack = back,
                                tab = tab.takeIf { hasTabs },
                                onTab = { tab = it },
                            )
                        }
                        page(Routes.SEARCH) { SearchScreen(onOpen = { route, focus -> nav.openResult(route, focus) }, onBack = back) }
                        focusPage(Routes.SUBJECT) { id, focus ->
                            val subject = Subject.of(id)
                            if (subject == null) {
                                HomeScreen(
                                    onOpen = { nav.navigate(it) },
                                    onSearch = { nav.navigate(Routes.SEARCH) },
                                    onBack = back,
                                )
                            } else {
                                InSubject(subject) { SubjectScreen(subject, focus, onOpen = { nav.navigate(it) }, onBack = back) }
                            }
                        }
                        focusPage(Routes.FEATURE) { id, focus ->
                            val context = LocalContext.current
                            val subject = remember(id) { Subject.of(FeatureSpec.page(context, id)?.subject) }
                            InSubject(subject) {
                                FeaturePageScreen(
                                    pageId = id,
                                    focus = focus,
                                    onOpen = { nav.navigate(Routes.now(it)) },
                                    onBack = back,
                                )
                            }
                        }
                        batteryPages(nav, back)
                        soundPages(back)
                        displayPages(back)
                        networkPages(back)
                        lockPages(nav, back)
                        barPages(nav, back)
                        themePages(nav, back)
                        notificationPages(nav, back)
                        shadePages(nav, back)
                        motionPages(back)
                        gesturePages(nav, back)
                        appPages(nav, back)
                        privacyPages(nav, back)
                        phonePages(nav, back)
                    }
                }
            }
        }
    }

    /** The page of the tile whose name was held, or null. */
    private fun tilePage(): String? =
        when (intent?.getParcelableExtra(Intent.EXTRA_COMPONENT_NAME, ComponentName::class.java)?.className) {
            "org.zeroone.hub.tiles.SleepModeTileService" -> Routes.SLEEP_MODE
            "org.zeroone.hub.tiles.ZeroFreezeTileService" -> Routes.ZERO_FREEZE
            "org.zeroone.hub.tiles.PerfProfileTileService" ->
                if (org.zeroone.hub.data.ZeroEngineGames.launchIntent(this) != null) {
                    Routes.subject(Subject.BATTERY)
                } else {
                    Routes.PERF_PROFILES
                }
            "org.zeroone.hub.tiles.ClipboardHistoryTileService" -> Routes.CLIPBOARD_HISTORY
            "org.zeroone.hub.tiles.AdBlockTileService" -> Routes.AD_BLOCK
            "org.zeroone.hub.tiles.PrivateDnsTileService" -> Routes.PRIVATE_DNS
            "org.zeroone.hub.tiles.NfcAutoOffTileService" -> Routes.RADIO_OFF
            "org.zeroone.hub.tiles.SmartPixelsTileService" -> Routes.SMART_PIXELS
            "org.zeroone.hub.tiles.MotionCuesTileService" -> Routes.MOTION_CUES
            "org.zeroone.hub.tiles.CaffeineTileService" -> Routes.subject(Subject.DISPLAY)
            else -> null
        }
}

/** Shows [content] in the color of [subject]. */
@Composable
private fun InSubject(subject: Subject?, content: @Composable () -> Unit) {
    if (subject == null) content() else CompositionLocalProvider(LocalFieldTone provides subject.tone, content = content)
}

/** A page in the color of the subject it belongs to. */
private fun NavGraphBuilder.page(
    route: String,
    arguments: List<NamedNavArgument> = emptyList(),
    subject: Subject? = Subject.ofPage(route),
    content: @Composable (NavBackStackEntry) -> Unit,
) = composable(route, arguments = arguments) { entry -> InSubject(subject) { content(entry) } }

/** A page with an id, and a setting on it to scroll to when it was opened from the search. */
private fun NavGraphBuilder.focusPage(route: String, content: @Composable (id: String, focus: String?) -> Unit) =
    page(
        route,
        arguments = listOf(navArgument("id") { type = NavType.StringType }, optionalText("focus")),
    ) { entry -> content(entry.arguments?.getString("id").orEmpty(), entry.arguments?.getString("focus")) }

private fun optionalText(name: String) = navArgument(name) {
    type = NavType.StringType
    nullable = true
    defaultValue = null
}

private fun NavController.openResult(route: String, focus: String?) {
    val takesFocus = route.startsWith("feature/") || route.startsWith("subject/")
    runCatching { navigate(if (focus != null && takesFocus) "$route?focus=${Uri.encode(focus)}" else route) }
}

private fun NavGraphBuilder.batteryPages(nav: NavController, back: () -> Unit) {
    page(Routes.PERF_PROFILES) { PerfProfilesScreen(onBack = back) }
    page(Routes.PERF_APPS) { PerfAppsScreen(onBack = back) }
    page(Routes.IDLE_DRAIN) {
        IdleDrainScreen(onOpenChargingHistory = { nav.navigate(Routes.CHARGING_HISTORY) }, onBack = back)
    }
    page(Routes.CHARGING_HISTORY) { ChargingHistoryScreen(onBack = back) }
    page(Routes.ZERO_FREEZE) {
        ZeroFreezeScreen(onOpenAppRules = { nav.navigate(Routes.appRules("battery")) }, onBack = back)
    }
    page(Routes.SLEEP_MODE) { SleepModeScreen(onBack = back) }
    page(Routes.BATTERY_ALERTS) { BatteryAlertsScreen(onBack = back) }
    page(Routes.WAKELOCKS) { WakelocksScreen(onBack = back) }
}

private fun NavGraphBuilder.soundPages(back: () -> Unit) {
    page(Routes.VOLUME_STEPS) { VolumeStepsScreen(onBack = back) }
    page(Routes.HEADPHONES) { HeadphonesScreen(onBack = back) }
    page(Routes.MONO_BALANCE) { MonoBalanceScreen(onBack = back) }
    page(Routes.SEPARATE_SOUND) { SeparateSoundScreen(onBack = back) }
    page(Routes.HAPTICS_STUDIO) { HapticsStudioScreen(onBack = back) }
    page(Routes.CALLS) { CallsScreen(onBack = back) }
    page(Routes.BLOCKED_NUMBERS) { BlockedNumbersScreen(onBack = back) }
}

private fun NavGraphBuilder.displayPages(back: () -> Unit) {
    page(Routes.AUTO_BRIGHTNESS_CURVE) { AutoBrightnessCurveScreen(onBack = back) }
    page(Routes.EXTRA_DIM) { ExtraDimScreen(onBack = back) }
    page(Routes.ADAPTIVE_TONE) { AdaptiveToneScreen(onBack = back) }
    page(Routes.DISPLAY_COLOR) { DisplayColorScreen(onBack = back) }
    page(Routes.MOTION_CUES) { MotionCuesScreen(onBack = back) }
    page(Routes.SMART_PIXELS) { SmartPixelsScreen(onBack = back) }
}

private fun NavGraphBuilder.networkPages(back: () -> Unit) {
    page(Routes.SMART_5G) { Smart5gScreen(onBack = back) }
    page(Routes.WIFI_REGION) { WifiRegionScreen(onBack = back) }
    page(Routes.HOTSPOT_GUARD) { HotspotGuardScreen(onBack = back) }
    page(Routes.PRIVATE_DNS) { PrivateDnsScreen(onBack = back) }
    page(Routes.RADIO_OFF) { RadioOffScreen(onBack = back) }
}

private fun NavGraphBuilder.lockPages(nav: NavController, back: () -> Unit) {
    page(Routes.LOCK_STUDIO) { LockStudioScreen(onBack = back) }
    page(Routes.CHARGING_ANIMATION) { ChargingAnimationScreen(onBack = back) }
    page(Routes.ALWAYS_ON) { AlwaysOnScreen(onBack = back) }
    page(Routes.AMBIENT_PICTURE) {
        AmbientPictureScreen(onOpenAlwaysOn = { nav.navigate(Routes.ALWAYS_ON) }, onBack = back)
    }
    page(Routes.LOCK_INFO) { LockInfoScreen(onBack = back) }
    page(Routes.WEATHER) { WeatherScreen(onBack = back) }
    page(Routes.UDFPS_LOOK) { UdfpsLookScreen(onBack = back) }
    page(Routes.FINGERPRINT_APPS) { FingerprintAppsScreen(onBack = back) }
    page(Routes.ONLINE_WALLPAPER) { OnlineWallpaperScreen(onBack = back) }
}

private fun NavGraphBuilder.barPages(nav: NavController, back: () -> Unit) {
    page(Routes.DYNAMIC_ISLAND_STYLE) {
        DynamicIslandStyleScreen(
            onOpenLiveStatus = { nav.navigate(Routes.feature("dynamic_bar")) },
            onOpenLyrics = { nav.navigate(Routes.LYRICS) },
            onBack = back,
        )
    }
    page(Routes.BATTERY_ICON_STYLE) { BatteryIconStyleScreen(onBack = back) }
    page(Routes.NETWORK_SPEED) { NetworkSpeedScreen(onBack = back) }
    page(Routes.LYRICS) { LyricsScreen(onBack = back) }
    page(Routes.BATTERY_LINE) { BatteryLineScreen(onBack = back) }
}

private fun NavGraphBuilder.themePages(nav: NavController, back: () -> Unit) {
    page(Routes.SYSTEM_LOOK) { SystemLookScreen(onBack = back) }
    page(Routes.MONET) {
        MonetEngineScreen(onOpenGradients = { nav.navigate(Routes.feature("gradients")) }, onBack = back)
    }
    page(Routes.ICON_PACKS) { IconPacksScreen(onBack = back) }
    page(Routes.FONTS) { FontsScreen(onBack = back) }
    page(Routes.POWER_MENU) { PowerMenuScreen(onBack = back) }
    page(Routes.SETTINGS_STYLE) { SettingsStyleScreen(onBack = back) }
    page(Routes.BOOT_ANIMATION) { BootAnimationScreen(onBack = back) }
}

private fun NavGraphBuilder.notificationPages(nav: NavController, back: () -> Unit) {
    page(Routes.NOTIFICATION_STYLE) { NotificationStyleScreen(onBack = back) }
    page(Routes.HEADS_UP) { HeadsUpScreen(onBack = back) }
    page(Routes.NOTIFICATION_FILTER) {
        NotificationFilterScreen(onOpenAppRules = { nav.navigate(Routes.appRules("notifications")) }, onBack = back)
    }
    page(Routes.NOTIF_VAULT) { NotificationVaultScreen(onBack = back) }
}

private fun NavGraphBuilder.shadePages(nav: NavController, back: () -> Unit) {
    page(Routes.QS_STYLE) { QsStyleScreen(onOpen = { nav.navigate(it) }, onBack = back) }
    page(Routes.QS_CUSTOMIZER) { QsCustomizerScreen(onBack = back) }
    page(Routes.QS_OPENING) { QsOpeningScreen(onBack = back) }
    page(Routes.QS_HEADER) { QsHeaderScreen(onBack = back) }
    page(Routes.QS_SLIDERS) { QsSlidersScreen(onBack = back) }
    page(Routes.VOLUME_PANEL_STYLE) { VolumePanelStyleScreen(onBack = back) }
}

private fun NavGraphBuilder.motionPages(back: () -> Unit) {
    page(Routes.ANIM_SCREEN_OFF) { ScreenPowerScreen(isOn = false, onBack = back) }
    page(Routes.ANIM_SCREEN_ON) { ScreenPowerScreen(isOn = true, onBack = back) }
    page(Routes.LOCK_SOUNDS) { LockSoundsScreen(onBack = back) }
    page(Routes.ANIM_APPS) { AppAnimationsScreen(onBack = back) }
    page(Routes.RECENTS_STYLE) { RecentsStyleScreen(onBack = back) }
    page(Routes.ANIM_SCROLL) { ScrollAnimationScreen(onBack = back) }
    page(Routes.ANIM_SPEED) { AnimationSpeedScreen(onBack = back) }
}

private fun NavGraphBuilder.gesturePages(nav: NavController, back: () -> Unit) {
    page(Routes.BACK_ARROW_STYLE) { BackArrowStyleScreen(onBack = back) }
    page(Routes.EDGE_SWIPES) { EdgeSwipesScreen(onBack = back) }
    page(Routes.BACK_TAP) { BackTapScreen(onBack = back) }
    page(Routes.MOTION_GESTURES) { MotionGesturesScreen(onBack = back) }
    page(Routes.HARDWARE_BUTTONS) { HardwareButtonsScreen(onBack = back) }
    page(Routes.SCREENSHOTS) {
        ScreenshotsScreen(onOpenClipboardHistory = { nav.navigate(Routes.CLIPBOARD_HISTORY) }, onBack = back)
    }
}

private fun NavGraphBuilder.appPages(nav: NavController, back: () -> Unit) {
    page(Routes.APP_RULES, listOf(optionalText("filter")), Subject.APPS) { entry ->
        AppRulesScreen(
            filter = entry.arguments?.getString("filter"),
            onOpenApp = { nav.navigate(Routes.appRulesApp(it)) },
            onBack = back,
        )
    }
    page(
        Routes.APP_RULES_APP,
        listOf(navArgument("pkg") { type = NavType.StringType }),
        Subject.APPS,
    ) { entry -> AppRulesAppScreen(entry.arguments?.getString("pkg").orEmpty(), back) }
    page(Routes.DUAL_APPS) { DualAppsScreen(onBack = back) }
    page(Routes.APP_SPOOF) { AppSpoofScreen(onBack = back) }
    page(Routes.REVANCED) { ReVancedScreen(onBack = back) }
}

private fun NavGraphBuilder.privacyPages(nav: NavController, back: () -> Unit) {
    page(Routes.INTEGRITY) {
        IntegrityScreen(
            onBack = back,
            onOpenExclusions = { nav.navigate(Routes.KEYBOX_EXCLUSIONS) },
            onOpenAppSpoof = { nav.navigate(Routes.APP_SPOOF) },
        )
    }
    page(Routes.KEYBOX_EXCLUSIONS) { KeyboxExclusionsScreen(onBack = back) }
    page(Routes.AD_BLOCK) { AdBlockScreen(onOpen = { nav.navigate(it) }, onBack = back) }
    page(Routes.AD_BLOCK_FIX) { AdBlockFixScreen(onBack = back) }
    page(Routes.AD_BLOCK_APPS) { AdBlockAppsScreen(onBack = back) }
    page(Routes.AD_BLOCK_RULES) { AdBlockRulesScreen(onBack = back) }
    page(Routes.AD_BLOCK_LOG) { AdBlockLogScreen(onBack = back) }
    page(Routes.AD_BLOCK_LISTS) { AdBlockListsScreen(onBack = back) }
    page(Routes.PRIVACY_RADAR) { PrivacyRadarScreen(onBack = back) }
    page(Routes.CLIPBOARD_HISTORY) { ClipboardHistoryScreen(onBack = back) }
    page(Routes.CLIPBOARD_GUARD) {
        ClipboardGuardScreen(onOpenAppRules = { nav.navigate(Routes.appRules("privacy")) }, onBack = back)
    }
}

private fun NavGraphBuilder.phonePages(nav: NavController, back: () -> Unit) {
    page(Routes.STORAGE) { StorageScreen(onBack = back) }
    page(Routes.PROFILE_BACKUP) { ProfileBackupScreen(onBack = back) }
    page(Routes.WEEKLY_RESTART) { WeeklyRestartScreen(onBack = back) }
    page(Routes.ROOT) { RootScreen(onBack = back) }
    page(Routes.ABOUT) {
        AboutScreen(
            onOpenSourceChangelogs = { nav.navigate(Routes.CHANGELOG) },
            onOpenDeviceChangelogs = { nav.navigate(Routes.DEVICE_CHANGELOG) },
            onBack = back,
        )
    }
    page(Routes.CHANGELOG) { ChangelogScreen(Changelog.SOURCE, onBack = back) }
    page(Routes.DEVICE_CHANGELOG) { ChangelogScreen(Changelog.DEVICE, onBack = back) }
}
