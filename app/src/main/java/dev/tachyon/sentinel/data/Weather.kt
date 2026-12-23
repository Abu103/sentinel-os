package dev.tachyon.sentinel.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.roundToInt
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.Instant
import java.time.OffsetDateTime
import kotlin.math.abs

enum class WxMode { OFF, LINE, PANEL }
enum class WxUnit { C, F }

/** Forecast model, all served free by Open-Meteo. BEST lets Open-Meteo pick the best one for the place. */
enum class WxSource(val title: String, val model: String?) {
    BEST("AUTO", null), ECMWF("ECMWF", "ecmwf_ifs025"), GFS("NOAA GFS", "gfs_seamless"), ICON("DWD ICON", "icon_seamless"),
    METEOFRANCE("MÉTÉO-FRANCE", "meteofrance_seamless"), UKMO("UK MET OFFICE", "ukmo_seamless"), JMA("JMA JAPAN", "jma_seamless"), GEM("CANADA GEM", "gem_seamless"),
    /** MET Norway's own forecast (Yr) for temperature, sky and wind; rain, UV and the sun still come from Open-Meteo. */
    METNO("MET NORWAY", null),
}

/** The four models compared for [agreement]. */
private val panel = listOf("ecmwf_ifs025", "gfs_seamless", "icon_seamless", "meteofrance_seamless")

/** Today's weather, rounded for display. [rain] is the day's highest chance of rain, in %. */
data class Weather(
    val temp: Int, val cond: String, val wind: Int, val hi: Int, val lo: Int, val rain: Int,
    /** Sunrise and sunset today, in epoch ms (0 when unknown), and the chance of rain in each coming 15-minute slot. */
    val sunrise: Long = 0, val sunset: Long = 0, val rainSlots: List<Pair<Long, Int>> = emptyList(),
    /** Today hour by hour, from 00 to 23: temperature and chance of rain. */
    val hourTemps: List<Int> = emptyList(), val hourRain: List<Int> = emptyList(),
    /** UV index now, the day's highest and hour by hour; null or empty when the model has none. */
    val uv: Int? = null, val uvMax: Int? = null, val hourUv: List<Int> = emptyList(),
    /** The week ahead, today first, for the weather page; feels-like, humidity in % and where the wind comes from, in degrees. */
    val days: List<Day> = emptyList(), val feels: Int? = null, val humidity: Int? = null, val windFrom: Int? = null,
)

/** One day of the week ahead: low, high, highest chance of rain in % and the sky in a word. */
data class Day(val lo: Int, val hi: Int, val rain: Int, val cond: String)

/** Where the wind comes from, as a compass word. */
fun compass(deg: Int): String = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")[Math.floorMod(((deg + 22.5) / 45).toInt(), 8)]

/** WMO weather code to a plain word. */
fun condition(code: Int): String = when (code) {
    0, 1 -> "CLEAR"; 2, 3 -> "CLOUDY"; 45, 48 -> "FOG"; in 51..57 -> "DRIZZLE"
    in 61..67, in 80..82 -> "RAIN"; in 71..77, 85, 86 -> "SNOW"; in 95..99 -> "STORM"; else -> "--"
}

fun forecastUrl(lat: Double, lon: Double, unit: WxUnit, source: WxSource = WxSource.BEST) = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
    "&current=temperature_2m,weather_code,wind_speed_10m,uv_index,apparent_temperature,relative_humidity_2m,wind_direction_10m" +
    "&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max,sunrise,sunset,uv_index_max,weather_code" +
    "&minutely_15=precipitation_probability&forecast_minutely_15=12&hourly=temperature_2m,precipitation_probability,uv_index" +
    "&timezone=auto&forecast_days=7" + (if (unit == WxUnit.F) "&temperature_unit=fahrenheit&wind_speed_unit=mph" else "") +
    (source.model?.let { "&models=$it" } ?: "")

/** The current temperature from every model at once (AUTO as best_match), for comparing sources side by side. */
fun modelsUrl(lat: Double, lon: Double, unit: WxUnit) = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m" +
    "&models=best_match," + WxSource.entries.mapNotNull { it.model }.joinToString(",") + (if (unit == WxUnit.F) "&temperature_unit=fahrenheit" else "")

/** One source's own request, for when the shared one leaves it out: [model] is its Open-Meteo id, best_match for AUTO. */
fun modelUrl(lat: Double, lon: Double, unit: WxUnit, model: String) = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m&models=$model" +
    (if (unit == WxUnit.F) "&temperature_unit=fahrenheit" else "")

/** The temperature now in a one-model answer, rounded; null when it has none. */
fun currentTemp(json: String): Int? = runCatching {
    Json.parseToJsonElement(json).jsonObject["current"]?.jsonObject?.entries?.firstOrNull { it.key.startsWith("temperature_2m") }?.value?.jsonPrimitive?.doubleOrNull?.roundToInt()
}.getOrNull()

/** What each source says the temperature is now, rounded; sources without a model (or that gave nothing) are left out. */
fun modelTemps(json: String): Map<WxSource, Int> = runCatching {
    val now = Json.parseToJsonElement(json).jsonObject["current"]?.jsonObject ?: return@runCatching emptyMap()
    WxSource.entries.mapNotNull { src ->
        val model = src.model ?: "best_match".takeIf { src == WxSource.BEST } ?: return@mapNotNull null
        now["temperature_2m_$model"]?.jsonPrimitive?.doubleOrNull?.let { src to it.roundToInt() }
    }.toMap()
}.getOrDefault(emptyMap())

/** Current weather codes from four big models at once, for [agreement]. */
fun panelUrl(lat: Double, lon: Double) = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=weather_code&models=${panel.joinToString(",")}"

/**
 * No free provider publishes its accuracy, so this is the honest stand-in: the share of four major models that see the
 * same sky as the forecast shown, in %. Null when the models gave nothing.
 */
fun agreement(json: String, cond: String): Int? = runCatching {
    val now = Json.parseToJsonElement(json).jsonObject["current"]?.jsonObject ?: return@runCatching null
    val seen = panel.mapNotNull { now["weather_code_$it"]?.jsonPrimitive?.doubleOrNull?.toInt()?.let(::condition) }
    if (seen.isEmpty()) null else seen.count { it == cond } * 100 / seen.size
}.getOrNull()

/** Air quality now: the US index and what is in the air, in µg/m³. */
data class Air(val aqi: Int, val pm25: Int, val pm10: Int, val ozone: Int, val no2: Int)

fun airUrl(lat: Double, lon: Double) = "https://air-quality-api.open-meteo.com/v1/air-quality?latitude=$lat&longitude=$lon&current=us_aqi,pm2_5,pm10,ozone,nitrogen_dioxide"

fun parseAir(json: String): Air? = runCatching {
    val now = Json.parseToJsonElement(json).jsonObject["current"]?.jsonObject ?: return@runCatching null
    val aqi = now["us_aqi"]?.jsonPrimitive?.doubleOrNull ?: return@runCatching null
    Air(aqi.roundToInt(), now.num("pm2_5").roundToInt(), now.num("pm10").roundToInt(), now.num("ozone").roundToInt(), now.num("nitrogen_dioxide").roundToInt())
}.getOrNull()

/** The US index in its own words. */
fun airWord(aqi: Int) = when { aqi <= 50 -> "GOOD"; aqi <= 100 -> "MODERATE"; aqi <= 150 -> "BAD IF SENSITIVE"; aqi <= 200 -> "UNHEALTHY"; aqi <= 300 -> "VERY UNHEALTHY"; else -> "HAZARDOUS" }

/** The UV index in the WHO's words. */
fun uvWord(uv: Int) = when { uv <= 2 -> "LOW"; uv <= 5 -> "MODERATE"; uv <= 7 -> "HIGH"; uv <= 10 -> "VERY HIGH"; else -> "EXTREME" }

/** The first of [names] that says something, for the weather's place: city, then district, neighbourhood and state. */
fun placeName(vararg names: String?) = names.firstOrNull { !it.isNullOrBlank() }?.trim()?.uppercase() ?: "LOCAL"

fun geocodeUrl(city: String) = "https://geocoding-api.open-meteo.com/v1/search?count=1&name=" + URLEncoder.encode(city.trim(), "UTF-8")

private fun JsonObject.num(key: String) = this[key]?.jsonPrimitive?.doubleOrNull ?: 0.0
private fun JsonObject.first(key: String) = this[key]?.jsonArray?.firstOrNull()?.jsonPrimitive?.doubleOrNull ?: 0.0

private fun hourly(root: JsonObject, key: String) =
    root["hourly"]?.jsonObject?.get(key)?.jsonArray?.take(24)?.mapNotNull { it.jsonPrimitive.doubleOrNull?.roundToInt() }.orEmpty()

/** The days in a daily block; empty unless it has each day's sky too. */
private fun days(day: JsonObject): List<Day> {
    fun col(key: String) = day[key]?.jsonArray?.map { it.jsonPrimitive.doubleOrNull }.orEmpty()
    val hi = col("temperature_2m_max"); val lo = col("temperature_2m_min"); val rain = col("precipitation_probability_max"); val code = col("weather_code")
    if (code.isEmpty()) return emptyList()
    return hi.indices.mapNotNull { i -> val h = hi[i] ?: return@mapNotNull null; val l = lo.getOrNull(i) ?: return@mapNotNull null
        Day(l.roundToInt(), h.roundToInt(), rain.getOrNull(i)?.roundToInt() ?: 0, code.getOrNull(i)?.let { condition(it.toInt()) } ?: "--") }
}

fun parseWeather(json: String): Weather? = runCatching {
    val root = Json.parseToJsonElement(json).jsonObject
    val now = root["current"]?.jsonObject ?: return@runCatching null; val day = root["daily"]?.jsonObject ?: return@runCatching null
    // times come in the place's own time; the offset turns them into instants
    val offset = root.num("utc_offset_seconds").toLong()
    fun instant(text: String?) = text?.let { runCatching { LocalDateTime.parse(it).toEpochSecond(ZoneOffset.ofTotalSeconds(offset.toInt())) * 1000 }.getOrNull() } ?: 0L
    fun firstText(key: String) = day[key]?.jsonArray?.firstOrNull()?.jsonPrimitive?.content
    val quarter = root["minutely_15"]?.jsonObject
    val slots = quarter?.get("time")?.jsonArray?.mapIndexedNotNull { i, t ->
        quarter["precipitation_probability"]?.jsonArray?.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.let { instant(t.jsonPrimitive.content) to it.roundToInt() }
    }.orEmpty()
    Weather(
        now.num("temperature_2m").roundToInt(), condition(now.num("weather_code").toInt()), now.num("wind_speed_10m").roundToInt(),
        day.first("temperature_2m_max").roundToInt(), day.first("temperature_2m_min").roundToInt(), day.first("precipitation_probability_max").roundToInt(),
        instant(firstText("sunrise")), instant(firstText("sunset")), slots,
        hourly(root, "temperature_2m"), hourly(root, "precipitation_probability"),
        now["uv_index"]?.jsonPrimitive?.doubleOrNull?.roundToInt(), day["uv_index_max"]?.jsonArray?.firstOrNull()?.jsonPrimitive?.doubleOrNull?.roundToInt(), hourly(root, "uv_index"),
        days(day), now["apparent_temperature"]?.jsonPrimitive?.doubleOrNull?.roundToInt(), now["relative_humidity_2m"]?.jsonPrimitive?.doubleOrNull?.roundToInt(),
        now["wind_direction_10m"]?.jsonPrimitive?.doubleOrNull?.roundToInt(),
    )
}.getOrNull()

/** First geocoding result as (latitude, longitude, NAME), or null when nothing matched. */
fun parsePlace(json: String): Triple<Double, Double, String>? = runCatching {
    val hit = Json.parseToJsonElement(json).jsonObject["results"]?.jsonArray?.firstOrNull()?.jsonObject ?: return@runCatching null
    val name = hit["name"]?.jsonPrimitive?.content ?: return@runCatching null
    Triple(hit.num("latitude"), hit.num("longitude"), name.uppercase(Locale.ROOT))
}.getOrNull()

/** MET Norway's forecast for a spot; it asks for at most four decimals. */
fun metUrl(lat: Double, lon: Double) = String.format(Locale.US, "https://api.met.no/weatherapi/locationforecast/2.0/compact?lat=%.4f&lon=%.4f", lat, lon)

/** The place's offset from UTC in an Open-Meteo answer, in seconds. */
fun utcOffset(json: String): Int = runCatching { Json.parseToJsonElement(json).jsonObject.num("utc_offset_seconds").toInt() }.getOrDefault(0)

/** A MET Norway symbol like partlycloudy_day to the same plain word [condition] gives. */
fun metCondition(symbol: String): String = symbol.substringBefore('_').let {
    when {
        "thunder" in it -> "STORM"; "snow" in it || "sleet" in it -> "SNOW"; "drizzle" in it -> "DRIZZLE"; "rain" in it -> "RAIN"
        it == "fog" -> "FOG"; it == "clearsky" || it == "fair" -> "CLEAR"; it == "partlycloudy" || it == "cloudy" -> "CLOUDY"; else -> "--"
    }
}

/**
 * MET Norway's forecast laid over Open-Meteo's: the temperature, sky and wind now, and today's hours from now on, with
 * the day's high and low from those hours. Rain, UV and the sun stay as they were. Any problem leaves [w] as it is.
 */
fun applyMet(w: Weather, json: String, offsetSec: Int, nowMs: Long, fahrenheit: Boolean): Weather = runCatching {
    val zone = ZoneOffset.ofTotalSeconds(offsetSec)
    fun temp(c: Double) = if (fahrenheit) c * 9 / 5 + 32 else c
    val points = Json.parseToJsonElement(json).jsonObject["properties"]!!.jsonObject["timeseries"]!!.jsonArray.map { it.jsonObject }.map { e ->
        val data = e["data"]!!.jsonObject; val now = data["instant"]!!.jsonObject["details"]!!.jsonObject
        Triple(OffsetDateTime.parse(e["time"]!!.jsonPrimitive.content).withOffsetSameInstant(zone), now,
            data["next_1_hours"]?.jsonObject?.get("summary")?.jsonObject?.get("symbol_code")?.jsonPrimitive?.content)
    }
    val (_, here, symbol) = points.minBy { abs(it.first.toInstant().toEpochMilli() - nowMs) }
    val today = Instant.ofEpochMilli(nowMs).atOffset(zone).toLocalDate()
    val ahead = points.filter { it.first.toLocalDate() == today }.associate { it.first.hour to temp(it.second.num("air_temperature")).roundToInt() }
    val hours = w.hourTemps.mapIndexed { h, old -> ahead[h] ?: old }
    val wind = here.num("wind_speed") * if (fahrenheit) 2.237 else 3.6
    w.copy(temp = temp(here.num("air_temperature")).roundToInt(), cond = symbol?.let(::metCondition)?.takeIf { it != "--" } ?: w.cond, wind = wind.roundToInt(),
        hi = hours.maxOrNull() ?: w.hi, lo = hours.minOrNull() ?: w.lo, hourTemps = hours)
}.getOrDefault(w)
