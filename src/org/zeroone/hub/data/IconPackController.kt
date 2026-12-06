/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.data

import android.content.Context
import android.content.om.OverlayInfo
import android.content.om.OverlayManager
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.UserHandle
import android.provider.Settings
import android.util.Log
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.util.Locale
import org.json.JSONException
import org.json.JSONObject

/** One installed system icon pack family (grouping its Android, SystemUI, Settings & Launcher RROs). */
data class IconPackOption(
    val id: String,
    val label: String,
    /** Map of overlay category -> overlay packageName. */
    val overlaysByCategory: Map<String, String>,
    val isActive: Boolean,
    val previews: List<ImageBitmap>,
) {
    val hasAndroid: Boolean get() = overlaysByCategory.containsKey(IconPackController.CAT_ANDROID)
    val hasSystemUi: Boolean get() = overlaysByCategory.containsKey(IconPackController.CAT_SYSTEMUI)
    val hasSettings: Boolean get() = overlaysByCategory.containsKey(IconPackController.CAT_SETTINGS)
    val hasLauncher: Boolean get() = overlaysByCategory.containsKey(IconPackController.CAT_LAUNCHER)
}

class IconPackController(private val context: Context) {
    private val overlayManager = context.getSystemService(OverlayManager::class.java)
    private val pm = context.packageManager

    /**
     * Discovers all installed mutable system icon pack overlay families across Android, SystemUI,
     * Settings, Launcher, and ThemePicker, grouped into single user-facing packs.
     */
    fun availablePacks(previewSizePx: Int = 72): List<IconPackOption> {
        val om = overlayManager ?: return emptyList()
        val user = UserHandle.of(context.userId)
        val themeJson = readThemeJson()

        val allInfos = mutableListOf<OverlayInfo>()
        for (target in TARGET_PACKAGES) {
            runCatching { om.getOverlayInfosForTarget(target, user) }
                .getOrNull()
                ?.filter { it.isMutable && it.category in ALL_CATEGORIES }
                ?.let(allInfos::addAll)
        }

        // Group by pack family key (e.g. "com.android.theme.icon_pack.circular.android" -> "circular")
        val grouped = LinkedHashMap<String, MutableMap<String, OverlayInfo>>()
        for (info in allInfos) {
            val category = info.category ?: continue
            val familyId = familyKey(info.packageName)
            grouped.getOrPut(familyId) { LinkedHashMap() }[category] = info
        }

        // Active package names from THEME_CUSTOMIZATION_OVERLAY_PACKAGES (preferred) or enabled state
        val activeFromSettings = ALL_CATEGORIES.mapNotNull { cat ->
            themeJson.optString(cat).takeIf { it.isNotBlank() }
        }.toSet()

        return grouped.entries.map { (familyId, catMap) ->
            val pkgByCat = catMap.mapValues { it.value.packageName }
            val active = if (activeFromSettings.isNotEmpty()) {
                pkgByCat.values.any { it in activeFromSettings }
            } else {
                catMap.values.any { it.isEnabled }
            }
            val label = resolveLabel(familyId, catMap)
            val previews = loadPreviews(pkgByCat, previewSizePx)
            IconPackOption(
                id = familyId,
                label = label,
                overlaysByCategory = pkgByCat,
                isActive = active,
                previews = previews,
            )
        }.sortedBy { it.label.lowercase(Locale.ROOT) }
    }

    /** Loads preview glyphs from base Android / SystemUI for the System Default card. */
    fun defaultPreviews(previewSizePx: Int = 72): List<ImageBitmap> {
        val baseTargets = mapOf(
            CAT_SYSTEMUI to TARGET_SYSTEMUI,
            CAT_ANDROID to TARGET_ANDROID,
        )
        return loadPreviews(baseTargets, previewSizePx)
    }

    /** Returns the active pack label, or null when System Default is active. */
    fun activePackLabel(): String? {
        val om = overlayManager ?: return null
        val user = UserHandle.of(context.userId)
        val themeJson = readThemeJson()
        val chosenPkg = ALL_CATEGORIES.firstNotNullOfOrNull { cat ->
            themeJson.optString(cat).takeIf { it.isNotBlank() }
        }
        if (chosenPkg != null) {
            return cleanLabel(
                runCatching { pm.getApplicationLabel(pm.getApplicationInfo(chosenPkg, 0)).toString() }.getOrNull(),
                familyKey(chosenPkg),
            )
        }
        for (target in listOf(TARGET_ANDROID, TARGET_SYSTEMUI, TARGET_SETTINGS)) {
            val enabled = runCatching { om.getOverlayInfosForTarget(target, user) }
                .getOrNull()
                ?.firstOrNull { it.isMutable && it.isEnabled && it.category in ALL_CATEGORIES }
            if (enabled != null) {
                return cleanLabel(
                    runCatching { pm.getApplicationLabel(pm.getApplicationInfo(enabled.packageName, 0)).toString() }.getOrNull(),
                    familyKey(enabled.packageName),
                )
            }
        }
        return null
    }

    /**
     * Applies [pack] across all its supported icon pack categories, or resets all categories back
     * to System Default when [pack] is null. Preserves Monet colors, fonts, and other theme keys.
     */
    fun applyPack(pack: IconPackOption?): Boolean {
        val om = overlayManager ?: return false
        val user = UserHandle.of(context.userId)
        return runCatching {
            val json = readThemeJson()
            for (cat in ALL_CATEGORIES) {
                val pkg = pack?.overlaysByCategory?.get(cat)
                if (pkg.isNullOrBlank()) {
                    json.remove(cat)
                } else {
                    json.put(cat, pkg)
                }
            }
            json.put(KEY_TIMESTAMP, System.currentTimeMillis())

            Settings.Secure.putStringForUser(
                context.contentResolver,
                Settings.Secure.THEME_CUSTOMIZATION_OVERLAY_PACKAGES,
                json.toString(),
                context.userId,
            )

            // Also sync OverlayManager directly so every target updates immediately.
            for (target in TARGET_PACKAGES) {
                val infos = runCatching { om.getOverlayInfosForTarget(target, user) }
                    .getOrNull()
                    ?.filter { it.isMutable && it.category in ALL_CATEGORIES }
                    ?: continue
                for (info in infos) {
                    val cat = info.category ?: continue
                    val desiredPkg = pack?.overlaysByCategory?.get(cat)
                    val shouldEnable = desiredPkg != null && info.packageName == desiredPkg
                    if (info.isEnabled != shouldEnable) {
                        runCatching { om.setEnabled(info.packageName, shouldEnable, user) }
                            .onFailure { Log.w(TAG, "setEnabled(${info.packageName}, $shouldEnable) failed", it) }
                    }
                }
            }
            true
        }.onFailure { Log.e(TAG, "applyPack failed", it) }.getOrDefault(false)
    }

    private fun readThemeJson(): JSONObject {
        val raw = Settings.Secure.getStringForUser(
            context.contentResolver,
            Settings.Secure.THEME_CUSTOMIZATION_OVERLAY_PACKAGES,
            context.userId,
        )
        return try {
            if (raw.isNullOrBlank()) JSONObject() else JSONObject(raw)
        } catch (_: JSONException) {
            JSONObject()
        }
    }

    private fun familyKey(packageName: String): String {
        // Standard AOSP / ZeroOne pattern: com.android.theme.icon_pack.<family>.<target>
        val marker = ".icon_pack."
        val idx = packageName.indexOf(marker)
        if (idx >= 0) {
            val rest = packageName.substring(idx + marker.length)
            val dot = rest.indexOf('.')
            return if (dot > 0) rest.substring(0, dot) else rest
        }
        val parts = packageName.split('.')
        return if (parts.size >= 2) parts[parts.size - 2] else packageName
    }

    private fun resolveLabel(familyId: String, catMap: Map<String, OverlayInfo>): String {
        val preferredOrder = listOf(CAT_ANDROID, CAT_SYSTEMUI, CAT_SETTINGS, CAT_LAUNCHER, CAT_THEMEPICKER)
        for (cat in preferredOrder) {
            val info = catMap[cat] ?: continue
            val raw = runCatching {
                pm.getApplicationLabel(pm.getApplicationInfo(info.packageName, 0)).toString()
            }.getOrNull()
            val cleaned = cleanLabel(raw, familyId)
            if (cleaned.isNotBlank()) return cleaned
        }
        return prettifyFamilyId(familyId)
    }

    private fun cleanLabel(raw: String?, familyId: String): String {
        if (raw.isNullOrBlank()) return prettifyFamilyId(familyId)
        val trimmed = raw.trim()
        // Strip redundant target suffixes that some overlay APKs include in android:label
        val stripped = trimmed
            .replace(Regex("\\s*(Android|SystemUI|System UI|Settings|Launcher|ThemePicker)\\s*$", RegexOption.IGNORE_CASE), "")
            .replace(Regex("^Icon\\s*Pack\\s*", RegexOption.IGNORE_CASE), "")
            .trim()
        return stripped.ifBlank { prettifyFamilyId(familyId) }
    }

    private fun prettifyFamilyId(id: String): String = when (id.lowercase(Locale.ROOT)) {
        "oos" -> "OxygenOS"
        "pui" -> "PUI"
        "faintui" -> "Faint UI"
        "sam" -> "One UI"
        "kai" -> "Kai"
        "victor" -> "Victor"
        else -> id.replace('_', ' ').replace('-', ' ')
            .split(' ')
            .filter { it.isNotBlank() }
            .joinToString(" ") { word ->
                word.replaceFirstChar { c -> c.titlecase(Locale.ROOT) }
            }
    }

    private fun loadPreviews(pkgByCat: Map<String, String>, sizePx: Int): List<ImageBitmap> {
        val orderedPackages = listOfNotNull(
            pkgByCat[CAT_SYSTEMUI],
            pkgByCat[CAT_ANDROID],
            pkgByCat[CAT_SETTINGS],
        ).distinct()

        val result = ArrayList<ImageBitmap>(PREVIEW_SLOTS.size)
        for (candidates in PREVIEW_SLOTS) {
            val bmp = findFirstDrawable(orderedPackages, candidates, sizePx)
            if (bmp != null) result.add(bmp)
        }
        return result
    }

    private fun findFirstDrawable(
        packages: List<String>,
        names: List<String>,
        sizePx: Int,
    ): ImageBitmap? {
        for (pkg in packages) {
            val res = runCatching { pm.getResourcesForApplication(pkg) }.getOrNull() ?: continue
            for (name in names) {
                val resId = res.getIdentifier(name, "drawable", pkg)
                if (resId == 0) continue
                val drawable = runCatching { res.getDrawable(resId, context.theme) }.getOrNull()
                    ?: runCatching { res.getDrawable(resId, null) }.getOrNull()
                    ?: continue
                val bmp = renderToBitmap(drawable, sizePx)
                if (bmp != null) return bmp
            }
        }
        return null
    }

    private fun renderToBitmap(drawable: Drawable, sizePx: Int): ImageBitmap? =
        runCatching {
            val mutable = drawable.mutate()
            val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            mutable.setBounds(0, 0, sizePx, sizePx)
            mutable.draw(canvas)
            bitmap.asImageBitmap()
        }.getOrNull()

    companion object {
        private const val TAG = "ZeroOneIconPacks"
        private const val KEY_TIMESTAMP = "_applied_timestamp"

        const val CAT_ANDROID = "android.theme.customization.icon_pack.android"
        const val CAT_SYSTEMUI = "android.theme.customization.icon_pack.systemui"
        const val CAT_SETTINGS = "android.theme.customization.icon_pack.settings"
        const val CAT_LAUNCHER = "android.theme.customization.icon_pack.launcher"
        const val CAT_THEMEPICKER = "android.theme.customization.icon_pack.themepicker"

        private const val TARGET_ANDROID = "android"
        private const val TARGET_SYSTEMUI = "com.android.systemui"
        private const val TARGET_SETTINGS = "com.android.settings"
        private const val TARGET_LAUNCHER = "com.android.launcher3"
        private const val TARGET_THEMEPICKER = "com.android.wallpaper"

        val ALL_CATEGORIES = listOf(
            CAT_ANDROID,
            CAT_SYSTEMUI,
            CAT_SETTINGS,
            CAT_LAUNCHER,
            CAT_THEMEPICKER,
        )

        private val TARGET_PACKAGES = listOf(
            TARGET_ANDROID,
            TARGET_SYSTEMUI,
            TARGET_SETTINGS,
            TARGET_LAUNCHER,
            TARGET_THEMEPICKER,
        )

        // Four representative system icon slots: Wi-Fi, Signal/Connectivity, Bluetooth/Quick tile, Alarm/Lock.
        private val PREVIEW_SLOTS = listOf(
            listOf(
                "ic_wifi_signal_4",
                "ic_qs_wifi_4",
                "ic_qs_wifi_3",
                "ic_signal_wifi_4_bar",
                "ic_tuner_statusbar_wifi",
            ),
            listOf(
                "ic_signal_cellular_4_4_bar",
                "ic_signal_cellular_4_5_bar",
                "ic_signal_location",
                "ic_qs_airplane",
                "ic_phone",
            ),
            listOf(
                "ic_qs_bluetooth_on",
                "ic_qs_bluetooth",
                "ic_bluetooth_connected",
                "ic_settings_bluetooth",
                "ic_qs_dnd",
                "ic_qs_flashlight",
            ),
            listOf(
                "ic_alarm",
                "ic_audio_alarm",
                "ic_qs_alarm",
                "ic_lock",
                "ic_lock_24dp",
                "ic_battery_80_24dp",
            ),
        )
    }
}
