package com.rain.browser.engine.insee.diagnostic

import android.os.SystemClock
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class InseeDiagnosticInstrumentationTest {

    @Test
    fun correctedJsApiSequenceRunsOnAndroidEmulator() {
        ActivityScenario.launch(InseeDiagnosticActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val runButton = findView(activity.window.decorView) {
                    it is Button && it.text.toString() == "Run device test"
                } as? Button ?: throw AssertionError("INSEE diagnostic Run button was not found")

                runButton.performClick()
            }

            val deadline = SystemClock.elapsedRealtime() + DIAGNOSTIC_TIMEOUT_MS
            var output = ""

            while (SystemClock.elapsedRealtime() < deadline) {
                scenario.onActivity { activity ->
                    output = findView(activity.window.decorView) {
                        it is TextView &&
                            it.text.toString().startsWith("INSEE Native Runtime Diagnostic")
                    }?.let { (it as TextView).text.toString() }.orEmpty()
                }

                if (output.contains("RESULT: PASS") || output.contains("RESULT: FAIL")) {
                    break
                }
                SystemClock.sleep(POLL_INTERVAL_MS)
            }

            Log.i("RAIN_INSEE_TEST", "DIAGNOSTIC_OUTPUT_BEGIN\\n$output\\nDIAGNOSTIC_OUTPUT_END")
            assertTrue(
                "INSEE diagnostic did not finish within " + DIAGNOSTIC_TIMEOUT_MS + "ms. Output: $output",
                output.contains("RESULT: PASS")
            )

            REQUIRED_STAGES.forEach { stage ->
                assertTrue("Missing INSEE runtime stage $stage. Output: $output", output.contains(stage))
            }
        }
    }

    private fun findView(root: View, predicate: (View) -> Boolean): View? {
        if (predicate(root)) return root
        if (root !is ViewGroup) return null

        for (index in 0 until root.childCount) {
            findView(root.getChildAt(index), predicate)?.let { return it }
        }
        return null
    }

    companion object {
        private const val DIAGNOSTIC_TIMEOUT_MS = 120_000L
        private const val POLL_INTERVAL_MS = 100L

        private val REQUIRED_STAGES = listOf(
            "JS_INIT_OK",
            "JS_NEW_CONTEXT_OK",
            "INIT_SELF_HOSTED_CODE_OK",
            "JS_NEW_GLOBAL_OBJECT_OK",
            "JS_ENTER_REALM_OK",
            "INIT_REALM_STANDARD_CLASSES_OK",
            "JS_FIRE_NEW_GLOBAL_HOOK_OK",
            "SOURCE_TEXT_INIT_OK",
            "JS_EVALUATE_OK",
            "JS_GC_OK",
            "JS_INTERRUPT_CALLBACK_OK",
            "JS_LEAVE_REALM_OK",
            "JS_DESTROY_CONTEXT_OK",
            "OWNER_THREAD_END",
            "JS_SHUTDOWN_OK",
            "CORRECTED_SEQUENCE_PASS"
        )
    }
}
