package dev.tachyon.sentinel

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.theme.DarkTokens
import dev.tachyon.sentinel.ui.theme.HudTheme
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.contrast
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** ALBUM ART ACCENT: the cover picks the accent while it plays, and the picked accent stays when it is off. */
class ArtAccentLookTest {
    @get:Rule val rule = createComposeRule()

    @Test fun albumArtSetsAReadableAccent() {
        var accent = Color.Unspecified
        rule.setContent { HudTheme(Settings(accentFromArt = true), 12, null, Color(0xFF1E50DC)) { accent = LocalAccent.current } }
        rule.runOnIdle {
            assertTrue(contrast(accent, DarkTokens.bg) >= 3.0)
            assertNotEquals(Color(0xFFFF5A60), accent)
        }
    }

    @Test fun accentFromArtOffKeepsThePickedAccent() {
        var accent = Color.Unspecified
        rule.setContent { HudTheme(Settings(accentFromArt = false), 12, null, Color(0xFF1E50DC)) { accent = LocalAccent.current } }
        rule.runOnIdle { assertEquals(Color(0xFFFF5A60), accent) }
    }
}
