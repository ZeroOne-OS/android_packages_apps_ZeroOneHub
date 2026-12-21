/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Environment
import android.os.SystemProperties
import android.provider.Settings
import android.util.AtomicFile
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Rule
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import java.io.File
import java.nio.charset.StandardCharsets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.zeroone.hub.R
import org.zeroone.hub.data.readSysInt
import org.zeroone.hub.data.readSysString
import org.zeroone.hub.data.writeSysInt
import org.zeroone.hub.data.writeSysString
import org.zeroone.hub.ui.HubChoiceRow
import org.zeroone.hub.ui.HubGroup
import org.zeroone.hub.ui.HubNoteRow
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.HubToggleRow
import org.zeroone.hub.ui.HubValueRow

private data class WakelockItem(val tag: String, val pkg: String, val count: Int, val blocked: Int)

private fun jsonSetting(context: Context, key: String): JSONObject =
    runCatching { JSONObject(readSysString(context, key, "{}")) }.getOrElse { JSONObject() }

/** The phone while it is locked, NFC, private DNS, and what apps may do. */
@Composable
fun SecurityGuardStudioScreen(onOpenAppRules: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current

    var powerOffVerify by remember { mutableStateOf(readSysInt(context, "zeroone_power_off_verify", 1) == 1) }
    var usbGuard by remember { mutableStateOf(readSysInt(context, "zeroone_usb_data_guard", 0) == 1) }
    var allowDowngrade by remember {
        mutableStateOf(SystemProperties.getBoolean("persist.sys.zeroone.allow_downgrade", false))
    }

    val radio = remember { jsonSetting(context, "zeroone_idle_radio_config") }
    var wifiIdle by remember { mutableIntStateOf(radio.optInt("wifiIdleMin", 0)) }
    var btIdle by remember { mutableIntStateOf(radio.optInt("btIdleMin", 0)) }
    var nfcOff by remember { mutableIntStateOf(readSysInt(context, "zeroone_nfc_auto_off_min", 0)) }
    fun saveRadio() = writeSysString(
        context,
        "zeroone_idle_radio_config",
        radio.put("wifiIdleMin", wifiIdle).put("btIdleMin", btIdle).toString(),
    )

    val dns = remember { jsonSetting(context, "zeroone_dns_config") }
    var wifiDns by remember { mutableStateOf(dns.optString("wifiHost", "")) }
    var mobileDns by remember { mutableStateOf(dns.optString("mobileHost", "")) }
    var captive by remember { mutableStateOf(dns.optBoolean("autoBypassCaptive", true)) }
    fun saveDns() = writeSysString(
        context,
        "zeroone_dns_config",
        dns.put("wifiHost", wifiDns).put("mobileHost", mobileDns).put("autoBypassCaptive", captive).toString(),
    )

    var wlEnabled by remember { mutableStateOf(readSysInt(context, "zeroone_wakelock_block_enabled", 0) == 1) }
    var blockedTags by remember {
        mutableStateOf(
            readSysString(context, "zeroone_wakelock_block_tags")
                .split("|").map { it.trim() }.filter { it.isNotEmpty() }.toSet(),
        )
    }
    var wakelocks by remember { mutableStateOf<List<WakelockItem>>(emptyList()) }
    LaunchedEffect(Unit) { wakelocks = withContext(Dispatchers.IO) { loadWakelocks() } }

    val never = stringResource(R.string.sec2_never)
    val idleOptions = listOf(0, 10, 15, 30).map { m ->
        m to if (m == 0) never else stringResource(R.string.sec2_minutes, m)
    }
    val dnsPresets = listOf(
        "" to stringResource(R.string.sec2_dns_keep),
        "off" to stringResource(R.string.sec2_dns_off),
        "auto" to stringResource(R.string.sec2_dns_auto),
        "dns.adguard-dns.com" to "AdGuard",
        "1dot1dot1dot1.cloudflare-dns.com" to "Cloudflare",
        "dns.quad9.net" to "Quad9",
    )
    // A host set some other way stays selectable
    fun dnsOptions(host: String) = if (dnsPresets.any { it.first == host }) dnsPresets else dnsPresets + (host to host)

    HubPage(title = stringResource(R.string.sec2_title), onBack = onBack) {
        item(key = "sec_locked") {
            HubGroup(stringResource(R.string.sec2_locked)) {
                HubToggleRow(stringResource(R.string.sec2_poweroff), powerOffVerify) {
                    powerOffVerify = it
                    writeSysInt(context, "zeroone_power_off_verify", if (it) 1 else 0)
                }
                HubToggleRow(
                    stringResource(R.string.sec2_usb), usbGuard, summary = stringResource(R.string.sec2_usb_sub),
                ) {
                    usbGuard = it
                    writeSysInt(context, "zeroone_usb_data_guard", if (it) 1 else 0)
                }
                HubChoiceRow(stringResource(R.string.sec2_wifi_idle), idleOptions, wifiIdle) {
                    wifiIdle = it
                    saveRadio()
                }
                HubChoiceRow(stringResource(R.string.sec2_bt_idle), idleOptions, btIdle) {
                    btIdle = it
                    saveRadio()
                }
            }
        }
        item(key = "sec_nfc") {
            HubGroup(stringResource(R.string.sec2_nfc)) {
                HubChoiceRow(
                    title = stringResource(R.string.sec2_nfc_off),
                    options = listOf(0 to never) +
                        listOf(2, 5, 10).map { it to stringResource(R.string.sec2_minutes, it) } +
                        (-1 to stringResource(R.string.sec2_on_lock)),
                    selected = nfcOff,
                ) {
                    nfcOff = it
                    writeSysInt(context, "zeroone_nfc_auto_off_min", it)
                }
            }
        }
        item(key = "sec_dns") {
            HubGroup(stringResource(R.string.sec2_dns)) {
                HubChoiceRow(stringResource(R.string.sec2_dns_wifi), dnsOptions(wifiDns), wifiDns) {
                    wifiDns = it
                    saveDns()
                    applyDnsNow(context, it, NetworkCapabilities.TRANSPORT_WIFI)
                }
                HubChoiceRow(stringResource(R.string.sec2_dns_mobile), dnsOptions(mobileDns), mobileDns) {
                    mobileDns = it
                    saveDns()
                    applyDnsNow(context, it, NetworkCapabilities.TRANSPORT_CELLULAR)
                }
                HubToggleRow(stringResource(R.string.sec2_captive), captive) {
                    captive = it
                    saveDns()
                }
            }
        }
        item(key = "sec_apps") {
            HubGroup(stringResource(R.string.sec2_apps)) {
                HubValueRow(
                    title = stringResource(R.string.sec2_rules),
                    summary = stringResource(R.string.sec2_rules_sub),
                    icon = Icons.Rounded.Rule,
                    onClick = onOpenAppRules,
                )
                HubToggleRow(
                    stringResource(R.string.sec2_downgrade),
                    allowDowngrade,
                    summary = stringResource(R.string.sec2_downgrade_sub),
                ) {
                    allowDowngrade = it
                    runCatching { SystemProperties.set("persist.sys.zeroone.allow_downgrade", it.toString()) }
                }
                HubToggleRow(
                    stringResource(R.string.sec2_wl), wlEnabled, summary = stringResource(R.string.sec2_wl_sub),
                ) {
                    wlEnabled = it
                    writeSysInt(context, "zeroone_wakelock_block_enabled", if (it) 1 else 0)
                }
            }
        }
        if (wlEnabled) {
            item(key = "sec_wakelocks") {
                HubGroup(stringResource(R.string.sec2_wl_title)) {
                    if (wakelocks.isEmpty()) HubNoteRow(stringResource(R.string.sec2_wl_empty))
                    wakelocks.take(15).forEach { wl ->
                        HubToggleRow(
                            title = wl.tag,
                            summary = stringResource(R.string.sec2_wl_line, wl.pkg, wl.count, wl.blocked),
                            checked = wl.tag in blockedTags,
                        ) { on ->
                            blockedTags = if (on) blockedTags + wl.tag else blockedTags - wl.tag
                            writeSysString(context, "zeroone_wakelock_block_tags", blockedTags.joinToString("|"))
                        }
                    }
                }
            }
        }
    }
}

/**
 * ZeroOneSmartSystemService sets the DNS when the network changes; this is for the network in use
 * now, and only when it is of the kind the choice is for.
 */
private fun applyDnsNow(context: Context, host: String, transport: Int) {
    if (host.isEmpty()) return
    val cr = context.contentResolver
    runCatching {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return
        if (!caps.hasTransport(transport)) return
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
