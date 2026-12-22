package dev.tachyon.sentinel.data

import java.time.OffsetDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MetNorwayTest {
    // São Paulo, UTC−3; two forecast hours, 11:00 and 12:00 local
    private val met = """{"properties":{"timeseries":[
        {"time":"2026-12-22T14:00:00Z","data":{"instant":{"details":{"air_temperature":27.4,"wind_speed":3.0}},"next_1_hours":{"summary":{"symbol_code":"partlycloudy_day"}}}},
        {"time":"2026-12-22T15:00:00Z","data":{"instant":{"details":{"air_temperature":29.6,"wind_speed":4.0}},"next_1_hours":{"summary":{"symbol_code":"rainshowers_day"}}}}]}}"""
    private val base = Weather(24, "CLEAR", 10, 26, 18, 40, hourTemps = List(24) { 20 })
    private val now = OffsetDateTime.parse("2026-12-22T11:10:00-03:00").toInstant().toEpochMilli()

    @Test fun theTemperatureSkyAndWindComeFromMet() {
        val w = applyMet(base, met, -3 * 3600, now, fahrenheit = false)
        assertEquals(27, w.temp); assertEquals("CLOUDY", w.cond); assertEquals(11, w.wind)
    }

    @Test fun todaysHoursAndHighComeFromMetWhereItHasThem() {
        val w = applyMet(base, met, -3 * 3600, now, fahrenheit = false)
        assertEquals(27, w.hourTemps[11]); assertEquals(30, w.hourTemps[12]); assertEquals(20, w.hourTemps[13])
        assertEquals(30, w.hi); assertEquals(20, w.lo)
    }

    @Test fun rainAndTheSunStayAsTheyWere() = assertEquals(40, applyMet(base, met, -3 * 3600, now, false).rain)

    @Test fun fahrenheitConverts() = assertEquals(81, applyMet(base, met, -3 * 3600, now, fahrenheit = true).temp)

    @Test fun aBrokenAnswerLeavesTheWeatherAlone() = assertEquals(base, applyMet(base, "oops", 0, now, false))

    @Test fun symbolsBecomePlainWords() {
        assertEquals("CLEAR", metCondition("fair_night")); assertEquals("STORM", metCondition("heavyrainandthunder"))
        assertEquals("SNOW", metCondition("lightsleet")); assertEquals("FOG", metCondition("fog"))
    }

    @Test fun theUrlKeepsFourDecimals() = assertTrue(metUrl(-23.550520, -46.633308).endsWith("lat=-23.5505&lon=-46.6333"))
}
