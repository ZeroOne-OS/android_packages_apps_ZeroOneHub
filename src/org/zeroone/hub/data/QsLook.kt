/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.data

import android.app.WallpaperManager
import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.Immutable

/**
 * How the Quick Settings panel looks: the style plus every edit made on it. SystemUI's
 * ZeroOneQsPreset reads the same settings; 0 (or -1) everywhere means "as the style has it".
 */
/** Android 17 QPR2 (37.1), whose SystemUI draws some of the styles in a newer way. */
val hasQpr2Styles: Boolean = Build.getMinorSdkVersion(Build.VERSION.SDK_INT_FULL) > 0

/** Vertical blocks that a Control Center style can arrange in custom user order. */
enum class QsBlock(val id: String) {
    INFO("info"),
    CONNECTIVITY("connectivity"),
    CONTROLS("controls"),
    MEDIA("media"),
    WIDE_TILES("wide_tiles"),
    RINGER("ringer"),
    DEVICES("devices"),
    TILE_GRID("tile_grid");

    companion object {
        private val BY_ID = entries.associateBy { it.id }
        fun fromId(id: String): QsBlock? = BY_ID[id]
    }
}

@Immutable
data class QsLook(
    val style: Int = 0,
    val columns: Int = 4,
    /** 1 compact, 0 balanced, 2 large. */
    val tileSize: Int = 0,
    /** 1 tight, 0 normal, 2 spacious. */
    val tileSpacing: Int = 0,
    /** -1 as the style, 1 shown, 0 hidden. */
    val labels: Int = -1,
    /** 0 as the style, 1 circle, 2 pill, 3 squircle, 4 square, 5 [tileRadius]. */
    val tileShape: Int = 0,
    val tileRadius: Int = 20,
    /** In dp, or -1 as the style. */
    val cardRadius: Int = -1,
    val opacity: Int = 100,
    /** 0 as the style, 1 none, 2 glass, 3 glow. */
    val rim: Int = 0,
    /** 1: active tiles are squircles, the others circles. */
    val morph: Int = 0,
    /** 0 as the style, 1 and 2 theme colors, else ARGB. */
    val activeColor: Int = 0,
    val inactiveColor: Int = 0,
    /** 0 while dragging, 1 always, 2 never. */
    val sliderPercent: Int = 0,
    /** 0 as the style, 1 full art, 2 thumbnail, 3 no art. */
    val mediaStyle: Int = 0,
    /** 0 as the style, 1 wavy, 2 straight. */
    val mediaBar: Int = 0,
    /** 0 off, 1 power, 2 agenda, 3 network. */
    val info: Int = 0,
    /** 0 off, 1 temperature, 2 memory, 3 both. */
    val footer: Int = 0,
    val media: Boolean = true,
    val sliders: Boolean = true,
    val ringer: Boolean = false,
    val wide: Boolean = false,
    val devices: Boolean = false,
    val sectionOrder: List<QsBlock> = emptyList(),
) {
    /** This style as it comes, without edits. */
    val base: QsLook get() = base(style)
    /** Style 0 is Android's own layout, which only reads the columns. */
    val isEdited: Boolean get() = if (style == 0) columns != base.columns else this != base

    /** Blocks in the current [sectionOrder] that are actually visible with the current toggles. */
    fun visibleBlocks(slidersConfig: QsSliders = QsSliders()): List<QsBlock> {
        val order = sectionOrder.ifEmpty { defaultSectionOrder(style) }
        val brightnessVisible = slidersConfig.brightness != SliderShown.HIDDEN
        val anySliderVisible = brightnessVisible || slidersConfig.volume != SliderShown.HIDDEN
        return order.filter { isBlockVisible(it, brightnessVisible, anySliderVisible) }
    }

    private fun isBlockVisible(
        block: QsBlock,
        brightnessVisible: Boolean,
        anySliderVisible: Boolean,
    ): Boolean = when (block) {
        QsBlock.INFO -> info != 0
        QsBlock.CONNECTIVITY -> true
        QsBlock.CONTROLS -> when (style) {
            5 -> true // OriginOS pairs side tiles with sliders
            9 -> sliders && brightnessVisible // Nothing OS shows only the horizontal brightness slider
            13, 14 -> sliders && anySliderVisible
            15 -> true // HyperOS Stack pairs lower hero pills with sliders
            else -> media || (sliders && anySliderVisible)
        }
        QsBlock.MEDIA -> when (style) {
            15 -> true // HyperOS Stack pairs upper hero pills with media
            else -> media
        }
        QsBlock.WIDE_TILES -> wide && style !in setOf(5, 9, 14, 15)
        QsBlock.RINGER -> if (style in PAIRED_RINGER_STYLES) ringer || devices else ringer
        QsBlock.DEVICES -> devices && style !in PAIRED_RINGER_STYLES
        QsBlock.TILE_GRID -> true
    }

    /** Swaps [block] with its adjacent visible neighbor ([delta] = -1 up, +1 down). */
    fun moveBlock(block: QsBlock, delta: Int, slidersConfig: QsSliders = QsSliders()): QsLook {
        val full = sectionOrder.ifEmpty { defaultSectionOrder(style) }.toMutableList()
        val visible = visibleBlocks(slidersConfig)
        val visIdx = visible.indexOf(block)
        val targetVisIdx = visIdx + delta
        if (visIdx < 0 || targetVisIdx !in visible.indices) return this
        val other = visible[targetVisIdx]
        val idxA = full.indexOf(block)
        val idxB = full.indexOf(other)
        if (idxA < 0 || idxB < 0) return this
        full[idxA] = other
        full[idxB] = block
        return copy(sectionOrder = full)
    }

    /** Another style with the same edits; which cards are shown and their order are kept per style. */
    fun withStyle(cr: ContentResolver, style: Int): QsLook = copy(
        style = style,
        media = readCard(cr, Card.MEDIA, style),
        sliders = readCard(cr, Card.SLIDERS, style),
        ringer = readCard(cr, Card.RINGER, style),
        wide = readCard(cr, Card.WIDE, style),
        devices = readCard(cr, Card.DEVICES, style),
        sectionOrder = readSectionOrder(cr, style),
        // Until the user picks a number, each style has its own
        columns = if (savedColumns(cr) == null && columns == defaultColumns(this.style)) {
            defaultColumns(style)
        } else {
            columns
        },
    )

    private fun ints(): Map<String, Int> = mapOf(
        KEY_LABELS to labels,
        "zeroone_qs_cc_tile_shape" to tileShape,
        "zeroone_qs_cc_tile_radius" to tileRadius,
        "zeroone_qs_cc_card_radius" to cardRadius,
        "zeroone_qs_cc_tile_size" to tileSize,
        "zeroone_qs_cc_tile_spacing" to tileSpacing,
        "zeroone_qs_cc_opacity" to opacity,
        "zeroone_qs_cc_active_color" to activeColor,
        "zeroone_qs_cc_inactive_color" to inactiveColor,
        "zeroone_qs_cc_slider_percent" to sliderPercent,
        "zeroone_qs_cc_media_style" to mediaStyle,
        "zeroone_qs_cc_media_bar" to mediaBar,
        "zeroone_qs_cc_show_widget" to info,
        "zeroone_qs_cc_footer_telemetry" to footer,
        "zeroone_qs_cc_rim_style" to rim,
        "zeroone_qs_cc_morph_style" to morph,
        KEY_STYLE to style,
    )

    private fun cards() = mapOf(
        Card.MEDIA to media,
        Card.SLIDERS to sliders,
        Card.RINGER to ringer,
        Card.WIDE to wide,
        Card.DEVICES to devices,
    )

    /** Saves what differs from [before], which is what the settings hold now. */
    fun write(cr: ContentResolver, before: QsLook) {
        if (columns != (savedColumns(cr) ?: defaultColumns(style))) {
            runCatching { Settings.System.putInt(cr, Settings.System.QS_LAYOUT_COLUMNS, columns) }
        }
        val old = before.ints()
        ints().forEach { (key, value) ->
            if (old[key] != value) runCatching { Settings.Secure.putInt(cr, key, value) }
        }
        cards().forEach { (card, shown) ->
            if (readCard(cr, card, style) != shown) {
                runCatching { Settings.Secure.putInt(cr, "${card.key}.$style", if (shown) 1 else 0) }
            }
        }
        val defaults = defaultSectionOrder(style)
        val normalized = sectionOrder.ifEmpty { defaults }
        if (defaults.isNotEmpty() && readSectionOrder(cr, style) != normalized) {
            val encoded = if (normalized == defaults) null else normalized.joinToString(",") { it.id }
            runCatching { Settings.Secure.putString(cr, "$KEY_SECTION_ORDER.$style", encoded) }
        }
    }

    private enum class Card(val key: String) {
        MEDIA("zeroone_qs_cc_show_media"),
        SLIDERS("zeroone_qs_cc_show_sliders"),
        RINGER("zeroone_qs_cc_show_ringer"),
        WIDE("zeroone_qs_cc_show_wide_row"),
        DEVICES("zeroone_qs_cc_show_smarthub"),
    }

    companion object {
        private const val KEY_STYLE = "zeroone_qs_cc_style"
        private const val KEY_LABELS = "zeroone_qs_cc_show_labels"
        const val KEY_SECTION_ORDER = "zeroone_qs_cc_section_order"
        private val PAIRED_RINGER_STYLES = setOf(1, 12, 13, 14, 15)

        fun defaultSectionOrder(style: Int): List<QsBlock> {
            val info = QsBlock.INFO
            val conn = QsBlock.CONNECTIVITY
            val ctrl = QsBlock.CONTROLS
            val media = QsBlock.MEDIA
            val wide = QsBlock.WIDE_TILES
            val ringer = QsBlock.RINGER
            val dev = QsBlock.DEVICES
            val grid = QsBlock.TILE_GRID
            return when (style) {
                1 -> listOf(info, conn, ctrl, wide, ringer, grid)
                2 -> listOf(info, conn, ctrl, ringer, wide, grid, dev)
                3, 4, 10, 11 -> listOf(info, conn, ctrl, wide, ringer, dev, grid)
                5 -> if (hasQpr2Styles) {
                    listOf(info, conn, ctrl, dev, grid)
                } else {
                    listOf(info, conn, ctrl, wide, ringer, dev, grid)
                }
                6 -> listOf(info, conn, ctrl, wide, dev, ringer, grid)
                7 -> listOf(info, conn, wide, ctrl, ringer, dev, grid)
                8 -> listOf(info, conn, ringer, ctrl, wide, dev, grid)
                9 -> listOf(info, grid, ctrl, media)
                12 -> listOf(info, conn, media, ringer, wide, grid)
                13 -> listOf(info, conn, wide, grid, ctrl, ringer, media)
                14 -> listOf(info, media, conn, ctrl, ringer, grid)
                15 -> listOf(info, media, ctrl, ringer, grid)
                else -> emptyList()
            }
        }

        fun resolveSectionOrder(raw: String?, style: Int): List<QsBlock> {
            val defaults = defaultSectionOrder(style)
            if (raw.isNullOrBlank() || defaults.isEmpty()) return defaults
            val allowed = defaults.toSet()
            val picked = LinkedHashSet<QsBlock>(defaults.size)
            raw.split(',').forEach { token ->
                val block = QsBlock.fromId(token.trim())
                if (block != null && block in allowed) picked.add(block)
            }
            defaults.forEach { picked.add(it) }
            return picked.toList()
        }

        private fun readSectionOrder(cr: ContentResolver, style: Int): List<QsBlock> {
            val raw = runCatching { Settings.Secure.getString(cr, "$KEY_SECTION_ORDER.$style") }.getOrNull()
            return resolveSectionOrder(raw, style)
        }

        private fun cardDefault(card: Card, style: Int): Boolean = when (card) {
            Card.MEDIA -> style != 10
            Card.SLIDERS -> true
            Card.RINGER -> style in setOf(1, 8, 9, 11, 14) || (style == 5 && hasQpr2Styles)
            Card.WIDE -> style in setOf(1, 2) || (style == 5 && !hasQpr2Styles)
            Card.DEVICES -> style in setOf(1, 3, 6)
        }

        private fun defaultColumns(style: Int): Int = if (style == 15) 5 else 4

        private fun savedColumns(cr: ContentResolver): Int? = runCatching {
            Settings.System.getInt(cr, Settings.System.QS_LAYOUT_COLUMNS).coerceIn(2, 5)
        }.getOrNull()

        private fun readCard(cr: ContentResolver, card: Card, style: Int): Boolean {
            fun state(key: String) = runCatching { Settings.Secure.getInt(cr, key, -1) }.getOrDefault(-1)
            return when (state("${card.key}.$style")) {
                0 -> false
                1 -> true
                // One setting for all styles, from before they were kept per style
                else -> when (state(card.key)) {
                    0 -> false
                    1 -> true
                    else -> cardDefault(card, style)
                }
            }
        }

        fun base(style: Int): QsLook = QsLook(
            style = style,
            columns = defaultColumns(style),
            media = cardDefault(Card.MEDIA, style),
            sliders = cardDefault(Card.SLIDERS, style),
            ringer = cardDefault(Card.RINGER, style),
            wide = cardDefault(Card.WIDE, style),
            devices = cardDefault(Card.DEVICES, style),
            sectionOrder = defaultSectionOrder(style),
        )

        fun read(cr: ContentResolver): QsLook {
            fun int(key: String, def: Int) = runCatching { Settings.Secure.getInt(cr, key, def) }.getOrDefault(def)
            return QsLook(
                columns = savedColumns(cr) ?: defaultColumns(0),
                tileSize = int("zeroone_qs_cc_tile_size", 0),
                tileSpacing = int("zeroone_qs_cc_tile_spacing", 0),
                labels = int(KEY_LABELS, -1),
                tileShape = int("zeroone_qs_cc_tile_shape", 0),
                tileRadius = int("zeroone_qs_cc_tile_radius", 20).coerceIn(0, 32),
                cardRadius = int("zeroone_qs_cc_card_radius", -1),
                opacity = int("zeroone_qs_cc_opacity", 100).coerceIn(40, 100),
                rim = int("zeroone_qs_cc_rim_style", 0),
                morph = int("zeroone_qs_cc_morph_style", 0),
                activeColor = int("zeroone_qs_cc_active_color", 0),
                inactiveColor = int("zeroone_qs_cc_inactive_color", 0),
                sliderPercent = int("zeroone_qs_cc_slider_percent", 0),
                mediaStyle = int("zeroone_qs_cc_media_style", 0),
                mediaBar = int("zeroone_qs_cc_media_bar", 0),
                info = int("zeroone_qs_cc_show_widget", 0).coerceIn(0, 3),
                footer = int("zeroone_qs_cc_footer_telemetry", 0),
            ).withStyle(cr, int(KEY_STYLE, 0))
        }

        /** The home screen wallpaper, small, for the preview; null for a live one. */
        fun wallpaper(context: Context): Bitmap? = runCatching {
            val wm = context.getSystemService(WallpaperManager::class.java) ?: return null
            if (wm.wallpaperInfo != null) return null
            val file = wm.getWallpaperFile(WallpaperManager.FLAG_SYSTEM) ?: return null
            file.use { pfd ->
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFileDescriptor(pfd.fileDescriptor, null, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
                var sample = 1
                while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 1280) sample *= 2
                BitmapFactory.decodeFileDescriptor(
                    pfd.fileDescriptor, null, BitmapFactory.Options().apply { inSampleSize = sample },
                )
            }
        }.getOrNull()
    }
}
