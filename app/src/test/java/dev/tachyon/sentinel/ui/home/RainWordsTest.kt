package dev.tachyon.sentinel.ui.home

import kotlin.test.Test
import kotlin.test.assertEquals

class RainWordsTest {
    @Test fun rainSoonSaysWhenAndHowLong() {
        assertEquals("NO RAIN IN THE NEXT 3 H", rainWords(List(12) { 0 }))
        assertEquals("A CHANCE OF RAIN, LIGHT", rainWords(listOf(0, 30, 10)))
        assertEquals("RAIN IN 30 MIN · ABOUT 45 MIN", rainWords(listOf(0, 10, 60, 80, 55, 20)))
        assertEquals("RAIN NOW · ABOUT 1 H", rainWords(listOf(90, 90, 70, 50, 0)))
        assertEquals("NO RAIN IN THE NEXT 3 H", rainWords(emptyList()))
    }
}
