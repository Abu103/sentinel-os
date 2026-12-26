package dev.tachyon.sentinel

import dev.tachyon.sentinel.data.Action
import dev.tachyon.sentinel.data.HomeSearch
import dev.tachyon.sentinel.data.AppLook
import dev.tachyon.sentinel.data.DateFmt
import dev.tachyon.sentinel.data.Readout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.performTouchInput
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import dev.tachyon.sentinel.ui.sheets.Sheet
import dev.tachyon.sentinel.ui.HudText
import org.junit.Assert.assertFalse
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.platform.app.InstrumentationRegistry
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.Face
import dev.tachyon.sentinel.data.HeaderStyle
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.UiIcons
import dev.tachyon.sentinel.data.IconStyle
import dev.tachyon.sentinel.data.SettingsStore
import dev.tachyon.sentinel.data.dockKeys
import dev.tachyon.sentinel.ui.settings.SystemConfig
import dev.tachyon.sentinel.ui.settings.Grants
import dev.tachyon.sentinel.system.Access
import dev.tachyon.sentinel.ui.sheets.QuickConfig
import dev.tachyon.sentinel.ui.theme.HudTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SettingsFlowTest {
    @get:Rule val rule = createComposeRule()

    private fun app(name: String) = AppEntry("pkg.${name.lowercase()}/.Main#0", "pkg.${name.lowercase()}", name, 0)
    private val apps = listOf(app("Camera"), app("Chrome"), app("Phone"))
    private var current = Settings()

    private fun host(initial: Settings, screen: @Composable (Settings, ((Settings) -> Settings) -> Unit) -> Unit) = rule.setContent {
        var s by remember { mutableStateOf(initial) }
        SideEffect { current = s }
        HudTheme(s, 12, null) { screen(s) { change -> s = change(s) } }
    }

    /** Sections start as a list; this scrolls to one and opens its page. */
    private fun open(title: String) {
        rule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("section_$title"))
        rule.onNodeWithTag("section_$title").performClick()
    }

    @Test fun sectionsOpenOnTheirOwnPageAndBackReturnsToTheList() {
        host(Settings()) { s, update -> SystemConfig(s, apps, update, {}) }
        rule.onNodeWithTag("hexField").assertDoesNotExist()
        open("PALETTE")
        rule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("hexField"))
        rule.onNodeWithTag("section_DISPLAY").assertDoesNotExist()
        rule.onNodeWithTag("settingsSearch").assertDoesNotExist()
        rule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("sectionBack")) // the page has scrolled past its header
        rule.onNodeWithTag("sectionBack").performClick()
        rule.onNodeWithTag("hexField").assertDoesNotExist()
        rule.onNodeWithTag("section_PALETTE").assertExists()
    }

    @Test fun wearingAPaletteShowsItsOwnAccents() {
        host(Settings()) { s, update -> SystemConfig(s, apps, update, {}) }
        open("PALETTE")
        rule.onNodeWithContentDescription("NORD FROST 3").assertDoesNotExist()
        rule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("palette_NORD"))
        rule.onNodeWithTag("palette_NORD").performClick()
        rule.onNode(hasScrollAction()).performScrollToNode(hasContentDescription("NORD FROST 3"))
        rule.onNodeWithContentDescription("NORD FROST 3").performClick()
        rule.runOnIdle { assertEquals("NORD", current.palette); assertEquals(0xFF81A1C1, current.accent) }
    }

    @Test fun theListIsTilesThatShowWhatEachIsSetTo() {
        host(Settings(hidden = listOf(apps[0].key))) { s, update -> SystemConfig(s, apps, update, {}) }
        rule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("section_HIDDEN UNITS"))
        rule.onNode(hasTestTag("section_HIDDEN UNITS") and hasText("1 HIDDEN", substring = true), useUnmergedTree = false).assertExists()
        rule.onNodeWithTag("section_HIDDEN UNITS").performClick()
        rule.onNodeWithTag("miniHidden").assertExists()
    }

    @Test fun searchKeepsTheMatchingSections() {
        host(Settings()) { s, update -> SystemConfig(s, apps, update, {}) }
        rule.onNodeWithTag("settingsSearch").performTextInput("weather")
        rule.onNodeWithTag("section_DISPLAY").assertDoesNotExist()
        rule.onNodeWithTag("section_ATMOS").performClick()
        rule.onNodeWithTag("cityField").assertExists()
    }

    @Test fun quickConfigShowsTheWornFaceWithoutAPicker() {
        host(Settings(face = Face.SLAB)) { s, update -> QuickConfig(QuickTab.CHRONO, s, apps, {}, update, {}, {}) }
        rule.onNodeWithTag("faceHint").assertExists()
        rule.onNodeWithText("SLAB").assertExists()
        rule.onNodeWithText("ORBIT").assertDoesNotExist()
    }

    @Test fun customHexAppliesAndRejectsInvalid() {
        host(Settings()) { s, update -> SystemConfig(s, apps, update, {}) }
        open("PALETTE")
        rule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("hexField"))
        rule.onNodeWithTag("hexField").performTextClearance()
        rule.onNodeWithTag("hexField").performTextInput("7B5CFF")
        rule.onNodeWithText("APPLY").performClick()
        rule.runOnIdle { assertEquals(0xFF7B5CFF, current.accent) }
        rule.onNodeWithTag("hexField").performTextClearance()
        rule.onNodeWithTag("hexField").performTextInput("12")
        rule.onNodeWithText("APPLY").performClick()
        rule.onNodeWithText("Invalid // use #RRGGBB").assertExists()
        rule.runOnIdle { assertEquals(0xFF7B5CFF, current.accent) }
    }

    @Test fun lowContrastAccentShowsWarning() {
        host(Settings()) { s, update -> SystemConfig(s, apps, update, {}) }
        open("PALETTE")
        rule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("hexField"))
        rule.onNodeWithTag("hexField").performTextClearance()
        rule.onNodeWithTag("hexField").performTextInput("101010")
        rule.onNodeWithText("APPLY").performClick()
        rule.onNodeWithText("Low contrast on this theme // hard to read").assertExists()
    }

    @Test fun dockTabReordersAndRemoves() {
        host(Settings(favs = apps.map { it.key })) { s, update -> QuickConfig(QuickTab.DOCK, s, apps, {}, update, {}, {}) }
        rule.onNodeWithContentDescription("Pick PHONE").performScrollTo().performClick()
        rule.onNodeWithContentDescription("Move PHONE left").performScrollTo().performClick()
        rule.runOnIdle { assertEquals(listOf("Camera", "Phone", "Chrome").map { app(it).key }, current.dockKeys) }
        rule.onNodeWithContentDescription("Pick CAMERA").performScrollTo().performClick()
        rule.onNodeWithContentDescription("Remove CAMERA").performScrollTo().performClick()
        rule.runOnIdle {
            assertEquals(listOf("Phone", "Chrome").map { app(it).key }, current.dockKeys)
            assertEquals(apps.map { it.key }, current.favs) // still a favorite
        }
    }

    @Test fun settingsDockListsFavoritesAndSearchesToAdd() {
        host(Settings(favs = listOf(app("Camera").key))) { s, update -> SystemConfig(s, apps, update, {}) }
        open("DOCK")
        rule.onNodeWithContentDescription("Pick CAMERA").assertExists()
        rule.onNodeWithContentDescription("Add to slot 2").performScrollTo().performClick()
        rule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("dockSearch"))
        rule.onNodeWithContentDescription("Add CHROME").assertDoesNotExist()
        rule.onNodeWithTag("dockSearch").performTextInput("chr")
        rule.onNode(hasScrollAction()).performScrollToNode(hasContentDescription("Add CHROME")) // the keyboard covers the lower half
        rule.onNodeWithContentDescription("Add CHROME").performClick()
        rule.runOnIdle { assertEquals(listOf("Camera", "Chrome").map { app(it).key }, current.dockKeys) }
    }

    @Test fun settingsDockChangesAnAppInItsSlot() {
        host(Settings(dock = listOf("Camera", "Phone").map { app(it).key })) { s, update -> SystemConfig(s, apps, update, {}) }
        open("DOCK")
        rule.onNodeWithContentDescription("Pick CAMERA").performClick()
        rule.onNodeWithContentDescription("Change CAMERA").performClick()
        rule.onNodeWithText("SLOT 1 · IN PLACE OF CAMERA").assertExists()
        rule.onNodeWithTag("dockSearch").performTextInput("chr")
        rule.onNode(hasScrollAction()).performScrollToNode(hasContentDescription("Add CHROME"))
        rule.onNodeWithContentDescription("Add CHROME").performClick()
        rule.runOnIdle { assertEquals(listOf("Chrome", "Phone").map { app(it).key }, current.dockKeys) }
    }

    @Test fun homePartsHideFromTheLittleHome() {
        host(Settings(headerStyle = HeaderStyle.FULL, briefing = false)) { s, update -> SystemConfig(s, apps, update, {}) }
        open("HOME")
        rule.onNodeWithTag("zone_HEADER").performClick()
        rule.runOnIdle { assertEquals(HeaderStyle.OFF, current.headerStyle) }
        rule.onNodeWithText("HEADER · OFF").assertExists()
        rule.onNodeWithText("MINIMAL").performScrollTo().performClick()
        rule.runOnIdle { assertEquals(HeaderStyle.MINIMAL, current.headerStyle) }
        rule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("tile_BRIEFING"))
        rule.onNodeWithTag("tile_BRIEFING").performClick()
        rule.runOnIdle { assertEquals(true, current.briefing) }
    }

    @Test fun themePhonesPickTheTheme() {
        host(Settings()) { s, update -> SystemConfig(s, apps, update, {}) }
        open("DISPLAY")
        rule.onNodeWithTag("theme_LIGHT").performClick()
        rule.runOnIdle { assertEquals(dev.tachyon.sentinel.data.Theme.LIGHT, current.theme) }
        rule.onNodeWithText("AUTO FOLLOWS").assertDoesNotExist()
    }

    @Test fun signalsPagePicksAStyleAndStarsSomeone() {
        host(Settings()) { s, update -> SystemConfig(s, apps, update, {}) }
        open("SIGNALS")
        rule.onNodeWithTag("panel_TIMELINE").performClick()
        rule.runOnIdle { assertEquals(dev.tachyon.sentinel.data.PanelStyle.TIMELINE, current.panelStyle) }
        rule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("vipField"))
        rule.onNodeWithTag("vipField").performTextInput("ana")
        rule.onNodeWithTag("addVip").performClick()
        rule.runOnIdle { assertEquals(setOf("ANA"), current.vips) }
    }

    @Test fun resetAllNeedsAHold() {
        host(Settings(face = Face.TAPE, unitId = "X-1")) { s, update -> SystemConfig(s, apps, update, {}) }
        open("IDENTITY")
        rule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("resetAll"))
        rule.onNodeWithTag("resetAll").performClick() // a quick tap does nothing
        rule.runOnIdle { assertEquals(Face.TAPE, current.face) }
        rule.onNodeWithTag("resetAll").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnLongClick)
        rule.runOnIdle { assertEquals(Settings(), current) }
    }

    @Test fun aBackupIsDeletedOnlyWithAHold() {
        val file = android.net.Uri.parse("content://backups/Sentinel-02-20-12-2026.zip")
        var deleted: android.net.Uri? = null
        host(Settings()) { s, update ->
            SystemConfig(s, apps, update, {}, backup = dev.tachyon.sentinel.ui.settings.BackupUi("SENTINEL", listOf("Sentinel-02-20-12-2026.zip" to file), delete = { deleted = it }))
        }
        open("BACKUP")
        rule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("backup_0"))
        rule.onNodeWithTag("backup_0").performClick()
        rule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("delete_0"))
        rule.onNodeWithTag("delete_0").performClick() // a quick tap does nothing
        rule.runOnIdle { assertEquals(null, deleted) }
        rule.onNodeWithTag("delete_0").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnLongClick)
        rule.runOnIdle { assertEquals(file, deleted) }
    }

    @Test fun sheetIgnoresTapsInside() {
        var closed = false
        host(Settings()) { s, update -> QuickConfig(QuickTab.SLOTS, s, apps, {}, update, {}, { closed = true }) }
        rule.onNodeWithText("READOUTS UNDER THE CLOCK").performClick()
        rule.runOnIdle { assertEquals(false, closed) }
    }

    @Test fun settingsSurviveRecreate() = runBlocking {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        SettingsStore(ctx).update { it.copy(face = Face.ROLL) }
        assertEquals(Face.ROLL, SettingsStore(ctx).settings.first().face)
        SettingsStore(ctx).update { Settings() }
    }

    @Test fun goingBackClosesASheet() {
        var open by mutableStateOf(true)
        lateinit var back: OnBackPressedDispatcher
        rule.setContent {
            back = LocalOnBackPressedDispatcherOwner.current!!.onBackPressedDispatcher
            HudTheme(Settings(), 12, null) { if (open) Sheet({ open = false }) { HudText("DECEMBER 2026") } }
        }
        rule.runOnUiThread { back.onBackPressed() }
        rule.runOnIdle { assertFalse(open) }
    }

    @Test fun pullingASheetDownClosesIt() {
        var open by mutableStateOf(true)
        rule.setContent { HudTheme(Settings(), 12, null) { if (open) Sheet({ open = false }) { Box(Modifier.fillMaxWidth().height(320.dp)) } } }
        // pulled most of its height: well past the quarter that closes it
        rule.onNodeWithTag("sheet").performTouchInput { swipeDown(startY = top + 5f, endY = bottom - 5f, durationMillis = 300) }
        rule.waitForIdle()
        rule.runOnIdle { assertFalse(open) }
    }

    @Test fun iconsSectionSwitchesTheStyle() {
        host(Settings()) { s, update -> SystemConfig(s, apps, update, {}) }
        open("ICONS")
        rule.onNodeWithTag("iconSample").assertExists()
        rule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("icons_FILL"))
        rule.onNodeWithTag("icons_FILL").performClick()
        rule.runOnIdle { assertEquals(UiIcons.FILL, current.uiIcons) }
    }

    @Test fun cornersAndLineSitAtTheFootOfTheLittleHome() {
        host(Settings(uiIcons = UiIcons.STROKE)) { s, update -> SystemConfig(s, apps, update, {}) }
        open("ICONS")
        rule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("line_BOLD"))
        rule.onNodeWithTag("line_BOLD").performClick()
        rule.onNodeWithTag("corner_SHARP").performClick()
        rule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("iconColor_COLOR"))
        rule.onNodeWithTag("iconColor_COLOR").performClick()
        rule.runOnIdle { assertEquals(2.5f, current.iconWeight); assertTrue(current.iconSharp); assertEquals(IconStyle.COLOR, current.iconStyle) }
    }

    @Test fun sideSwipesLiveInGesturesAndNeverShowTheSamePage() {
        host(Settings()) { s, update -> SystemConfig(s, apps, update, {}) }
        open("GESTURES")
        rule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("gesture2"))
        rule.onNodeWithTag("gesture2").performClick()
        rule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("gesture2_MONTH"))
        rule.onNodeWithTag("gesture2_MONTH").performClick()
        rule.runOnIdle { assertEquals(Action.MONTH, current.swipeRight); assertEquals(Action.NONE, current.swipeLeft) }
    }

    @Test fun homeOffersASearchButtonBesideOrJoined() {
        host(Settings()) { s, update -> SystemConfig(s, apps, update, {}) }
        open("HOME")
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("JOINED"))
        rule.onNodeWithText("JOINED").performClick()
        rule.runOnIdle { assertEquals(HomeSearch.JOINED, current.homeSearch) }
    }

    @Test fun theLanguageTabRepaintsTheHudAndEnglishBringsItBack() {
        host(Settings()) { s, update -> SystemConfig(s, apps, update, {}) }
        open("LANGUAGE")
        rule.onNodeWithTag("lang_PORTUGUESE").performClick()
        rule.runOnIdle { assertEquals(dev.tachyon.sentinel.data.Language.PORTUGUESE, current.language) }
        rule.onNodeWithText("SEGUE O CELULAR", substring = true).assertExists()
        rule.onNodeWithTag("lang_ENGLISH").performClick()
        rule.onNodeWithText("FOLLOWS THE PHONE", substring = true).assertExists()
    }

    @Test fun theWelcomeTourCanBeReplayed() {
        var closed = false
        host(Settings()) { s, update -> SystemConfig(s, apps, update, { closed = true }) }
        open("IDENTITY")
        rule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("replayTour"))
        rule.onNodeWithTag("replayTour").performClick()
        rule.runOnIdle { assertEquals(false, current.toured); assertTrue(closed) }
    }

    @Test fun whatsNewCanBeReplayed() {
        var closed = false
        host(Settings()) { s, update -> SystemConfig(s, apps, update, { closed = true }) }
        open("IDENTITY")
        rule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("replayNews"))
        rule.onNodeWithTag("replayNews").performClick()
        rule.runOnIdle { assertTrue(dev.tachyon.sentinel.ui.launch.NewsTour.open.value); assertTrue(closed) }
        dev.tachyon.sentinel.ui.launch.NewsTour.open.value = false
    }

    @Test fun aStarredPaletteSitsInFavoritesAndInQuickConfig() {
        host(Settings()) { s, update -> SystemConfig(s, apps, update, {}) }
        open("PALETTE")
        rule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("star_NORD"))
        rule.onNodeWithTag("star_NORD").performClick()
        rule.runOnIdle { assertEquals(listOf("NORD"), current.favPalettes) }
        rule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("palFilter_1"))
        rule.onNodeWithTag("palFilter_1").performClick()
        rule.onNodeWithTag("palette_NORD").assertExists()
        rule.onNodeWithTag("palette_DRACULA").assertDoesNotExist()
    }

    @Test fun quickConfigWearsAFavoriteInOneTap() {
        host(Settings(favPalettes = listOf("NORD"))) { s, update -> QuickConfig(QuickTab.VIEW, s, apps, {}, update, {}, {}) }
        rule.onNodeWithTag("quickFav_NORD").performClick()
        rule.runOnIdle { assertEquals("NORD", current.palette) }
    }

    @Test fun displayLetsTheOldLookComeBack() {
        host(Settings()) { s, update -> SystemConfig(s, apps, update, {}) }
        open("DISPLAY")
        rule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("look_CLASSIC"))
        rule.onNodeWithTag("look_CLASSIC").performClick()
        rule.runOnIdle { assertEquals(AppLook.CLASSIC, current.look) }
    }

    @Test fun quickSlotsShowEveryReadoutAndFillThePickedSlot() {
        host(Settings()) { s, update -> QuickConfig(QuickTab.SLOTS, s, apps, {}, update, {}, {}) }
        rule.onNodeWithTag("qSlot_1").performClick()
        rule.onNodeWithTag("qRead_STEPS").performScrollTo().performClick()
        rule.runOnIdle { assertEquals(Readout.STEPS, current.slots[1]) }
    }

    @Test fun quickDateIsTiles() {
        host(Settings()) { s, update -> QuickConfig(QuickTab.CHRONO, s, apps, {}, update, {}, {}) }
        rule.onNodeWithTag("qDate_ISO").performScrollTo().performClick()
        rule.runOnIdle { assertEquals(DateFmt.ISO, current.date) }
    }

    @Test fun theStartUpCanBeReplayed() {
        var closed = false
        val before = dev.tachyon.sentinel.ui.launch.Boot.replays.intValue
        host(Settings()) { s, update -> SystemConfig(s, apps, update, { closed = true }) }
        open("IDENTITY")
        rule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("replayBoot"))
        rule.onNodeWithTag("replayBoot").performClick()
        rule.runOnIdle { assertEquals(before + 1, dev.tachyon.sentinel.ui.launch.Boot.replays.intValue); assertTrue(closed) }
    }

    // NEW sits on the latest palettes only
    @Test fun palettesWearWhereTheyCameFrom() {
        host(Settings()) { s, update -> SystemConfig(s, apps, update, {}) }
        open("PALETTE")
        rule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("palette_NEBULA"))
        rule.onNode(hasTestTag("palette_NEBULA") and hasText("NEW")).assertDoesNotExist()
        rule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("palette_POIMANDRES"))
        rule.onNode(hasTestTag("palette_POIMANDRES") and hasText("NEW")).assertExists()
        rule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("palette_NORD"))
        rule.onNode(hasTestTag("palette_NORD") and hasText("NEW")).assertDoesNotExist()
    }

    @Test fun searchPauseFindsIndexAndAutoLaunchPauseToggleUpdates() {
        host(Settings(autoLaunch = true)) { s, update -> SystemConfig(s, apps, update, {}) }
        rule.onNodeWithTag("settingsSearch").performTextInput("pause")
        rule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("section_INDEX"))
        rule.onNodeWithTag("section_INDEX").performClick()
        rule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("autoLaunchPause"))
        rule.onNodeWithTag("autoLaunchPause").assertExists().performClick()
        rule.runOnIdle { assertFalse(current.autoLaunchPause) }
    }

    @Test fun hiddenAppsHideFromTheLittleIndexAndComeBackFromTheirTile() {
        host(Settings(hidden = listOf(apps[0].key))) { s, update -> SystemConfig(s, apps, update, {}) }
        open("HIDDEN UNITS")
        rule.onNode(hasScrollAction()).performScrollToNode(hasContentDescription("Hide CHROME"))
        rule.onNodeWithContentDescription("Hide CHROME").performClick()
        rule.runOnIdle { assertTrue(apps[1].key in current.hidden) }
        rule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("unhide_CAMERA"))
        rule.onNodeWithTag("unhide_CAMERA").performClick()
        rule.runOnIdle { assertFalse(apps[0].key in current.hidden) }
    }

    @Test fun accessCountsWhatsOnAndGrantsWhatsOff() {
        var asked = false
        host(Settings()) { s, update -> SystemConfig(s, apps, update, {}, access = Access(calendar = true), grants = Grants(location = { asked = true })) }
        open("ACCESS")
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("OF 12 ON"))
        rule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("grant_LOCATION"))
        rule.onNodeWithTag("grant_LOCATION").performClick()
        rule.runOnIdle { assertTrue(asked) }
        rule.onNodeWithTag("grant_CALENDAR").assertDoesNotExist()
    }
}
