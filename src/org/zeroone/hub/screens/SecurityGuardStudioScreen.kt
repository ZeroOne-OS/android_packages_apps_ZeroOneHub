/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.app.AppOpsManager
import android.os.Environment
import android.os.SystemProperties
import android.provider.Settings
import android.util.AtomicFile
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.KeyboardHide
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.UsbOff
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.io.File
import java.nio.charset.StandardCharsets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.zeroone.hub.R
import org.zeroone.hub.data.ManagedAppInfo
import org.zeroone.hub.data.ZeroOneAppLoader
import org.zeroone.hub.data.readSysInt
import org.zeroone.hub.data.readSysString
import org.zeroone.hub.data.writeSysInt
import org.zeroone.hub.data.writeSysString
import org.zeroone.hub.ui.Haptic
import org.zeroone.hub.ui.HubGlassChip
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.HubSereneSectionCard
import org.zeroone.hub.ui.HubSilkHeroCard
import org.zeroone.hub.ui.rememberHaptic
import org.zeroone.hub.ui.rememberHubSerenePalette
import org.zeroone.support.expressive.ExpressiveSwitch

private data class WakelockItem(
    val tag: String,
    val pkg: String,
    val count: Int,
    val blocked: Int,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SecurityGuardStudioScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val haptic = rememberHaptic()
    val serene = rememberHubSerenePalette()
    val colors = MaterialTheme.colorScheme

    // #1 Power-Off Verify, #2 USB Guard, #19 Allow App Downgrade
    var powerOffVerify by remember {
        mutableStateOf(readSysInt(context, "zeroone_power_off_verify", 1) == 1)
    }
    var usbDataGuard by remember {
        mutableStateOf(readSysInt(context, "zeroone_usb_data_guard", 0) == 1)
    }
    var allowDowngrade by remember {
        mutableStateOf(SystemProperties.getBoolean("persist.sys.zeroone.allow_downgrade", false))
    }

    // #5 Private DNS & Per-Network DNS
    val initDns = remember {
        runCatching { JSONObject(readSysString(context, "zeroone_dns_config", "{}")) }
            .getOrElse { JSONObject() }
    }
    var wifiDns by remember { mutableStateOf(initDns.optString("wifiHost", "")) }
    var mobileDns by remember { mutableStateOf(initDns.optString("mobileHost", "")) }
    var autoBypassCaptive by remember { mutableStateOf(initDns.optBoolean("autoBypassCaptive", true)) }

    fun saveDns() {
        val j = JSONObject().apply {
            put("wifiHost", wifiDns)
            put("mobileHost", mobileDns)
            put("autoBypassCaptive", autoBypassCaptive)
        }
        writeSysString(context, "zeroone_dns_config", j.toString())
    }

    fun applyInstantDns(host: String) {
        val cr = context.contentResolver
        runCatching {
            when (host) {
                "off" -> Settings.Global.putString(cr, Settings.Global.PRIVATE_DNS_MODE, "off")
                "auto" -> Settings.Global.putString(cr, Settings.Global.PRIVATE_DNS_MODE, "opportunistic")
                else -> {
                    Settings.Global.putString(cr, Settings.Global.PRIVATE_DNS_SPECIFIER, host)
                    Settings.Global.putString(cr, Settings.Global.PRIVATE_DNS_MODE, "hostname")
                }
            }
        }
    }

    // #4 Wakelock Blocker
    var wlEnabled by remember {
        mutableStateOf(readSysInt(context, "zeroone_wakelock_block_enabled", 0) == 1)
    }
    var blockedTags by remember {
        mutableStateOf(
            readSysString(context, "zeroone_wakelock_block_tags")
                .split("|").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        )
    }
    var wakelocks by remember { mutableStateOf<List<WakelockItem>>(emptyList()) }

    // #3 Fake Empty Data & #24 VPN Split-Tunnel apps
    var apps by remember { mutableStateOf<List<ManagedAppInfo>>(emptyList()) }
    var sandboxPkgs by remember {
        mutableStateOf(
            readSysString(context, "zeroone_fake_empty_packages")
                .split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        )
    }
    var vpnBypassPkgs by remember {
        mutableStateOf(
            readSysString(context, "zeroone_vpn_bypass_packages")
                .split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        )
    }
    var recentsHidePkgs by remember {
        mutableStateOf(
            readSysString(context, "zeroone_recents_hide_packages")
                .split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        )
    }
    var incognitoImePkgs by remember {
        mutableStateOf(
            readSysString(context, "zeroone_incognito_ime_packages")
                .split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        )
    }
    var appTab by remember { mutableStateOf(0) } // 0=Sandbox, 1=VPN, 2=Recents Hide, 3=Incognito IME
    var query by remember { mutableStateOf("") }

    // Idle Radio Guard & NFC Auto-Off Timer
    val initRadio = remember {
        runCatching { JSONObject(readSysString(context, "zeroone_idle_radio_config", "{}")) }
            .getOrElse { JSONObject() }
    }
    var wifiIdleMin by remember { mutableStateOf(initRadio.optInt("wifiIdleMin", 0)) }
    var btIdleMin by remember { mutableStateOf(initRadio.optInt("btIdleMin", 0)) }
    var nfcAutoOffMin by remember { mutableStateOf(readSysInt(context, "zeroone_nfc_auto_off_min", 0)) }

    fun saveIdleRadio() {
        val j = JSONObject().apply {
            put("wifiIdleMin", wifiIdleMin)
            put("btIdleMin", btIdleMin)
        }
        writeSysString(context, "zeroone_idle_radio_config", j.toString())
    }

    LaunchedEffect(Unit) {
        wakelocks = withContext(Dispatchers.IO) { loadWakelocks() }
        apps = withContext(Dispatchers.IO) { ZeroOneAppLoader.loadUserApps(context) }
    }

    val dnsPresets = listOf(
        "off" to stringResource(R.string.state_off),
        "auto" to stringResource(R.string.sec_dns_auto),
        "dns.adguard-dns.com" to "AdGuard",
        "1dot1dot1dot1.cloudflare-dns.com" to "Cloudflare",
        "dns.quad9.net" to "Quad9",
    )

    HubPage(
        title = stringResource(R.string.sec_studio_title),
        subtitle = stringResource(R.string.sec_studio_subtitle),
        onBack = onBack,
    ) {
        // Hero Card
        item(key = "sec_hero") {
            HubSilkHeroCard(serene = serene) {
                HubGlassChip(serene = serene) {
                    Icon(Icons.Rounded.Security, null, tint = colors.primary, modifier = Modifier.size(14.dp))
                    Text(
                        text = stringResource(R.string.sec_hero_chip),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = serene.heroOnContent,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.sec_hero_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = serene.heroOnContent,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.sec_hero_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = serene.heroOnContent.copy(alpha = 0.78f),
                )
            }
        }

        // Core Anti-Theft & Installer Controls (#1, #2, #19)
        item(key = "sec_core") {
            HubSereneSectionCard(
                title = stringResource(R.string.sec_cat_locks),
                icon = Icons.Rounded.Lock,
                serene = serene,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SleepToggleRow(
                        icon = Icons.Rounded.PowerSettingsNew,
                        title = stringResource(R.string.sec_power_verify_title),
                        subtitle = stringResource(R.string.sec_power_verify_sub),
                        checked = powerOffVerify,
                        serene = serene,
                    ) {
                        powerOffVerify = it
                        writeSysInt(context, "zeroone_power_off_verify", if (it) 1 else 0)
                    }
                    SleepToggleRow(
                        icon = Icons.Rounded.UsbOff,
                        title = stringResource(R.string.sec_usb_guard_title),
                        subtitle = stringResource(R.string.sec_usb_guard_sub),
                        checked = usbDataGuard,
                        serene = serene,
                    ) {
                        usbDataGuard = it
                        writeSysInt(context, "zeroone_usb_data_guard", if (it) 1 else 0)
                    }
                    SleepToggleRow(
                        icon = Icons.Rounded.Download,
                        title = stringResource(R.string.sec_downgrade_title),
                        subtitle = stringResource(R.string.sec_downgrade_sub),
                        checked = allowDowngrade,
                        serene = serene,
                    ) {
                        allowDowngrade = it
                        runCatching {
                            SystemProperties.set("persist.sys.zeroone.allow_downgrade", if (it) "true" else "false")
                        }
                    }
                }
            }
        }

        // #5 Private DNS Switcher & Per-Network DNS
        item(key = "sec_dns") {
            HubSereneSectionCard(
                title = stringResource(R.string.sec_dns_title),
                icon = Icons.Rounded.Dns,
                serene = serene,
            ) {
                Text(
                    text = stringResource(R.string.sec_dns_wifi_label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    dnsPresets.forEach { (host, label) ->
                        val sel = wifiDns == host
                        Surface(
                            onClick = {
                                haptic(Haptic.CLICK)
                                wifiDns = host
                                saveDns()
                                applyInstantDns(host)
                            },
                            shape = CircleShape,
                            color = if (sel) serene.tonalActive else serene.well,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = if (sel) BorderStroke(1.dp, colors.primary.copy(alpha = 0.5f)) else null,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.sec_dns_mobile_label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    dnsPresets.forEach { (host, label) ->
                        val sel = mobileDns == host
                        Surface(
                            onClick = {
                                haptic(Haptic.CLICK)
                                mobileDns = host
                                saveDns()
                            },
                            shape = CircleShape,
                            color = if (sel) serene.tonalActive else serene.well,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = if (sel) BorderStroke(1.dp, colors.primary.copy(alpha = 0.5f)) else null,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                SleepToggleRow(
                    icon = Icons.Rounded.Dns,
                    title = stringResource(R.string.sec_dns_captive_title),
                    subtitle = stringResource(R.string.sec_dns_captive_sub),
                    checked = autoBypassCaptive,
                    serene = serene,
                ) {
                    autoBypassCaptive = it
                    saveDns()
                }
            }
        }

        // Idle Radio Guard & NFC Auto-Off Timer
        item(key = "sec_radio_nfc") {
            HubSereneSectionCard(
                title = stringResource(R.string.sec_radio_title),
                icon = Icons.Rounded.WifiOff,
                serene = serene,
            ) {
                Text(
                    text = stringResource(R.string.sec_radio_wifi_label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(0, 10, 15, 30).forEach { m ->
                        val sel = wifiIdleMin == m
                        Surface(
                            onClick = { haptic(Haptic.CLICK); wifiIdleMin = m; saveIdleRadio() },
                            shape = CircleShape,
                            color = if (sel) serene.tonalActive else serene.well,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = if (sel) BorderStroke(1.dp, colors.primary.copy(alpha = 0.5f)) else null,
                        ) {
                            Text(
                                text = if (m == 0) stringResource(R.string.state_off) else "${m}m",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.sec_radio_bt_label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(0, 10, 15, 30).forEach { m ->
                        val sel = btIdleMin == m
                        Surface(
                            onClick = { haptic(Haptic.CLICK); btIdleMin = m; saveIdleRadio() },
                            shape = CircleShape,
                            color = if (sel) serene.tonalActive else serene.well,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = if (sel) BorderStroke(1.dp, colors.primary.copy(alpha = 0.5f)) else null,
                        ) {
                            Text(
                                text = if (m == 0) stringResource(R.string.state_off) else "${m}m",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.Nfc, null, tint = colors.primary, modifier = Modifier.size(16.dp))
                    Text(
                        text = stringResource(R.string.sec_nfc_title),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        0 to stringResource(R.string.state_off),
                        2 to "2m",
                        5 to "5m",
                        10 to "10m",
                        -1 to stringResource(R.string.nfc_timer_lock),
                    ).forEach { (m, lbl) ->
                        val sel = nfcAutoOffMin == m
                        Surface(
                            onClick = {
                                haptic(Haptic.CLICK)
                                nfcAutoOffMin = m
                                writeSysInt(context, "zeroone_nfc_auto_off_min", m)
                            },
                            shape = CircleShape,
                            color = if (sel) serene.tonalActive else serene.well,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = if (sel) BorderStroke(1.dp, colors.primary.copy(alpha = 0.5f)) else null,
                        ) {
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
            }
        }

        // #4 Wakelock Blocker
        item(key = "sec_wakelock") {
            HubSereneSectionCard(
                title = stringResource(R.string.sec_wl_title),
                icon = Icons.Rounded.WarningAmber,
                serene = serene,
                trailing = {
                    ExpressiveSwitch(
                        checked = wlEnabled,
                        onCheckedChange = { on ->
                            haptic(if (on) Haptic.TOGGLE_ON else Haptic.TOGGLE_OFF)
                            wlEnabled = on
                            writeSysInt(context, "zeroone_wakelock_block_enabled", if (on) 1 else 0)
                        },
                    )
                },
            ) {
                if (wakelocks.isEmpty()) {
                    Text(
                        text = stringResource(R.string.sec_wl_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        wakelocks.take(15).forEach { wl ->
                            val isBlocked = wl.tag in blockedTags
                            Surface(
                                onClick = {
                                    haptic(Haptic.CLICK)
                                    val next = blockedTags.toMutableSet()
                                    if (isBlocked) next.remove(wl.tag) else next.add(wl.tag)
                                    blockedTags = next
                                    writeSysString(context, "zeroone_wakelock_block_tags", next.joinToString("|"))
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = serene.well,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                border = if (isBlocked) BorderStroke(1.dp, colors.error.copy(alpha = 0.5f)) else null,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = wl.tag,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${wl.pkg} · ${wl.count}× (${wl.blocked} blocked)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    ExpressiveSwitch(
                                        checked = isBlocked,
                                        onCheckedChange = { on ->
                                            val next = blockedTags.toMutableSet()
                                            if (on) next.add(wl.tag) else next.remove(wl.tag)
                                            blockedTags = next
                                            writeSysString(context, "zeroone_wakelock_block_tags", next.joinToString("|"))
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // #3 Fake Empty Data, #24 VPN Split-Tunnel, Hide Recents & Incognito Keyboard
        item(key = "sec_app_tabs") {
            HubSereneSectionCard(
                title = stringResource(R.string.sec_app_privacy_title),
                icon = when (appTab) {
                    1 -> Icons.Rounded.VpnKey
                    2 -> Icons.Rounded.VisibilityOff
                    3 -> Icons.Rounded.KeyboardHide
                    else -> Icons.Rounded.PrivacyTip
                },
                serene = serene,
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        0 to stringResource(R.string.sec_tab_sandbox),
                        1 to stringResource(R.string.sec_tab_vpn),
                        2 to stringResource(R.string.sec_tab_recents),
                        3 to stringResource(R.string.sec_tab_incognito),
                    ).forEach { (idx, lbl) ->
                        val sel = appTab == idx
                        Surface(
                            onClick = {
                                haptic(Haptic.CLICK)
                                appTab = idx
                            },
                            shape = CircleShape,
                            color = if (sel) serene.tonalActive else serene.well,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = if (sel) BorderStroke(1.dp, colors.primary.copy(alpha = 0.5f)) else null,
                        ) {
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (sel) colors.onSurface else colors.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                HubAppSearchBar(query = query, onQueryChange = { query = it }, serene = serene)
                Spacer(Modifier.height(10.dp))

                val filtered = remember(apps, query, appTab, sandboxPkgs, vpnBypassPkgs, recentsHidePkgs, incognitoImePkgs) {
                    val activeSet = when (appTab) {
                        1 -> vpnBypassPkgs
                        2 -> recentsHidePkgs
                        3 -> incognitoImePkgs
                        else -> sandboxPkgs
                    }
                    apps.filter {
                        query.isBlank() || it.label.contains(query, true) || it.packageName.contains(query, true)
                    }.sortedWith(compareByDescending<ManagedAppInfo> { it.packageName in activeSet }.thenBy { it.label.lowercase() })
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    filtered.take(40).forEach { app ->
                        val isOn = when (appTab) {
                            1 -> app.packageName in vpnBypassPkgs
                            2 -> app.packageName in recentsHidePkgs
                            3 -> app.packageName in incognitoImePkgs
                            else -> app.packageName in sandboxPkgs
                        }
                        AppSwitchRow(
                            app = app,
                            subtitle = stringResource(
                                when (appTab) {
                                    1 -> if (isOn) R.string.sec_vpn_bypass_on else R.string.sec_vpn_bypass_off
                                    2 -> if (isOn) R.string.sec_recents_hide_on else R.string.sec_recents_hide_off
                                    3 -> if (isOn) R.string.sec_incognito_on else R.string.sec_incognito_off
                                    else -> if (isOn) R.string.sec_sandbox_on else R.string.sec_sandbox_off
                                }
                            ),
                            checked = isOn,
                            serene = serene,
                            onCheckedChange = { on ->
                                haptic(if (on) Haptic.TOGGLE_ON else Haptic.TOGGLE_OFF)
                                when (appTab) {
                                    0 -> {
                                        val next = sandboxPkgs.toMutableSet()
                                        if (on) next.add(app.packageName) else next.remove(app.packageName)
                                        sandboxPkgs = next
                                        writeSysString(context, "zeroone_fake_empty_packages", next.sorted().joinToString(","))
                                        val ops = context.getSystemService(AppOpsManager::class.java)
                                        val mode = if (on) AppOpsManager.MODE_IGNORED else AppOpsManager.MODE_ALLOWED
                                        listOf(
                                            AppOpsManager.OPSTR_READ_CONTACTS,
                                            AppOpsManager.OPSTR_READ_SMS,
                                            AppOpsManager.OPSTR_READ_CALL_LOG,
                                            AppOpsManager.OPSTR_READ_CALENDAR,
                                        ).forEach { op ->
                                            runCatching { ops?.setMode(op, app.uid, app.packageName, mode) }
                                        }
                                    }
                                    1 -> {
                                        val next = vpnBypassPkgs.toMutableSet()
                                        if (on) next.add(app.packageName) else next.remove(app.packageName)
                                        vpnBypassPkgs = next
                                        writeSysString(context, "zeroone_vpn_bypass_packages", next.sorted().joinToString(","))
                                    }
                                    2 -> {
                                        val next = recentsHidePkgs.toMutableSet()
                                        if (on) next.add(app.packageName) else next.remove(app.packageName)
                                        recentsHidePkgs = next
                                        writeSysString(context, "zeroone_recents_hide_packages", next.sorted().joinToString(","))
                                    }
                                    3 -> {
                                        val next = incognitoImePkgs.toMutableSet()
                                        if (on) next.add(app.packageName) else next.remove(app.packageName)
                                        incognitoImePkgs = next
                                        writeSysString(context, "zeroone_incognito_ime_packages", next.sorted().joinToString(","))
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

private fun loadWakelocks(): List<WakelockItem> {
    val f = File(Environment.getDataSystemDirectory(), "zeroone_wakelocks.json")
    if (!f.exists()) return emptyList()
    return runCatching {
        val root = JSONObject(String(AtomicFile(f).readFully(), StandardCharsets.UTF_8))
        val arr = root.optJSONArray("tags") ?: return emptyList()
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val tag = o.optString("tag", "")
                if (tag.isNotEmpty()) {
                    add(WakelockItem(tag, o.optString("pkg", ""), o.optInt("count", 0), o.optInt("blocked", 0)))
                }
            }
        }
    }.getOrDefault(emptyList())
}
