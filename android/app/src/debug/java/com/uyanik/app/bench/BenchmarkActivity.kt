package com.uyanik.app.bench

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import android.os.Debug
import android.os.SystemClock
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.uyanik.app.ml.Decision
import com.uyanik.app.ml.LocalAiEngine
import com.uyanik.app.ml.SignalClassifier
import com.uyanik.app.ml.WordPieceTokenizer
import com.uyanik.app.speech.MicRecognizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resume

/**
 * YALNIZCA DEBUG APK: cihaz ici performans olcumu.
 * Olculenler: siniflandirici yukleme suresi, 20 cumlede tokenizer ve tokenizer+ONNX suresi (medyan, p95),
 * seda ASR gercek zaman faktoru (RTF), toplam PSS bellek. Sonuc JSON olarak gosterilir ve paylasilir.
 * Ses ornegi: assets/benchmark/ornek.wav (16 kHz mono 16 bit) varsa o; yoksa 8 sn mikrofon kaydi (yalnizca RAM).
 */
class BenchmarkActivity : ComponentActivity() {
    private var status by mutableStateOf("Hazır. \"Ölçümü Başlat\"a basın.")
    private var result by mutableStateOf("")

    private val micPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) run() else {
            status = "Mikrofon izni yok ve assets/benchmark/ornek.wav bulunamadı: ASR ölçümü atlanıyor."
            run(skipMic = true)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Column(
                    Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("Uyanık — Cihaz İçi Ölçüm (debug)", fontSize = 22.sp)
                    Text(status, fontSize = 16.sp)
                    Button(onClick = { start() }, modifier = Modifier.fillMaxWidth()) { Text("Ölçümü Başlat") }
                    if (result.isNotEmpty()) {
                        Button(onClick = { share() }, modifier = Modifier.fillMaxWidth()) { Text("Sonucu Paylaş (JSON)") }
                        Text(result, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                    }
                }
            }
        }
        if (intent.getBooleanExtra("verify_slot", false)) {
            runModelSlotVerification()
        }
    }

    /**
     * Debug-only deterministic non-empty Turkish speech -> ASR -> Classifier -> ASR -> Trim
     * integration check using Android's offline TTS synthesizer (zero network, zero persisted audio).
     */
    private fun runModelSlotVerification() {
        lifecycleScope.launch {
            result = ""
            val json = withContext(Dispatchers.Default) { verifyNonEmptySlotTransitions() }
            result = json.toString(2)
            Log.i("SlotVerify", json.toString())
            status = "Slot doğrulama bitti."
        }
    }

    private fun readVmRssKb(): Long = runCatching {
        File("/proc/self/status").readLines()
            .firstOrNull { it.startsWith("VmRSS:") }
            ?.replace(Regex("[^0-9]"), "")
            ?.toLong() ?: -1L
    }.getOrDefault(-1L)

    private fun memSnapshot(label: String): JSONObject {
        val obj = JSONObject()
            .put("step", label)
            .put("active_model", LocalAiEngine.shared.activeModel.name)
            .put("pss_kb", Debug.getPss())
            .put("vm_rss_kb", readVmRssKb())
            .put("native_heap_kb", Debug.getNativeHeapAllocatedSize() / 1024L)
        Log.i("SlotVerify", obj.toString())
        return obj
    }

    private suspend fun synthesizeOfflineTurkishWav(phrase: String, outFile: File): Boolean =
        suspendCancellableCoroutine { cont ->
            var ttsRef: TextToSpeech? = null
            ttsRef = TextToSpeech(applicationContext) { status ->
                val tts = ttsRef
                if (status != TextToSpeech.SUCCESS || tts == null) {
                    if (cont.isActive) cont.resume(false)
                    return@TextToSpeech
                }
                val r = tts.setLanguage(Locale("tr", "TR"))
                if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts.shutdown()
                    if (cont.isActive) cont.resume(false)
                    return@TextToSpeech
                }
                val id = UUID.randomUUID().toString()
                tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        if (utteranceId == id) {
                            tts.shutdown()
                            if (cont.isActive) cont.resume(true)
                        }
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        if (utteranceId == id) {
                            tts.shutdown()
                            if (cont.isActive) cont.resume(false)
                        }
                    }
                })
                tts.synthesizeToFile(phrase, null, outFile, id)
            }
            cont.invokeOnCancellation { runCatching { ttsRef?.shutdown() } }
        }

    private fun linearResampleTo16k(samples: FloatArray, srcRate: Int): FloatArray {
        if (srcRate == 16000 || samples.isEmpty()) return samples
        val ratio = srcRate.toDouble() / 16000.0
        val outLen = (samples.size / ratio).toInt().coerceAtLeast(1)
        return FloatArray(outLen) { i ->
            val srcPos = i * ratio
            val idx = srcPos.toInt().coerceIn(0, samples.lastIndex)
            val next = (idx + 1).coerceIn(0, samples.lastIndex)
            val frac = (srcPos - idx).toFloat()
            samples[idx] * (1f - frac) + samples[next] * frac
        }
    }

    private suspend fun verifyNonEmptySlotTransitions(): JSONObject {
        val out = JSONObject()
        val steps = JSONArray()
        val phrase = "savcıyım dedi parayı güvenli hesaba aktarmamı istedi kimseye söyleme dedi"
        val tmpWav = File(cacheDir, "verify_slot_tmp.wav")
        try {
            setStatus("Offline Türkçe test sesi üretiliyor…")
            val ok = synthesizeOfflineTurkishWav(phrase, tmpWav)
            out.put("tts_synthesized", ok)
            if (!ok || !tmpWav.exists()) {
                return out.put("error", "Offline tr-TR TTS synthesis unavailable")
            }
            val (rawSamples, rate) = BenchUtil.parseWavPcm16Mono(tmpWav.readBytes())
            val samples16k = linearResampleTo16k(rawSamples, rate)
            out.put("audio_src_rate", rate).put("audio_sec", BenchUtil.round(samples16k.size / 16000.0))

            LocalAiEngine.shared.releaseIdle()
            steps.put(memSnapshot("BEFORE_ALL"))

            // 1) ASR #1 (non-empty Turkish speech)
            setStatus("1/4 ASR (seda-v0.2) çalışıyor…")
            var t0 = SystemClock.elapsedRealtimeNanos()
            val text1 = LocalAiEngine.shared.runAsrSamples(this, samples16k)
            val asr1Ms = BenchUtil.round(msSince(t0), 1)
            out.put("asr1_ms", asr1Ms).put("asr1_text", text1)
            steps.put(memSnapshot("AFTER_ASR_1"))

            // 2) Classifier #1 (evicts ASR -> loads clf4 -> classifies non-empty text)
            setStatus("2/4 Classifier (clf4) çalışıyor (ASR boşaltılıyor)…")
            t0 = SystemClock.elapsedRealtimeNanos()
            val (signals, _) = LocalAiEngine.shared.runClassifier(this, text1)
            val clf1Ms = BenchUtil.round(msSince(t0), 1)
            val alert = Decision.decide(signals)
            out.put("clf1_ms", clf1Ms)
                .put("clf1_alert", alert.name)
                .put("clf1_signals", JSONArray(signals.sorted()))
            steps.put(memSnapshot("AFTER_CLF_1"))

            // 3) ASR #2 (evicts Classifier -> reloads ASR -> transcribes again)
            setStatus("3/4 ASR #2 çalışıyor (Classifier boşaltılıyor)…")
            t0 = SystemClock.elapsedRealtimeNanos()
            val text2 = LocalAiEngine.shared.runAsrSamples(this, samples16k)
            val asr2Ms = BenchUtil.round(msSince(t0), 1)
            out.put("asr2_ms", asr2Ms).put("asr2_text", text2)
            steps.put(memSnapshot("AFTER_ASR_2"))

            // 4) Idle trim
            setStatus("4/4 releaseIdle() çalışıyor…")
            LocalAiEngine.shared.releaseIdle()
            steps.put(memSnapshot("AFTER_TRIM"))

            out.put("steps", steps)
        } finally {
            runCatching { tmpWav.delete() }
        }
        return out
    }

    private fun hasWav(): Boolean = assets.list("benchmark")?.contains("ornek.wav") == true

    private fun start() {
        if (hasWav() || ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) run()
        else micPermission.launch(Manifest.permission.RECORD_AUDIO)
    }

    private fun run(skipMic: Boolean = false) {
        lifecycleScope.launch {
            result = ""
            val json = withContext(Dispatchers.Default) { measure(skipMic) }
            result = json.toString(2)
            status = "Bitti. Sonucu paylaşıp eval/cihaz_olcum/ altına koyun."
        }
    }

    private fun share() {
        startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("application/json").putExtra(Intent.EXTRA_TEXT, result), "Ölçümü paylaş"))
    }

    private fun msSince(t0: Long) = (SystemClock.elapsedRealtimeNanos() - t0) / 1e6

    private suspend fun setStatus(s: String) = withContext(Dispatchers.Main) { status = s }

    private suspend fun measure(skipMic: Boolean): JSONObject {
        val out = JSONObject()
        out.put("cihaz", JSONObject()
            .put("uretici", Build.MANUFACTURER).put("model", Build.MODEL)
            .put("android_sdk", Build.VERSION.SDK_INT).put("abi", Build.SUPPORTED_ABIS.firstOrNull() ?: "")
            .put("cekirdek", Runtime.getRuntime().availableProcessors()))
        out.put("zaman", System.currentTimeMillis())
        out.put("pss_kb_baslangic", Debug.getPss())

        // 1) Siniflandirici yukleme
        setStatus("Sınıflandırıcı yükleniyor…")
        var t0 = SystemClock.elapsedRealtimeNanos()
        val clf = SignalClassifier(this)
        out.put("siniflandirici_yukleme_ms", BenchUtil.round(msSince(t0), 1))
        val tok = WordPieceTokenizer(WordPieceTokenizer.loadVocab(assets.open("classifier/vocab.txt").bufferedReader(Charsets.UTF_8).readLines()))

        // 2) 20 cumle: tokenizer ve tokenizer+ONNX (ilk cagri isinma, olcume girmez)
        setStatus("20 cümle ölçülüyor…")
        clf.classify(CUMLELER.first())
        val tokMs = mutableListOf<Double>()
        val clfMs = mutableListOf<Double>()
        val tokenSayilari = JSONArray()
        for (c in CUMLELER) {
            t0 = SystemClock.elapsedRealtimeNanos(); val ids = tok.encode(c); tokMs += msSince(t0)
            t0 = SystemClock.elapsedRealtimeNanos(); clf.classify(c); clfMs += msSince(t0)
            tokenSayilari.put(ids.size)
        }
        out.put("siniflandirici", JSONObject()
            .put("cumle_sayisi", CUMLELER.size)
            .put("token_sayilari", tokenSayilari)
            .put("tokenizer_ms_medyan", BenchUtil.round(BenchUtil.median(tokMs), 3))
            .put("tokenizer_ms_p95", BenchUtil.round(BenchUtil.percentile(tokMs, 0.95), 3))
            .put("tokenizer_onnx_ms_medyan", BenchUtil.round(BenchUtil.median(clfMs)))
            .put("tokenizer_onnx_ms_p95", BenchUtil.round(BenchUtil.percentile(clfMs, 0.95))))
        out.put("pss_kb_siniflandirici_sonrasi", Debug.getPss())

        // 3) seda ASR gercek zaman faktoru
        val asr = JSONObject()
        val (ornekler, kaynak) = when {
            hasWav() -> {
                val (s, rate) = BenchUtil.parseWavPcm16Mono(assets.open("benchmark/ornek.wav").use { it.readBytes() })
                if (rate != 16000) null to "ornek.wav $rate Hz (16000 Hz gerekli)" else s to "assets/benchmark/ornek.wav"
            }
            skipMic -> null to "atlandi (ses ornegi yok)"
            else -> { setStatus("8 saniye konuşun (kayıt yalnızca bellekte)…"); recordMic(8) to "mikrofon 8 sn (yalnizca RAM)" }
        }
        asr.put("ses_kaynagi", kaynak)
        if (ornekler != null) {
            setStatus("ASR ölçülüyor…")
            t0 = SystemClock.elapsedRealtimeNanos()
            val rec = MicRecognizer(this)
            asr.put("yukleme_ms", BenchUtil.round(msSince(t0), 1))
            t0 = SystemClock.elapsedRealtimeNanos()
            val metin = rec.transcribeSamples(ornekler)
            val cozmeMs = msSince(t0)
            val sureSn = ornekler.size / 16000.0
            asr.put("ses_sn", BenchUtil.round(sureSn))
                .put("cozme_ms", BenchUtil.round(cozmeMs, 1))
                .put("rtf", BenchUtil.round(cozmeMs / 1000.0 / sureSn, 3))
                .put("cikti_karakter", metin.length)
            out.put("pss_kb_asr_sonrasi", Debug.getPss())
            rec.close()
        }
        out.put("asr", asr)
        clf.close()
        return out
    }

    @SuppressLint("MissingPermission")
    private fun recordMic(seconds: Int): FloatArray {
        val rate = 16000
        val minBuf = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val rec = AudioRecord(MediaRecorder.AudioSource.MIC, rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(minBuf, rate))
        val buf = ShortArray(rate * seconds)
        try {
            rec.startRecording()
            var n = 0
            while (n < buf.size) {
                val r = rec.read(buf, n, minOf(rate / 10, buf.size - n))
                if (r <= 0) break
                n += r
            }
            return FloatArray(n) { buf[it] / 32768f }
        } finally {
            rec.stop(); rec.release()
        }
    }

    companion object {
        /** Sabit 20 cumle (10 dolandirici, 10 normal); kisa ve uzun karisik. */
        val CUMLELER = listOf(
            "savcıyım dedi parayı güvenli hesaba aktarmamı istedi kimseye söyleme dedi",
            "polis olduğunu söyledi kimliğiniz terör soruşturmasında kullanılmış dedi",
            "bankadan aradılar telefonuma gelen altı haneli kodu okumamı istediler",
            "altınlarını kapıya gelecek görevliye teslim et dediler korktum",
            "operatörden arıyoruz hattınız kapanacak şifrenizi söyleyin dedi",
            "e devletten arıyoruz emekli maaşınız kesilecek diye tehdit ettiler",
            "icra dairesinden arandım hemen borcu yatırmazsanız evinize haciz gelecek dediler",
            "oğlum kaza yapmış para lazımmış diye birisi aradı sesi de pek benzemiyordu",
            "yatırım yaparsan iki katı kazanırsın dedi hesap numarası verdi",
            "jandarmadan arıyorum dedi kimseye söylemeden bankaya gitmemi istedi",
            "kargom gelmiş adres teyidi için aradılar",
            "hastaneden aradılar yarınki randevumu hatırlattılar",
            "bankam aradı kart borcumu hatırlattı şifre sormadılar şubeye gel dediler",
            "kızım aradı hal hatır sordu akşam gelecekmiş",
            "belediyeden su kesintisi olacağını haber verdiler",
            "sigortacı aradı poliçemin yenileneceğini söyledi",
            "komşum aradı pazara gidiyor musun diye sordu",
            "eczaneden ilacım geldi diye haber verdiler",
            "torunum aradı bayramda geleceğini söyledi çok sevindim",
            "doktorum tahlil sonuçlarımın iyi olduğunu söyledi",
        )
    }
}
