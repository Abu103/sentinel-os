package dev.tachyon.sentinel

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import dev.tachyon.sentinel.ui.theme.LocalTokens
import androidx.compose.ui.unit.dp
import dev.tachyon.sentinel.data.BlockLayout
import dev.tachyon.sentinel.data.DateFmt
import dev.tachyon.sentinel.data.Face
import dev.tachyon.sentinel.data.FontId
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.faces.ClockFace
import dev.tachyon.sentinel.ui.faces.clockState
import dev.tachyon.sentinel.ui.theme.HudTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.time.LocalDateTime

/** BLOCK draws nothing outside its own box in any typeface or layout, so nothing around it can cut its digits. */
class BlockFaceTest {
    @get:Rule val rule = createComposeRule()

    @Test fun minutesAreNeverCut() {
        var s by mutableStateOf(Settings(face = Face.BLOCK))
        rule.setContent {
            HudTheme(s, 12, null) {
                Box(Modifier.width(344.dp).background(LocalTokens.current.bg).padding(vertical = 40.dp).testTag("around")) {
                    ClockFace(clockState(LocalDateTime.of(2026, 12, 11, 13, 31, 27), s), s, {}, Modifier.testTag("face"))
                }
            }
        }
        for (font in FontId.entries - FontId.CUSTOM) for (layout in BlockLayout.entries) for (date in listOf(DateFmt.OFF, DateFmt.ISO)) for (secs in listOf(true, false)) {
            s = Settings(face = Face.BLOCK, font = font, block = layout, date = date, secs = secs)
            rule.waitForIdle()
            val around = rule.onNodeWithTag("around"); val face = rule.onNodeWithTag("face").fetchSemanticsNode().boundsInRoot
            val top = around.fetchSemanticsNode().boundsInRoot.top
            val image = around.captureToImage().asAndroidBitmap(); val bg = image.getPixel(0, 0)
            // rows above and below the face, one pixel clear of its edges for anti-aliasing
            val outside = (0 until (face.top - top).toInt() - 1) + ((face.bottom - top).toInt() + 1 until image.height)
            val stray = outside.count { y -> (0 until image.width).any { x -> image.getPixel(x, y) != bg } }
            assertEquals("$font $layout date=$date secs=$secs draws outside its box", 0, stray)
        }
    }

    @Test fun faceHoldsStillAsTheSecondsTick() {
        var s by mutableStateOf(Settings(face = Face.BLOCK, secs = true)); var second by mutableStateOf(7)
        rule.setContent {
            HudTheme(s, 12, null) { Box(Modifier.width(344.dp)) { ClockFace(clockState(LocalDateTime.of(2026, 12, 11, 13, 31, second), s), s, {}) } }
        }
        for (font in FontId.entries - FontId.CUSTOM) for (layout in BlockLayout.entries) {
            s = Settings(face = Face.BLOCK, font = font, block = layout, secs = true)
            val lefts = listOf(7, 11, 48, 52).map { second = it; rule.waitForIdle(); rule.onNodeWithText("CHRONO //").fetchSemanticsNode().boundsInRoot.left }
            assertEquals("$font $layout moves with the seconds: $lefts", 1, lefts.distinct().size)
        }
    }
}
