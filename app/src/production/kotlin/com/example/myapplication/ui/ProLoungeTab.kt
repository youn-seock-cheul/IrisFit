package com.example.myapplication.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import com.example.myapplication.R
import com.example.myapplication.ai.GeminiNanoCoachManager
import com.example.myapplication.data.AppIconTheme
import com.example.myapplication.data.DynamicIconManager
import com.example.myapplication.data.PreferencesManager
import com.example.myapplication.data.SnowmanGalleryManager
import com.example.myapplication.model.PlanType
import com.example.myapplication.session.GuidedSessionViewModel
import kotlinx.coroutines.launch

@Composable
fun ProSubscriptionTab(
    sessionModel: GuidedSessionViewModel,
    modifier: Modifier = Modifier,
    onOpenPaywall: () -> Unit = {},
    onOpenAiCoach: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val subscriptionState by sessionModel.entitlementManager.subscriptionState.collectAsState()
    val isUnlocked = subscriptionState.isUnlocked

    var showFatigueReportDialog by remember { mutableStateOf(false) }
    var activeIconIndex by remember { mutableIntStateOf(DynamicIconManager.getActiveIconIndex(context)) }

    var fatigueReportText by remember { mutableStateOf("") }
    var isGeneratingReport by remember { mutableStateOf(false) }
    var reportModelState by remember { mutableStateOf(GeminiNanoCoachManager.ModelState.UNKNOWN) }

    val stats = sessionModel.eyeBatteryStats
    val effectiveHealth = sessionModel.effectiveHealthSignals

    // Unified 48-slot breakdown directly from ViewModel
    val slotStatuses = remember(stats, sessionModel.records, effectiveHealth) {
        sessionModel.computeTodaySlotBreakdown()
    }
    val (dangerMins, warningMins, cautionMins, optimalMins) = remember(slotStatuses) {
        var danger = 0
        var warning = 0
        var caution = 0
        var optimal = 0
        slotStatuses.forEach { st ->
            when (st) {
                com.example.myapplication.session.EyeFatigueStatus.OPTIMAL -> optimal += 30
                com.example.myapplication.session.EyeFatigueStatus.CAUTION -> caution += 30
                com.example.myapplication.session.EyeFatigueStatus.WARNING -> warning += 30
                com.example.myapplication.session.EyeFatigueStatus.DANGER -> danger += 30
                com.example.myapplication.session.EyeFatigueStatus.UNMEASURED -> Unit
            }
        }
        listOf(danger, warning, caution, optimal)
    }

    val totalRecordsCount = sessionModel.records.size
    val totalElapsedSlotMins = (dangerMins + warningMins + cautionMins + optimalMins).coerceAtLeast(30)

    val snowmanCollection by SnowmanGalleryManager.collectionList.collectAsState()

    val membershipBanner: @Composable () -> Unit = {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, Color(0xFF334155))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color(0xFF334155),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "웰컴 체험 중",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFE2E8F0),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = "WELCOME PRO · D-${subscriptionState.trialDaysRemaining.coerceAtLeast(1)} 남음",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Text(
                    text = "90일 무료 체험 기간 중입니다.",
                    fontSize = 12.5.sp,
                    color = Color(0xFF94A3B8)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onOpenPaywall,
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White)
                    ) {
                        Text(
                            text = "정식 멤버십 미리 구독",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = Color(0xFF0F172A)
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenPaywall,
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, Color(0xFF475569)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFCBD5E1))
                    ) {
                        Text(
                            text = "기존 구독 복원",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }

    val insightsCard: @Composable () -> Unit = {
        IrisCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Insights,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = sessionModel.tr("pro_toolkit_report_title"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                IrisPill("BETA")
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(7.dp)),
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricMiniStat(sessionModel.tr("status_optimal"), "${optimalMins / 60}h${optimalMins % 60}m", Color(0xFF10B981))
                MetricMiniStat(sessionModel.tr("status_caution"), "${cautionMins / 60}h${cautionMins % 60}m", Color(0xFFD97706))
                MetricMiniStat(sessionModel.tr("status_warning"), "${warningMins / 60}h${warningMins % 60}m", Color(0xFFEA580C))
                MetricMiniStat(sessionModel.tr("status_danger"), "${dangerMins / 60}h${dangerMins % 60}m", Color(0xFFDC2626))
            }

            Button(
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
                modifier = Modifier.fillMaxWidth().height(46.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(imageVector = Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = sessionModel.tr("pro_generate_ai_report_btn"),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    IrisAdaptiveScrollContainer(modifier = modifier) { metrics ->
        val headerSubtitle = when (subscriptionState.planType) {
            PlanType.FREE_TRIAL -> sessionModel.tr("pro_tab_sub").format(subscriptionState.trialDaysRemaining)
            PlanType.FAMILY_HOST, PlanType.FAMILY_MEMBER -> sessionModel.tr("pro_pass_active_title")
            PlanType.EXPIRED, PlanType.FREE -> sessionModel.tr("pro_pass_free_title")
        }
        IrisScreenHeader(
            sessionModel.tr("pro_tab_title"),
            headerSubtitle
        )

        // 1. Exact Original Membership Pass Banner at the Very Top
        membershipBanner()

        // 2. Sanctuary Icons Card
        IrisCard {
            IrisCardHeader(
                icon = R.drawable.ic_ms_workspace_premium,
                title = sessionModel.tr("sanctuary_icons_title"),
                subtitle = sessionModel.tr("sanctuary_icons_sub"),
                badge = if (!isUnlocked) "PRO" else "$totalRecordsCount",
                badgeIcon = if (!isUnlocked) R.drawable.ic_ms_lock else R.drawable.ic_ms_check_circle
            )

            val cols = metrics.iconGridColumns
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DynamicIconManager.iconThemes.chunked(cols).forEach { rowThemes ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowThemes.forEach { theme ->
                            val requiredCount = when {
                                theme.index <= 4 -> 0
                                theme.index == 5 -> 1
                                theme.index == 6 -> 2
                                theme.index == 7 -> 3
                                theme.index == 8 -> 5
                                theme.index == 9 -> 7
                                else -> 10
                            }
                            val themeUnlocked = theme.index == 1 || (isUnlocked && totalRecordsCount >= requiredCount)
                            val isApplied = activeIconIndex == theme.index
                            val themeTitle = sessionModel.tr(theme.titleKey)
                            val themeDesc = sessionModel.tr(theme.descKey)
                            val tierColor = Color(theme.tierAccentHex)

                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        if (theme.index > 1 && !isUnlocked) {
                                            Toast.makeText(context, sessionModel.tr("pro_trial_locked_badge"), Toast.LENGTH_SHORT).show()
                                            onOpenPaywall()
                                        } else if (!themeUnlocked) {
                                            Toast.makeText(
                                                context,
                                                sessionModel.tr("sanctuary_icon_locked_fmt").format(requiredCount),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        } else {
                                            activeIconIndex = theme.index
                                            DynamicIconManager.switchAppIcon(context, theme.index)
                                            Toast.makeText(
                                                context,
                                                sessionModel.tr("sanctuary_icon_applied_fmt").format(themeTitle),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    },
                                color = if (isApplied) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    width = if (isApplied) 1.6.dp else if (theme.index >= 8) 1.2.dp else 1.dp,
                                    color = when {
                                        isApplied -> MaterialTheme.colorScheme.primary
                                        theme.index >= 8 -> tierColor.copy(alpha = 0.55f)
                                        else -> MaterialTheme.colorScheme.outlineVariant
                                    }
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AdaptiveLauncherIconPreview(
                                        theme = theme,
                                        size = 46.dp
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Surface(
                                                color = tierColor.copy(alpha = 0.16f),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = theme.tierBadge,
                                                    fontSize = 8.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = tierColor,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                    maxLines = 1
                                                )
                                            }
                                            if (isApplied) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            } else if (!themeUnlocked) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Lock,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = themeTitle,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (themeUnlocked) {
                                                if (isApplied) sessionModel.tr("sanctuary_icon_active") else themeDesc
                                            } else {
                                                sessionModel.tr("sanctuary_icon_req_fmt").format(requiredCount)
                                            },
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        repeat(cols - rowThemes.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // 3. 24h Biometric Insights
        insightsCard()

        // 4. Lumi Friends Gallery Card
        IrisCard {
            IrisCardHeader(
                icon = R.drawable.ic_ms_workspace_premium,
                title = sessionModel.tr("gallery_title"),
                subtitle = "아트토이 조디악 컬렉션 12종 수집 현황",
                badge = "${snowmanCollection.size}/12"
            )
            IrisBodyText("눈 휴식 및 훈련을 통해 수집한 귀여운 루미 프랜즈 아트토이 컬렉션을 만나보세요.")
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "현재 수집된 루미 프랜즈: ${snowmanCollection.size}개",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    IrisPill(if (snowmanCollection.size >= 12) "COMPLETE" else "COLLECTING")
                }
            }
        }
    }

    // Professional High-End Deep Analysis Report Dialog with Charts, Metrics & Email Export
    if (showFatigueReportDialog) {
        AlertDialog(
            onDismissRequest = { showFatigueReportDialog = false },
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(sessionModel.tr("pro_report_dialog_title"), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                    IrisPill("CLINICAL GRADE")
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 480.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Report Metadata Header
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Report ID: #IRIS-REP-${System.currentTimeMillis() % 100000}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "분석 엔진: 온디바이스 Gemini Nano (Beta) · 기기 내 보안 처리",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Biometric Distribution Chart Bar
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("24시간 생체 시력 컨디션 분포", fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("최적 ${optimalMins / 60}h", fontSize = 10.sp, color = Color(0xFF10B981), fontWeight = FontWeight.Bold)
                            Text("주의 ${cautionMins / 60}h", fontSize = 10.sp, color = Color(0xFFD97706), fontWeight = FontWeight.Bold)
                            Text("경고 ${warningMins / 60}h", fontSize = 10.sp, color = Color(0xFFEA580C), fontWeight = FontWeight.Bold)
                            Text("위험 ${dangerMins / 60}h", fontSize = 10.sp, color = Color(0xFFDC2626), fontWeight = FontWeight.Bold)
                        }
                    }

                    // Key Metrics Grid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("눈 배터리 점수", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${stats.eyeHealthScore.coerceAtLeast(0)}%", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("누적 훈련 횟수", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${totalRecordsCount}회", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // AI Narrative Insights
                    Text("AI 심층 분석 코멘트", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    if (isGeneratingReport) {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(120.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = fatigueReportText,
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Email Export Button
                    Button(
                        onClick = {
                            val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                                data = Uri.parse("mailto:")
                                putExtra(Intent.EXTRA_SUBJECT, "[IrisFit] 24시간 AI 눈 피로 심층 분석 리포트")
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "=== IrisFit Clinical Vision Wellness Report ===\n\n${fatigueReportText}\n\n[Biometric Summary]\n- Optimal: ${optimalMins / 60}h\n- Caution: ${cautionMins / 60}h\n- Warning: ${warningMins / 60}h\n- Danger: ${dangerMins / 60}h\n- Eye Battery Score: ${stats.eyeHealthScore}%\n\nGenerated securely via On-Device Gemini Nano."
                                )
                            }
                            try {
                                context.startActivity(emailIntent)
                            } catch (_: Exception) {
                                Toast.makeText(context, "이메일 앱을 실행할 수 없습니다.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(imageVector = Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("✉️ 심층 리포트 이메일로 전송 (Email)", fontWeight = FontWeight.Bold)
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
private fun MetricMiniStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, CircleShape)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(text = value, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text(text = label, fontSize = 9.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun AdaptiveLauncherIconPreview(theme: AppIconTheme, size: Dp) {
    val context = LocalContext.current
    val bitmap = remember(theme.index) {
        try {
            val drawableId = when (theme.index) {
                1 -> R.drawable.ic_launcher_theme_1
                2 -> R.drawable.ic_launcher_theme_2
                3 -> R.drawable.ic_launcher_theme_3
                4 -> R.drawable.ic_launcher_theme_4
                5 -> R.drawable.ic_launcher_theme_5
                6 -> R.drawable.ic_launcher_theme_6
                7 -> R.drawable.ic_launcher_theme_7
                8 -> R.drawable.ic_launcher_theme_8
                9 -> R.drawable.ic_launcher_theme_9
                else -> R.drawable.ic_launcher_theme_10
            }
            ContextCompat.getDrawable(context, drawableId)?.toBitmap()?.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }

    Surface(
        modifier = Modifier.size(size),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                modifier = Modifier.fillMaxSize().padding(6.dp),
                contentScale = ContentScale.Fit
            )
        } else {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.WorkspacePremium,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
