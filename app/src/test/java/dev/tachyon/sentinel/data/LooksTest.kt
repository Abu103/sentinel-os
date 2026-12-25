package dev.tachyon.sentinel.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LooksTest {
    @Test fun nightWindowWrapsAndHoldsItsHours() {
        val wrap = Settings(nightFrom = 22, nightTo = 7, dayPalette = "DAY", nightPalette = "NIGHT")
        assertEquals("NIGHT", scheduledPalette(wrap, 22))
        assertEquals("NIGHT", scheduledPalette(wrap, 23))
        assertEquals("NIGHT", scheduledPalette(wrap, 0))
        assertEquals("NIGHT", scheduledPalette(wrap, 6))
        assertEquals("DAY", scheduledPalette(wrap, 7))
        assertEquals("DAY", scheduledPalette(wrap, 12))
        assertEquals("DAY", scheduledPalette(wrap, 21))
        val daytime = Settings(nightFrom = 13, nightTo = 18, dayPalette = "DAY", nightPalette = "NIGHT")
        assertEquals("NIGHT", scheduledPalette(daytime, 13))
        assertEquals("DAY", scheduledPalette(daytime, 12))
        assertEquals("DAY", scheduledPalette(daytime, 18))
    }

    @Test fun scheduledPaletteFallsBackToTheHandPickedOne() {
        val s = Settings(palette = "BASE")
        assertEquals("BASE", scheduledPalette(s, 12))
        assertEquals("BASE", scheduledPalette(s, 23))
        assertEquals("DAY", scheduledPalette(s.copy(dayPalette = "DAY"), 12))
        assertEquals("NIGHT", scheduledPalette(s.copy(nightPalette = "NIGHT"), 23))
    }

    @Test fun scheduledWallpaperFallsBackToTheHandPickedOne() {
        val s = Settings(wallpaper = Wallpaper.LANES, dayWallpaper = Wallpaper.NONE, nightWallpaper = Wallpaper.NONE)
        assertEquals(Wallpaper.LANES, scheduledWallpaper(s, 12))
        assertEquals(Wallpaper.LANES, scheduledWallpaper(s, 23))
        val both = s.copy(dayWallpaper = Wallpaper.RINGS, nightWallpaper = Wallpaper.STARS)
        assertEquals(Wallpaper.RINGS, scheduledWallpaper(both, 12))
        assertEquals(Wallpaper.STARS, scheduledWallpaper(both, 23))
        assertEquals(Wallpaper.STARS, scheduledWallpaper(both, 2))
        assertEquals(Wallpaper.LANES, scheduledWallpaper(s.copy(dayWallpaper = Wallpaper.RINGS), 23))
    }

    @Test fun schedulesLooksKnowsWhenAnySlotIsSet() {
        assertFalse(Settings().schedulesLooks())
        assertTrue(Settings(dayPalette = "DAY").schedulesLooks())
        assertTrue(Settings(nightPalette = "NIGHT").schedulesLooks())
        assertTrue(Settings(dayWallpaper = Wallpaper.RINGS).schedulesLooks())
        assertTrue(Settings(nightWallpaper = Wallpaper.STARS).schedulesLooks())
    }

    @Test fun scheduledLookSwapsPaletteAndWallpaperByHour() {
        val s = Settings(palette = "BASE", wallpaper = Wallpaper.LANES, dayPalette = "DAY", nightPalette = "NIGHT",
            dayWallpaper = Wallpaper.RINGS, nightWallpaper = Wallpaper.STARS, nightFrom = 22, nightTo = 7)
        val day = scheduledLook(s, 12)
        assertEquals("DAY", day.palette); assertEquals(Wallpaper.RINGS, day.wallpaper)
        val night = scheduledLook(s, 23)
        assertEquals("NIGHT", night.palette); assertEquals(Wallpaper.STARS, night.wallpaper)
        val fallback = scheduledLook(Settings(palette = "BASE", wallpaper = Wallpaper.LANES), 12)
        assertEquals("BASE", fallback.palette); assertEquals(Wallpaper.LANES, fallback.wallpaper)
    }

    @Test fun saverTurnsOnOffAndByLevel() {
        assertFalse(saverOn(Settings(saver = Saver.OFF), 0))
        assertFalse(saverOn(Settings(saver = Saver.OFF), 15))
        assertTrue(saverOn(Settings(saver = Saver.ON), 0))
        assertTrue(saverOn(Settings(saver = Saver.ON), 100))
        val auto = Settings(saver = Saver.AUTO)
        assertTrue(saverOn(auto, 0))
        assertTrue(saverOn(auto, 19))
        assertFalse(saverOn(auto, 20))
        assertFalse(saverOn(auto, 100))
    }

    @Test fun glowRisesHoldsAndFades() {
        assertEquals(0f, glowAlpha(-1))
        assertEquals(0f, glowAlpha(0))
        assertEquals(.225f, glowAlpha(60), .001f)
        assertEquals(.45f, glowAlpha(120))
        assertEquals(.45f, glowAlpha(499))
        assertEquals(.225f, glowAlpha(950), .001f)
        assertEquals(0f, glowAlpha(1400))
        assertEquals(0f, glowAlpha(1401))
    }

    @Test fun backupIsDueWhenMissingOrADayOld() {
        val day = 86_400_000L
        assertTrue(backupDue(0, day))
        assertTrue(backupDue(-5, day))
        assertFalse(backupDue(1000, 1000 + day - 1))
        assertTrue(backupDue(1000, 1000 + day))
        assertTrue(backupDue(1000, 1000 + 2 * day))
    }

    @Test fun autoBackupNeedsOnFolderAndDue() {
        val day = 86_400_000L
        val s = Settings(autoBackup = true, backupFolder = "content://tree/backups")
        assertTrue(autoBackupDue(s, 10L))
        assertFalse(autoBackupDue(s.copy(autoBackup = false), 10L))
        assertFalse(autoBackupDue(s.copy(backupFolder = " "), 10L))
        assertFalse(autoBackupDue(s.copy(lastBackup = 1000L), 1000L + day - 1))
        assertTrue(autoBackupDue(s.copy(lastBackup = 1000L), 1000L + day))
    }

    @Test fun byDayGroupsFromTheStart() {
        val events = listOf(50L to "early", 100L to "a", 150L to "b", 200L to "c", 299L to "d", 300L to "e")
        assertEquals(mapOf(100L to listOf("a", "b"), 200L to listOf("c", "d"), 300L to listOf("e")), byDay(events, 100L, 100L))
    }
}
