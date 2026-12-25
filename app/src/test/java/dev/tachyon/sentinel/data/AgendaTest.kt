package dev.tachyon.sentinel.data

import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AgendaTest {
    private val zone = ZoneId.of("UTC")
    private val today = LocalDate.of(2026, 12, 25)
    private fun at(date: LocalDate, hour: Int) = date.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()
    private fun event(date: LocalDate, hour: Int, title: String) = CalEvent(date, at(date, hour), title, "CAL", 0xFF3366FF.toInt())
    private val tomorrow = today.plusDays(1)

    @Test fun groupsFromTodayOnAndLeavesOutPastAndFarDays() {
        val events = listOf(
            event(today.minusDays(1), 9, "Yesterday"),
            event(tomorrow, 15, "Dentist"),
            event(tomorrow, 9, "Stand-up"),
            event(today, 8, "Breakfast"),
            event(today.plusDays(20), 12, "Too far"),
        )
        val days = agendaDays(events, today, zone)
        assertEquals(listOf(today, tomorrow), days.map { it.date })
        assertEquals(listOf("Breakfast"), days[0].plans.map { it.title })
        assertEquals(listOf("Stand-up", "Dentist"), days[1].plans.map { it.title })
    }

    @Test fun todayIsFirstAndEmptyStaysEmpty() {
        val days = agendaDays(listOf(event(today.plusDays(3), 10, "Later")), today, zone)
        assertEquals(listOf(today.plusDays(3)), days.map { it.date })
        assertTrue(days[0].plans.single().title == "Later")
        assertEquals(emptyList(), agendaDays(emptyList(), today, zone))
        assertEquals(emptyList(), agendaDays(listOf(event(today.minusDays(2), 10, "Old")), today, zone))
    }
}
