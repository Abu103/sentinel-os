package dev.tachyon.sentinel.data

import dev.tachyon.sentinel.ui.home.Gesture
import dev.tachyon.sentinel.ui.home.multiFor
import org.junit.Assert.assertEquals
import org.junit.Test

class PatternTest {
    private val white = 0xFFFFFFFF.toInt(); private val black = 0xFF000000.toInt()
    private val ink = 1; private val bg = 2

    @Test fun offKeepsThePhoto() { val px = IntArray(4) { white }; assertEquals(px, patternize(px, 2, 2, PhotoPattern.OFF, ink, bg)) }

    @Test fun brightCellsGetBigDotsAndDarkOnesNone() {
        val px = IntArray(24 * 12) { if (it % 24 < 12) white else black }
        val out = patternize(px, 24, 12, PhotoPattern.DOTS, ink, bg)
        assertEquals(ink, out[6 * 24 + 6]); assertEquals(bg, out[6 * 24 + 18]); assertEquals(bg, out[0])
    }

    @Test fun linesGrowWithBrightness() {
        val out = patternize(IntArray(12 * 12) { white }, 12, 12, PhotoPattern.LINES, ink, bg)
        assertEquals(12 * 12, out.count { it == ink })
        assertEquals(0, patternize(IntArray(144) { black }, 12, 12, PhotoPattern.LINES, ink, bg).count { it == ink })
    }

    @Test fun ditherMixesAGrey() {
        val grey = 0xFF808080.toInt()
        val n = patternize(IntArray(16 * 16) { grey }, 16, 16, PhotoPattern.DITHER, ink, bg, cell = 4).count { it == ink }
        assertEquals(128, n)
    }

    @Test fun twoFingersMakePinchesAndSwipes() {
        assertEquals(Gesture.PINCH, multiFor(200f, 120f, 0f))
        assertEquals(null, multiFor(80f, 50f, 0f)) // too small a pinch
        assertEquals(Gesture.TWO_DOWN, multiFor(150f, 150f, 70f))
        assertEquals(null, multiFor(150f, 150f, 30f))
    }

    private fun sig(k: String, pkg: String) = Signal(k, pkg, 0, k, "", 1, ongoing = false, summary = false)

    @Test fun signalsFoldByApp() {
        val list = listOf(sig("a1", "chat"), sig("m1", "mail"), sig("a2", "chat"))
        assertEquals(listOf("group:chat/0", "m1"), signalRows(list, emptySet(), true).map { it.key })
        assertEquals(listOf("group:chat/0", "a1", "a2", "m1"), signalRows(list, setOf("chat/0"), true).map { it.key })
        assertEquals(listOf("a1", "m1", "a2"), signalRows(list, emptySet(), false).map { it.key })
    }
}
