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

    @Test fun uvComesAlongWhenTheModelHasIt() {
        val w = parseWeather(json.replace("\"wind_speed_10m\":12.4", "\"wind_speed_10m\":12.4,\"uv_index\":6.6").replace("\"precipitation_probability_max\":[70]", "\"precipitation_probability_max\":[70],\"uv_index_max\":[9.2]"))!!
        assertEquals(7, w.uv); assertEquals(9, w.uvMax); assertEquals("HIGH", uvWord(7))
        assertEquals(null, parseWeather(json.replace("12.4", "12.4,\"uv_index\":null"))!!.uv)
    }

    @Test fun airReadsTheUsIndex() {
        assertEquals(Air(42, 8, 15, 61, 12), parseAir("""{"current":{"us_aqi":42,"pm2_5":8.1,"pm10":15.2,"ozone":61,"nitrogen_dioxide":11.9}}"""))
        assertEquals(null, parseAir("""{"current":{"us_aqi":null}}"""))
        assertEquals("GOOD", airWord(42)); assertEquals("UNHEALTHY", airWord(180))
    }

    @Test fun thePlaceIsTheFirstNameThatSaysSomething() {
        assertEquals("OLINDA", placeName(null, " ", "Olinda", "Pernambuco")); assertEquals("LOCAL", placeName(null, ""))
    }

    // a reply missing a part gives no weather instead of a crash
    @Test fun partialRepliesGiveNothing() {
        assertEquals(null, parseWeather("""{"current":{"temperature_2m":20}}"""))
        assertEquals(null, parsePlace("""{"results":[]}"""))
        assertEquals(null, parsePlace("""{"results":[{"latitude":1,"longitude":2}]}"""))
        assertEquals(null, agreement("{}", "RAIN"))
    }

    @Test fun modelTempsReadEachSourceAndSkipGaps() {
        val json = """{"current":{"temperature_2m_best_match":24.4,"temperature_2m_ecmwf_ifs025":23.6,"temperature_2m_gfs_seamless":null,"temperature_2m_jma_seamless":21.2}}"""
        assertEquals(mapOf(WxSource.BEST to 24, WxSource.ECMWF to 24, WxSource.JMA to 21), modelTemps(json))
        assertEquals(emptyMap(), modelTemps("nope"))
        assertTrue(modelsUrl(1.0, 2.0, WxUnit.F).let { "best_match,ecmwf_ifs025" in it && "fahrenheit" in it })
        // one model asked on its own answers without the suffix
        assertEquals(19, currentTemp("""{"current":{"time":"2026-12-23T10:00","temperature_2m":18.6}}"""))
        assertEquals(null, currentTemp("""{"error":true,"reason":"bad model"}"""))
        assertTrue(modelUrl(1.0, 2.0, WxUnit.C, "ukmo_seamless").endsWith("models=ukmo_seamless"))
    }

    @Test fun theWeekComesWithItsSkies() {
        val w = parseWeather("""{"current":{"temperature_2m":20,"weather_code":0,"wind_speed_10m":5,"apparent_temperature":21.6,"relative_humidity_2m":64,"wind_direction_10m":200},
            "daily":{"temperature_2m_max":[27.1,25],"temperature_2m_min":[18.2,17],"precipitation_probability_max":[70,null],"weather_code":[61,3]}}""")!!
        assertEquals(listOf(Day(18, 27, 70, "RAIN"), Day(17, 25, 0, "CLOUDY")), w.days)
        assertEquals(22, w.feels); assertEquals(64, w.humidity); assertEquals(200, w.windFrom)
        assertTrue(forecastUrl(1.0, 2.0, WxUnit.C, WxSource.BEST).contains("forecast_days=7"))
    }

    @Test fun windComesFromACompassPoint() {
        assertEquals("N", compass(0)); assertEquals("N", compass(350)); assertEquals("SW", compass(225)); assertEquals("E", compass(95))
    }
}
