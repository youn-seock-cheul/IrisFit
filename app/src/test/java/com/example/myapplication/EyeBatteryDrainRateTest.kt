package com.example.myapplication

import com.example.myapplication.data.DevicePose
import com.example.myapplication.data.ScreenTimeQueryResult
import com.example.myapplication.session.EyeBatteryDrainPause
import com.example.myapplication.session.EyeBatteryDrainRate
import org.junit.Assert.assertEquals
import org.junit.Test

class EyeBatteryDrainRateTest {
    private val normalUsage = ScreenTimeQueryResult.Success(minutes = 100, weightedMinutes = 100)
    private val weightedForeground = ScreenTimeQueryResult.Success(
        minutes = 100,
        weightedMinutes = 125,
        currentForegroundIsVideoOrGame = true
    )

    @Test fun postureStatesMapToActualEngineDrainBehaviour() {
        assertEquals(
            EyeBatteryDrainRate.RESTING,
            EyeBatteryDrainRate.resolve(DevicePose.DEVICE_FACE_DOWN, normalUsage, 14, false)
        )
        assertEquals(
            EyeBatteryDrainRate.SAVING,
            EyeBatteryDrainRate.resolve(DevicePose.DEVICE_FLAT, normalUsage, 14, false)
        )
        assertEquals(
            EyeBatteryDrainRate.FAST,
            EyeBatteryDrainRate.resolve(DevicePose.DEVICE_TILTED, normalUsage, 14, false)
        )
        assertEquals(
            EyeBatteryDrainRate.NORMAL,
            EyeBatteryDrainRate.resolve(DevicePose.HAND_HELD_ACTIVE, normalUsage, 14, false)
        )
    }

    @Test fun weightedForegroundOrNightUsageShowsFastDrain() {
        assertEquals(
            EyeBatteryDrainRate.FAST,
            EyeBatteryDrainRate.resolve(DevicePose.HAND_HELD_ACTIVE, weightedForeground, 14, false)
        )
        assertEquals(
            EyeBatteryDrainRate.FAST,
            EyeBatteryDrainRate.resolve(DevicePose.HAND_HELD_ACTIVE, normalUsage, 22, false)
        )
        assertEquals(
            EyeBatteryDrainRate.FAST,
            EyeBatteryDrainRate.resolve(DevicePose.HAND_HELD_ACTIVE, normalUsage, 4, false)
        )
        assertEquals(
            EyeBatteryDrainRate.NORMAL,
            EyeBatteryDrainRate.resolve(DevicePose.HAND_HELD_ACTIVE, normalUsage, 21, false)
        )
        // A weighted foreground app blocks the +0.15%/min flat-on-desk recovery, so only fast drain remains.
        assertEquals(
            EyeBatteryDrainRate.FAST,
            EyeBatteryDrainRate.resolve(DevicePose.DEVICE_FLAT, weightedForeground, 14, false)
        )
    }

    @Test fun manualDrivingPauseOverridesEveryAutomaticState() {
        DevicePose.entries.forEach { pose ->
            assertEquals(
                EyeBatteryDrainRate.PAUSED,
                EyeBatteryDrainRate.resolve(pose, weightedForeground, 23, true)
            )
        }
    }

    @Test fun pausedWindowsAreExcludedFromWeightedScreenMinutes() {
        // Driving from weighted=100 to weighted=130 keeps the battery frozen at 100.
        assertEquals(
            100,
            EyeBatteryDrainPause.effectiveWeightedMinutes(
                currentWeightedMinutes = 130,
                excludedWeightedMinutes = 0,
                pauseStartWeightedMinutes = 100,
                drainPaused = true
            )
        )
        // After resuming, the 30 paused minutes stay excluded while new usage counts again.
        assertEquals(
            105,
            EyeBatteryDrainPause.effectiveWeightedMinutes(
                currentWeightedMinutes = 135,
                excludedWeightedMinutes = 30,
                pauseStartWeightedMinutes = 100,
                drainPaused = false
            )
        )
        assertEquals(
            0,
            EyeBatteryDrainPause.effectiveWeightedMinutes(
                currentWeightedMinutes = 10,
                excludedWeightedMinutes = 30,
                pauseStartWeightedMinutes = 100,
                drainPaused = false
            )
        )
    }
}
