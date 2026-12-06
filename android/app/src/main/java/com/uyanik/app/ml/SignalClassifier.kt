package com.uyanik.app.ml

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import org.json.JSONObject
import kotlin.math.exp

/** ONNX Runtime Mobile ile cok etiketli sinyal siniflandirici. Dosyalar assets/classifier/ altindan. */
class SignalClassifier(context: Context) : AutoCloseable {
    private val env = OrtEnvironment.getEnvironment()
    private val session: OrtSession
    private val tokenizer: WordPieceTokenizer
    private val thresholds: Map<String, Float>

    init {
        val am = context.assets
        val files = am.list("classifier")?.toSet() ?: emptySet()
        val modelAsset = if ("model.onnx" in files) "classifier/model.onnx" else "classifier/model.int8.onnx"
        session = env.createSession(am.open(modelAsset).use { it.readBytes() }, OrtSession.SessionOptions())
        tokenizer = WordPieceTokenizer(
            WordPieceTokenizer.loadVocab(am.open("classifier/vocab.txt").bufferedReader(Charsets.UTF_8).readLines())
        )
        val j = JSONObject(am.open("classifier/esikler.json").bufferedReader().readText())
        thresholds = Decision.SIGNALS.associateWith { j.optDouble(it, 0.5).toFloat() }
    }

    /** @return esigi gecen sinyaller ve olasiliklari */
    fun classify(text: String): Pair<Set<String>, Map<String, Float>> {
        val ids = tokenizer.encode(text)
        val n = ids.size.toLong()
        val shape = longArrayOf(1, n)
        val feeds = HashMap<String, OnnxTensor>()
        fun add(name: String, data: LongArray) { if (name in session.inputNames) feeds[name] = OnnxTensor.createTensor(env, java.nio.LongBuffer.wrap(data), shape) }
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

    override fun close() { session.close() }
}
