/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.data

import android.content.Context
import android.os.ServiceManager
import android.util.Log
import com.android.internal.security.keybox.IKeyboxAttestationService
import org.json.JSONObject

private const val TAG = "ZeroOneHub.DuckRkp"

object DuckRkp {
    data class State(
        val available: Boolean = false,
        val nativeAvailable: Boolean = false,
        val enabled: Boolean = false,
        val busy: Boolean = false,
        val hasGenerated: Boolean = false,
        val active: Boolean = false,
        val expiresAt: Long = 0L,
        val renewAt: Long = 0L,
        val nextAutomaticAt: Long = 0L,
        val retryAfterMs: Long = 0L,
        val revision: Long = 0L,
        val stage: String = "idle",
        val error: String = "",
        val detail: Int = 0,
        val waitingForNetwork: Boolean = false,
        val automaticPaused: Boolean = false,
    )

    private fun service(): IKeyboxAttestationService? =
        runCatching {
            val binder = ServiceManager.checkService("android.security.keybox") ?: return null
            IKeyboxAttestationService.Stub.asInterface(binder)
        }.getOrNull()

    fun state(): State {
        val raw = runCatching { service()?.duckRkpStateJson }.getOrNull() ?: return State()
        return runCatching {
            val obj = JSONObject(raw)
            State(
                available = obj.optBoolean("available", false),
                nativeAvailable = obj.optBoolean("native_available", false),
                enabled = obj.optBoolean("enabled", false),
                busy = obj.optBoolean("busy", false),
                hasGenerated = obj.optBoolean("has_generated", false),
                active = obj.optBoolean("active", false),
                expiresAt = obj.optLong("expires_at", 0L),
                renewAt = obj.optLong("renew_at", 0L),
                nextAutomaticAt = obj.optLong("next_automatic_at", 0L),
                retryAfterMs = obj.optLong("retry_after_ms", 0L),
                revision = obj.optLong("revision", 0L),
                stage = obj.optString("stage", "idle"),
                error = obj.optString("error", ""),
                detail = obj.optInt("detail", 0),
                waitingForNetwork = obj.optBoolean("waiting_for_network", false),
                automaticPaused = obj.optBoolean("automatic_paused", false),
            )
        }.getOrElse {
            Log.w(TAG, "Failed to parse Duck RKP state", it)
            State()
        }
    }

    fun setEnabled(enabled: Boolean): String? =
        runCatching {
            val svc = service() ?: return "Service unavailable"
            svc.setDuckRkpEnabled(enabled)
            null
        }.getOrElse { it.message ?: "Failed to update Duck RKP" }

    fun provision(): String? =
        runCatching {
            val svc = service() ?: return "Service unavailable"
            svc.provisionDuckRkp()
            null
        }.getOrElse { it.message ?: "Failed to start Duck RKP" }

    /**
     * Daily background safety net invoked by PifRefreshJob while online:
     * renews the on-device RKP keybox if it is due, expired, missing, or revoked by Google's CRL.
     * Skips permanent hardware/registration failures (e.g. HTTP 444 unregistered TEE).
     */
    fun refreshInBackground(context: Context) {
        val st = state()
        if (!st.available || !st.enabled || st.busy) return
        val permanentFailure = st.error == "hal_unsupported" ||
            (st.error == "http_error" && st.detail == 444)
        if (permanentFailure) return

        val now = System.currentTimeMillis()
        val dueBySchedule = !st.hasGenerated || !st.active ||
            (st.expiresAt in 1L..now) ||
            (st.renewAt in 1L..now)

        val needsRenewal = if (dueBySchedule) {
            true
        } else {
            val kb = Integrity.storedKeybox(context.contentResolver)
            kb == null || kb.expired || Integrity.checkRevocation(kb) == Integrity.Revocation.REVOKED
        }

        if (needsRenewal) {
            Log.i(TAG, "Triggering automatic background RKP renewal (active=${st.active}, paused=${st.automaticPaused})")
            provision()?.let { Log.w(TAG, "Background RKP renewal skipped/failed: $it") }
        }
    }
}
