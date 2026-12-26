package dev.tachyon.sentinel.data

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Base64
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/** SCHEDULED LOOKS: the slot in charge at [hour], the last whose hour has come; before the first, yesterday's last still holds. */
fun lookAt(slots: List<LookSlot>, hour: Int): LookSlot? = slots.sortedBy { it.hour }.let { s -> s.lastOrNull { it.hour <= hour } ?: s.lastOrNull() }

/** Whether [hour] falls between [from] and [to], round midnight when [from] is the later one. */
fun inWindow(hour: Int, from: Int, to: Int) = if (from <= to) hour in from until to else hour >= from || hour < to

/** Whether the battery saver look is on: below 20% unplugged, or (WITH ANDROID) whenever Android's own saver is too. */
fun saverActive(mode: SaverLook, level: Int?, charging: Boolean, androidSaver: Boolean): Boolean {
    val low = level != null && level < 20 && !charging
    return when (mode) { SaverLook.OFF -> false; SaverLook.AT_20 -> low; SaverLook.WITH_ANDROID -> low || androidSaver }
}

/** The settings as shown right now: a scheduled look, BEDTIME and the battery saver look laid over what's saved. */
fun Settings.shownAt(hour: Int, saver: Boolean): Settings {
    var s = this
    lookAt(lookSlots, hour)?.let { slot ->
        s = s.copy(palette = slot.palette, theme = slot.theme, wallpaper = if (slot.wallpaper == Wallpaper.NONE) s.wallpaper else slot.wallpaper)
    }
    if (bedtime && inWindow(hour, bedFrom, bedTo)) s = s.copy(silent = s.silent || bedSilent, night = if (bedRed) Night.ON else s.night)
    if (saver) s = s.copy(oled = true, wallpaper = Wallpaper.NONE, motion = false, viz = false)
    return s
}

fun Settings.inBedtime(hour: Int) = bedtime && inWindow(hour, bedFrom, bedTo)

/** FOCUS MODE: an app outside the picked ones stays shut until the timer ends. */
fun focusLocked(s: Settings, key: String, now: Long) = s.focusUntil > now && key !in s.focusApps

/** FOCUS MODE's sheet starts from the saved allow list when there is one, else the dock. */
fun focusSheetKeep(s: Settings): Set<String> = s.focusApps.ifEmpty { s.dock.orEmpty() }.toSet()

/** Ends a FOCUS MODE session, keeping [focusApps] for the next one. */
fun Settings.endedFocus() = copy(focusUntil = 0)

/** Palette choices for a scheduled look row: Sentinel, MATERIAL YOU, custom palettes, then built-ins. */
fun lookPaletteChoices(builtin: List<String>, custom: List<String>, materialYou: String): List<String> =
    (listOf("SENTINEL", materialYou) + custom + builtin.filter { it != "SENTINEL" }).distinct()

/** The next palette in [choices]; blank is Sentinel and an unknown value moves past Sentinel instead of resetting to it. */
fun nextLookPalette(current: String, choices: List<String>): String {
    val names = choices.distinct()
    if (names.isEmpty()) return current
    val at = names.indexOf(current.ifEmpty { "SENTINEL" })
    return if (at < 0) names.getOrElse(1) { names.first() } else names[(at + 1) % names.size]
}

/** Wallpaper choices for a scheduled look row: keep the hand-picked one, custom photo, then the drawn ones. */
fun lookWallpaperChoices(): List<Wallpaper> =
    listOf(Wallpaper.NONE, Wallpaper.CUSTOM) + Wallpaper.entries.filter { it != Wallpaper.NONE && it != Wallpaper.CUSTOM }

/** The next wallpaper in [choices]; NONE keeps the hand-picked one and CUSTOM advances to the next drawn one. */
fun nextLookWallpaper(current: Wallpaper, choices: List<Wallpaper> = lookWallpaperChoices()): Wallpaper {
    if (choices.isEmpty()) return current
    val at = choices.indexOf(current)
    return if (at < 0) choices.first() else choices[(at + 1) % choices.size]
}

/** TRAVEL MODE: away when home's zone is set and its offset differs from the phone's now. */
fun awayFrom(homeZone: String, now: ZonedDateTime): Boolean =
    homeZone.isNotEmpty() && runCatching { ZoneId.of(homeZone).rules.getOffset(now.toInstant()) != now.offset }.getOrDefault(false)

/** "America/Sao_Paulo" → "SAO PAULO". */
fun zoneCity(id: String) = id.substringAfterLast('/').replace('_', ' ').uppercase()

private const val LOADOUT = "SNL1-"

/** LOADOUT: the whole setup as one code; what only belongs to this phone (backup folder, notes, recents, focus, home zone) stays out. */
fun loadoutCode(s: Settings): String {
    val clean = s.copy(backupFolder = "", quickNotes = emptyList(), recentApps = emptyList(), focusApps = emptyList(), focusUntil = 0, homeZone = "")
    val zipped = ByteArrayOutputStream().also { out -> GZIPOutputStream(out).use { it.write(encodeSettings(clean).toByteArray()) } }.toByteArray()
    return LOADOUT + Base64.getUrlEncoder().withoutPadding().encodeToString(zipped)
}

/** A loadout code back to settings, keeping this phone's own; null when it isn't one. */
fun fromLoadout(code: String, here: Settings): Settings? = runCatching {
    val text = code.trim().takeIf { it.startsWith(LOADOUT) }?.removePrefix(LOADOUT) ?: return null
    val json = GZIPInputStream(ByteArrayInputStream(Base64.getUrlDecoder().decode(text))).use { it.readBytes().decodeToString() }
    decodeSettings(json).copy(backupFolder = here.backupFolder, quickNotes = here.quickNotes, recentApps = here.recentApps, focusApps = here.focusApps,
        focusUntil = here.focusUntil, homeZone = here.homeZone)
}.getOrNull()
