package dev.tachyon.sentinel

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.Track
import dev.tachyon.sentinel.ui.home.PlayerExtras
import dev.tachyon.sentinel.ui.home.Progress
import dev.tachyon.sentinel.ui.theme.HudTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** PLAYER SCRUB, UP NEXT, VOLUME and SLEEP TIMER. */
class PlayerExtrasTest {
    @get:Rule val rule = createComposeRule()
    private val song = Track("HALCYON 9", "ORBITAL", null, false, "MUSIC", duration = 200_000, next = "B SIDE")

    @Test fun theBarSeeksWhereYouLetGo() {
        var at = -1f
        rule.setContent { HudTheme(Settings(), 12, null) { Progress(.2f, { at = it }) } }
        rule.onNodeWithTag("seek").performSemanticsAction(SemanticsActions.SetProgress) { it(.75f) }
        rule.runOnIdle { assertEquals(.75f, at) }
    }

    @Test fun extrasShowTheNextSongVolumeAndSleep() {
        rule.setContent { HudTheme(Settings(), 12, null) { Column { PlayerExtras(song, preview = true) } } }
        rule.onNodeWithText("UP NEXT · B SIDE").assertExists()
        rule.onNodeWithTag("volume").assertExists(); rule.onNodeWithText("SLEEP").assertExists()
    }
}
