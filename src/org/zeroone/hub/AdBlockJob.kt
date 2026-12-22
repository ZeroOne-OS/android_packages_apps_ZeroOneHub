/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub

import android.app.job.JobParameters
import android.app.job.JobService
import kotlin.concurrent.thread
import org.zeroone.hub.data.AdBlock

/** Loads the block lists again: once a day, and after a failure on the next Wi-Fi. */
class AdBlockJob : JobService() {
    override fun onStartJob(params: JobParameters): Boolean {
        thread(name = "AdBlockJob") {
            val ok = AdBlock.updateNow(applicationContext)
            jobFinished(params, !ok)
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean = true
}
