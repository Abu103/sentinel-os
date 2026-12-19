package dev.tachyon.sentinel

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import dev.tachyon.sentinel.data.DayPlan
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.Signal
import dev.tachyon.sentinel.data.Weather
import dev.tachyon.sentinel.ui.home.BriefingSheet
import dev.tachyon.sentinel.ui.home.Power
import dev.tachyon.sentinel.ui.theme.HudTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

/** The morning briefing sheet over home. */
class BriefingFlowTest {
    @get:Rule val rule = createComposeRule()

    private val now = System.currentTimeMillis()
    private val plan = DayPlan(10.5f, 11.5f, now + 198 * 60_000L + 30_000L, "Design review")
    private val wx = Weather(24, "RAIN", 8, 27, 19, 80, hourRain = List(24) { if (it in 16..19) 80 else 10 })
    private val waiting = listOf(Signal("a", "pkg.chat", 0, "", "", 0, false, false, app = "Chat", count = 3), Signal("b", "pkg.mail", 0, "", "", 0, false, false, app = "Mail"))

    private fun show(weather: Weather? = wx, power: Power? = Power(82, false, 845), onAway: () -> Unit = {}) = rule.setContent {
        HudTheme(Settings(), 12, null) { Box(Modifier.fillMaxSize()) { BriefingSheet(LocalDate.now(), "USER-01", listOf(plan), weather, power, waiting, onAway) } }
    }

    @Test fun theSheetLeadsWithTheNextPlan() {
        show()
        rule.onNodeWithTag("briefingNext").assertIsDisplayed()
        rule.onNodeWithText("DESIGN REVIEW").assertIsDisplayed()
        rule.onNodeWithText("IN 3H 18M").assertIsDisplayed()
        rule.onNodeWithText("NEXT · 1 OF 1 TODAY").assertIsDisplayed()
        rule.onNodeWithTag("briefingAtmos").assertIsDisplayed()
        rule.onNodeWithText("14H LEFT").assertIsDisplayed()
        // the rain hours under the curve can read 04 too, so look inside the SIGNALS tile
        rule.onNode(hasText("04") and hasAnyAncestor(hasTestTag("briefingSignals"))).assertIsDisplayed()
    }

    @Test fun tilesWithNothingToShowDropOut() {
        show(weather = null, power = null)
        rule.onNodeWithTag("briefingAtmos").assertDoesNotExist()
        rule.onNodeWithTag("briefingFuel").assertDoesNotExist()
        rule.onNodeWithTag("briefingSignals").assertIsDisplayed()
    }

    @Test fun putAwayClearsIt() {
        var away = false
        show { away = true }
        rule.onNodeWithTag("briefingAway").performClick()
        rule.runOnIdle { assertTrue(away) }
    }

    @Test fun aPullDownClearsItToo() {
        var away = false
        show { away = true }
        rule.onNodeWithTag("briefing").performTouchInput { swipeDown(startY = top + 40f, endY = bottom) }
        rule.waitForIdle()
        rule.runOnIdle { assertTrue(away) }
    }
}
