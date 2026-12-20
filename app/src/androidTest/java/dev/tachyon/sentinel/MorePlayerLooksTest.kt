package dev.tachyon.sentinel

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.tachyon.sentinel.data.MediaAction
import dev.tachyon.sentinel.data.PlayerLook
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.Track
import dev.tachyon.sentinel.ui.home.PlayerBody
import dev.tachyon.sentinel.ui.theme.HudTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class MorePlayerLooksTest {
    @get:Rule val rule = createComposeRule()

    // VINYL, ORBIT and TILES pause from their play button; TAPE's keys work like a deck, and PLAY does nothing while it plays
    @Test fun theNewLooksPlayAndTheTapeKeysWork() {
        val track = Track("Low Orbit", "Halcyon 9", null, playing = true, app = "Music", duration = 254_000, position = 83_000, updatedAt = android.os.SystemClock.elapsedRealtime())
        var look by mutableStateOf(PlayerLook.VINYL)
        val pressed = mutableListOf<MediaAction>()
        rule.mainClock.autoAdvance = false
        rule.setContent { HudTheme(Settings(), 12, null) { Column { PlayerBody(track, false, { pressed += it }, {}, {}, Settings(playerLook = look)) } } }
        for (l in listOf(PlayerLook.VINYL, PlayerLook.ORBIT, PlayerLook.TILES)) {
            look = l; rule.mainClock.advanceTimeBy(500)
            rule.onNodeWithText("OPEN MUSIC →").assertExists(); rule.onNodeWithText("HALCYON 9").assertExists()
            rule.onNodeWithContentDescription("Pause").performClick()
        }
        look = PlayerLook.TAPE; rule.mainClock.advanceTimeBy(500)
        rule.onNodeWithText("HALCYON 9").assertExists()
        rule.onNodeWithTag("key_PLAY").performClick()
        rule.onNodeWithTag("key_STOP").performClick()
        rule.onNodeWithTag("key_FF").performClick()
        rule.onNodeWithTag("key_REW").performClick()
        assertEquals(List(3) { MediaAction.TOGGLE } + listOf(MediaAction.TOGGLE, MediaAction.NEXT, MediaAction.PREV), pressed)
    }
}
