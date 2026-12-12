package dev.tachyon.sentinel.ui.faces

import dev.tachyon.sentinel.data.DateFmt
import dev.tachyon.sentinel.data.Settings
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.time.LocalDateTime
import java.time.format.TextStyle
import java.util.Locale

data class ClockState(
    val hh: String, val mm: String, val ss: String, val ampm: String, val date: String?, val dateShort: String,
    val hourDeg: Float, val minDeg: Float, val secDeg: Float, val dayFraction: Float,
    val hour24: Int = 0, val minute: Int = 0, val second: Int = 0, val dayName: String = "", val dayOfMonth: Int = 1, val month: String = "",
) {
    val time get() = "$hh:$mm"
}

private fun Int.pad() = toString().padStart(2, '0')

fun clockState(now: LocalDateTime, s: Settings): ClockState {
    val h = now.hour; val m = now.minute; val sec = now.second
    val day = now.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).uppercase()
    val dmy = "${now.dayOfMonth.pad()}.${now.monthValue.pad()}"
    return ClockState(
        hh = (if (s.h24) h else (h % 12).takeIf { it != 0 } ?: 12).pad(), mm = m.pad(), ss = sec.pad(),
        ampm = if (s.h24) "" else if (h < 12) "AM" else "PM",
        date = when (s.date) {
            DateFmt.DMY -> "$day $dmy.${now.year}"
            DateFmt.ISO -> "${now.year}-${now.monthValue.pad()}-${now.dayOfMonth.pad()}"
            DateFmt.OFF -> null
        },
        dateShort = dmy,
        hourDeg = (h % 12 + m / 60f) * 30f, minDeg = m * 6f + sec / 10f, secDeg = sec * 6f,
        dayFraction = (h * 3600 + m * 60 + sec) / 86400f,
        hour24 = h, minute = m, second = sec, dayOfMonth = now.dayOfMonth,
        dayName = now.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH).uppercase(),
        month = now.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).uppercase(),
    )
}

/** Emits now, then every second (or on each minute boundary when seconds aren't shown). */
fun tickerFlow(needsSeconds: () -> Boolean): Flow<LocalDateTime> = flow {
    while (true) {
        val now = LocalDateTime.now(); emit(now)
        delay(if (needsSeconds()) 1000L - now.nano / 1_000_000 else (60 - now.second) * 1000L - now.nano / 1_000_000)
    }
}
