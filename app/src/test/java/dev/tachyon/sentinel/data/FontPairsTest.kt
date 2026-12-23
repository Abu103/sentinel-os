package dev.tachyon.sentinel.data

import kotlin.test.Test
import kotlin.test.assertEquals

class FontPairsTest {
    @Test fun starringTogglesAFont() {
        val s = Settings().toggleFontFav(FontId.ORBITRON)
        assertEquals(setOf(FontId.ORBITRON), s.fontFavs)
        assertEquals(emptySet(), s.toggleFontFav(FontId.ORBITRON).fontFavs)
    }

    @Test fun savingKeepsAPairOnceAndNewestFirst() {
        val a = Settings(font = FontId.ORBITRON, body = FontId.SHARE).savePair()
        val b = a.copy(font = FontId.DOTO, body = FontId.VT323).savePair().copy(font = FontId.ORBITRON, body = FontId.SHARE).savePair()
        assertEquals(listOf(FontId.ORBITRON to FontId.SHARE, FontId.DOTO to FontId.VT323), b.fontPairs)
        assertEquals(listOf(FontId.DOTO to FontId.VT323), b.dropPair(FontId.ORBITRON to FontId.SHARE).fontPairs)
    }
}
