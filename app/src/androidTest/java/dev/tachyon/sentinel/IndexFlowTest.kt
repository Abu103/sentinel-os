package dev.tachyon.sentinel

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeLeft
import org.junit.Assert.assertTrue
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.foundation.layout.Column
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.AUTO_LAUNCH_DELAY_MS
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.Sort
import dev.tachyon.sentinel.data.dockApps
import dev.tachyon.sentinel.ui.home.Dock
import dev.tachyon.sentinel.ui.index.IndexScreen
import dev.tachyon.sentinel.ui.sheets.UnitMenu
import dev.tachyon.sentinel.ui.theme.HudTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class IndexFlowTest {
    @get:Rule val rule = createComposeRule()

    private fun app(name: String) = AppEntry("pkg.${name.lowercase()}/.Main#0", "pkg.${name.lowercase()}", name, 0)
    private val apps = listOf(app("Calculator"), app("Calendar"), app("Gmail"), app("Maps"))
    private var launched: String? = null

    private fun host(initial: Settings, uses: Map<String, Int> = emptyMap(), lasts: Map<String, Long> = emptyMap()) = rule.setContent {
        var s by remember { mutableStateOf(initial) }
        var menu by remember { mutableStateOf<String?>(null) }
        HudTheme(s, 12, null) {
            Column {
                Dock(dockApps(apps, s), s, emptyMap(), { null }, {}, {})
                IndexScreen(apps, s, uses, { null }, onLaunch = { launched = it }, onHold = { menu = it }, onUpdate = { s = it(s) }, onClose = {}, lasts = lasts)
            }
            menu?.let { key -> UnitMenu(apps.first { it.key == key }, s, onUpdate = { s = it(s) }, onInfo = {}, onUninstall = {}, onClose = { menu = null }) }
        }
    }

    // The composable delays on real time, so the test waits past it before saying nothing opened.
    private fun waitPastAutoLaunch() = Thread.sleep(AUTO_LAUNCH_DELAY_MS + 200)

    @Test fun searchThenEnterLaunchesFirstMatch() {
        host(Settings())
        rule.onNodeWithTag("query").performTextInput("cal")
        rule.onNodeWithTag("query").performImeAction()
        assertEquals("pkg.calculator/.Main#0", launched)
    }

    @Test fun holdOpensMenuAndRenameShowsEverywhere() {
        host(Settings())
        rule.onNodeWithText("GMAIL").performTouchInput { longClick() }
        rule.onNodeWithText("RENAME").performClick()
        rule.onNodeWithTag("labelField").performTextClearance()
        rule.onNodeWithTag("labelField").performTextInput("work mail")
        rule.onNodeWithText("SAVE").performClick()
        rule.onNodeWithTag("menuClose").performClick()
        rule.onNodeWithText("WORK MAIL").assertExists()
        rule.onAllNodesWithText("GMAIL").assertCountEquals(0)
    }

    @Test fun hideRemovesFromIndexAndDock() {
        host(Settings(favs = listOf(app("Maps").key)))
        rule.onAllNodesWithText("MAPS").assertCountEquals(2)
        rule.onAllNodesWithText("MAPS")[1].performTouchInput { longClick() }
        rule.onNodeWithText("HIDE").performClick()
        rule.onAllNodesWithText("MAPS").assertCountEquals(0)
    }

    @Test fun emptyDockShowsNothing() {
        host(Settings())
        rule.onNodeWithText("NO FAVORITES // HOLD AN APP TO ADD").assertDoesNotExist()
    }

    @Test fun holdingAUnitClosesTheKeyboard() {
        host(Settings())
        rule.onNodeWithTag("query").performTextInput("g")
        rule.onNodeWithTag("query").assertIsFocused()
        rule.onNodeWithText("GMAIL").performTouchInput { longClick() }
        rule.onNodeWithTag("query").assertIsNotFocused()
    }

    @Test fun sortTabOpensAndClosesOnPick() {
        host(Settings())
        rule.onNodeWithText("CUSTOM").assertDoesNotExist()
        rule.onNodeWithTag("sortTab").performClick()
        rule.onNodeWithText("Z–A").performClick()
        rule.onNodeWithText("CUSTOM").assertDoesNotExist()
        rule.onAllNodesWithTag("rowLabel", useUnmergedTree = true)[0].assertTextEquals("MAPS")
    }

    @Test fun customSortArrowsReorder() {
        host(Settings(sort = Sort.CUSTOM))
        rule.onAllNodesWithTag("rowLabel", useUnmergedTree = true)[0].assertTextEquals("CALCULATOR")
        rule.onNodeWithContentDescription("Move CALCULATOR down").performClick()
        rule.onAllNodesWithTag("rowLabel", useUnmergedTree = true)[0].assertTextEquals("CALENDAR")
        rule.onAllNodesWithTag("rowLabel", useUnmergedTree = true)[1].assertTextEquals("CALCULATOR")
    }

    @Test fun searchCanSitAtTheBottomAndFavoritesSwitch() {
        host(Settings(searchBottom = true, favs = listOf(app("Maps").key)))
        val search = rule.onNodeWithTag("query").getUnclippedBoundsInRoot()
        val first = rule.onAllNodesWithTag("rowLabel", useUnmergedTree = true)[0].getUnclippedBoundsInRoot()
        assertTrue(search.top > first.top)
        rule.onNodeWithTag("showFavs").performClick()
        rule.onNodeWithTag("indexCount").assertTextEquals("1 OF ${apps.size}")
    }

    @Test fun swipingTheListShowsFavorites() {
        host(Settings(favs = listOf(app("Maps").key)))
        rule.onNodeWithTag("indexList").performTouchInput { swipeLeft() }
        rule.onNodeWithTag("indexCount").assertTextEquals("1 OF ${apps.size}")
        rule.onNodeWithTag("indexList").performTouchInput { swipeRight() }
        rule.onNodeWithTag("indexCount").assertTextEquals("${apps.size} OF ${apps.size}")
    }

    @Test fun autoLaunchOpensAUniqueMatchAfterThePause() {
        host(Settings(autoLaunch = true))
        rule.onNodeWithTag("query").performTextInput("gm")
        rule.waitUntil(2_000) { launched == "pkg.gmail/.Main#0" }
        assertEquals("pkg.gmail/.Main#0", launched)
    }

    @Test fun autoLaunchOpensForASubstringAnywhere() {
        host(Settings(autoLaunch = true))
        rule.onNodeWithTag("query").performTextInput("il")
        rule.waitUntil(2_000) { launched == "pkg.gmail/.Main#0" }
        assertEquals("pkg.gmail/.Main#0", launched)
    }

    @Test fun autoLaunchWithoutPauseOpensImmediately() {
        host(Settings(autoLaunch = true, autoLaunchPause = false))
        rule.onNodeWithTag("query").performTextInput("gm")
        rule.waitUntil(2_000) { launched == "pkg.gmail/.Main#0" }
        assertEquals("pkg.gmail/.Main#0", launched)
    }

    @Test fun autoLaunchNeverOpensAnAmbiguousQuery() {
        host(Settings(autoLaunch = true))
        rule.onNodeWithTag("query").performTextInput("cal")
        waitPastAutoLaunch()
        rule.waitForIdle()
        assertEquals(null, launched)
    }

    @Test fun autoLaunchNeverOpensWhenTheSettingIsOff() {
        host(Settings(autoLaunch = false))
        rule.onNodeWithTag("query").performTextInput("gm")
        waitPastAutoLaunch()
        rule.waitForIdle()
        assertEquals(null, launched)
    }

    @Test fun recentRowShowsLastLaunchedAndTappingOpens() {
        host(Settings(recentApps = listOf(apps[2].key, apps[3].key)))
        rule.onNodeWithTag("recentRow").assertExists()
        rule.onNodeWithTag("recent_${apps[2].key}").performClick()
        assertEquals("pkg.gmail/.Main#0", launched)
    }

    @Test fun recentRowHidesWhileSearching() {
        host(Settings(recentApps = listOf(apps[2].key, apps[3].key)))
        rule.onNodeWithTag("recentRow").assertExists()
        rule.onNodeWithTag("query").performTextInput("g")
        rule.onNodeWithTag("recentRow").assertDoesNotExist()
    }

    @Test fun indexAsSheetRendersAsDrawerAndCloses() {
        var closed = 0
        val s = Settings(indexAsSheet = true)
        rule.setContent {
            HudTheme(s, 12, null) {
                IndexScreen(apps, s, emptyMap(), { null }, onLaunch = {}, onHold = {}, onUpdate = {}, onClose = { closed++ })
            }
        }
        rule.onNodeWithTag("indexSheet").assertExists()
        rule.onNodeWithTag("sheetHandle").assertExists()
        assertTrue(rule.onNodeWithTag("indexSheet").getUnclippedBoundsInRoot().top.value > 0f)
        rule.onNodeWithContentDescription("Close the INDEX").performClick()
        rule.runOnIdle { assertEquals(1, closed) }
    }

    @Test fun indexAsSheetClosesFromItsScrim() {
        var closed = 0
        rule.setContent {
            var open by remember { mutableStateOf(true) }
            val s = Settings(indexAsSheet = true)
            HudTheme(s, 12, null) {
                if (open) IndexScreen(apps, s, emptyMap(), { null }, onLaunch = {}, onHold = {}, onUpdate = {}, onClose = { closed++; open = false })
            }
        }
        rule.onNodeWithTag("indexSheetScrim").performTouchInput { click(androidx.compose.ui.geometry.Offset(centerX, height * .1f)) }
        rule.waitForIdle()
        rule.runOnIdle { assertEquals(1, closed) }
        rule.onNodeWithTag("indexSheet").assertDoesNotExist()
    }

    @Test fun indexAsSheetClosesByPullingTheHandleDown() {
        var closed = 0
        rule.setContent {
            var open by remember { mutableStateOf(true) }
            val s = Settings(indexAsSheet = true)
            HudTheme(s, 12, null) {
                if (open) IndexScreen(apps, s, emptyMap(), { null }, onLaunch = {}, onHold = {}, onUpdate = {}, onClose = { closed++; open = false })
            }
        }
        rule.onNodeWithTag("sheetHandle").performTouchInput { swipeDown(startY = centerY, endY = centerY + 220f, durationMillis = 220) }
        rule.waitForIdle()
        rule.runOnIdle { assertEquals(1, closed) }
        rule.onNodeWithTag("indexSheet").assertDoesNotExist()
    }

    @Test fun indexAsSheetClosesWithBack() {
        var closed = 0
        var back: OnBackPressedDispatcher? = null
        rule.setContent {
            var open by remember { mutableStateOf(true) }
            val s = Settings(indexAsSheet = true)
            back = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
            HudTheme(s, 12, null) {
                if (open) IndexScreen(apps, s, emptyMap(), { null }, onLaunch = {}, onHold = {}, onUpdate = {}, onClose = { closed++; open = false })
            }
        }
        rule.runOnIdle { assertTrue(back != null) }
        rule.runOnUiThread { back?.onBackPressed() }
        rule.waitForIdle()
        rule.runOnIdle { assertEquals(1, closed) }
        rule.onNodeWithTag("indexSheet").assertDoesNotExist()
    }

    @Test fun workProfileShowsWorkChipAndFiltersTheList() {
        val personal = app("Calculator")
        val work = AppEntry("pkg.workmail/.Main#10", "pkg.workmail", "Work Mail", 10)
        val list = listOf(personal, work)
        rule.setContent { HudTheme(Settings(), 12, null) { IndexScreen(list, Settings(), emptyMap(), { null }, onLaunch = {}, onHold = {}, onUpdate = {}, onClose = {}) } }
        rule.onNodeWithTag("tab_WORK").assertExists()
        rule.onAllNodesWithText("WORK MAIL").assertCountEquals(0)
        rule.onNodeWithTag("tab_WORK").performClick()
        rule.onAllNodesWithText("CALCULATOR").assertCountEquals(0)
        rule.onNodeWithText("WORK MAIL").assertExists()
        rule.onNodeWithTag("tab_PERSONAL").performClick()
        rule.onAllNodesWithText("CALCULATOR").assertCountEquals(1)
    }

    @Test fun timedFocusKeepsTheIndexListed() {
        val s = Settings(focusApps = listOf(apps[3].key), focusUntil = Long.MAX_VALUE)
        rule.setContent { HudTheme(s, 12, null) { IndexScreen(apps, s, emptyMap(), { null }, onLaunch = {}, onHold = {}, onUpdate = {}, onClose = {}) } }
        rule.onNodeWithText("MAPS").assertExists()
        rule.onNodeWithText("GMAIL").assertExists()
    }

    @Test fun smartSortOrdersByLastLaunchFromTheSortTab() {
        host(Settings(), uses = mapOf(apps[0].key to 5, apps[1].key to 1), lasts = mapOf(apps[3].key to 100L, apps[0].key to 50L, apps[1].key to 50L))
        rule.onNodeWithTag("sortTab").performClick()
        rule.onNodeWithText("SMART").performClick()
        rule.onAllNodesWithTag("rowLabel", useUnmergedTree = true)[0].assertTextEquals("MAPS")
        rule.onAllNodesWithTag("rowLabel", useUnmergedTree = true)[1].assertTextEquals("CALCULATOR")
        rule.onAllNodesWithTag("rowLabel", useUnmergedTree = true)[2].assertTextEquals("CALENDAR")
        rule.onAllNodesWithTag("rowLabel", useUnmergedTree = true)[3].assertTextEquals("GMAIL")
    }
}
