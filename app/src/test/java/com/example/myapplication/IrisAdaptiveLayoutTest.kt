package com.example.myapplication

import androidx.compose.ui.unit.dp
import com.example.myapplication.ui.IrisScreenSizeClass
import com.example.myapplication.ui.computeAdaptiveMetrics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IrisAdaptiveLayoutTest {

    @Test
    fun foldCoverScreen_usesBottomBarAndSingleColumn() {
        val m = computeAdaptiveMetrics(344.dp)
        assertEquals(IrisScreenSizeClass.NARROW, m.sizeClass)
        assertFalse(m.useNavigationRail)
        assertFalse(m.isTwoPane)
        assertEquals(1, m.rxGridColumns)
    }

    @Test
    fun standardPhone_usesBottomBarAndSingleColumn() {
        val m = computeAdaptiveMetrics(412.dp)
        assertEquals(IrisScreenSizeClass.STANDARD, m.sizeClass)
        assertFalse(m.useNavigationRail)
        assertFalse(m.isTwoPane)
        assertEquals(2, m.iconGridColumns)
    }

    @Test
    fun foldUnfoldedPortrait_keepsLeftRailAndSpaciousSingleColumn() {
        // Full window ~673dp enables NavigationRail
        val windowMetrics = computeAdaptiveMetrics(673.dp)
        assertEquals(IrisScreenSizeClass.EXPANDED, windowMetrics.sizeClass)
        assertTrue(windowMetrics.useNavigationRail)

        // Post-rail content area (~593dp) stays single-column (max 640dp) so cards never squish
        val contentMetrics = computeAdaptiveMetrics(593.dp)
        assertFalse(contentMetrics.isTwoPane)
        assertEquals(640.dp, contentMetrics.contentMaxWidth)
        assertEquals(2, contentMetrics.rxGridColumns)
    }

    @Test
    fun foldLandscapeOrTablet_enablesTwoPaneDashboard() {
        // Post-rail content >= 760dp (window >= 840dp) cleanly opens 2-pane layout
        val contentMetrics = computeAdaptiveMetrics(800.dp)
        assertTrue(contentMetrics.useNavigationRail)
        assertTrue(contentMetrics.isTwoPane)
        assertEquals(1040.dp, contentMetrics.contentMaxWidth)
        assertEquals(3, contentMetrics.iconGridColumns)
    }
}
