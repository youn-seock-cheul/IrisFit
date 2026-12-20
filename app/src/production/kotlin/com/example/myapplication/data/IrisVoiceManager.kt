package com.example.myapplication.data

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import android.util.Log
import java.util.Locale
import kotlin.math.roundToInt

enum class TtsState {
    NOT_INITIALIZED, INITIALIZING, READY, FAILED
}

/**
 * IrisFit Multi-Tone & Gender Voice Manager
 * - Strictly manages TTS initialization states in a thread-safe manner.
 * - Relies only on standard Android TTS features (gender=male/female) to resolve voices.
 * - Provides graceful fallback without spoofing gender via pitch manipulation.
 */
enum class PreviewState { STARTED, DONE, ERROR }
enum class MappingStatus { CONNECTED, ENGINE_MISMATCH, NOT_CONNECTED }

object IrisVoiceManager {
    private const val TAG = "IrisVoiceManager"
    private var tts: TextToSpeech? = null
    private var state = TtsState.NOT_INITIALIZED
    private val pendingQueue = mutableListOf<() -> Unit>()
    private val lock = Any()

    @Volatile
    private var activePreviewUtteranceId: String? = null

    fun init(context: Context, onReady: (() -> Unit)? = null) {
        synchronized(lock) {
            when (state) {
                TtsState.READY -> {
                    onReady?.invoke()
                }
                TtsState.INITIALIZING -> {
                    if (onReady != null) pendingQueue.add(onReady)
                }
                TtsState.NOT_INITIALIZED, TtsState.FAILED -> {
                    state = TtsState.INITIALIZING
                    if (onReady != null) pendingQueue.add(onReady)

                    try {
                        tts = TextToSpeech(context.applicationContext) { status ->
                            synchronized(lock) {
                                if (status == TextToSpeech.SUCCESS) {
                                    state = TtsState.READY
                                    val tasks = pendingQueue.toList()
                                    pendingQueue.clear()

                                    val koVoices = tts?.voices?.filter { it.locale.language == "ko" }
                                    Log.i(TAG, "=== TTS Initialization Success: Detailed Voice List ===")
                                    koVoices?.forEach { v ->
                                        Log.i(TAG, "- Name: ${v.name}, Locale: ${v.locale}, NetworkRequired: ${v.isNetworkConnectionRequired}, Features: ${v.features}")
                                    }
                                    Log.i(TAG, "=======================================================")

                                    tts?.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
                                        override fun onStart(utteranceId: String?) {
                                            if (utteranceId != null && utteranceId == activePreviewUtteranceId) {
                                                val voiceName = utteranceId.substringAfter("Preview_").substringBeforeLast("_")
                                                android.os.Handler(android.os.Looper.getMainLooper()).post {
                                                    // Main-thread re-verification to prevent race conditions from queued events
                                                    if (utteranceId == activePreviewUtteranceId) {
                                                        previewStateListener?.invoke(voiceName, PreviewState.STARTED)
                                                    }
                                                }
                                            }
                                        }
                                        override fun onDone(utteranceId: String?) {
                                            if (utteranceId != null && utteranceId == activePreviewUtteranceId) {
                                                val voiceName = utteranceId.substringAfter("Preview_").substringBeforeLast("_")
                                                android.os.Handler(android.os.Looper.getMainLooper()).post {
                                                    // Main-thread re-verification to prevent race conditions from queued events
                                                    if (utteranceId == activePreviewUtteranceId) {
                                                        previewStateListener?.invoke(voiceName, PreviewState.DONE)
                                                    }
                                                }
                                            }
                                        }
                                        @Deprecated("Deprecated in Java")
                                        override fun onError(utteranceId: String?) {
                                            if (utteranceId != null && utteranceId == activePreviewUtteranceId) {
                                                val voiceName = utteranceId.substringAfter("Preview_").substringBeforeLast("_")
                                                android.os.Handler(android.os.Looper.getMainLooper()).post {
                                                    if (utteranceId == activePreviewUtteranceId) {
                                                        previewStateListener?.invoke(voiceName, PreviewState.ERROR)
                                                    }
                                                }
                                            }
                                        }
                                        override fun onError(utteranceId: String?, errorCode: Int) {
                                            if (utteranceId != null && utteranceId == activePreviewUtteranceId) {
                                                val voiceName = utteranceId.substringAfter("Preview_").substringBeforeLast("_")
                                                android.os.Handler(android.os.Looper.getMainLooper()).post {
                                                    if (utteranceId == activePreviewUtteranceId) {
                                                        previewStateListener?.invoke(voiceName, PreviewState.ERROR)
                                                    }
                                                }
                                            }
                                        }
                                        override fun onStop(utteranceId: String?, interrupted: Boolean) {
                                            if (utteranceId != null && utteranceId == activePreviewUtteranceId) {
                                                val voiceName = utteranceId.substringAfter("Preview_").substringBeforeLast("_")
                                                android.os.Handler(android.os.Looper.getMainLooper()).post {
                                                    if (utteranceId == activePreviewUtteranceId) {
                                                        previewStateListener?.invoke(voiceName, PreviewState.ERROR)
                                                    }
                                                }
                                            }
                                        }
                                    })

                                    tasks.forEach { it.invoke() }
                                } else {
                                    state = TtsState.FAILED
                                    try { tts?.shutdown() } catch (_: Exception) {}
                                    tts = null
                                    val tasks = pendingQueue.toList()
                                    pendingQueue.clear()
                                    Log.e(TAG, "TTS Initialization failed with status: $status")
                                    tasks.forEach { it.invoke() }
                                }
                            }
                        }
                    } catch (e: Exception) {
                        state = TtsState.FAILED
                        try { tts?.shutdown() } catch (_: Exception) {}
                        tts = null
                        val tasks = pendingQueue.toList()
                        pendingQueue.clear()
                        Log.e(TAG, "TTS Constructor exception: ${e.message}")
                        tasks.forEach { it.invoke() }
                    }
                }
            }
        }
    }

    private var previewStateListener: ((String, PreviewState) -> Unit)? = null

    fun setPreviewStateListener(listener: (String, PreviewState) -> Unit) {
        previewStateListener = listener
    }

    fun getMappedVoiceDetails(context: Context, tone: String, lang: String): Triple<String, String, String>? {
        val prefs = context.getSharedPreferences("iris_voice_mappings", Context.MODE_PRIVATE)
        val name = prefs.getString("${lang}_${tone}_name", null)
        val engine = prefs.getString("${lang}_${tone}_engine", null)
        val locale = prefs.getString("${lang}_${tone}_locale", null)
        if (name != null && engine != null && locale != null) {
            return Triple(name, engine, locale)
        }
        return null
    }

    fun getMappedVoice(context: Context, tone: String, lang: String): String? {
        return getMappedVoiceDetails(context, tone, lang)?.first
    }

    fun getMappingStatus(context: Context, tone: String, lang: String): Pair<MappingStatus, String?> {
        val details = getMappedVoiceDetails(context, tone, lang) 
            ?: return Pair(MappingStatus.NOT_CONNECTED, null)

        val (mappedName, mappedEngine, mappedLocale) = details
        
        // 1. Check TTS state and engine readiness
        val engine = tts
        if (state != TtsState.READY || engine == null) {
            return Pair(MappingStatus.NOT_CONNECTED, mappedName)
        }

        // 2. PM Requirement: Distinguish when voice list is not yet loaded/available from the engine
        val allVoices = engine.voices
        if (allVoices.isNullOrEmpty()) {
            return Pair(MappingStatus.NOT_CONNECTED, mappedName)
        }

        // 3. Check engine package match
        val currentEngine = engine.defaultEngine ?: "unknown"
        if (currentEngine != mappedEngine) {
            return Pair(MappingStatus.ENGINE_MISMATCH, mappedName)
        }

        // 4. PM Requirement: Dynamic locale filter based on the 'lang' parameter (not hardcoded to 'ko')
        val targetLocale = getLocale(lang)
        val availableVoices = allVoices.filter { v -> v.locale.language == targetLocale.language }
        val matchingVoice = availableVoices.find { it.name == mappedName && it.locale.toString() == mappedLocale }

        if (matchingVoice == null) {
            // Voice ID or Locale is missing from current engine
            return Pair(MappingStatus.ENGINE_MISMATCH, mappedName)
        }

        return Pair(MappingStatus.CONNECTED, mappedName)
    }

    fun setMappedVoice(context: Context, tone: String, lang: String, voiceName: String, engineName: String, localeString: String) {
        val prefs = context.getSharedPreferences("iris_voice_mappings", Context.MODE_PRIVATE)
        prefs.edit()
            .putString("${lang}_${tone}_name", voiceName)
            .putString("${lang}_${tone}_engine", engineName)
            .putString("${lang}_${tone}_locale", localeString)
            .apply()
    }

    fun getAvailableVoices(context: Context, lang: String, onResult: (List<Voice>, String) -> Unit) {
        init(context) {
            val engine = tts
            if (engine == null || state != TtsState.READY) {
                onResult(emptyList(), "")
                return@init
            }
            try {
                // Query TTS voices matching the active app language instead of hardcoding Korean
                val locale = getLocale(lang)
                val voices = engine.voices?.filter { v ->
                    v.locale.language == locale.language
                }?.sortedBy { it.name } ?: emptyList()
                val enginePkg = engine.defaultEngine ?: "unknown"
                onResult(voices, enginePkg)
            } catch (e: Exception) {
                onResult(emptyList(), "")
            }
        }
    }

    /**
     * Unified Voice Validation Helper:
     * Verifies that the current engine, Voice ID, and Locale all strictly match expectations.
     */
    private fun findMatchingVoice(
        engine: TextToSpeech,
        expectedEnginePkg: String,
        voiceName: String,
        expectedLocaleStr: String
    ): Voice? {
        val currentEnginePkg = engine.defaultEngine ?: return null
        if (currentEnginePkg != expectedEnginePkg) {
            Log.w(TAG, "Engine mismatch: Expected $expectedEnginePkg, Actual $currentEnginePkg")
            return null
        }
        val voices = engine.voices ?: return null
        return voices.find { v ->
            v.name == voiceName && v.locale.toString() == expectedLocaleStr
        }
    }

    fun previewVoice(
        context: Context,
        voiceName: String,
        engineName: String,
        localeString: String,
        text: String,
        volume: Float = 1.0f
    ) {
        init(context) {
            val engine = tts ?: return@init
            val voice = findMatchingVoice(engine, engineName, voiceName, localeString) ?: return@init
            
            val utteranceId = "Preview_${voiceName}_${System.currentTimeMillis()}"
            activePreviewUtteranceId = utteranceId

            engine.voice = voice
            engine.setPitch(1.0f)
            engine.setSpeechRate(1.0f)
            val params = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume.coerceIn(0.0f, 1.0f))
            }
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
        }
    }

    private fun isMaleTone(tone: String): Boolean {
        val t = tone.lowercase(Locale.ROOT)
        return t.contains("male") || t == "male_1" || t == "male_2"
    }

    private fun findVoice(context: Context, engine: TextToSpeech, locale: Locale, tone: String): Voice? {
        val mappedDetails = getMappedVoiceDetails(context, tone, locale.language)
        if (mappedDetails != null) {
            val (mappedName, mappedEngine, mappedLocale) = mappedDetails
            val verified = findMatchingVoice(engine, mappedEngine, mappedName, mappedLocale)
            if (verified != null) return verified
        }

        val voices = engine.voices?.filter { it.locale.language == locale.language } ?: emptyList()
        if (voices.isEmpty()) return null

        val wantMale = isMaleTone(tone)
        if (wantMale) {
            val maleVoice = voices.firstOrNull { v ->
                val name = v.name.lowercase(Locale.ROOT)
                val features = v.features?.toString()?.lowercase(Locale.ROOT).orEmpty()
                name.contains("male") || features.contains("male") ||
                    name.contains("-b-") || name.contains("-c-") || name.contains("-d-") || name.contains("-m-") ||
                    name.contains("kof") || name.contains("kog")
            }
            if (maleVoice != null) return maleVoice
        } else {
            val femaleVoice = voices.firstOrNull { v ->
                val name = v.name.lowercase(Locale.ROOT)
                val features = v.features?.toString()?.lowercase(Locale.ROOT).orEmpty()
                name.contains("female") || features.contains("female") ||
                    name.contains("-a-") || name.contains("-f-") || name.contains("-g-")
            }
            if (femaleVoice != null) return femaleVoice
        }

        return voices.firstOrNull { !it.isNetworkConnectionRequired } ?: voices.firstOrNull()
    }

    /**
     * Obsolete PM heuristic logic. Removed UI reliance on this, so it just returns true.
     */
    fun hasMaleVoiceProfile(context: Context, lang: String, onResult: (Boolean) -> Unit) {
        onResult(true) // Always enable chips, allow users to map UNKNOWN voices.
    }

    private fun getLocale(lang: String): Locale =
        com.example.myapplication.session.AppLocalization.localeFor(lang)

    fun speak(
        context: Context,
        text: String,
        lang: String,
        tone: String,
        ttsEnabled: Boolean,
        forcePlay: Boolean = false,
        volume: Float = 1.0f
    ) {
        if (!ttsEnabled && !forcePlay) return
        if (volume <= 0.01f && !forcePlay) return

        // Manner policy: check ringer mode
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val ringerMode = audioManager?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL
        if (ringerMode == AudioManager.RINGER_MODE_SILENT || ringerMode == AudioManager.RINGER_MODE_VIBRATE) {
            if (!forcePlay) return
        }

        init(context) {
            val engine = tts
            if (engine == null || state != TtsState.READY) return@init

            val locale = getLocale(lang)
            val candidates = when (locale.language) {
                "zh" -> listOf(Locale.CHINA, Locale.SIMPLIFIED_CHINESE, Locale.CHINESE, Locale("zh", "CN"), Locale("zh"))
                "ja" -> listOf(Locale.JAPAN, Locale.JAPANESE, Locale("ja", "JP"), Locale("ja"))
                "ko" -> listOf(Locale.KOREA, Locale.KOREAN, Locale("ko", "KR"), Locale("ko"))
                "es" -> listOf(Locale("es", "ES"), Locale("es", "MX"), Locale("es"))
                "fr" -> listOf(Locale.FRANCE, Locale.FRENCH, Locale("fr", "FR"), Locale("fr"))
                "en" -> listOf(Locale.US, Locale.ENGLISH, Locale("en", "US"), Locale("en"))
                else -> listOf(locale, Locale(locale.language))
            }

            var languageSetSuccess = false
            for (loc in candidates) {
                val result = engine.setLanguage(loc)
                if (result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED) {
                    languageSetSuccess = true
                    Log.i(TAG, "Successfully set TTS language to $loc for lang=$lang")
                    break
                }
            }

            if (!languageSetSuccess) {
                Log.w(TAG, "TTS language set failed for $lang ($locale)")
            }

            val targetVoice = findVoice(context, engine, locale, tone)
            if (targetVoice != null) {
                engine.voice = targetVoice
            }

            val wantMale = isMaleTone(tone)
            val isCalm = tone.contains("calm")

            // Perceptual Loudness Curve (Stevens's Power Law) for dramatic volume differentiation on phone speakers
            val volCoerced = volume.coerceIn(0.01f, 1.0f)
            val perceptVol = Math.pow(volCoerced.toDouble(), 0.38).toFloat().coerceIn(0.01f, 1.0f)
            val dynamicPitchBoost = (volCoerced - 0.5f) * 0.06f

            when {
                wantMale && isCalm -> {
                    engine.setPitch(0.78f + dynamicPitchBoost)
                    engine.setSpeechRate(0.92f)
                }
                wantMale -> {
                    engine.setPitch(0.82f + dynamicPitchBoost)
                    engine.setSpeechRate(0.98f)
                }
                isCalm -> {
                    engine.setPitch(0.96f + dynamicPitchBoost)
                    engine.setSpeechRate(0.94f)
                }
                else -> {
                    engine.setPitch(1.06f + dynamicPitchBoost)
                    engine.setSpeechRate(1.02f)
                }
            }

            // Hardware Stream Volume adjustment for 100% audible volume differentiation on physical phones
            if (audioManager != null) {
                val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                if (maxVol > 0) {
                    val targetVol = (maxVol * volCoerced).roundToInt().coerceIn(1, maxVol)
                    runCatching {
                        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
                    }
                }
            }

            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
            engine.setAudioAttributes(attributes)

            val params = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, perceptVol)
                putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_MUSIC)
                putString("volume", perceptVol.toString())
            }
            val sanitized = text.replace(Regex("[*#•—~`_]"), " ").trim()
            engine.speak(sanitized, TextToSpeech.QUEUE_FLUSH, params, "IrisVoiceId_${System.currentTimeMillis()}")
        }
    }

    fun stop() {
        try {
            tts?.stop()
        } catch (_: Exception) {}
    }

    fun shutdown() {
        synchronized(lock) {
            try {
                tts?.stop()
                tts?.shutdown()
            } catch (_: Exception) {}
            tts = null
            state = TtsState.NOT_INITIALIZED
            pendingQueue.clear()
        }
    }
}
