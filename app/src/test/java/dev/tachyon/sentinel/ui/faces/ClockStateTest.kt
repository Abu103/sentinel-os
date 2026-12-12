package dev.tachyon.sentinel.ui.faces

import dev.tachyon.sentinel.data.DateFmt
import dev.tachyon.sentinel.data.Settings
import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ClockStateTest {
    private val wed = LocalDateTime.of(2026, 12, 9, 15, 49, 7)

    @Test fun formats24hAnd12h() {
        val midnight = clockState(LocalDateTime.of(2026, 12, 9, 0, 5), Settings(h24 = false))
        assertEquals(listOf("12", "05", "AM"), listOf(midnight.hh, midnight.mm, midnight.ampm))
        val pm = clockState(wed, Settings(h24 = false))
        assertEquals(listOf("03", "49", "PM"), listOf(pm.hh, pm.mm, pm.ampm))
        val h24 = clockState(wed, Settings())
        assertEquals(listOf("15", "49", "07", ""), listOf(h24.hh, h24.mm, h24.ss, h24.ampm))
    }

    @Test fun dateFormats() {
        assertEquals("WED 09.12.2026", clockState(wed, Settings()).date)
        assertEquals("2026-12-09", clockState(wed, Settings(date = DateFmt.ISO)).date)
        assertNull(clockState(wed, Settings(date = DateFmt.OFF)).date)
        assertEquals("09.12", clockState(wed, Settings(date = DateFmt.OFF)).dateShort)
    }

    @Test fun anglesAtThreeOClock() {
        val s = clockState(LocalDateTime.of(2026, 12, 9, 15, 0, 0), Settings())
        assertEquals(90f, s.hourDeg, 0.001f)
        assertEquals(0f, s.minDeg, 0.001f)
        assertEquals(0f, s.secDeg, 0.001f)
    }

    @Test fun dayFractionAtNoon() = assertEquals(0.5f, clockState(LocalDateTime.of(2026, 12, 9, 12, 0), Settings()).dayFraction, 0.0001f)

    @Test fun spelledOutParts() {
        val c = clockState(LocalDateTime.of(2026, 12, 11, 23, 56, 41), Settings(h24 = false))
        assertEquals(listOf(23, 56, 41, 11), listOf(c.hour24, c.minute, c.second, c.dayOfMonth))
        assertEquals("FRIDAY" to "DEC", c.dayName to c.month)
    }
}
