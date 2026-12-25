package dev.tachyon.sentinel.data

import kotlin.test.Test
import kotlin.test.assertEquals

class DayLineTest {
    private val now = 1_000_000_000L
    private val clock: (Long) -> String = { "18:00" }
    private fun plan(at: Long, title: String = "Dentist") = DayPlan(18f, 19f, at, title)

    @Test fun theNextPlanShowsItsPlaceTimeTitleAndWait() {
        val plans = listOf(plan(now - 60_000, "Stand-up"), plan(now + 90 * 60_000), plan(now + 200 * 60_000, "Gym"))
        assertEquals("NEXT · 2 OF 3 TODAY · 18:00 DENTIST · IN 1H 30M", dayLineText(plans, now, clock))
    }

    @Test fun aPlanStartingNowReadsNow() {
        assertEquals("NEXT · 1 OF 1 TODAY · 18:00 DENTIST · NOW", dayLineText(listOf(plan(now)), now, clock))
    }

    @Test fun aFinishedDaySaysNothingElsePlanned() {
        assertEquals("TODAY · NOTHING ELSE PLANNED", dayLineText(listOf(plan(now - 60_000)), now, clock))
        assertEquals("TODAY · NOTHING ELSE PLANNED", dayLineText(emptyList(), now, clock))
    }

    @Test fun noCalendarAccessSaysSo() = assertEquals("CALENDAR ACCESS IS OFF", dayLineText(null, now, clock))

    @Test fun aBlankTitleLeavesTheTime() {
        val s = dayLineText(listOf(plan(now + 90 * 60_000, "  ")), now, clock)
        assertEquals("NEXT · 1 OF 1 TODAY · 18:00 · IN 1H 30M", s)
    }
}
