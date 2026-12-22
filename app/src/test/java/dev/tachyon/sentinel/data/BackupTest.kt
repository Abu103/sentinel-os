package dev.tachyon.sentinel.data

import java.io.ByteArrayOutputStream
import java.io.File
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BackupTest {
    @Test fun namesCountAndDate() {
        assertEquals("Sentinel-03-10-12-2026.zip", backupName(3, LocalDate.of(2026, 12, 10)))
        assertEquals(1, nextBackupNumber(emptyList()))
        assertEquals(8, nextBackupNumber(listOf("Sentinel-02-01-01-2026.zip", "Sentinel-07-03-04-2026.zip", "notes.txt")))
    }

    @Test fun aBackupComesBackWhole() {
        val wall = File.createTempFile("wall", ".jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val out = ByteArrayOutputStream()
        writeBackup(out, encodeSettings(Settings(unitId = "ACE-07")), "sky.jpg" to wall, null)
        val back = readBackup(out.toByteArray().inputStream())!!
        assertEquals("ACE-07", decodeSettings(back.settings).unitId)
        assertEquals("sky.jpg", back.wallpaper?.first)
        assertContentEquals(byteArrayOf(1, 2, 3), back.wallpaper?.second)
        assertNull(back.font)
    }

    @Test fun otherZipsAreNotBackups() {
        val out = ByteArrayOutputStream()
        java.util.zip.ZipOutputStream(out).use { it.putNextEntry(java.util.zip.ZipEntry("photo.jpg")); it.write(1); it.closeEntry() }
        assertNull(readBackup(out.toByteArray().inputStream()))
    }

    @Test fun theBackupFolderBelongsToThePhone() = assertEquals("", Settings().backupFolder)

    @Test fun stampReadsNumberAndDayBackFromTheName() {
        assertEquals(4 to java.time.LocalDate.of(2026, 12, 20), backupStamp("Sentinel-04-20-12-2026.zip"))
        assertEquals(null, backupStamp("notes.zip"))
        assertEquals(null, backupStamp("Sentinel-01-32-13-2026.zip"))
    }

    @Test fun daysAgoInWords() {
        val today = java.time.LocalDate.of(2026, 12, 22)
        assertEquals("TODAY", daysAgo(today, today))
        assertEquals("YESTERDAY", daysAgo(today.minusDays(1), today))
        assertEquals("2 DAYS AGO", daysAgo(today.minusDays(2), today))
        assertEquals("1 WEEK AGO", daysAgo(today.minusDays(7), today))
        assertEquals("3 WEEKS AGO", daysAgo(today.minusDays(21), today))
        assertEquals("2 MONTHS AGO", daysAgo(today.minusDays(65), today))
    }
}
