package dev.tachyon.sentinel.data

/** What SIGNAL's hourly card can show, one value per hour of today: minutes on screen, steps, battery %, signals in, unlocks, degrees. */
enum class HourChart(val title: String) { SCREEN("SCREEN TIME"), STEPS("STEPS"), POWER("POWER"), SIGNALS("SIGNALS"), UNLOCKS("UNLOCKS"), TEMP("TEMPERATURE") }

/** One hour of the chart, as the card's corner shows it when a bar is tapped. Negative is an hour with nothing seen. */
fun HourChart.hourText(v: Int): String = if (v < 0) "--" else when (this) {
    HourChart.SCREEN -> "$v MIN"
    HourChart.STEPS -> "%,d".format(v)
    HourChart.POWER -> "$v%"
    HourChart.SIGNALS, HourChart.UNLOCKS -> "$v"
    HourChart.TEMP -> "$v°"
}

/** The whole day in a few words: totals for what adds up, the last level for POWER, the high and low for TEMP. */
fun HourChart.dayText(v: List<Int>): String {
    val seen = v.filter { it >= 0 }
    if (seen.isEmpty()) return "--"
    return when (this) {
        HourChart.SCREEN -> spanText(seen.sum().toLong())
        HourChart.STEPS -> "%,d".format(seen.sum())
        HourChart.POWER -> "${seen.last()}%"
        HourChart.SIGNALS, HourChart.UNLOCKS -> "${seen.sum()}"
        HourChart.TEMP -> "H${seen.max()} L${seen.min()}"
    }
}

/** How many of [times] (epoch ms) fall in each hour of the day that starts at [dayStart]. */
fun perHour(times: List<Long>, dayStart: Long): List<Int> = IntArray(24).also { n ->
    times.filter { it >= dayStart }.forEach { t -> ((t - dayStart) / 3_600_000L).toInt().takeIf { it in 0..23 }?.let { n[it]++ } }
}.toList()

/** One value per hour of [day], -1 where nothing was seen yet; a new day starts empty. Kept as text: the day, then the 24 values. */
data class HourLog(val day: String = "", val hours: List<Int> = List(24) { -1 }) {
    fun put(day: String, hour: Int, v: Int): HourLog = (if (day == this.day) this else HourLog(day)).let { it.copy(hours = it.hours.toMutableList().also { h -> h[hour] = v }) }
    fun today(day: String): List<Int> = if (day == this.day) hours else List(24) { -1 }
    fun encode() = "$day|${hours.joinToString(",")}"

    companion object {
        fun decode(text: String?): HourLog = runCatching {
            val (d, h) = text!!.split('|')
            HourLog(d, h.split(',').map(String::toInt)).takeIf { it.hours.size == 24 }
        }.getOrNull() ?: HourLog()
    }
}
