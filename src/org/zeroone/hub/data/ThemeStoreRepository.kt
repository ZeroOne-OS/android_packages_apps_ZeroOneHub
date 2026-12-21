/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.data

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageInstaller
import android.util.Log
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import org.zeroone.hub.R

data class StoreThemeItem(
    val id: String,
    val name: String,
    val description: String,
    val author: String,
    val version: String,
    val packageName: String,
    val targets: Set<String>,
    val downloadUrl: String,
    val fileSizeBytes: Long,
    val installed: Boolean,
) {
    val hasWifi: Boolean get() = "wifi" in targets
    val hasSignal: Boolean get() = "signal" in targets
    val hasSystem: Boolean get() = "android" in targets || "systemui" in targets
}

sealed interface StoreCatalogResult {
    data class Success(val items: List<StoreThemeItem>) : StoreCatalogResult
    data class Error(val message: String) : StoreCatalogResult
}

sealed interface StoreInstallResult {
    object Success : StoreInstallResult
    data class Failed(val message: String) : StoreInstallResult
}

/**
 * Online theme catalog client backed by AxionAOSP's official themes repository.
 * Strictly validates HTTPS download URLs against the repository prefix and installs APKs via
 * Android's standard PackageInstaller session API.
 */
class ThemeStoreRepository(private val context: Context) {
    private val pm = context.packageManager

    fun isInstalled(packageName: String): Boolean =
        runCatching { pm.getPackageInfo(packageName, 0); true }.getOrDefault(false)

    fun fetchCatalog(): StoreCatalogResult {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(CATALOG_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                requestMethod = "GET"
                setRequestProperty("Accept", "application/json")
            }
            val code = conn.responseCode
            if (code != HttpURLConnection.HTTP_OK) {
                return StoreCatalogResult.Error("HTTP $code")
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val root = JSONObject(body)
            val arr = root.optJSONArray("themes") ?: return StoreCatalogResult.Success(emptyList())
            val out = ArrayList<StoreThemeItem>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val overlays = obj.optJSONArray("overlays") ?: continue
                if (overlays.length() == 0) continue
                val overlay = overlays.optJSONObject(0) ?: continue
                val pkg = overlay.optString("packageName").trim()
                val dl = overlay.optString("downloadUrl").trim()
                if (pkg.isEmpty() || !isAllowedUrl(dl)) continue
                val targetsArr = overlay.optJSONArray("targets")
                val targets = LinkedHashSet<String>()
                if (targetsArr != null) {
                    for (t in 0 until targetsArr.length()) {
                        targetsArr.optString(t).trim().lowercase(Locale.ROOT)
                            .takeIf { it.isNotEmpty() }
                            ?.let(targets::add)
                    }
                }
                if (targets.isEmpty()) continue
                val fileSize = overlay.optLong("fileSize", 0L)
                if (fileSize > MAX_APK_BYTES) continue
                out.add(
                    StoreThemeItem(
                        id = obj.optString("id").ifBlank { pkg },
                        name = obj.optString("name").ifBlank { pkg.substringAfterLast('.') },
                        description = obj.optString("description").trim(),
                        author = obj.optString("author").ifBlank { "Community" },
                        version = obj.optString("version").ifBlank { "1.0" },
                        packageName = pkg,
                        targets = targets,
                        downloadUrl = dl,
                        fileSizeBytes = fileSize,
                        installed = isInstalled(pkg),
                    ),
                )
            }
            StoreCatalogResult.Success(out.sortedBy { it.name.lowercase(Locale.ROOT) })
        } catch (e: Exception) {
            Log.w(TAG, "fetchCatalog failed", e)
            StoreCatalogResult.Error(e.message ?: context.getString(R.string.ts_network_error))
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun downloadAndInstall(
        item: StoreThemeItem,
        onProgress: (Float) -> Unit,
    ): StoreInstallResult {
        if (!isAllowedUrl(item.downloadUrl)) {
            return StoreInstallResult.Failed(context.getString(R.string.ts_untrusted_download_url))
        }
        val cacheDir = File(context.cacheDir, "theme_store").apply { mkdirs() }
        val safeName = item.id.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val apkFile = File(cacheDir, "$safeName.apk")
        var conn: HttpURLConnection? = null
        return try {
            onProgress(0.05f)
            var currentUrl = item.downloadUrl
            var redirects = 0
            while (true) {
                conn?.disconnect()
                conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = TIMEOUT_MS
                    readTimeout = TIMEOUT_MS
                    instanceFollowRedirects = false
                    requestMethod = "GET"
                }
                val code = conn.responseCode
                if (code == HttpURLConnection.HTTP_MOVED_PERM ||
                    code == HttpURLConnection.HTTP_MOVED_TEMP ||
                    code == 307 ||
                    code == 308
                ) {
                    val loc = conn.getHeaderField("Location")?.trim().orEmpty()
                    if (redirects >= 2 || !isAllowedRedirectUrl(loc)) {
                        return StoreInstallResult.Failed(context.getString(R.string.ts_untrusted_redirect))
                    }
                    currentUrl = loc
                    redirects++
                    continue
                }
                if (code != HttpURLConnection.HTTP_OK) {
                    return StoreInstallResult.Failed(context.getString(R.string.ts_download_failed_http, code))
                }
                break
            }
            val activeConn = conn ?: return StoreInstallResult.Failed(context.getString(R.string.ts_connection_error))
            val expectedLen = activeConn.contentLengthLong.takeIf { it > 0 } ?: item.fileSizeBytes
            if (expectedLen > MAX_APK_BYTES) {
                return StoreInstallResult.Failed(context.getString(R.string.ts_apk_exceeds_size_limit))
            }
            var totalRead = 0L
            activeConn.inputStream.use { input ->
                FileOutputStream(apkFile).use { output ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        totalRead += n
                        if (totalRead > MAX_APK_BYTES) {
                            return StoreInstallResult.Failed(context.getString(R.string.ts_apk_exceeds_size_limit))
                        }
                        output.write(buf, 0, n)
                        if (expectedLen > 0) {
                            onProgress(0.05f + 0.75f * (totalRead.toFloat() / expectedLen).coerceIn(0f, 1f))
                        }
                    }
                }
            }
            if (totalRead <= 0L) {
                return StoreInstallResult.Failed(context.getString(R.string.ts_empty_apk_download))
            }
            onProgress(0.85f)
            val result = installApkViaSession(apkFile)
            onProgress(1f)
            result
        } catch (e: Exception) {
            Log.e(TAG, "downloadAndInstall failed for ${item.packageName}", e)
            StoreInstallResult.Failed(e.message ?: context.getString(R.string.ts_install_error))
        } finally {
            conn?.disconnect()
            runCatching { apkFile.delete() }
        }
    }

    suspend fun uninstall(packageName: String): StoreInstallResult {
        val action = "$ACTION_UNINSTALL_RESULT.${System.nanoTime()}"
        val deferred = CompletableDeferred<StoreInstallResult>()
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
                val msg = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
                if (status == PackageInstaller.STATUS_SUCCESS) {
                    deferred.complete(StoreInstallResult.Success)
                } else {
                    deferred.complete(StoreInstallResult.Failed(msg ?: context.getString(R.string.ts_uninstall_status, status)))
                }
            }
        }
        return try {
            context.registerReceiver(receiver, IntentFilter(action), Context.RECEIVER_NOT_EXPORTED)
            val intent = Intent(action).setPackage(context.packageName)
            val pi = PendingIntent.getBroadcast(
                context,
                packageName.hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
            )
            pm.packageInstaller.uninstall(packageName, pi.intentSender)
            withTimeoutOrNull(INSTALL_TIMEOUT_MS) { deferred.await() }
                ?: StoreInstallResult.Failed(context.getString(R.string.ts_uninstall_timed_out))
        } catch (e: Exception) {
            Log.e(TAG, "uninstall failed for $packageName", e)
            StoreInstallResult.Failed(e.message ?: context.getString(R.string.ts_uninstall_error))
        } finally {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    private suspend fun installApkViaSession(apkFile: File): StoreInstallResult {
        val installer = pm.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        val sessionId = installer.createSession(params)
        val action = "$ACTION_INSTALL_RESULT.$sessionId"
        val deferred = CompletableDeferred<StoreInstallResult>()
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
                val msg = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
                if (status == PackageInstaller.STATUS_SUCCESS) {
                    deferred.complete(StoreInstallResult.Success)
                } else {
                    deferred.complete(StoreInstallResult.Failed(msg ?: context.getString(R.string.ts_install_status, status)))
                }
            }
        }
        return try {
            context.registerReceiver(receiver, IntentFilter(action), Context.RECEIVER_NOT_EXPORTED)
            installer.openSession(sessionId).use { session ->
                session.openWrite("theme_base.apk", 0, apkFile.length()).use { out ->
                    FileInputStream(apkFile).use { input ->
                        input.copyTo(out, 16 * 1024)
                    }
                    session.fsync(out)
                }
                val intent = Intent(action).setPackage(context.packageName)
                val pi = PendingIntent.getBroadcast(
                    context,
                    sessionId,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
                )
                session.commit(pi.intentSender)
            }
            withTimeoutOrNull(INSTALL_TIMEOUT_MS) { deferred.await() }
                ?: StoreInstallResult.Failed(context.getString(R.string.ts_install_timed_out))
        } catch (e: Exception) {
            runCatching { installer.abandonSession(sessionId) }
            Log.e(TAG, "installApkViaSession failed", e)
            StoreInstallResult.Failed(e.message ?: context.getString(R.string.ts_install_error))
        } finally {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    private fun isAllowedUrl(url: String): Boolean =
        url.startsWith(ALLOWED_DOWNLOAD_PREFIX) && url.endsWith(".apk", ignoreCase = true)

    private fun isAllowedRedirectUrl(url: String): Boolean =
        url.startsWith(ALLOWED_DOWNLOAD_PREFIX) ||
            url.startsWith("https://objects.githubusercontent.com/") ||
            url.startsWith("https://release-assets.githubusercontent.com/")

    companion object {
        private const val TAG = "ZeroOneThemeStore"
        private const val ALLOWED_DOWNLOAD_PREFIX =
            "https://raw.githubusercontent.com/AxionAOSP/AxThemeStore_themes_repository/"
        private const val CATALOG_URL =
            "https://raw.githubusercontent.com/AxionAOSP/AxThemeStore_themes_repository/main/themes.json"
        private const val TIMEOUT_MS = 12_000
        private const val INSTALL_TIMEOUT_MS = 30_000L
        private const val MAX_APK_BYTES = 25L * 1024L * 1024L
        private const val ACTION_INSTALL_RESULT = "org.zeroone.hub.action.THEME_INSTALL_RESULT"
        private const val ACTION_UNINSTALL_RESULT = "org.zeroone.hub.action.THEME_UNINSTALL_RESULT"
    }
}
