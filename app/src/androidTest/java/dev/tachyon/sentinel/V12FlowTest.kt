package dev.tachyon.sentinel

import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import dev.tachyon.sentinel.ui.settings.NewPalette
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.ui.index.IndexScreen
import dev.tachyon.sentinel.ui.sheets.UnitMenu
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.assertCountEquals
import dev.tachyon.sentinel.ui.settings.PaletteEditor
import org.junit.Assert.assertEquals
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.launch.BootSequence
import dev.tachyon.sentinel.ui.theme.HudTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import dev.tachyon.sentinel.ui.theme.iconFilter
import dev.tachyon.sentinel.data.IconStyle
import dev.tachyon.sentinel.data.Night
import androidx.compose.ui.test.onAllNodesWithText
import dev.tachyon.sentinel.data.Readout
import dev.tachyon.sentinel.ui.home.Power
import dev.tachyon.sentinel.ui.home.Readouts
import androidx.compose.foundation.layout.Column
import dev.tachyon.sentinel.data.MediaAction
import dev.tachyon.sentinel.data.Track
import dev.tachyon.sentinel.data.PlayerLook
import dev.tachyon.sentinel.ui.home.PlayerBody
import dev.tachyon.sentinel.ui.settings.VisualizerPicker
import org.junit.Test

/** What 1.2 adds on screen: the boot sequence, the palette editor and folders. */
class V12FlowTest {
    @get:Rule val rule = createComposeRule()

    @Test fun bootShowsEachLineThenHandsOverToHome() {
        var done = false
        rule.mainClock.autoAdvance = false
        rule.setContent { HudTheme(Settings(), 12, null) { BootSequence("TACHY-01", 3) { done = true } } }
        rule.mainClock.advanceTimeBy(2_100)
        rule.onNodeWithText("CORE · SENSORS · SIGNALS 03 · OK").assertExists()
        rule.onNodeWithText("UNIT TACHY-01 ONLINE").assertExists()
        assertTrue(!done)
        rule.mainClock.advanceTimeBy(1_300)
        assertTrue(done)
    }

    @Test fun aNewPaletteSavesAndGoesInUse() {
        var s by mutableStateOf(Settings())
        rule.setContent { HudTheme(s, 12, null) { PaletteEditor(NewPalette, true, { s = it(s) }) {} } }
        rule.onNodeWithTag("color_4").performClick()
        rule.onNodeWithContentDescription("#FFB020").performScrollTo().performClick()
        rule.onNodeWithTag("paletteSave").performClick()
        rule.runOnIdle { assertEquals("MY · NIGHT OPS", s.palette); assertEquals(0xFFFFB020, s.accent); assertEquals(1, s.myPalettes.size) }
    }

    @Test fun anAppGoesIntoANewFolderAndTheIndexShowsIt() {
        var s by mutableStateOf(Settings())
        val camera = AppEntry("pkg.camera/.Main#0", "pkg.camera", "Camera", 0)
        rule.setContent { HudTheme(s, 12, null) { Box(Modifier.fillMaxSize()) { UnitMenu(camera, s, { s = it(s) }, {}, {}, {}) } } }
        rule.onNodeWithTag("newFolder").performClick()
        rule.onNodeWithTag("folderName").performTextInput("media")
        rule.onNodeWithTag("folderSave").performClick()
        rule.runOnIdle { assertEquals(mapOf("MEDIA" to listOf(camera.key)), s.folders) }
    }

    @Test fun foldersSitAtTheTopOfTheIndex() {
        val camera = AppEntry("pkg.camera/.Main#0", "pkg.camera", "Camera", 0)
        val music = AppEntry("pkg.music/.Main#0", "pkg.music", "Music", 0)
        val s = Settings(folders = mapOf("MEDIA" to listOf(camera.key)))
        rule.setContent { HudTheme(s, 12, null) { IndexScreen(listOf(camera, music), s, emptyMap(), { null }, {}, {}, {}, {}) } }
        // MUSIC lies loose; CAMERA waits inside MEDIA until it opens
        rule.onNodeWithTag("folder_MEDIA").assertExists()
        rule.onAllNodesWithTag("rowLabel", useUnmergedTree = true).assertCountEquals(1)
        rule.onNodeWithTag("folder_MEDIA").performClick()
        rule.onAllNodesWithTag("rowLabel", useUnmergedTree = true).assertCountEquals(2)
    }

    // the picker shows every look as a card, and a tap picks it
    @Test fun playerLookPickerPicksALook() {
        // the demo track plays forever, so the clock only moves when the test moves it
        rule.mainClock.autoAdvance = false
        var s by mutableStateOf(Settings())
        rule.setContent { HudTheme(s, 12, null) { VisualizerPicker(s, { s = it(s) }, true, {}, {}) } }
        rule.mainClock.advanceTimeBy(500)
        rule.onNodeWithTag("playerRail").performScrollToNode(hasTestTag("player_CONSOLE"))
        rule.onNodeWithTag("player_CONSOLE").performClick()
        rule.mainClock.advanceTimeBy(500)
        // a tap only picks it; APPLY sets it, like WALLPAPER
        assertEquals(PlayerLook.CLASSIC, s.playerLook)
        rule.onNodeWithTag("vizApply").performClick()
        assertEquals(PlayerLook.CONSOLE, s.playerLook)
    }

    // each look shows the track and works its controls; video keeps CLASSIC
    @Test fun everyPlayerLookPlays() {
        val track = Track("Low Orbit", "Halcyon 9", null, playing = true, app = "Music", duration = 254_000, position = 83_000, updatedAt = android.os.SystemClock.elapsedRealtime())
        var look by mutableStateOf(PlayerLook.CLASSIC); var video by mutableStateOf(false)
        val pressed = mutableListOf<MediaAction>()
        rule.mainClock.autoAdvance = false
        rule.setContent { HudTheme(Settings(), 12, null) { Column { PlayerBody(track, video, { pressed += it }, {}, {}, Settings(playerLook = look)) } } }
        for ((l, open) in listOf(PlayerLook.CLASSIC to "OPEN MUSIC →", PlayerLook.IMMERSE to "OPEN MUSIC →", PlayerLook.CONSOLE to "[ OPEN MUSIC ]")) {
            look = l; rule.mainClock.advanceTimeBy(500)
            rule.onNodeWithText(open).assertExists(); rule.onNodeWithText("HALCYON 9").assertExists()
            rule.onNodeWithContentDescription("Pause").performClick()
        }
        assertEquals(List(3) { MediaAction.TOGGLE }, pressed)
        look = PlayerLook.CONSOLE; video = true; rule.mainClock.advanceTimeBy(500)
        rule.onNodeWithText("OPEN MUSIC →").assertExists()
    }

    // while charging PWR says so and runs the sweep, which never idles, so the test moves the clock
    @Test fun chargingSweepsPower() {
        rule.mainClock.autoAdvance = false
        rule.setContent { HudTheme(Settings(), 12, null) { Readouts(listOf(Readout.PWR, Readout.NET), mapOf(Readout.PWR to "43%"), false, power = Power(43, true)) } }
        rule.mainClock.advanceTimeBy(800)
        rule.onAllNodesWithText("CHARGING").assertCountEquals(1)
    }

    // at night every app icon is tinted red, color or not; by day COLOR icons keep their colors
    @Test fun nightTintsTheIcons() {
        var night: androidx.compose.ui.graphics.ColorFilter? = null; var day: androidx.compose.ui.graphics.ColorFilter? = androidx.compose.ui.graphics.ColorFilter.tint(androidx.compose.ui.graphics.Color.Red)
        rule.setContent {
            HudTheme(Settings(night = Night.ON, iconStyle = IconStyle.COLOR), 12, null) { night = iconFilter(IconStyle.COLOR) }
            HudTheme(Settings(night = Night.OFF, iconStyle = IconStyle.COLOR), 12, null) { day = iconFilter(IconStyle.COLOR) }
        }
        rule.runOnIdle { assertTrue(night != null); assertEquals(null, day) }
    }
}
