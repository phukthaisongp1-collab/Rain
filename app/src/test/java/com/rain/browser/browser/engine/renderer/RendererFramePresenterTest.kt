package com.rain.browser.browser.engine.renderer

import android.graphics.Bitmap
import android.graphics.Color
import android.os.ParcelFileDescriptor
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.material3.MaterialTheme
import com.rain.browser.browser.engine.ipc.RendererFrameHeader
import com.rain.browser.browser.engine.ipc.RendererPixelFormat
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RendererFramePresenterTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun receivesAndPresentsOnlyValidatedHostOwnedPixels() = runBlocking {
        val presenter = RendererFramePresenter(
            initialGeneration = 4L,
            initialViewportRevision = 2L,
            initialWidthPx = 2,
            initialHeightPx = 2,
        )
        val pipe = ParcelFileDescriptor.createPipe()
        val writerFailure = AtomicReference<Throwable?>()
        val writer = Thread {
            try {
                ParcelFileDescriptor.AutoCloseOutputStream(pipe[1]).use { output ->
                    output.write(
                        byteArrayOf(
                            0xFF.toByte(), 0x00, 0x00, 0xFF.toByte(),
                            0x00, 0xFF.toByte(), 0x00, 0xFF.toByte(),
                            0x00, 0x00, 0xFF.toByte(), 0xFF.toByte(),
                            0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(),
                        ),
                    )
                }
            } catch (failure: Throwable) {
                writerFailure.set(failure)
            }
        }

        try {
            writer.start()
            presenter.callback.onFrameReady(
                RendererFrameHeader(
                    documentGeneration = 4L,
                    frameSequence = 1L,
                    viewportRevision = 2L,
                    width = 2,
                    height = 2,
                    strideBytes = 8,
                    pixelFormat = RendererPixelFormat.RGBA_8888,
                    byteCount = 16L,
                ),
                pipe[0],
            )
            writer.join(TimeUnit.SECONDS.toMillis(5))
            assertFalse("Frame writer did not finish.", writer.isAlive)
            assertNull(writerFailure.get())

            val received = withTimeoutOrNull(5_000L) {
                presenter.frame.first { it != null }
            }
            assertNotNull(
                "Validated frame was not published. frameError=${presenter.frameError.value}",
                received,
            )
            val presentedBitmap = checkNotNull(received)
            assertEquals(Color.RED, presentedBitmap.getPixel(0, 0))
            assertEquals(Color.GREEN, presentedBitmap.getPixel(1, 0))
            assertEquals(Color.BLUE, presentedBitmap.getPixel(0, 1))
            assertEquals(Color.WHITE, presentedBitmap.getPixel(1, 1))
            assertNull(presenter.frameError.value)
            presenter.releaseFrame(presentedBitmap)
            assertTrue(presentedBitmap.isRecycled)
        } finally {
            presenter.close()
            runCatching { pipe[0].close() }
            runCatching { pipe[1].close() }
            if (writer.isAlive) {
                writer.interrupt()
                writer.join(TimeUnit.SECONDS.toMillis(1))
            }
        }
    }

    @Test
    fun composeFrameViewDisplaysTheLatestHostOwnedBitmap() = runBlocking {
        val presenter = RendererFramePresenter(
            initialGeneration = 8L,
            initialViewportRevision = 1L,
            initialWidthPx = 1,
            initialHeightPx = 1,
        )
        val pipe = ParcelFileDescriptor.createPipe()
        try {
            ParcelFileDescriptor.AutoCloseOutputStream(pipe[1]).use { output ->
                output.write(byteArrayOf(0xFF.toByte(), 0x00, 0x00, 0xFF.toByte()))
            }
            presenter.callback.onFrameReady(
                RendererFrameHeader(
                    documentGeneration = 8L,
                    frameSequence = 1L,
                    viewportRevision = 1L,
                    width = 1,
                    height = 1,
                    strideBytes = 4,
                    pixelFormat = RendererPixelFormat.RGBA_8888,
                    byteCount = 4L,
                ),
                pipe[0],
            )

            val bitmap = withTimeoutOrNull(5_000L) {
                presenter.frame.first { it != null }
            }
            assertNotNull(bitmap)
            assertEquals(Color.RED, checkNotNull(bitmap).getPixel(0, 0))

            composeRule.setContent {
                MaterialTheme {
                    RendererFrameView(presenter)
                }
            }
            composeRule.onNodeWithTag("renderer-frame").assertExists().assertIsDisplayed()
        } finally {
            composeRule.setContent { }
            presenter.close()
            runCatching { pipe[0].close() }
            runCatching { pipe[1].close() }
        }
    }

    @Test
    fun rejectsFrameFromAnObsoleteViewportBeforeQueueingIt() {
        val presenter = RendererFramePresenter(
            initialGeneration = 2L,
            initialViewportRevision = 5L,
            initialWidthPx = 1,
            initialHeightPx = 1,
        )
        val pipe = ParcelFileDescriptor.createPipe()
        try {
            presenter.callback.onFrameReady(
                RendererFrameHeader(
                    documentGeneration = 2L,
                    frameSequence = 1L,
                    viewportRevision = 4L,
                    width = 1,
                    height = 1,
                    strideBytes = 4,
                    pixelFormat = RendererPixelFormat.RGBA_8888,
                    byteCount = 4L,
                ),
                pipe[0],
            )
            assertNull(presenter.frame.value)
        } finally {
            presenter.close()
            runCatching { pipe[0].close() }
            runCatching { pipe[1].close() }
        }
    }

    @Test
    fun viewportChangeDropsThePreviousFrameAndRequiresNewRevision() {
        val presenter = RendererFramePresenter(
            initialGeneration = 1L,
            initialViewportRevision = 1L,
            initialWidthPx = 10,
            initialHeightPx = 10,
        )
        try {
            presenter.updateViewport(
                generation = 1L,
                viewportRevision = 2L,
                widthPx = 20,
                heightPx = 12,
            )
            assertNull(presenter.frame.value)
            presenter.updateViewport(
                generation = 2L,
                viewportRevision = 1L,
                widthPx = 20,
                heightPx = 12,
            )
            assertNull(presenter.frame.value)
        } finally {
            presenter.close()
        }
    }
}
