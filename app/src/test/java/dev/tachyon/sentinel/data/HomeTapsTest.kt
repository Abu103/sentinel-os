package dev.tachyon.sentinel.data

import kotlin.test.Test
import kotlin.test.assertEquals

class HomeTapsTest {
    @Test fun sideSwipesOpenTheWeatherPageAndTheMonth() {
        assertEquals(Action.WEATHER, Settings().swipeRight); assertEquals(Action.MONTH, Settings().swipeLeft)
        assertEquals(true, Settings(swipeRight = Action.NONE).weatherPageUsed)
        assertEquals(false, Settings(swipeRight = Action.NONE, wxTap = TapTo.APP).weatherPageUsed)
        assertEquals(false, Settings(swipeRight = Action.NONE, wxTap = TapTo.PREVIEW).weatherPageUsed)
    }

    @Test fun theOldWeatherPageSwitchBecomesTheSwipeRight() {
        assertEquals(Action.NONE, decodeSettings("""{"weatherPage":false}""").swipeRight)
        assertEquals(Action.WEATHER, decodeSettings("""{"weatherPage":true}""").swipeRight)
        assertEquals(Action.WEATHER, decodeSettings("{}").swipeRight)
    }

    @Test fun theLowerThirdOfASquareFaceIsTheDate() {
        assertEquals(false, tapsDate(100f, 300f, round = false))
        assertEquals(true, tapsDate(250f, 300f, round = false))
        assertEquals(false, tapsDate(250f, 300f, round = true))
    }

    @Test fun swappingTradesTwoDockAppsAndLeavesTheRest() {
        val s = Settings(dock = listOf("a", "b", "c"))
        assertEquals(listOf("c", "b", "a"), s.swapDock("a", "c").dock)
        assertEquals(s, s.swapDock("a", "x"))
        assertEquals(s, s.swapDock("b", "b"))
        assertEquals(listOf("y", "x"), Settings(dock = null, favs = listOf("x", "y")).swapDock("x", "y").dock)
    }

    @Test fun newSettingsKeepTodaysHome() {
        val s = Settings()
        assertEquals(TapTo.SENTINEL, s.clockTap); assertEquals(TapTo.SENTINEL, s.wxTap); assertEquals(TapTo.APP, s.dateTap)
        assertEquals(false, s.layoutLock); assertEquals(IconShape.SQUIRCLE, s.iconShape)
        assertEquals(HomeSearch.BESIDE, s.homeSearch)
    }
}
