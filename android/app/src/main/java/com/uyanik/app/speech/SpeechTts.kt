package com.uyanik.app.speech

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resume

/** Android TextToSpeech (Turkce). Yaslilar icin biraz yavas konusur. */
class SpeechTts(context: Context) {
    private var ready = false
    var turkishAvailable = false
        private set
    private lateinit var tts: TextToSpeech

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val r = tts.setLanguage(Locale("tr", "TR"))
                turkishAvailable = r != TextToSpeech.LANG_MISSING_DATA && r != TextToSpeech.LANG_NOT_SUPPORTED
                tts.setSpeechRate(0.85f)
                ready = true
            }
        }
    }

    /** Konusma bitene kadar bekler. TTS hazir degilse en fazla ~3 sn bekler, sonra sessizce doner. */
    suspend fun say(text: String) {
        var waited = 0
        while (!ready && waited < 30) { kotlinx.coroutines.delay(100); waited++ }
        if (!ready || !turkishAvailable) return
        suspendCancellableCoroutine { cont ->
            val id = UUID.randomUUID().toString()
            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) { if (utteranceId == id && cont.isActive) cont.resume(Unit) }
                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) { if (utteranceId == id && cont.isActive) cont.resume(Unit) }
            })
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, id)
            cont.invokeOnCancellation { tts.stop() }
        }
    }

    fun shutdown() { tts.stop(); tts.shutdown() }
}
