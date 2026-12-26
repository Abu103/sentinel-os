package dev.tachyon.sentinel

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import dev.tachyon.sentinel.ui.home.SideSlide
import dev.tachyon.sentinel.ui.home.homeSideDrag
import dev.tachyon.sentinel.ui.home.sideOpens
import dev.tachyon.sentinel.ui.home.sidePageDrag
import dev.tachyon.sentinel.ui.home.sideStaysOpen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Side pages follow the finger and open or close on a realistic swipe, a modest pull or a quick fling. */
class SideSwipeTest {
    @get:Rule val rule = createComposeRule()
    private val left = SideSlide()
    private val right = SideSlide()
    private var released: Pair<SideSlide, Boolean>? = null

    private fun host(close: Boolean = false) {
        rule.setContent {
            Box(Modifier.fillMaxSize().testTag("pad").then(
                if (close) Modifier.sidePageDrag(true, left, onRelease = { released = left to it }, onCancel = {})
                else Modifier.homeSideDrag(true, true, left, right, onRelease = { s, open -> released = s to open })
            ))
        }
    }

    @Test fun aRealisticSwipeRightOpensTheLeftPage() {
        host()
        rule.onNodeWithTag("pad").performTouchInput { swipeRight(startX = width * .05f, endX = width * .75f, durationMillis = 160) }
        rule.runOnIdle {
            assertTrue(left.shown)
            assertEquals(true, released?.second)
            assertTrue(left.value > .5f)
        }
    }

    @Test fun aShortSlowDragSpringsBack() {
        host()
        rule.onNodeWithTag("pad").performTouchInput { swipeRight(startX = centerX - 30f, endX = centerX + 30f, durationMillis = 400) }
        rule.runOnIdle {
            assertEquals(false, released?.second)
            assertTrue(left.value < .24f)
        }
    }

    @Test fun aQuickFlingOpensFromAShortPull() {
        host()
        rule.onNodeWithTag("pad").performTouchInput { swipeRight(startX = width * .1f, endX = width * .26f, durationMillis = 50) }
        rule.runOnIdle { assertEquals(true, released?.second) }
    }

    @Test fun draggingAnOpenSidePageBackClosesIt() {
        host(close = true)
        rule.runOnIdle { left.shown = true; left.value = 1f }
        rule.onNodeWithTag("pad").performTouchInput { swipeLeft(startX = width * .9f, endX = width * .45f, durationMillis = 160) }
        rule.runOnIdle {
            assertEquals(false, released?.second)
            assertTrue(left.value < .67f)
        }
    }

    @Test fun thresholdsUseDistanceOrFling() {
        assertFalse(sideOpens(.2f, 100f))
        assertTrue(sideOpens(.24f, 0f))
        assertTrue(sideOpens(.1f, 600f))
        assertTrue(sideStaysOpen(.8f, 0f))
        assertFalse(sideStaysOpen(.6f, 0f))
        assertFalse(sideStaysOpen(.9f, -600f))
    }
}
