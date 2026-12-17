package com.uyanik.app

import android.Manifest
import android.app.Application
import android.content.Context
import android.telephony.TelephonyManager
import androidx.test.core.app.ApplicationProvider
import com.uyanik.app.call.CallStateReceiver
import com.uyanik.app.ml.ClassifierRuntime
import com.uyanik.app.ml.Decision
import com.uyanik.app.ml.FraudClassifier
import com.uyanik.app.speech.MicRecognizerRuntime
import com.uyanik.app.speech.SpeechListener
import com.uyanik.app.ui.LockScreenGuard
import com.uyanik.app.ui.VoiceAnalysisOutcome
import com.uyanik.app.ui.VoiceSessionCoordinator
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
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RuntimeAndFlowTest {

    @Test
    fun classifierRuntimeInitializesOnceUnderConcurrencyAndDisposesCleanly() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val initCount = AtomicInteger(0)
        val closeCount = AtomicInteger(0)
        val runtime = ClassifierRuntime {
            initCount.incrementAndGet()
            object : FraudClassifier {
                override fun classify(text: String): Pair<Set<String>, Map<String, Float>> =
                    if (text.isBlank()) emptySet<String>() to Decision.SIGNALS.associateWith { 0f }
                    else setOf("para_altin_talebi") to Decision.SIGNALS.associateWith { 0.8f }

                override fun close() {
                    closeCount.incrementAndGet()
                }
            }
        }

        val results = (1..8).map {
            async { runtime.classify(ctx, "para istedi") }
        }.awaitAll()

        assertEquals(1, initCount.get())
        assertTrue(runtime.isInitialized)
        assertTrue(results.all { "para_altin_talebi" in it.first })

        runtime.dispose()
        assertTrue(runtime.isDisposed)
        assertEquals(1, closeCount.get())

        var rejected = false
        try {
            runtime.classify(ctx, "test")
        } catch (_: IllegalStateException) {
            rejected = true
        }
        assertTrue("Post-dispose inference must be rejected", rejected)
    }

    @Test
    fun micRecognizerRuntimeInitializesOnceAndSerializesSessions() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val initCount = AtomicInteger(0)
        val activeSessions = AtomicInteger(0)
        val maxConcurrent = AtomicInteger(0)

        val runtime = MicRecognizerRuntime {
            initCount.incrementAndGet()
            object : SpeechListener, AutoCloseable {
                override suspend fun listen(
                    maxMs: Long,
                    shouldStop: () -> Boolean,
                    onPartial: (String) -> Unit,
                ): String {
                    val cur = activeSessions.incrementAndGet()
                    maxConcurrent.updateAndGet { prev -> maxOf(prev, cur) }
                    delay(20)
                    activeSessions.decrementAndGet()
                    return "ok"
                }

                override fun close() {}
            }
        }

        val r = listOf(
            async { runtime.listen(ctx) },
            async { runtime.listen(ctx) },
        ).awaitAll()

        assertEquals(1, initCount.get())
        assertEquals(1, maxConcurrent.get())
        assertEquals(listOf("ok", "ok"), r)
        runtime.dispose()
    }

    @Test
    fun voiceCoordinatorPreventsTtsAndMicOverlap() = runTest {
        var overlapDetected = false
        lateinit var coord: VoiceSessionCoordinator
        coord = VoiceSessionCoordinator(
            speak = {
                if (coord.isListening) overlapDetected = true
                delay(15)
            },
            listen = { _, _ ->
                if (coord.isSpeaking) overlapDetected = true
                delay(15)
                "savcıyım dedi"
            },
            classify = { setOf("resmi_kimlik_iddiasi") },
        )

        val jobs = listOf(
            async { coord.speakExclusive("soru") },
            async { coord.listenExclusive({ false }, {}) },
            async { coord.speakExclusive("tekrar") },
        )
        jobs.awaitAll()
        assertFalse("TTS and microphone recording must never overlap", overlapDetected)
    }

    @Test
    fun lockScreenGuardScrubsPiiAndBlocksSensitiveActionsWhenLocked() {
        assertEquals("", LockScreenGuard.visibleRelativeName("Oğlum Ahmet", isDeviceLocked = true))
        assertEquals("Oğlum Ahmet", LockScreenGuard.visibleRelativeName(" Oğlum Ahmet ", isDeviceLocked = false))
        assertFalse(LockScreenGuard.canPerformSensitiveAction(isDeviceLocked = true))
        assertTrue(LockScreenGuard.canPerformSensitiveAction(isDeviceLocked = false))
    }

    @Test
    fun callStateReceiverRejectsSpoofedBroadcastMismatchedWithSystemState() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.READ_PHONE_STATE)
        val tm = app.getSystemService(TelephonyManager::class.java)
        Shadows.shadowOf(tm).setCallState(TelephonyManager.CALL_STATE_IDLE)

        // Spoofed OFFHOOK while OS says IDLE -> rejected!
        assertFalse(CallStateReceiver.matchesSystemCallState(app, TelephonyManager.EXTRA_STATE_OFFHOOK))
        // Legitimate IDLE matching OS IDLE -> accepted!
        assertTrue(CallStateReceiver.matchesSystemCallState(app, TelephonyManager.EXTRA_STATE_IDLE))
        // Invalid state string -> rejected!
        assertFalse(CallStateReceiver.matchesSystemCallState(app, "FAKE_STATE"))
    }

    @Test
    fun rapidCancellationDuringListenRecoversCleanlyForNextSession() = runTest {
        val cleanupCount = AtomicInteger(0)
        val startedCount = AtomicInteger(0)
        val coord = VoiceSessionCoordinator(
            speak = { delay(5) },
            listen = { _, _ ->
                startedCount.incrementAndGet()
                try {
                    delay(5_000) // simulate active recording
                    "tamam"
                } finally {
                    cleanupCount.incrementAndGet()
                }
            },
            classify = { setOf("para_altin_talebi") },
        )

        val first = async { coord.listenExclusive({ false }, {}) }
        delay(20)
        first.cancel()
        first.join()
        assertEquals(1, cleanupCount.get())
        assertFalse(coord.isListening)

        // Immediately speak + start a new session after rapid cancel (no overlap or lock leak)
        coord.speakExclusive("tekrar soru")
        val outcome = coord.analyze("para istedi") as VoiceAnalysisOutcome.Classified
        assertEquals(com.uyanik.app.ml.Alert.YELLOW, outcome.alert)
        assertTrue("para_altin_talebi" in outcome.signals)
    }

    @Test
    fun multipleConsecutiveVoiceSessionsCompleteWithoutOverlap() = runTest {
        var overlap = false
        val sessionCount = AtomicInteger(0)
        lateinit var coord: VoiceSessionCoordinator
        coord = VoiceSessionCoordinator(
            speak = {
                if (coord.isListening) overlap = true
                delay(5)
            },
            listen = { _, _ ->
                if (coord.isSpeaking) overlap = true
                delay(5)
                "savcıyım dedi para istedi #${sessionCount.incrementAndGet()}"
            },
            classify = { setOf("resmi_kimlik_iddiasi", "para_altin_talebi") },
        )

        repeat(4) {
            coord.speakExclusive("soru")
            val text = coord.listenExclusive({ false }, {})
            val outcome = coord.analyze(text) as VoiceAnalysisOutcome.Classified
            assertEquals(com.uyanik.app.ml.Alert.RED, outcome.alert)
            coord.speakExclusive("uyarı")
        }
        assertEquals(4, sessionCount.get())
        assertFalse(overlap)
    }
}
