package dev.tachyon.sentinel

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import dev.tachyon.sentinel.data.Action
import dev.tachyon.sentinel.data.Language
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.UpdateChannel
import dev.tachyon.sentinel.ui.home.CheckupPage
import dev.tachyon.sentinel.ui.theme.HudTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** CHECKUP: the side page reuses the CHECKUP cards and keeps the page switch. */
class CheckupPageTest {
    @get:Rule val rule = createComposeRule()
    private val s = Settings(language = Language.ENGLISH, updates = UpdateChannel.OFF)

    @Test fun showsTheFourCardsAndSwitchesPages() {
        var closed = 0; var page: Action? = null
        rule.setContent { HudTheme(s, 12, null) { CheckupPage({ closed++ }, { page = it }) } }
        rule.waitUntil(5_000) { rule.onAllNodesWithTag("check_BATTERY").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithTag("checkupPage").assertExists()
        rule.onNodeWithText("YOUR PHONE").assertExists()
        rule.onNodeWithTag("check_BATTERY").assertExists()
        rule.onNodeWithTag("check_STORAGE").assertExists()
        rule.onNodeWithTag("check_TEMPERATURE").performScrollTo().assertExists()
        rule.onNodeWithTag("check_SYSTEM").performScrollTo().assertExists()
        rule.onNodeWithTag("sidePrev").performClick()
        rule.onNodeWithTag("sideClose").performClick()
        rule.runOnIdle { assertEquals(Action.SYSTEM, page); assertEquals(1, closed) }
    }
}
