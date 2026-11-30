/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.content.Context
import android.net.Uri
import android.text.format.DateFormat
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AppsOutage
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.zeroone.hub.R
import org.zeroone.hub.data.HubSettings
import org.zeroone.hub.data.Integrity
import org.zeroone.hub.ui.HintText
import org.zeroone.hub.ui.HubCard
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.NavRow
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

private fun reasonText(reason: Integrity.Reason): Int = when (reason) {
    Integrity.Reason.NOT_XML -> R.string.keybox_invalid_xml
    Integrity.Reason.NUMBER_OF_KEYBOXES -> R.string.keybox_invalid_count
    Integrity.Reason.NOT_PEM -> R.string.keybox_invalid_pem
    Integrity.Reason.NO_KEY -> R.string.keybox_invalid_key
    Integrity.Reason.BAD_CERTIFICATE -> R.string.keybox_invalid_cert
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IntegrityScreen(onBack: () -> Unit, onOpenExclusions: () -> Unit) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val scope = rememberCoroutineScope()
    var pi by remember { mutableStateOf(HubSettings.propSwitch(HubSettings.PROP_PI_SPOOF)) }
    var gphotos by remember { mutableStateOf(HubSettings.propSwitch(HubSettings.PROP_GPHOTOS_SPOOF)) }
    var pifStored by remember { mutableStateOf(HubSettings.pifData(cr)) }
    var pif by remember { mutableStateOf(Integrity.pifState(cr)) }
    var keyboxStored by remember { mutableStateOf(HubSettings.keyboxData(cr)) }
    var keybox by remember { mutableStateOf(Integrity.storedKeybox(cr)) }
    var revocation by remember { mutableStateOf<Integrity.Revocation?>(null) }
    var fetching by remember { mutableStateOf(false) }
    var checking by remember { mutableStateOf(false) }

    fun toast(res: Int) = Toast.makeText(context, res, Toast.LENGTH_SHORT).show()
    fun refreshPif() {
        pifStored = HubSettings.pifData(cr)
        pif = Integrity.pifState(cr)
    }
    fun refreshKeybox() {
        keyboxStored = HubSettings.keyboxData(cr)
        keybox = Integrity.storedKeybox(cr)
        revocation = null
    }

    val pickPif = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val text = readText(context, uri)
        if (text != null && HubSettings.storePif(context, text)) {
            refreshPif()
            toast(R.string.integrity_loaded)
        } else {
            toast(R.string.integrity_invalid_pif)
        }
    }
    val pickKeybox = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val text = readText(context, uri)
        if (text == null) {
            toast(R.string.keybox_invalid_xml)
            return@rememberLauncherForActivityResult
        }
        when (val result = HubSettings.storeKeybox(context, text)) {
            is Integrity.KeyboxParse.Ok -> {
                refreshKeybox()
                toast(R.string.integrity_loaded)
            }
            is Integrity.KeyboxParse.Invalid -> toast(reasonText(result.reason))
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

        // --- Fingerprint ---
        item { SectionLabel(stringResource(R.string.pif_section)) }
        item {
            HubCard {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                    val source = when (pif.source) {
                        Integrity.PifSource.CUSTOM ->
                            stringResource(R.string.pif_source_custom, pifStored.timestamp.orEmpty())
                        Integrity.PifSource.FETCHED -> stringResource(R.string.pif_source_fetched)
                        Integrity.PifSource.BUILT_IN -> stringResource(R.string.pif_source_builtin)
                    }
                    Text(stringResource(R.string.pif_active), style = MaterialTheme.typography.titleMedium)
                    Text(
                        source,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Detail(stringResource(R.string.pif_model), pif.model)
                    Detail(stringResource(R.string.pif_patch), pif.securityPatch)
                    Detail(stringResource(R.string.pif_fingerprint), pif.fingerprint, mono = true)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilledTonalButton(
                            enabled = !fetching && pi,
                            onClick = {
                                fetching = true
                                scope.launch {
                                    val result = withContext(Dispatchers.IO) { Integrity.fetchPifNow(context) }
                                    fetching = false
                                    when (result) {
                                        Integrity.FetchResult.UPDATED -> {
                                            HubSettings.restartPlayServices(context, keybox = false)
                                            toast(R.string.pif_fetch_updated)
                                        }
                                        Integrity.FetchResult.UNCHANGED -> toast(R.string.pif_fetch_unchanged)
                                        Integrity.FetchResult.FAILED -> toast(R.string.pif_fetch_failed)
                                    }
                                    refreshPif()
                                }
                            },
                        ) {
                            if (fetching) {
                                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(stringResource(R.string.pif_fetch))
                        }
                        OutlinedButton(onClick = {
                            pickPif.launch(arrayOf("application/json", "text/plain", "*/*"))
                        }) { Text(stringResource(R.string.pif_import)) }
                        if (pifStored.present) {
                            TextButton(onClick = {
                                HubSettings.clearPif(context)
                                refreshPif()
                                toast(R.string.integrity_removed)
                            }) { Text(stringResource(R.string.pif_remove_custom)) }
                        }
                    }
                }
            }
        }
        item {
            HintText(
                stringResource(
                    if (pif.source == Integrity.PifSource.CUSTOM) R.string.pif_hint_custom else R.string.pif_hint,
                ),
            )
        }

        // --- Keybox ---
        item { SectionLabel(stringResource(R.string.keybox_section)) }
        item {
            HubCard {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                    val info = keybox
                    Text(stringResource(R.string.integrity_keybox_title), style = MaterialTheme.typography.titleMedium)
                    if (info == null) {
                        Text(
                            stringResource(
                                if (keyboxStored.present) R.string.keybox_stored_invalid else R.string.integrity_keybox_none,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Text(
                            stringResource(R.string.integrity_keybox_set, keyboxStored.timestamp.orEmpty()),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Detail(stringResource(R.string.keybox_algorithms), info.algorithms.joinToString(" + "))
                        Detail(
                            stringResource(R.string.keybox_certificates),
                            info.certificates.size.toString(),
                        )
                        info.certificates.minByOrNull { it.notAfter }?.let {
                            Detail(
                                stringResource(R.string.keybox_expires),
                                DateFormat.getMediumDateFormat(context).format(it.notAfter),
                            )
                        }
                        val status: Triple<ImageVector, Color, Int>? = when {
                            info.expired -> Triple(Icons.Filled.Warning, MaterialTheme.colorScheme.error, R.string.keybox_expired)
                            revocation == Integrity.Revocation.REVOKED ->
                                Triple(Icons.Filled.Error, MaterialTheme.colorScheme.error, R.string.keybox_revoked)
                            revocation == Integrity.Revocation.VALID ->
                                Triple(Icons.Filled.CheckCircle, MaterialTheme.colorScheme.primary, R.string.keybox_valid)
                            revocation == Integrity.Revocation.UNKNOWN ->
                                Triple(Icons.AutoMirrored.Filled.HelpOutline, MaterialTheme.colorScheme.onSurfaceVariant, R.string.keybox_check_failed)
                            else -> null
                        }
                        if (status != null) {
                            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(status.first, contentDescription = null, tint = status.second, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(status.third), style = MaterialTheme.typography.bodyMedium, color = status.second)
                            }
                        }
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (info != null) {
                            FilledTonalButton(
                                enabled = !checking,
                                onClick = {
                                    checking = true
                                    scope.launch {
                                        revocation = withContext(Dispatchers.IO) { Integrity.checkRevocation(info) }
                                        checking = false
                                    }
                                },
                            ) {
                                if (checking) {
                                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Spacer(Modifier.width(8.dp))
                                }
                                Text(stringResource(R.string.keybox_check))
                            }
                        }
                        OutlinedButton(onClick = {
                            pickKeybox.launch(arrayOf("text/xml", "application/xml", "*/*"))
                        }) { Text(stringResource(R.string.integrity_import)) }
                        if (keyboxStored.present) {
                            TextButton(onClick = {
                                HubSettings.clearKeybox(context)
                                refreshKeybox()
                                toast(R.string.integrity_removed)
                            }) { Text(stringResource(R.string.integrity_clear)) }
                        }
                    }
                }
                NavRow(
                    Icons.Filled.AppsOutage,
                    stringResource(R.string.exclusions_title),
                    stringResource(R.string.exclusions_summary),
                    onClick = onOpenExclusions,
                )
            }
        }
        item { HintText(stringResource(R.string.keybox_hint)) }
    }
}

@Composable
private fun Detail(label: String, value: String?, mono: Boolean = false) {
    if (value.isNullOrEmpty()) return
    Column(Modifier.padding(top = 8.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = if (mono) {
                MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
            } else {
                MaterialTheme.typography.bodyMedium
            },
        )
    }
}
