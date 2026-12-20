package com.rain.browser.engine.renderer

import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.Process
import android.util.Log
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
        logDeviceEnvironment(context.packageName)
        val processName = "${context.packageName}:renderer"
        var rendererPidForDiagnostics: Int? = null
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
            rendererPidForDiagnostics = rendererPid
            val rendererUid = processInfo.uid
            logProcessSnapshot(instrumentation, processName, rendererPid, "before_kill")
            Log.i(DIAGNOSTIC_TAG, "renderer_identity pid=$rendererPid uid=$rendererUid process=$processName isolated_uid=${rendererUid != Process.myUid()}")
            assertNotEquals("Renderer must run in a separate process", Process.myPid(), rendererPid)
            assertNotEquals(
                "Renderer must run under an isolated UID",
                Process.myUid(),
                rendererUid
            )

            val killResult = executeShellCommandResult(instrumentation, "kill -9 $rendererPid")
            Log.i(DIAGNOSTIC_TAG, "kill_result pid=$rendererPid stdout=${killResult.stdout.trim().replace("\n", " | ")} stderr=${killResult.stderr.trim().replace("\n", " | ")} exitCode=${killResult.exitCode}")
            val oldPidGone = waitForPidToDisappear(instrumentation, processName, rendererPid, 5_000L)
            Log.i(DIAGNOSTIC_TAG, "old_pid_state pid=$rendererPid gone=$oldPidGone")
            logProcessSnapshot(instrumentation, processName, rendererPid, "after_kill")

            val recoveredGeneration = readyGenerations.poll(20, TimeUnit.SECONDS)
                ?: throw AssertionError(
                    "Supervisor did not rebind after OS-level Renderer process death; " +
                        "unavailable=${unavailableReasons.toList()}"
                )
            runCatching { awaitRendererProcessInfo(instrumentation, context.packageName) }
                .onSuccess { recovered ->
                    Log.i(DIAGNOSTIC_TAG, "recovered_renderer_identity oldPid=$rendererPid newPid=${recovered.pid} newUid=${recovered.uid} pidChanged=${recovered.pid != rendererPid} process=$processName")
                    logProcessSnapshot(instrumentation, processName, recovered.pid, "after_rebind")
                }
                .onFailure { error -> Log.w(DIAGNOSTIC_TAG, "recovered_renderer_identity unavailable=${error.message}") }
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
            rendererPidForDiagnostics?.let { pid ->
                logProcessSnapshot(instrumentation, processName, pid, "test_finally")
            }
            dumpRelevantLogcat(instrumentation, processName)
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
        var matchingDumpLines = ""

        repeat(5) {
            val pidOutput = executeShellCommand(instrumentation, "pidof $processName")
            val pidFromPidof = pidOutput.trim()
                .split(Regex("\\s+"))
                .firstOrNull()
                ?.toIntOrNull()
            if (pidFromPidof != null && pidFromPidof > 0) {
                val uid = readProcessUid(instrumentation, pidFromPidof, processName)
                if (uid != null) return RendererProcessInfo(pidFromPidof, uid)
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
                    .subList(
                        (processLineIndex - 1).coerceAtLeast(0),
                        (processLineIndex + 2).coerceAtMost(dumpLines.size)
                    )
                    .joinToString("\n")
                val pidFromDump = Regex(
                    """ProcessRecord\{[^}]*\s(\d+):${Regex.escape(processName)}(?=[:/])"""
                )
                    .find(processLine)
                    ?.groupValues
                    ?.getOrNull(1)
                    ?.toIntOrNull()
                val uidFromDump = Regex("""\bUID\s+(\d+)\b""")
                    .find(matchingDumpLines)
                    ?.groupValues
                    ?.getOrNull(1)
                    ?.toIntOrNull()
                if (pidFromDump != null && pidFromDump > 0) {
                    val uid = uidFromDump ?: readProcessUid(instrumentation, pidFromDump, processName)
                    if (uid != null) return RendererProcessInfo(pidFromDump, uid)
                }
            }
            Thread.sleep(250)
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
            "awk '/^Uid:/ { print \$2; exit }' /proc/$pid/status"
        )
        val uidFromProc = uidOutput.trim().toIntOrNull()
        if (uidFromProc != null) return uidFromProc

        val activityDump = executeShellCommand(instrumentation, "dumpsys activity processes")
        val dumpLines = activityDump.lineSequence().toList()
        val processLineIndex = dumpLines.indexOfFirst { it.contains(processName) }
        if (processLineIndex < 0) return null
        val relevant = dumpLines.subList(
            (processLineIndex - 1).coerceAtLeast(0),
            (processLineIndex + 2).coerceAtMost(dumpLines.size)
        ).joinToString("\n")
        return Regex("""\bUID\s+(\d+)\b""")
            .find(relevant)
            ?.groupValues
            ?.getOrNull(1)
            ?.toIntOrNull()
    }

    private data class RendererProcessInfo(val pid: Int, val uid: Int)

    private data class ShellCommandResult(
        val stdout: String,
        val stderr: String,
        val exitCode: Int?
    )

    private fun logDeviceEnvironment(packageName: String) {
        Log.i(
            DIAGNOSTIC_TAG,
            "device_environment package=$packageName manufacturer=\${Build.MANUFACTURER} model=\${Build.MODEL} " +
                "device=\${Build.DEVICE} product=\${Build.PRODUCT} androidRelease=\${Build.VERSION.RELEASE} " +
                "apiLevel=\${Build.VERSION.SDK_INT} fingerprint=\${Build.FINGERPRINT}"
        )
    }

    private fun logProcessSnapshot(
        instrumentation: android.app.Instrumentation,
        processName: String,
        expectedPid: Int,
        phase: String
    ): List<String> {
        val ps = executeShellCommandResult(instrumentation, "ps -A")
        val lines = ps.stdout.lineSequence().toList()
        val header = lines.firstOrNull().orEmpty()
        val rendererRows = lines.filter { line ->
            val columns = line.trim().split(Regex("\\s+"))
            line.contains(processName) || columns.getOrNull(1) == expectedPid.toString()
        }
        Log.i(
            DIAGNOSTIC_TAG,
            "ps_snapshot phase=$phase exitCode=\${ps.exitCode} header=$header rendererRows=\${rendererRows.joinToString(" || ")} " +
                "stderr=\${ps.stderr.trim().replace("\n", " | ")}"
        )

        val activity = executeShellCommandResult(instrumentation, "dumpsys activity processes")
        val activityLines = activity.stdout.lineSequence().toList()
        val processIndex = activityLines.indexOfFirst { it.contains(processName) }
        val processContext = if (processIndex >= 0) {
            activityLines.subList(
                (processIndex - 1).coerceAtLeast(0),
                (processIndex + 2).coerceAtMost(activityLines.size)
            ).joinToString(" | ")
        } else {
            "no matching ProcessRecord"
        }
        Log.i(
            DIAGNOSTIC_TAG,
            "activity_process_snapshot phase=$phase exitCode=\${activity.exitCode} process=$processName details=$processContext"
        )
        return rendererRows
    }

    private fun waitForPidToDisappear(
        instrumentation: android.app.Instrumentation,
        processName: String,
        pid: Int,
        timeoutMs: Long
    ): Boolean {
        val deadline = android.os.SystemClock.elapsedRealtime() + timeoutMs
        while (android.os.SystemClock.elapsedRealtime() < deadline) {
            val ps = executeShellCommandResult(instrumentation, "ps -A")
            val stillPresent = ps.stdout.lineSequence().any { line ->
                val columns = line.trim().split(Regex("\\s+"))
                columns.getOrNull(1) == pid.toString() && line.contains(processName)
            }
            if (!stillPresent) return true
            Thread.sleep(200)
        }
        return false
    }

    private fun dumpRelevantLogcat(
        instrumentation: android.app.Instrumentation,
        processName: String
    ) {
        val result = executeShellCommandResult(instrumentation, "logcat -d -v threadtime -t 1500")
        Log.i(
            DIAGNOSTIC_TAG,
            "logcat_capture exitCode=\${result.exitCode} stderr=\${result.stderr.trim().replace("\n", " | ")}"
        )
        result.stdout.lineSequence()
            .filter { line ->
                line.contains("ActivityManager") ||
                    line.contains("RainIpcDiag") ||
                    line.contains(processName) ||
                    (line.contains("Process") && line.contains("died"))
            }
            .takeLast(250)
            .forEach { line -> Log.i(DIAGNOSTIC_TAG, "logcat $line") }
    }

    private fun executeShellCommand(
        instrumentation: android.app.Instrumentation,
        command: String
    ): String = executeShellCommandResult(instrumentation, command).stdout

    private fun executeShellCommandResult(
        instrumentation: android.app.Instrumentation,
        command: String
    ): ShellCommandResult {
        val wrappedCommand = "$command; __rain_exit_code=\$?; printf '\\n__RAIN_EXIT_CODE__=%s\\n' \"\$__rain_exit_code\""
        val descriptors = instrumentation.uiAutomation.executeShellCommandRwe(wrappedCommand)
        descriptors[2].close()
        val stdout = ParcelFileDescriptor.AutoCloseInputStream(descriptors[0])
            .bufferedReader()
            .use { it.readText() }
        val stderr = ParcelFileDescriptor.AutoCloseInputStream(descriptors[1])
            .bufferedReader()
            .use { it.readText() }
        val exitCode = Regex("__RAIN_EXIT_CODE__=(\\d+)")
            .find(stdout)
            ?.groupValues
            ?.getOrNull(1)
            ?.toIntOrNull()
        return ShellCommandResult(
            stdout = stdout.replace(Regex("(?m)^__RAIN_EXIT_CODE__=\\d+\\s*$"), "").trimEnd(),
            stderr = stderr,
            exitCode = exitCode
        )
    }

    companion object {
        private const val DIAGNOSTIC_TAG = "RainIpcDiag"
    }
}
