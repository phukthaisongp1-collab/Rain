package com.rain.browser.downloads

import android.webkit.CookieManager
import android.webkit.WebView
import java.net.URI
import java.util.Locale

/**
 * Ephemeral credentials captured only for a user-confirmed media candidate.
 *
 * Secrets are never persisted. A redirect may retain credentials only while
 * it remains on the exact media origin for which this context was created.
 */
internal class AuthorizedMediaRequestContext private constructor(
    private val pageOrigin: Origin?,
    private val mediaOrigin: Origin,
    private val cookieHeader: String,
    private val authorizationHeader: String,
    private val userAgent: String,
    val candidateFingerprint: String,
    val tabId: String,
    val createdAtMillis: Long,
    val expiresAtMillis: Long
) {
    data class Origin(
        val scheme: String,
        val host: String,
        val port: Int
    ) {
        fun matches(other: Origin): Boolean =
            scheme == other.scheme && host == other.host && port == other.port
    }

    /**
     * Returns a new immutable context after explicit user confirmation.
     * CookieManager is queried for the exact media URL, not the page URL.
     */
    fun headersFor(targetUrl: String, nowMillis: Long = System.currentTimeMillis()): Map<String, String> {
        if (nowMillis < createdAtMillis || nowMillis >= expiresAtMillis) return emptyMap()
        val target = parseOrigin(targetUrl) ?: return emptyMap()
        val headers = linkedMapOf<String, String>()
        userAgent.takeIf(::isSafeHeaderValue)?.let { headers["User-Agent"] = it }
        if (!mediaOrigin.matches(target)) return headers

        cookieHeader.takeIf(::isSafeHeaderValue)?.let { headers["Cookie"] = it }
        authorizationHeader.takeIf(::isSafeHeaderValue)?.let { headers["Authorization"] = it }
        if (pageOrigin?.matches(target) == true) {
            headers["Referer"] = "${pageOrigin.scheme}://${pageOrigin.host}${pageOrigin.portSuffix()}/"
        }
        return headers
    }

    override fun toString(): String =
        "AuthorizedMediaRequestContext(mediaOrigin=$mediaOrigin, candidateFingerprint=$candidateFingerprint, " +
            "tabId=$tabId, expiresAtMillis=$expiresAtMillis, credentials=[redacted])"

    companion object {
        const val DEFAULT_TTL_MILLIS = 10L * 60L * 1000L
        private const val MAX_COOKIE_LENGTH = 8_192
        private const val MAX_AUTHORIZATION_LENGTH = 4_096
        private const val MAX_USER_AGENT_LENGTH = 512
        private const val MAX_FINGERPRINT_LENGTH = 128
        private const val MAX_TAB_ID_LENGTH = 128

        fun fromWebView(
            webView: WebView,
            mediaUrl: String,
            candidateFingerprint: String,
            tabId: String,
            userConfirmed: Boolean,
            observedRequestUrl: String? = null,
            observedAuthorization: String? = null,
            nowMillis: Long = System.currentTimeMillis(),
            ttlMillis: Long = DEFAULT_TTL_MILLIS
        ): AuthorizedMediaRequestContext {
            require(userConfirmed) { "Explicit user authorization is required." }
            require(candidateFingerprint.isNotBlank() && candidateFingerprint.length <= MAX_FINGERPRINT_LENGTH)
            require(tabId.isNotBlank() && tabId.length <= MAX_TAB_ID_LENGTH)
            require(nowMillis >= 0L && ttlMillis in 1L..DEFAULT_TTL_MILLIS)
            val mediaOrigin = parseOrigin(mediaUrl)
                ?: throw IllegalArgumentException("Media URL must use HTTP(S) and contain a valid host.")
            val pageOrigin = webView.url?.let(::parseOrigin)
            val userAgent = runCatching { webView.settings.userAgentString }.getOrDefault("")
                .take(MAX_USER_AGENT_LENGTH)
                .takeIf(::isSafeHeaderValue)
                .orEmpty()

            // CookieManager resolves cookies against the exact media URL. No page cookies are copied.
            val cookie = runCatching { CookieManager.getInstance().getCookie(mediaUrl).orEmpty() }
                .getOrDefault("")
                .take(MAX_COOKIE_LENGTH)
                .takeIf(::isSafeHeaderValue)
                .orEmpty()

            val observedOrigin = observedRequestUrl?.let(::parseOrigin)
            val authorization = if (
                observedOrigin != null &&
                mediaOrigin.matches(observedOrigin) &&
                observedAuthorization != null &&
                observedAuthorization.length <= MAX_AUTHORIZATION_LENGTH &&
                isSafeHeaderValue(observedAuthorization)
            ) observedAuthorization else ""

            val expiresAt = if (nowMillis > Long.MAX_VALUE - ttlMillis) {
                Long.MAX_VALUE
            } else {
                nowMillis + ttlMillis
            }
            return AuthorizedMediaRequestContext(
                pageOrigin = pageOrigin,
                mediaOrigin = mediaOrigin,
                cookieHeader = cookie,
                authorizationHeader = authorization,
                userAgent = userAgent,
                candidateFingerprint = candidateFingerprint,
                tabId = tabId,
                createdAtMillis = nowMillis,
                expiresAtMillis = expiresAt
            )
        }

        internal fun parseOrigin(rawUrl: String): Origin? = runCatching {
            val uri = URI(rawUrl.trim())
            val scheme = uri.scheme?.lowercase(Locale.ROOT)
            val host = uri.host?.lowercase(Locale.ROOT)
            if (scheme !in setOf("http", "https") || host.isNullOrBlank() || uri.rawUserInfo != null) {
                return null
            }
            Origin(scheme, host, when {
                uri.port >= 0 -> uri.port
                scheme == "https" -> 443
                else -> 80
            })
        }.getOrNull()

        private fun isSafeHeaderValue(value: String): Boolean =
            value.isNotBlank() && value.none { it == '\\r' || it == '\\n' || it == '\\u0000' }

        private fun Origin.portSuffix(): String =
            if ((scheme == "https" && port == 443) || (scheme == "http" && port == 80)) "" else ":$port"
    }
}
