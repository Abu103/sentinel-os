package dev.tachyon.sentinel.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CheckupTest {
    @Test fun batteryTipsFollowLevelAndCharging() {
        assertEquals("CHARGING · UNPLUG ONCE IT'S FULL", batteryTip(80, charging = true))
        assertEquals("NO READING YET", batteryTip(null, charging = false))
        assertEquals("LOW · PLUG IT IN SOON", batteryTip(12, charging = false))
        assertEquals("PLENTY LEFT · TOP UP OVERNIGHT", batteryTip(90, charging = false))
        assertEquals("IN GOOD SHAPE · KEEP IT BETWEEN 20 AND 80", batteryTip(55, charging = false))
    }

    @Test fun storageTipsFollowUsedPercent() {
        assertEquals("ALMOST FULL · CLEAR SOME SPACE", storageTip(92))
        assertEquals("GETTING FULL · REMOVE OLD BACKUPS", storageTip(80))
        assertEquals("ROOM TO SPARE", storageTip(40))
    }

    @Test fun updateTipsSayOffAvailableOrUpToDate() {
        assertEquals("UPDATE CHECK IS OFF · TURN IT ON IN SYSTEM", updateTip("v1.4.0", enabled = false))
        assertEquals("UPDATE 1.4.0 IS OUT · SEE WHAT'S NEW IN SIGNALS", updateTip("v1.4.0", enabled = true))
        assertEquals("UP TO DATE", updateTip(null, enabled = true))
    }

    @Test fun temperatureTipsFollowHeat() {
        assertEquals("NO READING YET", temperatureTip(null))
        assertEquals("HOT · TAKE IT OFF THE CHARGER OR OUT OF THE SUN", temperatureTip(41f))
        assertEquals("WARM · LET IT COOL DOWN", temperatureTip(36f))
        assertEquals("COOL AND NORMAL", temperatureTip(30f))
    }

    @Test fun checkupRowsFlagWhatWantsAttention() {
        val rows = checkupRows(level = 12, charging = false, tempC = 41.4f, storageUsed = 93, version = "1.3.0", available = "v1.4.0", updatesEnabled = true)
        assertEquals(listOf("BATTERY", "STORAGE", "UPDATES", "TEMPERATURE"), rows.map { it.area })
        assertEquals("12%", rows[0].value)
        assertEquals("93%", rows[1].value)
        assertEquals("v1.3.0 → 1.4.0", rows[2].value)
        assertEquals("41°", rows[3].value)
        assertTrue(rows.all { it.warn })
    }

    @Test fun aHealthyPhoneHasNothingToCheck() {
        val rows = checkupRows(level = 60, charging = true, tempC = 30f, storageUsed = 40, version = "1.3.0", available = null, updatesEnabled = true)
        assertEquals("60% · CHARGING", rows[0].value)
        assertEquals("v1.3.0", rows[2].value)
        assertTrue(rows.none { it.warn })
        assertFalse(rows[0].warn)
        assertEquals("--", checkupRows(null, false, null, 0, "1.3.0", null, false)[0].value)
    }
}
