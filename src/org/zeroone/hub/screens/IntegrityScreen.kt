/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.zeroone.hub.R
import org.zeroone.hub.data.HubSettings
import org.zeroone.hub.ui.HintText
import org.zeroone.hub.ui.HubCard
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.SectionLabel
import org.zeroone.hub.ui.SwitchRow

// Files larger than this are not a PIF JSON or a keybox
private const val MAX_IMPORT_BYTES = 256 * 1024

private fun readText(context: Context, uri: Uri): String? =
    runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            val bytes = input.readNBytes(MAX_IMPORT_BYTES + 1)
            if (bytes.size > MAX_IMPORT_BYTES) null else String(bytes, Charsets.UTF_8)
        }
    }.getOrNull()

@Composable
fun IntegrityScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val cr = context.contentResolver
    var pi by remember { mutableStateOf(HubSettings.propSwitch(HubSettings.PROP_PI_SPOOF)) }
    var gphotos by remember { mutableStateOf(HubSettings.propSwitch(HubSettings.PROP_GPHOTOS_SPOOF)) }
    var pif by remember { mutableStateOf(HubSettings.pifData(cr)) }
    var keybox by remember { mutableStateOf(HubSettings.keyboxData(cr)) }

    fun toast(res: Int) = Toast.makeText(context, res, Toast.LENGTH_SHORT).show()

    val pickPif = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val text = readText(context, uri)
        if (text != null && HubSettings.storePif(context, text)) {
            pif = HubSettings.pifData(cr)
            toast(R.string.integrity_loaded)
        } else {
            toast(R.string.integrity_invalid_pif)
        }
    }
    val pickKeybox = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val text = readText(context, uri)
        if (text != null && HubSettings.storeKeybox(context, text)) {
            keybox = HubSettings.keyboxData(cr)
            toast(R.string.integrity_loaded)
        } else {
            toast(R.string.integrity_invalid_keybox)
        }
    }

    HubPage(title = stringResource(R.string.integrity_title), onBack = onBack) {
        item { SectionLabel(stringResource(R.string.integrity_category_spoof)) }
        item {
            HubCard {
                SwitchRow(
                    stringResource(R.string.integrity_pi_title),
                    stringResource(R.string.integrity_pi_summary),
                    pi,
                ) { on ->
                    if (HubSettings.setPropSwitch(context, HubSettings.PROP_PI_SPOOF, on)) pi = on
                }
                SwitchRow(
                    stringResource(R.string.integrity_gphotos_title),
                    stringResource(R.string.integrity_gphotos_summary),
                    gphotos,
                ) { on ->
                    if (HubSettings.setPropSwitch(context, HubSettings.PROP_GPHOTOS_SPOOF, on)) gphotos = on
                }
            }
        }
        item { SectionLabel(stringResource(R.string.integrity_category_data)) }
        item {
            HubCard {
                DataRow(
                    title = stringResource(R.string.integrity_pif_title),
                    status = if (pif.present) {
                        stringResource(R.string.integrity_pif_set, pif.timestamp.orEmpty())
                    } else {
                        stringResource(R.string.integrity_pif_none)
                    },
                    present = pif.present,
                    onImport = { pickPif.launch(arrayOf("application/json", "text/plain", "*/*")) },
                    onClear = {
                        HubSettings.clearPif(context)
                        pif = HubSettings.pifData(cr)
                        toast(R.string.integrity_removed)
                    },
                )
                DataRow(
                    title = stringResource(R.string.integrity_keybox_title),
                    status = if (keybox.present) {
                        stringResource(R.string.integrity_keybox_set, keybox.timestamp.orEmpty())
                    } else {
                        stringResource(R.string.integrity_keybox_none)
                    },
                    present = keybox.present,
                    onImport = { pickKeybox.launch(arrayOf("text/xml", "application/xml", "*/*")) },
                    onClear = {
                        HubSettings.clearKeybox(context)
                        keybox = HubSettings.keyboxData(cr)
                        toast(R.string.integrity_removed)
                    },
                )
            }
        }
        item { HintText(stringResource(R.string.integrity_note)) }
    }
}

@Composable
private fun DataRow(title: String, status: String, present: Boolean, onImport: () -> Unit, onClear: () -> Unit) {
    androidx.compose.foundation.layout.Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(status, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilledTonalButton(onClick = onImport) { Text(stringResource(R.string.integrity_import)) }
            if (present) {
                TextButton(onClick = onClear) { Text(stringResource(R.string.integrity_clear)) }
            }
        }
    }
}
