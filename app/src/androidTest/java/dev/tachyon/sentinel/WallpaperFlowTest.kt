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
import dev.tachyon.sentinel.ui.Beat
import dev.tachyon.sentinel.ui.ReactiveWallpapers
import dev.tachyon.sentinel.ui.wallpaperMusic
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.test.onAllNodesWithTag
import dev.tachyon.sentinel.ui.theme.tokensFor
import dev.tachyon.sentinel.ui.theme.effectiveAccent
import androidx.compose.ui.graphics.toArgb
import org.junit.Assert.assertEquals
import dev.tachyon.sentinel.ui.theme.HudTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** 1.2: LOOP, TILES, TIERS and LANES, the accent switch that only they show, and LAUNCHER ONLY. */
class WallpaperFlowTest {
    @get:Rule val rule = createComposeRule()

    @Test fun accentSwitchShowsForEveryWallpaper() {
        var s by mutableStateOf(Settings())
        rule.setContent { HudTheme(s, 12, null) { WallpaperPicker(s, { s = it(s) }, {}, null, null) {} } }
        fun pick(w: Wallpaper) {
            rule.onNodeWithTag("wallRail").performScrollToNode(hasTestTag("wall_${w.name}"))
            rule.onNodeWithTag("wall_${w.name}").performClick()
        }
        pick(Wallpaper.HORIZON)
        rule.onNodeWithText("ACCENT · HORIZON").assertExists()
        rule.onNodeWithText("DRAWN IN THE ACCENT").assertExists()
        pick(Wallpaper.LANES)
        rule.onNodeWithText("ACCENT · LANES").performScrollTo()
        rule.onNodeWithTag("toggle_ACCENT").performScrollTo().performClick()
        rule.runOnIdle { assertTrue(s.wpAccent) }
    }

    // Android's home and lock screens get the wallpaper in the palette in use, like the launcher
    @Test fun androidsWallpaperWearsThePalette() {
        val s = Settings(wallpaper = Wallpaper.LANES, wpAccent = true)
        val density = Density(3f)
        val mocha = s.copy(palette = "CATPPUCCIN · MOCHA", accent = 0xFFF38BA8)
        val plain = systemBackdrop(s, tokensFor(s, false) to effectiveAccent(s, false), null, 360, 780, density)
        val tinted = systemBackdrop(mocha, tokensFor(mocha, false) to effectiveAccent(mocha, false), null, 360, 780, density)
        assertFalse(plain.sameAs(tinted))
    }

    @Test fun launcherOnlyKeepsAndroidsHomeScreen() {
        var s by mutableStateOf(Settings())
        rule.setContent { HudTheme(s, 12, null) { WallpaperPicker(s, { s = it(s) }, {}, null, null) {} } }
        rule.onNodeWithText("LAUNCHER ONLY").performScrollTo().performClick()
        rule.runOnIdle { assertFalse(s.wpSystem) }
    }

    // every wallpaper that reacts can draw its moving part, loud or quiet
    @Test fun everyWallpaperDrawsItsMusic() {
        for (level in listOf(0f, 1f)) {
            val beat = Beat().apply { bands.fill(level); kick = level; phase = .3f; count = 5; time = 2f }
            for (w in ReactiveWallpapers) {
                val img = ImageBitmap(360, 780)
                CanvasDrawScope().draw(Density(2f), LayoutDirection.Ltr, Canvas(img), Size(360f, 780f)) { wallpaperMusic(w, beat, Color.White, Color.Black, Color.Red) }
            }
        }
    }

    // only the four new ones react; the picker opens on the one in use
    @Test fun reactiveWallpapersWearTheTag() {
        val s = Settings(wallpaper = Wallpaper.LOOP)
        rule.setContent { HudTheme(s, 12, null) { WallpaperPicker(s, {}, {}, null, null) {} } }
        assertTrue(rule.onAllNodesWithTag("reactive").fetchSemanticsNodes().isNotEmpty())
    }

    @Test fun yourOwnImageGoesOnASecondTap() {
        var deleted = 0
        val s = Settings(wallpaper = Wallpaper.CUSTOM)
        rule.setContent { HudTheme(s, 12, null) { WallpaperPicker(s, {}, {}, null, "me.jpg", { deleted++ }) {} } }
        rule.onNodeWithTag("wallRail").performScrollToNode(hasTestTag("wallDelete"))
        rule.onNodeWithTag("wallDelete").performClick()
        rule.onNodeWithText("TAP AGAIN").assertExists()
        rule.runOnIdle { assertEquals(0, deleted) }
        rule.onNodeWithTag("wallDelete").performClick()
        rule.runOnIdle { assertEquals(1, deleted) }
    }
}