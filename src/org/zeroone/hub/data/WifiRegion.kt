/*
 * SPDX-FileCopyrightText: 2027 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.data

import android.content.Context
import android.net.wifi.WifiManager
import android.provider.Settings
import android.util.Log
import java.util.Locale
import kotlinx.coroutines.delay

/**
 * Device-agnostic Wi-Fi regulatory country code override using AOSP's standard
 * [WifiManager.setOverrideCountryCode] / [WifiManager.clearOverrideCountryCode] system APIs.
 *
 * Works across all devices (Qualcomm, MediaTek, Exynos) without kernel or vendor hacks.
 * Because [WifiManager]'s override is kept in memory by WifiService, [restoreOnBoot] re-applies
 * the saved selection on `BOOT_COMPLETED`.
 */
object WifiRegion {
    private const val TAG = "ZeroOneWifiRegion"
    const val KEY_COUNTRY_OVERRIDE = "zeroone_wifi_country_override"
    private val ISO_ALPHA2 = Regex("^[A-Z]{2}$")

    fun normalize(raw: String?): String? {
        val cleaned = raw?.trim()?.uppercase(Locale.US) ?: return null
        return cleaned.takeIf { ISO_ALPHA2.matches(it) }
    }

    /** Returns the saved 2-letter ISO override, or null when set to Auto (system default). */
    fun readSaved(context: Context): String? =
        normalize(
            runCatching {
                Settings.Secure.getString(context.contentResolver, KEY_COUNTRY_OVERRIDE)
            }.getOrNull(),
        )

    /** Returns the country code currently active in WifiService (e.g. "US", "ID", "00"), or null. */
    fun readActive(context: Context): String? {
        val wm = context.getSystemService(WifiManager::class.java) ?: return null
        return runCatching { wm.countryCode?.trim()?.uppercase(Locale.US)?.ifEmpty { null } }.getOrNull()
    }

    fun isWifiEnabled(context: Context): Boolean {
        val wm = context.getSystemService(WifiManager::class.java) ?: return false
        return runCatching { wm.isWifiEnabled }.getOrDefault(false)
    }

    /**
     * Persists and applies [countryCode] (2-letter ISO, or null for Auto / clear override).
     * Returns true if the WifiManager call succeeded.
     */
    fun apply(context: Context, countryCode: String?): Boolean {
        val code = if (countryCode == null) null else normalize(countryCode) ?: return false
        runCatching {
            Settings.Secure.putString(context.contentResolver, KEY_COUNTRY_OVERRIDE, code)
        }.onFailure { Log.w(TAG, "Failed saving $KEY_COUNTRY_OVERRIDE", it) }

        val wm = context.getSystemService(WifiManager::class.java) ?: return false
        return runCatching {
            if (code == null) {
                wm.clearOverrideCountryCode()
            } else {
                wm.setOverrideCountryCode(code)
            }
            true
        }.onFailure { Log.w(TAG, "Failed applying Wi-Fi country code override ($code)", it) }
            .getOrDefault(false)
    }

    /** Toggles Wi-Fi off and back on so drivers that defer dynamic regulatory changes reload channels. */
    @Suppress("DEPRECATION")
    suspend fun restartWifi(context: Context): Boolean {
        val wm = context.getSystemService(WifiManager::class.java) ?: return false
        val wasEnabled = runCatching { wm.isWifiEnabled }.getOrDefault(false)
        if (!wasEnabled) {
            return runCatching { wm.setWifiEnabled(true) }.getOrDefault(false)
        }
        val off = runCatching { wm.setWifiEnabled(false) }.getOrDefault(false)
        if (!off) return false
        delay(700L)
        return runCatching { wm.setWifiEnabled(true) }.getOrDefault(false)
    }

    /** Re-applies any saved override after reboot so WifiService keeps the chosen region. */
    fun restoreOnBoot(context: Context) {
        val saved = readSaved(context) ?: return
        val wm = context.getSystemService(WifiManager::class.java) ?: return
        runCatching { wm.setOverrideCountryCode(saved) }
            .onFailure { Log.w(TAG, "Boot restore of Wi-Fi country code ($saved) failed", it) }
    }
}
