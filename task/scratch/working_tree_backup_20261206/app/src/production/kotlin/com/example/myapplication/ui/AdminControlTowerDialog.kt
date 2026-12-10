package com.example.myapplication.ui

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteSweep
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
            modifier = Modifier.fillMaxWidth(0.88f).wrapContentHeight(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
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
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    val subscriptionState by sessionModel.entitlementManager.subscriptionState.collectAsState()
    val isPro = subscriptionState.isUnlocked

    var showClearConfirmDialog by remember { mutableStateOf(false) }
    var pendingQueueSize by remember { mutableIntStateOf(GlobalCheerManager.getPendingQueueSize()) }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.88f).wrapContentHeight(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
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
                        // 1. Pro 승격 / 해제
                        Button(
                            onClick = {
                                val newIsPro = AdminManager.toggleProStatus(sessionModel.entitlementManager)
                                val msg = if (newIsPro) "이 기기가 영구 Pro 방장으로 승격되었습니다!" else "기본(Free) 상태로 변경되었습니다."
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isPro) Color(0xFFFF5252) else Color(0xFF00E676)
                            ),
                            modifier = Modifier.fillMaxWidth().height(42.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_ms_star),
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isPro) "이 기기 Pro 해제 (Free 전환)" else "이 기기 영구 Pro 승격",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }

                        // 2. 배터리 15% 위험 상태 강제 시뮬레이션
                        OutlinedButton(
                            onClick = {
                                if (AdminManager.forcedBatteryLevel == null) {
                                    AdminManager.forceDangerBattery()
                                    Toast.makeText(context, "배터리 15% 위험 상태 강제 시뮬레이션 적용! (앱 재부팅 시 원복)", Toast.LENGTH_SHORT).show()
                                } else {
                                    AdminManager.clearBatteryOverride()
                                    Toast.makeText(context, "배터리 실제 센서/사용시간 수치로 원복되었습니다.", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(42.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_ms_battery_saver),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (AdminManager.forcedBatteryLevel == null) "배터리 15% 위험 강제 적용" else "배터리 실제 센서 수치로 원복",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // 3. 10초 쿨타임 강제 0초 리셋
                        OutlinedButton(
                            onClick = {
                                AdminManager.resetCheerCooldown(context)
                                Toast.makeText(context, "응원 쿨타임이 0초로 즉시 리셋되었습니다!", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.fillMaxWidth().height(42.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_ms_timer),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "응원 10초 쿨타임 즉시 리셋",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // 4. "제다이"에게 실시간 테스트 응원 즉시 전송 (S23 테스트용)
                        Button(
                            onClick = {
                                GlobalCheerManager.sendSelectedCheer(
                                    context = context,
                                    selectedMessage = "CPO님의 1:1 실시간 눈송이 응원 수신 테스트 메시지입니다! ❄️✨",
                                    targetUserId = "제다이",
                                    isPro = true
                                ) { success, msg ->
                                    Toast.makeText(context, "제다이 전송: $msg", Toast.LENGTH_SHORT).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth().height(42.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "❄️ \"제다이\"에게 테스트 응원 전송",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // 5. "젤다"에게 실시간 테스트 응원 즉시 전송 (S26 테스트용)
                        Button(
                            onClick = {
                                GlobalCheerManager.sendSelectedCheer(
                                    context = context,
                                    selectedMessage = "CPO님의 1:1 실시간 눈송이 응원 수신 테스트 메시지입니다! ❄️✨",
                                    targetUserId = "젤다",
                                    isPro = true
                                ) { success, msg ->
                                    Toast.makeText(context, "젤다 전송: $msg", Toast.LENGTH_SHORT).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            modifier = Modifier.fillMaxWidth().height(42.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "❄️ \"젤다\"에게 테스트 응원 전송",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // 6. [신규 추가] 수신 눈송이 보호 큐 초기화 버튼
                        Button(
                            onClick = { showClearConfirmDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().height(42.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteSweep,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "수신 눈송이 큐 초기화 (대기 중: ${pendingQueueSize}개)",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }

                        // 7. 임시 응원(Mock Cheer) 수신 허용 토글 및 즉시 수신 버튼
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "🧪 임시 응원 수신 테스트 허용",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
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
                                    Toast.makeText(context, "📥 임시 응원 1건이 수신함에 즉시 주입되었습니다!", Toast.LENGTH_SHORT).show()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E676)),
                                modifier = Modifier.fillMaxWidth().height(42.dp),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = "📥 가상 임시 응원 1건 즉시 수신하기",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Black
                                )
                            }
                        }
                    }
                }

                TextButton(onClick = onDismissRequest) {
                    Text("닫기", fontSize = 13.sp, color = Color.Gray)
                }
            }
        }
    }

    if (showClearConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearConfirmDialog = false },
            title = {
                Text(
                    text = "수신 눈송이 큐 초기화",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "대기 중인 수신 눈송이 큐와 중복 처리 이력을 모두 초기화할까요?",
                    fontSize = 13.5.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        GlobalCheerManager.clearPendingQueueAndInbox(context)
                        pendingQueueSize = GlobalCheerManager.getPendingQueueSize()
                        showClearConfirmDialog = false
                        Toast.makeText(context, "📥 수신 눈송이 큐가 성공적으로 초기화되었습니다.", Toast.LENGTH_SHORT).show()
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
