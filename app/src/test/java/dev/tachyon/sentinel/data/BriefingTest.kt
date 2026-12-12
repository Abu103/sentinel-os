package dev.tachyon.sentinel.data

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BriefingTest {
    private val day = LocalDate.of(2026, 12, 12)

    @Test fun dueOnceADayFromFive() {
        assertTrue(briefingDue(null, day, 5)); assertTrue(!briefingDue(null, day, 4))
        assertTrue(!briefingDue("2026-12-12", day, 9)); assertTrue(briefingDue("2026-12-11", day, 9))
    }

    @Test fun rowsSayWhatTheDayHolds() {
        val rows = briefingRows(Weather(18, "CLOUDY", 8, 26, 20, 92), "14:30 · TEAM SYNC · IN 3 H", 12, 3)
        assertEquals(listOf("ATMOS" to "18° CLOUDY · H26 L20 · RAIN 92%", "NEXT" to "14:30 · TEAM SYNC · IN 3 H", "FUEL" to "12% · BINGO", "SIGNALS" to "03 WAITING"), rows)
        assertEquals(listOf("NEXT" to "NOTHING PLANNED TODAY", "SIGNALS" to "ALL CLEAR"), briefingRows(null, null, null, 0))
    }
}
