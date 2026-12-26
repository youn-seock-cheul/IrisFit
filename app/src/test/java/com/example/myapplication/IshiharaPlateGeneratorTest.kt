package com.example.myapplication

import com.example.myapplication.ui.ColorPlatePool
import com.example.myapplication.ui.generatePseudoIsochromaticDots
import java.util.Random
import kotlin.math.hypot
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IshiharaPlateGeneratorTest {

    @Test
    fun allCandidateNumbersGenerateDenseNonOverlappingBoundarySeparatedDots() {
        ColorPlatePool.forEach { number ->
            val dots = generatePseudoIsochromaticDots(number, seed = number * 1009L + 7L)
            assertTrue("Expected >= 350 dots for $number, got ${dots.size}", dots.size >= 350)
            val figureCount = dots.count { it.isFigure }
            assertTrue("Expected >= 45 figure dots for $number, got $figureCount", figureCount >= 45)

            for (i in dots.indices) {
                val a = dots[i]
                for (j in i + 1 until dots.size) {
                    val b = dots[j]
                    val dist = hypot((a.nx - b.nx).toDouble(), (a.ny - b.ny).toDouble())
                    assertFalse(
                        "Dots $i and $j overlap for $number: dist=$dist, sumR=${a.nr + b.nr}",
                        dist < (a.nr + b.nr) - 1e-4
                    )
                }
            }
        }
    }

    @Test
    fun differentSeedsProduceDifferentSequencesAndLayouts() {
        val seqA = ColorPlatePool.shuffled(Random(11L)).take(3)
        val seqB = ColorPlatePool.shuffled(Random(99999L)).take(3)
        assertNotEquals("Different seeds should shuffle target selection", seqA, seqB)

        val dotsA = generatePseudoIsochromaticDots(8, seed = 101L)
        val dotsB = generatePseudoIsochromaticDots(8, seed = 202L)
        assertNotEquals("Different seeds should produce distinct dot layouts", dotsA.take(5), dotsB.take(5))
    }
}
