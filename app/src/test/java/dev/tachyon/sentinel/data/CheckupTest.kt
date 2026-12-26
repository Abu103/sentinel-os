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
        assertTrue(fine.all { card -> card.tip.none { it.isLowerCase() } })
        assertEquals("ALL GOOD", checkupSummary(fine))
        val worn = checkup("WORN OUT", 900, 3 * gb, 128 * gb, 44f, "13", LocalDate.of(2025, 3, 1), today)
        assertTrue(worn.all { it.state == CheckState.WATCH })
        assertTrue(worn.all { card -> card.tip.none { it.isLowerCase() } })
        assertEquals("4 THINGS TO LOOK AT", checkupSummary(worn))
    }

    @Test fun checkupReportsUnavailableInsteadOfAllGood() {
        val reading = CheckupState()
        assertEquals("CHECKING…", reading.headline)
        assertEquals("", reading.subtitle)
        val failed = CheckupState(unavailable = true)
        assertEquals("CHECKUP UNAVAILABLE", failed.headline)
        assertEquals("COULD NOT READ THE PHONE · TRY AGAIN", failed.subtitle)
        val empty = CheckupState(cards = emptyList())
        assertEquals("CHECKUP UNAVAILABLE", empty.headline)
        assertEquals("COULD NOT READ THE PHONE · TRY AGAIN", empty.subtitle)
        val fine = checkup("GOOD", 120, 60L * 1024 * 1024 * 1024, 128L * 1024 * 1024 * 1024, 31f, "16", LocalDate.of(2026, 11, 5), LocalDate.of(2026, 12, 20))
        val ready = CheckupState(cards = fine)
        assertEquals("ALL GOOD", ready.headline)
        assertEquals("4 OF 4 LOOK FINE · TAP A CARD FOR ITS TIP", ready.subtitle)
    }
}
