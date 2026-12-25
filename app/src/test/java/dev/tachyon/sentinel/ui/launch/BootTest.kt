package dev.tachyon.sentinel.ui.launch

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BootTest {
    @Test fun theStartUpFitsTheCalmerWindow() {
        assertTrue(BOOT_MS in 1500..1900)
        assertTrue(bootTotalMs() in 1800..2200)
        assertEquals(0f, bootProgress(0))
        assertTrue(bootProgress(900) > .4f)
        assertEquals(1f, bootProgress(BOOT_MS))
        assertEquals(1f, bootProgress(99_999))
    }

    @Test fun statusLineNamesTheSignals() {
        assertEquals("CORE · SENSORS · SIGNALS 03 · OK", bootStatus(3))
    }
}
