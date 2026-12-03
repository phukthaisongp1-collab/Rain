package com.rain.browser.downloads

/** A media URL or transport destination rejected by RAIN's security policy. */
internal class MediaSourceSecurityException(message: String) : IllegalArgumentException(message)

internal fun requireMediaSourceSecurity(condition: Boolean, message: String) {
    if (!condition) throw MediaSourceSecurityException(message)
}
