/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.data

import android.content.Context
import android.os.Build
import android.provider.Settings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import org.json.JSONObject
import org.zeroone.hub.R
import org.zeroone.hub.data.pixel.PixelDeviceRepository
import org.zeroone.hub.data.pixel.PixelDeviceRepository.PixelProfile

/**
 * Which fingerprint PropImitationHooks gets, picked in the Hub.
 *
 * - AUTO: none of ours. pif_data is empty and the framework uses fetched_pif, which
 *   AttestationService downloads from config_pifUpdateUrl every 8 hours.
 * - PIXEL: a Pixel's current canary (or stable) build from PixelDeviceRepository, written to
 *   pif_data. PifRefreshJob keeps it on that Pixel's newest build.
 * - CUSTOM: a JSON the user imported into pif_data.
 *
 * The mode is the Hub's own record; pif_data is what the framework reads. An empty pif_data
 * is AUTO whatever the record says, so the record never claims a fingerprint that is not used.
 */
object PifProfiles {
    private const val PREFS = "pif_profiles"
    private const val KEY_MODE = "mode"
    private const val KEY_CODENAME = "codename"
    private const val KEY_RELEASE_DATE = "release_date"
    private const val KEY_CANARY_MONTH = "canary_month"
    private const val PIF_DATA = "pif_data"
    private const val FETCHED_PIF = "fetched_pif"
    private const val PIF_DATA_TIMESTAMP = "pif_data_timestamp"

    enum class Mode { AUTO, PIXEL, CUSTOM }

    data class Selection(
        val mode: Mode,
        /** For PIXEL: the Pixel's codename. */
        val codename: String?,
        /** For PIXEL on a canary build: days until it is expected to stop passing (~6 weeks). */
        val daysLeft: Long?,
    )

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun selection(context: Context): Selection {
        val p = prefs(context)
        val pifData = Settings.Secure.getString(context.contentResolver, PIF_DATA)
        if (pifData.isNullOrEmpty()) return Selection(Mode.AUTO, null, null)
        val mode = runCatching { Mode.valueOf(p.getString(KEY_MODE, null) ?: "") }.getOrNull()
        if (mode != Mode.PIXEL) return Selection(Mode.CUSTOM, null, null)
        val month = p.getString(KEY_CANARY_MONTH, null)
        val days = month?.let { PixelDeviceRepository.getDaysUntilExpiry(it, p.getString(KEY_RELEASE_DATE, null)) }
        return Selection(Mode.PIXEL, p.getString(KEY_CODENAME, null), days)
    }

    /** The list URL tried when Google's pages give nothing (an overlay of the Hub may set it). */
    private fun listUrl(context: Context): String? =
        context.getString(R.string.pif_profiles_url).ifEmpty { null }

    /** Profiles to pick from; [force] fetches again. Blocking: call off the main thread. */
    fun profiles(context: Context, force: Boolean): List<PixelProfile> =
        PixelDeviceRepository.getProfiles(context, force, listUrl(context))

    /** The cached profiles (or built-in ones), without the network. */
    fun cachedProfiles(context: Context): List<PixelProfile> = PixelDeviceRepository.cachedOrFallback(context)

    /**
     * The picker's order, as Evolver's: the default Pixel (6a) first, then this phone's own
     * codename if it is a Pixel, then newest generation first.
     */
    fun sorted(profiles: List<PixelProfile>): List<PixelProfile> =
        profiles.sortedWith(
            compareByDescending<PixelProfile> { it.codename == PixelDeviceRepository.PIF_DEFAULT_CODENAME }
                .thenByDescending { it.device == Build.DEVICE }
                .thenBy {
                    PixelDeviceRepository.PICKER_ORDER.indexOf(it.codename).let { i -> if (i < 0) Int.MAX_VALUE else i }
                },
        )

    /**
     * Pixels whose launch SDK is closest to the one this phone shipped with (the lower one on
     * a tie; phones older than the oldest Pixel offered match it), as Evolver suggests them.
     */
    fun suggested(profiles: List<PixelProfile>): Set<String> {
        val levels = profiles.associate { it.codename to PixelDeviceRepository.getInitialSdkInt(it.device).toIntOrNull() }
        val offered = levels.values.filterNotNull().distinct()
        if (offered.isEmpty()) return emptySet()
        val own = Build.VERSION.DEVICE_INITIAL_SDK_INT.takeIf { it > 0 } ?: Build.VERSION.SDK_INT
        val target = own.coerceAtLeast(offered.min())
        val best = offered.minWith(compareBy<Int>({ abs(it - target) }, { it }))
        return levels.filterValues { it == best }.keys
    }

    /** The PIF JSON PropImitationHooks reads for [profile]; it derives the rest from FINGERPRINT. */
    fun configFor(profile: PixelProfile): String =
        JSONObject().apply {
            put("MANUFACTURER", profile.brand.replaceFirstChar { it.uppercase() })
            put("BRAND", profile.brand)
            put("MODEL", profile.model)
            put("PRODUCT", profile.product)
            put("DEVICE", profile.device)
            put("FINGERPRINT", profile.fingerprint)
            if (profile.securityPatch.isNotEmpty()) put("SECURITY_PATCH", profile.securityPatch)
            put("DEVICE_INITIAL_SDK_INT", PixelDeviceRepository.getInitialSdkInt(profile.device))
        }.toString(2)

    /** Uses [profile]'s fingerprint; [restart] restarts Google Play services to take it now. */
    fun applyPixel(context: Context, profile: PixelProfile, restart: Boolean): Boolean {
        if (!PixelDeviceRepository.isValidFingerprint(profile.fingerprint)) return false
        val cr = context.contentResolver
        Settings.Secure.putString(cr, PIF_DATA, configFor(profile))
        Settings.Secure.putString(cr, PIF_DATA_TIMESTAMP, stamp())
        prefs(context).edit()
            .putString(KEY_MODE, Mode.PIXEL.name)
            .putString(KEY_CODENAME, profile.codename)
            .putString(KEY_RELEASE_DATE, profile.releaseDate)
            .putString(KEY_CANARY_MONTH, if (profile.isCanary) profile.canaryMonth else null)
            .apply()
        if (restart) HubSettings.restartPlayServices(context, keybox = false)
        return true
    }

    /** Back to the auto-updated fingerprint. */
    fun useAuto(context: Context) {
        prefs(context).edit().clear().apply()
        HubSettings.clearPif(context)
    }

    /** Called after a JSON import: the fingerprint is the user's now. */
    fun markCustom(context: Context) {
        prefs(context).edit().clear().putString(KEY_MODE, Mode.CUSTOM.name).apply()
    }

    enum class Refresh { UPDATED, UNCHANGED, FAILED, KEPT_CUSTOM }

    /**
     * The refresh button. Blocking: call off the main thread.
     * - PIXEL: fetches the Pixel list again and moves to that Pixel's newest build.
     * - AUTO / CUSTOM: downloads config_pifUpdateUrl into fetched_pif, as AttestationService
     *   does; with an imported JSON the download's values are copied onto it (keys the download
     *   does not have stay), as ZeroOne Customizations' refresh did. "Unchanged" compares with
     *   the fingerprint really in use, the built-in one included.
     */
    fun refresh(context: Context): Refresh {
        val sel = selection(context)
        if (sel.mode == Mode.PIXEL) {
            val profiles = profiles(context, force = true)
            val profile = profiles.firstOrNull { it.codename == sel.codename } ?: return Refresh.FAILED
            val current = Integrity.parsePif(Settings.Secure.getString(context.contentResolver, PIF_DATA).orEmpty())
            if (current?.get("FINGERPRINT") == profile.fingerprint) return Refresh.UNCHANGED
            return if (applyPixel(context, profile, restart = true)) Refresh.UPDATED else Refresh.FAILED
        }

        val url = Integrity.pifUpdateUrl() ?: return Refresh.FAILED
        val body = Integrity.httpGetPublic(url) ?: return Refresh.FAILED
        val update = Integrity.parsePif(body) ?: return Refresh.FAILED
        val cr = context.contentResolver
        val imported = Settings.Secure.getString(cr, PIF_DATA)
        val fetched = Settings.Secure.getString(cr, FETCHED_PIF)
        if (fetched != body) Settings.Secure.putString(cr, FETCHED_PIF, body)

        val active = Integrity.pifState(cr)
        val activeValues: Map<String, String> = when {
            !imported.isNullOrEmpty() -> Integrity.parsePif(imported).orEmpty()
            !fetched.isNullOrEmpty() -> Integrity.parsePif(fetched).orEmpty()
            else -> mapOf("FINGERPRINT" to active.fingerprint.orEmpty())
        }
        val covered = if (imported.isNullOrEmpty() && fetched.isNullOrEmpty()) {
            activeValues["FINGERPRINT"] == update["FINGERPRINT"]
        } else {
            update.all { (k, v) -> activeValues[k] == v }
        }
        if (covered) return Refresh.UNCHANGED

        if (!imported.isNullOrEmpty()) {
            val merged = runCatching {
                val base = JSONObject(imported)
                update.forEach { (k, v) -> base.put(k, v) }
                base.toString(2)
            }.getOrNull() ?: return Refresh.KEPT_CUSTOM
            Settings.Secure.putString(cr, PIF_DATA, merged)
            Settings.Secure.putString(cr, PIF_DATA_TIMESTAMP, stamp())
        }
        HubSettings.restartPlayServices(context, keybox = false)
        return Refresh.UPDATED
    }

    /**
     * PifRefreshJob: keeps a picked Pixel on its newest build. The list is fetched again once a
     * month (PixelDeviceRepository's cache rule); Google Play services is not restarted from
     * the background, it takes the new fingerprint when it next starts.
     */
    fun refreshInBackground(context: Context) {
        val sel = selection(context)
        if (sel.mode != Mode.PIXEL) return
        val profile = profiles(context, force = false).firstOrNull { it.codename == sel.codename } ?: return
        val current = Integrity.parsePif(Settings.Secure.getString(context.contentResolver, PIF_DATA).orEmpty())
        if (current?.get("FINGERPRINT") != profile.fingerprint) applyPixel(context, profile, restart = false)
    }

    private fun stamp(): String = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
}
