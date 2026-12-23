package dev.tachyon.sentinel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.VizColor
import dev.tachyon.sentinel.data.VizSource
import dev.tachyon.sentinel.data.VizStyle
import dev.tachyon.sentinel.ui.settings.VisualizerPicker
import dev.tachyon.sentinel.ui.theme.HudTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** The VISUALIZER page: live players on a rail, a style rail, the options, APPLY and the demo's pause. */
class VisualizerPickerTest {
    @get:Rule val rule = createComposeRule()

    private fun open(start: Settings = Settings(), mic: Boolean = true, ask: () -> Unit = {}): () -> Settings {
        var s by mutableStateOf(start)
        rule.mainClock.autoAdvance = false // the demo plays forever, so the test moves the clock itself
        rule.setContent { HudTheme(s, 12, null) { VisualizerPicker(s, { s = it(s) }, mic, ask, {}) } }
        rule.mainClock.advanceTimeBy(500)
        return { s }
    }

    @Test fun aNewStyleTilePicksItForEveryPlayer() {
        val s = open()
        rule.onNodeWithTag("viz_CASCADE").performScrollTo().performClick()
        rule.mainClock.advanceTimeBy(300)
        assertEquals(VizStyle.CASCADE, s().vizStyle)
        rule.onNodeWithText("CASCADE · DEMO BEAT").assertExists()
    }

    @Test fun liveAudioAsksForTheMicAndSensitivityOnlyCountsThen() {
        var asked = 0
        val s = open(mic = false, ask = { asked++ })
        rule.onNodeWithText("SENSITIVITY IS FOR LIVE AUDIO ONLY").performScrollTo().assertExists()
        rule.onNodeWithText("LIVE AUDIO").performScrollTo().performClick()
        rule.mainClock.advanceTimeBy(300)
        assertEquals(VizSource.LIVE, s().vizSource); assertEquals(1, asked)
        rule.onNodeWithText("SENSITIVITY IS FOR LIVE AUDIO ONLY").assertDoesNotExist()
        rule.onNodeWithTag("vizColor_DUAL").performScrollTo().performClick()
        rule.mainClock.advanceTimeBy(300)
        assertEquals(VizColor.DUAL, s().vizColor)
    }

    @Test fun offFoldsTheOptionsAwayAndTheDemoPauses() {
        val s = open()
        rule.onNodeWithTag("toggle_SHOW").performScrollTo().performClick()
        rule.mainClock.advanceTimeBy(300)
        assertTrue(!s().viz)
        rule.onNodeWithText("VISUALIZER OFF · PLAIN BARS").assertExists()
        rule.onNodeWithTag("styleRail").assertDoesNotExist()
        rule.onNodeWithContentDescription("Pause the demo").performClick()
        rule.mainClock.advanceTimeBy(300)
        rule.onNodeWithContentDescription("Play the demo").assertExists()
    }
}
