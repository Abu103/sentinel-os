package dev.tachyon.sentinel.data

import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DayReadoutsTest {
    private val h = 3_600_000L

    // new moon 20 Dec 2025 01:43 UTC, full moon 3 Jan 2026 10:03 UTC
    @Test fun theMoonKeepsItsDates() {
        val new = moonAt(Instant.parse("2025-12-20T01:43:00Z").toEpochMilli()); val full = moonAt(Instant.parse("2026-01-03T10:03:00Z").toEpochMilli())
        assertEquals("NEW MOON", new.name); assertTrue(new.lit <= 2)
        assertEquals("FULL MOON", full.name); assertTrue(full.lit >= 98)
        assertTrue(new.toFull in 13.0..16.0 && full.toNew in 13.0..16.0)
    }

    @Test fun theDayRunsFromNothingToAll() {
        assertEquals(0, dayPassed(0, 0, 24 * h)); assertEquals(75, dayPassed(18 * h, 0, 24 * h)); assertEquals(100, dayPassed(24 * h, 0, 24 * h))
    }

    @Test fun screenTimeSplitsByTheHour() {
        val hours = screenHours(listOf(h / 2 to true, 3 * h / 2 to false, 5 * h to true), 0, 5 * h + 600_000)
        assertEquals(h / 2, hours[0]); assertEquals(h / 2, hours[1]); assertEquals(600_000L, hours[5]); assertEquals(h + 600_000, hours.sum())
        // already on at midnight: the first thing seen is it turning off
        assertEquals(600_000L, screenHours(listOf(600_000L to false), 0, h).sum())
        assertEquals(0L, screenHours(emptyList(), 0, h).sum())
    }
}
