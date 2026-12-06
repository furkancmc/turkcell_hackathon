package com.uyanik.app.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.uyanik.app.ml.Alert
import com.uyanik.app.ml.Decision
import com.uyanik.app.ml.SignalClassifier
import com.uyanik.app.notify.LocalPlaceholderNotifier
import com.uyanik.app.notify.TrustedContactStore
import com.uyanik.app.speech.MicRecognizer
import com.uyanik.app.speech.SpeechTts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

/** Soru ekrani: TTS sorar -> mikrofon -> seda ASR -> BERT siniflandirici -> yesil/sari/kirmizi. Hepsi cihazda. */
class QuestionActivity : ComponentActivity() {
    private sealed interface Phase {
        data object Asking : Phase
        data object Listening : Phase
        data object Analyzing : Phase
        data class Done(val alert: Alert, val signals: Set<String>) : Phase
        data class Failed(val message: String) : Phase
    }

    private var phase: Phase by mutableStateOf(Phase.Asking)
    private var heard by mutableStateOf("")
    private val stopListening = AtomicBoolean(false)
    private lateinit var tts: SpeechTts
    private var job: Job? = null

    private val micPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) start() else phase = Phase.Failed("Mikrofon izni verilmedi. Ayarlardan izin verebilirsiniz.")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = SpeechTts(this)
        val trusted = TrustedContactStore(this).load()
        val callAction: (() -> Unit)? = if (trusted.isConfigured) {
            {
                val uri = Uri.parse("tel:" + Uri.encode(trusted.phone))
                startActivity(Intent(Intent.ACTION_DIAL, uri))
            }
        } else {
            null
        }

        setContent {
            UyanikTheme {
                when (val p = phase) {
                    Phase.Asking -> QuestionFlowScreen(
                        stepIndex = 0,
                        question = QUESTION,
                        heard = "",
                    )
                    Phase.Listening -> QuestionFlowScreen(
                        stepIndex = 1,
                        question = QUESTION,
                        heard = heard,
                        onFinishListening = { stopListening.set(true) },
                        onRepeatQuestion = { lifecycleScope.launch { tts.say(QUESTION) } },
                    )
                    Phase.Analyzing -> QuestionFlowScreen(
                        stepIndex = 2,
                        question = QUESTION,
                        heard = heard,
                    )
                    is Phase.Done -> AlertScreen(
                        alert = p.alert,
                        signals = p.signals,
                        relativeName = trusted.name,
                        onCallRelative = callAction,
                        onClose = { finish() },
                        onReplay = { lifecycleScope.launch { tts.say(spokenText(p.alert, p.signals, trusted.name)) } },
                    )
                    is Phase.Failed -> StatusScreen(
                        title = "Bir sorun oldu",
                        subtitle = p.message,
                        onRetry = { start() },
                        onClose = { finish() },
                    )
                }
            }
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) start()
        else micPermission.launch(Manifest.permission.RECORD_AUDIO)
    }

    private fun start() {
        if (job?.isActive == true) return
        val trusted = TrustedContactStore(this).load()
        stopListening.set(false)
        heard = ""
        job = lifecycleScope.launch {
            try {
                phase = Phase.Asking
                tts.say(QUESTION) // soruyu oku, bitince mikrofonu ac (kendi sesini duymasin)
                phase = Phase.Listening
                MicRecognizer(this@QuestionActivity).use { mic ->
                    heard = mic.listen(shouldStop = { stopListening.get() }) { heard = it }
                }
                phase = Phase.Analyzing
                val signals = withContext(Dispatchers.Default) {
                    SignalClassifier(this@QuestionActivity).use { it.classify(heard).first }
                }
                val alert = Decision.decide(signals)
                if (alert == Alert.RED) LocalPlaceholderNotifier(this@QuestionActivity).notifyRedAlert(signals)
                phase = Phase.Done(alert, signals)
                tts.say(spokenText(alert, signals, trusted.name))
            } catch (e: Exception) {
                phase = Phase.Failed("Model dosyaları bulunamadı ya da çalışmadı: ${e.message}")
            }
        }
    }

    override fun onDestroy() {
        job?.cancel()
        tts.shutdown()
        super.onDestroy()
    }

    companion object {
        const val QUESTION = "Arayan kendini polis, savcı ya da banka görevlisi olarak tanıttı mı? " +
            "Sizden para, altın ya da bilgi istedi mi?"
    }
}
