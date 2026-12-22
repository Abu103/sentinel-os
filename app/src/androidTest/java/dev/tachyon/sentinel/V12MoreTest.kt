package dev.tachyon.sentinel

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.Signal
import dev.tachyon.sentinel.ui.home.PowerLink
import dev.tachyon.sentinel.ui.sheets.SignalsPanel
import dev.tachyon.sentinel.ui.theme.HudTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import org.junit.Test

/** GROUPED SIGNALS and the POWER LINK sweep. */
class V12MoreTest {
    @get:Rule val rule = createComposeRule()
    private fun sig(k: String, pkg: String, app: String) = Signal(k, pkg, 0, k, "hi", 1, ongoing = false, summary = false, app = app)

    @Test fun signalsFromOneAppFoldAndOpen() {
        val gone = mutableListOf<String>()
        val list = listOf(sig("a1", "com.chat", "Chat"), sig("a2", "com.chat", "Chat"), sig("m1", "com.mail", "Mail"))
        rule.setContent { HudTheme(Settings(), 12, null) { SignalsPanel(list, emptyList(), Settings(), { _, _ -> null }, {}, {}, {}, onDismiss = { gone += it.key }) } }
        rule.onNodeWithText("×2 ▾").assertExists()
        rule.onNodeWithTag("group_com.chat").performClick()
        rule.onNodeWithText("×2 ▴").assertExists()
        // a group's head folds back, then swiping it left dismisses the whole group
        rule.onNodeWithTag("group_com.chat").performClick()
        rule.onNodeWithTag("group_com.chat").performTouchInput { swipeLeft() }
        rule.runOnIdle { assertEquals(listOf("a1", "a2"), gone) }
    }

    @Test fun powerLinkTracesTheEdgeAndLeaves() {
        rule.mainClock.autoAdvance = false
        var done = false
        rule.setContent { HudTheme(Settings(), 12, null) { PowerLink(43, 80) { done = true } } }
        rule.mainClock.advanceTimeBy(1600)
        rule.onNodeWithText("43%").assertExists()
        rule.onNodeWithText("· FULL IN 1H 20M").assertExists()
        rule.mainClock.advanceTimeBy(1600)
        assertEquals(true, done)
    }
}
