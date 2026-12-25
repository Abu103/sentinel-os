package dev.tachyon.sentinel.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ClassicLayoutTest {
    private val apps = (1..20).map { "a$it" }
    private val pages = defaultPages(apps)

    @Test fun theFirstPagesFillLikeBefore() {
        assertEquals(6, rowsUsed(pages.tiles(0)))
        assertEquals(4, rowsUsed(pages.tiles(1)))
        // four apps sit beside next events, in the gap the 2 × 2 widget leaves
        assertEquals(listOf(4 to 2, 4 to 3, 5 to 2, 5 to 3), pack(pages.tiles(0)).takeLast(4))
    }

    @Test fun aWidgetResizesWithinItsBoundsAndThePage() {
        val small = pages.resize(0, 0, 2, 1, 7)
        assertEquals("w:CLOCK@2x1", small[0][0])
        assertEquals(5, rowsUsed(small.tiles(0)))
        assertEquals(pages, pages.resize(0, 0, 4, 4, 7))
        assertEquals("w:CLOCK@2x1", pages.resize(0, 0, 1, 0, 7)[0][0])
        // apps don't resize
        assertEquals(pages, pages.resize(0, 1, 4, 2, 7))
    }

    @Test fun appsGoOnAndComeOffAndOverflowToTheNextPage() {
        val more = pages.toggleApp(0, "zz", 7)
        assertTrue("zz" in more[0])
        assertEquals(pages, more.toggleApp(0, "zz", 7))
        assertTrue("zz" in pages.toggleApp(0, "zz", 6)[1])
        assertEquals(3, pages.toggleApp(1, "zz", 4).size)
    }

    @Test fun spotsSwapAcrossPagesAndEmptyPagesGo() {
        val sw = pages.swap(0 to 0, 1 to 0)
        assertEquals("w:POWER@2x1", sw[0][0]); assertEquals("w:CLOCK@4x2", sw[1][0])
        assertEquals(listOf(emptyList<String>()), listOf(listOf("a1")).takeOff(0, 0))
        assertEquals(1, listOf(listOf("a1"), listOf("a2")).takeOff(1, 0).size)
    }

    @Test fun savedSpotsReadBack() {
        assertNull(Tile.parse("w:NOPE@2x2"))
        assertEquals(Tile(widget = Widget.CLOCK, cols = 4, rows = 1), Tile.parse("w:CLOCK@9x0"))
        assertEquals("pkg/.Main#0", Tile.parse("pkg/.Main#0")?.app)
        assertEquals(listOf(listOf("w:PLAYER@4x1", "a1")), listOf(listOf("w:PLAYER@4x1", "gone", "a1")).shown(setOf("a1")))
    }
}
