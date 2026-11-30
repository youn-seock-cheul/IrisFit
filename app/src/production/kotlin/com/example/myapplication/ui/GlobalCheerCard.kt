package com.example.myapplication.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.R
import com.example.myapplication.data.GlobalCheerManager
import com.example.myapplication.session.GuidedSessionViewModel

@Composable
fun GlobalCheerCard(
    sessionModel: GuidedSessionViewModel,
    modifier: Modifier = Modifier,
    currentBatteryLevel: Int = 96
) {
    val context = LocalContext.current
    val subscriptionState by sessionModel.entitlementManager.subscriptionState.collectAsState()
    val isPro = subscriptionState.isUnlocked

    val sentCount by GlobalCheerManager.sentCheersCount.collectAsState()
    val receivedCheersList by GlobalCheerManager.receivedCheersList.collectAsState()

    var showInboxModal by remember { mutableStateOf(false) }
    var showSendModal by remember { mutableStateOf(false) }

    // 눈사람 빌더 진척도 (5단계: 20%~100%, 100% 도달 시 보너스 지급 후 루프)
    val snowmanStage = ((sentCount % 5) + 1)

    LaunchedEffect(Unit) {
        GlobalCheerManager.init(context)
    }

    IrisCard(modifier = modifier) {
        // Top Header
        IrisCardHeader(
            icon = R.drawable.ic_ms_public,
            title = sessionModel.tr("cheer_card_title"),
            subtitle = sessionModel.tr("smart_eye_care_subtitle")
        )

        // 초경량 컴팩트 구조 (좌측 3D 눈사람 빌더 + 우측 진척도, 알림 배지 및 2대 액션 버튼)
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 좌측: 3D 클레이 스타일 눈사람 빌더
                SnowmanBuilderCanvas(progressStage = snowmanStage)

                // 우측: 진척도, 미확인 알림 및 2대 액션 버튼
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 눈사람 성장 진척도 (N/5)
                        Text(
                            text = sessionModel.tr("cheer_compact_progress").format(snowmanStage),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        // 미확인 응원 알림 배지
                        if (receivedCheersList.isNotEmpty()) {
                            Surface(
                                color = Color(0xFF00E676),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = sessionModel.tr("cheer_badge_unread").format(receivedCheersList.size),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Black,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    // 2대 액션 버튼 (받은 응원 · 답장 / + 응원 보내기)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showInboxModal = true },
                            modifier = Modifier.weight(1f).height(38.dp),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text(
                                text = sessionModel.tr("cheer_btn_inbox_reply"),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Button(
                            onClick = { showSendModal = true },
                            modifier = Modifier.weight(1f).height(38.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text(
                                text = sessionModel.tr("cheer_btn_send_modal"),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }
        }
    }

    // 서브 팝업 A: [받은 응원 · 답장]
    if (showInboxModal) {
        CheerInboxReplyDialog(
            sessionModel = sessionModel,
            onDismissRequest = { showInboxModal = false }
        )
    }

    // 서브 팝업 B: [+ 응원 보내기]
    if (showSendModal) {
        CheerSendModalDialog(
            sessionModel = sessionModel,
            isPro = isPro,
            onDismissRequest = { showSendModal = false }
        )
    }
}
