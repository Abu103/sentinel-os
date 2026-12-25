package dev.tachyon.sentinel.ui.home

import dev.tachyon.sentinel.data.Action
import dev.tachyon.sentinel.data.Settings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GesturesTest {
    @Test fun defaultGestures() {
        val s = Settings()
        assertEquals(Action.INDEX, actionFor(Gesture.SWIPE_UP, s))
        assertEquals(Action.SIGNALS, actionFor(Gesture.SWIPE_DOWN, s))
        assertEquals(Action.NONE, actionFor(Gesture.DOUBLE_TAP, s))
        assertEquals(Action.QUICK, actionFor(Gesture.HOLD, s))
        assertEquals(Action.NONE, s.dockSwipe)
    }

    @Test fun dockSwipeCountsPast48DpOrAQuickFlick() {
        assertTrue(dockSwipeFor(-48f, 0f))
        assertTrue(dockSwipeFor(48f, 0f))
        assertFalse(dockSwipeFor(-20f, 0f))
        assertTrue(dockSwipeFor(-20f, -600f))
        assertTrue(dockSwipeFor(20f, 600f))
        assertFalse(dockSwipeFor(-10f, -900f))
    }

    @Test fun customGestureMapping() {
        val s = Settings(swipeUp = Action.SIGNALS, swipeDown = Action.INDEX, doubleTap = Action.LOCK, hold = Action.FULL, twoDown = Action.SILENT, pinch = Action.QUICK)
        assertEquals(listOf(Action.SIGNALS, Action.INDEX, Action.LOCK, Action.FULL, Action.SILENT, Action.QUICK), Gesture.entries.map { actionFor(it, s) })
    }

    @Test fun swipeNeedsLessDistance() {
        assertEquals(Gesture.SWIPE_UP, swipeFor(-48f, 0f))
        assertEquals(Gesture.SWIPE_DOWN, swipeFor(48f, 0f))
        assertEquals(null, swipeFor(-40f, -100f)) // a slow, short drag is not a swipe
    }

    @Test fun quickFlickCountsEarly() {
        assertEquals(Gesture.SWIPE_UP, swipeFor(-20f, -500f))
        assertEquals(Gesture.SWIPE_DOWN, swipeFor(20f, 500f))
        assertEquals(null, swipeFor(-10f, -900f)) // too short to be more than a wobble
        assertEquals(null, swipeFor(-20f, 500f)) // moving back the other way
    }

    @Test fun indexKeepsTheFirmSwipe() {
        val s = Settings() // up opens the INDEX, down opens SIGNALS
        assertEquals(null, swipeOn(-50f, 0f, s))
        assertEquals(null, swipeOn(-20f, -500f, s))
        assertEquals(Gesture.SWIPE_UP, swipeOn(-70f, 0f, s))
        assertEquals(Gesture.SWIPE_DOWN, swipeOn(50f, 0f, s))
        assertEquals(Gesture.SWIPE_UP, swipeOn(-50f, 0f, Settings(swipeUp = Action.SIGNALS)))
    }

    @Test fun hintSkipsNone() {
        assertEquals("↑ INDEX · ↓ SIGNALS · HOLD CFG", hintText(Settings()))
        assertEquals("2× LOCK · HOLD SYS", hintText(Settings(swipeUp = Action.NONE, swipeDown = Action.NONE, doubleTap = Action.LOCK, hold = Action.FULL)))
        assertEquals("", hintText(Settings(swipeUp = Action.NONE, swipeDown = Action.NONE, hold = Action.NONE)))
    }
}
