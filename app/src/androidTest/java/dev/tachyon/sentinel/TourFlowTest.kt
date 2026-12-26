package dev.tachyon.sentinel

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.system.Access
import dev.tachyon.sentinel.ui.launch.WelcomeTour
import dev.tachyon.sentinel.ui.settings.Grants
import dev.tachyon.sentinel.ui.theme.HudTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** The welcome tour a fresh install meets after the start-up. */
class TourFlowTest {
    @get:Rule val rule = createComposeRule()

    @Test fun theTourWalksThroughAndEndsHome() {
        var s by mutableStateOf(Settings(toured = false))
        var home = false
        rule.setContent { HudTheme(s, 12, null) { Box(Modifier.fillMaxSize()) { WelcomeTour(s, Access(), Grants(), { s = it(s) }) { home = true } } } }
        rule.onNodeWithText("WELCOME TO SENTINEL").assertIsDisplayed()
        rule.onNodeWithTag("tourCard").assertIsDisplayed()
        rule.onNodeWithTag("tourCallSign").assertIsDisplayed()
        rule.onNodeWithTag("tourNext").performClick()
        rule.onNodeWithTag("tourAccent_AMBER").performClick()
        rule.runOnIdle { assertEquals(0xFFFFB020, s.accent); assertEquals("", s.palette) }
        rule.onNodeWithTag("tourNext").performClick()
        // the gestures are done on home itself; the tour catches them, so nothing opens under it
        rule.onNodeWithTag("tour").performTouchInput { swipeDown(startY = centerY - 300f, endY = centerY) }
        rule.onNodeWithTag("tourGesture_DOWN_done").assertExists()
        rule.onNodeWithTag("tourGesture_UP_done").assertDoesNotExist()
        repeat(4) { rule.onNodeWithTag("tourNext").performClick() }
        // the last page: a star on GitHub and the two donation buttons
        rule.onNodeWithText("GO HOME").assertIsDisplayed()
        rule.onNodeWithTag("tourStar").assertIsDisplayed()
        rule.onNodeWithTag("support_KO-FI").assertIsDisplayed()
        rule.onNodeWithTag("support_COFFEE").assertIsDisplayed()
        rule.onNodeWithTag("tourSkip").assertDoesNotExist()
        rule.onNodeWithTag("tourNext").performClick()
        assertTrue(home)
    }

    @Test fun skipEndsTheTourOnAnyStep() {
        var home = false
        rule.setContent { HudTheme(Settings(toured = false), 12, null) { WelcomeTour(Settings(toured = false), Access(), Grants(), {}) { home = true } } }
        rule.onNodeWithTag("tourNext").performClick()
        rule.onNodeWithTag("tourSkip").performClick()
        assertTrue(home)
    }
}
