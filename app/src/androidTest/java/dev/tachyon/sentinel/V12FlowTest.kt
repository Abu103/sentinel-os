package dev.tachyon.sentinel

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.launch.BootSequence
import dev.tachyon.sentinel.ui.launch.bootLines
import dev.tachyon.sentinel.ui.theme.HudTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** What 1.2 adds on screen: the boot sequence. */
class V12FlowTest {
    @get:Rule val rule = createComposeRule()

    @Test fun bootShowsEachLineThenHandsOverToHome() {
        var done = false
        rule.mainClock.autoAdvance = false
        rule.setContent { HudTheme(Settings(), 12, null) { BootSequence(bootLines("1.2.0", 3, "TACHY-01")) { done = true } } }
        rule.mainClock.advanceTimeBy(1_000)
        rule.onNodeWithText("SIGNALS ......... 03").assertExists()
        rule.onNodeWithText("UNIT TACHY-01 ONLINE").assertExists()
        rule.mainClock.advanceTimeBy(1_000)
        assertTrue(done)
    }
}
