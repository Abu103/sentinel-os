package dev.tachyon.sentinel.data

import java.time.LocalDate

/** The morning briefing shows once a day, from 05:00, until it is put away. */
fun briefingDue(lastShown: String?, today: LocalDate, hour: Int) = hour >= 5 && lastShown != today.toString()

/** A plan today: when it starts and ends as hours from midnight, its start in epoch ms and its title. */
data class DayPlan(val from: Float, val to: Float, val at: Long, val title: String)

/** Where [hour] sits on the briefing's day line, which runs from 06 to 24. */
fun dayPos(hour: Float) = ((hour - 6f) / 18f).coerceIn(0f, 1f)

/** How long until [begin]: "IN 3H 18M", "IN 12 MIN" or "NOW". */
fun untilText(begin: Long, now: Long): String {
    val m = ((begin - now) / 60_000).coerceAtLeast(0)
    return when { m < 1 -> "NOW"; m < 60 -> "IN $m MIN"; else -> "IN ${m / 60}H ${(m % 60).toString().padStart(2, '0')}M" }
}

/** The day line's words: the next plan, where it sits in the day and how long until it, or that the day is clear. */
fun dayLineText(plans: List<DayPlan>?, now: Long, clock: (Long) -> String): String {
    if (plans == null) return "CALENDAR ACCESS IS OFF"
    val next = plans.indexOfFirst { it.at >= now }
    if (next < 0) return "TODAY · NOTHING ELSE PLANNED"
    val p = plans[next]; val title = p.title.trim().uppercase().take(24)
    return listOf("NEXT", "${next + 1} OF ${plans.size} TODAY", listOf(clock(p.at), title).filter { it.isNotEmpty() }.joinToString(" "), untilText(p.at, now)).joinToString(" · ")
}

/** The chance of rain hour by hour from [hour], at most the next 16 hours. */
fun rainAhead(hourRain: List<Int>, hour: Int) = hourRain.drop(hour).take(16)

/** The first hour from [hour] on with a chance of rain of 50% or more; null when the day stays dry. */
fun rainFrom(hourRain: List<Int>, hour: Int) = hourRain.withIndex().firstOrNull { it.index >= hour && it.value >= 50 }?.index

/** Waiting signals by app, most first: the top two by name, then the rest together as "+". */
fun signalApps(signals: List<Signal>): List<Pair<String, Int>> {
    val by = signals.groupBy { it.app.ifBlank { it.pkg } }.map { (app, s) -> app to s.sumOf { it.count } }.sortedByDescending { it.second }
    return by.take(2) + listOfNotNull(by.drop(2).takeIf { it.isNotEmpty() }?.let { rest -> "+" to rest.sumOf { it.second } })
}

/** Under the FUEL gauge: "14H LEFT", "40M LEFT", "FULL IN 1H" on the charger. */
fun fuelText(minutes: Long?, charging: Boolean): String {
    val t = minutes?.let { if (it >= 60) "${it / 60}H" else "${it}M" }
    return when { t == null -> if (charging) "CHARGING" else "--"; charging -> "FULL IN $t"; else -> "$t LEFT" }
}
