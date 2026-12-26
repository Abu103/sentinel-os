package dev.tachyon.sentinel.data

/** Groups events from [start] on by their day, keeping each day's events in order. */
fun <T> byDay(events: List<Pair<Long, T>>, start: Long, day: Long = 86_400_000L): Map<Long, List<T>> =
    events.filter { it.first >= start }.groupBy({ e -> start + ((e.first - start) / day) * day }, { it.second })
