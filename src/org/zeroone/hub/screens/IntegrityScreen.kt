/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.content.ClipData
import android.content.ClipboardManager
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AppsOutage
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.util.Date
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.zeroone.hub.PifRefreshJob
import org.zeroone.hub.R
import org.zeroone.hub.data.DuckRkp
import org.zeroone.hub.data.HubSettings
import org.zeroone.hub.data.Integrity
import org.zeroone.hub.data.PifProfiles
import org.zeroone.hub.ui.Haptic
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.HubSerenePalette
import org.zeroone.hub.ui.HubSereneSectionCard
import org.zeroone.hub.ui.HubSereneWellRow
import org.zeroone.hub.ui.HubSilkHeroCard
import org.zeroone.hub.ui.InfoBannerCard
import org.zeroone.hub.ui.InfoRow
import org.zeroone.hub.ui.SettingSwitch
import org.zeroone.hub.ui.rememberHaptic
import org.zeroone.hub.ui.rememberHubSerenePalette
import org.zeroone.hub.ui.squishable
import org.zeroone.support.expressive.WavyLinearProgressBar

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

private fun formatStoredTimestamp(context: Context, raw: String?): String {
    val trimmed = raw?.trim().orEmpty()
    if (trimmed.isEmpty()) return ""
    val millis = trimmed.toLongOrNull()
    if (millis != null && millis > 1_000_000_000_000L) {
        return formatDateTime(context, millis)
    }
    return trimmed
}

private fun formatDateTime(context: Context, millis: Long): String {
    if (millis <= 0L) return ""
    val date = Date(millis)
    return "${DateFormat.getMediumDateFormat(context).format(date)} · ${DateFormat.getTimeFormat(context).format(date)}"
}

private fun formatDateWithCountdown(context: Context, millis: Long): String {
    if (millis <= 0L) return ""
    val dateStr = DateFormat.getMediumDateFormat(context).format(Date(millis))
    val diffMs = millis - System.currentTimeMillis()
    val days = TimeUnit.MILLISECONDS.toDays(diffMs)
    return when {
        diffMs <= 0L -> "$dateStr (${context.getString(R.string.pif_expired)})"
        days >= 1L -> "$dateStr (${context.getString(R.string.pif_days_left, days)})"
        else -> formatDateTime(context, millis)
    }
}

private fun extractCn(dn: String): String {
    val match = Regex("(?:^|,)\\s*CN=([^,]+)", RegexOption.IGNORE_CASE).find(dn)
    return match?.groupValues?.getOrNull(1)?.trim().takeUnless { it.isNullOrBlank() } ?: dn
}

private fun copyToClipboard(context: Context, label: String, value: String) {
    val cm = context.getSystemService(ClipboardManager::class.java) ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, value))
    Toast.makeText(context, R.string.integrity_copied, Toast.LENGTH_SHORT).show()
}

@Composable
private fun stageLabel(stage: String): String = when (stage) {
    "hardware" -> stringResource(R.string.duck_rkp_stage_hardware)
    "fetching" -> stringResource(R.string.duck_rkp_stage_fetching)
    "signing" -> stringResource(R.string.duck_rkp_stage_signing)
    "validating" -> stringResource(R.string.duck_rkp_stage_validating)
    "saving" -> stringResource(R.string.duck_rkp_stage_saving)
    "ready" -> stringResource(R.string.duck_rkp_stage_ready)
    else -> stage
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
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
    val colors = MaterialTheme.colorScheme
    val serene = rememberHubSerenePalette()

    var pi by remember { mutableStateOf(HubSettings.propSwitch(HubSettings.PROP_PI_SPOOF)) }
    var gphotos by remember { mutableStateOf(HubSettings.propSwitch(HubSettings.PROP_GPHOTOS_SPOOF)) }
    var pifStored by remember { mutableStateOf(HubSettings.pifData(cr)) }
    var pif by remember { mutableStateOf(Integrity.pifState(cr)) }
    var selection by remember { mutableStateOf(PifProfiles.selection(context)) }
    var picking by remember { mutableStateOf(false) }
    var keyboxStored by remember { mutableStateOf(HubSettings.keyboxData(cr)) }
    var keybox by remember { mutableStateOf(Integrity.storedKeybox(cr)) }
    var excludedCount by remember { mutableStateOf(Integrity.excludedPackages(cr).size) }
    var rkpState by remember { mutableStateOf(DuckRkp.state()) }
    var revocation by remember { mutableStateOf<Integrity.Revocation?>(null) }
    var fetching by remember { mutableStateOf(false) }
    var checking by remember { mutableStateOf(false) }
    var downloading by remember { mutableStateOf(false) }
    var removingKeybox by remember { mutableStateOf(false) }
    var confirmRemoveKeybox by remember { mutableStateOf(false) }
    var inspectingCerts by remember { mutableStateOf(false) }
    val keyboxUrl = stringResource(R.string.keybox_update_url)

    fun toast(res: Int) = Toast.makeText(context, res, Toast.LENGTH_SHORT).show()

    fun refreshPif() {
        pifStored = HubSettings.pifData(cr)
        pif = Integrity.pifState(cr)
        selection = PifProfiles.selection(context)
    }

    fun refreshKeybox() {
        keyboxStored = HubSettings.keyboxData(cr)
        keybox = Integrity.storedKeybox(cr)
        excludedCount = Integrity.excludedPackages(cr).size
        rkpState = DuckRkp.state()
        revocation = null
    }

    // Ensure the daily PIF + RKP background auto-renewal job is scheduled even before a reboot.
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) { PifRefreshJob.schedule(context) }
    }

    DisposableEffect(Unit) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean, uri: Uri?) {
                val key = uri?.lastPathSegment
                when (key) {
                    "keybox_data", "keybox_excluded_packages" -> refreshKeybox()
                    else -> {
                        refreshPif()
                        refreshKeybox()
                    }
                }
            }
        }
        listOf("pif_data", "fetched_pif", "keybox_data", "keybox_excluded_packages").forEach {
            cr.registerContentObserver(Settings.Secure.getUriFor(it), false, observer)
        }
        onDispose { cr.unregisterContentObserver(observer) }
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
                if (rkpState.enabled) {
                    scope.launch {
                        withContext(Dispatchers.IO) { DuckRkp.setEnabled(false) }
                        refreshKeybox()
                    }
                } else {
                    refreshKeybox()
                }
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

    val pifStatShort = when {
        !pi -> stringResource(R.string.state_off)
        selection.mode == PifProfiles.Mode.AUTO -> stringResource(R.string.pif_mode_auto)
        selection.mode == PifProfiles.Mode.PIXEL -> stringResource(R.string.pif_mode_pixel)
        else -> stringResource(R.string.integrity_stat_custom)
    }

    val keyboxStatShort = when {
        keybox == null -> stringResource(R.string.integrity_stat_device_default)
        rkpState.active -> stringResource(R.string.integrity_stat_rkp)
        else -> stringResource(R.string.integrity_stat_custom)
    }

    val crlStatShort = when {
        keybox == null -> stringResource(R.string.integrity_stat_native)
        keybox?.expired == true -> stringResource(R.string.integrity_stat_expired)
        revocation == Integrity.Revocation.VALID -> stringResource(R.string.integrity_stat_valid)
        revocation == Integrity.Revocation.REVOKED -> stringResource(R.string.integrity_stat_revoked)
        else -> stringResource(R.string.integrity_stat_unchecked)
    }

    val busy = checking || fetching || downloading || removingKeybox || rkpState.busy

    val heroIcon: ImageVector
    val heroTint: Color
    val heroTitle: String
    val heroDetail: String
    when {
        !pi -> {
            heroIcon = Icons.Rounded.Warning
            heroTint = colors.onSurfaceVariant
            heroTitle = stringResource(R.string.hub_integrity_off_title)
            heroDetail = stringResource(R.string.integrity_status_off)
        }
        keybox?.expired == true -> {
            heroIcon = Icons.Rounded.Error
            heroTint = colors.error
            heroTitle = stringResource(R.string.keybox_expired)
            heroDetail = stringResource(R.string.integrity_hero_expired_detail)
        }
        revocation == Integrity.Revocation.REVOKED -> {
            heroIcon = Icons.Rounded.Error
            heroTint = colors.error
            heroTitle = stringResource(R.string.hub_integrity_revoked_title)
            heroDetail = stringResource(R.string.integrity_hero_revoked_detail)
        }
        keybox != null && revocation == Integrity.Revocation.VALID -> {
            heroIcon = Icons.Rounded.VerifiedUser
            heroTint = serene.okDot
            heroTitle = stringResource(R.string.integrity_hero_strong_title)
            heroDetail = stringResource(R.string.integrity_hero_strong_detail)
        }
        keybox != null -> {
            heroIcon = Icons.Rounded.VerifiedUser
            heroTint = colors.primary
            heroTitle = stringResource(R.string.hub_integrity_ready)
            heroDetail = stringResource(R.string.integrity_hero_configured_detail)
        }
        else -> {
            heroIcon = Icons.Rounded.PhoneAndroid
            heroTint = colors.primary
            heroTitle = stringResource(R.string.integrity_hero_device_default_title)
            heroDetail = stringResource(R.string.integrity_hero_device_default_detail)
        }
    }

    HubPage(title = stringResource(R.string.integrity_title), onBack = onBack, showLargeTitle = false) {
        // 1. Serene Silk-Wave Status Hero Card + 3 Frosted Glass Stat Tiles
        item(key = "integrity_hero") {
            HubSilkHeroCard(serene = serene) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(serene.heroPillBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = heroIcon,
                            contentDescription = null,
                            tint = heroTint,
                            modifier = Modifier.size(25.dp),
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = heroTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = serene.heroOnContent,
                        )
                        Text(
                            text = heroDetail,
                            style = MaterialTheme.typography.bodySmall,
                            color = serene.heroOnContent.copy(alpha = 0.78f),
                        )
                    }
                }

                if (busy) {
                    Spacer(Modifier.height(14.dp))
                    WavyLinearProgressBar(
                        progress = null,
                        color = serene.heroOnContent,
                        trackColor = serene.heroOnContent.copy(alpha = 0.22f),
                    )
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IntegrityHeroStat(
                        value = pifStatShort,
                        label = stringResource(R.string.integrity_stat_pif),
                        serene = serene,
                        modifier = Modifier.weight(1f),
                    )
                    IntegrityHeroStat(
                        value = keyboxStatShort,
                        label = stringResource(R.string.integrity_stat_keybox),
                        serene = serene,
                        modifier = Modifier.weight(1f),
                    )
                    IntegrityHeroStat(
                        value = crlStatShort,
                        label = stringResource(R.string.integrity_stat_crl),
                        serene = serene,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // 2. Quick Actions Bar: Primary Check/Refresh + One-tap Restart Play Services
        item(key = "integrity_quick_actions") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    enabled = !busy && (keybox != null || pi),
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 50.dp)
                        .squishable(!busy, 0.97f),
                    onClick = {
                        haptic(Haptic.CLICK)
                        val kbInfo = keybox
                        if (kbInfo != null) {
                            checking = true
                            scope.launch {
                                val res = withContext(Dispatchers.IO) { Integrity.checkRevocation(kbInfo) }
                                revocation = res
                                checking = false
                                toast(
                                    when (res) {
                                        Integrity.Revocation.VALID -> R.string.keybox_valid
                                        Integrity.Revocation.REVOKED -> R.string.keybox_revoked
                                        Integrity.Revocation.UNKNOWN -> R.string.keybox_check_failed
                                    },
                                )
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
                    Icon(
                        imageVector = if (keybox != null) Icons.Rounded.VerifiedUser else Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = stringResource(
                            when {
                                busy -> R.string.hub_integrity_checking
                                keybox != null -> R.string.hub_integrity_check_action
                                else -> R.string.pif_fetch
                            },
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                FilledTonalButton(
                    enabled = !busy,
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 50.dp)
                        .squishable(!busy, 0.97f),
                    onClick = {
                        haptic(Haptic.CLICK)
                        HubSettings.restartPlayServices(context, keybox = true)
                        toast(R.string.integrity_restart_gms_done)
                    },
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = stringResource(R.string.integrity_restart_gms),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // 3. Device Identity Switches
        item(key = "integrity_switches") {
            HubSereneSectionCard(
                title = stringResource(R.string.integrity_category_spoof),
                icon = Icons.Rounded.VerifiedUser,
                serene = serene,
                badge = stringResource(if (pi) R.string.state_on else R.string.state_off),
            ) {
                Text(
                    text = stringResource(R.string.integrity_spoof_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 10.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingSwitch(
                        stringResource(R.string.integrity_pi_title),
                        stringResource(R.string.integrity_pi_summary),
                        pi,
                        icon = Icons.Rounded.VerifiedUser,
                    ) { on ->
                        if (HubSettings.setPropSwitch(context, HubSettings.PROP_PI_SPOOF, on)) pi = on
                    }
                    SettingSwitch(
                        stringResource(R.string.integrity_gphotos_title),
                        stringResource(R.string.integrity_gphotos_summary),
                        gphotos,
                        icon = Icons.Rounded.PhotoLibrary,
                    ) { on ->
                        if (HubSettings.setPropSwitch(context, HubSettings.PROP_GPHOTOS_SPOOF, on)) gphotos = on
                    }
                }
            }
        }

        // 4. Certified Fingerprint (PIF)
        item(key = "integrity_pif") {
            HubSereneSectionCard(
                title = stringResource(R.string.pif_section),
                icon = Icons.Rounded.Fingerprint,
                serene = serene,
                badge = pifSourceLabel,
            ) {
                Text(
                    text = stringResource(R.string.integrity_pif_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 10.dp),
                )
                HubSereneWellRow(
                    title = stringResource(R.string.pif_device),
                    summary = when (selection.mode) {
                        PifProfiles.Mode.AUTO -> stringResource(R.string.pif_mode_auto)
                        PifProfiles.Mode.CUSTOM -> stringResource(
                            R.string.pif_source_custom,
                            formatStoredTimestamp(context, pifStored.timestamp),
                        )
                        PifProfiles.Mode.PIXEL -> listOfNotNull(
                            pif.model,
                            selection.daysLeft?.let { days ->
                                if (days >= 0) stringResource(R.string.pif_days_left, days)
                                else stringResource(R.string.pif_expired)
                            },
                        ).joinToString(" · ")
                    },
                    icon = Icons.Rounded.Smartphone,
                    serene = serene,
                    onClick = if (pi) ({ picking = true }) else null,
                    showChevron = pi,
                )

                if (pif.model != null || pif.securityPatch != null || pif.fingerprint != null) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = serene.well,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            pif.model?.let { InfoRow(stringResource(R.string.pif_model), it) }
                            pif.securityPatch?.let { InfoRow(stringResource(R.string.pif_patch), it) }
                            pif.fingerprint?.let { fp ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            haptic(Haptic.CLICK)
                                            copyToClipboard(context, "Fingerprint", fp)
                                        }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.pif_fingerprint),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.onSurfaceVariant,
                                        )
                                        Text(
                                            text = fp,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = FontFamily.Monospace,
                                            ),
                                            color = colors.onSurface,
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = null,
                                        tint = colors.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(
                        enabled = !fetching && pi,
                        shape = CircleShape,
                        onClick = {
                            haptic(Haptic.CLICK)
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
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.pif_fetch))
                    }
                    OutlinedButton(
                        shape = CircleShape,
                        onClick = {
                            haptic(Haptic.CLICK)
                            pickPif.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                    ) {
                        Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.pif_import))
                    }
                    if (selection.mode != PifProfiles.Mode.AUTO) {
                        TextButton(
                            shape = CircleShape,
                            onClick = {
                                haptic(Haptic.CLICK)
                                PifProfiles.useAuto(context)
                                refreshPif()
                                toast(R.string.pif_picked_auto)
                            },
                        ) { Text(stringResource(R.string.pif_use_auto)) }
                    }
                }
            }
        }

        // 5. Auto-Renewing Device RKP (Qualcomm TEE)
        item(key = "integrity_duck_rkp") {
            val rkpBadge = stringResource(
                when {
                    rkpState.busy -> R.string.duck_rkp_busy
                    rkpState.active && rkpState.enabled -> R.string.duck_rkp_badge_auto
                    rkpState.active -> R.string.duck_rkp_status_active
                    rkpState.waitingForNetwork -> R.string.duck_rkp_status_waiting_network
                    rkpState.enabled -> R.string.state_on
                    else -> R.string.state_off
                },
            )
            HubSereneSectionCard(
                title = stringResource(R.string.duck_rkp_section),
                icon = Icons.Rounded.AutoMode,
                serene = serene,
                badge = rkpBadge,
            ) {
                Text(
                    text = stringResource(R.string.integrity_rkp_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 10.dp),
                )
                SettingSwitch(
                    stringResource(R.string.duck_rkp_switch_title),
                    stringResource(
                        if (rkpState.available) R.string.duck_rkp_switch_summary
                        else R.string.duck_rkp_unavailable,
                    ),
                    rkpState.enabled,
                    enabled = rkpState.available && !removingKeybox,
                    icon = Icons.Rounded.AutoMode,
                ) { on ->
                    scope.launch {
                        val err = withContext(Dispatchers.IO) { DuckRkp.setEnabled(on) }
                        if (err != null) {
                            Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                        } else if (on) {
                            withContext(Dispatchers.IO) { PifRefreshJob.schedule(context) }
                        }
                        refreshKeybox()
                    }
                }

                if (rkpState.busy) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = serene.tonalActive,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stageLabel(rkpState.stage),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.primary,
                            )
                            WavyLinearProgressBar(
                                progress = null,
                                color = colors.primary,
                                trackColor = colors.primary.copy(alpha = 0.2f),
                            )
                        }
                    }
                }

                val showRkpDetails = rkpState.enabled || rkpState.active || rkpState.error.isNotEmpty()
                if (showRkpDetails && !rkpState.busy) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = serene.well,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            val statusText = when {
                                rkpState.active -> stringResource(R.string.duck_rkp_status_active)
                                rkpState.waitingForNetwork -> stringResource(R.string.duck_rkp_status_waiting_network)
                                rkpState.automaticPaused -> stringResource(R.string.duck_rkp_status_paused)
                                else -> stringResource(R.string.duck_rkp_status_idle)
                            }
                            InfoRow(stringResource(R.string.duck_rkp_status), statusText)
                            if (rkpState.expiresAt > 0L) {
                                InfoRow(
                                    stringResource(R.string.duck_rkp_expires),
                                    formatDateWithCountdown(context, rkpState.expiresAt),
                                )
                            }
                            val nextAuto = if (rkpState.nextAutomaticAt > 0L) rkpState.nextAutomaticAt else rkpState.renewAt
                            if (rkpState.enabled && nextAuto > 0L) {
                                InfoRow(
                                    stringResource(R.string.duck_rkp_next_renew),
                                    formatDateTime(context, nextAuto),
                                )
                            }
                            if (rkpState.error.isNotEmpty()) {
                                val isTeeNotRegistered = rkpState.error == "http_error" && rkpState.detail == 444
                                val errText = when {
                                    isTeeNotRegistered -> stringResource(R.string.duck_rkp_error_444)
                                    rkpState.error == "network_error" -> stringResource(R.string.duck_rkp_error_network)
                                    rkpState.error == "timeout" -> stringResource(R.string.duck_rkp_error_timeout)
                                    rkpState.detail != 0 -> "${rkpState.error} (${rkpState.detail})"
                                    else -> rkpState.error
                                }
                                InfoRow(
                                    stringResource(R.string.duck_rkp_error),
                                    errText,
                                    mono = !isTeeNotRegistered &&
                                        rkpState.error != "network_error" &&
                                        rkpState.error != "timeout",
                                )
                            }
                            if (rkpState.enabled && rkpState.active && rkpState.error.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.duck_rkp_auto_active_note),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                        }
                    }
                }

                if (rkpState.available) {
                    Spacer(Modifier.height(12.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilledTonalButton(
                            enabled = !rkpState.busy && !removingKeybox,
                            shape = CircleShape,
                            onClick = {
                                haptic(Haptic.CLICK)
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
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(17.dp))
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

        // 6. Attestation Keybox Controls (with prominent Remove to Device Default + Cert Inspector)
        item(key = "integrity_keybox") {
            val info = keybox
            val keyboxBadge = stringResource(
                when {
                    info == null -> R.string.keybox_badge_device_default
                    rkpState.active -> R.string.keybox_badge_rkp
                    else -> R.string.keybox_badge_custom
                },
            )
            HubSereneSectionCard(
                title = stringResource(R.string.keybox_section),
                icon = Icons.Rounded.Key,
                serene = serene,
                badge = keyboxBadge,
            ) {
                Text(
                    text = stringResource(R.string.integrity_keybox_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 10.dp),
                )

                if (info == null) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = serene.well,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 15.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(serene.tonalActive),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (keyboxStored.present) Icons.Rounded.Warning else Icons.Rounded.PhoneAndroid,
                                    contentDescription = null,
                                    tint = if (keyboxStored.present) colors.error else colors.primary,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(
                                        if (keyboxStored.present) R.string.keybox_stored_invalid
                                        else R.string.keybox_device_default_title,
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onSurface,
                                )
                                if (!keyboxStored.present) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = stringResource(R.string.keybox_device_default_summary),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = serene.well,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            val sourceStr = stringResource(
                                if (rkpState.active) R.string.keybox_source_rkp else R.string.keybox_source_custom,
                            )
                            val loadedAt = formatStoredTimestamp(context, keyboxStored.timestamp)
                            InfoRow(
                                stringResource(R.string.keybox_source_label),
                                if (loadedAt.isNotEmpty()) "$sourceStr · $loadedAt" else sourceStr,
                            )
                            InfoRow(stringResource(R.string.keybox_algorithms), info.algorithms.joinToString(" + "))
                            InfoRow(stringResource(R.string.keybox_certificates), info.certificates.size.toString())
                            info.certificates.minByOrNull { it.notAfter }?.let { earliest ->
                                InfoRow(
                                    stringResource(R.string.keybox_expires),
                                    formatDateWithCountdown(context, earliest.notAfter.time),
                                )
                            }
                            val crlText = when {
                                info.expired -> stringResource(R.string.keybox_expired)
                                revocation == Integrity.Revocation.VALID -> stringResource(R.string.keybox_valid)
                                revocation == Integrity.Revocation.REVOKED -> stringResource(R.string.keybox_revoked)
                                revocation == Integrity.Revocation.UNKNOWN -> stringResource(R.string.keybox_check_failed)
                                else -> stringResource(R.string.hub_integrity_not_checked)
                            }
                            InfoRow(stringResource(R.string.hub_integrity_row_crl), crlText)
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    HubSereneWellRow(
                        title = stringResource(R.string.keybox_inspect_title),
                        summary = stringResource(R.string.keybox_inspect_summary, info.certificates.size),
                        icon = Icons.Rounded.Info,
                        serene = serene,
                        onClick = { inspectingCerts = true },
                    )
                }

                Spacer(Modifier.height(12.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (keyboxUrl.isNotEmpty()) {
                        FilledTonalButton(
                            enabled = !downloading && !removingKeybox,
                            shape = CircleShape,
                            onClick = {
                                haptic(Haptic.CLICK)
                                downloading = true
                                scope.launch {
                                    val result = withContext(Dispatchers.IO) {
                                        Integrity.downloadKeybox(context, keyboxUrl)
                                    }
                                    downloading = false
                                    when (result) {
                                        is Integrity.Download.Stored -> {
                                            if (rkpState.enabled) {
                                                withContext(Dispatchers.IO) { DuckRkp.setEnabled(false) }
                                            }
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
                            Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.keybox_download))
                        }
                    }
                    OutlinedButton(
                        enabled = !removingKeybox,
                        shape = CircleShape,
                        onClick = {
                            haptic(Haptic.CLICK)
                            pickKeybox.launch(arrayOf("text/xml", "application/xml", "*/*"))
                        },
                    ) {
                        Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.integrity_import))
                    }
                    if (keyboxStored.present || rkpState.active || rkpState.enabled) {
                        OutlinedButton(
                            enabled = !removingKeybox,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, colors.error.copy(alpha = 0.55f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.error),
                            onClick = {
                                haptic(Haptic.CLICK)
                                confirmRemoveKeybox = true
                            },
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.keybox_remove_action))
                        }
                    }
                }
            }
        }

        // 7. Per-App Rules
        item(key = "integrity_rules") {
            HubSereneSectionCard(
                title = stringResource(R.string.integrity_rules_section),
                icon = Icons.Rounded.AppsOutage,
                serene = serene,
            ) {
                Text(
                    text = stringResource(R.string.integrity_rules_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 10.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HubSereneWellRow(
                        title = stringResource(R.string.exclusions_title),
                        summary = stringResource(R.string.exclusions_summary),
                        icon = Icons.Rounded.AppsOutage,
                        serene = serene,
                        trailingValue = stringResource(R.string.integrity_excluded_count, excludedCount),
                        onClick = onOpenExclusions,
                    )
                    HubSereneWellRow(
                        title = stringResource(R.string.app_spoof_title),
                        summary = stringResource(R.string.app_spoof_summary),
                        icon = Icons.Rounded.Memory,
                        serene = serene,
                        onClick = onOpenAppSpoof,
                    )
                }
            }
        }

        // 8. Helpful Footer Hint
        item(key = "integrity_hint") {
            InfoBannerCard(stringResource(R.string.keybox_hint), icon = Icons.Rounded.Warning)
        }
    }

    // Confirmation dialog: Remove keybox & revert to native device attestation
    if (confirmRemoveKeybox) {
        AlertDialog(
            onDismissRequest = { confirmRemoveKeybox = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.PhoneAndroid,
                    contentDescription = null,
                    tint = colors.error,
                )
            },
            title = { Text(stringResource(R.string.keybox_remove_dialog_title)) },
            text = { Text(stringResource(R.string.keybox_remove_dialog_message)) },
            confirmButton = {
                Button(
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.error,
                        contentColor = colors.onError,
                    ),
                    onClick = {
                        confirmRemoveKeybox = false
                        removingKeybox = true
                        scope.launch {
                            withContext(Dispatchers.IO) {
                                if (rkpState.enabled || rkpState.busy) {
                                    DuckRkp.setEnabled(false)
                                }
                                HubSettings.clearKeybox(context)
                            }
                            removingKeybox = false
                            refreshKeybox()
                            toast(R.string.keybox_removed_device_default)
                        }
                    },
                ) {
                    Text(stringResource(R.string.keybox_remove_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmRemoveKeybox = false }) {
                    Text(stringResource(R.string.keybox_cancel))
                }
            },
        )
    }

    // Certificate Chain Inspector Bottom Sheet
    val inspectInfo = keybox
    if (inspectingCerts && inspectInfo != null) {
        ModalBottomSheet(
            onDismissRequest = { inspectingCerts = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = serene.card,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 20.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.keybox_inspect_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                    )
                    TextButton(onClick = { inspectingCerts = false }) {
                        Text(stringResource(R.string.keybox_close))
                    }
                }
                Spacer(Modifier.height(8.dp))
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(inspectInfo.certificates) { index, cert ->
                        val roleLabel = when {
                            index == 0 -> stringResource(R.string.keybox_cert_leaf)
                            index == inspectInfo.certificates.lastIndex -> stringResource(R.string.keybox_cert_root)
                            else -> stringResource(R.string.keybox_cert_intermediate)
                        }
                        val expired = cert.notAfter.before(Date())
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = serene.well,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "#${index + 1} · $roleLabel",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.onSurface,
                                    )
                                    Icon(
                                        imageVector = if (expired) Icons.Rounded.Error else Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = if (expired) colors.error else serene.okDot,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Text(
                                    text = "${stringResource(R.string.keybox_cert_subject)}: ${extractCn(cert.subject)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${stringResource(R.string.keybox_cert_valid_until)}: ${formatDateWithCountdown(context, cert.notAfter.time)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (expired) colors.error else colors.onSurfaceVariant,
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(serene.wellElevated)
                                        .clickable {
                                            haptic(Haptic.CLICK)
                                            copyToClipboard(context, "Certificate Serial", cert.serial)
                                        }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.keybox_cert_serial),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.onSurfaceVariant,
                                        )
                                        Text(
                                            text = cert.serial,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = FontFamily.Monospace,
                                            ),
                                            color = colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = null,
                                        tint = colors.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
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

@Composable
private fun IntegrityHeroStat(
    value: String,
    label: String,
    serene: HubSerenePalette,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = serene.heroCardBg,
        contentColor = serene.heroOnContent,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = serene.heroOnContent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = serene.heroOnContent.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
