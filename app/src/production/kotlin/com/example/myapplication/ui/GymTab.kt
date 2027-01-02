package com.example.myapplication.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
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

    IrisAdaptiveScrollContainer(
        modifier = modifier,
        inlineScrollMoreAffordance = true
    ) { metrics ->
        IrisScreenHeader(sessionModel.tr("gym_header"), sessionModel.tr("gym_sub"))

        // Theme-aware palette (also reused by the hero card and secondary hub cards below)
        val auroraPalette = rememberCareAuroraPalette()
        val isDark = auroraPalette.isDark
        val accentCheck = auroraPalette.accent
        val accentFocus = auroraPalette.accent
        val accentPursuit = auroraPalette.accent

        // 1. Primary CTA Hero Card: 1-Tap Smart Prescription
        //    Airy pastel mint→cyan surface/border + matching pastel Play pill (unified IrisFit CTA style).
        val heroMint = if (isDark) Color(0xFF34D399) else Color(0xFF10B981)
        val heroCyan = if (isDark) Color(0xFF22D3EE) else Color(0xFF06B6D4)
        val heroCtaStart = if (isDark) Color(0xFF123A32) else Color(0xFFA7F3D0)
        val heroCtaEnd = if (isDark) Color(0xFF0E3542) else Color(0xFFA5F3FC)
        val heroCtaText = if (isDark) Color(0xFFC7F9EC) else Color(0xFF065F46)
        val heroCtaAccent = if (isDark) Color(0xFF5EEAD4) else Color(0xFF059669)
        val heroCtaBorder = heroCtaAccent.copy(alpha = if (isDark) 0.30f else 0.28f)
        val heroBrush = remember(isDark) { Brush.horizontalGradient(listOf(heroCtaStart, heroCtaEnd)) }
        val heroSurfaceBrush = remember(isDark, auroraPalette.glassCard) {
            Brush.linearGradient(
                listOf(
                    lerp(auroraPalette.glassCard, heroMint, if (isDark) 0.22f else 0.14f),
                    lerp(auroraPalette.glassCard, heroCyan, if (isDark) 0.18f else 0.12f)
                )
            )
        }
        val heroBorderBrush = remember(isDark) {
            Brush.linearGradient(
                listOf(
                    heroMint.copy(alpha = if (isDark) 0.62f else 0.55f),
                    heroCyan.copy(alpha = if (isDark) 0.58f else 0.50f)
                )
            )
        }
        val heroAccentText = if (isDark) Color(0xFF5EEAD4) else Color(0xFF0F766E)

        var showRxInfoDialog by remember { mutableStateOf(false) }
        val onHeroClick: () -> Unit = {
            if (isRecLocked) {
                onOpenPaywall()
            } else if (recommendation.isPursuit) {
                onNavigateToPursuitMode(recommendation.modeIndex)
            } else {
                onNavigateToGym(recommendation.modeIndex)
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(heroSurfaceBrush)
                .border(1.5.dp, heroBorderBrush, RoundedCornerShape(20.dp))
                .clickable(onClick = onHeroClick)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(heroCtaAccent.copy(alpha = if (isDark) 0.16f else 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = recommendation.icon,
                        contentDescription = null,
                        tint = heroCtaAccent,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = sessionModel.tr("gym_situation_title"),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = heroAccentText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = sessionModel.tr(recommendation.titleKey),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = auroraPalette.primaryText,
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
                        tint = auroraPalette.mutedText,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(heroBrush)
                        .border(1.dp, heroCtaBorder, RoundedCornerShape(999.dp))
                        .clickable(onClick = onHeroClick)
                        .padding(horizontal = 13.dp, vertical = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = if (isRecLocked) R.drawable.ic_ms_lock else R.drawable.ic_ms_play_arrow),
                            contentDescription = null,
                            tint = heroCtaText,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = sessionModel.tr("gym_start_pill"),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = heroCtaText,
                            maxLines = 1
                        )
                    }
                }
            }
        }
        if (showRxInfoDialog) {
            ScaledAlertDialog(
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

        // 2~4. Secondary Hub Cards (Eye Checkup / Focus 8 / Stretch 8)
        //      Deliberately toned down (soft border, tighter padding, outlined tinted Start pill)
        //      so they never compete with the primary 1-tap hero card above.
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
                shape = RoundedCornerShape(18.dp),
                color = auroraPalette.glassCard.copy(alpha = if (isDark) 0.78f else 0.88f),
                border = BorderStroke(1.dp, accent.copy(alpha = if (isDark) 0.20f else 0.22f)),
                tonalElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = accent.copy(alpha = 0.10f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(id = iconRes),
                                contentDescription = null,
                                tint = accent.copy(alpha = 0.9f),
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = auroraPalette.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitle,
                            fontSize = 12.sp,
                            color = auroraPalette.mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 16.sp
                        )
                        if (!badgeText.isNullOrBlank()) {
                            Surface(
                                color = accent.copy(alpha = 0.10f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.padding(top = 2.dp)
                            ) {
                                Text(
                                    text = badgeText,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Surface(
                        color = accent.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.42f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = sessionModel.tr("gym_start_pill"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                maxLines = 1
                            )
                            Icon(
                                painter = painterResource(id = R.drawable.ic_ms_chevron_right),
                                contentDescription = null,
                                tint = accent,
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
