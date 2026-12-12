package dev.tachyon.sentinel.system

import dev.tachyon.sentinel.View
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SoundsTest {
    @Test fun eachMoveBetweenScreensHasItsSound() {
        assertEquals(Cue.OPEN, cueFor(View.HOME, View.INDEX))
        assertEquals(Cue.OPEN, cueFor(View.INDEX, View.SETTINGS))
        assertEquals(Cue.CLOSE, cueFor(View.SETTINGS, View.HOME))
        assertEquals(Cue.LAUNCH, cueFor(View.INDEX, View.LAUNCH))
        assertNull(cueFor(View.LAUNCH, View.HOME))
        assertNull(cueFor(View.HOME, View.HOME))
    }
}
