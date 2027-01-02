package com.example.myapplication.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.R
import com.example.myapplication.ai.GeminiNanoCoachManager
import com.example.myapplication.data.PreferencesManager
import com.example.myapplication.session.EyeFatigueStatus
import com.example.myapplication.session.GuidedSessionViewModel
import com.example.myapplication.session.RestHistory
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import kotlinx.coroutines.launch

@Composable
fun RestHistoryCard(
    sessionModel: GuidedSessionViewModel,
    onOpenPaywall: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val subscriptionState by sessionModel.entitlementManager.subscriptionState.collectAsState()
    val isUnlocked = subscriptionState.isUnlocked

    var showFatigueReportDialog by remember { mutableStateOf(false) }
    var fatigueReportText by remember { mutableStateOf("") }
    var isGeneratingReport by remember { mutableStateOf(false) }
    var reportModelState by remember { mutableStateOf(GeminiNanoCoachManager.ModelState.UNKNOWN) }

    val todayDate = LocalDate.parse(sessionModel.today)
    val month = YearMonth.from(todayDate)

    val todayCounts = RestHistory.counts(sessionModel.records, todayDate, todayDate)
    val thisMonth = RestHistory.month(sessionModel.records, month, todayDate)

    // 30분 단위 24시간 타임라인 (00:00 ~ 24:00, 총 48개 슬롯)
    val nowTime = LocalTime.now()
    val currentMinutesToday = nowTime.hour * 60 + nowTime.minute
    val currentSlotIndex = (currentMinutesToday / 30).coerceIn(0, 47)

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

    // Theme-aware status accents shared by timeline marker, legend chips and callout
    val dangerColor = if (isDarkSurface) Color(0xFFFF5252) else Color(0xFFB91C1C)
    val warningColor = if (isDarkSurface) Color(0xFFFF9800) else Color(0xFFC2410C)
    val cautionColor = if (isDarkSurface) Color(0xFFFFC107) else Color(0xFFB45309)
    val optimalColor = if (isDarkSurface) Color(0xFF00E676) else Color(0xFF047857)

    var dangerSlots = 0
    var warningSlots = 0
    var cautionSlots = 0
    var optimalSlots = 0
    elapsedStatuses.forEach { st ->
        when (st) {
            EyeFatigueStatus.DANGER -> dangerSlots++
            EyeFatigueStatus.WARNING -> warningSlots++
            EyeFatigueStatus.CAUTION -> cautionSlots++
            EyeFatigueStatus.OPTIMAL -> optimalSlots++
            EyeFatigueStatus.UNMEASURED -> Unit
        }
    }

    val dangerMins = dangerSlots * 30
    val warningMins = warningSlots * 30
    val cautionMins = cautionSlots * 30
    val optimalMins = optimalSlots * 30
    val totalElapsedSlotMins = (dangerMins + warningMins + cautionMins + optimalMins).coerceAtLeast(30)

    val dangerStr = sessionModel.tr("duration_hours_minutes").format(dangerMins / 60, dangerMins % 60)
    val warningStr = sessionModel.tr("duration_hours_minutes").format(warningMins / 60, warningMins % 60)
    val cautionStr = sessionModel.tr("duration_hours_minutes").format(cautionMins / 60, cautionMins % 60)
    val optimalStr = sessionModel.tr("duration_hours_minutes").format(optimalMins / 60, optimalMins % 60)
    val elapsedStr = sessionModel.tr("duration_hours_minutes").format(currentMinutesToday / 60, currentMinutesToday % 60)
    val currentHourStr = "%02d:%02d".format(nowTime.hour, nowTime.minute)

    val currentStatus = sessionModel.eyeBatteryStats.fatigueStatus
    val currentStatusText = sessionModel.tr(currentStatus.labelKey)
    val stats = sessionModel.eyeBatteryStats
    val totalRecordsCount = sessionModel.records.size

    val nowFraction = (currentMinutesToday / 1440f).coerceIn(0f, 1f)
    val currentStatusAccent = when (currentStatus) {
        EyeFatigueStatus.OPTIMAL -> optimalColor
        EyeFatigueStatus.CAUTION -> cautionColor
        EyeFatigueStatus.WARNING -> warningColor
        EyeFatigueStatus.DANGER -> dangerColor
        EyeFatigueStatus.UNMEASURED -> MaterialTheme.colorScheme.outline
    }

    IrisCard {
        IrisCardHeader(
            icon = R.drawable.ic_ms_history,
            title = sessionModel.tr("history_card_title"),
            subtitle = sessionModel.tr("timeline_card_sub_fmt").format(currentHourStr, elapsedStr)
        )

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                TimelineGradientBar(
                    slotColors = slotColors,
                    nowFraction = nowFraction,
                    markerColor = currentStatusAccent,
                    isDark = isDarkSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(24.dp)
                )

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

            // Status-aware insight callout (soft tinted accent bar)
            Surface(
                color = currentStatusAccent.copy(alpha = if (isDarkSurface) 0.13f else 0.08f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, currentStatusAccent.copy(alpha = if (isDarkSurface) 0.30f else 0.20f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(26.dp)
                            .clip(RoundedCornerShape(50))
                            .background(currentStatusAccent)
                    )
                    Icon(
                        painter = painterResource(id = R.drawable.ic_ms_lightbulb),
                        contentDescription = null,
                        tint = currentStatusAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    val calloutText = when (currentStatus) {
                        EyeFatigueStatus.UNMEASURED ->
                            sessionModel.tr("history_unmeasured_callout")
                        EyeFatigueStatus.OPTIMAL ->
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

            // 3. Responsive 1-Row Summary Pills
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

            // 4. AI 24h Deep Fatigue Analysis Report CTA (airy pastel mint→cyan pill, flat & modern)
            val ctaStart = if (isDarkSurface) Color(0xFF123A32) else Color(0xFFA7F3D0)
            val ctaEnd = if (isDarkSurface) Color(0xFF0E3542) else Color(0xFFA5F3FC)
            val ctaTextColor = if (isDarkSurface) Color(0xFFC7F9EC) else Color(0xFF065F46)
            val ctaIconColor = if (isDarkSurface) Color(0xFF5EEAD4) else Color(0xFF059669)
            val ctaBorder = if (isDarkSurface) {
                Color(0xFF5EEAD4).copy(alpha = 0.30f)
            } else {
                Color(0xFF059669).copy(alpha = 0.28f)
            }
            Surface(
                onClick = {
                    if (isUnlocked) {
                        showFatigueReportDialog = true
                        isGeneratingReport = true
                        scope.launch {
                            reportModelState = GeminiNanoCoachManager.checkAvailability(context)
                            fatigueReportText = GeminiNanoCoachManager.generate24hFatigueReport(
                                context = context,
                                dangerMinutes = dangerMins,
                                warningMinutes = warningMins,
                                cautionMinutes = cautionMins,
                                optimalMinutes = optimalMins,
                                currentBattery = stats.eyeHealthScore.coerceAtLeast(0),
                                tone = PreferencesManager(context).aiTone,
                                lang = sessionModel.currentLang
                            )
                            isGeneratingReport = false
                        }
                    } else {
                        Toast.makeText(context, sessionModel.tr("pro_trial_locked_badge"), Toast.LENGTH_SHORT).show()
                        onOpenPaywall()
                    }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                shape = RoundedCornerShape(16.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, ctaBorder),
                shadowElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(listOf(ctaStart, ctaEnd)))
                        .padding(horizontal = 16.dp, vertical = 13.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_widget_status_optimal),
                        contentDescription = null,
                        tint = ctaIconColor,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    IrisAdaptiveButtonLabel(
                        text = sessionModel.tr("pro_generate_ai_report_btn"),
                        baseFontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = ctaTextColor,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
            }
        }
    }

    // High-End Clinical Deep Analysis Report Dialog
    if (showFatigueReportDialog) {
        ScaledAlertDialog(
            onDismissRequest = { showFatigueReportDialog = false },
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = sessionModel.tr("pro_report_dialog_title"),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp,
                        maxLines = 2,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = sessionModel.tr("report_badge_24h"),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            softWrap = false,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            },
            text = {
                val reportScrollState = rememberScrollState()
                val optimalRatioPct = if (totalElapsedSlotMins > 0) ((optimalMins * 100f) / totalElapsedSlotMins).toInt().coerceIn(0, 100) else 0
                IrisScrollMoreBox(
                    scrollState = reportScrollState,
                    fadeColor = MaterialTheme.colorScheme.surface,
                    bottomPadding = 4.dp,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 480.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(reportScrollState),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${sessionModel.tr("report_badge_24h")} · $todayDate",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = sessionModel.tr("report_privacy_badge"),
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(sessionModel.tr("report_distribution_title"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(16.dp)
                                .clip(RoundedCornerShape(8.dp)),
                            horizontalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            listOf(
                                dangerMins to Color(0xFFFF5252),
                                warningMins to Color(0xFFFF9800),
                                cautionMins to Color(0xFFFFC107),
                                optimalMins to Color(0xFF00E676)
                            ).forEach { (mins, color) ->
                                if (mins > 0) {
                                    Box(
                                        modifier = Modifier
                                            .weight(mins.toFloat() / totalElapsedSlotMins)
                                            .fillMaxHeight()
                                            .background(color)
                                    )
                                }
                            }
                        }
                        val formatHm: (Int) -> String = { mins ->
                            sessionModel.tr("duration_hours_minutes").format(mins / 60, mins % 60)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${sessionModel.tr("status_optimal")} ${formatHm(optimalMins)}", fontSize = 10.sp, color = Color(0xFF10B981), fontWeight = FontWeight.Bold)
                            Text("${sessionModel.tr("status_caution")} ${formatHm(cautionMins)}", fontSize = 10.sp, color = Color(0xFFD97706), fontWeight = FontWeight.Bold)
                            Text("${sessionModel.tr("status_warning")} ${formatHm(warningMins)}", fontSize = 10.sp, color = Color(0xFFEA580C), fontWeight = FontWeight.Bold)
                            Text("${sessionModel.tr("status_danger")} ${formatHm(dangerMins)}", fontSize = 10.sp, color = Color(0xFFDC2626), fontWeight = FontWeight.Bold)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(sessionModel.tr("report_battery_label"), fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                Text("${stats.eyeHealthScore.coerceAtLeast(0)}%", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(sessionModel.tr("metric_total_training"), fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                Text("${totalRecordsCount}", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                        Surface(
                            color = Color(0xFF10B981).copy(alpha = 0.14f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(sessionModel.tr("status_optimal"), fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                Text("${optimalRatioPct}%", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF10B981))
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    Text(sessionModel.tr("report_ai_summary_title"), fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    if (isGeneratingReport) {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(96.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    } else {
                        val bulletLines = fatigueReportText.lines()
                            .map { line ->
                                line.trim()
                                    .replace(Regex("^[•*\\-\\d.)]+\\s*"), "")
                                    .replace(Regex("^\\[(Status|Action|Next)]\\s*", RegexOption.IGNORE_CASE), "")
                                    .trim()
                            }
                            .filter { it.isNotBlank() }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            bulletLines.forEach { item ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 6.dp)
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary)
                                        )
                                        Text(
                                            text = item,
                                            fontSize = 12.sp,
                                            lineHeight = 17.sp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    }
                }
            },
            confirmButton = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                                data = Uri.parse("mailto:")
                                putExtra(Intent.EXTRA_SUBJECT, sessionModel.tr("report_email_subject"))
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    sessionModel.tr("report_email_body_fmt").format(
                                        fatigueReportText,
                                        optimalStr,
                                        cautionStr,
                                        warningStr,
                                        dangerStr,
                                        stats.eyeHealthScore.coerceAtLeast(0)
                                    )
                                )
                            }
                            try {
                                context.startActivity(emailIntent)
                            } catch (_: Exception) {
                                Toast.makeText(context, sessionModel.tr("report_email_no_app"), Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(imageVector = Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        IrisAdaptiveButtonLabel(text = sessionModel.tr("report_send_email_btn"))
                    }

                    TextButton(
                        onClick = { showFatigueReportDialog = false },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(sessionModel.tr("btn_close"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        )
    }
}

@Composable
private fun TimelineGradientBar(
    slotColors: List<Color>,
    nowFraction: Float,
    markerColor: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    // Smooth capsule gradient: each 30-min slot color sits at the center of its slot
    // and softly blends into its neighbours across slot boundaries.
    val gradientStops = remember(slotColors) {
        val count = slotColors.size.coerceAtLeast(1)
        buildList {
            add(0f to slotColors.first())
            slotColors.forEachIndexed { index, color ->
                add(((index + 0.5f) / count).coerceIn(0f, 1f) to color)
            }
            add(1f to slotColors.last())
        }.toTypedArray()
    }
    val highlightColor = Color.White.copy(alpha = if (isDark) 0.20f else 0.34f)
    val rimColor = Color.White.copy(alpha = if (isDark) 0.14f else 0.50f)
    val markerRingColor = if (isDark) Color(0xFF0E1319) else Color.White

    Canvas(modifier = modifier) {
        val barHeight = 16.dp.toPx()
        val barTop = (size.height - barHeight) / 2f
        val barSize = Size(size.width, barHeight)
        val barTopLeft = Offset(0f, barTop)
        val corner = CornerRadius(barHeight / 2f, barHeight / 2f)

        // Continuous rounded capsule gradient
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colorStops = gradientStops,
                startX = 0f,
                endX = size.width
            ),
            topLeft = barTopLeft,
            size = barSize,
            cornerRadius = corner
        )
        // Glassy top highlight
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(highlightColor, Color.Transparent),
                startY = barTop,
                endY = barTop + barHeight
            ),
            topLeft = barTopLeft,
            size = barSize,
            cornerRadius = corner
        )
        // Subtle inner rim
        val rimInset = 0.5.dp.toPx()
        val rimCorner = CornerRadius(
            (barHeight - rimInset * 2f) / 2f,
            (barHeight - rimInset * 2f) / 2f
        )
        drawRoundRect(
            color = rimColor,
            topLeft = Offset(rimInset, barTop + rimInset),
            size = Size(size.width - rimInset * 2f, barHeight - rimInset * 2f),
            cornerRadius = rimCorner,
            style = Stroke(width = 1.dp.toPx())
        )

        // Current time glowing indicator dot
        val markerRadius = 4.5.dp.toPx()
        val glowRadius = 11.dp.toPx()
        val cx = (nowFraction.coerceIn(0f, 1f) * size.width)
            .coerceIn(markerRadius, (size.width - markerRadius).coerceAtLeast(markerRadius))
        val cy = barTop + barHeight / 2f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(markerColor.copy(alpha = 0.70f), markerColor.copy(alpha = 0f)),
                center = Offset(cx, cy),
                radius = glowRadius
            ),
            radius = glowRadius,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = markerRingColor,
            radius = markerRadius + 1.75.dp.toPx(),
            center = Offset(cx, cy)
        )
        drawCircle(
            color = markerColor,
            radius = markerRadius,
            center = Offset(cx, cy)
        )
    }
}

@Composable
private fun HistoryLegendPill(
    label: String,
    duration: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Surface(
        color = color.copy(alpha = if (isDark) 0.14f else 0.09f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, color.copy(alpha = if (isDark) 0.36f else 0.24f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(color)
                )
                Text(
                    text = label,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = color,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = duration,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HistoryCompactPill(
    @DrawableRes icon: Int,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val shape = RoundedCornerShape(14.dp)
    val accent = MaterialTheme.colorScheme.primary
    val topHighlight = Color.White.copy(alpha = if (isDark) 0.10f else 0.55f)
    val glassFill = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.55f else 0.60f)
    val glassBorder = accent.copy(alpha = if (isDark) 0.26f else 0.16f)

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(topHighlight, glassFill)
                )
            )
            .border(1.dp, glassBorder, shape)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = if (isDark) 0.18f else 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = icon),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
