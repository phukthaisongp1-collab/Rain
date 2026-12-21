package com.rain.browser.engine.renderer

import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.Process
import android.os.SystemClock
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.rain.browser.engine.renderer.diagnostic.N6RendererProcessDeathTestCommand
import java.util.concurrent.Executors
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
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
        val readyCallbackCount = AtomicInteger()
        logDeviceEnvironment(context.packageName)
        val processName = "${context.packageName}:renderer"
        var rendererPidForDiagnostics: Int? = null
        val supervisor = RendererSupervisor(
            context,
            object : RendererListener {
                override fun onReady(generation: Long) {
                    readyCallbackCount.incrementAndGet()
                    Log.i(DIAGNOSTIC_TAG, "listener_callback=onReady timestamp_ms=${SystemClock.elapsedRealtime()} thread=${Thread.currentThread().name} generation=$generation")
                    readyGenerations.offer(generation)
                }

                override fun onPong(generation: Long) {
                    Log.i(DIAGNOSTIC_TAG, "listener_callback=onPong timestamp_ms=${SystemClock.elapsedRealtime()} thread=${Thread.currentThread().name} generation=$generation")
                    pongGenerations.offer(generation)
                }

                override fun onUnavailable(generation: Long, reason: String) {
                    Log.i(DIAGNOSTIC_TAG, "listener_callback=onUnavailable timestamp_ms=${SystemClock.elapsedRealtime()} thread=${Thread.currentThread().name} generation=$generation reason=$reason")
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
            Log.i(
                DIAGNOSTIC_TAG,
                "renderer_identity source=${processInfo.source} pid=$rendererPid uid=$rendererUid " +
                    "user=${processInfo.user} process=$processName hostPid=${Process.myPid()} " +
                    "hostUid=${Process.myUid()} isolated=${rendererUid != Process.myUid()}"
            )
            assertNotEquals("Renderer must run in a separate process", Process.myPid(), rendererPid)
            assertNotEquals(
                "Renderer must run under an isolated UID",
                Process.myUid(),
                rendererUid
            )
            assertTrue(
                "Renderer UID must be formatted as an isolated Android UID (u0_iNNN): ${processInfo.user}",
                ISOLATED_UID_PATTERN.matches(processInfo.user)
            )

            val crashCommandSent = N6RendererProcessDeathTestCommand.send(supervisor)
            Log.i(
                DIAGNOSTIC_TAG,
                "renderer_test_process_death_command_sent=$crashCommandSent targetPid=$rendererPid"
            )
            assertTrue(
                "N6 diagnostic self-termination command was not sent to the bound Renderer",
                crashCommandSent
            )

            logProcessSnapshot(instrumentation, processName, rendererPid, "immediately_after_kill")
            val oldPidGone = awaitRendererProcessExit(instrumentation, processName, rendererPid, rendererUid)
            logProcessSnapshot(instrumentation, processName, rendererPid, "after_kill_wait")
            runCatching { dumpRelevantLogcat(instrumentation, processName) }
                .onFailure { error -> Log.e(DIAGNOSTIC_TAG, "post_kill_logcat_capture_failed error=${error.message}") }
            Log.i(
                DIAGNOSTIC_TAG,
                "old_pid_state phase=after_kill pid=$rendererPid stillPresent=${!oldPidGone}"
            )
            assertTrue("Old Renderer PID $rendererPid remained alive after kill -9", oldPidGone)

            val recoveredGeneration = readyGenerations.poll(20, TimeUnit.SECONDS)
                ?: throw AssertionError(
                    "Supervisor did not rebind after OS-level Renderer process death; " +
                        "unavailable=${unavailableReasons.toList()}"
                )
            val recovered = awaitRendererProcessInfo(instrumentation, context.packageName)
            rendererPidForDiagnostics = recovered.pid
            Log.i(
                DIAGNOSTIC_TAG,
                "recovered_renderer_identity oldPid=$rendererPid newPid=${recovered.pid} " +
                    "newUid=${recovered.uid} newUser=${recovered.user} " +
                    "pidChanged=${recovered.pid != rendererPid} source=${recovered.source}"
            )
            logProcessSnapshot(instrumentation, processName, recovered.pid, "after_rebind")
            assertNotEquals("Rebound Renderer must have a new OS PID", rendererPid, recovered.pid)
            assertTrue(
                "Rebound Renderer must remain isolated: ${recovered.user}",
                ISOLATED_UID_PATTERN.matches(recovered.user)
            )
            assertEquals(
                "Renderer generation must advance exactly once after one process death",
                firstGeneration + 1L,
                recoveredGeneration
            )

            instrumentation.runOnMainSync {
                assertTrue("Rebound Renderer did not accept PING", supervisor.ping())
            }
            val pongGeneration = pongGenerations.poll(10, TimeUnit.SECONDS)
                ?: throw AssertionError("Rebound Renderer did not answer PING")
            assertEquals(
                "PING response came from an obsolete generation",
                recoveredGeneration,
                pongGeneration
            )
            assertTrue(
                "OS process death was not reported to the Host",
                unavailableReasons.contains("RENDERER_PROCESS_DIED") ||
                    unavailableReasons.contains("RENDERER_BINDING_DIED")
            )

            logProcessSnapshot(instrumentation, processName, recovered.pid, "before_restart_limit_probe")
            val secondCrashCommandSent = N6RendererProcessDeathTestCommand.send(supervisor)
            assertTrue("Second isolated Renderer self-termination command was not sent", secondCrashCommandSent)
            val recoveredPidGone = awaitRendererProcessExit(
                instrumentation,
                processName,
                recovered.pid,
                recovered.uid
            )
            logProcessSnapshot(instrumentation, processName, recovered.pid, "after_restart_limit_probe")
            assertTrue("Second Renderer PID ${recovered.pid} remained alive after self-termination", recoveredPidGone)
            assertTrue(
                "Supervisor did not report the configured restart limit",
                awaitUnavailableReason(unavailableReasons, "RESTART_LIMIT_REACHED", 10_000L)
            )
            assertNull(
                "Supervisor unexpectedly created a third Renderer generation",
                readyGenerations.poll(2, TimeUnit.SECONDS)
            )
            assertTrue(
                "Renderer process was automatically restarted after the configured restart limit",
                awaitNoRendererProcess(instrumentation, processName, setOf(recovered.pid), 5_000L)
            )
            assertFalse(
                "A stale reconnect produced a protocol error after restart limit",
                unavailableReasons.contains("REPLAYED_OR_OUT_OF_ORDER") ||
                    unavailableReasons.contains("INVALID_RENDERER_HANDSHAKE")
            )
            assertEquals("Duplicate or unexpected Renderer ready callbacks were observed", 2, readyCallbackCount.get())
            assertTrue("Unexpected stale PONG callback after the second process death", pongGenerations.isEmpty())
        } finally {
            rendererPidForDiagnostics?.let { pid ->
                runCatching {
                    val finalRows = logProcessSnapshot(instrumentation, processName, pid, "test_finally")
                    val oldPidStillPresent = finalRows.any { row -> row.pid == pid }
                    Log.i(
                        DIAGNOSTIC_TAG,
                        "old_pid_state phase=test_finally pid=$pid stillPresent=$oldPidStillPresent"
                    )
                }.onFailure { error ->
                    Log.e(DIAGNOSTIC_TAG, "final_process_snapshot_failed error=${error.message}")
                }
            }
            runCatching { dumpRelevantLogcat(instrumentation, processName) }
                .onFailure { error ->
                    Log.e(DIAGNOSTIC_TAG, "final_logcat_capture_failed error=${error.message}")
                }
            instrumentation.runOnMainSync {
                supervisor.close()
            }
        }
    }

    @Test
    fun isolatedRendererCrashTriggersBinderDeathAndAutomaticRebind() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val readyGenerations = LinkedBlockingQueue<Long>()
        val pongGenerations = LinkedBlockingQueue<Long>()
        val unavailableReasons = LinkedBlockingQueue<String>()
        val processName = "${context.packageName}:renderer"
        var rendererPidForDiagnostics: Int? = null
        var rendererUidForDiagnostics: Int? = null
        val supervisor = RendererSupervisor(
            context,
            object : RendererListener {
                override fun onReady(generation: Long) {
                    readyGenerations.offer(generation)
                    Log.i(DIAGNOSTIC_TAG, "crash_test_onReady generation=$generation")
                }

                override fun onPong(generation: Long) {
                    pongGenerations.offer(generation)
                }

                override fun onUnavailable(generation: Long, reason: String) {
                    unavailableReasons.offer(reason)
                    Log.i(DIAGNOSTIC_TAG, "crash_test_onUnavailable generation=$generation reason=$reason")
                }
            }
        )

        instrumentation.runOnMainSync {
            assertTrue("Initial Renderer bind failed for Binder-death test", supervisor.bind())
        }
        try {
            val firstGeneration = readyGenerations.poll(15, TimeUnit.SECONDS)
                ?: throw AssertionError("Initial Renderer handshake timed out for Binder-death test")
            val firstProcess = awaitRendererProcessInfo(instrumentation, context.packageName)
            rendererPidForDiagnostics = firstProcess.pid
            rendererUidForDiagnostics = firstProcess.uid
            assertNotEquals("Renderer must remain isolated before crash", Process.myUid(), firstProcess.uid)
            assertTrue("Renderer UID is not isolated: ${firstProcess.user}", ISOLATED_UID_PATTERN.matches(firstProcess.user))
            logProcessSnapshot(instrumentation, processName, firstProcess.pid, "before_debug_crash")

            assertTrue(
                "N6 debug crash command was not sent",
                N6RendererProcessDeathTestCommand.send(
                    supervisor,
                    N6RendererProcessDeathTestCommand.CRASH_PAYLOAD
                )
            )
            assertTrue(
                "Uncaught Renderer crash did not remove the old isolated PID",
                awaitRendererProcessExit(instrumentation, processName, firstProcess.pid, firstProcess.uid)
            )
            logProcessSnapshot(instrumentation, processName, firstProcess.pid, "after_debug_crash")
            assertTrue(
                "Host did not receive Binder/process death callback",
                awaitAnyUnavailableReason(
                    unavailableReasons,
                    setOf("RENDERER_PROCESS_DIED", "RENDERER_BINDING_DIED"),
                    10_000L
                ) != null
            )

            val recoveredGeneration = readyGenerations.poll(20, TimeUnit.SECONDS)
                ?: throw AssertionError("Supervisor did not rebind after the debug Renderer crash")
            val recovered = awaitRendererProcessInfo(instrumentation, context.packageName)
            rendererPidForDiagnostics = recovered.pid
            rendererUidForDiagnostics = recovered.uid
            assertNotEquals("Crash recovery must create a new Renderer PID", firstProcess.pid, recovered.pid)
            assertNotEquals("Recovered Renderer must remain isolated", Process.myUid(), recovered.uid)
            assertTrue("Recovered Renderer UID is not isolated: ${recovered.user}", ISOLATED_UID_PATTERN.matches(recovered.user))
            assertEquals("Crash recovery must advance generation exactly once", firstGeneration + 1L, recoveredGeneration)
            instrumentation.runOnMainSync {
                assertTrue("Recovered Renderer did not accept PING after Binder death", supervisor.ping())
            }
            val pongGeneration = pongGenerations.poll(10, TimeUnit.SECONDS)
                ?: throw AssertionError("Recovered Renderer did not answer PING after Binder death")
            assertEquals("PING response came from stale generation", recoveredGeneration, pongGeneration)
        } finally {
            rendererPidForDiagnostics?.let { pid ->
                runCatching {
                    logProcessSnapshot(instrumentation, processName, pid, "crash_test_finally")
                }.onFailure { error ->
                    Log.e(DIAGNOSTIC_TAG, "crash_test_final_snapshot_failed error=${error.message}")
                }
            }
            runCatching { dumpRelevantLogcat(instrumentation, processName) }
                .onFailure { error -> Log.e(DIAGNOSTIC_TAG, "crash_test_logcat_failed error=${error.message}") }
            instrumentation.runOnMainSync { supervisor.close() }
        }
    }

    private fun awaitRendererProcessInfo(
        instrumentation: android.app.Instrumentation,
        packageName: String
    ): RendererProcessInfo {
        val processName = "$packageName:renderer"
        var matchingDumpLines = "not queried"

        repeat(PROCESS_LOOKUP_ATTEMPTS) { attempt ->
            val pidResult = executeShellCommandResult(instrumentation, "pidof $processName")
            val pidFromPidof = pidResult.stdout.trim()
                .split(Regex("\\s+"))
                .firstOrNull()
                ?.toIntOrNull()
            Log.i(
                DIAGNOSTIC_TAG,
                "pid_lookup source=pidof attempt=${attempt + 1} exitCode=${pidResult.exitCode} " +
                    "stdout=${compact(pidResult.stdout)} stderr=${compact(pidResult.stderr)}"
            )
            if (pidFromPidof != null && pidFromPidof > 0) {
                val uid = readProcessUid(instrumentation, pidFromPidof)
                if (uid != null) {
                    return RendererProcessInfo(
                        pidFromPidof,
                        uid,
                        readProcessUser(instrumentation, pidFromPidof) ?: "uid:$uid",
                        processName,
                        "pidof+/proc"
                    )
                }
            }

            val psResult = executeShellCommandResult(
                instrumentation,
                "ps -A -o PID,UID,USER,NAME"
            )
            val psInfo = parseRendererProcessInfo(psResult.stdout, processName)
            Log.i(
                DIAGNOSTIC_TAG,
                "pid_lookup source=ps attempt=${attempt + 1} exitCode=${psResult.exitCode} " +
                    "match=$psInfo stdout=${compact(psResult.stdout)} stderr=${compact(psResult.stderr)}"
            )
            if (psInfo != null) return psInfo

            val activityDump = executeShellCommandResult(
                instrumentation,
                "dumpsys activity processes"
            )
            val dumpLines = activityDump.stdout.lineSequence().toList()
            val processLineIndex = dumpLines.indexOfFirst { it.contains(processName) }
            if (processLineIndex >= 0) {
                matchingDumpLines = dumpLines.subList(
                    (processLineIndex - 1).coerceAtLeast(0),
                    (processLineIndex + 3).coerceAtMost(dumpLines.size)
                ).joinToString(" | ")
                val processLine = dumpLines[processLineIndex]
                val pidFromDump = Regex(
                    """ProcessRecord\{[^}]*\s(\d+):${Regex.escape(processName)}(?=[:/])"""
                ).find(processLine)?.groupValues?.getOrNull(1)?.toIntOrNull()
                val uidFromDump = Regex("""\b(?:UID|uid)\s*[=:]?\s*(\d+)\b""")
                    .find(matchingDumpLines)?.groupValues?.getOrNull(1)?.toIntOrNull()
                Log.i(
                    DIAGNOSTIC_TAG,
                    "pid_lookup source=dumpsys attempt=${attempt + 1} pid=$pidFromDump " +
                        "uid=$uidFromDump details=${compact(matchingDumpLines)}"
                )
                if (pidFromDump != null && pidFromDump > 0) {
                    val uid = uidFromDump ?: readProcessUid(instrumentation, pidFromDump)
                    if (uid != null) {
                        return RendererProcessInfo(
                            pidFromDump,
                            uid,
                            readProcessUser(instrumentation, pidFromDump) ?: "uid:$uid",
                            processName,
                            "dumpsys+/proc"
                        )
                    }
                }
            } else {
                matchingDumpLines = "no ProcessRecord containing $processName"
                Log.i(
                    DIAGNOSTIC_TAG,
                    "pid_lookup source=dumpsys attempt=${attempt + 1} process=$processName " +
                        "result=no_match exitCode=${activityDump.exitCode} " +
                        "stderr=${compact(activityDump.stderr)}"
                )
            }
            Thread.sleep(PROCESS_LOOKUP_INTERVAL_MS)
        }

        throw AssertionError(
            "Unable to resolve the connected isolated Renderer PID/UID. " +
                "Expected process=$processName. Last dumpsys evidence: $matchingDumpLines"
        )
    }

    private fun parseRendererProcessInfo(
        psOutput: String,
        processName: String
    ): RendererProcessInfo? {
        val lines = psOutput.lineSequence().toList()
        val header = lines.firstOrNull()?.trim()?.split(Regex("\\s+")) ?: return null
        val pidIndex = header.indexOf("PID")
        val uidIndex = header.indexOf("UID")
        val userIndex = header.indexOf("USER")
        val nameIndex = header.indexOf("NAME")
        if (pidIndex < 0 || uidIndex < 0 || userIndex < 0 || nameIndex < 0) return null

        return lines.drop(1).firstNotNullOfOrNull { line ->
            val columns = line.trim().split(Regex("\\s+"))
            if (columns.getOrNull(nameIndex) != processName) return@firstNotNullOfOrNull null
            val pid = columns.getOrNull(pidIndex)?.toIntOrNull() ?: return@firstNotNullOfOrNull null
            val uid = columns.getOrNull(uidIndex)?.toIntOrNull() ?: return@firstNotNullOfOrNull null
            val user = columns.getOrNull(userIndex) ?: return@firstNotNullOfOrNull null
            RendererProcessInfo(pid, uid, user, processName, "ps")
        }
    }

    private fun readProcessUser(
        instrumentation: android.app.Instrumentation,
        pid: Int
    ): String? {
        val result = executeShellCommandResult(
            instrumentation,
            "ps -A -o PID,USER,NAME"
        )
        if (result.exitCode != 0) return null
        val lines = result.stdout.lineSequence().toList()
        val header = lines.firstOrNull()?.trim()?.split(Regex("\\s+")) ?: return null
        val pidIndex = header.indexOf("PID")
        val userIndex = header.indexOf("USER")
        val nameIndex = header.indexOf("NAME")
        if (pidIndex < 0 || userIndex < 0 || nameIndex < 0) return null
        return lines.drop(1).firstNotNullOfOrNull { line ->
            val columns = line.trim().split(Regex("\\s+"))
            if (columns.getOrNull(pidIndex)?.toIntOrNull() != pid) return@firstNotNullOfOrNull null
            columns.getOrNull(userIndex)
        }
    }

    private fun readProcessUid(
        instrumentation: android.app.Instrumentation,
        pid: Int
    ): Int? {
        val result = executeShellCommandResult(instrumentation, "cat /proc/$pid/status")
        val uid = Regex("""(?m)^Uid:\s+(\d+)""")
            .find(result.stdout)?.groupValues?.getOrNull(1)?.toIntOrNull()
        Log.i(
            DIAGNOSTIC_TAG,
            "pid_uid_lookup pid=$pid exitCode=${result.exitCode} uid=$uid " +
                "stderr=${compact(result.stderr)}"
        )
        return uid
    }

    private fun awaitRendererProcessExit(
        instrumentation: android.app.Instrumentation,
        processName: String,
        pid: Int,
        uid: Int
    ): Boolean {
        repeat(PROCESS_EXIT_ATTEMPTS) { attempt ->
            val result = executeShellCommandResult(
                instrumentation,
                "ps -A -o PID,UID,USER,NAME"
            )
            if (result.exitCode != 0) {
                throw AssertionError(
                    "Unable to verify Renderer PID exit: ps exitCode=${result.exitCode} " +
                        "stderr=${compact(result.stderr)}"
                )
            }
            val header = result.stdout.lineSequence().firstOrNull()?.trim()?.split(Regex("\\s+"))
                ?: throw AssertionError("ps returned no header while verifying Renderer PID exit")
            if (!header.containsAll(listOf("PID", "UID", "USER", "NAME"))) {
                throw AssertionError("ps returned an unexpected header: ${compact(result.stdout)}")
            }
            val matchingRow = result.stdout.lineSequence().drop(1).firstOrNull { line ->
                val columns = line.trim().split(Regex("\\s+"))
                val rowPid = columns.getOrNull(0)?.toIntOrNull()
                val rowUid = columns.getOrNull(1)?.toIntOrNull()
                // Android may temporarily rename a dying process to [ServiceName].
                // PID + isolated UID are the authoritative identity until the OS reaps it.
                rowPid == pid && rowUid == uid
            }
            val pidStillPresent = matchingRow != null
            Log.i(
                DIAGNOSTIC_TAG,
                "old_pid_poll attempt=${attempt + 1} pid=$pid uid=$uid stillPresent=$pidStillPresent " +
                    "processName=$processName row=${compact(matchingRow.orEmpty())} " +
                    "exitCode=${result.exitCode} stderr=${compact(result.stderr)}"
            )
            if (!pidStillPresent) return true
            Thread.sleep(PROCESS_EXIT_INTERVAL_MS)
        }
        return false
    }

    private fun awaitUnavailableReason(
        reasons: LinkedBlockingQueue<String>,
        expected: String,
        timeoutMs: Long
    ): Boolean = awaitAnyUnavailableReason(reasons, setOf(expected), timeoutMs) != null

    private fun awaitAnyUnavailableReason(
        reasons: LinkedBlockingQueue<String>,
        expected: Set<String>,
        timeoutMs: Long
    ): String? {
        val deadline = SystemClock.elapsedRealtime() + timeoutMs
        while (SystemClock.elapsedRealtime() < deadline) {
            val remaining = (deadline - SystemClock.elapsedRealtime()).coerceAtLeast(1L)
            val reason = reasons.poll(remaining.coerceAtMost(250L), TimeUnit.MILLISECONDS)
            if (reason in expected) return reason
        }
        return null
    }

    private fun awaitNoRendererProcess(
        instrumentation: android.app.Instrumentation,
        processName: String,
        expectedPids: Set<Int>,
        timeoutMs: Long
    ): Boolean {
        val deadline = SystemClock.elapsedRealtime() + timeoutMs
        while (SystemClock.elapsedRealtime() < deadline) {
            val result = executeShellCommandResult(
                instrumentation,
                "ps -A -o PID,UID,USER,NAME"
            )
            if (result.exitCode != 0) {
                throw AssertionError(
                    "Unable to verify Renderer auto-restart: ps exitCode=${result.exitCode} " +
                        "stderr=${compact(result.stderr)}"
                )
            }
            val rendererPresent = result.stdout.lineSequence().drop(1).any { line ->
                val columns = line.trim().split(Regex("\\s+"))
                val rowPid = columns.getOrNull(0)?.toIntOrNull()
                val rowName = columns.drop(3).joinToString(" ")
                rowPid in expectedPids ||
                    rowName == processName ||
                    rowName.startsWith("$processName:")
            }
            val activity = executeShellCommandResult(instrumentation, "dumpsys activity processes")
            if (activity.exitCode != 0) {
                throw AssertionError(
                    "Unable to verify Renderer ActivityManager state: exitCode=${activity.exitCode} " +
                        "stderr=${compact(activity.stderr)}"
                )
            }
            val activityManagerHasRenderer = activity.stdout.contains(processName)
            if (!rendererPresent && !activityManagerHasRenderer) return true
            Thread.sleep(PROCESS_EXIT_INTERVAL_MS)
        }
        return false
    }

    private data class RendererProcessInfo(
        val pid: Int,
        val uid: Int,
        val user: String,
        val process: String,
        val source: String
    )

    private data class ShellCommandResult(
        val stdout: String,
        val stderr: String,
        val exitCode: Int?
    )

    private fun logDeviceEnvironment(packageName: String) {
        Log.i(
            DIAGNOSTIC_TAG,
            "device_environment package=$packageName manufacturer=${Build.MANUFACTURER} model=${Build.MODEL} " +
                "device=${Build.DEVICE} product=${Build.PRODUCT} androidRelease=${Build.VERSION.RELEASE} " +
                "apiLevel=${Build.VERSION.SDK_INT} fingerprint=${Build.FINGERPRINT}"
        )
    }

    private fun logProcessSnapshot(
        instrumentation: android.app.Instrumentation,
        processName: String,
        expectedPid: Int,
        phase: String
    ): List<RendererProcessInfo> {
        val ps = executeShellCommandResult(
            instrumentation,
            "ps -A -o PID,UID,USER,NAME"
        )
        val rows = ps.stdout.lineSequence()
            .drop(1)
            .mapNotNull { line ->
                val columns = line.trim().split(Regex("\\s+"))
                if (columns.size < 4) return@mapNotNull null
                val pid = columns[0].toIntOrNull() ?: return@mapNotNull null
                val uid = columns[1].toIntOrNull() ?: return@mapNotNull null
                val process = columns.drop(3).joinToString(" ")
                if (pid != expectedPid && process != processName) return@mapNotNull null
                RendererProcessInfo(pid, uid, columns[2], process, "ps")
            }
            .toList()
        Log.i(
            DIAGNOSTIC_TAG,
            "ps_snapshot phase=$phase command=ps_-A_-o_PID,UID,USER,NAME exitCode=${ps.exitCode} " +
                "expectedPid=$expectedPid rendererRows=$rows stderr=${compact(ps.stderr)}"
        )

        val activity = executeShellCommandResult(instrumentation, "dumpsys activity processes")
        val activityLines = activity.stdout.lineSequence().toList()
        val processIndex = activityLines.indexOfFirst { it.contains(processName) }
        val processContext = if (processIndex >= 0) {
            activityLines.subList(
                (processIndex - 1).coerceAtLeast(0),
                (processIndex + 3).coerceAtMost(activityLines.size)
            ).joinToString(" | ")
        } else {
            "no matching ProcessRecord"
        }
        Log.i(
            DIAGNOSTIC_TAG,
            "activity_process_snapshot phase=$phase exitCode=${activity.exitCode} " +
                "process=$processName details=${compact(processContext)}"
        )
        return rows
    }

    private fun dumpRelevantLogcat(
        instrumentation: android.app.Instrumentation,
        processName: String
    ) {
        val result = executeShellCommandResult(
            instrumentation,
            "logcat -d -v threadtime -t 1500"
        )
        Log.i(
            DIAGNOSTIC_TAG,
            "logcat_capture exitCode=${result.exitCode} stdoutBytes=${result.stdout.length} " +
                "stderr=${compact(result.stderr)}"
        )
        result.stdout.lineSequence()
            .filter { line ->
                line.contains("ActivityManager") ||
                    line.contains(DIAGNOSTIC_TAG) ||
                    line.contains(processName) ||
                    (line.contains("Process") && line.contains("died"))
            }
            .toList()
            .takeLast(250)
            .forEach { line -> Log.i(DIAGNOSTIC_TAG, "logcat $line") }
    }

    private fun executeShellCommandResult(
        instrumentation: android.app.Instrumentation,
        command: String
    ): ShellCommandResult {
        // UiAutomationConnection uses Runtime.exec(String), not a shell parser.
        // Start an explicit shell process and send the script through its stdin pipe.
        val shellScript = buildString {
            append("timeout -k 2s ${SHELL_COMMAND_TIMEOUT_SECONDS}s ")
            append(command)
            append('\n')
            append("__rain_exit_code=\$?\n")
            append("printf '\\n__RAIN_EXIT_CODE__=%s\\n' \"\$__rain_exit_code\"\n")
        }
        val startedAt = System.nanoTime()
        Log.i(
            DIAGNOSTIC_TAG,
            "shell_command_start command=${compact(command)} timeout_s=$SHELL_COMMAND_TIMEOUT_SECONDS"
        )

        val descriptors = instrumentation.uiAutomation.executeShellCommandRwe("/system/bin/sh")
        val readerExecutor = Executors.newFixedThreadPool(2) { task ->
            Thread(task, "rain-shell-output-reader").apply { isDaemon = true }
        }
        try {
            val stdoutFuture = readerExecutor.submit<String> {
                ParcelFileDescriptor.AutoCloseInputStream(descriptors[0])
                    .bufferedReader()
                    .use { it.readText() }
            }
            val stderrFuture = readerExecutor.submit<String> {
                ParcelFileDescriptor.AutoCloseInputStream(descriptors[2])
                    .bufferedReader()
                    .use { it.readText() }
            }

            // UiAutomation returns [stdout, stdin, stderr]. Feed the shell script, then close stdin
            // so the shell receives EOF and can finish after the command exits.
            ParcelFileDescriptor.AutoCloseOutputStream(descriptors[1]).use { input ->
                input.write(shellScript.toByteArray(Charsets.UTF_8))
                input.flush()
            }

            val deadline = System.nanoTime() +
                TimeUnit.SECONDS.toNanos(SHELL_COMMAND_TIMEOUT_SECONDS + SHELL_READ_GRACE_SECONDS)
            val stdout = stdoutFuture.get(
                (deadline - System.nanoTime()).coerceAtLeast(1L),
                TimeUnit.NANOSECONDS
            )
            val stderr = stderrFuture.get(
                (deadline - System.nanoTime()).coerceAtLeast(1L),
                TimeUnit.NANOSECONDS
            )
            val exitCode = Regex("__RAIN_EXIT_CODE__=(\\d+)")
                .find(stdout)?.groupValues?.getOrNull(1)?.toIntOrNull()
            val result = ShellCommandResult(
                stdout.replace(Regex("(?m)^__RAIN_EXIT_CODE__=\\d+\\s*$"), "").trimEnd(),
                stderr,
                exitCode
            )
            val durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt)
            Log.i(
                DIAGNOSTIC_TAG,
                "shell_command_complete command=${compact(command)} duration_ms=$durationMs " +
                    "exitCode=$exitCode stdoutBytes=${result.stdout.length} stderrBytes=${result.stderr.length}"
            )
            return result
        } catch (error: java.util.concurrent.TimeoutException) {
            descriptors.forEach { descriptor -> runCatching { descriptor.close() } }
            throw AssertionError(
                "Shell command did not finish within ${SHELL_COMMAND_TIMEOUT_SECONDS + SHELL_READ_GRACE_SECONDS}s: $command",
                error
            )
        } finally {
            descriptors.forEach { descriptor -> runCatching { descriptor.close() } }
            readerExecutor.shutdownNow()
        }
    }

    private fun compact(value: String): String =
        value.replace("\n", " | ").replace("\r", "").take(MAX_DIAGNOSTIC_TEXT_LENGTH)

    companion object {
        private const val DIAGNOSTIC_TAG = "RainIpcDiag"
        private const val PROCESS_LOOKUP_ATTEMPTS = 5
        private const val PROCESS_LOOKUP_INTERVAL_MS = 250L
        private const val PROCESS_EXIT_ATTEMPTS = 20
        private const val PROCESS_EXIT_INTERVAL_MS = 500L
        private const val SHELL_COMMAND_TIMEOUT_SECONDS = 15
        private const val SHELL_READ_GRACE_SECONDS = 5L
        private const val MAX_DIAGNOSTIC_TEXT_LENGTH = 2_000
        private val ISOLATED_UID_PATTERN = Regex("""u\d+_i\d+""")
    }
}
