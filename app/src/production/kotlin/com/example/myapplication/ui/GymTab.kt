package com.example.myapplication.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.R
import com.example.myapplication.data.EyeCheckHistoryStore
import com.example.myapplication.session.GuidedSessionViewModel
import java.time.LocalTime

private data class SmartRecommendation(
    val icon: ImageVector,
    val titleKey: String,
    val isPursuit: Boolean,
    val modeIndex: Int
)

@Composable
fun GymAndExamTab(
    sessionModel: GuidedSessionViewModel,
    modifier: Modifier,
    onNavigateToGym: (Int) -> Unit = {},
    onNavigateToPursuitMode: (Int) -> Unit = {},
    onNavigateToExam: () -> Unit,
    onOpenPaywall: () -> Unit = {}
) {
    val context = LocalContext.current
    val isFocusUnlocked = sessionModel.entitlementManager.isFocusShiftUnlocked()
    val isPursuitUnlocked = sessionModel.entitlementManager.isSmoothPursuitUnlocked()

    LaunchedEffect(Unit) {
        EyeCheckHistoryStore.init(context)
    }
    val checkHistory by EyeCheckHistoryStore.records.collectAsState()

    val score = sessionModel.eyeBatteryStats.eyeHealthScore
    val hour = remember { LocalTime.now().hour }
    val recommendation = remember(score, hour) {
        when {
            score < 0 -> SmartRecommendation(
                Icons.Rounded.DesktopWindows,
                "gym_sit_monitor_title",
                isPursuit = false,
                modeIndex = 0
            )
            hour >= 21 || hour < 5 -> SmartRecommendation(
                Icons.Rounded.Bedtime,
                "gym_sit_night_title",
                isPursuit = false,
                modeIndex = 2
            )
            score in 0..55 -> SmartRecommendation(
                Icons.Rounded.DesktopWindows,
                "gym_sit_monitor_title",
                isPursuit = false,
                modeIndex = 0
            )
            score in 56..75 -> SmartRecommendation(
                Icons.Rounded.WaterDrop,
                "gym_sit_dry_title",
                isPursuit = false,
                modeIndex = 1
            )
            else -> SmartRecommendation(
                Icons.Rounded.Smartphone,
                "gym_sit_scroll_title",
                isPursuit = true,
                modeIndex = 1
            )
        }
    }
    val isRecLocked = if (recommendation.isPursuit) {
        !isPursuitUnlocked && recommendation.modeIndex > 0
    } else {
        !isFocusUnlocked && recommendation.modeIndex > 0
    }

    IrisAdaptiveScrollContainer(modifier = modifier) { metrics ->
        IrisScreenHeader(sessionModel.tr("gym_header"), sessionModel.tr("gym_sub"))

        // 1. Sleek 1-Line Smart Prescription Strip with Progressive Disclosure (?) Tooltip
        var showRxInfoDialog by remember { mutableStateOf(false) }
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    if (isRecLocked) {
                        onOpenPaywall()
                    } else if (recommendation.isPursuit) {
                        onNavigateToPursuitMode(recommendation.modeIndex)
                    } else {
                        onNavigateToGym(recommendation.modeIndex)
                    }
                },
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = CircleShape,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = recommendation.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = sessionModel.tr("gym_situation_title"),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = sessionModel.tr(recommendation.titleKey),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = { showRxInfoDialog = true },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                        contentDescription = sessionModel.tr("gym_situation_title"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Icon(
                    painter = painterResource(id = if (isRecLocked) R.drawable.ic_ms_lock else R.drawable.ic_ms_play_arrow),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        if (showRxInfoDialog) {
            AlertDialog(
                onDismissRequest = { showRxInfoDialog = false },
                title = { Text(sessionModel.tr("gym_situation_title"), fontWeight = FontWeight.Bold, fontSize = 16.sp) },
                text = { Text(sessionModel.tr("gym_situation_hint"), fontSize = 13.sp, lineHeight = 19.sp) },
                confirmButton = {
                    TextButton(onClick = { showRxInfoDialog = false }) {
                        Text(sessionModel.tr("btn_close"), fontWeight = FontWeight.Bold)
                    }
                }
            )
        }

        // 2~4. Start-Guide Inspired Sleek 3-Card Hub (Eye Checkup / Focus 8 / Stretch 8)
        val auroraPalette = rememberCareAuroraPalette()
        val isDark = auroraPalette.isDark
        val accentCheck = auroraPalette.accent
        val accentFocus = if (isDark) Color(0xFF7DD3FC) else Color(0xFF0284C7)
        val accentPursuit = if (isDark) Color(0xFFC4B5FD) else Color(0xFF7C3AED)

        @Composable
        fun ShowcaseHubCard(
            iconRes: Int,
            accent: Color,
            title: String,
            subtitle: String,
            badgeText: String? = null,
            onClick: () -> Unit,
            modifier: Modifier = Modifier
        ) {
            Surface(
                modifier = modifier
                    .fillMaxWidth()
                    .clickable(onClick = onClick),
                shape = RoundedCornerShape(20.dp),
                color = auroraPalette.glassCard,
                border = BorderStroke(1.2.dp, accent.copy(alpha = if (isDark) 0.38f else 0.42f)),
                tonalElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        color = accent.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(id = iconRes),
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = title,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = auroraPalette.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitle,
                            fontSize = 12.5.sp,
                            color = auroraPalette.mutedText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 17.sp
                        )
                        if (!badgeText.isNullOrBlank()) {
                            Surface(
                                color = accent.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.padding(top = 3.dp)
                            ) {
                                Text(
                                    text = badgeText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    Surface(
                        color = accent,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = sessionModel.tr("gym_start_pill"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isDark) Color(0xFF062118) else Color.White,
                                maxLines = 1
                            )
                            Icon(
                                painter = painterResource(id = R.drawable.ic_ms_chevron_right),
                                contentDescription = null,
                                tint = if (isDark) Color(0xFF062118) else Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }

        val latestBadge = checkHistory.firstOrNull()?.let { latest ->
            sessionModel.tr("clarity_latest_record_fmt").format(latest.dateLabel, latest.score, latest.maxScore)
        }

        ShowcaseHubCard(
            iconRes = R.drawable.ic_ms_ophthalmology,
            accent = accentCheck,
            title = sessionModel.tr("gym_exam_card_title"),
            subtitle = sessionModel.tr("onb_showcase_c1_sub"),
            badgeText = latestBadge,
            onClick = onNavigateToExam
        )

        if (metrics.isTwoPane) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(metrics.sectionSpacing),
                verticalAlignment = Alignment.Top
            ) {
                ShowcaseHubCard(
                    iconRes = R.drawable.ic_ms_center_focus_strong,
                    accent = accentFocus,
                    title = sessionModel.tr("onb_showcase_c2_title"),
                    subtitle = sessionModel.tr("onb_showcase_c2_sub"),
                    onClick = { onNavigateToGym(-1) },
                    modifier = Modifier.weight(1f)
                )
                ShowcaseHubCard(
                    iconRes = R.drawable.ic_ms_all_inclusive,
                    accent = accentPursuit,
                    title = sessionModel.tr("onb_showcase_c3_title"),
                    subtitle = sessionModel.tr("onb_showcase_c3_sub"),
                    onClick = { onNavigateToPursuitMode(-1) },
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            ShowcaseHubCard(
                iconRes = R.drawable.ic_ms_center_focus_strong,
                accent = accentFocus,
                title = sessionModel.tr("onb_showcase_c2_title"),
                subtitle = sessionModel.tr("onb_showcase_c2_sub"),
                onClick = { onNavigateToGym(-1) }
            )
            ShowcaseHubCard(
                iconRes = R.drawable.ic_ms_all_inclusive,
                accent = accentPursuit,
                title = sessionModel.tr("onb_showcase_c3_title"),
                subtitle = sessionModel.tr("onb_showcase_c3_sub"),
                onClick = { onNavigateToPursuitMode(-1) }
            )
        }

        // 5. Goal Achievement Card at the bottom
        GoalAchievementCard(sessionModel)
    }
}
