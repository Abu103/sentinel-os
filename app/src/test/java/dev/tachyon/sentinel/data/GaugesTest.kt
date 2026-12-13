package dev.tachyon.sentinel.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GaugesTest {
    @Test fun fuelLightsAMarkPerTenthRoundingUp() {
        assertEquals(10, fuelLit(100)); assertEquals(8, fuelLit(72)); assertEquals(1, fuelLit(3)); assertEquals(0, fuelLit(0))
    }

    @Test fun theChargingSweepRunsFromTheChargeToFull() {
        assertEquals(5, sweepFill(5, 0f)); assertEquals(8, sweepFill(5, .5f)); assertEquals(10, sweepFill(5, .99f)); assertEquals(10, sweepFill(5, 1f))
        assertEquals(10, sweepFill(10, .5f)) // a full battery has nowhere to sweep
    }

    @Test fun headingReadsThreeDigitsAndAPoint() {
        assertEquals("000° N", headingText(359.7f))
        assertEquals("274° W", headingText(274f))
        assertEquals("045° NE", headingText(45f))
        assertEquals("NW", compassPoint(-30f))
    }

    @Test fun turningGoesTheShortWayRound() {
        assertEquals(5f, turnToward(350f, 20f, .5f), .01f)
        assertEquals(350f, turnToward(10f, 330f, .5f), .01f)
    }

    @Test fun nextEventCountsMinutesThenHoursThenDays() {
        val clock = { _: Long -> "14:30" }
        assertEquals("14:30 · TEAM SYNC · IN 25 MIN", nextEventText(NextEvent(25 * 60_000L, " Team sync "), 0, clock))
        assertEquals("14:30 · DENTIST · IN 3 H", nextEventText(NextEvent(200 * 60_000L, "Dentist"), 0, clock))
        assertEquals("14:30 · IN 2 D", nextEventText(NextEvent(3000 * 60_000L, ""), 0, clock))
        assertEquals("14:30 · STANDUP · NOW", nextEventText(NextEvent(0, "Standup"), 30_000, clock))
    }

    @Test fun blipsStayPutAndFadeAfterTheSweep() {
        assertEquals(blipSpot("com.whatsapp"), blipSpot("com.whatsapp"))
        val (bearing, range) = blipSpot("org.telegram")
        assertTrue(bearing in 0f..359f && range in 0.42f..0.92f)
        assertEquals(1f, blipGlow(90f, 90f), .001f)
        assertEquals(.75f, blipGlow(180f, 90f), .001f)
        assertEquals(.25f, blipGlow(0f, 90f), .001f)
    }
}
