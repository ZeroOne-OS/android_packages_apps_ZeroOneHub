/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.content.ContentResolver
import android.content.Intent
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.zeroone.hub.R
import org.zeroone.hub.ui.HubGlassChip
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.HubSereneSectionCard
import org.zeroone.hub.ui.HubSilkHeroCard
import org.zeroone.hub.ui.InfoBannerCard
import org.zeroone.hub.ui.rememberHubSerenePalette
import org.zeroone.support.expressive.ExpressiveSwitch
import org.zeroone.support.expressive.Haptic
import org.zeroone.support.expressive.rememberHaptic

internal const val KEY_NOTIF_COOLDOWN_SEC = "zeroone_notif_cooldown_sec"
internal const val KEY_NOTIF_MUTE_KEYWORDS = "zeroone_notif_mute_keywords"
internal const val KEY_NOTIF_COOLDOWN_EXEMPT = "zeroone_notif_cooldown_exempt"

private val COOLDOWN_OPTIONS = listOf(
    0 to R.string.state_off,
    5 to R.string.nfilter_cd_5s,
    15 to R.string.nfilter_cd_15s,
    30 to R.string.nfilter_cd_30s,
    60 to R.string.nfilter_cd_60s,
)

private val STARTER_PROMO_KEYWORDS = listOf(
    "promo", "flash sale", "voucher", "diskon", "cashback", "gratis ongkir",
)

private data class NotifExemptAppEntry(
    val packageName: String,
    val label: String,
    val icon: ImageBitmap?,
)

private fun readKeywords(cr: ContentResolver): List<String> {
    val raw = runCatching { Settings.System.getString(cr, KEY_NOTIF_MUTE_KEYWORDS) }.getOrNull().orEmpty()
    if (raw.isBlank()) return emptyList()
    return raw.split("|").map { it.trim().lowercase(Locale.ROOT) }.filter { it.length >= 2 }.distinct()
}

private fun writeKeywords(cr: ContentResolver, list: List<String>) {
    val clean = list.map { it.trim().lowercase(Locale.ROOT).replace("|", "") }
        .filter { it.length >= 2 }.distinct()
    runCatching { Settings.System.putString(cr, KEY_NOTIF_MUTE_KEYWORDS, clean.joinToString("|")) }
}

private fun readExemptPkgs(cr: ContentResolver): Set<String> {
    val raw = runCatching { Settings.System.getString(cr, KEY_NOTIF_COOLDOWN_EXEMPT) }.getOrNull().orEmpty()
    if (raw.isBlank()) return emptySet()
    return raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
}

private fun writeExemptPkgs(cr: ContentResolver, set: Set<String>) {
    runCatching { Settings.System.putString(cr, KEY_NOTIF_COOLDOWN_EXEMPT, set.sorted().joinToString(",")) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotificationFilterScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    val serene = rememberHubSerenePalette()

    var cooldownSec by remember {
        mutableIntStateOf(
            runCatching { Settings.System.getInt(cr, KEY_NOTIF_COOLDOWN_SEC, 0) }.getOrDefault(0),
        )
    }
    var keywords by remember { mutableStateOf(readKeywords(cr)) }
    var keywordInput by remember { mutableStateOf("") }
    var exemptPkgs by remember { mutableStateOf(readExemptPkgs(cr)) }
    var apps by remember { mutableStateOf<List<NotifExemptAppEntry>>(emptyList()) }
    var searchQuery by remember { mutableStateOf("") }

    DisposableEffect(cr) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                cooldownSec = runCatching {
                    Settings.System.getInt(cr, KEY_NOTIF_COOLDOWN_SEC, 0)
                }.getOrDefault(0)
                keywords = readKeywords(cr)
                exemptPkgs = readExemptPkgs(cr)
            }
        }
        runCatching {
            cr.registerContentObserver(Settings.System.getUriFor(KEY_NOTIF_COOLDOWN_SEC), false, observer)
            cr.registerContentObserver(Settings.System.getUriFor(KEY_NOTIF_MUTE_KEYWORDS), false, observer)
            cr.registerContentObserver(Settings.System.getUriFor(KEY_NOTIF_COOLDOWN_EXEMPT), false, observer)
        }
        onDispose { cr.unregisterContentObserver(observer) }
    }

    LaunchedEffect(context) {
        apps = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val resolved = pm.queryIntentActivities(intent, 0)
            val seen = HashSet<String>()
            val out = ArrayList<NotifExemptAppEntry>(resolved.size)
            for (ri in resolved) {
                val pkg = ri.activityInfo?.packageName ?: continue
                if (!seen.add(pkg)) continue
                val label = runCatching { ri.loadLabel(pm).toString() }.getOrDefault(pkg)
                val bmp = runCatching {
                    ri.loadIcon(pm).toBitmap(width = 96, height = 96).asImageBitmap()
                }.getOrNull()
                out.add(NotifExemptAppEntry(pkg, label, bmp))
            }
            out.sortWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
            out
        }
    }

    val filteredApps = remember(apps, searchQuery, exemptPkgs) {
        val q = searchQuery.trim().lowercase()
        val list = if (q.isEmpty()) {
            // Show exempt apps first so they're easy to see
            apps.sortedByDescending { it.packageName in exemptPkgs }
        } else {
            apps.filter { it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q) }
        }
        list.take(40)
    }

    val activeCdRes = COOLDOWN_OPTIONS.firstOrNull { it.first == cooldownSec }?.second ?: R.string.state_off

    HubPage(
        title = stringResource(R.string.nfilter_title),
        subtitle = stringResource(R.string.nfilter_subtitle),
        onBack = onBack,
        bottomContentPadding = 112.dp,
    ) {
        // 1. Hero
        item(key = "nf_hero") {
            HubSilkHeroCard(serene = serene) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HubGlassChip(serene = serene) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "${stringResource(R.string.nfilter_cd_short)}: ${stringResource(activeCdRes)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = serene.heroOnContent,
                        )
                    }
                    HubGlassChip(serene = serene) {
                        Text(
                            text = stringResource(R.string.nfilter_kw_chip, keywords.size),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = serene.heroOnContent,
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.nfilter_hero_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = serene.heroOnContent,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = stringResource(R.string.nfilter_hero_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = serene.heroOnContent.copy(alpha = 0.72f),
                )
            }
        }

        // 2. Cooldown Window Card
        item(key = "nf_cooldown") {
            HubSereneSectionCard(
                title = stringResource(R.string.nfilter_cd_title),
                icon = Icons.Rounded.Timer,
                serene = serene,
            ) {
                Text(
                    text = stringResource(R.string.nfilter_cd_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    COOLDOWN_OPTIONS.forEach { (sec, res) ->
                        val selected = cooldownSec == sec
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) colors.primary else colors.surfaceContainerHighest,
                            modifier = Modifier.clickable {
                                haptic(Haptic.CLICK)
                                cooldownSec = sec
                                runCatching { Settings.System.putInt(cr, KEY_NOTIF_COOLDOWN_SEC, sec) }
                            },
                        ) {
                            Text(
                                text = stringResource(res),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }
        }

        // 3. Promo Keyword Mute Card
        item(key = "nf_keywords") {
            HubSereneSectionCard(
                title = stringResource(R.string.nfilter_kw_title),
                icon = Icons.Rounded.NotificationsOff,
                serene = serene,
            ) {
                Text(
                    text = stringResource(R.string.nfilter_kw_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = keywordInput,
                        onValueChange = { keywordInput = it },
                        placeholder = { Text(stringResource(R.string.nfilter_kw_hint)) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f),
                    )
                    FilledTonalButton(
                        onClick = {
                            val token = keywordInput.trim().lowercase(Locale.ROOT).replace("|", "")
                            if (token.length >= 2) {
                                haptic(Haptic.CLICK)
                                val next = (keywords + token).distinct()
                                keywords = next
                                writeKeywords(cr, next)
                                keywordInput = ""
                            }
                        },
                        enabled = keywordInput.trim().length >= 2,
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Quick Starter Pack button
                val missingStarters = STARTER_PROMO_KEYWORDS.filter { it !in keywords }
                if (missingStarters.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.secondaryContainer,
                        onClick = {
                            haptic(Haptic.CLICK)
                            val next = (keywords + STARTER_PROMO_KEYWORDS).distinct()
                            keywords = next
                            writeKeywords(cr, next)
                        },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = colors.onSecondaryContainer,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = stringResource(R.string.nfilter_kw_starter),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSecondaryContainer,
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                if (keywords.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        keywords.forEach { kw ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = colors.primaryContainer,
                                onClick = {
                                    haptic(Haptic.CLICK)
                                    val next = keywords - kw
                                    keywords = next
                                    writeKeywords(cr, next)
                                },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = kw,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.onPrimaryContainer,
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = null,
                                        tint = colors.onPrimaryContainer,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Safety note
        item(key = "nf_safety") {
            InfoBannerCard(summary = stringResource(R.string.nfilter_safety_note))
        }

        // 5. Cooldown-Exempt Apps (shown when cooldown is enabled)
        if (cooldownSec > 0) {
            item(key = "nf_exempt_header") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.nfilter_exempt_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.nfilter_exempt_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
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
                }
            }

            items(filteredApps, key = { it.packageName }) { app ->
                val isExempt = app.packageName in exemptPkgs
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isExempt) colors.surfaceContainerHigh else colors.surfaceContainerLow,
                    border = if (isExempt) BorderStroke(1.dp, colors.primary.copy(alpha = 0.4f)) else null,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (app.icon != null) {
                            Image(
                                bitmap = app.icon,
                                contentDescription = null,
                                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)),
                            )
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
                        ExpressiveSwitch(
                            checked = isExempt,
                            onCheckedChange = { on ->
                                haptic(if (on) Haptic.TOGGLE_ON else Haptic.TOGGLE_OFF)
                                val next = if (on) exemptPkgs + app.packageName else exemptPkgs - app.packageName
                                exemptPkgs = next
                                writeExemptPkgs(cr, next)
                            },
                        )
                    }
                }
            }
        }
    }
}
