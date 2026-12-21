package com.example.myapplication.ui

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
import com.example.myapplication.data.HealthConnectManager
import com.example.myapplication.reminder.BreakReminderScheduler
import com.example.myapplication.session.EyeBatteryEngine
import com.example.myapplication.session.EyeFatigueStatus
import com.example.myapplication.session.GuidedSessionViewModel
import java.time.LocalDate

private val TileLabelAutoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = 12.sp, stepSize = 0.5.sp)
private val TileValueAutoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = 16.sp, stepSize = 0.5.sp)
private val TileEffectAutoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = 11.sp, stepSize = 0.5.sp)

@Composable
fun EyePedometerCard(
    sessionModel: GuidedSessionViewModel,
    onNavigateToGym: () -> Unit = {},
    onNavigateToPursuit: () -> Unit = {},
    onOpenPaywall: () -> Unit = {}
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(60_000L)
            sessionModel.recordPoseMinuteIfFresh()
            sessionModel.refreshDate()
            sessionModel.refreshBattery()
        }
    }
    val stats = sessionModel.eyeBatteryStats

    // Sleek, non-glaring dark mode container colors
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val cardBgColor = if (isDark) Color(0xFF131A22) else Color(0xFFF4FBF7)
    val cardBorderColor = if (isDark) Color(0xFF25303E) else Color(0xFFA7F3D0)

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
    val isUnmeasured = stats.fatigueStatus == EyeFatigueStatus.UNMEASURED

    val infiniteTransition = rememberInfiniteTransition(label = "mascot_pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.12f,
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
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.2.dp, cardBorderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 2.dp else 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // TOP HEADER ROW: Icon + Title + Info Icon + Pose Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .graphicsLayer(scaleX = scale, scaleY = scale)
                            .clip(CircleShape)
                            .background(statusColor.copy(alpha = 0.15f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_launcher_irisfit_foreground),
                            contentDescription = "IrisFit",
                            tint = statusColor,
                            modifier = Modifier.size(56.dp)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = sessionModel.tr("battery_card_name"),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = textColor
                        )
                        Icon(
                            painter = painterResource(id = R.drawable.ic_ms_info),
                            contentDescription = null,
                            tint = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Surface(
                    color = if (isDark) Color(0xFF1E2836) else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (isDark) Color(0xFF334155) else MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = sessionModel.poseDetector.currentPose.iconRes),
                            contentDescription = null,
                            tint = if (isDark) statusColor else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = sessionModel.tr(sessionModel.poseDetector.currentPose.labelKey),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            // STATS ROW: Percentage + Status Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isUnmeasured || stats.eyeHealthScore < 0) "--%" else "${stats.eyeHealthScore}%",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isDark) Color.White else statusColor
                )

                Surface(
                    color = statusColor.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IrisStatusDot(statusColor, 8)
                        Text(
                            text = sessionModel.tr(if (isUnmeasured) "not_measured" else stats.fatigueStatus.labelKey),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = statusColor
                        )
                    }
                }
            }

            // GAUGE PROGRESS BAR (Clean & Uncluttered, no extra labels below)
            val isGaugeMeasured = stats.fatigueStatus != EyeFatigueStatus.UNMEASURED && stats.eyeHealthScore >= 0
            LinearProgressIndicator(
                progress = { if (isGaugeMeasured) (stats.eyeHealthScore.toFloat() / 100f).coerceIn(0f, 1.0f) else 0f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(7.dp)),
                color = statusColor,
                trackColor = if (isDark) Color(0xFF222C38) else statusColor.copy(alpha = 0.2f),
                strokeCap = StrokeCap.Round
            )

            // SPEECH BUBBLE CALLOUT BOX
            Surface(
                color = if (isDark) Color(0xFF1B232E) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, if (isDark) Color(0xFF2A3646) else Color.Transparent),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(painter = painterResource(id = R.drawable.ic_ms_lightbulb), contentDescription = null, tint = statusColor, modifier = Modifier.size(20.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = sessionModel.tr(stats.fatigueStatus.descKey),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "💡 휴식 습관이 좋습니다.",
                            fontSize = 11.sp,
                            color = if (isDark) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 3 ACTION MINI-CARDS ROW
            val gainFormat = sessionModel.tr("home_battery_gain")
            val restFmt = sessionModel.tr("fmt_rest_completed")
            val actionTileBg = if (isDark) Color(0xFF1B232E) else Color.White
            val actionTileBorder = BorderStroke(1.2.dp, if (isDark) Color(0xFF2A3646) else statusColor.copy(alpha = 0.48f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 1. Rest Tile
                Surface(
                    onClick = { sessionModel.prepare() },
                    modifier = Modifier.weight(1f).testTag("home_rest_tile"),
                    color = actionTileBg,
                    shape = RoundedCornerShape(14.dp),
                    border = actionTileBorder
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Icon(painter = painterResource(id = R.drawable.ic_ms_self_improvement), contentDescription = null, tint = statusColor, modifier = Modifier.size(18.dp))
                            Icon(painter = painterResource(id = R.drawable.ic_ms_play_arrow), contentDescription = null, tint = statusColor.copy(alpha = 0.85f), modifier = Modifier.size(13.dp))
                        }
                        Text(sessionModel.tr("rest_completed"), style = MaterialTheme.typography.bodySmall, color = if (isDark) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, autoSize = TileLabelAutoSize)
                        val restTxt = String.format(java.util.Locale.getDefault(), restFmt, stats.restCount, stats.restCount * 30)
                        Text(restTxt, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = if (isDark) Color.White else statusColor, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, autoSize = TileValueAutoSize)
                        Surface(
                            color = statusColor.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                gainFormat.format(EyeBatteryEngine.REST_RECOVERY_PERCENT),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = statusColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                autoSize = TileEffectAutoSize,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                // 2. Focus Shift Tile
                Surface(
                    onClick = { onNavigateToGym() },
                    modifier = Modifier.weight(1f),
                    color = actionTileBg,
                    shape = RoundedCornerShape(14.dp),
                    border = actionTileBorder
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Icon(painter = painterResource(id = R.drawable.ic_ms_center_focus_strong), contentDescription = null, tint = statusColor, modifier = Modifier.size(18.dp))
                            Icon(painter = painterResource(id = R.drawable.ic_ms_play_arrow), contentDescription = null, tint = statusColor.copy(alpha = 0.85f), modifier = Modifier.size(13.dp))
                        }
                        Text(sessionModel.tr("home_card_focus"), style = MaterialTheme.typography.bodySmall, color = if (isDark) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, autoSize = TileLabelAutoSize)
                        val focusTxt = String.format(java.util.Locale.getDefault(), restFmt, sessionModel.todayFocusCount, sessionModel.todayFocusCount * 20)
                        Text(focusTxt, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = if (isDark) Color.White else statusColor, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, autoSize = TileValueAutoSize)
                        Surface(
                            color = statusColor.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                gainFormat.format(EyeBatteryEngine.TRAINING_RECOVERY_PERCENT),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = statusColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                autoSize = TileEffectAutoSize,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                // 3. Smooth Pursuit Tile (with AI Lumi badge)
                Surface(
                    onClick = { onNavigateToPursuit() },
                    modifier = Modifier.weight(1f),
                    color = actionTileBg,
                    shape = RoundedCornerShape(14.dp),
                    border = actionTileBorder
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                Icon(painter = painterResource(id = R.drawable.ic_ms_all_inclusive), contentDescription = null, tint = statusColor, modifier = Modifier.size(18.dp))
                                Icon(painter = painterResource(id = R.drawable.ic_ms_play_arrow), contentDescription = null, tint = statusColor.copy(alpha = 0.85f), modifier = Modifier.size(13.dp))
                            }
                            Text(sessionModel.tr("home_card_pursuit"), style = MaterialTheme.typography.bodySmall, color = if (isDark) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, autoSize = TileLabelAutoSize)
                            val pursuitTxt = String.format(java.util.Locale.getDefault(), restFmt, sessionModel.todayPursuitCount, sessionModel.todayPursuitCount * 20)
                            Text(pursuitTxt, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = if (isDark) Color.White else statusColor, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, autoSize = TileValueAutoSize)
                            Surface(
                                color = statusColor.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    gainFormat.format(EyeBatteryEngine.TRAINING_RECOVERY_PERCENT),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = statusColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                    autoSize = TileEffectAutoSize,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                        Surface(
                            color = Color(0xFF9333EA).copy(alpha = 0.85f),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.align(Alignment.TopEnd).padding(top = 4.dp, end = 4.dp)
                        ) {
                            Text(
                                text = "AI 루미",
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }

            // HEALTH CONNECT / WELLNESS REFERENCE SECTION
            var showHealthDisclosureDialog by remember { mutableStateOf(false) }
            var showHealthDeniedDialog by remember { mutableStateOf(false) }
            val healthPermissionLauncher = rememberLauncherForActivityResult(
                HealthConnectManager.permissionRequestContract()
            ) { granted ->
                if (HealthConnectManager.hasAllPermissions(granted)) {
                    sessionModel.updateHealthConnectEnabled(true)
                } else {
                    sessionModel.updateHealthConnectEnabled(false)
                    showHealthDeniedDialog = true
                }
            }

            val healthSummaries = sessionModel.healthBatterySummary
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = if (isDark) Color(0xFF1B232E) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, if (isDark) Color(0xFF2A3646) else Color.Transparent)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_ms_favorite),
                                contentDescription = null,
                                tint = statusColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                sessionModel.tr("wellness_reference_title"),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                modifier = Modifier.clickable {
                                    sessionModel.refreshBattery(refreshHealthData = true)
                                    Toast.makeText(context, sessionModel.tr("health_sync_refreshed"), Toast.LENGTH_SHORT).show()
                                },
                                color = if (isDark) Color(0xFF2A3646) else MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_ms_refresh),
                                        contentDescription = null,
                                        tint = if (isDark) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = sessionModel.tr("health_sync_btn"),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDark) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Surface(
                                modifier = Modifier.clickable {
                                    HealthConnectManager.openHealthConnectSettings(context)
                                },
                                color = if (isDark) Color(0xFF2A3646) else MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = sessionModel.tr("health_manage_btn"),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isDark) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    if (healthSummaries.isNotEmpty()) {
                        healthSummaries.forEach { summaryText ->
                            Text(
                                summaryText,
                                fontSize = 11.5.sp,
                                color = if (isDark) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Text(
                            text = "수면 기록 없음 -> 시작 잔류 100% · 오늘 41걸음 -> 활동 보너스 +0%",
                            fontSize = 11.5.sp,
                            color = if (isDark) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (!sessionModel.hasSleepDataFromHealthConnect) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = sessionModel.tr("manual_sleep_label"),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isDark) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            listOf(6, 7, 8).forEach { hours ->
                                val mins = hours * 60
                                val isSelected = sessionModel.manualSleepMinutes == mins
                                Surface(
                                    modifier = Modifier.clickable {
                                        sessionModel.updateManualSleepMinutes(if (isSelected) null else mins)
                                        sessionModel.refreshBattery()
                                    },
                                    color = if (isSelected) statusColor else if (isDark) Color(0xFF25303E) else MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) statusColor else if (isDark) Color(0xFF334155) else MaterialTheme.colorScheme.outlineVariant
                                    )
                                ) {
                                    Text(
                                        text = sessionModel.tr("manual_sleep_hours_fmt").format(hours),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Color.Black else if (isDark) Color(0xFFE2E8F0) else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (showHealthDisclosureDialog) {
                AlertDialog(
                    onDismissRequest = { showHealthDisclosureDialog = false },
                    title = { Text(sessionModel.tr("health_connect_disclosure_title")) },
                    text = { Text(sessionModel.tr("health_connect_disclosure_body")) },
                    confirmButton = {
                        TextButton(onClick = {
                            showHealthDisclosureDialog = false
                            healthPermissionLauncher.launch(HealthConnectManager.requiredPermissions)
                        }) {
                            Text(sessionModel.tr("usage_access_open_settings"))
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showHealthDisclosureDialog = false }) {
                            Text(sessionModel.tr("btn_cancel"))
                        }
                    }
                )
            }

            if (showHealthDeniedDialog) {
                AlertDialog(
                    onDismissRequest = { showHealthDeniedDialog = false },
                    title = { Text(sessionModel.tr("health_connect_settings_title")) },
                    text = { Text(sessionModel.tr("health_permission_denied")) },
                    confirmButton = {
                        TextButton(onClick = {
                            showHealthDeniedDialog = false
                            HealthConnectManager.openHealthConnectSettings(context)
                        }) {
                            Text(sessionModel.tr("usage_access_open_settings"))
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showHealthDeniedDialog = false }) {
                            Text(sessionModel.tr("btn_cancel"))
                        }
                    }
                )
            }

            // SHARE BUTTON LINK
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
                            putExtra(Intent.EXTRA_TEXT, "$shareMsg\n\n${sessionModel.tr("share_download")}: https://play.google.com/store/apps/details?id=com.irisfit.app")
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
                        Text("나의 눈 건강 배터리 공유하기", fontSize = 13.sp, color = statusColor, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
