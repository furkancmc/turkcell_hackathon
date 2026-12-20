package com.uyanik.app.ml

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * External bounded idle-eviction coordinator built on top of [LocalAiEngine.releaseIdleAsync]
 * without modifying protected [ModelSlot.kt] internals (Version 4.1 — WS1).
 *
 * Guarantees:
 * - Bounded, configurable idle period (default 60 seconds).
 * - [notifyActive] cancels any pending idle eviction before a new session begins.
 * - Never interrupts an active ASR or classifier session (delegates to [LocalAiEngine.releaseIdleAsync]).
 */
class ModelIdleCoordinator(
    private val idleTimeoutMs: Long = DEFAULT_IDLE_TIMEOUT_MS,
    private val releaseAction: () -> Unit = { LocalAiEngine.shared.releaseIdleAsync() },
    private val activeModelProvider: () -> ActiveModel = { LocalAiEngine.shared.activeModel },
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val lock = Any()
    private var pendingJob: Job? = null

    /** Call before starting an ASR or classifier operation to cancel any pending idle timer. */
    fun notifyActive() {
        synchronized(lock) {
            pendingJob?.cancel()
            pendingJob = null
        }
    }

    /** Cancels any pending idle eviction without triggering release. */
    fun cancelPending() {
        notifyActive()
    }

    /** Schedules an idle release after [idleTimeoutMs] milliseconds (replaces any previous timer). */
    fun scheduleIdleRelease() {
        val timeout = idleTimeoutMs.coerceAtLeast(1L)
        synchronized(lock) {
            pendingJob?.cancel()
            pendingJob = scope.launch {
                delay(timeout)
                LocalAiDiagnostics.record(
                    event = LocalAiDiagnosticEvent.IDLE_AUTO_EVICT,
                    model = activeModelProvider(),
                    durationMs = timeout,
                )
                releaseAction()
            }
        }
    }

    fun hasPendingRelease(): Boolean = synchronized(lock) { pendingJob?.isActive == true }

    companion object {
        const val DEFAULT_IDLE_TIMEOUT_MS: Long = 60_000L
        val shared = ModelIdleCoordinator()
    }
}
