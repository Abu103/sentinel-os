package dev.tachyon.sentinel

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.tachyon.sentinel.data.Release
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.system.UpdateState
import dev.tachyon.sentinel.ui.sheets.UpdateSheet
import dev.tachyon.sentinel.ui.theme.HudTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class UpdateSheetTest {
    @get:Rule val rule = createComposeRule()

    // the sheet shows the jump and the notes by area; the first area is open, the others open on a tap, and the buttons answer
    @Test fun itShowsWhatsNewAndAnswersTheButtons() {
        val notes = "### New since v1.2.0-beta.255\n- Player: four new looks (fb997d2)\n- Double-tap opens SIGNALS (acfeffe)"
        val r = Release("v1.3.0-beta.400", "page", "https://x/s.apk", 5_400_000, beta = true, notes = notes, date = "2026-12-19")
        val did = mutableListOf<String>()
        rule.setContent { HudTheme(Settings(), 12, null) { UpdateSheet(r, "1.2.1", UpdateState.Idle, { did += "install" }, { did += "page" }, { did += "later" }) { did += "close" } } }
        rule.onNodeWithText("1.3.0").assertExists(); rule.onNodeWithText("BETA").assertExists(); rule.onNodeWithText("5.1 MB").assertExists()
        rule.onNodeWithText("Four new looks").assertExists()
        rule.onNodeWithText("Double-tap opens SIGNALS").assertDoesNotExist()
        rule.onNodeWithText("OTHER").performClick()
        rule.onNodeWithText("Double-tap opens SIGNALS").assertExists()
        rule.onNodeWithTag("updateInstall").performClick()
        rule.onNodeWithTag("updateLater").performClick()
        assertEquals(listOf("install", "later"), did)
    }

    @Test fun theInstallButtonShowsTheDownload() {
        rule.setContent { HudTheme(Settings(), 12, null) { UpdateSheet(Release("v1.3.0", "page", "https://x/s.apk"), "1.2.1", UpdateState.Downloading(.42f), {}, {}, {}) {} } }
        rule.onNodeWithText("DOWNLOADING 42%").assertExists()
    }
}
