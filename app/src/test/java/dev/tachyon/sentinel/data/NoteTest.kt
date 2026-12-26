package dev.tachyon.sentinel.data

import kotlin.test.Test
import kotlin.test.assertEquals

class NoteTest {
    @Test fun trimsTheHomeNote() {
        assertEquals("buy milk", homeNote("  buy milk  "))
    }

    @Test fun keepsOnlyTheFirstLine() {
        assertEquals("first", homeNote("first\nsecond"))
        assertEquals("first", homeNote("  first\nsecond"))
    }

    @Test fun cutsAtSixtyCharacters() {
        assertEquals(60, homeNote("a".repeat(80)).length)
        assertEquals("a".repeat(60), homeNote("a".repeat(80)))
    }

    @Test fun emptyStaysEmpty() {
        assertEquals("", homeNote(""))
        assertEquals("", homeNote("   \n  "))
    }
}
