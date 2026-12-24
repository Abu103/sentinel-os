package dev.tachyon.sentinel.data

import kotlin.test.Test
import kotlin.test.assertEquals

class HomeTapsTest {
    @Test fun theMonthMovesToASwipeOnlyWhenTheClockOpensSomethingElse() {
        assertEquals(false, Settings().monthOnSwipe)
        assertEquals(true, Settings(clockTap = TapTo.APP).monthOnSwipe)
        assertEquals(true, Settings(clockTap = TapTo.NONE).monthOnSwipe)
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
    }
}
