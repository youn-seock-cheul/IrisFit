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

        // 1. Sleek 1-Line Smart Prescription Strip with clear explanation
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
            Text(
                text = "💡 현재 눈 피로도와 시간대를 실시간 분석하여, 지금 가장 필요한 1탭 맞춤 훈련을 즉시 실행해 드립니다.",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        // 2. Moved to 2nd position: "눈동자 자가 점검" (Professional Expert Exam Card, no version label)
        IrisCard {
            IrisCardHeader(
                icon = R.drawable.ic_ms_ophthalmology,
                title = "눈동자 자가 점검",
                subtitle = sessionModel.tr("gym_exam_meta")
            )

            IrisBodyText("4대 정밀 안과 자가 검진(시력, 난시, 중심시야, 대비 감도)을 통해 현재 시각 컨디션을 객관적으로 점검합니다.")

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

            Button(
                onClick = onNavigateToExam,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(painter = painterResource(id = R.drawable.ic_ms_check_circle), contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "눈동자 자가 점검 시작하기",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp
                )
            }
        }

        // 3. Focus Training Card (Large multi-sentence rich action button, no sub-buttons, no expert badge)
        val focusCard: @Composable () -> Unit = {
            IrisCard {
                IrisCardHeader(
                    icon = R.drawable.ic_ms_center_focus_strong,
                    title = sessionModel.tr("gym_focus_title"),
                    subtitle = sessionModel.tr("gym_focus_meta")
                )

                IrisBodyText("가까운 곳과 먼 곳을 교대로 응시하며 초점 조절 근육(모체근)의 긴장을 부드럽게 이완하고 장시간 화면 응시 피로를 즉시 해소합니다.")

                Button(
                    onClick = { onNavigateToGym(-1) },
                    modifier = Modifier.fillMaxWidth().height(76.dp),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(painter = painterResource(id = R.drawable.ic_ms_play_arrow), contentDescription = null, modifier = Modifier.size(24.dp))
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "원근 조절 훈련 시작",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp
                            )
                            Text(
                                text = "• 초점 조절 근육 이완\n• 장시간 응시 피로 해소",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                                lineHeight = 14.sp
                            )
                        }
                    }
                }
            }
        }

        // 4. Pursuit Training Card (Large multi-sentence rich action button, no sub-buttons, no expert badge)
        val pursuitCard: @Composable () -> Unit = {
            IrisCard {
                IrisCardHeader(
                    icon = R.drawable.ic_ms_all_inclusive,
                    title = sessionModel.tr("gym_pursuit_title"),
                    subtitle = sessionModel.tr("gym_pursuit_meta")
                )

                IrisBodyText("움직이는 표적을 눈동자로 부드럽게 따라가며 외안근 긴장을 풀고 안구 유연성을 높여 안구건조 및 시야 좁아짐을 예방합니다.")

                Button(
                    onClick = { onNavigateToPursuitMode(-1) },
                    modifier = Modifier.fillMaxWidth().height(76.dp),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(painter = painterResource(id = R.drawable.ic_ms_play_arrow), contentDescription = null, modifier = Modifier.size(24.dp))
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "시선 추적 훈련 시작",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp
                            )
                            Text(
                                text = "• 외안근 긴장 해소 및 유연성\n• 안구건조 및 시야 피로 예방",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                                lineHeight = 14.sp
                            )
                        }
                    }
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
    }
}
