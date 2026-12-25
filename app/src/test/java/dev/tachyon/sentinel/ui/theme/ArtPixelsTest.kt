package dev.tachyon.sentinel.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ArtPixelsTest {
    @Test fun solidVividColourBecomesTheAccent() {
        val c = pickArtAccent(intArrayOf(0xFF1E50DC.toInt()))!!
        assertEquals(.118f, c.red, .01f)
        assertEquals(.314f, c.green, .01f)
        assertEquals(.863f, c.blue, .01f)
    }

    @Test fun theMostVividBrightPixelWins() {
        val c = pickArtAccent(intArrayOf(0xFF202020.toInt(), 0xFF808080.toInt(), 0xFFD03020.toInt(), 0xFF3050D0.toInt()))!!
        assertTrue(c.red > c.blue)
    }

    @Test fun greyBlackAndFaintArtFallBack() {
        assertNull(pickArtAccent(intArrayOf(0xFF808080.toInt(), 0xFF000000.toInt(), 0xFFFFFFFF.toInt())))
        assertNull(pickArtAccent(intArrayOf(0x00FF0000)))
        assertNull(pickArtAccent(intArrayOf(0xFF202840.toInt())))
    }

    @Test fun accentIsMadeReadableOnTheGround() {
        val bg = DarkTokens.bg; val out = readableOnBg(Color(0xFF101060), bg)
        assertTrue(contrast(out, bg) >= 3.0)
        val lightOut = readableOnBg(Color(0xFFF0E0A0), LightTokens.bg)
        assertTrue(contrast(lightOut, LightTokens.bg) >= 3.0)
    }
}
