package com.example.myapplication.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.R
import com.example.myapplication.data.SnowmanGalleryManager
import com.example.myapplication.data.SnowmanSoundManager
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.launch

data class ZodiacSnowmanSpec(
    val themeId: Int,
    @param:DrawableRes val drawableRes: Int,
    val titleKey: String,
    val accentColor: Color,
    val accentDark: Color,
    val glowColor: Color
)

object SnowmanZodiacCatalog {
    val originLumi: ZodiacSnowmanSpec = ZodiacSnowmanSpec(
        themeId = 0,
        drawableRes = R.drawable.lumi_origin_profile_3d,
        titleKey = "lumi_origin_00_title",
        accentColor = Color(0xFF34D399),
        accentDark = Color(0xFF059669),
        glowColor = Color(0xFFA7F3D0)
    )

    val all: List<ZodiacSnowmanSpec> = listOf(
        ZodiacSnowmanSpec(1, R.drawable.snowman_zodiac_01, "snowman_theme_01_title", Color(0xFFF472B6), Color(0xFFBE185D), Color(0xFFFBCFE8)), // Mouse
        ZodiacSnowmanSpec(2, R.drawable.snowman_zodiac_02, "snowman_theme_02_title", Color(0xFFEA580C), Color(0xFF9A3412), Color(0xFFFED7AA)), // Calf
        ZodiacSnowmanSpec(3, R.drawable.snowman_zodiac_03, "snowman_theme_03_title", Color(0xFF10B981), Color(0xFF047857), Color(0xFFA7F3D0)), // Tiger
        ZodiacSnowmanSpec(4, R.drawable.snowman_zodiac_04, "snowman_theme_04_title", Color(0xFFA855F7), Color(0xFF6B21A8), Color(0xFFE9D5FF)), // Bunny
        ZodiacSnowmanSpec(5, R.drawable.snowman_zodiac_05, "snowman_theme_05_title", Color(0xFF14B8A6), Color(0xFF0F766E), Color(0xFF99F6E4)), // Dragon
        ZodiacSnowmanSpec(6, R.drawable.snowman_zodiac_06, "snowman_theme_06_title", Color(0xFF22C55E), Color(0xFF15803D), Color(0xFFBBF7D0)), // Snake
        ZodiacSnowmanSpec(7, R.drawable.snowman_zodiac_07, "snowman_theme_07_title", Color(0xFFD97706), Color(0xFF78350F), Color(0xFFFDE68A)), // Pony
        ZodiacSnowmanSpec(8, R.drawable.snowman_zodiac_08, "snowman_theme_08_title", Color(0xFF3B82F6), Color(0xFF1D4ED8), Color(0xFFBFDBFE)), // Lamb
        ZodiacSnowmanSpec(9, R.drawable.snowman_zodiac_09, "snowman_theme_09_title", Color(0xFFF59E0B), Color(0xFFB45309), Color(0xFFFEF08A)), // Monkey
        ZodiacSnowmanSpec(10, R.drawable.snowman_zodiac_10, "snowman_theme_10_title", Color(0xFFEF4444), Color(0xFFB91C1C), Color(0xFFFECACA)), // Chick
        ZodiacSnowmanSpec(11, R.drawable.snowman_zodiac_11, "snowman_theme_11_title", Color(0xFF2563EB), Color(0xFF1E3A8A), Color(0xFFDBEAFE)), // Puppy
        ZodiacSnowmanSpec(12, R.drawable.snowman_zodiac_12, "snowman_theme_12_title", Color(0xFFEC4899), Color(0xFF9D174D), Color(0xFFFCE7F3))  // Piglet
    )

    fun forThemeId(themeId: Int): ZodiacSnowmanSpec {
        if (themeId == 0) return originLumi
        val idx = SnowmanGalleryManager.normalizeThemeId(themeId) - 1
        return all[idx]
    }
}

private data class Vec3(val x: Float, val y: Float, val z: Float)

private sealed interface StagePrim3D {
    val depth: Float

    data class Bead(
        override val depth: Float,
        val screen: Offset,
        val radiusPx: Float,
        val baseColor: Color,
        val highlightColor: Color,
        val shadowColor: Color,
        val alpha: Float = 1f
    ) : StagePrim3D

    data class Star(
        override val depth: Float,
        val screen: Offset,
        val radiusPx: Float,
        val color: Color
    ) : StagePrim3D
}

/**
 * Interactive 3D 12-Zodiac Snowman Art-Toy Showcase (v3.1 — Live Motion Edition).
 * - Organic ground-anchored squash-and-stretch clay breathing + playful head tilt & micro-peek.
 * - Tap for jelly squash-jump bounce + radial snow/starlight burst particles + stage chime.
 * - Full 360° horizontal yaw (with smooth turntable momentum inertia!) + -42°..+42° vertical pitch drag.
 * - Back hemisphere (>90° yaw) flips into a sculpted Metallic 12-Zodiac Collector Edition Back Medallion.
 * - Belly IrisFit Eye-Gem rhythmic sparkle + soft 3D drifting snow dust + ★1..★3 master gold halo.
 */
@Composable
fun Snowman3DInteractiveCanvas(
    progressStage: Int,
    themeId: Int = 1,
    size: Dp = 220.dp,
    interactive: Boolean = true,
    show3DBadge: Boolean = true,
    initialYawDeg: Float = 12f,
    initialPitchDeg: Float = -6f,
    lockedSilhouette: Boolean = false,
    mysteryPreview: Boolean = false,
    starLevel: Int = 1,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val scope = rememberCoroutineScope()
    val stage = progressStage.coerceIn(0, 5)
    val clampedStar = starLevel.coerceIn(1, 3)
    val spec = remember(themeId) { SnowmanZodiacCatalog.forThemeId(themeId) }

    val yawAnim = remember(themeId) { Animatable(initialYawDeg) }
    var pitchDeg by remember(themeId) { mutableFloatStateOf(initialPitchDeg) }

    // Jelly bounce spring animatables (ground-anchored squash & stretch + playful wiggle)
    val jellyScaleY = remember { Animatable(1f) }
    val jellyScaleX = remember { Animatable(1f) }
    val jellyTiltZ = remember { Animatable(0f) }
    val burstProgress = remember { Animatable(1f) }

    val infiniteTransition = rememberInfiniteTransition(label = "zodiac_3d_live")
    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_angle"
    )
    // Organic 2.4s clay breathing cycle (0..1..0)
    val breathPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath_phase"
    )
    // Playful slow head-tilt & micro-sway (-1..+1)
    val swayPhase by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sway_phase"
    )
    // Belly eye-gem rhythmic pulse (0..1..0)
    val gemPulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "gem_pulse"
    )
    // Drifting snow cycle (0..1)
    val snowPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "snow_phase"
    )

    val liveMotionActive = interactive && !lockedSilhouette
    val idlePeekYaw = if (liveMotionActive) swayPhase * 4.2f else 0f
    val effectiveYaw = yawAnim.value + idlePeekYaw

    // Normalize yaw into [-180, +180)
    val wrappedYaw = (((effectiveYaw + 180f) % 360f) + 360f) % 360f - 180f
    val showingBack = abs(wrappedYaw) > 90f
    val cardRotY = if (showingBack) {
        if (wrappedYaw > 0f) wrappedYaw - 180f else wrappedYaw + 180f
    } else {
        wrappedYaw
    }

    val gestureModifier = if (interactive) {
        Modifier
            .pointerInput(themeId) {
                val velocityTracker = VelocityTracker()
                detectDragGestures(
                    onDragStart = {
                        velocityTracker.resetTracking()
                        scope.launch { yawAnim.stop() }
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        scope.launch {
                            yawAnim.snapTo(yawAnim.value + dragAmount.x * 0.62f)
                        }
                        pitchDeg = (pitchDeg + dragAmount.y * 0.42f).coerceIn(-42f, 42f)
                    },
                    onDragEnd = {
                        val vxDegPerSec = (velocityTracker.calculateVelocity().x * 0.45f).coerceIn(-720f, 720f)
                        if (abs(vxDegPerSec) > 35f) {
                            scope.launch {
                                yawAnim.animateDecay(
                                    initialVelocity = vxDegPerSec,
                                    animationSpec = exponentialDecay(frictionMultiplier = 2.6f)
                                )
                            }
                        }
                    }
                )
            }
            .pointerInput(themeId, stage) {
                detectTapGestures(
                    onTap = {
                        SnowmanSoundManager.playStageTouchSound(context, stage.coerceAtLeast(1))
                        scope.launch {
                            // Playful jelly squash-then-spring jump + burst particles
                            launch {
                                burstProgress.snapTo(0f)
                                burstProgress.animateTo(1f, tween(durationMillis = 680, easing = FastOutSlowInEasing))
                            }
                            launch {
                                jellyScaleY.snapTo(0.87f)
                                jellyScaleY.animateTo(
                                    targetValue = 1f,
                                    animationSpec = spring(dampingRatio = 0.34f, stiffness = 420f)
                                )
                            }
                            launch {
                                jellyScaleX.snapTo(1.11f)
                                jellyScaleX.animateTo(
                                    targetValue = 1f,
                                    animationSpec = spring(dampingRatio = 0.36f, stiffness = 420f)
                                )
                            }
                            launch {
                                jellyTiltZ.snapTo(if (swayPhase >= 0f) 6.5f else -6.5f)
                                jellyTiltZ.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(dampingRatio = 0.30f, stiffness = 360f)
                                )
                            }
                        }
                    },
                    onDoubleTap = {
                        pitchDeg = initialPitchDeg
                        scope.launch {
                            yawAnim.animateTo(
                                targetValue = initialYawDeg,
                                animationSpec = spring(dampingRatio = 0.65f, stiffness = 260f)
                            )
                            jellyScaleY.snapTo(0.92f)
                            jellyScaleY.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 340f))
                        }
                    }
                )
            }
    } else {
        Modifier
    }

    val isHiddenSilhouette = lockedSilhouette || (mysteryPreview && stage < 5)
    val figurineColorFilter = remember(isHiddenSilhouette, stage, spec.accentColor) {
        when {
            isHiddenSilhouette -> ColorFilter.tint(
                color = spec.accentColor.copy(alpha = if (lockedSilhouette) 0.34f else 0.44f),
                blendMode = BlendMode.SrcIn
            )
            stage == 0 -> ColorFilter.tint(
                color = spec.accentColor.copy(alpha = 0.42f),
                blendMode = BlendMode.SrcIn
            )
            stage < 5 -> {
                val sat = 0.36f + stage * 0.15f
                val matrix = ColorMatrix().apply { setToSaturation(sat) }
                ColorFilter.colorMatrix(matrix)
            }
            else -> null
        }
    }

    val figurineAlpha = when {
        lockedSilhouette -> 0.42f
        mysteryPreview && stage < 5 -> 0.46f + stage * 0.08f
        stage == 0 -> 0.50f
        stage == 1 -> 0.70f
        stage == 2 -> 0.80f
        stage == 3 -> 0.89f
        stage == 4 -> 0.96f
        else -> 1f
    }

    val figurineBaseScale = when {
        lockedSilhouette -> 0.86f
        stage == 0 -> 0.80f
        stage == 1 -> 0.85f
        stage == 2 -> 0.90f
        stage == 3 -> 0.95f
        stage == 4 -> 0.99f
        else -> 1.02f
    }

    // Subtle organic breathing + head sway
    val breathScaleY = if (liveMotionActive) 1f + breathPhase * 0.032f else 1f
    val breathScaleX = if (liveMotionActive) 1f - breathPhase * 0.016f else 1f
    val idleTiltZ = if (liveMotionActive) swayPhase * 2.6f else 0f
    val floatLiftPx = if (liveMotionActive) -breathPhase * 3.8f * density else 0f

    Box(
        modifier = modifier
            .size(size)
            .then(gestureModifier),
        contentAlignment = Alignment.Center
    ) {
        // 1. Background 3D Pedestal, Master Gold Aura, Dynamic Shadow & Rear Orbiting Crystals
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w * 0.5f
            val cy = h * 0.54f
            val unitScale = minOf(w, h) * 0.46f * ((jellyScaleX.value + jellyScaleY.value) * 0.5f)
            val floatY = if (liveMotionActive) breathPhase * 0.028f else 0f

            // Studio radial glow (extra golden aura for ★2 / ★3 master editions!)
            val outerGlow = if (clampedStar >= 2 && !isHiddenSilhouette) Color(0xFFFDE047) else spec.glowColor
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        outerGlow.copy(alpha = if (lockedSilhouette) 0.14f else 0.36f + breathPhase * 0.08f),
                        spec.accentColor.copy(alpha = if (stage >= 5 && !lockedSilhouette) 0.18f else 0.06f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy * 0.92f),
                    radius = minOf(w, h) * 0.50f
                ),
                radius = minOf(w, h) * 0.50f,
                center = Offset(cx, cy * 0.92f)
            )

            // Soft falling background snow particles (gentle live depth)
            if (liveMotionActive) {
                for (i in 0 until 7) {
                    val phase = (snowPhase + i * 0.143f) % 1f
                    val sx = w * (0.12f + ((i * 37) % 76) / 100f) + sin(phase * 2f * PI.toFloat() + i) * w * 0.03f
                    val sy = h * (0.06f + phase * 0.78f)
                    val aSnow = sin(phase * PI.toFloat()).coerceIn(0f, 1f) * 0.55f
                    drawCircle(
                        color = Color.White.copy(alpha = aSnow),
                        radius = (1.6f + (i % 3) * 0.9f) * density,
                        center = Offset(sx, sy)
                    )
                }
            }

            // 3D projection helpers
            val yawRad = (effectiveYaw * PI / 180.0).toFloat()
            val pitchRad = (pitchDeg * PI / 180.0).toFloat()
            val cosY = cos(yawRad)
            val sinY = sin(yawRad)
            val cosX = cos(pitchRad)
            val sinX = sin(pitchRad)
            val cameraDist = 3.4f

            fun transform(p: Vec3): Triple<Offset, Float, Float> {
                val x1 = p.x * cosY + p.z * sinY
                val z1 = -p.x * sinY + p.z * cosY
                val y2 = (p.y + floatY) * cosX - z1 * sinX
                val z2 = (p.y + floatY) * sinX + z1 * cosX
                val persp = cameraDist / (cameraDist - z2).coerceAtLeast(0.8f)
                return Triple(Offset(cx + x1 * unitScale * persp, cy - y2 * unitScale * persp), persp, z2)
            }

            // Dynamic ground contact shadow that breathes with jelly bounce & shifts opposite tilt
            val shadowScale = (1.0f - (jellyScaleY.value - 1f) * 0.45f).coerceIn(0.82f, 1.15f)
            val shadowOffsetX = -sin(yawRad) * w * 0.035f
            val shadowOffsetY = h * 0.34f + sin(pitchRad) * h * 0.025f
            val shadowRx = w * 0.31f * shadowScale
            val shadowRy = h * 0.072f * shadowScale
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = if (lockedSilhouette) 0.12f else 0.24f),
                        Color.Transparent
                    ),
                    center = Offset(cx + shadowOffsetX, cy + shadowOffsetY),
                    radius = shadowRx
                ),
                topLeft = Offset(cx + shadowOffsetX - shadowRx, cy + shadowOffsetY - shadowRy),
                size = androidx.compose.ui.geometry.Size(shadowRx * 2f, shadowRy * 2f)
            )

            val rearPrims = mutableListOf<StagePrim3D>()
            val pedestalY = -0.74f
            val beadCount = 16
            for (i in 0 until beadCount) {
                val a = (i.toFloat() / beadCount) * (2f * PI.toFloat())
                val (pt, persp, z) = transform(Vec3(cos(a) * 0.62f, pedestalY, sin(a) * 0.62f))
                val isGoldBead = clampedStar >= 2 && !isHiddenSilhouette && i % 2 == 0
                val isAccentBead = stage >= 5 && !isHiddenSilhouette && i % 2 == 0
                rearPrims.add(
                    StagePrim3D.Bead(
                        depth = z,
                        screen = pt,
                        radiusPx = (if (isAccentBead) 0.056f else 0.046f) * unitScale * persp,
                        baseColor = when {
                            isGoldBead -> Color(0xFFFACC15)
                            isAccentBead -> spec.accentColor
                            else -> Color(0xFFE2E8F0)
                        },
                        highlightColor = Color.White,
                        shadowColor = when {
                            isGoldBead -> Color(0xFFA16207)
                            isAccentBead -> spec.accentDark
                            else -> Color(0xFF94A3B8)
                        },
                        alpha = if (lockedSilhouette) 0.55f else 0.90f
                    )
                )
            }

            // Orbiting starlight particles behind the figurine (z < 0)
            if (!lockedSilhouette && (stage == 0 || stage >= 3)) {
                val starCount = if (stage >= 5) 8 else 4
                for (i in 0 until starCount) {
                    val a = ((orbitAngle + i * (360f / starCount)) * PI / 180.0).toFloat()
                    val rOrb = 0.78f + (i % 2) * 0.10f
                    val yOrb = -0.35f + (i.toFloat() / starCount) * 1.10f + sin(a * 2f) * 0.07f
                    val (pt, persp, z) = transform(Vec3(cos(a) * rOrb, yOrb, sin(a) * rOrb))
                    if (z < 0f) {
                        rearPrims.add(
                            StagePrim3D.Star(
                                depth = z,
                                screen = pt,
                                radiusPx = (if (stage >= 5 && i % 2 == 0) 0.052f else 0.036f) * unitScale * persp,
                                color = if (stage >= 5 && i % 2 == 0) Color(0xFFFDE047) else spec.accentColor
                            )
                        )
                    }
                }
            }

            rearPrims.sortBy { it.depth }
            rearPrims.forEach { p ->
                when (p) {
                    is StagePrim3D.Bead -> drawPedestalBead(p)
                    is StagePrim3D.Star -> drawZodiacStarlight(p)
                }
            }
        }

        // 2. True 3D Perspective Figurine / Back Medallion with Organic Clay Breathing & Jelly Bounce
        Box(
            modifier = Modifier
                .fillMaxSize(0.84f)
                .graphicsLayer {
                    transformOrigin = TransformOrigin(0.5f, 0.94f)
                    cameraDistance = 12f * density
                    rotationY = cardRotY
                    rotationX = -pitchDeg * 0.78f
                    rotationZ = if (showingBack) 0f else (idleTiltZ + jellyTiltZ.value)
                    scaleX = figurineBaseScale * breathScaleX * jellyScaleX.value
                    scaleY = figurineBaseScale * breathScaleY * jellyScaleY.value
                    translationY = floatLiftPx
                },
            contentAlignment = Alignment.Center
        ) {
            if (!showingBack) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Image(
                        painter = painterResource(id = spec.drawableRes),
                        contentDescription = "Zodiac Snowman No.${spec.themeId}",
                        contentScale = ContentScale.Fit,
                        alpha = figurineAlpha,
                        colorFilter = figurineColorFilter,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Dynamic Eye-Gem Shimmer + Tilt Specular Gleam on revealed figurines
                    if (!isHiddenSilhouette && stage >= 3 && interactive) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            // Subtle rhythmic sparkle right over the belly IrisFit Eye Gem emblem
                            val gemCenter = Offset(this.size.width * 0.61f, this.size.height * 0.78f)
                            val gemRadius = this.size.minDimension * (0.085f + gemPulse * 0.035f)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.28f * gemPulse),
                                        spec.glowColor.copy(alpha = 0.22f * gemPulse),
                                        Color.Transparent
                                    ),
                                    center = gemCenter,
                                    radius = gemRadius
                                ),
                                radius = gemRadius,
                                center = gemCenter
                            )
                            if (stage >= 5) {
                                val gleamX = this.size.width * (0.5f + (cardRotY / 90f) * 0.42f)
                                val gleamY = this.size.height * (0.34f - (pitchDeg / 45f) * 0.22f)
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = 0.22f),
                                            spec.glowColor.copy(alpha = 0.09f),
                                            Color.Transparent
                                        ),
                                        center = Offset(gleamX, gleamY),
                                        radius = this.size.minDimension * 0.34f
                                    ),
                                    radius = this.size.minDimension * 0.34f,
                                    center = Offset(gleamX, gleamY)
                                )
                            }
                        }
                    }

                    // Mystery Blind-Box "?" Crest while growing Stage 0..4 before unboxing
                    if (mysteryPreview && stage < 5 && !lockedSilhouette) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "?",
                                fontSize = if (size < 120.dp) 18.sp else 28.sp,
                                fontWeight = FontWeight.Black,
                                color = spec.accentColor,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (lockedSilhouette) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .padding(6.dp)
                                    .size(if (size < 100.dp) 14.dp else 20.dp)
                            )
                        }
                    }
                }
            } else {
                // Back Hemisphere (>90° spin): Sculpted 3D Metallic Collector Edition Back Plaque
                ZodiacCollectorBackMedallion(
                    spec = spec,
                    stage = stage,
                    starLevel = clampedStar,
                    mysteryPreview = mysteryPreview && stage < 5,
                    tiltRatio = (cardRotY / 90f).coerceIn(-1f, 1f),
                    compact = size < 120.dp
                )
            }
        }

        // 3. Foreground Orbiting 3D Crystals + Tap Burst Sparkles (passing cleanly IN FRONT of the figurine!)
        if (!lockedSilhouette) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = this.size.width
                val h = this.size.height
                val cx = w * 0.5f
                val cy = h * 0.54f
                val unitScale = minOf(w, h) * 0.46f
                val floatY = if (liveMotionActive) breathPhase * 0.028f else 0f

                if (stage == 0 || stage >= 3) {
                    val yawRad = (effectiveYaw * PI / 180.0).toFloat()
                    val pitchRad = (pitchDeg * PI / 180.0).toFloat()
                    val cosY = cos(yawRad)
                    val sinY = sin(yawRad)
                    val cosX = cos(pitchRad)
                    val sinX = sin(pitchRad)
                    val cameraDist = 3.4f

                    val starCount = if (stage >= 5) 8 else 4
                    for (i in 0 until starCount) {
                        val a = ((orbitAngle + i * (360f / starCount)) * PI / 180.0).toFloat()
                        val rOrb = 0.78f + (i % 2) * 0.10f
                        val yOrb = -0.35f + (i.toFloat() / starCount) * 1.10f + sin(a * 2f) * 0.07f
                        val x1 = cos(a) * rOrb * cosY + sin(a) * rOrb * sinY
                        val z1 = -cos(a) * rOrb * sinY + sin(a) * rOrb * cosY
                        val y2 = (yOrb + floatY) * cosX - z1 * sinX
                        val z2 = (yOrb + floatY) * sinX + z1 * cosX
                        if (z2 >= 0f) {
                            val persp = cameraDist / (cameraDist - z2).coerceAtLeast(0.8f)
                            val pt = Offset(cx + x1 * unitScale * persp, cy - y2 * unitScale * persp)
                            drawZodiacStarlight(
                                StagePrim3D.Star(
                                    depth = z2,
                                    screen = pt,
                                    radiusPx = (if (stage >= 5 && i % 2 == 0) 0.056f else 0.038f) * unitScale * persp,
                                    color = if (stage >= 5 && i % 2 == 0) Color(0xFFFDE047) else spec.accentColor
                                )
                            )
                        }
                    }
                }

                // Radial Tap Jelly-Jump Sparkle Burst
                val bp = burstProgress.value
                if (bp < 0.99f) {
                    val fade = (1f - bp).coerceIn(0f, 1f)
                    val burstCount = 10
                    for (i in 0 until burstCount) {
                        val angle = (i.toFloat() / burstCount) * (2f * PI.toFloat()) + 0.3f
                        val dist = minOf(w, h) * (0.14f + bp * 0.34f)
                        val bx = cx + cos(angle) * dist
                        val by = cy * 0.94f + sin(angle) * dist - bp * h * 0.06f
                        val cBurst = if (i % 2 == 0) Color(0xFFFDE047) else spec.accentColor
                        drawZodiacStarlight(
                            StagePrim3D.Star(
                                depth = 1f,
                                screen = Offset(bx, by),
                                radiusPx = minOf(w, h) * 0.036f * fade,
                                color = cBurst.copy(alpha = fade)
                            )
                        )
                    }
                }
            }
        }

        // Top-Start ★1..★3 Star Badge for upgraded collector editions
        if (clampedStar >= 2 && !isHiddenSilhouette) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp),
                color = Color(0xFFFEF08A).copy(alpha = 0.92f),
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    repeat(clampedStar) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = Color(0xFFB45309),
                            modifier = Modifier.size(if (size < 100.dp) 10.dp else 13.dp)
                        )
                    }
                }
            }
        }

        if (show3DBadge && interactive) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ViewInAr,
                        contentDescription = null,
                        tint = spec.accentColor,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "360° 3D",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = spec.accentColor
                    )
                }
            }
        }
    }
}

@Composable
private fun ZodiacCollectorBackMedallion(
    spec: ZodiacSnowmanSpec,
    stage: Int,
    starLevel: Int,
    mysteryPreview: Boolean,
    tiltRatio: Float,
    compact: Boolean
) {
    Box(modifier = Modifier.fillMaxSize(0.86f), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = minOf(size.width, size.height) * 0.46f
            val c = center
            val rimColors = if (starLevel >= 2 && !mysteryPreview) {
                listOf(Color(0xFFFEF08A), Color(0xFFEAB308), Color(0xFFA16207), Color(0xFFFEF08A))
            } else {
                listOf(spec.glowColor, spec.accentColor, spec.accentDark, spec.glowColor)
            }
            drawCircle(
                brush = Brush.linearGradient(
                    colors = rimColors,
                    start = Offset(c.x - r + tiltRatio * r * 0.4f, c.y - r),
                    end = Offset(c.x + r + tiltRatio * r * 0.4f, c.y + r)
                ),
                radius = r,
                center = c
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFF8FAFC),
                        spec.glowColor.copy(alpha = 0.55f),
                        spec.accentDark.copy(alpha = 0.85f)
                    ),
                    center = Offset(c.x - r * 0.25f + tiltRatio * r * 0.25f, c.y - r * 0.25f),
                    radius = r * 1.15f
                ),
                radius = r * 0.88f,
                center = c
            )
            drawCircle(
                color = spec.accentColor.copy(alpha = 0.7f),
                radius = r * 0.76f,
                center = c,
                style = Stroke(width = 2.dp.toPx())
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "IRISFIT",
                fontSize = if (compact) 8.sp else 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.6.sp,
                color = spec.accentDark
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (mysteryPreview) "No.??" else String.format(Locale.US, "No.%02d", spec.themeId),
                fontSize = if (compact) 14.sp else 24.sp,
                fontWeight = FontWeight.Black,
                color = spec.accentDark
            )
            if (!compact) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (mysteryPreview) "MYSTERY · ${stage}/5" else "12 ZODIAC · ★$starLevel",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = spec.accentDark.copy(alpha = 0.78f)
                )
            }
        }
    }
}

private fun DrawScope.drawPedestalBead(s: StagePrim3D.Bead) {
    val r = s.radiusPx.coerceAtLeast(1.5f)
    val lightOffset = Offset(s.screen.x - r * 0.32f, s.screen.y - r * 0.34f)
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.0f to s.highlightColor.copy(alpha = s.alpha),
                0.50f to s.baseColor.copy(alpha = s.alpha),
                1.0f to s.shadowColor.copy(alpha = s.alpha)
            ),
            center = lightOffset,
            radius = r * 1.45f
        ),
        radius = r,
        center = s.screen
    )
}

private fun DrawScope.drawZodiacStarlight(star: StagePrim3D.Star) {
    val r = star.radiusPx.coerceAtLeast(2f)
    val c = star.screen
    drawCircle(color = star.color.copy(alpha = 0.24f), radius = r * 1.55f, center = c)
    drawLine(
        color = star.color,
        start = Offset(c.x - r, c.y),
        end = Offset(c.x + r, c.y),
        strokeWidth = (r * 0.30f).coerceAtLeast(1.4f),
        cap = StrokeCap.Round
    )
    drawLine(
        color = star.color,
        start = Offset(c.x, c.y - r),
        end = Offset(c.x, c.y + r),
        strokeWidth = (r * 0.30f).coerceAtLeast(1.4f),
        cap = StrokeCap.Round
    )
    drawCircle(color = Color.White, radius = r * 0.30f, center = c)
}

@Preview(name = "12 Zodiac Live Motion Showcase")
@Composable
private fun ZodiacSnowmanShowcasePreview() {
    MaterialTheme {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(12.dp)) {
            Snowman3DInteractiveCanvas(progressStage = 5, themeId = 3, starLevel = 2, size = 180.dp)
            Snowman3DInteractiveCanvas(progressStage = 3, themeId = 5, mysteryPreview = true, size = 180.dp)
        }
    }
}
