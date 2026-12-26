package com.example.myapplication

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.myapplication.ui.IrisScreenSizeClass
import com.example.myapplication.ui.computeAdaptiveMetrics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class IrisAdaptiveLayoutTest {

    @Test
    fun foldCoverScreen_usesBottomBarAndSingleColumn520Max() {
        val m = computeAdaptiveMetrics(344.dp)
        assertEquals(IrisScreenSizeClass.NARROW, m.sizeClass)
        assertFalse(m.useNavigationRail)
        assertFalse(m.isTwoPane)
        assertEquals(520.dp, m.contentMaxWidth)
        assertEquals(Dp.Unspecified, m.maxButtonWidth)
        assertEquals(1, m.rxGridColumns)
    }

    @Test
    fun standardPhone_usesBottomBarAndSingleColumn() {
        val m = computeAdaptiveMetrics(412.dp)
        assertEquals(IrisScreenSizeClass.STANDARD, m.sizeClass)
        assertFalse(m.useNavigationRail)
        assertFalse(m.isTwoPane)
        assertEquals(520.dp, m.contentMaxWidth)
        assertEquals(2, m.iconGridColumns)
    }

    @Test
    fun foldUnfoldedPortrait_keepsBottomBarAndCentered520dpSingleColumn() {
        val windowMetrics = computeAdaptiveMetrics(673.dp)
        assertEquals(IrisScreenSizeClass.EXPANDED, windowMetrics.sizeClass)
        assertFalse(windowMetrics.useNavigationRail)
        assertFalse(windowMetrics.isTwoPane)
        assertEquals(520.dp, windowMetrics.contentMaxWidth)
        assertEquals(480.dp, windowMetrics.maxButtonWidth)

        val contentMetrics = computeAdaptiveMetrics(593.dp)
        assertFalse(contentMetrics.useNavigationRail)
        assertFalse(contentMetrics.isTwoPane)
        assertEquals(520.dp, contentMetrics.contentMaxWidth)
    }

    @Test
    fun foldLandscapeOrTablet_keepsBottomBarAndSingleColumn520dpForConsistentLookAndFeel() {
        val contentMetrics = computeAdaptiveMetrics(841.dp)
        assertFalse(contentMetrics.useNavigationRail)
        assertFalse(contentMetrics.isTwoPane)
        assertEquals(520.dp, contentMetrics.contentMaxWidth)
        assertEquals(480.dp, contentMetrics.maxButtonWidth)
        assertEquals(3, contentMetrics.iconGridColumns)
    }
}
