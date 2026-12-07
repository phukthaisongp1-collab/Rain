package com.rain.browser.downloads

import android.app.job.JobInfo
import android.content.ComponentName
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DownloadQueueJobServiceTest {
    @Test
    fun jobIsConfiguredAsUserInitiatedNetworkTransfer() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val job = DownloadQueueJobService.buildJobInfo(context)

        assertEquals(DownloadQueueJobService.JOB_ID, job.id)
        assertEquals(
            ComponentName(context, DownloadQueueJobService::class.java),
            job.service
        )
        assertTrue(job.isUserInitiated)
        assertEquals(JobInfo.NETWORK_TYPE_ANY, job.networkType)
    }
}
