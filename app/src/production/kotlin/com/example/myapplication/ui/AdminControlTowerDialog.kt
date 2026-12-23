package com.example.myapplication.ui

import android.widget.Toast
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.myapplication.BuildConfig
import com.example.myapplication.R
import com.example.myapplication.admin.AdminManager
import com.example.myapplication.data.GlobalCheerManager
import com.example.myapplication.session.GuidedSessionViewModel

@Composable
fun AdminPasswordDialog(
    onDismissRequest: () -> Unit,
    onAuthenticated: () -> Unit
) {
    val context = LocalContext.current
    var inputPassword by remember { mutableStateOf("") }
    var lockoutText by remember { mutableStateOf(AdminManager.getLockoutRemainingText()) }

    LaunchedEffect(Unit) {
        while (true) {
            lockoutText = AdminManager.getLockoutRemainingText()
            kotlinx.coroutines.delay(1000L)
        }
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .widthIn(max = 420.dp)
                .wrapContentHeight(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_ms_lock),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "관리자 비밀번호 검증",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (lockoutText != null) {
                    Surface(
                        color = Color(0xFFFF5252).copy(alpha = 0.15f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "비밀번호 5회 오입력으로 차단되었습니다.\n($lockoutText)",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFF5252),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = inputPassword,
                        onValueChange = { inputPassword = it },
                        placeholder = { Text("관리자 암호를 입력하세요", fontSize = 12.sp) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )

                    if (BuildConfig.DEBUG) {
                        TextButton(
                            onClick = { inputPassword = "IrisFit@2026!" },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("QA 테스트 암호 자동 입력 (IrisFit@2026!)", fontSize = 11.sp)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismissRequest,
                        modifier = Modifier.weight(1f).height(44.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("취소", fontSize = 13.sp)
                    }

                    Button(
                        onClick = {
                            val (success, msg) = AdminManager.verifyPassword(inputPassword)
                            if (success) {
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                onAuthenticated()
                            } else {
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        },
                        enabled = lockoutText == null && inputPassword.isNotBlank(),
                        modifier = Modifier.weight(1f).height(44.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("확인", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun AdminControlTowerDialog(
    sessionModel: GuidedSessionViewModel,
    onOpenOnboardingSwipe: () -> Unit = {},
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    var showClearConfirmDialog by remember { mutableStateOf(false) }
    var pendingQueueSize by remember { mutableIntStateOf(GlobalCheerManager.getPendingQueueSize()) }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 500.dp)
                .heightIn(max = 640.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_ms_star),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "IrisFit 관리자 컨트롤 타워 (Admin)",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // 0. 온보딩 1~4단계 스와이프 화면 바로 이동
                        Button(
                            onClick = {
                                onDismissRequest()
                                onOpenOnboardingSwipe()
                            },
                            modifier = Modifier.fillMaxWidth().height(42.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Rounded.Swipe, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("온보딩 1~4단계 스와이프 화면 열기", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        }

                        // 1. 배터리 15% 위험 상태 강제 시뮬레이션
                        OutlinedButton(
                            onClick = {
                                if (AdminManager.forcedBatteryLevel == null) {
                                    AdminManager.forceDangerBattery()
                                    Toast.makeText(context, "배터리 15% 위험 상태가 휘발성으로 시뮬레이션되었습니다.", Toast.LENGTH_SHORT).show()
                                } else {
                                    AdminManager.clearBatteryOverride()
                                    Toast.makeText(context, "실제 기기 배터리 수치로 원복되었습니다.", Toast.LENGTH_SHORT).show()
                                }
                                sessionModel.refreshBattery()
                            },
                            modifier = Modifier.fillMaxWidth().height(42.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_ms_battery_saver),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (AdminManager.forcedBatteryLevel == null) "배터리 15% 위험 강제 적용" else "배터리 실제 센서 수치로 원복",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // 3. 응원 10초 쿨타임 즉시 리셋
                        OutlinedButton(
                            onClick = {
                                AdminManager.resetCheerCooldown(context)
                                Toast.makeText(context, "응원 쿨타임이 즉시 0초로 초기화되었습니다.", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.fillMaxWidth().height(42.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_ms_timer),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "응원 10초 쿨타임 즉시 리셋",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // 3-1. 일일 응원 보내기/답장 횟수 초기화
                        OutlinedButton(
                            onClick = {
                                AdminManager.resetDailyCheerLimit(context)
                                Toast.makeText(context, sessionModel.tr("admin_reset_daily_cheer_toast"), Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.fillMaxWidth().height(42.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = sessionModel.tr("admin_reset_daily_cheer"),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // 4. 수신 눈송이 보호 큐 초기화
                        Button(
                            onClick = { showClearConfirmDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().height(42.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "수신 눈송이 큐 초기화 (대기 중: ${pendingQueueSize}개)",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }

                        // 5. 임시 응원(Mock Cheer) 수신 테스트 허용 및 즉시 주입
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Science, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "임시 응원 수신 테스트 허용",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = AdminManager.isMockCheerAllowed,
                                onCheckedChange = { AdminManager.isMockCheerAllowed = it }
                            )
                        }

                        if (AdminManager.isMockCheerAllowed) {
                            Button(
                                onClick = {
                                    GlobalCheerManager.injectMockReceivedCheer()
                                    pendingQueueSize = GlobalCheerManager.getPendingQueueSize()
                                    Toast.makeText(context, "임시 응원 1건이 수신함에 즉시 주입되었습니다.", Toast.LENGTH_SHORT).show()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E676)),
                                modifier = Modifier.fillMaxWidth().height(42.dp),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Rounded.MoveToInbox, contentDescription = null, tint = Color.Black, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "가상 임시 응원 1건 즉시 수신하기",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Black
                                )
                            }
                        }
                    }
                }

                // 3-2. Gemini Nano AI 페르소나 지침 & 대화 보관기간 설정 카세트
                val prefs = remember { com.example.myapplication.data.PreferencesManager(context) }
                val defaultPrompt = com.example.myapplication.ai.GeminiNanoCoachManager.DEFAULT_SYSTEM_PROMPT
                var personaPromptInput by remember { mutableStateOf(prefs.customGeminiSystemPrompt.ifBlank { defaultPrompt }) }
                var currentRetentionDays by remember { mutableIntStateOf(prefs.chatRetentionDays) }

                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "🤖 Gemini Nano AI 페르소나 지침 설정",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        OutlinedTextField(
                            value = personaPromptInput,
                            onValueChange = { personaPromptInput = it },
                            placeholder = { Text(defaultPrompt, fontSize = 11.sp) },
                            modifier = Modifier.fillMaxWidth().height(110.dp),
                            shape = RoundedCornerShape(10.dp)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    personaPromptInput = defaultPrompt
                                    prefs.customGeminiSystemPrompt = ""
                                    Toast.makeText(context, "AI 페르소나 지침이 기본값으로 복원되었습니다.", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.weight(1f).height(38.dp),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("기본값 복원", fontSize = 11.5.sp)
                            }
                            Button(
                                onClick = {
                                    prefs.customGeminiSystemPrompt = personaPromptInput.trim()
                                    Toast.makeText(context, "AI 페르소나 지침이 저장되었습니다!", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.weight(1f).height(38.dp),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("지침 저장", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                        Text(
                            text = "💬 루미 대화내용 보관기간 설정",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(3 to "3일", 7 to "7일", 14 to "14일", 30 to "30일", 0 to "영구").forEach { (days, label) ->
                                val isSelected = currentRetentionDays == days
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        currentRetentionDays = days
                                        prefs.chatRetentionDays = days
                                        Toast.makeText(context, "대화 보관기간이 $label 로 변경되었습니다.", Toast.LENGTH_SHORT).show()
                                    },
                                    label = { Text(label, fontSize = 11.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) }
                                )
                            }
                        }
                    }
                }

                // 6. QA 멤버십 티어 스위처 통합
                AdminDebugPanel(sessionModel = sessionModel)

                TextButton(onClick = onDismissRequest) {
                    Text("닫기", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    if (showClearConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearConfirmDialog = false },
            title = { Text(text = "수신 눈송이 큐 초기화", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = { Text(text = "대기 중인 수신 눈송이 큐와 중복 처리 이력을 모두 초기화할까요?", fontSize = 13.5.sp) },
            confirmButton = {
                Button(
                    onClick = {
                        GlobalCheerManager.clearPendingQueueAndInbox(context)
                        pendingQueueSize = GlobalCheerManager.getPendingQueueSize()
                        showClearConfirmDialog = false
                        Toast.makeText(context, "수신 눈송이 큐가 초기화되었습니다.", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                ) {
                    Text("초기화", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showClearConfirmDialog = false }) {
                    Text("취소")
                }
            }
        )
    }
}
