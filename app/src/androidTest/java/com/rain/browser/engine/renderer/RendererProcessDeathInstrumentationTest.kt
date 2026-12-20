package com.rain.browser.engine.renderer

import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.Process
import android.os.SystemClock
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.util.concurrent.Executors
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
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

            val crashCommandSent = sendN6ProcessDeathCommand(supervisor)
            Log.i(
                DIAGNOSTIC_TAG,
                "renderer_test_process_death_command_sent=$crashCommandSent targetPid=$rendererPid"
            )
            assertTrue(
                "N6 diagnostic self-termination command was not sent to the bound Renderer",
                crashCommandSent
            )

            logProcessSnapshot(instrumentation, processName, rendererPid, "immediately_after_kill")
            val oldPidGone = awaitRendererProcessExit(instrumentation, processName, rendererPid)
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

    private fun sendN6ProcessDeathCommand(supervisor: RendererSupervisor): Boolean {
        val sendMethod = RendererSupervisor::class.java.getDeclaredMethod(
            "send",
            RendererMessageType::class.java,
            String::class.java,
            ByteArray::class.java
        )
        sendMethod.isAccessible = true
        return sendMethod.invoke(
            supervisor,
            RendererMessageType.PING,
            "n6-process-death-${java.util.UUID.randomUUID()}",
            N6RendererProcessDeathTestCommand.PAYLOAD.toByteArray(Charsets.UTF_8)
        ) as? Boolean ?: false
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
        pid: Int
    ): Boolean {
        repeat(PROCESS_EXIT_ATTEMPTS) { attempt ->
            val result = executeShellCommandResult(
                instrumentation,
                "ps -A -o PID,UID,USER,NAME"
            )
            val info = parseRendererProcessInfo(result.stdout, processName)
            val pidStillPresent = info?.pid == pid
            Log.i(
                DIAGNOSTIC_TAG,
                "old_pid_poll attempt=${attempt + 1} pid=$pid stillPresent=$pidStillPresent " +
                    "exitCode=${result.exitCode} match=$info ps=${compact(result.stdout)} stderr=${compact(result.stderr)}"
            )
            if (!pidStillPresent) return true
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
