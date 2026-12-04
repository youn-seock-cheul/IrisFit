package com.example.myapplication.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
    ATTENTIVE_LISTEN
}

enum class EntryPhase {
    HIDDEN,
    PEEKING,
    LANDING,
    SWIMMING
}

@Composable
fun IrisBuddyFloatingView(
    sessionModel: GuidedSessionViewModel,
    onOpenChat: () -> Unit,
    modifier: Modifier = Modifier,
    isListening: Boolean = false
) {
    val scope = rememberCoroutineScope()
    val stats = sessionModel.eyeBatteryStats
    val score = stats.eyeHealthScore
    val isDark = isSystemInDarkTheme()

    // Determine base color & glow based on battery score
    val (primaryColor, glowColor) = when {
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

    // Smooth Animation Coordinates & Drag state
    val animX = remember { Animatable(-100f) }
    val animY = remember { Animatable(-100f) }
    var isBeingDragged by remember { mutableStateOf(false) }

    // 1. Initial 3.5s Delay & 4-Direction Random Edge Entry
    LaunchedEffect(Unit) {
        delay(3500L) // 3.5s Initial Delay
        entryPhase = EntryPhase.PEEKING
        animX.snapTo(100f)
        animY.snapTo(-70f)

        // Stage 1: Peek (1.2s)
        animX.animateTo(100f, animationSpec = tween(1200, easing = FastOutSlowInEasing))
        animY.animateTo(150f, animationSpec = tween(1200, easing = FastOutSlowInEasing))

        // Stage 2: Land into Safe Zone (2.5s)
        entryPhase = EntryPhase.LANDING
        animX.animateTo(200f, animationSpec = tween(2500, easing = FastOutSlowInEasing))
        animY.animateTo(350f, animationSpec = tween(2500, easing = FastOutSlowInEasing))

        // Stage 3: Full Autonomous Swimming & Speech Bubble (Max 32 chars)
        entryPhase = EntryPhase.SWIMMING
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
    val infiniteTransition = rememberInfiniteTransition(label = "puppy_anim")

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

    if (entryPhase == EntryPhase.HIDDEN) {
        return
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopStart
    ) {
        val maxWidthPx = constraints.maxWidth.toFloat()
        val maxHeightPx = constraints.maxHeight.toFloat()

        // Full screen safe wandering bounds (leaving status bar & bottom nav bar safe)
        val minX = 30f
        val maxX = (maxWidthPx - 90f).coerceAtLeast(100f)
        val minY = 120f
        val maxY = (maxHeightPx - 250f).coerceAtLeast(300f)

        // Autonomous Puppy Movement & State Machine inside BoxWithConstraints scope
        LaunchedEffect(isBeingDragged, entryPhase, maxWidthPx, maxHeightPx) {
            while (!isBeingDragged && entryPhase == EntryPhase.SWIMMING) {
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
                        animationSpec = tween(durationMillis = 2400, easing = FastOutSlowInEasing)
                    )
                }
                if (!isBeingDragged && entryPhase == EntryPhase.SWIMMING) {
                    animY.animateTo(
                        targetValue = nextY,
                        animationSpec = tween(durationMillis = 2400, easing = FastOutSlowInEasing)
                    )
                }

                val stayDuration = when (behaviorState) {
                    BehaviorState.SLEEPY_DOZE -> 8000L
                    BehaviorState.HAPPY_PLAYFUL -> 3000L
                    else -> 5000L
                }
                delay(stayDuration)
            }
        }

        // Smart Alignment Inversion based on dynamic screen center
        val isLeftSide = animX.value < (maxWidthPx / 2f)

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
                        onDragEnd = { isBeingDragged = false },
                        onDragCancel = { isBeingDragged = false }
                    ) { change, dragAmount ->
                        change.consume()
                        scope.launch {
                            animX.snapTo((animX.value + dragAmount.x).coerceIn(minX, maxX))
                            animY.snapTo((animY.value + dragAmount.y).coerceIn(minY, maxY))
                        }
                    }
                }
                .clickable {
                    if (!isBeingDragged) {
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

                // 3D Clay Art Toy Puppy Canvas Figure (52dp)
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .shadow(10.dp, CircleShape)
                        .clip(CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    IrisBuddyPuppyCanvas(
                        behaviorState = behaviorState,
                        primaryColor = primaryColor,
                        glowColor = glowColor,
                        isDark = isDark,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
fun IrisBuddyPuppyCanvas(
    behaviorState: BehaviorState,
    primaryColor: Color,
    glowColor: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val centerX = width / 2f
        val centerY = height / 2f

        // 1. Puppy Ears
        val leftEarPath = Path().apply {
            moveTo(centerX - 12f, centerY - 8f)
            cubicTo(centerX - 26f, centerY - 14f, centerX - 30f, centerY + 12f, centerX - 18f, centerY + 16f)
            close()
        }
        drawPath(leftEarPath, brush = Brush.linearGradient(listOf(glowColor, primaryColor)))

        val rightEarPath = Path().apply {
            moveTo(centerX + 12f, centerY - 8f)
            cubicTo(centerX + 26f, centerY - 14f, centerX + 30f, centerY + 12f, centerX + 18f, centerY + 16f)
            close()
        }
        drawPath(rightEarPath, brush = Brush.linearGradient(listOf(glowColor, primaryColor)))

        // 2. Head / Body Sphere (Adaptive shadow color for Light vs Dark mode)
        val shadowColor = if (isDark) Color(0xFF151A21) else primaryColor.copy(alpha = 0.35f)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(glowColor, primaryColor, shadowColor),
                center = Offset(centerX - 5f, centerY - 5f),
                radius = width * 0.46f
            ),
            radius = width * 0.42f,
            center = Offset(centerX, centerY)
        )

        // 3. Cheeks / Blush
        drawCircle(color = Color(0xFFFFCCBC).copy(alpha = 0.28f), radius = 6f, center = Offset(centerX - 12f, centerY + 4f))
        drawCircle(color = Color(0xFFFFCCBC).copy(alpha = 0.28f), radius = 6.5f, center = Offset(centerX + 12f, centerY + 4f))

        // 4. Eyes
        val eyeColor = Color(0xFF1E1E1E)
        when (behaviorState) {
            BehaviorState.SLEEPY_DOZE -> {
                drawArc(color = eyeColor, startAngle = 0f, sweepAngle = 180f, useCenter = false, topLeft = Offset(centerX - 13f, centerY - 3f), size = Size(8f, 5f), style = Stroke(width = 2f, cap = StrokeCap.Round))
                drawArc(color = eyeColor, startAngle = 0f, sweepAngle = 180f, useCenter = false, topLeft = Offset(centerX + 5f, centerY - 3f), size = Size(8f, 5f), style = Stroke(width = 2f, cap = StrokeCap.Round))
            }
            BehaviorState.HAPPY_PLAYFUL -> {
                drawArc(color = eyeColor, startAngle = 180f, sweepAngle = 180f, useCenter = false, topLeft = Offset(centerX - 14f, centerY - 5f), size = Size(8f, 6f), style = Stroke(width = 2.2f, cap = StrokeCap.Round))
                drawArc(color = eyeColor, startAngle = 180f, sweepAngle = 180f, useCenter = false, topLeft = Offset(centerX + 6f, centerY - 5f), size = Size(8f, 6f), style = Stroke(width = 2.2f, cap = StrokeCap.Round))
            }
            else -> {
                drawOval(color = eyeColor, topLeft = Offset(centerX - 14f, centerY - 6f), size = Size(7f, 9f))
                drawCircle(color = Color.White, radius = 2f, center = Offset(centerX - 12f, centerY - 4f))
                drawCircle(color = Color.White.copy(alpha = 0.85f), radius = 0.9f, center = Offset(centerX - 9.8f, centerY - 1.2f))

                drawOval(color = eyeColor, topLeft = Offset(centerX + 7f, centerY - 6f), size = Size(7f, 9f))
                drawCircle(color = Color.White, radius = 2f, center = Offset(centerX + 9f, centerY - 4f))
                drawCircle(color = Color.White.copy(alpha = 0.85f), radius = 0.9f, center = Offset(centerX + 11.2f, centerY - 1.2f))
            }
        }

        // 5. Nose
        drawCircle(color = Color(0xFF1E1E1E), radius = 3.5f, center = Offset(centerX, centerY + 3f))
        drawCircle(color = Color.White.copy(alpha = 0.9f), radius = 1f, center = Offset(centerX - 1f, centerY + 2f))

        // 6. Tongue
        if (behaviorState == BehaviorState.HAPPY_PLAYFUL) {
            val tonguePath = Path().apply {
                moveTo(centerX - 3f, centerY + 7f)
                quadraticTo(centerX, centerY + 13f, centerX + 3f, centerY + 7f)
                close()
            }
            drawPath(tonguePath, color = Color(0xFFFF8A80))
        }

        // 7. Mouth Curve
        if (behaviorState != BehaviorState.HAPPY_PLAYFUL && behaviorState != BehaviorState.SLEEPY_DOZE) {
            val mouthPath = Path().apply {
                moveTo(centerX - 4f, centerY + 7f)
                quadraticTo(centerX, centerY + 10f, centerX + 4f, centerY + 7f)
            }
            drawPath(mouthPath, color = Color(0xFF1E1E1E), style = Stroke(width = 1.6f, cap = StrokeCap.Round))
        }
    }
}
