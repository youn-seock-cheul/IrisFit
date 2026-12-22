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

        // 2. Moved to 2nd position: "눈동자 자가 점검"
        IrisCard {
            IrisCardHeader(
                icon = R.drawable.ic_ms_ophthalmology,
                title = sessionModel.tr("gym_exam_card_title"),
                subtitle = sessionModel.tr("gym_exam_meta")
            )

            IrisBodyText(sessionModel.tr("gym_exam_card_desc"))

            checkHistory.firstOrNull()?.let { latest ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = sessionModel.tr("clarity_latest_record_fmt").format(latest.dateLabel, latest.score, latest.maxScore),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = sessionModel.tr("clarity_record_count_fmt").format(checkHistory.size),
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            IrisPrimaryButton(
                text = sessionModel.tr("gym_start_exam_btn"),
                shortText = sessionModel.tr("gym_start_exam_btn_short"),
                icon = R.drawable.ic_ms_check_circle,
                onClick = onNavigateToExam
            )
        }

        // 3. Focus Training Card
        val focusCard: @Composable () -> Unit = {
            IrisCard {
                IrisCardHeader(
                    icon = R.drawable.ic_ms_center_focus_strong,
                    title = sessionModel.tr("gym_focus_title"),
                    subtitle = sessionModel.tr("gym_focus_meta")
                )

                IrisBodyText(sessionModel.tr("gym_focus_card_desc"))

                IrisPrimaryButton(
                    text = sessionModel.tr("gym_start_focus_btn"),
                    shortText = sessionModel.tr("gym_start_focus_btn_short"),
                    icon = R.drawable.ic_ms_play_arrow,
                    onClick = { onNavigateToGym(-1) }
                )
            }
        }

        // 4. Pursuit Training Card
        val pursuitCard: @Composable () -> Unit = {
            IrisCard {
                IrisCardHeader(
                    icon = R.drawable.ic_ms_all_inclusive,
                    title = sessionModel.tr("gym_pursuit_title"),
                    subtitle = sessionModel.tr("gym_pursuit_meta")
                )

                IrisBodyText(sessionModel.tr("gym_pursuit_card_desc"))

                IrisPrimaryButton(
                    text = sessionModel.tr("gym_start_pursuit_btn"),
                    shortText = sessionModel.tr("gym_start_pursuit_btn_short"),
                    icon = R.drawable.ic_ms_play_arrow,
                    onClick = { onNavigateToPursuitMode(-1) }
                )
            }
        }

        if (metrics.isTwoPane) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(metrics.sectionSpacing),
                verticalAlignment = Alignment.Top
            ) {
                Box(modifier = Modifier.weight(1f)) { focusCard() }
                Box(modifier = Modifier.weight(1f)) { pursuitCard() }
            }
        } else {
            focusCard()
            pursuitCard()
        }

        // 5. Goal Achievement Card at the very bottom
        GoalAchievementCard(sessionModel)
    }
}
