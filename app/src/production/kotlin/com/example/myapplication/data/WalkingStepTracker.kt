package com.example.myapplication.data

/**
 * Pure sliding-window tracker that turns discrete hardware step-detector events into a
 * "the user is walking right now" signal for the Dust Lumi overlay tint.
 *
 * - Walking starts once at least [minSteps] real steps arrive inside a trailing [windowMs] window.
 * - Once walking, the state stays on while steps keep arriving and expires [windowMs] after the
 *   last step (i.e. ~8 seconds of standing still melts the tint back to normal).
 * - The caller supplies timestamps (e.g. `SystemClock.elapsedRealtime()`), so this class has no
 *   Android dependencies and is fully unit-testable.
 */
class WalkingStepTracker(
    private val windowMs: Long = DEFAULT_WINDOW_MS,
    private val minSteps: Int = DEFAULT_MIN_STEPS
) {
    private val stepTimestamps = ArrayDeque<Long>()
    private var walkingActive = false

    /** Records one physical step at [nowMs] and returns whether the user is walking right now. */
    fun onStep(nowMs: Long): Boolean {
        val last = stepTimestamps.lastOrNull()
        if (last != null && nowMs < last) {
            // The time source jumped backwards; previous samples are stale, so start clean.
            reset()
        }
        prune(nowMs)
        if (walkingActive && stepTimestamps.isEmpty()) {
            // The previous walk already expired (more than windowMs passed without any step).
            walkingActive = false
        }
        stepTimestamps.addLast(nowMs)
        while (stepTimestamps.size > MAX_RETAINED_STEPS) {
            stepTimestamps.removeFirst()
        }
        // Everything retained is within windowMs of nowMs (prune ran first), so reaching
        // minSteps means at least minSteps steps happened inside the last windowMs.
        if (!walkingActive && stepTimestamps.size >= minSteps) {
            walkingActive = true
        }
        return isWalking(nowMs)
    }

    /**
     * True while walking: activated by [minSteps] steps inside [windowMs], and held until
     * [windowMs] has passed since the most recent step.
     */
    fun isWalking(nowMs: Long): Boolean {
        prune(nowMs)
        if (!walkingActive) return false
        val last = stepTimestamps.lastOrNull()
        if (last == null || nowMs - last > windowMs) {
            walkingActive = false
            stepTimestamps.clear()
            return false
        }
        return true
    }

    /** Milliseconds until walking expires if no further step arrives (0 when not walking). */
    fun remainingWalkingMs(nowMs: Long): Long {
        if (!isWalking(nowMs)) return 0L
        val last = stepTimestamps.lastOrNull() ?: return 0L
        return (last + windowMs - nowMs).coerceIn(0L, windowMs)
    }

    /** Clears all recorded steps and the walking state. */
    fun reset() {
        stepTimestamps.clear()
        walkingActive = false
    }

    private fun prune(nowMs: Long) {
        while (stepTimestamps.isNotEmpty()) {
            val oldest = stepTimestamps.first()
            if (nowMs < oldest || nowMs - oldest > windowMs) {
                stepTimestamps.removeFirst()
            } else {
                break
            }
        }
    }

    companion object {
        /** Sliding window for both activation and inactivity expiry. */
        const val DEFAULT_WINDOW_MS = 8_000L

        /** Real steps needed inside the window before a walk is recognized. */
        const val DEFAULT_MIN_STEPS = 3

        /** Defensive cap so a flood of events can never grow the buffer unbounded. */
        private const val MAX_RETAINED_STEPS = 32
    }
}
