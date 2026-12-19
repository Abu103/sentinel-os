package dev.tachyon.sentinel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import dev.tachyon.sentinel.data.Face
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.faces.RollFace
import dev.tachyon.sentinel.ui.faces.cityCode
import dev.tachyon.sentinel.ui.faces.clockState
import dev.tachyon.sentinel.ui.theme.HudTheme
import org.junit.Rule
import org.junit.Test
import java.time.LocalDateTime

/** ROLL's world times line, and the toggle that hides it. */
class RollWorldTest {
    @get:Rule val rule = createComposeRule()

    @Test fun worldTimesHideWhenTurnedOff() {
        var s by mutableStateOf(Settings(face = Face.ROLL))
        rule.setContent { HudTheme(s, 12, null) { RollFace(clockState(LocalDateTime.of(2026, 12, 19, 9, 41), s), s) } }
        val first = cityCode(s.worldTimes.first().name)
        rule.onNodeWithText(first).assertExists()
        s = s.copy(showWorld = false)
        rule.onNodeWithText(first).assertDoesNotExist()
    }
}
