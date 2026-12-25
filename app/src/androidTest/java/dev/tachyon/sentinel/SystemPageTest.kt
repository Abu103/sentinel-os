package dev.tachyon.sentinel

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import dev.tachyon.sentinel.data.Action
import dev.tachyon.sentinel.data.Language
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.UpdateChannel
import dev.tachyon.sentinel.ui.home.SystemPage
import dev.tachyon.sentinel.ui.theme.HudTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** SYSTEM: the live stats page and its page switch. */
class SystemPageTest {
    @get:Rule val rule = createComposeRule()
    private val s = Settings(language = Language.ENGLISH, updates = UpdateChannel.OFF)

    @Test fun showsTheStatsAndSwitchesPages() {
        var closed = 0; var page: Action? = null
        rule.setContent { HudTheme(s, 12, null) { SystemPage(s, { closed++ }, { page = it }) } }
        rule.onNodeWithTag("systemPage").assertExists()
        rule.onNodeWithText("SYSTEM").assertExists()
        rule.onNodeWithText("BATTERY").assertExists()
        rule.onNodeWithText("UPDATES").assertExists()
        rule.onNodeWithText("UPDATE CHECK IS OFF · TURN IT ON IN SYSTEM").assertExists()
        rule.onNodeWithTag("openCheckup").performScrollTo().performClick()
        rule.runOnIdle { assertEquals(Action.CHECKUP, page) }
        page = null
        rule.onNodeWithTag("sidePrev").performClick()
        rule.onNodeWithTag("sideClose").performClick()
        rule.runOnIdle { assertEquals(Action.AGENDA, page); assertEquals(1, closed) }
    }
}
