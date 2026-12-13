package dev.tachyon.sentinel.data

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale

/** Battery drain in % per hour from (time ms, level %) samples while unplugged; null until there are 20 minutes and a 2% drop to go on. */
fun drainRate(samples: List<Pair<Long, Int>>): Float? {
    if (samples.size < 2) return null
    val (t0, l0) = samples.first(); val (t1, l1) = samples.last()
    val hours = (t1 - t0) / 3_600_000f; val drop = l0 - l1
    return if (hours >= 1 / 3f && drop >= 2) drop / hours else null
}

/** Minutes left at [level] % draining [rate] % per hour. */
fun minutesLeft(level: Int, rate: Float) = (level / rate * 60).toLong()

/** A span of minutes as "6H 05M" or "45M". */
fun spanText(minutes: Long) = if (minutes >= 60) "${minutes / 60}H ${(minutes % 60).toString().padStart(2, '0')}M" else "${minutes.coerceAtLeast(0)}M"

/** Days from [today] to [date]; negative once it has passed. */
fun daysUntil(date: LocalDate, today: LocalDate) = ChronoUnit.DAYS.between(today, date)

/** The COUNT readout's value for a date typed as yyyy-mm-dd: "243 DAYS", "1 DAY", "TODAY", "DONE", or "--" when it isn't a date. */
fun countText(date: String, today: LocalDate): String {
    val d = runCatching { LocalDate.parse(date.trim()) }.getOrNull() ?: return "--"
    return when (val n = daysUntil(d, today)) { 0L -> "TODAY"; 1L -> "1 DAY"; in 2..Long.MAX_VALUE -> "$n DAYS"; else -> "DONE" }
}

/** Where the sun is at [now]: the next of sunrise or sunset, and 0 to 1 across the daylight (null at night). Times in epoch ms. */
data class Sun(val label: String, val at: Long, val day: Float?)

fun sunState(now: Long, rise: Long, set: Long): Sun = when {
    now < rise -> Sun("RISE", rise, null)
    now < set -> Sun("SET", set, (now - rise).toFloat() / (set - rise))
    else -> Sun("RISE", rise + 86_400_000L, null) // tomorrow's is close enough to today's plus a day
}

/** Bytes as "6.4 GB", "850 MB" or "12 KB". */
fun dataText(bytes: Long): String = when {
    bytes >= 1_000_000_000L -> String.format(Locale.ROOT, "%.1f GB", bytes / 1e9)
    bytes >= 1_000_000L -> "${bytes / 1_000_000} MB"
    else -> "${bytes / 1000} KB"
}

/** The first 15-minute slot in the next three hours with a [min] % chance of rain or more, as (minutes from now, chance); null if it is already raining. */
fun rainSoon(slots: List<Pair<Long, Int>>, now: Long, raining: Boolean, min: Int = 60): Pair<Long, Int>? {
    if (raining) return null
    return slots.firstOrNull { (at, p) -> at > now && at - now <= 3 * 3_600_000L && p >= min }?.let { (at, p) -> (at - now) / 60_000 to p }
}

/** The weather words that mean it is raining now. */
fun isRaining(cond: String) = cond == "RAIN" || cond == "DRIZZLE" || cond == "STORM"

/** A new GitHub issue with the version and phone filled in, for beta testers. */
fun feedbackUrl(version: String, model: String, android: String): String {
    val body = "**Sentinel** $version\n**Phone** $model · Android $android\n\n**What happened**\n\n\n**What you expected**\n"
    return "https://github.com/Tachyon-os/sentinel-os/issues/new?body=" + java.net.URLEncoder.encode(body, "UTF-8").replace("+", "%20")
}

/** The month around [day] as weeks from Monday: day numbers, with nulls before the 1st and after the last day. */
fun monthGrid(day: LocalDate): List<Int?> {
    val first = day.withDayOfMonth(1); val lead = first.dayOfWeek.value - 1
    val days = (1..day.lengthOfMonth()).map<Int, Int?> { it }
    val cells = List<Int?>(lead) { null } + days
    return cells + List((7 - cells.size % 7) % 7) { null }
}
