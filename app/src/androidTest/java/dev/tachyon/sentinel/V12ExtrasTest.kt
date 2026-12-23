package dev.tachyon.sentinel

import dev.tachyon.sentinel.data.Pic
import dev.tachyon.sentinel.data.Detail
import dev.tachyon.sentinel.data.CalEvent
import dev.tachyon.sentinel.ui.Lucide
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.tachyon.sentinel.data.Face
import dev.tachyon.sentinel.data.Readout
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.faces.clockState
import dev.tachyon.sentinel.ui.home.FaceSwitcher
import dev.tachyon.sentinel.ui.home.MonthPeek
import dev.tachyon.sentinel.ui.home.Power
import dev.tachyon.sentinel.ui.home.ReadoutDetails
import dev.tachyon.sentinel.ui.home.Readouts
import dev.tachyon.sentinel.ui.theme.HudTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

/** What the 1.2 picks add on the home screen: readout details, the month peek and the face switcher. */
class V12ExtrasTest {
    @get:Rule val rule = createComposeRule()

    @Test fun aReadoutOpensItsDetails() {
        var opened: Readout? = null
        rule.setContent { HudTheme(Settings(), 12, null) { Readouts(listOf(Readout.PWR, Readout.SUN, Readout.COUNT), mapOf(Readout.PWR to "62%", Readout.SUN to "SET 19:41", Readout.COUNT to "243 DAYS"),
            false, labels = mapOf(Readout.COUNT to "TRIP"), power = Power(62, false, 380), sun = .5f, onOpen = { opened = it }) } }
        rule.onNodeWithText("TRIP").assertExists()
        rule.onNodeWithTag("readout_SUN").performClick()
        rule.runOnIdle { assertEquals(Readout.SUN, opened) }
    }

    @Test fun detailsShowTheValueThePictureAndTiles() {
        rule.mainClock.autoAdvance = false
        rule.setContent { HudTheme(Settings(), 12, null) { ReadoutDetails(Detail("NET", "4.2 M/S", lines = "WIFI" to "PEAK 9.8 M/S", caption = "LAST MINUTE", pic = Pic.Trace(listOf(.2f, 1f, .5f)), tiles = listOf("CONNECTION" to "WIFI"))) {} } }
        rule.mainClock.advanceTimeBy(1500)
        rule.onNodeWithTag("readoutDetails").assertExists(); rule.onNodeWithText("4.2 M/S").assertExists()
        rule.onNodeWithText("LAST MINUTE").assertExists(); rule.onNodeWithText("CONNECTION").assertExists()
    }

    @Test fun monthPeekShowsTheMonthAndLeadsToClockSettings() {
        var settings = 0; var moved = 0; val today = LocalDate.of(2026, 12, 13)
        val plans = listOf(CalEvent(today, 0, "Ship v1.2", "WORK", 0xFF6FB6FF.toInt()), CalEvent(today.minusDays(4), 0, "Gym", "GYM", 0xFF7AD37A.toInt()))
        rule.setContent { HudTheme(Settings(), 12, null) { MonthPeek(today, java.time.YearMonth.of(2026, 12), plans, { moved += it }, {}, { settings++ }) {} } }
        rule.onNodeWithText("DECEMBER 2026").assertExists()
        rule.onNodeWithTag("dayPlans").assertExists(); rule.onNodeWithText("1 PLAN").assertExists()
        rule.onNodeWithTag("day_2026-12-09").performClick(); rule.onNodeWithText("WED 9 DEC").assertExists()
        rule.onNodeWithTag("cal_WORK").performClick(); rule.onNodeWithText("NOTHING PLANNED").assertExists()
        rule.onNodeWithTag("nextMonth").performClick()
        rule.onNodeWithTag("clockSettings").performClick()
        rule.runOnIdle { assertEquals(1, settings); assertEquals(1, moved) }
    }

    @Test fun theFaceSwitcherWearsTheFaceYouTap() {
        rule.mainClock.autoAdvance = false // some faces animate
        var s by mutableStateOf(Settings())
        val clock = mutableStateOf(clockState(LocalDateTime.of(2026, 12, 13, 8, 23, 5), s))
        rule.setContent { HudTheme(s, 12, null) { Column { FaceSwitcher(clock, s, { f -> s = s.copy(face = f) }) {} } } }
        rule.mainClock.advanceTimeBy(600)
        rule.onNodeWithTag("face_DIAL").performClick()
        rule.mainClock.advanceTimeBy(100)
        assertEquals(Face.DIAL, s.face)
    }

    @Test fun readoutsWearTheirIconsOnTheLine() {
        var icons by mutableStateOf(true)
        rule.setContent { HudTheme(Settings(), 12, null) { Readouts(listOf(Readout.PWR, Readout.NOTIF, Readout.WX), mapOf(Readout.PWR to "76%"), true, power = Power(76, false), icons = icons, sky = "STORM") } }
        rule.onNodeWithTag("badge_PWR").assertExists(); rule.onNodeWithTag("badge_WX").assertExists()
        // the badge is only its own square: no patch of the theme's background around it to show on a wallpaper
        rule.onNodeWithTag("badge_PWR").assertWidthIsEqualTo(20.dp).assertHeightIsEqualTo(20.dp)
        // every Lucide path has to parse, or its badge would draw nothing
        Lucide::class.java.declaredFields.filter { it.type == String::class.java }.forEach { f ->
            assert(androidx.compose.ui.graphics.vector.PathParser().parsePathString(f.get(null) as String).toNodes().isNotEmpty()) { f.name }
        }
        icons = false
        rule.onNodeWithTag("badge_PWR").assertDoesNotExist()
    }

    @Test fun softReadoutsAreTilesWithTheirIconOnAnAccentTile() {
        rule.setContent { HudTheme(Settings(), 12, null) { Readouts(listOf(Readout.PWR, Readout.WX), mapOf(Readout.PWR to "76%"), false, power = Power(76, false), icons = true, sky = "CLEAR", soft = true) } }
        rule.onNodeWithTag("badge_PWR", useUnmergedTree = true).assertWidthIsEqualTo(26.dp)
        rule.onNodeWithText("PWR", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("76%", useUnmergedTree = true).assertExists()
    }
}
