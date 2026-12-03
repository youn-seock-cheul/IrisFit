package com.example.myapplication.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.R
import com.example.myapplication.session.EyeBatteryEngine
import com.example.myapplication.session.EyeFatigueStatus
import com.example.myapplication.session.GuidedSessionViewModel
import com.example.myapplication.session.RestHistory
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

@Composable
fun RestHistoryCard(
    sessionModel: GuidedSessionViewModel,
    onOpenPaywall: () -> Unit = {}
) {
    val todayDate = LocalDate.parse(sessionModel.today)
    val month = YearMonth.from(todayDate)

    val todayCounts = RestHistory.counts(sessionModel.records, todayDate, todayDate)
    val thisMonth = RestHistory.month(sessionModel.records, month, todayDate)

    // 30분 단위 24시간 타임라인 (00:00 ~ 24:00, 총 48개 슬롯)
    val nowTime = LocalTime.now()
    val currentMinutesToday = nowTime.hour * 60 + nowTime.minute
    val currentSlotIndex = (currentMinutesToday / 30).coerceIn(0, 47) // 00:00~현재 시각 30분 슬롯

    val isMeasured = sessionModel.eyeBatteryStats.screenTimeMeasured
    val totalScreenMinsToday = sessionModel.eyeBatteryStats.screenTimeMinutes
    val recordsToday = sessionModel.records.filter { it.completedLocalDate == sessionModel.today }

    val isDark = androidx.compose.foundation.isSystemInDarkTheme()

    // 48개 슬롯(30분 단위)별 실시간 소모 및 회복 반영 타임라인 색상 연산
    // (화면 사용 시: 초록 -> 노랑 -> 주황 -> 빨강 소모 / 눈 휴식·안구 훈련 완료 시: 빨강 -> 주황 -> 노랑 -> 초록 반등 회복!)
    val slotColors = remember(sessionModel.eyeBatteryStats, recordsToday, currentSlotIndex, currentMinutesToday, isDark) {
        List(48) { slot ->
            if (slot > currentSlotIndex) {
                if (isDark) Color(0xFF222732) else Color(0xFFE2E8F0) // 미래 시간대 (라이트 모드에서는 밝은 회색)
            } else if (!isMeasured) {
                Color(0xFF00E676) // 미측정 시 기본 안전 초록
            } else {
                val slotEndMinutes = (slot + 1) * 30
                // 해당 슬롯 시점까지의 비례 누적 화면 사용 시간(분)
                val cumulativeScreenMins = if (currentMinutesToday > 0) {
                    ((totalScreenMinsToday * slotEndMinutes) / currentMinutesToday).coerceIn(0, totalScreenMinsToday)
                } else 0

                val zone = java.time.ZoneId.systemDefault()
                val eventsInSlot = recordsToday.mapNotNull {
                    val t = java.time.Instant.ofEpochMilli(it.completedAtEpochMillis).atZone(zone).toLocalTime()
                    val minOfDay = t.hour * 60 + t.minute
                    if (minOfDay <= slotEndMinutes) {
                        when (it.routineId) {
                            "screen_rest" -> Pair(minOfDay, EyeBatteryEngine.REST_RECOVERY_PERCENT)
                            "eye_gym", "smooth_pursuit" -> Pair(minOfDay, EyeBatteryEngine.TRAINING_RECOVERY_PERCENT)
                            else -> null
                        }
                    } else null
                }

                // 슬롯 시점의 동적 배터리 점수 연산 (소모 + 회복 시간순 시뮬레이션 적용)
                val statsAtSlot = EyeBatteryEngine.calculateBattery(
                    screenTimeMinutes = cumulativeScreenMins,
                    restCount = 0,
                    miniGameCount = 0,
                    screenTimeMeasured = true,
                    recoveryEvents = eventsInSlot,
                    currentTotalMinutes = slotEndMinutes
                )

                getFatigueColor(statsAtSlot.eyeHealthScore)
            }
        }
    }

    // 지나온 슬롯(00:00~현재 시각)까지의 피로도 구간별 누적 시간(분) 계산
    var dangerSlots = 0
    var warningSlots = 0
    var cautionSlots = 0
    var optimalSlots = 0

    for (s in 0..currentSlotIndex) {
        when (slotColors[s]) {
            Color(0xFFFF5252) -> dangerSlots++
            Color(0xFFFF9800) -> warningSlots++
            Color(0xFFFFC107) -> cautionSlots++
            Color(0xFF00E676) -> optimalSlots++
        }
    }

    val dangerMins = dangerSlots * 30
    val warningMins = warningSlots * 30
    val cautionMins = cautionSlots * 30
    val optimalMins = optimalSlots * 30

    val dangerStr = sessionModel.tr("duration_hours_minutes").format(dangerMins / 60, dangerMins % 60)
    val warningStr = sessionModel.tr("duration_hours_minutes").format(warningMins / 60, warningMins % 60)
    val cautionStr = sessionModel.tr("duration_hours_minutes").format(cautionMins / 60, cautionMins % 60)
    val optimalStr = sessionModel.tr("duration_hours_minutes").format(optimalMins / 60, optimalMins % 60)
    val elapsedStr = sessionModel.tr("duration_hours_minutes").format(currentMinutesToday / 60, currentMinutesToday % 60)
    val currentHourStr = "%02d:%02d".format(nowTime.hour, nowTime.minute)

    val currentStatusText = sessionModel.tr(sessionModel.eyeBatteryStats.fatigueStatus.labelKey)

    IrisCard {
        // Header (00:00 ~ 현재 시간 표시)
        IrisCardHeader(
            icon = R.drawable.ic_ms_history,
            title = sessionModel.tr("history_card_title"),
            subtitle = sessionModel.tr("timeline_card_sub_fmt").format(currentHourStr, elapsedStr)
        )

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // 1. 30분 단위 실시간 타임라인 바 (48 Slots: Elapsed Colors + Future Muted Track)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(16.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    horizontalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    slotColors.forEachIndexed { slot, color ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(
                                    color = color,
                                    shape = when (slot) {
                                        0 -> RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp)
                                        47 -> RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp)
                                        else -> RoundedCornerShape(0.dp)
                                    }
                                )
                        )
                    }
                }

                // Time Ticks (00:00 ~ 24:00)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("00:00", fontSize = 10.sp, color = MaterialTheme.colorScheme.outline)
                    Text("06:00", fontSize = 10.sp, color = MaterialTheme.colorScheme.outline)
                    Text("12:00", fontSize = 10.sp, color = MaterialTheme.colorScheme.outline)
                    Text("18:00", fontSize = 10.sp, color = MaterialTheme.colorScheme.outline)
                    Text("24:00", fontSize = 10.sp, color = MaterialTheme.colorScheme.outline)
                }

                val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
                val dangerColor = if (isDark) Color(0xFFFF5252) else Color(0xFFB91C1C)
                val warningColor = if (isDark) Color(0xFFFF9800) else Color(0xFFC2410C)
                val cautionColor = if (isDark) Color(0xFFFFC107) else Color(0xFFB45309)
                val optimalColor = if (isDark) Color(0xFF00E676) else Color(0xFF047857)

                // Legend Duration Pills (현재까지 경과한 피로도 누적 시간만 표시)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    HistoryLegendPill(sessionModel.tr("status_danger"), dangerStr, dangerColor)
                    HistoryLegendPill(sessionModel.tr("status_warning"), warningStr, warningColor)
                    HistoryLegendPill(sessionModel.tr("status_caution"), cautionStr, cautionColor)
                    HistoryLegendPill(sessionModel.tr("status_optimal"), optimalStr, optimalColor)
                }
            }

            // 2. Actionable Callout Insight Card
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_ms_lightbulb),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = sessionModel.tr("history_danger_callout_fmt").format(currentHourStr, currentStatusText, dangerStr),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 15.sp
                    )
                }
            }

            // 3. Compact 1-Row Summary Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HistoryCompactPill(
                    icon = R.drawable.ic_ms_schedule,
                    label = sessionModel.tr("metric_today_rest"),
                    value = sessionModel.tr("fmt_rests_exercises").format(todayCounts.rests, todayCounts.rests * 30),
                    modifier = Modifier.weight(1f)
                )
                HistoryCompactPill(
                    icon = R.drawable.ic_ms_local_fire_department,
                    label = sessionModel.tr("metric_monthly_streak"),
                    value = sessionModel.tr("fmt_streak_days").format(thisMonth.activeDays),
                    modifier = Modifier.weight(1f)
                )
                HistoryCompactPill(
                    icon = R.drawable.ic_ms_target,
                    label = sessionModel.tr("metric_total_training"),
                    value = sessionModel.tr("fmt_activities").format(thisMonth.exercises),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

private fun getFatigueColor(score: Int): Color = when {
    score >= 85 -> Color(0xFF00E676) // 🟢 최상
    score >= 65 -> Color(0xFFFFC107) // 🟡 주의
    score >= 45 -> Color(0xFFFF9800) // 🟠 경고
    else -> Color(0xFFFF5252)        // 🔴 위험
}

@Composable
private fun HistoryLegendPill(
    label: String,
    duration: String,
    color: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = color)
        Text(text = duration, fontSize = 9.sp, fontWeight = FontWeight.Medium, color = color.copy(alpha = 0.85f))
    }
}

@Composable
private fun HistoryCompactPill(
    @DrawableRes icon: Int,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                painter = painterResource(id = icon),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp)
            )
            Column {
                Text(text = label, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(text = value, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }
}
