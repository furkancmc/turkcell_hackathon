package com.uyanik.app.ml

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import org.json.JSONObject
import kotlin.math.exp

/** Common classifier interface for testability and singleton runtime abstraction. */
interface FraudClassifier : AutoCloseable {
    fun classify(text: String): Pair<Set<String>, Map<String, Float>>
}

/**
 * ONNX Runtime Mobile multi-label signal classifier.
 *
 * Loads the model from a file-backed cache extracted once to `noBackupFilesDir` via
 * [ClassifierRuntime.ensureModelFile], avoiding loading the 118 MB model into a JVM ByteArray.
 */
class SignalClassifier(context: Context) : FraudClassifier {
    private val env = OrtEnvironment.getEnvironment()
    private val session: OrtSession
    private val tokenizer: WordPieceTokenizer
    private val thresholds: Map<String, Float>
    @Volatile
    private var closed = false

    init {
        val am = context.applicationContext.assets
        val modelFile = ClassifierRuntime.ensureModelFile(context)
        val opts = OrtSession.SessionOptions().apply {
            setIntraOpNumThreads(minOf(4, maxOf(1, Runtime.getRuntime().availableProcessors())))
            setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
            // Disable persistent arena/memory-pattern retention so native RSS drops cleanly on close()
            setMemoryPatternOptimization(false)
            setCPUArenaAllocator(false)
        }
        session = opts.use { env.createSession(modelFile.absolutePath, it) }
        tokenizer = WordPieceTokenizer(
            WordPieceTokenizer.loadVocab(am.open("classifier/vocab.txt").bufferedReader(Charsets.UTF_8).readLines())
        )
        val j = JSONObject(am.open("classifier/esikler.json").bufferedReader().readText())
        thresholds = Decision.SIGNALS.associateWith { j.optDouble(it, 0.5).toFloat() }
    }

    /** @return signals passing per-class threshold and full probability map */
    override fun classify(text: String): Pair<Set<String>, Map<String, Float>> {
        check(!closed) { "SignalClassifier is already closed" }
        // Parity with demo/engine.py: empty/blank text (after Cc/Cf stripping) short-circuits to 0.0 / GREEN
        if (WordPieceTokenizer.isEffectivelyBlank(text)) {
            return emptySet<String>() to Decision.SIGNALS.associateWith { 0f }
        }
        val ids = tokenizer.encode(text)
        val n = ids.size.toLong()
        val shape = longArrayOf(1, n)
        val feeds = HashMap<String, OnnxTensor>()
        fun add(name: String, data: LongArray) {
            if (name in session.inputNames) {
                feeds[name] = OnnxTensor.createTensor(env, java.nio.LongBuffer.wrap(data), shape)
            }
        }
        add("input_ids", ids)
        add("attention_mask", LongArray(ids.size) { 1 })
        add("token_type_ids", LongArray(ids.size))
        try {
            session.run(feeds).use { res ->
                @Suppress("UNCHECKED_CAST")
                val logits = (res[0].value as Array<FloatArray>)[0]
                val probs = Decision.SIGNALS.mapIndexed { i, s -> s to (1f / (1f + exp(-logits[i]))) }.toMap()
                return probs.filter { (s, p) -> p >= thresholds.getValue(s) }.keys to probs
            }
        } finally {
            feeds.values.forEach { it.close() }
        }
    }

    override fun close() {
        if (!closed) {
            closed = true
            session.close()
        }
    }
}
