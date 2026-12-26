package com.example.myapplication.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.example.myapplication.data.IrisChimePlayer
import com.example.myapplication.data.IrisVoiceManager
import com.example.myapplication.session.GuidedSessionViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * IrisFit Precision Tracking Screen (v3.0 — 8 Extraocular Stretch Programs, Non-Scrolling 4-Zone Aurora UI)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmoothPursuitGameScreen(
    sessionModel: GuidedSessionViewModel,
    initialMode: Int = -1,
    onBack: () -> Unit,
    onGoHome: () -> Unit = onBack,
    onNavigateToExam: () -> Unit = {},
    onNavigateToGym: () -> Unit = {},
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
    var selectedDirection by rememberSaveable { mutableIntStateOf(0) } // 0: 정방향(시계), 1: 역방향(반시계)
    var totalDurationSeconds by rememberSaveable { mutableIntStateOf(20) }
    var remainingSeconds by rememberSaveable { mutableIntStateOf(20) }
    var workoutId by rememberSaveable { mutableStateOf<String?>(null) }
    var hasSpokenStart by rememberSaveable { mutableStateOf(false) }
    var currentElapsedNanos by rememberSaveable { mutableLongStateOf(0L) }

    val context = LocalContext.current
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
        currentElapsedNanos = 0L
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
        R.drawable.ic_ms_all_inclusive,          // 0 가로 무한대
        R.drawable.ic_ms_gesture,                // 1 세로 8자
        R.drawable.ic_ms_radio_button_unchecked, // 2 양방향 큰 원
        R.drawable.ic_ms_show_chart,             // 3 S자 물결
        R.drawable.ic_ms_center_focus_strong,    // 4 대각선 X자
        R.drawable.ic_ms_bolt,                   // 5 달팽이 나선
        R.drawable.ic_ms_target,                 // 6 4방향 포인트 점프
        R.drawable.ic_ms_flag                    // 7 마름모 끝점 머물기
    )

    val programs = (0..7).map { idx ->
        TrainingProgramSpec(
            index = idx,
            iconRes = modeIcons[idx],
            title = tr("pursuit_m${idx}_title"),
            tag = tr("pursuit_m${idx}_tag"),
            liveCue = tr("pursuit_m${idx}_live"),
            whenText = tr("pursuit_m${idx}_when"),
            howText = tr("pursuit_m${idx}_how"),
            benefitText = tr("pursuit_m${idx}_benefit"),
            locked = !isUnlocked && idx > 0,
            recommended = idx == 0
        )
    }

    LaunchedEffect(gameState) {
        if (gameState == "PLAYING") {
            if (!hasSpokenStart) {
                hasSpokenStart = true
                IrisChimePlayer.playStart(context)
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
                hasSpokenStart = false
                gameState = "FINISHED"
                workoutId?.let(onGameCompleted)
            }
        }
    }

    Scaffold(
        topBar = {
            if (gameState != "PLAYING") {
                IrisTopBar(tr("pursuit_screen_title"), tr("gym_back")) { leaveTraining(false) }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        val palette = rememberCareAuroraPalette()
        when (gameState) {
            "READY" -> {
                CareAuroraBackgroundBox(modifier = Modifier.padding(innerPadding)) {
                    AuroraFourZoneTrainingSetup(
                        sessionModel = sessionModel,
                        currentRoute = "pursuit",
                        zone1Title = tr("train_zone1_pursuit"),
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
                        directionOptions = listOf(
                            0 to tr("train_dir_forward"),
                            1 to tr("train_dir_reverse")
                        ),
                        selectedDirection = selectedDirection,
                        onSelectDirection = { selectedDirection = it },
                        startLabel = tr("pursuit_start"),
                        startEnabled = sessionModel.recordsReady && !sessionModel.busy,
                        isCurrentUnlocked = isCurrentModeUnlocked,
                        onStartClick = {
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
                        onSelectExam = onNavigateToExam,
                        onSelectGym = onNavigateToGym,
                        onSelectPursuit = {}
                    )
                }
            }
            "PLAYING" -> {
                val activeProgram = programs[selectedMode.coerceIn(0, programs.lastIndex)]
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF060B12))
                ) {
                    SatelliteOrbitCanvas(
                        angleProvider = { 0f },
                        mode = selectedMode,
                        orbitColor = palette.accent,
                        modifier = Modifier.fillMaxSize(),
                        level = selectedLevel,
                        reverse = (selectedDirection == 1),
                        elapsedNanosProvider = { currentElapsedNanos }
                    )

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
                            color = Color.Black.copy(alpha = 0.58f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = activeProgram.title,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                        Surface(
                            color = Color.Black.copy(alpha = 0.58f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = tr("pursuit_seconds_fmt").format(remainingSeconds),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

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
                            text = activeProgram.liveCue,
                            fontSize = 12.sp,
                            color = Color(0xFFCBD5E1)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedButton(
                                onClick = {
                                    IrisVoiceManager.stop()
                                    gameState = "PAUSED"
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                            ) {
                                Text(tr("session_pause"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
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
                                Text(tr("gym_stop"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
            "PAUSED" -> {
                CareAuroraBackgroundBox(modifier = Modifier.padding(innerPadding)) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        IrisCard(modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(0.90f)) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(tr("workout_paused_title"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(tr("pursuit_paused_desc"), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                                    currentElapsedNanos = 0L
                                    remainingSeconds = totalDurationSeconds
                                    gameState = "READY"
                                }) {
                                    Text(tr("workout_cancel"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
            "FINISHED" -> {
                CareAuroraBackgroundBox(modifier = Modifier.padding(innerPadding)) {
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
                                Text(tr("pursuit_finished"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                if (sessionModel.busy) IrisBodyText(tr("workout_saving"))
                                else if (sessionModel.workoutSaved) IrisBodyText(tr("pursuit_finished_desc"))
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
                                    text = tr("training_other_mode_btn"),
                                    icon = R.drawable.ic_ms_all_inclusive,
                                    onClick = {
                                        remainingSeconds = totalDurationSeconds
                                        currentElapsedNanos = 0L
                                        gameState = "READY"
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                IrisTonalButton(
                                    text = tr("switcher_gym"),
                                    icon = R.drawable.ic_ms_center_focus_strong,
                                    onClick = onNavigateToGym,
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
