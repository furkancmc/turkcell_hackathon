package com.uyanik.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.uyanik.app.ml.ActiveModel
import com.uyanik.app.ml.Decision
import com.uyanik.app.ml.FraudClassifier
import com.uyanik.app.ml.LocalAiEngine
import com.uyanik.app.speech.SpeechListener
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ModelSlotTest {

    @Test
    fun lruCapacityOneEnforcesMutualExclusivityBetweenAsrAndClassifier() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val asrLive = AtomicBoolean(false)
        val clfLive = AtomicBoolean(false)
        var bothResidentDetected = false
        val asrCloseCount = AtomicInteger(0)
        val clfCloseCount = AtomicInteger(0)

        val engine = LocalAiEngine(
            asrFactory = {
                if (clfLive.get()) bothResidentDetected = true
                asrLive.set(true)
                object : SpeechListener, AutoCloseable {
                    override suspend fun listen(
                        maxMs: Long,
                        shouldStop: () -> Boolean,
                        onPartial: (String) -> Unit,
                    ): String = "savcıyım dedi para istedi"

                    override fun close() {
                        asrLive.set(false)
                        asrCloseCount.incrementAndGet()
                    }
                }
            },
            classifierFactory = {
                if (asrLive.get()) bothResidentDetected = true
                clfLive.set(true)
                object : FraudClassifier {
                    override fun classify(text: String): Pair<Set<String>, Map<String, Float>> =
                        setOf("resmi_kimlik_iddiasi", "para_altin_talebi") to Decision.SIGNALS.associateWith { 0.9f }

                    override fun close() {
                        clfLive.set(false)
                        clfCloseCount.incrementAndGet()
                    }
                }
            },
        )

        // 5 consecutive ASR -> Classifier switches
        repeat(5) {
            val heard = engine.runAsr(ctx)
            assertEquals(ActiveModel.ASR, engine.activeModel)
            assertTrue(asrLive.get())
            assertFalse(clfLive.get())

            val (sigs, _) = engine.runClassifier(ctx, heard)
            assertEquals(ActiveModel.CLASSIFIER, engine.activeModel)
            assertTrue(clfLive.get())
            assertFalse(asrLive.get())
            assertTrue("resmi_kimlik_iddiasi" in sigs)
        }

        assertFalse("ASR and Classifier must NEVER be simultaneously resident", bothResidentDetected)
        assertEquals(5, asrCloseCount.get())
        assertEquals(4, clfCloseCount.get())

        // Background trimMemory / releaseIdle evicts active model cleanly
        engine.releaseIdle()
        assertEquals(ActiveModel.NONE, engine.activeModel)
        assertFalse(asrLive.get())
        assertFalse(clfLive.get())
        assertEquals(5, clfCloseCount.get())
    }

    @Test
    fun concurrentRequestsSerializeWithoutClosingInFlightSession() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val inFlight = AtomicInteger(0)
        var overlapDetected = false

        val engine = LocalAiEngine(
            asrFactory = {
                object : SpeechListener, AutoCloseable {
                    override suspend fun listen(
                        maxMs: Long,
                        shouldStop: () -> Boolean,
                        onPartial: (String) -> Unit,
                    ): String {
                        if (inFlight.incrementAndGet() > 1) overlapDetected = true
                        delay(20)
                        inFlight.decrementAndGet()
                        return "bankadan aradılar"
                    }

                    override fun close() {
                        if (inFlight.get() > 0) overlapDetected = true
                    }
                }
            },
            classifierFactory = {
                object : FraudClassifier {
                    override fun classify(text: String): Pair<Set<String>, Map<String, Float>> {
                        if (inFlight.incrementAndGet() > 1) overlapDetected = true
                        inFlight.decrementAndGet()
                        return setOf("resmi_kimlik_iddiasi") to Decision.SIGNALS.associateWith { 0.8f }
                    }

                    override fun close() {
                        if (inFlight.get() > 0) overlapDetected = true
                    }
                }
            },
        )

        val jobs = listOf(
            async { engine.runAsr(ctx) },
            async { engine.runClassifier(ctx, "bankadan aradılar") },
            async { engine.runAsr(ctx) },
            async { engine.runClassifier(ctx, "şifre istedi") },
        )
        jobs.awaitAll()
        assertFalse("No session may overlap or be closed while in-flight", overlapDetected)
        engine.dispose()
        assertTrue(engine.isDisposed)
    }

    @Test
    fun closeFailureAndInitFailureLeaveSlotRecoverable() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        var failClfInit = true

        val engine = LocalAiEngine(
            asrFactory = {
                object : SpeechListener, AutoCloseable {
                    override suspend fun listen(
                        maxMs: Long,
                        shouldStop: () -> Boolean,
                        onPartial: (String) -> Unit,
                    ): String = "test"

                    override fun close() {
                        throw RuntimeException("Simulated native close error")
                    }
                }
            },
            classifierFactory = {
                if (failClfInit) {
                    failClfInit = false
                    throw IllegalStateException("Simulated init failure")
                }
                object : FraudClassifier {
                    override fun classify(text: String): Pair<Set<String>, Map<String, Float>> =
                        emptySet<String>() to Decision.SIGNALS.associateWith { 0f }

                    override fun close() {}
                }
            },
        )

        engine.runAsr(ctx)
        assertEquals(ActiveModel.ASR, engine.activeModel)

        // Switching to Classifier: ASR close throws (caught), Classifier init throws (propagated, slot=NONE)
        var initFailed = false
        try {
            engine.runClassifier(ctx, "para istedi")
        } catch (_: IllegalStateException) {
            initFailed = true
        }
        assertTrue(initFailed)
        assertEquals(ActiveModel.NONE, engine.activeModel)

        // Retry succeeds cleanly
        val (sigs, _) = engine.runClassifier(ctx, "normal arama")
        assertTrue(sigs.isEmpty())
        assertEquals(ActiveModel.CLASSIFIER, engine.activeModel)
        engine.releaseIdle()
    }

    @Test
    fun blankTextShortCircuitsWithoutEvictingAsr() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val clfInitCount = AtomicInteger(0)

        val engine = LocalAiEngine(
            asrFactory = {
                object : SpeechListener, AutoCloseable {
                    override suspend fun listen(
                        maxMs: Long,
                        shouldStop: () -> Boolean,
                        onPartial: (String) -> Unit,
                    ): String = ""

                    override fun close() {}
                }
            },
            classifierFactory = {
                clfInitCount.incrementAndGet()
                object : FraudClassifier {
                    override fun classify(text: String) = emptySet<String>() to Decision.SIGNALS.associateWith { 0f }
                    override fun close() {}
                }
            },
        )

        engine.runAsr(ctx)
        val (sigs, _) = engine.runClassifier(ctx, "   \u200b  ")
        assertTrue(sigs.isEmpty())
        assertEquals(0, clfInitCount.get())
        assertEquals(ActiveModel.ASR, engine.activeModel)
        engine.releaseIdle()
    }

    @Test
    fun trimMemoryDuringActiveInferenceDefersEvictionUntilCompletion() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val closedDuringInference = AtomicBoolean(false)
        val inInference = AtomicBoolean(false)
        val asrCloseCount = AtomicInteger(0)

        val engine = LocalAiEngine(
            asrFactory = {
                object : SpeechListener, AutoCloseable {
                    override suspend fun listen(
                        maxMs: Long,
                        shouldStop: () -> Boolean,
                        onPartial: (String) -> Unit,
                    ): String {
                        inInference.set(true)
                        delay(50)
                        inInference.set(false)
                        return "savcıyım dedi"
                    }

                    override fun close() {
                        if (inInference.get()) closedDuringInference.set(true)
                        asrCloseCount.incrementAndGet()
                    }
                }
            },
            classifierFactory = {
                object : FraudClassifier {
                    override fun classify(text: String) = emptySet<String>() to Decision.SIGNALS.associateWith { 0f }
                    override fun close() {}
                }
            },
        )

        val job = async { engine.runAsr(ctx) }
        delay(15) // now actively inside listen()
        engine.releaseIdleAsync() // tryLock() fails -> latches pendingTrim = true
        val text = job.await()

        assertEquals("savcıyım dedi", text)
        assertFalse("onTrimMemory must NEVER close a model during active inference", closedDuringInference.get())
        assertEquals("Deferred trim must execute immediately after inference finishes", ActiveModel.NONE, engine.activeModel)
        assertEquals(1, asrCloseCount.get())
    }

    @Test
    fun cancellationDuringAsrCleansUpAndAllowsClassifierSwitch() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val asrClosed = AtomicBoolean(false)
        val asrStarted = kotlinx.coroutines.CompletableDeferred<Unit>()

        val engine = LocalAiEngine(
            asrFactory = {
                object : SpeechListener, AutoCloseable {
                    override suspend fun listen(
                        maxMs: Long,
                        shouldStop: () -> Boolean,
                        onPartial: (String) -> Unit,
                    ): String {
                        asrStarted.complete(Unit)
                        delay(5_000)
                        return "never"
                    }

                    override fun close() {
                        asrClosed.set(true)
                    }
                }
            },
            classifierFactory = {
                object : FraudClassifier {
                    override fun classify(text: String) =
                        setOf("para_altin_talebi") to Decision.SIGNALS.associateWith { 0.9f }

                    override fun close() {}
                }
            },
        )

        val job = async { engine.runAsr(ctx) }
        asrStarted.await()
        job.cancel()
        job.join()

        // Subsequent classifier request cleanly evicts ASR and succeeds
        val (sigs, _) = engine.runClassifier(ctx, "para istedi")
        assertTrue(asrClosed.get())
        assertEquals(ActiveModel.CLASSIFIER, engine.activeModel)
        assertTrue("para_altin_talebi" in sigs)
        engine.releaseIdle()
    }
}
