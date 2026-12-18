package dev.tachyon.sentinel.ui.launch

import androidx.compose.ui.geometry.Rect
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TourTest {
    @Test fun theSpotlightWrapsEveryPartOfAStep() {
        val at = mapOf("clock" to Rect(40f, 200f, 320f, 300f), "readouts" to Rect(20f, 340f, 340f, 400f))
        assertEquals(Rect(20f, 200f, 340f, 400f), spotOf(TourStep.ACCENT.spots, at))
        assertEquals(at["readouts"], spotOf(TourStep.READOUTS.spots, at))
        // a step without parts, or parts not placed yet, lights nothing
        assertNull(spotOf(TourStep.GESTURES.spots, at))
        assertNull(spotOf(TourStep.CALL.spots, at))
    }

    @Test fun theTourStartsWithTheCallSignAndEndsWithSupport() {
        assertEquals(listOf("CALL", "ACCENT", "GESTURES", "READOUTS", "ACCESS", "ONLINE", "SUPPORT"), TourStep.entries.map { it.name })
    }
}
