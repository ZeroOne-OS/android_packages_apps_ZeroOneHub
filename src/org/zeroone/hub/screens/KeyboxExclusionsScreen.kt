/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.zeroone.hub.R
import org.zeroone.hub.data.Integrity
import org.zeroone.hub.ui.GroupTitle
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.InfoBannerCard
import org.zeroone.hub.ui.SettingsCard
import org.zeroone.hub.ui.rememberHaptic
import org.zeroone.hub.ui.Haptic
import org.zeroone.hub.ui.squishable
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow

private class AppEntry(
    val pkg: String,
    val label: String,
    val system: Boolean,
    val icon: ImageBitmap?,
)

private fun Drawable.toImage(): ImageBitmap? =
    runCatching { toBitmap(96, 96).asImageBitmap() }.getOrNull()

/**
 * Apps left on the device's own attestation: the integrated keybox does not sign their keys
 * (AttestationService.shouldUseKeybox, Settings.Secure keybox_excluded_packages).
 */
@Composable
fun KeyboxExclusionsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val cr = context.contentResolver
    var excluded by remember { mutableStateOf(Integrity.excludedPackages(cr).toSet()) }
    var query by remember { mutableStateOf("") }
    var showSystem by remember { mutableStateOf(false) }

    val apps by produceState<List<AppEntry>?>(null) {
        value = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0))
                .map { info ->
                    AppEntry(
                        pkg = info.packageName,
                        label = info.loadLabel(pm).toString(),
                        system = info.flags and ApplicationInfo.FLAG_SYSTEM != 0 &&
                            info.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP == 0,
                        icon = info.loadIcon(pm)?.toImage(),
                    )
                }
                .sortedWith(compareBy({ it.label.lowercase() }, { it.pkg }))
        }
    }

    fun toggle(pkg: String, on: Boolean) {
        val next = if (on) excluded + pkg else excluded - pkg
        if (Integrity.setExcludedPackages(cr, next)) excluded = next
    }

    HubPage(title = stringResource(R.string.exclusions_title), onBack = onBack) {
        item { InfoBannerCard(stringResource(R.string.exclusions_hint)) }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                placeholder = { Text(stringResource(R.string.exclusions_search)) },
                shape = RoundedCornerShape(28.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceBright,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceBright,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                ),
            )
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilterChip(
                    selected = showSystem,
                    onClick = { showSystem = !showSystem },
                    label = { Text(stringResource(R.string.exclusions_show_system)) },
                )
                Spacer(Modifier.weight(1f))
                TextButton(onClick = {
                    if (Integrity.resetExcludedPackages(cr)) excluded = Integrity.excludedPackages(cr).toSet()
                }) { Text(stringResource(R.string.exclusions_reset)) }
            }
        }

        val list = apps
        if (list == null) {
            item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            return@HubPage
        }

        val q = query.trim().lowercase()
        val visible = list.filter { app ->
            (showSystem || !app.system || app.pkg in excluded) &&
                (q.isEmpty() || app.label.lowercase().contains(q) || app.pkg.lowercase().contains(q))
        }
        // Excluded first, so the list shows what is set at a glance
        val (on, off) = visible.partition { it.pkg in excluded }
        val missing = excluded.filter { pkg -> list.none { it.pkg == pkg } }
            .filter { q.isEmpty() || it.lowercase().contains(q) }

        if (on.isNotEmpty() || missing.isNotEmpty()) {
            item { GroupTitle(stringResource(R.string.exclusions_group_on, on.size + missing.size)) }
            item {
                SettingsCard(title = null) {
                    on.forEach { app -> AppRow(app.label, app.pkg, app.icon, true) { toggle(app.pkg, it) } }
                    missing.forEach { pkg ->
                        AppRow(stringResource(R.string.exclusions_not_installed), pkg, null, true) { toggle(pkg, it) }
                    }
                }
            }
        }
        if (off.isNotEmpty()) {
            item { GroupTitle(stringResource(R.string.exclusions_group_off)) }
            item {
                SettingsCard(title = null) {
                    off.forEach { app -> AppRow(app.label, app.pkg, app.icon, false) { toggle(app.pkg, it) } }
                }
            }
        }
    }
}

@Composable
private fun AppRow(label: String, pkg: String, icon: ImageBitmap?, checked: Boolean, onChange: (Boolean) -> Unit) {
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    val container by animateColorAsState(
        if (checked) colors.primaryContainer.copy(alpha = 0.55f) else colors.surfaceContainerHigh.copy(alpha = 0.7f),
        label = "app",
    )
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .squishable(true, 0.98f)
            .clip(MaterialTheme.shapes.large)
            .toggleable(value = checked, role = Role.Checkbox) {
                haptic(if (it) Haptic.TOGGLE_ON else Haptic.TOGGLE_OFF)
                onChange(it)
            },
        shape = MaterialTheme.shapes.large,
        color = container,
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(CircleShape), contentAlignment = Alignment.Center) {
                if (icon != null) Image(icon, contentDescription = null, modifier = Modifier.size(40.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(pkg, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Checkbox(checked = checked, onCheckedChange = null)
        }
    }
}
