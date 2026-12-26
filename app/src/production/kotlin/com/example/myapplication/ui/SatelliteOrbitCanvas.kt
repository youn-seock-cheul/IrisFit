package com.example.myapplication.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlin.math.PI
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
 * IrisFit Precision Tracking Geometry Engine (v2.0 — 8 Extraocular Stretch Trajectories)
 */
object PrecisionTrackingGeometry {

    data class TargetPosition(val x: Float, val y: Float)

    fun calculatePosition(
        mode: Int,
        level: Int, // 0: 부드럽게, 1: 표준, 2: 넓게
        elapsedNanos: Long,
        width: Float,
        height: Float,
        reverse: Boolean = false
    ): TargetPosition {
        val marginX = width * 0.08f
        val marginY = height * 0.11f

        val usableW = (width - 2f * marginX).coerceAtLeast(10f)
        val usableH = (height - 2f * marginY).coerceAtLeast(10f)

        val centerX = width / 2f
        val centerY = height / 2f

        val scale = when (level.coerceIn(0, 2)) {
            0 -> 0.65f
            1 -> 0.80f
            else -> 0.90f
        }

        val halfW = (usableW / 2f) * scale
        val halfH = (usableH / 2f) * scale
        val elapsedSec = elapsedNanos / 1_000_000_000f

        return when (mode.coerceIn(0, 7)) {
            0 -> calculateHorizontalInfinity(elapsedSec, centerX, centerY, halfW, halfH, reverse)
            1 -> calculateVerticalFigureEight(elapsedSec, centerX, centerY, halfW, halfH, reverse)
            2 -> calculateBidirectionalCircle(elapsedSec, centerX, centerY, halfW, halfH, reverse)
            3 -> calculateCurvedS(elapsedSec, centerX, centerY, halfW, halfH, reverse)
            4 -> calculateDiagonalX(elapsedSec, centerX, centerY, halfW, halfH, reverse)
            5 -> calculateExpandingSpiral(elapsedSec, centerX, centerY, halfW, halfH, reverse)
            6 -> calculateFourPointJump(elapsedSec, centerX, centerY, halfW, halfH, reverse)
            else -> calculateDiamondCornerHold(elapsedSec, centerX, centerY, halfW, halfH, reverse)
        }
    }

    private fun easeCosine(t: Float): Float = 0.5f - 0.5f * cos(t.coerceIn(0f, 1f) * PI.toFloat())

    private fun calculateHorizontalInfinity(elapsedSec: Float, cx: Float, cy: Float, hw: Float, hh: Float, reverse: Boolean): TargetPosition {
        val angle = (if (reverse) -elapsedSec else elapsedSec) * 1.15f
        return TargetPosition(cx + hw * sin(angle), cy + (hh * 0.52f) * sin(2f * angle))
    }

    private fun calculateVerticalFigureEight(elapsedSec: Float, cx: Float, cy: Float, hw: Float, hh: Float, reverse: Boolean): TargetPosition {
        val angle = (if (reverse) -elapsedSec else elapsedSec) * 1.15f
        return TargetPosition(cx + (hw * 0.62f) * sin(2f * angle), cy + hh * sin(angle))
    }

    private fun calculateBidirectionalCircle(elapsedSec: Float, cx: Float, cy: Float, hw: Float, hh: Float, reverse: Boolean): TargetPosition {
        val cycleSec = elapsedSec % 20f
        val baseSec = if (cycleSec < 10f) cycleSec else (20f - cycleSec)
        val signedSec = if (reverse) -baseSec else baseSec
        val angle = signedSec * 1.25f
        val radius = minOf(hw, hh)
        return TargetPosition(cx + radius * cos(angle), cy + radius * sin(angle))
    }

    private fun calculateCurvedS(elapsedSec: Float, cx: Float, cy: Float, hw: Float, hh: Float, reverse: Boolean): TargetPosition {
        val sweepTime = 3.2f
        val fullCycle = 2f * sweepTime
        val t = elapsedSec % fullCycle
        val rawProgress = if (t < sweepTime) t / sweepTime else 1f - (t - sweepTime) / sweepTime
        val progress = if (reverse) 1f - rawProgress else rawProgress
        val sp = easeCosine(progress)
        return TargetPosition(cx - hw + 2f * hw * sp, cy + (hh * 0.72f) * sin(2f * PI.toFloat() * sp))
    }

    private fun calculateDiagonalX(elapsedSec: Float, cx: Float, cy: Float, hw: Float, hh: Float, reverse: Boolean): TargetPosition {
        val t = elapsedSec % 10f
        return if (t < 5f) {
            val raw = easeCosine(t / 5f)
            val u = if (reverse) 1f - raw else raw
            TargetPosition(cx - hw + 2f * hw * u, cy - hh + 2f * hh * u)
        } else {
            val raw = easeCosine((t - 5f) / 5f)
            val u = if (reverse) 1f - raw else raw
            TargetPosition(cx + hw - 2f * hw * u, cy - hh + 2f * hh * u)
        }
    }

    private fun calculateExpandingSpiral(elapsedSec: Float, cx: Float, cy: Float, hw: Float, hh: Float, reverse: Boolean): TargetPosition {
        val maxR = minOf(hw, hh)
        val rFactor = 0.22f + 0.78f * (0.5f - 0.5f * cos(elapsedSec * 0.7f))
        val angle = (if (reverse) -elapsedSec else elapsedSec) * 1.65f
        return TargetPosition(cx + maxR * rFactor * cos(angle), cy + maxR * rFactor * sin(angle))
    }

    private fun calculateFourPointJump(elapsedSec: Float, cx: Float, cy: Float, hw: Float, hh: Float, reverse: Boolean): TargetPosition {
        val slotSec = 1.4f
        val basePts = listOf(
            TargetPosition(cx - hw * 0.88f, cy - hh * 0.88f), // Top-Left
            TargetPosition(cx + hw * 0.88f, cy - hh * 0.88f), // Top-Right
            TargetPosition(cx + hw * 0.88f, cy + hh * 0.88f), // Bottom-Right
            TargetPosition(cx - hw * 0.88f, cy + hh * 0.88f)  // Bottom-Left
        )
        val pts = if (reverse) basePts.reversed() else basePts
        val idx = ((elapsedSec / slotSec).toInt()) % pts.size
        val prevIdx = (idx + pts.size - 1) % pts.size
        val local = elapsedSec % slotSec
        return if (local < 0.22f) {
            val u = easeCosine(local / 0.22f)
            TargetPosition(
                pts[prevIdx].x + (pts[idx].x - pts[prevIdx].x) * u,
                pts[prevIdx].y + (pts[idx].y - pts[prevIdx].y) * u
            )
        } else {
            pts[idx]
        }
    }

    private fun calculateDiamondCornerHold(elapsedSec: Float, cx: Float, cy: Float, hw: Float, hh: Float, reverse: Boolean): TargetPosition {
        val segSec = 1.8f
        val basePts = listOf(
            TargetPosition(cx, cy - hh),
            TargetPosition(cx + hw, cy),
            TargetPosition(cx, cy + hh),
            TargetPosition(cx - hw, cy)
        )
        val pts = if (reverse) basePts.reversed() else basePts
        val idx = ((elapsedSec / segSec).toInt()) % pts.size
        val nextIdx = (idx + 1) % pts.size
        val local = elapsedSec % segSec
        return if (local < 0.9f) {
            val u = easeCosine(local / 0.9f)
            TargetPosition(
                pts[idx].x + (pts[nextIdx].x - pts[idx].x) * u,
                pts[idx].y + (pts[nextIdx].y - pts[idx].y) * u
            )
        } else {
            pts[nextIdx]
        }
    }
}

internal fun pursuitPlanetLocalizationKey(mode: Int): String = when (mode.coerceIn(0, 7)) {
    0 -> "pursuit_planet_earth"
    1 -> "pursuit_planet_jupiter"
    2 -> "pursuit_planet_saturn"
    3 -> "pursuit_planet_venus"
    4 -> "pursuit_m4_title"
    5 -> "pursuit_m5_title"
    6 -> "pursuit_m6_title"
    else -> "pursuit_m7_title"
}

/**
 * IrisFit Precision Tracking Canvas (v2.0) — dynamically tinted by the active AppColorTone.
 */
@Composable
fun SatelliteOrbitCanvas(
    angleProvider: () -> Float,
    mode: Int,
    orbitColor: Color,
    modifier: Modifier = Modifier,
    level: Int = 1,
    reverse: Boolean = false,
    elapsedNanosProvider: (() -> Long)? = null
) {
    val bgTint = lerp(Color(0xFF060B12), orbitColor, 0.08f)
    Canvas(modifier = modifier.testTag("satellite_orbit_canvas")) {
        drawRect(bgTint)

        val elapsedNanos = elapsedNanosProvider?.invoke() ?: ((angleProvider() * 1_000_000_000f / 2f).toLong())
        val targetPos = PrecisionTrackingGeometry.calculatePosition(
            mode = mode,
            level = level,
            elapsedNanos = elapsedNanos,
            width = size.width,
            height = size.height,
            reverse = reverse
        )

        val targetCenter = Offset(targetPos.x, targetPos.y)
        val centerDotRadius = 4.5.dp.toPx()
        val outerRingRadius = 16.dp.toPx()

        // 1. Color-tone aura glow
        drawCircle(
            color = orbitColor.copy(alpha = 0.28f),
            radius = outerRingRadius * 1.65f,
            center = targetCenter
        )
        // 2. Crisp precision outer ring
        drawCircle(
            color = Color.White.copy(alpha = 0.82f),
            radius = outerRingRadius,
            center = targetCenter,
            style = Stroke(width = 1.9.dp.toPx())
        )
        // 3. Center dot
        drawCircle(
            color = Color.White,
            radius = centerDotRadius,
            center = targetCenter
        )
    }
}
