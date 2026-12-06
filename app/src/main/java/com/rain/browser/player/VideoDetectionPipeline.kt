package com.rain.browser.player

import com.rain.browser.downloads.SafeMediaRequestHeaders

import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

/** Runs all approved video strategies sequentially and invalidates stale work. */
internal class VideoDetectionPipeline(
    strategies: List<Strategy>,
    private val isSessionCurrent: (Session) -> Boolean,
    private val listener: Listener,
    private val timeoutExecutor: ScheduledExecutorService = Executors.newSingleThreadScheduledExecutor { task ->
        Thread(task, "rain-video-pipeline-timeouts").apply { isDaemon = true }
    },
    private val playbackHandoffTimeoutMs: Long = PLAYBACK_HANDOFF_TIMEOUT_MS
) {
    enum class Method(val order: Int) {
        HTML5_VIDEO(1),
        HLS_STREAMING(2),
        NETWORK_VIDEO(3),
        REQUEST_HEADERS(4),
        EXTERNAL_PLAYER(5),
        IFRAME_VIDEO(6),
        IN_APP_SCRIPT(7),
        BLOB_MSE(8)
    }

    data class Session(
        val id: String,
        val generation: Long,
        val rawSource: String = "",
        val elementId: String = "",
        val pageUrl: String = "",
        val sourceRevision: String = "",
        val isIframe: Boolean = false,
        val mimeType: String = ""
    ) {
        init {
            require(id.isNotBlank())
            require(generation >= 0L)
        }
    }

    data class Candidate(
        val url: String,
        val mimeType: String? = null,
        val requestHeaders: Map<String, String> = emptyMap(),
        val elementSource: String = url,
        val sourceKind: String? = null,
        val elementId: String = "",
        val elementRevision: String = ""
    ) {
        init {
            require(url.isNotBlank())
        }
    }

    sealed interface Result {
        data class PlayableSource(val candidate: Candidate) : Result
        data object NoMatch : Result
        data object Unsupported : Result
        data class RetryableFailure(val reasonCode: String) : Result
        data class UserActionRequired(val candidate: Candidate) : Result
        /** sourceIdentity must be the SHA-256 identity returned by sourceIdentity(). */
        data class SecurityRejected(val sourceIdentity: String) : Result
    }

    fun interface Cancellation {
        fun cancel()
    }

    interface Strategy {
        val method: Method
        val timeoutMs: Long get() = DEFAULT_STRATEGY_TIMEOUT_MS
        fun attempt(session: Session, callback: (Result) -> Unit): Cancellation
    }

    enum class UserActionDecision {
        CONTINUE_PIPELINE,
        SUSPEND_PIPELINE
    }

    interface Listener {
        /** Complete true only after the shared Player produces actual playback evidence. */
        fun onPlayableSource(
            session: Session,
            method: Method,
            candidate: Candidate,
            complete: (started: Boolean) -> Unit
        ): Cancellation

        /**
         * Reports a validated media source to the independent download-candidate flow.
         * This callback must never affect playback handoff or pipeline progression.
         */
        fun onDownloadCandidate(session: Session, method: Method, candidate: Candidate) = Unit

        /** External-player launch is not native RAIN Player success. */
        fun onUserActionRequired(
            session: Session,
            method: Method,
            candidate: Candidate,
            complete: (UserActionDecision) -> Unit
        )

        fun onExhausted(session: Session)

        /** Only sanitized method/result/reason metadata may be reported here. */
        fun onDiagnostic(
            session: Session,
            method: Method,
            outcome: String,
            elapsedMs: Long,
            reasonCode: String?
        ) = Unit
    }

    private data class RunState(
        val session: Session,
        val cancelled: AtomicBoolean = AtomicBoolean(false),
        val rejectedSources: MutableSet<String> = mutableSetOf(),
        val attemptedCandidates: MutableSet<String> = mutableSetOf(),
        var nextIndex: Int = 0,
        @Volatile var suspended: Boolean = false,
        var activeCancellation: Cancellation? = null
    )

    private val orderedStrategies = strategies.toList()
    private val activeRuns = ConcurrentHashMap<String, RunState>()

    init {
        require(orderedStrategies.map { it.method } == Method.entries.toList()) {
            "Video strategies must be registered exactly once in the approved order 1–8."
        }
        require(orderedStrategies.all { it.timeoutMs in 1L..MAX_STRATEGY_TIMEOUT_MS }) {
            "Every strategy must have an explicit bounded timeout."
        }
        require(playbackHandoffTimeoutMs in 1L..MAX_STRATEGY_TIMEOUT_MS) {
            "Playback evidence must have a bounded timeout."
        }
    }

    fun start(session: Session) {
        cancel(session.id)
        val state = RunState(session)
        activeRuns[session.id] = state
        runNext(state)
    }

    /** Resume only a deliberately suspended session after returning from external playback. */
    fun resume(sessionId: String) {
        val state = activeRuns[sessionId] ?: return
        if (!isActive(state)) {
            discardIfStale(state)
            return
        }
        if (!state.suspended) return
        state.suspended = false
        runNext(state)
    }

    fun cancel(sessionId: String) {
        val state = activeRuns.remove(sessionId) ?: return
        val cancellation = synchronized(state) {
            state.cancelled.set(true)
            state.activeCancellation.also { state.activeCancellation = null }
        }
        runCatching { cancellation?.cancel() }
    }

    fun cancelAll() {
        activeRuns.keys.toList().forEach(::cancel)
    }

    private fun runNext(state: RunState) {
        if (!isActive(state)) {
            discardIfStale(state)
            return
        }
        if (state.suspended) return
        val strategy = synchronized(state) {
            if (state.nextIndex >= orderedStrategies.size) null
            else orderedStrategies[state.nextIndex++]
        }
        if (strategy == null) {
            if (activeRuns.remove(state.session.id, state)) {
                diagnostic(state, Method.BLOB_MSE, "exhausted", 0L, "all_methods_exhausted")
                runCatching { listener.onExhausted(state.session) }
            }
            return
        }

        val startedAt = System.nanoTime()
        val callbackDelivered = AtomicBoolean(false)
        val cancellationRef = AtomicReference<Cancellation?>(null)
        val timeoutFutureRef = AtomicReference<ScheduledFuture<*>?>(null)
        lateinit var combinedCancellation: Cancellation

        combinedCancellation = Cancellation {
            timeoutFutureRef.get()?.cancel(false)
            runCatching { cancellationRef.getAndSet(null)?.cancel() }
        }

        val timeoutFuture: ScheduledFuture<*> = timeoutExecutor.schedule({
            if (callbackDelivered.compareAndSet(false, true)) {
                if (!isActive(state)) {
                    discardIfStale(state)
                    return@schedule
                }
                runCatching { cancellationRef.getAndSet(null)?.cancel() }
                synchronized(state) {
                    if (state.activeCancellation === combinedCancellation) {
                        state.activeCancellation = null
                    }
                }
                diagnostic(
                    state,
                    strategy.method,
                    "timeout",
                    elapsedMillis(startedAt),
                    "strategy_timeout"
                )
                handleResult(
                    state,
                    strategy.method,
                    Result.RetryableFailure("strategy_timeout")
                )
            }
        }, strategy.timeoutMs, TimeUnit.MILLISECONDS)
        timeoutFutureRef.set(timeoutFuture)

        synchronized(state) {
            if (isActive(state) && !callbackDelivered.get()) {
                state.activeCancellation = combinedCancellation
            } else {
                combinedCancellation.cancel()
            }
        }

        try {
            val strategyCancellation = strategy.attempt(state.session) { result ->
                if (!callbackDelivered.compareAndSet(false, true)) return@attempt
                timeoutFuture.cancel(false)
                runCatching { cancellationRef.getAndSet(null)?.cancel() }
                synchronized(state) {
                    if (state.activeCancellation === combinedCancellation) {
                        state.activeCancellation = null
                    }
                }
                if (!isActive(state)) {
                    discardIfStale(state)
                    return@attempt
                }
                val reason = when (result) {
                    is Result.RetryableFailure -> result.reasonCode
                    is Result.SecurityRejected -> "security_policy_rejected"
                    Result.Unsupported -> "strategy_unsupported"
                    Result.NoMatch -> "no_match"
                    is Result.UserActionRequired -> "user_action_required"
                    is Result.PlayableSource -> result.candidate.sourceKind ?: "candidate_validated"
                }
                diagnostic(
                    state,
                    strategy.method,
                    resultName(result),
                    elapsedMillis(startedAt),
                    reason
                )
                handleResult(state, strategy.method, result)
            }
            cancellationRef.set(strategyCancellation)
            if (callbackDelivered.get() || !isActive(state)) combinedCancellation.cancel()
        } catch (error: Exception) {
            if (callbackDelivered.compareAndSet(false, true)) {
                combinedCancellation.cancel()
                if (isActive(state)) {
                    diagnostic(
                        state,
                        strategy.method,
                        "error",
                        elapsedMillis(startedAt),
                        "strategy_exception"
                    )
                    runNext(state)
                }
            }
        }
    }

    private fun handleResult(state: RunState, method: Method, result: Result) {
        if (!isActive(state)) {
            discardIfStale(state)
            return
        }
        when (result) {
            is Result.PlayableSource -> {
                val identity = sourceIdentity(result.candidate.url)
                val candidateKey = candidateIdentity(result.candidate)
                val skipReason = synchronized(state) {
                    when {
                        identity in state.rejectedSources -> "security_policy_rejected"
                        !state.attemptedCandidates.add(candidateKey) -> "duplicate_candidate"
                        else -> {
                            null
                        }
                    }
                }
                if (skipReason != null) {
                    diagnostic(state, method, "candidate_skipped", 0L, skipReason)
                    runNext(state)
                    return
                }

                reportDownloadCandidate(state, method, result.candidate)

                val handoffDelivered = AtomicBoolean(false)
                val cancellationRequested = AtomicBoolean(false)
                val playbackConfirmed = AtomicBoolean(false)
                val nativeHandoffCancellation = AtomicReference<Cancellation?>(null)
                val handoffRegistrationCompleted = CountDownLatch(1)
                val nativeCancellationStarted = AtomicBoolean(false)
                val nativeCancellationCompleted = CountDownLatch(1)
                val handoffTimeoutRef = AtomicReference<ScheduledFuture<*>?>(null)
                val handoffStartedAt = System.nanoTime()
                lateinit var handoffCancellation: Cancellation

                handoffCancellation = Cancellation {
                    cancellationRequested.set(true)
                    handoffDelivered.set(true)
                    handoffTimeoutRef.get()?.cancel(false)
                    awaitUninterruptibly(handoffRegistrationCompleted)
                    if (nativeCancellationStarted.compareAndSet(false, true)) {
                        try {
                            nativeHandoffCancellation.getAndSet(null)?.cancel()
                        } finally {
                            nativeCancellationCompleted.countDown()
                        }
                    } else {
                        awaitUninterruptibly(nativeCancellationCompleted)
                    }
                }
                val handoffTimeout = timeoutExecutor.schedule({
                    if (handoffDelivered.compareAndSet(false, true)) {
                        synchronized(state) {
                            if (state.activeCancellation === handoffCancellation) {
                                state.activeCancellation = null
                            }
                        }
                        val cleanupFailure = runCatching {
                            handoffCancellation.cancel()
                        }.exceptionOrNull()
                        if (!isActive(state)) {
                            discardIfStale(state)
                            return@schedule
                        }
                        if (cleanupFailure != null) {
                            synchronized(state) {
                                state.cancelled.set(true)
                                state.activeCancellation = null
                            }
                            activeRuns.remove(state.session.id, state)
                            diagnostic(
                                state,
                                method,
                                "handoff_cleanup_failed",
                                elapsedMillis(handoffStartedAt),
                                "cleanup_failed"
                            )
                            return@schedule
                        }
                        diagnostic(
                            state,
                            method,
                            "handoff_timeout",
                            elapsedMillis(handoffStartedAt),
                            "playback_evidence_timeout"
                        )
                        runNext(state)
                    }
                }, playbackHandoffTimeoutMs, TimeUnit.MILLISECONDS)
                handoffTimeoutRef.set(handoffTimeout)

                val canStartHandoff = synchronized(state) {
                    if (isActive(state) && !handoffDelivered.get()) {
                        state.activeCancellation = handoffCancellation
                        true
                    } else {
                        false
                    }
                }
                if (!canStartHandoff) {
                    handoffRegistrationCompleted.countDown()
                    handoffCancellation.cancel()
                    return
                }

                try {
                    val nativeCancellation = listener.onPlayableSource(
                        state.session,
                        method,
                        result.candidate
                    ) { started ->
                        if (!handoffDelivered.compareAndSet(false, true)) return@onPlayableSource
                        handoffTimeout.cancel(false)
                        val completedHandoffCancellation = nativeHandoffCancellation.getAndSet(null)
                        clearActiveCancellation(state)
                        if (!isActive(state)) {
                            if (!playbackConfirmed.get()) {
                                runCatching { completedHandoffCancellation?.cancel() }
                            }
                            return@onPlayableSource
                        }
                        if (started) {
                            playbackConfirmed.set(true)
                            activeRuns.remove(state.session.id, state)
                            state.cancelled.set(true)
                            diagnostic(state, method, "playback_confirmed", elapsedMillis(handoffStartedAt), null)
                        } else {
                            diagnostic(state, method, "playback_failed", elapsedMillis(handoffStartedAt), "native_playback_failed")
                            runNext(state)
                        }
                    }
                    nativeHandoffCancellation.set(nativeCancellation)
                    handoffRegistrationCompleted.countDown()
                    if (!cancellationRequested.get() && handoffDelivered.get()) {
                        if (!isActive(state) && !playbackConfirmed.get()) {
                            nativeHandoffCancellation.getAndSet(null)?.cancel()
                        } else {
                            nativeHandoffCancellation.compareAndSet(nativeCancellation, null)
                        }
                    }
                } catch (error: Exception) {
                    handoffRegistrationCompleted.countDown()
                    if (handoffDelivered.compareAndSet(false, true)) {
                        handoffTimeout.cancel(false)
                        nativeHandoffCancellation.set(null)
                        clearActiveCancellation(state)
                        diagnostic(state, method, "handoff_error", elapsedMillis(handoffStartedAt), "native_handoff_exception")
                        runNext(state)
                    }
                }
            }

            Result.NoMatch, Result.Unsupported, is Result.RetryableFailure -> runNext(state)

            is Result.SecurityRejected -> {
                synchronized(state) {
                    state.rejectedSources += result.sourceIdentity
                }
                runNext(state)
            }

            is Result.UserActionRequired -> {
                val candidateIdentities = setOf(
                    sourceIdentity(result.candidate.url),
                    sourceIdentity(result.candidate.elementSource)
                )
                val wasSecurityRejected = synchronized(state) {
                    candidateIdentities.any { it in state.rejectedSources }
                }
                if (wasSecurityRejected) {
                    diagnostic(state, method, "user_action_blocked", 0L, "security_policy_rejected")
                    runNext(state)
                    return
                }
                reportDownloadCandidate(state, method, result.candidate)
                val userDecisionDelivered = AtomicBoolean(false)
                try {
                    listener.onUserActionRequired(state.session, method, result.candidate) { decision ->
                        if (!userDecisionDelivered.compareAndSet(false, true)) {
                            return@onUserActionRequired
                        }
                        if (!isActive(state)) {
                            discardIfStale(state)
                            return@onUserActionRequired
                        }
                        when (decision) {
                            UserActionDecision.CONTINUE_PIPELINE -> runNext(state)
                            UserActionDecision.SUSPEND_PIPELINE -> state.suspended = true
                        }
                    }
                } catch (error: Exception) {
                    if (userDecisionDelivered.compareAndSet(false, true)) runNext(state)
                }
            }
        }
    }

    private fun candidateIdentity(candidate: Candidate): String {
        val safeHeaders = SafeMediaRequestHeaders.sanitize(candidate.requestHeaders)
            .entries
            .sortedBy { it.key.lowercase() }
            .joinToString("\n") { "${it.key.lowercase()}:${it.value}" }
        val mimeType = candidate.mimeType.orEmpty().trim().lowercase()
        return sourceIdentity(listOf(candidate.url, mimeType, safeHeaders).joinToString("\n"))
    }

    private fun awaitUninterruptibly(latch: CountDownLatch) {
        var interrupted = false
        while (true) {
            try {
                latch.await()
                break
            } catch (error: InterruptedException) {
                interrupted = true
            }
        }
        if (interrupted) Thread.currentThread().interrupt()
    }

    private fun clearActiveCancellation(state: RunState) {
        synchronized(state) { state.activeCancellation = null }
    }

    private fun reportDownloadCandidate(
        state: RunState,
        method: Method,
        candidate: Candidate
    ) {
        runCatching {
            listener.onDownloadCandidate(state.session, method, candidate)
        }.onFailure {
            diagnostic(state, method, "download_candidate_callback_failed", 0L, "candidate_callback_error")
        }
    }

    private fun diagnostic(
        state: RunState,
        method: Method,
        outcome: String,
        elapsedMs: Long,
        reasonCode: String?
    ) {
        runCatching {
            listener.onDiagnostic(
                state.session,
                method,
                outcome,
                elapsedMs.coerceAtLeast(0L),
                reasonCode?.take(MAX_REASON_CODE_LENGTH)
            )
        }
    }

    private fun resultName(result: Result): String = when (result) {
        is Result.PlayableSource -> "playable_source"
        Result.NoMatch -> "no_match"
        Result.Unsupported -> "unsupported"
        is Result.RetryableFailure -> "retryable_failure"
        is Result.UserActionRequired -> "user_action_required"
        is Result.SecurityRejected -> "security_rejected"
    }

    private fun elapsedMillis(startedAtNanos: Long): Long =
        TimeUnit.NANOSECONDS.toMillis((System.nanoTime() - startedAtNanos).coerceAtLeast(0L))

    private fun isActive(state: RunState): Boolean =
        !state.cancelled.get() &&
            activeRuns[state.session.id] === state &&
            runCatching { isSessionCurrent(state.session) }.getOrDefault(false)

    private fun discardIfStale(state: RunState) {
        if (state.cancelled.get() || activeRuns[state.session.id] !== state) return
        if (runCatching { isSessionCurrent(state.session) }.getOrDefault(false)) return
        if (activeRuns.remove(state.session.id, state)) {
            val cancellation = synchronized(state) {
                state.cancelled.set(true)
                state.activeCancellation.also { state.activeCancellation = null }
            }
            runCatching { cancellation?.cancel() }
        }
    }

    companion object {
        const val DEFAULT_STRATEGY_TIMEOUT_MS = 5_000L
        const val MAX_STRATEGY_TIMEOUT_MS = 30_000L
        const val PLAYBACK_HANDOFF_TIMEOUT_MS = 14_000L
        private const val MAX_REASON_CODE_LENGTH = 64

        fun sourceIdentity(source: String): String =
            MessageDigest.getInstance("SHA-256")
                .digest(source.toByteArray(StandardCharsets.UTF_8))
                .joinToString("") { "%02x".format(it.toInt() and 0xff) }
    }
}
