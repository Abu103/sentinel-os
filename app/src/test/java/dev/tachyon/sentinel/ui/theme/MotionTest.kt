package dev.tachyon.sentinel.ui.theme

import dev.tachyon.sentinel.data.Feel
import dev.tachyon.sentinel.data.Settings
import kotlin.test.Test
import kotlin.test.assertEquals

class MotionTest {
    @Test fun feelScalesMotionDurations() {
        assertEquals(.75f, feelScale(Feel.SNAPPY))
        assertEquals(1f, feelScale(Feel.SMOOTH))
        assertEquals(1.35f, feelScale(Feel.CALM))
        assertEquals(165, feelMs(220, Feel.SNAPPY))
        assertEquals(220, feelMs(220, Feel.SMOOTH))
        assertEquals(297, feelMs(220, Feel.CALM))
        assertEquals(0, feelMs(0, Feel.CALM))
        assertEquals(Feel.SMOOTH, Settings().feel)
    }
}
