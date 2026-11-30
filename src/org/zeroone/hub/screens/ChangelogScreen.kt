/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.zeroone.hub.R
import org.zeroone.hub.data.HubSettings
import org.zeroone.hub.data.Integrity
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.InfoBannerCard
import org.zeroone.hub.ui.Pill
import org.zeroone.hub.ui.SettingsCard

/** One build in the changelog: its date heading, and its lines grouped under their ### labels. */
private data class Release(val title: String, val groups: List<Pair<String?, List<String>>>)

/**
 * The changelog the OTA repository keeps for this device (changelog/<device>.md): "## " starts a
 * build, "### " a group, "- " a line. Anything else is ignored.
 */
private fun parse(text: String): List<Release> {
    val releases = mutableListOf<Release>()
    var title: String? = null
    var groups = mutableListOf<Pair<String?, MutableList<String>>>()
    fun flush() {
        title?.let { t -> releases += Release(t, groups.filter { it.second.isNotEmpty() }.map { it.first to it.second.toList() }) }
    }
    text.lineSequence().forEach { raw ->
        val line = raw.trimEnd()
        when {
            line.startsWith("## ") -> {
                flush()
                title = line.removePrefix("## ").trim()
                groups = mutableListOf(null to mutableListOf())
            }
            line.startsWith("### ") && title != null -> groups += line.removePrefix("### ").trim() to mutableListOf()
            (line.startsWith("- ") || line.startsWith("* ")) && title != null -> groups.last().second += line.drop(2).trim()
        }
    }
    flush()
    return releases
}

@Composable
fun ChangelogScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    // null while loading; empty when it could not be read
    val releases by produceState<List<Release>?>(null, tick) {
        value = null
        val url = context.getString(R.string.changelog_url).replace("{device}", HubSettings.device())
        value = withContext(Dispatchers.IO) { Integrity.httpGetPublic(url)?.let(::parse) }.orEmpty()
    }
    val installedDate = remember { HubSettings.buildDate() }

    HubPage(title = stringResource(R.string.changelog_title), onBack = onBack) {
        val list = releases
        when {
            list == null -> item {
                Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            list.isEmpty() -> item {
                InfoBannerCard(stringResource(R.string.changelog_failed))
                TextButton(onClick = { tick++ }) { Text(stringResource(R.string.changelog_retry)) }
            }
            else -> list.forEach { release ->
                item {
                    SettingsCard(
                        title = release.title,
                        icon = Icons.Rounded.NewReleases,
                        trailing = if (installedDate != null && release.title == installedDate) {
                            { Pill(stringResource(R.string.changelog_installed)) }
                        } else {
                            null
                        },
                    ) {
                        release.groups.forEach { (group, lines) ->
                            if (group != null) {
                                Text(
                                    group,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                                )
                            }
                            lines.forEach { ChangeLine(it) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChangeLine(text: String) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp), verticalAlignment = Alignment.Top) {
        Surface(
            modifier = Modifier.padding(top = 8.dp).size(6.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
        ) {}
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}
