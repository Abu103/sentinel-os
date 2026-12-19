package dev.tachyon.sentinel.data

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BriefingTest {
    private val day = LocalDate.of(2026, 12, 12)
    private fun sig(app: String, count: Int = 1) = Signal("$app$count", "pkg.$app", 0, "", "", 0, false, false, app = app, count = count)

    @Test fun dueOnceADayFromFive() {
        assertTrue(briefingDue(null, day, 5)); assertTrue(!briefingDue(null, day, 4))
        assertTrue(!briefingDue("2026-12-12", day, 9)); assertTrue(briefingDue("2026-12-11", day, 9))
    }

    @Test fun theDayLineRunsFromSixToMidnight() {
        assertEquals(0f, dayPos(6f)); assertEquals(.5f, dayPos(15f)); assertEquals(1f, dayPos(24f))
        assertEquals(0f, dayPos(2f)); assertEquals(1f, dayPos(25f))
    }

    @Test fun untilReadsInHoursAndMinutes() {
        val now = 1_000_000_000L
        assertEquals("IN 3H 18M", untilText(now + 198 * 60_000L, now))
        assertEquals("IN 12 MIN", untilText(now + 12 * 60_000L, now))
        assertEquals("NOW", untilText(now - 5_000, now))
    }

    @Test fun rainLooksAheadFromNow() {
        val hours = List(24) { if (it in 16..19) 80 else 10 }
        assertEquals(16, rainAhead(hours, 7).size); assertEquals(3, rainAhead(hours, 21).size)
        assertEquals(16, rainFrom(hours, 7)); assertEquals(17, rainFrom(hours, 17)); assertNull(rainFrom(hours, 20))
    }

    @Test fun signalsShowTheTopTwoAppsThenTheRest() {
        val s = listOf(sig("CHAT", 3), sig("MAIL"), sig("GITHUB", 2), sig("NEWS"))
        assertEquals(listOf("CHAT" to 3, "GITHUB" to 2, "+" to 2), signalApps(s))
        assertEquals(listOf("CHAT" to 3), signalApps(listOf(sig("CHAT", 3))))
    }

    @Test fun fuelSaysTimeLeftOrTimeToFull() {
        assertEquals("14H LEFT", fuelText(845, false)); assertEquals("40M LEFT", fuelText(40, false))
        assertEquals("FULL IN 1H", fuelText(70, true)); assertEquals("CHARGING", fuelText(null, true)); assertEquals("--", fuelText(null, false))
    }
}
