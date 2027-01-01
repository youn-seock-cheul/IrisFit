package com.example.myapplication

import com.example.myapplication.data.WalkingStepTracker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WalkingStepTrackerTest {

    @Test fun oneOrTwoStepsDoNotTriggerWalking() {
        val tracker = WalkingStepTracker()
        assertFalse(tracker.onStep(1_000L))
        assertFalse(tracker.onStep(1_500L))
        assertFalse(tracker.isWalking(1_600L))
    }

    @Test fun twoStepsThenLongPauseDoNotAccumulateAcrossWindows() {
        val tracker = WalkingStepTracker()
        assertFalse(tracker.onStep(0L))
        assertFalse(tracker.onStep(500L))
        assertFalse(tracker.isWalking(9_000L))

        // A single fresh step after the pause must not combine with stale steps from before it.
        assertFalse(tracker.onStep(9_500L))
        assertFalse(tracker.isWalking(9_600L))

        // Now the remaining two steps within the window finish the activation.
        assertFalse(tracker.onStep(10_000L))
        assertTrue(tracker.onStep(10_500L))
    }

    @Test fun threeStepsWithinWindowTriggerWalking() {
        val tracker = WalkingStepTracker()
        assertFalse(tracker.onStep(1_000L))
        assertFalse(tracker.onStep(1_500L))
        assertTrue(tracker.onStep(2_000L))
        assertTrue(tracker.isWalking(2_500L))
    }

    @Test fun slowStepsSpreadBeyondWindowDoNotTriggerWalking() {
        val tracker = WalkingStepTracker()
        assertFalse(tracker.onStep(0L))
        assertFalse(tracker.onStep(4_000L))
        // 0L has aged out by 9_000L, leaving only 2 steps inside the window.
        assertFalse(tracker.onStep(9_000L))
        assertFalse(tracker.isWalking(9_500L))
    }

    @Test fun walkingExpiresAfterEightSecondsOfInactivity() {
        val tracker = WalkingStepTracker()
        tracker.onStep(1_000L)
        tracker.onStep(1_500L)
        assertTrue(tracker.onStep(2_000L))

        // Still walking right at the boundary, then melts back the moment 8s passes.
        assertTrue(tracker.isWalking(9_999L))
        assertTrue(tracker.isWalking(10_000L))
        assertFalse(tracker.isWalking(10_001L))
    }

    @Test fun continuousStepsKeepWalkingAliveAcrossWindows() {
        val tracker = WalkingStepTracker()
        var walking = false
        // One step every 2 seconds: the first three trigger walking, later steps keep it on
        // well past the original 8s activation window.
        for (offset in 0 until 10) {
            walking = tracker.onStep(offset * 2_000L)
        }
        assertTrue(walking)
        assertTrue(tracker.isWalking(18_500L))
        // Stopping at 18_000L still expires 8s after the last step.
        assertFalse(tracker.isWalking(26_001L))
    }

    @Test fun newWalkRequiresThreeFreshStepsAfterPreviousWalkExpired() {
        val tracker = WalkingStepTracker()
        tracker.onStep(0L)
        tracker.onStep(500L)
        tracker.onStep(1_000L)
        assertFalse(tracker.isWalking(20_000L))

        // The old walking state is gone, so one fresh step alone must stay calm.
        assertFalse(tracker.onStep(25_000L))
        assertTrue(tracker.isWalking(25_000L).not())
        assertEquals(0L, tracker.remainingWalkingMs(25_000L))
    }

    @Test fun resetClearsStepsAndWalkingState() {
        val tracker = WalkingStepTracker()
        tracker.onStep(1_000L)
        tracker.onStep(1_500L)
        assertTrue(tracker.onStep(2_000L))
        assertTrue(tracker.isWalking(2_100L))

        tracker.reset()
        assertFalse(tracker.isWalking(2_200L))
        // After reset it takes three fresh steps again.
        assertFalse(tracker.onStep(2_300L))
        assertFalse(tracker.onStep(2_400L))
        assertTrue(tracker.onStep(2_500L))
    }

    @Test fun backwardsClockJumpIsHandledSafely() {
        val tracker = WalkingStepTracker()
        tracker.onStep(10_000L)
        tracker.onStep(10_500L)
        assertTrue(tracker.onStep(11_000L))

        // Clock jumps backwards: stale future samples are discarded instead of sticking the tint on.
        assertFalse(tracker.isWalking(5_000L))
        assertFalse(tracker.isWalking(10_000L))

        // A fresh walk after the jump behaves normally.
        assertFalse(tracker.onStep(5_100L))
        assertFalse(tracker.onStep(5_600L))
        assertTrue(tracker.onStep(6_100L))
        assertTrue(tracker.isWalking(6_200L))
    }

    @Test fun remainingWalkingMsCountsDownFromLastStep() {
        val tracker = WalkingStepTracker()
        tracker.onStep(1_000L)
        tracker.onStep(1_500L)
        tracker.onStep(2_000L)

        assertEquals(8_000L, tracker.remainingWalkingMs(2_000L))
        assertEquals(4_000L, tracker.remainingWalkingMs(6_000L))
        assertEquals(1L, tracker.remainingWalkingMs(9_999L))
        assertEquals(0L, tracker.remainingWalkingMs(10_001L))
    }

    @Test fun burstOfStepsInsideWindowTriggersAndStaysWithinCap() {
        val tracker = WalkingStepTracker()
        // Many rapid steps (e.g. jogging) do not overflow the internal buffer or misbehave.
        var walking = false
        for (i in 0 until 200) {
            walking = tracker.onStep(1_000L + i * 100L)
        }
        assertTrue(walking)
        // Last step at 1_000 + 199 * 100 = 20_900; expires 8s later.
        assertTrue(tracker.isWalking(28_900L))
        assertFalse(tracker.isWalking(28_901L))
    }
}
