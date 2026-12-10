package com.example.myapplication.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

enum class LumiState {
    SLEEPING, GRUMPY, HAPPY_POP, SPARKLE, GHOST, DRAGGING, SURPRISED, CHEER, ANALYZE, PEEK
}

/**
 * 3D Slime/Snowball AI Eye Coach Avatar "Lumi" (루미)
 * - Smart Glasses (Round Glasses: Matte Slate / Ice Gold Rim + Bridge + Lens Reflection)
 * - Glasses ON: Chat open, Battery <= 70%, Gemini Nano ANALYZE_GLASSES action tag
 * - Glasses OFF: Chat close, SLEEPING, SPARKLE, CHEER
 * - Soft Ambient Glow Aura (부드러운 외곽 발광)
 * - Slim Expression Stroke (2.2dp) for delicate, cute features
 * - Soft Coral Pink Blush / Blusher (양볼 블러셔 alpha = 0.45f)
 */
@Composable
fun LumiAvatarCanvas(
    modifier: Modifier = Modifier,
    lumiState: LumiState = LumiState.HAPPY_POP,
    batteryScore: Int = 100,
    growthProgress: Float = 1.0f,
    isWearingGlasses: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    var isHoveredOrClicked by remember { mutableStateOf(false) }
    val avatarSize: Dp by animateDpAsState(
        targetValue = if (isHoveredOrClicked || lumiState == LumiState.HAPPY_POP || lumiState == LumiState.CHEER || lumiState == LumiState.DRAGGING) 72.dp else 60.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "avatarScale"
    )

    // Irregular Eye Blinking Timer
    var isBlinking by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            delay((3500..5000).random().toLong())
            isBlinking = true
            delay(150L)
            isBlinking = false
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "lumiSpin")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = if (lumiState == LumiState.SPARKLE) 360f else 0f,
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing)),
        label = "spinAngle"
    )

    val alphaValue by animateFloatAsState(
        targetValue = if (lumiState == LumiState.GHOST || lumiState == LumiState.PEEK) 0.35f else 1.0f,
        animationSpec = tween(500),
        label = "alpha"
    )

    val clickableModifier = if (onClick != null) Modifier.clickable { onClick() } else Modifier

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(avatarSize)
            .then(clickableModifier)
            .graphicsLayer {
                alpha = if (growthProgress < 0.15f) 0.6f else alphaValue
                rotationZ = spinAngle
                scaleY = if (lumiState == LumiState.SLEEPING) 0.85f else 1.0f
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val center = Offset(w / 2f, h / 2f)

            // Progressive Growth Factor: 4dp (0.0625) -> 64dp (1.0)
            val growthScaleFactor = 0.0625f + growthProgress.coerceIn(0f, 1f) * (1.0f - 0.0625f)
            val faceRadius = (w / 2f - 4.dp.toPx()) * growthScaleFactor

            // 1. Multi-layered Soft Ambient Glow Aura (부드러운 외곽 발광)
            val (glowColor, mainColors) = when {
                batteryScore >= 85 -> Pair(
                    Color(0xFF00E676),
                    listOf(Color(0xFFB9F6CA), Color(0xFF00E676), Color(0xFF00C853))
                ) // Vivid Neon Mint Green
                batteryScore >= 65 -> Pair(
                    Color(0xFFFFD600),
                    listOf(Color(0xFFFFF9C4), Color(0xFFFFD600), Color(0xFFFFAB00))
                ) // Warm Amber Yellow
                else -> Pair(
                    Color(0xFFFF1744),
                    listOf(Color(0xFFFF8A80), Color(0xFFFF1744), Color(0xFFD50000))
                ) // Coral Red/Orange
            }

            // Outer Soft Ambient Glow Layer (Multi-layered 3D Luminescence)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glowColor.copy(alpha = 0.55f), glowColor.copy(alpha = 0.22f), Color.Transparent),
                    center = center,
                    radius = faceRadius * 1.55f
                ),
                radius = faceRadius * 1.55f,
                center = center
            )

            // 2. 3D Slime Sphere Gradient
            drawCircle(
                brush = Brush.radialGradient(
                    colors = mainColors,
                    center = Offset(center.x - faceRadius * 0.25f, center.y - faceRadius * 0.25f),
                    radius = faceRadius * 1.25f
                ),
                radius = faceRadius,
                center = center
            )

            // Soft Ambient Top Gloss Highlight
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.70f), Color.White.copy(alpha = 0.0f)),
                    center = Offset(center.x - faceRadius * 0.35f, center.y - faceRadius * 0.35f),
                    radius = faceRadius * 0.45f
                ),
                topLeft = Offset(center.x - faceRadius * 0.5f, center.y - faceRadius * 0.5f),
                size = Size(faceRadius * 0.45f, faceRadius * 0.30f)
            )

            // 3. Facial Expression & Eye Arcs Visible at 70% Growth (21초~)
            if (growthProgress >= 0.70f) {
                val eyeWidth = w * 0.14f * growthScaleFactor
                val leftEyeCenter = Offset(w * 0.38f, h * 0.48f)
                val rightEyeCenter = Offset(w * 0.62f, h * 0.48f)
                val strokeColor = Color(0xFF1E293B)
                val slimStroke = Stroke(width = 2.2f.dp.toPx(), cap = StrokeCap.Round)

                if (lumiState == LumiState.SLEEPING || isBlinking) {
                    val arcLeft = Path().apply {
                        moveTo(leftEyeCenter.x - eyeWidth / 2, leftEyeCenter.y)
                        quadraticTo(leftEyeCenter.x, leftEyeCenter.y + 4.dp.toPx(), leftEyeCenter.x + eyeWidth / 2, leftEyeCenter.y)
                    }
                    val arcRight = Path().apply {
                        moveTo(rightEyeCenter.x - eyeWidth / 2, rightEyeCenter.y)
                        quadraticTo(rightEyeCenter.x, rightEyeCenter.y + 4.dp.toPx(), rightEyeCenter.x + eyeWidth / 2, rightEyeCenter.y)
                    }
                    drawPath(arcLeft, strokeColor, style = slimStroke)
                    drawPath(arcRight, strokeColor, style = slimStroke)
                } else if (lumiState == LumiState.GRUMPY) {
                    val arcLeft = Path().apply {
                        moveTo(leftEyeCenter.x - eyeWidth / 2, leftEyeCenter.y + 2.dp.toPx())
                        quadraticTo(leftEyeCenter.x, leftEyeCenter.y - 4.dp.toPx(), leftEyeCenter.x + eyeWidth / 2, leftEyeCenter.y + 2.dp.toPx())
                    }
                    val arcRight = Path().apply {
                        moveTo(rightEyeCenter.x - eyeWidth / 2, rightEyeCenter.y + 2.dp.toPx())
                        quadraticTo(rightEyeCenter.x, rightEyeCenter.y - 4.dp.toPx(), rightEyeCenter.x + eyeWidth / 2, rightEyeCenter.y + 2.dp.toPx())
                    }
                    drawPath(arcLeft, strokeColor, style = slimStroke)
                    drawPath(arcRight, strokeColor, style = slimStroke)
                } else {
                    val arcLeft = Path().apply {
                        moveTo(leftEyeCenter.x - eyeWidth / 2, leftEyeCenter.y + 1.5f.dp.toPx())
                        quadraticTo(leftEyeCenter.x, leftEyeCenter.y - 4.5f.dp.toPx(), leftEyeCenter.x + eyeWidth / 2, leftEyeCenter.y + 1.5f.dp.toPx())
                    }
                    val arcRight = Path().apply {
                        moveTo(rightEyeCenter.x - eyeWidth / 2, rightEyeCenter.y + 1.5f.dp.toPx())
                        quadraticTo(rightEyeCenter.x, rightEyeCenter.y - 4.5f.dp.toPx(), rightEyeCenter.x + eyeWidth / 2, rightEyeCenter.y + 1.5f.dp.toPx())
                    }
                    drawPath(arcLeft, strokeColor, style = slimStroke)
                    drawPath(arcRight, strokeColor, style = slimStroke)
                }

                // Delicate Mouth Line Expression (2.2dp stroke)
                val mouthWidth = w * 0.12f * growthScaleFactor
                val mouthY = h * 0.61f
                val mouthPath = Path().apply {
                    when (lumiState) {
                        LumiState.SURPRISED, LumiState.ANALYZE -> {
                            moveTo(center.x - mouthWidth / 3, mouthY)
                            quadraticTo(center.x, mouthY - 3.dp.toPx(), center.x + mouthWidth / 3, mouthY)
                            quadraticTo(center.x, mouthY + 3.dp.toPx(), center.x - mouthWidth / 3, mouthY)
                        }
                        LumiState.GRUMPY -> {
                            moveTo(center.x - mouthWidth / 2, mouthY + 2.dp.toPx())
                            quadraticTo(center.x, mouthY - 2.dp.toPx(), center.x + mouthWidth / 2, mouthY + 2.dp.toPx())
                        }
                        LumiState.SLEEPING -> {
                            moveTo(center.x - mouthWidth / 3, mouthY)
                            quadraticTo(center.x, mouthY + 1.5f.dp.toPx(), center.x + mouthWidth / 3, mouthY)
                        }
                        else -> {
                            moveTo(center.x - mouthWidth / 2, mouthY - 1.dp.toPx())
                            quadraticTo(center.x, mouthY + 3.5f.dp.toPx(), center.x + mouthWidth / 2, mouthY - 1.dp.toPx())
                        }
                    }
                }
                drawPath(mouthPath, strokeColor, style = slimStroke)

                // Soft Coral Pink Blush / Blusher (양볼 핑크 블러셔 alpha = 0.45f)
                val cheekY = h * 0.58f
                val cheekWidth = w * 0.16f * growthScaleFactor
                val cheekHeight = h * 0.08f * growthScaleFactor
                drawOval(
                    color = Color(0xFFF472B6).copy(alpha = 0.45f),
                    topLeft = Offset(w * 0.22f - cheekWidth / 2, cheekY - cheekHeight / 2),
                    size = Size(cheekWidth, cheekHeight)
                )
                drawOval(
                    color = Color(0xFFF472B6).copy(alpha = 0.45f),
                    topLeft = Offset(w * 0.78f - cheekWidth / 2, cheekY - cheekHeight / 2),
                    size = Size(cheekWidth, cheekHeight)
                )
            }

            // 4. Smart Glasses Complete at 100% Growth (30초)
            if (growthProgress >= 1.0f) {
                // Smart Glasses Overlay (Round Glasses: Matte Slate / Ice Gold Rim + Bridge + Lens Reflection)
                if (isWearingGlasses && lumiState != LumiState.SLEEPING && lumiState != LumiState.SPARKLE && lumiState != LumiState.CHEER) {
                    val eyeWidth = w * 0.14f
                    val leftEyeCenter = Offset(w * 0.38f, h * 0.48f)
                    val rightEyeCenter = Offset(w * 0.62f, h * 0.48f)
                    val glassRadius = eyeWidth * 1.15f

                    // 1. Translucent Ice Gold Lens Fill
                    drawCircle(color = Color(0x1EFDE047), radius = glassRadius, center = leftEyeCenter)
                    drawCircle(color = Color(0x1EFDE047), radius = glassRadius, center = rightEyeCenter)

                    // 2. Matte Slate Thin Rims
                    drawCircle(color = Color(0xFFCBD5E1), radius = glassRadius, center = leftEyeCenter, style = Stroke(width = 1.6f.dp.toPx()))
                    drawCircle(color = Color(0xFFCBD5E1), radius = glassRadius, center = rightEyeCenter, style = Stroke(width = 1.6f.dp.toPx()))

                    // 3. Center Bridge
                    drawLine(color = Color(0xFFCBD5E1), start = Offset(leftEyeCenter.x + glassRadius, leftEyeCenter.y), end = Offset(rightEyeCenter.x - glassRadius, rightEyeCenter.y), strokeWidth = 1.6f.dp.toPx())

                    // 4. Subtle Diagonal Lens Reflection Highlights
                    drawLine(color = Color(0x70FFFFFF), start = Offset(leftEyeCenter.x - glassRadius * 0.45f, leftEyeCenter.y - glassRadius * 0.45f), end = Offset(leftEyeCenter.x + glassRadius * 0.35f, leftEyeCenter.y + glassRadius * 0.35f), strokeWidth = 2.2f.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(color = Color(0x70FFFFFF), start = Offset(rightEyeCenter.x - glassRadius * 0.45f, rightEyeCenter.y - glassRadius * 0.45f), end = Offset(rightEyeCenter.x + glassRadius * 0.35f, rightEyeCenter.y + glassRadius * 0.35f), strokeWidth = 2.2f.dp.toPx(), cap = StrokeCap.Round)
                }
            }
        }
    }
}

