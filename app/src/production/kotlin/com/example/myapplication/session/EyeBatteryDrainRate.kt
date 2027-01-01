package com.example.myapplication.session

import com.example.myapplication.R
import com.example.myapplication.data.DevicePose
import com.example.myapplication.data.ScreenTimeQueryResult

/**
 * User-facing eye battery drain-rate shown on the home battery card.
 *
 * Every state maps to behaviour the battery engine really applies:
 * - [PAUSED]      manual driving/mounted pause: no drain is charged (see [EyeBatteryDrainPause]).
 * - [RESTING]     DEVICE_FACE_DOWN: poseMinutes.faceDown recovers +0.25%/min.
 * - [SAVING]      DEVICE_FLAT: poseMinutes.flatOnDesk recovers +0.15%/min.
 * - [FAST]        DEVICE_TILTED charges an extra -0.50%/min, while a weighted foreground app
 *                 (video/game/social) or night-time usage (22:00-05:00, x1.25) inflates the
 *                 base drain that is already computed in ScreenUseWeighting.
 * - [NORMAL]      ordinary hand-held usage at the base 1.0%/15 min rate.
 */
enum class EyeBatteryDrainRate(val labelKey: String, val iconRes: Int) {
    PAUSED("drain_rate_paused", R.drawable.ic_ms_battery_saver),
    RESTING("drain_rate_resting", R.drawable.ic_pose_facedown),
    SAVING("drain_rate_saving", R.drawable.ic_pose_flat),
    NORMAL("drain_rate_normal", R.drawable.ic_goal_battery),
    FAST("drain_rate_fast", R.drawable.ic_ms_bolt);

    companion object {
        fun resolve(
            pose: DevicePose,
            screenTimeResult: ScreenTimeQueryResult?,
            hourOfDay: Int,
            drainPaused: Boolean
        ): EyeBatteryDrainRate {
            if (drainPaused) return PAUSED
            val weightedForeground =
                (screenTimeResult as? ScreenTimeQueryResult.Success)?.currentForegroundIsVideoOrGame == true
            val nightWeighted = hourOfDay >= 22 || hourOfDay < 5
            return when (pose) {
                DevicePose.DEVICE_FACE_DOWN -> RESTING
                DevicePose.DEVICE_FLAT -> if (weightedForeground) FAST else SAVING
                DevicePose.DEVICE_TILTED -> FAST
                DevicePose.HAND_HELD_ACTIVE -> if (weightedForeground || nightWeighted) FAST else NORMAL
            }
        }
    }
}

object EyeBatteryDrainPause {
    /**
     * Weighted screen minutes the battery engine should charge for today, excluding any
     * completed pause windows and, while paused, freezing at the pause-start snapshot.
     */
    fun effectiveWeightedMinutes(
        currentWeightedMinutes: Int,
        excludedWeightedMinutes: Int,
        pauseStartWeightedMinutes: Int,
        drainPaused: Boolean
    ): Int {
        val excluded = excludedWeightedMinutes.coerceAtLeast(0)
        return if (drainPaused) {
            (pauseStartWeightedMinutes.coerceAtLeast(0) - excluded).coerceAtLeast(0)
        } else {
            (currentWeightedMinutes.coerceAtLeast(0) - excluded).coerceAtLeast(0)
        }
    }
}
