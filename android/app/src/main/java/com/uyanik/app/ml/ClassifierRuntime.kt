package com.uyanik.app.ml

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Lifecycle-safe, singleton runtime for [SignalClassifier].
 *
 * - Extracts the ONNX model asset ONCE into `noBackupFilesDir/ml_cache/classifier/` using an atomic
 *   `.tmp` -> rename sequence so ONNX Runtime loads directly from disk (zero 118 MB JVM ByteArray copy).
 * - Prevents duplicate concurrent initialization and serializes session disposal against inference
 *   via a coroutine [Mutex].
 * - Executes all model loading and inference on [Dispatchers.Default] / [Dispatchers.IO].
 */
class ClassifierRuntime(
    private val factory: (Context) -> FraudClassifier = { ctx -> SignalClassifier(ctx.applicationContext) },
) {
    private val mutex = Mutex()
    @Volatile
    private var instance: FraudClassifier? = null
    @Volatile
    private var disposed = false

    val isInitialized: Boolean
        get() = instance != null

    val isDisposed: Boolean
        get() = disposed

    /**
     * Ensures the singleton classifier is initialized (off the Main thread) and runs classification.
     * Rejects calls after [dispose] unless [resetForReinit] is called.
     */
    suspend fun classify(context: Context, text: String): Pair<Set<String>, Map<String, Float>> =
        withContext(Dispatchers.Default) {
            mutex.withLock {
                check(!disposed) { "ClassifierRuntime has been disposed" }
                val clf = instance ?: factory(context.applicationContext).also { instance = it }
                clf.classify(text)
            }
        }

    /** Deterministically closes the underlying ONNX session and marks this runtime disposed. */
    suspend fun dispose() {
        mutex.withLock {
            disposed = true
            val current = instance
            instance = null
            current?.close()
        }
    }

    /** Allows controlled re-initialization (primarily for tests or explicit recovery). */
    suspend fun reset() {
        mutex.withLock {
            val current = instance
            instance = null
            current?.close()
            disposed = false
        }
    }

    companion object {
        val shared = ClassifierRuntime()

        private const val CACHE_DIR = "ml_cache/classifier"

        /**
         * Extracts the read-only classifier ONNX asset once to `noBackupFilesDir` using a unique
         * temporary file and atomic rename. Subsequent calls reuse the cached file if present and
         * non-empty without copying the model into JVM heap.
         */
        fun ensureModelFile(context: Context): File {
            val appCtx = context.applicationContext
            val am = appCtx.assets
            val files = am.list("classifier")?.toSet() ?: emptySet()
            val modelName = if ("model.onnx" in files) "model.onnx" else "model.int8.onnx"
            val assetPath = "classifier/$modelName"

            val cacheDir = File(appCtx.noBackupFilesDir, CACHE_DIR)
            if (!cacheDir.exists()) {
                cacheDir.mkdirs()
            }
            // Clean up any orphaned .tmp files from prior interrupted extractions
            cacheDir.listFiles { f -> f.name.endsWith(".tmp") }?.forEach { it.delete() }

            val target = File(cacheDir, modelName)
            val marker = File(cacheDir, "$modelName.meta")
            val expectedLen = runCatching { am.openFd(assetPath).use { it.length } }.getOrDefault(-1L)
            val appVersion = runCatching {
                val pInfo = appCtx.packageManager.getPackageInfo(appCtx.packageName, 0)
                @Suppress("DEPRECATION")
                pInfo.longVersionCode
            }.getOrDefault(0L)
            val expectedMarker = "v=$appVersion;len=$expectedLen;name=$modelName"
            val markerMatches = marker.exists() && runCatching { marker.readText(Charsets.UTF_8).trim() }.getOrNull() == expectedMarker

            if (target.exists() && target.length() > 0L && markerMatches && (expectedLen < 0L || target.length() == expectedLen)) {
                return target
            }

            val tmp = File(cacheDir, "$modelName.${System.nanoTime()}.tmp")
            try {
                am.open(assetPath).use { input ->
                    FileOutputStream(tmp).use { output ->
                        val buf = ByteArray(64 * 1024) // 64 KB streaming buffer — never holds full model in heap
                        while (true) {
                            val n = input.read(buf)
                            if (n <= 0) break
                            output.write(buf, 0, n)
                        }
                        output.fd.sync()
                    }
                }
                if (target.exists()) target.delete()
                check(tmp.renameTo(target)) { "Failed to atomically move extracted ONNX model to ${target.name}" }
                runCatching { marker.writeText(expectedMarker, Charsets.UTF_8) }
            } finally {
                if (tmp.exists()) tmp.delete()
            }
            return target
        }
    }
}
