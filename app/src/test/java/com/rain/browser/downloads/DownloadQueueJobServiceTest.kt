package com.rain.browser.downloads

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.content.ComponentName
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import com.rain.browser.data.QueueEngine
import com.rain.browser.data.QueueMediaType
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DownloadQueueJobServiceTest {
    @Test
    fun dispatchesEachTypedQueueEngineToItsMatchingWorker() {
        assertEquals(QueueTaskDispatchTarget.DIRECT, queueTaskDispatchTarget(QueueMediaType.VIDEO, QueueEngine.DIRECT))
        assertEquals(QueueTaskDispatchTarget.HLS, queueTaskDispatchTarget(QueueMediaType.VIDEO, QueueEngine.HLS))
        assertEquals(QueueTaskDispatchTarget.DASH, queueTaskDispatchTarget(QueueMediaType.VIDEO, QueueEngine.DASH))
        assertEquals(QueueTaskDispatchTarget.AUDIO, queueTaskDispatchTarget(QueueMediaType.AUDIO, QueueEngine.AUDIO))
    }

    @Test
    fun rejectsMismatchedMediaTypeAndQueueEngineDispatch() {
        assertEquals(QueueTaskDispatchTarget.INVALID, queueTaskDispatchTarget(QueueMediaType.AUDIO, QueueEngine.DASH))
        assertEquals(QueueTaskDispatchTarget.INVALID, queueTaskDispatchTarget(QueueMediaType.VIDEO, QueueEngine.AUDIO))
    }

    @Test
    fun explicitUserStopDoesNotAutomaticallyRescheduleTheQueue() {
        assertFalse(
            DownloadQueueStopPolicy.shouldReschedule(JobParameters.STOP_REASON_USER)
        )
    }

    @Test
    fun networkQuotaTimeoutAndDeviceStateStopsRemainRecoverable() {
        val systemStopReasons = listOf(
            JobParameters.STOP_REASON_CONSTRAINT_CONNECTIVITY,
            JobParameters.STOP_REASON_QUOTA,
            JobParameters.STOP_REASON_TIMEOUT,
            JobParameters.STOP_REASON_DEVICE_STATE
        )

        systemStopReasons.forEach { reason ->
            assertTrue("System stop reason $reason must remain recoverable", DownloadQueueStopPolicy.shouldReschedule(reason))
        }
    }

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

    @Test
    fun destroyedServiceClearsItsActiveServiceReference() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val controller = Robolectric.buildService(DownloadQueueJobService::class.java).create()
        try {
            assertTrue(DownloadQueueJobService.hasActiveOrPendingJob(context))
        } finally {
            controller.destroy()
        }

        assertFalse(DownloadQueueJobService.hasActiveOrPendingJob(context))
    }
}
