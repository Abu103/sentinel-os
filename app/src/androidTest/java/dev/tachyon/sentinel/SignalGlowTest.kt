package dev.tachyon.sentinel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import dev.tachyon.sentinel.data.Signal
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.SignalGlow
import dev.tachyon.sentinel.ui.theme.HudTheme
import org.junit.Rule
import org.junit.Test

class SignalGlowTest {
    @get:Rule val rule = createComposeRule()
    private fun sig(key: String) = Signal(key, "com.app", 0, "Title", "Text", 1L, ongoing = false, summary = false)

    @Test fun aNewSignalGlowsThenFades() {
        rule.mainClock.autoAdvance = false
        var signals by mutableStateOf(listOf(sig("a")))
        rule.setContent { HudTheme(Settings(), 12, null) { SignalGlow(signals, enabled = true) } }
        rule.mainClock.advanceTimeBy(100)
        rule.onNodeWithTag("signalGlow").assertDoesNotExist()
        signals = listOf(sig("a"), sig("b"))
        rule.mainClock.advanceTimeBy(100)
        rule.onNodeWithTag("signalGlow").assertExists()
        rule.mainClock.advanceTimeBy(1500)
        rule.mainClock.advanceTimeBy(100)
        rule.onNodeWithTag("signalGlow").assertDoesNotExist()
    }

    @Test fun glowOffNeverShows() {
        rule.mainClock.autoAdvance = false
        var signals by mutableStateOf(listOf(sig("a")))
        rule.setContent { HudTheme(Settings(), 12, null) { SignalGlow(signals, enabled = false) } }
        rule.mainClock.advanceTimeBy(100)
        signals = listOf(sig("a"), sig("b"))
        rule.mainClock.advanceTimeBy(300)
        rule.onNodeWithTag("signalGlow").assertDoesNotExist()
    }
}
