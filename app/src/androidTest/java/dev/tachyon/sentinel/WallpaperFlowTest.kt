package dev.tachyon.sentinel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.Wallpaper
import androidx.compose.ui.unit.Density
import dev.tachyon.sentinel.ui.settings.WallpaperPicker
import dev.tachyon.sentinel.ui.systemBackdrop
import dev.tachyon.sentinel.ui.theme.HudTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** 1.2: LOOP, TILES, TIERS and LANES, the accent switch that only they show, and LAUNCHER ONLY. */
class WallpaperFlowTest {
    @get:Rule val rule = createComposeRule()

    @Test fun accentSwitchShowsForTheNewOnesOnly() {
        var s by mutableStateOf(Settings())
        rule.setContent { HudTheme(s, 12, null) { WallpaperPicker(s, { s = it(s) }, {}, null, null) {} } }
        fun pick(w: Wallpaper) {
            rule.onNodeWithTag("wallRail").performScrollToNode(hasTestTag("wall_${w.name}"))
            rule.onNodeWithTag("wall_${w.name}").performClick()
        }
        pick(Wallpaper.HORIZON)
        rule.onNodeWithText("ACCENT · HORIZON").assertDoesNotExist()
        pick(Wallpaper.LANES)
        rule.onNodeWithText("ACCENT · LANES").performScrollTo()
        rule.onNodeWithTag("toggle_ACCENT").performScrollTo().performClick()
        rule.runOnIdle { assertTrue(s.wpAccent) }
    }

    // a color palette is the launcher's own: Android's home and lock screens get the same picture with any palette
    @Test fun androidsWallpaperIgnoresThePalette() {
        val s = Settings(wallpaper = Wallpaper.LANES, wpAccent = true)
        val density = Density(3f)
        val plain = systemBackdrop(s, null, 360, 780, density)
        assertTrue(plain.sameAs(systemBackdrop(s.copy(palette = "MOCHA", accent = 0xFFF38BA8), null, 360, 780, density)))
    }

    // the accent shows in the launcher at once; Android's home screen takes it only when APPLY is tapped again
    @Test fun applyingAgainSendsTheWallpaperOnceMore() {
        var s by mutableStateOf(Settings(wallpaper = Wallpaper.LANES))
        rule.setContent { HudTheme(s, 12, null) { WallpaperPicker(s, { s = it(s) }, {}, null, null) {} } }
        rule.onNodeWithTag("wallApply").performClick()
        rule.runOnIdle { assertTrue(s.wpApplied > 0) }
    }

    @Test fun launcherOnlyKeepsAndroidsHomeScreen() {
        var s by mutableStateOf(Settings())
        rule.setContent { HudTheme(s, 12, null) { WallpaperPicker(s, { s = it(s) }, {}, null, null) {} } }
        rule.onNodeWithText("LAUNCHER ONLY").performScrollTo().performClick()
        rule.runOnIdle { assertFalse(s.wpSystem) }
    }
}
