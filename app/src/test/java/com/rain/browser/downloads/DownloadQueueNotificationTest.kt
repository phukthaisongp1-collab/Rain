package com.rain.browser.downloads

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DownloadQueueNotificationTest {
    @Test
    fun uidtNotificationExposesOpenLibraryPauseAndCancelActions() {
        val controller = Robolectric.buildService(DownloadQueueJobService::class.java).create()
        try {
            val notification = controller.get().buildNotification("RAIN Downloads", "1 MB")
            val titles = notification.actions.map { it.title.toString() }

            assertEquals(
                listOf("เปิดคลังวิดีโอ", "หยุดชั่วคราว", "ยกเลิกทั้งหมด"),
                titles
            )
            assertEquals("RAIN Downloads", notification.extras.getCharSequence(android.app.Notification.EXTRA_TITLE))
        } finally {
            controller.destroy()
        }
    }
}
