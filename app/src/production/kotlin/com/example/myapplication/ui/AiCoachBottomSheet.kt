package com.example.myapplication.ui

import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.myapplication.BuildConfig
import com.example.myapplication.ai.ChatMessage
import com.example.myapplication.ai.GeminiNanoCoachManager
import com.example.myapplication.data.IrisVoiceManager
import com.example.myapplication.data.PreferencesManager
import com.example.myapplication.session.AppLocalization
import kotlinx.coroutines.launch

/**
 * Jitter-Free AI Eye Coach Chat Sheet (v2.3)
 * - Uses a dedicated bottom-docked Dialog container with drag-to-dismiss strictly isolated
 *   to the top handle bar so rapid upward/downward scrolling in the chat LazyColumn NEVER
 *   fights ModalBottomSheet AnchoredDraggable overscroll physics.
 */
@Composable
fun AiCoachBottomSheet(
    currentFatigueScore: Int,
    lang: String,
    onNavigateToGym: () -> Unit,
    onNavigateToPursuit: () -> Unit = onNavigateToGym,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val prefs = remember { PreferencesManager(context) }
    var ttsMuted by remember { mutableStateOf(!prefs.isTtsEnabled) }
    val scope = rememberCoroutineScope()
    val messages = remember { mutableStateListOf<ChatMessage>() }
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var downloadingModel by remember { mutableStateOf(false) }
    var headerLumiState by remember { mutableStateOf(LumiState.HAPPY_POP) }
    var aiModelState by remember { mutableStateOf(GeminiNanoCoachManager.ModelState.UNKNOWN) }
    var showReportDialog by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val dragOffsetY = remember { Animatable(0f) }
    val dismissThresholdPx = with(density) { 120.dp.toPx() }
    var initialLoaded by remember { mutableStateOf(false) }

    fun saveHistory() {
        GeminiNanoCoachManager.saveChatHistory(context, messages.toList())
    }

    fun closeSheet() {
        IrisVoiceManager.stop()
        onDismiss()
    }

    DisposableEffect(Unit) {
        onDispose {
            IrisVoiceManager.stop()
        }
    }

    LaunchedEffect(Unit) {
        aiModelState = GeminiNanoCoachManager.checkAvailability(context)
        prefs.lumiInteractionCount++
        val firstMet = prefs.lumiFirstMetTimestamp
        val daysTogether = (((System.currentTimeMillis() - firstMet) / (1000 * 60 * 60 * 24)) + 1).coerceAtLeast(1)
        val isUpdated = prefs.checkAndTriggerUpdateWelcome(BuildConfig.VERSION_CODE)

        val savedMessages = GeminiNanoCoachManager.loadChatHistory(context)
        if (savedMessages.isNotEmpty()) {
            messages.addAll(savedMessages)
            if (isUpdated) {
                val updateMsg = AppLocalization.get(lang, "buddy_chat_update_welcome").format(daysTogether)
                messages.add(ChatMessage("coach", updateMsg))
                saveHistory()
            }
            if (messages.isNotEmpty()) {
                listState.scrollToItem(messages.size - 1)
            }
        } else {
            val welcomeMsg = AppLocalization.get(lang, "buddy_chat_welcome")
            messages.add(ChatMessage("coach", welcomeMsg))
            saveHistory()
        }
        initialLoaded = true
        if (!ttsMuted && messages.isNotEmpty()) {
            val lastRawMsg = messages.last().message
            val (_, cleanTts) = GeminiNanoCoachManager.parseActionTag(lastRawMsg)
            IrisVoiceManager.speak(context, cleanTts, lang, prefs.aiTone, prefs.isTtsEnabled, forcePlay = false)
        }
    }

    LaunchedEffect(messages.size) {
        if (initialLoaded && messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    fun handleLocalFontCommand(raw: String): String? {
        val q = raw.lowercase()
        val wantsReset = listOf(
            "기본 글씨", "원래 글씨", "원래 크기", "글씨 보통", "폰트 보통", "기본 크기",
            "default font", "normal font", "reset font", "normal text",
            "元のサイズ", "標準の文字", "tamaño normal", "fuente normal",
            "默认字体", "恢复字体", "taille normale", "police normale"
        ).any { q.contains(it) }
        val wantsBigger = listOf(
            "글씨 크", "글자 크", "폰트 크", "크게 해", "글씨 키", "글자 키", "폰트 키", "안 보여", "글씨가 작",
            "bigger font", "larger font", "bigger text", "larger text", "increase font", "make text bigger",
            "文字を大き", "字を大きく", "フォントを大き",
            "letra más grande", "texto más grande", "texto grande", "fuente grande",
            "字体大", "字大", "放大字体", "字体调大",
            "texte plus grand", "police plus grande", "agrandir le texte"
        ).any { q.contains(it) }
        val wantsSmaller = listOf(
            "글씨 작", "글자 작", "폰트 작", "작게 해", "글씨 줄", "글자 줄", "폰트 줄",
            "smaller font", "smaller text", "decrease font", "make text smaller",
            "文字を小さ", "字を小さく", "フォントを小さ",
            "letra más pequeña", "texto pequeño", "fuente pequeña",
            "字体小", "字小", "缩小字体", "字体调小",
            "texte plus petit", "police plus petite", "réduire le texte"
        ).any { q.contains(it) }

        return when {
            wantsReset -> {
                val step = com.example.myapplication.data.AppFontScaleManager.setStep(
                    context,
                    com.example.myapplication.data.AppFontScaleStep.NORMAL
                )
                headerLumiState = LumiState.HAPPY_POP
                AppLocalization.get(lang, "lumi_font_changed_reply_fmt").format(
                    AppLocalization.get(lang, step.labelKey),
                    step.percentLabel
                )
            }
            wantsBigger -> {
                val (step, changed) = com.example.myapplication.data.AppFontScaleManager.stepUp(context)
                headerLumiState = LumiState.CHEER
                if (changed) {
                    AppLocalization.get(lang, "lumi_font_changed_reply_fmt").format(
                        AppLocalization.get(lang, step.labelKey),
                        step.percentLabel
                    )
                } else {
                    AppLocalization.get(lang, "lumi_font_already_max_reply")
                }
            }
            wantsSmaller -> {
                val (step, changed) = com.example.myapplication.data.AppFontScaleManager.stepDown(context)
                headerLumiState = LumiState.HAPPY_POP
                if (changed) {
                    AppLocalization.get(lang, "lumi_font_changed_reply_fmt").format(
                        AppLocalization.get(lang, step.labelKey),
                        step.percentLabel
                    )
                } else {
                    AppLocalization.get(lang, "lumi_font_already_min_reply")
                }
            }
            else -> null
        }
    }

    fun send(questionStr: String = input) {
        val question = questionStr.trim()
        if (question.isEmpty() || busy) return
        IrisVoiceManager.stop()
        input = ""
        messages.add(ChatMessage("user", question))

        // Instant local command handling for 6-language font-size adjustments!
        val instantFontReply = handleLocalFontCommand(question)
        if (instantFontReply != null) {
            messages.add(ChatMessage("coach", instantFontReply))
            saveHistory()
            if (!ttsMuted) {
                IrisVoiceManager.speak(context, instantFontReply, lang, prefs.aiTone, prefs.isTtsEnabled, forcePlay = false)
            }
            return
        }

        busy = true
        headerLumiState = LumiState.ANALYZE
        saveHistory()
        scope.launch {
            val rawAnswer = GeminiNanoCoachManager.getCoachResponse(question, currentFatigueScore, tone = prefs.aiTone, lang = lang)
            val (actionState, cleanAnswer) = GeminiNanoCoachManager.parseActionTag(rawAnswer)
            headerLumiState = actionState
            messages.add(ChatMessage("coach", cleanAnswer))
            saveHistory()
            busy = false
            if (!ttsMuted) {
                IrisVoiceManager.speak(context, cleanAnswer, lang, prefs.aiTone, prefs.isTtsEnabled, forcePlay = false)
            }
        }
    }

    Dialog(
        onDismissRequest = { closeSheet() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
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
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .fillMaxHeight(0.88f)
                    .imePadding()
                    .graphicsLayer {
                        translationY = dragOffsetY.value.coerceAtLeast(0f)
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {} // Consume backdrop click inside sheet
                    ),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 16.dp
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Dedicated Top Drag Handle Zone ONLY (downward pull closes cleanly; upward swipe clamped to 0!)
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

                    // 1. Header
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
                            LumiAvatarCanvas(
                                lumiState = headerLumiState,
                                batteryScore = currentFatigueScore,
                                isWearingGlasses = true,
                                avatarSizeDp = 46.dp
                            )
                            Column {
                                Text(
                                    text = AppLocalization.get(lang, "buddy_chat_title"),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = AppLocalization.get(lang, "buddy_chat_sub"),
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = {
                                ttsMuted = !ttsMuted
                                prefs.isTtsEnabled = !ttsMuted
                                if (ttsMuted) {
                                    IrisVoiceManager.stop()
                                } else if (messages.isNotEmpty()) {
                                    val (_, cleanTts) = GeminiNanoCoachManager.parseActionTag(messages.last().message)
                                    IrisVoiceManager.speak(context, cleanTts, lang, prefs.aiTone, ttsEnabled = true, forcePlay = false)
                                }
                            }) {
                                Icon(
                                    imageVector = if (ttsMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = AppLocalization.get(lang, "pro_tts_switch_label"),
                                    tint = if (ttsMuted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(onClick = { closeSheet() }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = AppLocalization.get(lang, "btn_close"),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // On-device AI Model Status Strip (borderless tonal info strip)
                    val statusKey = when (aiModelState) {
                        GeminiNanoCoachManager.ModelState.AVAILABLE -> "ai_status_gemini_nano_active"
                        GeminiNanoCoachManager.ModelState.DOWNLOADABLE -> "ai_status_downloadable"
                        GeminiNanoCoachManager.ModelState.DOWNLOADING -> "ai_status_downloading"
                        else -> "ai_status_local_fallback"
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = AppLocalization.get(lang, statusKey),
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
                                Text(AppLocalization.get(lang, "ai_download_btn"), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // 2. Chat Stream — Owns 100% of vertical scroll gestures (Zero jitter!)
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        contentPadding = PaddingValues(vertical = 14.dp)
                    ) {
                        items(messages, key = { it.id }) { message ->
                            val (_, cleanMsgText) = GeminiNanoCoachManager.parseActionTag(message.message)
                            ChatBubbleItem(
                                message = message.copy(message = cleanMsgText),
                                lang = lang,
                                onInlineTrainingClick = {
                                    closeSheet()
                                    onNavigateToGym()
                                },
                                onInlinePursuitClick = {
                                    closeSheet()
                                    onNavigateToPursuit()
                                }
                            )
                        }
                        if (busy) {
                            item {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(24.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    // 3. Quick Prompt Chips
                    QuickPromptChips(lang = lang, onChipClick = { send(it) })

                    // 4. Theme-Aware Input Bar with Navigation Bar Padding
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = input,
                                onValueChange = { input = it.take(600) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp, max = 120.dp),
                                placeholder = { Text(AppLocalization.get(lang, "buddy_chat_hint"), fontSize = 14.sp) },
                                shape = RoundedCornerShape(24.dp),
                                enabled = !busy,
                                maxLines = 4
                            )

                            val canSend = !busy && input.isNotBlank()
                            IconButton(
                                onClick = { send() },
                                enabled = canSend,
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(
                                        if (canSend) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                        CircleShape
                                    )
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = AppLocalization.get(lang, "cheer_send_btn_short"),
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
                                text = AppLocalization.get(lang, "buddy_chat_disclaimer"),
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
                                    text = AppLocalization.get(lang, "ai_report_btn"),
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

    if (showReportDialog) {
        val lastCoachMsg = messages.lastOrNull { it.sender == "coach" }?.message.orEmpty()
        AiResponseReportDialog(
            tr = { key -> AppLocalization.get(lang, key) },
            onHideOnly = {
                showReportDialog = false
                messages.removeAll { it.sender == "coach" && it.message == lastCoachMsg }
                saveHistory()
                Toast.makeText(context, AppLocalization.get(lang, "ai_report_submitted_toast"), Toast.LENGTH_SHORT).show()
            },
            onSendEmail = { reason ->
                showReportDialog = false
                openAiReportEmail(
                    context = context,
                    reason = reason,
                    excerpt = lastCoachMsg,
                    fallbackMessage = AppLocalization.get(lang, "settings_feedback_no_app")
                )
            },
            onDismiss = { showReportDialog = false }
        )
    }
}
