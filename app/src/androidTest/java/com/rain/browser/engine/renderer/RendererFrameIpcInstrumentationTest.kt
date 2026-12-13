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
}
