package com.example.myapplication.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.ProfileAvatarManager
import com.example.myapplication.data.SnowmanGalleryManager

enum class LumiState {
    SLEEPING, GRUMPY, HAPPY_POP, SPARKLE, GHOST, DRAGGING, SURPRISED, CHEER, ANALYZE, PEEK
}

/**
 * Living 3D Studio Partner Avatar for AI Coach "Lumi" & Selected Lumi Friends (v4.0)
 * - Displays the user's selected 3D studio character (No.00 Original Lumi or any unlocked Lumi Friend No.01..12).
 * - Adds organic squash/stretch breathing, playful tilt wobble, translucent peaceful sleep with floating Zzz,
 *   oversized thin-wire smart glasses overlay when chatting/analyzing, and mood sparkles — with zero harsh white outline.
 */
@Composable
fun LumiAvatarCanvas(
    modifier: Modifier = Modifier,
    lumiState: LumiState = LumiState.HAPPY_POP,
    batteryScore: Int = 100,
    growthProgress: Float = 1.0f,
    isWearingGlasses: Boolean = false,
    avatarSizeDp: Dp = 64.dp,
    partnerThemeIdOverride: Int? = null,
    onClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        SnowmanGalleryManager.init(context)
        ProfileAvatarManager.init(context)
    }
    val selectedId by ProfileAvatarManager.selectedZodiacId.collectAsState()
    val collected by SnowmanGalleryManager.collectionList.collectAsState()
    val unlockedIds = remember(collected) { ProfileAvatarManager.unlockedZodiacIds(collected) }
    val activeThemeId = partnerThemeIdOverride
        ?: ProfileAvatarManager.resolveEffectiveZodiacId(selectedId, unlockedIds)
    val spec = remember(activeThemeId) { SnowmanZodiacCatalog.forThemeId(activeThemeId) }

    val avatarSize: Dp by animateDpAsState(
        targetValue = if (lumiState == LumiState.DRAGGING || lumiState == LumiState.CHEER) avatarSizeDp + 4.dp else avatarSizeDp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "avatarScale"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "lumiPartnerAnim")
    val gentlePulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "gentlePulse"
    )
    val tiltAngle by infiniteTransition.animateFloat(
        initialValue = -2.8f,
        targetValue = 2.8f,
        animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "tiltAngle"
    )
    val zzzFloat by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "zzzFloat"
    )

    val alphaValue by animateFloatAsState(
        targetValue = when (lumiState) {
            LumiState.GHOST -> 0.45f
            LumiState.SLEEPING -> 0.72f
            else -> 1.0f
        },
        animationSpec = tween(400),
        label = "alpha"
    )

    val clickableModifier = if (onClick != null) Modifier.clickable { onClick() } else Modifier
    val auraColor = when {
        batteryScore in 0..44 -> Color(0xFFFB7185)
        batteryScore in 45..64 -> Color(0xFFF59E0B)
        else -> spec.accentColor
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(avatarSize)
            .then(clickableModifier)
            .graphicsLayer {
                alpha = alphaValue
                rotationZ = when (lumiState) {
                    LumiState.SLEEPING -> 6f
                    LumiState.DRAGGING -> tiltAngle * 2.4f
                    LumiState.CHEER -> tiltAngle * 1.6f
                    else -> tiltAngle * 0.7f
                }
                scaleY = if (lumiState == LumiState.SLEEPING) 0.93f else 1f + gentlePulse * 0.032f
                scaleX = if (lumiState == LumiState.SLEEPING) 1.04f else 1f - gentlePulse * 0.018f
            }
    ) {
        // 1. Soft frameless ambient aura behind the 3D figurine (no white outline!)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension * 0.49f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        spec.glowColor.copy(alpha = 0.55f),
                        auraColor.copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = r
                ),
                radius = r
            )
        }

        // 2. High-craft 3D Studio Lumi / Lumi Friend portrait cropped cleanly on the face & knit hat
        val moodDrawable = ProfileAvatarManager.moodDrawableResOrNull(activeThemeId)
        if (moodDrawable != null) {
            Image(
                painter = painterResource(id = moodDrawable),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize(0.94f)
                    .clip(CircleShape)
            )
        } else {
            Image(
                painter = painterResource(id = spec.drawableRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = BiasAlignment(0f, -0.58f),
                modifier = Modifier
                    .fillMaxSize(0.92f)
                    .clip(CircleShape)
                    .graphicsLayer {
                        scaleX = 1.46f
                        scaleY = 1.46f
                    }
            )
        }

        // 3. Dynamic Live Expression & Smart Glasses Overlay
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Oversized thin-wire smart glasses (ONLY when chat open / ANALYZE caution mode)
            if (isWearingGlasses && lumiState != LumiState.SLEEPING) {
                val eyeY = h * 0.51f
                val leftX = w * 0.355f
                val rightX = w * 0.645f
                val lensR = w * 0.155f
                val wireStroke = Stroke(width = (w * 0.025f).coerceIn(1.2f, 3.2f), cap = StrokeCap.Round)
                val frameColor = Color(0xFF1E293B)
                val lensTint = Color(0xFF38BDF8).copy(alpha = 0.15f)

                drawCircle(color = lensTint, radius = lensR, center = Offset(leftX, eyeY))
                drawCircle(color = lensTint, radius = lensR, center = Offset(rightX, eyeY))
                drawCircle(color = frameColor, radius = lensR, center = Offset(leftX, eyeY), style = wireStroke)
                drawCircle(color = frameColor, radius = lensR, center = Offset(rightX, eyeY), style = wireStroke)

                // Delicate center bridge
                val bridgePath = Path().apply {
                    moveTo(leftX + lensR * 0.96f, eyeY - lensR * 0.08f)
                    quadraticTo(w * 0.50f, eyeY - lensR * 0.30f, rightX - lensR * 0.96f, eyeY - lensR * 0.08f)
                }
                drawPath(bridgePath, color = frameColor, style = wireStroke)

                // Subtle lens glint lines
                val glintStroke = Stroke(width = (w * 0.018f).coerceAtLeast(1f), cap = StrokeCap.Round)
                drawLine(
                    color = Color.White.copy(alpha = 0.65f),
                    start = Offset(leftX - lensR * 0.42f, eyeY - lensR * 0.42f),
                    end = Offset(leftX - lensR * 0.14f, eyeY - lensR * 0.62f),
                    strokeWidth = glintStroke.width,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.65f),
                    start = Offset(rightX - lensR * 0.42f, eyeY - lensR * 0.42f),
                    end = Offset(rightX - lensR * 0.14f, eyeY - lensR * 0.62f),
                    strokeWidth = glintStroke.width,
                    cap = StrokeCap.Round
                )
            }

            // Peaceful sleeping Zzz float
            if (lumiState == LumiState.SLEEPING) {
                val zAlpha = (1f - zzzFloat).coerceIn(0.15f, 0.95f)
                val zLift = zzzFloat * h * 0.16f
                val zStroke = Stroke(width = (w * 0.032f).coerceAtLeast(1.4f), cap = StrokeCap.Round, join = StrokeJoin.Round)
                val zx = w * 0.74f
                val zy = h * 0.24f - zLift
                val zs = w * 0.11f
                val zPath = Path().apply {
                    moveTo(zx, zy)
                    lineTo(zx + zs, zy)
                    lineTo(zx, zy + zs)
                    lineTo(zx + zs, zy + zs)
                }
                drawPath(zPath, color = Color(0xFF38BDF8).copy(alpha = zAlpha), style = zStroke)
            }

            // Sparkle star for CHEER / SPARKLE states
            if (lumiState == LumiState.CHEER || lumiState == LumiState.SPARKLE) {
                val starAlpha = 0.55f + 0.45f * gentlePulse
                val sx = w * 0.84f
                val sy = h * 0.18f
                val sr = w * 0.085f
                val starPath = Path().apply {
                    moveTo(sx, sy - sr)
                    quadraticTo(sx, sy, sx + sr, sy)
                    quadraticTo(sx, sy, sx, sy + sr)
                    quadraticTo(sx, sy, sx - sr, sy)
                    quadraticTo(sx, sy, sx, sy - sr)
                    close()
                }
                drawPath(starPath, color = Color(0xFFFBBF24).copy(alpha = starAlpha))
            }
        }
    }
}

@Preview(name = "3D Original Lumi (No.00) + Glasses")
@Composable
fun LumiAvatarCanvasPreview() {
    LumiAvatarCanvas(
        lumiState = LumiState.HAPPY_POP,
        isWearingGlasses = true,
        partnerThemeIdOverride = 0,
        avatarSizeDp = 72.dp
    )
}
