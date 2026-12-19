package com.example.myapplication.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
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
    var showSmartEyeCheckDialog by remember { mutableStateOf(false) }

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

    val focusRxModes = remember {
        listOf(
            GymRxCardItem(R.drawable.ic_ms_all_inclusive, "gym_focus_rx_1_title", "gym_focus_rx_1_desc", "gym_focus_rx_1_badge", Icons.Rounded.DesktopWindows),
            GymRxCardItem(R.drawable.ic_ms_bolt, "gym_focus_rx_2_title", "gym_focus_rx_2_desc", "gym_focus_rx_2_badge", Icons.Rounded.WaterDrop),
            GymRxCardItem(R.drawable.ic_ms_radio_button_unchecked, "gym_focus_rx_3_title", "gym_focus_rx_3_desc", "gym_focus_rx_3_badge", Icons.Rounded.Spa),
            GymRxCardItem(R.drawable.ic_ms_target, "gym_focus_rx_4_title", "gym_focus_rx_4_desc", "gym_focus_rx_4_badge", Icons.Rounded.Smartphone)
        )
    }

    val pursuitRxModes = remember {
        listOf(
            GymRxCardItem(R.drawable.ic_ms_all_inclusive, "pursuit_rx_1_title", "pursuit_rx_1_desc", "pursuit_rx_1_badge", Icons.Rounded.DesktopWindows),
            GymRxCardItem(R.drawable.ic_ms_gesture, "pursuit_rx_2_title", "pursuit_rx_2_desc", "pursuit_rx_2_badge", Icons.Rounded.Smartphone),
            GymRxCardItem(R.drawable.ic_ms_radio_button_unchecked, "pursuit_rx_3_title", "pursuit_rx_3_desc", "pursuit_rx_3_badge", Icons.Rounded.Visibility),
            GymRxCardItem(R.drawable.ic_ms_show_chart, "pursuit_rx_4_title", "pursuit_rx_4_desc", "pursuit_rx_4_badge", Icons.Rounded.Bedtime)
        )
    }

    IrisAdaptiveScrollContainer(modifier = modifier) { metrics ->
        IrisScreenHeader(sessionModel.tr("gym_header"), sessionModel.tr("gym_sub"))

        // 1. Sleek 1-Line Smart Prescription Strip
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
                horizontalArrangement = Arrangement.spacedBy(12.dp)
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
                Icon(
                    painter = painterResource(id = if (isRecLocked) R.drawable.ic_ms_lock else R.drawable.ic_ms_play_arrow),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        val focusCard: @Composable () -> Unit = {
            IrisCard {
                IrisCardHeader(
                    icon = R.drawable.ic_ms_center_focus_strong,
                    title = sessionModel.tr("gym_focus_title"),
                    subtitle = sessionModel.tr("gym_focus_meta"),
                    badge = if (!isFocusUnlocked) "PRO" else null
                )

                GymRxModeGrid(
                    sessionModel = sessionModel,
                    rxModes = focusRxModes,
                    isUnlocked = isFocusUnlocked,
                    onNavigate = onNavigateToGym,
                    onOpenPaywall = onOpenPaywall,
                    columns = if (metrics.isTwoPane) 1 else metrics.rxGridColumns
                )

                OutlinedButton(
                    onClick = { onNavigateToGym(-1) },
                    modifier = Modifier.fillMaxWidth().height(42.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = sessionModel.tr("gym_focus_btn"),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                }
            }
        }

        val pursuitCard: @Composable () -> Unit = {
            IrisCard {
                IrisCardHeader(
                    icon = R.drawable.ic_ms_all_inclusive,
                    title = sessionModel.tr("gym_pursuit_title"),
                    subtitle = sessionModel.tr("gym_pursuit_meta"),
                    badge = if (!isPursuitUnlocked) "PRO" else null
                )

                GymRxModeGrid(
                    sessionModel = sessionModel,
                    rxModes = pursuitRxModes,
                    isUnlocked = isPursuitUnlocked,
                    onNavigate = onNavigateToPursuitMode,
                    onOpenPaywall = onOpenPaywall,
                    columns = if (metrics.isTwoPane) 1 else metrics.rxGridColumns
                )

                OutlinedButton(
                    onClick = { onNavigateToPursuitMode(-1) },
                    modifier = Modifier.fillMaxWidth().height(42.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = sessionModel.tr("gym_pursuit_btn"),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                }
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

        // 3. Compact 40cm Posture & Screen Clarity Self-Check Card + Latest History Pill
        IrisCard {
            IrisCardHeader(
                icon = R.drawable.ic_ms_ophthalmology,
                title = sessionModel.tr("gym_exam_title"),
                subtitle = sessionModel.tr("gym_exam_meta")
            )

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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { showSmartEyeCheckDialog = true },
                    modifier = Modifier.weight(1f).height(44.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Rounded.Straighten, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = sessionModel.tr("camera_exam_btn_test_start"),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = onNavigateToExam,
                    modifier = Modifier.weight(1f).height(44.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(painter = painterResource(id = R.drawable.ic_ms_check_circle), contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = sessionModel.tr("gym_exam_btn"),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    if (showSmartEyeCheckDialog) {
        SmartDistanceEyeCheckDialog(
            sessionModel = sessionModel,
            onDismiss = { showSmartEyeCheckDialog = false }
        )
    }
}
