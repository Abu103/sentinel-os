package dev.tachyon.sentinel.ui.home

import kotlin.test.Test
import kotlin.test.assertEquals

class WordGridTest {
    @Test fun theGridSpellsTheTimeToTheFiveMinutesBelow() {
        // 14:12 → IT IS TEN PAST TWO
        assertEquals(setOf(0, 1, 3, 4, 38, 39, 40, 44, 45, 46, 47, 74, 75, 76), gridLit(14, 12))
        // 09:00 → IT IS NINE O'CLOCK
        assertEquals(setOf(0, 1, 3, 4, 51, 52, 53, 54, 104, 105, 106, 107, 108, 109), gridLit(9, 0))
        // 11:47 → IT IS QUARTER TO TWELVE
        assertEquals(setOf(0, 1, 3, 4) + (13..19) + setOf(42, 43) + (93..98), gridLit(11, 47))
    }
}
