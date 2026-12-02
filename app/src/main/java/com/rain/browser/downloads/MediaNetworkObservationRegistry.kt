package com.rain.browser.downloads

import java.net.URI
import java.util.LinkedHashMap
import java.util.Locale

/** Bounded short-lived passive observations; no headers, cookies or response bodies are stored. */
internal class MediaNetworkObservationRegistry(
    private val maximumEntries: Int = DEFAULT_MAX_ENTRIES,
    private val maximumAgeMillis: Long = DEFAULT_MAX_AGE_MILLIS,
    private val clockNanos: () -> Long = System::nanoTime
) {
    data class Observation(
        val url: String,
        val method: String,
        val isMainFrame: Boolean,
        val observedAtNanos: Long
    )

    private val lock = Any()
    private val observations = LinkedHashMap<String, Observation>()

    init {
        require(maximumEntries in 1..MAX_ENTRIES)
        require(maximumAgeMillis in 1L..MAX_MAX_AGE_MILLIS)
    }

    fun observe(rawUrl: String, method: String, isMainFrame: Boolean) {
        if (!method.equals("GET", true)) return
        val safeUrl = runCatching { HlsPlaylistUrlPolicy.validateHttpUrl(rawUrl) }.getOrNull() ?: return
        if (!isMediaCandidate(safeUrl)) return
        synchronized(lock) {
            pruneExpiredLocked()
            observations.remove(safeUrl)
            while (observations.size >= maximumEntries) {
                observations.keys.firstOrNull()?.let(observations::remove) ?: break
            }
            observations[safeUrl] = Observation(safeUrl, "GET", isMainFrame, clockNanos())
        }
    }

    fun snapshot(): List<Observation> = synchronized(lock) {
        pruneExpiredLocked()
        observations.values.toList()
    }

    fun containsExact(rawUrl: String): Boolean {
        val safeUrl = runCatching { HlsPlaylistUrlPolicy.validateHttpUrl(rawUrl) }.getOrNull()
            ?: return false
        return snapshot().any { it.url == safeUrl }
    }

    fun clear() = synchronized(lock) { observations.clear() }

    private fun pruneExpiredLocked() {
        val cutoff = clockNanos() - maximumAgeMillis * NANOS_PER_MILLISECOND
        val iterator = observations.entries.iterator()
        while (iterator.hasNext()) {
            if (iterator.next().value.observedAtNanos < cutoff) iterator.remove()
        }
    }

    private fun isMediaCandidate(url: String): Boolean {
        if (HlsPlaylistUrlPolicy.isCandidate(url)) return true
        val path = runCatching { URI(url).path.orEmpty().lowercase(Locale.ROOT) }.getOrDefault("")
        return MEDIA_EXTENSIONS.any(path::endsWith)
    }

    companion object {
        const val MAX_ENTRIES = 128
        private const val DEFAULT_MAX_ENTRIES = 64
        private const val DEFAULT_MAX_AGE_MILLIS = 20_000L
        private const val MAX_MAX_AGE_MILLIS = 60_000L
        private const val NANOS_PER_MILLISECOND = 1_000_000L
        private val MEDIA_EXTENSIONS = setOf(
            ".mp4", ".m4v", ".webm", ".mov", ".mkv", ".avi", ".flv", ".mpg", ".mpeg"
        )
    }
}
