package dev.tachyon.sentinel.data

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ExtrasTest {
    private val h = 3_600_000L

    @Test fun timeLeftNeedsTwentyMinutesAndADrop() {
        assertNull(drainRate(listOf(0L to 80, 10 * 60_000L to 78))) // too soon
        assertNull(drainRate(listOf(0L to 80, h to 79))) // too little drop
        assertEquals(10f, drainRate(listOf(0L to 80, h to 75, 2 * h to 60)))
        assertEquals(360L, minutesLeft(60, 10f))
        assertEquals("6H 05M", spanText(365)); assertEquals("45M", spanText(45))
    }

    @Test fun countdownCountsDays() {
        val today = LocalDate.of(2026, 12, 13)
        assertEquals("243 DAYS", countText("2027-08-13", today)); assertEquals("1 DAY", countText("2026-12-14", today))
        assertEquals("TODAY", countText("2026-12-13", today)); assertEquals("DONE", countText("2026-12-01", today)); assertEquals("--", countText("soon", today))
    }

    @Test fun theSunRisesCrossesAndSets() {
        assertEquals("RISE", sunState(5 * h, 6 * h, 18 * h).label)
        val noon = sunState(12 * h, 6 * h, 18 * h); assertEquals("SET", noon.label); assertEquals(.5f, noon.day)
        assertEquals(30 * h, sunState(20 * h, 6 * h, 18 * h).at) // after sunset: tomorrow's sunrise
    }

    @Test fun dataReadsInGbMbAndKb() {
        assertEquals("6.4 GB", dataText(6_400_000_000)); assertEquals("850 MB", dataText(850_000_000)); assertEquals("12 KB", dataText(12_000))
    }

    @Test fun gearGetsItsWordAndTelephonyIsNotGear() {
        assertEquals("SPEAKER", gearWord(android.media.AudioDeviceInfo.TYPE_BUILTIN_SPEAKER))
        assertEquals("HEADPHONES", gearWord(android.media.AudioDeviceInfo.TYPE_WIRED_HEADSET))
        assertEquals("BLUETOOTH", gearWord(android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP))
        assertEquals("HDMI", gearWord(android.media.AudioDeviceInfo.TYPE_HDMI_EARC))
        assertEquals("DEVICE", gearWord(99)) // anything rarer stays DEVICE
        val telephony = android.media.AudioDeviceInfo.TYPE_TELEPHONY
        assertEquals("SPEAKER", gearOf(listOf(telephony, android.media.AudioDeviceInfo.TYPE_BUILTIN_SPEAKER)))
        assertEquals("--", gearOf(listOf(telephony))); assertEquals("--", gearOf(emptyList()))
    }

    @Test fun rainSoonFindsTheFirstWetSlotAhead() {
        val slots = listOf(h to 10, h + 15 * 60_000 to 40, h + 30 * 60_000 to 80, h + 45 * 60_000 to 90)
        assertEquals(30L to 80, rainSoon(slots, h, raining = false))
        assertNull(rainSoon(slots, h, raining = true))
        assertNull(rainSoon(listOf(5 * h to 90), h, raining = false)) // more than three hours away
        assertTrue(isRaining("DRIZZLE") && !isRaining("CLOUDY"))
    }

    @Test fun weatherReadsSunAndRainSlots() {
        val json = """{"utc_offset_seconds":-10800,"current":{"temperature_2m":20,"weather_code":3,"wind_speed_10m":9},
            "daily":{"temperature_2m_max":[29],"temperature_2m_min":[20],"precipitation_probability_max":[70],"sunrise":["2026-12-13T05:10"],"sunset":["2026-12-13T18:40"]},
            "minutely_15":{"time":["2026-12-13T14:00","2026-12-13T14:15"],"precipitation_probability":[20,75]}}"""
        val w = parseWeather(json)!!
        assertEquals(java.time.Instant.parse("2026-12-13T08:10:00Z").toEpochMilli(), w.sunrise)
        assertEquals(listOf(20, 75), w.rainSlots.map { it.second })
        assertEquals(java.time.Instant.parse("2026-12-13T17:15:00Z").toEpochMilli(), w.rainSlots[1].first)
    }

    @Test fun feedbackPrefillsVersionAndPhone() {
        val url = feedbackUrl("1.2.0-beta.240", "Pixel 8", "15")
        assertTrue(url.startsWith("https://github.com/Tachyon-os/sentinel-os/issues/new?body="))
        assertTrue(java.net.URLDecoder.decode(url.substringAfter("body="), "UTF-8").contains("1.2.0-beta.240") && "Pixel%208" in url)
    }

    @Test fun monthIsWholeWeeksFromMonday() {
        val dec = monthDates(java.time.YearMonth.of(2026, 12)) // 1 December 2026 is a Tuesday
        assertEquals(LocalDate.of(2026, 11, 30), dec.first()); assertEquals(LocalDate.of(2027, 1, 3), dec.last())
        assertEquals(0, dec.size % 7)
    }

    @Test fun calendarsAreCountedForTheMonth() {
        val d = LocalDate.of(2026, 12, 13)
        val e = listOf(CalEvent(d, 0, "Gym", "GYM", 1), CalEvent(d, 0, "Run", "GYM", 1), CalEvent(d, 0, "Ship", "WORK", 2), CalEvent(d.plusMonths(1), 0, "Later", "WORK", 2))
        assertEquals(listOf(Triple("GYM", 1, 2), Triple("WORK", 2, 1)), calendarsIn(e, java.time.YearMonth.of(2026, 12)))
    }

    @Test fun upNextIsTheItemAfterTheActiveOne() {
        val q = listOf(1L to "A SIDE", 2L to "B SIDE", 3L to "C SIDE")
        assertEquals("B SIDE", upNext(q, 1)); assertEquals("", upNext(q, 3)); assertEquals("", upNext(q, 9)); assertEquals("", upNext(emptyList(), 1))
    }

    @Test fun sleepTimerEnds() {
        assertEquals(null, sleepAt(0, 1000, 5000)); assertEquals(1000 + 15 * 60_000L, sleepAt(15, 1000, null))
        assertEquals(6000L, sleepAt(-1, 1000, 5000)); assertEquals(null, sleepAt(-1, 1000, null))
    }

    @Test fun swipingTheIndexFlipsFavorites() {
        assertEquals(true, swipeFav(-80f, false)); assertEquals(false, swipeFav(80f, true))
        assertEquals(null, swipeFav(-30f, false)); assertEquals(null, swipeFav(-80f, true)); assertEquals(null, swipeFav(80f, false))
    }

    @Test fun theNowLineGoesBeforeTheNextPlan() {
        val d = LocalDate.of(2026, 12, 19); fun e(at: Long, allDay: Boolean = false) = CalEvent(d, at, "x", "WORK", 0, allDay)
        val plans = listOf(e(0, allDay = true), e(100), e(200), e(300))
        assertEquals(2, nowIndex(plans, 150)); assertEquals(1, nowIndex(plans, 50)); assertEquals(4, nowIndex(plans, 400))
    }

    @Test fun cardsShowTheTimeSpan() {
        val d = LocalDate.of(2026, 12, 19); val clock = { ms: Long -> "T$ms" }
        assertEquals("T10 – T20", planTime(CalEvent(d, 10, "x", "W", 0, end = 20), clock))
        assertEquals("T10", planTime(CalEvent(d, 10, "x", "W", 0), clock))
        assertEquals("ALL DAY", planTime(CalEvent(d, 10, "x", "W", 0, allDay = true, end = 99), clock))
    }
}
