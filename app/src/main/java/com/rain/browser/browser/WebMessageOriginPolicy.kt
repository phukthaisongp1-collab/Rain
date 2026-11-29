package com.rain.browser.browser

import android.net.Uri
import com.rain.browser.data.SavedPageRepository

/**
 * Restricts native bridge messages to the HTTPS top-level document.
 *
 * The WebView API only supports a global "*" wildcard or hostname-based
 * origin rules. A scheme-only wildcard for HTTPS is invalid.
 * Because RAIN must work on arbitrary HTTPS websites, the listener uses
 * the supported "*" rule and rejects every non-HTTPS or subframe message
 * before parsing or forwarding its payload.
 */
internal object WebMessageOriginPolicy {
    val ALLOWED_ORIGIN_RULES: Set<String> = setOf("*")

    fun isAllowed(sourceOrigin: Uri, isMainFrame: Boolean): Boolean {
        return isMainFrame &&
            sourceOrigin.scheme.equals("https", ignoreCase = true) &&
            !sourceOrigin.host.isNullOrBlank() &&
            !sourceOrigin.host.equals(SavedPageRepository.ASSET_HOST, ignoreCase = true) &&
            !sourceOrigin.toString().equals("null", ignoreCase = true)
    }
}
