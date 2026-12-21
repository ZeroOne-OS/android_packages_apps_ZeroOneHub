/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.data

import android.app.AppOpsManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Environment
import android.os.FileUtils
import android.os.Process
import android.os.SystemClock
import android.provider.Settings
import android.util.AtomicFile
import java.io.File
import java.nio.charset.StandardCharsets
import org.json.JSONArray
import org.json.JSONObject

/** Lightweight app descriptor shared by ZeroOneHub per-app control screens. */
data class ManagedAppInfo(
    val packageName: String,
    val label: String,
    val uid: Int,
    val isSystem: Boolean,
    val icon: Drawable?,
)

object ZeroOneAppLoader {
    private val PROTECTED = setOf(
        "android",
        "com.android.systemui",
        "com.android.settings",
        "com.android.launcher3",
        "com.android.phone",
    )

    fun loadUserApps(context: Context, includeUpdatedSystem: Boolean = true): List<ManagedAppInfo> {
        val pm = context.packageManager
        val installed = runCatching {
            pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0L))
        }.getOrDefault(emptyList())
        return installed.mapNotNull { ai ->
            val pkg = ai.packageName
            if (pkg in PROTECTED) return@mapNotNull null
            val isSys = (ai.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val isUpdatedSys = (ai.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
            val hasLaunch = pm.getLaunchIntentForPackage(pkg) != null
            if (isSys && !(includeUpdatedSystem && isUpdatedSys && hasLaunch)) return@mapNotNull null
            val label = runCatching { pm.getApplicationLabel(ai).toString() }.getOrDefault(pkg)
            val icon = runCatching { pm.getApplicationIcon(ai) }.getOrNull()
            ManagedAppInfo(
                packageName = pkg,
                label = label,
                uid = ai.uid,
                isSystem = isSys,
                icon = icon,
            )
        }.sortedBy { it.label.lowercase() }
    }
}

// ==================== 1. IDLE DRAIN & DEEP SLEEP STORE ====================

object IdleDrainStore {
    private const val FILE_NAME = "zeroone_idle_drain.json"

    data class IdleSession(
        val id: Long,
        val startTime: Long,
        val endTime: Long,
        val durationSec: Int,
        val awakeSec: Int,
        val deepSleepSec: Int,
        val deepSleepPct: Float,
        val startLevel: Int,
        val endLevel: Int,
        val levelDrop: Int,
        val drainPerHourPct: Float,
        val drainMah: Int,
        val avgTempC: Float,
        val maxTempC: Float,
        val plugInterrupted: Boolean,
    )

    data class BootSleepStats(
        val totalUptimeSec: Long,
        val awakeSec: Long,
        val deepSleepSec: Long,
        val deepSleepPct: Float,
    )

    private fun file(): File = File(Environment.getDataSystemDirectory(), FILE_NAME)

    fun readBootSleepStats(): BootSleepStats {
        val elapsedSec = (SystemClock.elapsedRealtime() / 1000L).coerceAtLeast(1L)
        val awakeSec = (SystemClock.uptimeMillis() / 1000L).coerceIn(0L, elapsedSec)
        val deepSec = (elapsedSec - awakeSec).coerceAtLeast(0L)
        val pct = (deepSec * 100f) / elapsedSec.toFloat()
        return BootSleepStats(elapsedSec, awakeSec, deepSec, pct)
    }

    fun load(): List<IdleSession> {
        val f = file()
        if (!f.exists()) return emptyList()
        return runCatching {
            val root = JSONObject(String(AtomicFile(f).readFully(), StandardCharsets.UTF_8))
            val arr = root.optJSONArray("sessions") ?: return emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val start = o.optLong("startTime", 0L)
                    if (start <= 0L) continue
                    add(
                        IdleSession(
                            id = o.optLong("id", start),
                            startTime = start,
                            endTime = o.optLong("endTime", start),
                            durationSec = o.optInt("durationSec", 0),
                            awakeSec = o.optInt("awakeSec", 0),
                            deepSleepSec = o.optInt("deepSleepSec", 0),
                            deepSleepPct = o.optDouble("deepSleepPct", 0.0).toFloat(),
                            startLevel = o.optInt("startLevel", 0),
                            endLevel = o.optInt("endLevel", 0),
                            levelDrop = o.optInt("levelDrop", 0),
                            drainPerHourPct = o.optDouble("drainPerHourPct", 0.0).toFloat(),
                            drainMah = o.optInt("drainMah", 0),
                            avgTempC = o.optDouble("avgTempC", 0.0).toFloat(),
                            maxTempC = o.optDouble("maxTempC", 0.0).toFloat(),
                            plugInterrupted = o.optBoolean("plugInterrupted", false),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun clear(): Boolean = writeAtomicJson(
        file(),
        JSONObject().apply {
            put("version", 1)
            put("clearedAt", System.currentTimeMillis())
            put("sessions", JSONArray())
        },
    )
}

// ==================== 2. HOTSPOT GUARD STORE ====================

object HotspotGuardStore {
    private const val FILE_NAME = "zeroone_hotspot_state.json"

    data class LiveHotspotState(
        val active: Boolean,
        val startedAt: Long,
        val sessionBytes: Long,
        val clientCount: Int,
        val clients: List<String>,
    )

    fun loadLive(): LiveHotspotState {
        val f = File(Environment.getDataSystemDirectory(), FILE_NAME)
        if (!f.exists()) return LiveHotspotState(false, 0L, 0L, 0, emptyList())
        return runCatching {
            val j = JSONObject(String(AtomicFile(f).readFully(), StandardCharsets.UTF_8))
            val arr = j.optJSONArray("clients")
            val clients = buildList {
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        arr.optString(i).takeIf { it.isNotBlank() }?.let { add(it) }
                    }
                }
            }
            LiveHotspotState(
                active = j.optBoolean("active", false),
                startedAt = j.optLong("startedAt", 0L),
                sessionBytes = j.optLong("sessionBytes", 0L),
                clientCount = j.optInt("clientCount", clients.size),
                clients = clients,
            )
        }.getOrElse { LiveHotspotState(false, 0L, 0L, 0, emptyList()) }
    }
}

// ==================== 3. ZEROFREEZE STORE ====================

object ZeroFreezeStore {
    private const val FILE_NAME = "zeroone_freeze_state.json"

    data class FreezeStatus(
        val lastFreezeAt: Long,
        val lastFrozenCount: Int,
        val manual: Boolean,
    )

    fun loadStatus(): FreezeStatus? {
        val f = File(Environment.getDataSystemDirectory(), FILE_NAME)
        if (!f.exists()) return null
        return runCatching {
            val j = JSONObject(String(AtomicFile(f).readFully(), StandardCharsets.UTF_8))
            val at = j.optLong("lastFreezeAt", 0L)
            if (at <= 0L) null
            else FreezeStatus(at, j.optInt("lastFrozenCount", 0), j.optBoolean("manual", false))
        }.getOrNull()
    }
}

// ==================== 4. AUTO-START / BACKGROUND APPOPS STORE ====================

object AutoStartStore {
    fun isBackgroundRestricted(context: Context, uid: Int, pkg: String): Boolean {
        val ops = context.getSystemService(AppOpsManager::class.java) ?: return false
        return runCatching {
            val mode = ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_RUN_ANY_IN_BACKGROUND, uid, pkg)
            mode == AppOpsManager.MODE_IGNORED || mode == AppOpsManager.MODE_ERRORED
        }.getOrDefault(false)
    }

    fun setBackgroundRestricted(context: Context, uid: Int, pkg: String, restricted: Boolean) {
        val ops = context.getSystemService(AppOpsManager::class.java) ?: return
        val mode = if (restricted) AppOpsManager.MODE_IGNORED else AppOpsManager.MODE_ALLOWED
        runCatching {
            ops.setMode(AppOpsManager.OPSTR_RUN_ANY_IN_BACKGROUND, uid, pkg, mode)
        }
        runCatching {
            ops.setMode(AppOpsManager.OPSTR_RUN_IN_BACKGROUND, uid, pkg, mode)
        }
    }
}

// ==================== 5. NOTIFICATION VAULT STORE ====================

object NotifVaultStore {
    private const val FILE_NAME = "zeroone_notif_vault.json"

    data class Entry(
        val id: Long,
        val pkg: String,
        val key: String,
        val title: String,
        val text: String,
        val conversation: String,
        val timestamp: Long,
        val retracted: Boolean,
        val retractedAt: Long,
        val pinned: Boolean,
    )

    private fun file(): File = File(Environment.getDataSystemDirectory(), FILE_NAME)

    fun load(): List<Entry> {
        val f = file()
        if (!f.exists()) return emptyList()
        return runCatching {
            val root = JSONObject(String(AtomicFile(f).readFully(), StandardCharsets.UTF_8))
            val arr = root.optJSONArray("entries") ?: return emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val pkg = o.optString("pkg", "")
                    if (pkg.isEmpty()) continue
                    add(
                        Entry(
                            id = o.optLong("id", o.optLong("timestamp", 0L)),
                            pkg = pkg,
                            key = o.optString("key", ""),
                            title = o.optString("title", ""),
                            text = o.optString("text", ""),
                            conversation = o.optString("conversation", ""),
                            timestamp = o.optLong("timestamp", 0L),
                            retracted = o.optBoolean("retracted", false),
                            retractedAt = o.optLong("retractedAt", 0L),
                            pinned = o.optBoolean("pinned", false),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun togglePin(id: Long): List<Entry> {
        val updated = load().map { if (it.id == id) it.copy(pinned = !it.pinned) else it }
        save(updated, clearedAt = 0L)
        return updated
    }

    fun deleteEntry(id: Long): List<Entry> {
        val updated = load().filterNot { it.id == id }
        save(updated, clearedAt = 0L)
        return updated
    }

    fun clearUnpinned(): List<Entry> {
        val kept = load().filter { it.pinned }
        save(kept, clearedAt = System.currentTimeMillis())
        return kept
    }

    private fun save(entries: List<Entry>, clearedAt: Long) {
        val root = JSONObject().apply {
            put("version", 1)
            if (clearedAt > 0L) put("clearedAt", clearedAt)
            val arr = JSONArray()
            entries.forEach { e ->
                arr.put(
                    JSONObject().apply {
                        put("id", e.id)
                        put("pkg", e.pkg)
                        put("key", e.key)
                        put("title", e.title)
                        put("text", e.text)
                        put("conversation", e.conversation)
                        put("timestamp", e.timestamp)
                        put("retracted", e.retracted)
                        put("retractedAt", e.retractedAt)
                        put("pinned", e.pinned)
                    }
                )
            }
            put("entries", arr)
        }
        writeAtomicJson(file(), root)
    }
}

// ==================== 6. SMART CLIPBOARD HISTORY STORE ====================

object ClipboardHistoryStore {
    private const val FILE_NAME = "zeroone_clipboard_history.json"

    data class ClipItem(
        val id: Long,
        val text: String,
        val pkg: String,
        val timestamp: Long,
        val pinned: Boolean,
    )

    private fun file(): File = File(Environment.getDataSystemDirectory(), FILE_NAME)

    fun load(): List<ClipItem> {
        val f = file()
        if (!f.exists()) return emptyList()
        return runCatching {
            val root = JSONObject(String(AtomicFile(f).readFully(), StandardCharsets.UTF_8))
            val arr = root.optJSONArray("items") ?: return emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val txt = o.optString("text", "")
                    if (txt.isEmpty()) continue
                    add(
                        ClipItem(
                            id = o.optLong("id", txt.hashCode().toLong()),
                            text = txt,
                            pkg = o.optString("pkg", ""),
                            timestamp = o.optLong("timestamp", 0L),
                            pinned = o.optBoolean("pinned", false),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun copyToClipboard(context: Context, text: String) {
        val cm = context.getSystemService(ClipboardManager::class.java) ?: return
        runCatching { cm.setPrimaryClip(ClipData.newPlainText("ZeroOne", text)) }
    }

    fun addPinnedTemplate(text: String): List<ClipItem> {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return load()
        val now = System.currentTimeMillis()
        val next = buildList {
            add(ClipItem(now xor trimmed.hashCode().toLong(), trimmed, "template", now, pinned = true))
            addAll(load().filterNot { it.text == trimmed })
        }
        save(next)
        return next
    }

    fun togglePin(id: Long): List<ClipItem> {
        val next = load().map { if (it.id == id) it.copy(pinned = !it.pinned) else it }
        save(next)
        return next
    }

    fun delete(id: Long): List<ClipItem> {
        val next = load().filterNot { it.id == id }
        save(next)
        return next
    }

    fun clearUnpinned(): List<ClipItem> {
        val kept = load().filter { it.pinned }
        save(kept)
        return kept
    }

    private fun save(items: List<ClipItem>) {
        val root = JSONObject().apply {
            put("version", 1)
            val arr = JSONArray()
            items.forEach { c ->
                arr.put(
                    JSONObject().apply {
                        put("id", c.id)
                        put("text", c.text)
                        put("pkg", c.pkg)
                        put("timestamp", c.timestamp)
                        put("pinned", c.pinned)
                    }
                )
            }
            put("items", arr)
        }
        writeAtomicJson(file(), root)
    }
}

// ==================== 7. PRIVACY RADAR STORE ====================

object PrivacyRadarStore {
    enum class Category { CAMERA, MIC, LOCATION, CLIPBOARD, CONTACTS, SMS }

    data class AccessEvent(
        val packageName: String,
        val appLabel: String,
        val uid: Int,
        val category: Category,
        val opStr: String,
        val lastAccessMs: Long,
        val isRestricted: Boolean,
    )

    private val TRACKED_OPS = listOf(
        AppOpsManager.OPSTR_CAMERA to Category.CAMERA,
        AppOpsManager.OPSTR_RECORD_AUDIO to Category.MIC,
        AppOpsManager.OPSTR_FINE_LOCATION to Category.LOCATION,
        AppOpsManager.OPSTR_COARSE_LOCATION to Category.LOCATION,
        AppOpsManager.OPSTR_READ_CLIPBOARD to Category.CLIPBOARD,
        AppOpsManager.OPSTR_READ_CONTACTS to Category.CONTACTS,
        AppOpsManager.OPSTR_READ_SMS to Category.SMS,
    )

    fun loadRecent24h(context: Context): List<AccessEvent> {
        val ops = context.getSystemService(AppOpsManager::class.java) ?: return emptyList()
        val pm = context.packageManager
        val cutoff = System.currentTimeMillis() - 86_400_000L
        val opNames = TRACKED_OPS.map { it.first }.toTypedArray()
        val opToCat = TRACKED_OPS.toMap()

        val pkgOps = runCatching { ops.getPackagesForOps(opNames) }.getOrNull() ?: return emptyList()
        val result = ArrayList<AccessEvent>()
        val seen = HashSet<String>()

        for (po in pkgOps) {
            val pkg = po.packageName ?: continue
            if (pkg == "android" || pkg == "com.android.systemui" || pkg == "com.android.settings") {
                continue
            }
            val label = runCatching {
                pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
            }.getOrDefault(pkg)

            for (entry in po.ops) {
                val opStr = entry.opStr ?: continue
                val cat = opToCat[opStr] ?: continue
                val lastTime = entry.getLastAccessTime(AppOpsManager.OP_FLAGS_ALL_TRUSTED)
                if (lastTime < cutoff) continue
                val dedup = "$pkg:${cat.name}"
                if (!seen.add(dedup)) continue
                val mode = runCatching { ops.unsafeCheckOpNoThrow(opStr, po.uid, pkg) }
                    .getOrDefault(AppOpsManager.MODE_ALLOWED)
                result.add(
                    AccessEvent(
                        packageName = pkg,
                        appLabel = label,
                        uid = po.uid,
                        category = cat,
                        opStr = opStr,
                        lastAccessMs = lastTime,
                        isRestricted = mode == AppOpsManager.MODE_IGNORED || mode == AppOpsManager.MODE_ERRORED,
                    )
                )
            }
        }
        return result.sortedByDescending { it.lastAccessMs }
    }

    fun setOpRestricted(context: Context, uid: Int, pkg: String, opStr: String, restricted: Boolean) {
        val ops = context.getSystemService(AppOpsManager::class.java) ?: return
        val mode = if (restricted) AppOpsManager.MODE_IGNORED else AppOpsManager.MODE_ALLOWED
        runCatching { ops.setMode(opStr, uid, pkg, mode) }
    }
}

// ==================== SHARED HELPERS ====================

internal fun writeAtomicJson(file: File, root: JSONObject): Boolean = runCatching {
    val atomic = AtomicFile(file)
    val fos = atomic.startWrite()
    try {
        fos.write(root.toString().toByteArray(StandardCharsets.UTF_8))
        fos.flush()
        atomic.finishWrite(fos)
        FileUtils.setPermissions(file, 432 /* 0660 */, Process.SYSTEM_UID, Process.SYSTEM_UID)
    } catch (t: Throwable) {
        atomic.failWrite(fos)
        throw t
    }
    true
}.getOrDefault(false)

internal fun readSysString(context: Context, key: String, default: String = ""): String =
    runCatching { Settings.System.getString(context.contentResolver, key) ?: default }.getOrDefault(default)

internal fun writeSysString(context: Context, key: String, value: String) {
    runCatching { Settings.System.putString(context.contentResolver, key, value) }
}

internal fun readSysInt(context: Context, key: String, default: Int = 0): Int =
    runCatching { Settings.System.getInt(context.contentResolver, key, default) }.getOrDefault(default)

internal fun writeSysInt(context: Context, key: String, value: Int) {
    runCatching { Settings.System.putInt(context.contentResolver, key, value) }
}
