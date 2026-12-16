package com.rain.browser.services.logging

import javax.inject.Inject
import javax.inject.Singleton

/**
 * Structured event-only logger. Arbitrary payloads are intentionally not accepted.
 */
@Singleton
class CoreLogger @Inject constructor(
    private val sink: CoreLogSink,
) {
    fun log(
        level: CoreLogLevel,
        component: String,
        event: String,
    ) {
        require(isSafeToken(component)) { "Invalid or sensitive log component." }
        require(isSafeToken(event)) { "Invalid or sensitive log event." }
        sink.write(
            priority = level.priority,
            tag = "RAIN.$component",
            event = event,
        )
    }

    private fun isSafeToken(value: String): Boolean =
        SAFE_TOKEN.matches(value) && !SENSITIVE_TOKEN.containsMatchIn(value)

    private companion object {
        val SAFE_TOKEN = Regex("[A-Za-z0-9][A-Za-z0-9_.-]{0,63}")
        val SENSITIVE_TOKEN = Regex(
            "(?i)(password|passwd|secret|token|authorization|cookie|referer|bearer|api[-_]?key)",
        )
    }
}
