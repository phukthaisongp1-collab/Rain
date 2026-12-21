package com.rain.browser.engine.insee.diagnostic

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.concurrent.Executors

/**
 * Standalone device diagnostic for the pinned INSEE SpiderMonkey JSAPI runtime.
 *
 * This build type is isolated from the production RAIN application ID and manifest.
 * The native probe runs off the UI thread and reports the exact JSAPI stage sequence.
 */
class InseeDiagnosticActivity : Activity() {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val executor = Executors.newSingleThreadExecutor { task ->
        Thread(task, "rain-insee-diagnostic").apply { isDaemon = true }
    }

    private lateinit var statusView: TextView
    private lateinit var runButton: Button
    private lateinit var resultScrollView: ScrollView
    private var active = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        statusView = TextView(this).apply {
            tag = "rain.insee.diagnostic.output"
            textSize = 14f
            setTextColor(resources.getColor(com.rain.browser.R.color.rain_neon_text, theme))
            setBackgroundColor(resources.getColor(com.rain.browser.R.color.rain_neon_surface, theme))
            setPadding(16, 16, 16, 16)
            setTextIsSelectable(true)
            text = "INSEE Native Runtime Diagnostic\nReady. Press Run device test."
        }

        runButton = Button(this).apply {
            text = "Run device test"
            setOnClickListener { startDiagnostic() }
        }

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
            addView(
                runButton,
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
            addView(
                statusView,
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
        }

        resultScrollView = ScrollView(this).apply {
            addView(content)
        }
        setContentView(resultScrollView)
    }

    private fun startDiagnostic() {
        if (active) return
        active = true
        runButton.isEnabled = false
        statusView.text = "INSEE Native Runtime Diagnostic\nLoading SpiderMonkey runtime…"

        executor.execute {
            val result = runCatching {
                InseeNative.runCorrectedProbe()
            }.getOrElse { error ->
                "INSEE_NATIVE_LOAD_OR_CALL_FAILED\n" +
                    "${error.javaClass.simpleName}: ${error.message ?: "No error message"}\n" +
                    "RESULT: FAIL"
            }

            mainHandler.post {
                if (isFinishing || isDestroyed) return@post
                statusView.text = result
                resultScrollView.post {
                    resultScrollView.fullScroll(ScrollView.FOCUS_DOWN)
                }
                active = false
                runButton.text = "Diagnostic finished — restart app to run again"
            }
        }
    }

    override fun onDestroy() {
        active = false
        executor.shutdownNow()
        super.onDestroy()
    }
}

private object InseeNative {
    init {
        System.loadLibrary("insee_runtime")
    }

    external fun runCorrectedProbe(): String
}
