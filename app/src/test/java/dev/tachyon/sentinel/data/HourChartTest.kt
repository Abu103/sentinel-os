package dev.tachyon.sentinel.data

import kotlin.test.Test
import kotlin.test.assertEquals

class HourChartTest {
    @Test fun aDayReadsAsATotalALevelOrARange() {
        assertEquals("80%", HourChart.POWER.dayText(listOf(-1, 90, 80, -1)))
        assertEquals("H25 L20", HourChart.TEMP.dayText(listOf(20, 25, 22)))
        assertEquals("12", HourChart.UNLOCKS.dayText(listOf(5, 7)))
        assertEquals("--", HourChart.SIGNALS.dayText(List(24) { -1 }))
        assertEquals("--", HourChart.POWER.hourText(-1))
    }

    @Test fun timesCountByTheirHour() {
        val n = perHour(listOf(0L, 2 * 3_600_000L + 5, -1L, 25 * 3_600_000L), 0L)
        assertEquals(1, n[0]); assertEquals(1, n[2]); assertEquals(2, n.sum())
    }

    @Test fun theHourLogStartsOverEachDay() {
        val log = HourLog().put("d", 3, 50)
        assertEquals(50, HourLog.decode(log.encode()).hours[3])
        assertEquals(-1, log.put("e", 1, 2).hours[3])
        assertEquals(List(24) { -1 }, log.today("e"))
        assertEquals(HourLog(), HourLog.decode("junk"))
    }
}
