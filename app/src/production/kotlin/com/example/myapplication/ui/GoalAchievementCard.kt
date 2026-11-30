package com.example.myapplication.ui

import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import com.example.myapplication.session.RestHistory
import java.time.LocalDate

data class EyeGoalItem(
    val level: Int,
    val title: String,
    val description: String,
    @DrawableRes val iconRes: Int,
    val checkCondition: (batteryScore: Int, restCount: Int, exerciseCount: Int, streakDays: Int) -> Boolean
)

@Composable
fun GoalAchievementCard(
    sessionModel: GuidedSessionViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val today = LocalDate.parse(sessionModel.today)

    val stats = sessionModel.eyeBatteryStats
    val recordsAvailable = sessionModel.recordsReady && sessionModel.error == null
    val batteryScore = if (stats.screenTimeMeasured && stats.eyeHealthScore >= 0) stats.eyeHealthScore else 100
    val todayCounts = RestHistory.counts(sessionModel.records, today, today)
    val streakDays = RestHistory.currentRestStreak(sessionModel.records, today)

    var showAllGoalsDialog by remember { mutableStateOf(false) }

    // 난이도별 10개 전체 목표 목록 (Level 1 ~ Level 10, 6개 국어 동적 전환 연동)
    val currentLang = sessionModel.currentLang
    val allGoals = remember(currentLang) {
        listOf(
            EyeGoalItem(1, sessionModel.tr("goal_lvl_1_title"), sessionModel.tr("goal_lvl_1_desc"), R.drawable.ic_ms_battery_saver) { b, _, _, _ -> b >= 50 },
            EyeGoalItem(2, sessionModel.tr("goal_lvl_2_title"), sessionModel.tr("goal_lvl_2_desc"), R.drawable.ic_ms_timer) { _, r, _, _ -> r >= 1 },
            EyeGoalItem(3, sessionModel.tr("goal_lvl_3_title"), sessionModel.tr("goal_lvl_3_desc"), R.drawable.ic_ms_local_fire_department) { _, _, _, s -> s >= 3 },
            EyeGoalItem(4, sessionModel.tr("goal_lvl_4_title"), sessionModel.tr("goal_lvl_4_desc"), R.drawable.ic_ms_visibility) { _, _, e, _ -> e >= 1 },
            EyeGoalItem(5, sessionModel.tr("goal_lvl_5_title"), sessionModel.tr("goal_lvl_5_desc"), R.drawable.ic_ms_battery_saver) { b, _, _, _ -> b >= 70 },
            EyeGoalItem(6, sessionModel.tr("goal_lvl_6_title"), sessionModel.tr("goal_lvl_6_desc"), R.drawable.ic_ms_timer) { _, r, _, _ -> r >= 3 },
            EyeGoalItem(7, sessionModel.tr("goal_lvl_7_title"), sessionModel.tr("goal_lvl_7_desc"), R.drawable.ic_ms_local_fire_department) { _, _, _, s -> s >= 7 },
            EyeGoalItem(8, sessionModel.tr("goal_lvl_8_title"), sessionModel.tr("goal_lvl_8_desc"), R.drawable.ic_ms_battery_saver) { b, _, _, _ -> b >= 85 },
            EyeGoalItem(9, sessionModel.tr("goal_lvl_9_title"), sessionModel.tr("goal_lvl_9_desc"), R.drawable.ic_ms_visibility) { _, _, e, _ -> e >= 2 },
            EyeGoalItem(10, sessionModel.tr("goal_lvl_10_title"), sessionModel.tr("goal_lvl_10_desc"), R.drawable.ic_ms_emoji_events) { _, _, _, s -> s >= 14 }
        )
    }

    // 각 목표의 현재 달성 여부 실시간 평가
    val goalStatuses = allGoals.map { goal ->
        goal to goal.checkCondition(batteryScore, todayCounts.rests, todayCounts.exercises, streakDays)
    }

    // 미달성된 가장 낮은 난이도 목표부터 3개 추출 (모두 달성 시 상위 3개 표시)
    val uncompleted = goalStatuses.filter { !it.second }
    val displayGoals = if (uncompleted.isNotEmpty()) {
        uncompleted.take(3)
    } else {
        goalStatuses.takeLast(3)
    }

    // 방안 1: 도전 중인 3개 활성 목표가 모두 완주되었을 때만 1회 상쾌하게 축포 발송!
    val isBatchAllCompleted = displayGoals.isNotEmpty() && displayGoals.all { it.second }
    var hasNotifiedBatchCompletion by remember { mutableStateOf(false) }

    LaunchedEffect(isBatchAllCompleted) {
        if (isBatchAllCompleted && !hasNotifiedBatchCompletion) {
            hasNotifiedBatchCompletion = true
            val msg = "🎉 멋져요! 오늘 도전한 눈 건강 목표 3개를 모두 완주했습니다! 👏"
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            GlobalCheerManager.showCheerNotification(context, "도전 목표 완주", "🎉", msg)
        } else if (!isBatchAllCompleted) {
            hasNotifiedBatchCompletion = false
        }
    }

    IrisCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IrisCardHeader(
                icon = R.drawable.ic_ms_emoji_events,
                title = sessionModel.tr("goals_header"),
                subtitle = sessionModel.tr("goals_sub")
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // 1. 10개 목표 전체 보기 상단 버튼 (Vector Icon: ic_ms_description)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = sessionModel.tr("goals_current_challenging_fmt").format(displayGoals.size),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                TextButton(
                    onClick = { showAllGoalsDialog = true },
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_ms_description),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = sessionModel.tr("goal_view_all"),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // 2. 활성화된 3개 목표 행 표시
            displayGoals.forEach { (goal, isReached) ->
                GoalItemRow(
                    goal = goal,
                    isReached = isReached,
                    sessionModel = sessionModel
                )
            }
        }
    }

    // 10개 전체 목표 미리보기 팝업 (AlertDialog with Vector Icon ic_ms_description)
    if (showAllGoalsDialog) {
        AlertDialog(
            onDismissRequest = { showAllGoalsDialog = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_ms_emoji_events),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(sessionModel.tr("goal_modal_title"), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    goalStatuses.forEach { (goal, isReached) ->
                        Surface(
                            color = if (isReached) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        painter = painterResource(id = goal.iconRes),
                                        contentDescription = null,
                                        tint = if (isReached) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(text = goal.title, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        Text(text = goal.description, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Surface(
                                    color = if (isReached) Color(0xFF00E676) else MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        if (isReached) {
                                            Icon(
                                                painter = painterResource(id = R.drawable.ic_ms_celebration),
                                                contentDescription = null,
                                                tint = Color(0xFF121212),
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                        Text(
                                            text = if (isReached) sessionModel.tr("goal_achieved") else sessionModel.tr("goal_status_in_progress"),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isReached) Color(0xFF121212) else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAllGoalsDialog = false }) {
                    Text(sessionModel.tr("btn_close"), fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun GoalItemRow(
    goal: EyeGoalItem,
    isReached: Boolean,
    sessionModel: GuidedSessionViewModel
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            painter = painterResource(goal.iconRes),
            contentDescription = null,
            tint = if (isReached) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(goal.title, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Text(goal.description, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Surface(
            color = if (isReached) Color(0xFF00E676) else MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                if (isReached) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_ms_celebration),
                        contentDescription = null,
                        tint = Color(0xFF121212),
                        modifier = Modifier.size(12.dp)
                    )
                }
                Text(
                    text = if (isReached) sessionModel.tr("goal_achieved") else sessionModel.tr("goal_status_in_progress"),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isReached) Color(0xFF121212) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
