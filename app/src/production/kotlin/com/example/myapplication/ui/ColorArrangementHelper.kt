package com.example.myapplication.ui

/**
 * Pure-Kotlin model & scoring for Step 5's mini Farnsworth D-15 "색상 배열" mode.
 *
 * A tap-only ordering check: one fixed muted-blue anchor cap, then 8 shuffled pastel hue caps
 * that follow a gentle perceptual arc (teal → aqua → mint → sage → olive → amber → coral → rose).
 * No Android/Compose types live here so the scoring stays easy to unit test on the JVM.
 */
internal enum class ColorArrangementTier(val status: String) {
    STABLE("good"),
    SOME_CONFUSION("care"),
    RECHECK("care")
}

internal data class ColorArrangementScore(
    val correctTransitions: Int,
    val totalTransitions: Int,
    val misplacedCount: Int,
    val inversions: Int,
    val tier: ColorArrangementTier
)

internal object ColorArrangementHelper {

    const val CAP_COUNT = 8

    /** Fixed muted blue-teal reference cap shown at the start of the row. */
    const val ANCHOR_ARGB: Int = 0xFF4F7CAC.toInt()

    /**
     * Reference order of the 8 hue caps. Hues descend along a smooth arc and adjacent
     * steps sit about 19–35 ΔE apart (CIE Lab), so neighbours are distinguishable to
     * typical color vision while hue-confusion slips (e.g. mint/sage swap) still show up.
     */
    val REFERENCE_ARGB: List<Int> = listOf(
        0xFF3BADC4.toInt(), // 1 teal
        0xFF57C7BC.toInt(), // 2 aqua
        0xFF6AC896.toInt(), // 3 mint
        0xFF70BB68.toInt(), // 4 sage
        0xFF9BBD4C.toInt(), // 5 olive
        0xFFE1C247.toInt(), // 6 amber
        0xFFE29B65.toInt(), // 7 coral
        0xFFD77582.toInt()  // 8 rose
    )

    /**
     * Deterministic shuffled pool of cap indices (0..7) for a session seed.
     * The same seed always yields the same pool, and the pool never starts already solved.
     */
    fun shuffledPool(seed: Long): List<Int> {
        var attempt = seed
        repeat(64) {
            val perm = (0 until CAP_COUNT).shuffled(java.util.Random(attempt))
            val alreadySolved = perm.indices.all { perm[it] == it }
            if (!alreadySolved) return perm
            attempt += 7919L
        }
        return listOf(4, 1, 6, 2, 7, 0, 5, 3)
    }

    /** Caps still waiting in the pool, keeping the shuffled pool order. */
    fun remainingPool(pool: List<Int>, placed: List<Int>): List<Int> = pool.filterNot { it in placed }

    fun isComplete(placed: List<Int>): Boolean =
        placed.size == CAP_COUNT &&
            placed.toSet().size == CAP_COUNT &&
            placed.all { it in 0 until CAP_COUNT }

    /**
     * Scores a completed user arrangement (cap indices in slot order).
     *
     * Transitions are anchor → slot 1, slot 1 → slot 2, … slot 7 → slot 8 (8 in total).
     * A transition counts when the cap and the step before it both sit in reference order.
     * Tiers: 8 correct → STABLE, 5..7 → SOME_CONFUSION, 0..4 → RECHECK.
     */
    fun score(placed: List<Int>): ColorArrangementScore {
        val total = CAP_COUNT
        if (!isComplete(placed)) {
            return ColorArrangementScore(
                correctTransitions = 0,
                totalTransitions = total,
                misplacedCount = placed.size,
                inversions = 0,
                tier = ColorArrangementTier.RECHECK
            )
        }
        var correct = 0
        for (i in 0 until CAP_COUNT) {
            val hereMatches = placed[i] == i
            val prevMatches = i == 0 || placed[i - 1] == i - 1
            if (hereMatches && prevMatches) correct += 1
        }
        val misplaced = placed.indices.count { placed[it] != it }
        var inversions = 0
        for (i in 0 until CAP_COUNT) {
            for (j in i + 1 until CAP_COUNT) {
                if (placed[i] > placed[j]) inversions += 1
            }
        }
        val tier = when {
            correct == total -> ColorArrangementTier.STABLE
            correct >= 5 -> ColorArrangementTier.SOME_CONFUSION
            else -> ColorArrangementTier.RECHECK
        }
        return ColorArrangementScore(
            correctTransitions = correct,
            totalTransitions = total,
            misplacedCount = misplaced,
            inversions = inversions,
            tier = tier
        )
    }
}
