/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.data

import android.content.Context
import android.content.om.OverlayManager
import android.graphics.Typeface
import android.graphics.fonts.Font
import android.graphics.fonts.FontFileUtil
import android.graphics.fonts.FontManager
import android.graphics.fonts.FontStyle
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.os.UserHandle
import android.provider.OpenableColumns
import android.provider.Settings
import android.util.Log
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.nio.channels.FileChannel
import java.util.Locale
import java.util.zip.ZipException
import java.util.zip.ZipInputStream
import org.json.JSONException
import org.json.JSONObject

data class FontCandidate(
    val file: File,
    val displayName: String,
    val postScriptName: String,
    val sourceName: String,
    val weight: Int,
    val italic: Boolean,
    val typeface: Typeface,
) {
    val id: String = "$postScriptName:${file.length()}"
}

data class FontOverlayOption(
    val packageName: String,
    val label: String,
    val isEnabled: Boolean,
    val fontFamilyName: String? = null,
    val typeface: Typeface? = null,
    val headlineTypeface: Typeface? = null,
)

sealed interface FontImportResult {
    data class Success(val fonts: List<FontCandidate>) : FontImportResult
    object UnsupportedFile : FontImportResult
    object NoFonts : FontImportResult
    object InvalidArchive : FontImportResult
    object TooLarge : FontImportResult
    object Failed : FontImportResult
}

sealed interface FontOperationResult {
    data class Success(val displayName: String) : FontOperationResult
    data class Failed(val errorCode: Int) : FontOperationResult
    object InvalidFile : FontOperationResult

    companion object {
        const val RESULT_EXCEPTION = -20000
    }
}

class CustomFontController(private val context: Context) {
    private val fontManager = context.getSystemService(FontManager::class.java)
    private val overlayManager = context.getSystemService(OverlayManager::class.java)
    private val preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
    private val importDirectory = File(context.filesDir, IMPORT_DIRECTORY)

    fun activeCustomFontName(): String? {
        val psName = runCatching { fontManager?.getCustomFontName() }.getOrNull() ?: return null
        return preferences.getString(KEY_DISPLAY_NAME, null) ?: psName
    }

    fun availableFontOverlays(): List<FontOverlayOption> {
        val om = overlayManager ?: return emptyList()
        val pm = context.packageManager
        val user = UserHandle.of(context.userId)
        // SystemUI applies the theme setting a moment after it is written, so the setting, not
        // the overlay state, says which font is selected right after a change
        val selected = readThemeOverlays()?.let { json ->
            if (json.has(OVERLAY_CATEGORY_FONT)) json.optString(OVERLAY_CATEGORY_FONT) else ""
        }
        return runCatching {
            om.getOverlayInfosForTarget(ANDROID_PACKAGE, user)
                .filter { it.category == OVERLAY_CATEGORY_FONT }
                .map { info ->
                    val label = runCatching {
                        pm.getApplicationLabel(pm.getApplicationInfo(info.packageName, 0)).toString()
                    }.getOrElse {
                        info.packageName.substringAfterLast('.').replaceFirstChar { c -> c.uppercase() }
                    }
                    val (bodyFamily, headlineFamily) = resolveOverlayFontFamilies(pm, info.packageName)
                    val bodyTypeface = bodyFamily?.let { family ->
                        runCatching { Typeface.create(family, Typeface.NORMAL) }.getOrNull()
                    }
                    val headlineTypeface = headlineFamily?.let { family ->
                        runCatching { Typeface.create(family, Typeface.NORMAL) }.getOrNull()
                    } ?: bodyTypeface
                    FontOverlayOption(
                        packageName = info.packageName,
                        label = label,
                        isEnabled = selected?.let { it == info.packageName } ?: info.isEnabled,
                        fontFamilyName = bodyFamily,
                        typeface = bodyTypeface,
                        headlineTypeface = headlineTypeface,
                    )
                }
                .sortedBy { it.label.lowercase(Locale.ROOT) }
        }.getOrDefault(emptyList())
    }

    private fun resolveOverlayFontFamilies(
        pm: android.content.pm.PackageManager,
        packageName: String,
    ): Pair<String?, String?> = runCatching {
        val res = pm.getResourcesForApplication(packageName)
        fun readStr(name: String): String? {
            val id = res.getIdentifier(name, "string", packageName).takeIf { it != 0 }
                ?: res.getIdentifier(name, "string", ANDROID_PACKAGE).takeIf { it != 0 }
                ?: return null
            return runCatching { res.getString(id) }.getOrNull()?.takeIf { it.isNotBlank() }
        }
        val body = readStr("config_bodyFontFamily")
        val headline = readStr("config_headlineFontFamily") ?: body
        body to headline
    }.getOrDefault(null to null)

    fun applyFontOverlay(packageName: String?): Boolean {
        return runCatching {
            // Clear any custom TTF first so the overlay takes clean precedence
            if (fontManager?.getCustomFontName() != null) {
                fontManager.clearCustomFont()
                preferences.edit().remove(KEY_DISPLAY_NAME).apply()
            }
            setFontOverlay(packageName.takeUnless { it.isNullOrBlank() })
            true
        }.onFailure { Log.e(TAG, "applyFontOverlay failed", it) }.getOrDefault(false)
    }

    /**
     * Selects the font overlay through the theme setting. SystemUI (ThemeOverlayController)
     * applies it together with the other theme overlays in one transaction. Enabling the
     * overlays here as well changed the configuration several times in a row while SystemUI
     * was reloading its resources, and SystemUI crashed reading a font attribute.
     *
     * The overlays are only changed here when the setting already says so but the overlay
     * state does not match it, as SystemUI does not react to an unchanged setting.
     */
    private fun setFontOverlay(packageName: String?) {
        val json = readThemeOverlays() ?: JSONObject()
        val current = if (json.has(OVERLAY_CATEGORY_FONT)) json.optString(OVERLAY_CATEGORY_FONT) else null
        if (current != packageName) {
            if (packageName == null) {
                json.remove(OVERLAY_CATEGORY_FONT)
            } else {
                json.put(OVERLAY_CATEGORY_FONT, packageName)
            }
            Settings.Secure.putStringForUser(
                context.contentResolver,
                Settings.Secure.THEME_CUSTOMIZATION_OVERLAY_PACKAGES,
                json.toString(),
                context.userId,
            )
            return
        }
        val om = overlayManager ?: return
        val user = UserHandle.of(context.userId)
        om.getOverlayInfosForTarget(ANDROID_PACKAGE, user)
            .filter { it.category == OVERLAY_CATEGORY_FONT }
            .forEach { info ->
                val shouldEnable = info.packageName == packageName
                if (info.isEnabled != shouldEnable) {
                    om.setEnabled(info.packageName, shouldEnable, user)
                }
            }
    }

    private fun readThemeOverlays(): JSONObject? {
        val current = Settings.Secure.getStringForUser(
            context.contentResolver,
            Settings.Secure.THEME_CUSTOMIZATION_OVERLAY_PACKAGES,
            context.userId,
        )
        if (current.isNullOrBlank()) return null
        return try {
            JSONObject(current)
        } catch (_: JSONException) {
            null
        }
    }

    fun preparedFonts(): List<FontCandidate> {
        return importDirectory
            .listFiles()
            .orEmpty()
            .asSequence()
            .filter { it.isFile && isSupportedFontName(it.name) }
            .mapNotNull(::inspectFont)
            .distinctBy { it.postScriptName }
            .sortedBy { it.displayName.lowercase(Locale.ROOT) }
            .toList()
    }

    fun prepare(uri: Uri): FontImportResult {
        val sourceName = displayName(uri)
        val createdFiles = mutableListOf<File>()
        return try {
            ensureImportDirectory()
            val existingFiles = storedFontFiles()
            val existingBytes = existingFiles.sumOf(File::length)
            context.contentResolver.openInputStream(uri)?.use { rawInput ->
                val input = BufferedInputStream(rawInput)
                if (isZip(input, sourceName)) {
                    extractArchive(input, createdFiles, existingFiles.size, existingBytes)
                } else {
                    val extension = fontExtension(input, sourceName)
                        ?: return FontImportResult.UnsupportedFile
                    if (existingFiles.size >= MAX_FONT_FILES) throw ImportLimitException()
                    val destination = uniqueDestination(sourceName, extension)
                    createdFiles += destination
                    val copied = copyLimited(input, destination, MAX_FONT_BYTES)
                    if (existingBytes + copied > MAX_TOTAL_FONT_BYTES) {
                        throw ImportLimitException()
                    }
                }
            } ?: return FontImportResult.Failed

            val importedFonts = createdFiles.mapNotNull(::inspectFont)
            val validFiles = importedFonts.mapTo(mutableSetOf()) { it.file }
            createdFiles.filterNot(validFiles::contains).forEach { runCatching { it.delete() } }
            if (importedFonts.isEmpty()) return FontImportResult.NoFonts
            FontImportResult.Success(preparedFonts())
        } catch (_: ImportLimitException) {
            discardFiles(createdFiles)
            FontImportResult.TooLarge
        } catch (_: ZipException) {
            discardFiles(createdFiles)
            FontImportResult.InvalidArchive
        } catch (_: IOException) {
            discardFiles(createdFiles)
            FontImportResult.Failed
        }
    }

    fun install(candidate: FontCandidate): FontOperationResult {
        val fm = fontManager ?: return FontOperationResult.Failed(FontOperationResult.RESULT_EXCEPTION)
        if (!isPreparedFont(candidate.file)) return FontOperationResult.InvalidFile
        val result = runCatching {
            ParcelFileDescriptor.open(candidate.file, ParcelFileDescriptor.MODE_READ_ONLY)
                .use { fm.installCustomFont(it) }
        }
            .onFailure { Log.e(TAG, "installCustomFont failed", it) }
            .getOrDefault(FontOperationResult.RESULT_EXCEPTION)
        if (result != FontManager.RESULT_SUCCESS) return FontOperationResult.Failed(result)

        preferences.edit().putString(KEY_DISPLAY_NAME, candidate.displayName).apply()
        resetFontOverlayToDefault()
        return FontOperationResult.Success(candidate.displayName)
    }

    fun deletePrepared(candidate: FontCandidate) {
        if (isPreparedFont(candidate.file)) {
            runCatching { candidate.file.delete() }
        }
    }

    fun restoreDefault(): Int {
        val fm = fontManager ?: return FontOperationResult.RESULT_EXCEPTION
        val result = runCatching { fm.clearCustomFont() }
            .onFailure { Log.e(TAG, "clearCustomFont failed", it) }
            .getOrDefault(FontOperationResult.RESULT_EXCEPTION)
        if (result == FontManager.RESULT_SUCCESS) {
            preferences.edit().remove(KEY_DISPLAY_NAME).apply()
            resetFontOverlayToDefault()
        }
        return result
    }

    private fun extractArchive(
        input: InputStream,
        createdFiles: MutableList<File>,
        existingCount: Int,
        existingBytes: Long,
    ) {
        ZipInputStream(input).use { zip ->
            var entryCount = 0
            var fontCount = 0
            var totalBytes = existingBytes
            while (true) {
                val entry = zip.nextEntry ?: break
                entryCount++
                if (entryCount > MAX_ARCHIVE_ENTRIES) throw ImportLimitException()
                if (!entry.isDirectory && isSupportedFontName(entry.name)) {
                    fontCount++
                    if (existingCount + fontCount > MAX_FONT_FILES) throw ImportLimitException()
                    val nameOnly = File(entry.name).name
                    val ext = if (nameOnly.endsWith(".otf", ignoreCase = true)) "otf" else "ttf"
                    val destination = uniqueDestination(nameOnly, ext)
                    createdFiles += destination
                    totalBytes += copyLimited(zip, destination, MAX_FONT_BYTES)
                    if (totalBytes > MAX_TOTAL_FONT_BYTES) throw ImportLimitException()
                }
                zip.closeEntry()
            }
        }
    }

    private fun copyLimited(input: InputStream, destination: File, byteLimit: Long): Long {
        var copied = 0L
        val buffer = ByteArray(COPY_BUFFER_SIZE)
        FileOutputStream(destination).use { output ->
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                copied += count
                if (copied > byteLimit) throw ImportLimitException()
                output.write(buffer, 0, count)
            }
        }
        return copied
    }

    private fun inspectFont(file: File): FontCandidate? {
        return runCatching {
            val frameworkFont = Font.Builder(file).build()
            val postScriptName = FileInputStream(file).channel.use { channel ->
                val buffer = channel.map(FileChannel.MapMode.READ_ONLY, 0, channel.size())
                FontFileUtil.getPostScriptName(buffer, 0)
            } ?: return null
            FontCandidate(
                file = file,
                displayName = postScriptName.replace('-', ' '),
                postScriptName = postScriptName,
                sourceName = file.name,
                weight = frameworkFont.style.weight,
                italic = frameworkFont.style.slant == FontStyle.FONT_SLANT_ITALIC,
                typeface = Typeface.Builder(file).build(),
            )
        }.getOrNull()
    }

    private fun resetFontOverlayToDefault() {
        runCatching { setFontOverlay(null) }
            .onFailure { Log.e(TAG, "resetFontOverlayToDefault failed", it) }
    }

    private fun isPreparedFont(file: File): Boolean {
        val canonicalDir = runCatching { importDirectory.canonicalFile }.getOrNull() ?: return false
        val canonicalFile = runCatching { file.canonicalFile }.getOrNull() ?: return false
        return canonicalFile.isFile && canonicalFile.parentFile == canonicalDir
    }

    private fun isZip(input: BufferedInputStream, sourceName: String): Boolean {
        if (sourceName.endsWith(".zip", ignoreCase = true)) return true
        input.mark(ZIP_SIGNATURE_SIZE)
        val header = ByteArray(ZIP_SIGNATURE_SIZE)
        val count = input.read(header)
        input.reset()
        return count == ZIP_SIGNATURE_SIZE &&
            header[0] == 'P'.code.toByte() &&
            header[1] == 'K'.code.toByte() &&
            (header[2] == 3.toByte() || header[2] == 5.toByte() || header[2] == 7.toByte())
    }

    private fun uniqueDestination(sourceName: String, extension: String): File {
        val safeStem = sourceName
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .substringBeforeLast('.')
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .take(MAX_FILE_NAME_LENGTH - extension.length - 1)
            .ifBlank { "font" }
        var destination = File(importDirectory, "$safeStem.$extension")
        var suffix = 2
        while (destination.exists()) {
            destination = File(importDirectory, "${safeStem}_${suffix++}.$extension")
        }
        return destination
    }

    private fun ensureImportDirectory() {
        if (!importDirectory.mkdirs() && !importDirectory.isDirectory) {
            throw IOException("Unable to create font import directory")
        }
    }

    private fun discardFiles(files: Iterable<File>) {
        files.forEach { runCatching { it.delete() } }
    }

    private fun storedFontFiles(): List<File> =
        importDirectory.listFiles().orEmpty().filter { it.isFile && isSupportedFontName(it.name) }

    private fun displayName(uri: Uri): String {
        context.contentResolver
            .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor -> if (cursor.moveToFirst()) return cursor.getString(0).orEmpty() }
        return uri.lastPathSegment.orEmpty()
    }

    private fun isSupportedFontName(name: String): Boolean =
        name.endsWith(".ttf", ignoreCase = true) || name.endsWith(".otf", ignoreCase = true)

    private fun fontExtension(input: BufferedInputStream, sourceName: String): String? {
        if (sourceName.endsWith(".ttf", ignoreCase = true)) return "ttf"
        if (sourceName.endsWith(".otf", ignoreCase = true)) return "otf"
        input.mark(FONT_SIGNATURE_SIZE)
        val sig = ByteArray(FONT_SIGNATURE_SIZE)
        val count = input.read(sig)
        input.reset()
        if (count != FONT_SIGNATURE_SIZE) return null
        return when {
            sig.contentEquals(TRUE_TYPE_SIGNATURE) -> "ttf"
            sig.contentEquals(OPEN_TYPE_SIGNATURE) -> "otf"
            else -> null
        }
    }

    private class ImportLimitException : IOException()

    companion object {
        private const val TAG = "CustomFontController"
        private const val ANDROID_PACKAGE = "android"
        private const val OVERLAY_CATEGORY_FONT = "android.theme.customization.font"
        private const val PREFERENCES = "custom_font"
        private const val KEY_DISPLAY_NAME = "display_name"
        private const val IMPORT_DIRECTORY = "CustomTTF"
        private const val MAX_ARCHIVE_ENTRIES = 256
        private const val MAX_FONT_FILES = 128
        private const val MAX_FILE_NAME_LENGTH = 96
        private const val ZIP_SIGNATURE_SIZE = 4
        private const val FONT_SIGNATURE_SIZE = 4
        private const val COPY_BUFFER_SIZE = 64 * 1024
        private const val MAX_FONT_BYTES = 64L * 1024 * 1024
        private const val MAX_TOTAL_FONT_BYTES = 256L * 1024 * 1024
        private val TRUE_TYPE_SIGNATURE = byteArrayOf(0, 1, 0, 0)
        private val OPEN_TYPE_SIGNATURE =
            byteArrayOf('O'.code.toByte(), 'T'.code.toByte(), 'T'.code.toByte(), 'O'.code.toByte())
    }
}
