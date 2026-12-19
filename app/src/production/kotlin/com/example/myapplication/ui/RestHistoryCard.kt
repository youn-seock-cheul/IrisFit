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

    val isDarkSurface = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val elapsedStatuses = remember(sessionModel.eyeBatteryStats, sessionModel.records, currentSlotIndex) {
        sessionModel.computeTodaySlotBreakdown()
    }

    val slotColors = remember(elapsedStatuses, isDarkSurface) {
        List(48) { slot ->
            if (slot >= elapsedStatuses.size) {
                if (isDarkSurface) Color(0xFF222732) else Color(0xFFE2E8F0)
            } else {
                when (elapsedStatuses[slot]) {
                    EyeFatigueStatus.OPTIMAL -> Color(0xFF00E676)
                    EyeFatigueStatus.CAUTION -> Color(0xFFFFC107)
                    EyeFatigueStatus.WARNING -> Color(0xFFFF9800)
                    EyeFatigueStatus.DANGER -> Color(0xFFFF5252)
                    EyeFatigueStatus.UNMEASURED ->
                        if (isDarkSurface) Color(0xFF334155) else Color(0xFFCBD5E1)
                }
            }
        }
    }

    var dangerSlots = 0
    var warningSlots = 0
    var cautionSlots = 0
    var optimalSlots = 0
    elapsedStatuses.forEach { st ->
        when (st) {
            EyeFatigueStatus.DANGER -> dangerSlots++
            com.example.myapplication.session.EyeFatigueStatus.WARNING -> warningSlots++
            com.example.myapplication.session.EyeFatigueStatus.CAUTION -> cautionSlots++
            com.example.myapplication.session.EyeFatigueStatus.OPTIMAL -> optimalSlots++
            com.example.myapplication.session.EyeFatigueStatus.UNMEASURED -> Unit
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

    val currentStatus = sessionModel.eyeBatteryStats.fatigueStatus
    val currentStatusText = sessionModel.tr(currentStatus.labelKey)

    IrisCard {
        IrisCardHeader(
            icon = R.drawable.ic_ms_history,
            title = sessionModel.tr("history_card_title"),
            subtitle = sessionModel.tr("timeline_card_sub_fmt").format(currentHourStr, elapsedStr)
        )

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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

                val dangerColor = if (isDarkSurface) Color(0xFFFF5252) else Color(0xFFB91C1C)
                val warningColor = if (isDarkSurface) Color(0xFFFF9800) else Color(0xFFC2410C)
                val cautionColor = if (isDarkSurface) Color(0xFFFFC107) else Color(0xFFB45309)
                val optimalColor = if (isDarkSurface) Color(0xFF00E676) else Color(0xFF047857)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    HistoryLegendPill(sessionModel.tr("status_danger"), dangerStr, dangerColor, Modifier.weight(1f))
                    HistoryLegendPill(sessionModel.tr("status_warning"), warningStr, warningColor, Modifier.weight(1f))
                    HistoryLegendPill(sessionModel.tr("status_caution"), cautionStr, cautionColor, Modifier.weight(1f))
                    HistoryLegendPill(sessionModel.tr("status_optimal"), optimalStr, optimalColor, Modifier.weight(1f))
                }
            }

            // Status-aware insight callout (celebrates Optimal, neutral when Unmeasured, warns on Danger/Warning)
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
                    val calloutText = when (currentStatus) {
                        com.example.myapplication.session.EyeFatigueStatus.UNMEASURED ->
                            sessionModel.tr("history_unmeasured_callout")
                        com.example.myapplication.session.EyeFatigueStatus.OPTIMAL ->
                            sessionModel.tr("history_optimal_callout_fmt").format(currentHourStr, optimalStr)
                        else ->
                            sessionModel.tr("history_danger_callout_fmt").format(currentHourStr, currentStatusText, dangerStr)
                    }
                    Text(
                        text = calloutText,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 16.sp
                    )
                }
            }

            // 3. Responsive 1-Row Summary Pills (centered vertical stack prevents character-by-character wrapping)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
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

@Composable
private fun HistoryLegendPill(
    label: String,
    duration: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1,
            softWrap = false,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
        )
        Text(
            text = duration,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = color.copy(alpha = 0.85f),
            maxLines = 1,
            softWrap = false,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
        )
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
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                painter = painterResource(id = icon),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            Text(
                text = value,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }
    }
}
