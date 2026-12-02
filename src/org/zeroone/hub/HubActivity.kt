/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import org.zeroone.hub.screens.AboutScreen
import org.zeroone.hub.screens.DualAppsScreen
import org.zeroone.hub.screens.FontsScreen
import org.zeroone.hub.screens.QsStyleScreen
import org.zeroone.hub.screens.SettingsStyleScreen
import org.zeroone.hub.screens.AnimationsScreen
import org.zeroone.hub.screens.BootAnimationScreen
import org.zeroone.hub.screens.ChangelogScreen
import org.zeroone.hub.screens.FeaturePageScreen
import org.zeroone.hub.screens.HomeScreen
import org.zeroone.hub.screens.IntegrityScreen
import org.zeroone.hub.screens.KeyboxExclusionsScreen
import org.zeroone.hub.screens.Routes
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
                val page = remember { intent?.getStringExtra(EXTRA_PAGE) }
                LaunchedEffect(page) {
                    if (page != null && page != Routes.HOME) runCatching { nav.navigate(page) }
                }
                NavHost(navController = nav, startDestination = Routes.HOME) {
                    // Opened from Settings: the arrow goes back there
                    composable(Routes.HOME) { HomeScreen(onOpen = { nav.navigate(it) }, onBack = { finish() }) }
                    composable(Routes.BOOT_ANIMATION) { BootAnimationScreen(onBack = back) }
                    composable(Routes.INTEGRITY) {
                        IntegrityScreen(onBack = back, onOpenExclusions = { nav.navigate(Routes.KEYBOX_EXCLUSIONS) })
                    }
                    composable(Routes.KEYBOX_EXCLUSIONS) { KeyboxExclusionsScreen(onBack = back) }
                    composable(Routes.ANIMATIONS) { AnimationsScreen(onBack = back) }
                    composable(Routes.ABOUT) { AboutScreen(onBack = back) }
                    composable(Routes.DUAL_APPS) { DualAppsScreen(onBack = back) }
                    composable(Routes.QS_STYLE) { QsStyleScreen(onBack = back) }
                    composable(Routes.FONTS) { FontsScreen(onBack = back) }
                    composable(Routes.SETTINGS_STYLE) { SettingsStyleScreen(onBack = back) }
                    composable(Routes.CHANGELOG) { ChangelogScreen(onBack = back) }
                    composable(Routes.FEATURE) { entry ->
                        FeaturePageScreen(
                            pageId = entry.arguments?.getString("id").orEmpty(),
                            onOpen = { nav.navigate(Routes.feature(it)) },
                            onBack = back,
                        )
                    }
                }
            }
        }
    }
}
