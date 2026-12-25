package dev.tachyon.sentinel

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.tachyon.sentinel.data.DayPlan
import dev.tachyon.sentinel.data.Language
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.home.TodayLine
import dev.tachyon.sentinel.ui.theme.HudTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** DAY LINE: today as a ruled line in place of the readouts, opening the briefing on a tap. */
class TodayLineTest {
    @get:Rule val rule = createComposeRule()

    @Test fun dayLineShowsTheNextPlanAndOpensTheBriefing() {
        var opened = false
        val now = 1_000_000_000L
        val plans = listOf(DayPlan(18f, 19f, now + 90 * 60_000, "Dentist"))
        rule.setContent { HudTheme(Settings(dayLine = true, language = Language.ENGLISH), 12, null) { TodayLine(plans, now, { opened = true }) } }
        rule.onNodeWithTag("dayLine").assertExists()
        rule.onNodeWithText("NEXT · 1 OF 1 TODAY · ", substring = true).assertExists()
        rule.onNodeWithText("IN 1H 30M", substring = true).assertExists()
        rule.onNodeWithTag("dayLine").performClick()
        rule.runOnIdle { assertTrue(opened) }
    }

    @Test fun noCalendarShowsTheMessage() {
        rule.setContent { HudTheme(Settings(dayLine = true, language = Language.ENGLISH), 12, null) { TodayLine(null, 1_000_000_000L, {}) } }
        rule.onNodeWithText("CALENDAR ACCESS IS OFF").assertExists()
    }
}
