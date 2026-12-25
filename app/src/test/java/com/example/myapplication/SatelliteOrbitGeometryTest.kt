package com.example.myapplication

import com.example.myapplication.ui.SatelliteOrbitGeometry
import com.example.myapplication.ui.pursuitPlanetLocalizationKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.sqrt

class SatelliteOrbitGeometryTest {
    @Test fun pursuitModesMapToRequestedPlanetOrder() {
        assertEquals(
            listOf(
                "pursuit_planet_earth",
                "pursuit_planet_jupiter",
                "pursuit_planet_saturn",
                "pursuit_planet_venus"
            ),
            (0..3).map(::pursuitPlanetLocalizationKey)
        )
    }

    @Test fun allFourOrbitModesHaveDistinctBoundedPaths() {
        val signatures = (0..3).map { mode ->
            (0..15).map { sample ->
                val angle = sample * SatelliteOrbitGeometry.TWO_PI / 16f
                val point = SatelliteOrbitGeometry.position(mode, angle)
                assertTrue(point.x in -1.2f..1.2f)
                assertTrue(point.y in -0.8f..0.8f)
                assertTrue(point.z in -0.5f..0.5f)
                (point.x * 1000).toInt() to (point.y * 1000).toInt()
            }
        }
        assertEquals(4, signatures.distinct().size)
    }

    @Test fun projectedSatellitesStayInsideOrbitCanvasAndRepeat() {
        val width = 900f
        val height = 600f
        (0..3).forEach { mode ->
            (0..360).step(15).forEach { degrees ->
                val angle = Math.toRadians(degrees.toDouble()).toFloat()
                val point = SatelliteOrbitGeometry.project(mode, angle, width, height)
                assertTrue(point.x in width * 0.08f..width * 0.92f)
                assertTrue(point.y in height * 0.08f..height * 0.92f)
            }
            val start = SatelliteOrbitGeometry.project(mode, 0.37f, width, height)
            val end = SatelliteOrbitGeometry.project(
                mode,
                0.37f + SatelliteOrbitGeometry.TWO_PI,
                width,
                height
            )
            assertTrue(abs(start.x - end.x) < 0.01f)
            assertTrue(abs(start.y - end.y) < 0.01f)
        }
    }

    @Test fun smoothSCurveHasNoSharpTurnsOrJumps() {
        val samples = 360
        val points = (0..samples).map { sample ->
            SatelliteOrbitGeometry.position(
                mode = 3,
                angle = sample * SatelliteOrbitGeometry.TWO_PI / samples
            )
        }

        assertTrue(abs(points.first().x - points.last().x) < 0.001f)
        assertTrue(abs(points.first().y - points.last().y) < 0.001f)
        assertTrue(abs(points.first().z - points.last().z) < 0.001f)
        points.zipWithNext().forEach { (start, end) ->
            val distance = sqrt(
                (end.x - start.x) * (end.x - start.x) +
                    (end.y - start.y) * (end.y - start.y) +
                    (end.z - start.z) * (end.z - start.z)
            )
            assertTrue("S-curve has an abrupt step: $distance", distance < 0.05f)
        }
    }

    @Test fun precisionTrackingModesMatchAdvertisedTrajectories() {
        val width = 1000f
        val height = 1600f
        val cx = width / 2f
        val cy = height / 2f

        // Mode 0 (Horizontal Infinity): spans both X and Y, wider along X than a flat line
        val m0 = (0..60).map { com.example.myapplication.ui.PrecisionTrackingGeometry.calculatePosition(0, 1, it * 100_000_000L, width, height) }
        assertTrue(m0.maxOf { it.x } - m0.minOf { it.x } > 500f)
        assertTrue(m0.maxOf { it.y } - m0.minOf { it.y } > 300f)

        // Mode 1 (Vertical Figure-8): spans tall vertical Y and horizontal loops
        val m1 = (0..60).map { com.example.myapplication.ui.PrecisionTrackingGeometry.calculatePosition(1, 1, it * 100_000_000L, width, height) }
        assertTrue(m1.maxOf { it.y } - m1.minOf { it.y } > 800f)
        assertTrue(m1.maxOf { it.x } - m1.minOf { it.x } > 300f)

        // Mode 2 (360° Circle): constant radius from center
        val m2 = (0..60).map { com.example.myapplication.ui.PrecisionTrackingGeometry.calculatePosition(2, 1, it * 100_000_000L, width, height) }
        val radii = m2.map { sqrt((it.x - cx) * (it.x - cx) + (it.y - cy) * (it.y - cy)) }
        assertTrue("Circle radius should remain constant", (radii.max() - radii.min()) < 1.5f)
        assertTrue("Circle radius should be substantial", radii.first() > 250f)

        // Mode 3 (Gentle S-Curve): sweeps full X with smooth Y oscillation
        val m3 = (0..64).map { com.example.myapplication.ui.PrecisionTrackingGeometry.calculatePosition(3, 1, it * 100_000_000L, width, height) }
        assertTrue(m3.maxOf { it.x } - m3.minOf { it.x } > 500f)
        assertTrue(m3.maxOf { it.y } - m3.minOf { it.y } > 500f)
    }

    @Test fun allEightPrecisionTrackingModesStayBoundedAndDistinct() {
        val width = 1000f
        val height = 1600f
        val signatures = (0..7).map { mode ->
            val pts = (0..80).map { step ->
                com.example.myapplication.ui.PrecisionTrackingGeometry.calculatePosition(
                    mode = mode,
                    level = 2,
                    elapsedNanos = step * 120_000_000L,
                    width = width,
                    height = height
                )
            }
            pts.forEach { p ->
                assertTrue("mode $mode x out of bounds: ${p.x}", p.x in 0f..width)
                assertTrue("mode $mode y out of bounds: ${p.y}", p.y in 0f..height)
            }
            pts.take(20).map { (it.x.toInt() / 10) to (it.y.toInt() / 10) }
        }
        assertEquals(8, signatures.distinct().size)
    }
}
