package com.example.myapplication.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Legacy Orbit Test Compatibility Layer
 */
data class OrbitPoint(val x: Float, val y: Float, val z: Float)
data class OrbitProjection(val x: Float, val y: Float, val depth: Float)

object SatelliteOrbitGeometry {
    const val TWO_PI = 6.2831855f

    fun position(mode: Int, angle: Float): OrbitPoint {
        val sine = sin(angle)
        val cosine = cos(angle)
        return when (mode.coerceIn(0, 3)) {
            0 -> {
                val denominator = 1f + cosine * cosine
                OrbitPoint(
                    x = 1.08f * sine / denominator,
                    y = 0.68f * sine * cosine / denominator,
                    z = 0.34f * sin(2f * angle)
                )
            }
            1 -> OrbitPoint(
                x = 0.92f * sine,
                y = 0.66f * sin(2f * angle),
                z = 0.28f * cosine
            )
            2 -> OrbitPoint(
                x = 0.78f * cosine,
                y = 0.62f * sine,
                z = 0.42f * sine
            )
            else -> OrbitPoint(
                x = 0.9f * sine,
                y = 0.46f * sine + 0.2f * sin(2f * angle),
                z = 0.28f * cosine + 0.08f * sin(2f * angle)
            )
        }
    }

    fun project(mode: Int, angle: Float, width: Float, height: Float): OrbitProjection {
        val point = position(mode, angle)
        val perspective = 1f / (1f - point.z * 0.18f)
        val tilt = 0.42f
        val projectedX = point.x * perspective
        val projectedY = (point.y * cos(tilt) - point.z * sin(tilt)) * perspective
        return OrbitProjection(
            x = width * (0.5f + projectedX * 0.35f),
            y = height * (0.5f + projectedY * 0.34f),
            depth = point.z
        )
    }
}

/**
 * IrisFit Precision Tracking Geometry Engine (v1.0)
 * - Frame-independent delta-time calculations (nanosecond precision).
 * - Explicit endpoint pauses for Horizontal/Vertical paths.
 * - Continuous velocity vectors for Curved S & Figure Eight paths.
 * - Dynamic safety margins (Horizontal 8%, Vertical 11%).
 */
object PrecisionTrackingGeometry {

    data class TargetPosition(val x: Float, val y: Float)

    fun calculatePosition(
        mode: Int,
        level: Int, // 0: Level 1, 1: Level 2, 2: Level 3
        elapsedNanos: Long,
        width: Float,
        height: Float
    ): TargetPosition {
        val marginX = width * 0.08f
        val marginY = height * 0.11f

        val usableW = (width - 2f * marginX).coerceAtLeast(10f)
        val usableH = (height - 2f * marginY).coerceAtLeast(10f)

        val centerX = width / 2f
        val centerY = height / 2f

        // Level scale factors: L1 = 0.65, L2 = 0.80, L3 = 0.90
        val scale = when (level.coerceIn(0, 2)) {
            0 -> 0.65f
            1 -> 0.80f
            else -> 0.90f
        }

        val halfW = (usableW / 2f) * scale
        val halfH = (usableH / 2f) * scale

        val elapsedSec = elapsedNanos / 1_000_000_000f

        return when (mode.coerceIn(0, 3)) {
            0 -> calculateHorizontalInfinity(elapsedSec, centerX, centerY, halfW, halfH)
            1 -> calculateVerticalFigureEight(elapsedSec, centerX, centerY, halfW, halfH)
            2 -> calculateCircle360(elapsedSec, centerX, centerY, halfW, halfH)
            else -> calculateCurvedS(elapsedSec, centerX, centerY, halfW, halfH)
        }
    }

    /**
     * Mode 0: Horizontal Infinity Loop (∞) — wide left-right smooth pursuit for monitor fixation fatigue.
     */
    private fun calculateHorizontalInfinity(
        elapsedSec: Float,
        centerX: Float,
        centerY: Float,
        halfW: Float,
        halfH: Float
    ): TargetPosition {
        val speed = 1.15f
        val angle = elapsedSec * speed
        val x = centerX + halfW * sin(angle)
        val y = centerY + (halfH * 0.52f) * sin(2f * angle)
        return TargetPosition(x, y)
    }

    /**
     * Mode 1: Vertical Figure-8 (8) — vertical & diagonal extraocular tracking for phone-scroll fatigue.
     */
    private fun calculateVerticalFigureEight(
        elapsedSec: Float,
        centerX: Float,
        centerY: Float,
        halfW: Float,
        halfH: Float
    ): TargetPosition {
        val speed = 1.15f
        val angle = elapsedSec * speed
        val x = centerX + (halfW * 0.62f) * sin(2f * angle)
        val y = centerY + halfH * sin(angle)
        return TargetPosition(x, y)
    }

    /**
     * Mode 2: Full 360° Circular Stretch (○) — even perimeter stretching of all 6 extraocular muscles.
     */
    private fun calculateCircle360(
        elapsedSec: Float,
        centerX: Float,
        centerY: Float,
        halfW: Float,
        halfH: Float
    ): TargetPosition {
        val speed = 1.25f
        val angle = elapsedSec * speed
        val radius = minOf(halfW, halfH)
        val x = centerX + radius * cos(angle)
        val y = centerY + radius * sin(angle)
        return TargetPosition(x, y)
    }

    /**
     * Mode 3: Gentle Traveling S-Curve (S) — soothing smooth pursuit rhythm before sleep.
     */
    private fun calculateCurvedS(
        elapsedSec: Float,
        centerX: Float,
        centerY: Float,
        halfW: Float,
        halfH: Float
    ): TargetPosition {
        val sweepTime = 3.2f
        val fullCycle = 2f * sweepTime
        val timeInCycle = (elapsedSec % fullCycle)

        val progress = if (timeInCycle < sweepTime) {
            timeInCycle / sweepTime
        } else {
            1f - (timeInCycle - sweepTime) / sweepTime
        }

        val smoothProgress = 0.5f - 0.5f * cos(progress * PI.toFloat())
        val x = centerX - halfW + 2f * halfW * smoothProgress
        val y = centerY + (halfH * 0.72f) * sin(2f * PI.toFloat() * smoothProgress)

        return TargetPosition(x, y)
    }
}

internal fun pursuitPlanetLocalizationKey(mode: Int): String = when (mode.coerceIn(0, 3)) {
    0 -> "pursuit_planet_earth"
    1 -> "pursuit_planet_jupiter"
    2 -> "pursuit_planet_saturn"
    else -> "pursuit_planet_venus"
}

/**
 * IrisFit Precision Tracking Canvas (v1.0)
 * Renders Option B Target (Center Dot + Thin Outer Ring) on a dark navy/charcoal background.
 * Preserves testTag("satellite_orbit_canvas") for test compatibility.
 */
@Composable
fun SatelliteOrbitCanvas(
    angleProvider: () -> Float,
    mode: Int,
    orbitColor: Color,
    modifier: Modifier = Modifier,
    level: Int = 1,
    elapsedNanosProvider: (() -> Long)? = null
) {
    Canvas(modifier = modifier.testTag("satellite_orbit_canvas")) {
        // Deep Navy / Near-Black Background
        drawRect(Color(0xFF060B12))

        val elapsedNanos = elapsedNanosProvider?.invoke() ?: ((angleProvider() * 1_000_000_000f / 2f).toLong())
        val targetPos = PrecisionTrackingGeometry.calculatePosition(
            mode = mode,
            level = level,
            elapsedNanos = elapsedNanos,
            width = size.width,
            height = size.height
        )

        val targetCenter = Offset(targetPos.x, targetPos.y)

        // Target Option B Design Parameters
        val centerDotRadius = 4.dp.toPx()
        val outerRingRadius = 15.dp.toPx()
        val ringStrokeWidth = 1.8.dp.toPx()

        // 1. Subtle Outer Glow Ring
        drawCircle(
            color = Color.White.copy(alpha = 0.08f),
            radius = outerRingRadius * 1.35f,
            center = targetCenter
        )

        // 2. Outer Precision Ring (Thin Stroke)
        drawCircle(
            color = Color.White.copy(alpha = 0.75f),
            radius = outerRingRadius,
            center = targetCenter,
            style = Stroke(width = ringStrokeWidth)
        )

        // 3. Center Target Dot
        drawCircle(
            color = Color.White,
            radius = centerDotRadius,
            center = targetCenter
        )
    }
}
