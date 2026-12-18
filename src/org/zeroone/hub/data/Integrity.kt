/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.data

import android.content.ContentResolver
import android.content.Context
import android.provider.Settings
import android.util.Log
import java.io.ByteArrayInputStream
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.URL
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.util.Base64
import java.util.Date
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

private const val TAG = "ZeroOneHub"

/**
 * What the framework's Play Integrity code reads, checked the same way it reads it, so that the
 * Hub never stores data the framework then ignores without a word.
 *
 * - PropImitationHooks: Settings.Secure pif_data, else fetched_pif (AttestationService writes it
 *   from PIF_UPDATE_URL every 8 hours), else the built-in certified fallback. A JSON object;
 *   values that are objects, arrays or null are skipped.
 * - KeyProviderManager: Settings.Secure keybox_data, an attestation keybox XML with
 *   NumberOfKeyboxes 1 and an EC or RSA Key holding a PEM PrivateKey and PEM Certificates.
 * - AttestationService.shouldUseKeybox: Settings.Secure keybox_excluded_packages, packages split
 *   by ':'. Unset means the default list (KeyboxImitationHooks.DEFAULT_EXCLUDED_PACKAGES), empty
 *   means none.
 */
object Integrity {
    private const val PIF_DATA = "pif_data"
    private const val FETCHED_PIF = "fetched_pif"
    private const val KEYBOX_DATA = "keybox_data"
    private const val KEYBOX_EXCLUDED_PACKAGES = "keybox_excluded_packages"

    // KeyboxImitationHooks.DEFAULT_EXCLUDED_PACKAGES: hooked-framework managers
    val DEFAULT_EXCLUDED = listOf(
        "org.lsposed.manager",
        "io.github.lsposed.manager",
        "de.robv.android.xposed.installer",
        "org.meowcat.edxposed.manager",
        "com.solohsu.android.edxp.manager",
        "io.va.exposed",
        "com.topjohnwu.lsplant.manager",
        "me.weishu.exposed",
    )

    // Google's list of revoked attestation certificates, by serial number in hex
    private const val REVOCATION_URL = "https://android.googleapis.com/attestation/status"

    // --- Fingerprint (PIF) --------------------------------------------------------------------

    enum class PifSource { CUSTOM, FETCHED, BUILT_IN }

    data class PifState(
        val source: PifSource,
        val fingerprint: String?,
        val model: String?,
        val securityPatch: String?,
        val fetchedAvailable: Boolean,
    )

    /** The fingerprint PropImitationHooks applies now, and where it comes from. */
    fun pifState(cr: ContentResolver): PifState {
        val custom = Settings.Secure.getString(cr, PIF_DATA)
        val fetched = Settings.Secure.getString(cr, FETCHED_PIF)
        val (source, props) = when {
            !custom.isNullOrEmpty() -> PifSource.CUSTOM to parsePif(custom)
            !fetched.isNullOrEmpty() -> PifSource.FETCHED to parsePif(fetched)
            else -> PifSource.BUILT_IN to builtInPif()
        }
        // The framework falls back to the built-in list when the stored JSON does not parse
        val applied = props ?: builtInPif()
        return PifState(
            source = if (props == null) PifSource.BUILT_IN else source,
            fingerprint = applied["FINGERPRINT"],
            model = applied["MODEL"],
            securityPatch = applied["SECURITY_PATCH"] ?: applied["VERSION.SECURITY_PATCH"],
            fetchedAvailable = !fetched.isNullOrEmpty() && parsePif(fetched) != null,
        )
    }

    /** The values of a PIF JSON the framework uses, or null when it uses none of them. */
    fun parsePif(json: String): Map<String, String>? =
        runCatching {
            val obj = JSONObject(json.trim())
            val map = linkedMapOf<String, String>()
            obj.keys().forEach { key ->
                val raw = obj.opt(key)
                if (key.isNotEmpty() && raw != null && raw != JSONObject.NULL &&
                    raw !is JSONObject && raw !is JSONArray
                ) {
                    map[key] = raw.toString()
                }
            }
            map.takeIf { it.isNotEmpty() }
        }.getOrNull()

    private const val PIF_UPDATE_URL =
        "https://raw.githubusercontent.com/DerpFest-AOSP/android_vendor_certification/refs/heads/17/gms_certified_props.json"

    private val BUILT_IN_PIF: Map<String, String> = mapOf(
        "MANUFACTURER" to "Google",
        "MODEL" to "Pixel 10 Pro XL",
        "FINGERPRINT" to "google/mustang/mustang:17/CP3A.260905.009/16091614:user/release-keys",
        "BRAND" to "google",
        "PRODUCT" to "mustang",
        "DEVICE" to "mustang",
        "HARDWARE" to "mustang",
        "VERSION.RELEASE" to "17",
        "ID" to "CP3A.260905.009",
        "VERSION.INCREMENTAL" to "16091614",
        "TYPE" to "user",
        "TAGS" to "release-keys",
        "VERSION.SECURITY_PATCH" to "2026-09-05",
        "VERSION.DEVICE_INITIAL_SDK_INT" to "36",
    )

    private fun builtInPif(): Map<String, String> = BUILT_IN_PIF

    /** The URL AttestationService fetches the fingerprint from. */
    fun pifUpdateUrl(): String = PIF_UPDATE_URL

    // --- Keybox -------------------------------------------------------------------------------

    data class KeyboxCert(
        val serial: String,
        val subject: String,
        val notAfter: Date,
        val issuer: String = "",
        val notBefore: Date? = null,
    )

    data class KeyboxInfo(
        /** Algorithms the framework can attest with: "EC", "RSA". */
        val algorithms: List<String>,
        /** Every certificate in the file, leaves and intermediates. */
        val certificates: List<KeyboxCert>,
    ) {
        val expired: Boolean get() = certificates.any { it.notAfter.before(Date()) }
    }

    sealed interface KeyboxParse {
        data class Ok(val info: KeyboxInfo) : KeyboxParse
        data class Invalid(val reason: Reason) : KeyboxParse
    }

    enum class Reason { NOT_XML, NUMBER_OF_KEYBOXES, NOT_PEM, NO_KEY, BAD_CERTIFICATE }

    /** Parses a keybox exactly as KeyProviderManager.loadFromXmlSetting does. */
    fun parseKeybox(xml: String): KeyboxParse {
        val keys = mutableMapOf<String, String>()
        val certs = mutableListOf<String>()
        try {
            val p = XmlPullParserFactory.newInstance().newPullParser()
            p.setInput(StringReader(xml))
            var alg: String? = null
            var certCount = 0
            var numberChecked = false
            var ev = p.next()
            while (ev != XmlPullParser.END_DOCUMENT) {
                if (ev == XmlPullParser.START_TAG) {
                    when (p.name) {
                        "NumberOfKeyboxes" -> {
                            p.next()
                            numberChecked = true
                            if (p.text?.trim()?.toIntOrNull() != 1) {
                                return KeyboxParse.Invalid(Reason.NUMBER_OF_KEYBOXES)
                            }
                        }
                        "Key" -> {
                            alg = when (p.getAttributeValue(null, "algorithm")?.lowercase()) {
                                "ecdsa" -> "EC"
                                "rsa" -> "RSA"
                                else -> null
                            }
                            certCount = 0
                        }
                        "PrivateKey" -> {
                            if (!"pem".equals(p.getAttributeValue(null, "format"), true)) {
                                return KeyboxParse.Invalid(Reason.NOT_PEM)
                            }
                            p.next()
                            if (alg != null) keys["$alg.PRIV"] = p.text.orEmpty().trim()
                        }
                        "Certificate" -> {
                            if (!"pem".equals(p.getAttributeValue(null, "format"), true)) {
                                return KeyboxParse.Invalid(Reason.NOT_PEM)
                            }
                            if (alg != null) {
                                p.next()
                                certCount++
                                val pem = p.text.orEmpty().trim()
                                keys["$alg.CERT_$certCount"] = pem
                                certs += pem
                            }
                        }
                    }
                }
                ev = p.next()
            }
            if (!numberChecked) return KeyboxParse.Invalid(Reason.NUMBER_OF_KEYBOXES)
        } catch (e: Exception) {
            return KeyboxParse.Invalid(Reason.NOT_XML)
        }

        val algorithms = listOf("EC", "RSA").filter {
            !keys["$it.PRIV"].isNullOrEmpty() && !keys["$it.CERT_1"].isNullOrEmpty()
        }
        if (algorithms.isEmpty()) return KeyboxParse.Invalid(Reason.NO_KEY)

        val factory = CertificateFactory.getInstance("X.509")
        val parsed = certs.map { pem ->
            val cert = runCatching {
                factory.generateCertificate(ByteArrayInputStream(decodePem(pem))) as X509Certificate
            }.getOrNull() ?: return KeyboxParse.Invalid(Reason.BAD_CERTIFICATE)
            KeyboxCert(
                serial = cert.serialNumber.toString(16).lowercase(),
                subject = cert.subjectX500Principal.name,
                notAfter = cert.notAfter,
                issuer = cert.issuerX500Principal.name,
                notBefore = cert.notBefore,
            )
        }
        return KeyboxParse.Ok(KeyboxInfo(algorithms, parsed))
    }

    // KeyboxUtils.decodePemOrBase64: keybox files indent the PEM lines, which CertificateFactory
    // rejects, so headers and all whitespace go before decoding
    private fun decodePem(pem: String): ByteArray =
        Base64.getDecoder().decode(
            pem.replace(Regex("-----(BEGIN|END) [^-]+-----"), "").replace(Regex("\\s+"), "")
        )

    fun storedKeybox(cr: ContentResolver): KeyboxInfo? {
        val xml = Settings.Secure.getString(cr, KEYBOX_DATA)
        if (xml.isNullOrBlank()) return null
        return (parseKeybox(xml) as? KeyboxParse.Ok)?.info
    }

    enum class Revocation { VALID, REVOKED, UNKNOWN }

    /**
     * Checks the keybox's certificates against Google's revocation list. Blocking: call off the
     * main thread. UNKNOWN when the list cannot be fetched.
     */
    fun checkRevocation(info: KeyboxInfo): Revocation {
        val body = httpGet(REVOCATION_URL) ?: return Revocation.UNKNOWN
        val entries = runCatching { JSONObject(body).getJSONObject("entries") }.getOrNull()
            ?: return Revocation.UNKNOWN
        // Serial numbers in hex, written without leading zeros; each entry has a status
        val listed = entries.keys().asSequence().associateBy { it.lowercase().trimStart('0') }
        val bad = info.certificates.any { cert ->
            val key = listed[cert.serial.trimStart('0')] ?: return@any false
            val status = entries.optJSONObject(key)?.optString("status").orEmpty().uppercase()
            // Entries without a status are treated as revoked: Google lists only bad keys
            status.isEmpty() || status == "REVOKED" || status == "SUSPENDED"
        }
        return if (bad) Revocation.REVOKED else Revocation.VALID
    }

    // --- Download -----------------------------------------------------------------------------

    sealed interface Download {
        /** Stored; [revocation] is what Google's list said about it. */
        data class Stored(val info: KeyboxInfo, val revocation: Revocation) : Download
        /** Revoked by Google: not stored, the keybox in use stays. */
        data object Revoked : Download
        data class Invalid(val reason: Reason) : Download
        data object Failed : Download
    }

    /**
     * Downloads the keybox from [url], checks it as KeyProviderManager would and against
     * Google's revocation list, and stores it unless it is revoked. Blocking: call off the main
     * thread.
     */
    fun downloadKeybox(context: Context, url: String): Download {
        val xml = httpGet(url) ?: return Download.Failed
        val info = when (val parsed = parseKeybox(xml)) {
            is KeyboxParse.Ok -> parsed.info
            is KeyboxParse.Invalid -> return Download.Invalid(parsed.reason)
        }
        val revocation = checkRevocation(info)
        if (revocation == Revocation.REVOKED) return Download.Revoked
        HubSettings.storeKeybox(context, xml)
        return Download.Stored(info, revocation)
    }

    // --- Apps left on the device's own attestation --------------------------------------------

    /** The excluded packages AttestationService applies now. */
    fun excludedPackages(cr: ContentResolver): List<String> {
        val stored = Settings.Secure.getString(cr, KEYBOX_EXCLUDED_PACKAGES) ?: return DEFAULT_EXCLUDED
        if (stored.isBlank()) return emptyList()
        return stored.split(":").filter { it.isNotBlank() }
    }

    fun setExcludedPackages(cr: ContentResolver, packages: Collection<String>): Boolean =
        Settings.Secure.putString(
            cr,
            KEYBOX_EXCLUDED_PACKAGES,
            packages.filter { it.isNotBlank() }.distinct().sorted().joinToString(":"),
        )

    /** Back to the framework's default list (the setting unset). */
    fun resetExcludedPackages(cr: ContentResolver): Boolean =
        Settings.Secure.putString(cr, KEYBOX_EXCLUDED_PACKAGES, null)

    // --- Network ------------------------------------------------------------------------------

    private const val MAX_RESPONSE_BYTES = 4 * 1024 * 1024

    /** GET [url] as text (up to 4 MB), or null. Blocking. */
    fun httpGetPublic(url: String): String? = httpGet(url)

    private fun httpGet(url: String): String? =
        runCatching {
            val conn = URL(url).openConnection() as HttpURLConnection
            try {
                conn.connectTimeout = 10_000
                conn.readTimeout = 15_000
                conn.instanceFollowRedirects = true
                conn.setRequestProperty("Cache-Control", "no-cache")
                if (conn.responseCode != HttpURLConnection.HTTP_OK) return@runCatching null
                conn.inputStream.use { input ->
                    val bytes = input.readNBytes(MAX_RESPONSE_BYTES + 1)
                    if (bytes.size > MAX_RESPONSE_BYTES) null else String(bytes, Charsets.UTF_8)
                }
            } finally {
                conn.disconnect()
            }
        }.onFailure { Log.w(TAG, "GET $url failed", it) }.getOrNull()
}
