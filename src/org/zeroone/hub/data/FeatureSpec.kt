/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.data

import android.content.ContentResolver
import android.content.Context
import android.os.SystemProperties
import android.provider.Settings
import android.util.Log
import lineageos.providers.LineageSettings
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "ZeroOneHubFeatures"

/**
 * Settings that need no screen of their own: assets/feature_pages.json. A page with a route is not
 * opened as such: its settings are rows of the page at that route. Texts are resource names ("@f_..." strings, "@fa_..." string arrays) so they follow the phone's language.
 */
object FeatureSpec {
    enum class Type { SWITCH, SLIDER, LIST, COLOR, PAGE, FLAG }

    data class Item(
        val type: Type,
        val ns: String?,
        val key: String?,
        val title: String,
        val summary: String?,
        val default: Any?,
        val min: Int = 0,
        val max: Int = 100,
        val step: Int = 1,
        val unit: String? = null,
        val entries: String? = null,
        val values: List<String> = emptyList(),
        val dependency: String? = null,
        val page: String? = null,
        /** For FLAG: the id kept in the key's JSON array of disabled ids. */
        val flag: String? = null,
        /** For FLAG: a Settings.System switch that says the same and is always written with it. */
        val also: String? = null,
    )

    data class Section(val title: String?, val items: List<Item>)

    data class Page(
        val id: String,
        val icon: String,
        val title: String,
        /** The Subject it belongs to, by its id. */
        val subject: String,
        /** Where its settings are shown, when that is not a page of their own. */
        val route: String?,
        val sections: List<Section>,
    )

    @Volatile private var cache: List<Page>? = null

    fun pages(context: Context): List<Page> =
        cache ?: load(context).also { cache = it }

    fun page(context: Context, id: String): Page? = pages(context).firstOrNull { it.id == id }

    /** The setting with this key, wherever it is; null when this system does not have it. */
    fun item(context: Context, key: String): Item? =
        pages(context).firstNotNullOfOrNull { p ->
            p.sections.firstNotNullOfOrNull { s -> s.items.firstOrNull { it.key == key && it.type != Type.PAGE } }
        }

    private fun load(context: Context): List<Page> =
        runCatching {
            val json = context.assets.open("feature_pages.json").bufferedReader().use { it.readText() }
            val pages = JSONObject(json).getJSONArray("pages")
            (0 until pages.length()).map { i ->
                val p = pages.getJSONObject(i)
                Page(
                    id = p.getString("id"),
                    icon = p.optString("icon"),
                    title = p.optString("title"),
                    subject = p.optString("subject"),
                    route = p.optString("route").ifEmpty { null },
                    sections = p.getJSONArray("sections").let { ss ->
                        (0 until ss.length()).map { j ->
                            val s = ss.getJSONObject(j)
                            Section(s.optString("title").ifEmpty { null }.takeIf { !s.isNull("title") }, items(context, s.getJSONArray("items")))
                        }
                    },
                )
            }
        }.onFailure { Log.e(TAG, "Cannot read feature_pages.json", it) }.getOrDefault(emptyList())

    private fun items(context: Context, a: JSONArray): List<Item> = (0 until a.length()).mapNotNull { k ->
        val o = a.getJSONObject(k)
        val type = runCatching { Type.valueOf(o.getString("type").uppercase()) }.getOrNull() ?: return@mapNotNull null
        o.optString("requires").let { if (it.isNotEmpty() && !frameworkHas(it)) return@mapNotNull null }
        o.optString("requires_config").let { if (it.isNotEmpty() && !deviceHas(context, it)) return@mapNotNull null }
        Item(
            type = type,
            ns = o.optString("ns").ifEmpty { null },
            key = o.optString("key").ifEmpty { null },
            title = o.getString("title"),
            summary = o.optString("summary").ifEmpty { null },
            default = if (o.has("default") && !o.isNull("default")) o.get("default") else null,
            min = o.optDouble("min", 0.0).toInt(),
            max = o.optDouble("max", 100.0).toInt(),
            step = o.optDouble("step", 1.0).toInt().coerceAtLeast(1),
            unit = o.optString("unit").ifEmpty { null },
            entries = o.optString("entries").ifEmpty { null },
            values = o.optJSONArray("values")?.let { v -> (0 until v.length()).map { v.getString(it) } } ?: emptyList(),
            dependency = o.optString("dependency").ifEmpty { null },
            page = o.optString("page").ifEmpty { null },
            flag = o.optString("flag").ifEmpty { null },
            also = o.optString("also").ifEmpty { null },
        )
    }

    /**
     * Whether the framework knows this Settings.System constant. The Hub is built for more than one
     * Android release, and a switch for a feature that only the newer one has would do nothing.
     */
    internal fun frameworkHas(constant: String): Boolean =
        runCatching { Settings.System::class.java.getField(constant) }.isSuccess

    /** Whether this bool of the framework's config.xml, which the device sets, is true. */
    private fun deviceHas(context: Context, config: String): Boolean {
        val id = context.resources.getIdentifier(config, "bool", "android")
        return id != 0 && context.resources.getBoolean(id)
    }

    /** "@f_name" -> the string, "@fa_name" -> the array; anything else is shown as is. */
    fun text(context: Context, ref: String?): String? {
        if (ref == null) return null
        if (!ref.startsWith("@")) return ref
        val id = context.resources.getIdentifier(ref.substring(1), "string", context.packageName)
        return if (id == 0) null else context.getString(id)
    }

    fun array(context: Context, ref: String?): List<String> {
        if (ref == null || !ref.startsWith("@")) return emptyList()
        val id = context.resources.getIdentifier(ref.substring(1), "array", context.packageName)
        return if (id == 0) emptyList() else context.resources.getStringArray(id).toList()
    }

    // --- Values -------------------------------------------------------------------------------

    fun getString(cr: ContentResolver, ns: String, key: String): String? = runCatching {
        when (ns) {
            "system" -> Settings.System.getString(cr, key)
            "secure" -> Settings.Secure.getString(cr, key)
            "global" -> Settings.Global.getString(cr, key)
            "lineage_system" -> LineageSettings.System.getString(cr, key)
            "lineage_secure" -> LineageSettings.Secure.getString(cr, key)
            "lineage_global" -> LineageSettings.Global.getString(cr, key)
            "prop" -> SystemProperties.get(key).ifEmpty { null }
            else -> null
        }
    }.onFailure { Log.w(TAG, "Cannot read $ns/$key", it) }.getOrNull()

    fun putString(cr: ContentResolver, ns: String, key: String, value: String): Boolean = runCatching {
        when (ns) {
            "system" -> Settings.System.putString(cr, key, value)
            "secure" -> Settings.Secure.putString(cr, key, value)
            "global" -> Settings.Global.putString(cr, key, value)
            "lineage_system" -> LineageSettings.System.putString(cr, key, value)
            "lineage_secure" -> LineageSettings.Secure.putString(cr, key, value)
            "lineage_global" -> LineageSettings.Global.putString(cr, key, value)
            "prop" -> { SystemProperties.set(key, value); true }
            else -> false
        }
    }.onFailure { Log.w(TAG, "Cannot write $ns/$key", it) }.getOrDefault(false)

    fun switchValue(cr: ContentResolver, item: Item): Boolean {
        val raw = getString(cr, item.ns ?: return false, item.key ?: return false)
            ?: return item.default as? Boolean ?: false
        return raw == "1" || raw.equals("true", ignoreCase = true)
    }

    fun setSwitch(cr: ContentResolver, item: Item, on: Boolean): Boolean {
        val ns = item.ns ?: return false
        val value = if (ns == "prop") on.toString() else if (on) "1" else "0"
        return putString(cr, ns, item.key ?: return false, value)
    }

    private fun disabledFlags(cr: ContentResolver, item: Item): Set<String> {
        val raw = getString(cr, item.ns ?: return emptySet(), item.key ?: return emptySet())
        if (raw.isNullOrBlank()) return emptySet()
        return runCatching { JSONArray(raw).let { a -> (0 until a.length()).map { a.getString(it) }.toSet() } }
            .getOrDefault(emptySet())
    }

    /** FLAG: on unless its id is in the key's JSON array of disabled ids. */
    fun flagValue(cr: ContentResolver, item: Item): Boolean =
        item.flag !in disabledFlags(cr, item) && (item.also == null || getString(cr, "system", item.also) != "0")

    fun setFlag(cr: ContentResolver, item: Item, on: Boolean): Boolean {
        val id = item.flag ?: return false
        val now = disabledFlags(cr, item).let { if (on) it - id else it + id }
        val value = if (now.isEmpty()) "" else JSONArray(now.sorted()).toString()
        if (item.also != null && !putString(cr, "system", item.also, if (on) "1" else "0")) return false
        return putString(cr, item.ns ?: return false, item.key ?: return false, value)
    }

    fun intValue(cr: ContentResolver, item: Item): Int {
        val ns = item.ns ?: return item.min
        val key = item.key ?: return item.min
        return getString(cr, ns, key)?.toIntOrNull() ?: (item.default as? Number)?.toInt() ?: item.min
    }

    fun listValue(cr: ContentResolver, item: Item): String {
        val fallback = item.default?.toString() ?: item.values.firstOrNull().orEmpty()
        val ns = item.ns ?: return fallback
        val key = item.key ?: return fallback
        return getString(cr, ns, key) ?: fallback
    }
}
