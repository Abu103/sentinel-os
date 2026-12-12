package dev.tachyon.sentinel.system

import dev.tachyon.sentinel.View
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import dev.tachyon.sentinel.system.silentFilter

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

class SilentRunTest {
    private val all = android.app.NotificationManager.INTERRUPTION_FILTER_ALL
    private val priority = android.app.NotificationManager.INTERRUPTION_FILTER_PRIORITY

    @Test fun turnsDoNotDisturbOnAndUndoesOnlyItsOwn() {
        assertEquals(priority to true, silentFilter(all, on = true, ours = false))
        // DND already on by the user: leave it, and don't claim it
        assertEquals(null to false, silentFilter(priority, on = true, ours = false))
        assertEquals(all to false, silentFilter(priority, on = false, ours = true))
        assertEquals(null to false, silentFilter(priority, on = false, ours = false))
    }
}
