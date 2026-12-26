package dev.tachyon.sentinel.data

import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class Later13Test {
    @Test fun aScheduledLookHoldsUntilTheNextOne() {
        val slots = listOf(LookSlot(7, "LIGHT", Theme.LIGHT), LookSlot(22, "NIGHT", Theme.DARK), LookSlot(9, "LIMELIGHT", Theme.DARK))
        assertEquals("LIGHT", lookAt(slots, 8)?.palette)
        assertEquals("LIMELIGHT", lookAt(slots, 15)?.palette)
        assertEquals("NIGHT", lookAt(slots, 23)?.palette)
        assertEquals("NIGHT", lookAt(slots, 3)?.palette)
        assertNull(lookAt(emptyList(), 3))
    }

    @Test fun bedtimeAndTheSaverLookLayOverWhatsSaved() {
        assertTrue(inWindow(23, 23, 7) && inWindow(2, 23, 7) && !inWindow(12, 23, 7))
        val s = Settings(bedtime = true, bedRed = true).shownAt(1, saver = false)
        assertTrue(s.silent); assertEquals(Night.ON, s.night)
        val saver = Settings().shownAt(12, saver = true)
        assertTrue(saver.oled); assertFalse(saver.motion)
        assertTrue(saverActive(SaverLook.AT_20, 15, false, false))
        assertFalse(saverActive(SaverLook.AT_20, 15, true, false))
        assertTrue(saverActive(SaverLook.WITH_ANDROID, 80, false, true))
    }

    @Test fun focusLocksTheRestAndTravelSeesAnotherZone() {
        val s = Settings(focusApps = listOf("a"), focusUntil = 1_000)
        assertFalse(focusLocked(s, "a", 500)); assertTrue(focusLocked(s, "b", 500)); assertFalse(focusLocked(s, "b", 2_000))
        assertEquals(setOf("a"), focusSheetKeep(s))
        assertEquals(setOf("d1", "d2"), focusSheetKeep(Settings(dock = listOf("d1", "d2"))))
        assertEquals(setOf("d1"), focusSheetKeep(Settings(dock = listOf("d1"))))
        val ended = s.endedFocus()
        assertEquals(listOf("a"), ended.focusApps); assertEquals(0L, ended.focusUntil)
        val lisbon = ZonedDateTime.of(2026, 12, 25, 12, 0, 0, 0, ZoneId.of("Europe/Lisbon"))
        assertTrue(awayFrom("America/Sao_Paulo", lisbon)); assertFalse(awayFrom("Europe/Lisbon", lisbon)); assertFalse(awayFrom("", lisbon))
        assertEquals("SAO PAULO", zoneCity("America/Sao_Paulo"))
    }

    @Test fun scheduledLookChoicesKeepCustomMaterialYouAndCustomWallpaper() {
        val names = lookPaletteChoices(listOf("SENTINEL", "NORD"), listOf("MY · MINE"), "MATERIAL YOU")
        assertEquals(listOf("SENTINEL", "MATERIAL YOU", "MY · MINE", "NORD"), names)
        assertEquals("MATERIAL YOU", nextLookPalette("", names))
        assertEquals("MY · MINE", nextLookPalette("MATERIAL YOU", names))
        assertEquals("NORD", nextLookPalette("MY · MINE", names))
        assertEquals("SENTINEL", nextLookPalette("NORD", names))
        assertEquals("MATERIAL YOU", nextLookPalette("UNKNOWN OLD", names))
        val walls = lookWallpaperChoices()
        assertEquals(listOf(Wallpaper.NONE, Wallpaper.CUSTOM, Wallpaper.NEBULA), walls.take(3))
        assertEquals(Wallpaper.NEBULA, nextLookWallpaper(Wallpaper.CUSTOM))
        assertEquals(Wallpaper.CUSTOM, nextLookWallpaper(Wallpaper.NONE))
        assertEquals(Wallpaper.NONE, nextLookWallpaper(walls.last()))
    }

    @Test fun aLoadoutCarriesTheSetupButNotThisPhonesOwn() {
        val s = Settings(homeStyle = HomeStyle.DECK, dock = listOf("x"), backupFolder = "content://mine", quickNotes = listOf("milk"))
        val code = loadoutCode(s)
        assertTrue(code.startsWith("SNL1-"))
        val back = fromLoadout(code, Settings(backupFolder = "content://theirs"))!!
        assertEquals(HomeStyle.DECK, back.homeStyle); assertEquals(listOf("x"), back.dock)
        assertEquals("content://theirs", back.backupFolder); assertTrue(back.quickNotes.isEmpty())
        assertNull(fromLoadout("SN3-abc", Settings()))
    }
}
