package com.example.myapplication

import com.example.myapplication.data.CareTrend
import com.example.myapplication.data.EyeCareSnapshot
import com.example.myapplication.data.EyeCheckHistoryStore
import com.example.myapplication.data.EyeCheckRecord
import com.example.myapplication.session.AppLocalization
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EyeCareMemoryTest {

    @Test
    fun parseLeadingAcuityValueExtractsSupportedLevels() {
        assertEquals(1.0f, EyeCheckHistoryStore.parseLeadingAcuityValue("1.0 (우안 · C표)"))
        assertEquals(1.5f, EyeCheckHistoryStore.parseLeadingAcuityValue("우안(C표 1.5/숫자 2.0)"))
        assertEquals(0.4f, EyeCheckHistoryStore.parseLeadingAcuityValue("0.4"))
        assertEquals(2.0f, EyeCheckHistoryStore.parseLeadingAcuityValue("2.0"))
        assertNull(EyeCheckHistoryStore.parseLeadingAcuityValue("미측정"))
    }

    @Test
    fun compareClarityTrendDetectsFirstImprovedSteadyAndNeedsRest() {
        assertEquals(CareTrend.FIRST, EyeCheckHistoryStore.compareClarityTrend("1.0", "1.0", null))

        val prev = EyeCareSnapshot(rightClarity = "0.7", leftClarity = "0.7")
        assertEquals(CareTrend.IMPROVED, EyeCheckHistoryStore.compareClarityTrend("1.0", "1.0", prev))
        assertEquals(CareTrend.STEADY, EyeCheckHistoryStore.compareClarityTrend("0.7", "0.7", prev))
        assertEquals(CareTrend.NEEDS_REST, EyeCheckHistoryStore.compareClarityTrend("0.4", "0.4", prev))
    }

    @Test
    fun compareStatusTrendHandlesSkippedCareAndRecovery() {
        assertEquals(CareTrend.STEADY, EyeCheckHistoryStore.compareStatusTrend("skipped", "care"))
        assertEquals(CareTrend.FIRST, EyeCheckHistoryStore.compareStatusTrend("good", null))
        assertEquals(CareTrend.FIRST, EyeCheckHistoryStore.compareStatusTrend("good", "skipped"))
        assertEquals(CareTrend.IMPROVED, EyeCheckHistoryStore.compareStatusTrend("good", "care"))
        assertEquals(CareTrend.NEEDS_REST, EyeCheckHistoryStore.compareStatusTrend("care", "good"))
        assertEquals(CareTrend.NEEDS_REST, EyeCheckHistoryStore.compareStatusTrend("care", "care"))
        assertEquals(CareTrend.STEADY, EyeCheckHistoryStore.compareStatusTrend("good", "good"))
    }

    @Test
    fun buildPreExamLumiBriefingReflectsFirstGoodAndCareRecords() {
        val tr: (String) -> String = { AppLocalization.get("ko", it) }
        assertEquals(tr("care_lumi_intro_first"), EyeCheckHistoryStore.buildPreExamLumiBriefing(null, tr))

        val goodRec = EyeCheckRecord(
            timestampMs = 100L,
            dateLabel = "12/25 09:00",
            type = "comprehensive_6step",
            score = 6,
            maxScore = 6,
            snapshot = EyeCareSnapshot(
                rightClarity = "1.0",
                leftClarity = "1.0",
                lineStatus = "good",
                gridStatus = "good",
                contrastStatus = "good",
                colorStatus = "good",
                blinkStatus = "good"
            )
        )
        val goodBrief = EyeCheckHistoryStore.buildPreExamLumiBriefing(goodRec, tr)
        assertTrue(goodBrief.contains("12/25 09:00"))
        assertTrue(goodBrief.contains("1.0/1.0"))

        val careRec = goodRec.copy(
            snapshot = goodRec.snapshot!!.copy(gridStatus = "care", blinkStatus = "care")
        )
        val careBrief = EyeCheckHistoryStore.buildPreExamLumiBriefing(careRec, tr)
        assertTrue(careBrief.contains(tr("care_step3_short")))
        assertTrue(careBrief.contains(tr("care_step6_short")))
    }
}
