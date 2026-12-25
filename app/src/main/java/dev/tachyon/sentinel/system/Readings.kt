package dev.tachyon.sentinel.system

import dev.tachyon.sentinel.data.monthDates
import dev.tachyon.sentinel.data.CalEvent
import dev.tachyon.sentinel.data.DayPlan
import android.Manifest
import android.app.ActivityManager
import android.app.AlarmManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import android.provider.CalendarContract
import android.net.TrafficStats
import android.telephony.TelephonyCallback
import android.telephony.TelephonyDisplayInfo
import android.telephony.TelephonyManager
import dev.tachyon.sentinel.data.NextEvent
import dev.tachyon.sentinel.data.Readout
import dev.tachyon.sentinel.data.dataText
import dev.tachyon.sentinel.data.dayPassed
import dev.tachyon.sentinel.data.gearOf
import dev.tachyon.sentinel.data.moonAt
import dev.tachyon.sentinel.data.perHour
import dev.tachyon.sentinel.data.screenHours
import dev.tachyon.sentinel.data.spanText
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val hhmm = DateTimeFormatter.ofPattern("HH:mm")
private fun Long.clock() = Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).format(hhmm)

/** Short value for a readout slot; "--" when unknown or not available yet. */
fun readout(r: Readout, ctx: Context): String = runCatching {
    when (r) {
        Readout.PWR -> "${ctx.getSystemService(BatteryManager::class.java).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)}%"
        Readout.NET -> network(ctx)
        Readout.STOR -> StatFs(Environment.getDataDirectory().path).run { "${100 - availableBytes * 100 / totalBytes}%" }
        Readout.ALARM -> ctx.getSystemService(AlarmManager::class.java).nextAlarmClock?.triggerTime?.clock() ?: "--"
        Readout.NEXT -> nextEvent(ctx)
        Readout.DATA -> mobileData(ctx, monthStart())?.let(::dataText) ?: "--"
        Readout.STEPS -> Steps.log.value?.takeIf { it.day == java.time.LocalDate.now().toString() }?.today?.let { "%,d".format(it) } ?: if (Steps.allowed(ctx)) "0" else "--"
        Readout.TEMP -> Battery.state.value?.tempC?.let { "%.0f°".format(it) } ?: "--"
        Readout.RAM -> "${memory(ctx).run { 100 - availMem * 100 / totalMem }}%"
        Readout.DEV -> audioGear(ctx)
        Readout.SCREEN -> screenTime(ctx)?.let { spanText(it.sum() / 60_000) } ?: "--"
        Readout.DAY -> "${dayPassed(System.currentTimeMillis(), dayStart(), dayStart(1))}%"
        Readout.MOON -> "${moonAt(System.currentTimeMillis()).lit}%"
        Readout.NOTIF, Readout.WX, Readout.RAIN, Readout.UV, Readout.AIR, Readout.HDG, Readout.SUN, Readout.COUNT -> "--"
    }
}.getOrDefault("--")

fun memory(ctx: Context) = ActivityManager.MemoryInfo().also { ctx.getSystemService(ActivityManager::class.java).getMemoryInfo(it) }

/** The word for the gear sound plays through: the first output around the phone, "--" when none is attached. */
fun audioGear(ctx: Context): String = runCatching {
    gearOf(ctx.getSystemService(AudioManager::class.java).getDevices(AudioManager.GET_DEVICES_OUTPUTS).map { it.type })
}.getOrDefault("--")

/** Milliseconds the screen was on in each hour of today; null without usage access. */
fun screenTime(ctx: Context): List<Long>? = runCatching {
    if (!usageAllowed(ctx)) return null
    val start = dayStart(); val now = System.currentTimeMillis()
    val log = ctx.getSystemService(UsageStatsManager::class.java).queryEvents(start, now); val e = UsageEvents.Event()
    screenHours(buildList {
        while (log.getNextEvent(e)) when (e.eventType) {
            UsageEvents.Event.SCREEN_INTERACTIVE -> add(e.timeStamp to true)
            UsageEvents.Event.SCREEN_NON_INTERACTIVE -> add(e.timeStamp to false)
        }
    }, start, now)
}.getOrNull()

/** How many times the phone was unlocked in each hour of today; null without usage access. */
fun unlocks(ctx: Context): List<Int>? = runCatching {
    if (!usageAllowed(ctx)) return null
    val start = dayStart()
    val log = ctx.getSystemService(UsageStatsManager::class.java).queryEvents(start, System.currentTimeMillis()); val e = UsageEvents.Event()
    perHour(buildList { while (log.getNextEvent(e)) if (e.eventType == UsageEvents.Event.KEYGUARD_HIDDEN) add(e.timeStamp) }, start)
}.getOrNull()

/** Mobile data used (down and up) since [from], in bytes; null without usage access. */
@Suppress("DEPRECATION")
fun mobileData(ctx: Context, from: Long, to: Long = System.currentTimeMillis()): Long? = runCatching {
    if (!usageAllowed(ctx)) return null
    ctx.getSystemService(android.app.usage.NetworkStatsManager::class.java)
        .querySummaryForDevice(ConnectivityManager.TYPE_MOBILE, null, from, to).run { rxBytes + txBytes }
}.getOrNull()

/** Storage of the data partition: used %, free bytes and total bytes. */
data class StorageInfo(val usedPct: Int, val freeBytes: Long, val totalBytes: Long)

fun storageInfo(): StorageInfo = runCatching {
    StatFs(Environment.getDataDirectory().path).run {
        val total = totalBytes; val free = availableBytes
        StorageInfo(if (total > 0) ((total - free) * 100 / total).toInt() else 0, free, total)
    }
}.getOrDefault(StorageInfo(0, 0, 0))

/** Memory in use: used %, used bytes and total bytes. */
data class RamInfo(val usedPct: Int, val usedBytes: Long, val totalBytes: Long)

fun ramInfo(ctx: Context): RamInfo = memory(ctx).let { m ->
    val used = m.totalMem - m.availMem
    RamInfo(if (m.totalMem > 0) (used * 100 / m.totalMem).toInt() else 0, used, m.totalMem)
}

fun monthStart(): Long = java.time.LocalDate.now().withDayOfMonth(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
/** Midnight today, or [plus] days later. */
fun dayStart(plus: Long = 0): Long = java.time.LocalDate.now().plusDays(plus).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

/** Connection type: WIFI, ETHERNET, 5G / 4G+ / LTE / 3G / 2G (MOBILE without phone-state access), or OFF. */
fun network(ctx: Context): String {
    val cm = ctx.getSystemService(ConnectivityManager::class.java)
    val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return "OFF"
    return when {
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "WIFI"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "ETHERNET"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> Cellular.type(ctx)
        else -> "NET"
    }
}

/** Live up + down speed of the whole phone, from Android's traffic counters (no permission needed). */
fun trafficBytes(): Long = (TrafficStats.getTotalRxBytes() + TrafficStats.getTotalTxBytes()).coerceAtLeast(0)

/** Mobile generation. 5G on most networks rides on LTE (NSA), which only the display info reveals. */
object Cellular {
    @Volatile private var shown = TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NONE
    private var watching = false

    private fun allowed(ctx: Context) = ctx.checkSelfPermission(Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED

    fun watch(ctx: Context) {
        if (watching || !allowed(ctx)) return
        runCatching {
            ctx.getSystemService(TelephonyManager::class.java).registerTelephonyCallback(ctx.mainExecutor,
                object : TelephonyCallback(), TelephonyCallback.DisplayInfoListener {
                    override fun onDisplayInfoChanged(info: TelephonyDisplayInfo) { shown = info.overrideNetworkType }
                })
            watching = true
        }
    }

    fun type(ctx: Context): String {
        if (!allowed(ctx)) return "MOBILE"
        watch(ctx)
        if (shown == TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_NSA || shown == TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_ADVANCED) return "5G"
        return when (ctx.getSystemService(TelephonyManager::class.java).dataNetworkType) {
            TelephonyManager.NETWORK_TYPE_NR -> "5G"
            TelephonyManager.NETWORK_TYPE_LTE -> if (shown == TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_LTE_ADVANCED_PRO || shown == TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_LTE_CA) "4G+" else "LTE"
            TelephonyManager.NETWORK_TYPE_HSPAP, TelephonyManager.NETWORK_TYPE_HSPA, TelephonyManager.NETWORK_TYPE_HSDPA,
            TelephonyManager.NETWORK_TYPE_HSUPA, TelephonyManager.NETWORK_TYPE_UMTS -> "3G"
            TelephonyManager.NETWORK_TYPE_EDGE, TelephonyManager.NETWORK_TYPE_GPRS -> "2G"
            else -> "MOBILE"
        }
    }
}

private fun nextEvent(ctx: Context): String = nextEventInfo(ctx)?.begin?.clock() ?: "--"

/** The next event in the coming week, or null without calendar access or with nothing planned. */
fun nextEventInfo(ctx: Context): NextEvent? {
    if (ctx.checkSelfPermission(Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED) return null
    val now = System.currentTimeMillis()
    val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also {
        android.content.ContentUris.appendId(it, now); android.content.ContentUris.appendId(it, now + 7 * 86_400_000L)
    }.build()
    return runCatching {
        ctx.contentResolver.query(uri, arrayOf(CalendarContract.Instances.BEGIN, CalendarContract.Instances.TITLE), "${CalendarContract.Instances.BEGIN} >= ?", arrayOf("$now"),
            "${CalendarContract.Instances.BEGIN} ASC")?.use { if (it.moveToFirst()) NextEvent(it.getLong(0), it.getString(1).orEmpty()) else null }
    }.getOrNull()
}

/** Today's timed plans, earliest first, for the briefing's day line; null without calendar access. */
fun todayPlans(ctx: Context): List<DayPlan>? {
    if (ctx.checkSelfPermission(Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED) return null
    val zone = ZoneId.systemDefault(); val start = java.time.LocalDate.now().atStartOfDay(zone).toInstant().toEpochMilli()
    val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also { android.content.ContentUris.appendId(it, start); android.content.ContentUris.appendId(it, start + 86_400_000L) }.build()
    val cols = arrayOf(CalendarContract.Instances.BEGIN, CalendarContract.Instances.END, CalendarContract.Instances.TITLE, CalendarContract.Instances.ALL_DAY)
    fun hours(ms: Long) = (ms - start) / 3_600_000f
    return runCatching {
        ctx.contentResolver.query(uri, cols, "${CalendarContract.Instances.ALL_DAY} = 0", null, "${CalendarContract.Instances.BEGIN} ASC")?.use { c ->
            buildList { while (c.moveToNext()) add(DayPlan(hours(c.getLong(0)), hours(c.getLong(1)), c.getLong(0), c.getString(2).orEmpty().ifBlank { "Busy" })) }
        }.orEmpty()
    }.getOrDefault(emptyList())
}

/** Every plan shown on [month]'s weeks, from all the phone's calendars; null without calendar access. */
fun monthEvents(ctx: Context, month: java.time.YearMonth): List<CalEvent>? {
    if (ctx.checkSelfPermission(Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED) return null
    val zone = ZoneId.systemDefault(); val days = monthDates(month)
    val from = days.first().atStartOfDay(zone).toInstant().toEpochMilli(); val to = days.last().plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also { android.content.ContentUris.appendId(it, from); android.content.ContentUris.appendId(it, to) }.build()
    val cols = arrayOf(CalendarContract.Instances.BEGIN, CalendarContract.Instances.TITLE, CalendarContract.Instances.CALENDAR_DISPLAY_NAME, CalendarContract.Instances.DISPLAY_COLOR, CalendarContract.Instances.ALL_DAY,
        CalendarContract.Instances.END, CalendarContract.Instances.EVENT_LOCATION)
    return runCatching {
        ctx.contentResolver.query(uri, cols, null, null, "${CalendarContract.Instances.BEGIN} ASC")?.use { c ->
            buildList { while (c.moveToNext()) {
                val allDay = c.getInt(4) == 1
                // all-day plans are stored at midnight UTC, so they belong to that date wherever the phone is
                val date = Instant.ofEpochMilli(c.getLong(0)).atZone(if (allDay) java.time.ZoneOffset.UTC else zone).toLocalDate()
                add(CalEvent(date, c.getLong(0), c.getString(1).orEmpty().ifBlank { "Busy" }, c.getString(2).orEmpty().uppercase().ifBlank { "CALENDAR" }, c.getInt(3), allDay, c.getLong(5), c.getString(6).orEmpty().trim()))
            } }
        }.orEmpty()
    }.getOrDefault(emptyList())
}

/** Plans from [from]'s day on for [days] days, from all the phone's calendars; null without calendar access. */
fun agendaEvents(ctx: Context, from: java.time.LocalDate = java.time.LocalDate.now(), days: Int = 14): List<CalEvent>? {
    if (ctx.checkSelfPermission(Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED) return null
    val zone = ZoneId.systemDefault()
    val start = from.atStartOfDay(zone).toInstant().toEpochMilli(); val end = from.plusDays(days.toLong()).atStartOfDay(zone).toInstant().toEpochMilli()
    val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also { android.content.ContentUris.appendId(it, start); android.content.ContentUris.appendId(it, end) }.build()
    val cols = arrayOf(CalendarContract.Instances.BEGIN, CalendarContract.Instances.TITLE, CalendarContract.Instances.CALENDAR_DISPLAY_NAME, CalendarContract.Instances.DISPLAY_COLOR, CalendarContract.Instances.ALL_DAY,
        CalendarContract.Instances.END, CalendarContract.Instances.EVENT_LOCATION)
    return runCatching {
        ctx.contentResolver.query(uri, cols, null, null, "${CalendarContract.Instances.BEGIN} ASC")?.use { c ->
            buildList { while (c.moveToNext()) {
                val allDay = c.getInt(4) == 1
                val date = Instant.ofEpochMilli(c.getLong(0)).atZone(if (allDay) java.time.ZoneOffset.UTC else zone).toLocalDate()
                add(CalEvent(date, c.getLong(0), c.getString(1).orEmpty().ifBlank { "Busy" }, c.getString(2).orEmpty().uppercase().ifBlank { "CALENDAR" }, c.getInt(3), allDay, c.getLong(5), c.getString(6).orEmpty().trim()))
            } }
        }.orEmpty()
    }.getOrDefault(emptyList())
}

/** Opens the calendar app on a new plan for [day], at 09:00. */
fun addEvent(ctx: Context, day: java.time.LocalDate) = runCatching {
    val at = day.atTime(9, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI)
        .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, at).putExtra(CalendarContract.EXTRA_EVENT_END_TIME, at + 3_600_000).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
}

/** The clock time of [ms] as HH:mm, for the NEXT line. */
fun clockOf(ms: Long) = ms.clock()
