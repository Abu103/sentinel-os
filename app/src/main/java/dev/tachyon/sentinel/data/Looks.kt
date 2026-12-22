package dev.tachyon.sentinel.data

/**
 * The plan's look, home and index logic, kept as plain data so it tests on any machine.
 * The draws live beside their screens; this file only decides what they draw.
 */

/** A curated pair of fonts: what the clock and titles wear, and what labels and readouts wear. */
data class TypePair(val id: String, val name: String, val display: FontId, val body: FontId)

/** In page order, from the most HUD-like to the calmest; each keeps fonts the catalog allows in its slots. */
val typePairs = listOf(
    TypePair("SENTINEL", "SENTINEL", FontId.MICHROMA, FontId.SHARE),
    TypePair("TERMINAL", "TERMINAL", FontId.JET, FontId.JET),
    TypePair("BLUEPRINT", "BLUEPRINT", FontId.ORBITRON, FontId.PLEX),
    TypePair("SOFT", "SOFT", FontId.QUICKSAND, FontId.NUNITO),
    TypePair("PAPER", "PAPER", FontId.ARCHIVO, FontId.HANKEN),
    TypePair("EDITORIAL", "EDITORIAL", FontId.INSTRUMENT, FontId.DMSANS),
    TypePair("ROUND", "ROUND", FontId.FREDOKA, FontId.VARELA),
    TypePair("DOTS", "DOTS", FontId.DOTO, FontId.VT323),
)

fun pairFor(id: String) = typePairs.firstOrNull { it.id == id }

/** The pair in use, or null when the blank id keeps the hand-picked fonts or a cut pair's id came back. */
fun Settings.pairedFonts(): Pair<FontId, FontId>? = typePair.takeIf { it.isNotBlank() }?.let { pairFor(it) }?.let { it.display to it.body }

/** The fonts actually in use: the pair wins while it lasts, else the two hand-picked ones. */
fun Settings.fontsInUse() = pairedFonts() ?: (font to body)

/** The night window on its own, so scheduled looks read the same clock night mode does, without leaving the data layer. */
private fun inNightWindow(s: Settings, hour: Int): Boolean =
    if (s.nightFrom > s.nightTo) hour >= s.nightFrom || hour < s.nightTo else hour in s.nightFrom until s.nightTo

/** Scheduled looks: the palette and wallpaper for [hour], on the night clock. "" keeps what was picked by hand. */
fun scheduledPalette(s: Settings, hour: Int): String =
    if (inNightWindow(s, hour)) s.nightPalette.ifBlank { s.palette } else s.dayPalette.ifBlank { s.palette }

fun scheduledWallpaper(s: Settings, hour: Int): Wallpaper =
    if (inNightWindow(s, hour)) (if (s.nightWallpaper == Wallpaper.NONE) s.wallpaper else s.nightWallpaper)
    else (if (s.dayWallpaper == Wallpaper.NONE) s.wallpaper else s.dayWallpaper)

/** Whether a scheduled look differs from the hand-picked one, so the picker can say "sits by the clock". */
fun Settings.schedulesLooks() = dayPalette.isNotBlank() || nightPalette.isNotBlank() || dayWallpaper != Wallpaper.NONE || nightWallpaper != Wallpaper.NONE

/** The battery saver look is on: forced, or by itself at 19 % and under. */
fun saverOn(s: Settings, level: Int): Boolean = when (s.saver) {
    Saver.OFF -> false
    Saver.ON -> true
    Saver.AUTO -> level in 0..19
}

/** The standby clock: charging, lying on its side, and wanted. */
fun standbyOn(s: Settings, charging: Boolean, portrait: Boolean) = s.standby && charging && !portrait

/** Nothing on home may move, hide or dock while the layout is locked. */
fun Settings.editable() = !layoutLock

/** The glow of something new coming in: up in 120 ms, holding, and gone by 1.4 s; 0 before it starts. */
fun glowAlpha(ms: Long): Float = when {
    ms < 0 || ms > 1400 -> 0f
    ms < 120 -> ms / 120f * .45f
    ms < 500 -> .45f
    else -> .45f * (1 - (ms - 500) / 900f)
}

/** A backup is due when there was never one, or the last is [day] old. */
fun backupDue(last: Long, now: Long, day: Long = 86_400_000L) = last <= 0 || now - last >= day

/** The shape of a week around [start], for the agenda page: the events of each day, oldest first. */
fun <T> byDay(events: List<Pair<Long, T>>, start: Long, day: Long = 86_400_000L): Map<Long, List<T>> =
    events.filter { it.first >= start }.groupBy({ e -> start + ((e.first - start) / day) * day }, { it.second })
