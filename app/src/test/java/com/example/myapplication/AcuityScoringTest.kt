package com.example.myapplication

import com.example.myapplication.session.AppLocalization
import com.example.myapplication.ui.AcuityStageSizesDp
import com.example.myapplication.ui.AcuityStageTargets
import com.example.myapplication.ui.acuityScoreFromMask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AcuityScoringTest {

    @Test
    fun acuityStagesIncludeFiveLevelsThroughTwoPointZero() {
        assertEquals(listOf("0.4", "0.7", "1.0", "1.5", "2.0"), AcuityStageTargets)
        assertEquals(listOf(102, 56, 32, 21, 15), AcuityStageSizesDp)
        assertEquals(AcuityStageTargets.size, AcuityStageSizesDp.size)
        assertTrue(AcuityStageSizesDp.zipWithNext().all { (a, b) -> a > b })
    }

    @Test
    fun acuityScoreFromMaskMapsZeroToFiveCorrectBits() {
        assertEquals("0.2", acuityScoreFromMask(0b00000))
        assertEquals("0.4", acuityScoreFromMask(0b00001))
        assertEquals("0.4", acuityScoreFromMask(0b10000))
        assertEquals("0.7", acuityScoreFromMask(0b00101))
        assertEquals("1.0", acuityScoreFromMask(0b10101))
        assertEquals("1.5", acuityScoreFromMask(0b11110))
        assertEquals("2.0", acuityScoreFromMask(0b11111))
        // Higher bits beyond the 5-stage mask must be ignored
        assertEquals("0.2", acuityScoreFromMask(0b100000))
        assertEquals("1.5", acuityScoreFromMask(0b110111))
    }

    @Test
    fun allSixLanguagesFormatFiveStageBadge() {
        listOf("ko", "en", "ja", "es", "zh", "fr").forEach { lang ->
            val formatted = AppLocalization.get(lang, "acuity_stage_badge_fmt").format(5)
            assertTrue("$lang:$formatted", formatted.contains("5/5"))
        }
    }
}
