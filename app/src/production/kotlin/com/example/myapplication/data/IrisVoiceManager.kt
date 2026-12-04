package com.example.myapplication.data

import android.content.Context
import android.media.AudioManager
import android.speech.tts.TextToSpeech
import java.util.Locale

object IrisVoiceManager {
    private var tts: TextToSpeech? = null
    private var isInitialized = false

    fun init(context: Context) {
        if (tts == null) {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    isInitialized = true
                }
            }
        }
    }

    fun speak(
        context: Context,
        text: String,
        lang: String,
        tone: String,
        ttsEnabled: Boolean,
        forcePlay: Boolean = false
    ) {
        if (!ttsEnabled && !forcePlay) return

        // Manner policy: check ringer mode
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val ringerMode = audioManager?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL
        if (ringerMode == AudioManager.RINGER_MODE_SILENT || ringerMode == AudioManager.RINGER_MODE_VIBRATE) {
            if (!forcePlay) return
        }

        init(context)
        val engine = tts ?: return

        val locale = when (lang.lowercase()) {
            "en" -> Locale.ENGLISH
            "ja" -> Locale.JAPANESE
            "es" -> Locale.forLanguageTag("es")
            "zh" -> Locale.CHINESE
            "fr" -> Locale.FRENCH
            else -> Locale.KOREAN
        }
        engine.language = locale

        if (tone == "friendly") {
            engine.setPitch(1.08f)
            engine.setSpeechRate(1.02f)
        } else {
            engine.setPitch(0.96f)
            engine.setSpeechRate(0.94f)
        }

        val sanitized = text.replace(Regex("[*#•—~`_]"), " ").trim()
        engine.speak(sanitized, TextToSpeech.QUEUE_FLUSH, null, "IrisVoiceId")
    }

    fun stop() {
        try {
            tts?.stop()
        } catch (_: Exception) {}
    }

    fun shutdown() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {}
        tts = null
        isInitialized = false
    }
}
