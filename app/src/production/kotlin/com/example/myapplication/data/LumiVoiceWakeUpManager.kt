package com.example.myapplication.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import com.example.myapplication.ui.LumiState
import java.util.Locale

/**
 * Voice Wake-Up Manager for AI Eye Coach "Lumi" (루미)
 * Listens for keywords ("루미", "루미야", "일어나", "Lumi", "Hey Lumi", "ルミ")
 * when in SLEEPING mode to trigger HAPPY_POP & open chat bottom sheet.
 */
class LumiVoiceWakeUpManager(private val context: Context) {

    private var speechRecognizer: SpeechRecognizer? = null
    private var isListening = false
    private var onWakeUpCallback: (() -> Unit)? = null

    val isVoicePermissionGranted: Boolean
        get() = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

    fun startListeningIfSleeping(lumiState: LumiState, onWakeUp: () -> Unit) {
        if (lumiState != LumiState.SLEEPING || isListening || !isVoicePermissionGranted) return
        if (!SpeechRecognizer.isRecognitionAvailable(context)) return

        onWakeUpCallback = onWakeUp
        try {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {}
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {}
                    override fun onError(error: Int) {
                        isListening = false
                    }

                    override fun onResults(results: Bundle?) {
                        isListening = false
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        if (matches != null) {
                            val recognizedText = matches.joinToString(" ").lowercase(Locale.ROOT)
                            val keywords = listOf("루미", "루미야", "일어나", "lumi", "hey lumi", "ルミ")
                            if (keywords.any { recognizedText.contains(it) }) {
                                onWakeUpCallback?.invoke()
                            }
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {}
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }

            speechRecognizer?.startListening(intent)
            isListening = true
        } catch (_: Exception) {
            isListening = false
        }
    }

    fun stopListening() {
        if (!isListening) return
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        } finally {
            speechRecognizer = null
            isListening = false
        }
    }
}
