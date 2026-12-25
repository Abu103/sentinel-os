package dev.tachyon.sentinel

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.theme.DarkTokens
import dev.tachyon.sentinel.ui.theme.HudTheme
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.contrast
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AppearanceLookTest {
    @get:Rule val rule = createComposeRule()

    @Test fun textScaleGrowsTextAndHighContrastStrengthensTokens() {
        var base = 0f; var scaled = 0f; var dim = Color.Unspecified; var bg = Color.Unspecified
        rule.setContent {
            base = LocalDensity.current.fontScale
            HudTheme(Settings(textScale = 1.3f, highContrast = true), 12, null) {
                scaled = LocalDensity.current.fontScale
                dim = LocalTokens.current.dim; bg = LocalTokens.current.bg
            }
        }
        rule.runOnIdle {
            assertEquals(base * 1.3f, scaled, .001f)
            assertEquals(DarkTokens.bg, bg)
            assertTrue(contrast(dim, bg) > contrast(DarkTokens.dim, DarkTokens.bg))
        }
    }
}
