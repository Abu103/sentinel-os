package dev.tachyon.sentinel.ui

import dev.tachyon.sentinel.data.Wallpaper
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WallpaperGeometryTest {
    // the still picture and the music layer must draw the same shapes, so the seeded layouts never change between calls
    @Test fun layoutsAreFixed() {
        assertEquals(Corners.grid.map { it.kind }, Corners.grid.map { it.kind })
        assertEquals(21, Corners.grid.size); assertEquals(listOf(7, 14), Corners.grid.filter { it.accent }.map { it.index })
        assertEquals(36, Blocks.city.size)
        assertTrue(Blocks.city.zipWithNext().all { (a, b) -> a.i + a.j <= b.i + b.j }, "blocks are drawn back to front")
    }

    // treble on the outer arch, bass on the inner one
    @Test fun archesFollowTheSongFromOutsideIn() {
        assertEquals(7, Arch.band(0)); assertEquals(0, Arch.band(Arch.N - 1))
    }

    // the line is flat when still; with music it moves most in the middle and stays put at the edges
    @Test fun theLineIsFlatUntilMusicPlays() {
        assertEquals(FineLine.Y, FineLine.y(180f, null, 1f))
        val loud = FloatArray(8) { 1f }
        assertTrue(kotlin.math.abs(FineLine.y(0f, loud, 1f) - FineLine.Y) < 1.5f)
        assertTrue((0..40).any { kotlin.math.abs(FineLine.y(180f, loud, it / 10f) - FineLine.Y) > 10 })
    }

    @Test fun theNewSetIsPaintedTintedAndReactive() {
        assertEquals(8, NewWallpapers.size)
        assertTrue(NewWallpapers.all { it in PaintedWallpapers && it in TintedWallpapers && it in ReactiveWallpapers && it != Wallpaper.CUSTOM })
    }
}
