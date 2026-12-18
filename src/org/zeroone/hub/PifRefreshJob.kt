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
import org.zeroone.hub.data.DuckRkp
import org.zeroone.hub.data.PifProfiles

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

        /** Schedules the daily job once; later calls keep the existing schedule. */
        fun schedule(context: Context) {
            val scheduler = context.getSystemService(JobScheduler::class.java) ?: return
            if (scheduler.getPendingJob(JOB_ID) != null) return
            val job = JobInfo.Builder(JOB_ID, ComponentName(context, PifRefreshJob::class.java))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPeriodic(TimeUnit.DAYS.toMillis(1))
                .setPersisted(true)
                .build()
            scheduler.schedule(job)
        }
    }
}

/** Schedules PifRefreshJob after boot, for phones where the Hub has not been opened yet. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) PifRefreshJob.schedule(context)
    }
}
