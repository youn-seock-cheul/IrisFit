package com.example.myapplication.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.SystemClock
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.myapplication.BuildConfig
import com.example.myapplication.R
import com.example.myapplication.data.AppVersionManager
import com.example.myapplication.reminder.BreakReminderScheduler
import com.example.myapplication.session.EyeBatteryEngine
import com.example.myapplication.session.EyeFatigueStatus
import com.example.myapplication.session.GuidedSessionViewModel
import java.time.LocalDate

// Text autosizing for tile labels with accessibility-compliant minimum font sizes (min 10.sp for readability).
private val TileLabelAutoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = 12.sp, stepSize = 0.5.sp)
private val TileValueAutoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = 16.sp, stepSize = 0.5.sp)
private val TileEffectAutoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = 11.sp, stepSize = 0.5.sp)

@Composable
fun EyePedometerCard(
    sessionModel: GuidedSessionViewModel,
    onNavigateToGym: () -> Unit = {},
    onNavigateToPursuit: () -> Unit = {}
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(60_000L)
            sessionModel.refreshDate()
            sessionModel.refreshBattery()
        }
    }
    val stats = sessionModel.eyeBatteryStats

    // 4-Tier Container Colors (CPO Light Mode Pastel White Tint & Dark Mode Separation)
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val cardBgColor = if (isDark) {
        when (stats.fatigueStatus) {
            EyeFatigueStatus.OPTIMAL -> Color(0xFF1B3A2B)
            EyeFatigueStatus.CAUTION -> Color(0xFF382B14)
            EyeFatigueStatus.WARNING -> Color(0xFF3D2513)
            EyeFatigueStatus.DANGER -> Color(0xFF3C1F1F)
            EyeFatigueStatus.UNMEASURED -> Color(0xFF262626)
        }
    } else {
        when (stats.fatigueStatus) {
            EyeFatigueStatus.OPTIMAL -> Color(0xFFF4FBF7)
            EyeFatigueStatus.CAUTION -> Color(0xFFFEFDF5)
            EyeFatigueStatus.WARNING -> Color(0xFFFFF8F3)
            EyeFatigueStatus.DANGER -> Color(0xFFFFF5F5)
            EyeFatigueStatus.UNMEASURED -> Color(0xFFF8FAFC)
        }
    }

    val cardBorderColor = if (isDark) null else {
        when (stats.fatigueStatus) {
            EyeFatigueStatus.OPTIMAL -> Color(0xFFA7F3D0)
            EyeFatigueStatus.CAUTION -> Color(0xFFFDE68A)
            EyeFatigueStatus.WARNING -> Color(0xFFFED7AA)
            EyeFatigueStatus.DANGER -> Color(0xFFFECACA)
            EyeFatigueStatus.UNMEASURED -> Color(0xFFE2E8F0)
        }
    }

    val statusColor = if (isDark) {
        when (stats.fatigueStatus) {
            EyeFatigueStatus.OPTIMAL -> Color(0xFF00E676)
            EyeFatigueStatus.CAUTION -> Color(0xFFFFC107)
            EyeFatigueStatus.WARNING -> Color(0xFFFF9800)
            EyeFatigueStatus.DANGER -> Color(0xFFFF5252)
            EyeFatigueStatus.UNMEASURED -> Color(0xFFA0A0A0)
        }
    } else {
        when (stats.fatigueStatus) {
            EyeFatigueStatus.OPTIMAL -> Color(0xFF059669)
            EyeFatigueStatus.CAUTION -> Color(0xFFD97706)
            EyeFatigueStatus.WARNING -> Color(0xFFEA580C)
            EyeFatigueStatus.DANGER -> Color(0xFFDC2626)
            EyeFatigueStatus.UNMEASURED -> Color(0xFF64748B)
        }
    }

    val textColor = if (isDark) Color.White else Color(0xFF0F172A)
    val subtitleColor = if (isDark) Color.White.copy(alpha = 0.85f) else Color(0xFF475569)

    val isUnmeasured = stats.fatigueStatus == EyeFatigueStatus.UNMEASURED

    val infiniteTransition = rememberInfiniteTransition(label = "mascot_pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = cardBgColor,
            contentColor = textColor
        ),
        shape = RoundedCornerShape(20.dp),
        border = if (cardBorderColor != null) BorderStroke(1.5.dp, cardBorderColor) else null,
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 4.dp else 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // TOP HEADER ROW: Mascot + Title + Localized Subtitle Description + TOP RIGHT POSE BADGE
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .graphicsLayer(scaleX = scale, scaleY = scale)
                            .clip(CircleShape)
                            .background(statusColor.copy(alpha = 0.12f), CircleShape)
                            .testTag("battery_card_launcher_icon"),
                        contentAlignment = Alignment.Center
                    ) {
                        // App launcher icon tinted dynamically to battery status color (Danger, Warning, Caution, Optimal)
                        Icon(
                            painter = painterResource(id = R.drawable.ic_launcher_irisfit_foreground),
                            contentDescription = "IrisFit",
                            tint = statusColor,
                            modifier = Modifier.size(78.dp)
                        )
                    }
                    Column {
                        Text(sessionModel.tr("battery_card_name"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                        // [수정] 헬스커넥트 연동 여부에 따라 설명을 동적으로 전환
                        val subtitleText = if (sessionModel.healthConnectEnabled) {
                            sessionModel.tr("battery_card_sub") // "생체 정보 · 수면과 활동량으로 내 눈의 회복력을 계산합니다."
                        } else {
                            sessionModel.tr("battery_card_sub_no_health") // "화면 사용 시간을 측정하여 배터리량을 계산합니다. 생체 정보를 연동하면 더 정밀해 집니다."
                        }

                        Text(
                            text = subtitleText,
                            style = MaterialTheme.typography.bodySmall,
                            color = subtitleColor
                        )
                    }
                }

                // TOP RIGHT POSE BADGE (Single-line, un-wrapped, localized)
                Surface(
                    color = if (isDark) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (isDark) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = sessionModel.poseDetector.currentPose.iconRes),
                            contentDescription = null,
                            tint = if (isDark) statusColor else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = sessionModel.tr(sessionModel.poseDetector.currentPose.labelKey),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) statusColor else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            // STATS ROW: Status Label + Percentage
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.weight(1f, fill = false).padding(end = 8.dp),
                    color = statusColor.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IrisStatusDot(if (stats.fatigueStatus == EyeFatigueStatus.UNMEASURED) Color.Gray else statusColor, 8)
                        Text(
                            text = sessionModel.tr(if (isUnmeasured) "not_measured" else stats.fatigueStatus.labelKey),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) statusColor else Color(0xFF0F172A)
                        )
                    }
                }

                Text(
                    text = if (isUnmeasured || stats.eyeHealthScore < 0) "--%" else "${stats.eyeHealthScore}%",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = statusColor
                )
            }

            // GAUGE WITH 4-TIER LEGEND (Left 0% -> Right 100% Correct Order)
            val isGaugeMeasured = stats.fatigueStatus != EyeFatigueStatus.UNMEASURED && stats.eyeHealthScore >= 0
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LinearProgressIndicator(
                    progress = { if (isGaugeMeasured) (stats.eyeHealthScore.toFloat() / 100f).coerceIn(0f, 1.0f) else 0f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(RoundedCornerShape(6.dp)),
                    color = statusColor,
                    trackColor = statusColor.copy(alpha = 0.2f),
                    strokeCap = StrokeCap.Round
                )

                Row(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.weight(0.44f), contentAlignment = Alignment.Center) {
                        GaugeLegend(sessionModel.tr("legend_danger"), Color(0xFFFF5252), stats.fatigueStatus == EyeFatigueStatus.DANGER)
                    }
                    Box(modifier = Modifier.weight(0.20f), contentAlignment = Alignment.Center) {
                        GaugeLegend(sessionModel.tr("legend_warning"), Color(0xFFFF9800), stats.fatigueStatus == EyeFatigueStatus.WARNING)
                    }
                    Box(modifier = Modifier.weight(0.20f), contentAlignment = Alignment.Center) {
                        GaugeLegend(sessionModel.tr("legend_caution"), Color(0xFFFFC107), stats.fatigueStatus == EyeFatigueStatus.CAUTION)
                    }
                    Box(modifier = Modifier.weight(0.16f), contentAlignment = Alignment.Center) {
                        GaugeLegend(sessionModel.tr("legend_optimal"), Color(0xFF00E676), stats.fatigueStatus == EyeFatigueStatus.OPTIMAL)
                    }
                }
            }

            val healthSummary = sessionModel.healthBatterySummary
            val usageNotice = when (val usage = sessionModel.screenTimeResult) {
                is com.example.myapplication.data.ScreenTimeQueryResult.Success ->
                    if (usage.weightingAvailable) null else "screen_weights_unavailable"
                is com.example.myapplication.data.ScreenTimeQueryResult.QueryError -> "screen_usage_query_error"
                else -> null
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = if (isDark) MaterialTheme.colorScheme.surface else Color.White),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(painter = painterResource(id = R.drawable.ic_ms_lightbulb), contentDescription = null, tint = statusColor, modifier = Modifier.size(20.dp))
                    Column {
                        Text(
                            text = if (healthSummary.isEmpty()) sessionModel.tr(stats.fatigueStatus.descKey)
                                else healthSummary.joinToString("\n"),
                            modifier = if (healthSummary.isEmpty()) Modifier else Modifier.testTag("health_battery_summary"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        listOfNotNull(usageNotice, sessionModel.healthDataStatusKey).forEach { key ->
                            Text(sessionModel.tr(key), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }

            val gainFormat = sessionModel.tr("home_battery_gain")
            val restFmt = sessionModel.tr("fmt_rest_completed")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // 1. REST CARD (30s Rest)
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_rest_tile")
                        .clickable { sessionModel.prepare() },
                    color = if (isDark) Color(0xFF222732) else Color.White,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = if (isDark) 0.4f else 0.3f))
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(painter = painterResource(id = R.drawable.ic_ms_self_improvement), contentDescription = null, tint = statusColor, modifier = Modifier.size(18.dp))
                        Text(sessionModel.tr("rest_completed"), style = MaterialTheme.typography.bodySmall, color = if (isDark) Color(0xFFCBD5E1) else Color(0xFF64748B), maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, autoSize = TileLabelAutoSize)
                        val restTxt = String.format(java.util.Locale.getDefault(), restFmt, stats.restCount, stats.restCount * 30)
                        Text(restTxt, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = if (isDark) Color.White else statusColor, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, autoSize = TileValueAutoSize)
                        Text(gainFormat.format(EyeBatteryEngine.REST_RECOVERY_PERCENT), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = statusColor, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, autoSize = TileEffectAutoSize)
                    }
                }

                // 2. FOCUS GYM CARD (원근 조절 모양근 스트레칭)
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onNavigateToGym() },
                    color = if (isDark) Color(0xFF222732) else Color.White,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = if (isDark) 0.4f else 0.3f))
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(painter = painterResource(id = R.drawable.ic_ms_center_focus_strong), contentDescription = null, tint = statusColor, modifier = Modifier.size(18.dp))
                        Text(sessionModel.tr("home_card_focus"), style = MaterialTheme.typography.bodySmall, color = if (isDark) Color(0xFFCBD5E1) else Color(0xFF64748B), maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, autoSize = TileLabelAutoSize)
                        val focusTxt = String.format(java.util.Locale.getDefault(), restFmt, sessionModel.todayFocusCount, sessionModel.todayFocusCount * 20)
                        Text(focusTxt, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = if (isDark) Color.White else statusColor, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, autoSize = TileValueAutoSize)
                        Text(gainFormat.format(EyeBatteryEngine.TRAINING_RECOVERY_PERCENT), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = statusColor, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, autoSize = TileEffectAutoSize)
                    }
                }

                // 3. PURSUIT GAME CARD (부드러운 안구 궤적 훈련)
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onNavigateToPursuit() },
                    color = if (isDark) Color(0xFF222732) else Color.White,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = if (isDark) 0.4f else 0.3f))
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(painter = painterResource(id = R.drawable.ic_ms_all_inclusive), contentDescription = null, tint = statusColor, modifier = Modifier.size(18.dp))
                        Text(sessionModel.tr("home_card_pursuit"), style = MaterialTheme.typography.bodySmall, color = if (isDark) Color(0xFFCBD5E1) else Color(0xFF64748B), maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, autoSize = TileLabelAutoSize)
                        val pursuitTxt = String.format(java.util.Locale.getDefault(), restFmt, sessionModel.todayPursuitCount, sessionModel.todayPursuitCount * 20)
                        Text(pursuitTxt, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = if (isDark) Color.White else statusColor, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, autoSize = TileValueAutoSize)
                        Text(gainFormat.format(EyeBatteryEngine.TRAINING_RECOVERY_PERCENT), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = statusColor, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, autoSize = TileEffectAutoSize)
                    }
                }
            }

            // [A안 확정 정책] 신체 및 수면 웰니스 참고 카드 (Eye Battery 산식과 분리된 독립 참고 지표)
            val healthSummaries = sessionModel.healthBatterySummary
            if (healthSummaries.isNotEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = if (isDark) Color(0xFF1E232E) else Color(0xFFF1F5F9),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_ms_favorite),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                sessionModel.tr("wellness_reference_title"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        healthSummaries.forEach { summaryText ->
                            Text(
                                summaryText,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // PERMISSION WARNING BANNER IF USAGE STATS NOT PERMITTED
            var showUsageDisclosureDialog by remember { mutableStateOf(false) }
            val hasUsagePermission = com.example.myapplication.data.ScreenTimeManager.hasUsageStatsPermission(context)
            if (!hasUsagePermission) {
                Card(
                    modifier = Modifier.fillMaxWidth().clickable {
                        showUsageDisclosureDialog = true
                    },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).padding(end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_ms_lock),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(24.dp)
                            )
                            Column {
                                Text(sessionModel.tr("usage_perm_title"), fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.onErrorContainer)
                                Text(sessionModel.tr("usage_perm_desc"), fontSize = 10.sp, color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f))
                            }
                        }
                        Button(
                            onClick = { showUsageDisclosureDialog = true },
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                        ) {
                            Text(sessionModel.tr("usage_perm_btn"), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(4.dp))
                            Icon(painterResource(R.drawable.ic_ms_arrow_forward), contentDescription = null, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }

            if (showUsageDisclosureDialog) UsageAccessDisclosureDialog(
                sessionModel = sessionModel,
                onDismiss = { showUsageDisclosureDialog = false },
                onOpenSettings = {
                    showUsageDisclosureDialog = false
                    com.example.myapplication.data.ScreenTimeManager.openUsageStatsSettings(context)
                }
            )

            // SHARE BUTTON
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = {
                        val shareMsg = if (stats.fatigueStatus == EyeFatigueStatus.UNMEASURED || stats.eyeHealthScore < 0) {
                            sessionModel.tr("share_unmeasured")
                        } else {
                            sessionModel.tr("share_measured").format(stats.eyeHealthScore, sessionModel.tr(stats.fatigueStatus.labelKey))
                        }
                        val sendIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_TEXT, "$shareMsg\n\n${sessionModel.tr("share_download")}: https://play.google.com/store/apps/details?id=com.eyeoverlay.app")
                            type = "text/plain"
                        }
                        val shareIntent = Intent.createChooser(sendIntent, sessionModel.tr("sns_share"))
                        shareIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(shareIntent)
                    }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(painter = painterResource(id = R.drawable.ic_ms_share), contentDescription = null, tint = statusColor, modifier = Modifier.size(15.dp))
                        Text(sessionModel.tr("sns_share"), fontSize = 13.sp, color = statusColor, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun GaugeLegend(label: String, color: Color, active: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        IrisStatusDot(color, 6)
        Text(
            label,
            fontSize = 11.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
            color = if (active) color else Color(0xFFCBD5E1)
        )
    }
}
