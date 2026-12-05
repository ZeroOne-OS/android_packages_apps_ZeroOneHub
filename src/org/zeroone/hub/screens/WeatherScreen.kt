/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.appwidget.AppWidgetManager
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.Toast
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import org.zeroone.hub.R
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.NavRow
import org.zeroone.hub.ui.SettingSwitch
import org.zeroone.hub.ui.SettingsCard

private const val WEATHER_PACKAGE = "com.google.android.apps.weather"

@Composable
fun WeatherScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val resolver = context.contentResolver
    val key = Settings.Secure.LOCK_SCREEN_WEATHER_ENABLED
    var showOnLockscreen by remember(resolver) {
        mutableStateOf(Settings.Secure.getInt(resolver, key, 1) == 1)
    }
    val weatherApp = remember(context) {
        context.packageManager.getLaunchIntentForPackage(WEATHER_PACKAGE)
    }
    val widgets = remember(context) { AppWidgetManager.getInstance(context) }
    val providers = remember(widgets) {
        widgets.getInstalledProvidersForPackage(WEATHER_PACKAGE, context.user)
            .associateBy { it.provider.shortClassName }
    }

    DisposableEffect(resolver) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                showOnLockscreen = Settings.Secure.getInt(resolver, key, 1) == 1
            }
        }
        resolver.registerContentObserver(Settings.Secure.getUriFor(key), false, observer)
        onDispose { resolver.unregisterContentObserver(observer) }
    }

    HubPage(title = stringResource(R.string.weather_title), onBack = onBack) {
        item {
            SettingsCard(title = stringResource(R.string.weather_title), icon = Icons.Rounded.Cloud) {
                SettingSwitch(
                    title = stringResource(R.string.weather_on_lockscreen),
                    subtitle = stringResource(R.string.weather_lockscreen_summary),
                    checked = showOnLockscreen,
                    icon = Icons.Rounded.Lock,
                    onCheckedChange = { enabled ->
                        if (Settings.Secure.putInt(resolver, key, if (enabled) 1 else 0)) {
                            showOnLockscreen = enabled
                        }
                    },
                )
                if (weatherApp != null) {
                    NavRow(
                        icon = Icons.Rounded.Cloud,
                        title = stringResource(R.string.weather_open_app),
                        summary = null,
                        onClick = { context.startActivity(weatherApp) },
                    )
                }
                val widgetOptions = listOf(
                    ".widget.CurrentForecastWidgetReceiver" to R.string.weather_pin_current,
                    ".widget.FullForecastWidgetReceiver" to R.string.weather_pin_forecast,
                )
                for ((providerName, title) in widgetOptions) {
                    val provider = providers[providerName]?.provider ?: continue
                    NavRow(
                        icon = Icons.Rounded.Home,
                        title = stringResource(title),
                        summary = null,
                        onClick = {
                            if (!widgets.isRequestPinAppWidgetSupported ||
                                !widgets.requestPinAppWidget(provider, null, null)
                            ) {
                                Toast.makeText(context, R.string.weather_widget_help, Toast.LENGTH_LONG)
                                    .show()
                            }
                        },
                    )
                }
            }
        }
    }
}
