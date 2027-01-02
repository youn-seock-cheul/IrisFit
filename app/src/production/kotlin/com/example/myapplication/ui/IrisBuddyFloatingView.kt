package com.example.myapplication.ui

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.R
import com.example.myapplication.data.DevicePose
import com.example.myapplication.data.PreferencesManager
import com.example.myapplication.session.EyeFatigueStatus
import com.example.myapplication.session.GuidedSessionViewModel
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

object LumiDockState {
    val resetNonce = MutableStateFlow(0)
    fun requestReset() {
        resetNonce.value += 1
    }
}

private enum class LumiPresencePhase {
    AWAKE,
    SURPRISED,
    CLOSING_EYES,
    RESTING_ORB
}

/**
 * Living Floating AI Eye Coach "Lumi" (루미) v5 — Opaque Pastel Companion Button
 * - An always-opaque pastel Lumi avatar (white ring + soft shadow) floats on screen so it stays
 *   crisp and legible over any underlying card (zero text bleed-through).
 * - Presence cues stay alive: it gently floats, wakes with a startled wiggle/bounce on app launch,
 *   desk-to-hand pickup, or phone shake, and shows a contextual speech bubble.
 */
@Composable
fun IrisBuddyFloatingView(
    sessionModel: GuidedSessionViewModel,
    onOpenChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val prefs = remember { PreferencesManager(context) }
    val scope = rememberCoroutineScope()
    val stats = sessionModel.eyeBatteryStats
    val score = stats.eyeHealthScore

    // Dynamic status-driven palette (syncs with Eye Health Battery status)
    val targetPrimaryColor = when (stats.fatigueStatus) {
        EyeFatigueStatus.OPTIMAL -> Color(0xFF10B981)
        EyeFatigueStatus.CAUTION -> Color(0xFFF59E0B)
        EyeFatigueStatus.WARNING -> Color(0xFFF97316)
        EyeFatigueStatus.DANGER -> Color(0xFFEF4444)
        EyeFatigueStatus.UNMEASURED -> Color(0xFF38BDF8)
    }
    val primaryColor by animateColorAsState(targetPrimaryColor, tween(550), label = "lumi_primary")

    var presencePhase by remember { mutableStateOf(LumiPresencePhase.AWAKE) }
    var wakeTrigger by remember { mutableIntStateOf(1) } // 1 = wake immediately on app open
    var wakeStartled by remember { mutableStateOf(false) }
    var isBeingDragged by remember { mutableStateOf(false) }
    var showSpeechBubble by remember { mutableStateOf(true) }

    val currentPose = sessionModel.poseDetector.currentPose
    val isFlatOnDesk = currentPose == DevicePose.DEVICE_FLAT || currentPose == DevicePose.DEVICE_FACE_DOWN
    var wasFlatOnDesk by remember { mutableStateOf(isFlatOnDesk) }

    // Trigger 2: Desk-to-Hand Pickup -> gently wake up!
    LaunchedEffect(isFlatOnDesk) {
        if (wasFlatOnDesk && !isFlatOnDesk) {
            wakeStartled = false
            wakeTrigger += 1
        }
        wasFlatOnDesk = isFlatOnDesk
    }

    // Trigger 3: Shake Surprise -> low-power accelerometer listener while foregrounded
    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        var lastSpikeMs = 0L
        var lastWakeMs = 0L

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val ax = event.values[0]
                val ay = event.values[1]
                val az = event.values[2]
                val totalAccel = sqrt(ax * ax + ay * ay + az * az)
                val linearDelta = abs(totalAccel - SensorManager.GRAVITY_EARTH)
                val now = System.currentTimeMillis()
                if (linearDelta > 11.5f) {
                    if (now - lastSpikeMs in 60L..450L && now - lastWakeMs > 1400L) {
                        lastWakeMs = now
                        wakeStartled = true
                        wakeTrigger += 1
                    }
                    lastSpikeMs = now
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        if (accelerometer != null) {
            sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose {
            sensorManager?.unregisterListener(listener)
        }
    }

    // Presence lifecycle state machine: (SURPRISED ->) AWAKE -> CLOSING_EYES -> HIDDEN
    LaunchedEffect(wakeTrigger, isBeingDragged) {
        if (isBeingDragged) {
            presencePhase = LumiPresencePhase.AWAKE
            showSpeechBubble = false
            return@LaunchedEffect
        }
        if (wakeStartled) {
            presencePhase = LumiPresencePhase.SURPRISED
            showSpeechBubble = true
            delay(1200L)
            wakeStartled = false
            presencePhase = LumiPresencePhase.AWAKE
            delay(3400L)
        } else {
            presencePhase = LumiPresencePhase.AWAKE
            showSpeechBubble = true
            delay(4400L)
        }
        showSpeechBubble = false
        presencePhase = LumiPresencePhase.CLOSING_EYES
        delay(950L)
        presencePhase = LumiPresencePhase.RESTING_ORB
    }

    // Resting stays fully opaque (no translucency, so underlying text never bleeds through);
    // the button only relaxes slightly in size.
    val dockScale by animateFloatAsState(
        targetValue = when (presencePhase) {
            LumiPresencePhase.SURPRISED -> 1.16f
            LumiPresencePhase.RESTING_ORB -> if (isBeingDragged) 1f else 0.96f
            else -> 1f
        },
        animationSpec = if (presencePhase == LumiPresencePhase.SURPRISED) {
            spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium)
        } else {
            tween(durationMillis = if (presencePhase == LumiPresencePhase.RESTING_ORB) 750 else 420, easing = FastOutSlowInEasing)
        },
        label = "lumi_presence_scale"
    )

    val contextualSpeech = when {
        presencePhase == LumiPresencePhase.SURPRISED -> sessionModel.tr("lumi_dock_ready")
        score in 0..44 -> sessionModel.tr("lumi_dock_low_battery_fmt").format(score)
        score in 45..64 -> sessionModel.tr("lumi_dock_warn_battery_fmt").format(score)
        score >= 65 -> sessionModel.tr("lumi_dock_good_battery_fmt").format(score)
        else -> sessionModel.tr("lumi_dock_ready")
    }

    val infiniteTransition = rememberInfiniteTransition(label = "lumi_dock_anim")
    val floatOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = -6f,
        animationSpec = infiniteRepeatable(
            animation = tween(1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "floatOffset"
    )
    val startledWiggle by infiniteTransition.animateFloat(
        initialValue = -10f,
        targetValue = 10f,
        animationSpec = infiniteRepeatable(
            animation = tween(90, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "startledWiggle"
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
        val lumiSizeDp = if (maxWidth < 360.dp) 60.dp else 68.dp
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
                if (resetNonce > 0) {
                    wakeStartled = false
                    wakeTrigger += 1
                }
            }
        }

        // Orb stays always visible & tappable; only its eyes fade away when resting
        if (initialized) {
            val currentX = animX.value
            val isLeftSide = currentX < maxWidthPx * 0.45f
            val bubbleOffsetY = (animY.value + floatOffset - 12f).coerceAtMost(maxHeightPx - 110f)
            val isBubbleVisible = showSpeechBubble &&
                !isBeingDragged &&
                (presencePhase == LumiPresencePhase.AWAKE || presencePhase == LumiPresencePhase.SURPRISED)

            // 1. Speech Bubble Anchored to Lumi's Left/Right Edge
            if (isLeftSide) {
                val bubbleOffsetX = currentX + lumiSizePx + bubbleGapPx
                AnimatedVisibility(
                    visible = isBubbleVisible,
                    enter = fadeIn(tween(280)) + scaleIn(tween(280), transformOrigin = TransformOrigin(0f, 0.5f)),
                    exit = fadeOut(tween(220)) + scaleOut(tween(220)),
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
                        visible = isBubbleVisible,
                        enter = fadeIn(tween(280)) + scaleIn(tween(280), transformOrigin = TransformOrigin(1f, 0.5f)),
                        exit = fadeOut(tween(220)) + scaleOut(tween(220)),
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

            // 2. Opaque Pastel Lumi Avatar Button (crisp white ring + soft shadow, never translucent)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .offset {
                        IntOffset(
                            animX.value.roundToInt().coerceIn(12, defaultX.roundToInt().coerceAtLeast(12)),
                            (animY.value + floatOffset).roundToInt().coerceIn(48, defaultY.roundToInt().coerceAtLeast(48))
                        )
                    }
                    .graphicsLayer {
                        alpha = 1f
                        scaleX = dockScale
                        scaleY = dockScale
                        rotationZ = if (presencePhase == LumiPresencePhase.SURPRISED) startledWiggle else 0f
                    }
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
                    modifier = Modifier.size(lumiSizeDp)
                ) {
                    // Solid white Surface backing + shadow = guaranteed opaque circle over any card
                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        shadowElevation = 8.dp,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.lumi_origin_profile_3d),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .border(2.dp, Color.White, CircleShape)
                        )
                    }
                    // Small status dot keeps the eye-battery status cue without any translucency
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 2.dp, end = 2.dp)
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .padding(2.5.dp)
                            .clip(CircleShape)
                            .background(primaryColor)
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.45f)),
                    shadowElevation = 3.dp
                ) {
                    Text(
                        text = sessionModel.tr("lumi_dock_badge"),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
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
