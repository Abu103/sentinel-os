package dev.tachyon.sentinel.data

import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** "Sentinel-03-10-12-2026.zip": the backup's number, then the day it was made. */
fun backupName(number: Int, date: LocalDate): String = "Sentinel-%02d-%s.zip".format(number, date.format(DateTimeFormatter.ofPattern("dd-MM-yyyy")))

/** One more than the highest backup number among [names]; other files in the folder are ignored. */
fun nextBackupNumber(names: List<String>): Int =
    (names.mapNotNull { Regex("""^Sentinel-(\d+)-""").find(it)?.groupValues?.get(1)?.toIntOrNull() }.maxOrNull() ?: 0) + 1

/** A backup file's number and the day it was made, read back from its name; null for other files. */
fun backupStamp(name: String): Pair<Int, LocalDate>? = Regex("""^Sentinel-(\d+)-(\d{2})-(\d{2})-(\d{4})""").find(name)?.groupValues?.let { g ->
    runCatching { g[1].toInt() to LocalDate.of(g[4].toInt(), g[3].toInt(), g[2].toInt()) }.getOrNull()
}

/** How long ago [day] was, in words: TODAY, YESTERDAY, 3 DAYS AGO, 2 WEEKS AGO, 4 MONTHS AGO. */
fun daysAgo(day: LocalDate, today: LocalDate): String {
    val d = java.time.temporal.ChronoUnit.DAYS.between(day, today)
    return when {
        d <= 0 -> "TODAY"
        d == 1L -> "YESTERDAY"
        d < 7 -> "$d DAYS AGO"
        d < 31 -> (d / 7).let { if (it == 1L) "1 WEEK AGO" else "$it WEEKS AGO" }
        else -> (d / 30).let { if (it == 1L) "1 MONTH AGO" else "$it MONTHS AGO" }
    }
}

/** What a backup holds: the settings, and the wallpaper and font files as (original name, bytes). */
class Backup(val settings: String, val wallpaper: Pair<String, ByteArray>? = null, val font: Pair<String, ByteArray>? = null)

/** settings.json at the root, wallpaper/<name> and font/<name> beside it. */
fun writeBackup(out: OutputStream, settings: String, wallpaper: Pair<String, File>?, font: Pair<String, File>?) = ZipOutputStream(out).use { zip ->
    zip.putNextEntry(ZipEntry("settings.json")); zip.write(settings.toByteArray()); zip.closeEntry()
    listOfNotNull(wallpaper?.let { "wallpaper/" to it }, font?.let { "font/" to it }).forEach { (dir, file) ->
        zip.putNextEntry(ZipEntry(dir + file.first)); file.second.inputStream().use { it.copyTo(zip) }; zip.closeEntry()
    }
}

/** Null when the zip has no settings.json, so it is not a Sentinel backup. */
fun readBackup(input: InputStream): Backup? = ZipInputStream(input).use { zip ->
    var settings: String? = null; var wallpaper: Pair<String, ByteArray>? = null; var font: Pair<String, ByteArray>? = null
    generateSequence { zip.nextEntry }.filterNot { it.isDirectory }.forEach { e ->
        val bytes = zip.readBytes()
        when {
            e.name == "settings.json" -> settings = bytes.decodeToString()
            e.name.startsWith("wallpaper/") -> wallpaper = e.name.substringAfter('/') to bytes
            e.name.startsWith("font/") -> font = e.name.substringAfter('/') to bytes
        }
    }
    settings?.let { Backup(it, wallpaper, font) }
}

/** An automatic backup's name: the usual one with "-auto", so it can be told apart and tidied up. */
fun autoBackupName(number: Int, date: LocalDate): String = backupName(number, date).removeSuffix(".zip") + "-auto.zip"

fun isAutoBackup(name: String) = name.startsWith("Sentinel-") && name.endsWith("-auto.zip")

/** The automatic backups past the newest [keep], oldest last; the ones you made yourself are never in it. */
fun autoBackupsToDelete(names: List<String>, keep: Int = 5): List<String> =
    names.filter(::isAutoBackup).sortedByDescending { nextBackupNumber(listOf(it)) }.drop(keep)

/** Whether an automatic backup is due: never made, or [every] days since [lastMs]. */
fun autoBackupDue(every: AutoBackup, lastMs: Long, nowMs: Long): Boolean =
    every != AutoBackup.OFF && nowMs - lastMs >= every.days * 86_400_000L - 3_600_000L
