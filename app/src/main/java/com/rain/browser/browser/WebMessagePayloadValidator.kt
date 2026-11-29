package com.rain.browser.browser

import org.json.JSONObject
import java.net.URI

internal object WebMessagePayloadValidator {
    const val MAX_RAW_MESSAGE_BYTES = 16 * 1024
    const val MAX_SOURCE_LENGTH = 8_192
    const val MAX_ELEMENT_ID_LENGTH = 128
    const val MAX_VIDEO_INDEX = Int.MAX_VALUE

    private val ROOT_KEYS = setOf("type", "id", "src", "currentTime", "videoIndex", "rect")
    private val RECT_KEYS = setOf("left", "top", "width", "height")
    private val ALLOWED_COMMANDS = setOf("play", "geometry")

    fun parse(
        rawMessage: String?,
        viewportWidthCssPx: Double,
        viewportHeightCssPx: Double
    ): JSONObject? {
        if (rawMessage == null ||
            rawMessage.length > MAX_RAW_MESSAGE_BYTES ||
            rawMessage.toByteArray(Charsets.UTF_8).size > MAX_RAW_MESSAGE_BYTES ||
            !viewportWidthCssPx.isFinite() ||
            !viewportHeightCssPx.isFinite() ||
            viewportWidthCssPx <= 0.0 ||
            viewportHeightCssPx <= 0.0
        ) return null

        return runCatching {
            val payload = JSONObject(rawMessage)
            if (!hasExactKeys(payload, ROOT_KEYS)) return null

            val command = payload.get("type") as? String ?: return null
            if (command.length > 16 || command !in ALLOWED_COMMANDS) return null

            val elementId = payload.get("id") as? String ?: return null
            if (elementId.isBlank() ||
                elementId.length > MAX_ELEMENT_ID_LENGTH ||
                !ELEMENT_ID.matches(elementId)
            ) return null

            val source = payload.get("src") as? String ?: return null
            if (source.length > MAX_SOURCE_LENGTH || !isAllowedSourceSyntax(source)) return null

            val currentTime = payload.get("currentTime").asFiniteDouble() ?: return null
            if (currentTime < 0.0 || currentTime > MAX_CURRENT_TIME_SECONDS) return null

            val videoIndex = payload.get("videoIndex").asFiniteDouble() ?: return null
            if (videoIndex < 0.0 || videoIndex > MAX_VIDEO_INDEX || videoIndex % 1.0 != 0.0) {
                return null
            }

            val rect = payload.get("rect") as? JSONObject ?: return null
            if (!hasExactKeys(rect, RECT_KEYS)) return null

            val left = rect.get("left").asFiniteDouble() ?: return null
            val top = rect.get("top").asFiniteDouble() ?: return null
            val width = rect.get("width").asFiniteDouble() ?: return null
            val height = rect.get("height").asFiniteDouble() ?: return null

            if (left < 0.0 || top < 0.0 || width <= 0.0 || height <= 0.0 ||
                left > viewportWidthCssPx || top > viewportHeightCssPx ||
                width > viewportWidthCssPx || height > viewportHeightCssPx ||
                left + width > viewportWidthCssPx ||
                top + height > viewportHeightCssPx
            ) return null

            payload
        }.getOrNull()
    }

    private fun hasExactKeys(value: JSONObject, expected: Set<String>): Boolean {
        val actual = mutableSetOf<String>()
        val keys = value.keys()
        while (keys.hasNext()) actual += keys.next()
        return actual == expected
    }

    private fun isAllowedSourceSyntax(source: String): Boolean {
        if (source.isEmpty()) return true
        if (source != source.trim() || source.any { it.isISOControl() || it.isWhitespace() }) {
            return false
        }
        return runCatching {
            val uri = URI(source)
            when (uri.scheme?.lowercase()) {
                "http", "https" -> !uri.host.isNullOrBlank() &&
                    uri.rawUserInfo == null &&
                    uri.rawFragment == null
                "blob" -> uri.rawSchemeSpecificPart.startsWith("https://", ignoreCase = true)
                else -> false
            }
        }.getOrDefault(false)
    }

    private fun Any?.asFiniteDouble(): Double? {
        val number = this as? Number ?: return null
        return number.toDouble().takeIf { it.isFinite() }
    }

    private val ELEMENT_ID = Regex("[A-Za-z0-9_-]+")
    private const val MAX_CURRENT_TIME_SECONDS = Long.MAX_VALUE.toDouble() / 1_000.0
}
