package com.uyanik.app

import com.uyanik.app.ml.Alert
import com.uyanik.app.ui.VoiceAnalysisOutcome
import com.uyanik.app.ui.VoiceInputGuard
import com.uyanik.app.ui.VoiceSessionCoordinator
import com.uyanik.app.ui.spokenText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

/**
 * Increment 3 regression suite:
 * - False-GREEN prevention for empty, whitespace-only, punctuation-only, failed, or cancelled ASR
 * - Retry recovery after failed/unrecognized recognition
 * - Valid non-empty speech classification preservation (GREEN / YELLOW / RED)
 * - TTS / microphone mutual exclusion and accessible Turkish status copy
 */
class VoiceUxAndAccessibilityTest {

    @Test
    fun emptyWhitespaceAndPunctuationOutputsNeverProduceGreenOrInvokeClassifier() = runTest {
        val classifyCalls = AtomicInteger(0)
        val coord = VoiceSessionCoordinator(
            speak = {},
            listen = { _, _ -> "" },
            classify = {
                classifyCalls.incrementAndGet()
                emptySet()
            },
        )

        val unusableInputs = listOf("", " ", "   \t\n  ", "...", "?!,.", "   ---   ")
        for (input in unusableInputs) {
            assertFalse("Input '$input' must not be usable", VoiceInputGuard.isUsableTranscript(input))
            val outcome = coord.analyze(input)
            assertEquals(
                "Unusable input '$input' must yield UnrecognizedSpeech, NEVER Alert.GREEN",
                VoiceAnalysisOutcome.UnrecognizedSpeech,
                outcome,
            )
        }
        assertEquals("Classifier must never be called for empty/unusable ASR output", 0, classifyCalls.get())
    }

    @Test
    fun unrecognizedSpeechMessageMatchesRequiredTurkishCopy() {
        assertEquals(
            "Sesinizi anlayamadım. Lütfen tekrar deneyin.",
            VoiceInputGuard.UNRECOGNIZED_SPEECH_MESSAGE,
        )
    }

    @Test
    fun asrFailureAndCancellationDoNotProduceGreenAndAllowCleanRetry() = runTest {
        val attempt = AtomicInteger(0)
        val coord = VoiceSessionCoordinator(
            speak = {},
            listen = { _, _ ->
                when (attempt.incrementAndGet()) {
                    1 -> "" // empty ASR output
                    2 -> throw IllegalStateException("Simulated AudioRecord error")
                    3 -> {
                        delay(5_000) // will be cancelled
                        "unreachable"
                    }
                    else -> "kendini savcı olarak tanıttı para istedi"
                }
            },
            classify = { text ->
                if (text.contains("savcı") && text.contains("para")) {
                    setOf("resmi_kimlik_iddiasi", "para_altin_talebi")
                } else {
                    emptySet()
                }
            },
        )

        // Attempt 1: Empty ASR -> UnrecognizedSpeech (NOT GREEN)
        val heard1 = coord.listenExclusive({ false }, {})
        assertEquals(VoiceAnalysisOutcome.UnrecognizedSpeech, coord.analyze(heard1))

        // Attempt 2: ASR exception -> throws (NOT GREEN) and releases mic lock
        var caughtFailure = false
        try {
            coord.listenExclusive({ false }, {})
        } catch (_: IllegalStateException) {
            caughtFailure = true
        }
        assertTrue(caughtFailure)
        assertFalse(coord.isListening)

        // Attempt 3: ASR cancellation -> propagates cleanly (NOT GREEN) and releases mic lock
        val job = async { coord.listenExclusive({ false }, {}) }
        delay(20)
        job.cancel()
        var caughtCancel = false
        try {
            job.await()
        } catch (_: CancellationException) {
            caughtCancel = true
        }
        assertTrue(caughtCancel)
        assertFalse(coord.isListening)

        // Attempt 4: Retry with valid Turkish speech -> RED classification succeeds
        val heard4 = coord.listenExclusive({ false }, {})
        val outcome4 = coord.analyze(heard4)
        assertTrue(outcome4 is VoiceAnalysisOutcome.Classified)
        outcome4 as VoiceAnalysisOutcome.Classified
        assertEquals(Alert.RED, outcome4.alert)
        assertEquals(setOf("resmi_kimlik_iddiasi", "para_altin_talebi"), outcome4.signals)
    }

    @Test
    fun validNonEmptySpeechPreservesGreenYellowRedClassification() = runTest {
        val coord = VoiceSessionCoordinator(
            speak = {},
            listen = { _, _ -> "" },
            classify = { text ->
                when {
                    text.contains("polis") && text.contains("altın") -> setOf("resmi_kimlik_iddiasi", "para_altin_talebi")
                    text.contains("şifre") -> setOf("sifre_bilgi_talebi")
                    else -> emptySet()
                }
            },
        )

        val green = coord.analyze("kızım akşam yemeğe gelecekmiş") as VoiceAnalysisOutcome.Classified
        assertEquals(Alert.GREEN, green.alert)
        assertTrue(green.signals.isEmpty())

        val yellow = coord.analyze("benden banka şifre istedi") as VoiceAnalysisOutcome.Classified
        assertEquals(Alert.YELLOW, yellow.alert)

        val red = coord.analyze("polis aradı altın istedi") as VoiceAnalysisOutcome.Classified
        assertEquals(Alert.RED, red.alert)
    }

    @Test
    fun spokenTextNeverImpliesAbsoluteSafetyAndRemainsInTurkish() {
        val greenText = spokenText(Alert.GREEN, emptySet())
        assertTrue(greenText.contains("dikkat edin"))
        assertFalse("GREEN must never claim 100% absolute safety", greenText.contains("tamamen güvenli"))

        val yellowText = spokenText(Alert.YELLOW, setOf("para_altin_talebi"))
        assertTrue(yellowText.contains("Dikkatli olun"))

        val redWithRelative = spokenText(Alert.RED, setOf("resmi_kimlik_iddiasi", "para_altin_talebi"), "Oğlum Ahmet")
        assertTrue(redWithRelative.contains("Dikkat!"))
        assertTrue(redWithRelative.contains("Oğlum Ahmet"))

        val redLockedNoPii = spokenText(Alert.RED, setOf("resmi_kimlik_iddiasi", "para_altin_talebi"), "")
        assertFalse(redLockedNoPii.contains("Oğlum Ahmet"))
        assertTrue(redLockedNoPii.contains("Bir yakınınızı arayın"))
    }
}
