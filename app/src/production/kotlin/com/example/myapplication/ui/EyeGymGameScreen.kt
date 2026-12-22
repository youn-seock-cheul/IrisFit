package com.example.myapplication.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.R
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
    onGameCompleted: (String) -> Unit,
    isUnlocked: Boolean = true,
    onOpenPaywall: () -> Unit = {}
) {
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    var gameState by rememberSaveable { mutableStateOf("READY") }
    var selectedMode by rememberSaveable { mutableIntStateOf(if (initialMode in 0..3) initialMode else 0) }
    var selectedLevel by rememberSaveable { mutableIntStateOf(1) } // 0: L1 Gentle, 1: L2 Standard, 2: L3 Wide
    var totalDurationSeconds by rememberSaveable { mutableIntStateOf(20) } // Default 20s preserves UiFollowupTest timing
    var remainingSeconds by rememberSaveable { mutableIntStateOf(20) }
    var workoutId by rememberSaveable { mutableStateOf<String?>(null) }
    var hasSpokenStart by rememberSaveable { mutableStateOf(false) }

    val flashAlpha = remember { Animatable(1f) }
    val rippleProgress = remember { Animatable(0f) }
    // Normalized scale progress 0f..1f (converted cleanly to dp inside Canvas for consistent sizing across DPIs)
    val scaleProgress = remember { Animatable(0f) }

    val rangeScale = when (selectedLevel) {
        0 -> 0.72f
        2 -> 1.24f
        else -> 1.0f
    }

    val isCurrentModeUnlocked = isUnlocked || selectedMode == 0

    // Preload crystalline wind-chime buffers for instant 0ms playback
    LaunchedEffect(Unit) {
        com.example.myapplication.data.IrisChimePlayer.preload()
    }

    // Prevent screen auto-lock during 40s/60s hands-free eye training & stop chimes cleanly on dispose
    DisposableEffect(view, gameState) {
        view.keepScreenOn = (gameState == "PLAYING")
        onDispose {
            view.keepScreenOn = false
            if (gameState != "PLAYING") {
                com.example.myapplication.data.IrisChimePlayer.stopAll()
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            com.example.myapplication.data.IrisChimePlayer.stopAll()
        }
    }

    fun leaveTraining(goHomeTab: Boolean = false) {
        com.example.myapplication.data.IrisChimePlayer.stopAll()
        sessionModel.cancelWorkoutSession()
        gameState = "READY"
        workoutId = null
        hasSpokenStart = false
        if (goHomeTab) onGoHome() else onBack()
    }

    BackHandler(onBack = { leaveTraining(false) })

    LaunchedEffect(sessionModel.activityVisible) {
        if (!sessionModel.activityVisible && gameState == "PLAYING") {
            com.example.myapplication.data.IrisChimePlayer.stopAll()
            gameState = "PAUSED"
        }
    }

    val modeNames = listOf(
        sessionModel.tr("focus_mode_pulse"),
        sessionModel.tr("focus_mode_flash"),
        sessionModel.tr("focus_mode_wave"),
        sessionModel.tr("focus_mode_dual")
    )
    val modeTitleKeys = listOf(
        "gym_focus_rx_1_title",
        "gym_focus_rx_2_title",
        "gym_focus_rx_3_title",
        "gym_focus_rx_4_title"
    )
    val modeBadgeKeys = listOf(
        "gym_focus_rx_1_badge",
        "gym_focus_rx_2_badge",
        "gym_focus_rx_3_badge",
        "gym_focus_rx_4_badge"
    )
    val modeIcons = listOf(
        R.drawable.ic_ms_all_inclusive,
        R.drawable.ic_ms_bolt,
        R.drawable.ic_ms_radio_button_unchecked,
        R.drawable.ic_ms_target
    )
    val targetAnatomyKeys = listOf(
        "focus_clinical_target_0",
        "focus_clinical_target_1",
        "focus_clinical_target_2",
        "focus_clinical_target_3"
    )
    val scienceTipKeys = listOf(
        "focus_science_pulse",
        "focus_science_flash",
        "focus_science_wave",
        "focus_science_dual"
    )

    LaunchedEffect(gameState, selectedMode, selectedLevel) {
        if (gameState == "PLAYING") {
            launch {
                when (selectedMode) {
                    1 -> {
                        // Conscious Complete Blink: always keeps a full 2-second closed phase matching guidance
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
                    2 -> {
                        rippleProgress.snapTo(0f)
                        val cycleMs = when (selectedLevel) {
                            0 -> 2400
                            2 -> 1500
                            else -> 1900
                        }
                        while (gameState == "PLAYING") {
                            rippleProgress.animateTo(1f, animationSpec = tween(cycleMs))
                            rippleProgress.snapTo(0f)
                        }
                    }
                    else -> {
                        scaleProgress.snapTo(0f)
                        while (gameState == "PLAYING") {
                            val phaseMs = if (selectedMode == 0) 5000 else 2000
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
                    com.example.myapplication.data.IrisChimePlayer.playStart(context)
                } else if (selectedMode == 0 && elapsedSec > 0 && elapsedSec % 10 == 5) {
                    // Exact moment visual banner switches to Look Far (6m+): high crystal chime + haptic
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    com.example.myapplication.data.IrisChimePlayer.playLookFar(context)
                } else if (selectedMode == 0 && elapsedSec > 0 && elapsedSec % 10 == 0) {
                    // Exact moment visual banner returns to Look Near: warm mid chime + light haptic
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    com.example.myapplication.data.IrisChimePlayer.playLookNear(context)
                }
                delay(1000L)
                remainingSeconds--
            }
            if (remainingSeconds == 0) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                com.example.myapplication.data.IrisChimePlayer.playComplete(context)
                hasSpokenStart = false
                gameState = "FINISHED"
                workoutId?.let(onGameCompleted)
            }
        }
    }

    Scaffold(
        topBar = {
            IrisTopBar(sessionModel.tr("gym_screen_title"), sessionModel.tr("gym_back")) { leaveTraining(false) }
        }
    ) { innerPadding ->
        val readyScrollState = rememberScrollState()
        IrisScrollMoreBox(
            scrollState = readyScrollState,
            fadeColor = MaterialTheme.colorScheme.background,
            bottomPadding = 10.dp,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .verticalScroll(readyScrollState),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = if (gameState == "READY") Arrangement.Top else Arrangement.Center
            ) {
                when (gameState) {
                    "READY" -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            if (initialMode !in 0..3) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        "focus_mode_pulse",
                                        "focus_mode_flash",
                                        "focus_mode_wave",
                                        "focus_mode_dual"
                                    ).forEachIndexed { idx, modeKey ->
                                        val locked = !isUnlocked && idx > 0
                                        FilterChip(
                                            selected = selectedMode == idx,
                                            onClick = { selectedMode = idx },
                                            leadingIcon = if (locked) {
                                                { Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(12.dp)) }
                                            } else null,
                                            label = {
                                                IrisAdaptiveButtonLabel(
                                                    text = sessionModel.tr(modeKey),
                                                    baseFontSize = 11.5.sp,
                                                    minFontSizeSp = 10.5f,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }

                            IrisCard {
                                ClinicalTrainingSetupSection(
                                    sessionModel = sessionModel,
                                    modeIconRes = modeIcons[selectedMode],
                                    modeTitle = sessionModel.tr(modeTitleKeys[selectedMode]),
                                    modeTag = sessionModel.tr(modeBadgeKeys[selectedMode]),
                                    targetAnatomy = sessionModel.tr(targetAnatomyKeys[selectedMode]),
                                    clinicalMechanism = sessionModel.tr(scienceTipKeys[selectedMode]),
                                    postureGuide = sessionModel.tr("focus_clinical_posture"),
                                    selectedLevel = selectedLevel,
                                    onSelectLevel = { selectedLevel = it },
                                    selectedDurationSec = totalDurationSeconds,
                                    onSelectDurationSec = {
                                        totalDurationSeconds = it
                                        remainingSeconds = it
                                    }
                                )

                                Button(
                                    onClick = {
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
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 50.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    enabled = sessionModel.recordsReady && !sessionModel.busy
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            painter = painterResource(id = if (isCurrentModeUnlocked) R.drawable.ic_ms_play_arrow else R.drawable.ic_ms_lock),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        IrisAdaptiveButtonLabel(
                                            text = sessionModel.tr("gym_start"),
                                            baseFontSize = 15.sp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                "PLAYING" -> {
                    val primaryColor = MaterialTheme.colorScheme.primary
                    val tertiaryColor = MaterialTheme.colorScheme.tertiary
                    val elapsedSec = totalDurationSeconds - remainingSeconds
                    val isLookFarPhase = selectedMode == 0 && (elapsedSec % 10 >= 5)
                    val isBlinkClosePhase = selectedMode == 1 && (flashAlpha.value < 0.5f)

                    Text(
                        sessionModel.tr("fmt_mode_seconds").format(modeNames[selectedMode], remainingSeconds),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    val phaseIcon = when (selectedMode) {
                        0 -> if (isLookFarPhase) Icons.Rounded.Landscape else Icons.Rounded.CenterFocusStrong
                        1 -> if (isBlinkClosePhase) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility
                        2 -> Icons.Rounded.Air
                        else -> Icons.AutoMirrored.Rounded.CompareArrows
                    }
                    val phaseContentColor = if (isLookFarPhase || isBlinkClosePhase) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                    Surface(
                        color = if (isLookFarPhase || isBlinkClosePhase) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = phaseIcon,
                                contentDescription = null,
                                tint = phaseContentColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = when (selectedMode) {
                                    0 -> if (isLookFarPhase) sessionModel.tr("focus_live_look_far") else sessionModel.tr("focus_live_look_near")
                                    1 -> if (isBlinkClosePhase) sessionModel.tr("focus_live_blink_close") else sessionModel.tr("focus_live_blink_open")
                                    2 -> sessionModel.tr("focus_live_wave_breath")
                                    else -> sessionModel.tr("focus_live_dual_shift")
                                },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = phaseContentColor,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.95f)
                            .height(300.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(20.dp))
                            .clipToBounds()
                            .testTag("focus_target"),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val centerX = size.width / 2f
                            val centerY = size.height / 2f
                            val minRadiusPx = 18.dp.toPx()
                            val maxRadiusPx = (64.dp.toPx() * rangeScale).coerceAtMost(size.minDimension * 0.42f)
                            val dynamicR = minRadiusPx + (maxRadiusPx - minRadiusPx) * scaleProgress.value

                            when (selectedMode) {
                                0 -> {
                                    val drawColor = if (isLookFarPhase) primaryColor.copy(alpha = 0.25f) else primaryColor
                                    drawCircle(
                                        color = drawColor,
                                        radius = dynamicR,
                                        center = Offset(centerX, centerY)
                                    )
                                    drawCircle(
                                        color = Color.White,
                                        radius = dynamicR * 0.28f,
                                        center = Offset(centerX, centerY)
                                    )
                                }
                                1 -> {
                                    val blinkR = (28.dp.toPx() * rangeScale).coerceAtMost(size.minDimension * 0.30f)
                                    drawCircle(
                                        color = primaryColor.copy(alpha = flashAlpha.value),
                                        radius = blinkR,
                                        center = Offset(centerX, centerY)
                                    )
                                    drawCircle(
                                        color = Color.White.copy(alpha = flashAlpha.value),
                                        radius = blinkR * 0.34f,
                                        center = Offset(centerX, centerY)
                                    )
                                }
                                2 -> {
                                    val maxSpread = (78.dp.toPx() * rangeScale).coerceAtMost(size.minDimension * 0.45f)
                                    val strokePx = 2.5.dp.toPx()
                                    repeat(3) { index ->
                                        val phase = (rippleProgress.value + index / 3f) % 1f
                                        val radius = 12.dp.toPx() + phase * maxSpread
                                        drawCircle(
                                            color = primaryColor.copy(alpha = (1f - phase) * 0.72f),
                                            radius = radius,
                                            center = Offset(centerX, centerY),
                                            style = Stroke(width = strokePx)
                                        )
                                    }
                                    drawCircle(color = primaryColor, radius = 6.dp.toPx(), center = Offset(centerX, centerY))
                                    drawCircle(color = Color.White, radius = 2.5.dp.toPx(), center = Offset(centerX, centerY))
                                }
                                else -> {
                                    val r = dynamicR * 0.65f
                                    val oppositeR = (minRadiusPx + (maxRadiusPx - minRadiusPx) * (1f - scaleProgress.value)) * 0.65f
                                    val span = (48.dp.toPx() * rangeScale).coerceAtMost(size.width * 0.30f)
                                    drawCircle(color = primaryColor, radius = r, center = Offset(centerX - span, centerY))
                                    drawCircle(
                                        color = tertiaryColor,
                                        radius = oppositeR,
                                        center = Offset(centerX + span, centerY),
                                        style = Stroke(width = 3.dp.toPx())
                                    )
                                    drawCircle(color = Color.White, radius = 5.dp.toPx(), center = Offset(centerX - span, centerY))
                                    drawCircle(color = Color.White, radius = 5.dp.toPx(), center = Offset(centerX + span, centerY))
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        sessionModel.tr(
                            when (selectedMode) {
                                1 -> "focus_mode_flash_desc"
                                2 -> "focus_mode_wave_desc"
                                else -> "gym_gazing"
                            }
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("focus_guidance")
                    )
                    Spacer(modifier = Modifier.height(22.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(
                            onClick = {
                                IrisVoiceManager.stop()
                                gameState = "PAUSED"
                            },
                            modifier = Modifier.height(44.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(sessionModel.tr("session_pause"), fontWeight = FontWeight.SemiBold)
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
                            modifier = Modifier.height(44.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            Text(sessionModel.tr("gym_stop"), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                "PAUSED" -> {
                    IrisCard {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(sessionModel.tr("workout_paused_title"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            IrisPrimaryButton(
                                text = sessionModel.tr("workout_resume"),
                                icon = R.drawable.ic_ms_play_arrow,
                                onClick = { gameState = "PLAYING" }
                            )
                            TextButton(onClick = {
                                IrisVoiceManager.stop()
                                sessionModel.cancelWorkoutSession()
                                hasSpokenStart = false
                                remainingSeconds = totalDurationSeconds
                                gameState = "READY"
                            }) {
                                Text(sessionModel.tr("workout_cancel"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                "FINISHED" -> {
                    IrisCard {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                painterResource(R.drawable.ic_ms_check_circle_fill),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(sessionModel.tr("gym_finished"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            if (sessionModel.busy) IrisBodyText(sessionModel.tr("workout_saving"))
                            else if (sessionModel.workoutSaved) IrisBodyText(sessionModel.tr("gym_finished_desc"))
                            else {
                                Text(sessionModel.error ?: sessionModel.tr("workout_save_failed"), color = MaterialTheme.colorScheme.error)
                                IrisTonalButton(
                                    text = sessionModel.tr("workout_retry_save"),
                                    icon = null,
                                    onClick = { workoutId?.let(onGameCompleted) }
                                )
                            }
                            IrisPrimaryButton(
                                text = sessionModel.tr("gym_restart"),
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
                                text = sessionModel.tr("gym_home"),
                                icon = R.drawable.ic_ms_arrow_back,
                                onClick = { leaveTraining(false) },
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
