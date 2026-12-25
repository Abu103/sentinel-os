package dev.tachyon.sentinel.data

import android.media.AudioDeviceInfo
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

/** A new GitHub issue with a crash log already in it; the log is cut so the link stays short enough to open. */
fun crashIssueUrl(log: String): String {
    val body = "**Crash log**\n\n```\n${log.take(5000)}\n```\n\n**What were you doing when it crashed?**\n"
    return "https://github.com/Tachyon-os/sentinel-os/issues/new?title=" + java.net.URLEncoder.encode("Crash: " + log.lines().drop(2).firstOrNull { it.isNotBlank() }.orEmpty().trim().take(80), "UTF-8").replace("+", "%20") +
        "&body=" + java.net.URLEncoder.encode(body, "UTF-8").replace("+", "%20")
}

/** The word for a kind of sound gear, from Android's type for it; anything rarer stays DEVICE. */
fun gearWord(type: Int): String = when (type) {
    AudioDeviceInfo.TYPE_BUILTIN_EARPIECE -> "EARPIECE"
    AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "SPEAKER"
    AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_USB_HEADSET -> "HEADPHONES"
    AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "BLUETOOTH"
    AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_USB_ACCESSORY -> "USB"
    AudioDeviceInfo.TYPE_HDMI, AudioDeviceInfo.TYPE_HDMI_ARC, AudioDeviceInfo.TYPE_HDMI_EARC -> "HDMI"
    AudioDeviceInfo.TYPE_FM, AudioDeviceInfo.TYPE_FM_TUNER -> "RADIO"
    AudioDeviceInfo.TYPE_LINE_ANALOG, AudioDeviceInfo.TYPE_LINE_DIGITAL -> "LINE"
    else -> "DEVICE"
}

/** The word for the first piece of real gear among [types]; telephony is not gear, and "--" when nothing else is there. */
fun gearOf(types: List<Int>): String = types.firstOrNull { it != AudioDeviceInfo.TYPE_TELEPHONY }?.let(::gearWord) ?: "--"

/** How long the phone has been up: "3D 4H", "5H 20M" or "42M". */
fun uptimeText(ms: Long): String {
    val m = (ms / 60_000).coerceAtLeast(0); val h = m / 60; val d = h / 24
    return when { d > 0 -> "${d}D ${h % 24}H"; h > 0 -> "${h}H ${(m % 60).toString().padStart(2, '0')}M"; else -> "${m}M" }
}

/** The month as whole weeks from Monday: the days before the 1st and after the last come from the months around it. */
fun monthDates(month: java.time.YearMonth): List<LocalDate> {
    val from = month.atDay(1).let { it.minusDays(it.dayOfWeek.value - 1L) }
    val to = month.atEndOfMonth().let { it.plusDays(7L - it.dayOfWeek.value) }
    return generateSequence(from) { it.plusDays(1) }.takeWhile { !it.isAfter(to) }.toList()
}

/** One plan from the phone's calendars, on the day it starts. */
/** A plan from the phone's calendars; [end] and [place] are filled when the calendar has them. */
data class CalEvent(val date: LocalDate, val begin: Long, val title: String, val cal: String, val color: Int, val allDay: Boolean = false, val end: Long = begin, val place: String = "")

/** Where the NOW line sits among a day's [plans]: before the first one that hasn't started by [now]; all-day plans stay above it. */
fun nowIndex(plans: List<CalEvent>, now: Long): Int = plans.indexOfFirst { !it.allDay && it.begin > now }.let { if (it < 0) plans.size else it }

/** A plan's time on its card: "ALL DAY", "10:30" or "10:30 – 12:00", with [clock] formatting each time. */
fun planTime(e: CalEvent, clock: (Long) -> String): String = when {
    e.allDay -> "ALL DAY"; e.end <= e.begin -> clock(e.begin); else -> "${clock(e.begin)} – ${clock(e.end)}"
}

/** The calendars among [events] with their colors and how many plans each has in [month], busiest first. */
fun calendarsIn(events: List<CalEvent>, month: java.time.YearMonth): List<Triple<String, Int, Int>> =
    events.filter { java.time.YearMonth.from(it.date) == month }.groupBy { it.cal }
        .map { (name, list) -> Triple(name, list.first().color, list.size) }.sortedByDescending { it.third }

/** What a sideways swipe of [dx] dp on the INDEX does: past 64 dp left shows favorites, right shows all; null when it changes nothing. */
fun swipeFav(dx: Float, fav: Boolean): Boolean? = when {
    dx <= -64f && !fav -> true
    dx >= 64f && fav -> false
    else -> null
}
