package dev.tachyon.sentinel

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.Signal
import dev.tachyon.sentinel.ui.sheets.SignalsPanel
import dev.tachyon.sentinel.ui.theme.HudTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Assert.assertTrue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.unit.dp
import org.junit.Test

class SignalsFlowTest {
    @get:Rule val rule = createComposeRule()

    @Test fun oneSignalCanBeDismissedAlone() {
        val gone = mutableListOf<String>()
        val sig = Signal("k1", "com.whatsapp", 0, "Ana", "hi", 1, ongoing = false, summary = false, app = "WhatsApp")
        rule.setContent { HudTheme(Settings(), 12, null) { SignalsPanel(listOf(sig), emptyList(), Settings(), { _, _ -> null }, {}, {}, {}, onDismiss = { gone += it.key }) } }
        rule.onNodeWithContentDescription("Dismiss WHATSAPP").performClick()
        rule.runOnIdle { assertEquals(listOf("k1"), gone) }
    }

    // CLEAR sits at the bottom, by CLOSE, and only shows when there is something to clear
    @Test fun clearSitsAtTheBottomAndClearsAll() {
        var cleared = 0
        var list by mutableStateOf(listOf(Signal("k1", "com.whatsapp", 0, "Ana", "hi", 1, ongoing = false, summary = false, app = "WhatsApp")))
        rule.setContent { HudTheme(Settings(), 12, null) { SignalsPanel(list, emptyList(), Settings(), { _, _ -> null }, {}, { cleared++ }, {}) } }
        val clear = rule.onNodeWithTag("clearSignals").getUnclippedBoundsInRoot()
        val close = rule.onNodeWithText("CLOSE").getUnclippedBoundsInRoot()
        assertTrue(clear.top >= close.top - 30.dp && clear.left > close.left)
        rule.onNodeWithTag("clearSignals").performClick()
        rule.runOnIdle { assertEquals(1, cleared); list = emptyList() }
        rule.onNodeWithTag("clearSignals").assertDoesNotExist()
    }
}
