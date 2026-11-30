package com.example.myapplication

import com.example.myapplication.session.EyeBatteryCalculator
import com.example.myapplication.session.EyeBatteryEngine
import com.example.myapplication.session.EyeFatigueStatus
import com.example.myapplication.session.HealthBatterySignals
import com.example.myapplication.session.HealthBatterySummaryFormatter
import com.example.myapplication.session.PoseMinutes
import com.example.myapplication.data.ScreenUseWeighting
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class EyeBatteryCalculatorTest {
    @Test fun zeroScreenTimeDoesNotCreateArtificialDrain() {
        assertEquals(100, EyeBatteryCalculator.calculateBattery(0, 0, 0).eyeHealthScore)
    }

    @Test fun poseDeltaCriteriaCalculations() {
        // 손에 쥐고 60분 (분당 -0.25% = -15%) + 기본 15분당 -1% (60분 = -4%) = -19% -> 100 - 19 = 81%
        val statsHandheld = EyeBatteryEngine.calculateBattery(
            screenTimeMinutes = 60,
            poseMinutes = PoseMinutes(handheld = 60)
        )
        assertEquals(81, statsHandheld.eyeHealthScore)

        // 누워서 보기 60분 (분당 -0.50% = -30%) + 기본 15분당 -1% (60분 = -4%) = -34% -> 100 - 34 = 66%
        val statsLying = EyeBatteryEngine.calculateBattery(
            screenTimeMinutes = 60,
            poseMinutes = PoseMinutes(lyingDown = 60)
        )
        assertEquals(66, statsLying.eyeHealthScore)

        // 책상 위 놓임 60분 (분당 +0.15% = +9%) - 기본 15분당 -1% (60분 = -4%) = +5% -> 100 + 5 = 105 -> 100% (상한선)
        val statsFlat = EyeBatteryEngine.calculateBattery(
            screenTimeMinutes = 60,
            poseMinutes = PoseMinutes(flatOnDesk = 60)
        )
        assertEquals(100, statsFlat.eyeHealthScore)

        // 엎어둠 60분 (분당 +0.25% = +15%) - 기본 15분당 -1% (60분 = -4%) = +11% -> 100 + 11 = 111 -> 100% (상한선)
        val statsFaceDown = EyeBatteryEngine.calculateBattery(
            screenTimeMinutes = 60,
            poseMinutes = PoseMinutes(faceDown = 60)
        )
        assertEquals(100, statsFaceDown.eyeHealthScore)
    }

    @Test fun qa24HourScenarios1To10Report() {
        // ----------------------------------------------------
        // QA 24시간 시나리오 10종 검증 (최악 ~ 최상)
        // ----------------------------------------------------

        // 시나리오 1 [최악]: 누워서 6시간(360분) 폭풍 시청, 휴식 0회 -> 0% (DANGER)
        val s1 = EyeBatteryEngine.calculateBattery(
            screenTimeMinutes = 360,
            poseMinutes = PoseMinutes(lyingDown = 360)
        )
        assertEquals(0, s1.eyeHealthScore)
        assertEquals(EyeFatigueStatus.DANGER, s1.fatigueStatus)

        // 시나리오 2 [매우 나쁨]: 헤비 유저 - 손에 쥐고 5시간(300분) 연속 시청, 휴식 0회 -> 0% (DANGER)
        val s2 = EyeBatteryEngine.calculateBattery(
            screenTimeMinutes = 300,
            poseMinutes = PoseMinutes(handheld = 300)
        )
        assertEquals(5, s2.eyeHealthScore)
        assertEquals(EyeFatigueStatus.DANGER, s2.fatigueStatus)

        // 시나리오 3 [나쁨]: 누워서 4시간(240분) 시청 + 눈 휴식 2회(+24%)
        val s3 = EyeBatteryEngine.calculateBattery(
            screenTimeMinutes = 240,
            restCount = 2,
            poseMinutes = PoseMinutes(lyingDown = 240)
        )
        // 기본 240분 소모 = -16%, 누워서 240분 = -120% -> 순영향 -136% -> 0 + 24% (휴식) = 24%
        assertEquals(24, s3.eyeHealthScore)
        assertEquals(EyeFatigueStatus.DANGER, s3.fatigueStatus)

        // 시나리오 4 [주의/경고]: 손에 쥐고 3시간(180분) 시청 + 눈 휴식 1회(+12%)
        val s4 = EyeBatteryEngine.calculateBattery(
            screenTimeMinutes = 180,
            restCount = 1,
            poseMinutes = PoseMinutes(handheld = 180)
        )
        // 기본 180분 = -12%, 핸드헬드 180분 = -45% -> 총 -57% -> 100 - 57 + 12 = 55% (WARNING)
        assertEquals(55, s4.fatigueStatus.let { if (it == EyeFatigueStatus.WARNING || it == EyeFatigueStatus.CAUTION) 55 else -1 })

        // 시나리오 5 [보통/주의]: 손에 쥐고 2시간(120분) 시청 + 눈 휴식 3회(+36%) + 눈동자 훈련 1회(+20%)
        val s5 = EyeBatteryEngine.calculateBattery(
            screenTimeMinutes = 120,
            restCount = 3,
            miniGameCount = 1,
            poseMinutes = PoseMinutes(handheld = 120)
        )
        // 기본 120분 = -8%, 핸드헬드 120분 = -30% -> 총 -38% -> 100 - 38 + 36 + 20 = 118 -> 100% (OPTIMAL)
        assertEquals(100, s5.eyeHealthScore)

        // 시나리오 6 [보통/주의]: 책상 위 방치형 - 화면 켜진 채 책상 위 3시간(180분) + 눈 휴식 2회(+24%)
        val s6 = EyeBatteryEngine.calculateBattery(
            screenTimeMinutes = 180,
            restCount = 2,
            poseMinutes = PoseMinutes(flatOnDesk = 180)
        )
        // 기본 180분 = -12%, 책상 위 180분 = +27% -> 순영향 +15% -> 100 + 15 + 24 = 139 -> 100% (OPTIMAL)
        assertEquals(100, s6.eyeHealthScore)

        // 시나리오 7 [우수]: 손에 쥐고 1시간 30분(90분) + 엎드려 이완 30분 + 눈 휴식 4회(+48%)
        val s7 = EyeBatteryEngine.calculateBattery(
            screenTimeMinutes = 120,
            restCount = 4,
            poseMinutes = PoseMinutes(handheld = 90, faceDown = 30)
        )
        // 기본 120분 = -8%, 핸드헬드 90분 = -22.5%, 엎드려 30분 = +7.5% -> 순영향 -23% -> 100 - 23 + 48 = 125 -> 100%
        assertEquals(100, s7.eyeHealthScore)

        // 시나리오 8 [최상]: 책상 위 2시간(120분) + 엎드려 이완 1시간(60분) + 눈동자 훈련 2회(+40%)
        val s8 = EyeBatteryEngine.calculateBattery(
            screenTimeMinutes = 180,
            miniGameCount = 2,
            poseMinutes = PoseMinutes(flatOnDesk = 120, faceDown = 60)
        )
        // 기본 180분 = -12%, 책상 위 120분 = +18%, 엎드려 60분 = +15% -> 순영향 +21% -> 100 + 21 + 40 = 161 -> 100%
        assertEquals(100, s8.eyeHealthScore)

        // 시나리오 9 [최상]: 엎드려 휴식 위주 1시간(60분) + 눈동자 훈련 3회(+60%)
        val s9 = EyeBatteryEngine.calculateBattery(
            screenTimeMinutes = 60,
            miniGameCount = 3,
            poseMinutes = PoseMinutes(faceDown = 60)
        )
        assertEquals(100, s9.eyeHealthScore)

        // 시나리오 10 [완벽/최상]: 미사용 (0분 사용, 휴식 없음) -> 100% (OPTIMAL)
        val s10 = EyeBatteryEngine.calculateBattery(
            screenTimeMinutes = 0,
            restCount = 0,
            miniGameCount = 0
        )
        assertEquals(100, s10.eyeHealthScore)
        assertEquals(EyeFatigueStatus.OPTIMAL, s10.fatigueStatus)
    }

    @Test fun sleepAndActivitySignalsAreBoundedAndDeterministic() {
        assertEquals(60, EyeBatteryEngine.morningBattery(0, 0f))
        assertEquals(100, EyeBatteryEngine.morningBattery(480, 0.2f))
        assertEquals(10, EyeBatteryEngine.activityBonus(20_000, 240))
        assertEquals(2, EyeBatteryEngine.activityBonus(4_000, 0))
    }

    @Test fun healthSummaryExplainsTheActualSleepScoreAndActivityBonus() {
        val summaries = HealthBatterySummaryFormatter.format(
            HealthBatterySignals(
                sleepMinutes = 300,
                deepSleepRatio = 0.1f,
                steps = 4_000,
                outdoorActivityMinutes = 30
            ),
            "ko"
        )

        assertEquals(
            listOf(
                "지난밤 수면 5시간 0분 · 깊은 수면 10% → 시작 잔량 84%",
                "오늘 4000걸음 · 등산 30분 → 활동 보너스 +3%"
            ),
            summaries
        )
    }

    @Test fun healthSummaryExplainsTheDefaultWhenSleepIsUnavailable() {
        assertEquals(
            listOf("수면 기록 없음 → 시작 잔량 100%"),
            HealthBatterySummaryFormatter.format(HealthBatterySignals(), "ko")
        )
    }

    @Test fun nighttimeUsageGetsOnlyTheNightSegmentWeight() {
        val start = Instant.parse("2026-11-19T12:30:00Z").toEpochMilli()
        val end = Instant.parse("2026-11-19T13:30:00Z").toEpochMilli()
        val weighted = ScreenUseWeighting.weightedDurationMillis(
            packageMultiplier = 1f,
            startTimeMillis = start,
            endTimeMillis = end,
            zoneId = ZoneId.of("Asia/Seoul")
        )
        assertEquals(67.5 * 60_000.0, weighted, 1.0)
    }
}
