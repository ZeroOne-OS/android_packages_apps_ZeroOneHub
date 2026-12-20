/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.NetworkPolicyManager
import android.os.Process
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.zeroone.hub.R
import org.zeroone.hub.ui.HubGlassChip
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.HubSilkHeroCard
import org.zeroone.hub.ui.InfoBannerCard
import org.zeroone.hub.ui.rememberHubSerenePalette
import org.zeroone.support.expressive.Haptic
import org.zeroone.support.expressive.rememberHaptic

private const val POLICY_GHOST = NetworkPolicyManager.POLICY_REJECT_ALL
private const val POLICY_WIFI = NetworkPolicyManager.POLICY_REJECT_WIFI
private const val POLICY_DATA = NetworkPolicyManager.POLICY_REJECT_CELLULAR
private const val POLICY_BG = NetworkPolicyManager.POLICY_REJECT_METERED_BACKGROUND
private const val POLICY_ANY_MASK = POLICY_GHOST or POLICY_WIFI or POLICY_DATA or POLICY_BG

private data class FirewallAppEntry(
    val uid: Int,
    val packageName: String,
    val label: String,
    val icon: ImageBitmap?,
)

private enum class FirewallFilter { ALL, RESTRICTED, GHOST }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NetworkFirewallScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    val serene = rememberHubSerenePalette()

    val npm = remember(context) { NetworkPolicyManager.from(context) }
    var apps by remember { mutableStateOf<List<FirewallAppEntry>?>(null) }
    var policies by remember { mutableStateOf<Map<Int, Int>>(emptyMap()) }
    var searchQuery by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(FirewallFilter.ALL) }
    var refreshTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(context, refreshTick) {
        val (loadedApps, loadedPolicies) = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val resolved = pm.queryIntentActivities(intent, 0)
            val seenUids = HashSet<Int>()
            val out = ArrayList<FirewallAppEntry>(resolved.size)
            val polMap = HashMap<Int, Int>()
            for (ri in resolved) {
                val ai = ri.activityInfo?.applicationInfo ?: continue
                val uid = ai.uid
                val pkg = ai.packageName ?: continue
                if (uid < Process.FIRST_APPLICATION_UID) continue
                if (pkg == context.packageName) continue
                // Only list apps that actually request INTERNET permission
                val hasInternet = pm.checkPermission(Manifest.permission.INTERNET, pkg) ==
                    PackageManager.PERMISSION_GRANTED
                if (!hasInternet) continue
                if (!seenUids.add(uid)) continue
                val label = runCatching { ri.loadLabel(pm).toString() }.getOrDefault(pkg)
                val bmp = runCatching {
                    ri.loadIcon(pm).toBitmap(width = 96, height = 96).asImageBitmap()
                }.getOrNull()
                val pol = runCatching { npm.getUidPolicy(uid) }.getOrDefault(0)
                polMap[uid] = pol
                out.add(FirewallAppEntry(uid, pkg, label, bmp))
            }
            out.sortWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
            out to polMap
        }
        apps = loadedApps
        policies = loadedPolicies
    }

    fun toggleFlag(uid: Int, flag: Int) {
        val current = policies[uid] ?: runCatching { npm.getUidPolicy(uid) }.getOrDefault(0)
        val has = (current and flag) != 0
        val ok = runCatching {
            if (has) npm.removeUidPolicy(uid, flag) else npm.addUidPolicy(uid, flag)
            true
        }.getOrDefault(false)
        if (ok) {
            val updated = runCatching { npm.getUidPolicy(uid) }.getOrDefault(
                if (has) current and flag.inv() else current or flag,
            )
            policies = policies + (uid to updated)
        }
    }

    fun resetAll() {
        val uids = policies.filterValues { (it and POLICY_ANY_MASK) != 0 }.keys
        uids.forEach { uid ->
            runCatching { npm.removeUidPolicy(uid, POLICY_ANY_MASK) }
        }
        refreshTick++
    }

    val restrictedCount = remember(policies) {
        policies.values.count { (it and POLICY_ANY_MASK) != 0 }
    }
    val ghostCount = remember(policies) {
        policies.values.count { (it and POLICY_GHOST) != 0 }
    }

    val filteredApps = remember(apps, policies, searchQuery, filter) {
        val list = apps ?: return@remember emptyList()
        val q = searchQuery.trim().lowercase()
        list.filter { entry ->
            val pol = policies[entry.uid] ?: 0
            val matchFilter = when (filter) {
                FirewallFilter.ALL -> true
                FirewallFilter.RESTRICTED -> (pol and POLICY_ANY_MASK) != 0
                FirewallFilter.GHOST -> (pol and POLICY_GHOST) != 0
            }
            val matchQuery = q.isEmpty() ||
                entry.label.lowercase().contains(q) ||
                entry.packageName.lowercase().contains(q)
            matchFilter && matchQuery
        }
    }

    HubPage(
        title = stringResource(R.string.firewall_title),
        subtitle = stringResource(R.string.firewall_subtitle),
        onBack = onBack,
        bottomContentPadding = 112.dp,
    ) {
        // 1. Hero Card
        item(key = "fw_hero") {
            HubSilkHeroCard(serene = serene) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HubGlassChip(serene = serene) {
                            Icon(
                                imageVector = Icons.Rounded.Security,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = stringResource(R.string.firewall_native_badge),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = serene.heroOnContent,
                            )
                        }
                        if (restrictedCount > 0) {
                            HubGlassChip(serene = serene) {
                                Text(
                                    text = stringResource(R.string.firewall_blocked_chip, restrictedCount),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = serene.heroOnContent,
                                )
                            }
                        }
                    }

                    if (restrictedCount > 0) {
                        Surface(
                            shape = CircleShape,
                            color = colors.primary.copy(alpha = 0.16f),
                            onClick = {
                                haptic(Haptic.CLICK)
                                resetAll()
                            },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = stringResource(R.string.app_rr_reset_all),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.primary,
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.firewall_hero_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = serene.heroOnContent,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = stringResource(R.string.firewall_hero_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = serene.heroOnContent.copy(alpha = 0.72f),
                )
            }
        }

        // 2. Search & Filter Chips
        item(key = "fw_controls") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.app_rr_search_hint)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = null)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FirewallFilterChip(
                        label = stringResource(R.string.app_rr_filter_all),
                        selected = filter == FirewallFilter.ALL,
                        onClick = {
                            haptic(Haptic.CLICK)
                            filter = FirewallFilter.ALL
                        },
                    )
                    FirewallFilterChip(
                        label = stringResource(R.string.firewall_filter_restricted, restrictedCount),
                        selected = filter == FirewallFilter.RESTRICTED,
                        onClick = {
                            haptic(Haptic.CLICK)
                            filter = FirewallFilter.RESTRICTED
                        },
                    )
                    FirewallFilterChip(
                        label = stringResource(R.string.firewall_filter_ghost, ghostCount),
                        selected = filter == FirewallFilter.GHOST,
                        onClick = {
                            haptic(Haptic.CLICK)
                            filter = FirewallFilter.GHOST
                        },
                    )
                }
            }
        }

        // 3. App List
        if (apps == null) {
            item(key = "fw_loading") {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
        } else if (filteredApps.isEmpty()) {
            item(key = "fw_empty") {
                InfoBannerCard(summary = stringResource(R.string.app_rr_empty))
            }
        } else {
            items(filteredApps, key = { it.uid }) { entry ->
                val pol = policies[entry.uid] ?: 0
                FirewallAppRowCard(
                    app = entry,
                    policy = pol,
                    onToggle = { flag ->
                        haptic(Haptic.CLICK)
                        toggleFlag(entry.uid, flag)
                    },
                )
            }
        }
    }
}

@Composable
private fun FirewallFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) colors.primaryContainer else colors.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) colors.primary else colors.outlineVariant.copy(alpha = 0.5f),
        ),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FirewallAppRowCard(
    app: FirewallAppEntry,
    policy: Int,
    onToggle: (Int) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val ghostOn = (policy and POLICY_GHOST) != 0
    val wifiBlocked = (policy and POLICY_WIFI) != 0
    val dataBlocked = (policy and POLICY_DATA) != 0
    val bgBlocked = (policy and POLICY_BG) != 0
    val anyBlocked = ghostOn || wifiBlocked || dataBlocked || bgBlocked

    val statusText = when {
        ghostOn -> stringResource(R.string.firewall_status_ghost)
        anyBlocked -> stringResource(R.string.firewall_status_limited)
        else -> stringResource(R.string.firewall_status_allowed)
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (ghostOn) {
            colors.errorContainer.copy(alpha = 0.35f)
        } else if (anyBlocked) {
            colors.surfaceContainerHigh
        } else {
            colors.surfaceContainerLow
        },
        border = if (ghostOn) {
            BorderStroke(1.dp, colors.error.copy(alpha = 0.55f))
        } else if (anyBlocked) {
            BorderStroke(1.dp, colors.primary.copy(alpha = 0.4f))
        } else {
            null
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (app.icon != null) {
                    Image(
                        bitmap = app.icon,
                        contentDescription = null,
                        modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)),
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.primaryContainer,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Security,
                                contentDescription = null,
                                tint = colors.onPrimaryContainer,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = app.packageName,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = when {
                        ghostOn -> colors.errorContainer
                        anyBlocked -> colors.primaryContainer
                        else -> colors.surfaceContainerHighest
                    },
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            ghostOn -> colors.onErrorContainer
                            anyBlocked -> colors.onPrimaryContainer
                            else -> colors.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FirewallTogglePill(
                    label = stringResource(R.string.firewall_pill_ghost),
                    icon = Icons.Rounded.Block,
                    active = ghostOn,
                    danger = true,
                    onClick = { onToggle(POLICY_GHOST) },
                )
                FirewallTogglePill(
                    label = stringResource(R.string.firewall_pill_wifi),
                    icon = Icons.Rounded.Wifi,
                    active = wifiBlocked || ghostOn,
                    danger = false,
                    enabled = !ghostOn,
                    onClick = { onToggle(POLICY_WIFI) },
                )
                FirewallTogglePill(
                    label = stringResource(R.string.firewall_pill_data),
                    icon = Icons.Rounded.SignalCellularAlt,
                    active = dataBlocked || ghostOn,
                    danger = false,
                    enabled = !ghostOn,
                    onClick = { onToggle(POLICY_DATA) },
                )
                FirewallTogglePill(
                    label = stringResource(R.string.firewall_pill_bg),
                    icon = Icons.Rounded.Security,
                    active = bgBlocked || ghostOn,
                    danger = false,
                    enabled = !ghostOn,
                    onClick = { onToggle(POLICY_BG) },
                )
            }
        }
    }
}

@Composable
private fun FirewallTogglePill(
    label: String,
    icon: ImageVector,
    active: Boolean,
    danger: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val bg = when {
        active && danger -> colors.error
        active -> colors.primary
        else -> colors.surfaceContainerHighest
    }
    val fg = when {
        active && danger -> colors.onError
        active -> colors.onPrimary
        else -> colors.onSurfaceVariant
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bg.copy(alpha = if (enabled) 1f else 0.55f),
        modifier = Modifier.clickable(enabled = enabled, onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = fg,
            )
        }
    }
}
