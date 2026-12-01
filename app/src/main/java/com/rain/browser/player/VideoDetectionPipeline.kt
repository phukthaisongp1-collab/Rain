package com.rain.browser.player

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Runs the approved video detection strategies in a single, deterministic sequence.
 *
 * Strategies own their bounded I/O timeout. The coordinator never blocks a thread and
 * invalidates late callbacks when a session is cancelled or replaced.
 */
internal class VideoDetectionPipeline(
    strategies: List<Strategy>,
    private val isSessionCurrent: (Session) -> Boolean,
    private val listener: Listener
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
        val elementId: String = ""
    ) {
        init {
            require(id.isNotBlank())
            require(generation >= 0L)
        }
    }

    data class Candidate(
        val url: String,
        val mimeType: String? = null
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
        data object UserActionRequired : Result
        data class SecurityRejected(val sourceIdentity: String) : Result
    }

    fun interface Cancellation {
        fun cancel()
    }

    interface Strategy {
        val method: Method
        fun attempt(session: Session, callback: (Result) -> Unit): Cancellation
    }

    enum class UserActionDecision {
        CONTINUE_PIPELINE,
        SUSPEND_PIPELINE
    }

    interface Listener {
        /**
         * The listener must validate and actually start the shared RAIN Player.
         * Complete true only after playback evidence, not merely Media3 STATE_READY.
         */
        fun onPlayableSource(
            session: Session,
            method: Method,
            candidate: Candidate,
            complete: (started: Boolean) -> Unit
        )

        /** External-player launch is not native success. */
        fun onUserActionRequired(
            session: Session,
            method: Method,
            candidate: Candidate,
            complete: (UserActionDecision) -> Unit
        )

        fun onExhausted(session: Session)
    }

    private data class RunState(
        val session: Session,
        val cancelled: AtomicBoolean = AtomicBoolean(false),
        val rejectedSources: MutableSet<String> = mutableSetOf(),
        var nextIndex: Int = 0,
        var lastCandidate: Candidate? = null,
        var suspended: Boolean = false,
        var activeCancellation: Cancellation? = null
    )

    private val orderedStrategies = strategies.toList()
    private val activeRuns = ConcurrentHashMap<String, RunState>()

    init {
        require(orderedStrategies.map { it.method } == Method.entries.toList()) {
            "Video strategies must be registered exactly once in the approved order 1–8."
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
        if (!isActive(state) || !state.suspended) return
        state.suspended = false
        runNext(state)
    }

    fun cancel(sessionId: String) {
        val state = activeRuns.remove(sessionId) ?: return
        synchronized(state) {
            state.cancelled.set(true)
            state.activeCancellation?.cancel()
            state.activeCancellation = null
        }
    }

    fun cancelAll() {
        activeRuns.keys.toList().forEach(::cancel)
    }

    private fun runNext(state: RunState) {
        if (!isActive(state) || state.suspended) return
        if (state.nextIndex >= orderedStrategies.size) {
            activeRuns.remove(state.session.id, state)
            listener.onExhausted(state.session)
            return
        }

        val strategy = orderedStrategies[state.nextIndex++]
        val callbackDelivered = AtomicBoolean(false)
        val cancellation = runCatching {
            strategy.attempt(state.session) { result ->
                if (!callbackDelivered.compareAndSet(false, true) || !isActive(state)) return@attempt
                synchronized(state) { state.activeCancellation = null }
                handleResult(state, strategy.method, result)
            }
        }.getOrElse {
            if (callbackDelivered.compareAndSet(false, true) && isActive(state)) {
                state.activeCancellation = null
                runNext(state)
            }
            Cancellation { }
        }
        // A strategy may answer synchronously and recursively advance the pipeline.
        // Never let the completed strategy overwrite the next strategy's cancellation.
        synchronized(state) {
            if (isActive(state) && !callbackDelivered.get()) {
                state.activeCancellation = cancellation
            } else {
                cancellation.cancel()
            }
        }
    }

    private fun handleResult(state: RunState, method: Method, result: Result) {
        if (!isActive(state)) return
        when (result) {
            is Result.PlayableSource -> {
                state.lastCandidate = result.candidate
                val identity = result.candidate.url
                if (identity in state.rejectedSources) {
                    runNext(state)
                    return
                }
                val playbackDecisionDelivered = AtomicBoolean(false)
                listener.onPlayableSource(state.session, method, result.candidate) { started ->
                    if (!playbackDecisionDelivered.compareAndSet(false, true) || !isActive(state)) {
                        return@onPlayableSource
                    }
                    if (started) {
                        activeRuns.remove(state.session.id, state)
                        state.cancelled.set(true)
                    } else {
                        runNext(state)
                    }
                }
            }
            Result.NoMatch, Result.Unsupported, is Result.RetryableFailure -> runNext(state)
            is Result.SecurityRejected -> {
                state.rejectedSources += result.sourceIdentity
                runNext(state)
            }
            Result.UserActionRequired -> {
                val candidate = state.lastCandidate
                if (candidate == null) {
                    runNext(state)
                    return
                }
                val userDecisionDelivered = AtomicBoolean(false)
                listener.onUserActionRequired(state.session, method, candidate) { decision ->
                    if (!userDecisionDelivered.compareAndSet(false, true) || !isActive(state)) {
                        return@onUserActionRequired
                    }
                    when (decision) {
                        UserActionDecision.CONTINUE_PIPELINE -> runNext(state)
                        UserActionDecision.SUSPEND_PIPELINE -> state.suspended = true
                    }
                }
            }
        }
    }

    private fun isActive(state: RunState): Boolean =
        !state.cancelled.get() &&
            activeRuns[state.session.id] === state &&
            isSessionCurrent(state.session)
}
