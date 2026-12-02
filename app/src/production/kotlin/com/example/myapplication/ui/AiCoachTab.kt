package com.example.myapplication.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll

import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.data.ScreenTimeManager
import com.example.myapplication.session.GuidedSessionViewModel
import kotlinx.coroutines.delay

@Composable
fun AiCoachTab(sessionModel: GuidedSessionViewModel, modifier: Modifier) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    var showUsageDisclosureDialog by remember { mutableStateOf(false) }

    val initialQueryResult = ScreenTimeManager.queryTodayScreenTime(context)
    var hasPermission by remember { mutableStateOf(initialQueryResult is com.example.myapplication.data.ScreenTimeQueryResult.Success) }
    var realMinutes by remember { mutableIntStateOf((initialQueryResult as? com.example.myapplication.data.ScreenTimeQueryResult.Success)?.minutes ?: 0) }

    LaunchedEffect(Unit) {
        while (true) {
            val res = ScreenTimeManager.queryTodayScreenTime(context)
            hasPermission = res is com.example.myapplication.data.ScreenTimeQueryResult.Success
            realMinutes = (res as? com.example.myapplication.data.ScreenTimeQueryResult.Success)?.minutes ?: 0
            delay(60_000L)
        }
    }

    val hours = realMinutes / 60
    val mins = realMinutes % 60
    val formattedTime = if (hasPermission) "${hours}시간 ${mins}분" else sessionModel.tr("미측정")

    val actualRests = sessionModel.todayRestCount

    val batteryScore = sessionModel.eyeBatteryStats.eyeHealthScore

    Column(
        modifier = modifier.padding(20.dp).verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(sessionModel.tr("ai_title"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("PRO", modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        Text(sessionModel.tr("ai_desc"))

        IrisCard(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.secondaryContainer,
            border = null
        ) {
            IrisCardHeader(icon = com.example.myapplication.R.drawable.ic_ms_smart_toy, title = "AI 코치 (검토 중)")
            Text(sessionModel.tr("privacy_ai"), fontSize = 13.sp)
        }

        IrisCard(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = null
        ) {
            IrisCardHeader(icon = com.example.myapplication.R.drawable.ic_ms_analytics, title = sessionModel.tr("ai_analysis_title"))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(sessionModel.tr("ai_screen_time"), color = Color.Gray)
                Text(formattedTime, fontWeight = FontWeight.Bold)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(sessionModel.tr("ai_battery_remain"), color = Color.Gray)
                val batteryScoreText = if (hasPermission && batteryScore >= 0) {
                    "${batteryScore}% (${sessionModel.tr(sessionModel.eyeBatteryStats.fatigueStatus.labelKey)})"
                } else {
                    sessionModel.tr("screen_time_unmeasured")
                }
                Text(batteryScoreText, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(sessionModel.tr("ai_compliance"), color = Color.Gray)
                Text("${actualRests}회", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }

            if (!hasPermission) {
                Text(
                    sessionModel.tr("screen_time_unmeasured"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                IrisPrimaryButton(
                    text = sessionModel.tr("ai_permission_btn"),
                    icon = null,
                    onClick = { showUsageDisclosureDialog = true }
                )
            }
        }

        if (showUsageDisclosureDialog) {
            UsageAccessDisclosureDialog(
                sessionModel = sessionModel,
                onDismiss = { showUsageDisclosureDialog = false },
                onOpenSettings = {
                    showUsageDisclosureDialog = false
                    ScreenTimeManager.openUsageStatsSettings(context)
                }
            )
        }

        IrisCard(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.primaryContainer,
            border = null
        ) {
            IrisCardHeader(icon = com.example.myapplication.R.drawable.ic_ms_star, title = sessionModel.tr("IrisFit PRO 차세대 유료 플랜 혜택"))
            Text(sessionModel.tr("pro_demo_status"), style = MaterialTheme.typography.bodySmall)
            Text(sessionModel.tr("안구 훈련(Eye Care) 기능 기반의 독보적인 프리미엄 혜택:"))

            IrisCard(color = MaterialTheme.colorScheme.surface, border = null) {
                IrisCardHeader(icon = com.example.myapplication.R.drawable.ic_ms_public, title = sessionModel.tr("1. Gaze-Nav 시선 스크롤 지도"))
                Text(sessionModel.tr("손대지 않고 눈동자 이동만으로 지도 스크롤 & 확대/축소"), fontSize = 12.sp, color = Color.Gray)
            }

            IrisCard(color = MaterialTheme.colorScheme.surface, border = null) {
                IrisCardHeader(icon = com.example.myapplication.R.drawable.ic_ms_self_improvement, title = sessionModel.tr("2. Eye-Blink 힐링 사운드"))
                Text(sessionModel.tr("내 깜빡임 주기와 동기화되어 안구 근육을 이완시키는 오디오"), fontSize = 12.sp, color = Color.Gray)
            }

            IrisCard(color = MaterialTheme.colorScheme.surface, border = null) {
                IrisCardHeader(icon = com.example.myapplication.R.drawable.ic_ms_visibility, title = sessionModel.tr("3. Gaze-AI 머무름 감지 요약"))
                Text(sessionModel.tr("오랫동안 쳐다보는 화면 영역을 LLM이 실시간 감지 및 브리핑"), fontSize = 12.sp, color = Color.Gray)
            }

            IrisPrimaryButton(
                text = sessionModel.tr("pro_unavailable"),
                icon = null,
                enabled = false,
                onClick = {}
            )
        }
    }

}
