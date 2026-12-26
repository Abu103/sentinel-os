package dev.tachyon.sentinel.ui.theme

import dev.tachyon.sentinel.data.MotionFeel
import dev.tachyon.sentinel.data.Settings
import kotlin.test.Test
import kotlin.test.assertEquals

class MotionTest {
    @Test fun feelScalesMotionDurations() {
        val before = Feel.k
        try {
            Feel.k = MotionFeel.SNAPPY.k; assertEquals((220 * MotionFeel.SNAPPY.k).toInt(), Feel.ms(220))
            Feel.k = MotionFeel.SMOOTH.k; assertEquals(220, Feel.ms(220))
            Feel.k = MotionFeel.CALM.k; assertEquals((220 * MotionFeel.CALM.k).toInt(), Feel.ms(220))
            assertEquals(0, Feel.ms(0))
        } finally { Feel.k = before }
        assertEquals(MotionFeel.SMOOTH, Settings().motionFeel)
    }
}
