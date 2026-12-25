package dev.tachyon.sentinel.system

import android.app.usage.UsageStatsManager
import android.content.Context
import java.time.DayOfWeek
import java.time.LocalDateTime

/** WEEKLY REPORT: the week's screen time and the apps that took most of it. */
data class WeekReport(val week: String, val total: Long, val top: List<Pair<String, Long>>)

/** From Sunday 18:00 until the next Sunday, the card for the week just ending; null on other days or without usage access. */
fun weekReport(ctx: Context, now: LocalDateTime = LocalDateTime.now()): WeekReport? = runCatching {
    if (now.dayOfWeek != DayOfWeek.SUNDAY || now.hour < 18 || !usageAllowed(ctx)) return null
    val end = System.currentTimeMillis(); val start = end - 7 * 86_400_000L
    val stats = ctx.getSystemService(UsageStatsManager::class.java).queryAndAggregateUsageStats(start, end)
        .filterKeys { it != ctx.packageName }.mapValues { it.value.totalTimeInForeground }.filterValues { it > 60_000 }
    WeekReport(now.toLocalDate().toString(), stats.values.sum(), stats.entries.sortedByDescending { it.value }.take(3).map { it.key to it.value })
}.getOrNull()

fun hoursText(ms: Long) = (ms / 60_000).let { m -> if (m >= 60) "${m / 60} H ${m % 60} MIN" else "$m MIN" }
