package com.example.myapplication

import com.example.myapplication.ui.ColorArrangementHelper
import com.example.myapplication.ui.ColorArrangementTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorArrangementHelperTest {

    private val perfect = listOf(0, 1, 2, 3, 4, 5, 6, 7)

    @Test
    fun paletteHasEightUniqueCapsAndDistinctAnchor() {
        val caps = ColorArrangementHelper.REFERENCE_ARGB
        assertEquals(ColorArrangementHelper.CAP_COUNT, caps.size)
        assertEquals(caps.size, caps.toSet().size)
        assertFalse(caps.contains(ColorArrangementHelper.ANCHOR_ARGB))
        caps.forEach { argb ->
            // Fully opaque ARGB colors
            assertEquals(0xFF, (argb ushr 24) and 0xFF)
        }
    }

    @Test
    fun perfectOrderGetsFullScoreAndBestStatus() {
        assertTrue(ColorArrangementHelper.isComplete(perfect))
        val score = ColorArrangementHelper.score(perfect)
        assertEquals(8, score.correctTransitions)
        assertEquals(8, score.totalTransitions)
        assertEquals(0, score.misplacedCount)
        assertEquals(0, score.inversions)
        assertEquals(ColorArrangementTier.STABLE, score.tier)
        assertEquals("good", score.tier.status)
    }

    @Test
    fun adjacentSwapLosesTransitionsAndFlagsSomeConfusion() {
        val swapped = listOf(0, 1, 3, 2, 4, 5, 6, 7)
        val score = ColorArrangementHelper.score(swapped)
        assertEquals(5, score.correctTransitions)
        assertEquals(2, score.misplacedCount)
        assertEquals(1, score.inversions)
        assertEquals(ColorArrangementTier.SOME_CONFUSION, score.tier)
        assertEquals("care", score.tier.status)
        assertTrue(score.correctTransitions < ColorArrangementHelper.score(perfect).correctTransitions)
    }

    @Test
    fun lastTwoSwappedStaysInSomeConfusionTier() {
        val score = ColorArrangementHelper.score(listOf(0, 1, 2, 3, 4, 5, 7, 6))
        assertEquals(6, score.correctTransitions)
        assertEquals(ColorArrangementTier.SOME_CONFUSION, score.tier)
    }

    @Test
    fun reversedOrderFlagsRecheck() {
        val reversed = perfect.reversed()
        val score = ColorArrangementHelper.score(reversed)
        assertEquals(0, score.correctTransitions)
        assertEquals(ColorArrangementTier.RECHECK, score.tier)
        assertEquals("care", score.tier.status)
        assertEquals(28, score.inversions)
    }

    @Test
    fun scrambledOrderFlagsRecheck() {
        val scrambled = listOf(4, 1, 6, 2, 7, 0, 5, 3)
        assertTrue(ColorArrangementHelper.isComplete(scrambled))
        val score = ColorArrangementHelper.score(scrambled)
        assertTrue("Expected < 5 transitions, got ${score.correctTransitions}", score.correctTransitions < 5)
        assertEquals(ColorArrangementTier.RECHECK, score.tier)
    }

    @Test
    fun incompleteOrDuplicateArrangementsAreNotComplete() {
        val partial = listOf(0, 1, 2)
        assertFalse(ColorArrangementHelper.isComplete(partial))
        assertEquals(ColorArrangementTier.RECHECK, ColorArrangementHelper.score(partial).tier)

        val duplicated = listOf(0, 1, 2, 3, 4, 5, 6, 6)
        assertFalse(ColorArrangementHelper.isComplete(duplicated))
        assertEquals(ColorArrangementTier.RECHECK, ColorArrangementHelper.score(duplicated).tier)
    }

    @Test
    fun shuffleIsDeterministicPerSeedAndNeverStartsSolved() {
        val a = ColorArrangementHelper.shuffledPool(42L)
        val b = ColorArrangementHelper.shuffledPool(42L)
        assertEquals(a, b)
        assertEquals(perfect.toSet(), a.toSet())
        assertNotEquals(perfect, a)

        val seeds = listOf(1L, 7L, 42L, 20270102L, 999999L)
        seeds.forEach { seed ->
            val pool = ColorArrangementHelper.shuffledPool(seed)
            assertEquals(ColorArrangementHelper.CAP_COUNT, pool.size)
            assertEquals(perfect.toSet(), pool.toSet())
            assertNotEquals("seed=$seed", perfect, pool)
        }
        assertNotEquals(ColorArrangementHelper.shuffledPool(1L), ColorArrangementHelper.shuffledPool(20270102L))
    }

    @Test
    fun remainingPoolKeepsPoolOrderAndDropsPlacedCaps() {
        val pool = ColorArrangementHelper.shuffledPool(7L)
        val placed = listOf(pool[2], pool[5])
        val remaining = ColorArrangementHelper.remainingPool(pool, placed)
        assertEquals(6, remaining.size)
        assertFalse(remaining.contains(pool[2]))
        assertFalse(remaining.contains(pool[5]))
        assertEquals(pool.filterNot { it == pool[2] || it == pool[5] }, remaining)
        assertTrue(ColorArrangementHelper.remainingPool(pool, perfect).isEmpty())
    }
}
