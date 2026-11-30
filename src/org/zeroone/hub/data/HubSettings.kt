/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.data

import android.app.ActivityManager
import android.content.ContentResolver
import android.content.Context
import android.os.SystemProperties
import android.provider.Settings
import android.util.Log
import java.io.File
import java.io.StringReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

private const val TAG = "ZeroOneHub"

/** What ZeroOne Hub reads and writes: system properties and settings the framework acts on. */
object HubSettings {

    // --- Boot animation --------------------------------------------------------------------
    // bootanimation (frameworks/base cmds/bootanimation) plays
    // /product/media/bootanimation-<style>[-dark].zip for this property; sepolicy lets system_app
    // set it (zeroone_bootanim_prop).
    const val PROP_BOOTANIM_STYLE = "persist.bootanim.zeroone.style"
    const val BOOTANIM_DEFAULT = "default"

    fun bootAnimationStyle(): String =
        SystemProperties.get(PROP_BOOTANIM_STYLE, BOOTANIM_DEFAULT).ifEmpty { BOOTANIM_DEFAULT }

    /** Whether the style's animation is in this build (the default always is). */
    fun bootAnimationInstalled(style: String): Boolean =
        style == BOOTANIM_DEFAULT || File("/product/media/bootanimation-$style.zip").exists()

    fun setBootAnimationStyle(style: String): Boolean =
        runCatching { SystemProperties.set(PROP_BOOTANIM_STYLE, style) }
            .onFailure { Log.e(TAG, "Cannot set $PROP_BOOTANIM_STYLE", it) }
            .isSuccess && bootAnimationStyle() == style

    // --- Play Integrity (PropImitationHooks) ------------------------------------------------
    // PropImitationHooks reads both with default true.
    const val PROP_PI_SPOOF = "persist.sys.pihooks.pi"
    const val PROP_GPHOTOS_SPOOF = "persist.sys.pihooks.gphotos"

    fun propSwitch(prop: String): Boolean = SystemProperties.getBoolean(prop, true)

    fun setPropSwitch(context: Context, prop: String, on: Boolean): Boolean {
        val ok = runCatching { SystemProperties.set(prop, on.toString()) }
            .onFailure { Log.e(TAG, "Cannot set $prop", it) }
            .isSuccess
        if (ok) {
            if (prop == PROP_GPHOTOS_SPOOF) {
                forceStop(context, "com.google.android.apps.photos")
            } else {
                restartPlayServices(context, keybox = false)
            }
        }
        return ok
    }

    // Settings.Secure keys of PropImitationHooks / KeyboxImitationHooks (frameworks/base).
    // Written as strings with the same timestamp format the framework's DerpFest-era UI used.
    private const val PIF_DATA = "pif_data"
    private const val PIF_DATA_TIMESTAMP = "pif_data_timestamp"
    private const val KEYBOX_DATA = "keybox_data"
    private const val KEYBOX_DATA_TIMESTAMP = "keybox_data_timestamp"

    data class StoredData(val present: Boolean, val timestamp: String?)

    fun pifData(cr: ContentResolver) = stored(cr, PIF_DATA, PIF_DATA_TIMESTAMP)

    fun keyboxData(cr: ContentResolver) = stored(cr, KEYBOX_DATA, KEYBOX_DATA_TIMESTAMP)

    private fun stored(cr: ContentResolver, key: String, timestampKey: String): StoredData {
        val value = Settings.Secure.getString(cr, key)
        return StoredData(!value.isNullOrBlank(), Settings.Secure.getString(cr, timestampKey))
    }

    /** Stores a fingerprint JSON; false when it is not a JSON object. */
    fun storePif(context: Context, json: String): Boolean {
        val valid = runCatching { JSONObject(json.trim()).length() > 0 }.getOrDefault(false)
        if (!valid) return false
        put(context.contentResolver, PIF_DATA, json, PIF_DATA_TIMESTAMP)
        restartPlayServices(context, keybox = false)
        return true
    }

    fun clearPif(context: Context) {
        put(context.contentResolver, PIF_DATA, null, PIF_DATA_TIMESTAMP)
        restartPlayServices(context, keybox = false)
    }

    /** Stores a keybox XML; false when it has no private key and certificate. */
    fun storeKeybox(context: Context, xml: String): Boolean {
        if (!looksLikeKeybox(xml)) return false
        put(context.contentResolver, KEYBOX_DATA, xml, KEYBOX_DATA_TIMESTAMP)
        restartPlayServices(context, keybox = true)
        return true
    }

    fun clearKeybox(context: Context) {
        put(context.contentResolver, KEYBOX_DATA, null, KEYBOX_DATA_TIMESTAMP)
        restartPlayServices(context, keybox = true)
    }

    private fun put(cr: ContentResolver, key: String, value: String?, timestampKey: String) {
        Settings.Secure.putString(cr, key, value)
        val stamp = value?.let {
            SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
        }
        Settings.Secure.putString(cr, timestampKey, stamp)
    }

    /** An Android attestation keybox: at least one Key with a PrivateKey and a Certificate. */
    private fun looksLikeKeybox(xml: String): Boolean =
        runCatching {
            val parser = XmlPullParserFactory.newInstance().newPullParser()
            parser.setInput(StringReader(xml))
            var keys = 0
            var privateKeys = 0
            var certificates = 0
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG) {
                    when (parser.name) {
                        "Key" -> keys++
                        "PrivateKey" -> privateKeys++
                        "Certificate" -> certificates++
                    }
                }
                event = parser.next()
            }
            keys > 0 && privateKeys > 0 && certificates > 0
        }.getOrDefault(false)

    /** Google Play services and the Play Store read the data when they start. */
    private fun restartPlayServices(context: Context, keybox: Boolean) {
        forceStop(context, "com.google.android.gms")
        forceStop(context, "com.android.vending")
        if (keybox) forceStop(context, "com.google.android.rkpdapp")
    }

    private fun forceStop(context: Context, pkg: String) {
        runCatching { context.getSystemService(ActivityManager::class.java).forceStopPackage(pkg) }
            .onFailure { Log.e(TAG, "Cannot stop $pkg", it) }
    }

    // --- System animations -----------------------------------------------------------------
    // WMShell's DefaultTransitionHandler reads Settings.System.SYSTEM_ANIMATION_PRESET.
    private const val SYSTEM_ANIMATION_PRESET = "system_animation_preset"
    const val PRESET_DEFAULT = "default"

    fun animationPreset(cr: ContentResolver): String =
        Settings.System.getString(cr, SYSTEM_ANIMATION_PRESET).orEmpty().ifEmpty { PRESET_DEFAULT }

    fun setAnimationPreset(cr: ContentResolver, preset: String): Boolean =
        Settings.System.putString(cr, SYSTEM_ANIMATION_PRESET, preset)

    // --- About ------------------------------------------------------------------------------
    fun buildVersion(): String =
        SystemProperties.get("ro.zeroone.build.version").ifEmpty { SystemProperties.get("ro.lineage.version") }

    fun device(): String = SystemProperties.get("ro.zeroone.device").ifEmpty { android.os.Build.DEVICE }
}
