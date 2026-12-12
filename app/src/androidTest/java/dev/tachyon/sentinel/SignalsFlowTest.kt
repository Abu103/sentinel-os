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
}
