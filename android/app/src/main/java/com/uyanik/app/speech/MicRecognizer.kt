package com.uyanik.app.speech

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import com.k2fsa.sherpa.onnx.EndpointConfig
import com.k2fsa.sherpa.onnx.EndpointRule
import com.k2fsa.sherpa.onnx.FeatureConfig
import com.k2fsa.sherpa.onnx.OnlineModelConfig
import com.k2fsa.sherpa.onnx.OnlineRecognizer
import com.k2fsa.sherpa.onnx.OnlineRecognizerConfig
import com.k2fsa.sherpa.onnx.OnlineTransducerModelConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

/** Abstraction for testable speech capture. */
interface SpeechListener {
    suspend fun listen(
        maxMs: Long = 25_000,
        shouldStop: () -> Boolean = { false },
        onPartial: (String) -> Unit = {},
    ): String
}

/**
 * Mikrofon -> sherpa-onnx akisli seda (Turkce ASR), tamamen cihaz icinde.
 * SES KAYDEDILMEZ: PCM tamponlari yalnizca bellekte tanima icin kullanilir, diske yazilmaz.
 * Model dosyalari assets/seda/ (seda-v0.2, CC-BY-SA-4.0; android/fetch_assets.py indirir).
 */
class MicRecognizer(context: Context) : SpeechListener, AutoCloseable {
    private val sampleRate = 16000
    private val recognizer: OnlineRecognizer = OnlineRecognizer(
        assetManager = context.applicationContext.assets,
        config = OnlineRecognizerConfig(
            featConfig = FeatureConfig(sampleRate = sampleRate, featureDim = 80),
            modelConfig = OnlineModelConfig(
                transducer = OnlineTransducerModelConfig(
                    encoder = "seda/encoder.int8.onnx", decoder = "seda/decoder.onnx", joiner = "seda/joiner.int8.onnx",
                ),
                tokens = "seda/tokens.txt", numThreads = 2, provider = "cpu",
            ),
            // Yaslilar yavas / duraksayarak konusur: sessizlik esigi varsayilandan uzun.
            endpointConfig = EndpointConfig(
                rule1 = EndpointRule(false, 3.0f, 0.0f),
                rule2 = EndpointRule(true, 2.0f, 0.0f),
                rule3 = EndpointRule(false, 0.0f, 25.0f),
            ),
            enableEndpoint = true,
            decodingMethod = "greedy_search",
        ),
    )

    @Volatile
    private var closed = false

    /** Konusma bitene (sessizlik/uc nokta), [shouldStop] true olana ya da [maxMs] dolana kadar dinler. */
    @SuppressLint("MissingPermission") // RECORD_AUDIO cagirandan once istenir
    override suspend fun listen(
        maxMs: Long,
        shouldStop: () -> Boolean,
        onPartial: (String) -> Unit,
    ): String = withContext(Dispatchers.Default) {
        check(!closed) { "MicRecognizer is closed" }
        val minBuf = AudioRecord.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        require(minBuf > 0) { "AudioRecord buffer size unavailable" }
        val rec = AudioRecord(
            MediaRecorder.AudioSource.MIC, sampleRate, AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT, maxOf(minBuf, sampleRate / 2 * 2),
        )
        if (rec.state != AudioRecord.STATE_INITIALIZED) {
            rec.release()
            throw IllegalStateException("AudioRecord failed to initialize")
        }
        val stream = recognizer.createStream()
        val chunk = ShortArray(sampleRate / 10) // 100 ms
        var text = ""
        val t0 = System.currentTimeMillis()
        var started = false
        try {
            rec.startRecording()
            started = true
            while (coroutineContext.isActive && !shouldStop() && System.currentTimeMillis() - t0 < maxMs) {
                val n = rec.read(chunk, 0, chunk.size)
                if (n <= 0) continue
                stream.acceptWaveform(FloatArray(n) { chunk[it] / 32768f }, sampleRate)
                while (recognizer.isReady(stream)) recognizer.decode(stream)
                val cur = recognizer.getResult(stream).text.trim()
                if (cur != text) {
                    text = cur
                    withContext(Dispatchers.Main.immediate) { onPartial(text) }
                }
                if (recognizer.isEndpoint(stream)) {
                    if (text.isNotBlank()) break else recognizer.reset(stream)
                }
            }
            if (coroutineContext.isActive) {
                // Kuyruk sessizligi: 1.28 sn'lik parcalarda son kelimenin dusmemesi icin
                stream.acceptWaveform(FloatArray((sampleRate * 1.5).toInt()), sampleRate)
                stream.inputFinished()
                while (recognizer.isReady(stream)) recognizer.decode(stream)
                text = recognizer.getResult(stream).text.trim().ifEmpty { text }
            }
        } finally {
            if (started) {
                runCatching { rec.stop() }
            }
            runCatching { rec.release() }
            runCatching { stream.release() }
        }
        text
    }

    /**
     * Bellekteki 16 kHz mono ornekleri (-1..1) cozer; mikrofon kullanmaz.
     * Cihaz ici performans olcumu (debug BenchmarkActivity) icin: listen() ile ayni recognizer ve kuyruk sessizligi.
     */
    fun transcribeSamples(samples: FloatArray): String {
        check(!closed) { "MicRecognizer is closed" }
        val stream = recognizer.createStream()
        try {
            val parca = sampleRate / 10
            var i = 0
            while (i < samples.size) {
                val son = minOf(samples.size, i + parca)
                stream.acceptWaveform(samples.copyOfRange(i, son), sampleRate)
                while (recognizer.isReady(stream)) recognizer.decode(stream)
                i = son
            }
            stream.acceptWaveform(FloatArray((sampleRate * 1.5).toInt()), sampleRate)
            stream.inputFinished()
            while (recognizer.isReady(stream)) recognizer.decode(stream)
            return recognizer.getResult(stream).text.trim()
        } finally {
            stream.release()
        }
    }

    override fun close() {
        if (!closed) {
            closed = true
            recognizer.release()
        }
    }
}

/**
 * Singleton, off-Main-Thread runtime for [MicRecognizer].
 *
 * - Initializes the heavy `seda-v0.2` OnlineRecognizer on [Dispatchers.IO] under a [Mutex].
 * - Serializes microphone capture via [sessionMutex] so two concurrent recording sessions
 *   can never overlap.
 */
class MicRecognizerRuntime(
    private val factory: (Context) -> SpeechListener = { ctx -> MicRecognizer(ctx.applicationContext) },
) {
    private val initMutex = Mutex()
    private val sessionMutex = Mutex()
    @Volatile
    private var instance: SpeechListener? = null
    @Volatile
    private var disposed = false

    val isInitialized: Boolean
        get() = instance != null

    suspend fun listen(
        context: Context,
        maxMs: Long = 25_000,
        shouldStop: () -> Boolean = { false },
        onPartial: (String) -> Unit = {},
    ): String = sessionMutex.withLock {
        val listener = getOrInit(context)
        listener.listen(maxMs = maxMs, shouldStop = shouldStop, onPartial = onPartial)
    }

    private suspend fun getOrInit(context: Context): SpeechListener = withContext(Dispatchers.IO) {
        initMutex.withLock {
            check(!disposed) { "MicRecognizerRuntime has been disposed" }
            instance ?: factory(context.applicationContext).also { instance = it }
        }
    }

    suspend fun dispose() {
        sessionMutex.withLock {
            initMutex.withLock {
                disposed = true
                val cur = instance
                instance = null
                (cur as? AutoCloseable)?.close()
            }
        }
    }

    companion object {
        val shared = MicRecognizerRuntime()
    }
}
