/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.app.ActivityManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.zeroone.hub.R
import org.zeroone.hub.ui.Haptic
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.rememberHaptic
import org.zeroone.support.expressive.ConnectedGroup
import org.zeroone.support.expressive.CookieIconBadge
import org.zeroone.support.expressive.ExpressiveSwitch
import org.zeroone.support.expressive.ExpressiveTone
import org.zeroone.support.expressive.connectedItemShape
import org.zeroone.support.expressive.rememberTonePair

private data class SpoofEntry(
    val pkg: String,
    val gpu: String,
    val cpu: String,
)

private data class SpoofAppItem(
    val packageName: String,
    val label: String,
)

private data class QuickSpoofCombo(
    val label: String,
    val gpu: String,
    val cpu: String,
)

// Matches exact keys in frameworks/base/.../AdvancedAppSpoofUtils.java
private val GPU_PRESETS = listOf(
    "" to "",
    "adreno840" to "Adreno 840",
    "adreno830" to "Adreno 830",
    "adreno750" to "Adreno 750",
    "adreno740" to "Adreno 740",
    "adreno735" to "Adreno 735",
    "adreno730" to "Adreno 730",
    "adreno720" to "Adreno 720",
    "mali_g925" to "Mali-G925 Immortalis",
    "mali_g920" to "Mali-G920 Immortalis",
    "mali_g720" to "Mali-G720 Immortalis",
    "mali_g715" to "Mali-G715 Immortalis",
    "mali_g615" to "Mali-G615 MC6",
    "mali_g78" to "Mali-G78 MP24",
    "maleoon930" to "Maleoon 930",
    "maleoon920" to "Maleoon 920",
    "maleoon910" to "Maleoon 910",
    "xclipse940" to "Samsung Xclipse 940",
    "xclipse920" to "Samsung Xclipse 920",
    "apple_a18pro" to "Apple A18 Pro GPU",
    "apple_a17pro" to "Apple A17 Pro GPU",
)

private val CPU_PRESETS = listOf(
    "" to "",
    "sd8elitegen5" to "Snapdragon 8 Elite Gen 5",
    "sd8elite" to "Snapdragon 8 Elite",
    "sd8gen3" to "Snapdragon 8 Gen 3",
    "sd8gen2" to "Snapdragon 8 Gen 2",
    "dimensity9400plus" to "Dimensity 9400+",
    "dimensity9400" to "Dimensity 9400",
    "dimensity8350" to "Dimensity 8350",
    "kirin9030pro" to "Kirin 9030 Pro",
    "kirin9030s" to "Kirin 9030S",
    "kirin9020" to "Kirin 9020",
    "kirin9020a" to "Kirin 9020A",
    "kirin9000s" to "Kirin 9000S",
    "kirin9000" to "Kirin 9000",
    "xuanjie_o3" to "Xiaomi Xring O3",
    "xuanjie_o1" to "Xiaomi Xring O1",
)

private val QUICK_COMBOS = listOf(
    QuickSpoofCombo("SD 8 Elite Gen 5", "adreno840", "sd8elitegen5"),
    QuickSpoofCombo("SD 8 Elite", "adreno830", "sd8elite"),
    QuickSpoofCombo("SD 8 Gen 3", "adreno750", "sd8gen3"),
    QuickSpoofCombo("Dimensity 9400+", "mali_g925", "dimensity9400plus"),
    QuickSpoofCombo("Apple A18 Pro GPU", "apple_a18pro", "sd8elite"),
    QuickSpoofCombo("Kirin 9030 Pro", "maleoon930", "kirin9030pro"),
    QuickSpoofCombo("Xiaomi Xring O3", "mali_g925", "xuanjie_o3"),
)

private fun parseSpoofConfig(raw: String?): List<SpoofEntry> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val pkg = obj.optString("pkg", "").trim()
                if (pkg.isEmpty()) continue
                add(
                    SpoofEntry(
                        pkg = pkg,
                        gpu = obj.optString("gpu", ""),
                        cpu = obj.optString("cpu", ""),
                    ),
                )
            }
        }
    }.getOrDefault(emptyList())
}

private fun serializeSpoofConfig(entries: List<SpoofEntry>): String {
    val arr = JSONArray()
    entries.forEach { e ->
        if (e.pkg.isNotBlank() && (e.gpu.isNotBlank() || e.cpu.isNotBlank())) {
            val obj = JSONObject()
            obj.put("pkg", e.pkg)
            if (e.gpu.isNotBlank()) obj.put("gpu", e.gpu)
            if (e.cpu.isNotBlank()) obj.put("cpu", e.cpu)
            arr.put(obj)
        }
    }
    return arr.toString()
}

private fun loadSpoofableApps(context: Context): List<SpoofAppItem> {
    val pm = context.packageManager
    return runCatching {
        pm.getInstalledApplications(PackageManager.GET_META_DATA)
            .filter { info ->
                (info.flags and ApplicationInfo.FLAG_SYSTEM) == 0 ||
                    pm.getLaunchIntentForPackage(info.packageName) != null
            }
            .map { info ->
                SpoofAppItem(
                    packageName = info.packageName,
                    label = pm.getApplicationLabel(info).toString().ifBlank { info.packageName },
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase(Locale.ROOT) }
    }.getOrDefault(emptyList())
}

@Composable
fun AppSpoofScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme

    var enabled by remember {
        mutableStateOf(
            runCatching { Settings.Secure.getInt(cr, Settings.Secure.ADVANCED_APP_SPOOF_ENABLED, 0) != 0 }
                .getOrDefault(false),
        )
    }
    var entries by remember {
        mutableStateOf(
            parseSpoofConfig(
                runCatching { Settings.Secure.getString(cr, Settings.Secure.ADVANCED_APP_SPOOF_CONFIG) }.getOrNull(),
            ),
        )
    }
    var apps by remember { mutableStateOf<List<SpoofAppItem>>(emptyList()) }
    var pickingApp by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<SpoofEntry?>(null) }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) { loadSpoofableApps(context) }
    }
    val labelByPkg = remember(apps) { apps.associate { it.packageName to it.label } }
    val gpuLabelByKey = remember { GPU_PRESETS.toMap() }
    val cpuLabelByKey = remember { CPU_PRESETS.toMap() }

    fun saveEntries(next: List<SpoofEntry>, restartPkg: String? = null) {
        entries = next
        runCatching {
            Settings.Secure.putString(cr, Settings.Secure.ADVANCED_APP_SPOOF_CONFIG, serializeSpoofConfig(next))
        }
        if (restartPkg != null) {
            runCatching {
                context.getSystemService(ActivityManager::class.java)?.forceStopPackage(restartPkg)
            }
        }
    }

    HubPage(
        title = stringResource(R.string.app_spoof_title),
        subtitle = stringResource(R.string.app_spoof_subtitle),
        onBack = onBack,
    ) {
        // 1. Master Toggle Card
        item(key = "spoof_master") {
            val tone = rememberTonePair(ExpressiveTone.MINT)
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = tone.container,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    CookieIconBadge(
                        icon = Icons.Rounded.Memory,
                        containerColor = tone.badge,
                        iconTint = tone.onBadge,
                        lobes = 9,
                        size = 46.dp,
                        iconSize = 22.dp,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.app_spoof_enable_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = tone.onContainer,
                        )
                        Text(
                            text = stringResource(R.string.app_spoof_enable_summary, entries.size),
                            style = MaterialTheme.typography.bodySmall,
                            color = tone.supporting,
                        )
                    }
                    ExpressiveSwitch(
                        checked = enabled,
                        onCheckedChange = { v ->
                            haptic(if (v) Haptic.TOGGLE_ON else Haptic.TOGGLE_OFF)
                            enabled = v
                            runCatching {
                                Settings.Secure.putInt(
                                    cr,
                                    Settings.Secure.ADVANCED_APP_SPOOF_ENABLED,
                                    if (v) 1 else 0,
                                )
                            }
                        },
                    )
                }
            }
        }

        // 2. Add App Button
        item(key = "spoof_add") {
            Button(
                enabled = enabled,
                onClick = {
                    haptic(Haptic.CLICK)
                    pickingApp = true
                },
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.app_spoof_add_app))
            }
        }

        // 3. Configured Per-App Spoof Profiles
        item(key = "spoof_list") {
            ConnectedGroup(label = stringResource(R.string.app_spoof_section_apps)) {
                if (entries.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = colors.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.5f),
                    ) {
                        Text(
                            text = stringResource(R.string.app_spoof_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(20.dp),
                        )
                    }
                } else {
                    entries.forEachIndexed { index, entry ->
                        val gpuText = gpuLabelByKey[entry.gpu]?.takeIf { entry.gpu.isNotBlank() }
                        val cpuText = cpuLabelByKey[entry.cpu]?.takeIf { entry.cpu.isNotBlank() }
                        val summary = listOfNotNull(
                            cpuText?.let { "CPU: $it" },
                            gpuText?.let { "GPU: $it" },
                        ).joinToString(" · ")
                        Surface(
                            onClick = {
                                if (!enabled) return@Surface
                                haptic(Haptic.CLICK)
                                editingEntry = entry
                            },
                            shape = connectedItemShape(index, entries.size),
                            color = colors.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.5f),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 68.dp)
                                    .padding(start = 18.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = labelByPkg[entry.pkg] ?: entry.pkg,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = summary.ifBlank { entry.pkg },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.primary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                IconButton(
                                    enabled = enabled,
                                    onClick = {
                                        haptic(Haptic.CLICK)
                                        editingEntry = entry
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = null,
                                        tint = colors.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                IconButton(
                                    enabled = enabled,
                                    onClick = {
                                        haptic(Haptic.CLICK)
                                        saveEntries(entries.filterNot { it.pkg == entry.pkg }, entry.pkg)
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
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
        }
    }

    if (pickingApp) {
        SingleAppPickerDialog(
            apps = apps,
            onPick = { app ->
                pickingApp = false
                val existing = entries.firstOrNull { it.pkg == app.packageName }
                editingEntry = existing ?: SpoofEntry(
                    pkg = app.packageName,
                    gpu = "adreno840",
                    cpu = "sd8elitegen5",
                )
            },
            onDismiss = { pickingApp = false },
        )
    }

    val editing = editingEntry
    if (editing != null) {
        EditSpoofEntryDialog(
            appLabel = labelByPkg[editing.pkg] ?: editing.pkg,
            initial = editing,
            onSave = { updated ->
                editingEntry = null
                val next = entries.filterNot { it.pkg == updated.pkg } + updated
                saveEntries(next, updated.pkg)
                Toast.makeText(
                    context,
                    context.getString(R.string.app_spoof_saved_toast, labelByPkg[updated.pkg] ?: updated.pkg),
                    Toast.LENGTH_SHORT,
                ).show()
            },
            onDismiss = { editingEntry = null },
        )
    }
}

@Composable
private fun SingleAppPickerDialog(
    apps: List<SpoofAppItem>,
    onPick: (SpoofAppItem) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var query by remember { mutableStateOf("") }
    val filtered = remember(apps, query) {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) apps
        else apps.filter { it.label.lowercase(Locale.ROOT).contains(q) || it.packageName.lowercase(Locale.ROOT).contains(q) }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = colors.surfaceContainerHigh,
        title = { Text(stringResource(R.string.app_spoof_add_app), fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(R.string.exclusions_search)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                    items(filtered, key = { it.packageName }) { app ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPick(app) }
                                .padding(horizontal = 6.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = app.packageName,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.app_spoof_cancel))
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditSpoofEntryDialog(
    appLabel: String,
    initial: SpoofEntry,
    onSave: (SpoofEntry) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val haptic = rememberHaptic()
    var gpu by remember(initial) { mutableStateOf(initial.gpu) }
    var cpu by remember(initial) { mutableStateOf(initial.cpu) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = colors.surfaceContainerHigh,
        title = {
            Column {
                Text(appLabel, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    initial.pkg,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Quick 1-tap Gaming Combos
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.app_spoof_quick_combos),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.primary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        QUICK_COMBOS.forEach { combo ->
                            val selected = gpu == combo.gpu && cpu == combo.cpu
                            Surface(
                                onClick = {
                                    haptic(Haptic.CLICK)
                                    gpu = combo.gpu
                                    cpu = combo.cpu
                                },
                                shape = CircleShape,
                                color = if (selected) colors.primary else colors.surfaceContainerHighest,
                            ) {
                                Text(
                                    text = combo.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                )
                            }
                        }
                    }
                }

                // CPU / SoC Preset
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.app_spoof_cpu_section),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.primary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        CPU_PRESETS.forEach { (key, label) ->
                            val selected = cpu == key
                            Surface(
                                onClick = {
                                    haptic(Haptic.CLICK)
                                    cpu = key
                                },
                                shape = CircleShape,
                                color = if (selected) colors.secondaryContainer else colors.surfaceContainerHighest,
                            ) {
                                Text(
                                    text = if (key.isEmpty()) stringResource(R.string.spoof_native) else label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }

                // GPU Preset
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.app_spoof_gpu_section),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.primary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        GPU_PRESETS.forEach { (key, label) ->
                            val selected = gpu == key
                            Surface(
                                onClick = {
                                    haptic(Haptic.CLICK)
                                    gpu = key
                                },
                                shape = CircleShape,
                                color = if (selected) colors.tertiaryContainer else colors.surfaceContainerHighest,
                            ) {
                                Text(
                                    text = if (key.isEmpty()) stringResource(R.string.spoof_native) else label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) colors.onTertiaryContainer else colors.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.app_spoof_cancel))
            }
        },
        confirmButton = {
            TextButton(
                enabled = gpu.isNotBlank() || cpu.isNotBlank(),
                onClick = { onSave(initial.copy(gpu = gpu, cpu = cpu)) },
            ) {
                Text(stringResource(R.string.app_spoof_save))
            }
        },
    )
}
