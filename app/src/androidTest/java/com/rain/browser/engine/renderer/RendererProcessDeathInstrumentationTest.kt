package com.rain.browser.engine.renderer

import android.os.ParcelFileDescriptor
import android.os.Process
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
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

            val processInfo = awaitRendererProcessInfo(instrumentation, context.packageName)
            val rendererPid = processInfo.pid
            val rendererUid = processInfo.uid
            assertNotEquals("Renderer must run in a separate process", Process.myPid(), rendererPid)
            assertNotEquals(
                "Renderer must run under an isolated UID",
                Process.myUid(),
                rendererUid
            )
            assertNotEquals(
                "Renderer must run under an isolated UID",
                Process.myUid(),
                rendererUid
            )

            val killOutput = executeShellCommand(
                instrumentation,
                "kill -9 $rendererPid; kill_status=$?; echo KILL_EXIT_CODE=\$kill_status"
            )
            assertTrue(
                "Renderer OS process kill failed: $killOutput",
                killOutput.contains("KILL_EXIT_CODE=0") &&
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

    private fun awaitRendererProcessInfo(
        instrumentation: android.app.Instrumentation,
        packageName: String
    ): RendererProcessInfo {
        val processName = "$packageName:renderer"
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(15)
        var matchingDumpLines = ""

        while (System.nanoTime() < deadline) {
            val pidOutput = executeShellCommand(instrumentation, "pidof $processName")
            val pidFromPidof = pidOutput.trim()
                .split(Regex("\\s+"))
                .firstOrNull()
                ?.toIntOrNull()
            if (pidFromPid != null && pidFromPid > 0) {
                val uid = readProcessUid(instrumentation, pidFromPid, processName)
                if (uid != null) return RendererProcessInfo(pidFromPid, uid)
            }

            val processList = executeShellCommand(instrumentation, "ps -A")
            val pidFromPs = processList.lineSequence()
                .mapNotNull { line ->
                    val columns = line.trim().split(Regex("\\s+"))
                    if (columns.lastOrNull() == processName) {
                        columns.getOrNull(1)?.toIntOrNull()
                    } else {
                        null
                    }
                }
                .firstOrNull()
            if (pidFromPs != null && pidFromPs > 0) {
                val uid = readProcessUid(instrumentation, pidFromPs, processName)
                if (uid != null) return RendererProcessInfo(pidFromPs, uid)
            }

            val activityDump = executeShellCommand(instrumentation, "dumpsys activity processes")
            val dumpLines = activityDump.lineSequence().toList()
            val processLineIndex = dumpLines.indexOfFirst { it.contains(processName) }
            if (processLineIndex >= 0) {
                val processLine = dumpLines[processLineIndex]
                matchingDumpLines = dumpLines
                    .subList((processLineIndex - 1).coerceAtLeast(0), (processLineIndex + 2).coerceAtMost(dumpLines.size))
                    .joinToString("\\n")
                val marker = ":$processName/"
                val pidFromDump = processLine.substringBefore(marker)
                    .trim()
                    .split(Regex("\\s+"))
                    .lastOrNull()
                    ?.toIntOrNull()
                val uidFromDump = Regex("""\\bUID\\s+(\\d+)\\b""")
                    .find(matchingDumpLines)
                    ?.groupValues
                    ?.getOrNull(1)
                    ?.toIntOrNull()
                if (pidFromDump != null && pidFromDump > 0 && uidFromDump != null) {
                    return RendererProcessInfo(pidFromDump, uidFromDump)
                }
                if (pidFromDump != null && pidFromDump > 0) {
                    val uid = readProcessUid(instrumentation, pidFromDump, processName)
                    if (uid != null) return RendererProcessInfo(pidFromDump, uid)
                }
            }
            Thread.sleep(100)
        }
        throw AssertionError(
            "Unable to resolve isolated Renderer PID/UID from pidof, ps or dumpsys. " +
                "Matching dumpsys lines: $matchingDumpLines"
        )
    }

    private fun readProcessUid(
        instrumentation: android.app.Instrumentation,
        pid: Int,
        processName: String
    ): Int? {
        val uidOutput = executeShellCommand(
            instrumentation,
            "awk '/^Uid:/ { print \\$2; exit }' /proc/$pid/status"
        )
        val uidFromProc = uidOutput.trim().toIntOrNull()
        if (uidFromProc != null) return uidFromProc

        val activityDump = executeShellCommand(instrumentation, "dumpsys activity processes")
        val processLineIndex = activityDump.lineSequence().indexOfFirst { it.contains(processName) }
        if (processLineIndex < 0) return null
        val lines = activityDump.lines()
        val relevant = lines.subList(
            (processLineIndex - 1).coerceAtLeast(0),
            (processLineIndex + 2).coerceAtMost(lines.size)
        ).joinToString("\\n")
        return Regex("""\\bUID\\s+(\\d+)\\b""")
            .find(relevant)
            ?.groupValues
            ?.getOrNull(1)
            ?.toIntOrNull()
    }

    private data class RendererProcessInfo(val pid: Int, val uid: Int)

    private fun executeShellCommand(
        instrumentation: android.app.Instrumentation,
        command: String
    ): String {
        val descriptor = instrumentation.uiAutomation.executeShellCommand(command)
        return ParcelFileDescriptor.AutoCloseInputStream(descriptor).bufferedReader().use { it.readText() }
    }
}
