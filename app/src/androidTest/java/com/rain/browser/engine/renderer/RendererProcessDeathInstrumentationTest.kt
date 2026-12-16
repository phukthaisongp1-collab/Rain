package com.rain.browser.engine.renderer

import android.app.ActivityManager
import android.os.ParcelFileDescriptor
import android.os.Process
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RendererProcessDeathInstrumentationTest {
    @Test
    fun isolatedRendererOsProcessDeathTriggersBoundedRebindAndNewGeneration() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val activityManager = context.getSystemService(ActivityManager::class.java)
        val readyGenerations = LinkedBlockingQueue<Long>()
        val pongGenerations = LinkedBlockingQueue<Long>()
        val unavailableReasons = LinkedBlockingQueue<String>()
        val supervisor = RendererSupervisor(
            context,
            object : RendererListener {
                override fun onReady(generation: Long) {
                    readyGenerations.offer(generation)
                }

                override fun onPong(generation: Long) {
                    pongGenerations.offer(generation)
                }

                override fun onUnavailable(generation: Long, reason: String) {
                    unavailableReasons.offer(reason)
                }
            }
        )

        instrumentation.runOnMainSync {
            assertTrue("Initial Renderer bind failed", supervisor.bind())
        }

        try {
            val firstGeneration = readyGenerations.poll(15, TimeUnit.SECONDS)
                ?: throw AssertionError("Initial isolated Renderer handshake timed out")

            val rendererPid = awaitRendererPid(activityManager, context.packageName)
            assertNotEquals("Renderer must run in a separate process", Process.myPid(), rendererPid)

            val killOutput = executeShellCommand(
                instrumentation,
                "kill -9 $rendererPid"
            )
            assertTrue(
                "Renderer kill command reported an error: $killOutput",
                !killOutput.contains("Operation not permitted", ignoreCase = true)
            )

            val recoveredGeneration = readyGenerations.poll(20, TimeUnit.SECONDS)
                ?: throw AssertionError(
                    "Supervisor did not rebind after OS-level Renderer process death; " +
                        "unavailable=${unavailableReasons.toList()}"
                )
            assertTrue(
                "Rebound Renderer must use a new generation",
                recoveredGeneration > firstGeneration
            )

            instrumentation.runOnMainSync {
                assertTrue("Rebound Renderer did not accept PING", supervisor.ping())
            }
            val pongGeneration = pongGenerations.poll(10, TimeUnit.SECONDS)
                ?: throw AssertionError("Rebound Renderer did not answer PING")
            assertTrue(
                "PING response came from an obsolete generation",
                pongGeneration == recoveredGeneration
            )
            assertTrue(
                "OS process death was not reported to the Host",
                unavailableReasons.contains("RENDERER_PROCESS_DIED") ||
                    unavailableReasons.contains("RENDERER_BINDING_DIED")
            )
        } finally {
            instrumentation.runOnMainSync {
                supervisor.close()
            }
        }
    }

    private fun awaitRendererPid(
        activityManager: ActivityManager,
        packageName: String
    ): Int {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(15)
        while (System.nanoTime() < deadline) {
            val pid = activityManager.runningAppProcesses
                ?.firstOrNull { it.processName == "$packageName:renderer" }
                ?.pid
            if (pid != null && pid > 0) return pid
            Thread.sleep(100)
        }
        throw AssertionError("Isolated Renderer process was not visible to ActivityManager")
    }

    private fun executeShellCommand(
        instrumentation: android.app.Instrumentation,
        command: String
    ): String {
        val descriptor = instrumentation.uiAutomation.executeShellCommand(command)
        return ParcelFileDescriptor.AutoCloseInputStream(descriptor).bufferedReader().use(
            BufferedReader::readText
        )
    }
}
