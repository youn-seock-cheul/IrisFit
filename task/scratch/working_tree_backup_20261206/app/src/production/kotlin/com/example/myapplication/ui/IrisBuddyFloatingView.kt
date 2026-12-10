package com.example.myapplication.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.session.EyeFatigueStatus
import com.example.myapplication.session.GuidedSessionViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.random.Random

enum class BehaviorState {
    CURIOUS_EXPLORE,
    HAPPY_PLAYFUL,
    GENTLE_NUDGE,
    SLEEPY_DOZE,
    ATTENTIVE_LISTEN,
    PEEKING
}

enum class EntryPhase {
    HIDDEN,
    PEEKING,
    LANDING,
    SWIMMING
}

/**
 * Living Floating AI Eye Coach Avatar "Lumi" (루미)
 * Fixed landing at Bottom-Right Margin to avoid obscuring central card text.
 */
@Composable
fun IrisBuddyFloatingView(
    sessionModel: GuidedSessionViewModel,
    onOpenChat: () -> Unit,
    modifier: Modifier = Modifier,
    isListening: Boolean = false
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { com.example.myapplication.data.PreferencesManager(context) }
    val scope = rememberCoroutineScope()
    val stats = sessionModel.eyeBatteryStats
    val score = stats.eyeHealthScore

    // Determine base color & glow based on battery score
    val (primaryColor, _) = when {
        score >= 85 -> Pair(Color(0xFF00E676), Color(0xFF66FFA6)) // Emerald Mint
        score >= 65 -> Pair(Color(0xFFFFC107), Color(0xFFFFE082)) // Amber Yellow
        else -> Pair(Color(0xFFFF5252), Color(0xFFFF8A80))      // Soft Coral
    }

    // Entrance Choreography Phase
    var entryPhase by remember { mutableStateOf(EntryPhase.HIDDEN) }

    // Autonomous Behavior State Engine
    var behaviorState by remember { mutableStateOf(BehaviorState.CURIOUS_EXPLORE) }
    var speechText by remember { mutableStateOf("") }
    var showSpeechBubble by remember { mutableStateOf(false) }

    // Desk Pose (Flat/Facedown) Sensor Interaction
    val currentPose = sessionModel.poseDetector.currentPose
    val isFlatOnDesk = currentPose == com.example.myapplication.data.DevicePose.DEVICE_FLAT || currentPose == com.example.myapplication.data.DevicePose.DEVICE_FACE_DOWN

    LaunchedEffect(isFlatOnDesk) {
        if (entryPhase == EntryPhase.SWIMMING) {
            if (isFlatOnDesk) {
                behaviorState = BehaviorState.SLEEPY_DOZE
                speechText = "Zzz... 루미 꿀잠 중..."
                showSpeechBubble = true
            } else {
                behaviorState = BehaviorState.HAPPY_PLAYFUL
                speechText = "앗, 일어났군요! ✨"
                showSpeechBubble = true
                delay(3000L)
                showSpeechBubble = false
            }
        }
    }

    // Smooth Animation Coordinates & Drag state
    val animX = remember { Animatable(600f) }
    val animY = remember { Animatable(1200f) }
    var isBeingDragged by remember { mutableStateOf(false) }

    // Initial 30s Progressive Growth (Snowball -> 3D Slime)
    val isPro = sessionModel.entitlementManager.subscriptionState.collectAsState().value.isUnlocked
    val growthAnim = remember { Animatable(if (isPro) 0f else 1f) }

    LaunchedEffect(isPro) {
        if (isPro && growthAnim.value == 0f) {
            com.example.myapplication.data.SnowmanSoundManager.playSendCheerSound(sessionModel.getApplication()) // Slide sound
            delay(100L)
            growthAnim.animateTo(1f, animationSpec = tween(30000, easing = LinearEasing))
            com.example.myapplication.data.SnowmanSoundManager.playSendCheerSound(sessionModel.getApplication<android.app.Application>()) // Chime sound
        }
    }

    // Context & Behavior Cycle
    LaunchedEffect(isListening, stats.fatigueStatus) {
        if (entryPhase == EntryPhase.SWIMMING) {
            if (isListening) {
                behaviorState = BehaviorState.ATTENTIVE_LISTEN
            }
            speechText = sessionModel.tr(
                when (stats.fatigueStatus) {
                    EyeFatigueStatus.OPTIMAL -> "buddy_speech_optimal"
                    EyeFatigueStatus.CAUTION -> "buddy_speech_caution"
                    EyeFatigueStatus.WARNING -> "buddy_speech_warning"
                    else -> "buddy_speech_danger"
                }
            ).take(32)
            showSpeechBubble = true
            delay(5000L)
            showSpeechBubble = false
        }
    }

    // Secondary animations for expressions (jump, tilt, breathing)
    val infiniteTransition = rememberInfiniteTransition(label = "lumi_anim")

    val jumpOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = if (behaviorState == BehaviorState.HAPPY_PLAYFUL) -18f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "jump"
    )

    val tiltAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = if (behaviorState == BehaviorState.GENTLE_NUDGE) 15f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tilt"
    )

    val breathScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (behaviorState == BehaviorState.SLEEPY_DOZE) 1.05f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath"
    )

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopStart
    ) {
        val maxWidthPx = constraints.maxWidth.toFloat()
        val maxHeightPx = constraints.maxHeight.toFloat()

        // Fixed Safe Bottom-Right Wandering & Landing Margins (Never obscuring central card text)
        val minX = (maxWidthPx * 0.55f).coerceAtLeast(100f)
        val maxX = (maxWidthPx - 90f).coerceAtLeast(200f)
        val minY = (maxHeightPx * 0.58f).coerceAtLeast(300f)
        val maxY = (maxHeightPx - 260f).coerceAtLeast(400f)

        // Initial Entry & Fixed Landing at Bottom-Right Margin or Saved Position
        LaunchedEffect(maxWidthPx, maxHeightPx) {
            if (entryPhase == EntryPhase.HIDDEN) {
                entryPhase = EntryPhase.PEEKING
                val savedXRatio = prefs.lumiPositionX
                val savedYRatio = prefs.lumiPositionY

                val targetX = if (savedXRatio in 0.05f..0.95f) (savedXRatio * maxWidthPx).coerceIn(minX, maxX) else maxX - 20f
                val targetY = if (savedYRatio in 0.05f..0.95f) (savedYRatio * maxHeightPx).coerceIn(minY, maxY) else maxY - 30f

                animX.snapTo(maxX + 50f)
                animY.snapTo(maxY)

                // Stage 1: Peek in from Bottom-Right
                animX.animateTo(maxX, animationSpec = tween(1000, easing = FastOutSlowInEasing))

                // Stage 2: Landing in Bottom-Right Margin or Saved Position
                entryPhase = EntryPhase.LANDING
                animX.animateTo(targetX, animationSpec = tween(1200, easing = FastOutSlowInEasing))
                animY.animateTo(targetY, animationSpec = tween(1200, easing = FastOutSlowInEasing))

                // Stage 3: Swimming Mode Active
                entryPhase = EntryPhase.SWIMMING
            }
        }

        // Autonomous Lumi Movement inside Safe Bottom-Right Margin
        LaunchedEffect(isBeingDragged, entryPhase, maxWidthPx, maxHeightPx) {
            while (!isBeingDragged && entryPhase == EntryPhase.SWIMMING && !isFlatOnDesk) {
                if (!isListening) {
                    behaviorState = when (Random.nextInt(4)) {
                        0 -> BehaviorState.CURIOUS_EXPLORE
                        1 -> BehaviorState.HAPPY_PLAYFUL
                        2 -> BehaviorState.GENTLE_NUDGE
                        else -> BehaviorState.SLEEPY_DOZE
                    }
                }

                val nextX = Random.nextFloat() * (maxX - minX) + minX
                val nextY = Random.nextFloat() * (maxY - minY) + minY

                if (!isBeingDragged && entryPhase == EntryPhase.SWIMMING) {
                    animX.animateTo(
                        targetValue = nextX,
                        animationSpec = tween(durationMillis = 3000, easing = FastOutSlowInEasing)
                    )
                }
                if (!isBeingDragged && entryPhase == EntryPhase.SWIMMING) {
                    animY.animateTo(
                        targetValue = nextY,
                        animationSpec = tween(durationMillis = 3000, easing = FastOutSlowInEasing)
                    )
                }

                val stayDuration = when (behaviorState) {
                    BehaviorState.SLEEPY_DOZE -> 8000L
                    BehaviorState.HAPPY_PLAYFUL -> 4000L
                    else -> 6000L
                }
                delay(stayDuration)
            }
        }

        // Smart Alignment Inversion based on dynamic screen center
        val isLeftSide = animX.value < (maxWidthPx / 2f)

        if (entryPhase != EntryPhase.HIDDEN) {
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            animX.value.roundToInt(),
                            (animY.value + jumpOffset).roundToInt()
                        )
                    }
                    .rotate(tiltAngle)
                    .scale(breathScale)
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { isBeingDragged = true },
                            onDragEnd = {
                                isBeingDragged = false
                                if (maxWidthPx > 0f && maxHeightPx > 0f) {
                                    prefs.lumiPositionX = animX.value / maxWidthPx
                                    prefs.lumiPositionY = animY.value / maxHeightPx
                                }
                            },
                            onDragCancel = { isBeingDragged = false }
                        ) { change, dragAmount ->
                            change.consume()
                            scope.launch {
                                animX.snapTo((animX.value + dragAmount.x).coerceIn(30f, maxWidthPx - 80f))
                                animY.snapTo((animY.value + dragAmount.y).coerceIn(120f, maxHeightPx - 200f))
                            }
                        }
                    }
                    .clickable {
                        if (!isBeingDragged) {
                            if (growthAnim.value < 1f) {
                                scope.launch { growthAnim.snapTo(1f) }
                                return@clickable
                            }
                            if (behaviorState == BehaviorState.SLEEPY_DOZE) {
                                behaviorState = BehaviorState.HAPPY_PLAYFUL
                            }
                            onOpenChat()
                        }
                    }
            ) {
                Column(
                    horizontalAlignment = if (isLeftSide) Alignment.Start else Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Speech Bubble with Max Width (100.dp ~ 210.dp), 2-line limit & Smart Alignment
                    AnimatedVisibility(
                        visible = showSpeechBubble,
                        enter = fadeIn(animationSpec = tween(400)),
                        exit = fadeOut(animationSpec = tween(400))
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(14.dp),
                            shadowElevation = 6.dp,
                            border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.5f)),
                            modifier = Modifier.widthIn(min = 100.dp, max = 210.dp)
                        ) {
                            Text(
                                text = speechText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    // Lumi Unified Canvas Figure (60dp - Pure 3D Slime with Soft Ambient Glow)
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .shadow(0.dp, CircleShape)
                            .clip(CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        LumiAvatarCanvas(
                            lumiState = when {
                                behaviorState == BehaviorState.SLEEPY_DOZE -> LumiState.SLEEPING
                                score <= 30 -> LumiState.GRUMPY
                                isBeingDragged -> LumiState.DRAGGING
                                else -> LumiState.HAPPY_POP
                            },
                            batteryScore = score,
                            growthProgress = growthAnim.value,
                            isWearingGlasses = (score <= 30),
                            onClick = {
                                if (growthAnim.value < 1f) {
                                    scope.launch { growthAnim.snapTo(1f) }
                                } else {
                                    onOpenChat()
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}
