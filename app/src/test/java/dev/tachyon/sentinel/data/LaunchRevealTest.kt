package dev.tachyon.sentinel.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class LaunchRevealTest {
    @Test fun openFromIconStartsOff() {
        assertFalse(Settings().openFromIcon)
    }

    @Test fun revealGrowsFromTheTapInsideTheView() {
        val spot = launchSpot(200, 400, 1000, 800)
        assertEquals(176, spot.size)
        assertEquals(200 - 88, spot.x)
        assertEquals(400 - 88, spot.y)
    }

    @Test fun revealClampsToTheViewEdges() {
        val left = launchSpot(0, 0, 1000, 800)
        assertEquals(0, left.x); assertEquals(0, left.y)
        val right = launchSpot(999, 799, 1000, 800)
        assertEquals(1000 - right.size, right.x); assertEquals(800 - right.size, right.y)
    }

    @Test fun revealFallsBackToTheCentreWithoutATapInside() {
        val centre = launchSpot(null, null, 1000, 800)
        assertEquals((1000 - centre.size) / 2, centre.x)
        assertEquals((800 - centre.size) / 2, centre.y)
        assertEquals(centre, launchSpot(-5, 900, 1000, 800))
    }

    @Test fun tinyViewsStaySafe() {
        val tiny = launchSpot(0, 0, 0, 0)
        assertEquals(1, tiny.size); assertEquals(0, tiny.x); assertEquals(0, tiny.y)
    }
}
