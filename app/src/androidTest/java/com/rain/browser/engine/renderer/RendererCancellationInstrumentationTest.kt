package com.rain.browser.engine.renderer

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.rain.browser.engine.renderer.singto.DisplayList
import com.rain.browser.engine.renderer.singto.RasterRect
import com.rain.browser.engine.renderer.singto.RgbaColor
import java.util.concurrent.CountDownLatch
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RendererCancellationInstrumentationTest {
    @Test
    fun cancellingOutstandingRenderDropsLateFrameAndKeepsSessionUsable() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val ready = CountDownLatch(1)
        val cancelAcknowledged = CountDownLatch(1)
        val pong = CountDownLatch(1)
        val frameCount = AtomicInteger()
        val frameReceived = CountDownLatch(1)
        val failures = LinkedBlockingQueue<String>()

        val supervisor = RendererSupervisor(
            instrumentation.targetContext,
            object : RendererListener {
                override fun onReady(generation: Long) {
                    ready.countDown()
                }

                override fun onPong(generation: Long) {
                    pong.countDown()
                }

                override fun onUnavailable(generation: Long, reason: String) {
                    failures.offer(reason)
                }

                override fun onCancelAcknowledged(correlationId: String) {
                    cancelAcknowledged.countDown()
                }

                override fun onFrame(requestId: String, frame: RendererFrameEnvelope) {
                    frameCount.incrementAndGet()
                    frame.close()
                    frameReceived.countDown()
                }
            }
        )

        val largeDisplayList = DisplayList.Builder()
            .fillRect(RasterRect(0, 0, 2048, 2048), RgbaColor(17, 29, 43))
            .build()

        instrumentation.runOnMainSync {
            assertTrue(supervisor.bind())
        }

        try {
            assertTrue("Renderer handshake timed out", ready.await(10, TimeUnit.SECONDS))

            instrumentation.runOnMainSync {
                assertTrue(supervisor.renderFrame(2048, 2048, largeDisplayList))
                assertTrue("Active render request was not cancellable", supervisor.cancelActiveRender())
            }

            assertTrue(
                "Renderer did not acknowledge cancellation",
                cancelAcknowledged.await(10, TimeUnit.SECONDS)
            )

            assertFalse(
                "A cancelled render must not deliver a late frame",
                waitForFrame(frameCount, 10, TimeUnit.SECONDS)
            )
            assertTrue("Unexpected Renderer failure: ${failures.peek()}", failures.isEmpty())

            instrumentation.runOnMainSync {
                assertTrue("Session did not accept PING after cancellation", supervisor.ping())
            }
            assertTrue("Renderer session did not recover after cancellation", pong.await(10, TimeUnit.SECONDS))
            assertEquals("Cancellation must not invalidate the renderer session", 0, frameCount.get())
            assertTrue("Unexpected Renderer failure after PING: ${failures.peek()}", failures.isEmpty())

            val recoveryDisplayList = DisplayList.Builder()
                .fillRect(RasterRect(0, 0, 2, 2), RgbaColor(7, 11, 13))
                .build()
            instrumentation.runOnMainSync {
                assertTrue("Renderer did not release its render slot after cancellation", supervisor.renderFrame(2, 2, recoveryDisplayList))
            }
            assertTrue("Renderer did not accept a frame after cancellation", frameReceived.await(10, TimeUnit.SECONDS))
            assertEquals("Only the post-cancellation recovery frame should reach the listener", 1, frameCount.get())
            assertTrue("Unexpected Renderer failure after recovery frame: ${failures.peek()}", failures.isEmpty())
        } finally {
            instrumentation.runOnMainSync {
                supervisor.close()
            }
        }
    }

    private fun waitForFrame(
        frameCount: AtomicInteger,
        timeout: Long,
        unit: TimeUnit
    ): Boolean {
        val deadline = System.nanoTime() + unit.toNanos(timeout)
        while (System.nanoTime() < deadline) {
            if (frameCount.get() > 0) return true
            Thread.sleep(25)
        }
        return frameCount.get() > 0
    }
}
