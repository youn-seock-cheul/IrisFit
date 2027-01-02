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
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.myapplication.BuildConfig
import com.example.myapplication.R
import com.example.myapplication.data.AppVersionManager
import com.example.myapplication.data.HealthConnectManager
import com.example.myapplication.reminder.BreakReminderScheduler
import com.example.myapplication.session.EyeBatteryDrainRate
import com.example.myapplication.session.EyeBatteryEngine
import com.example.myapplication.session.EyeFatigueStatus
import com.example.myapplication.session.GuidedSessionViewModel
import java.time.LocalDate

@Composable
fun EyePedometerCard(
    sessionModel: GuidedSessionViewModel,
    onNavigateToExam: () -> Unit = {},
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

    // Adaptive Obsidian-Emerald (Dark) & Frosted Alabaster-Mint (Light) Aurora palette
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val statusColor = if (isDark) {
        when (stats.fatigueStatus) {
            EyeFatigueStatus.OPTIMAL -> Color(0xFF7CEBC8)
            EyeFatigueStatus.CAUTION -> Color(0xFFFBBF24)
            EyeFatigueStatus.WARNING -> Color(0xFFFB923C)
            EyeFatigueStatus.DANGER -> Color(0xFFF87171)
            EyeFatigueStatus.UNMEASURED -> Color(0xFF94A3B8)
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
    val statusGlowEnd = if (isDark) {
        when (stats.fatigueStatus) {
            EyeFatigueStatus.OPTIMAL -> Color(0xFF2CC89B)
            EyeFatigueStatus.CAUTION -> Color(0xFFD97706)
            EyeFatigueStatus.WARNING -> Color(0xFFEA580C)
            EyeFatigueStatus.DANGER -> Color(0xFFEF4444)
            EyeFatigueStatus.UNMEASURED -> Color(0xFF64748B)
        }
    } else {
        when (stats.fatigueStatus) {
            EyeFatigueStatus.OPTIMAL -> Color(0xFF34D399)
            EyeFatigueStatus.CAUTION -> Color(0xFFF59E0B)
            EyeFatigueStatus.WARNING -> Color(0xFFF97316)
            EyeFatigueStatus.DANGER -> Color(0xFFEF4444)
            EyeFatigueStatus.UNMEASURED -> Color(0xFF94A3B8)
        }
    }

    val cardBgColor = if (isDark) Color(0xFF0A1413) else Color(0xFFF3FBF7)
    val cardBorderColor = if (isDark) statusColor.copy(alpha = 0.24f) else statusColor.copy(alpha = 0.30f)
    val textColor = if (isDark) Color(0xFFF3FAF7) else Color(0xFF0B221B)
    val mutedTextColor = if (isDark) Color(0xFF99B8AE) else Color(0xFF47635A)
    val isUnmeasured = stats.fatigueStatus == EyeFatigueStatus.UNMEASURED
    val isGaugeMeasured = !isUnmeasured && stats.eyeHealthScore >= 0
    val animatedSweep by animateFloatAsState(
        targetValue = if (isGaugeMeasured) (stats.eyeHealthScore.coerceIn(0, 100) / 100f) * 360f else 0f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "eye_battery_sweep"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "mascot_pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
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
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(1.2.dp, cardBorderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 3.dp else 2.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Rich silk aurora background waves (luminous in both Dark & Light modes)
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height

                // Base vertical aurora wash (adds lush mint depth in Light mode)
                if (!isDark) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                statusColor.copy(alpha = 0.14f),
                                Color(0xFFF3FBF7),
                                statusGlowEnd.copy(alpha = 0.12f)
                            )
                        )
                    )
                }

                // Primary aurora halo bloom behind the circular battery ring
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            statusColor.copy(alpha = if (isDark) 0.16f else 0.24f),
                            statusGlowEnd.copy(alpha = if (isDark) 0.05f else 0.10f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.50f, h * 0.27f),
                        radius = w * 0.78f
                    ),
                    center = Offset(w * 0.50f, h * 0.27f),
                    radius = w * 0.78f
                )

                // Secondary soft aqua-mint bloom at lower-right for depth
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF38BDF8).copy(alpha = if (isDark) 0.08f else 0.14f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.88f, h * 0.76f),
                        radius = w * 0.62f
                    ),
                    center = Offset(w * 0.88f, h * 0.76f),
                    radius = w * 0.62f
                )

                // Flowing silk ribbon 1
                val silk1 = Path().apply {
                    moveTo(-w * 0.1f, h * 0.32f)
                    cubicTo(w * 0.26f, h * 0.16f, w * 0.68f, h * 0.42f, w * 1.12f, h * 0.22f)
                    lineTo(w * 1.12f, h * 0.36f)
                    cubicTo(w * 0.68f, h * 0.55f, w * 0.26f, h * 0.29f, -w * 0.1f, h * 0.45f)
                    close()
                }
                drawPath(
                    path = silk1,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            statusColor.copy(alpha = if (isDark) 0.10f else 0.20f),
                            statusGlowEnd.copy(alpha = if (isDark) 0.07f else 0.15f),
                            Color.Transparent
                        )
                    )
                )

                // Flowing silk ribbon 2 (counter-wave)
                val silk2 = Path().apply {
                    moveTo(-w * 0.12f, h * 0.44f)
                    cubicTo(w * 0.32f, h * 0.56f, w * 0.70f, h * 0.24f, w * 1.12f, h * 0.38f)
                    lineTo(w * 1.12f, h * 0.48f)
                    cubicTo(w * 0.70f, h * 0.35f, w * 0.32f, h * 0.66f, -w * 0.12f, h * 0.54f)
                    close()
                }
                drawPath(
                    path = silk2,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFF38BDF8).copy(alpha = if (isDark) 0.06f else 0.12f),
                            statusColor.copy(alpha = if (isDark) 0.08f else 0.16f),
                            Color.Transparent
                        )
                    )
                )
            }
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
            // TOP PERMISSION BANNER IF USAGE STATS NOT PERMITTED
            var showUsageDisclosureDialog by remember { mutableStateOf(false) }
            val hasUsagePermission = remember(sessionModel.screenTimeResult) {
                com.example.myapplication.data.ScreenTimeManager.hasUsageStatsPermission(context)
            }
            if (!hasUsagePermission) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_usage_permission_banner")
                        .clickable { showUsageDisclosureDialog = true },
                    color = if (isDark) Color(0xFF2B1B1E) else MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = if (isDark) 0.55f else 0.4f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_ms_visibility),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = sessionModel.tr("usage_perm_title"),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    color = if (isDark) Color(0xFFFFD9DE) else MaterialTheme.colorScheme.onErrorContainer
                                )
                                Text(
                                    text = sessionModel.tr("usage_perm_desc"),
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp,
                                    color = if (isDark) Color(0xFFE2B8BF) else MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { showUsageDisclosureDialog = true },
                            modifier = Modifier.testTag("home_usage_permission_btn"),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = Color.White
                            )
                        ) {
                            Text(
                                text = sessionModel.tr("usage_perm_btn"),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Icon(
                                painter = painterResource(id = R.drawable.ic_ms_arrow_forward),
                                contentDescription = null,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }

            if (showUsageDisclosureDialog) {
                UsageAccessDisclosureDialog(
                    sessionModel = sessionModel,
                    onDismiss = { showUsageDisclosureDialog = false },
                    onOpenSettings = {
                        showUsageDisclosureDialog = false
                        com.example.myapplication.data.ScreenTimeManager.openUsageStatsSettings(context)
                    }
                )
            }

            // TOP HEADER ROW: Icon + Title + Info Icon + Pose Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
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
                    var showBatteryInfoDialog by remember { mutableStateOf(false) }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showBatteryInfoDialog = true }
                    ) {
                        Text(
                            text = sessionModel.tr("battery_card_name"),
                            fontSize = 16.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = textColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Icon(
                            painter = painterResource(id = R.drawable.ic_ms_info),
                            contentDescription = sessionModel.tr("battery_info_title"),
                            tint = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    if (showBatteryInfoDialog) {
                        AlertDialog(
                            onDismissRequest = { showBatteryInfoDialog = false },
                            title = { Text(sessionModel.tr("battery_info_title"), fontWeight = FontWeight.Bold, fontSize = 16.sp) },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = sessionModel.tr("battery_info_body"),
                                        fontSize = 13.sp,
                                        lineHeight = 20.sp
                                    )
                                    Text(
                                        text = sessionModel.tr("battery_info_drain_hint"),
                                        fontSize = 12.sp,
                                        lineHeight = 18.sp,
                                        color = mutedTextColor
                                    )
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = { showBatteryInfoDialog = false }) {
                                    Text(sessionModel.tr("btn_close"), fontWeight = FontWeight.Bold)
                                }
                            }
                        )
                    }
                }

                val drainRate = EyeBatteryDrainRate.resolve(
                    pose = sessionModel.poseDetector.currentPose,
                    screenTimeResult = sessionModel.screenTimeResult,
                    hourOfDay = java.time.LocalTime.now().hour,
                    drainPaused = sessionModel.drainPaused
                )
                // Badge accent harmonizes with the battery card's current statusColor:
                // NORMAL follows the status accent, while the other states keep their own semantic hue.
                val drainRateTint = when (drainRate) {
                    EyeBatteryDrainRate.FAST -> if (isDark) Color(0xFFFB923C) else Color(0xFFEA580C)
                    EyeBatteryDrainRate.SAVING -> if (isDark) Color(0xFF7CEBC8) else Color(0xFF059669)
                    EyeBatteryDrainRate.RESTING -> if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)
                    EyeBatteryDrainRate.PAUSED -> if (isDark) Color(0xFF93C5FD) else Color(0xFF2563EB)
                    EyeBatteryDrainRate.NORMAL -> statusColor
                }
                val drainRateContainer = drainRateTint.copy(alpha = if (isDark) 0.16f else 0.12f)
                // On light surfaces a darker shade of the accent keeps the label readable.
                val drainRateLabelColor = if (isDark) drainRateTint else lerp(drainRateTint, Color(0xFF0B221B), 0.35f)
                Surface(
                    modifier = Modifier
                        .testTag("home_drain_rate_badge")
                        .clickable { sessionModel.toggleDrainPause() },
                    color = drainRateContainer,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, drainRateTint.copy(alpha = if (isDark) 0.55f else 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = drainRate.iconRes),
                            contentDescription = null,
                            tint = drainRateTint,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = sessionModel.tr(drainRate.labelKey),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = drainRateLabelColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // CENTERED AURORA CIRCULAR EYE BATTERY GAUGE + OVERLAPPING STATUS PILL
            val innerDiscBg = if (isDark) Color(0xFF0A1413) else Color.White
            val trackRingColor = if (isDark) Color(0xFF172926) else statusColor.copy(alpha = 0.14f)
            val statusPillBg = if (isDark) Color(0xFF102420) else Color.White
            val statusPillTextColor = if (isDark) Color(0xFFEBFDF7) else Color(0xFF0B221B)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier.size(196.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokePx = 15.dp.toPx()
                        val pad = strokePx / 2f + 4.dp.toPx()
                        val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)

                        // Subtle ambient halo behind the ring
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    statusColor.copy(alpha = if (isDark) 0.22f else 0.14f),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = size.minDimension * 0.56f
                            ),
                            radius = size.minDimension * 0.56f
                        )
                        // Base track
                        drawArc(
                            color = trackRingColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                        // Glowing aurora progress arc
                        if (animatedSweep > 0f) {
                            drawArc(
                                brush = Brush.sweepGradient(
                                    colors = listOf(statusGlowEnd, statusColor, statusGlowEnd)
                                ),
                                startAngle = -90f,
                                sweepAngle = animatedSweep,
                                useCenter = false,
                                topLeft = Offset(pad, pad),
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                        }
                    }

                    // Recessed inner circle with brand eye mark + bold percentage
                    Surface(
                        modifier = Modifier.size(150.dp),
                        shape = CircleShape,
                        color = innerDiscBg,
                        border = BorderStroke(
                            1.dp,
                            if (isDark) Color.White.copy(alpha = 0.06f) else statusColor.copy(alpha = 0.16f)
                        ),
                        shadowElevation = if (isDark) 0.dp else 3.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(bottom = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            IrisBrandEyeMark(
                                tint = statusColor,
                                pupilColor = innerDiscBg,
                                modifier = Modifier.size(width = 30.dp, height = 18.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(
                                        SpanStyle(
                                            fontSize = 44.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = textColor
                                        )
                                    ) {
                                        append(if (isGaugeMeasured) "${stats.eyeHealthScore}" else "--")
                                    }
                                    withStyle(
                                        SpanStyle(
                                            fontSize = 22.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = statusColor
                                        )
                                    ) {
                                        append("%")
                                    }
                                },
                                maxLines = 1
                            )
                        }
                    }

                    // Overlapping bottom Status Pill
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .offset(y = 6.dp),
                        shape = RoundedCornerShape(999.dp),
                        color = statusPillBg,
                        border = BorderStroke(1.dp, statusColor.copy(alpha = if (isDark) 0.55f else 0.45f)),
                        shadowElevation = if (isDark) 2.dp else 3.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            IrisStatusDot(statusColor, 8)
                            Text(
                                text = sessionModel.tr(if (isUnmeasured) "not_measured" else stats.fatigueStatus.labelKey),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = statusPillTextColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // 2-ROW FROSTED GLASS SUMMARY CARD (Usage Time + Recommended Rest Status)
            val usageFormatted = if (!stats.screenTimeMeasured) {
                sessionModel.tr("not_measured")
            } else {
                val hrs = stats.screenTimeMinutes / 60
                val mins = stats.screenTimeMinutes % 60
                if (hrs > 0) {
                    sessionModel.tr("duration_hours_minutes").format(hrs, mins)
                } else {
                    sessionModel.tr("duration_minutes").format(mins)
                }
            }
            val summaryCardBg = if (isDark) Color(0xFF11211E).copy(alpha = 0.88f) else Color.White.copy(alpha = 0.94f)
            val summaryCardBorder = if (isDark) Color.White.copy(alpha = 0.08f) else statusColor.copy(alpha = 0.22f)
            val dividerColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFE2EDE8)
            var showUsageBasisDialog by remember { mutableStateOf(false) }

            if (showUsageBasisDialog) {
                AlertDialog(
                    onDismissRequest = { showUsageBasisDialog = false },
                    title = { Text(sessionModel.tr("home_usage_basis_title"), fontWeight = FontWeight.Bold, fontSize = 16.sp) },
                    text = { Text(sessionModel.tr("home_usage_basis_body"), fontSize = 13.sp, lineHeight = 19.sp) },
                    confirmButton = {
                        TextButton(onClick = { showUsageBasisDialog = false }) {
                            Text(sessionModel.tr("btn_close"), fontWeight = FontWeight.Bold)
                        }
                    }
                )
            }

            Surface(
                color = summaryCardBg,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, summaryCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_usage_basis_row")
                            .clickable { showUsageBasisDialog = true }
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_ms_analytics),
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = sessionModel.tr("home_battery_usage_row_label"),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = mutedTextColor
                            )
                            Icon(
                                painter = painterResource(id = R.drawable.ic_ms_info),
                                contentDescription = sessionModel.tr("home_usage_basis_title"),
                                tint = mutedTextColor,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = usageFormatted,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = textColor
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 0.8.dp,
                        color = dividerColor
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_ms_lightbulb),
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(18.dp)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = sessionModel.tr("home_battery_rest_row_label"),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = mutedTextColor
                            )
                            Text(
                                text = sessionModel.tr(stats.fatigueStatus.descKey),
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isDark) Color(0xFFE3F5EE) else Color(0xFF0B221B)
                            )
                        }
                    }
                }
            }

            // 3 ACTION MINI-CARDS ROW (Icon + Title Only)
            val actionTileBg = if (isDark) Color(0xFF11211E) else Color.White
            val actionTileBorder = BorderStroke(1.2.dp, if (isDark) statusColor.copy(alpha = 0.22f) else statusColor.copy(alpha = 0.36f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 1. Eye Checkup Tile (replaces 30s Rest Tile)
                Surface(
                    onClick = { onNavigateToExam() },
                    modifier = Modifier.weight(1f).testTag("home_exam_tile"),
                    color = actionTileBg,
                    shape = RoundedCornerShape(14.dp),
                    border = actionTileBorder
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Icon(painter = painterResource(id = R.drawable.ic_ms_ophthalmology), contentDescription = null, tint = statusColor, modifier = Modifier.size(20.dp))
                            Icon(painter = painterResource(id = R.drawable.ic_ms_play_arrow), contentDescription = null, tint = statusColor.copy(alpha = 0.85f), modifier = Modifier.size(14.dp))
                        }
                        IrisAdaptiveButtonLabel(
                            text = sessionModel.tr("home_exam_tile"),
                            shortText = sessionModel.tr("home_exam_tile_short"),
                            baseFontSize = 13.5.sp,
                            color = if (isDark) Color.White else statusColor,
                            modifier = Modifier.fillMaxWidth()
                        )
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
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Icon(painter = painterResource(id = R.drawable.ic_ms_center_focus_strong), contentDescription = null, tint = statusColor, modifier = Modifier.size(20.dp))
                            Icon(painter = painterResource(id = R.drawable.ic_ms_play_arrow), contentDescription = null, tint = statusColor.copy(alpha = 0.85f), modifier = Modifier.size(14.dp))
                        }
                        IrisAdaptiveButtonLabel(
                            text = sessionModel.tr("home_card_focus"),
                            shortText = sessionModel.tr("home_card_focus_short"),
                            baseFontSize = 13.5.sp,
                            color = if (isDark) Color.White else statusColor,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // 3. Smooth Pursuit Tile
                Surface(
                    onClick = { onNavigateToPursuit() },
                    modifier = Modifier.weight(1f),
                    color = actionTileBg,
                    shape = RoundedCornerShape(14.dp),
                    border = actionTileBorder
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Icon(painter = painterResource(id = R.drawable.ic_ms_all_inclusive), contentDescription = null, tint = statusColor, modifier = Modifier.size(20.dp))
                            Icon(painter = painterResource(id = R.drawable.ic_ms_play_arrow), contentDescription = null, tint = statusColor.copy(alpha = 0.85f), modifier = Modifier.size(14.dp))
                        }
                        IrisAdaptiveButtonLabel(
                            text = sessionModel.tr("home_card_pursuit"),
                            shortText = sessionModel.tr("home_card_pursuit_short"),
                            baseFontSize = 13.5.sp,
                            color = if (isDark) Color.White else statusColor,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // HEALTH CONNECT / WELLNESS REFERENCE SECTION (hidden for initial release)
            val showHealthConnectUi = false
            if (showHealthConnectUi) {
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
                                    if (!sessionModel.healthConnectEnabled) {
                                        showHealthDisclosureDialog = true
                                    } else {
                                        sessionModel.refreshBattery(refreshHealthData = true)
                                        Toast.makeText(context, sessionModel.tr("health_sync_refreshed"), Toast.LENGTH_SHORT).show()
                                    }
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

                    // Combined Single Line formatted Sleep Record & Step Count Record
                    val singleLineHealthSummary = remember(healthSummaries, sessionModel.currentLang) {
                        when {
                            healthSummaries.isEmpty() -> sessionModel.tr("health_empty_summary")
                            healthSummaries.size == 1 -> sessionModel.tr("health_sleep_only_fmt").format(healthSummaries[0])
                            else -> healthSummaries.joinToString("  ·  ")
                        }
                    }
                    Text(
                        text = singleLineHealthSummary,
                        fontSize = 11.5.sp,
                        color = if (isDark) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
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
                        Text(sessionModel.tr("sns_share"), fontSize = 13.sp, color = statusColor, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        }
    }
}
