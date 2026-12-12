/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.AppsOutage
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.zeroone.hub.R
import org.zeroone.hub.data.DuckRkp
import org.zeroone.hub.data.HubSettings
import org.zeroone.hub.data.Integrity
import org.zeroone.hub.data.PifProfiles
import org.zeroone.hub.ui.Haptic
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.InfoBannerCard
import org.zeroone.hub.ui.InfoRow
import org.zeroone.hub.ui.NavRow
import org.zeroone.hub.ui.Pill
import org.zeroone.hub.ui.SettingSwitch
import org.zeroone.hub.ui.SettingsCard
import org.zeroone.hub.ui.rememberHaptic
import org.zeroone.hub.ui.squishable
import org.zeroone.support.expressive.ConnectedGroup
import org.zeroone.support.expressive.ConnectedNavRow
import org.zeroone.support.expressive.ExpressiveTone
import org.zeroone.support.expressive.WavyLinearProgressBar
import org.zeroone.support.expressive.rememberTonePair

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
fun IntegrityScreen(
    onBack: () -> Unit,
    onOpenExclusions: () -> Unit,
    onOpenAppSpoof: () -> Unit = {},
) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val scope = rememberCoroutineScope()
    val haptic = rememberHaptic()

    var pi by remember { mutableStateOf(HubSettings.propSwitch(HubSettings.PROP_PI_SPOOF)) }
    var gphotos by remember { mutableStateOf(HubSettings.propSwitch(HubSettings.PROP_GPHOTOS_SPOOF)) }
    var pifStored by remember { mutableStateOf(HubSettings.pifData(cr)) }
    var pif by remember { mutableStateOf(Integrity.pifState(cr)) }
    var selection by remember { mutableStateOf(PifProfiles.selection(context)) }
    var picking by remember { mutableStateOf(false) }
    var keyboxStored by remember { mutableStateOf(HubSettings.keyboxData(cr)) }
    var keybox by remember { mutableStateOf(Integrity.storedKeybox(cr)) }
    var rkpState by remember { mutableStateOf(DuckRkp.state()) }
    var revocation by remember { mutableStateOf<Integrity.Revocation?>(null) }
    var fetching by remember { mutableStateOf(false) }
    var checking by remember { mutableStateOf(false) }
    var downloading by remember { mutableStateOf(false) }
    val keyboxUrl = stringResource(R.string.keybox_update_url)

    fun toast(res: Int) = Toast.makeText(context, res, Toast.LENGTH_SHORT).show()
    fun refreshPif() {
        pifStored = HubSettings.pifData(cr)
        pif = Integrity.pifState(cr)
        selection = PifProfiles.selection(context)
    }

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
        rkpState = DuckRkp.state()
        revocation = null
    }

    LaunchedEffect(rkpState.busy, rkpState.enabled) {
        if (!rkpState.busy) return@LaunchedEffect
        val startRev = rkpState.revision
        while (true) {
            delay(800L)
            val next = withContext(Dispatchers.IO) { DuckRkp.state() }
            rkpState = next
            if (next.revision != startRev) {
                refreshKeybox()
                toast(R.string.duck_rkp_ready)
            }
            if (!next.busy) break
        }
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
                if (rkpState.enabled) DuckRkp.setEnabled(false)
                refreshKeybox()
                toast(R.string.integrity_loaded)
            }
            is Integrity.KeyboxParse.Invalid -> toast(reasonText(result.reason))
        }
    }

    val pifSourceLabel = when (selection.mode) {
        PifProfiles.Mode.AUTO -> stringResource(
            if (pif.source == Integrity.PifSource.FETCHED) R.string.integrity_status_pif_fetched
            else R.string.integrity_status_pif_builtin,
        )
        PifProfiles.Mode.PIXEL -> pif.model ?: stringResource(R.string.pif_mode_pixel)
        PifProfiles.Mode.CUSTOM -> stringResource(R.string.integrity_status_pif_custom)
    }

    val busy = checking || fetching || downloading
    val mintTone = rememberTonePair(ExpressiveTone.MINT)
    val colors = MaterialTheme.colorScheme

    val (heroBg, heroFg, heroSub, heroTitle, heroDetail) = when {
        !pi -> listOf(
            colors.surfaceContainerHigh,
            colors.onSurface,
            colors.onSurfaceVariant,
            stringResource(R.string.hub_integrity_off_title),
            stringResource(R.string.integrity_status_off),
        )
        keybox?.expired == true -> listOf(
            colors.errorContainer,
            colors.onErrorContainer,
            colors.onErrorContainer.copy(alpha = 0.82f),
            stringResource(R.string.keybox_expired),
            pifSourceLabel,
        )
        revocation == Integrity.Revocation.REVOKED -> listOf(
            colors.errorContainer,
            colors.onErrorContainer,
            colors.onErrorContainer.copy(alpha = 0.82f),
            stringResource(R.string.hub_integrity_revoked_title),
            stringResource(R.string.keybox_revoked),
        )
        revocation == Integrity.Revocation.VALID -> listOf(
            mintTone.container,
            mintTone.onContainer,
            mintTone.supporting,
            stringResource(R.string.hub_integrity_valid_title),
            stringResource(R.string.keybox_valid),
        )
        else -> listOf(
            mintTone.container,
            mintTone.onContainer,
            mintTone.supporting,
            stringResource(R.string.hub_integrity_ready),
            pif.model?.let { "$pifSourceLabel · $it" } ?: pifSourceLabel,
        )
    }

    HubPage(title = stringResource(R.string.integrity_title), onBack = onBack, showLargeTitle = false) {
        // 1. Expressive Status Hero Card + Wavy Progress Indicator while running real checks
        item(key = "integrity_hero") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(32.dp),
                color = heroBg as androidx.compose.ui.graphics.Color,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = heroTitle as String,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = heroFg as androidx.compose.ui.graphics.Color,
                    )
                    Text(
                        text = heroDetail as String,
                        style = MaterialTheme.typography.bodyMedium,
                        color = heroSub as androidx.compose.ui.graphics.Color,
                    )
                    if (busy) {
                        Spacer(Modifier.height(4.dp))
                        WavyLinearProgressBar(
                            progress = null,
                            color = heroFg,
                            trackColor = heroFg.copy(alpha = 0.2f),
                        )
                    }
                }
            }
        }

        // 2. Three Connected Status Rows (real PIF, Keybox, and Google CRL Revocation status)
        item(key = "integrity_verdicts") {
            val kbInfo = keybox
            val crlSummary = when {
                kbInfo == null -> stringResource(R.string.hub_integrity_no_keybox)
                kbInfo.expired -> stringResource(R.string.keybox_expired)
                revocation == Integrity.Revocation.VALID -> stringResource(R.string.keybox_valid)
                revocation == Integrity.Revocation.REVOKED -> stringResource(R.string.keybox_revoked)
                revocation == Integrity.Revocation.UNKNOWN -> stringResource(R.string.keybox_check_failed)
                else -> stringResource(R.string.hub_integrity_not_checked)
            }
            val crlIcon = when {
                kbInfo?.expired == true || revocation == Integrity.Revocation.REVOKED -> Icons.Rounded.Error
                revocation == Integrity.Revocation.VALID -> Icons.Rounded.CheckCircle
                else -> Icons.AutoMirrored.Rounded.HelpOutline
            }

            ConnectedGroup {
                ConnectedNavRow(
                    title = stringResource(R.string.hub_integrity_row_pif),
                    summary = if (pi) pifSourceLabel else stringResource(R.string.integrity_status_off),
                    icon = if (pi) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                    tone = if (pi) ExpressiveTone.MINT else ExpressiveTone.CORAL,
                    showTrailing = false,
                    index = 0,
                    count = 3,
                )
                ConnectedNavRow(
                    title = stringResource(R.string.hub_integrity_row_keybox),
                    summary = if (kbInfo != null) {
                        "${kbInfo.algorithms.joinToString(" + ")} · ${kbInfo.certificates.size} certs"
                    } else {
                        stringResource(R.string.hub_integrity_no_keybox)
                    },
                    icon = if (kbInfo != null && !kbInfo.expired) Icons.Rounded.CheckCircle else Icons.Rounded.Key,
                    tone = if (kbInfo != null && !kbInfo.expired) ExpressiveTone.MINT else ExpressiveTone.AMBER,
                    showTrailing = false,
                    index = 1,
                    count = 3,
                )
                ConnectedNavRow(
                    title = stringResource(R.string.hub_integrity_row_crl),
                    summary = crlSummary,
                    icon = crlIcon,
                    tone = when (revocation) {
                        Integrity.Revocation.VALID -> ExpressiveTone.MINT
                        Integrity.Revocation.REVOKED -> ExpressiveTone.CORAL
                        else -> ExpressiveTone.TEAL
                    },
                    showTrailing = false,
                    index = 2,
                    count = 3,
                )
            }
        }

        // 3. Full-width primary Check Action pill button (wired to real CRL check / PIF refresh)
        item(key = "integrity_check_btn") {
            Button(
                enabled = !busy,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 54.dp)
                    .squishable(!busy, 0.97f),
                onClick = {
                    haptic(Haptic.CLICK)
                    val kbInfo = keybox
                    if (kbInfo != null) {
                        checking = true
                        scope.launch {
                            revocation = withContext(Dispatchers.IO) { Integrity.checkRevocation(kbInfo) }
                            checking = false
                        }
                    } else if (pi) {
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
                    }
                },
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(
                        if (busy) R.string.hub_integrity_checking
                        else if (keybox != null) R.string.hub_integrity_check_action
                        else R.string.pif_fetch,
                    ),
                )
            }
        }

        // 4. Spoofing switches (existing real logic preserved 100%)
        item(key = "integrity_switches") {
            SettingsCard(title = stringResource(R.string.integrity_category_spoof)) {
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

        // 5. Certified fingerprint controls
        item(key = "integrity_pif") {
            SettingsCard(
                title = stringResource(R.string.pif_section),
                trailing = { Pill(pifSourceLabel) },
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
                    FilledTonalButton(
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
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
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

        // 5b. Device RKP (Duck) on-device keybox provisioning
        item(key = "integrity_duck_rkp") {
            SettingsCard(
                title = stringResource(R.string.duck_rkp_section),
                trailing = {
                    Pill(
                        stringResource(
                            when {
                                rkpState.busy -> R.string.duck_rkp_busy
                                rkpState.active -> R.string.duck_rkp_status_active
                                rkpState.enabled -> R.string.state_on
                                else -> R.string.state_off
                            },
                        ),
                        container = if (rkpState.active || rkpState.busy) colors.primaryContainer else colors.surfaceContainerHighest,
                        content = if (rkpState.active || rkpState.busy) colors.onPrimaryContainer else colors.onSurfaceVariant,
                    )
                },
            ) {
                SettingSwitch(
                    stringResource(R.string.duck_rkp_switch_title),
                    stringResource(
                        if (rkpState.available) R.string.duck_rkp_switch_summary
                        else R.string.duck_rkp_unavailable,
                    ),
                    rkpState.enabled,
                    enabled = rkpState.available,
                    icon = Icons.Rounded.Key,
                ) { on ->
                    scope.launch {
                        val err = withContext(Dispatchers.IO) { DuckRkp.setEnabled(on) }
                        if (err != null) {
                            Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                        }
                        refreshKeybox()
                    }
                }
                if (rkpState.busy) {
                    InfoRow(stringResource(R.string.duck_rkp_stage), rkpState.stage)
                } else if (rkpState.enabled || rkpState.error.isNotEmpty()) {
                    val statusText = when {
                        rkpState.active -> stringResource(R.string.duck_rkp_status_active)
                        rkpState.waitingForNetwork -> stringResource(R.string.duck_rkp_status_waiting_network)
                        rkpState.automaticPaused -> stringResource(R.string.duck_rkp_status_paused)
                        else -> stringResource(R.string.duck_rkp_status_idle)
                    }
                    InfoRow(stringResource(R.string.duck_rkp_status), statusText)
                }
                if (rkpState.error.isNotEmpty()) {
                    val isTeeNotRegistered = rkpState.error == "http_error" && rkpState.detail == 444
                    val errText = when {
                        isTeeNotRegistered -> stringResource(R.string.duck_rkp_error_444)
                        rkpState.detail != 0 -> "${rkpState.error} (${rkpState.detail})"
                        else -> rkpState.error
                    }
                    InfoRow(stringResource(R.string.duck_rkp_error), errText, mono = !isTeeNotRegistered)
                }
                if (rkpState.available) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilledTonalButton(
                            enabled = !rkpState.busy,
                            onClick = {
                                scope.launch {
                                    val err = withContext(Dispatchers.IO) { DuckRkp.provision() }
                                    if (err != null) {
                                        Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                    } else {
                                        toast(R.string.duck_rkp_started)
                                    }
                                    rkpState = withContext(Dispatchers.IO) { DuckRkp.state() }
                                }
                            },
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                stringResource(
                                    when {
                                        rkpState.busy -> R.string.duck_rkp_busy
                                        rkpState.hasGenerated -> R.string.duck_rkp_renew
                                        else -> R.string.duck_rkp_generate
                                    },
                                ),
                            )
                        }
                    }
                }
            }
        }

        // 6. Attestation Keybox controls
        item(key = "integrity_keybox") {
            val info = keybox
            SettingsCard(
                title = stringResource(R.string.keybox_section),
                trailing = {
                    Pill(
                        stringResource(if (info != null) R.string.state_on else R.string.state_off),
                        container = if (info != null) colors.primaryContainer else colors.surfaceContainerHighest,
                        content = if (info != null) colors.onPrimaryContainer else colors.onSurfaceVariant,
                    )
                },
            ) {
                if (info == null) {
                    Text(
                        stringResource(
                            if (keyboxStored.present) R.string.keybox_stored_invalid else R.string.keybox_none_detail,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                    )
                } else {
                    Text(
                        stringResource(R.string.integrity_keybox_set, keyboxStored.timestamp.orEmpty()),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    InfoRow(stringResource(R.string.keybox_algorithms), info.algorithms.joinToString(" + "))
                    InfoRow(stringResource(R.string.keybox_certificates), info.certificates.size.toString())
                    info.certificates.minByOrNull { it.notAfter }?.let {
                        InfoRow(
                            stringResource(R.string.keybox_expires),
                            DateFormat.getMediumDateFormat(context).format(it.notAfter),
                        )
                    }
                }
                FlowRow(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (keyboxUrl.isNotEmpty()) {
                        FilledTonalButton(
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
                                            if (rkpState.enabled) DuckRkp.setEnabled(false)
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
                            Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.keybox_download))
                        }
                    }
                    OutlinedButton(onClick = {
                        pickKeybox.launch(arrayOf("text/xml", "application/xml", "*/*"))
                    }) { Text(stringResource(R.string.integrity_import)) }
                    if (keyboxStored.present) {
                        TextButton(onClick = {
                            if (rkpState.enabled) DuckRkp.setEnabled(false)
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
                NavRow(
                    Icons.Rounded.Memory,
                    stringResource(R.string.app_spoof_title),
                    stringResource(R.string.app_spoof_summary),
                    onClick = onOpenAppSpoof,
                )
            }
        }

        item(key = "integrity_hint") {
            InfoBannerCard(stringResource(R.string.keybox_hint), icon = Icons.Rounded.Warning)
        }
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
                    Toast.makeText(
                        context,
                        context.getString(R.string.pif_picked, profile.model),
                        Toast.LENGTH_SHORT,
                    ).show()
                } else {
                    toast(R.string.integrity_invalid_pif)
                }
            },
            onDismiss = { picking = false },
        )
    }
}
