package dev.tachyon.sentinel.data

import kotlin.test.Test
import kotlin.test.assertEquals

class IconHueTest {
    private fun px(rgb: Int, alpha: Int = 255) = (alpha shl 24) or rgb
    private fun icon(vararg runs: Pair<Int, Int>) = runs.flatMap { (c, n) -> List(n) { c } }.toIntArray()

    @Test fun anIconFilesUnderItsMainColor() {
        assertEquals(IconHue.RED, hueOf(icon(px(0xE53935) to 60, px(0xFFFFFF) to 40)))
        assertEquals(IconHue.BLUE, hueOf(icon(px(0x1E88E5) to 80)))
        assertEquals(IconHue.GREEN, hueOf(icon(px(0x43A047) to 50, px(0x1E88E5) to 20)))
        assertEquals(IconHue.YELLOW, hueOf(icon(px(0xFDD835) to 50)))
        assertEquals(IconHue.PURPLE, hueOf(icon(px(0x8E24AA) to 50)))
    }

    @Test fun greyAndBlackIconsAreMono() {
        assertEquals(IconHue.MONO, hueOf(icon(px(0x000000) to 50, px(0xFFFFFF) to 50)))
        assertEquals(IconHue.MONO, hueOf(icon(px(0x808080) to 90, px(0xE53935) to 5)))
    }

    @Test fun seeThroughPixelsDontCount() {
        assertEquals(IconHue.TEAL, hueOf(icon(px(0xE53935, 0) to 90, px(0x00A99D) to 20)))
        assertEquals(IconHue.MONO, hueOf(IntArray(0)))
    }
}
