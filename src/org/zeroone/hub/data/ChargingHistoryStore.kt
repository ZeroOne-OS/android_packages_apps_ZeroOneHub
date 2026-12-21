/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.data

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.BatteryManager
import android.os.Environment
import android.os.FileUtils
import android.os.Process
import android.text.format.DateFormat
import android.util.AtomicFile
import java.io.File
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import org.json.JSONArray
import org.json.JSONObject

/**
 * Reads charging telemetry recorded by [com.android.server.ZeroOneChargingHistoryRecorder]
 * from `/data/system/zeroone_charging_history.json` (both `system_server` and `com.android.settings`
 * run as `android.uid.system`), plus live readings from [BatteryManager] and optional
 * thermal-cap status from `BypassCharging`.
 */
object ChargingHistoryStore {

    private const val FILE_NAME = "zeroone_charging_history.json"
    private const val DEFAULT_THERMAL_CAP_C = 42.0f
    private const val BYPASS_FAST_MODE_ADAPTIVE = 1
    private val BYPASS_PROVIDER_URI = Uri.parse("content://dev.fakhrads.bypasscharging.control")

    data class Sample(
        val offsetSec: Int,
        val watts: Float,
        val tempC: Float,
        val level: Int,
    )

    data class Session(
        val id: Long,
        val startTime: Long,
        val endTime: Long,
        val durationSec: Int,
        val startLevel: Int,
        val endLevel: Int,
        val plugType: Int,
        val avgWatts: Float,
        val maxWatts: Float,
        val avgTempC: Float,
        val maxTempC: Float,
        val minTempC: Float,
        val maxVoltageMv: Int,
        val peakCurrentMa: Int,
        val addedMah: Int,
        val addedWh: Float,
        val thermalCapC: Float,
        val thermalCapActive: Boolean,
        val thermalThrottleEvents: Int,
        val samples: List<Sample>,
        val isLive: Boolean = false,
    ) {
        val levelGain: Int get() = (endLevel - startLevel).coerceAtLeast(0)
    }

    data class HistoryData(
        val active: Session?,
        val sessions: List<Session>,
    )

    data class LiveSnapshot(
        val isPlugged: Boolean,
        val isCharging: Boolean,
        val level: Int,
        val watts: Float,
        val tempC: Float,
        val voltageMv: Int,
        val currentMa: Int,
        val plugType: Int,
        val thermalCapC: Float,
        val thermalCapEnabled: Boolean,
        val thermalPausedNow: Boolean,
        val holdLimitPct: Int,
    )

    private fun historyFile(): File = File(Environment.getDataSystemDirectory(), FILE_NAME)

    fun load(): HistoryData {
        val file = historyFile()
        if (!file.exists()) return HistoryData(active = null, sessions = emptyList())
        return runCatching {
            val bytes = AtomicFile(file).readFully()
            val root = JSONObject(String(bytes, StandardCharsets.UTF_8))
            val active = root.optJSONObject("active")?.let { parseSession(it, isLive = true) }
            val arr = root.optJSONArray("sessions")
            val sessions = buildList {
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        arr.optJSONObject(i)?.let { obj ->
                            parseSession(obj, isLive = false)?.let { add(it) }
                        }
                    }
                }
            }
            HistoryData(active = active, sessions = sessions)
        }.getOrElse { HistoryData(active = null, sessions = emptyList()) }
    }

    /** Clears all recorded finished sessions while preserving any active ongoing charge. */
    fun clearHistory(): Boolean = runCatching {
        val file = historyFile()
        val existingActive = if (file.exists()) {
            runCatching {
                val root = JSONObject(String(AtomicFile(file).readFully(), StandardCharsets.UTF_8))
                root.optJSONObject("active")
            }.getOrNull()
        } else {
            null
        }
        val next = JSONObject().apply {
            put("version", 1)
            put("clearedAt", System.currentTimeMillis())
            if (existingActive != null) {
                put("active", existingActive)
            }
            put("sessions", JSONArray())
        }
        val atomic = AtomicFile(file)
        val fos = atomic.startWrite()
        try {
            fos.write(next.toString().toByteArray(StandardCharsets.UTF_8))
            fos.flush()
            atomic.finishWrite(fos)
            FileUtils.setPermissions(file, 432 /* 0660 */, Process.SYSTEM_UID, Process.SYSTEM_UID)
        } catch (t: Throwable) {
            atomic.failWrite(fos)
            throw t
        }
        true
    }.getOrDefault(false)

    fun readLiveSnapshot(context: Context): LiveSnapshot {
        val intent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
            ?: BatteryManager.BATTERY_STATUS_UNKNOWN
        val plugType = intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val rawLevel = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val level = if (rawLevel >= 0 && scale > 0) (rawLevel * 100 / scale).coerceIn(0, 100) else 0
        val tempTenths = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val tempC = if (tempTenths > -200 && tempTenths < 1200) tempTenths / 10f else 0f
        val voltageMv = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0

        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val rawCurrent = runCatching {
            bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) ?: 0
        }.getOrDefault(0)
        val absRaw = abs(rawCurrent)
        val currentMa = when {
            absRaw > 25_000 -> absRaw / 1000
            absRaw > 0 -> absRaw
            else -> 0
        }.let { if (it in 1..35_000) it else 0 }

        val isPlugged = plugType != 0
        val isCharging = isPlugged && status == BatteryManager.BATTERY_STATUS_CHARGING
        val volts = if (voltageMv > 1000) voltageMv / 1000f else voltageMv.toFloat()
        val watts = if (isCharging && volts > 0f && currentMa > 0) {
            val w = volts * (currentMa / 1000f)
            if (w in 0.5f..240f) (w * 10f).roundToInt() / 10f else 0f
        } else {
            0f
        }

        // Optional live thermal-cap & hold state from BypassCharging (gracefully absent on other devices)
        var thermalCapC = DEFAULT_THERMAL_CAP_C
        var thermalCapEnabled = false
        var thermalPausedNow = false
        var holdLimitPct = -1
        runCatching {
            if (context.packageManager.resolveContentProvider(BYPASS_PROVIDER_URI.authority!!, 0) != null) {
                val res = context.contentResolver.call(BYPASS_PROVIDER_URI, "state", null, null)
                if (res != null) {
                    val fastMode = res.getInt("fast_mode", 0)
                    val adaptiveOn = fastMode == BYPASS_FAST_MODE_ADAPTIVE
                    val tempPauseEnabled = res.getBoolean("temp_pause_enabled", false)
                    val adaptivePaused = res.getBoolean("adaptive_paused", false)
                    val tempPaused = res.getBoolean("temp_paused", false)
                    if (adaptiveOn) {
                        thermalCapC = 42.0f
                        thermalCapEnabled = true
                    } else if (tempPauseEnabled) {
                        thermalCapC = 43.0f
                        thermalCapEnabled = true
                    }
                    thermalPausedNow = adaptivePaused || tempPaused
                    if (res.getBoolean("holding", false)) {
                        holdLimitPct = res.getInt("active_limit", -1)
                    }
                }
            }
        }

        return LiveSnapshot(
            isPlugged = isPlugged,
            isCharging = isCharging,
            level = level,
            watts = watts,
            tempC = tempC,
            voltageMv = voltageMv,
            currentMa = if (isCharging) currentMa else 0,
            plugType = plugType,
            thermalCapC = thermalCapC,
            thermalCapEnabled = thermalCapEnabled,
            thermalPausedNow = thermalPausedNow,
            holdLimitPct = holdLimitPct,
        )
    }

    private fun parseSession(obj: JSONObject, isLive: Boolean): Session? {
        val startTime = obj.optLong("startTime", 0L)
        if (startTime <= 0L) return null
        val sampleArr = obj.optJSONArray("samples")
        val samples = buildList {
            if (sampleArr != null) {
                for (i in 0 until sampleArr.length()) {
                    val sp = sampleArr.optJSONObject(i) ?: continue
                    add(
                        Sample(
                            offsetSec = sp.optInt("t", 0),
                            watts = sp.optDouble("w", 0.0).toFloat(),
                            tempC = sp.optDouble("c", 0.0).toFloat(),
                            level = sp.optInt("l", 0),
                        )
                    )
                }
            }
        }
        return Session(
            id = obj.optLong("id", startTime),
            startTime = startTime,
            endTime = obj.optLong("endTime", startTime),
            durationSec = obj.optInt("durationSec", 0).coerceAtLeast(0),
            startLevel = obj.optInt("startLevel", 0).coerceIn(0, 100),
            endLevel = obj.optInt("endLevel", 0).coerceIn(0, 100),
            plugType = obj.optInt("plugType", BatteryManager.BATTERY_PLUGGED_AC),
            avgWatts = obj.optDouble("avgWatts", 0.0).toFloat(),
            maxWatts = obj.optDouble("maxWatts", 0.0).toFloat(),
            avgTempC = obj.optDouble("avgTempC", 0.0).toFloat(),
            maxTempC = obj.optDouble("maxTempC", 0.0).toFloat(),
            minTempC = obj.optDouble("minTempC", 0.0).toFloat(),
            maxVoltageMv = obj.optInt("maxVoltageMv", 0),
            peakCurrentMa = obj.optInt("peakCurrentMa", 0),
            addedMah = obj.optInt("addedMah", 0),
            addedWh = obj.optDouble("addedWh", 0.0).toFloat(),
            thermalCapC = obj.optDouble("thermalCapC", DEFAULT_THERMAL_CAP_C.toDouble()).toFloat(),
            thermalCapActive = obj.optBoolean("thermalCapActive", false),
            thermalThrottleEvents = obj.optInt("thermalThrottleEvents", 0),
            samples = samples,
            isLive = isLive,
        )
    }

    fun formatDuration(seconds: Int, compact: Boolean = false): String {
        val s = seconds.coerceAtLeast(0)
        val hours = s / 3600
        val mins = (s % 3600) / 60
        val secs = s % 60
        return when {
            hours > 0 && compact -> "${hours}h ${mins}m"
            hours > 0 -> "${hours}h ${mins}m"
            mins > 0 && compact -> "${mins} min"
            mins > 0 -> "${mins}m ${secs}s"
            else -> "${secs}s"
        }
    }

    fun formatShortDate(timestampMs: Long): String {
        val fmt = SimpleDateFormat("MMM d", Locale.getDefault())
        return fmt.format(Date(timestampMs))
    }

    fun formatSessionTimestamp(context: Context, timestampMs: Long, todayWord: String, yesterdayWord: String): String {
        val timeStr = DateFormat.getTimeFormat(context).format(Date(timestampMs))
        val target = Calendar.getInstance().apply { timeInMillis = timestampMs }
        val today = Calendar.getInstance()
        val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        return when {
            isSameDay(target, today) -> "$todayWord, $timeStr"
            isSameDay(target, yesterday) -> "$yesterdayWord, $timeStr"
            else -> "${formatShortDate(timestampMs)}, $timeStr"
        }
    }

    private fun isSameDay(a: Calendar, b: Calendar): Boolean =
        a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
            a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
}
