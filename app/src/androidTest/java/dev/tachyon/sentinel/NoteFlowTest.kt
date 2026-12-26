package dev.tachyon.sentinel

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.home.NoteLine
import dev.tachyon.sentinel.ui.home.NoteSheet
import dev.tachyon.sentinel.ui.theme.HudTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** The quick note: the line under the clock and its edit sheet. */
class NoteFlowTest {
    @get:Rule val rule = createComposeRule()

    @Test fun noteLineShowsTheNoteAndOpensTheEditor() {
        var edited = false
        rule.setContent { HudTheme(Settings(), 12, null) { NoteLine("buy milk", { edited = true }) } }
        rule.onNodeWithText("buy milk").assertExists()
        rule.onNodeWithTag("noteLine").performClick()
        rule.runOnIdle { assertTrue(edited) }
    }

    @Test fun emptyNoteLineOffersToAddOne() {
        var edited = false
        rule.setContent { HudTheme(Settings(), 12, null) { NoteLine("", { edited = true }) } }
        rule.onNodeWithTag("noteAdd").assertExists()
        rule.onNodeWithTag("noteAdd").performClick()
        rule.runOnIdle { assertTrue(edited) }
    }

    @Test fun noteSheetSavesAnEdit() {
        var saved: String? = null
        var cleared = false
        var closed = false
        rule.setContent { HudTheme(Settings(), 12, null) { NoteSheet("old note", { saved = it }, { cleared = true }, { closed = true }) } }
        rule.onNodeWithTag("noteField").performTextClearance()
        rule.onNodeWithTag("noteField").performTextInput("buy milk")
        rule.onNodeWithTag("noteSave").performClick()
        rule.runOnIdle { assertEquals("buy milk", saved); assertTrue(closed); assertFalse(cleared) }
    }

    @Test fun noteSheetClearsTheNote() {
        var saved: String? = null
        var cleared = false
        var closed = false
        rule.setContent { HudTheme(Settings(), 12, null) { NoteSheet("old note", { saved = it }, { cleared = true }, { closed = true }) } }
        rule.onNodeWithTag("noteClear").performClick()
        rule.runOnIdle { assertTrue(cleared); assertTrue(closed); assertEquals(null, saved) }
    }

    @Test fun noteFieldAndActionsStayOnScreenWhenFocused() {
        var saved: String? = null
        rule.setContent { HudTheme(Settings(), 12, null) { NoteSheet("old note", { saved = it }, {}, {}) } }
        rule.onNodeWithTag("noteField").performClick()
        rule.onNodeWithTag("noteField").assertIsDisplayed()
        rule.onNodeWithTag("noteField").performTextClearance()
        rule.onNodeWithTag("noteField").performTextInput("buy milk")
        rule.onNodeWithTag("noteSave").assertIsDisplayed().performClick()
        rule.runOnIdle { assertEquals("buy milk", saved) }
    }
}
