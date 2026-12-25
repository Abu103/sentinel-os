package dev.tachyon.sentinel.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReadoutInfoTest {
    @Test fun everyReadoutSaysWhatItShows() {
        assertTrue(Readout.entries.all { readoutInfo(it).second.isNotBlank() })
        assertEquals(ReadoutGroup.OUTSIDE, readoutInfo(Readout.HDG).first)
        assertEquals(setOf(ReadoutGroup.DEVICE, ReadoutGroup.YOU, ReadoutGroup.OUTSIDE), Readout.entries.map { readoutInfo(it).first }.toSet())
    }

    @Test fun pickingAUsedReadoutSwapsTheSlots() {
        val s = listOf(Readout.PWR, Readout.NOTIF, Readout.WX)
        assertEquals(listOf(Readout.PWR, Readout.HDG, Readout.WX), pickSlot(s, 1, Readout.HDG))
        assertEquals(listOf(Readout.WX, Readout.NOTIF, Readout.PWR), pickSlot(s, 0, Readout.WX))
        assertEquals(s, pickSlot(s, 2, Readout.WX))
    }

    @Test fun percentValueReadsPercentagesOnly() {
        assertEquals(.84f, percentValue("84%"))
        assertEquals(0f, percentValue("0%"))
        assertEquals(1f, percentValue("100%"))
        assertEquals(1f, percentValue("240%"))
        assertEquals(null, percentValue("6H 05M"))
        assertEquals(null, percentValue("--"))
        assertEquals(null, percentValue(""))
    }
}
