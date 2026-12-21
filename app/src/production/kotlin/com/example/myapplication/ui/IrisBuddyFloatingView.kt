package com.example.myapplication.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.session.GuidedSessionViewModel
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

object LumiDockState {
    val resetNonce = MutableStateFlow(0)
    fun requestReset() {
        resetNonce.value += 1
    }
}

/**
 * Living Floating AI Eye Coach Dock "Lumi" (루미) v3.0 — Glowing Firefly Dust Orb Edition
 * - Permanently rendered as the glowing firefly dust orb (independent of profile avatar changes).
 * - Full dragging, touch gestures, smooth vertical floating animation, and speech bubble auto-flips.
 */
@Composable
fun IrisBuddyFloatingView(
    sessionModel: GuidedSessionViewModel,
    onOpenChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val density = LocalDensity.current
    val prefs = remember { com.example.myapplication.data.PreferencesManager(context) }
    val scope = rememberCoroutineScope()
    val stats = sessionModel.eyeBatteryStats
    val score = stats.eyeHealthScore

    val primaryColor = when {
        score < 0 -> Color(0xFF38BDF8)
        score >= 85 -> Color(0xFF10B981)
        score >= 65 -> Color(0xFFF59E0B)
        else -> Color(0xFFFB7185)
    }

    var isSleeping by remember { mutableStateOf(false) }
    var isBeingDragged by remember { mutableStateOf(false) }
    var showSpeechBubble by remember { mutableStateOf(true) }

    val currentPose = sessionModel.poseDetector.currentPose
    val isFlatOnDesk = currentPose == com.example.myapplication.data.DevicePose.DEVICE_FLAT ||
        currentPose == com.example.myapplication.data.DevicePose.DEVICE_FACE_DOWN

    LaunchedEffect(isFlatOnDesk, stats.fatigueStatus, score) {
        isSleeping = isFlatOnDesk
        showSpeechBubble = true
        delay(if (isFlatOnDesk) 3200L else 4800L)
        showSpeechBubble = false
    }

    val dockAlpha by animateFloatAsState(
        targetValue = if (isSleeping && !isBeingDragged) 0.50f else 1.0f,
        animationSpec = tween(durationMillis = 500),
        label = "lumi_sleep_alpha"
    )

    val contextualSpeech = when {
        isFlatOnDesk -> sessionModel.tr("buddy_speech_sleeping")
        score in 0..44 -> sessionModel.tr("lumi_dock_low_battery_fmt").format(score)
        score in 45..64 -> sessionModel.tr("lumi_dock_warn_battery_fmt").format(score)
        score >= 65 -> sessionModel.tr("lumi_dock_good_battery_fmt").format(score)
        else -> sessionModel.tr("lumi_dock_ready")
    }

    val infiniteTransition = rememberInfiniteTransition(label = "lumi_dock_anim")
    val floatOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = if (isSleeping) -2f else -5.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isSleeping) 2800 else 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "floatOffset"
    )

    val animX = remember { Animatable(0f) }
    val animY = remember { Animatable(0f) }
    var initialized by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopStart
    ) {
        val maxWidthPx = constraints.maxWidth.toFloat()
        val maxHeightPx = constraints.maxHeight.toFloat()
        val lumiSizeDp = if (maxWidth < 360.dp) 58.dp else 66.dp
        val lumiSizePx = with(density) { lumiSizeDp.toPx() }
        val badgeHeightPx = with(density) { 20.dp.toPx() }
        val marginEndPx = with(density) { 14.dp.toPx() }
        val marginBottomPx = with(density) { 18.dp.toPx() }
        val bubbleMaxWidthDp = if (maxWidth < 360.dp) 172.dp else 198.dp
        val bubbleGapPx = with(density) { 4.dp.toPx() }

        val defaultX = (maxWidthPx - lumiSizePx - marginEndPx).coerceAtLeast(16f)
        val defaultY = (maxHeightPx - lumiSizePx - badgeHeightPx - marginBottomPx).coerceAtLeast(100f)
        val minTopSafePx = with(density) { 64.dp.toPx() }.coerceAtMost(defaultY)
        val resetNonce by LumiDockState.resetNonce.collectAsState()

        LaunchedEffect(maxWidthPx, maxHeightPx, resetNonce) {
            if (maxWidthPx > 0f && maxHeightPx > 0f) {
                val savedX = prefs.lumiPositionX
                val savedY = prefs.lumiPositionY
                val startX = if (savedX >= 0f) savedX * maxWidthPx else defaultX
                val startY = if (savedY >= 0f) savedY * maxHeightPx else defaultY
                animX.snapTo(startX.coerceIn(16f, defaultX))
                animY.snapTo(startY.coerceIn(minTopSafePx, defaultY))
                initialized = true
            }
        }

        if (initialized) {
            val currentX = animX.value
            val isLeftSide = currentX < maxWidthPx * 0.45f
            val bubbleOffsetY = (animY.value + floatOffset - 12f).coerceAtMost(maxHeightPx - 110f)

            // 1. Speech Bubble Anchored Perfectly to Lumi's Left/Right Edge
            if (isLeftSide) {
                val bubbleOffsetX = currentX + lumiSizePx + bubbleGapPx
                AnimatedVisibility(
                    visible = showSpeechBubble && !isBeingDragged,
                    enter = fadeIn(tween(300)) + scaleIn(tween(300), transformOrigin = TransformOrigin(0f, 0.5f)),
                    exit = fadeOut(tween(250)) + scaleOut(tween(250)),
                    modifier = Modifier
                        .offset { IntOffset(bubbleOffsetX.roundToInt(), bubbleOffsetY.roundToInt()) }
                        .widthIn(max = bubbleMaxWidthDp)
                ) {
                    LumiAnchoredSpeechBubble(
                        text = contextualSpeech,
                        accentColor = primaryColor,
                        tailPointsLeft = true,
                        onClick = onOpenChat
                    )
                }
            } else {
                val rightBoundaryPx = (currentX - bubbleGapPx).coerceAtLeast(12f)
                Box(
                    modifier = Modifier
                        .offset { IntOffset(0, bubbleOffsetY.roundToInt()) }
                        .width(with(density) { rightBoundaryPx.toDp() }),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    AnimatedVisibility(
                        visible = showSpeechBubble && !isBeingDragged,
                        enter = fadeIn(tween(300)) + scaleIn(tween(300), transformOrigin = TransformOrigin(1f, 0.5f)),
                        exit = fadeOut(tween(250)) + scaleOut(tween(250)),
                        modifier = Modifier.widthIn(max = bubbleMaxWidthDp)
                    ) {
                        LumiAnchoredSpeechBubble(
                            text = contextualSpeech,
                            accentColor = primaryColor,
                            tailPointsLeft = false,
                            onClick = onOpenChat
                        )
                    }
                }
            }

            // 2. Glowing Firefly Dust Floating Orb
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .offset {
                        IntOffset(
                            animX.value.roundToInt().coerceIn(12, defaultX.roundToInt().coerceAtLeast(12)),
                            (animY.value + floatOffset).roundToInt().coerceIn(48, defaultY.roundToInt().coerceAtLeast(48))
                        )
                    }
                    .graphicsLayer { alpha = dockAlpha }
                    .pointerInput(defaultX, defaultY) {
                        detectDragGestures(
                            onDragStart = {
                                isBeingDragged = true
                                showSpeechBubble = false
                            },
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
                                animX.snapTo((animX.value + dragAmount.x).coerceIn(16f, defaultX))
                                animY.snapTo((animY.value + dragAmount.y).coerceIn(minTopSafePx, defaultY))
                            }
                        }
                    }
                    .clickable {
                        if (!isBeingDragged) {
                            onOpenChat()
                        }
                    }
            ) {
                Box(
                    modifier = Modifier
                        .size(lumiSizeDp)
                        .clip(CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    LumiDustFloatingOrbCanvas(modifier = Modifier.fillMaxSize())
                }
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.55f)),
                    shadowElevation = 2.dp
                ) {
                    Text(
                        text = sessionModel.tr("lumi_dock_badge"),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun LumiDustFloatingOrbCanvas(
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "floating_dust_orb")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(
                        Color(0xFF6EE7B7).copy(alpha = 0.85f),
                        Color(0xFF38BDF8).copy(alpha = 0.45f),
                        Color.Transparent
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize(0.65f * pulse)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(Color.White, Color(0xFFA7F3D0))
                    )
                )
        )
    }
}

/**
 * Tail-Anchored Speech Bubble pointing directly toward Lumi's cheek.
 */
@Composable
private fun LumiAnchoredSpeechBubble(
    text: String,
    accentColor: Color,
    tailPointsLeft: Boolean,
    onClick: () -> Unit
) {
    val bubbleBg = MaterialTheme.colorScheme.surface
    val borderCol = accentColor.copy(alpha = 0.55f)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.clickable { onClick() }
    ) {
        if (tailPointsLeft) {
            BubblePointerTail(pointsLeft = true, fillColor = bubbleBg, borderColor = borderCol)
        }
        Surface(
            color = bubbleBg,
            shape = RoundedCornerShape(16.dp),
            shadowElevation = 5.dp,
            border = BorderStroke(1.1.dp, borderCol),
            modifier = Modifier.widthIn(min = 84.dp, max = 186.dp)
        ) {
            Text(
                text = text,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 15.sp,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
        if (!tailPointsLeft) {
            BubblePointerTail(pointsLeft = false, fillColor = bubbleBg, borderColor = borderCol)
        }
    }
}

@Composable
private fun BubblePointerTail(
    pointsLeft: Boolean,
    fillColor: Color,
    borderColor: Color
) {
    Canvas(modifier = Modifier.size(width = 7.dp, height = 12.dp)) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            if (pointsLeft) {
                moveTo(w + 1f, 0f)
                lineTo(0f, h * 0.5f)
                lineTo(w + 1f, h)
                close()
            } else {
                moveTo(-1f, 0f)
                lineTo(w, h * 0.5f)
                lineTo(-1f, h)
                close()
            }
        }
        drawPath(path, fillColor)
        val edge = Path().apply {
            if (pointsLeft) {
                moveTo(w, 0f); lineTo(0f, h * 0.5f); lineTo(w, h)
            } else {
                moveTo(0f, 0f); lineTo(w, h * 0.5f); lineTo(0f, h)
            }
        }
        drawPath(edge, borderColor, style = Stroke(width = 1.1.dp.toPx()))
    }
}
