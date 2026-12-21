/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NetworkCell
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SensorsOff
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.zeroone.hub.R
import org.zeroone.hub.data.HubSearch
import org.zeroone.support.expressive.ConnectedGroup
import org.zeroone.support.expressive.ConnectedNavRow
import org.zeroone.support.expressive.ExpressiveTone

/**
 * Search across the Hub: opened from the search button on the home screen. Results are grouped
 * by where they are; tapping one opens its page (and scrolls to the setting on feature pages).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(onOpen: (route: String, focus: String?) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = remember { FocusRequester() }
    var query by rememberSaveable { mutableStateOf("") }
    val index by produceState<List<HubSearch.Entry>?>(null, context) {
        value = withContext(Dispatchers.Default) { HubSearch.build(context) }
    }
    val results = remember(index, query) { index?.let { HubSearch.search(it, query) }.orEmpty() }
    val background = MaterialTheme.colorScheme.surfaceContainer

    // Keyboard up on open, but not again when coming back to earlier results
    LaunchedEffect(Unit) { if (query.isEmpty()) runCatching { focus.requestFocus() } }

    Scaffold(
        containerColor = background,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.navigate_up))
                    }
                },
                title = {
                    SearchField(
                        value = query,
                        onValueChange = { query = it },
                        onSearch = { keyboard?.hide() },
                        modifier = Modifier.focusRequester(focus).padding(end = 12.dp),
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = background, scrolledContainerColor = background),
            )
        },
    ) { padding ->
        when {
            query.isBlank() -> SearchMessage(Icons.Rounded.Search, stringResource(R.string.search_empty_hint), padding)
            index != null && results.isEmpty() ->
                SearchMessage(Icons.Rounded.SearchOff, stringResource(R.string.search_no_results, query.trim()), padding)
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize().imePadding(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = padding.calculateTopPadding() + 2.dp,
                    bottom = padding.calculateBottomPadding() + 28.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Pages first, then settings grouped by where they are (in order of best match)
                val pages = results.filter { it.path.isEmpty() }
                val groups = results.filter { it.path.isNotEmpty() }.groupBy { it.path }
                if (pages.isNotEmpty()) {
                    item(key = "pages") {
                        ResultGroup(stringResource(R.string.search_pages), pages, onOpen = { e ->
                            keyboard?.hide()
                            onOpen(e.route, e.focus)
                        })
                    }
                }
                groups.forEach { (path, entries) ->
                    item(key = "group-$path") {
                        ResultGroup(path, entries, onOpen = { e ->
                            keyboard?.hide()
                            onOpen(e.route, e.focus)
                        })
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth().height(48.dp),
        shape = MaterialTheme.shapes.extraLarge,
        color = colors.surfaceContainerHighest,
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) {
                    Text(
                        text = stringResource(R.string.search_hint),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
                    cursorBrush = SolidColor(colors.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (value.isNotEmpty()) {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.search_clear))
                }
            } else {
                Spacer(Modifier.width(12.dp))
            }
        }
    }
}

@Composable
private fun ResultGroup(label: String, entries: List<HubSearch.Entry>, onOpen: (HubSearch.Entry) -> Unit) {
    ConnectedGroup(label = label) {
        entries.forEachIndexed { i, e ->
            ConnectedNavRow(
                title = e.title,
                summary = e.summary,
                icon = searchIcon(e.icon),
                tone = TONES[(e.route.hashCode() and Int.MAX_VALUE) % TONES.size],
                index = i,
                count = entries.size,
                onClick = { onOpen(e) },
            )
        }
    }
}

@Composable
private fun SearchMessage(icon: ImageVector, text: String, padding: PaddingValues) {
    Box(
        modifier = Modifier.fillMaxSize().padding(padding).imePadding().padding(horizontal = 32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(40.dp))
            Spacer(Modifier.height(12.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private val TONES = listOf(
    ExpressiveTone.PRIMARY, ExpressiveTone.CORAL, ExpressiveTone.MINT,
    ExpressiveTone.TERTIARY, ExpressiveTone.AMBER, ExpressiveTone.TEAL,
)

/** The icons of the hand-built screens; feature pages use their own (featureIcon). */
private fun searchIcon(name: String): ImageVector = when (name) {
    "Dashboard" -> Icons.Rounded.Dashboard
    "Animation" -> Icons.Rounded.Animation
    "VerifiedUser" -> Icons.Rounded.VerifiedUser
    "VolumeUp" -> Icons.Rounded.VolumeUp
    "FontDownload" -> Icons.Rounded.FontDownload
    "Style" -> Icons.Rounded.Style
    "Speed" -> Icons.Rounded.Speed
    "Album" -> Icons.Rounded.Album
    "RestartAlt" -> Icons.Rounded.RestartAlt
    "Memory" -> Icons.Rounded.Memory
    "ContentCopy" -> Icons.Rounded.ContentCopy
    "PlayCircle" -> Icons.Rounded.PlayCircle
    "BrightnessAuto" -> Icons.Rounded.BrightnessAuto
    "Vibration" -> Icons.Rounded.Vibration
    "ViewCarousel" -> Icons.Rounded.ViewCarousel
    "Backup" -> Icons.Rounded.Backup
    "Palette" -> Icons.Rounded.Palette
    "ScreenRotation" -> Icons.Rounded.ScreenRotation
    "NotificationsOff" -> Icons.Rounded.NotificationsOff
    "TouchApp" -> Icons.Rounded.TouchApp
    "Security" -> Icons.Rounded.Security
    "BatteryChargingFull" -> Icons.Rounded.BatteryChargingFull
    "Bedtime" -> Icons.Rounded.Bedtime
    "NetworkCell" -> Icons.Rounded.NetworkCell
    "WifiTethering" -> Icons.Rounded.WifiTethering
    "PowerSettingsNew" -> Icons.Rounded.PowerSettingsNew
    "AcUnit" -> Icons.Rounded.AcUnit
    "AspectRatio" -> Icons.Rounded.AspectRatio
    "SensorsOff" -> Icons.Rounded.SensorsOff
    "ContentPaste" -> Icons.Rounded.ContentPaste
    "Radar" -> Icons.Rounded.Radar
    "NightlightRound" -> Icons.Rounded.NightlightRound
    "GraphicEq" -> Icons.Rounded.GraphicEq
    "Gesture" -> Icons.Rounded.Gesture
    "HealthAndSafety" -> Icons.Rounded.HealthAndSafety
    "Info" -> Icons.Rounded.Info
    else -> featureIcon(name)
}
