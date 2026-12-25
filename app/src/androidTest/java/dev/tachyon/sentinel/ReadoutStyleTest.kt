package dev.tachyon.sentinel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import dev.tachyon.sentinel.data.Readout
import dev.tachyon.sentinel.data.ReadoutStyle
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.home.Readouts
import dev.tachyon.sentinel.ui.theme.HudTheme
import org.junit.Rule
import org.junit.Test

class ReadoutStyleTest {
    @get:Rule val rule = createComposeRule()

    @Test fun pillsAndRingsKeepTheReadouts() {
        var style by mutableStateOf(ReadoutStyle.PILLS)
        rule.setContent {
            HudTheme(Settings(readoutStyle = style), 12, null) {
                Readouts(listOf(Readout.PWR, Readout.NOTIF), mapOf(Readout.PWR to "84%", Readout.NOTIF to "3"), false, style = style, soft = true, icons = true)
            }
        }
        rule.onNodeWithTag("readout_PWR").assertExists()
        rule.onNodeWithText("84%").assertExists()
        rule.onNodeWithText("3").assertExists()
        rule.runOnIdle { style = ReadoutStyle.RINGS }
        rule.onNodeWithTag("readout_PWR").assertExists()
        rule.onNodeWithText("84%").assertExists()
        rule.onNodeWithText("3").assertExists()
    }
}
