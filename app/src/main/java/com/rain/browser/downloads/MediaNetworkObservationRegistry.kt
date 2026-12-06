package com.rain.browser.downloads

import java.util.LinkedHashMap
import java.net.URI
import java.util.Locale

/** Bounded short-lived passive GET observations; only an allowlisted Authorization value is retained in memory. */
internal class MediaNetworkObservationRegistry(
    private val maximumEntries: Int = MAX_ENTRIES,
    private val maximumAgeMillis: Long = DEFAULT_MAX_AGE_MILLIS,
    private val clockNanos: () -> Long = System::nanoTime
) {
    data class Observation(
        val url: String,
        val method: String,
        val isMainFrame: Boolean,
        val observedAtNanos: Long,
        val authorizationHeader: String? = null
    ) {
        override fun toString(): String {
            val authorizationState = if (authorizationHeader.isNullOrBlank()) "absent" else "[redacted]"
            return "Observation(method=$method, isMainFrame=$isMainFrame, authorizationHeader=$authorizationState)"
        }
    }

    private val lock = Any()
    private val observations = LinkedHashMap<String, Observation>()

    init {
        require(maximumEntries in 1..MAX_ENTRIES)
        require(maximumAgeMillis in 1L..MAX_MAX_AGE_MILLIS)
    }

    fun observe(
        rawUrl: String,
        method: String,
        isMainFrame: Boolean,
        requestHeaders: Map<String, String> = emptyMap()
    ) {
        if (!method.equals("GET", true)) return
        val safeUrl = runCatching { validateObservationUrl(rawUrl) }.getOrNull() ?: return
        val authorization = if (isMainFrame) null else requestHeaders.entries
            .firstOrNull { it.key.equals("Authorization", true) }
            ?.value
            ?.takeIf(::isSafeAuthorizationHeader)
        synchronized(lock) {
            pruneExpiredLocked()
            observations.remove(safeUrl)
            while (observations.size >= maximumEntries) {
                observations.keys.firstOrNull()?.let(observations::remove) ?: break
            }
            observations[safeUrl] = Observation(
                safeUrl,
                "GET",
                isMainFrame,
                clockNanos(),
                authorization
            )
        }
    }

    fun snapshot(): List<Observation> = synchronized(lock) {
        pruneExpiredLocked()
        observations.values.toList()
    }

    /**
     * Returns only subresource GETs that may be compared with the active video's exact source.
     * Main-frame navigations are never media candidates.
     */
    fun mediaCandidateUrls(): Set<String> = snapshot()
        .asSequence()
        .filterNot { it.isMainFrame }
        .map { it.url }
        .toSet()

    fun containsExact(rawUrl: String): Boolean {
        val safeUrl = runCatching { validateObservationUrl(rawUrl) }.getOrNull()
            ?: return false
        return snapshot().any { it.url == safeUrl }
    }

    /** Returns an authorization value only for a recent, exact-URL subresource GET observation. */
    fun authorizationForExact(rawUrl: String): String? {
        val safeUrl = runCatching { validateObservationUrl(rawUrl) }.getOrNull()
            ?: return null
        return synchronized(lock) {
            pruneExpiredLocked()
            observations[safeUrl]?.takeIf { !it.isMainFrame }?.authorizationHeader
        }
    }

    private fun validateObservationUrl(rawUrl: String): String {
        val uri = URI(rawUrl.trim())
        val scheme = uri.scheme?.lowercase(Locale.ROOT)
        require(scheme == "http" || scheme == "https")
        require(!uri.host.isNullOrBlank() && uri.rawUserInfo == null && uri.rawFragment == null)
        return uri.toASCIIString()
    }

    private fun isSafeAuthorizationHeader(value: String): Boolean =
        value.isNotBlank() &&
            value.length <= MAX_AUTHORIZATION_LENGTH &&
            value.none { it == '\r' || it == '\n' || it == '\u0000' }

    fun clear() = synchronized(lock) { observations.clear() }

    private fun pruneExpiredLocked() {
        val cutoff = clockNanos() - maximumAgeMillis * NANOS_PER_MILLISECOND
        val iterator = observations.entries.iterator()
        while (iterator.hasNext()) {
            if (iterator.next().value.observedAtNanos < cutoff) iterator.remove()
        }
    }


    companion object {
        const val MAX_ENTRIES = 128
        private const val DEFAULT_MAX_AGE_MILLIS = 20_000L
        private const val MAX_AUTHORIZATION_LENGTH = 4_096
        private const val MAX_MAX_AGE_MILLIS = 60_000L
        private const val NANOS_PER_MILLISECOND = 1_000_000L
    }
}
