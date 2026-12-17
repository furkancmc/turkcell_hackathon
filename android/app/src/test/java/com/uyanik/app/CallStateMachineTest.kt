package com.uyanik.app

import com.uyanik.app.call.CallPhase
import com.uyanik.app.call.CallSnapshot
import com.uyanik.app.call.CallStateMachine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CallStateMachineTest {

    @Test
    fun missedIncomingCallDoesNotBleedIntoSubsequentOutgoingCall() {
        val boot = 5
        // 1) Unknown incoming call rings at t=10_000ms
        val ringing = CallStateMachine.onUnknownIncoming(
            current = CallSnapshot(bootCount = boot),
            callId = "call-1",
            numberHash = "hash-1",
            nowElapsedMs = 10_000L,
            bootCount = boot,
        )
        assertEquals(CallPhase.RINGING_UNKNOWN, ringing.phase)

        // 2) Caller hangs up (missed call -> IDLE at t=25_000ms)
        val idle = CallStateMachine.onIdle(
            current = ringing,
            nowElapsedMs = 25_000L,
            bootCount = boot,
            minSeconds = 45,
            safeHashes = emptySet(),
        )
        assertEquals(CallPhase.IDLE, idle.next.phase)
        assertTrue(idle.shouldCancelGuard)
        assertFalse(idle.shouldTriggerPostCall)

        // 3) 5 seconds later, user places an outgoing call (OFFHOOK at t=30_000ms) -> MUST NOT track!
        val offhook = CallStateMachine.onOffhook(idle.next, nowElapsedMs = 30_000L, bootCount = boot)
        assertEquals(CallPhase.IDLE, offhook.next.phase)
        assertFalse(offhook.shouldScheduleGuard)
        assertNull(offhook.callId)
    }

    @Test
    fun answeredUnknownCallComputesMonotonicDurationAndTriggersPostCall() {
        val boot = 3
        val s1 = CallStateMachine.onUnknownIncoming(CallSnapshot(bootCount = boot), "c-2", "h-2", 100_000L, boot)
        val s2 = CallStateMachine.onOffhook(s1, 105_000L, boot)
        assertTrue(s2.shouldScheduleGuard)
        assertEquals("c-2", s2.callId)
        assertEquals(CallPhase.ACTIVE_UNKNOWN, s2.next.phase)

        // Duplicate OFFHOOK is idempotent
        val dup = CallStateMachine.onOffhook(s2.next, 106_000L, boot)
        assertFalse(dup.shouldScheduleGuard)
        assertEquals(105_000L, dup.next.answeredElapsedMs)

        // Ends after 60 seconds -> triggers post-call (>= 45s)
        val ended = CallStateMachine.onIdle(dup.next, 165_000L, boot, minSeconds = 45, safeHashes = emptySet())
        assertEquals(CallPhase.IDLE, ended.next.phase)
        assertTrue(ended.shouldCancelGuard)
        assertTrue(ended.shouldTriggerPostCall)
        assertEquals(60, ended.countedDurationSeconds)
    }

    @Test
    fun ringingTimeoutPreventsStaleOffhookAttachment() {
        val boot = 1
        val ringing = CallStateMachine.onUnknownIncoming(CallSnapshot(bootCount = boot), "c-3", "h-3", 10_000L, boot)
        // OFFHOOK arrives 100s later (> 90s timeout)
        val res = CallStateMachine.onOffhook(ringing, 110_000L, boot)
        assertEquals(CallPhase.IDLE, res.next.phase)
        assertFalse(res.shouldScheduleGuard)
    }

    @Test
    fun rebootInvalidatesStaleState() {
        val active = CallStateMachine.onOffhook(
            CallStateMachine.onUnknownIncoming(CallSnapshot(bootCount = 1), "c-4", "h-4", 50_000L, 1),
            55_000L,
            1,
        ).next
        // Device rebooted (bootCount incremented to 2, elapsedRealtime reset to 10_000)
        val ended = CallStateMachine.onIdle(active, nowElapsedMs = 10_000L, bootCount = 2, minSeconds = 45, safeHashes = emptySet())
        assertEquals(CallPhase.IDLE, ended.next.phase)
        assertFalse(ended.shouldTriggerPostCall)
        assertEquals(0, ended.countedDurationSeconds)
    }

    @Test
    fun secondIncomingCallDoesNotClobberActiveUnknownCall() {
        val boot = 2
        val active = CallStateMachine.onOffhook(
            CallStateMachine.onUnknownIncoming(CallSnapshot(bootCount = boot), "active-call", "h-active", 10_000L, boot),
            15_000L,
            boot,
        ).next
        val afterSecond = CallStateMachine.onUnknownIncoming(active, "waiting-call", "h-wait", 30_000L, boot)
        assertEquals("active-call", afterSecond.callId)
        assertEquals(CallPhase.ACTIVE_UNKNOWN, afterSecond.phase)
    }
}
