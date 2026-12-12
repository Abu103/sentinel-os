package dev.tachyon.sentinel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import dev.tachyon.sentinel.ui.settings.NewPalette
import dev.tachyon.sentinel.ui.settings.PaletteEditor
import org.junit.Assert.assertEquals
import androidx.compose.ui.test.onNodeWithText
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.launch.BootSequence
import dev.tachyon.sentinel.ui.launch.bootLines
import dev.tachyon.sentinel.ui.theme.HudTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** What 1.2 adds on screen: the boot sequence and the palette editor. */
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

    @Test fun aNewPaletteSavesAndGoesInUse() {
        var s by mutableStateOf(Settings())
        rule.setContent { HudTheme(s, 12, null) { PaletteEditor(NewPalette, true, { s = it(s) }) {} } }
        rule.onNodeWithTag("color_4").performClick()
        rule.onNodeWithContentDescription("#FFB020").performScrollTo().performClick()
        rule.onNodeWithTag("paletteSave").performClick()
        rule.runOnIdle { assertEquals("MY · NIGHT OPS", s.palette); assertEquals(0xFFFFB020, s.accent); assertEquals(1, s.myPalettes.size) }
    }
}
