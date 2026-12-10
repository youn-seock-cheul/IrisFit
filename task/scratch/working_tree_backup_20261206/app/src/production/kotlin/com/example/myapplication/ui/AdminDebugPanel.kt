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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.data.GlobalCheerManager
import com.example.myapplication.model.PlanType
import com.example.myapplication.session.GuidedSessionViewModel

/**
 * Admin Debug Panel for Real-Time Membership State Mocking & Pending Queue Reset (DES-SUB-POLICY-03)
 * Allows QA team to switch membership tiers and clear pending cheer queue data.
 */
@Composable
fun AdminDebugPanel(
    sessionModel: GuidedSessionViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val entitlementManager = sessionModel.entitlementManager
    val state by entitlementManager.subscriptionState.collectAsState()

    var selectedPlanOption by remember(state.planType) {
        mutableStateOf(
            when (state.planType) {
                PlanType.FREE, PlanType.EXPIRED -> 0
                PlanType.FREE_TRIAL -> 1
                PlanType.FAMILY_HOST, PlanType.FAMILY_MEMBER -> 2
            }
        )
    }

    var trialDaysSlider by remember { mutableStateOf(state.trialDaysRemaining.toFloat().coerceIn(1f, 90f)) }
    var isHostRole by remember(state.planType) { mutableStateOf(state.planType == PlanType.FAMILY_HOST) }
    var companionCountSlider by remember { mutableStateOf(state.memberEmails.size.toFloat().coerceIn(0f, 3f)) }

    var showClearConfirmDialog by remember { mutableStateOf(false) }
    var pendingQueueSize by remember { mutableIntStateOf(GlobalCheerManager.getPendingQueueSize()) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
        modifier = modifier.fillMaxWidth().padding(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "🛠️ 관리자 QA 멤버십 & 큐 관리 스위처",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )

            // Option 1: Free
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                RadioButton(
                    selected = selectedPlanOption == 0,
                    onClick = {
                        selectedPlanOption = 0
                        entitlementManager.updateFamilySubscriptionStatus(isRevoked = true)
                    }
                )
                Text("옵션 1: 무료 버전 (Free)", color = Color.White, fontSize = 14.sp)
            }

            // Option 2: 90-Day Trial + D-day slider
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                RadioButton(
                    selected = selectedPlanOption == 1,
                    onClick = {
                        selectedPlanOption = 1
                        entitlementManager.updateFamilySubscriptionStatus(isHost = false, isMember = false, isRevoked = false)
                    }
                )
                Text("옵션 2: 90일 체험 (Pro Trial)", color = Color.White, fontSize = 14.sp)
            }

            if (selectedPlanOption == 1) {
                Column(modifier = Modifier.padding(start = 32.dp, end = 8.dp)) {
                    Text("잔여 체험일: ${trialDaysSlider.toInt()}일", color = Color(0xFF38BDF8), fontSize = 12.sp)
                    Slider(
                        value = trialDaysSlider,
                        onValueChange = { trialDaysSlider = it },
                        valueRange = 1f..90f
                    )
                }
            }

            // Option 3: Paid Pro (Host / Companion) + Count Slider
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                RadioButton(
                    selected = selectedPlanOption == 2,
                    onClick = {
                        selectedPlanOption = 2
                        entitlementManager.updateFamilySubscriptionStatus(
                            isHost = isHostRole,
                            isMember = !isHostRole,
                            hostEmail = if (isHostRole) "host@irisfit.app" else "member@irisfit.app",
                            isRevoked = false
                        )
                    }
                )
                Text("옵션 3: 유료 Pro (Host / Member)", color = Color.White, fontSize = 14.sp)
            }

            if (selectedPlanOption == 2) {
                Column(modifier = Modifier.padding(start = 32.dp, end = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(if (isHostRole) "역할: 주 결제자 (Host)" else "역할: 동반자 (Companion)", color = Color(0xFFF59E0B), fontSize = 12.sp)
                        Spacer(modifier = Modifier.weight(1f))
                        Switch(
                            checked = isHostRole,
                            onCheckedChange = {
                                isHostRole = it
                                entitlementManager.updateFamilySubscriptionStatus(
                                    isHost = isHostRole,
                                    isMember = !isHostRole,
                                    hostEmail = if (isHostRole) "host@irisfit.app" else "member@irisfit.app"
                                )
                            }
                        )
                    }

                    if (isHostRole) {
                        Text("동반자 수: ${companionCountSlider.toInt()}명 / 3명", color = Color.White, fontSize = 12.sp)
                        Slider(
                            value = companionCountSlider,
                            onValueChange = { companionCountSlider = it },
                            valueRange = 0f..3f,
                            steps = 2
                        )
                    }
                }
            }

            HorizontalDivider(color = Color(0xFF334155), modifier = Modifier.padding(vertical = 4.dp))

            // 수신 눈송이 보호 큐 초기화 (Clear Pending Cheer Queue)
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
