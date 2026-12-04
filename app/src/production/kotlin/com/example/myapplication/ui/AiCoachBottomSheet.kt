package com.example.myapplication.ui

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.ai.ChatMessage
import com.example.myapplication.ai.GeminiNanoCoachManager
import com.example.myapplication.data.IrisVoiceManager
import com.example.myapplication.data.PreferencesManager
import com.example.myapplication.session.AppLocalization
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiCoachBottomSheet(
    currentFatigueScore: Int,
    lang: String,
    onNavigateToGym: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { PreferencesManager(context) }
    var ttsMuted by remember { mutableStateOf(!prefs.isTtsEnabled) }
    val scope = rememberCoroutineScope()
    val messages = remember { mutableStateListOf<ChatMessage>() }
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()

    fun saveHistory() {
        GeminiNanoCoachManager.saveChatHistory(context, messages.toList())
    }

    DisposableEffect(Unit) {
        onDispose {
            IrisVoiceManager.stop()
        }
    }

    LaunchedEffect(Unit) {
        val savedMessages = GeminiNanoCoachManager.loadChatHistory(context)
        if (savedMessages.isNotEmpty()) {
            messages.addAll(savedMessages)
            kotlinx.coroutines.delay(100L)
            if (messages.size > 0) {
                listState.scrollToItem(messages.size - 1)
            }
        } else {
            val welcomeMsg = AppLocalization.get(lang, "buddy_chat_welcome")
            messages.add(ChatMessage("coach", welcomeMsg))
            saveHistory()
        }
        if (!ttsMuted && messages.isNotEmpty()) {
            IrisVoiceManager.speak(context, messages.last().message, lang, prefs.aiTone, prefs.isTtsEnabled)
        }
    }

    // Auto-scroll to bottom when new messages arrive
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    fun send(questionStr: String = input) {
        val question = questionStr.trim()
        if (question.isEmpty() || busy) return
        IrisVoiceManager.stop()
        input = ""
        messages.add(ChatMessage("user", question))
        busy = true
        saveHistory()
        scope.launch {
            val answer = GeminiNanoCoachManager.getCoachResponse(question, currentFatigueScore, tone = prefs.aiTone, lang = lang)
            messages.add(ChatMessage("coach", answer))
            saveHistory()
            busy = false
            if (!ttsMuted) {
                IrisVoiceManager.speak(context, answer, lang, prefs.aiTone, prefs.isTtsEnabled, forcePlay = true)
            }
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = {
            IrisVoiceManager.stop()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = Color(0xFF161B20),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        modifier = Modifier.fillMaxHeight(0.85f).imePadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(imageVector = Icons.Rounded.Visibility, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(AppLocalization.get(lang, "buddy_chat_title"), fontWeight = FontWeight.Bold, color = Color.White)
                }

                Row {
                    IconButton(onClick = {
                        ttsMuted = !ttsMuted
                        prefs.isTtsEnabled = !ttsMuted
                        if (ttsMuted) {
                            IrisVoiceManager.stop()
                        } else {
                            messages.lastOrNull { it.sender == "coach" }?.let { lastMsg ->
                                IrisVoiceManager.speak(context, lastMsg.message, lang, prefs.aiTone, prefs.isTtsEnabled, forcePlay = true)
                            }
                        }
                    }) {
                        Icon(
                            imageVector = if (ttsMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "TTS Toggle",
                            tint = if (ttsMuted) Color.Gray else MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = {
                        IrisVoiceManager.stop()
                        scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
                    }) {
                        Icon(imageVector = Icons.Rounded.Close, contentDescription = "Close", tint = Color.Gray)
                    }
                }
            }

            HorizontalDivider(color = Color(0xFF2C3238))

            // 2. Chat Stream
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(vertical = 16.dp)
            ) {
                items(messages, key = { it.hashCode() }) { message ->
                    ChatBubbleItem(
                        message = message,
                        lang = lang,
                        onInlineTrainingClick = {
                            IrisVoiceManager.stop()
                            onDismiss()
                            onNavigateToGym()
                        }
                    )
                }
                if (busy) {
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            // 3. Quick Prompt Chips
            QuickPromptChips(lang = lang, onChipClick = { send(it) })

            // 4. Input Bar & Disclaimer
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1B2026))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it.take(600) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp, max = 120.dp),
                        placeholder = { Text(AppLocalization.get(lang, "buddy_chat_hint"), fontSize = 14.sp) },
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color(0xFF232A31),
                            unfocusedContainerColor = Color(0xFF232A31),
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        enabled = !busy,
                        maxLines = 4
                    )

                    IconButton(
                        onClick = { send() },
                        enabled = !busy && input.isNotBlank(),
                        modifier = Modifier
                            .size(48.dp)
                            .background(if (input.isNotBlank()) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.4f), CircleShape)
                    ) {
                        Icon(imageVector = Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", tint = Color.Black)
                    }
                }

                Text(
                    text = AppLocalization.get(lang, "buddy_chat_disclaimer"),
                    fontSize = 10.sp,
                    color = Color(0xFF7A828A),
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
        }
    }
}
