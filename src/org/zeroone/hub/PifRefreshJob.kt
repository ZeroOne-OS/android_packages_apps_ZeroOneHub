/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import org.zeroone.hub.data.AdBlock
import org.zeroone.hub.data.DuckRkp
import org.zeroone.hub.data.PifProfiles
import org.zeroone.hub.data.RootSwitch
import org.zeroone.hub.data.WifiRegion

/**
 * Once a day, with any network: keeps a Pixel picked in the Hub on that Pixel's
 * newest build (PifProfiles.refreshInBackground) and checks enabled Device RKP
 * keyboxes for scheduled renewal or Google CRL revocation (DuckRkp.refreshInBackground).
 */
class PifRefreshJob : JobService() {
    override fun onStartJob(params: JobParameters): Boolean {
        thread(name = "PifRefresh") {
            runCatching { PifProfiles.refreshInBackground(applicationContext) }
                .onFailure { Log.w(TAG, "Background fingerprint refresh failed", it) }
            runCatching { DuckRkp.refreshInBackground(applicationContext) }
                .onFailure { Log.w(TAG, "Background RKP renewal check failed", it) }
            jobFinished(params, false)
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean = true

    companion object {
        private const val TAG = "ZeroOneHubPif"
        private const val JOB_ID = 0x01F1

        /**
         * Schedules the daily job once; later calls keep the existing schedule. A pending job with
         * this id that runs another component is replaced: the Hub used to be its own app,
         * org.zeroone.hub, with the system uid that Settings has too, and the job it persisted
         * stays pending under that uid with a component that no longer exists.
         */
        fun schedule(context: Context) {
            val scheduler = context.getSystemService(JobScheduler::class.java) ?: return
            val component = ComponentName(context, PifRefreshJob::class.java)
            val pending = scheduler.getPendingJob(JOB_ID)
            if (pending != null) {
                if (pending.service == component) return
                Log.i(TAG, "Replacing the stale job for ${pending.service.flattenToShortString()}")
                scheduler.cancel(JOB_ID)
            }
            val job = JobInfo.Builder(JOB_ID, component)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPeriodic(TimeUnit.DAYS.toMillis(1))
                .setPersisted(true)
                .build()
            scheduler.schedule(job)
        }
    }
}

/** After boot, for phones where the Hub has not been opened yet: the daily jobs, and ad blocking. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        PifRefreshJob.schedule(context)
        AdBlock.restore(context)
        WifiRegion.restoreOnBoot(context)
        RootSwitch.afterBoot(context, goAsync())
    }
}
