package dev.tachyon.sentinel.data

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CheckupTest {
    @Test fun updateTipsSayOffAvailableOrUpToDate() {
        assertEquals("UPDATE CHECK IS OFF · TURN IT ON IN SYSTEM", updateTip("v1.4.0", enabled = false))
        assertEquals("UPDATE 1.4.0 IS OUT · SEE WHAT'S NEW IN SIGNALS", updateTip("v1.4.0", enabled = true))
        assertEquals("UP TO DATE", updateTip(null, enabled = true))
    }

    @Test fun checkupCardsFlagWhatNeedsALook() {
        val today = LocalDate.of(2026, 12, 20); val gb = 1024L * 1024 * 1024
        val fine = checkup("GOOD", 120, 60 * gb, 128 * gb, 31f, "16", LocalDate.of(2026, 11, 5), today)
        assertEquals(listOf("BATTERY", "STORAGE", "TEMPERATURE", "SYSTEM"), fine.map { it.code })
        assertTrue(fine.all { it.state == CheckState.GOOD })
        assertEquals("ALL GOOD", checkupSummary(fine))
        val worn = checkup("WORN OUT", 900, 3 * gb, 128 * gb, 44f, "13", LocalDate.of(2025, 3, 1), today)
        assertTrue(worn.all { it.state == CheckState.WATCH })
        assertEquals("4 THINGS TO LOOK AT", checkupSummary(worn))
    }
}
