package com.example.myapplication

import com.example.myapplication.ui.resolveAdaptiveButtonText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IrisButtonTextResolverTest {

    @Test
    fun keepsFullTextOnSingleLineWhenItFits() {
        val res = resolveAdaptiveButtonText(
            text = "원근 조절 훈련 시작",
            shortText = "원근 훈련",
            baseFontSizeSp = 14.5f,
            allowFontShrink = true
        ) { candidate, _ -> candidate.length <= 15 }

        assertEquals("원근 조절 훈련 시작", res.displayText)
        assertEquals(14.5f, res.fontSizeSp, 0.01f)
        assertEquals(1, res.maxLines)
        assertFalse(res.usedShortText)
        assertFalse(res.wrappedTwoLines)
    }

    @Test
    fun swapsToShortTextWhenFullTextOverflowsMeasuredWidth() {
        val res = resolveAdaptiveButtonText(
            text = "눈동자 자가 점검 시작하기",
            shortText = "자가 점검",
            baseFontSizeSp = 14.5f,
            allowFontShrink = true
        ) { candidate, _ -> candidate.length <= 6 }

        assertEquals("자가 점검", res.displayText)
        assertEquals(14.5f, res.fontSizeSp, 0.01f)
        assertEquals(1, res.maxLines)
        assertTrue(res.usedShortText)
        assertFalse(res.wrappedTwoLines)
    }

    @Test
    fun shrinksFontDownTo12SpWhenShortTextStillNeedsRoomAndFontScaleIsNormal() {
        val res = resolveAdaptiveButtonText(
            text = "Start Pursuit Training",
            shortText = "Poursuite visuelle",
            baseFontSizeSp = 14.5f,
            minFontSizeSp = 12f,
            allowFontShrink = true
        ) { candidate, sp -> candidate == "Poursuite visuelle" && sp <= 12.5f }

        assertEquals("Poursuite visuelle", res.displayText)
        assertEquals(12.5f, res.fontSizeSp, 0.01f)
        assertEquals(1, res.maxLines)
        assertTrue(res.usedShortText)
        assertFalse(res.wrappedTwoLines)
    }

    @Test
    fun wrapsToTwoLinesAsSafetyNetWhenEven12SpOverflows() {
        val res = resolveAdaptiveButtonText(
            text = "Lancer la poursuite visuelle",
            shortText = "Suivi visuel long",
            baseFontSizeSp = 14.5f,
            minFontSizeSp = 12f,
            allowFontShrink = true
        ) { _, _ -> false }

        assertEquals("Suivi visuel long", res.displayText)
        assertEquals(12f, res.fontSizeSp, 0.01f)
        assertEquals(2, res.maxLines)
        assertTrue(res.usedShortText)
        assertTrue(res.wrappedTwoLines)
    }

    @Test
    fun enlargedAccessibilityFontDisablesShrinkingAndUsesShortTextPlusTwoLineSafetyNet() {
        val res = resolveAdaptiveButtonText(
            text = "눈동자 자가 점검 시작하기",
            shortText = "자가 점검",
            baseFontSizeSp = 14.5f,
            minFontSizeSp = 12f,
            allowFontShrink = false
        ) { _, _ -> false }

        assertEquals("자가 점검", res.displayText)
        assertEquals(14.5f, res.fontSizeSp, 0.01f)
        assertEquals(2, res.maxLines)
        assertTrue(res.usedShortText)
        assertTrue(res.wrappedTwoLines)
    }
}
