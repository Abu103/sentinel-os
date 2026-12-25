package dev.tachyon.sentinel.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** One day on the agenda: its date and its plans in time order. */
data class AgendaDay(val date: LocalDate, val plans: List<CalEvent>)

/** Plans from [today] on, grouped by day with only days that have plans, oldest first, [days] days ahead at most. */
fun agendaDays(events: List<CalEvent>, today: LocalDate, zone: ZoneId = ZoneId.systemDefault(), days: Int = 14): List<AgendaDay> {
    val start = today.atStartOfDay(zone).toInstant().toEpochMilli()
    val kept = events.filter { !it.date.isBefore(today) && it.date.isBefore(today.plusDays(days.toLong())) }
        .map { it.date.atStartOfDay(zone).toInstant().toEpochMilli() to it }
    return byDay(kept, start).entries.sortedBy { it.key }.map { (at, plans) ->
        AgendaDay(Instant.ofEpochMilli(at).atZone(zone).toLocalDate(), plans.sortedBy { it.begin })
    }
}
