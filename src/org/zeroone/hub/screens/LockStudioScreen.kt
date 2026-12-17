/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.zeroone.hub.R
import org.zeroone.hub.data.LOCK_STUDIO_PRESET_CATALOG
import org.zeroone.hub.data.LOCK_STUDIO_PRESET_CATEGORIES
import org.zeroone.hub.data.LockStudioAiSegmenter
import org.zeroone.hub.data.LockStudioConfig
import org.zeroone.hub.data.LockStudioConst
import org.zeroone.hub.data.LockStudioStore
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.HubTopBarCircleButton
import org.zeroone.support.expressive.ConnectedGroup
import org.zeroone.support.expressive.ExpressiveSwitch
import org.zeroone.support.expressive.Haptic
import org.zeroone.support.expressive.rememberHaptic

private val STUDIO_SWATCHES = listOf(
    0xFFFFFFFF.toInt(),
    0xFFE2E8F0.toInt(),
    0xFF7DD3FC.toInt(),
    0xFF38BDF8.toInt(),
    0xFF818CF8.toInt(),
    0xFFC084FC.toInt(),
    0xFFFB7185.toInt(),
    0xFFFCA5A5.toInt(),
    0xFFFEF08A.toInt(),
    0xFFF59E0B.toInt(),
    0xFF4ADE80.toInt(),
    0xFF2DD4BF.toInt(),
    0xFF1E293B.toInt(),
)

private val LAYOUT_LABELS = listOf(
    "Stacked",
    "Horizontal",
    "Giant Bleed",
    "Diagonal",
    "Editorial",
    "Asymmetric",
    "Vertical",
    "Glass Pill",
    "Split Bar",
    "Analog",
    "Dot Matrix",
    "Word",
)

private val FONT_LABELS = listOf(
    "Sans",
    "Serif",
    "Condensed",
    "Mono",
    "Geometric",
    "Slab",
    "Script",
)

private val MATERIAL_LABELS = listOf(
    "Solid",
    "Liquid Glass",
    "Gyro Metal",
    "Prism Foil",
    "Hollow",
    "Neon Glow",
    "Duotone",
    "Gradient",
)

@Composable
fun LockStudioScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = rememberHaptic()

    var config by remember { mutableStateOf(LockStudioStore.loadConfig(context)) }
    var activeTab by remember { mutableIntStateOf(0) } // 0 Presets, 1 Layout, 2 Style, 3 Depth, 4 Details
    var aodPreview by remember { mutableStateOf(false) }
    var notifPreview by remember { mutableStateOf(false) }
    var testTiltX by remember { mutableFloatStateOf(0f) }
    var testTiltY by remember { mutableFloatStateOf(0f) }
    var showTiltSlider by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }

    var wallpaperBmp by remember { mutableStateOf<Bitmap?>(null) }
    var wallpaperImg by remember { mutableStateOf<ImageBitmap?>(null) }
    var subjectBmp by remember { mutableStateOf<Bitmap?>(null) }
    var subjectImg by remember { mutableStateOf<ImageBitmap?>(null) }
    var maskEditorSource by remember { mutableStateOf<Bitmap?>(null) }
    var maskEditorInitialMask by remember { mutableStateOf<Bitmap?>(null) }
    var maskEditorAutoAi by remember { mutableStateOf(false) }
    var maskEditorDefaultWallpaper by remember { mutableStateOf(false) }
    var aiBusy by remember { mutableStateOf(false) }
    var reloadTick by remember { mutableIntStateOf(0) }

    DisposableEffect(Unit) {
        onDispose { LockStudioAiSegmenter.release() }
    }

    LaunchedEffect(reloadTick) {
        withContext(Dispatchers.IO) {
            val wp = LockStudioStore.loadLockscreenWallpaper(context, 1280)
            val sub = LockStudioStore.loadDepthSubjectBitmap(1280)
            withContext(Dispatchers.Main) {
                wallpaperBmp = wp
                wallpaperImg = wp?.asImageBitmap()
                subjectBmp = sub
                subjectImg = sub?.asImageBitmap()
            }
        }
    }

    fun updateConfig(transform: (LockStudioConfig) -> LockStudioConfig) {
        val next = transform(config)
        config = next
        LockStudioStore.saveConfig(context, next)
    }

    // Picker 1: Import ready-made transparent PNG cutout directly (OpenDocument preserves raw PNG alpha!)
    val pngCutoutPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val err = withContext(Dispatchers.IO) { LockStudioStore.importTransparentPng(context, uri) }
            if (err == null) {
                reloadTick++
                updateConfig { it.copy(enabled = true, depthEnabled = true) }
                Toast.makeText(context, "Depth cutout imported", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, err, Toast.LENGTH_LONG).show()
            }
        }
    }

    // Picker 2: Pick any photo from Gallery/Files -> run Auto AI Cutout right inside Mask Studio
    val photoForMaskPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val bmp = withContext(Dispatchers.IO) { LockStudioStore.decodeUriBitmap(context, uri, 1440) }
            if (bmp != null) {
                maskEditorInitialMask = null
                maskEditorAutoAi = true
                maskEditorDefaultWallpaper = true
                maskEditorSource = bmp
            } else {
                Toast.makeText(context, "Could not load selected image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Full-screen interactive AI + Mask Brush / Magic Wand editor dialog
    val editSrc = maskEditorSource
    if (editSrc != null) {
        DepthMaskEditorDialog(
            sourceBitmap = editSrc,
            initialMask = maskEditorInitialMask,
            autoRunAi = maskEditorAutoAi,
            defaultApplyWallpaper = maskEditorDefaultWallpaper,
            onDismiss = {
                maskEditorSource = null
                maskEditorInitialMask = null
                maskEditorAutoAi = false
            },
            onSave = { mask, applyWallpaper ->
                maskEditorSource = null
                maskEditorInitialMask = null
                maskEditorAutoAi = false
                scope.launch {
                    val ok = withContext(Dispatchers.IO) {
                        LockStudioStore.saveMaskedSubject(context, editSrc, mask, applyWallpaper)
                    }
                    mask.recycle()
                    if (ok) {
                        reloadTick++
                        updateConfig { it.copy(enabled = true, depthEnabled = true) }
                        Toast.makeText(context, "Depth cutout saved", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Failed to save depth cutout", Toast.LENGTH_SHORT).show()
                    }
                }
            },
        )
    }

    // Share / Export Preset Dialog
    if (showShareDialog) {
        val code = remember(config) { config.encodeShareCode() }
        AlertDialog(
            onDismissRequest = { showShareDialog = false },
            title = { Text("Share Lock Studio Preset") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Copy this 0neClock code and share it in Telegram or with friends. Anyone on ZeroOne OS can paste it in Import.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text(
                            text = code,
                            fontSize = 11.sp,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val cm = context.getSystemService(ClipboardManager::class.java)
                    cm?.setPrimaryClip(ClipData.newPlainText("ZeroOne Lock Studio Preset", code))
                    Toast.makeText(context, "Preset code copied", Toast.LENGTH_SHORT).show()
                    showShareDialog = false
                }) {
                    Icon(Icons.Rounded.ContentCopy, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy code")
                }
            },
            dismissButton = {
                TextButton(onClick = { showShareDialog = false }) { Text("Close") }
            },
        )
    }

    // Import Preset Dialog
    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Import 0neClock Preset") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Paste a 0NE1:... code or raw JSON preset:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = importText,
                        onValueChange = { importText = it },
                        placeholder = { Text("0NE1:eyJ...") },
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val parsed = LockStudioConfig.decodeShareCode(
                        input = importText,
                        currentEnabled = true,
                        currentDepth = config.depthEnabled,
                    )
                    if (parsed != null) {
                        updateConfig { parsed }
                        importText = ""
                        showImportDialog = false
                        Toast.makeText(context, "Imported \"${parsed.presetName}\"", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Invalid preset code", Toast.LENGTH_SHORT).show()
                    }
                }) {
                    Text("Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("Cancel") }
            },
        )
    }

    HubPage(
        eyebrow = stringResource(R.string.hub_app_name),
        title = stringResource(R.string.lock_studio_title),
        onBack = onBack,
        actions = {
            HubTopBarCircleButton(
                icon = Icons.Rounded.Wallpaper,
                contentDescription = "Wallpaper & Style",
                onClick = {
                    haptic(Haptic.CLICK)
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_SET_WALLPAPER).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                },
            )
            HubTopBarCircleButton(
                icon = Icons.Rounded.Share,
                contentDescription = "Share Preset",
                onClick = {
                    haptic(Haptic.CLICK)
                    showShareDialog = true
                },
            )
        },
    ) {
        // Master Enable Toggle Card
        item(key = "ls_master") {
            Surface(
                color = if (config.enabled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            haptic(Haptic.CLICK)
                            updateConfig { it.copy(enabled = !it.enabled) }
                        }
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = if (config.enabled) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.lock_studio_enable_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (config.enabled) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (config.enabled) {
                                "${config.presetName} · ${MATERIAL_LABELS[config.material]}" +
                                    if (config.depthEnabled) " · 3D Depth" else ""
                            } else {
                                stringResource(R.string.lock_studio_enable_summary)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (config.enabled) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    ExpressiveSwitch(
                        checked = config.enabled,
                        onCheckedChange = { on -> updateConfig { it.copy(enabled = on) } },
                    )
                }
            }
        }

        // Interactive WYSIWYG Live Phone Canvas
        item(key = "ls_preview") {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.64f)
                        .aspectRatio(9f / 19.5f)
                        .border(2.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(28.dp)),
                ) {
                    LockStudioPreviewCanvas(
                        config = config,
                        wallpaper = wallpaperImg,
                        subjectCutout = subjectImg,
                        aodPreview = aodPreview,
                        notifPreview = notifPreview,
                        tiltX = testTiltX,
                        tiltY = testTiltY,
                        interactiveDrag = true,
                        onDragOffset = { nx, ny -> updateConfig { it.copy(offsetX = nx, offsetY = ny) } },
                        onDoubleTapReset = {
                            haptic(Haptic.CLICK)
                            updateConfig { it.copy(offsetX = 0f, offsetY = -0.14f) }
                        },
                        modifier = Modifier.fillMaxWidth().aspectRatio(9f / 19.5f),
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Drag clock to position · Double-tap to recenter",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                ) {
                    FilterChip(
                        selected = aodPreview,
                        onClick = { aodPreview = !aodPreview },
                        label = { Text("AOD") },
                        leadingIcon = { Icon(Icons.Rounded.DarkMode, null, Modifier.size(16.dp)) },
                    )
                    FilterChip(
                        selected = notifPreview,
                        onClick = { notifPreview = !notifPreview },
                        label = { Text("Notif") },
                        leadingIcon = { Icon(Icons.Rounded.Notifications, null, Modifier.size(16.dp)) },
                    )
                    FilterChip(
                        selected = showTiltSlider,
                        onClick = {
                            showTiltSlider = !showTiltSlider
                            if (!showTiltSlider) { testTiltX = 0f; testTiltY = 0f }
                        },
                        label = { Text("Test 3D Tilt") },
                        leadingIcon = { Icon(Icons.Rounded.ScreenRotation, null, Modifier.size(16.dp)) },
                    )
                    FilterChip(
                        selected = false,
                        onClick = { showImportDialog = true },
                        label = { Text("Import Code") },
                        leadingIcon = { Icon(Icons.Rounded.ContentPaste, null, Modifier.size(16.dp)) },
                    )
                }
                if (showTiltSlider) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    ) {
                        Text("Gyro Tilt", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(68.dp))
                        Slider(
                            value = testTiltX,
                            onValueChange = {
                                testTiltX = it
                                testTiltY = it * 0.45f
                            },
                            valueRange = -1f..1f,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // Studio Navigation Tabs
        item(key = "ls_tabs") {
            val tabs = listOf(
                0 to "Presets",
                1 to "Layout",
                2 to "Style",
                3 to "Depth & 3D",
                4 to "Details",
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            ) {
                tabs.forEach { (id, label) ->
                    FilterChip(
                        selected = activeTab == id,
                        onClick = {
                            haptic(Haptic.CLICK)
                            activeTab = id
                        },
                        label = { Text(label) },
                    )
                }
            }
        }

        // Tab Content
        when (activeTab) {
            0 -> item(key = "ls_tab_presets") {
                var selectedCategory by remember { mutableStateOf("All") }
                val visiblePresets = remember(selectedCategory) {
                    if (selectedCategory == "All") {
                        LOCK_STUDIO_PRESET_CATALOG
                    } else {
                        LOCK_STUDIO_PRESET_CATALOG.filter { it.category == selectedCategory }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            "Curated ZeroOne Presets",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            "${visiblePresets.size} styles",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    ) {
                        LOCK_STUDIO_PRESET_CATEGORIES.forEach { cat ->
                            val count = if (cat == "All") LOCK_STUDIO_PRESET_CATALOG.size else {
                                LOCK_STUDIO_PRESET_CATALOG.count { it.category == cat }
                            }
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = {
                                    haptic(Haptic.CLICK)
                                    selectedCategory = cat
                                },
                                label = { Text("$cat ($count)") },
                            )
                        }
                    }
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        items(visiblePresets, key = { it.config.presetName }) { item ->
                            val preset = item.config
                            val selected = config.presetName == preset.presetName
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(108.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(18.dp),
                                    )
                                    .clickable {
                                        haptic(Haptic.CLICK)
                                        updateConfig {
                                            preset.copy(
                                                enabled = true,
                                                depthEnabled = it.depthEnabled,
                                                depthScale = it.depthScale,
                                                depthOffsetX = it.depthOffsetX,
                                                depthOffsetY = it.depthOffsetY,
                                                depthOpacity = it.depthOpacity,
                                                depthFeatherPx = it.depthFeatherPx,
                                                subjectCastShadow = it.subjectCastShadow,
                                                parallaxStrength = it.parallaxStrength,
                                            )
                                        }
                                    }
                                    .padding(6.dp),
                            ) {
                                LockStudioPreviewCanvas(
                                    config = preset,
                                    wallpaper = wallpaperImg,
                                    subjectCutout = null,
                                    aodPreview = false,
                                    notifPreview = false,
                                    tiltX = 0.25f,
                                    tiltY = 0.1f,
                                    interactiveDrag = false,
                                    modifier = Modifier.fillMaxWidth().aspectRatio(9f / 16f),
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    preset.presetName,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        FilledTonalButton(
                            onClick = { showShareDialog = true },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Share, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share 0neClock")
                        }
                        OutlinedButton(
                            onClick = { showImportDialog = true },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Download, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Import Code")
                        }
                    }
                }
            }

            1 -> item(key = "ls_tab_layout") {
                ConnectedGroup(label = "Geometry & Layout") {
                    StudioSectionCard {
                        ChipStrip("Layout", LAYOUT_LABELS, config.layout) { idx ->
                            updateConfig { it.copy(layout = idx, presetName = "Custom") }
                        }
                        ChipStrip("Alignment", listOf("Center", "Left", "Right"), config.alignment) { idx ->
                            updateConfig { it.copy(alignment = idx) }
                        }
                        ChipStrip("Time Format", listOf("System", "24h", "12h"), config.use24h) { idx ->
                            updateConfig { it.copy(use24h = idx) }
                        }
                        StudioSlider("Scale", "${(config.scale * 100).toInt()}%", config.scale, 0.50f..2.0f) { v ->
                            updateConfig { it.copy(scale = v) }
                        }
                        StudioSlider("Stretch X", "${(config.stretchX * 100).toInt()}%", config.stretchX, 0.65f..1.45f) { v ->
                            updateConfig { it.copy(stretchX = v) }
                        }
                        StudioSlider("Slant", "${config.slantDeg.toInt()}°", config.slantDeg, -18f..18f) { v ->
                            updateConfig { it.copy(slantDeg = v) }
                        }
                        StudioSlider("Rotation", "${config.rotationDeg.toInt()}°", config.rotationDeg, -30f..30f) { v ->
                            updateConfig { it.copy(rotationDeg = v) }
                        }
                        StudioSlider("Letter Spacing", "${config.letterSpacing.toInt()}", config.letterSpacing, -6f..22f) { v ->
                            updateConfig { it.copy(letterSpacing = v) }
                        }
                        StudioSlider("Line Tightness", "${(config.lineHeightScale * 100).toInt()}%", config.lineHeightScale, 0.72f..1.20f) { v ->
                            updateConfig { it.copy(lineHeightScale = v) }
                        }
                        StudioSwitchRow("Show seconds", "Live seconds on active lockscreen", config.showSeconds) { on ->
                            updateConfig { it.copy(showSeconds = on) }
                        }
                    }
                }
            }

            2 -> item(key = "ls_tab_style") {
                ConnectedGroup(label = "AGSL Material & Typography") {
                    StudioSectionCard {
                        ChipStrip("Material", MATERIAL_LABELS, config.material) { idx ->
                            updateConfig { it.copy(material = idx, presetName = "Custom") }
                        }
                        ChipStrip("Font Family", FONT_LABELS, config.fontFamily) { idx ->
                            updateConfig { it.copy(fontFamily = idx) }
                        }
                        StudioSlider("Weight", "${config.fontWeight}", config.fontWeight.toFloat(), 100f..900f) { v ->
                            updateConfig { it.copy(fontWeight = (v / 50f).toInt() * 50) }
                        }
                        StudioSlider(
                            "Hour Weight",
                            if (config.hourWeight < 0) "Match" else "${config.hourWeight}",
                            if (config.hourWeight < 0) config.fontWeight.toFloat() else config.hourWeight.toFloat(),
                            100f..900f,
                        ) { v ->
                            updateConfig { it.copy(hourWeight = (v / 50f).toInt() * 50) }
                        }
                        ChipStrip("Color Mode", listOf("Adaptive Monet", "Pure White", "Custom"), config.colorMode) { idx ->
                            updateConfig { it.copy(colorMode = idx) }
                        }
                        if (config.colorMode == LockStudioConst.COLOR_CUSTOM) {
                            ColorSwatchRow("Primary Color", config.primaryColor) { c ->
                                updateConfig { it.copy(primaryColor = c) }
                            }
                            ColorSwatchRow("Accent / Glow Color", config.secondaryColor) { c ->
                                updateConfig { it.copy(secondaryColor = c) }
                            }
                        }
                        StudioSlider("Opacity", "${(config.opacity * 100).toInt()}%", config.opacity, 0.25f..1.0f) { v ->
                            updateConfig { it.copy(opacity = v) }
                        }
                        if (config.material == LockStudioConst.MATERIAL_HOLLOW || config.material == LockStudioConst.MATERIAL_DUOTONE) {
                            StudioSlider("Outline Width", "${config.strokeWidth.toInt()} dp", config.strokeWidth, 1.5f..10f) { v ->
                                updateConfig { it.copy(strokeWidth = v) }
                            }
                        }
                        StudioSlider("Shadow / Glow", "${config.shadowRadius.toInt()}", config.shadowRadius, 0f..32f) { v ->
                            updateConfig { it.copy(shadowRadius = v) }
                        }
                        StudioSlider("Shadow Strength", "${(config.shadowOpacity * 100).toInt()}%", config.shadowOpacity, 0f..0.9f) { v ->
                            updateConfig { it.copy(shadowOpacity = v) }
                        }
                        StudioSwitchRow(
                            "AOD Outline Morph",
                            "Smoothly morph to thin anti-burn-in outline on Always-On Display",
                            config.aodOutlineMorph,
                        ) { on ->
                            updateConfig { it.copy(aodOutlineMorph = on) }
                        }
                    }
                }
            }

            3 -> item(key = "ls_tab_depth") {
                ConnectedGroup(label = "Depth Effect & 3D Spatial Parallax") {
                    StudioSectionCard {
                        StudioSwitchRow(
                            "Enable Depth Effect",
                            if (subjectImg != null) "Subject cutout active over clock" else "Import a PNG cutout or create a mask below",
                            config.depthEnabled,
                        ) { on ->
                            updateConfig { it.copy(depthEnabled = on) }
                        }

                        // Cutout Creation Buttons (1-Tap On-Device AI + Refine Brush + Transparent PNG)
                        Button(
                            enabled = !aiBusy,
                            onClick = {
                                val wp = wallpaperBmp
                                if (wp == null) {
                                    photoForMaskPicker.launch(arrayOf("image/*"))
                                    return@Button
                                }
                                haptic(Haptic.CLICK)
                                aiBusy = true
                                scope.launch {
                                    val res = withContext(Dispatchers.Default) {
                                        LockStudioAiSegmenter.segmentSubject(context, wp)
                                    }
                                    when (res) {
                                        is LockStudioAiSegmenter.Result.Success -> {
                                            val saved = withContext(Dispatchers.IO) {
                                                LockStudioStore.saveMaskedSubject(context, wp, res.maskBitmap, false)
                                            }
                                            res.maskBitmap.recycle()
                                            if (saved) {
                                                reloadTick++
                                                updateConfig { it.copy(enabled = true, depthEnabled = true) }
                                                Toast.makeText(
                                                    context,
                                                    "AI Cutout applied (${res.elapsedMs} ms) · Tap Refine Brush to touch up",
                                                    Toast.LENGTH_SHORT,
                                                ).show()
                                            } else {
                                                Toast.makeText(context, "Failed to save AI cutout", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                        is LockStudioAiSegmenter.Result.Failure -> {
                                            Toast.makeText(context, res.message, Toast.LENGTH_LONG).show()
                                        }
                                    }
                                    aiBusy = false
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (aiBusy) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Segmenting Wallpaper...", fontSize = 13.sp)
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("1-Tap AI Cutout (Current Wallpaper)", fontSize = 13.sp)
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            FilledTonalButton(
                                enabled = !aiBusy,
                                onClick = {
                                    val wp = wallpaperBmp
                                    if (wp != null) {
                                        maskEditorInitialMask = subjectBmp
                                        maskEditorAutoAi = subjectBmp == null
                                        maskEditorDefaultWallpaper = false
                                        maskEditorSource = wp
                                    } else {
                                        photoForMaskPicker.launch(arrayOf("image/*"))
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.Brush, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (subjectImg != null) "Refine Brush" else "Brush Studio", fontSize = 12.sp)
                            }
                            FilledTonalButton(
                                enabled = !aiBusy,
                                onClick = { photoForMaskPicker.launch(arrayOf("image/*")) },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.Image, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("AI Pick Photo", fontSize = 12.sp)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                enabled = !aiBusy,
                                onClick = { pngCutoutPicker.launch(arrayOf("image/png")) },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.Layers, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Import PNG Cutout", fontSize = 12.sp)
                            }
                            if (subjectImg != null) {
                                OutlinedButton(
                                    enabled = !aiBusy,
                                    onClick = {
                                        LockStudioStore.clearDepthFiles(context)
                                        reloadTick++
                                        updateConfig { it.copy(depthEnabled = false) }
                                    },
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, null, Modifier.size(18.dp))
                                }
                            }
                        }

                        // Fine-tuning sliders
                        StudioSlider(
                            "Subject-Cast Shadow",
                            "${(config.subjectCastShadow * 100).toInt()}%",
                            config.subjectCastShadow,
                            0f..1.0f,
                        ) { v -> updateConfig { it.copy(subjectCastShadow = v) } }

                        StudioSlider(
                            "3D Gyro Parallax",
                            "${(config.parallaxStrength * 100).toInt()}%",
                            config.parallaxStrength,
                            0f..1.0f,
                        ) { v -> updateConfig { it.copy(parallaxStrength = v) } }

                        StudioSlider("Subject Scale", "${(config.depthScale * 100).toInt()}%", config.depthScale, 0.85f..1.25f) { v ->
                            updateConfig { it.copy(depthScale = v) }
                        }
                        StudioSlider("Subject X", "${(config.depthOffsetX * 100).toInt()}%", config.depthOffsetX, -0.20f..0.20f) { v ->
                            updateConfig { it.copy(depthOffsetX = v) }
                        }
                        StudioSlider("Subject Y", "${(config.depthOffsetY * 100).toInt()}%", config.depthOffsetY, -0.20f..0.20f) { v ->
                            updateConfig { it.copy(depthOffsetY = v) }
                        }
                        StudioSlider("Subject Opacity", "${(config.depthOpacity * 100).toInt()}%", config.depthOpacity, 0.35f..1.0f) { v ->
                            updateConfig { it.copy(depthOpacity = v) }
                        }
                        StudioSlider("Edge Feather", "${config.depthFeatherPx.toInt()} px", config.depthFeatherPx, 0f..12f) { v ->
                            updateConfig { it.copy(depthFeatherPx = v) }
                        }
                        StudioSlider("Backdrop Bokeh", "${config.bgBlur.toInt()}", config.bgBlur, 0f..22f) { v ->
                            updateConfig { it.copy(bgBlur = v) }
                        }
                        StudioSlider("Backdrop Dim", "${(config.bgDim * 100).toInt()}%", config.bgDim, 0f..0.60f) { v ->
                            updateConfig { it.copy(bgDim = v) }
                        }
                        ChipStrip(
                            "When Notifications Arrive",
                            listOf("Fade + Compact", "Fade Depth", "Keep Depth"),
                            config.notifBehavior,
                        ) { idx -> updateConfig { it.copy(notifBehavior = idx) } }
                    }
                }
            }

            else -> item(key = "ls_tab_details") {
                ConnectedGroup(label = "Date, Tagline & Maintenance") {
                    StudioSectionCard {
                        StudioSwitchRow("Show Date Strip", "Integrated custom-styled date on lockscreen", config.showDate) { on ->
                            updateConfig { it.copy(showDate = on) }
                        }
                        if (config.showDate) {
                            ChipStrip("Date Position", listOf("Above", "Below", "Editorial Rule"), config.datePosition) { idx ->
                                updateConfig { it.copy(datePosition = idx) }
                            }
                            ChipStrip("Date Format", listOf("Thu, Dec 17", "EDITORIAL", "17.12.2026", "12/17 (Thu)"), config.dateFormat) { idx ->
                                updateConfig { it.copy(dateFormat = idx) }
                            }
                        }
                        OutlinedTextField(
                            value = config.tagline,
                            onValueChange = { txt -> updateConfig { it.copy(tagline = txt.take(48)) } },
                            label = { Text("Signature Tagline (optional)") },
                            placeholder = { Text("e.g. 0NE EDITION · POCO F7") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(4.dp))
                        OutlinedButton(
                            onClick = {
                                haptic(Haptic.CLICK)
                                updateConfig { LockStudioConfig(enabled = it.enabled) }
                                Toast.makeText(context, "Clock settings reset", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Rounded.Refresh, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Reset Clock to Default")
                        }
                    }
                }
            }
        }

        item(key = "ls_bottom_pad") { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun StudioSectionCard(content: @Composable () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            content()
        }
    }
}

@Composable
private fun ChipStrip(
    title: String,
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        ) {
            labels.forEachIndexed { idx, label ->
                FilterChip(
                    selected = idx == selectedIndex,
                    onClick = { onSelect(idx) },
                    label = { Text(label, fontSize = 12.sp) },
                )
            }
        }
    }
}

@Composable
private fun StudioSlider(
    title: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    Column {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
        Slider(value = value.coerceIn(range.start, range.endInclusive), onValueChange = onChange, valueRange = range)
    }
}

@Composable
private fun StudioSwitchRow(
    title: String,
    summary: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(10.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ColorSwatchRow(
    title: String,
    selectedArgb: Int,
    onSelect: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        ) {
            STUDIO_SWATCHES.forEach { argb ->
                val isSelected = argb == selectedArgb
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(
                            width = if (isSelected) 3.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            shape = CircleShape,
                        )
                        .clickable { onSelect(argb) },
                )
            }
        }
    }
}
