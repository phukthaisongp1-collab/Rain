package com.rain.browser.modules.browser

import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

enum class BrowserSearchProvider {
    GOOGLE,
    DUCKDUCKGO
}

/**
 * Resolves address-bar input without allowing unsupported schemes to fall through as searches.
 * Actual URL security and origin checks remain enforced by BrowserHost.
 */
object BrowserAddressResolver {
    fun resolve(input: String, searchProvider: BrowserSearchProvider): String {
        val value = input.trim()
        require(value.isNotEmpty()) { "Address cannot be empty" }

        value.toHttpUrlOrNull()?.let { return it.toString() }

        if (SCHEME_PREFIX.containsMatchIn(value)) {
            throw IllegalArgumentException("Unsupported or invalid URL scheme")
        }

        if (!value.any { it.isWhitespace() } && (value.contains('.') || value.firstOrNull() == '[')) {
            val candidate = "https://$value".toHttpUrlOrNull()
                ?: throw IllegalArgumentException("Invalid website address")
            return candidate.toString()
        }

        val searchUrl = when (searchProvider) {
            BrowserSearchProvider.GOOGLE -> "https://www.google.com/search".toHttpUrl()
            BrowserSearchProvider.DUCKDUCKGO -> "https://duckduckgo.com/".toHttpUrl()
        }
        return searchUrl.newBuilder()
            .addQueryParameter("q", value)
            .build()
            .toString()
    }

    private val SCHEME_PREFIX = Regex(
        "^[A-Za-z][A-Za-z0-9+.-]*://|^(?:javascript|data|file|ftp|mailto|intent|about|blob|content):",
        RegexOption.IGNORE_CASE,
    )
}
