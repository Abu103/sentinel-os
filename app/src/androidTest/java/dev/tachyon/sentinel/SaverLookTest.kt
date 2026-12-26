package dev.tachyon.sentinel

import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.shownAt
import dev.tachyon.sentinel.ui.theme.HudTheme
import dev.tachyon.sentinel.ui.theme.LocalMotion
import dev.tachyon.sentinel.ui.theme.LocalTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

class SaverLookTest {
    @get:Rule val rule = createComposeRule()

    @Test fun saverForcesBlackAndStopsMotion() {
        var motion = true; var bg: Color? = null
        rule.setContent { HudTheme(Settings().shownAt(12, saver = true), 12, null) { motion = LocalMotion.current; bg = LocalTokens.current.bg } }
        rule.runOnIdle { assertFalse(motion); assertEquals(Color.Black, bg) }
    }

    @Test fun saverOffKeepsTheUsualLook() {
        var motion = false; var bg: Color? = null
        rule.setContent { HudTheme(Settings().shownAt(12, saver = false), 12, null) { motion = LocalMotion.current; bg = LocalTokens.current.bg } }
        rule.runOnIdle { assertEquals(true, motion); assertEquals(Color(0xFF050505), bg) }
    }
}
