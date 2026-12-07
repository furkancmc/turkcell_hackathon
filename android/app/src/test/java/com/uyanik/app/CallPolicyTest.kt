package com.uyanik.app

import com.uyanik.app.call.CallPolicy
import com.uyanik.app.notify.TrustedContact
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CallPolicyTest {
    @Test fun shortUnknownCallDoesNotTrigger() {
        assertFalse(CallPolicy.shouldTriggerPostCall(elapsedSeconds = 12, minSeconds = 45, numberHash = "abc", safeHashes = emptySet()))
        assertFalse(CallPolicy.shouldTriggerPostCall(elapsedSeconds = 44, minSeconds = 45, numberHash = "abc", safeHashes = emptySet()))
    }

    @Test fun longUnknownCallTriggersWhenNotWhitelisted() {
        assertTrue(CallPolicy.shouldTriggerPostCall(elapsedSeconds = 45, minSeconds = 45, numberHash = "abc", safeHashes = emptySet()))
        assertTrue(CallPolicy.shouldTriggerPostCall(elapsedSeconds = 120, minSeconds = 45, numberHash = null, safeHashes = setOf("abc")))
    }

    @Test fun whitelistedSafeHashNeverTriggersAgain() {
        assertFalse(CallPolicy.shouldTriggerPostCall(elapsedSeconds = 180, minSeconds = 45, numberHash = "abc", safeHashes = setOf("abc")))
    }

    @Test fun ongoingCallGuardThresholds() {
        assertFalse(CallPolicy.shouldWarnOngoing(239))
        assertTrue(CallPolicy.shouldWarnOngoing(240))
        assertFalse(CallPolicy.shouldNotifyFamilyOngoing(359))
        assertTrue(CallPolicy.shouldNotifyFamilyOngoing(360))
    }

    @Test fun saltedHashIsDeterministicAndSaltDependent() {
        val h1 = CallPolicy.hashWithSalt("salt-a", "05320001122")
        val h2 = CallPolicy.hashWithSalt("salt-a", " 05320001122 ")
        val h3 = CallPolicy.hashWithSalt("salt-b", "05320001122")
        assertEquals(16, h1.length)
        assertEquals(h1, h2)
        assertNotEquals(h1, h3)
    }

    @Test fun trustedContactConfiguration() {
        assertFalse(TrustedContact("", "").isConfigured)
        assertFalse(TrustedContact("Ahmet", "  ").isConfigured)
        assertTrue(TrustedContact("Oğlum Ahmet", "05320001122").isConfigured)
    }
}
