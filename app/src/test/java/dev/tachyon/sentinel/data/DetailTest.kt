package dev.tachyon.sentinel.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class DetailTest {
    @Test fun scaledKeepsZeros() {
        assertEquals(listOf(0f, .5f, 1f), scaled(listOf(0, 5, 10))); assertEquals(listOf(0f, 0f), scaled(listOf(0, 0)))
    }

    @Test fun monthMarksAreAtMostFive() {
        assertEquals(listOf("DEC", "JAN"), monthMarks(LocalDate.of(2026, 12, 13), LocalDate.of(2027, 1, 2)))
        val long = monthMarks(LocalDate.of(2026, 12, 13), LocalDate.of(2027, 8, 13))
        assertEquals(5, long.size); assertEquals("DEC", long.first()); assertEquals("AUG", long.last())
    }

    @Test fun stepsCountTodayByTheHour() {
        var log = StepLog().read(1000, "2026-12-13", 8)
        log = log.read(1300, "2026-12-13", 8).read(1500, "2026-12-13", 9)
        assertEquals(500, log.today); assertEquals(300, log.hours[8]); assertEquals(200, log.hours[9])
        // the phone restarted: the counter began again, today's count stays
        log = log.read(40, "2026-12-13", 10); assertEquals(500, log.today)
        assertEquals(540, log.read(80, "2026-12-13", 10).today)
        // a new day starts over
        assertEquals(0, log.read(90, "2026-12-14", 0).today)
        assertEquals(log, StepLog.decode(log.encode()))
    }

    @Test fun appListSurvivesARestart() {
        val list = listOf(AppEntry("pkg.a/.Main#0", "pkg.a", "Maps\tPro", 0, AppCategory.TOOLS), AppEntry("pkg.b/.Main#10", "pkg.b", "Brawl", 10, AppCategory.GAMES))
        assertEquals(list.map { it.copy(name = it.name.replace('\t', ' ')) }, decodeApps(encodeApps(list)))
        assertEquals(emptyList<AppEntry>(), decodeApps("broken line"))
    }
}
