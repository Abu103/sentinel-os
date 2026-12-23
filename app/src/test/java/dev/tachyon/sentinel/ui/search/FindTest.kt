package dev.tachyon.sentinel.ui.search

import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.AppShortcut
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.dockApps
import dev.tachyon.sentinel.data.togglePrivate
import dev.tachyon.sentinel.data.unitCount
import dev.tachyon.sentinel.data.visibleApps
import dev.tachyon.sentinel.ui.home.standbyOn
import dev.tachyon.sentinel.ui.home.standbyRed
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FindTest {
    private val camera = AppEntry("pkg.camera/.Main#0", "pkg.camera", "Camera", 0)
    private val calendar = AppEntry("pkg.calendar/.Main#0", "pkg.calendar", "Calendar", 0)
    private val wallet = AppEntry("pkg.wallet/.Main#0", "pkg.wallet", "Wallet", 0)
    private val apps = listOf(camera, calendar, wallet)

    @Test fun searchFindsUnitsActionsSettingsAndMath() {
        val f = find("ca", apps, Settings(), mapOf(calendar.key to 9), listOf(camera to AppShortcut("selfie", "SELFIE")), emptyList())
        assertEquals(listOf(calendar, camera), f.units) // both start with the words; the most used first
        assertEquals(1, f.cuts.size)
        assertNull(f.math)
        assertEquals("100", find("12*8+4", apps, Settings(), emptyMap(), emptyList(), emptyList()).math)
        assertTrue("DISPLAY" in find("display", apps, Settings(), emptyMap(), emptyList(), emptyList()).sections)
    }

    @Test fun privateUnitsStayOutOfEverything() {
        val s = Settings(dock = listOf(wallet.key, camera.key)).togglePrivate(wallet.key)
        assertEquals(listOf(wallet.key), s.privateApps)
        assertTrue(find("wal", apps, s, emptyMap(), listOf(wallet to AppShortcut("pay", "PAY")), emptyList()).let { it.units.isEmpty() && it.cuts.isEmpty() })
        assertFalse(wallet in visibleApps(apps, s, "", unlocked = true, emptyMap()))
        assertEquals(listOf(camera), dockApps(apps, s))
        assertEquals(2, unitCount(apps, s))
        assertTrue(s.togglePrivate(wallet.key).privateApps.isEmpty())
    }

    @Test fun standbyNeedsChargingSidewaysAndTheOption() {
        assertTrue(standbyOn(Settings(), charging = true, sideways = true))
        assertFalse(standbyOn(Settings(), charging = false, sideways = true))
        assertFalse(standbyOn(Settings(), charging = true, sideways = false))
        assertFalse(standbyOn(Settings(standby = false), charging = true, sideways = true))
        assertTrue(standbyRed(Settings(), 23)); assertTrue(standbyRed(Settings(), 5)); assertFalse(standbyRed(Settings(), 12)); assertFalse(standbyRed(Settings(standbyRed = false), 23))
    }
}
