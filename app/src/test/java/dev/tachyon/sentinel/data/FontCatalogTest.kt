package dev.tachyon.sentinel.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FontCatalogTest {
    @Test fun everyBuiltInFontIsListedOnce() {
        assertEquals(FontId.entries - FontId.CUSTOM, fontCatalog.map { it.id }.sorted())
        assertEquals(fontCatalog.size, fontCatalog.map { it.name }.toSet().size)
    }

    @Test fun groupsComeInPageOrder() {
        assertEquals(FontKind.entries, fontGroups(clock = true).keys.toList())
        assertEquals(FontKind.entries - FontKind.TECH, fontGroups(clock = false).keys.toList())
    }

    // wide display fonts and the dotted ones stay on the clock; the terminal monos stay on labels
    @Test fun eachSlotGetsItsOwnFonts() {
        val clock = fontGroups(true).values.flatten().map { it.id }; val text = fontGroups(false).values.flatten().map { it.id }
        assertTrue(FontId.MICHROMA in clock && FontId.DOTO in clock && FontId.NUNITO in clock)
        assertFalse(FontId.MICHROMA in text || FontId.DOTO in text || FontId.MAJOR in text)
        assertTrue(FontId.SHARE in text && FontId.VT323 in text && FontId.GEISTMONO in text)
        assertFalse(FontId.SHARE in clock || FontId.VT323 in clock)
        assertEquals(27, fontCatalog.count { it.new })
    }

    @Test fun labelsNameTheFont() {
        assertEquals("M PLUS ROUNDED", fontLabel(FontId.MPLUS))
        assertEquals("YOUR FONT", fontLabel(FontId.CUSTOM))
    }
}
