package com.uyanik.app.ml

import android.content.Context
import android.util.Log
import com.uyanik.app.speech.MicRecognizer
import com.uyanik.app.speech.SpeechListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Identifies which heavy native ML runtime currently occupies the single LRU=1 [ModelSlot]. */
enum class ActiveModel {
    NONE,
    ASR,
    CLASSIFIER,
}

/**
 * Shared offline-first Local AI Engine for both Protect and future Assistant areas.
 *
 * Enforces an **LRU capacity = 1** [ModelSlot] between `seda-v0.2` ASR (`MicRecognizer`) and
 * `clf4` ONNX (`SignalClassifier`) so both large native runtimes are **never** simultaneously
 * resident in memory.
 *
 * Thread-safety & lifecycle guarantees:
 * - All transitions (`runAsr`, `runAsrSamples`, `runClassifier`, `releaseIdle`, `dispose`)
 *   serialize on [slotMutex], so a native session is **never** closed while inference or recording is active.
 * - Deferred trim (`pendingTrim`): if `releaseIdleAsync()` (from `onTrimMemory` / `onLowMemory`)
 *   fires while inference is active and `tryLock()` returns `false`, `pendingTrim = true` is latched
 *   and immediately executed inside `slotMutex` upon completion — never interrupting active inference
 *   and never silently dropping a trim request.
 * - Native `close()` exceptions are caught (`runCatching`) and references cleared before closing.
 * - Initialization failures leave the slot cleanly at [ActiveModel.NONE] for safe retry.
 * - Transition logs contain zero PII (no transcripts, no phone numbers).
 */
class LocalAiEngine(
    private val asrFactory: (Context) -> SpeechListener = { ctx -> MicRecognizer(ctx.applicationContext) },
    private val classifierFactory: (Context) -> FraudClassifier = { ctx -> SignalClassifier(ctx.applicationContext) },
) {
    private val slotMutex = Mutex()
    private val bgScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var asrInstance: SpeechListener? = null

    @Volatile
    private var classifierInstance: FraudClassifier? = null

    @Volatile
    private var pendingTrim: Boolean = false

    @Volatile
    var activeModel: ActiveModel = ActiveModel.NONE
        private set

    @Volatile
    var isDisposed: Boolean = false
        private set

    /**
     * Acquires the single [ModelSlot] for microphone ASR:
     * 1. Releases any resident classifier session first.
     * 2. Initializes `seda-v0.2` ASR on [Dispatchers.IO] if not already resident.
     * 3. Runs microphone streaming recognition.
     * 4. Honors any deferred `pendingTrim` immediately after completion.
     */
    suspend fun runAsr(
        context: Context,
        maxMs: Long = 25_000,
        shouldStop: () -> Boolean = { false },
        onPartial: (String) -> Unit = {},
    ): String = slotMutex.withLock {
        check(!isDisposed) { "LocalAiEngine has been disposed" }
        try {
            evictClassifierLocked()
            val asr = getOrInitAsrLocked(context)
            asr.listen(maxMs = maxMs, shouldStop = shouldStop, onPartial = onPartial)
        } finally {
            applyDeferredTrimLocked()
        }
    }

    /**
     * Deterministic offline audio-buffer ASR path using the exact same [ModelSlot] LRU=1 lifecycle.
     * Used by debug/integration verification with recorded 16 kHz mono PCM samples.
     */
    suspend fun runAsrSamples(context: Context, samples: FloatArray): String = slotMutex.withLock {
        check(!isDisposed) { "LocalAiEngine has been disposed" }
        try {
            evictClassifierLocked()
            val asr = getOrInitAsrLocked(context)
            withContext(Dispatchers.Default) {
                val mic = asr as? MicRecognizer
                    ?: throw IllegalStateException("ASR listener does not support sample buffer transcription")
                mic.transcribeSamples(samples)
            }
        } finally {
            applyDeferredTrimLocked()
        }
    }

    /**
     * Acquires the single [ModelSlot] for fraud classification:
     * 1. Short-circuits empty/blank text without evicting or loading native sessions.
     * 2. Releases any resident ASR session first.
     * 3. Initializes `clf4` ONNX on [Dispatchers.Default] if not already resident.
     * 4. Runs classification on [Dispatchers.Default].
     * 5. Honors any deferred `pendingTrim` immediately after completion.
     */
    suspend fun runClassifier(
        context: Context,
        text: String,
    ): Pair<Set<String>, Map<String, Float>> {
        if (WordPieceTokenizer.isEffectivelyBlank(text)) {
            return emptySet<String>() to Decision.SIGNALS.associateWith { 0f }
        }
        return withContext(Dispatchers.Default) {
            slotMutex.withLock {
                check(!isDisposed) { "LocalAiEngine has been disposed" }
                try {
                    evictAsrLocked()
                    val clf = classifierInstance ?: run {
                        logTransition("load_classifier")
                        classifierFactory(context.applicationContext).also {
                            classifierInstance = it
                            activeModel = ActiveModel.CLASSIFIER
                        }
                    }
                    clf.classify(text)
                } finally {
                    applyDeferredTrimLocked()
                }
            }
        }
    }

    /**
     * Evicts whichever native runtime is currently resident once idle.
     * Never interrupts an in-flight inference or recording.
     */
    suspend fun releaseIdle() {
        withContext(NonCancellable + Dispatchers.IO) {
            slotMutex.withLock {
                pendingTrim = false
                evictAsrLocked()
                evictClassifierLocked()
                activeModel = ActiveModel.NONE
                logTransition("trim_idle_complete")
            }
        }
    }

    /**
     * Non-blocking eviction trigger for `Application.onTrimMemory()` / `onLowMemory()`.
     * - Sets `pendingTrim = true` BEFORE attempting `tryLock()`.
     * - If idle (`tryLock()` succeeds), evicts immediately on [Dispatchers.IO].
     * - If busy (`tryLock()` fails), never blocks Main thread and never interrupts inference;
     *   the active `runAsr` / `runClassifier` executes the deferred trim in its `finally` block.
     */
    fun releaseIdleAsync() {
        pendingTrim = true
        bgScope.launch {
            if (slotMutex.tryLock()) {
                try {
                    if (pendingTrim) {
                        pendingTrim = false
                        evictAsrLocked()
                        evictClassifierLocked()
                        activeModel = ActiveModel.NONE
                        logTransition("trim_async_immediate")
                    }
                } finally {
                    slotMutex.unlock()
                }
            } else {
                logTransition("trim_deferred_while_busy")
            }
        }
    }

    /** Deterministically releases all native resources and marks this engine disposed. */
    suspend fun dispose() {
        withContext(NonCancellable + Dispatchers.IO) {
            slotMutex.withLock {
                isDisposed = true
                pendingTrim = false
                evictAsrLocked()
                evictClassifierLocked()
                activeModel = ActiveModel.NONE
                logTransition("disposed")
            }
        }
    }

    private suspend fun getOrInitAsrLocked(context: Context): SpeechListener =
        asrInstance ?: withContext(Dispatchers.IO) {
            logTransition("load_asr")
            asrFactory(context.applicationContext)
        }.also {
            asrInstance = it
            activeModel = ActiveModel.ASR
        }

    private fun applyDeferredTrimLocked() {
        if (pendingTrim) {
            pendingTrim = false
            evictAsrLocked()
            evictClassifierLocked()
            activeModel = ActiveModel.NONE
            logTransition("trim_deferred_executed")
        }
    }

    private fun evictAsrLocked() {
        val current = asrInstance ?: return
        asrInstance = null
        if (activeModel == ActiveModel.ASR) activeModel = ActiveModel.NONE
        logTransition("evict_asr")
        runCatching { (current as? AutoCloseable)?.close() }
    }

    private fun evictClassifierLocked() {
        val current = classifierInstance ?: return
        classifierInstance = null
        if (activeModel == ActiveModel.CLASSIFIER) activeModel = ActiveModel.NONE
        logTransition("evict_classifier")
        runCatching { current.close() }
    }

    private fun logTransition(event: String) {
        runCatching { Log.i(TAG, "transition=$event active=$activeModel") }
    }

    companion object {
        private const val TAG = "LocalAiEngine"
        val shared = LocalAiEngine()
    }
}
