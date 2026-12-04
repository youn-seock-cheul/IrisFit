package com.example.myapplication.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.myapplication.ai.ChatMessage
import com.example.myapplication.ai.GeminiNanoCoachManager
import com.example.myapplication.data.IrisVoiceManager
import com.example.myapplication.data.PreferencesManager
import kotlinx.coroutines.launch

@Composable
fun AiCoachChatDialog(
    currentFatigueScore: Int,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { PreferencesManager(context) }
    var ttsMuted by remember { mutableStateOf(!prefs.isTtsEnabled) }
    val scope = rememberCoroutineScope()
    val messages = remember { mutableStateListOf<ChatMessage>() }
    var modelState by remember { mutableStateOf(GeminiNanoCoachManager.ModelState.UNKNOWN) }
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("기기에서 Gemini Nano 지원 여부를 확인하고 있습니다.") }

    DisposableEffect(Unit) {
        onDispose {
            IrisVoiceManager.stop()
        }
    }

    LaunchedEffect(Unit) {
        modelState = GeminiNanoCoachManager.checkAvailability(context)
        statusText = when (modelState) {
            GeminiNanoCoachManager.ModelState.AVAILABLE -> "Gemini Nano 사용 가능 · 답변은 기기 내에서 생성됩니다."
            GeminiNanoCoachManager.ModelState.DOWNLOADABLE -> "이 기기는 지원됩니다. 최초 1회 모델 다운로드가 필요합니다."
            GeminiNanoCoachManager.ModelState.DOWNLOADING -> "모델 다운로드가 진행 중입니다."
            GeminiNanoCoachManager.ModelState.UNAVAILABLE -> "기기가 Gemini Nano를 지원하지 않아 스마트 로컬 AI 페르소나 엔진으로 작동합니다."
            else -> "AICore 상태를 확인하지 못했습니다. 기기 업데이트 후 다시 확인해 주세요."
        }
        val welcomeMsg = "안녕하세요. 저는 IrisFit AI 생활습관 코치입니다. 증상에 대한 진단이 아닌 일반적인 눈 건강 관리 정보를 안내합니다."
        messages.add(ChatMessage("coach", welcomeMsg))
        if (!ttsMuted) {
            IrisVoiceManager.speak(context, welcomeMsg, "ko", prefs.aiTone, prefs.isTtsEnabled)
        }
    }

    fun send() {
        val question = input.trim()
        if (question.isEmpty() || busy) return
        IrisVoiceManager.stop()
        input = ""
        messages.add(ChatMessage("user", question))
        busy = true
        scope.launch {
            val answer = GeminiNanoCoachManager.getCoachResponse(question, currentFatigueScore, tone = prefs.aiTone, lang = "ko")
            messages.add(ChatMessage("coach", answer))
            busy = false
            if (!ttsMuted) {
                IrisVoiceManager.speak(context, answer, "ko", prefs.aiTone, prefs.isTtsEnabled, forcePlay = true)
            }
        }
    }

    AlertDialog(
        onDismissRequest = {
            IrisVoiceManager.stop()
            onDismiss()
        },
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("IrisFit AI 눈 친구", fontWeight = FontWeight.Bold)
                IconButton(onClick = {
                    ttsMuted = !ttsMuted
                    prefs.isTtsEnabled = !ttsMuted
                    if (ttsMuted) {
                        IrisVoiceManager.stop()
                    } else {
                        messages.lastOrNull { it.sender == "coach" }?.let { lastMsg ->
                            IrisVoiceManager.speak(context, lastMsg.message, "ko", prefs.aiTone, prefs.isTtsEnabled, forcePlay = true)
                        }
                    }
                }) {
                    Icon(
                        imageVector = if (ttsMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                        contentDescription = "TTS Toggle",
                        tint = if (ttsMuted) Color.Gray else MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(statusText, style = MaterialTheme.typography.bodySmall)
                if (modelState == GeminiNanoCoachManager.ModelState.DOWNLOADABLE) {
                    Button(
                        enabled = !busy,
                        onClick = {
                            busy = true
                            scope.launch {
                                modelState = GeminiNanoCoachManager.downloadModel(context) { downloaded, total ->
                                    statusText = if (total > 0L) "모델 다운로드 시작 (${total / 1_000_000} MB)" else "모델 다운로드 중 (${downloaded / 1_000_000} MB)"
                                }
                                statusText = if (modelState == GeminiNanoCoachManager.ModelState.AVAILABLE) "Gemini Nano 준비 완료 · 기기 내에서 답변합니다." else "모델 다운로드에 실패했습니다. 네트워크와 AICore 상태를 확인해 주세요."
                                busy = false
                            }
                        }
                    ) { Text("Gemini Nano 모델 다운로드") }
                } else if (modelState == GeminiNanoCoachManager.ModelState.ERROR) {
                    TextButton(enabled = !busy, onClick = {
                        busy = true
                        scope.launch {
                            modelState = GeminiNanoCoachManager.checkAvailability(context)
                            statusText = when (modelState) {
                                GeminiNanoCoachManager.ModelState.AVAILABLE -> "Gemini Nano 사용 가능 · 기기 내에서 답변합니다."
                                GeminiNanoCoachManager.ModelState.DOWNLOADABLE -> "모델 다운로드가 필요합니다."
                                GeminiNanoCoachManager.ModelState.UNAVAILABLE -> "스마트 로컬 AI 페르소나 엔진으로 작동 중입니다."
                                else -> "AICore 상태를 다시 확인하지 못했습니다."
                            }
                            busy = false
                        }
                    }) { Text("지원 상태 다시 확인") }
                }
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(messages, key = { it.hashCode() }) { message ->
                        Text(
                            text = (if (message.sender == "user") "나: " else "코치: ") + message.message,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                if (busy) CircularProgressIndicator()
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it.take(600) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("눈 건강 관련 질문") },
                    enabled = !busy,
                    maxLines = 3
                )
                Button(onClick = { send() }, enabled = !busy && input.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                    Text("질문 보내기")
                }
                Text("참고: 앱 점수와 AI 답변은 의료 진단이 아닙니다. 갑작스러운 시력 변화나 심한 통증은 즉시 진료받으세요.", style = MaterialTheme.typography.labelSmall)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                IrisVoiceManager.stop()
                onDismiss()
            }) { Text("닫기") }
        }
    )
}
