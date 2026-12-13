/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.graphics.Typeface
import android.graphics.fonts.FontManager
import android.os.PowerManager
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.zeroone.hub.R
import org.zeroone.hub.data.CustomFontController
import org.zeroone.hub.data.FontCandidate
import org.zeroone.hub.data.FontImportResult
import org.zeroone.hub.data.FontOperationResult
import org.zeroone.hub.data.FontOverlayOption
import org.zeroone.hub.ui.Haptic
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.rememberHaptic
import org.zeroone.support.expressive.ConnectedGroup
import org.zeroone.support.expressive.CookieIconBadge
import org.zeroone.support.expressive.ExpressiveTone
import org.zeroone.support.expressive.connectedItemShape
import org.zeroone.support.expressive.rememberTonePair

private sealed interface FontPreviewTarget {
    val label: String
    val bodyFamily: FontFamily
    val headlineFamily: FontFamily

    data class SystemDefault(override val label: String) : FontPreviewTarget {
        override val bodyFamily: FontFamily = FontFamily.Default
        override val headlineFamily: FontFamily = FontFamily.Default
    }

    data class Overlay(val option: FontOverlayOption) : FontPreviewTarget {
        override val label: String = option.label
        override val bodyFamily: FontFamily = option.typeface?.let { FontFamily(it) } ?: FontFamily.Default
        override val headlineFamily: FontFamily =
            option.headlineTypeface?.let { FontFamily(it) } ?: bodyFamily
    }

    data class Imported(val candidate: FontCandidate) : FontPreviewTarget {
        override val label: String = candidate.displayName
        override val bodyFamily: FontFamily = FontFamily(candidate.typeface)
        override val headlineFamily: FontFamily = bodyFamily
    }
}

@Composable
fun FontsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val haptic = rememberHaptic()
    val scope = rememberCoroutineScope()
    val controller = remember(context) { CustomFontController(context) }

    var activeCustomFont by remember { mutableStateOf<String?>(null) }
    var preparedFonts by remember { mutableStateOf<List<FontCandidate>>(emptyList()) }
    var fontOverlays by remember { mutableStateOf<List<FontOverlayOption>>(emptyList()) }
    var previewTarget by remember { mutableStateOf<FontPreviewTarget?>(null) }
    var filterQuery by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    // A font file only reaches processes started after it is installed or removed, so running
    // apps, SystemUI and the launcher keep the old one until the phone restarts.
    var askRestart by remember { mutableStateOf(false) }

    suspend fun reload() {
        val (custom, prepared, overlays) = withContext(Dispatchers.IO) {
            Triple(
                controller.activeCustomFontName(),
                controller.preparedFonts(),
                controller.availableFontOverlays(),
            )
        }
        activeCustomFont = custom
        preparedFonts = prepared
        fontOverlays = overlays
    }

    LaunchedEffect(Unit) { reload() }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            busy = true
            val result = withContext(Dispatchers.IO) { controller.prepare(uri) }
            when (result) {
                is FontImportResult.Success -> {
                    preparedFonts = result.fonts
                    result.fonts.firstOrNull()?.let { previewTarget = FontPreviewTarget.Imported(it) }
                    Toast.makeText(
                        context,
                        context.getString(R.string.fonts_imported_count, result.fonts.size),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
                FontImportResult.UnsupportedFile -> Toast.makeText(
                    context, R.string.fonts_error_unsupported, Toast.LENGTH_SHORT,
                ).show()
                FontImportResult.NoFonts -> Toast.makeText(
                    context, R.string.fonts_error_none, Toast.LENGTH_SHORT,
                ).show()
                FontImportResult.InvalidArchive -> Toast.makeText(
                    context, R.string.fonts_error_archive, Toast.LENGTH_SHORT,
                ).show()
                FontImportResult.TooLarge -> Toast.makeText(
                    context, R.string.fonts_error_too_large, Toast.LENGTH_SHORT,
                ).show()
                FontImportResult.Failed -> Toast.makeText(
                    context, R.string.fonts_error_failed, Toast.LENGTH_SHORT,
                ).show()
            }
            busy = false
        }
    }

    val defaultLabel = stringResource(R.string.fonts_system_default)
    val activeOverlay = fontOverlays.firstOrNull { it.isEnabled }
    val activeImported = activeCustomFont?.let { active ->
        preparedFonts.firstOrNull { it.displayName == active || it.postScriptName == active }
    }
    val activeLabel = activeCustomFont ?: activeOverlay?.label ?: defaultLabel
    val isDefaultActive = activeCustomFont == null && activeOverlay == null

    val specimenLabel = previewTarget?.label ?: activeLabel
    val specimenHeadlineFamily = previewTarget?.headlineFamily
        ?: activeImported?.let { FontFamily(it.typeface) }
        ?: activeOverlay?.headlineTypeface?.let { FontFamily(it) }
        ?: activeOverlay?.typeface?.let { FontFamily(it) }
        ?: FontFamily.Default
    val specimenBodyFamily = previewTarget?.bodyFamily
        ?: activeImported?.let { FontFamily(it.typeface) }
        ?: activeOverlay?.typeface?.let { FontFamily(it) }
        ?: FontFamily.Default
    val isPreviewingDifferent = when (val target = previewTarget) {
        null -> false
        is FontPreviewTarget.SystemDefault -> !isDefaultActive
        is FontPreviewTarget.Overlay -> activeCustomFont != null || !target.option.isEnabled
        is FontPreviewTarget.Imported -> activeCustomFont == null ||
            (activeCustomFont != target.candidate.displayName && activeCustomFont != target.candidate.postScriptName)
    }

    fun applyTarget(target: FontPreviewTarget) {
        if (busy) return
        haptic(Haptic.CLICK)
        when (target) {
            is FontPreviewTarget.SystemDefault -> {
                val hadCustomFont = activeCustomFont != null
                scope.launch {
                    busy = true
                    withContext(Dispatchers.IO) {
                        if (hadCustomFont) controller.restoreDefault()
                        controller.applyFontOverlay(null)
                    }
                    previewTarget = null
                    if (hadCustomFont) askRestart = true
                    reload()
                    busy = false
                    Toast.makeText(context, R.string.fonts_restored_default, Toast.LENGTH_SHORT).show()
                }
            }
            is FontPreviewTarget.Overlay -> {
                val hadCustomFont = activeCustomFont != null
                scope.launch {
                    busy = true
                    val ok = withContext(Dispatchers.IO) {
                        controller.applyFontOverlay(target.option.packageName)
                    }
                    if (ok) previewTarget = null
                    if (ok && hadCustomFont) askRestart = true
                    reload()
                    busy = false
                    if (ok) {
                        Toast.makeText(
                            context,
                            context.getString(R.string.fonts_applied_toast, target.option.label),
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                }
            }
            is FontPreviewTarget.Imported -> {
                scope.launch {
                    busy = true
                    val res = withContext(Dispatchers.IO) { controller.install(target.candidate) }
                    reload()
                    busy = false
                    when (res) {
                        is FontOperationResult.Success -> {
                            previewTarget = null
                            askRestart = true
                        }
                        else -> Toast.makeText(
                            context,
                            R.string.fonts_error_failed,
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                }
            }
        }
    }

    val filteredOverlays = remember(fontOverlays, filterQuery) {
        val q = filterQuery.trim()
        if (q.isEmpty()) fontOverlays
        else fontOverlays.filter { it.label.contains(q, ignoreCase = true) }
    }

    if (askRestart) {
        AlertDialog(
            onDismissRequest = { askRestart = false },
            shape = RoundedCornerShape(28.dp),
            title = { Text(stringResource(R.string.fonts_restart_title), fontWeight = FontWeight.Bold) },
            text = { Text(stringResource(R.string.fonts_restart_message)) },
            confirmButton = {
                TextButton(onClick = {
                    askRestart = false
                    scope.launch(Dispatchers.IO) {
                        runCatching { context.getSystemService(PowerManager::class.java).reboot(null) }
                            .onFailure { Log.e("FontsScreen", "reboot failed", it) }
                    }
                }) { Text(stringResource(R.string.fonts_restart_now)) }
            },
            dismissButton = {
                TextButton(onClick = { askRestart = false }) {
                    Text(stringResource(R.string.fonts_restart_later))
                }
            },
        )
    }

    HubPage(
        title = stringResource(R.string.fonts_title),
        subtitle = stringResource(R.string.fonts_subtitle),
        onBack = onBack,
    ) {
        // 1. Live Font Specimen Preview Card
        item(key = "font_preview") {
            val tone = rememberTonePair(if (isPreviewingDifferent) ExpressiveTone.PRIMARY else ExpressiveTone.TERTIARY)
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = tone.container,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CookieIconBadge(
                            icon = Icons.Rounded.FontDownload,
                            containerColor = tone.badge,
                            iconTint = tone.onBadge,
                            lobes = 10,
                            size = 44.dp,
                            iconSize = 22.dp,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(
                                    if (isPreviewingDifferent) R.string.fonts_previewing_label
                                    else R.string.fonts_active_label,
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = tone.supporting,
                            )
                            Text(
                                text = specimenLabel,
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = specimenHeadlineFamily),
                                fontWeight = FontWeight.Bold,
                                color = tone.onContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (isPreviewingDifferent && previewTarget != null) {
                            IconButton(onClick = { previewTarget = null }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = null,
                                    tint = tone.supporting,
                                )
                            }
                        }
                    }

                    // Lockscreen clock + date specimen in real typeface
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = tone.onContainer.copy(alpha = 0.07f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text(
                                    text = "17:45",
                                    fontFamily = specimenHeadlineFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 34.sp,
                                    lineHeight = 38.sp,
                                    color = tone.onContainer,
                                )
                                Text(
                                    text = stringResource(R.string.fonts_preview_date),
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = specimenBodyFamily),
                                    color = tone.supporting,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "Aa Bb Cc",
                                    fontFamily = specimenHeadlineFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 20.sp,
                                    color = tone.onContainer,
                                )
                                Text(
                                    text = "0123456789",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = specimenBodyFamily),
                                    color = tone.supporting,
                                )
                            }
                        }
                    }

                    Text(
                        text = stringResource(R.string.fonts_preview_headline),
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = specimenHeadlineFamily),
                        fontWeight = FontWeight.Bold,
                        color = tone.onContainer,
                    )
                    Text(
                        text = stringResource(R.string.fonts_preview_body),
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = specimenBodyFamily),
                        color = tone.supporting,
                    )

                    AnimatedVisibility(visible = isPreviewingDifferent && previewTarget != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            HorizontalDivider(color = tone.onContainer.copy(alpha = 0.12f))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.fonts_preview_tap_apply_hint),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = tone.supporting,
                                    modifier = Modifier.weight(1f),
                                )
                                Button(
                                    enabled = !busy,
                                    onClick = { previewTarget?.let(::applyTarget) },
                                    shape = CircleShape,
                                ) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.fonts_apply_action))
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Import & Restore Actions
        item(key = "font_actions") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    enabled = !busy,
                    onClick = {
                        haptic(Haptic.CLICK)
                        picker.launch(
                            arrayOf(
                                "font/ttf",
                                "font/otf",
                                "application/x-font-ttf",
                                "application/x-font-otf",
                                "application/zip",
                                "application/octet-stream",
                                "*/*",
                            ),
                        )
                    },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
                ) {
                    Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.fonts_import_action), maxLines = 1)
                }

                if (!isDefaultActive) {
                    FilledTonalButton(
                        enabled = !busy,
                        onClick = {
                            haptic(Haptic.CLICK)
                            scope.launch {
                                busy = true
                                val code = withContext(Dispatchers.IO) { controller.restoreDefault() }
                                previewTarget = null
                                reload()
                                busy = false
                                if (code == FontManager.RESULT_SUCCESS) askRestart = true
                                val msg = if (code == FontManager.RESULT_SUCCESS) {
                                    R.string.fonts_restored_default
                                } else {
                                    R.string.fonts_error_failed
                                }
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.filledTonalButtonColors(),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.fonts_restore_action), maxLines = 1)
                    }
                }
            }
        }

        // 3. Imported Custom Fonts (.ttf / .otf)
        if (preparedFonts.isNotEmpty()) {
            item(key = "font_imported") {
                val colors = MaterialTheme.colorScheme
                ConnectedGroup(label = stringResource(R.string.fonts_section_imported)) {
                    preparedFonts.forEachIndexed { index, candidate ->
                        val isApplied = activeCustomFont != null &&
                            (activeCustomFont == candidate.displayName || activeCustomFont == candidate.postScriptName)
                        val isPreviewed = (previewTarget as? FontPreviewTarget.Imported)?.candidate?.id == candidate.id
                        val fontFamily = remember(candidate.id) { FontFamily(candidate.typeface) }
                        Surface(
                            onClick = {
                                if (busy) return@Surface
                                haptic(Haptic.CLICK)
                                previewTarget = FontPreviewTarget.Imported(candidate)
                            },
                            shape = connectedItemShape(index, preparedFonts.size),
                            color = when {
                                isApplied -> colors.primaryContainer
                                isPreviewed -> colors.secondaryContainer
                                else -> colors.surfaceContainerHigh
                            },
                            border = if (isPreviewed && !isApplied) {
                                BorderStroke(1.5.dp, colors.primary)
                            } else {
                                null
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 72.dp)
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                FontMonogramBadge(
                                    fontFamily = fontFamily,
                                    highlighted = isApplied || isPreviewed,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = candidate.displayName,
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = fontFamily),
                                        color = if (isApplied) colors.onPrimaryContainer else colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = stringResource(R.string.fonts_sample_line),
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = fontFamily),
                                        color = if (isApplied) {
                                            colors.onPrimaryContainer.copy(alpha = 0.8f)
                                        } else {
                                            colors.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (isApplied) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = colors.onPrimaryContainer,
                                        modifier = Modifier.size(20.dp),
                                    )
                                } else if (isPreviewed) {
                                    FilledTonalButton(
                                        enabled = !busy,
                                        onClick = { applyTarget(FontPreviewTarget.Imported(candidate)) },
                                        shape = CircleShape,
                                    ) {
                                        Text(stringResource(R.string.fonts_apply_action))
                                    }
                                } else {
                                    IconButton(
                                        onClick = {
                                            haptic(Haptic.CLICK)
                                            scope.launch {
                                                withContext(Dispatchers.IO) { controller.deletePrepared(candidate) }
                                                reload()
                                            }
                                        },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = null,
                                            tint = colors.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Filter Bar for Built-in Fonts
        if (fontOverlays.size > 8) {
            item(key = "font_filter") {
                val colors = MaterialTheme.colorScheme
                Surface(
                    shape = CircleShape,
                    color = colors.surfaceContainerHighest,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (filterQuery.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.fonts_search_hint, fontOverlays.size),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            BasicTextField(
                                value = filterQuery,
                                onValueChange = { filterQuery = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
                                cursorBrush = SolidColor(colors.primary),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        if (filterQuery.isNotEmpty()) {
                            IconButton(onClick = { filterQuery = "" }, modifier = Modifier.size(32.dp)) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = null,
                                    tint = colors.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Built-in System Font Overlays (with real live typeface on every row!)
        item(key = "font_overlays") {
            val showDefaultRow = filterQuery.isBlank() ||
                defaultLabel.contains(filterQuery.trim(), ignoreCase = true)
            val totalRows = (if (showDefaultRow) 1 else 0) + filteredOverlays.size
            ConnectedGroup(label = stringResource(R.string.fonts_section_builtin)) {
                var rowIdx = 0
                if (showDefaultRow) {
                    val isPreviewed = previewTarget is FontPreviewTarget.SystemDefault
                    FontOverlayRow(
                        label = defaultLabel,
                        typeface = null,
                        selected = isDefaultActive,
                        previewed = isPreviewed,
                        busy = busy,
                        index = rowIdx++,
                        count = totalRows,
                        onPreview = {
                            haptic(Haptic.CLICK)
                            previewTarget = if (isDefaultActive) null else FontPreviewTarget.SystemDefault(defaultLabel)
                        },
                        onApply = { applyTarget(FontPreviewTarget.SystemDefault(defaultLabel)) },
                    )
                }
                filteredOverlays.forEach { overlay ->
                    val selected = activeCustomFont == null && overlay.isEnabled
                    val isPreviewed = (previewTarget as? FontPreviewTarget.Overlay)?.option?.packageName == overlay.packageName
                    FontOverlayRow(
                        label = overlay.label,
                        typeface = overlay.typeface,
                        selected = selected,
                        previewed = isPreviewed,
                        busy = busy,
                        index = rowIdx++,
                        count = totalRows,
                        onPreview = {
                            haptic(Haptic.CLICK)
                            previewTarget = FontPreviewTarget.Overlay(overlay)
                        },
                        onApply = { applyTarget(FontPreviewTarget.Overlay(overlay)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun FontMonogramBadge(fontFamily: FontFamily, highlighted: Boolean) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (highlighted) colors.primary else colors.surfaceContainerHighest,
        modifier = Modifier.size(44.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = "Aa",
                fontFamily = fontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = if (highlighted) colors.onPrimary else colors.primary,
            )
        }
    }
}

@Composable
private fun FontOverlayRow(
    label: String,
    typeface: Typeface?,
    selected: Boolean,
    previewed: Boolean,
    busy: Boolean,
    index: Int,
    count: Int,
    onPreview: () -> Unit,
    onApply: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val fontFamily = remember(typeface) { typeface?.let { FontFamily(it) } ?: FontFamily.Default }
    Surface(
        onClick = onPreview,
        shape = connectedItemShape(index, count),
        color = when {
            selected -> colors.primaryContainer
            previewed -> colors.secondaryContainer
            else -> colors.surfaceContainerHigh
        },
        border = if (previewed && !selected) {
            BorderStroke(1.5.dp, colors.primary)
        } else {
            null
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 72.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FontMonogramBadge(
                fontFamily = fontFamily,
                highlighted = selected || previewed,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = fontFamily),
                    fontWeight = FontWeight.SemiBold,
                    color = if (selected) colors.onPrimaryContainer else colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.fonts_sample_line),
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = fontFamily),
                    color = if (selected) {
                        colors.onPrimaryContainer.copy(alpha = 0.82f)
                    } else {
                        colors.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = colors.onPrimaryContainer,
                    modifier = Modifier.size(20.dp),
                )
            } else if (previewed) {
                FilledTonalButton(
                    enabled = !busy,
                    onClick = onApply,
                    shape = CircleShape,
                ) {
                    Text(stringResource(R.string.fonts_apply_action))
                }
            }
        }
    }
}
