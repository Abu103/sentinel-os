package dev.tachyon.sentinel.data

/** The night window on its own, so scheduled looks read the same clock night mode does, without leaving the data layer. */
private fun inNightWindow(s: Settings, hour: Int): Boolean =
    if (s.nightFrom > s.nightTo) hour >= s.nightFrom || hour < s.nightTo else hour in s.nightFrom until s.nightTo

/** Scheduled looks: the palette and wallpaper for [hour], on the night clock. "" keeps what was picked by hand. */
fun scheduledPalette(s: Settings, hour: Int): String =
    if (inNightWindow(s, hour)) s.nightPalette.ifBlank { s.palette } else s.dayPalette.ifBlank { s.palette }

fun scheduledWallpaper(s: Settings, hour: Int): Wallpaper =
    if (inNightWindow(s, hour)) (if (s.nightWallpaper == Wallpaper.NONE) s.wallpaper else s.nightWallpaper)
    else (if (s.dayWallpaper == Wallpaper.NONE) s.wallpaper else s.dayWallpaper)

/** The palette and wallpaper for [hour], taking the scheduled ones when set. */
fun scheduledLook(s: Settings, hour: Int): Settings = s.copy(palette = scheduledPalette(s, hour), wallpaper = scheduledWallpaper(s, hour))

/** Whether a scheduled look differs from the hand-picked one, so the picker can say "sits by the clock". */
fun Settings.schedulesLooks() = dayPalette.isNotBlank() || nightPalette.isNotBlank() || dayWallpaper != Wallpaper.NONE || nightWallpaper != Wallpaper.NONE

/** The battery saver look is on: forced, or by itself at 19 % and under. */
fun saverOn(s: Settings, level: Int): Boolean = when (s.saver) {
    Saver.OFF -> false
    Saver.ON -> true
    Saver.AUTO -> level in 0..19
}

/** The glow of something new coming in: up in 120 ms, holding, and gone by 1.4 s; 0 before it starts. */
fun glowAlpha(ms: Long): Float = when {
    ms < 0 || ms > 1400 -> 0f
    ms < 120 -> ms / 120f * .45f
    ms < 500 -> .45f
    else -> .45f * (1 - (ms - 500) / 900f)
}

/** A backup is due when there was never one, or the last is [day] old. */
fun backupDue(last: Long, now: Long, day: Long = 86_400_000L) = last <= 0 || now - last >= day

/** An automatic backup should run now: on, a folder picked, and none yet today. */
fun autoBackupDue(s: Settings, now: Long) = s.autoBackup && s.backupFolder.isNotBlank() && backupDue(s.lastBackup, now)

/** Groups events from [start] on by their day, keeping each day's events in order. */
fun <T> byDay(events: List<Pair<Long, T>>, start: Long, day: Long = 86_400_000L): Map<Long, List<T>> =
    events.filter { it.first >= start }.groupBy({ e -> start + ((e.first - start) / day) * day }, { it.second })
