package dev.tachyon.sentinel.data

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt

private const val MOON_DAYS = 29.530588853
/** A new moon to count from: 6 January 2000, 18:14 UTC. */
private const val NEW_MOON = 947_182_440_000L

/** The moon at a moment: its [age] in days since new, how much is [lit] in %, and its [name]. */
data class Moon(val age: Double, val lit: Int, val name: String) {
    val toFull get() = (MOON_DAYS / 2 - age + MOON_DAYS) % MOON_DAYS
    val toNew get() = MOON_DAYS - age
}

fun moonAt(ms: Long): Moon {
    val age = ((ms - NEW_MOON) / 86_400_000.0 % MOON_DAYS + MOON_DAYS) % MOON_DAYS
    val names = listOf("NEW MOON", "WAXING CRESCENT", "FIRST QUARTER", "WAXING GIBBOUS", "FULL MOON", "WANING GIBBOUS", "LAST QUARTER", "WANING CRESCENT")
    return Moon(age, ((1 - cos(2 * PI * age / MOON_DAYS)) * 50).roundToInt(), names[(age / MOON_DAYS * 8 + .5).toInt() % 8])
}

/** How much of the day has passed at [now], in %, for a day running [start] to [end]. */
fun dayPassed(now: Long, start: Long, end: Long) = ((now - start) * 100 / (end - start)).toInt().coerceIn(0, 100)

/**
 * Milliseconds the screen was on in each of the day's 24 hours, from its [events] (time, turned on) since [start].
 * A first event that turns it off means it was already on at midnight.
 */
fun screenHours(events: List<Pair<Long, Boolean>>, start: Long, now: Long): List<Long> {
    val hours = LongArray(24)
    fun add(from: Long, to: Long) {
        for (h in 0 until 24) hours[h] += (minOf(to, start + (h + 1) * 3_600_000L) - maxOf(from, start + h * 3_600_000L)).coerceAtLeast(0)
    }
    var on = if (events.firstOrNull()?.second == false) start else null
    for ((at, lit) in events) {
        if (lit) { if (on == null) on = at } else { on?.let { add(it, at) }; on = null }
    }
    on?.let { add(it, now) }
    return hours.toList()
}
