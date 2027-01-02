/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.tiles

import android.app.PendingIntent
import android.content.Intent
import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import org.zeroone.hub.HubActivity
import org.zeroone.hub.R
import org.zeroone.hub.screens.Routes

/** Quick Settings tile for 1-tap ZeroOne Sleep Mode toggle. */
class SleepModeTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refresh()
    }

    override fun onClick() {
        super.onClick()
        val enabled = Settings.System.getInt(contentResolver, KEY_ENABLED, 0) == 1
        Settings.System.putInt(contentResolver, KEY_ENABLED, if (enabled) 0 else 1)
        refresh()
    }

    private fun refresh() {
        val tile = qsTile ?: return
        val enabled = Settings.System.getInt(contentResolver, KEY_ENABLED, 0) == 1
        val active = Settings.System.getInt(contentResolver, KEY_ACTIVE, 0) == 1
        val schedule = Settings.System.getString(contentResolver, KEY_SCHEDULE).orEmpty()

        tile.state = if (enabled || active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = getString(R.string.sleep_title)
        tile.subtitle = when {
            active -> getString(R.string.sleep_tile_active)
            enabled -> getString(R.string.sleep_tile_armed)
            schedule.contains("-") -> schedule
            else -> getString(R.string.state_off)
        }
        tile.updateTile()
    }

    companion object {
        private const val KEY_ENABLED = "zeroone_sleep_mode_enabled"
        private const val KEY_ACTIVE = "zeroone_sleep_mode_active"
        private const val KEY_SCHEDULE = "zeroone_sleep_mode_schedule"
    }
}

/** Quick Settings tile for 1-tap ZeroFreeze background app hibernation. */
class ZeroFreezeTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refresh(justFroze = false)
    }

    override fun onClick() {
        super.onClick()
        val pkgs = readPackages()
        if (pkgs.isEmpty()) {
            openHubPage(Routes.ZERO_FREEZE)
            return
        }
        Settings.System.putLong(contentResolver, KEY_TRIGGER, System.currentTimeMillis())
        refresh(justFroze = true)
    }

    private fun refresh(justFroze: Boolean) {
        val tile = qsTile ?: return
        val count = readPackages().size
        tile.state = if (justFroze || count > 0) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = getString(R.string.freeze_title)
        tile.subtitle = when {
            justFroze -> getString(R.string.freeze_tile_triggered, count)
            count > 0 -> getString(R.string.freeze_tile_count, count)
            else -> getString(R.string.freeze_tile_empty)
        }
        tile.updateTile()
    }

    private fun readPackages(): List<String> =
        Settings.System.getString(contentResolver, KEY_PACKAGES)
            .orEmpty()
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }

    private fun openHubPage(route: String) {
        val intent = Intent("org.zeroone.hub.OPEN")
            .putExtra(HubActivity.EXTRA_PAGE, route)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val pi = PendingIntent.getActivity(
            this,
            route.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        runCatching { startActivityAndCollapse(pi) }
    }

    companion object {
        private const val KEY_PACKAGES = "zeroone_zerofreeze_packages"
        private const val KEY_TRIGGER = "zeroone_zerofreeze_trigger"
    }
}

/** Quick Settings tile cycling Balanced -> Eco -> Turbo, or opening ZeroEngine when installed. */
class PerfProfileTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refresh()
    }

    override fun onClick() {
        super.onClick()
        val engine = org.zeroone.hub.data.ZeroEngineGames.launchIntent(this)
        if (engine != null) {
            engine.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val pi = PendingIntent.getActivity(
                this,
                org.zeroone.hub.data.ZeroEngineGames.PACKAGE.hashCode(),
                engine,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            runCatching { startActivityAndCollapse(pi) }
            return
        }
        val cur = Settings.System.getInt(contentResolver, KEY_PROFILE, 0)
        val next = (cur + 1) % 3
        Settings.System.putInt(contentResolver, KEY_PROFILE, next)
        refresh()
    }

    private fun refresh() {
        val tile = qsTile ?: return
        if (org.zeroone.hub.data.ZeroEngineGames.launchIntent(this) != null) {
            tile.state = Tile.STATE_INACTIVE
            tile.label = getString(R.string.menu_zeroengine_title)
            tile.subtitle = getString(R.string.menu_zeroengine_tile_sub)
            tile.updateTile()
            return
        }
        val cur = Settings.System.getInt(contentResolver, KEY_PROFILE, 0)
        tile.state = if (cur == 0) Tile.STATE_INACTIVE else Tile.STATE_ACTIVE
        tile.label = getString(R.string.perf_title)
        tile.subtitle = when (cur) {
            1 -> getString(R.string.perf_mode_eco)
            2 -> getString(R.string.perf_mode_turbo)
            else -> getString(R.string.perf_mode_balanced)
        }
        tile.updateTile()
    }

    companion object {
        private const val KEY_PROFILE = "zeroone_perf_profile"
    }
}

/** Quick Settings tile opening ZeroOne Smart Clipboard History / Quick Paste directly. */
class ClipboardHistoryTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        val tile = qsTile ?: return
        val enabled = Settings.System.getInt(contentResolver, KEY_ENABLED, 1) == 1
        tile.state = if (enabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = getString(R.string.clip_hist_tile_label)
        tile.subtitle = getString(
            if (enabled) R.string.clip_hist_tile_sub_on else R.string.state_off
        )
        tile.updateTile()
    }

    override fun onClick() {
        super.onClick()
        val intent = Intent("org.zeroone.hub.OPEN")
            .putExtra(HubActivity.EXTRA_PAGE, Routes.CLIPBOARD_HISTORY)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val pi = PendingIntent.getActivity(
            this,
            Routes.CLIPBOARD_HISTORY.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        runCatching { startActivityAndCollapse(pi) }
    }

    companion object {
        private const val KEY_ENABLED = "zeroone_clipboard_history_enabled"
    }
}

/** Quick Settings tile cycling Private DNS: Off -> AdGuard -> Cloudflare -> Auto. */
class PrivateDnsTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refresh()
    }

    override fun onClick() {
        super.onClick()
        val cr = contentResolver
        val curMode = Settings.Global.getString(cr, Settings.Global.PRIVATE_DNS_MODE).orEmpty()
        val curHost = Settings.Global.getString(cr, Settings.Global.PRIVATE_DNS_SPECIFIER).orEmpty()
        when {
            curMode == "off" -> {
                Settings.Global.putString(cr, Settings.Global.PRIVATE_DNS_SPECIFIER, "dns.adguard-dns.com")
                Settings.Global.putString(cr, Settings.Global.PRIVATE_DNS_MODE, "hostname")
            }
            curMode == "hostname" && curHost.contains("adguard") -> {
                Settings.Global.putString(cr, Settings.Global.PRIVATE_DNS_SPECIFIER, "1dot1dot1dot1.cloudflare-dns.com")
                Settings.Global.putString(cr, Settings.Global.PRIVATE_DNS_MODE, "hostname")
            }
            curMode == "hostname" -> {
                Settings.Global.putString(cr, Settings.Global.PRIVATE_DNS_MODE, "opportunistic")
            }
            else -> {
                Settings.Global.putString(cr, Settings.Global.PRIVATE_DNS_MODE, "off")
            }
        }
        refresh()
    }

    private fun refresh() {
        val tile = qsTile ?: return
        val cr = contentResolver
        val mode = Settings.Global.getString(cr, Settings.Global.PRIVATE_DNS_MODE).orEmpty()
        val host = Settings.Global.getString(cr, Settings.Global.PRIVATE_DNS_SPECIFIER).orEmpty()
        tile.label = getString(R.string.sec_dns_title)
        tile.state = if (mode == "off") Tile.STATE_INACTIVE else Tile.STATE_ACTIVE
        tile.subtitle = when {
            mode == "off" -> getString(R.string.state_off)
            mode == "hostname" && host.contains("adguard") -> "AdGuard"
            mode == "hostname" && host.contains("cloudflare") -> "Cloudflare"
            mode == "hostname" && host.isNotBlank() -> host
            else -> getString(R.string.sec_dns_auto)
        }
        tile.updateTile()
    }
}

/** Quick Settings tile toggling Smart Pixels AMOLED battery extender. */
class SmartPixelsTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refresh()
    }

    override fun onClick() {
        super.onClick()
        val cur = Settings.System.getInt(contentResolver, "zeroone_smart_pixels_mode", 0)
        val next = if (cur == 0) 1 else 0
        Settings.System.putInt(contentResolver, "zeroone_smart_pixels_mode", next)
        refresh()
    }

    private fun refresh() {
        val tile = qsTile ?: return
        val mode = Settings.System.getInt(contentResolver, "zeroone_smart_pixels_mode", 0)
        val pct = Settings.System.getInt(contentResolver, "zeroone_smart_pixels_pct", 25)
        tile.label = getString(R.string.daod_sp_title)
        tile.state = if (mode == 0) Tile.STATE_INACTIVE else Tile.STATE_ACTIVE
        tile.subtitle = if (mode == 0) getString(R.string.state_off) else "$pct%"
        tile.updateTile()
    }
}

/** Quick Settings tile cycling Caffeine keep-awake: Off -> 5m -> 15m -> 30m -> ∞ -> Off. */
class CaffeineTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refresh()
    }

    override fun onClick() {
        super.onClick()
        val cur = Settings.System.getInt(contentResolver, KEY_CAFFEINE, 0)
        val next = when (cur) {
            0 -> 5
            5 -> 15
            15 -> 30
            30 -> -1
            else -> 0
        }
        Settings.System.putInt(contentResolver, KEY_CAFFEINE, next)
        refresh()
    }

    private fun refresh() {
        val tile = qsTile ?: return
        val mins = Settings.System.getInt(contentResolver, KEY_CAFFEINE, 0)
        tile.label = getString(R.string.caff_tile_title)
        tile.state = if (mins == 0) Tile.STATE_INACTIVE else Tile.STATE_ACTIVE
        tile.subtitle = when {
            mins == 0 -> getString(R.string.state_off)
            mins < 0 -> getString(R.string.caff_tile_inf)
            else -> "${mins}m"
        }
        tile.updateTile()
    }

    companion object {
        private const val KEY_CAFFEINE = "zeroone_caffeine_minutes"
    }
}

/** Quick Settings tile toggling NFC with active Auto-Off timer indicator. */
class NfcAutoOffTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refresh()
    }

    override fun onClick() {
        super.onClick()
        val nfc = runCatching { android.nfc.NfcAdapter.getDefaultAdapter(this) }.getOrNull()
        if (nfc == null) {
            refresh()
            return
        }
        runCatching {
            if (nfc.isEnabled) nfc.disable() else nfc.enable()
        }
        refresh()
    }

    private fun refresh() {
        val tile = qsTile ?: return
        val nfc = runCatching { android.nfc.NfcAdapter.getDefaultAdapter(this) }.getOrNull()
        tile.label = getString(R.string.nfc_tile_title)
        if (nfc == null) {
            tile.state = Tile.STATE_UNAVAILABLE
            tile.subtitle = getString(R.string.nfc_tile_unavail)
            tile.updateTile()
            return
        }
        val on = runCatching { nfc.isEnabled }.getOrDefault(false)
        val timerMin = Settings.System.getInt(contentResolver, "zeroone_nfc_auto_off_min", 0)
        tile.state = if (on) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.subtitle = when {
            !on -> getString(R.string.state_off)
            timerMin == -1 -> getString(R.string.nfc_timer_lock)
            timerMin > 0 -> getString(R.string.nfc_timer_min, timerMin)
            else -> getString(R.string.state_on)
        }
        tile.updateTile()
    }
}

/** Quick Settings tile launching the translucent Floating Quick Note scratchpad. */
class QuickNoteTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        val tile = qsTile ?: return
        tile.label = getString(R.string.qnote_title)
        tile.state = Tile.STATE_INACTIVE
        tile.subtitle = getString(R.string.qnote_tile_sub)
        tile.updateTile()
    }

    override fun onClick() {
        super.onClick()
        val intent = Intent(this, org.zeroone.hub.QuickNoteActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val pi = PendingIntent.getActivity(
            this,
            "zeroone_quick_note".hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        runCatching { startActivityAndCollapse(pi) }
    }
}

/** Quick Settings tile toggling Vehicle Motion Cues (anti-motion sickness peripheral dots). */
class MotionCuesTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refresh()
    }

    override fun onClick() {
        super.onClick()
        val cur = Settings.System.getInt(contentResolver, KEY_ENABLED, 0) == 1
        Settings.System.putInt(contentResolver, KEY_ENABLED, if (cur) 0 else 1)
        refresh()
    }

    private fun refresh() {
        val tile = qsTile ?: return
        val on = Settings.System.getInt(contentResolver, KEY_ENABLED, 0) == 1
        tile.label = getString(R.string.mc_title)
        tile.state = if (on) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.subtitle = getString(if (on) R.string.state_on else R.string.state_off)
        tile.updateTile()
    }

    companion object {
        private const val KEY_ENABLED = "zeroone_motion_cues_enabled"
    }
}
