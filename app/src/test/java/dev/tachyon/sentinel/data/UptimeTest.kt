package dev.tachyon.sentinel.data

import kotlin.test.Test
import kotlin.test.assertEquals

class UptimeTest {
    @Test fun formatsDaysHoursAndMinutes() {
        assertEquals("0M", uptimeText(0))
        assertEquals("42M", uptimeText(42 * 60_000L))
        assertEquals("5H 20M", uptimeText((5 * 60 + 20) * 60_000L))
        assertEquals("3D 4H", uptimeText((3 * 24 + 4) * 3_600_000L + 17 * 60_000L))
    }
}
