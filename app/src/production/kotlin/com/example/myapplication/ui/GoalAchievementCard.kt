package com.example.myapplication.ui

import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.R
import com.example.myapplication.data.GlobalCheerManager
import com.example.myapplication.session.GuidedSessionViewModel
import com.example.myapplication.session.RestHistory
import java.time.LocalDate
import kotlin.math.roundToInt

private enum class EyeGoalCategory { BATTERY, REST, STREAK, TRAINING }

private data class EyeGoalItem(
    val level: Int,
    val title: String,
    val description: String,
    @DrawableRes val iconRes: Int,
    val category: EyeGoalCategory,
    val target: Int,
    val current: Int,
    val isMeasured: Boolean = true
) {
    val isReached: Boolean get() = isMeasured && current >= target
    val clampedCurrent: Int get() = current.coerceIn(0, target)
    val fraction: Float
        get() = if (!isMeasured || target <= 0) 0f else (current.toFloat() / target.toFloat()).coerceIn(0f, 1f)
}

private data class GoalTitleParts(val levelTag: String, val title: String)

private val goalLevelPrefixRegex = Regex("""^([A-Za-z]+\.?\s*\d+)(?:\s+|$)""")

/**
 * Splits a localized goal title such as "Lv.2 기초: 하루 30초 눈 휴식 1회" or
 * "Niv. 1 Initiation : ..." into a short level chip ("Lv.2") and the goal sentence.
 * Falls back to the raw title when a locale does not use the "prefix: title" shape.
 */
private fun splitGoalTitle(rawTitle: String, level: Int): GoalTitleParts {
    val fallbackTag = "Lv.$level"
    val colonIndex = rawTitle.indexOfFirst { it == ':' || it == '：' }
    if (colonIndex <= 0 || colonIndex >= rawTitle.lastIndex) {
        return GoalTitleParts(fallbackTag, rawTitle)
    }
    val head = rawTitle.substring(0, colonIndex).trim()
    val body = rawTitle.substring(colonIndex + 1).trim()
    if (body.isEmpty()) return GoalTitleParts(fallbackTag, rawTitle)
    val levelTag = goalLevelPrefixRegex.find(head)?.groupValues?.getOrNull(1)?.trim()
        ?.takeIf { it.isNotEmpty() } ?: fallbackTag
    return GoalTitleParts(levelTag, body)
}

private fun goalCategoryColor(category: EyeGoalCategory, isDark: Boolean): Color = when (category) {
    EyeGoalCategory.BATTERY -> if (isDark) Color(0xFF34D399) else Color(0xFF059669)
    EyeGoalCategory.REST -> if (isDark) Color(0xFF22D3EE) else Color(0xFF0E7490)
    EyeGoalCategory.STREAK -> if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)
    EyeGoalCategory.TRAINING -> if (isDark) Color(0xFFA78BFA) else Color(0xFF7C3AED)
}

private data class GoalQuestColors(
    val isDark: Boolean,
    val achievedAccent: Color,
    val achievedFill: Color,
    val achievedOnFill: Color,
    val overallStart: Color,
    val overallEnd: Color
)

@Composable
private fun rememberGoalQuestColors(): GoalQuestColors {
    val palette = rememberCareAuroraPalette()
    val isDark = palette.isDark
    return remember(isDark) {
        GoalQuestColors(
            isDark = isDark,
            achievedAccent = if (isDark) Color(0xFF83ECCB) else Color(0xFF059669),
            achievedFill = if (isDark) Color(0xFF83ECCB) else Color(0xFF10B981),
            achievedOnFill = if (isDark) Color(0xFF062118) else Color.White,
            overallStart = if (isDark) Color(0xFF34D399) else Color(0xFF10B981),
            overallEnd = if (isDark) Color(0xFF22D3EE) else Color(0xFF06B6D4)
        )
    }
}

@Composable
fun GoalAchievementCard(
    sessionModel: GuidedSessionViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val today = LocalDate.parse(sessionModel.today)

    val stats = sessionModel.eyeBatteryStats
    val isMeasured = stats.screenTimeMeasured && stats.eyeHealthScore >= 0
    val batteryScore = if (isMeasured) stats.eyeHealthScore else 0
    val todayCounts = RestHistory.counts(sessionModel.records, today, today)
    val streakDays = RestHistory.currentCareStreak(sessionModel.records, today)
    val exerciseStreakDays = remember(sessionModel.records, today) {
        var streak = 0
        var d = today
        if (RestHistory.counts(sessionModel.records, d, d).exercises == 0) {
            d = d.minusDays(1)
        }
        while (streak < 60 && RestHistory.counts(sessionModel.records, d, d).exercises > 0) {
            streak++
            d = d.minusDays(1)
        }
        streak
    }

    var showAllGoalsDialog by remember { mutableStateOf(false) }

    val questColors = rememberGoalQuestColors()

    val totalCareToday = todayCounts.rests + todayCounts.exercises
    val allGoals = listOf(
        EyeGoalItem(1, sessionModel.tr("goal_lvl_1_title"), sessionModel.tr("goal_lvl_1_desc"), R.drawable.ic_ms_battery_saver, EyeGoalCategory.BATTERY, target = 50, current = batteryScore, isMeasured = isMeasured),
        EyeGoalItem(2, sessionModel.tr("goal_lvl_2_title"), sessionModel.tr("goal_lvl_2_desc"), R.drawable.ic_ms_timer, EyeGoalCategory.REST, target = 1, current = totalCareToday),
        EyeGoalItem(3, sessionModel.tr("goal_lvl_3_title"), sessionModel.tr("goal_lvl_3_desc"), R.drawable.ic_ms_local_fire_department, EyeGoalCategory.STREAK, target = 3, current = streakDays),
        EyeGoalItem(4, sessionModel.tr("goal_lvl_4_title"), sessionModel.tr("goal_lvl_4_desc"), R.drawable.ic_ms_visibility, EyeGoalCategory.TRAINING, target = 1, current = todayCounts.exercises),
        EyeGoalItem(5, sessionModel.tr("goal_lvl_5_title"), sessionModel.tr("goal_lvl_5_desc"), R.drawable.ic_ms_battery_saver, EyeGoalCategory.BATTERY, target = 70, current = batteryScore, isMeasured = isMeasured),
        EyeGoalItem(6, sessionModel.tr("goal_lvl_6_title"), sessionModel.tr("goal_lvl_6_desc"), R.drawable.ic_ms_timer, EyeGoalCategory.REST, target = 3, current = totalCareToday),
        EyeGoalItem(7, sessionModel.tr("goal_lvl_7_title"), sessionModel.tr("goal_lvl_7_desc"), R.drawable.ic_ms_local_fire_department, EyeGoalCategory.STREAK, target = 7, current = streakDays),
        EyeGoalItem(8, sessionModel.tr("goal_lvl_8_title"), sessionModel.tr("goal_lvl_8_desc"), R.drawable.ic_ms_visibility, EyeGoalCategory.TRAINING, target = 3, current = exerciseStreakDays),
        EyeGoalItem(9, sessionModel.tr("goal_lvl_9_title"), sessionModel.tr("goal_lvl_9_desc"), R.drawable.ic_ms_battery_saver, EyeGoalCategory.BATTERY, target = 85, current = batteryScore, isMeasured = isMeasured),
        EyeGoalItem(10, sessionModel.tr("goal_lvl_10_title"), sessionModel.tr("goal_lvl_10_desc"), R.drawable.ic_ms_emoji_events, EyeGoalCategory.STREAK, target = 30, current = streakDays)
    )

    val completedCount = allGoals.count { it.isReached }
    val uncompleted = allGoals.filter { !it.isReached }
    val displayGoals = if (uncompleted.isNotEmpty()) {
        uncompleted.take(3)
    } else {
        allGoals.takeLast(3)
    }

    var lastNotifiedMilestone by remember { mutableIntStateOf(completedCount) }

    LaunchedEffect(completedCount) {
        if (completedCount >= 3 && completedCount > lastNotifiedMilestone && completedCount % 3 == 0) {
            lastNotifiedMilestone = completedCount
            val msg = sessionModel.tr("goal_batch_completed_toast")
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            GlobalCheerManager.showCheerNotification(context, sessionModel.tr("goal_batch_notif_sender"), "", msg)
        }
    }

    IrisCard(modifier = modifier) {
        IrisCardHeader(
            icon = R.drawable.ic_ms_emoji_events,
            title = sessionModel.tr("goals_header"),
            subtitle = sessionModel.tr("goals_sub"),
            trailing = {
                OverallGoalChip(
                    completed = completedCount,
                    total = allGoals.size,
                    colors = questColors
                )
            }
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // 1. 전체 보기 상단 버튼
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

            // 2. 현재 도전 중인 목표 (최대 3개) — 퀘스트형 행
            displayGoals.forEach { goal ->
                GoalQuestRow(
                    goal = goal,
                    showDescription = false,
                    sessionModel = sessionModel,
                    colors = questColors
                )
            }
        }
    }

    // 10개 전체 목표 팝업 (상단 전체 달성 진행 바 + 퀘스트형 행)
    if (showAllGoalsDialog) {
        ScaledAlertDialog(
            onDismissRequest = { showAllGoalsDialog = false },
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_ms_emoji_events),
                            contentDescription = null,
                            tint = questColors.achievedAccent,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = sessionModel.tr("goal_modal_title"),
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                    Surface(
                        color = lerp(
                            MaterialTheme.colorScheme.surface,
                            questColors.achievedFill,
                            if (questColors.isDark) 0.08f else 0.05f
                        ),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            0.8.dp,
                            questColors.achievedFill.copy(alpha = if (questColors.isDark) 0.28f else 0.22f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        GoalOverallProgress(
                            completed = completedCount,
                            total = allGoals.size,
                            colors = questColors,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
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
                    allGoals.forEach { goal ->
                        GoalQuestRow(
                            goal = goal,
                            showDescription = true,
                            sessionModel = sessionModel,
                            colors = questColors
                        )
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
private fun OverallGoalChip(
    completed: Int,
    total: Int,
    colors: GoalQuestColors
) {
    Surface(
        color = colors.achievedFill.copy(alpha = if (colors.isDark) 0.14f else 0.10f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(
            1.dp,
            colors.achievedFill.copy(alpha = if (colors.isDark) 0.40f else 0.30f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_ms_check_circle_fill),
                contentDescription = null,
                tint = colors.achievedAccent,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = "$completed/$total",
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = colors.achievedAccent,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun GoalOverallProgress(
    completed: Int,
    total: Int,
    colors: GoalQuestColors,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val fraction = if (total > 0) completed.toFloat() / total.toFloat() else 0f
    val percent = (fraction * 100f).roundToInt()
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_ms_check_circle_fill),
                    contentDescription = null,
                    tint = colors.achievedAccent,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "$completed / $total",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.achievedAccent
                )
            }
            Text(
                text = "$percent%",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = cs.onSurfaceVariant
            )
        }
        GoalProgressBar(
            fraction = fraction,
            startColor = colors.overallStart,
            endColor = colors.overallEnd,
            trackColor = cs.onSurface.copy(alpha = if (colors.isDark) 0.12f else 0.09f),
            height = 6.dp,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun GoalQuestRow(
    goal: EyeGoalItem,
    showDescription: Boolean,
    sessionModel: GuidedSessionViewModel,
    colors: GoalQuestColors,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val isDark = colors.isDark
    val categoryColor = goalCategoryColor(goal.category, isDark)
    val accent = when {
        goal.isReached -> colors.achievedAccent
        goal.isMeasured -> categoryColor
        else -> cs.outline
    }
    val tintAccent = when {
        goal.isReached -> colors.achievedFill
        goal.isMeasured -> categoryColor
        else -> cs.outline
    }
    val shape = RoundedCornerShape(14.dp)
    val containerColor = when {
        goal.isReached -> lerp(cs.surface, colors.achievedFill, if (isDark) 0.15f else 0.09f)
        goal.isMeasured -> lerp(cs.surface, categoryColor, if (isDark) 0.07f else 0.045f)
        else -> lerp(cs.surface, cs.outline, if (isDark) 0.06f else 0.04f)
    }
    val borderModifier = if (goal.isReached) {
        Modifier.border(
            width = 1.2.dp,
            brush = Brush.linearGradient(
                listOf(
                    colors.achievedFill.copy(alpha = if (isDark) 0.85f else 0.70f),
                    colors.overallEnd.copy(alpha = if (isDark) 0.55f else 0.40f)
                )
            ),
            shape = shape
        )
    } else {
        Modifier.border(
            width = 0.8.dp,
            color = tintAccent.copy(alpha = if (isDark) 0.20f else 0.16f),
            shape = shape
        )
    }
    val shadowModifier = if (goal.isReached) {
        Modifier.shadow(
            elevation = 8.dp,
            shape = shape,
            clip = false,
            ambientColor = colors.achievedFill.copy(alpha = if (isDark) 0.55f else 0.35f),
            spotColor = colors.achievedFill.copy(alpha = if (isDark) 0.55f else 0.35f)
        )
    } else {
        Modifier
    }

    val titleParts = remember(goal.title, goal.level) { splitGoalTitle(goal.title, goal.level) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(shadowModifier)
            .clip(shape)
            .background(containerColor)
            .then(borderModifier)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            GoalIconChip(
                goal = goal,
                accent = accent,
                categoryColor = categoryColor,
                colors = colors
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GoalLevelPill(
                        levelTag = titleParts.levelTag,
                        accent = accent,
                        tintAccent = tintAccent,
                        isDark = isDark
                    )
                    Text(
                        text = titleParts.title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = cs.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GoalProgressBar(
                        fraction = goal.fraction,
                        startColor = if (goal.isReached) colors.achievedFill else categoryColor,
                        endColor = if (goal.isReached) {
                            lerp(colors.achievedFill, colors.overallEnd, 0.45f)
                        } else {
                            lerp(categoryColor, Color.White, if (isDark) 0.30f else 0.18f)
                        },
                        trackColor = cs.onSurface.copy(alpha = if (isDark) 0.12f else 0.09f),
                        height = 4.dp,
                        modifier = Modifier.weight(1f)
                    )
                    GoalCounterPill(
                        goal = goal,
                        accent = accent,
                        tintAccent = tintAccent,
                        colors = colors,
                        sessionModel = sessionModel
                    )
                }
                if (showDescription) {
                    Text(
                        text = goal.description,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        color = cs.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun GoalIconChip(
    goal: EyeGoalItem,
    accent: Color,
    categoryColor: Color,
    colors: GoalQuestColors
) {
    val cs = MaterialTheme.colorScheme
    val isDark = colors.isDark
    val chipShape = RoundedCornerShape(11.dp)
    val chipModifier = when {
        goal.isReached -> Modifier.background(
            Brush.linearGradient(
                listOf(colors.achievedFill, lerp(colors.achievedFill, colors.overallEnd, 0.45f))
            ),
            chipShape
        )
        goal.isMeasured -> Modifier.background(
            categoryColor.copy(alpha = if (isDark) 0.20f else 0.13f),
            chipShape
        )
        else -> Modifier.background(cs.outline.copy(alpha = 0.14f), chipShape)
    }
    Box(
        modifier = Modifier
            .size(36.dp)
            .then(chipModifier),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(
                id = if (goal.isReached) R.drawable.ic_ms_check_circle_fill else goal.iconRes
            ),
            contentDescription = null,
            tint = if (goal.isReached) colors.achievedOnFill else accent,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun GoalLevelPill(
    levelTag: String,
    accent: Color,
    tintAccent: Color,
    isDark: Boolean
) {
    Surface(
        color = tintAccent.copy(alpha = if (isDark) 0.20f else 0.13f),
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = levelTag,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.ExtraBold,
            color = accent,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun GoalCounterPill(
    goal: EyeGoalItem,
    accent: Color,
    tintAccent: Color,
    colors: GoalQuestColors,
    sessionModel: GuidedSessionViewModel
) {
    val cs = MaterialTheme.colorScheme
    val pillShape = RoundedCornerShape(50)
    when {
        !goal.isMeasured -> {
            Surface(color = cs.surfaceVariant, shape = pillShape) {
                Text(
                    text = sessionModel.tr("goal_unavailable"),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
        goal.isReached -> {
            Surface(color = colors.achievedFill, shape = pillShape) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_ms_check_circle_fill),
                        contentDescription = null,
                        tint = colors.achievedOnFill,
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = "${goal.clampedCurrent}/${goal.target}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.achievedOnFill,
                        maxLines = 1
                    )
                }
            }
        }
        else -> {
            Surface(
                color = tintAccent.copy(alpha = if (colors.isDark) 0.18f else 0.12f),
                shape = pillShape
            ) {
                Text(
                    text = "${goal.clampedCurrent}/${goal.target}",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun GoalProgressBar(
    fraction: Float,
    startColor: Color,
    endColor: Color,
    trackColor: Color,
    height: Dp,
    modifier: Modifier = Modifier
) {
    val barShape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .height(height)
            .clip(barShape)
            .background(trackColor)
    ) {
        val safeFraction = fraction.coerceIn(0f, 1f)
        if (safeFraction > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(safeFraction)
                    .clip(barShape)
                    .background(Brush.horizontalGradient(listOf(startColor, endColor)))
            )
        }
    }
}
