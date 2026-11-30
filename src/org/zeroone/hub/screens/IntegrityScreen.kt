/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.format.DateFormat
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.AppsOutage
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.zeroone.hub.R
import org.zeroone.hub.data.HubSettings
import org.zeroone.hub.data.Integrity
import org.zeroone.hub.data.PifProfiles
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.InfoBannerCard
import org.zeroone.hub.ui.InfoRow
import org.zeroone.hub.ui.NavRow
import org.zeroone.hub.ui.Pill
import org.zeroone.hub.ui.SettingSwitch
import org.zeroone.hub.ui.SettingsCard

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
    var selection by remember { mutableStateOf(PifProfiles.selection(context)) }
    var picking by remember { mutableStateOf(false) }
    var keyboxStored by remember { mutableStateOf(HubSettings.keyboxData(cr)) }
    var keybox by remember { mutableStateOf(Integrity.storedKeybox(cr)) }
    var revocation by remember { mutableStateOf<Integrity.Revocation?>(null) }
    var fetching by remember { mutableStateOf(false) }
    var checking by remember { mutableStateOf(false) }
    var downloading by remember { mutableStateOf(false) }
    // A build sets it in an overlay of ZeroOneHub; empty hides the download
    val keyboxUrl = stringResource(R.string.keybox_update_url)

    fun toast(res: Int) = Toast.makeText(context, res, Toast.LENGTH_SHORT).show()
    fun refreshPif() {
        pifStored = HubSettings.pifData(cr)
        pif = Integrity.pifState(cr)
        selection = PifProfiles.selection(context)
    }
    // The framework side (AttestationService, PifRefreshJob) changes these behind the page
    DisposableEffect(Unit) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) = refreshPif()
        }
        listOf("pif_data", "fetched_pif").forEach {
            cr.registerContentObserver(Settings.Secure.getUriFor(it), false, observer)
        }
        onDispose { cr.unregisterContentObserver(observer) }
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
            PifProfiles.markCustom(context)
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
        // --- Spoofing switches ---
        item {
            SettingsCard(title = stringResource(R.string.integrity_category_spoof), icon = Icons.Rounded.VerifiedUser) {
                SettingSwitch(
                    stringResource(R.string.integrity_pi_title),
                    stringResource(R.string.integrity_pi_summary),
                    pi,
                    icon = Icons.Rounded.VerifiedUser,
                ) { on -> if (HubSettings.setPropSwitch(context, HubSettings.PROP_PI_SPOOF, on)) pi = on }
                SettingSwitch(
                    stringResource(R.string.integrity_gphotos_title),
                    stringResource(R.string.integrity_gphotos_summary),
                    gphotos,
                    icon = Icons.Rounded.PhotoLibrary,
                ) { on -> if (HubSettings.setPropSwitch(context, HubSettings.PROP_GPHOTOS_SPOOF, on)) gphotos = on }
            }
        }

        // --- Fingerprint ---
        item {
            val source = when (selection.mode) {
                PifProfiles.Mode.AUTO -> stringResource(
                    if (pif.source == Integrity.PifSource.FETCHED) R.string.integrity_status_pif_fetched
                    else R.string.integrity_status_pif_builtin,
                )
                PifProfiles.Mode.PIXEL -> pif.model ?: stringResource(R.string.pif_mode_pixel)
                PifProfiles.Mode.CUSTOM -> stringResource(R.string.integrity_status_pif_custom)
            }
            SettingsCard(
                title = stringResource(R.string.pif_section),
                icon = Icons.Rounded.Fingerprint,
                trailing = { Pill(source) },
            ) {
                NavRow(
                    Icons.Rounded.Smartphone,
                    stringResource(R.string.pif_device),
                    when (selection.mode) {
                        PifProfiles.Mode.AUTO -> stringResource(R.string.pif_mode_auto)
                        PifProfiles.Mode.CUSTOM -> stringResource(R.string.pif_source_custom, pifStored.timestamp.orEmpty())
                        PifProfiles.Mode.PIXEL -> listOfNotNull(
                            pif.model,
                            selection.daysLeft?.let { days ->
                                if (days >= 0) stringResource(R.string.pif_days_left, days)
                                else stringResource(R.string.pif_expired)
                            },
                        ).joinToString(" · ")
                    },
                    enabled = pi,
                ) { picking = true }
                pif.model?.let { InfoRow(stringResource(R.string.pif_model), it) }
                pif.securityPatch?.let { InfoRow(stringResource(R.string.pif_patch), it) }
                pif.fingerprint?.let { InfoRow(stringResource(R.string.pif_fingerprint), it, mono = true) }
                FlowRow(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        enabled = !fetching && pi,
                        onClick = {
                            fetching = true
                            scope.launch {
                                val result = withContext(Dispatchers.IO) { PifProfiles.refresh(context) }
                                fetching = false
                                toast(
                                    when (result) {
                                        PifProfiles.Refresh.UPDATED -> R.string.pif_fetch_updated
                                        PifProfiles.Refresh.UNCHANGED -> R.string.pif_fetch_unchanged
                                        PifProfiles.Refresh.KEPT_CUSTOM -> R.string.pif_fetch_kept_custom
                                        PifProfiles.Refresh.FAILED -> R.string.pif_fetch_failed
                                    },
                                )
                                refreshPif()
                            }
                        },
                    ) {
                        if (fetching) {
                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary)
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.pif_fetch))
                    }
                    OutlinedButton(onClick = {
                        pickPif.launch(arrayOf("application/json", "text/plain", "*/*"))
                    }) { Text(stringResource(R.string.pif_import)) }
                    if (selection.mode != PifProfiles.Mode.AUTO) {
                        TextButton(onClick = {
                            PifProfiles.useAuto(context)
                            refreshPif()
                            toast(R.string.integrity_removed)
                        }) { Text(stringResource(R.string.pif_use_auto)) }
                    }
                }
            }
        }
        item {
            InfoBannerCard(
                stringResource(
                    when (selection.mode) {
                        PifProfiles.Mode.AUTO -> R.string.pif_hint
                        PifProfiles.Mode.PIXEL -> R.string.pif_hint_pixel
                        PifProfiles.Mode.CUSTOM -> R.string.pif_hint_custom
                    },
                ),
            )
        }

        // --- Keybox ---
        item {
            val info = keybox
            SettingsCard(
                title = stringResource(R.string.keybox_section),
                icon = Icons.Rounded.Key,
                trailing = {
                    Pill(
                        stringResource(if (info != null) R.string.state_on else R.string.state_off),
                        container = if (info != null) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerHighest,
                        content = if (info != null) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
            ) {
                if (info == null) {
                    Text(
                        stringResource(
                            if (keyboxStored.present) R.string.keybox_stored_invalid else R.string.keybox_none_detail,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                } else {
                    Text(
                        stringResource(R.string.integrity_keybox_set, keyboxStored.timestamp.orEmpty()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                    InfoRow(stringResource(R.string.keybox_algorithms), info.algorithms.joinToString(" + "))
                    InfoRow(stringResource(R.string.keybox_certificates), info.certificates.size.toString())
                    info.certificates.minByOrNull { it.notAfter }?.let {
                        InfoRow(stringResource(R.string.keybox_expires), DateFormat.getMediumDateFormat(context).format(it.notAfter))
                    }
                    val status: Triple<ImageVector, Color, Int>? = when {
                        info.expired -> Triple(Icons.Rounded.Warning, MaterialTheme.colorScheme.error, R.string.keybox_expired)
                        revocation == Integrity.Revocation.REVOKED ->
                            Triple(Icons.Rounded.Error, MaterialTheme.colorScheme.error, R.string.keybox_revoked)
                        revocation == Integrity.Revocation.VALID ->
                            Triple(Icons.Rounded.CheckCircle, MaterialTheme.colorScheme.primary, R.string.keybox_valid)
                        revocation == Integrity.Revocation.UNKNOWN ->
                            Triple(Icons.AutoMirrored.Rounded.HelpOutline, MaterialTheme.colorScheme.onSurfaceVariant,
                                R.string.keybox_check_failed)
                        else -> null
                    }
                    if (status != null) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large,
                            color = status.second.copy(alpha = 0.12f),
                        ) {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(status.first, contentDescription = null, tint = status.second, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(stringResource(status.third), style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold, color = status.second)
                            }
                        }
                    }
                }
                FlowRow(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (keyboxUrl.isNotEmpty()) {
                        Button(
                            enabled = !downloading,
                            onClick = {
                                downloading = true
                                scope.launch {
                                    val result = withContext(Dispatchers.IO) {
                                        Integrity.downloadKeybox(context, keyboxUrl)
                                    }
                                    downloading = false
                                    when (result) {
                                        is Integrity.Download.Stored -> {
                                            refreshKeybox()
                                            revocation = result.revocation
                                            toast(R.string.keybox_download_done)
                                        }
                                        Integrity.Download.Revoked -> toast(R.string.keybox_download_revoked)
                                        is Integrity.Download.Invalid -> toast(reasonText(result.reason))
                                        Integrity.Download.Failed -> toast(R.string.keybox_download_failed)
                                    }
                                }
                            },
                        ) {
                            if (downloading) {
                                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary)
                            } else {
                                Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.keybox_download))
                        }
                    }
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
                NavRow(
                    Icons.Rounded.AppsOutage,
                    stringResource(R.string.exclusions_title),
                    stringResource(R.string.exclusions_summary),
                    onClick = onOpenExclusions,
                )
            }
        }
        item { InfoBannerCard(stringResource(R.string.keybox_hint), icon = Icons.Rounded.Warning) }
    }

    if (picking) {
        PifPickerSheet(
            selection = selection,
            onAuto = {
                picking = false
                PifProfiles.useAuto(context)
                refreshPif()
                toast(R.string.pif_picked_auto)
            },
            onPick = { profile ->
                picking = false
                if (PifProfiles.applyPixel(context, profile, restart = true)) {
                    refreshPif()
                    Toast.makeText(context, context.getString(R.string.pif_picked, profile.model), Toast.LENGTH_SHORT).show()
                } else {
                    toast(R.string.integrity_invalid_pif)
                }
            },
            onDismiss = { picking = false },
        )
    }
}
