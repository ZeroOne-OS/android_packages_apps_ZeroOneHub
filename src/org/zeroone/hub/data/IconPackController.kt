/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.data

import android.content.Context
import android.content.om.OverlayInfo
import android.content.om.OverlayManager
import android.content.pm.ApplicationInfo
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
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

enum class IconPackSource {
    /** 5 original ZeroOne status bar packs built into the ROM. */
    ZEROONE_BUILTIN,
    /** Unified ThemeEngine APK installed from the online Axion Theme Store. */
    THEME_STORE_APK,
    /** Built-in ROM RRO overlay family (Android/SystemUI/Settings/Launcher). */
    SYSTEM_RRO,
}

enum class IconApplyScope {
    EVERYWHERE,
    STATUS_BAR_ONLY,
    WIFI_ONLY,
    SIGNAL_ONLY,
}

/** One installed icon pack (ZeroOne built-in, downloaded Theme Store APK, or ROM RRO family). */
data class IconPackOption(
    val id: String,
    val label: String,
    val source: IconPackSource,
    /** Primary package for ThemeEngine APKs (Wi-Fi/Signal/Unified), or null for pure RROs. */
    val unifiedPackage: String? = null,
    /** Map of RRO overlay category -> overlay packageName (for ROM RRO packs). */
    val overlaysByCategory: Map<String, String> = emptyMap(),
    val supportsWifi: Boolean = false,
    val supportsSignal: Boolean = false,
    val supportsSystem: Boolean = false,
    val supportsSettings: Boolean = false,
    val supportsLauncher: Boolean = false,
    val isActiveSystem: Boolean = false,
    val isActiveWifi: Boolean = false,
    val isActiveSignal: Boolean = false,
    val wifiPreview: ImageBitmap? = null,
    val signalPreview: ImageBitmap? = null,
    val previews: List<ImageBitmap> = emptyList(),
) {
    val isActiveAnywhere: Boolean get() = isActiveSystem || isActiveWifi || isActiveSignal
    val isUserUninstallable: Boolean get() = source == IconPackSource.THEME_STORE_APK && unifiedPackage != null
}

data class ActiveIconSummary(
    val systemLabel: String?,
    val wifiLabel: String?,
    val signalLabel: String?,
    val wifiPreview: ImageBitmap?,
    val signalPreview: ImageBitmap?,
    val extraPreviews: List<ImageBitmap>,
) {
    val isAllDefault: Boolean get() = systemLabel == null && wifiLabel == null && signalLabel == null
}

class IconPackController(private val context: Context) {
    private val overlayManager = context.getSystemService(OverlayManager::class.java)
    private val pm = context.packageManager

    /** Discovers all built-in ZeroOne status bar packs, installed Store APKs, and ROM RRO packs. */
    fun availablePacks(previewSizePx: Int = 72): List<IconPackOption> {
        val themeEngine = readThemeEngineState()
        val rroActivePkgs = readActiveRroPackages()
        val out = ArrayList<IconPackOption>()

        // 1. Built-in ZeroOne 5 status bar packs + installed ThemeEngine unified APKs
        val installedPkgs = runCatching {
            pm.getInstalledApplications(PackageManager.GET_META_DATA)
        }.getOrDefault(emptyList())

        val seenUnified = HashSet<String>()
        for (appInfo in installedPkgs) {
            val pkg = appInfo.packageName
            val isZeroOneBuiltin = pkg.startsWith(ZEROONE_BUILTIN_PREFIX) ||
                appInfo.metaData?.getBoolean(META_ZEROONE_BUILTIN, false) == true
            val isStoreUnified = !isZeroOneBuiltin &&
                pkg.startsWith(ICON_PACK_PKG_PREFIX) &&
                !isStandardRroSuffix(pkg)

            if (!isZeroOneBuiltin && !isStoreUnified) continue
            val targets = inspectThemeEngineTargets(pkg)
            if (targets.isEmpty()) continue
            if (!seenUnified.add(pkg)) continue

            val hasWifi = "wifi" in targets
            val hasSignal = "signal" in targets
            val hasSystem = "android" in targets || "systemui" in targets
            val hasSettings = "settings" in targets
            val rawLabel = runCatching { pm.getApplicationLabel(appInfo).toString() }.getOrNull()
            val label = if (isZeroOneBuiltin) {
                rawLabel?.ifBlank { prettifyFamilyId(pkg.substringAfterLast('.')) }
                    ?: prettifyFamilyId(pkg.substringAfterLast('.'))
            } else {
                cleanLabel(rawLabel, familyKey(pkg))
            }

            val wifiBmp = loadSingleDrawable(listOf(pkg), WIFI_PREVIEW_NAMES, previewSizePx)
            val signalBmp = loadSingleDrawable(listOf(pkg), SIGNAL_PREVIEW_NAMES, previewSizePx)
            val extra = loadPreviews(listOf(pkg), previewSizePx)

            out.add(
                IconPackOption(
                    id = "te:$pkg",
                    label = label,
                    source = if (isZeroOneBuiltin) IconPackSource.ZEROONE_BUILTIN else IconPackSource.THEME_STORE_APK,
                    unifiedPackage = pkg,
                    supportsWifi = hasWifi,
                    supportsSignal = hasSignal,
                    supportsSystem = hasSystem,
                    supportsSettings = hasSettings,
                    isActiveSystem = themeEngine.systemPkg == pkg || themeEngine.androidPkg == pkg,
                    isActiveWifi = themeEngine.wifiPkg == pkg,
                    isActiveSignal = themeEngine.signalPkg == pkg,
                    wifiPreview = wifiBmp,
                    signalPreview = signalBmp,
                    previews = extra,
                ),
            )
        }

        // 2. Built-in ROM RRO families (17 families across Android, SystemUI, Settings, Launcher)
        val om = overlayManager
        if (om != null) {
            val user = UserHandle.of(context.userId)
            val allInfos = mutableListOf<OverlayInfo>()
            for (target in TARGET_PACKAGES) {
                runCatching { om.getOverlayInfosForTarget(target, user) }
                    .getOrNull()
                    ?.filter { it.isMutable && it.category in ALL_RRO_CATEGORIES }
                    ?.let(allInfos::addAll)
            }
            val grouped = LinkedHashMap<String, MutableMap<String, OverlayInfo>>()
            for (info in allInfos) {
                val category = info.category ?: continue
                grouped.getOrPut(familyKey(info.packageName)) { LinkedHashMap() }[category] = info
            }
            for ((familyId, catMap) in grouped) {
                val pkgByCat = catMap.mapValues { it.value.packageName }
                val activeRro = if (rroActivePkgs.isNotEmpty()) {
                    pkgByCat.values.any { it in rroActivePkgs }
                } else {
                    catMap.values.any { it.isEnabled }
                }
                val orderedPkgs = listOfNotNull(
                    pkgByCat[CAT_SYSTEMUI],
                    pkgByCat[CAT_ANDROID],
                    pkgByCat[CAT_SETTINGS],
                ).distinct()
                val wifiBmp = loadSingleDrawable(orderedPkgs, WIFI_PREVIEW_NAMES, previewSizePx)
                val signalBmp = loadSingleDrawable(orderedPkgs, SIGNAL_PREVIEW_NAMES, previewSizePx)
                val previews = loadPreviews(orderedPkgs, previewSizePx)

                val statusBarPkg = pkgByCat[CAT_ANDROID] ?: pkgByCat[CAT_SYSTEMUI]
                val teTargets = statusBarPkg?.let { inspectThemeEngineTargets(it, requireArray = false) }.orEmpty()
                val hasWifi = "wifi" in teTargets
                val hasSignal = "signal" in teTargets

                out.add(
                    IconPackOption(
                        id = "rro:$familyId",
                        label = resolveLabel(familyId, catMap),
                        source = IconPackSource.SYSTEM_RRO,
                        unifiedPackage = statusBarPkg,
                        overlaysByCategory = pkgByCat,
                        supportsWifi = hasWifi,
                        supportsSignal = hasSignal,
                        supportsSystem = true,
                        supportsSettings = pkgByCat.containsKey(CAT_SETTINGS),
                        supportsLauncher = pkgByCat.containsKey(CAT_LAUNCHER),
                        isActiveSystem = activeRro,
                        isActiveWifi = themeEngine.wifiPkg != null && themeEngine.wifiPkg in pkgByCat.values,
                        isActiveSignal = themeEngine.signalPkg != null && themeEngine.signalPkg in pkgByCat.values,
                        wifiPreview = wifiBmp,
                        signalPreview = signalBmp,
                        previews = previews,
                    ),
                )
            }
        }

        return out.sortedWith(
            compareBy<IconPackOption> { it.source.ordinal }
                .thenBy { it.label.lowercase(Locale.ROOT) },
        )
    }

    /** Loads preview glyphs from base Android / SystemUI for the System Default card. */
    fun defaultPreviews(previewSizePx: Int = 72): List<ImageBitmap> =
        loadPreviews(listOf(TARGET_SYSTEMUI, TARGET_ANDROID), previewSizePx)

    fun activeSummary(packs: List<IconPackOption>, previewSizePx: Int = 72): ActiveIconSummary {
        val te = readThemeEngineState()
        val sysPack = packs.firstOrNull { it.isActiveSystem }
        val wifiPack = packs.firstOrNull { it.isActiveWifi }
            ?: packs.firstOrNull { it.isActiveSystem && it.supportsWifi }
        val signalPack = packs.firstOrNull { it.isActiveSignal }
            ?: packs.firstOrNull { it.isActiveSystem && it.supportsSignal }

        val wifiBmp = te.wifiPkg?.let { loadSingleDrawable(listOf(it), WIFI_PREVIEW_NAMES, previewSizePx) }
            ?: wifiPack?.wifiPreview
            ?: loadSingleDrawable(listOf(TARGET_SYSTEMUI, TARGET_ANDROID), WIFI_PREVIEW_NAMES, previewSizePx)
        val signalBmp = te.signalPkg?.let { loadSingleDrawable(listOf(it), SIGNAL_PREVIEW_NAMES, previewSizePx) }
            ?: signalPack?.signalPreview
            ?: loadSingleDrawable(listOf(TARGET_ANDROID, TARGET_SYSTEMUI), SIGNAL_PREVIEW_NAMES, previewSizePx)
        val extras = sysPack?.previews.orEmpty().ifEmpty { defaultPreviews(previewSizePx) }

        return ActiveIconSummary(
            systemLabel = sysPack?.label ?: te.systemPkg?.let(::labelForPackage),
            wifiLabel = te.wifiPkg?.let(::labelForPackage) ?: sysPack?.takeIf { it.supportsWifi }?.label,
            signalLabel = te.signalPkg?.let(::labelForPackage) ?: sysPack?.takeIf { it.supportsSignal }?.label,
            wifiPreview = wifiBmp,
            signalPreview = signalBmp,
            extraPreviews = extras,
        )
    }

    /** Short badge for ZeroOne Hub's HomeScreen row. */
    fun activePackLabel(): String? {
        val te = readThemeEngineState()
        val rro = readActiveRroPackages()
        val pkg = te.systemPkg ?: te.wifiPkg ?: te.signalPkg ?: rro.firstOrNull() ?: return null
        return labelForPackage(pkg)
    }

    /**
     * Applies [pack] to the chosen [scope]:
     * - [IconApplyScope.EVERYWHERE]: applies to system + status bar (Wi-Fi & Signal) + Settings/Launcher.
     * - [IconApplyScope.STATUS_BAR_ONLY]: applies only Wi-Fi + Signal in ThemeEngine (leaves system icons intact).
     * - [IconApplyScope.WIFI_ONLY]: applies only Wi-Fi indicator in ThemeEngine.
     * - [IconApplyScope.SIGNAL_ONLY]: applies only Signal indicator in ThemeEngine.
     */
    fun applyPack(pack: IconPackOption, scope: IconApplyScope): Boolean {
        return runCatching {
            when (scope) {
                IconApplyScope.EVERYWHERE -> {
                    when (pack.source) {
                        IconPackSource.SYSTEM_RRO -> {
                            applyRroOverlays(pack.overlaysByCategory)
                            val wifiPkg = if (pack.supportsWifi) resolveStatusBarPkg(pack, forWifi = true) else null
                            val signalPkg = if (pack.supportsSignal) resolveStatusBarPkg(pack, forWifi = false) else null
                            // Under Android 17 newStatusBarIcons(), Wi-Fi & Signal status bar glyphs are
                            // driven by ThemeIconController/ThemeEngine rather than framework RRO drawables,
                            // so bind the RRO pack to statusbar_wifi/statusbar_signal too.
                            updateThemeEngineData { cfg ->
                                if (wifiPkg != null) {
                                    setThemeCategory(cfg, TE_CAT_WIFI, wifiPkg)
                                } else {
                                    removeThemeCategory(cfg, TE_CAT_WIFI)
                                }
                                if (signalPkg != null) {
                                    setThemeCategory(cfg, TE_CAT_SIGNAL, signalPkg)
                                } else {
                                    removeThemeCategory(cfg, TE_CAT_SIGNAL)
                                }
                                removeThemeCategory(cfg, TE_CAT_SYSTEMUI)
                                removeThemeCategory(cfg, TE_CAT_ANDROID)
                                removeThemeCategory(cfg, TE_CAT_SETTINGS)
                                cfg.remove("systemThemeIcons")
                                cfg.remove("systemThemeIconTargets")
                            }
                        }
                        IconPackSource.THEME_STORE_APK, IconPackSource.ZEROONE_BUILTIN -> {
                            val pkg = pack.unifiedPackage ?: return false
                            // Reset RRO icon packs if this unified pack themes system/android
                            if (pack.supportsSystem || pack.supportsSettings) {
                                applyRroOverlays(emptyMap())
                            }
                            updateThemeEngineData { cfg ->
                                val targets = mutableListOf<String>()
                                if (pack.supportsSystem) {
                                    setThemeCategory(cfg, TE_CAT_ANDROID, pkg)
                                    setThemeCategory(cfg, TE_CAT_SYSTEMUI, pkg)
                                    targets += TE_CAT_ANDROID
                                    targets += TE_CAT_SYSTEMUI
                                }
                                if (pack.supportsSettings) {
                                    setThemeCategory(cfg, TE_CAT_SETTINGS, pkg)
                                    targets += TE_CAT_SETTINGS
                                }
                                if (pack.supportsWifi) {
                                    setThemeCategory(cfg, TE_CAT_WIFI, pkg)
                                    targets += TE_CAT_WIFI
                                }
                                if (pack.supportsSignal) {
                                    setThemeCategory(cfg, TE_CAT_SIGNAL, pkg)
                                    targets += TE_CAT_SIGNAL
                                }
                                if (pack.supportsSystem || pack.supportsSettings) {
                                    cfg.put("systemThemeIcons", pkg)
                                    cfg.put("systemThemeIconTargets", JSONArray(targets))
                                }
                            }
                        }
                    }
                }
                IconApplyScope.STATUS_BAR_ONLY -> {
                    val wifiPkg = resolveStatusBarPkg(pack, forWifi = true)
                    val signalPkg = resolveStatusBarPkg(pack, forWifi = false)
                    updateThemeEngineData { cfg ->
                        if (pack.supportsWifi && wifiPkg != null) setThemeCategory(cfg, TE_CAT_WIFI, wifiPkg)
                        if (pack.supportsSignal && signalPkg != null) setThemeCategory(cfg, TE_CAT_SIGNAL, signalPkg)
                    }
                }
                IconApplyScope.WIFI_ONLY -> {
                    val pkg = resolveStatusBarPkg(pack, forWifi = true) ?: return false
                    updateThemeEngineData { cfg -> setThemeCategory(cfg, TE_CAT_WIFI, pkg) }
                }
                IconApplyScope.SIGNAL_ONLY -> {
                    val pkg = resolveStatusBarPkg(pack, forWifi = false) ?: return false
                    updateThemeEngineData { cfg -> setThemeCategory(cfg, TE_CAT_SIGNAL, pkg) }
                }
            }
            true
        }.onFailure { Log.e(TAG, "applyPack(${pack.id}, $scope) failed", it) }.getOrDefault(false)
    }

    /** Resets everything (both RRO system icon packs and ThemeEngine Wi-Fi/Signal/System overrides). */
    fun resetAll(): Boolean = runCatching {
        applyRroOverlays(emptyMap())
        updateThemeEngineData { cfg ->
            removeThemeCategory(cfg, TE_CAT_WIFI)
            removeThemeCategory(cfg, TE_CAT_SIGNAL)
            removeThemeCategory(cfg, TE_CAT_SYSTEMUI)
            removeThemeCategory(cfg, TE_CAT_ANDROID)
            removeThemeCategory(cfg, TE_CAT_SETTINGS)
            cfg.remove("systemThemeIcons")
            cfg.remove("systemThemeIconTargets")
        }
        true
    }.onFailure { Log.e(TAG, "resetAll failed", it) }.getOrDefault(false)

    /** Resets only status bar Wi-Fi & Signal ThemeEngine overrides. */
    fun resetStatusBarOnly(): Boolean = runCatching {
        updateThemeEngineData { cfg ->
            removeThemeCategory(cfg, TE_CAT_WIFI)
            removeThemeCategory(cfg, TE_CAT_SIGNAL)
        }
        true
    }.onFailure { Log.e(TAG, "resetStatusBarOnly failed", it) }.getOrDefault(false)

    /** Clears any ThemeEngine references to [packageName] before uninstalling a downloaded pack. */
    fun clearPackageIfActive(packageName: String) {
        runCatching {
            updateThemeEngineData { cfg ->
                for (cat in listOf(TE_CAT_WIFI, TE_CAT_SIGNAL, TE_CAT_SYSTEMUI, TE_CAT_ANDROID, TE_CAT_SETTINGS)) {
                    val catThemes = cfg.optJSONObject("categoryThemes")
                    if (catThemes?.optString(cat) == packageName) {
                        removeThemeCategory(cfg, cat)
                    }
                }
                if (cfg.optString("systemThemeIcons") == packageName) {
                    cfg.remove("systemThemeIcons")
                    cfg.remove("systemThemeIconTargets")
                }
            }
        }
    }

    private fun resolveStatusBarPkg(pack: IconPackOption, forWifi: Boolean): String? {
        if (pack.source != IconPackSource.SYSTEM_RRO) return pack.unifiedPackage
        val candidates = listOfNotNull(
            pack.overlaysByCategory[CAT_ANDROID],
            pack.overlaysByCategory[CAT_SYSTEMUI],
        )
        val probe = if (forWifi) WIFI_PREVIEW_NAMES else SIGNAL_PREVIEW_NAMES
        for (pkg in candidates) {
            val res = runCatching { pm.getResourcesForApplication(pkg) }.getOrNull() ?: continue
            if (probe.any { res.getIdentifier(it, "drawable", pkg) != 0 }) return pkg
        }
        return candidates.firstOrNull()
    }

    private fun applyRroOverlays(overlaysByCategory: Map<String, String>) {
        val om = overlayManager ?: return
        val user = UserHandle.of(context.userId)
        val json = readThemeCustomizationJson()
        for (cat in ALL_RRO_CATEGORIES) {
            val pkg = overlaysByCategory[cat]
            if (pkg.isNullOrBlank()) json.remove(cat) else json.put(cat, pkg)
        }
        json.put(KEY_TIMESTAMP, System.currentTimeMillis())
        Settings.Secure.putStringForUser(
            context.contentResolver,
            Settings.Secure.THEME_CUSTOMIZATION_OVERLAY_PACKAGES,
            json.toString(),
            context.userId,
        )
        for (target in TARGET_PACKAGES) {
            val infos = runCatching { om.getOverlayInfosForTarget(target, user) }
                .getOrNull()
                ?.filter { it.isMutable && it.category in ALL_RRO_CATEGORIES }
                ?: continue
            for (info in infos) {
                val cat = info.category ?: continue
                val desiredPkg = overlaysByCategory[cat]
                val shouldEnable = desiredPkg != null && info.packageName == desiredPkg
                if (info.isEnabled != shouldEnable) {
                    runCatching { om.setEnabled(info.packageName, shouldEnable, user) }
                }
            }
        }
    }

    private data class ThemeEngineState(
        val systemPkg: String?,
        val androidPkg: String?,
        val wifiPkg: String?,
        val signalPkg: String?,
    )

    private fun readThemeEngineState(): ThemeEngineState {
        val cfg = readThemeEngineJson()
        val catThemes = cfg.optJSONObject("categoryThemes")
        val themes = cfg.optJSONObject("themes")
        fun activePkg(cat: String): String? {
            val fromCat = catThemes?.optString(cat)?.takeIf { it.isNotBlank() }
            if (fromCat != null) return fromCat
            val entry = themes?.optJSONObject(cat)
            if (entry != null && entry.optBoolean("enabled", false)) {
                return entry.optString("packageName").takeIf { it.isNotBlank() }
            }
            return null
        }
        val unified = cfg.optString("systemThemeIcons").takeIf { it.isNotBlank() }
        return ThemeEngineState(
            systemPkg = activePkg(TE_CAT_SYSTEMUI) ?: unified,
            androidPkg = activePkg(TE_CAT_ANDROID) ?: unified,
            wifiPkg = activePkg(TE_CAT_WIFI),
            signalPkg = activePkg(TE_CAT_SIGNAL),
        )
    }

    private fun readThemeEngineJson(): JSONObject {
        val raw = Settings.Secure.getStringForUser(
            context.contentResolver,
            KEY_THEME_ENGINE_DATA,
            context.userId,
        )
        return try {
            if (raw.isNullOrBlank()) JSONObject() else JSONObject(raw)
        } catch (_: JSONException) {
            JSONObject()
        }
    }

    private fun updateThemeEngineData(mutate: (JSONObject) -> Unit) {
        val cfg = readThemeEngineJson()
        mutate(cfg)
        cfg.put("_updated", System.currentTimeMillis())
        Settings.Secure.putStringForUser(
            context.contentResolver,
            KEY_THEME_ENGINE_DATA,
            cfg.toString(),
            context.userId,
        )
    }

    private fun setThemeCategory(cfg: JSONObject, category: String, packageName: String) {
        val themes = cfg.optJSONObject("themes") ?: JSONObject().also { cfg.put("themes", it) }
        themes.put(
            category,
            JSONObject().apply {
                put("enabled", true)
                put("packageName", packageName)
            },
        )
        val catThemes = cfg.optJSONObject("categoryThemes") ?: JSONObject().also { cfg.put("categoryThemes", it) }
        catThemes.put(category, packageName)
    }

    private fun removeThemeCategory(cfg: JSONObject, category: String) {
        cfg.optJSONObject("themes")?.remove(category)
        cfg.optJSONObject("categoryThemes")?.remove(category)
    }

    private fun inspectThemeEngineTargets(packageName: String, requireArray: Boolean = false): Set<String> {
        val res = runCatching { pm.getResourcesForApplication(packageName) }.getOrNull() ?: return emptySet()
        val found = LinkedHashSet<String>()
        if (res.getIdentifier("target_wifi", "array", packageName) != 0 ||
            (!requireArray && res.getIdentifier("ic_wifi_signal_4", "drawable", packageName) != 0)
        ) {
            found += "wifi"
        }
        if (res.getIdentifier("target_signal", "array", packageName) != 0 ||
            (!requireArray && res.getIdentifier("ic_signal_cellular_4_4_bar", "drawable", packageName) != 0)
        ) {
            found += "signal"
        }
        if (res.getIdentifier("target_systemui", "array", packageName) != 0 ||
            res.getIdentifier("target_systemui_icons", "array", packageName) != 0
        ) {
            found += "systemui"
        }
        if (res.getIdentifier("target_android", "array", packageName) != 0) {
            found += "android"
        }
        if (res.getIdentifier("target_settings", "array", packageName) != 0) {
            found += "settings"
        }
        return found
    }

    private fun readActiveRroPackages(): Set<String> {
        val json = readThemeCustomizationJson()
        return ALL_RRO_CATEGORIES.mapNotNull { cat ->
            json.optString(cat).takeIf { it.isNotBlank() }
        }.toSet()
    }

    private fun readThemeCustomizationJson(): JSONObject {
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

    private fun isStandardRroSuffix(pkg: String): Boolean =
        pkg.endsWith(".android") ||
            pkg.endsWith(".systemui") ||
            pkg.endsWith(".settings") ||
            pkg.endsWith(".launcher") ||
            pkg.endsWith(".themepicker") ||
            pkg.endsWith(".apps")

    private fun labelForPackage(pkg: String): String {
        val raw = runCatching {
            pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
        }.getOrNull()
        return if (pkg.startsWith(ZEROONE_BUILTIN_PREFIX)) {
            raw?.ifBlank { prettifyFamilyId(pkg.substringAfterLast('.')) }
                ?: prettifyFamilyId(pkg.substringAfterLast('.'))
        } else {
            cleanLabel(raw, familyKey(pkg))
        }
    }

    private fun familyKey(packageName: String): String {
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
        val stripped = raw.trim()
            .replace(Regex("\\s*(Android|SystemUI|System UI|Settings|Launcher|ThemePicker|Unified)\\s*$", RegexOption.IGNORE_CASE), "")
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
        "ios" -> "iOS Minimal"
        else -> id.replace('_', ' ').replace('-', ' ')
            .split(' ')
            .filter { it.isNotBlank() }
            .joinToString(" ") { word ->
                word.replaceFirstChar { c -> c.titlecase(Locale.ROOT) }
            }
    }

    private fun loadPreviews(packages: List<String>, sizePx: Int): List<ImageBitmap> {
        val result = ArrayList<ImageBitmap>(PREVIEW_SLOTS.size)
        for (candidates in PREVIEW_SLOTS) {
            loadSingleDrawable(packages, candidates, sizePx)?.let(result::add)
        }
        return result
    }

    private fun loadSingleDrawable(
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
        private const val KEY_THEME_ENGINE_DATA = "theme_engine_data"

        private const val ZEROONE_BUILTIN_PREFIX = "org.zeroone.theme.icon_pack."
        private const val ICON_PACK_PKG_PREFIX = "com.android.theme.icon_pack."
        private const val META_ZEROONE_BUILTIN = "org.zeroone.theme.BUILTIN"

        const val TE_CAT_WIFI = "statusbar_wifi"
        const val TE_CAT_SIGNAL = "statusbar_signal"
        const val TE_CAT_SYSTEMUI = "systemui"
        const val TE_CAT_ANDROID = "android"
        const val TE_CAT_SETTINGS = "settings"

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

        val ALL_RRO_CATEGORIES = listOf(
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

        private val WIFI_PREVIEW_NAMES = listOf(
            "ic_wifi_signal_4",
            "ic_qs_wifi_4",
            "ic_qs_wifi_3",
            "ic_signal_wifi_4_bar",
            "ic_tuner_statusbar_wifi",
        )

        private val SIGNAL_PREVIEW_NAMES = listOf(
            "ic_signal_cellular_4_4_bar",
            "ic_signal_cellular_4_5_bar",
            "ic_signal_cellular_3_4_bar",
            "ic_signal_location",
            "ic_qs_airplane",
        )

        private val PREVIEW_SLOTS = listOf(
            WIFI_PREVIEW_NAMES,
            SIGNAL_PREVIEW_NAMES,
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
