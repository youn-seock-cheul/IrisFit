package com.example.myapplication.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.R
import com.example.myapplication.data.IrisVoiceManager
import com.example.myapplication.session.GuidedSessionViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * IrisFit Precision Tracking Screen (v2.3)
 * - 4 accurate smooth-pursuit clinical paths (∞ / 8 / 360° Circle / S-Wave).
 * - Smooth 90/120Hz withFrameNanos animation clock, keepScreenOn, edge-to-edge safe insets, and clean TTS lifecycle.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmoothPursuitGameScreen(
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
    var selectedLevel by rememberSaveable { mutableIntStateOf(1) } // 0: L1, 1: L2, 2: L3
    var totalDurationSeconds by rememberSaveable { mutableIntStateOf(20) }
    var remainingSeconds by rememberSaveable { mutableIntStateOf(20) }
    var workoutId by rememberSaveable { mutableStateOf<String?>(null) }
    var hasSpokenStart by rememberSaveable { mutableStateOf(false) }

    var currentElapsedNanos by rememberSaveable { mutableLongStateOf(0L) }

    val context = LocalContext.current
    val isCurrentModeUnlocked = isUnlocked || selectedMode == 0

    LaunchedEffect(Unit) {
        com.example.myapplication.data.IrisChimePlayer.preload()
    }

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
        currentElapsedNanos = 0L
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
        sessionModel.tr("pursuit_mode_infinity"),
        sessionModel.tr("pursuit_mode_figure8"),
        sessionModel.tr("pursuit_mode_circle"),
        sessionModel.tr("pursuit_mode_s_curve")
    )
    val modeTitleKeys = listOf(
        "pursuit_rx_1_title",
        "pursuit_rx_2_title",
        "pursuit_rx_3_title",
        "pursuit_rx_4_title"
    )
    val modeBadgeKeys = listOf(
        "pursuit_rx_1_badge",
        "pursuit_rx_2_badge",
        "pursuit_rx_3_badge",
        "pursuit_rx_4_badge"
    )
    val modeIcons = listOf(
        R.drawable.ic_ms_all_inclusive,
        R.drawable.ic_ms_gesture,
        R.drawable.ic_ms_radio_button_unchecked,
        R.drawable.ic_ms_show_chart
    )
    val targetAnatomyKeys = listOf(
        "pursuit_clinical_target_0",
        "pursuit_clinical_target_1",
        "pursuit_clinical_target_2",
        "pursuit_clinical_target_3"
    )
    val mechanismKeys = listOf(
        "pursuit_clinical_mech_0",
        "pursuit_clinical_mech_1",
        "pursuit_clinical_mech_2",
        "pursuit_clinical_mech_3"
    )

    // Playing Timer & Vsync-locked withFrameNanos Animation Loop (silky 90/120Hz)
    LaunchedEffect(gameState) {
        if (gameState == "PLAYING") {
            if (!hasSpokenStart) {
                hasSpokenStart = true
                com.example.myapplication.data.IrisChimePlayer.playStart(context)
            }
            val animJob = launch {
                var lastFrameNanos = withFrameNanos { it }
                while (gameState == "PLAYING") {
                    val nowFrameNanos = withFrameNanos { it }
                    val delta = (nowFrameNanos - lastFrameNanos).coerceIn(0L, 100_000_000L)
                    lastFrameNanos = nowFrameNanos
                    currentElapsedNanos += delta
                }
            }
            while (remainingSeconds > 0 && gameState == "PLAYING") {
                delay(1000L)
                remainingSeconds--
            }

            animJob.cancel()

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
            if (gameState == "READY" || gameState == "PAUSED" || gameState == "FINISHED") {
                IrisTopBar(sessionModel.tr("pursuit_screen_title"), sessionModel.tr("gym_back")) { leaveTraining(false) }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (gameState == "PLAYING") PaddingValues(0.dp) else innerPadding)
                .background(if (gameState == "PLAYING") Color(0xFF060B12) else MaterialTheme.colorScheme.background)
        ) {
            when (gameState) {
                "READY" -> {
                    val readyScrollState = rememberScrollState()
                    IrisScrollMoreBox(
                        scrollState = readyScrollState,
                        fadeColor = MaterialTheme.colorScheme.background,
                        bottomPadding = 10.dp,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 520.dp)
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 14.dp)
                                .verticalScroll(readyScrollState),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            if (initialMode !in 0..3) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    modeNames.forEachIndexed { idx, name ->
                                        val locked = !isUnlocked && idx > 0
                                        FilterChip(
                                            selected = selectedMode == idx,
                                            onClick = { selectedMode = idx },
                                            leadingIcon = if (locked) {
                                                { Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(12.dp)) }
                                            } else null,
                                            label = {
                                                IrisAdaptiveButtonLabel(
                                                    text = name,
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
                                    clinicalMechanism = sessionModel.tr(mechanismKeys[selectedMode]),
                                    postureGuide = sessionModel.tr("pursuit_posture_tip"),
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
                                            val id = sessionModel.prepareWorkoutSessionSafe("smooth_pursuit", totalDurationSeconds)
                                            if (id != null) {
                                                workoutId = id
                                                remainingSeconds = totalDurationSeconds
                                                currentElapsedNanos = 0L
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
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    enabled = sessionModel.recordsReady && !sessionModel.busy
                                ) {
                                    Icon(
                                        painter = painterResource(id = if (isCurrentModeUnlocked) R.drawable.ic_ms_play_arrow else R.drawable.ic_ms_lock),
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    IrisAdaptiveButtonLabel(
                                        text = sessionModel.tr("pursuit_start"),
                                        baseFontSize = 15.sp
                                    )
                                }
                            }
                        }
                    }
                }

                "PLAYING" -> {
                    SatelliteOrbitCanvas(
                        angleProvider = { 0f },
                        mode = selectedMode,
                        orbitColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.fillMaxSize(),
                        level = selectedLevel,
                        elapsedNanosProvider = { currentElapsedNanos }
                    )

                    // Top Status Overlay with API 36 safe status bar inset padding
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .statusBarsPadding()
                            .padding(top = 12.dp, start = 20.dp, end = 20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = modeNames[selectedMode],
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }

                        Surface(
                            color = Color.Black.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = sessionModel.tr(pursuitPlanetLocalizationKey(selectedMode)),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF94A3B8),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }

                        Surface(
                            color = Color.Black.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = sessionModel.tr("pursuit_seconds_fmt").format(remainingSeconds),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    // Bottom Ergonomic Guidance + Pause/Stop Controls with safe navigation bar inset padding
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = 20.dp, start = 20.dp, end = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = sessionModel.tr("pursuit_playing_cue"),
                            fontSize = 12.sp,
                            color = Color(0xFFCBD5E1)
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    IrisVoiceManager.stop()
                                    gameState = "PAUSED"
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                            ) {
                                Text(sessionModel.tr("session_pause"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Button(
                                onClick = {
                                    IrisVoiceManager.stop()
                                    sessionModel.cancelWorkoutSession()
                                    workoutId = null
                                    hasSpokenStart = false
                                    currentElapsedNanos = 0L
                                    remainingSeconds = totalDurationSeconds
                                    gameState = "READY"
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.error
                                )
                            ) {
                                Text(sessionModel.tr("gym_stop"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                "PAUSED" -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        IrisCard(modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(0.88f)) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Text(
                                    sessionModel.tr("workout_paused_title"),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    sessionModel.tr("pursuit_paused_desc"),
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                IrisPrimaryButton(
                                    text = sessionModel.tr("workout_resume"),
                                    icon = R.drawable.ic_ms_play_arrow,
                                    onClick = { gameState = "PLAYING" }
                                )
                                TextButton(onClick = {
                                    remainingSeconds = totalDurationSeconds
                                    gameState = "READY"
                                }) {
                                    Text(sessionModel.tr("workout_cancel"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }

                "FINISHED" -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        IrisCard(modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(0.88f)) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Icon(
                                    painterResource(R.drawable.ic_ms_check_circle_fill),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(48.dp)
                                )
                                Text(
                                    sessionModel.tr("pursuit_finished"),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                if (sessionModel.busy) IrisBodyText(sessionModel.tr("workout_saving"))
                                else if (sessionModel.workoutSaved) IrisBodyText(sessionModel.tr("pursuit_finished_desc"))
                                else {
                                    Text(
                                        sessionModel.error ?: sessionModel.tr("workout_save_failed"),
                                        color = MaterialTheme.colorScheme.error
                                    )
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
                                        val id = sessionModel.prepareWorkoutSessionSafe("smooth_pursuit", totalDurationSeconds)
                                        if (id != null) {
                                            workoutId = id
                                            remainingSeconds = totalDurationSeconds
                                            currentElapsedNanos = 0L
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
