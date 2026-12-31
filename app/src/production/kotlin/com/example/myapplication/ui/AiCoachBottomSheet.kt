package com.example.myapplication.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.ui.res.painterResource
import com.example.myapplication.R
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Help
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.myapplication.BuildConfig
import com.example.myapplication.ai.ChatMessage
import com.example.myapplication.ai.GeminiNanoCoachManager
import com.example.myapplication.ai.LumiAction
import com.example.myapplication.ai.LumiActionRouter
import com.example.myapplication.data.AppFontScaleManager
import com.example.myapplication.data.AppFontScaleStep
import com.example.myapplication.data.IrisVoiceManager
import com.example.myapplication.data.PreferencesManager
import com.example.myapplication.data.ProfileAvatarManager
import com.example.myapplication.data.ScreenTimeManager
import com.example.myapplication.data.SnowmanGalleryManager
import com.example.myapplication.service.IrisBuddyOverlayService
import com.example.myapplication.session.AppLocalization
import com.example.myapplication.session.GuidedSessionViewModel
import com.example.myapplication.ui.theme.AppColorTone
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private data class QuickActionChipSpec(
    val labelKey: String,
    val icon: ImageVector,
    val action: () -> LumiAction
)

private fun speechLocaleTagFor(lang: String): String = when (AppLocalization.resolveEffectiveLang(lang)) {
    "ko" -> "ko-KR"
    "ja" -> "ja-JP"
    "es" -> "es-ES"
    "zh" -> "zh-CN"
    "fr" -> "fr-FR"
    else -> "en-US"
}

/**
 * Voice-First AI Eye Coach Action Concierge Sheet (v3.0)
 * - Dedicated bottom-docked Dialog with handle-isolated drag-to-dismiss (zero scroll jitter).
 * - 1-Tap Voice Microphone with live RMS equalizer, partial speech preview, and dual-path STT fallback.
 * - Inline Voice Volume Slider (0..100%) synced with IrisVoiceManager.
 * - Executes 14+ app functions directly via 6-language voice/text commands or 1-tap Quick Action Ribbon.
 */
@Composable
fun AiCoachBottomSheet(
    sessionModel: GuidedSessionViewModel,
    currentFatigueScore: Int,
    lang: String,
    onStartRest: () -> Unit,
    onNavigateToGym: (Int) -> Unit,
    onNavigateToPursuit: (Int) -> Unit,
    onOpenEyeClarityCheck: () -> Unit,
    onOpenCheerTab: () -> Unit,
    onOpenQuickProfile: () -> Unit,
    onOpenPaywall: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val prefs = remember { PreferencesManager(context) }
    var ttsVolume by remember { mutableFloatStateOf(prefs.lumiTtsVolume) }
    var ttsMuted by remember { mutableStateOf(!prefs.isTtsEnabled || ttsVolume <= 0.01f) }
    var showVolumeBar by remember { mutableStateOf(true) }

    val scope = rememberCoroutineScope()
    val messages = remember { mutableStateListOf<ChatMessage>() }
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var downloadingModel by remember { mutableStateOf(false) }
    var headerLumiState by remember { mutableStateOf(LumiState.HAPPY_POP) }
    var aiModelState by remember { mutableStateOf(GeminiNanoCoachManager.ModelState.UNKNOWN) }
    var showReportDialog by remember { mutableStateOf(false) }

    // Voice STT state
    var isListening by remember { mutableStateOf(false) }
    var partialTranscript by remember { mutableStateOf("") }
    var voiceRmsLevel by remember { mutableFloatStateOf(0.2f) }
    var speechRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }

    // Active 3D Partner ID for chat bubbles
    LaunchedEffect(Unit) {
        SnowmanGalleryManager.init(context)
        ProfileAvatarManager.init(context)
    }
    val selectedPartnerId by ProfileAvatarManager.selectedZodiacId.collectAsState()
    val collectedFriends by SnowmanGalleryManager.collectionList.collectAsState()
    val unlockedPartnerIds = remember(collectedFriends) { ProfileAvatarManager.unlockedZodiacIds(collectedFriends) }
    val activePartnerId = ProfileAvatarManager.resolveEffectiveZodiacId(selectedPartnerId, unlockedPartnerIds)

    val listState = rememberLazyListState()
    val dragOffsetY = remember { Animatable(0f) }
    val dismissThresholdPx = with(density) { 120.dp.toPx() }
    var initialLoaded by remember { mutableStateOf(false) }

    val tr: (String) -> String = { key -> AppLocalization.get(lang, key) }

    fun speakIfAllowed(text: String, forcePlay: Boolean = false) {
        if (ttsMuted || ttsVolume <= 0.01f) return
        val (_, cleanTts) = GeminiNanoCoachManager.parseActionTag(text)
        IrisVoiceManager.speak(
            context = context,
            text = cleanTts,
            lang = lang,
            tone = prefs.aiTone,
            ttsEnabled = true,
            forcePlay = forcePlay,
            volume = ttsVolume
        )
    }

    fun stopInlineSpeech() {
        isListening = false
        partialTranscript = ""
        voiceRmsLevel = 0.2f
        runCatching { speechRecognizer?.stopListening() }
        runCatching { speechRecognizer?.destroy() }
        speechRecognizer = null
    }

    fun saveHistory() {
        GeminiNanoCoachManager.saveChatHistory(context, messages.toList())
    }

    fun closeSheet() {
        stopInlineSpeech()
        IrisVoiceManager.stop()
        onDismiss()
    }

    DisposableEffect(Unit) {
        onDispose {
            stopInlineSpeech()
            IrisVoiceManager.stop()
        }
    }

    fun appendCoachReply(reply: String, state: LumiState = LumiState.HAPPY_POP, speak: Boolean = true) {
        headerLumiState = state
        messages.add(ChatMessage("coach", reply))
        saveHistory()
        if (speak) speakIfAllowed(reply)
    }

    fun launchWithDelay(action: () -> Unit) {
        scope.launch {
            delay(520L)
            stopInlineSpeech()
            onDismiss()
            action()
        }
    }

    fun executeAction(action: LumiAction, addUserEchoLabel: String? = null) {
        if (!addUserEchoLabel.isNullOrBlank()) {
            messages.add(ChatMessage("user", addUserEchoLabel))
        }
        when (action) {
            LumiAction.StartRest30s -> {
                appendCoachReply(tr("lumi_reply_start_rest"), LumiState.CHEER)
                launchWithDelay { onStartRest() }
            }
            is LumiAction.StartFocusShift -> {
                val replyKey = if (action.modeIndex == 1) "lumi_reply_start_blink" else "lumi_reply_start_focus"
                appendCoachReply(tr(replyKey), LumiState.SPARKLE)
                launchWithDelay { onNavigateToGym(action.modeIndex) }
            }
            is LumiAction.StartSmoothPursuit -> {
                appendCoachReply(tr("lumi_reply_start_pursuit"), LumiState.SPARKLE)
                launchWithDelay { onNavigateToPursuit(action.modeIndex) }
            }
            LumiAction.OpenEyeClarityCheck -> {
                appendCoachReply(tr("lumi_reply_open_clarity"), LumiState.ANALYZE)
                launchWithDelay { onOpenEyeClarityCheck() }
            }
            is LumiAction.ChangeFontScale -> {
                val reply = when (action.direction) {
                    LumiAction.FontDirection.RESET -> {
                        val step = AppFontScaleManager.setStep(context, AppFontScaleStep.NORMAL)
                        tr("lumi_font_changed_reply_fmt").format(tr(step.labelKey), step.percentLabel)
                    }
                    LumiAction.FontDirection.UP -> {
                        val (step, changed) = AppFontScaleManager.stepUp(context)
                        if (changed) tr("lumi_font_changed_reply_fmt").format(tr(step.labelKey), step.percentLabel)
                        else tr("lumi_font_already_max_reply")
                    }
                    LumiAction.FontDirection.DOWN -> {
                        val (step, changed) = AppFontScaleManager.stepDown(context)
                        if (changed) tr("lumi_font_changed_reply_fmt").format(tr(step.labelKey), step.percentLabel)
                        else tr("lumi_font_already_min_reply")
                    }
                }
                appendCoachReply(reply, LumiState.CHEER)
            }
            is LumiAction.ChangeColorTone -> {
                val idx = AppColorTone.entries.indexOf(action.tone)
                val toneLabel = tr(action.tone.labelKey)
                if (sessionModel.entitlementManager.isColorToneUnlocked(idx)) {
                    sessionModel.selectColorTone(action.tone)
                    appendCoachReply(tr("lumi_reply_tone_changed_fmt").format(toneLabel), LumiState.SPARKLE)
                } else {
                    appendCoachReply(tr("lumi_reply_tone_locked_fmt").format(toneLabel), LumiState.ANALYZE)
                    launchWithDelay { onOpenPaywall() }
                }
            }
            is LumiAction.ChangeLanguage -> {
                sessionModel.setLanguage(action.langCode)
                val nativeName = when (action.langCode) {
                    "ko" -> "한국어"
                    "ja" -> "日本語"
                    "es" -> "Español"
                    "zh" -> "中文"
                    "fr" -> "Français"
                    else -> "English"
                }
                val newReply = AppLocalization.get(action.langCode, "lumi_reply_lang_changed_fmt").format(nativeName)
                headerLumiState = LumiState.SPARKLE
                messages.add(ChatMessage("coach", newReply))
                saveHistory()
                if (!ttsMuted && ttsVolume > 0.01f) {
                    IrisVoiceManager.speak(
                        context = context,
                        text = newReply,
                        lang = action.langCode,
                        tone = prefs.aiTone,
                        ttsEnabled = true,
                        forcePlay = false,
                        volume = ttsVolume
                    )
                }
            }
            is LumiAction.ToggleOutingMode -> {
                if (action.enable) {
                    if (IrisBuddyOverlayService.canDrawOverlays(context)) {
                        prefs.isLumiOutingEnabled = true
                        IrisBuddyOverlayService.start(context)
                        appendCoachReply(tr("lumi_reply_outing_on"), LumiState.CHEER)
                    } else {
                        appendCoachReply(tr("lumi_reply_outing_perm"), LumiState.ANALYZE)
                        IrisBuddyOverlayService.openOverlayPermissionSettings(context)
                    }
                } else {
                    prefs.isLumiOutingEnabled = false
                    IrisBuddyOverlayService.stop(context)
                    appendCoachReply(tr("lumi_reply_outing_off"), LumiState.HAPPY_POP)
                }
            }
            is LumiAction.ChangeVoiceVolume -> {
                when (action.direction) {
                    LumiAction.VolumeDirection.MUTE -> {
                        ttsMuted = true
                        prefs.isTtsEnabled = false
                        IrisVoiceManager.stop()
                        appendCoachReply(tr("lumi_volume_muted_reply"), LumiState.HAPPY_POP, speak = false)
                    }
                    LumiAction.VolumeDirection.UNMUTE -> {
                        if (ttsVolume < 0.25f) ttsVolume = 0.75f
                        ttsMuted = false
                        prefs.isTtsEnabled = true
                        prefs.lumiTtsVolume = ttsVolume
                        val pct = (ttsVolume * 100).roundToInt()
                        appendCoachReply(tr("lumi_volume_unmuted_reply_fmt").format(pct), LumiState.CHEER, speak = true)
                    }
                    LumiAction.VolumeDirection.UP -> {
                        ttsVolume = (ttsVolume + 0.2f).coerceIn(0.15f, 1.0f)
                        ttsMuted = false
                        prefs.isTtsEnabled = true
                        prefs.lumiTtsVolume = ttsVolume
                        val pct = (ttsVolume * 100).roundToInt()
                        appendCoachReply(tr("lumi_volume_changed_reply_fmt").format(pct), LumiState.HAPPY_POP, speak = true)
                    }
                    LumiAction.VolumeDirection.DOWN -> {
                        ttsVolume = (ttsVolume - 0.2f).coerceIn(0.15f, 1.0f)
                        ttsMuted = false
                        prefs.isTtsEnabled = true
                        prefs.lumiTtsVolume = ttsVolume
                        val pct = (ttsVolume * 100).roundToInt()
                        appendCoachReply(tr("lumi_volume_changed_reply_fmt").format(pct), LumiState.HAPPY_POP, speak = true)
                    }
                }
            }
            is LumiAction.ChangeVoiceTone -> {
                prefs.aiTone = if (action.calm) "calm" else "friendly"
                val key = if (action.calm) "lumi_tone_calm_reply" else "lumi_tone_friendly_reply"
                appendCoachReply(tr(key), LumiState.HAPPY_POP)
            }
            LumiAction.ShowLiveBriefing -> {
                val stats = sessionModel.eyeBatteryStats
                val batteryStr = if (stats.eyeHealthScore >= 0) "${stats.eyeHealthScore}%" else tr("not_measured")
                val screenTimeStr = sessionModel.screenTimeResult?.let {
                    ScreenTimeManager.formatScreenTime(it, lang)
                } ?: tr("not_measured")
                val fgMinutes = (sessionModel.screenTimeResult as? com.example.myapplication.data.ScreenTimeQueryResult.Success)?.minutes ?: 0
                val totalCare = stats.restCount + stats.miniGameCount
                val advice = when {
                    stats.eyeHealthScore in 0..64 -> tr("lumi_reply_briefing_need_rest")
                    totalCare == 0 || fgMinutes >= 60 -> tr("lumi_reply_briefing_zero_care")
                    else -> tr("lumi_reply_briefing_good")
                }
                val reply = tr("lumi_reply_briefing_fmt").format(
                    batteryStr,
                    screenTimeStr,
                    stats.restCount,
                    stats.miniGameCount,
                    advice
                )
                appendCoachReply(
                    reply,
                    if (stats.eyeHealthScore in 0..64 || totalCare == 0 || fgMinutes >= 60) LumiState.ANALYZE else LumiState.CHEER
                )
            }
            LumiAction.OpenCheerTab -> {
                appendCoachReply(tr("lumi_reply_open_cheer"), LumiState.CHEER)
                launchWithDelay { onOpenCheerTab() }
            }
            LumiAction.OpenQuickProfile -> {
                appendCoachReply(tr("lumi_reply_open_profile"), LumiState.SPARKLE)
                launchWithDelay { onOpenQuickProfile() }
            }
            LumiAction.OpenPaywall -> {
                appendCoachReply(tr("lumi_reply_open_pro"), LumiState.SPARKLE)
                launchWithDelay { onOpenPaywall() }
            }
        }
    }

    fun postFeatureExplanation(action: LumiAction) {
        val key = when (action) {
            LumiAction.StartRest30s -> "lumi_explain_rest"
            LumiAction.ShowLiveBriefing -> "lumi_explain_briefing"
            is LumiAction.StartFocusShift -> "lumi_explain_focus"
            is LumiAction.StartSmoothPursuit -> "lumi_explain_pursuit"
            LumiAction.OpenEyeClarityCheck -> "lumi_explain_clarity"
            is LumiAction.ToggleOutingMode -> "lumi_explain_outing"
            is LumiAction.ChangeFontScale -> "lumi_explain_font"
            LumiAction.OpenQuickProfile -> "lumi_explain_profile"
            LumiAction.OpenCheerTab -> "lumi_explain_cheer"
            else -> "lumi_explain_rest"
        }
        val text = tr(key)
        val msg = ChatMessage("coach", text, targetAction = action)
        messages.add(msg)
        saveHistory()
        speakIfAllowed(text)
    }

    fun executeDirectLaunch(action: LumiAction) {
        stopInlineSpeech()
        IrisVoiceManager.stop()
        if (action == LumiAction.ShowLiveBriefing) {
            // Keep sheet open so user can read the generated live briefing inside chat
            executeAction(LumiAction.ShowLiveBriefing)
            return
        }
        closeSheet()
        when (action) {
            LumiAction.StartRest30s -> onStartRest()
            is LumiAction.StartFocusShift -> onNavigateToGym(action.modeIndex)
            is LumiAction.StartSmoothPursuit -> onNavigateToPursuit(action.modeIndex)
            LumiAction.OpenEyeClarityCheck -> onOpenEyeClarityCheck()
            LumiAction.ShowLiveBriefing -> Unit
            is LumiAction.ToggleOutingMode -> {
                if (action.enable) {
                    if (IrisBuddyOverlayService.canDrawOverlays(context)) {
                        prefs.isLumiOutingEnabled = true
                        IrisBuddyOverlayService.start(context)
                        Toast.makeText(context, tr("lumi_outing_started_toast"), Toast.LENGTH_SHORT).show()
                    } else {
                        IrisBuddyOverlayService.openOverlayPermissionSettings(context)
                    }
                } else {
                    prefs.isLumiOutingEnabled = false
                    IrisBuddyOverlayService.stop(context)
                    Toast.makeText(context, tr("lumi_outing_stopped_toast"), Toast.LENGTH_SHORT).show()
                }
            }
            is LumiAction.ChangeFontScale -> {
                val step = AppFontScaleManager.setStep(context, AppFontScaleStep.LARGE)
                Toast.makeText(context, tr("font_scale_changed_toast_fmt").format(tr(step.labelKey), step.percentLabel), Toast.LENGTH_SHORT).show()
            }
            LumiAction.OpenQuickProfile -> onOpenQuickProfile()
            LumiAction.OpenCheerTab -> onOpenCheerTab()
            LumiAction.OpenPaywall -> onOpenPaywall()
            else -> onStartRest()
        }
    }

    fun send(promptOverride: String? = null) {
        val text = (promptOverride ?: input).trim()
        if (text.isEmpty() || busy) return
        stopInlineSpeech()
        if (promptOverride == null) input = ""
        messages.add(ChatMessage("user", text))
        saveHistory()

        // 1. Instant on-device 6-language Action Concierge Router (handles 14+ app functions!)
        val routedAction = LumiActionRouter.parse(text)
        if (routedAction != null) {
            executeAction(routedAction)
            return
        }

        // 2. Conversational Gemini Nano / Smart Local Wellness Coach
        busy = true
        headerLumiState = LumiState.ANALYZE
        scope.launch {
            val stats = sessionModel.eyeBatteryStats
            val screenTimeStr = sessionModel.screenTimeResult?.let {
                ScreenTimeManager.formatScreenTime(it, lang)
            }.orEmpty()
            val sevenDayAvg = (sessionModel.records.size / 7f)
            val statusContext = GeminiNanoCoachManager.buildDeviceAndHabitContextLine(
                context = context,
                batteryScore = stats.eyeHealthScore,
                screenTimeStr = screenTimeStr,
                restCount = stats.restCount,
                trainingCount = stats.miniGameCount,
                sevenDayAvgActions = sevenDayAvg,
                lang = lang
            )
            val rawResponse = GeminiNanoCoachManager.getCoachResponse(
                context = context,
                userQuery = text,
                currentFatigueScore = currentFatigueScore,
                tone = prefs.aiTone,
                lang = lang,
                recentMessages = messages.toList(),
                statusContextLine = statusContext
            )
            val (parsedState, cleanAnswer) = GeminiNanoCoachManager.parseActionTag(rawResponse)
            headerLumiState = parsedState
            messages.add(ChatMessage("coach", rawResponse))
            saveHistory()
            busy = false
            speakIfAllowed(cleanAnswer)
        }
    }

    // Fallback system Voice Input sheet (works even when offline SpeechRecognizer packs aren't installed!)
    val systemSpeechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        isListening = false
        partialTranscript = ""
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotBlank()) {
                send(spoken)
            }
        }
    }

    fun launchSystemVoiceFallback() {
        try {
            val localeTag = speechLocaleTagFor(lang)
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
                putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
                putExtra(RecognizerIntent.EXTRA_PROMPT, tr("lumi_mic_listening"))
            }
            systemSpeechLauncher.launch(intent)
        } catch (_: Exception) {
            Toast.makeText(context, tr("lumi_mic_not_available"), Toast.LENGTH_SHORT).show()
        }
    }

    fun startInlineVoiceInput() {
        IrisVoiceManager.stop()
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            launchSystemVoiceFallback()
            return
        }
        stopInlineSpeech()
        try {
            val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    isListening = true
                    headerLumiState = LumiState.PEEK
                }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {
                    voiceRmsLevel = ((rmsdB + 2f) / 12f).coerceIn(0.15f, 1.0f)
                }
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {
                    voiceRmsLevel = 0.25f
                }
                override fun onError(error: Int) {
                    stopInlineSpeech()
                    // Fallback to system voice recognition dialog on ANY error (missing offline language pack, network, timeout, etc.)
                    launchSystemVoiceFallback()
                }
                override fun onResults(results: Bundle?) {
                    val spoken = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    stopInlineSpeech()
                    if (spoken.isNotBlank()) {
                        send(spoken)
                    } else {
                        launchSystemVoiceFallback()
                    }
                }
                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    if (partial.isNotBlank()) {
                        partialTranscript = partial
                    }
                }
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            val localeTag = speechLocaleTagFor(lang)
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            speechRecognizer = recognizer
            isListening = true
            partialTranscript = ""
            recognizer.startListening(intent)
        } catch (_: Exception) {
            stopInlineSpeech()
            launchSystemVoiceFallback()
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startInlineVoiceInput()
        } else {
            Toast.makeText(context, tr("lumi_mic_perm_needed"), Toast.LENGTH_LONG).show()
        }
    }

    fun onMicButtonClicked() {
        if (isListening) {
            stopInlineSpeech()
            return
        }
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            startInlineVoiceInput()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    var lastSpokenMessageId by remember { mutableStateOf("") }

    val speakNewMessageIfAllowed: (ChatMessage) -> Unit = { msg ->
        if (msg.id != lastSpokenMessageId) {
            lastSpokenMessageId = msg.id
            speakIfAllowed(msg.message)
        }
    }

    LaunchedEffect(Unit) {
        aiModelState = GeminiNanoCoachManager.checkAvailability(context)
        prefs.lumiInteractionCount++
        val firstMet = prefs.lumiFirstMetTimestamp
        val daysTogether = (((System.currentTimeMillis() - firstMet) / (1000 * 60 * 60 * 24)) + 1).coerceAtLeast(1)
        val isUpdated = prefs.checkAndTriggerUpdateWelcome(BuildConfig.VERSION_CODE)

        val savedMessages = GeminiNanoCoachManager.loadChatHistory(context)
        val todayStr = java.time.LocalDate.now().toString()
        val isFirstOpenToday = prefs.lastDailyLumiBriefingDate != todayStr

        if (savedMessages.isNotEmpty()) {
            messages.addAll(savedMessages)
            if (isUpdated) {
                val updateMsg = tr("buddy_chat_update_welcome").format(daysTogether)
                messages.add(ChatMessage("coach", updateMsg))
                saveHistory()
            }
        } else {
            val welcomeMsg = tr("buddy_chat_welcome")
            messages.add(ChatMessage("coach", welcomeMsg))
            saveHistory()
        }

        if (isFirstOpenToday) {
            prefs.lastDailyLumiBriefingDate = todayStr
            val batteryPct = sessionModel.currentBatteryPercent
            val screenTime = sessionModel.currentScreenTimeText
            val restCnt = sessionModel.todayRestCount
            val workoutCnt = sessionModel.todayWorkoutCount
            val fgMinutes = (sessionModel.screenTimeResult as? com.example.myapplication.data.ScreenTimeQueryResult.Success)?.minutes ?: 0
            val briefingText = if (restCnt + workoutCnt == 0 || fgMinutes >= 60) {
                tr("lumi_reply_briefing_fmt").format(
                    if (batteryPct >= 0) "$batteryPct%" else tr("not_measured"),
                    screenTime,
                    restCnt,
                    workoutCnt,
                    tr("lumi_reply_briefing_zero_care")
                )
            } else {
                tr("lumi_first_open_briefing_fmt").format(
                    batteryPct,
                    screenTime,
                    restCnt,
                    workoutCnt
                )
            }
            val briefingMsg = ChatMessage("coach", briefingText)
            messages.add(briefingMsg)
            saveHistory()
            speakNewMessageIfAllowed(briefingMsg)
        } else {
            messages.lastOrNull()?.let { lastMsg ->
                lastSpokenMessageId = lastMsg.id
            }
        }

        initialLoaded = true
        if (messages.isNotEmpty()) {
            listState.scrollToItem(messages.size - 1)
        }
    }

    LaunchedEffect(messages.size) {
        if (initialLoaded && messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    val quickActions = remember(lang) {
        listOf(
            QuickActionChipSpec("lumi_act_clarity", Icons.Rounded.Visibility) { LumiAction.OpenEyeClarityCheck },
            QuickActionChipSpec("lumi_act_focus", Icons.Rounded.CenterFocusStrong) { LumiAction.StartFocusShift(-1) },
            QuickActionChipSpec("lumi_act_pursuit", Icons.Rounded.AllInclusive) { LumiAction.StartSmoothPursuit(-1) },
            QuickActionChipSpec("lumi_act_briefing", Icons.Rounded.AutoAwesome) { LumiAction.ShowLiveBriefing },
            QuickActionChipSpec("lumi_act_outing", Icons.Rounded.PictureInPictureAlt) {
                val currentlyOn = IrisBuddyOverlayService.isRunning.value || prefs.isLumiOutingEnabled
                LumiAction.ToggleOutingMode(!currentlyOn)
            },
            QuickActionChipSpec("lumi_act_font", Icons.Rounded.FormatSize) { LumiAction.ChangeFontScale(LumiAction.FontDirection.UP) },
            QuickActionChipSpec("lumi_act_profile", Icons.Rounded.Palette) { LumiAction.OpenQuickProfile },
            QuickActionChipSpec("lumi_act_cheer", Icons.Rounded.Favorite) { LumiAction.OpenCheerTab }
        )
    }

    Dialog(
        onDismissRequest = { closeSheet() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        AppScaledDensity {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.52f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { closeSheet() }
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .fillMaxHeight(0.90f)
                    .imePadding()
                    .graphicsLayer {
                        translationY = dragOffsetY.value.coerceAtLeast(0f)
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 16.dp
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Dedicated Top Drag Handle Zone ONLY (zero scroll jitter!)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(Unit) {
                                detectVerticalDragGestures(
                                    onDragEnd = {
                                        if (dragOffsetY.value >= dismissThresholdPx) {
                                            closeSheet()
                                        } else {
                                            scope.launch {
                                                dragOffsetY.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = 420f))
                                            }
                                        }
                                    },
                                    onDragCancel = {
                                        scope.launch {
                                            dragOffsetY.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = 420f))
                                        }
                                    },
                                    onVerticalDrag = { change, dragAmount ->
                                        change.consume()
                                        val next = (dragOffsetY.value + dragAmount).coerceAtLeast(0f)
                                        scope.launch { dragOffsetY.snapTo(next) }
                                    }
                                )
                            }
                            .padding(top = 10.dp, bottom = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(38.dp)
                                .height(4.dp)
                                .background(
                                    MaterialTheme.colorScheme.outlineVariant,
                                    RoundedCornerShape(999.dp)
                                )
                        )
                    }

                    // 1. Header with Active 3D Partner + Smart Glasses + Volume Toggle + Close
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            val doctorScale by androidx.compose.animation.core.animateFloatAsState(
                                targetValue = when (headerLumiState) {
                                    LumiState.HAPPY_POP -> 1.08f
                                    LumiState.ANALYZE -> 1.04f
                                    else -> 1.0f
                                },
                                animationSpec = spring(dampingRatio = 0.55f, stiffness = 360f),
                                label = "doctor_lumi_scale"
                            )
                            androidx.compose.foundation.Image(
                                painter = painterResource(id = R.drawable.lumi_doctor_3d),
                                contentDescription = tr("buddy_chat_title"),
                                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                                modifier = Modifier
                                    .height(58.dp)
                                    .widthIn(min = 38.dp, max = 46.dp)
                                    .graphicsLayer(scaleX = doctorScale, scaleY = doctorScale)
                            )
                            Column {
                                Text(
                                    text = tr("buddy_chat_title"),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = tr("buddy_chat_sub"),
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    val helpIntro = tr("lumi_help_guide_intro")
                                    val helpMsg = ChatMessage("coach", helpIntro)
                                    messages.add(helpMsg)
                                    saveHistory()
                                    speakNewMessageIfAllowed(helpMsg)
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Help,
                                    contentDescription = tr("lumi_help_btn"),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            IconButton(
                                onClick = {
                                    ttsMuted = !ttsMuted
                                    prefs.isTtsEnabled = !ttsMuted
                                    if (ttsMuted) {
                                        IrisVoiceManager.stop()
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = if (ttsMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = tr("lumi_volume_label"),
                                    tint = if (ttsMuted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(onClick = { closeSheet() }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = tr("btn_close"),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // Actionable Offline AI Model Download Banner (shown only when download needed/in progress)
                    if (aiModelState == GeminiNanoCoachManager.ModelState.DOWNLOADABLE ||
                        aiModelState == GeminiNanoCoachManager.ModelState.DOWNLOADING
                    ) {
                        val statusKey = if (aiModelState == GeminiNanoCoachManager.ModelState.DOWNLOADING) {
                            "ai_status_downloading"
                        } else {
                            "ai_status_downloadable"
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                                .padding(horizontal = 16.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = tr(statusKey),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            if (aiModelState == GeminiNanoCoachManager.ModelState.DOWNLOADABLE && !downloadingModel) {
                                TextButton(
                                    onClick = {
                                        downloadingModel = true
                                        aiModelState = GeminiNanoCoachManager.ModelState.DOWNLOADING
                                        scope.launch {
                                            aiModelState = GeminiNanoCoachManager.downloadModel(context)
                                            downloadingModel = false
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(tr("ai_download_btn"), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // 2. Chat Stream — Owns 100% of vertical scroll gestures (Zero jitter!)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            contentPadding = PaddingValues(vertical = 14.dp)
                        ) {
                            items(count = messages.size, key = { messages[it].id }) { index ->
                                val message = messages[index]
                                val currentDayKey = if (message.timestampMs > 0L) chatDateDayKey(message.timestampMs) else ""
                                val prevDayKey = if (index > 0 && messages[index - 1].timestampMs > 0L) {
                                    chatDateDayKey(messages[index - 1].timestampMs)
                                } else {
                                    ""
                                }
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (currentDayKey.isNotEmpty() && (index == 0 || currentDayKey != prevDayKey)) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 2.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                                            ) {
                                                Text(
                                                    text = formatChatDateHeader(message.timestampMs, lang),
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                    val (_, cleanMsgText) = GeminiNanoCoachManager.parseActionTag(message.message)
                                    ChatBubbleItem(
                                        message = message.copy(message = cleanMsgText),
                                        lang = lang,
                                        partnerThemeId = activePartnerId,
                                        onActionClick = { action ->
                                            executeDirectLaunch(action)
                                        },
                                        onExplainRequested = { action ->
                                            postFeatureExplanation(action)
                                        }
                                    )
                                }
                            }
                            if (busy) {
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.Start,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        ZodiacFaceAvatar(themeId = activePartnerId, size = 30.dp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(16.dp),
                                                    strokeWidth = 2.dp,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = tr("coach_thinking_label"),
                                                    fontSize = 12.5.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        IrisScrollMoreOverlay(
                            listState = listState,
                            fadeColor = MaterialTheme.colorScheme.surface,
                            bottomPadding = 6.dp
                        )
                    }

                    // 3. Zero-Scroll 1-Tap Quick Action Chips Bar
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .padding(vertical = 6.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(quickActions) { spec ->
                            AssistChip(
                                onClick = {
                                    val action = spec.action()
                                    executeAction(action, addUserEchoLabel = tr(spec.labelKey))
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = spec.icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                },
                                label = {
                                    Text(
                                        text = tr(spec.labelKey),
                                        fontSize = 12.sp,
                                        maxLines = 1
                                    )
                                }
                            )
                        }
                    }

                    // 3.5 Live Listening Equalizer Banner (visible while talking to Lumi!)
                    AnimatedVisibility(visible = isListening) {
                        LumiVoiceListeningBanner(
                            prompt = if (partialTranscript.isNotBlank()) partialTranscript else tr("lumi_mic_listening"),
                            rmsLevel = voiceRmsLevel,
                            stopCd = tr("lumi_mic_stop_cd"),
                            onStop = { stopInlineSpeech() }
                        )
                    }

                    // 4. Voice-First Input Bar: Prominent 1-Tap Mic + TextField + Send
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .navigationBarsPadding()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Prominent 1-Tap Easy Speak Microphone Button
                            val micPulse = rememberInfiniteTransition(label = "micPulse")
                            val micScale by micPulse.animateFloat(
                                initialValue = 1f,
                                targetValue = if (isListening) 1.12f else 1f,
                                animationSpec = infiniteRepeatable(
                                    tween(550, easing = FastOutSlowInEasing),
                                    RepeatMode.Reverse
                                ),
                                label = "micScale"
                            )
                            Surface(
                                onClick = { onMicButtonClicked() },
                                enabled = !busy,
                                shape = CircleShape,
                                color = if (isListening) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                shadowElevation = 3.dp,
                                modifier = Modifier
                                    .size(50.dp)
                                    .graphicsLayer {
                                        scaleX = micScale
                                        scaleY = micScale
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                        contentDescription = if (isListening) tr("lumi_mic_stop_cd") else tr("lumi_mic_tap_cd"),
                                        tint = if (isListening) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = input,
                                onValueChange = { input = it.take(600) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp, max = 120.dp),
                                placeholder = { Text(tr("buddy_chat_hint"), fontSize = 13.5.sp) },
                                shape = RoundedCornerShape(24.dp),
                                enabled = !busy,
                                maxLines = 4
                            )

                            val canSend = !busy && input.isNotBlank()
                            IconButton(
                                onClick = { send() },
                                enabled = canSend,
                                modifier = Modifier
                                    .size(46.dp)
                                    .background(
                                        if (canSend) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                        CircleShape
                                    )
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = tr("cheer_send_btn_short"),
                                    tint = if (canSend) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tr("buddy_chat_disclaimer"),
                                fontSize = 10.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = { showReportDialog = true },
                                enabled = messages.any { it.sender == "coach" },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) {
                                Text(
                                    text = tr("ai_report_btn"),
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
        }
    }

    if (showReportDialog) {
        val lastCoachMsg = messages.lastOrNull { it.sender == "coach" }?.message.orEmpty()
        AiResponseReportDialog(
            tr = tr,
            onHideOnly = {
                showReportDialog = false
                messages.removeAll { it.sender == "coach" && it.message == lastCoachMsg }
                saveHistory()
                Toast.makeText(context, tr("ai_report_submitted_toast"), Toast.LENGTH_SHORT).show()
            },
            onSendEmail = { reason ->
                showReportDialog = false
                openAiReportEmail(
                    context = context,
                    reason = reason,
                    excerpt = lastCoachMsg,
                    fallbackMessage = tr("settings_feedback_no_app")
                )
            },
            onDismiss = { showReportDialog = false }
        )
    }
}

@Composable
private fun LumiVoiceListeningBanner(
    prompt: String,
    rmsLevel: Float,
    stopCd: String,
    onStop: () -> Unit
) {
    val waveAnim = rememberInfiniteTransition(label = "voiceWave")
    val phase by waveAnim.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(650, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "wavePhase"
    )

    Surface(
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.9f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Animated 4-bar voice waveform synced with live RMS level
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.height(22.dp)
            ) {
                listOf(0.55f, 1.0f, 0.75f, 0.9f).forEachIndexed { idx, weight ->
                    val dynamic = ((if (idx % 2 == 0) phase else 1f - phase) * 0.5f + rmsLevel * 0.65f)
                        .coerceIn(0.22f, 1.0f)
                    Box(
                        modifier = Modifier
                            .width(3.5.dp)
                            .height((6f + 16f * dynamic * weight).dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(MaterialTheme.colorScheme.error)
                    )
                }
            }
            Text(
                text = prompt,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onErrorContainer,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onStop, modifier = Modifier.size(28.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stopCd,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
