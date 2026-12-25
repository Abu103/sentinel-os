package dev.tachyon.sentinel.ui.sheets

import dev.tachyon.sentinel.data.Settings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class SheetBlurTest {
    @Test fun blurSheetsStartsOff() {
        assertFalse(Settings().blurSheets)
    }

    @Test fun blurNeedsTheSettingMotionAndAnOpenSheet() {
        assertEquals(true, sheetBlurOn(true, true, 1))
        assertEquals(false, sheetBlurOn(false, true, 1))
        assertEquals(false, sheetBlurOn(true, false, 1))
        assertEquals(false, sheetBlurOn(true, true, 0))
    }

    @Test fun tallyCountsOpenSheets() {
        val tally = SheetTally()
        tally.enter(); tally.enter()
        assertEquals(2, tally.open)
        tally.leave()
        assertEquals(1, tally.open)
        tally.leave(); tally.leave()
        assertEquals(0, tally.open)
    }
}
