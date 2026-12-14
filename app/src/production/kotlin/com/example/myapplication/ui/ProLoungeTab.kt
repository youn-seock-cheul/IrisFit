package com.example.myapplication.ui

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.R
import com.example.myapplication.model.PlanType
import com.example.myapplication.session.GuidedSessionViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProSubscriptionTab(
    sessionModel: GuidedSessionViewModel,
    modifier: Modifier = Modifier,
    onOpenPaywall: () -> Unit = {},
    onOpenCompanionGroup: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    val subscriptionState by sessionModel.entitlementManager.subscriptionState.collectAsState()
    val isUnlocked = subscriptionState.isUnlocked

    var showAiChatDialog by remember { mutableStateOf(false) }
    var showFatigueReportDialog by remember { mutableStateOf(false) }
    var showCameraExamDialog by remember { mutableStateOf(false) }
    var showArchiveDialog by remember { mutableStateOf(false) }

    var fatigueReportText by remember { mutableStateOf("") }
    var isGeneratingReport by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .padding(20.dp)
            .verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        IrisScreenHeader(sessionModel.tr("pro_tab_title"), sessionModel.tr("pro_tab_sub").format(subscriptionState.trialDaysRemaining))

        // ① Current Plan Status Banner
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IrisPill(
                        text = when (subscriptionState.planType) {
                            PlanType.FAMILY_HOST -> sessionModel.tr("pro_host_active")
                            PlanType.FAMILY_MEMBER -> sessionModel.tr("pro_member_active")
                            PlanType.FREE_TRIAL -> sessionModel.tr("pro_trial_badge")
                            PlanType.EXPIRED, PlanType.FREE -> sessionModel.tr("pro_free_badge")
                        }
                    )
                    Icon(
                        imageVector = Icons.Rounded.WorkspacePremium,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Text(
                    text = when (subscriptionState.planType) {
                        PlanType.FREE_TRIAL -> sessionModel.tr("pro_pass_welcome_title").format(subscriptionState.trialDaysRemaining)
                        PlanType.FAMILY_HOST, PlanType.FAMILY_MEMBER -> sessionModel.tr("pro_pass_active_title")
                        PlanType.EXPIRED, PlanType.FREE -> sessionModel.tr("pro_pass_free_title")
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = when (subscriptionState.planType) {
                        PlanType.FREE_TRIAL -> sessionModel.tr("pro_pass_welcome_sub")
                        PlanType.FAMILY_HOST, PlanType.FAMILY_MEMBER -> sessionModel.tr("pro_pass_active_sub").format("2026-12-31")
                        PlanType.EXPIRED, PlanType.FREE -> sessionModel.tr("pro_pass_free_sub")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (subscriptionState.planType != PlanType.FAMILY_HOST && subscriptionState.planType != PlanType.FAMILY_MEMBER) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = onOpenPaywall,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text(
                            text = if (subscriptionState.planType == PlanType.FREE_TRIAL) sessionModel.tr("pro_pass_subscribe_ahead") else sessionModel.tr("pro_pass_upgrade_btn"),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // ② Pro VIP Toolkit Grid (4 Key Features)
        IrisSectionLabel(sessionModel.tr("pro_features_title"))

        val toolkits = listOf(
            Triple(Icons.Rounded.AutoAwesome, sessionModel.tr("pro_toolkit_buddy_title"), sessionModel.tr("pro_toolkit_buddy_sub")),
            Triple(Icons.Rounded.Insights, sessionModel.tr("pro_toolkit_report_title"), sessionModel.tr("pro_toolkit_report_sub")),
            Triple(Icons.Rounded.QueryStats, sessionModel.tr("pro_toolkit_archive_title"), sessionModel.tr("pro_toolkit_archive_sub")),
            Triple(Icons.Rounded.GroupAdd, sessionModel.tr("pro_toolkit_companion_title"), sessionModel.tr("pro_toolkit_companion_sub"))
        )

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ProToolkitCard(
                    icon = toolkits[0].first,
                    title = toolkits[0].second,
                    subtitle = toolkits[0].third,
                    isUnlocked = true,
                    onClick = { showAiChatDialog = true },
                    modifier = Modifier.weight(1f)
                )
                ProToolkitCard(
                    icon = toolkits[1].first,
                    title = toolkits[1].second,
                    subtitle = toolkits[1].third,
                    isUnlocked = isUnlocked,
                    onClick = {
                        if (isUnlocked) {
                            showFatigueReportDialog = true
                            isGeneratingReport = true
                            scope.launch {
                                fatigueReportText = com.example.myapplication.ai.GeminiNanoCoachManager.generate24hFatigueReport(
                                    context = context,
                                    dangerMinutes = 15,
                                    warningMinutes = 40,
                                    cautionMinutes = 80,
                                    optimalMinutes = 180,
                                    currentBattery = sessionModel.eyeBatteryStats.eyeHealthScore,
                                    tone = sessionModel.tr("pro_tone_friendly"),
                                    lang = sessionModel.currentLang
                                )
                                isGeneratingReport = false
                            }
                        } else {
                            Toast.makeText(context, sessionModel.tr("pro_trial_locked_badge"), Toast.LENGTH_SHORT).show()
                            onOpenPaywall()
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ProToolkitCard(
                    icon = toolkits[2].first,
                    title = toolkits[2].second,
                    subtitle = toolkits[2].third,
                    isUnlocked = isUnlocked,
                    onClick = {
                        if (isUnlocked) {
                            showArchiveDialog = true
                        } else {
                            Toast.makeText(context, sessionModel.tr("pro_trial_locked_badge"), Toast.LENGTH_SHORT).show()
                            onOpenPaywall()
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                ProToolkitCard(
                    icon = toolkits[3].first,
                    title = toolkits[3].second,
                    subtitle = toolkits[3].third,
                    isUnlocked = isUnlocked,
                    onClick = {
                        if (isUnlocked) {
                            onOpenCompanionGroup()
                        } else {
                            Toast.makeText(context, sessionModel.tr("pro_trial_locked_badge"), Toast.LENGTH_SHORT).show()
                            onOpenPaywall()
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    // =========================================================================
    // DIALOGS FOR VIP TOOLKITS
    // =========================================================================

    // Toolkit ① AI Eye Friend (Iris Buddy) Control Dialog
    if (showAiChatDialog) {
        val prefs = remember { com.example.myapplication.data.PreferencesManager(context) }
        var overlayEnabled by remember { mutableStateOf(prefs.shareBattery) }
        var ttsEnabled by remember { mutableStateOf(prefs.isTtsEnabled) }
        var currentTone by remember { mutableStateOf(prefs.aiTone) }

        AlertDialog(
            onDismissRequest = { showAiChatDialog = false },
            icon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text(sessionModel.tr("pro_toolkit_buddy_title"), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(sessionModel.tr("pro_toolkit_buddy_sub"), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    // Overlay Switch Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(sessionModel.tr("pro_overlay_switch_label"), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Switch(checked = overlayEnabled, onCheckedChange = {
                            overlayEnabled = it
                            prefs.shareBattery = it
                        })
                    }

                    // TTS Switch Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(sessionModel.tr("pro_tts_switch_label"), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Switch(checked = ttsEnabled, onCheckedChange = { 
                            ttsEnabled = it
                            prefs.isTtsEnabled = it
                        })
                    }

                    // [PM 수정 지시] AI 코치 음성 선택 (4가지 통합 단일 선택 구조)
                    Text(sessionModel.tr("voice_select_title"), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(sessionModel.tr("voice_select_sub"), fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        // 1. 여성 · 친근하고 밝은 말투
                        FilterChip(
                            selected = currentTone == "friendly",
                            onClick = { 
                                currentTone = "friendly"
                                prefs.aiTone = "friendly"
                                com.example.myapplication.data.IrisVoiceManager.speak(context, sessionModel.tr("voice_preview_female_friendly"), sessionModel.currentLang, "friendly", ttsEnabled = true, forcePlay = true)
                            },
                            label = { Text(sessionModel.tr("voice_female_friendly"), fontSize = 12.sp) }
                        )
                        // 2. 여성 · 차분하고 전문적인 말투
                        FilterChip(
                            selected = currentTone == "calm",
                            onClick = { 
                                currentTone = "calm"
                                prefs.aiTone = "calm"
                                com.example.myapplication.data.IrisVoiceManager.speak(context, sessionModel.tr("voice_preview_female_calm"), sessionModel.currentLang, "calm", ttsEnabled = true, forcePlay = true)
                            },
                            label = { Text(sessionModel.tr("voice_female_calm"), fontSize = 12.sp) }
                        )
                        // 3. 남성 · 친근하고 밝은 말투
                        FilterChip(
                            selected = currentTone == "friendly_male",
                            onClick = { 
                                currentTone = "friendly_male"
                                prefs.aiTone = "friendly_male"
                                com.example.myapplication.data.IrisVoiceManager.speak(context, sessionModel.tr("voice_preview_male_friendly"), sessionModel.currentLang, "friendly_male", ttsEnabled = true, forcePlay = true)
                            },
                            label = { Text(sessionModel.tr("voice_male_friendly"), fontSize = 12.sp) }
                        )
                        // 4. 남성 · 차분하고 전문적인 말투
                        FilterChip(
                            selected = currentTone == "calm_male",
                            onClick = { 
                                currentTone = "calm_male"
                                prefs.aiTone = "calm_male"
                                com.example.myapplication.data.IrisVoiceManager.speak(context, sessionModel.tr("voice_preview_male_calm"), sessionModel.currentLang, "calm_male", ttsEnabled = true, forcePlay = true)
                            },
                            label = { Text(sessionModel.tr("voice_male_calm"), fontSize = 12.sp) }
                        )
                    }

                    // [PM 수정 지시] 실제 설치된 음성 확인 및 사용자 매핑 UI
                    var availableVoices by remember { mutableStateOf<List<android.speech.tts.Voice>>(emptyList()) }
                    var currentEngine by remember { mutableStateOf("") }
                    var mappedVoiceName by remember(currentTone, sessionModel.currentLang) { 
                        mutableStateOf(com.example.myapplication.data.IrisVoiceManager.getMappedVoice(context, currentTone, sessionModel.currentLang))
                    }
                    val previewStates = remember { mutableStateMapOf<String, com.example.myapplication.data.PreviewState>() }

                    LaunchedEffect(Unit) {
                        com.example.myapplication.data.IrisVoiceManager.setPreviewStateListener { voiceName, state ->
                            previewStates[voiceName] = state
                        }
                    }

                    LaunchedEffect(sessionModel.currentLang) {
                        com.example.myapplication.data.IrisVoiceManager.getAvailableVoices(context, sessionModel.currentLang) { voices, engineName ->
                            availableVoices = voices
                            currentEngine = engineName
                        }
                    }

                    if (availableVoices.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("기기에 설치된 한국어 Voice 목록", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text("선택된 프로필에 연결할 음성을 미리 들어보고 선택하세요.", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 240.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            availableVoices.forEach { voice ->
                                val isMapped = mappedVoiceName == voice.name
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = if (isMapped) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(text = "이름/ID: ${voice.name}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        Text(text = "엔진: $currentEngine | Locale: ${voice.locale}", fontSize = 11.sp)
                                        Text(text = "네트워크: ${if (voice.isNetworkConnectionRequired) "필요" else "불필요"}", fontSize = 11.sp)
                                        
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                            val previewState = previewStates[voice.name]
                                            val hasPreviewed = previewState == com.example.myapplication.data.PreviewState.DONE
                                            val isPreviewing = previewState == com.example.myapplication.data.PreviewState.STARTED
                                            val isError = previewState == com.example.myapplication.data.PreviewState.ERROR
                                            
                                            TextButton(onClick = {
                                                // Reset state on start
                                                previewStates[voice.name] = com.example.myapplication.data.PreviewState.STARTED
                                                com.example.myapplication.data.IrisVoiceManager.previewVoice(context, voice.name, currentEngine, voice.locale.toString(), "이 음성으로 미리듣기 중입니다.")
                                            }) {
                                                Text(if (isPreviewing) "듣는 중..." else if (isError) "실패/재시도" else "미리듣기")
                                            }
                                            
                                            TextButton(
                                                onClick = {
                                                    com.example.myapplication.data.IrisVoiceManager.setMappedVoice(context, currentTone, sessionModel.currentLang, voice.name, currentEngine, voice.locale.toString())
                                                    mappedVoiceName = voice.name
                                                    val previewText = when(currentTone) {
                                                        "friendly" -> sessionModel.tr("voice_preview_female_friendly")
                                                        "calm" -> sessionModel.tr("voice_preview_female_calm")
                                                        "friendly_male" -> sessionModel.tr("voice_preview_male_friendly")
                                                        else -> sessionModel.tr("voice_preview_male_calm")
                                                    }
                                                    com.example.myapplication.data.IrisVoiceManager.speak(context, previewText, sessionModel.currentLang, currentTone, ttsEnabled = true, forcePlay = true)
                                                },
                                                enabled = hasPreviewed || isMapped
                                            ) {
                                                Text(if (isMapped) "연결됨" else if (hasPreviewed) "프로필에 연결" else "듣기 전 연결불가")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("기기에 설치된 한국어 Voice가 없습니다. TTS 설정을 확인하세요.", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showAiChatDialog = false },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(sessionModel.tr("pro_open_chat_btn"), fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // Toolkit ② 24h AI Eye Fatigue Deep Report Dialog
    if (showFatigueReportDialog) {
        AlertDialog(
            onDismissRequest = { showFatigueReportDialog = false },
            icon = { Icon(Icons.Rounded.Insights, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text(sessionModel.tr("pro_report_dialog_title"), fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 350.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isGeneratingReport) {
                        Box(modifier = Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    } else {
                        Text(
                            text = fatigueReportText,
                            fontSize = 13.5.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 20.sp
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showFatigueReportDialog = false }) {
                    Text(sessionModel.tr("btn_close"))
                }
            }
        )
    }

    if (showCameraExamDialog) {
        CameraEyeExamDialog(
            sessionModel = sessionModel,
            onDismiss = { showCameraExamDialog = false }
        )
    }
}

@Composable
private fun ProToolkitCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    isUnlocked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                if (!isUnlocked) {
                    IrisPill("PRO")
                }
            }
            Text(text = title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(text = subtitle, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}
