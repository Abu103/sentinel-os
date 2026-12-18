package dev.tachyon.sentinel.ui.home

import dev.tachyon.sentinel.data.unitCount
import android.app.AlarmManager
import android.content.Context
import android.os.Environment
import android.os.StatFs
import dev.tachyon.sentinel.UiState
import dev.tachyon.sentinel.data.Detail
import dev.tachyon.sentinel.data.Pic
import dev.tachyon.sentinel.data.Readout
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.Sun
import dev.tachyon.sentinel.data.compassPoint
import dev.tachyon.sentinel.data.dataText
import dev.tachyon.sentinel.data.daysUntil
import dev.tachyon.sentinel.data.hourOf
import dev.tachyon.sentinel.data.monthMarks
import dev.tachyon.sentinel.data.scaled
import dev.tachyon.sentinel.data.spanText
import dev.tachyon.sentinel.data.speedText
import dev.tachyon.sentinel.system.BatteryState
import dev.tachyon.sentinel.system.Battery
import dev.tachyon.sentinel.system.Steps
import dev.tachyon.sentinel.system.clockOf
import dev.tachyon.sentinel.system.mobileData
import dev.tachyon.sentinel.system.monthEvents
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private const val STEP_GOAL = 10_000
private val weekdays = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN")
private fun inText(ms: Long) = "IN " + spanText(((ms - System.currentTimeMillis()) / 60_000).coerceAtLeast(0))

/** Everything a readout's sheet shows; reads the phone, so call it off the main thread. */
fun detailFor(r: Readout, ctx: Context, s: Settings, b: BatteryState?, ui: UiState, net: Pair<String, String>?, speeds: List<Float>, today: LocalDate, sun: Sun?, heading: Float?): Detail {
    val now = System.currentTimeMillis()
    return when (r) {
        Readout.PWR -> b?.let {
            Detail("PWR", "${it.level}%", lines = (if (it.charging) "CHARGING" else "ON BATTERY") to (it.minutes?.let { m -> if (it.charging) "FULL ~${spanText(m)}" else "~${spanText(m)} LEFT" } ?: ""),
                caption = if (it.charging) "CHARGING" else "LAST 3 HOURS", pic = Pic.Cells(it.level, if (it.charging) emptyList() else (Battery.levels + it.level).map { l -> l / 100f }, it.charging),
                tiles = listOfNotNull(it.minutes?.let { m -> (if (it.charging) "FULL IN" else "TIME LEFT") to "~${spanText(m)}" }, it.tempC?.let { t -> "TEMPERATURE" to "%.1f°C".format(t) },
                    it.volts?.let { v -> "VOLTAGE" to "%.2f V".format(v) }, "HEALTH" to it.health))
        } ?: Detail("PWR", "--")
        Readout.FUEL -> b?.let {
            val end = it.minutes?.let { m -> clockOf(now + m * 60_000) } ?: "--"
            Detail("FUEL", it.minutes?.let(::spanText) ?: "--", lines = (if (it.charging) "UNTIL FULL" else "AT THIS RATE") to "${if (it.charging) "FULL" else "EMPTY"} ~$end",
                caption = if (it.charging) "NOW TO FULL" else "NOW TO EMPTY", pic = Pic.Runway(it.level, clockOf(now), "${if (it.charging) "FULL" else "EMPTY"} ~$end"),
                tiles = listOf("LEVEL" to "${it.level}%", (if (it.charging) "FULL AT" else "EMPTY AT") to "~$end", "STATE" to if (it.charging) "CHARGING" else "ON BATTERY", "HEALTH" to it.health))
        } ?: Detail("FUEL", "--")
        Readout.NET -> {
            val peak = speeds.maxOrNull() ?: 0f; val avg = if (speeds.isEmpty()) 0f else speeds.average().toFloat()
            Detail("NET", net?.second ?: "--", lines = (net?.first ?: "OFF") to "PEAK ${speedText(peak.toLong())}", caption = "LAST MINUTE", pic = Pic.Trace(scaled(speeds)),
                tiles = listOf("CONNECTION" to (net?.first ?: "--"), "SPEED NOW" to (net?.second ?: "--"), "PEAK" to speedText(peak.toLong()), "AVERAGE" to speedText(avg.toLong())))
        }
        Readout.STOR -> runCatching { StatFs(Environment.getDataDirectory().path) }.getOrNull()?.let { f ->
            val used = f.totalBytes - f.availableBytes; val pct = (used * 100 / f.totalBytes.coerceAtLeast(1)).toInt()
            Detail("STOR", dataText(f.availableBytes), "FREE", "OF ${dataText(f.totalBytes)}" to "$pct% USED", "STORAGE", Pic.Ring(pct / 100f, dataText(used), dataText(f.availableBytes)),
                listOf("USED" to dataText(used), "FREE" to dataText(f.availableBytes), "TOTAL" to dataText(f.totalBytes), "APPS" to "${unitCount(ui.apps, s)} UNITS"))
        } ?: Detail("STOR", "--")
        Readout.DATA -> if (!ui.access.usage) Detail("DATA", "--", lines = "NEEDS" to "USAGE ACCESS (18)") else {
            val zone = ZoneId.systemDefault()
            val days = (1..today.dayOfMonth).map { d -> today.withDayOfMonth(d).atStartOfDay(zone).toInstant().toEpochMilli().let { from -> mobileData(ctx, from, from + 86_400_000) ?: 0L } }
            val month = days.sum(); val limit = s.dataLimit.takeIf { it > 0 }?.let { it * 1_000_000_000L }
            Detail("DATA", dataText(month), "", "MOBILE · ${today.month.name}" to (limit?.let { "LIMIT ${s.dataLimit} GB" } ?: "NO LIMIT SET"), "EACH DAY THIS MONTH",
                Pic.Days(scaled(days), today.lengthOfMonth(), limit?.let { month.toFloat() / it }),
                listOfNotNull("TODAY" to dataText(days.last()), "THIS MONTH" to dataText(month), limit?.let { "LIMIT" to "${s.dataLimit} GB" }, limit?.let { "LEFT" to dataText((it - month).coerceAtLeast(0)) }))
        }
        Readout.SUN -> ui.atmos?.weather?.takeIf { it.sunrise > 0 }?.let { w ->
            Detail("SUN", sun?.let { clockOf(it.at) } ?: "--", lines = "NEXT · ${sun?.label ?: "--"}" to (sun?.let { inText(it.at).removePrefix("IN ") + " AWAY" } ?: ""), caption = "SUNRISE TO SUNSET",
                pic = Pic.Arc(sun?.day, clockOf(w.sunrise), clockOf(w.sunset)),
                tiles = listOf("SUNRISE" to clockOf(w.sunrise), "SUNSET" to clockOf(w.sunset), "DAYLIGHT" to spanText((w.sunset - w.sunrise) / 60_000), "NEXT" to (sun?.let { "${it.label} ${clockOf(it.at)}" } ?: "--")))
        } ?: Detail("SUN", "--", lines = "NEEDS" to "WEATHER ON (04)")
        Readout.COUNT -> {
            val name = s.countName.uppercase().ifBlank { "T-MINUS" }
            runCatching { LocalDate.parse(s.countDate) }.getOrNull()?.let { date ->
                val left = daysUntil(date, today).coerceAtLeast(0)
                Detail(name, "$left", if (left == 1L) "DAY" else "DAYS", "UNTIL ${date.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))}" to "${left / 7} WEEKS", "TODAY TO THE DATE",
                    Pic.Countdown(monthMarks(today, date), date.format(DateTimeFormatter.ofPattern("dd.MM"))),
                    listOf("NAME" to name, "DATE" to date.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")), "WEEKS" to "${left / 7}", "WEEKDAY" to weekdays[date.dayOfWeek.value - 1]))
            } ?: Detail(name, "--", lines = "SET A DATE" to "IN READOUTS (07)")
        }
        Readout.NEXT -> {
            val plans = monthEvents(ctx, java.time.YearMonth.from(today)).orEmpty().filter { it.date == today && !it.allDay }
            val upcoming = plans.indexOfFirst { it.begin >= now }.takeIf { it >= 0 }
            val next = upcoming?.let { plans[it] }
            Detail("NEXT", next?.let { clockOf(it.begin) } ?: "--", lines = (next?.title?.uppercase() ?: "NOTHING LEFT TODAY") to (next?.let { inText(it.begin) } ?: ""), caption = "TODAY",
                pic = Pic.Agenda(plans.map { Triple(hourOf(it.begin), hourOf(it.begin) + 1, it.title.uppercase()) }, upcoming ?: -1, hourOf(now)),
                tiles = listOfNotNull(next?.let { "EVENT" to it.title.uppercase() }, next?.let { "AT" to clockOf(it.begin) }, upcoming?.let { plans.getOrNull(it + 1) }?.let { "AFTER IT" to "${it.title.uppercase()} ${clockOf(it.begin)}" }, "TODAY" to "${plans.size} PLANS"))
        }
        Readout.WX -> ui.atmos?.let { a ->
            val w = a.weather; val lo = w.hourTemps.minOrNull() ?: w.lo; val hi = w.hourTemps.maxOrNull() ?: w.hi
            Detail("WX", "${w.temp}°", lines = w.cond to "H${w.hi} · L${w.lo}", caption = "TODAY · TEMPERATURE AND RAIN",
                pic = w.hourTemps.takeIf { it.size == 24 }?.let { Pic.Day(it.map { t -> (t - lo).toFloat() / (hi - lo).coerceAtLeast(1) }, w.hourRain.map { it / 100f }, java.time.LocalTime.now().hour) },
                tiles = listOf("PLACE" to a.place, "RAIN" to "${w.rain}%", "WIND" to "${w.wind} ${if (s.wxUnit == dev.tachyon.sentinel.data.WxUnit.F) "MPH" else "KM/H"}", "HIGH · LOW" to "${w.hi}° · ${w.lo}°"))
        } ?: Detail("WX", "--", lines = "NEEDS" to "WEATHER ON (04)")
        Readout.NOTIF -> {
            val by = ui.signals.groupBy { it.app.ifBlank { it.pkg } }.map { (app, list) -> app.uppercase() to list.sumOf { it.count } }.sortedByDescending { it.second }
            val total = by.sumOf { it.second }
            Detail("NOTIF", "$total".padStart(2, '0'), lines = "SIGNALS" to "FROM ${by.size} APPS", caption = "BY APP", pic = by.takeIf { it.isNotEmpty() }?.let { Pic.Bars(it.take(5)) },
                tiles = listOf("SIGNALS" to "$total", "APPS" to "${by.size}", "NEWEST" to (ui.signals.maxOfOrNull { it.time }?.let(::clockOf) ?: "--"), "OLDEST" to (ui.signals.minOfOrNull { it.time }?.let(::clockOf) ?: "--")))
        }
        Readout.ALARM -> ctx.getSystemService(AlarmManager::class.java).nextAlarmClock?.let { al ->
            val at = java.time.Instant.ofEpochMilli(al.triggerTime).atZone(ZoneId.systemDefault()).toLocalDate()
            val day = when (at) { today -> "TODAY"; today.plusDays(1) -> "TOMORROW"; else -> weekdays[at.dayOfWeek.value - 1] }
            Detail("ALARM", clockOf(al.triggerTime), lines = day to inText(al.triggerTime), caption = "NOW TO THE ALARM",
                pic = ((al.triggerTime - now) / 3_600_000f).takeIf { it <= 24f }?.let { Pic.Until(it, clockOf(now), clockOf(al.triggerTime)) },
                tiles = listOf("RINGS" to "${weekdays[at.dayOfWeek.value - 1]} ${clockOf(al.triggerTime)}", "IN" to inText(al.triggerTime).removePrefix("IN "),
                    "APP" to (al.showIntent?.creatorPackage?.let { p -> runCatching { ctx.packageManager.getApplicationLabel(ctx.packageManager.getApplicationInfo(p, 0)).toString().uppercase() }.getOrNull() } ?: "--")))
        } ?: Detail("ALARM", "--", lines = "NO ALARM" to "SET ONE IN YOUR CLOCK APP")
        Readout.STEPS -> Steps.log.value?.takeIf { it.day == today.toString() }?.let { log ->
            val n = log.today
            Detail("STEPS", "%,d".format(n), lines = "${n * 100 / STEP_GOAL}% OF ${"%,d".format(STEP_GOAL)}" to "~%.1f KM".format(n * .00075f), caption = "EACH HOUR TODAY",
                pic = Pic.Hours(scaled(log.hours), java.time.LocalTime.now().hour, n / STEP_GOAL.toFloat()),
                tiles = listOf("GOAL" to "%,d".format(STEP_GOAL), "LEFT" to "%,d".format((STEP_GOAL - n).coerceAtLeast(0)), "DISTANCE" to "~%.1f KM".format(n * .00075f),
                    "BEST HOUR" to (log.hours.withIndex().maxByOrNull { it.value }?.takeIf { it.value > 0 }?.let { "%02d:00".format(it.index) } ?: "--")))
        } ?: Detail("STEPS", if (Steps.allowed(ctx)) "0" else "--", lines = if (Steps.allowed(ctx)) "COUNTING FROM NOW" to "" else "NEEDS" to "PHYSICAL ACTIVITY (18)")
        Readout.HDG -> heading?.let { d ->
            val deg = ((d % 360) + 360) % 360
            Detail("HDG", "%03d°".format(deg.toInt()), lines = compassPoint(deg) to "HOLD THE PHONE FLAT", caption = "COMPASS", pic = Pic.Compass(deg),
                tiles = listOf("HEADING" to "%03d°".format(deg.toInt()), "POINTS" to compassPoint(deg)))
        } ?: Detail("HDG", "--", lines = "NO COMPASS" to "ON THIS PHONE")
    }
}
