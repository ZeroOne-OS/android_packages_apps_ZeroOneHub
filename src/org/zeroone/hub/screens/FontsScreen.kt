/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.graphics.fonts.FontManager
import android.os.PowerManager
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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

@Composable
fun FontsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val haptic = rememberHaptic()
    val scope = rememberCoroutineScope()
    val controller = remember(context) { CustomFontController(context) }

    var activeCustomFont by remember { mutableStateOf<String?>(null) }
    var preparedFonts by remember { mutableStateOf<List<FontCandidate>>(emptyList()) }
    var fontOverlays by remember { mutableStateOf<List<FontOverlayOption>>(emptyList()) }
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

    val activeOverlay = fontOverlays.firstOrNull { it.isEnabled }
    val activeLabel = activeCustomFont
        ?: activeOverlay?.label
        ?: stringResource(R.string.fonts_system_default)
    val isDefaultActive = activeCustomFont == null && activeOverlay == null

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
        // 1. Live Font Preview Card
        item(key = "font_preview") {
            val tone = rememberTonePair(ExpressiveTone.TERTIARY)
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = tone.container,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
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
                                text = stringResource(R.string.fonts_active_label),
                                style = MaterialTheme.typography.labelMedium,
                                color = tone.supporting,
                            )
                            Text(
                                text = activeLabel,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = tone.onContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.fonts_preview_headline),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = tone.onContainer,
                    )
                    Text(
                        text = stringResource(R.string.fonts_preview_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = tone.supporting,
                    )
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
                        val fontFamily = remember(candidate.id) { FontFamily(candidate.typeface) }
                        Surface(
                            onClick = {
                                if (busy) return@Surface
                                haptic(Haptic.CLICK)
                                scope.launch {
                                    busy = true
                                    val res = withContext(Dispatchers.IO) { controller.install(candidate) }
                                    reload()
                                    busy = false
                                    when (res) {
                                        is FontOperationResult.Success -> { askRestart = true }
                                        else -> Toast.makeText(
                                            context,
                                            R.string.fonts_error_failed,
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    }
                                }
                            },
                            shape = connectedItemShape(index, preparedFonts.size),
                            color = if (isApplied) colors.primaryContainer else colors.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 68.dp)
                                    .padding(horizontal = 18.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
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

        // 4. Built-in System Font Overlays
        item(key = "font_overlays") {
            val colors = MaterialTheme.colorScheme
            val totalRows = 1 + fontOverlays.size
            ConnectedGroup(label = stringResource(R.string.fonts_section_builtin)) {
                // System Default row
                FontOverlayRow(
                    label = stringResource(R.string.fonts_system_default),
                    selected = isDefaultActive,
                    index = 0,
                    count = totalRows,
                    onClick = {
                        if (busy) return@FontOverlayRow
                        haptic(Haptic.CLICK)
                        val hadCustomFont = activeCustomFont != null
                        scope.launch {
                            busy = true
                            withContext(Dispatchers.IO) {
                                if (hadCustomFont) controller.restoreDefault()
                                controller.applyFontOverlay(null)
                            }
                            if (hadCustomFont) askRestart = true
                            reload()
                            busy = false
                        }
                    },
                )
                fontOverlays.forEachIndexed { idx, overlay ->
                    val selected = activeCustomFont == null && overlay.isEnabled
                    FontOverlayRow(
                        label = overlay.label,
                        selected = selected,
                        index = idx + 1,
                        count = totalRows,
                        onClick = {
                            if (busy) return@FontOverlayRow
                            haptic(Haptic.CLICK)
                            val hadCustomFont = activeCustomFont != null
                            scope.launch {
                                busy = true
                                val ok = withContext(Dispatchers.IO) {
                                    controller.applyFontOverlay(overlay.packageName)
                                }
                                if (ok && hadCustomFont) askRestart = true
                                reload()
                                busy = false
                                if (ok) {
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.fonts_applied_toast, overlay.label),
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun FontOverlayRow(
    label: String,
    selected: Boolean,
    index: Int,
    count: Int,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = connectedItemShape(index, count),
        color = if (selected) colors.primaryContainer else colors.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 58.dp)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.TextFields,
                contentDescription = null,
                tint = if (selected) colors.onPrimaryContainer else colors.primary,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = if (selected) colors.onPrimaryContainer else colors.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = colors.onPrimaryContainer,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
