package dev.tachyon.sentinel.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.time.ZoneId
import java.util.Locale

/** A place ROLL shows the time of: its name as shown, and its time zone. */
@Serializable
data class City(val name: String, val zone: String)

/** Quick picks; any other place can be found by name. */
val WorldCities = listOf(
    "LONDON" to "Europe/London", "NEW YORK" to "America/New_York", "TOKYO" to "Asia/Tokyo", "SYDNEY" to "Australia/Sydney",
    "SAO PAULO" to "America/Sao_Paulo", "LOS ANGELES" to "America/Los_Angeles", "LISBON" to "Europe/Lisbon", "PARIS" to "Europe/Paris",
    "DUBAI" to "Asia/Dubai", "SINGAPORE" to "Asia/Singapore", "SEOUL" to "Asia/Seoul", "AUCKLAND" to "Pacific/Auckland",
).map { (name, zone) -> City(name, zone) }

const val MAX_CITIES = 4

/** Adds a place at the end, up to four, or takes it off; the last one stays, so ROLL always shows one. */
fun Settings.toggleCity(city: City): Settings = when {
    worldTimes.any { it.name == city.name } -> if (worldTimes.size > 1) copy(worldTimes = worldTimes.filter { it.name != city.name }) else this
    worldTimes.size < MAX_CITIES -> copy(worldTimes = worldTimes + city)
    else -> this
}

/** The first place an Open-Meteo search found, with its time zone; null when nothing matched or the zone is unknown. */
fun parseCity(json: String): City? = runCatching {
    val hit = Json.parseToJsonElement(json).jsonObject["results"]?.jsonArray?.firstOrNull()?.jsonObject ?: return@runCatching null
    val name = hit["name"]?.jsonPrimitive?.content ?: return@runCatching null
    val zone = hit["timezone"]?.jsonPrimitive?.content?.takeIf { z -> runCatching { ZoneId.of(z) }.isSuccess } ?: return@runCatching null
    City(name.uppercase(Locale.ROOT), zone)
}.getOrNull()
