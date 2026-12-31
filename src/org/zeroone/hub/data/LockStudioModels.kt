/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.data

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.net.Uri
import android.provider.Settings
import android.util.Base64
import android.util.Log
import androidx.compose.runtime.Immutable
import java.io.File
import java.io.FileOutputStream
import org.json.JSONObject
import org.zeroone.hub.R

object LockStudioConst {
    const val SECURE_CONFIG = "zeroone_lock_studio_config"
    const val SECURE_MASK_REV = "zeroone_lock_studio_mask_rev"
    const val SECURE_CUSTOM_CLOCK_FACE = "lock_screen_custom_clock_face"
    const val NATIVE_CLOCK_ID = "ZEROONE_LOCK_STUDIO"
    val DATA_DIR = File("/data/misc/zeroone_lockstudio")
    val SUBJECT_FILE = File(DATA_DIR, "depth_subject.png")
    val BG_FILE = File(DATA_DIR, "depth_bg.png")

    const val LAYOUT_STACKED = 0
    const val LAYOUT_HORIZONTAL = 1
    const val LAYOUT_GIANT_BLEED = 2
    const val LAYOUT_DIAGONAL = 3
    const val LAYOUT_EDITORIAL = 4
    const val LAYOUT_ASYMMETRIC = 5
    const val LAYOUT_VERTICAL = 6
    const val LAYOUT_MINIMAL_PILL = 7
    const val LAYOUT_SPLIT_BAR = 8
    const val LAYOUT_ANALOG_HYBRID = 9
    const val LAYOUT_DOT_MATRIX = 10
    const val LAYOUT_WORD_CLOCK = 11
    const val LAYOUT_MAGAZINE_FRAME = 12
    const val LAYOUT_ORBIT_RINGS = 13

    const val FONT_SANS = 0
    const val FONT_SERIF = 1
    const val FONT_CONDENSED = 2
    const val FONT_MONO = 3
    const val FONT_GEOMETRIC = 4
    const val FONT_SLAB = 5
    const val FONT_CURSIVE = 6

    const val MATERIAL_SOLID = 0
    const val MATERIAL_LIQUID_GLASS = 1
    const val MATERIAL_GYRO_METALLIC = 2
    const val MATERIAL_IRIDESCENT = 3
    const val MATERIAL_HOLLOW = 4
    const val MATERIAL_NEON = 5
    const val MATERIAL_DUOTONE = 6
    const val MATERIAL_GRADIENT = 7
    const val MATERIAL_LIQUID_CHROME = 8
    const val MATERIAL_AURORA_SILK = 9
    const val MATERIAL_FROSTED_GLASS = 10

    const val BACKDROP_ORIGINAL = 0
    const val BACKDROP_COLOR_POP_BW = 1
    const val BACKDROP_CINEMA = 2
    const val BACKDROP_POSTER = 3
    const val BACKDROP_MATTE_FRAME = 4

    const val AMBIENT_NONE = 0
    const val AMBIENT_BOKEH = 1
    const val AMBIENT_STARLIGHT = 2
    const val AMBIENT_AURORA = 3
    const val AMBIENT_RAIN = 4

    const val COLOR_ADAPTIVE = 0
    const val COLOR_WHITE = 1
    const val COLOR_CUSTOM = 2

    const val DATE_ABOVE = 0
    const val DATE_BELOW = 1
    const val DATE_EDITORIAL_HEADER = 2

    const val NOTIF_FADE_AND_COMPACT = 0
    const val NOTIF_FADE_DEPTH_ONLY = 1
    const val NOTIF_KEEP_DEPTH = 2

    /** Depth "Keep the clock readable" modes. */
    const val FIT_AUTO = 0
    const val FIT_CLOCK_FRONT = 1
    const val FIT_OFF = 2
}

@Immutable
data class LockStudioConfig(
    val enabled: Boolean = false,
    val presetName: String = "Liquid Glass 0ne",
    val layout: Int = LockStudioConst.LAYOUT_STACKED,
    val fontFamily: Int = LockStudioConst.FONT_SANS,
    val fontWeight: Int = 700,
    val hourWeight: Int = -1,
    val scale: Float = 1.0f,
    val stretchX: Float = 1.0f,
    val slantDeg: Float = 0f,
    val letterSpacing: Float = 0f,
    val lineHeightScale: Float = 0.86f,
    val rotationDeg: Float = 0f,
    val offsetX: Float = 0f,
    val offsetY: Float = -0.14f,
    val alignment: Int = 0,
    val use24h: Int = 0,
    val showSeconds: Boolean = false,
    val material: Int = LockStudioConst.MATERIAL_LIQUID_GLASS,
    val colorMode: Int = LockStudioConst.COLOR_ADAPTIVE,
    val primaryColor: Int = 0xFFFFFFFF.toInt(),
    val secondaryColor: Int = 0xFF7DD3FC.toInt(),
    val opacity: Float = 0.96f,
    val strokeWidth: Float = 3.5f,
    val shadowRadius: Float = 12f,
    val shadowOpacity: Float = 0.36f,
    val glassBlur: Float = 12f,
    val aodOutlineMorph: Boolean = true,
    val showDate: Boolean = true,
    val datePosition: Int = LockStudioConst.DATE_ABOVE,
    val dateFormat: Int = 0,
    val tagline: String = "",
    val depthEnabled: Boolean = false,
    val depthWallpaperId: Int = -1,
    val depthScale: Float = 1.0f,
    val depthOffsetX: Float = 0f,
    val depthOffsetY: Float = 0f,
    val depthOpacity: Float = 1.0f,
    val depthFeatherPx: Float = 0f,
    val subjectCastShadow: Float = 0f,
    val bgDim: Float = 0f,
    val bgBlur: Float = 0f,
    val backdropStyle: Int = LockStudioConst.BACKDROP_ORIGINAL,
    val ambientEffect: Int = LockStudioConst.AMBIENT_NONE,
    val parallaxStrength: Float = 0.45f,
    val notifBehavior: Int = LockStudioConst.NOTIF_FADE_AND_COMPACT,
    // Keep the clock readable over the depth subject (see LockStudioDepthFit)
    val depthFit: Int = LockStudioConst.FIT_AUTO,
    val fitDy: Float = 0f,
    val fitScale: Float = 1f,
    val fitFront: Boolean = false,
    /** The person placed the clock by hand: Auto-fit only reports, it does not move it. */
    val fitManual: Boolean = false,
) {
    /**
     * What the lockscreen draws. Offset and scale are the person's own values plus the Auto-fit
     * adjustment; "clock in front" means no subject over the clock, so depth is off there.
     * SystemUI only ever reads these effective values, so it needs no fit logic of its own.
     */
    fun effective(): LockStudioConfig {
        if (!depthEnabled) return this
        return when (depthFit) {
            LockStudioConst.FIT_CLOCK_FRONT -> copy(depthEnabled = false)
            LockStudioConst.FIT_AUTO -> when {
                fitManual -> this
                fitFront -> copy(depthEnabled = false)
                else -> copy(
                    offsetY = (offsetY + fitDy).coerceIn(-0.42f, 0.42f),
                    scale = (scale * fitScale).coerceIn(0.45f, 2.2f),
                )
            }
            else -> this
        }
    }

    fun toJson(includeEnabled: Boolean = true): String = JSONObject().apply {
        val eff = effective()
        if (includeEnabled) put("enabled", enabled)
        put("presetName", presetName)
        put("layout", layout)
        put("fontFamily", fontFamily)
        put("fontWeight", fontWeight)
        put("hourWeight", hourWeight)
        put("scale", eff.scale.toDouble())
        put("userScale", scale.toDouble())
        put("stretchX", stretchX.toDouble())
        put("slantDeg", slantDeg.toDouble())
        put("letterSpacing", letterSpacing.toDouble())
        put("lineHeightScale", lineHeightScale.toDouble())
        put("rotationDeg", rotationDeg.toDouble())
        put("offsetX", offsetX.toDouble())
        put("offsetY", eff.offsetY.toDouble())
        put("userOffsetY", offsetY.toDouble())
        put("alignment", alignment)
        put("use24h", use24h)
        put("showSeconds", showSeconds)
        put("material", material)
        put("colorMode", colorMode)
        put("primaryColor", primaryColor)
        put("secondaryColor", secondaryColor)
        put("opacity", opacity.toDouble())
        put("strokeWidth", strokeWidth.toDouble())
        put("shadowRadius", shadowRadius.toDouble())
        put("shadowOpacity", shadowOpacity.toDouble())
        put("glassBlur", glassBlur.toDouble())
        put("aodOutlineMorph", aodOutlineMorph)
        put("showDate", showDate)
        put("datePosition", datePosition)
        put("dateFormat", dateFormat)
        put("tagline", tagline)
        put("depthEnabled", eff.depthEnabled)
        put("userDepthEnabled", depthEnabled)
        put("depthWallpaperId", depthWallpaperId)
        put("depthScale", depthScale.toDouble())
        put("depthOffsetX", depthOffsetX.toDouble())
        put("depthOffsetY", depthOffsetY.toDouble())
        put("depthOpacity", depthOpacity.toDouble())
        put("depthFeatherPx", depthFeatherPx.toDouble())
        put("subjectCastShadow", subjectCastShadow.toDouble())
        put("bgDim", bgDim.toDouble())
        put("bgBlur", bgBlur.toDouble())
        put("backdropStyle", backdropStyle)
        put("ambientEffect", ambientEffect)
        put("parallaxStrength", parallaxStrength.toDouble())
        put("notifBehavior", notifBehavior)
        put("depthFit", depthFit)
        put("fitDy", fitDy.toDouble())
        put("fitScale", fitScale.toDouble())
        put("fitFront", fitFront)
        put("fitManual", fitManual)
    }.toString()

    /** Compact shareable code ("0NE1:...") for sharing clock recipes in chat/Telegram. */
    fun encodeShareCode(): String {
        val raw = toJson(includeEnabled = false).toByteArray(Charsets.UTF_8)
        return "0NE1:" + Base64.encodeToString(raw, Base64.NO_WRAP or Base64.URL_SAFE)
    }

    companion object {
        fun fromJson(raw: String?, preserveEnabled: Boolean? = null): LockStudioConfig? {
            if (raw.isNullOrBlank()) return null
            return runCatching {
                val j = JSONObject(raw)
                LockStudioConfig(
                    enabled = preserveEnabled ?: j.optBoolean("enabled", false),
                    presetName = j.optString("presetName", "Custom"),
                    layout = j.optInt("layout", LockStudioConst.LAYOUT_STACKED).coerceIn(0, 13),
                    fontFamily = j.optInt("fontFamily", LockStudioConst.FONT_SANS).coerceIn(0, 6),
                    fontWeight = j.optInt("fontWeight", 700).coerceIn(100, 900),
                    hourWeight = j.optInt("hourWeight", -1).let { if (it < 0) -1 else it.coerceIn(100, 900) },
                    scale = j.optDouble("userScale", j.optDouble("scale", 1.0)).toFloat().coerceIn(0.45f, 2.2f),
                    stretchX = j.optDouble("stretchX", 1.0).toFloat().coerceIn(0.65f, 1.45f),
                    slantDeg = j.optDouble("slantDeg", 0.0).toFloat().coerceIn(-18f, 18f),
                    letterSpacing = j.optDouble("letterSpacing", 0.0).toFloat().coerceIn(-8f, 24f),
                    lineHeightScale = j.optDouble("lineHeightScale", 0.86).toFloat().coerceIn(0.70f, 1.25f),
                    rotationDeg = j.optDouble("rotationDeg", 0.0).toFloat().coerceIn(-30f, 30f),
                    offsetX = j.optDouble("offsetX", 0.0).toFloat().coerceIn(-0.45f, 0.45f),
                    offsetY = j.optDouble("userOffsetY", j.optDouble("offsetY", -0.14)).toFloat().coerceIn(-0.42f, 0.42f),
                    alignment = j.optInt("alignment", 0).coerceIn(0, 2),
                    use24h = j.optInt("use24h", 0).coerceIn(0, 2),
                    showSeconds = j.optBoolean("showSeconds", false),
                    material = j.optInt("material", LockStudioConst.MATERIAL_LIQUID_GLASS).coerceIn(0, 10),
                    colorMode = j.optInt("colorMode", LockStudioConst.COLOR_ADAPTIVE).coerceIn(0, 2),
                    primaryColor = j.optInt("primaryColor", 0xFFFFFFFF.toInt()),
                    secondaryColor = j.optInt("secondaryColor", 0xFF7DD3FC.toInt()),
                    opacity = j.optDouble("opacity", 0.96).toFloat().coerceIn(0.20f, 1.0f),
                    strokeWidth = j.optDouble("strokeWidth", 3.5).toFloat().coerceIn(1.0f, 12.0f),
                    shadowRadius = j.optDouble("shadowRadius", 12.0).toFloat().coerceIn(0f, 36f),
                    shadowOpacity = j.optDouble("shadowOpacity", 0.36).toFloat().coerceIn(0f, 0.95f),
                    glassBlur = j.optDouble("glassBlur", 12.0).toFloat().coerceIn(0f, 24f),
                    aodOutlineMorph = j.optBoolean("aodOutlineMorph", true),
                    showDate = j.optBoolean("showDate", true),
                    datePosition = j.optInt("datePosition", LockStudioConst.DATE_ABOVE).coerceIn(0, 2),
                    dateFormat = j.optInt("dateFormat", 0).coerceIn(0, 3),
                    tagline = j.optString("tagline", "").take(48),
                    depthEnabled = j.optBoolean("userDepthEnabled", j.optBoolean("depthEnabled", false)),
                    depthWallpaperId = j.optInt("depthWallpaperId", -1),
                    depthScale = j.optDouble("depthScale", 1.0).toFloat().coerceIn(0.80f, 1.30f),
                    depthOffsetX = j.optDouble("depthOffsetX", 0.0).toFloat().coerceIn(-0.25f, 0.25f),
                    depthOffsetY = j.optDouble("depthOffsetY", 0.0).toFloat().coerceIn(-0.25f, 0.25f),
                    depthOpacity = j.optDouble("depthOpacity", 1.0).toFloat().coerceIn(0.25f, 1.0f),
                    depthFeatherPx = j.optDouble("depthFeatherPx", 0.0).toFloat().coerceIn(0f, 14f),
                    subjectCastShadow = j.optDouble("subjectCastShadow", 0.0).toFloat().coerceIn(0f, 1.0f),
                    bgDim = j.optDouble("bgDim", 0.0).toFloat().coerceIn(0f, 0.65f),
                    bgBlur = j.optDouble("bgBlur", 0.0).toFloat().coerceIn(0f, 24f),
                    backdropStyle = j.optInt("backdropStyle", LockStudioConst.BACKDROP_ORIGINAL).coerceIn(0, 4),
                    ambientEffect = j.optInt("ambientEffect", LockStudioConst.AMBIENT_NONE).coerceIn(0, 4),
                    parallaxStrength = j.optDouble("parallaxStrength", 0.45).toFloat().coerceIn(0f, 1.0f),
                    notifBehavior = j.optInt("notifBehavior", LockStudioConst.NOTIF_FADE_AND_COMPACT).coerceIn(0, 2),
                    depthFit = j.optInt("depthFit", LockStudioConst.FIT_AUTO).coerceIn(0, 2),
                    fitDy = j.optDouble("fitDy", 0.0).toFloat().coerceIn(-0.30f, 0.30f),
                    fitScale = j.optDouble("fitScale", 1.0).toFloat().coerceIn(0.70f, 1.0f),
                    fitFront = j.optBoolean("fitFront", false),
                    fitManual = j.optBoolean("fitManual", false),
                )
            }.getOrNull()
        }

        fun decodeShareCode(input: String, currentEnabled: Boolean, currentDepth: Boolean): LockStudioConfig? {
            val trimmed = input.trim()
            val jsonStr = if (trimmed.startsWith("0NE1:")) {
                runCatching {
                    val bytes = Base64.decode(trimmed.removePrefix("0NE1:").trim(), Base64.URL_SAFE or Base64.DEFAULT)
                    String(bytes, Charsets.UTF_8)
                }.getOrNull()
            } else if (trimmed.startsWith("{")) {
                trimmed
            } else {
                null
            }
            return fromJson(jsonStr, preserveEnabled = currentEnabled)?.copy(depthEnabled = currentDepth)
        }
    }
}

@Immutable
data class LockStudioPreset(
    val category: String,
    val config: LockStudioConfig,
)

val LOCK_STUDIO_PRESET_CATEGORIES: List<String> = listOf(
    "All",
    "Signature",
    "Glass",
    "Editorial",
    "Minimal",
    "Tech",
)

val LOCK_STUDIO_PRESET_CATALOG: List<LockStudioPreset> = listOf(
    // --- Out-of-the-Mind Signature Editions ---
    LockStudioPreset(
        category = "Signature",
        config = LockStudioConfig(
            presetName = "Color-Pop Magazine",
            layout = LockStudioConst.LAYOUT_MAGAZINE_FRAME,
            fontFamily = LockStudioConst.FONT_SERIF,
            fontWeight = 800,
            scale = 1.08f,
            material = LockStudioConst.MATERIAL_LIQUID_GLASS,
            colorMode = LockStudioConst.COLOR_WHITE,
            backdropStyle = LockStudioConst.BACKDROP_COLOR_POP_BW,
            datePosition = LockStudioConst.DATE_BELOW,
            dateFormat = 1,
            tagline = "ZEROONE STUDIO",
            offsetY = -0.20f,
        ),
    ),
    LockStudioPreset(
        category = "Signature",
        config = LockStudioConfig(
            presetName = "Mercury Liquid",
            layout = LockStudioConst.LAYOUT_STACKED,
            fontFamily = LockStudioConst.FONT_CONDENSED,
            fontWeight = 900,
            scale = 1.18f,
            lineHeightScale = 0.80f,
            material = LockStudioConst.MATERIAL_LIQUID_CHROME,
            colorMode = LockStudioConst.COLOR_CUSTOM,
            primaryColor = 0xFFE2E8F0.toInt(),
            secondaryColor = 0xFF7DD3FC.toInt(),
            ambientEffect = LockStudioConst.AMBIENT_STARLIGHT,
            datePosition = LockStudioConst.DATE_EDITORIAL_HEADER,
            dateFormat = 1,
            offsetY = -0.14f,
        ),
    ),
    LockStudioPreset(
        category = "Signature",
        config = LockStudioConfig(
            presetName = "Aurora Plasma",
            layout = LockStudioConst.LAYOUT_HORIZONTAL,
            fontFamily = LockStudioConst.FONT_GEOMETRIC,
            fontWeight = 800,
            scale = 1.20f,
            material = LockStudioConst.MATERIAL_AURORA_SILK,
            colorMode = LockStudioConst.COLOR_CUSTOM,
            primaryColor = 0xFF4ADE80.toInt(),
            secondaryColor = 0xFFC084FC.toInt(),
            ambientEffect = LockStudioConst.AMBIENT_AURORA,
            datePosition = LockStudioConst.DATE_ABOVE,
            dateFormat = 1,
            offsetY = -0.22f,
        ),
    ),
    LockStudioPreset(
        category = "Signature",
        config = LockStudioConfig(
            presetName = "Spatial Orbit",
            layout = LockStudioConst.LAYOUT_ORBIT_RINGS,
            fontFamily = LockStudioConst.FONT_GEOMETRIC,
            fontWeight = 700,
            scale = 1.04f,
            showSeconds = true,
            material = LockStudioConst.MATERIAL_FROSTED_GLASS,
            colorMode = LockStudioConst.COLOR_ADAPTIVE,
            ambientEffect = LockStudioConst.AMBIENT_BOKEH,
            datePosition = LockStudioConst.DATE_BELOW,
            dateFormat = 1,
            offsetY = -0.15f,
        ),
    ),
    LockStudioPreset(
        category = "Signature",
        config = LockStudioConfig(
            presetName = "Leica Gallery Mat",
            layout = LockStudioConst.LAYOUT_MAGAZINE_FRAME,
            fontFamily = LockStudioConst.FONT_SERIF,
            fontWeight = 700,
            scale = 1.02f,
            material = LockStudioConst.MATERIAL_FROSTED_GLASS,
            colorMode = LockStudioConst.COLOR_WHITE,
            backdropStyle = LockStudioConst.BACKDROP_MATTE_FRAME,
            datePosition = LockStudioConst.DATE_BELOW,
            dateFormat = 0,
            tagline = "GALLERY EDITION",
            offsetY = -0.24f,
        ),
    ),

    // --- Glass & Depth ---
    LockStudioPreset(
        category = "Glass",
        config = LockStudioConfig(
            presetName = "Liquid Glass 0ne",
            layout = LockStudioConst.LAYOUT_STACKED,
            fontFamily = LockStudioConst.FONT_SANS,
            fontWeight = 800,
            scale = 1.08f,
            lineHeightScale = 0.84f,
            material = LockStudioConst.MATERIAL_LIQUID_GLASS,
            colorMode = LockStudioConst.COLOR_ADAPTIVE,
            datePosition = LockStudioConst.DATE_EDITORIAL_HEADER,
            dateFormat = 1,
            offsetY = -0.14f,
        ),
    ),
    LockStudioPreset(
        category = "Glass",
        config = LockStudioConfig(
            presetName = "Titanium Foil",
            layout = LockStudioConst.LAYOUT_STACKED,
            fontFamily = LockStudioConst.FONT_CONDENSED,
            fontWeight = 800,
            scale = 1.18f,
            stretchX = 0.92f,
            lineHeightScale = 0.82f,
            material = LockStudioConst.MATERIAL_GYRO_METALLIC,
            colorMode = LockStudioConst.COLOR_CUSTOM,
            primaryColor = 0xFFE2E8F0.toInt(),
            secondaryColor = 0xFF94A3B8.toInt(),
            offsetY = -0.15f,
        ),
    ),
    LockStudioPreset(
        category = "Glass",
        config = LockStudioConfig(
            presetName = "Prism Depth",
            layout = LockStudioConst.LAYOUT_HORIZONTAL,
            fontFamily = LockStudioConst.FONT_GEOMETRIC,
            fontWeight = 800,
            scale = 1.24f,
            material = LockStudioConst.MATERIAL_IRIDESCENT,
            colorMode = LockStudioConst.COLOR_CUSTOM,
            primaryColor = 0xFFFFFFFF.toInt(),
            secondaryColor = 0xFFC084FC.toInt(),
            datePosition = LockStudioConst.DATE_ABOVE,
            dateFormat = 1,
            offsetY = -0.22f,
        ),
    ),
    LockStudioPreset(
        category = "Glass",
        config = LockStudioConfig(
            presetName = "Rose Gold Watch",
            layout = LockStudioConst.LAYOUT_ANALOG_HYBRID,
            fontFamily = LockStudioConst.FONT_SERIF,
            fontWeight = 600,
            scale = 1.06f,
            showSeconds = true,
            material = LockStudioConst.MATERIAL_GYRO_METALLIC,
            colorMode = LockStudioConst.COLOR_CUSTOM,
            primaryColor = 0xFFFDE68A.toInt(),
            secondaryColor = 0xFFF59E0B.toInt(),
            datePosition = LockStudioConst.DATE_BELOW,
            dateFormat = 1,
            offsetY = -0.16f,
        ),
    ),
    LockStudioPreset(
        category = "Glass",
        config = LockStudioConfig(
            presetName = "Obsidian Split",
            layout = LockStudioConst.LAYOUT_SPLIT_BAR,
            fontFamily = LockStudioConst.FONT_CONDENSED,
            fontWeight = 600,
            hourWeight = 900,
            scale = 1.22f,
            material = LockStudioConst.MATERIAL_GYRO_METALLIC,
            colorMode = LockStudioConst.COLOR_CUSTOM,
            primaryColor = 0xFFE2E8F0.toInt(),
            secondaryColor = 0xFF7DD3FC.toInt(),
            datePosition = LockStudioConst.DATE_ABOVE,
            dateFormat = 0,
            offsetY = -0.22f,
        ),
    ),
    LockStudioPreset(
        category = "Glass",
        config = LockStudioConfig(
            presetName = "Sunset Gradient",
            layout = LockStudioConst.LAYOUT_STACKED,
            fontFamily = LockStudioConst.FONT_GEOMETRIC,
            fontWeight = 900,
            scale = 1.12f,
            lineHeightScale = 0.82f,
            material = LockStudioConst.MATERIAL_GRADIENT,
            colorMode = LockStudioConst.COLOR_CUSTOM,
            primaryColor = 0xFFFDBA74.toInt(),
            secondaryColor = 0xFFFB7185.toInt(),
            datePosition = LockStudioConst.DATE_ABOVE,
            dateFormat = 1,
            offsetY = -0.15f,
        ),
    ),
    LockStudioPreset(
        category = "Glass",
        config = LockStudioConfig(
            presetName = "Monet Word Glass",
            layout = LockStudioConst.LAYOUT_WORD_CLOCK,
            fontFamily = LockStudioConst.FONT_SANS,
            fontWeight = 500,
            hourWeight = 900,
            scale = 1.04f,
            lineHeightScale = 0.90f,
            material = LockStudioConst.MATERIAL_LIQUID_GLASS,
            colorMode = LockStudioConst.COLOR_ADAPTIVE,
            datePosition = LockStudioConst.DATE_EDITORIAL_HEADER,
            dateFormat = 1,
            offsetY = -0.16f,
        ),
    ),

    // --- Editorial & Magazine ---
    LockStudioPreset(
        category = "Editorial",
        config = LockStudioConfig(
            presetName = "HyperOS Magazine",
            layout = LockStudioConst.LAYOUT_GIANT_BLEED,
            fontFamily = LockStudioConst.FONT_SERIF,
            fontWeight = 700,
            scale = 0.96f,
            stretchX = 0.88f,
            lineHeightScale = 0.80f,
            material = LockStudioConst.MATERIAL_SOLID,
            colorMode = LockStudioConst.COLOR_WHITE,
            opacity = 0.95f,
            datePosition = LockStudioConst.DATE_EDITORIAL_HEADER,
            dateFormat = 1,
            tagline = "ZEROONE 17",
            offsetY = -0.10f,
        ),
    ),
    LockStudioPreset(
        category = "Editorial",
        config = LockStudioConfig(
            presetName = "Duotone Swiss",
            layout = LockStudioConst.LAYOUT_ASYMMETRIC,
            fontFamily = LockStudioConst.FONT_SANS,
            fontWeight = 800,
            hourWeight = 900,
            scale = 1.12f,
            slantDeg = -8f,
            material = LockStudioConst.MATERIAL_DUOTONE,
            colorMode = LockStudioConst.COLOR_ADAPTIVE,
            strokeWidth = 4.2f,
            datePosition = LockStudioConst.DATE_BELOW,
            offsetY = -0.18f,
        ),
    ),
    LockStudioPreset(
        category = "Editorial",
        config = LockStudioConfig(
            presetName = "Diagonal Kinetic",
            layout = LockStudioConst.LAYOUT_DIAGONAL,
            fontFamily = LockStudioConst.FONT_CONDENSED,
            fontWeight = 800,
            scale = 1.06f,
            stretchX = 1.14f,
            rotationDeg = -10f,
            material = LockStudioConst.MATERIAL_GRADIENT,
            colorMode = LockStudioConst.COLOR_CUSTOM,
            primaryColor = 0xFFFEF08A.toInt(),
            secondaryColor = 0xFFFB7185.toInt(),
            offsetY = -0.13f,
        ),
    ),
    LockStudioPreset(
        category = "Editorial",
        config = LockStudioConfig(
            presetName = "Poetic Word",
            layout = LockStudioConst.LAYOUT_WORD_CLOCK,
            fontFamily = LockStudioConst.FONT_SERIF,
            fontWeight = 400,
            hourWeight = 800,
            scale = 1.02f,
            lineHeightScale = 0.92f,
            alignment = 1,
            material = LockStudioConst.MATERIAL_SOLID,
            colorMode = LockStudioConst.COLOR_WHITE,
            opacity = 0.94f,
            datePosition = LockStudioConst.DATE_ABOVE,
            dateFormat = 1,
            offsetX = 0.02f,
            offsetY = -0.16f,
        ),
    ),
    LockStudioPreset(
        category = "Editorial",
        config = LockStudioConfig(
            presetName = "Vogue Hollow",
            layout = LockStudioConst.LAYOUT_GIANT_BLEED,
            fontFamily = LockStudioConst.FONT_SERIF,
            fontWeight = 700,
            scale = 0.98f,
            stretchX = 0.90f,
            lineHeightScale = 0.80f,
            material = LockStudioConst.MATERIAL_HOLLOW,
            colorMode = LockStudioConst.COLOR_WHITE,
            strokeWidth = 2.8f,
            opacity = 0.95f,
            datePosition = LockStudioConst.DATE_EDITORIAL_HEADER,
            dateFormat = 1,
            offsetY = -0.12f,
        ),
    ),
    LockStudioPreset(
        category = "Editorial",
        config = LockStudioConfig(
            presetName = "Calligraphy Noir",
            layout = LockStudioConst.LAYOUT_HORIZONTAL,
            fontFamily = LockStudioConst.FONT_CURSIVE,
            fontWeight = 700,
            scale = 1.24f,
            material = LockStudioConst.MATERIAL_GYRO_METALLIC,
            colorMode = LockStudioConst.COLOR_CUSTOM,
            primaryColor = 0xFFFEF3C7.toInt(),
            secondaryColor = 0xFFF59E0B.toInt(),
            datePosition = LockStudioConst.DATE_BELOW,
            dateFormat = 0,
            tagline = "TIMELESS",
            offsetY = -0.20f,
        ),
    ),

    // --- Minimal & Clean ---
    LockStudioPreset(
        category = "Minimal",
        config = LockStudioConfig(
            presetName = "Minimal Glass Pill",
            layout = LockStudioConst.LAYOUT_MINIMAL_PILL,
            fontFamily = LockStudioConst.FONT_MONO,
            fontWeight = 600,
            scale = 1.05f,
            material = LockStudioConst.MATERIAL_LIQUID_GLASS,
            colorMode = LockStudioConst.COLOR_WHITE,
            datePosition = LockStudioConst.DATE_BELOW,
            dateFormat = 2,
            offsetY = -0.26f,
        ),
    ),
    LockStudioPreset(
        category = "Minimal",
        config = LockStudioConfig(
            presetName = "Chronograph 0ne",
            layout = LockStudioConst.LAYOUT_ANALOG_HYBRID,
            fontFamily = LockStudioConst.FONT_GEOMETRIC,
            fontWeight = 600,
            scale = 1.04f,
            showSeconds = true,
            material = LockStudioConst.MATERIAL_LIQUID_GLASS,
            colorMode = LockStudioConst.COLOR_ADAPTIVE,
            datePosition = LockStudioConst.DATE_ABOVE,
            dateFormat = 1,
            offsetY = -0.16f,
        ),
    ),
    LockStudioPreset(
        category = "Minimal",
        config = LockStudioConfig(
            presetName = "Swiss Split",
            layout = LockStudioConst.LAYOUT_SPLIT_BAR,
            fontFamily = LockStudioConst.FONT_GEOMETRIC,
            fontWeight = 400,
            hourWeight = 800,
            scale = 1.18f,
            material = LockStudioConst.MATERIAL_SOLID,
            colorMode = LockStudioConst.COLOR_ADAPTIVE,
            datePosition = LockStudioConst.DATE_EDITORIAL_HEADER,
            dateFormat = 1,
            offsetY = -0.24f,
        ),
    ),
    LockStudioPreset(
        category = "Minimal",
        config = LockStudioConfig(
            presetName = "Feather Serif",
            layout = LockStudioConst.LAYOUT_HORIZONTAL,
            fontFamily = LockStudioConst.FONT_SERIF,
            fontWeight = 300,
            scale = 1.16f,
            letterSpacing = 4f,
            material = LockStudioConst.MATERIAL_SOLID,
            colorMode = LockStudioConst.COLOR_WHITE,
            opacity = 0.94f,
            datePosition = LockStudioConst.DATE_ABOVE,
            dateFormat = 0,
            offsetY = -0.26f,
        ),
    ),

    // --- Tech & Neon ---
    LockStudioPreset(
        category = "Tech",
        config = LockStudioConfig(
            presetName = "Nothing Matrix",
            layout = LockStudioConst.LAYOUT_DOT_MATRIX,
            fontFamily = LockStudioConst.FONT_MONO,
            fontWeight = 700,
            scale = 1.02f,
            material = LockStudioConst.MATERIAL_SOLID,
            colorMode = LockStudioConst.COLOR_CUSTOM,
            primaryColor = 0xFFFFFFFF.toInt(),
            secondaryColor = 0xFFFB7185.toInt(),
            datePosition = LockStudioConst.DATE_ABOVE,
            dateFormat = 2,
            tagline = "ZEROONE OS",
            offsetY = -0.22f,
        ),
    ),
    LockStudioPreset(
        category = "Tech",
        config = LockStudioConfig(
            presetName = "Cyber Matrix",
            layout = LockStudioConst.LAYOUT_DOT_MATRIX,
            fontFamily = LockStudioConst.FONT_MONO,
            fontWeight = 700,
            scale = 1.04f,
            material = LockStudioConst.MATERIAL_NEON,
            colorMode = LockStudioConst.COLOR_CUSTOM,
            primaryColor = 0xFFFFFFFF.toInt(),
            secondaryColor = 0xFF2DD4BF.toInt(),
            shadowRadius = 20f,
            datePosition = LockStudioConst.DATE_BELOW,
            dateFormat = 2,
            offsetY = -0.22f,
        ),
    ),
    LockStudioPreset(
        category = "Tech",
        config = LockStudioConfig(
            presetName = "Tokyo Neon",
            layout = LockStudioConst.LAYOUT_VERTICAL,
            fontFamily = LockStudioConst.FONT_MONO,
            fontWeight = 700,
            scale = 0.92f,
            lineHeightScale = 0.84f,
            material = LockStudioConst.MATERIAL_NEON,
            colorMode = LockStudioConst.COLOR_CUSTOM,
            primaryColor = 0xFFFFFFFF.toInt(),
            secondaryColor = 0xFF38BDF8.toInt(),
            shadowRadius = 22f,
            alignment = 1,
            offsetX = -0.14f,
            offsetY = -0.06f,
        ),
    ),
    LockStudioPreset(
        category = "Tech",
        config = LockStudioConfig(
            presetName = "Aurora Borealis",
            layout = LockStudioConst.LAYOUT_HORIZONTAL,
            fontFamily = LockStudioConst.FONT_CONDENSED,
            fontWeight = 800,
            scale = 1.14f,
            showSeconds = true,
            material = LockStudioConst.MATERIAL_GRADIENT,
            colorMode = LockStudioConst.COLOR_CUSTOM,
            primaryColor = 0xFF4ADE80.toInt(),
            secondaryColor = 0xFF38BDF8.toInt(),
            datePosition = LockStudioConst.DATE_ABOVE,
            dateFormat = 1,
            offsetY = -0.24f,
        ),
    ),

    // --- Extended Curated Presets (ZeroOne 2026 Collection) ---
    LockStudioPreset(
        category = "Signature",
        config = LockStudioConfig(
            presetName = "HyperOS Depth Pro",
            layout = LockStudioConst.LAYOUT_STACKED,
            fontFamily = LockStudioConst.FONT_CONDENSED,
            fontWeight = 900,
            scale = 1.24f,
            stretchX = 0.94f,
            lineHeightScale = 0.80f,
            material = LockStudioConst.MATERIAL_FROSTED_GLASS,
            colorMode = LockStudioConst.COLOR_WHITE,
            opacity = 0.96f,
            shadowRadius = 18f,
            shadowOpacity = 0.42f,
            subjectCastShadow = 0.55f,
            datePosition = LockStudioConst.DATE_ABOVE,
            dateFormat = 1,
            offsetY = -0.14f,
        ),
    ),
    LockStudioPreset(
        category = "Signature",
        config = LockStudioConfig(
            presetName = "Liquid Obsidian",
            layout = LockStudioConst.LAYOUT_GIANT_BLEED,
            fontFamily = LockStudioConst.FONT_CONDENSED,
            fontWeight = 900,
            scale = 1.06f,
            lineHeightScale = 0.78f,
            material = LockStudioConst.MATERIAL_LIQUID_CHROME,
            colorMode = LockStudioConst.COLOR_CUSTOM,
            primaryColor = 0xFFE2E8F0.toInt(),
            secondaryColor = 0xFF94A3B8.toInt(),
            shadowRadius = 22f,
            shadowOpacity = 0.55f,
            datePosition = LockStudioConst.DATE_EDITORIAL_HEADER,
            dateFormat = 1,
            offsetY = -0.10f,
        ),
    ),
    LockStudioPreset(
        category = "Signature",
        config = LockStudioConfig(
            presetName = "iOS 26 Crystal",
            layout = LockStudioConst.LAYOUT_HORIZONTAL,
            fontFamily = LockStudioConst.FONT_SANS,
            fontWeight = 700,
            scale = 1.18f,
            stretchX = 0.86f,
            material = LockStudioConst.MATERIAL_LIQUID_GLASS,
            colorMode = LockStudioConst.COLOR_WHITE,
            glassBlur = 16f,
            opacity = 0.94f,
            datePosition = LockStudioConst.DATE_ABOVE,
            dateFormat = 0,
            offsetY = -0.22f,
        ),
    ),
    LockStudioPreset(
        category = "Glass",
        config = LockStudioConfig(
            presetName = "Glacier Frosted",
            layout = LockStudioConst.LAYOUT_ASYMMETRIC,
            fontFamily = LockStudioConst.FONT_GEOMETRIC,
            fontWeight = 800,
            scale = 1.12f,
            material = LockStudioConst.MATERIAL_FROSTED_GLASS,
            colorMode = LockStudioConst.COLOR_CUSTOM,
            primaryColor = 0xFFE0F2FE.toInt(),
            secondaryColor = 0xFF7DD3FC.toInt(),
            glassBlur = 18f,
            datePosition = LockStudioConst.DATE_ABOVE,
            dateFormat = 1,
            offsetY = -0.18f,
        ),
    ),
    LockStudioPreset(
        category = "Glass",
        config = LockStudioConfig(
            presetName = "Prism Horizon",
            layout = LockStudioConst.LAYOUT_SPLIT_BAR,
            fontFamily = LockStudioConst.FONT_SANS,
            fontWeight = 800,
            scale = 1.06f,
            showSeconds = true,
            material = LockStudioConst.MATERIAL_IRIDESCENT,
            colorMode = LockStudioConst.COLOR_CUSTOM,
            primaryColor = 0xFFFCA5A5.toInt(),
            secondaryColor = 0xFF67E8F9.toInt(),
            datePosition = LockStudioConst.DATE_BELOW,
            dateFormat = 1,
            offsetY = -0.20f,
        ),
    ),
    LockStudioPreset(
        category = "Editorial",
        config = LockStudioConfig(
            presetName = "Vogue Noir",
            layout = LockStudioConst.LAYOUT_EDITORIAL,
            fontFamily = LockStudioConst.FONT_SERIF,
            fontWeight = 800,
            hourWeight = 900,
            scale = 1.14f,
            material = LockStudioConst.MATERIAL_SOLID,
            colorMode = LockStudioConst.COLOR_WHITE,
            backdropStyle = LockStudioConst.BACKDROP_COLOR_POP_BW,
            datePosition = LockStudioConst.DATE_EDITORIAL_HEADER,
            dateFormat = 1,
            tagline = "EDITION ZEROONE",
            offsetY = -0.15f,
        ),
    ),
    LockStudioPreset(
        category = "Editorial",
        config = LockStudioConfig(
            presetName = "Kyoto Vertical",
            layout = LockStudioConst.LAYOUT_VERTICAL,
            fontFamily = LockStudioConst.FONT_SERIF,
            fontWeight = 600,
            scale = 0.98f,
            lineHeightScale = 0.88f,
            material = LockStudioConst.MATERIAL_SOLID,
            colorMode = LockStudioConst.COLOR_WHITE,
            backdropStyle = LockStudioConst.BACKDROP_MATTE_FRAME,
            datePosition = LockStudioConst.DATE_BELOW,
            dateFormat = 2,
            tagline = "SERENE CRAFT",
            offsetY = -0.08f,
        ),
    ),
    LockStudioPreset(
        category = "Minimal",
        config = LockStudioConfig(
            presetName = "Swiss Quartz",
            layout = LockStudioConst.LAYOUT_ANALOG_HYBRID,
            fontFamily = LockStudioConst.FONT_GEOMETRIC,
            fontWeight = 600,
            scale = 1.04f,
            material = LockStudioConst.MATERIAL_SOLID,
            colorMode = LockStudioConst.COLOR_WHITE,
            datePosition = LockStudioConst.DATE_BELOW,
            dateFormat = 1,
            offsetY = -0.18f,
        ),
    ),
    LockStudioPreset(
        category = "Minimal",
        config = LockStudioConfig(
            presetName = "Zen Capsule",
            layout = LockStudioConst.LAYOUT_MINIMAL_PILL,
            fontFamily = LockStudioConst.FONT_SANS,
            fontWeight = 400,
            scale = 1.02f,
            material = LockStudioConst.MATERIAL_FROSTED_GLASS,
            colorMode = LockStudioConst.COLOR_WHITE,
            glassBlur = 14f,
            datePosition = LockStudioConst.DATE_BELOW,
            dateFormat = 0,
            offsetY = -0.22f,
        ),
    ),
    LockStudioPreset(
        category = "Tech",
        config = LockStudioConfig(
            presetName = "Nothing Matrix Red",
            layout = LockStudioConst.LAYOUT_DOT_MATRIX,
            fontFamily = LockStudioConst.FONT_MONO,
            fontWeight = 700,
            scale = 1.08f,
            showSeconds = true,
            material = LockStudioConst.MATERIAL_DUOTONE,
            colorMode = LockStudioConst.COLOR_CUSTOM,
            primaryColor = 0xFFFFFFFF.toInt(),
            secondaryColor = 0xFFFF2D2D.toInt(),
            datePosition = LockStudioConst.DATE_ABOVE,
            dateFormat = 1,
            tagline = "OS · 17",
            offsetY = -0.20f,
        ),
    ),
)

val LOCK_STUDIO_PRESETS: List<LockStudioConfig> = LOCK_STUDIO_PRESET_CATALOG.map { it.config }

object LockStudioStore {
    private const val TAG = "LockStudioStore"

    private fun readActiveClockId(context: Context): String? {
        val raw = runCatching {
            Settings.Secure.getString(context.contentResolver, LockStudioConst.SECURE_CUSTOM_CLOCK_FACE)
        }.getOrNull()
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val id = JSONObject(raw).optString("clockId", "")
            id.ifBlank { null }
        }.getOrNull()
    }

    fun loadConfig(context: Context): LockStudioConfig {
        val raw = runCatching {
            Settings.Secure.getString(context.contentResolver, LockStudioConst.SECURE_CONFIG)
        }.getOrNull()
        val parsed = LockStudioConfig.fromJson(raw) ?: LockStudioConfig()
        val activeClockId = readActiveClockId(context)
        return when {
            activeClockId == LockStudioConst.NATIVE_CLOCK_ID -> parsed.copy(enabled = true)
            activeClockId != null -> parsed.copy(enabled = false)
            else -> parsed
        }
    }

    /** Whether a long press on the lock screen opens Lock Studio. */
    fun opensWithLongPress(context: Context): Boolean = runCatching {
        Settings.Secure.getInt(context.contentResolver, Settings.Secure.LOCK_STUDIO_LONG_PRESS, 1) != 0
    }.getOrDefault(true)

    fun setOpensWithLongPress(context: Context, on: Boolean): Boolean = runCatching {
        Settings.Secure.putInt(context.contentResolver, Settings.Secure.LOCK_STUDIO_LONG_PRESS, if (on) 1 else 0)
    }.getOrDefault(false)

    fun saveConfig(context: Context, config: LockStudioConfig) {
        runCatching {
            Settings.Secure.putString(
                context.contentResolver,
                LockStudioConst.SECURE_CONFIG,
                config.toJson(includeEnabled = true),
            )
            // Keep AOSP ClockRegistry (LOCK_SCREEN_CUSTOM_CLOCK_FACE) 1:1 in sync so
            // SystemUI and ThemePicker preview render the native ZeroOneLockStudioClockController.
            val currentClockId = readActiveClockId(context)
            if (config.enabled) {
                if (currentClockId != LockStudioConst.NATIVE_CLOCK_ID) {
                    Settings.Secure.putString(
                        context.contentResolver,
                        LockStudioConst.SECURE_CUSTOM_CLOCK_FACE,
                        """{"clockId":"${LockStudioConst.NATIVE_CLOCK_ID}"}""",
                    )
                }
            } else if (currentClockId == LockStudioConst.NATIVE_CLOCK_ID) {
                Settings.Secure.putString(
                    context.contentResolver,
                    LockStudioConst.SECURE_CUSTOM_CLOCK_FACE,
                    """{"clockId":"DEFAULT"}""",
                )
            }
        }.onFailure { Log.e(TAG, "Failed to persist LockStudio config", it) }
    }

    fun bumpMaskRevision(context: Context) {
        runCatching {
            val cur = Settings.Secure.getInt(context.contentResolver, LockStudioConst.SECURE_MASK_REV, 0)
            Settings.Secure.putInt(context.contentResolver, LockStudioConst.SECURE_MASK_REV, cur + 1)
        }.onFailure { Log.e(TAG, "Failed to bump mask revision", it) }
    }

    fun hasDepthSubject(): Boolean = LockStudioConst.SUBJECT_FILE.isFile && LockStudioConst.SUBJECT_FILE.length() > 0L

    /** The wallpaper behind the lock screen: its own, or the one it shares with the home screen. */
    private fun lockWallpaperFlag(wm: WallpaperManager): Int {
        val lockId = runCatching { wm.getWallpaperId(WallpaperManager.FLAG_LOCK) }.getOrDefault(-1)
        return if (lockId > 0) WallpaperManager.FLAG_LOCK else WallpaperManager.FLAG_SYSTEM
    }

    fun getCurrentLockWallpaperId(context: Context): Int {
        val wm = context.getSystemService(WallpaperManager::class.java) ?: return -1
        return runCatching { wm.getWallpaperId(lockWallpaperFlag(wm)) }.getOrDefault(-1)
    }

    fun isCutoutStaleForCurrentWallpaper(context: Context, config: LockStudioConfig): Boolean {
        if (!hasDepthSubject() || config.depthWallpaperId <= 0) return false
        val currentId = getCurrentLockWallpaperId(context)
        return currentId > 0 && currentId != config.depthWallpaperId
    }

    /**
     * One-flow wallpaper picker helper: decodes [uri], sets it directly as the Android lockscreen
     * (and optionally home screen) wallpaper, clears any stale depth cutout from the previous
     * wallpaper, and returns the preview bitmap so Lock Studio updates live without leaving the flow.
     */
    fun nativeMaxDim(context: Context): Int {
        val dm = context.resources.displayMetrics
        return maxOf(dm.widthPixels, dm.heightPixels).coerceIn(2400, 3200)
    }

    fun applyWallpaperFromUri(context: Context, uri: Uri, alsoHome: Boolean): Bitmap? {
        val bmp = decodeUriBitmap(context, uri, nativeMaxDim(context)) ?: return null
        val wm = context.getSystemService(WallpaperManager::class.java) ?: return null
        val flags = if (alsoHome) {
            WallpaperManager.FLAG_LOCK or WallpaperManager.FLAG_SYSTEM
        } else {
            WallpaperManager.FLAG_LOCK
        }
        val applied = runCatching {
            wm.setBitmap(bmp, null, true, flags)
            true
        }.onFailure { Log.e(TAG, "Failed to apply wallpaper from URI", it) }.getOrDefault(false)
        if (!applied) return null
        clearDepthFiles(context)
        return bmp
    }

    fun loadDepthSubjectBitmap(maxDim: Int = 2880): Bitmap? = decodeSafe(LockStudioConst.SUBJECT_FILE, maxDim)

    fun loadDepthBgBitmap(maxDim: Int = 2880): Bitmap? = decodeSafe(LockStudioConst.BG_FILE, maxDim)

    fun loadLockscreenWallpaper(context: Context, maxDim: Int = nativeMaxDim(context)): Bitmap? {
        val wm = context.getSystemService(WallpaperManager::class.java) ?: return loadDepthBgBitmap(maxDim)
        val which = lockWallpaperFlag(wm)
        // A live wallpaper has no picture. The file of the one before it can still be there.
        if (runCatching { wm.getWallpaperInfo(which) }.getOrNull() != null) return null
        val bmp = runCatching {
            wm.getWallpaperFile(which)?.use { pfd ->
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFileDescriptor(pfd.fileDescriptor, null, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@use null
                var sample = 1
                while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
                    sample *= 2
                }
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                BitmapFactory.decodeFileDescriptor(pfd.fileDescriptor, null, opts)
            }
        }.getOrNull()
        return bmp ?: loadDepthBgBitmap(maxDim)
    }

    fun decodeUriBitmap(context: Context, uri: Uri, maxDim: Int = 1440): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, opts)
        }
    }.getOrNull()

    /**
     * Imports a user-provided transparent PNG cutout directly as the Depth foreground layer.
     * Returns null on success or an error reason string.
     */
    fun importTransparentPng(context: Context, uri: Uri): String? {
        val bmp = decodeUriBitmap(context, uri, nativeMaxDim(context)) ?: return context.getString(R.string.ls_could_not_decode_image)
        if (!hasTransparency(bmp)) {
            bmp.recycle()
            return context.getString(R.string.ls_image_has_no_transparent_background)
        }
        val ok = writePngAtomic(bmp, LockStudioConst.SUBJECT_FILE)
        bmp.recycle()
        if (!ok) return context.getString(R.string.ls_failed_to_save_cutout_file)
        bumpMaskRevision(context)
        return null
    }

    /**
     * Composites [source] with [alphaMask] (where opaque pixels = subject foreground) and saves
     * both the cutout PNG and backdrop PNG for SystemUI. Optionally sets [source] as lockscreen wallpaper.
     */
    fun saveMaskedSubject(
        context: Context,
        source: Bitmap,
        alphaMask: Bitmap,
        applyToLockWallpaper: Boolean,
    ): Boolean {
        val w = source.width
        val h = source.height
        val scaledMask = if (alphaMask.width == w && alphaMask.height == h) {
            alphaMask
        } else {
            Bitmap.createScaledBitmap(alphaMask, w, h, true)
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        canvas.drawBitmap(source, 0f, 0f, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        canvas.drawBitmap(scaledMask, 0f, 0f, paint)
        if (scaledMask !== alphaMask) scaledMask.recycle()

        val okSub = writePngAtomic(out, LockStudioConst.SUBJECT_FILE)
        val okBg = writePngAtomic(source, LockStudioConst.BG_FILE)
        out.recycle()
        if (!okSub || !okBg) return false

        if (applyToLockWallpaper) {
            runCatching {
                context.getSystemService(WallpaperManager::class.java)
                    ?.setBitmap(source, null, true, WallpaperManager.FLAG_LOCK)
            }.onFailure { Log.w(TAG, "Failed to set lockscreen wallpaper", it) }
        }
        bumpMaskRevision(context)
        return true
    }

    fun clearDepthFiles(context: Context) {
        runCatching { LockStudioConst.SUBJECT_FILE.delete() }
        runCatching { LockStudioConst.BG_FILE.delete() }
        bumpMaskRevision(context)
    }

    private fun hasTransparency(bmp: Bitmap): Boolean {
        if (!bmp.hasAlpha()) return false
        val stepX = (bmp.width / 32).coerceAtLeast(1)
        val stepY = (bmp.height / 32).coerceAtLeast(1)
        var transparentCount = 0
        var y = 0
        while (y < bmp.height) {
            var x = 0
            while (x < bmp.width) {
                if ((bmp.getPixel(x, y) ushr 24) < 245) {
                    transparentCount++
                    if (transparentCount >= 16) return true
                }
                x += stepX
            }
            y += stepY
        }
        return false
    }

    private fun writePngAtomic(bmp: Bitmap, dest: File): Boolean = runCatching {
        if (!LockStudioConst.DATA_DIR.exists()) LockStudioConst.DATA_DIR.mkdirs()
        val tmp = File(LockStudioConst.DATA_DIR, "${dest.name}.tmp")
        FileOutputStream(tmp).use { fos ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
            fos.fd.sync()
        }
        if (dest.exists()) dest.delete()
        if (!tmp.renameTo(dest)) {
            tmp.delete()
            return false
        }
        dest.setReadable(true, false)
        true
    }.onFailure { Log.e(TAG, "Failed to write ${dest.absolutePath}", it) }.getOrDefault(false)

    /**
     * Samples the user's wallpaper on-device to extract a legible, harmonious
     * (primaryColor, accentColor) pair for 1-Tap Magic Match Wallpaper.
     */
    fun extractWallpaperPalette(bmp: Bitmap): Pair<Int, Int> {
        val w = bmp.width.coerceAtLeast(1)
        val h = bmp.height.coerceAtLeast(1)
        val stepX = (w / 24).coerceAtLeast(1)
        val stepY = (h / 24).coerceAtLeast(1)
        val hsv = FloatArray(3)
        var bestSatScore = -1f
        var bestAccentH = 205f
        var bestAccentS = 0.68f
        var bestAccentV = 0.95f
        var topLumaSum = 0f
        var topSamples = 0

        var y = 0
        while (y < h) {
            var x = 0
            while (x < w) {
                val px = bmp.getPixel(x, y)
                val r = AndroidColor.red(px)
                val g = AndroidColor.green(px)
                val b = AndroidColor.blue(px)
                val luma = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
                if (y < h / 2) {
                    topLumaSum += luma
                    topSamples++
                }
                AndroidColor.RGBToHSV(r, g, b, hsv)
                val score = hsv[1] * (1f - kotlin.math.abs(hsv[2] - 0.62f))
                if (score > bestSatScore && hsv[1] > 0.20f && hsv[2] > 0.22f) {
                    bestSatScore = score
                    bestAccentH = hsv[0]
                    bestAccentS = hsv[1].coerceIn(0.45f, 0.85f)
                    bestAccentV = hsv[2].coerceIn(0.78f, 1.0f)
                }
                x += stepX
            }
            y += stepY
        }

        val avgTopLuma = if (topSamples > 0) topLumaSum / topSamples else 0.35f
        val primary = if (avgTopLuma > 0.72f) {
            // Bright upper sky/wallpaper -> rich deep tinted ink for crisp legibility
            AndroidColor.HSVToColor(floatArrayOf(bestAccentH, 0.32f, 0.16f))
        } else {
            // Normal/dark upper wallpaper -> luminous airy pastel tint matching the scene
            AndroidColor.HSVToColor(floatArrayOf(bestAccentH, 0.14f, 0.99f))
        }
        val accent = AndroidColor.HSVToColor(floatArrayOf(bestAccentH, bestAccentS, bestAccentV))
        return primary to accent
    }

    private fun decodeSafe(file: File, maxDim: Int): Bitmap? {
        if (!file.isFile || file.length() <= 0L) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        }.getOrNull()
    }
}
