package dev.tachyon.sentinel.data

import kotlin.test.Test
import kotlin.test.assertEquals

class LooksTest {
    @Test fun scheduledSlotsTakeOverPaletteThemeAndWallpaperByHour() {
        val slots = listOf(LookSlot(7, "DAY", Theme.LIGHT, Wallpaper.RINGS), LookSlot(22, "NIGHT", Theme.DARK, Wallpaper.NONE))
        val s = Settings(palette = "BASE", theme = Theme.DARK, wallpaper = Wallpaper.LANES, lookSlots = slots)
        val day = s.shownAt(12, saver = false)
        assertEquals("DAY", day.palette); assertEquals(Theme.LIGHT, day.theme); assertEquals(Wallpaper.RINGS, day.wallpaper)
        val night = s.shownAt(23, saver = false)
        assertEquals("NIGHT", night.palette); assertEquals(Theme.DARK, night.theme); assertEquals(Wallpaper.LANES, night.wallpaper)
        val beforeFirst = s.shownAt(3, saver = false)
        assertEquals("NIGHT", beforeFirst.palette); assertEquals(Theme.DARK, beforeFirst.theme); assertEquals(Wallpaper.LANES, beforeFirst.wallpaper)
        val hand = Settings(palette = "BASE", theme = Theme.LIGHT, wallpaper = Wallpaper.LANES).shownAt(12, saver = false)
        assertEquals("BASE", hand.palette); assertEquals(Theme.LIGHT, hand.theme); assertEquals(Wallpaper.LANES, hand.wallpaper)
    }

    @Test fun byDayGroupsFromTheStart() {
        val events = listOf(50L to "early", 100L to "a", 150L to "b", 200L to "c", 299L to "d", 300L to "e")
        assertEquals(mapOf(100L to listOf("a", "b"), 200L to listOf("c", "d"), 300L to listOf("e")), byDay(events, 100L, 100L))
    }
}
