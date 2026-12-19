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

// Text autosizing for tile labels with accessibility-compliant minimum font sizes (min 10.sp for readability).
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
            // TOP HEADER ROW: Mascot + Title + TOP RIGHT POSE BADGE (Full-width subtitle below prevents vertical text crushing)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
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
                                modifier = Modifier.size(72.dp)
                            )
                        }
                        Text(
                            text = sessionModel.tr("battery_card_name"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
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
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                color = if (isDark) statusColor else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                // Full-width description prevents cramped narrow-column wrapping on Fold / large font sizes
                val subtitleText = if (sessionModel.healthConnectEnabled) {
                    sessionModel.tr("battery_card_sub")
                } else {
                    sessionModel.tr("battery_card_sub_no_health")
                }
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall,
                    color = subtitleColor,
                    modifier = Modifier.fillMaxWidth()
                )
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

            val usageNotice = when (val usage = sessionModel.screenTimeResult) {
                is com.example.myapplication.data.ScreenTimeQueryResult.Success ->
                    if (usage.weightingAvailable) null else "screen_weights_unavailable"
                is com.example.myapplication.data.ScreenTimeQueryResult.QueryError -> "screen_usage_query_error"
                else -> null
            }
            // Static Fatigue Info Callout: Soft borderless tonal box (clearly read-only info, NOT a button)
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.72f else 0.78f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(painter = painterResource(id = R.drawable.ic_ms_lightbulb), contentDescription = null, tint = statusColor, modifier = Modifier.size(20.dp))
                    Column {
                        Text(
                            text = sessionModel.tr(stats.fatigueStatus.descKey),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        listOfNotNull(usageNotice, sessionModel.healthDataStatusKey).forEach { key ->
                            Text(sessionModel.tr(key), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            val gainFormat = sessionModel.tr("home_battery_gain")
            val restFmt = sessionModel.tr("fmt_rest_completed")
            val actionTileBg = if (isDark) MaterialTheme.colorScheme.surfaceContainerHigh else Color.White
            val actionTileBorder = BorderStroke(1.35.dp, statusColor.copy(alpha = if (isDark) 0.62f else 0.48f))
            val actionTileShadow = if (isDark) 3.dp else 2.5.dp
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 1. REST ACTION BUTTON TILE (30s Rest)
                Surface(
                    onClick = { sessionModel.prepare() },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_rest_tile"),
                    color = actionTileBg,
                    shape = RoundedCornerShape(14.dp),
                    border = actionTileBorder,
                    shadowElevation = actionTileShadow
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(painter = painterResource(id = R.drawable.ic_ms_self_improvement), contentDescription = null, tint = statusColor, modifier = Modifier.size(18.dp))
                            Icon(painter = painterResource(id = R.drawable.ic_ms_play_arrow), contentDescription = null, tint = statusColor.copy(alpha = 0.85f), modifier = Modifier.size(13.dp))
                        }
                        Text(sessionModel.tr("rest_completed"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, autoSize = TileLabelAutoSize)
                        val restTxt = String.format(java.util.Locale.getDefault(), restFmt, stats.restCount, stats.restCount * 30)
                        Text(restTxt, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = if (isDark) Color.White else statusColor, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, autoSize = TileValueAutoSize)
                        Surface(
                            color = statusColor.copy(alpha = if (isDark) 0.18f else 0.12f),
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

                // 2. FOCUS GYM ACTION BUTTON TILE
                Surface(
                    onClick = { onNavigateToGym() },
                    modifier = Modifier.weight(1f),
                    color = actionTileBg,
                    shape = RoundedCornerShape(14.dp),
                    border = actionTileBorder,
                    shadowElevation = actionTileShadow
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(painter = painterResource(id = R.drawable.ic_ms_center_focus_strong), contentDescription = null, tint = statusColor, modifier = Modifier.size(18.dp))
                            Icon(painter = painterResource(id = R.drawable.ic_ms_play_arrow), contentDescription = null, tint = statusColor.copy(alpha = 0.85f), modifier = Modifier.size(13.dp))
                        }
                        Text(sessionModel.tr("home_card_focus"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, autoSize = TileLabelAutoSize)
                        val focusTxt = String.format(java.util.Locale.getDefault(), restFmt, sessionModel.todayFocusCount, sessionModel.todayFocusCount * 20)
                        Text(focusTxt, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = if (isDark) Color.White else statusColor, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, autoSize = TileValueAutoSize)
                        Surface(
                            color = statusColor.copy(alpha = if (isDark) 0.18f else 0.12f),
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

                // 3. PURSUIT GAME ACTION BUTTON TILE
                Surface(
                    onClick = { onNavigateToPursuit() },
                    modifier = Modifier.weight(1f),
                    color = actionTileBg,
                    shape = RoundedCornerShape(14.dp),
                    border = actionTileBorder,
                    shadowElevation = actionTileShadow
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(painter = painterResource(id = R.drawable.ic_ms_all_inclusive), contentDescription = null, tint = statusColor, modifier = Modifier.size(18.dp))
                            Icon(painter = painterResource(id = R.drawable.ic_ms_play_arrow), contentDescription = null, tint = statusColor.copy(alpha = 0.85f), modifier = Modifier.size(13.dp))
                        }
                        Text(sessionModel.tr("home_card_pursuit"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, autoSize = TileLabelAutoSize)
                        val pursuitTxt = String.format(java.util.Locale.getDefault(), restFmt, sessionModel.todayPursuitCount, sessionModel.todayPursuitCount * 20)
                        Text(pursuitTxt, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = if (isDark) Color.White else statusColor, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, autoSize = TileValueAutoSize)
                        Surface(
                            color = statusColor.copy(alpha = if (isDark) 0.18f else 0.12f),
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
            }

            // [v2.0] 수면 · 걸음 수 연동 및 빠른 수면 보정 (Static Tonal Info Box — NO outer button border!)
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
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.65f else 0.72f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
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

                        if (sessionModel.healthConnectEnabled) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    modifier = Modifier.clickable {
                                        sessionModel.refreshBattery(refreshHealthData = true)
                                        Toast.makeText(context, sessionModel.tr("health_sync_refreshed"), Toast.LENGTH_SHORT).show()
                                    },
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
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
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = sessionModel.tr("health_sync_btn"),
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Surface(
                                    modifier = Modifier.clickable {
                                        HealthConnectManager.openHealthConnectSettings(context)
                                    },
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = sessionModel.tr("health_manage_btn"),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        } else {
                            Surface(
                                modifier = Modifier.clickable {
                                    val unlocked = sessionModel.entitlementManager.isHealthConnectUnlocked()
                                    if (!unlocked) {
                                        Toast.makeText(context, sessionModel.tr("health_connect_pro_only_toast"), Toast.LENGTH_SHORT).show()
                                        onOpenPaywall()
                                    } else if (HealthConnectManager.isAvailable(context)) {
                                        showHealthDisclosureDialog = true
                                    } else {
                                        Toast.makeText(context, sessionModel.tr("health_connect_unavailable"), Toast.LENGTH_LONG).show()
                                    }
                                },
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = sessionModel.tr("health_connect_link_btn"),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    if (healthSummaries.isNotEmpty()) {
                        healthSummaries.forEach { summaryText ->
                            Text(
                                summaryText,
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Text(
                            text = sessionModel.tr("health_connect_home_hint"),
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (!sessionModel.hasSleepDataFromHealthConnect) {
                        if (sessionModel.healthConnectEnabled) {
                            Text(
                                text = sessionModel.tr("health_sleep_empty_hint"),
                                fontSize = 10.5.sp,
                                color = if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = sessionModel.tr("manual_sleep_label"),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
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
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    )
                                ) {
                                    Text(
                                        text = sessionModel.tr("manual_sleep_hours_fmt").format(hours),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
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
            color = if (active) color else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
