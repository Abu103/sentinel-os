package dev.tachyon.sentinel

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.sheets.LocalSheetBlur
import dev.tachyon.sentinel.ui.sheets.LocalSheetTally
import dev.tachyon.sentinel.ui.sheets.Sheet
import dev.tachyon.sentinel.ui.sheets.SheetTally
import dev.tachyon.sentinel.ui.sheets.frostedBehindSheets
import dev.tachyon.sentinel.ui.theme.HudTheme
import org.junit.Rule
import org.junit.Test

class BlurSheetsTest {
    @get:Rule val rule = createComposeRule()

    private fun host(blur: Boolean, motion: Boolean) {
        val tally = SheetTally()
        rule.setContent {
            HudTheme(Settings(blurSheets = blur, motion = motion), 12, null) {
                CompositionLocalProvider(LocalSheetTally provides tally, LocalSheetBlur provides (blur && motion)) {
                    Box(Modifier.fillMaxSize().frostedBehindSheets(blur, tally)) {
                        Sheet({}) { HudText("PANEL") }
                    }
                }
            }
        }
    }

    @Test fun frostedLayerShowsWhenASheetOpens() {
        host(blur = true, motion = true)
        rule.onNodeWithTag("sheet").assertExists()
        rule.onNodeWithTag("frostedLayer").assertExists()
    }

    @Test fun frostedLayerStaysOffWithBlurOff() {
        host(blur = false, motion = true)
        rule.onNodeWithTag("sheet").assertExists()
        rule.onNodeWithTag("frostedLayer").assertDoesNotExist()
    }

    @Test fun frostedLayerStaysOffWhenMotionIsOff() {
        host(blur = true, motion = false)
        rule.onNodeWithTag("sheet").assertExists()
        rule.onNodeWithTag("frostedLayer").assertDoesNotExist()
    }
}
