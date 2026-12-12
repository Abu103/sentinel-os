package dev.tachyon.sentinel.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WeatherTest {
    private val json = """{"current":{"temperature_2m":23.6,"weather_code":61,"wind_speed_10m":12.4},
        "daily":{"temperature_2m_max":[27.1],"temperature_2m_min":[18.2],"precipitation_probability_max":[70]}}"""

    @Test fun parsesOpenMeteoIntoRoundedValues() {
        assertEquals(Weather(24, "RAIN", 12, 27, 18, 70), parseWeather(json))
    }

    @Test fun weatherCodesBecomePlainWords() {
        assertEquals("CLEAR", condition(0)); assertEquals("CLOUDY", condition(3)); assertEquals("FOG", condition(45))
        assertEquals("DRIZZLE", condition(53)); assertEquals("SNOW", condition(73)); assertEquals("STORM", condition(95))
    }

    @Test fun fahrenheitAsksForImperialUnits() {
        val url = forecastUrl(-23.5, -46.6, WxUnit.F)
        assertTrue("latitude=-23.5" in url && "temperature_unit=fahrenheit" in url && "wind_speed_unit=mph" in url)
        assertTrue("fahrenheit" !in forecastUrl(-23.5, -46.6, WxUnit.C))
    }

    @Test fun sourcePicksTheModel() {
        assertTrue("models=gfs_seamless" in forecastUrl(1.0, 2.0, WxUnit.C, WxSource.GFS))
        assertTrue("models=" !in forecastUrl(1.0, 2.0, WxUnit.C, WxSource.BEST))
    }

    @Test fun agreementIsTheShareOfModelsSeeingTheSameSky() {
        val json = """{"current":{"weather_code_ecmwf_ifs025":61,"weather_code_gfs_seamless":63,"weather_code_icon_seamless":3,"weather_code_meteofrance_seamless":80}}"""
        assertEquals(75, agreement(json, "RAIN"))
        assertEquals(null, agreement("""{"current":{}}""", "RAIN"))
    }

    @Test fun geocodingFindsTheFirstPlace() {
        assertEquals(Triple(-23.55, -46.63, "SÃO PAULO"), parsePlace("""{"results":[{"name":"São Paulo","latitude":-23.55,"longitude":-46.63}]}"""))
        assertEquals(null, parsePlace("""{"generationtime_ms":0.5}"""))
    }

    // a reply missing a part gives no weather instead of a crash
    @Test fun partialRepliesGiveNothing() {
        assertEquals(null, parseWeather("""{"current":{"temperature_2m":20}}"""))
        assertEquals(null, parsePlace("""{"results":[]}"""))
        assertEquals(null, parsePlace("""{"results":[{"latitude":1,"longitude":2}]}"""))
        assertEquals(null, agreement("{}", "RAIN"))
    }
}
