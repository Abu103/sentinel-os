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
    lookAt(lookSlots, hour)?.let { s = s.copy(palette = it.palette, theme = it.theme) }
    if (bedtime && inWindow(hour, bedFrom, bedTo)) s = s.copy(silent = s.silent || bedSilent, night = if (bedRed) Night.ON else s.night)
    if (saver) s = s.copy(oled = true, wallpaper = Wallpaper.NONE, motion = false, viz = false)
    return s
}

fun Settings.inBedtime(hour: Int) = bedtime && inWindow(hour, bedFrom, bedTo)

/** FOCUS MODE: an app outside the picked ones stays shut until the timer ends. */
fun focusLocked(s: Settings, key: String, now: Long) = s.focusUntil > now && key !in s.focusApps

/** TRAVEL MODE: away when home's zone is set and its offset differs from the phone's now. */
fun awayFrom(homeZone: String, now: ZonedDateTime): Boolean =
    homeZone.isNotEmpty() && runCatching { ZoneId.of(homeZone).rules.getOffset(now.toInstant()) != now.offset }.getOrDefault(false)

/** "America/Sao_Paulo" → "SAO PAULO". */
fun zoneCity(id: String) = id.substringAfterLast('/').replace('_', ' ').uppercase()

/** The second zones DASH's TWO ZONES can show. */
val worldZones = listOf("UTC", "Europe/Lisbon", "Europe/London", "Europe/Paris", "America/New_York", "America/Los_Angeles", "America/Sao_Paulo", "Asia/Tokyo", "Asia/Dubai", "Australia/Sydney")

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
