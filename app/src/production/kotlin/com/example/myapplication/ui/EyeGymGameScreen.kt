package com.example.myapplication.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.R
import com.example.myapplication.data.IrisChimePlayer
import com.example.myapplication.data.IrisVoiceManager
import com.example.myapplication.session.GuidedSessionViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun EyeGymGameScreen(
    sessionModel: GuidedSessionViewModel,
    initialMode: Int = -1,
    onBack: () -> Unit,
    onGoHome: () -> Unit = onBack,
    onNavigateToExam: () -> Unit = {},
    onNavigateToPursuit: () -> Unit = {},
    onGameCompleted: (String) -> Unit,
    isUnlocked: Boolean = true,
    onOpenPaywall: () -> Unit = {}
) {
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val tr: (String) -> String = sessionModel::tr

    var gameState by rememberSaveable { mutableStateOf("READY") }
    var selectedMode by rememberSaveable { mutableIntStateOf(if (initialMode in 0..7) initialMode else 0) }
    var selectedLevel by rememberSaveable { mutableIntStateOf(1) } // 0: 부드럽게, 1: 표준, 2: 넓게
    var totalDurationSeconds by rememberSaveable { mutableIntStateOf(20) }
    var remainingSeconds by rememberSaveable { mutableIntStateOf(20) }
    var workoutId by rememberSaveable { mutableStateOf<String?>(null) }
    var hasSpokenStart by rememberSaveable { mutableStateOf(false) }

    val flashAlpha = remember { Animatable(1f) }
    val rippleProgress = remember { Animatable(0f) }
    val scaleProgress = remember { Animatable(0f) }

    val rangeScale = when (selectedLevel) {
        0 -> 0.74f
        2 -> 1.22f
        else -> 1.0f
    }
    val isCurrentModeUnlocked = isUnlocked || selectedMode == 0

    LaunchedEffect(Unit) { IrisChimePlayer.preload() }

    DisposableEffect(view, gameState) {
        view.keepScreenOn = (gameState == "PLAYING")
        onDispose {
            view.keepScreenOn = false
            if (gameState != "PLAYING") IrisChimePlayer.stopAll()
        }
    }

    DisposableEffect(Unit) {
        onDispose { IrisChimePlayer.stopAll() }
    }

    fun leaveTraining(goHomeTab: Boolean = false) {
        IrisChimePlayer.stopAll()
        sessionModel.cancelWorkoutSession()
        gameState = "READY"
        workoutId = null
        hasSpokenStart = false
        if (goHomeTab) onGoHome() else onBack()
    }

    BackHandler(onBack = { leaveTraining(false) })

    LaunchedEffect(sessionModel.activityVisible) {
        if (!sessionModel.activityVisible && gameState == "PLAYING") {
            IrisChimePlayer.stopAll()
            gameState = "PAUSED"
        }
    }

    val modeIcons = listOf(
        R.drawable.ic_ms_center_focus_strong, // 0 가까이·멀리 숨쉬기
        R.drawable.ic_ms_visibility,          // 1 촉촉 완전 깜빡임
        R.drawable.ic_ms_radio_button_unchecked, // 2 잔잔한 물결 이완
        R.drawable.ic_ms_target,              // 3 좌우 번갈아 보기
        R.drawable.ic_ms_all_inclusive,       // 4 두 눈 모으기·풀기
        R.drawable.ic_ms_bolt,                // 5 3단 계단 초점 전환
        R.drawable.ic_ms_light_mode,          // 6 창밖 6m 먼 곳 휴식
        R.drawable.ic_ms_self_improvement     // 7 따뜻한 눈 감기 휴식
    )

    val programs = (0..7).map { idx ->
        TrainingProgramSpec(
            index = idx,
            iconRes = modeIcons[idx],
            title = tr("focus_m${idx}_title"),
            tag = tr("focus_m${idx}_tag"),
            liveCue = tr("focus_m${idx}_live"),
            whenText = tr("focus_m${idx}_when"),
            howText = tr("focus_m${idx}_how"),
            benefitText = tr("focus_m${idx}_benefit"),
            locked = !isUnlocked && idx > 0,
            recommended = idx == 0
        )
    }

    LaunchedEffect(gameState, selectedMode, selectedLevel) {
        if (gameState == "PLAYING") {
            launch {
                when (selectedMode) {
                    1 -> {
                        flashAlpha.snapTo(1f)
                        val openHoldMs = when (selectedLevel) {
                            0 -> 2600L
                            2 -> 1800L
                            else -> 2100L
                        }
                        while (gameState == "PLAYING") {
                            flashAlpha.animateTo(1f, animationSpec = tween(250))
                            delay(openHoldMs)
                            flashAlpha.animateTo(0.14f, animationSpec = tween(300))
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            delay(2000L)
                        }
                    }
                    2, 5 -> {
                        rippleProgress.snapTo(0f)
                        val cycleMs = when (selectedLevel) {
                            0 -> 2600
                            2 -> 1700
                            else -> 2100
                        }
                        while (gameState == "PLAYING") {
                            rippleProgress.animateTo(1f, animationSpec = tween(cycleMs))
                            rippleProgress.snapTo(0f)
                        }
                    }
                    else -> {
                        scaleProgress.snapTo(0f)
                        val phaseMs = when (selectedMode) {
                            0 -> 5000
                            4 -> 3000
                            6, 7 -> 4000
                            else -> 2200
                        }
                        while (gameState == "PLAYING") {
                            scaleProgress.animateTo(1f, animationSpec = tween(phaseMs))
                            scaleProgress.animateTo(0f, animationSpec = tween(phaseMs))
                        }
                    }
                }
            }
            val context = sessionModel.getApplication<android.app.Application>()

            while (remainingSeconds > 0 && gameState == "PLAYING") {
                val elapsedSec = totalDurationSeconds - remainingSeconds
                if (!hasSpokenStart && elapsedSec == 0) {
                    hasSpokenStart = true
                    IrisChimePlayer.playStart(context)
                } else if (selectedMode == 0 && elapsedSec > 0 && elapsedSec % 10 == 5) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    IrisChimePlayer.playLookFar(context)
                } else if (selectedMode == 0 && elapsedSec > 0 && elapsedSec % 10 == 0) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    IrisChimePlayer.playLookNear(context)
                } else if (selectedMode == 6 && elapsedSec > 0 && elapsedSec % 5 == 0) {
                    IrisChimePlayer.playLookFar(context)
                }
                delay(1000L)
                remainingSeconds--
            }
            if (remainingSeconds == 0) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                hasSpokenStart = false
                gameState = "FINISHED"
                workoutId?.let(onGameCompleted)
            }
        }
    }

    Scaffold(
        topBar = {
            IrisTopBar(tr("gym_screen_title"), tr("gym_back")) { leaveTraining(false) }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        val palette = rememberCareAuroraPalette()
        CareAuroraBackgroundBox(modifier = Modifier.padding(innerPadding)) {
            when (gameState) {
                "READY" -> {
                    AuroraFourZoneTrainingSetup(
                        sessionModel = sessionModel,
                        currentRoute = "gym",
                        zone1Title = tr("train_zone1_focus"),
                        programs = programs,
                        selectedIndex = selectedMode,
                        onSelectMode = { selectedMode = it },
                        selectedLevel = selectedLevel,
                        onSelectLevel = { selectedLevel = it },
                        selectedDurationSec = totalDurationSeconds,
                        onSelectDurationSec = {
                            totalDurationSeconds = it
                            remainingSeconds = it
                        },
                        startLabel = tr("gym_start"),
                        startEnabled = sessionModel.recordsReady && !sessionModel.busy,
                        isCurrentUnlocked = isCurrentModeUnlocked,
                        onStartClick = {
                            if (isCurrentModeUnlocked) {
                                val id = sessionModel.prepareWorkoutSessionSafe("eye_gym", totalDurationSeconds)
                                if (id != null) {
                                    workoutId = id
                                    remainingSeconds = totalDurationSeconds
                                    hasSpokenStart = false
                                    gameState = "PLAYING"
                                }
                            } else {
                                onOpenPaywall()
                            }
                        },
                        onSelectExam = onNavigateToExam,
                        onSelectGym = {},
                        onSelectPursuit = onNavigateToPursuit
                    )
                }
                "PLAYING" -> {
                    val accent = palette.accent
                    val accentBright = palette.accentBright
                    val elapsedSec = totalDurationSeconds - remainingSeconds
                    val isLookFarPhase = selectedMode == 0 && (elapsedSec % 10 >= 5)
                    val isBlinkClosePhase = selectedMode == 1 && (flashAlpha.value < 0.5f)
                    val activeProgram = programs[selectedMode.coerceIn(0, programs.lastIndex)]
                    val phaseCueText = when (selectedMode) {
                        0 -> if (isLookFarPhase) tr("focus_live_look_far") else tr("focus_live_look_near")
                        1 -> if (isBlinkClosePhase) tr("focus_live_blink_close") else tr("focus_live_blink_open")
                        else -> activeProgram.liveCue
                    }
                    val phaseIcon = when (selectedMode) {
                        0 -> if (isLookFarPhase) Icons.Rounded.Landscape else Icons.Rounded.CenterFocusStrong
                        1 -> if (isBlinkClosePhase) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility
                        2 -> Icons.Rounded.Air
                        3, 4 -> Icons.AutoMirrored.Rounded.CompareArrows
                        else -> Icons.Rounded.SelfImprovement
                    }

                    // Strictly non-scrolling Aurora bio-feedback PLAYING layout
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .widthIn(max = 520.dp)
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = activeProgram.title,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.primaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            // Mode 6 shows the big in-ring countdown instead, so the pill is hidden here
                            if (selectedMode != 6) {
                                Surface(
                                    color = palette.iconBoxBg,
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = tr("seconds_short_fmt").format(remainingSeconds),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (palette.isDark) palette.accentBright else palette.accent,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        // Mode 6 carries its own look-away hint inside the rest card, so this banner is skipped
                        if (selectedMode != 6) {
                            Surface(
                                color = palette.glassCard,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, palette.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = phaseIcon,
                                        contentDescription = null,
                                        tint = palette.accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = phaseCueText,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.primaryText,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.testTag("focus_guidance")
                                    )
                                }
                            }
                        }

                        // Elastic Aurora Bio-Feedback Canvas (zero harsh plain white glare)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .background(
                                    color = if (selectedMode == 7) Color(0xFF1A140A) else palette.glassCard,
                                    shape = RoundedCornerShape(24.dp)
                                )
                                .border(1.2.dp, palette.border, RoundedCornerShape(24.dp))
                                .clipToBounds()
                                .testTag("focus_target"),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val minR = 20.dp.toPx()
                                val maxR = (76.dp.toPx() * rangeScale).coerceAtMost(size.minDimension * 0.42f)
                                val dynamicR = minR + (maxR - minR) * scaleProgress.value

                                when (selectedMode) {
                                    0 -> {
                                        // Aurora near-far breathing orb (no harsh white disc)
                                        val alphaBoost = if (isLookFarPhase) 0.28f else 0.72f
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                listOf(accent.copy(alpha = alphaBoost * 0.45f), Color.Transparent),
                                                center = Offset(cx, cy),
                                                radius = dynamicR * 1.45f
                                            ),
                                            radius = dynamicR * 1.45f,
                                            center = Offset(cx, cy)
                                        )
                                        drawCircle(
                                            color = accent.copy(alpha = alphaBoost),
                                            radius = dynamicR,
                                            center = Offset(cx, cy),
                                            style = Stroke(width = 4.dp.toPx())
                                        )
                                        drawCircle(
                                            color = accentBright.copy(alpha = alphaBoost * 0.42f),
                                            radius = dynamicR * 0.62f,
                                            center = Offset(cx, cy)
                                        )
                                        drawCircle(
                                            color = if (isLookFarPhase) accentBright.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.92f),
                                            radius = 7.dp.toPx(),
                                            center = Offset(cx, cy)
                                        )
                                    }
                                    1 -> {
                                        // Gentle closing eyelid blink pulse
                                        val blinkR = (42.dp.toPx() * rangeScale).coerceAtMost(size.minDimension * 0.34f)
                                        val a = flashAlpha.value
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                listOf(accent.copy(alpha = a * 0.36f), Color.Transparent),
                                                center = Offset(cx, cy),
                                                radius = blinkR * 1.8f
                                            ),
                                            radius = blinkR * 1.8f,
                                            center = Offset(cx, cy)
                                        )
                                        drawOval(
                                            color = accent.copy(alpha = 0.22f + a * 0.60f),
                                            topLeft = Offset(cx - blinkR * 1.3f, cy - blinkR * (0.14f + 0.78f * a)),
                                            size = Size(blinkR * 2.6f, blinkR * 2f * (0.14f + 0.78f * a)),
                                            style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                                        )
                                        drawCircle(
                                            color = accentBright.copy(alpha = a),
                                            radius = (blinkR * 0.36f * a).coerceAtLeast(3.dp.toPx()),
                                            center = Offset(cx, cy)
                                        )
                                    }
                                    2 -> {
                                        // Calm concentric ripples
                                        val maxSpread = (96.dp.toPx() * rangeScale).coerceAtMost(size.minDimension * 0.45f)
                                        repeat(3) { index ->
                                            val p = (rippleProgress.value + index / 3f) % 1f
                                            drawCircle(
                                                color = accent.copy(alpha = (1f - p) * 0.72f),
                                                radius = 16.dp.toPx() + p * maxSpread,
                                                center = Offset(cx, cy),
                                                style = Stroke(width = 2.6.dp.toPx())
                                            )
                                        }
                                        drawCircle(color = accent, radius = 8.dp.toPx(), center = Offset(cx, cy))
                                    }
                                    3 -> {
                                        // Left / Right alternating focus targets
                                        val span = (68.dp.toPx() * rangeScale).coerceAtMost(size.width * 0.30f)
                                        val leftFocus = scaleProgress.value
                                        val rightFocus = 1f - scaleProgress.value
                                        drawCircle(accent.copy(alpha = 0.16f + leftFocus * 0.72f), 20.dp.toPx() + leftFocus * 22.dp.toPx(), Offset(cx - span, cy))
                                        drawCircle(accentBright.copy(alpha = 0.16f + rightFocus * 0.72f), 20.dp.toPx() + rightFocus * 22.dp.toPx(), Offset(cx + span, cy))
                                        drawCircle(Color.White, 5.dp.toPx(), Offset(cx - span, cy))
                                        drawCircle(Color.White, 5.dp.toPx(), Offset(cx + span, cy))
                                    }
                                    4 -> {
                                        // Two-eye teaming convergence release: orbs merge & glide apart
                                        val maxSpan = (92.dp.toPx() * rangeScale).coerceAtMost(size.width * 0.36f)
                                        val offset = maxSpan * (1f - scaleProgress.value)
                                        drawLine(accent.copy(alpha = 0.20f), Offset(cx - maxSpan, cy), Offset(cx + maxSpan, cy), strokeWidth = 2.dp.toPx())
                                        drawCircle(accent.copy(alpha = 0.35f), 32.dp.toPx(), Offset(cx - offset, cy))
                                        drawCircle(accentBright.copy(alpha = 0.35f), 32.dp.toPx(), Offset(cx + offset, cy))
                                        drawCircle(accent, 14.dp.toPx(), Offset(cx - offset, cy))
                                        drawCircle(accentBright, 14.dp.toPx(), Offset(cx + offset, cy))
                                        drawCircle(Color.White, 4.dp.toPx(), Offset(cx - offset, cy))
                                        drawCircle(Color.White, 4.dp.toPx(), Offset(cx + offset, cy))
                                    }
                                    5 -> {
                                        // 3-step focus ladder (outer -> mid -> dot)
                                        val step = (elapsedSec / 3) % 3
                                        val outerR = (84.dp.toPx() * rangeScale).coerceAtMost(size.minDimension * 0.42f)
                                        val midR = outerR * 0.56f
                                        drawCircle(accent.copy(alpha = if (step == 0) 0.90f else 0.20f), outerR, Offset(cx, cy), style = Stroke(width = if (step == 0) 5.dp.toPx() else 2.dp.toPx()))
                                        drawCircle(accent.copy(alpha = if (step == 1) 0.90f else 0.20f), midR, Offset(cx, cy), style = Stroke(width = if (step == 1) 5.dp.toPx() else 2.dp.toPx()))
                                        drawCircle(if (step == 2) accentBright else accent.copy(alpha = 0.25f), if (step == 2) 14.dp.toPx() else 7.dp.toPx(), Offset(cx, cy))
                                    }
                                    6 -> {
                                        // Ultra-calm 6m Window Rest (low brightness breathing ring framing the countdown)
                                        val r = 84.dp.toPx() + scaleProgress.value * 24.dp.toPx()
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                listOf(accent.copy(alpha = 0.24f), Color.Transparent),
                                                center = Offset(cx, cy),
                                                radius = r * 1.6f
                                            ),
                                            radius = r * 1.6f,
                                            center = Offset(cx, cy)
                                        )
                                        drawCircle(accent.copy(alpha = 0.35f), r, Offset(cx, cy), style = Stroke(width = 2.dp.toPx()))
                                    }
                                    else -> {
                                        // Warm low-light closed-eye amber halo
                                        val warmAmber = Color(0xFFF59E0B)
                                        val r = 48.dp.toPx() + scaleProgress.value * 24.dp.toPx()
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                listOf(warmAmber.copy(alpha = 0.24f), Color.Transparent),
                                                center = Offset(cx, cy),
                                                radius = r * 1.7f
                                            ),
                                            radius = r * 1.7f,
                                            center = Offset(cx, cy)
                                        )
                                        drawCircle(warmAmber.copy(alpha = 0.32f), r, Offset(cx, cy), style = Stroke(width = 2.dp.toPx()))
                                    }
                                }
                            }

                            if (selectedMode == 6) {
                                // Large glanceable countdown + look-away cue, centered inside the calm breathing ring
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .widthIn(max = 260.dp)
                                        .padding(horizontal = 20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(modifier = Modifier.testTag("focus_far_countdown")) {
                                        Text(
                                            text = remainingSeconds.coerceAtLeast(0).toString(),
                                            fontSize = 60.sp,
                                            lineHeight = 60.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = palette.primaryText,
                                            modifier = Modifier
                                                .alignByBaseline()
                                                .testTag("focus_far_seconds")
                                        )
                                        Text(
                                            text = tr("focus_m6_sec_unit"),
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.mutedText,
                                            modifier = Modifier
                                                .alignByBaseline()
                                                .padding(start = 3.dp)
                                        )
                                    }
                                    Text(
                                        text = tr("focus_m6_away_hint"),
                                        fontSize = 12.5.sp,
                                        lineHeight = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (palette.isDark) palette.accentBright else palette.accent,
                                        textAlign = TextAlign.Center,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.testTag("focus_far_hint")
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    IrisVoiceManager.stop()
                                    gameState = "PAUSED"
                                },
                                modifier = Modifier.weight(1f).height(46.dp),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, palette.border)
                            ) {
                                Text(tr("session_pause"), fontWeight = FontWeight.Bold, color = palette.primaryText)
                            }
                            Button(
                                onClick = {
                                    IrisVoiceManager.stop()
                                    sessionModel.cancelWorkoutSession()
                                    workoutId = null
                                    hasSpokenStart = false
                                    remainingSeconds = totalDurationSeconds
                                    gameState = "READY"
                                },
                                modifier = Modifier.weight(1f).height(46.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.error
                                )
                            ) {
                                Text(tr("gym_stop"), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                "PAUSED" -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        IrisCard(modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(0.90f)) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(tr("workout_paused_title"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                IrisPrimaryButton(
                                    text = tr("workout_resume"),
                                    icon = R.drawable.ic_ms_play_arrow,
                                    onClick = { gameState = "PLAYING" }
                                )
                                TextButton(onClick = {
                                    IrisVoiceManager.stop()
                                    sessionModel.cancelWorkoutSession()
                                    workoutId = null
                                    hasSpokenStart = false
                                    remainingSeconds = totalDurationSeconds
                                    gameState = "READY"
                                }) {
                                    Text(tr("workout_cancel"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
                "FINISHED" -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        IrisCard(modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(0.90f)) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    painterResource(R.drawable.ic_ms_check_circle_fill),
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(tr("gym_finished"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                if (sessionModel.busy) IrisBodyText(tr("workout_saving"))
                                else if (sessionModel.workoutSaved) IrisBodyText(tr("gym_finished_desc"))
                                else {
                                    Text(sessionModel.error ?: tr("workout_save_failed"), color = MaterialTheme.colorScheme.error)
                                    IrisTonalButton(
                                        text = tr("workout_retry_save"),
                                        icon = null,
                                        onClick = { workoutId?.let(onGameCompleted) }
                                    )
                                }
                                IrisPrimaryButton(
                                    text = tr("gym_restart"),
                                    icon = R.drawable.ic_ms_replay,
                                    onClick = {
                                        val id = sessionModel.prepareWorkoutSessionSafe("eye_gym", totalDurationSeconds)
                                        if (id != null) {
                                            workoutId = id
                                            remainingSeconds = totalDurationSeconds
                                            hasSpokenStart = false
                                            gameState = "PLAYING"
                                        }
                                    },
                                    enabled = !sessionModel.busy && sessionModel.workoutSaved
                                )
                                IrisTonalButton(
                                    text = tr("training_other_mode_btn"),
                                    icon = R.drawable.ic_ms_center_focus_strong,
                                    onClick = {
                                        remainingSeconds = totalDurationSeconds
                                        gameState = "READY"
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                IrisTonalButton(
                                    text = tr("switcher_pursuit"),
                                    icon = R.drawable.ic_ms_all_inclusive,
                                    onClick = onNavigateToPursuit,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
