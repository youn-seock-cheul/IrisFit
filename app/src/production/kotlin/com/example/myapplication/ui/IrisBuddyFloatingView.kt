package com.example.myapplication.ui

import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.data.DevicePose
import com.example.myapplication.data.GlobalCheerManager
import com.example.myapplication.data.PreferencesManager
import com.example.myapplication.session.EyeFatigueStatus
import com.example.myapplication.session.GuidedSessionViewModel
import java.net.URLEncoder
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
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
 * Living Floating AI Eye Coach "Lumi" (루미) v4.1 — Soot-Sprite / Firefly Dust Companion
 * - The glowing status-colored dust orb stays gently floating on screen so you can tap to chat anytime.
 * - Its expressive eyes appear on app launch, desk-to-hand pickup, or phone shake (startled!),
 *   then slowly close and fade out into a calm luminous dust orb.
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
    val targetGlowColor = when (stats.fatigueStatus) {
        EyeFatigueStatus.OPTIMAL -> Color(0xFF7CEBC8)
        EyeFatigueStatus.CAUTION -> Color(0xFFFDE68A)
        EyeFatigueStatus.WARNING -> Color(0xFFFDBA74)
        EyeFatigueStatus.DANGER -> Color(0xFFFDA4AF)
        EyeFatigueStatus.UNMEASURED -> Color(0xFFBAE6FD)
    }
    val targetHighlightColor = when (stats.fatigueStatus) {
        EyeFatigueStatus.OPTIMAL -> Color(0xFFECFDF5)
        EyeFatigueStatus.CAUTION -> Color(0xFFFFFBEB)
        EyeFatigueStatus.WARNING -> Color(0xFFFFF7ED)
        EyeFatigueStatus.DANGER -> Color(0xFFFFF1F2)
        EyeFatigueStatus.UNMEASURED -> Color(0xFFF0F9FF)
    }

    val primaryColor by animateColorAsState(targetPrimaryColor, tween(550), label = "lumi_primary")
    val glowColor by animateColorAsState(targetGlowColor, tween(550), label = "lumi_glow")
    val highlightColor by animateColorAsState(targetHighlightColor, tween(550), label = "lumi_highlight")

    var presencePhase by remember { mutableStateOf(LumiPresencePhase.AWAKE) }
    var wakeTrigger by remember { mutableIntStateOf(1) } // 1 = wake immediately on app open
    var wakeStartled by remember { mutableStateOf(false) }
    var isBeingDragged by remember { mutableStateOf(false) }
    var showSpeechBubble by remember { mutableStateOf(true) }
    var naturalBlinkClosed by remember { mutableStateOf(false) }
    // Floating Lumi quick cheer menu: tap the orb to open/close it next to Lumi.
    var showQuickMenu by remember { mutableStateOf(false) }
    // Measured menu height (px) so the card can be anchored above/below the orb; starts with a close estimate.
    var quickMenuHeightPx by remember { mutableIntStateOf(with(density) { 236.dp.roundToPx() }) }

    BackHandler(enabled = showQuickMenu) { showQuickMenu = false }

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
    // While being dragged or while the quick menu is open, Lumi just stays awake with no speech bubble.
    LaunchedEffect(wakeTrigger, isBeingDragged, showQuickMenu) {
        if (isBeingDragged) {
            presencePhase = LumiPresencePhase.AWAKE
            showSpeechBubble = false
            return@LaunchedEffect
        }
        if (showQuickMenu) {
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

    // Gentle natural blink while AWAKE
    LaunchedEffect(presencePhase) {
        naturalBlinkClosed = false
        while (presencePhase == LumiPresencePhase.AWAKE) {
            delay(2300L)
            naturalBlinkClosed = true
            delay(140L)
            naturalBlinkClosed = false
        }
    }

    val targetEyeOpenness = when {
        presencePhase == LumiPresencePhase.SURPRISED -> 1.28f
        presencePhase == LumiPresencePhase.CLOSING_EYES -> 0f
        presencePhase == LumiPresencePhase.RESTING_ORB -> 0f
        naturalBlinkClosed -> 0.06f
        else -> 1f
    }
    val eyeOpenness by animateFloatAsState(
        targetValue = targetEyeOpenness,
        animationSpec = when (presencePhase) {
            LumiPresencePhase.SURPRISED -> spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
            LumiPresencePhase.CLOSING_EYES -> tween(durationMillis = 850, easing = FastOutSlowInEasing)
            else -> tween(durationMillis = 150, easing = FastOutSlowInEasing)
        },
        label = "lumi_eye_openness"
    )

    // Only the EYES fade completely out in RESTING_ORB; the glowing orb stays tappable with gentle translucency!
    val eyesAlpha by animateFloatAsState(
        targetValue = if (presencePhase == LumiPresencePhase.RESTING_ORB && !isBeingDragged) 0f else 1f,
        animationSpec = tween(durationMillis = if (presencePhase == LumiPresencePhase.RESTING_ORB) 700 else 280),
        label = "lumi_eyes_alpha"
    )
    val dockAlpha by animateFloatAsState(
        targetValue = if (presencePhase == LumiPresencePhase.RESTING_ORB && !isBeingDragged) 0.52f else 1f,
        animationSpec = tween(durationMillis = if (presencePhase == LumiPresencePhase.RESTING_ORB) 750 else 280),
        label = "lumi_orb_rest_alpha"
    )
    val dockScale by animateFloatAsState(
        targetValue = if (presencePhase == LumiPresencePhase.SURPRISED) 1.18f else 1f,
        animationSpec = if (presencePhase == LumiPresencePhase.SURPRISED) {
            spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium)
        } else {
            tween(durationMillis = 420, easing = FastOutSlowInEasing)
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

    // Share sheet launcher for the two quick cheer actions (same ACTION_SEND pattern as CheerTab.shareCrossPhoneCheer)
    fun shareLumiText(subject: String, body: String, chooserTitle: String) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        runCatching {
            context.startActivity(Intent.createChooser(shareIntent, chooserTitle))
        }.onFailure {
            Toast.makeText(context, sessionModel.tr("share_no_app_toast"), Toast.LENGTH_SHORT).show()
        }
    }

    // 1) 눈송이 카드 공유: cross-phone cheer card with my handle/tag (if set) + "오늘 눈 좀 쉬어!" + store link.
    //    Works even when the friend has not installed IrisFit yet (store link is appended).
    fun shareLumiSnowflakeCard() {
        val liveNick = GlobalCheerManager.myNicknameState.value
        val myNick = liveNick.ifBlank { prefs.userNickname.ifBlank { sessionModel.tr("cheer_default_user") } }
        val myHandle = GlobalCheerManager.getMyHandle(context)
        val cardMsg = sessionModel.tr("lumi_quick_snowflake_msg")
        val deepLink = "irisfit://cheer?from=${URLEncoder.encode(myNick, "UTF-8")}&msg=${URLEncoder.encode(cardMsg, "UTF-8")}"
        val body = buildLumiSnowflakeCardBody(
            shareBodyTemplate = sessionModel.tr("cheer_share_body_fmt"),
            myNick = myNick,
            snowflakeMessage = cardMsg,
            deepLink = deepLink,
            handleLine = myHandle.takeIf { it.isNotBlank() }?.let {
                sessionModel.tr("lumi_quick_card_handle_fmt").format(it)
            },
            downloadLabel = sessionModel.tr("share_download")
        )
        // Same bounded link-share growth as CheerTab's link share (2/day cap + 10s cooldown handled inside).
        if (GlobalCheerManager.getRemainingCooldownSeconds(context) <= 0L) {
            GlobalCheerManager.advanceSnowmanOnLinkShare(context)
        }
        showQuickMenu = false
        shareLumiText(
            subject = sessionModel.tr("cheer_share_subject"),
            body = body,
            chooserTitle = sessionModel.tr("cheer_share_chooser")
        )
    }

    // 2) 1탭 응원 요청: share my current eye battery % + status and ask for a cheer.
    fun shareLumiCheerRequest() {
        val requestMsg = if (stats.fatigueStatus == EyeFatigueStatus.UNMEASURED || score < 0) {
            sessionModel.tr("lumi_quick_cheer_request_msg_unmeasured")
        } else {
            sessionModel.tr("lumi_quick_cheer_request_msg_fmt").format(score, sessionModel.tr(stats.fatigueStatus.labelKey))
        }
        val myHandle = GlobalCheerManager.getMyHandle(context)
        val body = buildLumiCheerRequestBody(
            requestMessage = requestMsg,
            howToLine = myHandle.takeIf { it.isNotBlank() }?.let {
                sessionModel.tr("lumi_quick_cheer_request_howto_fmt").format(it)
            },
            downloadLabel = sessionModel.tr("share_download")
        )
        showQuickMenu = false
        shareLumiText(
            subject = sessionModel.tr("lumi_quick_cheer_request_subject"),
            body = body,
            chooserTitle = sessionModel.tr("lumi_quick_cheer_request_chooser")
        )
    }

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
                !showQuickMenu &&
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

            // 1.5 Transparent full-area scrim (drawn under the orb so the orb stays draggable/tappable while the menu is open)
            if (showQuickMenu) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { showQuickMenu = false }
                )
            }

            // 2. Living Status-Colored Firefly Dust Sprite with Expressive Eyes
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
                        alpha = dockAlpha
                        scaleX = dockScale
                        scaleY = dockScale
                        rotationZ = if (presencePhase == LumiPresencePhase.SURPRISED) startledWiggle else 0f
                    }
                    .pointerInput(defaultX, defaultY) {
                        detectDragGestures(
                            onDragStart = {
                                isBeingDragged = true
                                showSpeechBubble = false
                                showQuickMenu = false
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
                            // Tap toggles the compact quick cheer menu (chat stays its first, primary action)
                            showQuickMenu = !showQuickMenu
                        }
                    }
            ) {
                Box(
                    modifier = Modifier.size(lumiSizeDp),
                    contentAlignment = Alignment.Center
                ) {
                    LumiDustFloatingOrbCanvas(
                        primaryColor = primaryColor,
                        glowColor = glowColor,
                        highlightColor = highlightColor,
                        eyeOpenness = eyeOpenness,
                        eyesAlpha = eyesAlpha,
                        isStartled = presencePhase == LumiPresencePhase.SURPRISED,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.60f)),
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

            // 3. Compact quick cheer menu anchored next to Lumi (drawn on top of the orb and scrim)
            val menuWidthDp = (maxWidth - 24.dp).coerceAtMost(252.dp)
            val menuWidthPx = with(density) { menuWidthDp.toPx() }
            val menuGapPx = with(density) { 10.dp.toPx() }
            val orbTopPx = animY.value + floatOffset
            val orbBottomPx = orbTopPx + lumiSizePx + badgeHeightPx
            val menuX = if (isLeftSide) {
                (currentX + lumiSizePx + menuGapPx)
                    .coerceAtMost((maxWidthPx - menuWidthPx - 12f).coerceAtLeast(12f))
            } else {
                (currentX - menuWidthPx - menuGapPx).coerceAtLeast(12f)
            }
            val aboveY = orbTopPx - menuGapPx - quickMenuHeightPx
            val belowY = orbBottomPx + menuGapPx
            val maxMenuY = (maxHeightPx - quickMenuHeightPx - 16f).coerceAtLeast(minTopSafePx)
            val menuY = when {
                aboveY >= minTopSafePx -> aboveY
                belowY <= maxMenuY -> belowY
                else -> aboveY.coerceIn(minTopSafePx, maxMenuY)
            }
            val menuOrigin = TransformOrigin(if (isLeftSide) 0f else 1f, 1f)
            AnimatedVisibility(
                visible = showQuickMenu,
                enter = fadeIn(tween(180)) + scaleIn(tween(180), transformOrigin = menuOrigin),
                exit = fadeOut(tween(140)) + scaleOut(tween(140), transformOrigin = menuOrigin),
                modifier = Modifier.offset { IntOffset(menuX.roundToInt(), menuY.roundToInt()) }
            ) {
                AppScaledDensity {
                    LumiQuickCheerMenuCard(
                        sessionModel = sessionModel,
                        accentColor = primaryColor,
                        batteryScore = score,
                        statusLabel = if (stats.fatigueStatus == EyeFatigueStatus.UNMEASURED) {
                            ""
                        } else {
                            sessionModel.tr(stats.fatigueStatus.labelKey)
                        },
                        onOpenChat = {
                            showQuickMenu = false
                            onOpenChat()
                        },
                        onShareSnowflakeCard = { shareLumiSnowflakeCard() },
                        onRequestCheer = { shareLumiCheerRequest() },
                        modifier = Modifier
                            .width(menuWidthDp)
                            .onSizeChanged { quickMenuHeightPx = it.height }
                    )
                }
            }
        }
    }
}

/**
 * Soot-Sprite / Firefly Dust Orb with dynamic status colors, orbiting dust motes,
 * blinking/slow-closing eyes, and startled "!" burst.
 */
@Composable
fun LumiDustFloatingOrbCanvas(
    modifier: Modifier = Modifier,
    primaryColor: Color = Color(0xFF10B981),
    glowColor: Color = Color(0xFF7CEBC8),
    highlightColor: Color = Color(0xFFECFDF5),
    eyeOpenness: Float = 1f,
    eyesAlpha: Float = 1f,
    isStartled: Boolean = false
) {
    val infiniteTransition = rememberInfiniteTransition(label = "floating_dust_orb")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbitAngle"
    )

    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val minDim = size.minDimension

        // 1. Soft outer status-tinted aura
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    glowColor.copy(alpha = 0.72f),
                    primaryColor.copy(alpha = 0.34f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = minDim * 0.50f * pulse
            ),
            radius = minDim * 0.50f * pulse,
            center = Offset(cx, cy)
        )

        // 2. Tiny orbiting luminous dust motes
        val moteAngles = floatArrayOf(0f, 95f, 200f, 295f)
        val moteRadii = floatArrayOf(0.41f, 0.44f, 0.39f, 0.45f)
        moteAngles.forEachIndexed { idx, baseDeg ->
            val rad = Math.toRadians((baseDeg + orbitAngle).toDouble())
            val mx = cx + (cos(rad) * minDim * moteRadii[idx]).toFloat()
            val my = cy + (sin(rad) * minDim * moteRadii[idx]).toFloat()
            val moteSize = minDim * (if (idx % 2 == 0) 0.042f else 0.028f)
            drawCircle(
                color = highlightColor.copy(alpha = 0.85f),
                radius = moteSize,
                center = Offset(mx, my)
            )
        }

        // 3. Fuzzy glowing dust sprite core body
        val coreRadius = minDim * 0.33f * (if (isStartled) 1.05f else pulse * 0.98f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    highlightColor,
                    glowColor,
                    primaryColor.copy(alpha = 0.92f)
                ),
                center = Offset(cx - coreRadius * 0.18f, cy - coreRadius * 0.22f),
                radius = coreRadius * 1.25f
            ),
            radius = coreRadius,
            center = Offset(cx, cy)
        )

        // 4. Expressive Soot-Sprite Eyes (open / startled wide / slowly closing & fading out while orb stays)
        if (eyesAlpha > 0.01f) {
            val eyeSpacing = coreRadius * 0.42f
            val eyeY = cy - coreRadius * 0.04f
            val eyeRadiusX = coreRadius * (if (isStartled) 0.28f else 0.23f)
            val clampedOpen = eyeOpenness.coerceIn(0f, 1.32f)

            listOf(cx - eyeSpacing, cx + eyeSpacing).forEach { ex ->
                if (clampedOpen > 0.14f) {
                    val eyeRadiusY = eyeRadiusX * 1.18f * clampedOpen
                    // Crisp white sclera oval
                    drawOval(
                        color = Color.White.copy(alpha = eyesAlpha),
                        topLeft = Offset(ex - eyeRadiusX, eyeY - eyeRadiusY),
                        size = Size(eyeRadiusX * 2f, eyeRadiusY * 2f)
                    )
                    // Glossy dark pupil (shrinks slightly when startled!)
                    val pupilR = eyeRadiusX * (if (isStartled) 0.46f else 0.58f)
                    val pupilY = eyeY + (if (isStartled) 0f else eyeRadiusY * 0.06f)
                    drawCircle(
                        color = Color(0xFF0A1914).copy(alpha = eyesAlpha),
                        radius = pupilR.coerceAtMost(eyeRadiusY * 0.92f),
                        center = Offset(ex, pupilY)
                    )
                    // Specular catchlight dot
                    drawCircle(
                        color = Color.White.copy(alpha = 0.95f * eyesAlpha),
                        radius = pupilR * 0.36f,
                        center = Offset(ex - pupilR * 0.30f, pupilY - pupilR * 0.32f)
                    )
                } else {
                    // Peaceful curved closed-eye arc fading out smoothly into the glowing orb
                    val arcPath = Path().apply {
                        moveTo(ex - eyeRadiusX * 0.85f, eyeY)
                        quadraticTo(ex, eyeY + eyeRadiusX * 0.65f, ex + eyeRadiusX * 0.85f, eyeY)
                    }
                    drawPath(
                        path = arcPath,
                        color = Color(0xFF0A1914).copy(alpha = 0.82f * eyesAlpha),
                        style = Stroke(width = (minDim * 0.030f).coerceAtLeast(1.8f), cap = StrokeCap.Round)
                    )
                }
            }
        }

        // 5. Startled "!" burst above head when shaken
        if (isStartled) {
            val bangX = cx + coreRadius * 0.78f
            val bangTopY = cy - coreRadius * 1.18f
            val bangBotY = cy - coreRadius * 0.72f
            drawLine(
                color = highlightColor,
                start = Offset(bangX, bangTopY),
                end = Offset(bangX, bangBotY),
                strokeWidth = (minDim * 0.055f).coerceAtLeast(2.4f),
                cap = StrokeCap.Round
            )
            drawCircle(
                color = highlightColor,
                radius = (minDim * 0.032f).coerceAtLeast(1.6f),
                center = Offset(bangX, bangBotY + minDim * 0.08f)
            )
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
