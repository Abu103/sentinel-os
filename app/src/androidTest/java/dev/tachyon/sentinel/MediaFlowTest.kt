package dev.tachyon.sentinel

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import dev.tachyon.sentinel.data.MediaAction
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.Track
import dev.tachyon.sentinel.ui.home.MediaBar
import dev.tachyon.sentinel.ui.theme.HudTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class MediaFlowTest {
    @get:Rule val rule = createComposeRule()

    @Test fun dockBarShowsTrackAndControlsPlayer() {
        val sent = mutableListOf<MediaAction>(); var expanded = false; var dismissed = false
        val track = Track("Signal Lost", "Unit 07", null, playing = true, app = "Spotify", duration = 200_000)
        rule.setContent { HudTheme(Settings(), 12, null) { MediaBar(track, sent::add, { expanded = true }, { dismissed = true }) } }
        rule.onNodeWithText("SIGNAL LOST").performClick()
        rule.onNodeWithContentDescription("Pause").performClick()
        rule.onNodeWithContentDescription("Next track").performClick()
        rule.onNodeWithTag("mediaBar").performTouchInput { swipeLeft() } // no close button: swiping it away dismisses
        rule.runOnIdle {
            assertEquals(listOf(MediaAction.TOGGLE, MediaAction.NEXT), sent)
            assertEquals(true, expanded); assertEquals(true, dismissed)
        }
    }
}
