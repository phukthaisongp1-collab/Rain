package com.rain.browser.engine.renderer

import android.os.Debug
import android.os.SystemClock
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.rain.browser.engine.renderer.singto.DisplayList
import com.rain.browser.engine.renderer.singto.RasterRect
import com.rain.browser.engine.renderer.singto.RgbaColor
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RendererDescriptorLeakInstrumentationTest {
    @Test
    fun repeatedPfdFrameTransfersDoNotAccumulateHostDescriptors() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val ready = CountDownLatch(1)
        val failures = LinkedBlockingQueue<String>()
        val completedFrames = AtomicInteger()
        val supervisor = RendererSupervisor(
            instrumentation.targetContext,
            object : RendererListener {
                override fun onReady(generation: Long) {
                    ready.countDown()
                }

                override fun onPong(generation: Long) = Unit

                override fun onUnavailable(generation: Long, reason: String) {
                    failures.offer(reason)
                }

                override fun onFrame(requestId: String, frame: RendererFrameEnvelope) {
                    try {
                        frame.close()
                        Thread.sleep(RENDER_RELEASE_SETTLE_MS)
                    } finally {
                        completedFrames.incrementAndGet()
                    }
                }
            }
        )
        val displayList = DisplayList.Builder()
            .fillRect(RasterRect(0, 0, 2, 2), RgbaColor(19, 23, 29))
            .build()

        instrumentation.runOnMainSync {
            assertTrue("Renderer bind failed", supervisor.bind())
        }

        try {
            assertTrue("Renderer handshake timed out", ready.await(10, TimeUnit.SECONDS))
            Thread.sleep(250)
            val baselineDescriptors = openDescriptorCount()
            val baselineNativeHeap = Debug.getNativeHeapAllocatedSize()
            val stressStartedAt = SystemClock.elapsedRealtime()

            repeat(FRAME_CYCLES) { index ->
                val expectedFrameCount = index + 1
                val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10)
                instrumentation.runOnMainSync {
                    assertTrue(
                        "Renderer rejected frame request ${index + 1}",
                        supervisor.renderFrame(2, 2, displayList)
                    )
                }
                while (completedFrames.get() < expectedFrameCount && System.nanoTime() < deadline) {
                    Thread.sleep(10)
                }
                assertEquals(
                    "Frame ${index + 1} was not delivered and closed",
                    expectedFrameCount,
                    completedFrames.get()
                )
                assertTrue("Unexpected Renderer failure: ${failures.peek()}", failures.isEmpty())
            }

            Thread.sleep(500)
            val finalDescriptors = openDescriptorCount()
            val finalNativeHeap = Debug.getNativeHeapAllocatedSize()
            val stressDurationMs = (SystemClock.elapsedRealtime() - stressStartedAt).coerceAtLeast(1L)
            val framesPerSecond = FRAME_CYCLES * 1_000.0 / stressDurationMs
            assertTrue(
                "Host file descriptors grew from $baselineDescriptors to $finalDescriptors",
                finalDescriptors <= baselineDescriptors + MAX_DESCRIPTOR_GROWTH
            )
            Log.d(
                "RainIpcDiag",
                "descriptor_stress cycles=$FRAME_CYCLES duration_ms=$stressDurationMs frames_per_second=$framesPerSecond baseline_fd=$baselineDescriptors final_fd=$finalDescriptors baseline_native_heap=$baselineNativeHeap final_native_heap=$finalNativeHeap"
            )
            assertEquals(FRAME_CYCLES, completedFrames.get())
            assertTrue("Unexpected Renderer failure after stress: ${failures.peek()}", failures.isEmpty())
        } finally {
            instrumentation.runOnMainSync {
                supervisor.close()
            }
        }
    }

    private fun openDescriptorCount(): Int =
        File("/proc/self/fd").list()?.size
            ?: throw AssertionError("Unable to inspect host descriptor count")

    companion object {
        private const val FRAME_CYCLES = 50
        private const val MAX_DESCRIPTOR_GROWTH = 2
        private const val RENDER_RELEASE_SETTLE_MS = 50L
    }
}
