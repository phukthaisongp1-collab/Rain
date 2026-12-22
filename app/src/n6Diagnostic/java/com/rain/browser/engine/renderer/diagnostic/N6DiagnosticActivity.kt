package com.rain.browser.engine.renderer.diagnostic

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.rain.browser.engine.renderer.RendererFrameEnvelope
import com.rain.browser.engine.renderer.RendererListener
import com.rain.browser.engine.renderer.RendererSupervisor
import com.rain.browser.engine.renderer.singto.DisplayList
import com.rain.browser.engine.renderer.singto.RasterRect
import com.rain.browser.engine.renderer.singto.RgbaColor
import java.io.ByteArrayOutputStream
import java.util.concurrent.Executors

/**
 * Standalone, user-startable N6 diagnostic.
 *
 * This exercises the real isolated RendererService and PFD frame transport without ADB.
 * It does not replace AndroidJUnitRunner acceptance tests.
 */
class N6DiagnosticActivity : Activity() {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val reader = Executors.newSingleThreadExecutor { task ->
        Thread(task, "rain-n6-pfd-reader").apply { isDaemon = true }
    }

    private lateinit var statusView: TextView
    private lateinit var runButton: Button
    private lateinit var resultScrollView: ScrollView
    private var supervisor: RendererSupervisor? = null
    private var iteration = 0
    private var previousSequence = 0L
    private var active = false
    private var initialGeneration: Long? = null
    private var expectedRebind = false
    private var expectedPingGeneration: Long? = null
    private var awaitingRestartLimit = false
    private var processDeathTimeout: Runnable? = null
    private val totalFrames = 30

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        statusView = TextView(this).apply {
            textSize = 14f
            setTextColor(resources.getColor(com.rain.browser.R.color.rain_neon_text, theme))
            setBackgroundColor(resources.getColor(com.rain.browser.R.color.rain_neon_background, theme))
            setPadding(16, 16, 16, 16)
            setTextIsSelectable(true)
            text = "N6 SINGTO Diagnostic\nReady. Press Run device test."
        }
        runButton = Button(this).apply {
            text = "Run device test"
            setOnClickListener { startDiagnostic() }
        }

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
            addView(runButton, ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ))
            addView(statusView, ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ))
        }
        resultScrollView = ScrollView(this).apply {
            addView(content)
        }
        setContentView(resultScrollView)
    }

    private fun startDiagnostic() {
        if (active) return
        clearProcessDeathTimeout()
        initialGeneration = null
        expectedRebind = false
        expectedPingGeneration = null
        awaitingRestartLimit = false
        active = true
        iteration = 0
        previousSequence = 0L
        runButton.isEnabled = false
        statusView.text = "N6 SINGTO Diagnostic\nStarting isolated Renderer service…"

        val listener = object : RendererListener {
            override fun onReady(generation: Long) {
                val firstGeneration = initialGeneration
                if (firstGeneration == null) {
                    initialGeneration = generation
                    append("PASS: isolated Renderer handshake (generation=$generation)")
                    renderNextFrame()
                    return
                }

                if (!expectedRebind) {
                    fail("Unexpected duplicate Renderer ready callback (generation=$generation)")
                    return
                }
                clearProcessDeathTimeout()
                expectedRebind = false
                val expectedGeneration = firstGeneration + 1L
                if (generation != expectedGeneration) {
                    fail("Renderer generation mismatch after process death: expected=$expectedGeneration actual=$generation")
                    return
                }
                append("PASS: automatic Renderer rebind (generation=$generation)")
                expectedPingGeneration = generation
                if (supervisor?.ping() != true) {
                    fail("Recovered Renderer rejected PING")
                }
            }

            override fun onPong(generation: Long) {
                val expectedGeneration = expectedPingGeneration ?: return
                if (generation != expectedGeneration) {
                    fail("PING response came from stale generation: expected=$expectedGeneration actual=$generation")
                    return
                }
                expectedPingGeneration = null
                append("PASS: PING after automatic rebind (generation=$generation)")
                awaitingRestartLimit = true
                scheduleProcessDeathTimeout("Renderer restart-limit callback timed out")
                val currentSupervisor = supervisor ?: run {
                    fail("Renderer supervisor was released before restart-limit probe")
                    return
                }
                if (!N6RendererProcessDeathTestCommand.send(currentSupervisor)) {
                    fail("Second isolated Renderer process-death command was not sent")
                }
            }

            override fun onUnavailable(generation: Long, reason: String) {
                if (expectedRebind &&
                    (reason == "RENDERER_PROCESS_DIED" || reason == "RENDERER_BINDING_DIED")
                ) {
                    append("PASS: isolated Renderer death callback ($reason)")
                    scheduleProcessDeathTimeout("Renderer did not automatically rebind")
                    return
                }
                if (awaitingRestartLimit && reason == "RENDERER_PROCESS_DIED") {
                    append("PASS: second isolated Renderer death observed")
                    return
                }
                if (awaitingRestartLimit && reason == "RESTART_LIMIT_REACHED") {
                    clearProcessDeathTimeout()
                    append("PASS: automatic restart stayed within configured limit")
                    finish("PASS")
                    return
                }
                fail("Renderer unavailable: $reason")
            }

            override fun onFrame(requestId: String, frame: RendererFrameEnvelope) {
                reader.execute {
                    val readResult = runCatching {
                        frame.openInputStream().use { input ->
                            ByteArrayOutputStream().use { output ->
                                input.copyTo(output)
                                output.toByteArray()
                            }
                        }
                    }
                    val metadata = FrameMetadata(
                        width = frame.width,
                        height = frame.height,
                        strideBytes = frame.strideBytes,
                        byteLength = frame.byteLength,
                        sequence = frame.sequence,
                        generation = frame.rendererGeneration
                    )
                    frame.close()
                    mainHandler.post {
                        if (!active) return@post
                        val bytes = readResult.getOrElse {
                            fail("PFD read failed: ${it.javaClass.simpleName}: ${it.message}")
                            return@post
                        }
                        validateFrame(metadata, bytes)
                    }
                }
            }
        }

        supervisor = RendererSupervisor(applicationContext, listener)
        if (supervisor?.bind() != true) {
            fail("Renderer service bind was rejected")
        }
    }

    private fun renderNextFrame() {
        if (!active) return
        if (iteration >= totalFrames) {
            append("PASS: $totalFrames PFD frame transfers across alternating viewport sizes")
            append("PASS: frame metadata, RGBA pixel bytes, and monotonically increasing sequence")
            append("Starting isolated Renderer process-death / automatic-rebind probe…")
            expectedRebind = true
            scheduleProcessDeathTimeout("Renderer process-death callback timed out")
            val currentSupervisor = supervisor ?: run {
                fail("Renderer supervisor is unavailable for process-death probe")
                return
            }
            if (!N6RendererProcessDeathTestCommand.send(currentSupervisor)) {
                fail("N6 diagnostic process-death command was not sent")
            }
            return
        }

        val (width, height) = if (iteration % 2 == 0) 2 to 2 else 3 to 1
        val displayList = DisplayList.Builder()
            .fillRect(RasterRect(0, 0, width, height), RgbaColor(12, 34, 56))
            .build()

        if (supervisor?.renderFrame(width, height, displayList) != true) {
            fail("Renderer rejected frame ${iteration + 1} ($width x $height)")
            return
        }
    }

    private fun validateFrame(metadata: FrameMetadata, bytes: ByteArray) {
        val expectedWidth = if (iteration % 2 == 0) 2 else 3
        val expectedHeight = if (iteration % 2 == 0) 2 else 1
        val expectedLength = expectedWidth * expectedHeight * 4

        if (metadata.width != expectedWidth ||
            metadata.height != expectedHeight ||
            metadata.strideBytes != expectedWidth * 4 ||
            metadata.byteLength != expectedLength.toLong() ||
            bytes.size != expectedLength ||
            metadata.sequence <= previousSequence ||
            metadata.generation <= 0L
        ) {
            fail("Frame metadata mismatch at iteration ${iteration + 1}")
            return
        }

        for (offset in bytes.indices step 4) {
            if ((bytes[offset].toInt() and 0xff) != 12 ||
                (bytes[offset + 1].toInt() and 0xff) != 34 ||
                (bytes[offset + 2].toInt() and 0xff) != 56 ||
                (bytes[offset + 3].toInt() and 0xff) != 255
            ) {
                fail("Pixel mismatch at byte offset $offset")
                return
            }
        }

        previousSequence = metadata.sequence
        iteration += 1
        append("PASS: frame $iteration/$totalFrames — ${metadata.width}x${metadata.height}, ${bytes.size} bytes, sequence ${metadata.sequence}")
        renderNextFrame()
    }

    private fun scheduleProcessDeathTimeout(message: String) {
        clearProcessDeathTimeout()
        val timeout = Runnable {
            if (active) fail(message)
        }
        processDeathTimeout = timeout
        mainHandler.postDelayed(timeout, 15_000L)
    }

    private fun clearProcessDeathTimeout() {
        processDeathTimeout?.let(mainHandler::removeCallbacks)
        processDeathTimeout = null
    }

    private fun append(message: String) {
        statusView.append("\n$message")
        resultScrollView.post { resultScrollView.fullScroll(ScrollView.FOCUS_DOWN) }
    }

    private fun fail(message: String) {
        if (!active) return
        append("FAIL: $message")
        finish("FAIL")
    }

    private fun finish(result: String) {
        clearProcessDeathTimeout()
        active = false
        supervisor?.close()
        supervisor = null
        runButton.isEnabled = true
        runButton.text = "Run again"
        append("RESULT: $result")
    }

    override fun onDestroy() {
        clearProcessDeathTimeout()
        active = false
        supervisor?.close()
        supervisor = null
        reader.shutdownNow()
        super.onDestroy()
    }

    private data class FrameMetadata(
        val width: Int,
        val height: Int,
        val strideBytes: Int,
        val byteLength: Long,
        val sequence: Long,
        val generation: Long
    )
}