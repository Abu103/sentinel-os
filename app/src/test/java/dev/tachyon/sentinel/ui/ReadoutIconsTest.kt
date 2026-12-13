package dev.tachyon.sentinel.ui

import dev.tachyon.sentinel.data.Readout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadoutIconsTest {
    @Test fun everyReadoutHasAnIcon() = Readout.entries.forEach { assertTrue(it.name, readoutIcon(it).first() in "Mm") }

    @Test fun iconsFollowWhatIsHappening() {
        assertEquals(Lucide.BATTERY_CHARGING, readoutIcon(Readout.PWR, charging = true))
        assertEquals(Lucide.BATTERY, readoutIcon(Readout.PWR))
        assertEquals(Lucide.BELL_DOT, readoutIcon(Readout.NOTIF, alert = true))
        assertEquals(Lucide.STORM, readoutIcon(Readout.WX, sky = "STORM"))
        assertEquals(Lucide.CLOUD, readoutIcon(Readout.WX, sky = null))
    }
}
