package com.example.myapplication.session

import kotlin.math.roundToInt

data class HealthBatterySignals(
    val sleepMinutes: Int? = null,
    val deepSleepRatio: Float? = null,
    val steps: Long = 0L,
    val outdoorActivityMinutes: Int = 0,
    val heartRateBpm: Int? = null
)

data class PoseMinutes(
    val faceDown: Int = 0,    // 엎어둠: +0.25%/분 (안구 이완 및 피로 경감)
    val flatOnDesk: Int = 0,  // 책상 위 놓임: +0.15%/분 (천천히 회복)
    val handheld: Int = 0,    // 손에 쥐고 사용: -0.25%/분 (기본 일반 사용)
    val lyingDown: Int = 0    // 누워서 보기: -0.50%/분 (안구 피로 가중 페널티)
)

object EyeBatteryEngine {
    const val REST_RECOVERY_PERCENT = 12
    const val TRAINING_RECOVERY_PERCENT = 20

    fun morningBattery(sleepMinutes: Int?, deepSleepRatio: Float?): Int {
        if (sleepMinutes == null) return 100
        val durationFactor = sleepMinutes.coerceAtLeast(0).coerceAtMost(480) / 480f
        val deepFactor = deepSleepRatio?.coerceIn(0f, 1f)
        return if (deepFactor == null) {
            (60f + 40f * durationFactor).roundToInt()
        } else {
            (60f + 32f * durationFactor + 8f * (deepFactor / 0.2f).coerceIn(0f, 1f)).roundToInt()
        }.coerceIn(60, 100)
    }

    fun activityBonus(steps: Long, outdoorActivityMinutes: Int): Int {
        val stepBonus = (steps.coerceAtLeast(0L) / 2_000L).toInt()
        val outdoorBonus = outdoorActivityMinutes.coerceAtLeast(0) / 30
        return (stepBonus + outdoorBonus).coerceAtMost(10)
    }

    fun calculateBattery(
        screenTimeMinutes: Int,
        weightedScreenTimeMinutes: Int = screenTimeMinutes,
        restCount: Int = 0,
        miniGameCount: Int = 0,
        healthSignals: HealthBatterySignals = HealthBatterySignals(),
        screenTimeMeasured: Boolean = true,
        recoveryEvents: List<Pair<Int, Int>>? = null, // Pair<MinuteOfDay, RecoveryPercent>
        poseMinutes: PoseMinutes = PoseMinutes(),
        currentTotalMinutes: Int = 1440,
        isVideoOrGameForeground: Boolean = false
    ): EyeBatteryStats {
        if (!screenTimeMeasured) {
            return EyeBatteryStats(
                screenTimeMinutes = 0,
                screenTimeMeasured = false,
                restCount = restCount,
                miniGameCount = miniGameCount,
                eyeHealthScore = -1,
                fatigueStatus = EyeFatigueStatus.UNMEASURED
            )
        }

        val safeScreenMins = screenTimeMinutes.coerceIn(0, 1440)
        val safeWeightedMins = weightedScreenTimeMinutes.coerceIn(0, 1440 * 3)
        val initialBattery = morningBattery(healthSignals.sleepMinutes, healthSignals.deepSleepRatio)
        val activityRecovery = activityBonus(healthSignals.steps, healthSignals.outdoorActivityMinutes)

        // 100% 이상 충전(Hidden Surplus) 방지: 아침 배터리 + 활동 보너스의 총합은 100%를 초과할 수 없음
        val startCapacity = (initialBattery + activityRecovery).coerceAtMost(100).toFloat()

        // 1. 기본 소모율: 15분당 -1.0% 차감 (분당 -1.0 / 15.0 %)
        val baseDrainPerMin = 1.0f / 15.0f
        val baseTotalDrain = safeWeightedMins * baseDrainPerMin

        // [핵심 보완] 동영상(YouTube) 또는 게임 실행 중 책상 위에 폰을 놓은 경우 회복(+0.15%)을 차단하고 중립(0) 처리
        val effectiveFlatMinutes = if (isVideoOrGameForeground) 0 else poseMinutes.flatOnDesk

        // 2. 자세 보정치 (PoseDelta) 총합 계산
        val poseNetImpact = (poseMinutes.faceDown * 0.25f) +
                            (effectiveFlatMinutes * 0.15f) -
                            (poseMinutes.handheld * 0.25f) -
                            (poseMinutes.lyingDown * 0.50f)

        // 총 순영향 (소모 및 자세 보정 합산: 음수면 소모, 양수면 추가 회복)
        val netScreenImpact = poseNetImpact - baseTotalDrain

        var finalScore = 0f
        val safeTotalMins = currentTotalMinutes.coerceAtLeast(1)

        if (recoveryEvents != null) {
            // 시간순 정밀 시뮬레이션: Hidden Debt(<0%) & Hidden Surplus(>100%) 완벽 차단
            var currentScore = startCapacity
            var lastEventMin = 0

            val sortedEvents = recoveryEvents.sortedBy { it.first }
            for (event in sortedEvents) {
                val eventMin = event.first.coerceIn(lastEventMin, safeTotalMins)
                val timeFraction = (eventMin - lastEventMin).toFloat() / safeTotalMins.toFloat()
                val impactInInterval = netScreenImpact * timeFraction

                // 1. 해당 구간의 순영향(소모 또는 자세 회복) 적용 (하한선 0% 방어)
                currentScore = (currentScore + impactInInterval).coerceAtLeast(0f)

                // 2. 이벤트 회복량 적용 (상한선 100% 방어)
                currentScore = (currentScore + event.second).coerceAtMost(100f)

                lastEventMin = eventMin
            }

            // 마지막 이벤트 이후부터 현재 시점까지의 남은 순영향 적용
            val timeFraction = (safeTotalMins - lastEventMin).toFloat() / safeTotalMins.toFloat()
            val impactInInterval = netScreenImpact * timeFraction
            currentScore = (currentScore + impactInInterval).coerceAtLeast(0f)

            finalScore = currentScore
        } else {
            // 호환성 유지용 단방향 계산
            val baseScore = (startCapacity + netScreenImpact).coerceAtLeast(0f)
            val restRecovery = (restCount.coerceAtLeast(0).toLong() * REST_RECOVERY_PERCENT).coerceAtMost(200L)
            val gameRecovery = (miniGameCount.coerceAtLeast(0).toLong() * TRAINING_RECOVERY_PERCENT).coerceAtMost(200L)
            finalScore = (baseScore + restRecovery + gameRecovery).coerceAtMost(100f)
        }

        val scoreInt = finalScore.roundToInt().coerceIn(0, 100)

        return EyeBatteryStats(
            screenTimeMinutes = safeScreenMins,
            screenTimeMeasured = true,
            restCount = restCount.coerceAtLeast(0),
            miniGameCount = miniGameCount.coerceAtLeast(0),
            eyeHealthScore = scoreInt,
            fatigueStatus = EyeFatigueStatus.fromScore(scoreInt)
        )
    }
}
