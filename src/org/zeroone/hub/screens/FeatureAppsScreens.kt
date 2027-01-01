/*
 * SPDX-FileCopyrightText: 2027 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.zeroone.hub.R
import org.zeroone.hub.data.readSysInt
import org.zeroone.hub.data.readSysString
import org.zeroone.hub.data.writeSysInt
import org.zeroone.hub.data.writeSysString
import org.zeroone.hub.ui.HubChoiceRow
import org.zeroone.hub.ui.HubGroup
import org.zeroone.hub.ui.HubNoteRow
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.HubSliderRow
import org.zeroone.hub.ui.HubToggleRow
import org.zeroone.hub.ui.HubValueRow

internal const val KEY_SEPARATE_SOUND = "separate_app_sound_enabled"
private const val KEY_SEPARATE_SOUND_APPS = "separate_app_sound_apps"

internal const val KEY_FINGERPRINT_APPS = "fingerprint_apps_enabled"
private const val KEY_FINGERPRINT_APPS_LIST = "fingerprint_apps"
private const val KEY_FINGERPRINT_APPS_HOLD = "fingerprint_apps_hold_time"
private const val MAX_FINGERPRINT_APPS = 5

internal const val KEY_ONLINE_WALLPAPER = "online_wallpaper_enabled"
private const val KEY_ONLINE_SOURCE = "online_wallpaper_source"
private const val KEY_ONLINE_LINKS = "online_wallpaper_links"
private const val KEY_ONLINE_INTERVAL = "online_wallpaper_interval"
private const val KEY_ONLINE_UNMETERED = "online_wallpaper_unmetered_only"
private const val KEY_ONLINE_NOW = "online_wallpaper_now"
private const val SOURCE_OWN_LINKS = 1

/** Whether the switch [key] of Settings.System is on. */
internal fun sysSwitchOn(context: Context, key: String): Boolean = readSysInt(context, key) == 1

@Composable
private fun installedApps(): List<SimpleAppInfo> {
    val context = LocalContext.current
    val apps by produceState(emptyList<SimpleAppInfo>()) {
        value = withContext(Dispatchers.IO) { loadInstalledUserApps(context) }
    }
    return apps
}

/** Apps that play on the speaker while the others play to the headphones. */
@Composable
fun SeparateSoundScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val apps = installedApps()
    val labels = remember(apps) { apps.associate { it.packageName to it.label } }
    var on by remember { mutableStateOf(sysSwitchOn(context, KEY_SEPARATE_SOUND)) }
    var chosen by remember { mutableStateOf(parsePipeList(readSysString(context, KEY_SEPARATE_SOUND_APPS))) }
    var picking by remember { mutableStateOf(false) }
    fun choose(next: Set<String>) {
        chosen = next
        writeSysString(context, KEY_SEPARATE_SOUND_APPS, serializePipeList(next))
    }

    HubPage(title = stringResource(R.string.sepsound_title), onBack = onBack) {
        item(key = "sepsound_switch") {
            HubGroup(title = null, note = stringResource(R.string.sepsound_note)) {
                HubToggleRow(
                    stringResource(R.string.sepsound_switch), on, summary = stringResource(R.string.sepsound_switch_sub),
                ) {
                    on = it
                    writeSysInt(context, KEY_SEPARATE_SOUND, if (it) 1 else 0)
                }
            }
        }
        item(key = "sepsound_apps") {
            AppPackageFilterCard(
                sectionLabel = stringResource(R.string.sepsound_apps),
                description = stringResource(R.string.sepsound_apps_sub),
                packages = chosen,
                labelByPkg = labels,
                enabled = on,
                onAddClick = { picking = true },
                onRemove = { choose(chosen - it) },
            )
        }
    }

    if (picking) {
        MultiAppPickerDialog(
            title = stringResource(R.string.sepsound_apps),
            apps = apps,
            selected = chosen,
            onToggle = { choose(if (it in chosen) chosen - it else chosen + it) },
            onDismiss = { picking = false },
        )
    }
}

/** Apps that open from the fingerprint sensor when the finger stays on it at the unlock. */
@Composable
fun FingerprintAppsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val apps = installedApps()
    val labels = remember(apps) { apps.associate { it.packageName to it.label } }
    var on by remember { mutableStateOf(sysSwitchOn(context, KEY_FINGERPRINT_APPS)) }
    // In the order they were added: that is their order around the sensor
    var chosen by remember { mutableStateOf(parsePipeList(readSysString(context, KEY_FINGERPRINT_APPS_LIST))) }
    var hold by remember { mutableIntStateOf(readSysInt(context, KEY_FINGERPRINT_APPS_HOLD, 400).coerceIn(200, 1500)) }
    var picking by remember { mutableStateOf(false) }
    val full = stringResource(R.string.fpapps_full, MAX_FINGERPRINT_APPS)
    fun choose(next: Set<String>) {
        if (next.size > MAX_FINGERPRINT_APPS) {
            Toast.makeText(context, full, Toast.LENGTH_SHORT).show()
            return
        }
        chosen = next
        writeSysString(context, KEY_FINGERPRINT_APPS_LIST, next.joinToString("|"))
    }

    HubPage(title = stringResource(R.string.fpapps_title), onBack = onBack) {
        item(key = "fpapps_switch") {
            HubGroup(title = null, note = stringResource(R.string.fpapps_note)) {
                HubToggleRow(
                    stringResource(R.string.fpapps_switch), on, summary = stringResource(R.string.fpapps_switch_sub),
                ) {
                    on = it
                    writeSysInt(context, KEY_FINGERPRINT_APPS, if (it) 1 else 0)
                }
                HubSliderRow(
                    title = stringResource(R.string.fpapps_hold),
                    valueText = stringResource(R.string.fpapps_hold_value, hold),
                    value = hold.toFloat(),
                    range = 200f..1500f,
                    steps = 12,
                    enabled = on,
                    summary = stringResource(R.string.fpapps_hold_sub),
                    onFinished = { writeSysInt(context, KEY_FINGERPRINT_APPS_HOLD, hold) },
                ) { hold = (it / 100f).roundToInt() * 100 }
            }
        }
        item(key = "fpapps_apps") {
            AppPackageFilterCard(
                sectionLabel = stringResource(R.string.fpapps_apps),
                description = stringResource(R.string.fpapps_apps_sub, MAX_FINGERPRINT_APPS),
                packages = chosen,
                labelByPkg = labels,
                enabled = on,
                onAddClick = { picking = true },
                onRemove = { choose(chosen - it) },
                keepOrder = true,
            )
        }
    }

    if (picking) {
        MultiAppPickerDialog(
            title = stringResource(R.string.fpapps_apps),
            apps = apps,
            selected = chosen,
            onToggle = { choose(if (it in chosen) chosen - it else chosen + it) },
            onDismiss = { picking = false },
        )
    }
}

/** Pictures from the internet on the lock screen. */
@Composable
fun OnlineWallpaperScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var on by remember { mutableStateOf(sysSwitchOn(context, KEY_ONLINE_WALLPAPER)) }
    var source by remember { mutableIntStateOf(readSysInt(context, KEY_ONLINE_SOURCE)) }
    var links by remember { mutableStateOf(readSysString(context, KEY_ONLINE_LINKS)) }
    var interval by remember { mutableIntStateOf(readSysInt(context, KEY_ONLINE_INTERVAL)) }
    var unmetered by remember { mutableStateOf(readSysInt(context, KEY_ONLINE_UNMETERED, 1) == 1) }
    val fetching = stringResource(R.string.onwall_fetching)

    HubPage(title = stringResource(R.string.onwall_title), onBack = onBack) {
        item(key = "onwall_switch") {
            HubGroup(title = null, note = stringResource(R.string.onwall_note)) {
                HubToggleRow(
                    stringResource(R.string.onwall_switch), on, summary = stringResource(R.string.onwall_switch_sub),
                ) {
                    on = it
                    writeSysInt(context, KEY_ONLINE_WALLPAPER, if (it) 1 else 0)
                }
                HubChoiceRow(
                    title = stringResource(R.string.onwall_interval),
                    options = listOf(
                        0 to stringResource(R.string.onwall_each_time),
                        60 to stringResource(R.string.onwall_hour),
                        360 to stringResource(R.string.onwall_hours, 6),
                        1440 to stringResource(R.string.onwall_day),
                    ),
                    selected = interval,
                    enabled = on,
                    chips = true,
                ) {
                    interval = it
                    writeSysInt(context, KEY_ONLINE_INTERVAL, it)
                }
                HubToggleRow(
                    stringResource(R.string.onwall_unmetered), unmetered,
                    summary = stringResource(R.string.onwall_unmetered_sub), enabled = on,
                ) {
                    unmetered = it
                    writeSysInt(context, KEY_ONLINE_UNMETERED, if (it) 1 else 0)
                }
                HubValueRow(stringResource(R.string.onwall_now), enabled = on, chevron = false) {
                    writeSysString(context, KEY_ONLINE_NOW, System.currentTimeMillis().toString())
                    Toast.makeText(context, fetching, Toast.LENGTH_SHORT).show()
                }
            }
        }
        item(key = "onwall_source") {
            HubGroup(title = stringResource(R.string.onwall_source)) {
                HubChoiceRow(
                    title = stringResource(R.string.onwall_from),
                    options = listOf(
                        0 to stringResource(R.string.onwall_picsum),
                        SOURCE_OWN_LINKS to stringResource(R.string.onwall_own),
                    ),
                    selected = source,
                    enabled = on,
                ) {
                    source = it
                    writeSysInt(context, KEY_ONLINE_SOURCE, it)
                }
                if (source == SOURCE_OWN_LINKS) {
                    OutlinedTextField(
                        value = links,
                        onValueChange = {
                            links = it
                            writeSysString(context, KEY_ONLINE_LINKS, it)
                        },
                        enabled = on,
                        placeholder = { Text("https://") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        minLines = 3,
                        maxLines = 8,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                    HubNoteRow(stringResource(R.string.onwall_own_sub))
                } else {
                    HubNoteRow(stringResource(R.string.onwall_picsum_sub))
                }
            }
        }
    }
}
