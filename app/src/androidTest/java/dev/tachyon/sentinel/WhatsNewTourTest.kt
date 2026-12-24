package dev.tachyon.sentinel

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.launch.NewsStep
import dev.tachyon.sentinel.ui.launch.WhatsNewTour
import dev.tachyon.sentinel.ui.theme.HudTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** SEE WHAT'S NEW: a tour that plays each 1.3 feature, one step at a time. Its demos never idle, so the clock is stepped by hand. */
class WhatsNewTourTest {
    @get:Rule val rule = createComposeRule()
    private var ended: Boolean? = null
    private var notes = 0

    private fun start() {
        rule.mainClock.autoAdvance = false
        rule.setContent { HudTheme(Settings(), 12, null) { WhatsNewTour(Settings(), { notes++ }) { ended = it } } }
        rule.mainClock.advanceTimeBy(1000)
    }

    private fun tap(tag: String) { rule.onNodeWithTag(tag).performSemanticsAction(SemanticsActions.OnClick); rule.mainClock.advanceTimeBy(1200) }

    @Test fun nextWalksEveryStepAndGoHomeEndsIt() {
        start()
        NewsStep.entries.forEachIndexed { i, step ->
            rule.onNodeWithTag("newsStep_${step.name}").assertExists()
            if (i < NewsStep.entries.lastIndex) tap("newsNext")
        }
        tap("newsNotes")
        assertEquals(1, notes)
        tap("newsNext")
        assertEquals(true, ended)
    }

    @Test fun backGoesOneStepAndSkipEndsWithoutFinishing() {
        start()
        tap("newsNext"); tap("newsNext")
        rule.onNodeWithTag("newsStep_WEATHER").assertExists()
        tap("newsBack")
        rule.onNodeWithTag("newsStep_LOOK").assertExists()
        tap("newsSkip")
        assertEquals(false, ended)
    }
}
