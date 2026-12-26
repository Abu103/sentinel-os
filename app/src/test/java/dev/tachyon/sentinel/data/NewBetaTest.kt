package dev.tachyon.sentinel.data

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NewBetaTest {
    private val day = 86_400_000L

    @Test fun autoBackupsKeepTheNewestFiveOfTheirOwn() {
        val names = (1..8).map { autoBackupName(it, LocalDate.of(2026, 12, it)) } + backupName(9, LocalDate.of(2026, 12, 20)) + "notes.txt"
        assertEquals(listOf(autoBackupName(3, LocalDate.of(2026, 12, 3)), autoBackupName(2, LocalDate.of(2026, 12, 2)), autoBackupName(1, LocalDate.of(2026, 12, 1))), autoBackupsToDelete(names))
        assertTrue(isAutoBackup("Sentinel-04-25-12-2026-auto.zip"))
        assertFalse(isAutoBackup("Sentinel-04-25-12-2026.zip"))
        // the auto name still reads back as a backup, number and day
        assertEquals(4 to LocalDate.of(2026, 12, 25), backupStamp(autoBackupName(4, LocalDate.of(2026, 12, 25))))
    }

    @Test fun anAutoBackupIsDueOnItsDay() {
        assertFalse(autoBackupDue(AutoBackup.OFF, 0, 100 * day))
        assertTrue(autoBackupDue(AutoBackup.DAILY, 0, day))
        assertFalse(autoBackupDue(AutoBackup.WEEKLY, 0, 3 * day))
        assertTrue(autoBackupDue(AutoBackup.WEEKLY, 0, 7 * day))
    }

    @Test fun checkupFlagsWhatNeedsALook() {
        val today = LocalDate.of(2026, 12, 25); val gb = 1024L * 1024 * 1024
        val fine = checkup("GOOD", 120, 60 * gb, 128 * gb, 31f, "16", LocalDate.of(2026, 11, 5), today)
        assertEquals("ALL GOOD", checkupSummary(fine))
        val worn = checkup("WORN OUT", 900, 3 * gb, 128 * gb, 44f, "13", LocalDate.of(2025, 3, 1), today)
        assertTrue(worn.all { it.state == CheckState.WATCH })
        assertEquals("4 THINGS TO LOOK AT", checkupSummary(worn))
        assertEquals(listOf("BATTERY", "STORAGE", "TEMPERATURE", "SYSTEM"), fine.map { it.code })
    }

    @Test fun theDevicesReadoutShowsTheLowestBattery() {
        assertEquals("--", gearText(null))
        assertEquals("NONE", gearText(emptyList()))
        assertEquals("40%", gearText(listOf(Gear("BUDS", 80), Gear("WATCH", 40))))
        assertEquals("2 ON", gearText(listOf(Gear("CAR", null), Gear("SPEAKER", null))))
    }
}
