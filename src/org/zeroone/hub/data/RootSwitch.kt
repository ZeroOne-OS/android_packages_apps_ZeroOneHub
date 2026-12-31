/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.os.SystemProperties
import android.util.Log
import kotlin.concurrent.thread
import org.zeroone.hub.HubActivity
import org.zeroone.hub.R

/**
 * Root through KernelSU-Next, put into the init_boot partition (boot, on a phone without it) or taken out of it by bootswitch
 * (native/bootswitch), a small program of the system. The Hub never touches the partition: it asks
 * through a property and reads the answer. Everything takes effect with the next restart.
 */
object RootSwitch {
    private const val TAG = "ZeroOneHubRoot"
    private const val PREFIX = "sys.zeroone.bootswitch."

    const val ON = "on"
    const val OFF = "off"
    const val OK = "ok"
    const val TIMEOUT = "timeout"

    const val MANAGER = "com.rifsxd.ksunext"
    private const val RELEASES = "https://github.com/KernelSU-Next/KernelSU-Next/releases/"

    private const val CHANNEL = "root"
    private const val NOTIFICATION = 0x4007

    /** [state]: from the next start on. [started]: what the phone runs with now. */
    data class Now(val state: String, val started: String) {
        val restart get() = state != started && state.isNotEmpty()
    }

    private fun get(name: String): String = SystemProperties.get(PREFIX + name)

    /** bootswitch says so after boot. A ROM that was built without KernelSU, or a device without it, does not. */
    fun available(): Boolean = get("started").isNotEmpty()

    /** What has to be flashed from a computer to get the phone back as the ROM came. */
    fun imageFile(): String = get("partition").ifEmpty { "init_boot" } + ".img"

    fun now(): Now = Now(get("state"), get("started"))

    /** Asks for [ON] or [OFF] and waits for the answer: [OK], or a code of why not. Not on the main thread. */
    fun request(what: String): String {
        runCatching {
            SystemProperties.set(PREFIX + "result", "")
            SystemProperties.set(PREFIX + "request", what)
        }.onFailure {
            Log.e(TAG, "Cannot ask for $what", it)
            return TIMEOUT
        }
        repeat(600) {
            get("result").takeIf { it.isNotEmpty() }?.let { return it }
            Thread.sleep(50)
        }
        return TIMEOUT
    }

    fun restart(context: Context) {
        runCatching { context.getSystemService(PowerManager::class.java).reboot(null) }
            .onFailure { Log.e(TAG, "Cannot restart", it) }
    }

    /** The app that decides which apps get root, or where to get the version that fits this build. */
    fun managerIntent(context: Context): Intent =
        context.packageManager.getLaunchIntentForPackage(MANAGER)
            ?: Intent(
                Intent.ACTION_VIEW,
                Uri.parse(RELEASES + get("kernelsu").let { if (it.isEmpty()) "latest" else "tag/$it" }),
            )

    fun managerInstalled(context: Context): Boolean =
        context.packageManager.getLaunchIntentForPackage(MANAGER) != null

    /**
     * An update of the ROM comes without root. bootswitch puts it back in after the first start, which
     * takes one more restart: say so.
     */
    fun afterBoot(context: Context, pending: BroadcastReceiver.PendingResult) {
        thread(name = "RootSwitch") {
            try {
                repeat(40) {
                    if (get("result").isNotEmpty()) return@repeat
                    Thread.sleep(500)
                }
                if (get("again") == "1") notifyRestart(context)
            } catch (e: RuntimeException) {
                Log.e(TAG, "After boot", e)
            } finally {
                pending.finish()
            }
        }
    }

    private fun notifyRestart(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, context.getString(R.string.root_title), NotificationManager.IMPORTANCE_DEFAULT),
        )
        val open = Intent(context, HubActivity::class.java)
            .putExtra(HubActivity.EXTRA_PAGE, "root")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        manager.notify(
            NOTIFICATION,
            Notification.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_zeroone_mark)
                .setContentTitle(context.getString(R.string.root_again_title))
                .setContentText(context.getString(R.string.root_again_text))
                .setStyle(Notification.BigTextStyle().bigText(context.getString(R.string.root_again_text)))
                .setContentIntent(PendingIntent.getActivity(context, 0, open, PendingIntent.FLAG_IMMUTABLE))
                .setAutoCancel(true)
                .build(),
        )
    }
}
