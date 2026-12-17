package com.uyanik.app.call

/**
 * Pure-Kotlin, deterministic call state machine using monotonic time (`elapsedMs`) and `bootCount`.
 *
 * Eliminates wall-clock drift, duplicate/out-of-order broadcast bugs, and the missed-call ->
 * outgoing-call race condition.
 */
enum class CallPhase {
    IDLE,
    RINGING_UNKNOWN,
    ACTIVE_UNKNOWN,
}

data class CallSnapshot(
    val phase: CallPhase = CallPhase.IDLE,
    val callId: String? = null,
    val numberHash: String? = null,
    val markedElapsedMs: Long = 0L,
    val answeredElapsedMs: Long = 0L,
    val bootCount: Int = 0,
) {
    val isActiveUnknown: Boolean
        get() = phase == CallPhase.ACTIVE_UNKNOWN && callId != null && answeredElapsedMs > 0L

    fun activeElapsedSeconds(nowElapsedMs: Long, currentBootCount: Int): Int {
        if (!isActiveUnknown || currentBootCount != bootCount || nowElapsedMs < answeredElapsedMs) return 0
        return ((nowElapsedMs - answeredElapsedMs) / 1000L).toInt()
    }
}

data class OffhookResult(
    val next: CallSnapshot,
    val shouldScheduleGuard: Boolean,
    val callId: String? = null,
)

data class IdleResult(
    val next: CallSnapshot,
    val shouldCancelGuard: Boolean,
    val shouldTriggerPostCall: Boolean,
    val countedDurationSeconds: Int = 0,
    val completedNumberHash: String? = null,
)

object CallStateMachine {
    /** Maximum window between CallScreeningService marking an incoming call and OFFHOOK answer. */
    const val RINGING_TIMEOUT_MS = 90_000L

    /** Called by UyanikScreeningService when an unknown, non-whitelisted incoming call arrives. */
    fun onUnknownIncoming(
        current: CallSnapshot,
        callId: String,
        numberHash: String?,
        nowElapsedMs: Long,
        bootCount: Int,
    ): CallSnapshot {
        // Do not overwrite an active ongoing unknown call (e.g., call waiting)
        if (current.isActiveUnknown && current.bootCount == bootCount && nowElapsedMs >= current.answeredElapsedMs) {
            return current
        }
        return CallSnapshot(
            phase = CallPhase.RINGING_UNKNOWN,
            callId = callId,
            numberHash = numberHash,
            markedElapsedMs = nowElapsedMs,
            answeredElapsedMs = 0L,
            bootCount = bootCount,
        )
    }

    /** Handles PHONE_STATE RINGING (idempotent; clears stale ringing from a previous boot or timeout). */
    fun onRinging(current: CallSnapshot, nowElapsedMs: Long, bootCount: Int): CallSnapshot {
        if (current.phase != CallPhase.RINGING_UNKNOWN) return current
        val stale = current.bootCount != bootCount ||
            nowElapsedMs < current.markedElapsedMs ||
            (nowElapsedMs - current.markedElapsedMs) > RINGING_TIMEOUT_MS
        return if (stale) CallSnapshot(bootCount = bootCount) else current
    }

    /**
     * Handles PHONE_STATE OFFHOOK.
     * Only transitions RINGING_UNKNOWN -> ACTIVE_UNKNOWN when within [RINGING_TIMEOUT_MS] on the same boot.
     * Duplicate OFFHOOK broadcasts while already ACTIVE_UNKNOWN are idempotent no-ops.
     */
    fun onOffhook(current: CallSnapshot, nowElapsedMs: Long, bootCount: Int): OffhookResult {
        return when (current.phase) {
            CallPhase.IDLE -> OffhookResult(current, shouldScheduleGuard = false)
            CallPhase.ACTIVE_UNKNOWN -> {
                if (current.bootCount != bootCount || nowElapsedMs < current.answeredElapsedMs) {
                    OffhookResult(CallSnapshot(bootCount = bootCount), shouldScheduleGuard = false)
                } else {
                    // Duplicate OFFHOOK for the same active call: idempotent no-op
                    OffhookResult(current, shouldScheduleGuard = false)
                }
            }
            CallPhase.RINGING_UNKNOWN -> {
                val valid = current.callId != null &&
                    current.bootCount == bootCount &&
                    nowElapsedMs >= current.markedElapsedMs &&
                    (nowElapsedMs - current.markedElapsedMs) <= RINGING_TIMEOUT_MS
                if (!valid) {
                    OffhookResult(CallSnapshot(bootCount = bootCount), shouldScheduleGuard = false)
                } else {
                    val active = current.copy(
                        phase = CallPhase.ACTIVE_UNKNOWN,
                        answeredElapsedMs = nowElapsedMs,
                    )
                    OffhookResult(active, shouldScheduleGuard = true, callId = active.callId)
                }
            }
        }
    }

    /**
     * Handles PHONE_STATE IDLE.
     * Unconditionally resets to IDLE:
     * - From RINGING_UNKNOWN: missed incoming call -> immediately clears pending so a subsequent
     *   outgoing call can NEVER inherit it.
     * - From ACTIVE_UNKNOWN: computes monotonic duration and evaluates [CallPolicy.shouldTriggerPostCall].
     */
    fun onIdle(
        current: CallSnapshot,
        nowElapsedMs: Long,
        bootCount: Int,
        minSeconds: Int,
        safeHashes: Set<String>,
    ): IdleResult {
        val reset = CallSnapshot(phase = CallPhase.IDLE, bootCount = bootCount)
        return when (current.phase) {
            CallPhase.IDLE -> IdleResult(
                next = reset,
                shouldCancelGuard = false,
                shouldTriggerPostCall = false,
            )
            CallPhase.RINGING_UNKNOWN -> IdleResult(
                next = reset,
                shouldCancelGuard = true,
                shouldTriggerPostCall = false,
            )
            CallPhase.ACTIVE_UNKNOWN -> {
                val validTiming = current.bootCount == bootCount &&
                    current.answeredElapsedMs > 0L &&
                    nowElapsedMs >= current.answeredElapsedMs
                if (!validTiming) {
                    return IdleResult(next = reset, shouldCancelGuard = true, shouldTriggerPostCall = false)
                }
                val seconds = ((nowElapsedMs - current.answeredElapsedMs) / 1000L).toInt()
                val trigger = CallPolicy.shouldTriggerPostCall(
                    elapsedSeconds = seconds,
                    minSeconds = minSeconds,
                    numberHash = current.numberHash,
                    safeHashes = safeHashes,
                )
                IdleResult(
                    next = reset,
                    shouldCancelGuard = true,
                    shouldTriggerPostCall = trigger,
                    countedDurationSeconds = seconds,
                    completedNumberHash = current.numberHash,
                )
            }
        }
    }
}
