package dev.tachyon.sentinel.ui.theme

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AdaptiveTest {
    @Test fun widthClassesSplitAtSixHundredAndEightForty() {
        assertEquals(WidthClass.COMPACT, widthClassOf(0f))
        assertEquals(WidthClass.COMPACT, widthClassOf(360f))
        assertEquals(WidthClass.COMPACT, widthClassOf(599.9f))
        assertEquals(WidthClass.MEDIUM, widthClassOf(600f))
        assertEquals(WidthClass.MEDIUM, widthClassOf(720f))
        assertEquals(WidthClass.MEDIUM, widthClassOf(839.9f))
        assertEquals(WidthClass.EXPANDED, widthClassOf(840f))
        assertEquals(WidthClass.EXPANDED, widthClassOf(1280f))
    }

    @Test fun twoPaneAndColumnsFollowTheClass() {
        assertFalse(isTwoPane(599f))
        assertTrue(isTwoPane(600f))
        assertTrue(isTwoPane(840f))
        assertEquals(1, columnsFor(412f))
        assertEquals(2, columnsFor(600f))
        assertEquals(2, columnsFor(1280f))
    }

    @Test fun physicalWidthAccountsForScale() {
        assertEquals(600f, physicalWidthDp(480f, 1.25f), .001f)
        assertEquals(450f, physicalWidthDp(500f, .9f), .001f)
        assertEquals(760f, physicalWidthDp(760f, 1f), .001f)
        assertEquals(760f, physicalWidthDp(760f, 0f), .001f)
        assertEquals(WidthClass.MEDIUM, widthClassOf(physicalWidthDp(480f, 1.25f)))
        assertEquals(WidthClass.COMPACT, widthClassOf(physicalWidthDp(500f, .9f)))
    }

    @Test fun homeSplitsOnWideScreensAndInLandscape() {
        assertFalse(homeSplits(360f, 780f))
        assertTrue(homeSplits(600f, 900f))
        assertTrue(homeSplits(800f, 360f))
        assertTrue(homeSplits(840f, 840f))
    }

    @Test fun widePanesTakeTheirShareAndCompactStaysFullScreen() {
        assertEquals(1f, sidePageFraction(360f))
        assertEquals(1f, settingsRailFraction(599f))
        assertEquals(1f, indexRailFraction(599f))
        val side = sidePageFraction(600f)
        val rail = settingsRailFraction(600f)
        val index = indexRailFraction(600f)
        assertTrue(side in .3f.. .55f)
        assertTrue(rail in .3f.. .5f)
        assertTrue(index in .3f.. .5f)
        assertTrue(sidePageFraction(840f) <= side)
        assertTrue(settingsRailFraction(1200f) < settingsRailFraction(600f))
        assertTrue(indexRailFraction(1200f) < indexRailFraction(600f))
    }
}
