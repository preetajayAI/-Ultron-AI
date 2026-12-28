package com.ultron.ai

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

class Voice(private val c: Context, private val active: (Boolean) -> Unit) {
    private var ready = false
    private var rec: SpeechRecognizer? = null
    private lateinit var tts: TextToSpeech

    init {
        tts = TextToSpeech(c) { status ->
            ready = status == TextToSpeech.SUCCESS
            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) = active(true)
                override fun onDone(id: String?) = active(false)
                @Deprecated("") override fun onError(id: String?) = active(false)
            })
        }
    }

    fun speak(text: String) {
        if (!ready || text.isBlank()) return
        val devanagari = text.any { it in '\u0900'..'\u097F' }
        tts.language = Locale(if (devanagari) "hi" else "en", "IN")
        val prefs = Brain.prefs(c)
        tts.setPitch(prefs.getFloat("pitch", 0.55f))   // कम = ज़्यादा भारी
        tts.setSpeechRate(prefs.getFloat("rate", 0.88f))
        tts.speak(text.take(3500), TextToSpeech.QUEUE_FLUSH, null, "u")
    }

    /** मेन थ्रेड से बुलाएं */
    fun listen(result: (String) -> Unit) {
        tts.stop()
        rec?.destroy()
        rec = SpeechRecognizer.createSpeechRecognizer(c)
        rec?.setRecognitionListener(object : RecognitionListener {
            override fun onResults(b: Bundle) {
                active(false)
                b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let(result)
            }
            override fun onReadyForSpeech(b: Bundle?) = active(true)
            override fun onError(e: Int) { active(false); speak("सुनाई नहीं दिया, दोबारा बोलिए") }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(v: Float) {}
            override fun onBufferReceived(b: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(b: Bundle?) {}
            override fun onEvent(t: Int, b: Bundle?) {}
        })
        rec?.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, Brain.prefs(c).getString("lang", "hi-IN")))
    }

    fun close() { rec?.destroy(); tts.shutdown() }
}
