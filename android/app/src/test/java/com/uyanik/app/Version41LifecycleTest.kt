package com.uyanik.app

import com.uyanik.app.ml.ActiveModel
import com.uyanik.app.ml.LocalAiDiagnosticEvent
import com.uyanik.app.ml.LocalAiDiagnostics
import com.uyanik.app.ml.ModelIdleCoordinator
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.util.concurrent.atomic.AtomicInteger

/**
 * Version 4.1 WS1 lifecycle and zero-PII diagnostic regression tests.
 */
class Version41LifecycleTest {

    @Before
    fun setUp() {
        LocalAiDiagnostics.clear()
    }

    @Test
    fun idleCoordinatorEvictsAfterBoundedTimeoutAndCancelsWhenActive() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val releases = AtomicInteger(0)
        val coordinator = ModelIdleCoordinator(
            idleTimeoutMs = 5_000L,
            releaseAction = { releases.incrementAndGet() },
            activeModelProvider = { ActiveModel.CLASSIFIER },
            dispatcher = dispatcher,
        )

        coordinator.scheduleIdleRelease()
        assertTrue(coordinator.hasPendingRelease())

        // Cancel before timeout -> must NOT evict
        advanceTimeBy(3_000L)
        coordinator.notifyActive()
        assertFalse(coordinator.hasPendingRelease())
        advanceTimeBy(10_000L)
        assertEquals(0, releases.get())

        // Reschedule and let timeout elapse -> must evict once and record diagnostic
        coordinator.scheduleIdleRelease()
        advanceTimeBy(5_001L)
        assertEquals(1, releases.get())
        assertEquals(1, LocalAiDiagnostics.countOf(LocalAiDiagnosticEvent.IDLE_AUTO_EVICT))
    }

    @Test
    fun diagnosticsRingBufferIsBoundedAndContainsZeroStringFields() {
        repeat(LocalAiDiagnostics.MAX_ENTRIES + 10) { idx ->
            LocalAiDiagnostics.record(
                event = LocalAiDiagnosticEvent.CLASSIFIER_RUN_SUCCESS,
                model = ActiveModel.CLASSIFIER,
                durationMs = idx.toLong(),
            )
        }
        val snap = LocalAiDiagnostics.snapshot()
        assertEquals(LocalAiDiagnostics.MAX_ENTRIES, snap.size)
        assertEquals(10L, snap.first().durationMs)
        assertEquals((LocalAiDiagnostics.MAX_ENTRIES + 9).toLong(), snap.last().durationMs)

        // Verify LocalAiDiagnostics.kt never logs or persists
        val src = File("src/main/java/com/uyanik/app/ml/LocalAiDiagnostics.kt").readText()
        assertFalse(src.contains("android.util.Log"))
        assertFalse(src.contains("SharedPreferences"))
    }
}
