package com.rain.browser.downloads

object VideoDownloadErrorSanitizer {
    private val urlPattern = Regex("(?i)https?://[^\\s)\\]}>,]+")
    private val credentialPattern = Regex(
        "(?i)(token|access_token|refresh_token|authorization|auth|signature|sig|key|expires)=([^&\\s]+)"
    )
    private val domainPattern = Regex(
        "(?i)\\b(?:[a-z0-9-]+\\.)+[a-z]{2,}(?::\\d+)?(?:/[^\\s]*)?"
    )
    private val bearerPattern = Regex("(?i)Bearer\\s+[^\\s]+")

    fun sanitize(message: String, maxLength: Int = 256): String {
        val redacted = message
            .replace(bearerPattern, "Bearer [redacted]")
            .replace(urlPattern, "[source]")
            .replace(credentialPattern) { match -> "${match.groupValues[1]}=[redacted]" }
            .replace(domainPattern, "[source]")
            .replace(Regex("[\\r\\n\\t]+"), " ")
            .trim()
        return redacted.take(maxLength).ifBlank { "เก็บวิดีโอออฟไลน์ไม่สำเร็จ" }
    }

    fun sanitize(error: Throwable, maxLength: Int = 256): String =
        sanitize(error.message ?: error.javaClass.simpleName, maxLength)
}
