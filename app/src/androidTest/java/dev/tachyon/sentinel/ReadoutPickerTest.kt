package dev.tachyon.sentinel

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import dev.tachyon.sentinel.data.Readout
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.system.Access
import dev.tachyon.sentinel.ui.settings.Grants
import dev.tachyon.sentinel.ui.settings.ReadoutPicker
import dev.tachyon.sentinel.ui.theme.HudTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** The READOUTS page: pick a slot, then a readout from the tiles. */
class ReadoutPickerTest {
    @get:Rule val rule = createComposeRule()

    @Test fun pickingFillsTheSlotAndMovesOn() {
        var s by mutableStateOf(Settings(slots = listOf(Readout.PWR, Readout.NOTIF, Readout.WX)))
        rule.setContent { HudTheme(s, 12, null) { Column(Modifier.verticalScroll(rememberScrollState())) { ReadoutPicker(s, Access(), Grants()) { f -> s = f(s) } } } }
        rule.onNodeWithText("Compass heading").assertExists()
        rule.onNodeWithTag("slot_1").performClick()
        rule.onNodeWithText("PICK FOR SLOT 02").assertExists()
        rule.onNodeWithTag("pick_HDG").performScrollTo().performClick()
        rule.runOnIdle { assertEquals(listOf(Readout.PWR, Readout.HDG, Readout.WX), s.slots) }
        // the next slot is picked, and a readout already in use swaps places
        rule.onNodeWithText("PICK FOR SLOT 03").assertExists()
        rule.onNodeWithTag("pick_PWR").performScrollTo().performClick()
        rule.runOnIdle { assertEquals(listOf(Readout.WX, Readout.HDG, Readout.PWR), s.slots) }
    }
}
