package com.rain.browser.browser.engine.renderer

import android.graphics.Bitmap
import android.graphics.Color
import android.os.Build
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SingtoPfdIntegrationTest {
    @Test
    fun nativeWebRenderReadbackSurvivesExistingPfdFrameTransport() {
        assertTrue(
            "SINGTO PFD integration must run on Android ARM64",
            Build.SUPPORTED_ABIS.contains("arm64-v8a"),
        )

        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val externalFiles = context.getExternalFilesDir(null)
        assertTrue("App external files directory is unavailable", externalFiles != null)

        val frameFile = File(externalFiles!!, FRAME_FILE_NAME)
        assertTrue("SINGTO readback frame is missing: \${frameFile.absolutePath}", frameFile.isFile)

        val rgba = frameFile.readBytes()
        assertEquals("Unexpected SINGTO RGBA frame size", WIDTH * HEIGHT * BYTES_PER_PIXEL, rgba.size)

        val source = Bitmap.createBitmap(decodeRgba(rgba), WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val writerExecutor = Executors.newSingleThreadExecutor()
        val presenter = RendererFramePresenter(
            expectedDocumentGeneration = DOCUMENT_GENERATION,
            expectedViewportRevision = VIEWPORT_REVISION,
            expectedWidth = WIDTH,
            expectedHeight = HEIGHT,
        )
        var receivedFrame: Bitmap? = null

        try {
            assertQuadrants(source, "native readback")

            val transfer = RendererFrameTransport.dispatchFrame(
                bitmap = source,
                documentGeneration = DOCUMENT_GENERATION,
                frameSequence = FRAME_SEQUENCE,
                viewportRevision = VIEWPORT_REVISION,
                callback = presenter.callback,
                writerExecutor = writerExecutor,
            )
            transfer.completion.get(10, TimeUnit.SECONDS)

            val frame = runBlocking {
                withTimeout(10_000) {
                    presenter.frame.filterNotNull().first()
                }
            }
            receivedFrame = frame
            assertQuadrants(frame, "PFD-received frame")
        } finally {
            receivedFrame?.let(presenter::releaseFrame)
            source.recycle()
            presenter.close()
            writerExecutor.shutdownNow()
            writerExecutor.awaitTermination(5, TimeUnit.SECONDS)
        }
    }

    private fun decodeRgba(bytes: ByteArray): IntArray =
        IntArray(WIDTH * HEIGHT) { pixelIndex ->
            val offset = pixelIndex * BYTES_PER_PIXEL
            val red = bytes[offset].toInt() and 0xff
            val green = bytes[offset + 1].toInt() and 0xff
            val blue = bytes[offset + 2].toInt() and 0xff
            val alpha = bytes[offset + 3].toInt() and 0xff
            Color.argb(alpha, red, green, blue)
        }

    private fun assertQuadrants(bitmap: Bitmap, label: String) {
        assertEquals("$label top-left", Color.RED, bitmap.getPixel(4, 4))
        assertEquals("$label top-right", Color.GREEN, bitmap.getPixel(WIDTH - 4, 4))
        assertEquals("$label bottom-left", Color.BLUE, bitmap.getPixel(4, HEIGHT - 4))
        assertEquals("$label bottom-right", Color.WHITE, bitmap.getPixel(WIDTH - 4, HEIGHT - 4))
    }

    private companion object {
        const val FRAME_FILE_NAME = "singto-frame.rgba"
        const val WIDTH = 64
        const val HEIGHT = 64
        const val BYTES_PER_PIXEL = 4
        const val DOCUMENT_GENERATION = 1L
        const val VIEWPORT_REVISION = 1L
        const val FRAME_SEQUENCE = 1L
    }
}
