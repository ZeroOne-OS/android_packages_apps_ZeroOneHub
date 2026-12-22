/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.data

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.UserHandle
import android.util.Log
import androidx.compose.runtime.Immutable
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.IDN
import java.net.URL
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import org.zeroone.hub.AdBlockJob

/**
 * Ad blocking for the whole phone. The filter itself is in netd (system/netd server/DnsFilter.cpp),
 * where every app's names are looked up. This side keeps the settings, loads the lists and leaves
 * both for netd in [DIR]; netd leaves today's numbers and the record there. netd ignores a file it
 * cannot use, so a mistake here means "not blocked", never "no internet".
 */
object AdBlock {
    private const val TAG = "ZeroOneAdBlock"
    private const val PREFS = "zeroone_adblock"
    private const val KEY_STATE = "state"

    private val DIR = File("/data/misc/zeroone_dnsfilter")
    private const val CONFIG = "config"
    private const val LIST = "list.bin"
    private const val ASK = "ask"
    private const val STATS = "stats"

    private const val JOB_DAILY = 0x01F3
    private const val JOB_RETRY = 0x01F4

    private const val TIMEOUT_MS = 20_000
    private const val MAX_LIST_BYTES = 60L * 1024 * 1024
    private const val MAX_NAMES = 3_000_000
    /** Less than this in one of our own lists means that something else came back. */
    private const val MIN_NAMES = 10_000

    const val LIGHT = 0
    const val BALANCED = 1
    const val STRICT = 2

    // HaGeZi's lists (GPL-3.0), loaded by the phone. Some providers block the first address.
    private val SOURCES = listOf("light", "multi", "pro").map { name ->
        listOf(
            "https://raw.githubusercontent.com/hagezi/dns-blocklists/main/wildcard/$name-onlydomains.txt",
            "https://cdn.jsdelivr.net/gh/hagezi/dns-blocklists@latest/wildcard/$name-onlydomains.txt",
        )
    }

    /** Servers that browsers and apps ask on their own, past the phone's look-up and its filter. */
    private val WAYS = listOf(
        // Firefox takes the absence of this one as "leave the look-up to the phone"
        "use-application-dns.net",
        "dns.google", "cloudflare-dns.com", "one.one.one.one", "quad9.net", "opendns.com",
        "nextdns.io", "cleanbrowsing.org", "adguard-dns.com", "dns.adguard.com", "doh.dns.sb",
        "freedns.controld.com", "dns.mullvad.net",
    )

    @Immutable
    data class Rule(val name: String, val block: Boolean)

    @Immutable
    data class State(
        val on: Boolean = false,
        /** Milliseconds, 0 when not paused. */
        val pausedUntil: Long = 0,
        val level: Int = BALANCED,
        val closeWays: Boolean = true,
        val vpn: Boolean = true,
        val record: Boolean = true,
        val auto: Boolean = true,
        /** Packages that are left alone. */
        val exempt: Set<String> = emptySet(),
        val rules: List<Rule> = emptyList(),
        /** The user's own lists, and those that did not load last time. */
        val lists: List<String> = emptyList(),
        val badLists: Set<String> = emptySet(),
        val updated: Long = 0,
        val names: Int = 0,
        val failed: Boolean = false,
    ) {
        fun paused(now: Long = System.currentTimeMillis()) = on && now < pausedUntil
        fun allowed(name: String) = rules.any { !it.block && it.name == name }
    }

    @Immutable
    data class Blocked(val time: Long, val uid: Int, val count: Int, val name: String)

    @Immutable
    data class Stats(val total: Long = 0, val blocked: Long = 0, val record: List<Blocked> = emptyList())

    private val states = MutableStateFlow<State?>(null)
    private val loading = MutableStateFlow(false)

    /** Whether the lists are being loaded right now. */
    val updating: StateFlow<Boolean> = loading.asStateFlow()

    // Keeps the files in the order of the changes
    private val writer = Executors.newSingleThreadExecutor { Thread(it, "AdBlockWriter") }
    private var again = false

    fun state(context: Context): StateFlow<State?> {
        current(context)
        return states.asStateFlow()
    }

    @Synchronized
    fun current(context: Context): State = states.value ?: run {
        val text = prefs(context).getString(KEY_STATE, null)
        val read = text?.let { runCatching { parse(JSONObject(it)) }.getOrNull() } ?: State()
        states.value = read
        read
    }

    /** Changes the settings and hands them to netd. */
    @Synchronized
    fun edit(context: Context, change: (State) -> State) {
        val app = context.applicationContext
        val new = change(current(app))
        if (new == states.value) return
        states.value = new
        prefs(app).edit().putString(KEY_STATE, json(new).toString()).apply()
        writer.execute { runCatching { writeConfig(app) }.onFailure { Log.e(TAG, "Settings not written", it) } }
        schedule(app)
    }

    /** After a start: app ids can have changed, and the job may be gone. */
    fun restore(context: Context) {
        val app = context.applicationContext
        if (prefs(app).getString(KEY_STATE, null) == null) return // never used
        writer.execute { runCatching { writeConfig(app) }.onFailure { Log.e(TAG, "Settings not written", it) } }
        schedule(app)
    }

    fun setOn(context: Context, on: Boolean) {
        edit(context) { it.copy(on = on, pausedUntil = 0) }
        if (on && current(context).names == 0) update(context)
    }

    fun setLevel(context: Context, level: Int) {
        if (current(context).level == level) return
        edit(context) { it.copy(level = level) }
        if (current(context).on || current(context).names > 0) update(context)
    }

    fun pause(context: Context, until: Long) = edit(context) { it.copy(pausedUntil = until) }

    /** Six in the morning, today's or the next one. */
    fun tomorrow(): Long = Calendar.getInstance().run {
        val now = timeInMillis
        set(Calendar.HOUR_OF_DAY, 6)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        if (timeInMillis <= now) add(Calendar.DAY_OF_YEAR, 1)
        timeInMillis
    }

    fun setExempt(context: Context, pkg: String, exempt: Boolean) =
        edit(context) { it.copy(exempt = if (exempt) it.exempt + pkg else it.exempt - pkg) }

    fun setRule(context: Context, name: String, block: Boolean) =
        edit(context) { s -> s.copy(rules = listOf(Rule(name, block)) + s.rules.filter { it.name != name }) }

    fun removeRule(context: Context, name: String) =
        edit(context) { s -> s.copy(rules = s.rules.filter { it.name != name }) }

    fun addList(context: Context, url: String) {
        edit(context) { if (url in it.lists) it else it.copy(lists = it.lists + url) }
        update(context)
    }

    fun removeList(context: Context, url: String) {
        edit(context) { it.copy(lists = it.lists - url, badLists = it.badLists - url) }
        if (current(context).names > 0) update(context)
    }

    /** What the user typed as a name, or null when it is none. Accepts a pasted link. */
    fun nameOf(input: String): String? {
        val host = input.trim().substringAfter("://").substringBefore('/').substringBefore('?')
            .substringAfterLast('@').substringBefore(':').removePrefix("*.").trimEnd('.')
        if (host.isEmpty()) return null
        return cleanName(runCatching { IDN.toASCII(host) }.getOrDefault(host))
    }

    /** Lower case, or null when [raw] is not a host name with a dot. */
    private fun cleanName(raw: String): String? {
        if (raw.length !in 3..253 || raw[0] == '.' || raw[raw.length - 1] == '.') return null
        var dots = 0
        var letterInLast = false
        var before = '.'
        val out = CharArray(raw.length)
        for (i in raw.indices) {
            var c = raw[i]
            if (c in 'A'..'Z') c += 32
            when (c) {
                '.' -> {
                    if (before == '.') return null
                    dots++
                    letterInLast = false
                }
                in 'a'..'z' -> letterInLast = true
                in '0'..'9', '-', '_' -> Unit
                else -> return null
            }
            out[i] = c
            before = c
        }
        // An address made of numbers is not a name
        return if (dots > 0 && letterInLast) String(out) else null
    }

    /** The name in one line of a list: plain names, hosts files and "||name^" are understood. */
    internal fun nameInLine(line: String): String? {
        val s = line.trim()
        if (s.isEmpty() || s[0] == '#' || s[0] == '!' || s[0] == '[' || s.startsWith("@@")) return null
        if (s.startsWith("||")) {
            // Rules with conditions or paths are for a browser, not for names
            if (!s.endsWith("^")) return null
            return cleanName(s.substring(2, s.length - 1).removePrefix("*."))
        }
        // Only a "#" after a space starts a comment: "example.com##.ad" is a rule for a browser
        val words = s.split(' ', '\t').filter { it.isNotEmpty() }.takeWhile { it[0] != '#' }
        val word = when {
            words.isEmpty() -> return null
            words.size == 1 -> words[0]
            words[0] == "0.0.0.0" || words[0] == "127.0.0.1" || words[0] == "::" || words[0] == "::1" -> words[1]
            else -> return null
        }
        return cleanName(word.removePrefix("*.").trimEnd('.'))?.takeIf { it != "localhost.localdomain" }
    }

    /** FNV-1a, the same as hashName in netd's DnsFilter.cpp. */
    internal fun hash(name: String): Long {
        var h = FNV_START
        for (c in name) h = (h xor c.code.toLong()) * FNV_PRIME
        return h
    }

    private const val FNV_START = -0x340d631b7bdddcdbL // 0xcbf29ce484222325
    private const val FNV_PRIME = 0x100000001b3L

    // --- Lists -------------------------------------------------------------------------------

    /** Loads the lists in the background; asked again meanwhile, it goes once more afterwards. */
    fun update(context: Context) {
        val app = context.applicationContext
        synchronized(this) {
            if (loading.value) {
                again = true
                return
            }
            loading.value = true
        }
        thread(name = "AdBlockUpdate") { updateLoop(app) }
    }

    /** The same for the job, on its thread. False when it should be tried again. */
    fun updateNow(context: Context): Boolean {
        synchronized(this) {
            if (loading.value) return true
            loading.value = true
        }
        return updateLoop(context.applicationContext)
    }

    private fun updateLoop(app: Context): Boolean {
        while (true) {
            synchronized(this) { again = false }
            val ok = runCatching { build(app) }.onFailure { Log.w(TAG, "The lists were not updated", it) }.isSuccess
            if (!ok) edit(app) { it.copy(failed = true) }
            synchronized(this) {
                if (!again) {
                    loading.value = false
                    return ok
                }
            }
        }
    }

    private class Names {
        var data = LongArray(1 shl 18)
        var size = 0

        fun add(h: Long) {
            if (size >= MAX_NAMES) return
            if (size == data.size) data = data.copyOf(size * 2)
            // Flipped, so that sorting as signed numbers gives the unsigned order netd expects
            data[size++] = h xor Long.MIN_VALUE
        }
    }

    private fun build(app: Context) {
        val s = current(app)
        val names = Names()
        var error: Throwable? = null
        val got = SOURCES[s.level.coerceIn(0, SOURCES.lastIndex)].any { url ->
            val before = names.size
            runCatching {
                load(url, names)
                if (names.size - before < MIN_NAMES) throw IOException("only ${names.size - before} names")
            }.onFailure {
                Log.w(TAG, "$url: $it")
                error = it
                names.size = before
            }.isSuccess
        }
        if (!got) throw IOException("no source", error)

        val bad = HashSet<String>()
        for (url in s.lists) {
            val before = names.size
            runCatching {
                load(url, names)
                if (names.size == before) throw IOException("no names in it")
            }.onFailure {
                Log.w(TAG, "One of the user's lists: $it")
                names.size = before
                bad += url
            }
        }

        names.data.sort(0, names.size)
        var count = 0
        for (i in 0 until names.size) {
            if (i == 0 || names.data[i] != names.data[i - 1]) names.data[count++] = names.data[i]
        }
        val body = ByteBuffer.allocate(count * 8).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until count) body.putLong(names.data[i] xor Long.MIN_VALUE)
        val bytes = body.array()
        var sum = FNV_START
        for (b in bytes) sum = (sum xor (b.toLong() and 0xff)) * FNV_PRIME
        val head = ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN)
            .put("ZODNS001".toByteArray(Charsets.US_ASCII)).putLong(count.toLong()).putLong(sum).array()
        replace(LIST) {
            it.write(head)
            it.write(bytes)
        }
        edit(app) {
            it.copy(updated = System.currentTimeMillis(), names = count, failed = false, badLists = bad intersect it.lists.toSet())
        }
        Log.i(TAG, "$count names")
    }

    private fun load(url: String, to: Names) {
        val conn = URL(url).openConnection() as? HttpURLConnection ?: throw IOException("not a web address")
        try {
            conn.connectTimeout = TIMEOUT_MS
            conn.readTimeout = TIMEOUT_MS
            if (conn.responseCode != HttpURLConnection.HTTP_OK) throw IOException("HTTP ${conn.responseCode}")
            var left = MAX_LIST_BYTES
            conn.inputStream.bufferedReader().use { reader: BufferedReader ->
                while (true) {
                    val line = reader.readLine() ?: break
                    left -= line.length + 1
                    if (left < 0) throw IOException("too large")
                    nameInLine(line)?.let { to.add(hash(it)) }
                }
            }
        } finally {
            conn.disconnect()
        }
    }

    // --- Files for netd ----------------------------------------------------------------------

    private fun writeConfig(app: Context) {
        val s = current(app)
        val pm = app.packageManager
        val text = buildString {
            append("on ").append(if (s.on) 1 else 0).append('\n')
            append("vpn ").append(if (s.vpn) 1 else 0).append('\n')
            append("record ").append(if (s.record) 1 else 0).append('\n')
            append("paused ").append(s.pausedUntil / 1000).append('\n')
            for (pkg in s.exempt) {
                val uid = runCatching {
                    pm.getPackageUid(pkg, PackageManager.PackageInfoFlags.of(0L))
                }.getOrNull() ?: continue
                append("app ").append(UserHandle.getAppId(uid)).append('\n')
            }
            for (r in s.rules) append(if (r.block) "block " else "allow ").append(r.name).append('\n')
            if (s.closeWays) for (w in WAYS) append("way ").append(w).append('\n')
        }
        replace(CONFIG) { it.write(text.toByteArray(Charsets.US_ASCII)) }
    }

    /** Written beside and moved over, so that netd never sees half a file. */
    private fun replace(name: String, write: (FileOutputStream) -> Unit) {
        val fresh = File(DIR, "$name.new")
        try {
            FileOutputStream(fresh).use {
                write(it)
                it.fd.sync()
            }
            if (!fresh.renameTo(File(DIR, name))) throw IOException("$name could not be replaced")
        } finally {
            fresh.delete()
        }
    }

    /** Asks netd to write down its numbers now; they are there a moment later. */
    fun askStats() {
        runCatching { File(DIR, ASK).writeText("1") }
    }

    fun readStats(): Stats = runCatching {
        val lines = File(DIR, STATS).readLines()
        val head = lines.first().split(' ')
        val today = Calendar.getInstance().run {
            get(Calendar.YEAR) * 10000 + (get(Calendar.MONTH) + 1) * 100 + get(Calendar.DAY_OF_MONTH)
        }
        val now = head[1].toInt() == today
        Stats(
            total = if (now) head[2].toLong() else 0,
            blocked = if (now) head[3].toLong() else 0,
            record = lines.drop(1).mapNotNull { line ->
                val p = line.split(' ')
                if (p.size < 4) return@mapNotNull null
                Blocked(p[0].toLong() * 1000, p[1].toInt(), p[2].toInt(), p[3])
            }.asReversed(),
        )
    }.getOrDefault(Stats())

    // --- Keeping it up to date ---------------------------------------------------------------

    private fun schedule(context: Context) {
        val s = current(context)
        val scheduler = context.getSystemService(JobScheduler::class.java) ?: return
        val component = ComponentName(context, AdBlockJob::class.java)
        if (!s.on || !s.auto) {
            scheduler.cancel(JOB_DAILY)
            scheduler.cancel(JOB_RETRY)
            return
        }
        if (scheduler.getPendingJob(JOB_DAILY) == null) {
            scheduler.schedule(
                JobInfo.Builder(JOB_DAILY, component)
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_UNMETERED)
                    .setPeriodic(TimeUnit.DAYS.toMillis(1))
                    .setPersisted(true)
                    .build(),
            )
        }
        if (!s.failed) {
            scheduler.cancel(JOB_RETRY)
        } else if (scheduler.getPendingJob(JOB_RETRY) == null) {
            scheduler.schedule(
                JobInfo.Builder(JOB_RETRY, component)
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_UNMETERED)
                    .setMinimumLatency(TimeUnit.MINUTES.toMillis(30))
                    .setPersisted(true)
                    .build(),
            )
        }
    }

    // --- Storage -----------------------------------------------------------------------------

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun json(s: State) = JSONObject()
        .put("on", s.on).put("pausedUntil", s.pausedUntil).put("level", s.level)
        .put("closeWays", s.closeWays).put("vpn", s.vpn).put("record", s.record).put("auto", s.auto)
        .put("exempt", JSONArray(s.exempt.toList()))
        .put("allow", JSONArray(s.rules.filter { !it.block }.map { it.name }))
        .put("block", JSONArray(s.rules.filter { it.block }.map { it.name }))
        .put("lists", JSONArray(s.lists)).put("badLists", JSONArray(s.badLists.toList()))
        .put("updated", s.updated).put("names", s.names).put("failed", s.failed)

    private fun parse(o: JSONObject): State {
        fun strings(key: String): List<String> {
            val a = o.optJSONArray(key) ?: return emptyList()
            return (0 until a.length()).map { a.getString(it) }
        }
        val d = State()
        return State(
            on = o.optBoolean("on", d.on),
            pausedUntil = o.optLong("pausedUntil"),
            level = o.optInt("level", d.level).coerceIn(LIGHT, STRICT),
            closeWays = o.optBoolean("closeWays", d.closeWays),
            vpn = o.optBoolean("vpn", d.vpn),
            record = o.optBoolean("record", d.record),
            auto = o.optBoolean("auto", d.auto),
            exempt = strings("exempt").toSet(),
            rules = strings("allow").map { Rule(it, false) } + strings("block").map { Rule(it, true) },
            lists = strings("lists"),
            badLists = strings("badLists").toSet(),
            updated = o.optLong("updated"),
            names = o.optInt("names"),
            failed = o.optBoolean("failed"),
        )
    }

    /** A link for a list, or null. Only encrypted ones: a changed list could block anything. */
    fun listUrl(input: String): String? {
        val s = input.trim()
        val url = runCatching { URL(s) }.getOrNull() ?: return null
        return s.takeIf { url.protocol.lowercase(Locale.ROOT) == "https" && nameOf(url.host.orEmpty()) != null }
    }
}
