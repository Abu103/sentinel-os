package dev.tachyon.sentinel.data

/** A readout opened up: the big value and what it means, a picture of it, then the rest as tiles. */
data class Detail(
    val title: String, val value: String, val unit: String = "", val lines: Pair<String, String> = "" to "",
    val caption: String = "", val pic: Pic? = null, val tiles: List<Pair<String, String>> = emptyList(),
)

/** The picture each readout gets. Values are already scaled to 0..1 where they are drawn as heights or positions. */
sealed interface Pic {
    /** PWR: the level as 20 cells, and the levels of the last hours as a line; while [charging] a sweep runs up to full. */
    data class Cells(val level: Int, val trace: List<Float>, val charging: Boolean = false) : Pic
    /** FUEL: a line from now to empty, with when that is. */
    data class Runway(val level: Int, val nowAt: String, val emptyAt: String) : Pic
    /** NET: the speed of the last minute. */
    data class Trace(val values: List<Float>) : Pic
    /** STOR: how full, as a ring. */
    data class Ring(val used: Float, val usedText: String, val freeText: String) : Pic
    /** DATA: each day of the month so far, today last, and how much of the limit is gone. */
    data class Days(val values: List<Float>, val days: Int, val ofLimit: Float?) : Pic
    /** SUN: how far through the day the sun is (null at night), sunrise and sunset. */
    data class Arc(val day: Float?, val rise: String, val set: String) : Pic
    /** COUNT: today to the date, with the months between as marks. */
    data class Countdown(val months: List<String>, val end: String) : Pic
    /** NEXT: today from 08 to 22 with its plans, the next one picked out, and now. */
    data class Agenda(val plans: List<Triple<Float, Float, String>>, val next: Int, val now: Float) : Pic
    /** WX: temperature through the day over the chance of rain each hour, and now. */
    data class Day(val temps: List<Float>, val rain: List<Float>, val now: Int) : Pic
    /** NOTIF: one bar per app. */
    data class Bars(val rows: List<Pair<String, Int>>) : Pic
    /** ALARM: the hours from now to the alarm, with the night shaded. */
    data class Until(val hours: Float, val nowText: String, val atText: String) : Pic
    /** STEPS: each hour of today, now, and how far to the goal. */
    data class Hours(val values: List<Float>, val now: Int, val goal: Float) : Pic
    /** HDG: a compass strip at this heading. */
    data class Compass(val deg: Float) : Pic
}

/** [values] scaled so the largest is 1; all zeros stay zero. */
fun scaled(values: List<Number>): List<Float> {
    val top = values.maxOfOrNull { it.toFloat() }?.takeIf { it > 0f } ?: return values.map { 0f }
    return values.map { it.toFloat() / top }
}

/** Hour of the day as a fraction, e.g. 14:30 is 14.5. */
fun hourOf(ms: Long): Float = java.time.Instant.ofEpochMilli(ms).atZone(java.time.ZoneId.systemDefault()).toLocalTime().let { it.hour + it.minute / 60f }

/** The months from [from] to [to] as three-letter marks, at most five, evenly picked. */
fun monthMarks(from: java.time.LocalDate, to: java.time.LocalDate): List<String> {
    val all = generateSequence(java.time.YearMonth.from(from)) { it.plusMonths(1) }.takeWhile { !it.isAfter(java.time.YearMonth.from(to)) }.map { it.month.name.take(3) }.toList()
    if (all.size <= 5) return all
    return (0 until 5).map { all[it * (all.size - 1) / 4] }
}
