package com.rain.browser.engine.renderer

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.rain.browser.engine.renderer.singto.CpuSoftwareRasterizer
import com.rain.browser.engine.renderer.singto.DisplayList
import com.rain.browser.engine.renderer.singto.RasterRect
import com.rain.browser.engine.renderer.singto.RgbaColor
import java.io.ByteArrayOutputStream
import java.util.concurrent.CountDownLatch
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RendererFrameIpcInstrumentationTest {
    @Test
    fun isolatedRendererReturnsCpuRasterizedPixelsThroughMessengerAndPfd() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val ready = CountDownLatch(1)
        val frameReady = CountDownLatch(1)
        val frameBytes = LinkedBlockingQueue<ByteArray>()
        val failures = LinkedBlockingQueue<String>()

        val displayList = DisplayList.Builder()
            .fillRect(RasterRect(0, 0, 2, 1), RgbaColor(12, 34, 56))
            .build()
        val expected = CpuSoftwareRasterizer().rasterize(2, 1, displayList).copyPixels()

        val supervisor = RendererSupervisor(
            context,
            object : RendererListener {
                override fun onReady(generation: Long) {
                    ready.countDown()
                }

                override fun onPong(generation: Long) = Unit

                override fun onUnavailable(generation: Long, reason: String) {
                    failures.offer(reason)
                }

                override fun onFrame(frame: RendererFrameEnvelope) {
                    Thread({
                        try {
                            val bytes = frame.openInputStream().use { input ->
                                ByteArrayOutputStream().use { output ->
                                    input.copyTo(output)
                                    output.toByteArray()
                                }
                            }
                            frameBytes.offer(bytes)
                        } catch (error: Exception) {
                            failures.offer(error.javaClass.simpleName + ":" + error.message)
                        } finally {
                            frame.close()
                            frameReady.countDown()
                        }
                    }, "singto-frame-ipc-test-reader").apply {
                        isDaemon = true
                        start()
                    }
                }
            }
        )

        instrumentation.runOnMainSync {
            assertTrue(supervisor.bind())
        }
        try {
            assertTrue("Renderer handshake timed out", ready.await(10, TimeUnit.SECONDS))
            instrumentation.runOnMainSync {
                assertTrue(supervisor.renderFrame(2, 1, displayList))
            }
            assertTrue("Renderer frame response timed out", frameReady.await(15, TimeUnit.SECONDS))
            assertArrayEquals(expected, frameBytes.poll(1, TimeUnit.SECONDS))
            assertTrue("Unexpected Renderer failure: ${failures.peek()}", failures.isEmpty())
        } finally {
            instrumentation.runOnMainSync {
                supervisor.close()
            }
        }
    }
    @Test
    fun isolatedRendererReturnsCorrectFramesAcrossViewportResize() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val ready = CountDownLatch(1)
        val frames = LinkedBlockingQueue<FrameSnapshot>()
        val failures = LinkedBlockingQueue<String>()

        val supervisor = RendererSupervisor(
            context,
            object : RendererListener {
                override fun onReady(generation: Long) {
                    ready.countDown()
                }

                override fun onPong(generation: Long) = Unit

                override fun onUnavailable(generation: Long, reason: String) {
                    failures.offer(reason)
                }

                override fun onFrame(frame: RendererFrameEnvelope) {
                    try {
                        val bytes = frame.openInputStream().use { input ->
                            ByteArrayOutputStream().use { output ->
                                input.copyTo(output)
                                output.toByteArray()
                            }
                        }
                        frames.offer(
                            FrameSnapshot(
                                width = frame.width,
                                height = frame.height,
                                strideBytes = frame.strideBytes,
                                byteLength = frame.byteLength,
                                sequence = frame.sequence,
                                rendererGeneration = frame.rendererGeneration,
                                pixels = bytes
                            )
                        )
                    } catch (error: Exception) {
                        failures.offer(error.javaClass.simpleName + ":" + error.message)
                    } finally {
                        frame.close()
                    }
                }
            }
        )

        instrumentation.runOnMainSync {
            assertTrue(supervisor.bind())
        }
        try {
            assertTrue("Renderer handshake timed out", ready.await(10, TimeUnit.SECONDS))

            val viewportCases = listOf(
                Triple(3, 2, RgbaColor(21, 43, 65)),
                Triple(2, 3, RgbaColor(87, 65, 43))
            )
            var previousSequence = 0L
            viewportCases.forEach { (width, height, color) ->
                val displayList = DisplayList.Builder()
                    .fillRect(RasterRect(0, 0, width, height), color)
                    .build()
                val expected = CpuSoftwareRasterizer()
                    .rasterize(width, height, displayList)
                    .copyPixels()

                instrumentation.runOnMainSync {
                    assertTrue(
                        "Renderer rejected viewport " + width + "x" + height,
                        supervisor.renderFrame(width, height, displayList)
                    )
                }

                val actual = frames.poll(15, TimeUnit.SECONDS)
                assertTrue("Renderer frame response timed out", actual != null)
                actual ?: throw AssertionError("Missing Renderer frame")
                assertEquals(width, actual.width)
                assertEquals(height, actual.height)
                assertEquals(width * CpuSoftwareRasterizer.BYTES_PER_PIXEL, actual.strideBytes)
                assertEquals((width * height * CpuSoftwareRasterizer.BYTES_PER_PIXEL).toLong(), actual.byteLength)
                assertTrue("Renderer sequence must increase", actual.sequence > previousSequence)
                assertTrue("Renderer generation must be positive", actual.rendererGeneration > 0L)
                assertArrayEquals(expected, actual.pixels)
                previousSequence = actual.sequence
            }
            assertTrue("Unexpected Renderer failure: " + failures.peek(), failures.isEmpty())
        } finally {
            instrumentation.runOnMainSync {
                supervisor.close()
            }
        }
    }

    private data class FrameSnapshot(
        val width: Int,
        val height: Int,
        val strideBytes: Int,
        val byteLength: Long,
        val sequence: Long,
        val rendererGeneration: Long,
        val pixels: ByteArray
    )

}
