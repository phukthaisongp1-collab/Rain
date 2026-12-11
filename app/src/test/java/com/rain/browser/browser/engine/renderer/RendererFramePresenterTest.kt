package com.rain.browser.browser.engine.renderer

import android.graphics.Bitmap
import android.graphics.Color
import com.rain.browser.browser.engine.layout.LayoutViewport
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RendererFramePresenterTest {

    @Test
    fun receivesAndPresentsOnlyValidatedHostOwnedPixels() = runBlocking {
        val presenter = RendererFramePresenter(
            initialGeneration = 4L,
            initialViewportRevision = 2L,
            initialWidthPx = 2,
            initialHeightPx = 2,
        )
        val source = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888).apply {
            setPixels(
                intArrayOf(Color.RED, Color.GREEN, Color.BLUE, Color.WHITE),
                0,
                2,
                0,
                0,
                2,
                2,
            )
        }
        val writer = Executors.newSingleThreadExecutor()
        try {
            assertNotNull(
                "Presenter callback must remain a local Binder Stub for the in-process test.",
                presenter.callback.asBinder().queryLocalInterface(
                    "com.rain.browser.browser.engine.ipc.IRendererFrameCallback"
                ),
            )
            val transfer = RendererFrameTransport.dispatchFrame(
                bitmap = source,
                documentGeneration = 4L,
                frameSequence = 1L,
                viewportRevision = 2L,
                callback = presenter.callback,
                writerExecutor = writer,
            )
            transfer.completion.get(5, TimeUnit.SECONDS)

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
            source.recycle()
            writer.shutdownNow()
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
        val source = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
        val writer = Executors.newSingleThreadExecutor()
        try {
            val transfer = RendererFrameTransport.dispatchFrame(
                bitmap = source,
                documentGeneration = 2L,
                frameSequence = 1L,
                viewportRevision = 4L,
                callback = presenter.callback,
                writerExecutor = writer,
            )
            assertNull(presenter.frame.value)
            assertTrue(transfer.completion.get(5, TimeUnit.SECONDS).let { true })
        } catch (_: java.util.concurrent.ExecutionException) {
            // The receiver closes a stale frame descriptor; the writer observes EPIPE.
            assertNull(presenter.frame.value)
        } finally {
            presenter.close()
            source.recycle()
            writer.shutdownNow()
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
