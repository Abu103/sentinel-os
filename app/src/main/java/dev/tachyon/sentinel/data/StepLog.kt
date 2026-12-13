package dev.tachyon.sentinel.data

/**
 * Today's steps from Android's step counter, which only counts up since the phone started. [base] is the counter at the
 * start of the day (or when Sentinel first saw it today), [last] the latest reading and [hours] the steps in each hour.
 */
data class StepLog(val day: String = "", val base: Long = 0, val last: Long = 0, val hours: List<Int> = List(24) { 0 }) {
    val today get() = (last - base).coerceAtLeast(0).toInt()

    fun encode() = "$day|$base|$last|${hours.joinToString(",")}"

    companion object {
        fun decode(text: String?) = runCatching {
            val (d, b, l, h) = text!!.split("|"); StepLog(d, b.toLong(), l.toLong(), h.split(",").map { it.toInt() })
        }.getOrDefault(StepLog())
    }
}

/** [log] after the counter reads [counter] on [day] at [hour]; a new day starts over, and a restart (counter going back) keeps today's count. */
fun StepLog.read(counter: Long, day: String, hour: Int): StepLog = when {
    this.day != day -> StepLog(day, counter, counter)
    counter < last -> copy(base = counter - today, last = counter)
    else -> copy(last = counter, hours = hours.toMutableList().also { it[hour] += (counter - last).toInt() })
}
