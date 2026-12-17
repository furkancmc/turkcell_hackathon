package com.uyanik.app.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.uyanik.app.ml.Alert
import com.uyanik.app.ml.Decision
import com.uyanik.app.ml.LocalAiEngine
import com.uyanik.app.speech.SpeechTts
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Pure transcript guard preventing empty, whitespace-only, or punctuation-only ASR outputs
 * from ever being classified as [Alert.GREEN].
 */
object VoiceInputGuard {
    const val UNRECOGNIZED_SPEECH_MESSAGE = "Sesinizi anlayamadım. Lütfen tekrar deneyin."

    fun isUsableTranscript(raw: String?): Boolean =
        !raw.isNullOrBlank() && raw.any { it.isLetterOrDigit() }
}

/** Explicit result of voice analysis distinguishing failed/empty recognition from classification. */
sealed interface VoiceAnalysisOutcome {
    data class Classified(val alert: Alert, val signals: Set<String>) : VoiceAnalysisOutcome
    data object UnrecognizedSpeech : VoiceAnalysisOutcome
}

/**
 * Pure coordinator enforcing strict mutual exclusion between TTS playback and microphone capture,
 * testable without Android runtime dependencies.
 */
class VoiceSessionCoordinator(
    private val speak: suspend (String) -> Unit,
    private val listen: suspend (shouldStop: () -> Boolean, onPartial: (String) -> Unit) -> String,
    private val classify: suspend (String) -> Set<String>,
) {
    private val audioMutex = Mutex()
    @Volatile
    var isSpeaking: Boolean = false
        private set
    @Volatile
    var isListening: Boolean = false
        private set

    suspend fun speakExclusive(text: String) {
        audioMutex.withLock {
            check(!isListening) { "TTS cannot play while microphone is active" }
            isSpeaking = true
            try {
                speak(text)
            } finally {
                isSpeaking = false
            }
        }
    }

    suspend fun listenExclusive(
        shouldStop: () -> Boolean,
        onPartial: (String) -> Unit,
    ): String = audioMutex.withLock {
        check(!isSpeaking) { "Microphone cannot record while TTS is active" }
        isListening = true
        try {
            listen(shouldStop, onPartial)
        } finally {
            isListening = false
        }
    }

    suspend fun analyze(text: String): VoiceAnalysisOutcome {
        if (!VoiceInputGuard.isUsableTranscript(text)) {
            return VoiceAnalysisOutcome.UnrecognizedSpeech
        }
        val signals = classify(text)
        return VoiceAnalysisOutcome.Classified(Decision.decide(signals), signals)
    }
}

/**
 * Lifecycle-aware ViewModel for [QuestionActivity].
 * Survives configuration changes, runs ASR/classifier off the Main thread via singleton runtimes,
 * and guarantees TTS and microphone recording never overlap.
 */
class QuestionViewModel(application: Application) : AndroidViewModel(application) {

    sealed interface Phase {
        data object Asking : Phase
        data object Listening : Phase
        data object Analyzing : Phase
        data class Done(val alert: Alert, val signals: Set<String>) : Phase
        data class Unrecognized(
            val message: String = VoiceInputGuard.UNRECOGNIZED_SPEECH_MESSAGE,
        ) : Phase
        data class Failed(val message: String) : Phase
    }

    var phase: Phase by mutableStateOf(Phase.Asking)
        private set
    var heard: String by mutableStateOf("")
        private set
    var isPostCall: Boolean by mutableStateOf(false)
        private set
    var activeQuestion: String by mutableStateOf(QuestionActivity.MANUAL_QUESTION)
        private set

    private val tts = SpeechTts(application)
    private val stopListening = AtomicBoolean(false)
    private var flowJob: Job? = null
    private var initializedForSession = false

    private val coordinator = VoiceSessionCoordinator(
        speak = { text -> tts.say(text) },
        listen = { stop, onPartial ->
            LocalAiEngine.shared.runAsr(
                context = getApplication(),
                shouldStop = stop,
                onPartial = onPartial,
            )
        },
        classify = { text ->
            LocalAiEngine.shared.runClassifier(getApplication(), text).first
        },
    )

    fun configure(postCall: Boolean, forceRestart: Boolean = false) {
        if (!initializedForSession || forceRestart || isPostCall != postCall) {
            initializedForSession = true
            isPostCall = postCall
            activeQuestion = if (postCall) QuestionActivity.QUESTION else QuestionActivity.MANUAL_QUESTION
        }
    }

    fun onPermissionDenied() {
        phase = Phase.Failed("Mikrofon izni verilmedi. Ayarlardan izin verebilirsiniz.")
    }

    fun start(relativeNameForTts: () -> String, forceRestart: Boolean = false) {
        if (!forceRestart && flowJob?.isActive == true) return
        val previous = flowJob
        flowJob = viewModelScope.launch {
            if (previous != null && previous.isActive) {
                stopListening.set(true)
                previous.cancelAndJoin()
            }
            stopListening.set(false)
            heard = ""
            try {
                phase = Phase.Asking
                coordinator.speakExclusive(activeQuestion)

                phase = Phase.Listening
                heard = coordinator.listenExclusive(
                    shouldStop = { stopListening.get() },
                    onPartial = { heard = it },
                )

                if (!VoiceInputGuard.isUsableTranscript(heard)) {
                    phase = Phase.Unrecognized()
                    coordinator.speakExclusive(VoiceInputGuard.UNRECOGNIZED_SPEECH_MESSAGE)
                    return@launch
                }

                phase = Phase.Analyzing
                when (val outcome = coordinator.analyze(heard)) {
                    is VoiceAnalysisOutcome.Classified -> {
                        phase = Phase.Done(outcome.alert, outcome.signals)
                        // SEC-H4: relativeNameForTts returns "" when device is locked so TTS never leaks PII
                        coordinator.speakExclusive(spokenText(outcome.alert, outcome.signals, relativeNameForTts()))
                    }
                    VoiceAnalysisOutcome.UnrecognizedSpeech -> {
                        phase = Phase.Unrecognized()
                        coordinator.speakExclusive(VoiceInputGuard.UNRECOGNIZED_SPEECH_MESSAGE)
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                // SEC-L1: never expose raw exception/stack text to elderly users
                phase = Phase.Failed("Sesli inceleme başlatılamadı. Lütfen tekrar deneyin.")
            }
        }
    }

    fun finishListening() {
        stopListening.set(true)
    }

    /**
     * Strictly stops and joins any active microphone session BEFORE speaking the question again,
     * eliminating the TTS -> microphone acoustic feedback loop.
     */
    fun repeatQuestion(relativeNameForTts: () -> String) {
        start(relativeNameForTts = relativeNameForTts, forceRestart = true)
    }

    fun replayAlert(alert: Alert, signals: Set<String>, relativeName: String) {
        viewModelScope.launch {
            coordinator.speakExclusive(spokenText(alert, signals, relativeName))
        }
    }

    fun cancelActiveFlow() {
        stopListening.set(true)
        flowJob?.cancel()
    }

    override fun onCleared() {
        cancelActiveFlow()
        tts.shutdown()
        super.onCleared()
    }
}
