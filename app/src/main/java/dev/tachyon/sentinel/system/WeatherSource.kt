package dev.tachyon.sentinel.system

import dev.tachyon.sentinel.data.weatherPageUsed
import dev.tachyon.sentinel.data.City
import dev.tachyon.sentinel.data.parseCity

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import dev.tachyon.sentinel.data.Air
import dev.tachyon.sentinel.data.Readout
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.modelsUrl
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.async
import dev.tachyon.sentinel.data.currentTemp
import dev.tachyon.sentinel.data.modelUrl
import dev.tachyon.sentinel.data.modelTemps
import dev.tachyon.sentinel.data.airUrl
import dev.tachyon.sentinel.data.parseAir
import dev.tachyon.sentinel.data.placeName
import dev.tachyon.sentinel.data.Weather
import dev.tachyon.sentinel.data.forecastUrl
import dev.tachyon.sentinel.data.agreement
import dev.tachyon.sentinel.data.panelUrl
import dev.tachyon.sentinel.data.geocodeUrl
import dev.tachyon.sentinel.data.parsePlace
import dev.tachyon.sentinel.data.parseWeather
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.net.HttpURLConnection
import java.net.URL
import dev.tachyon.sentinel.data.WxUnit
import dev.tachyon.sentinel.data.WxSource
import dev.tachyon.sentinel.data.utcOffset
import dev.tachyon.sentinel.data.metUrl
import dev.tachyon.sentinel.data.applyMet
import dev.tachyon.sentinel.BuildConfig
import kotlin.coroutines.resume

/** Weather plus the name of the place it is for. */
data class Atmos(val weather: Weather, val place: String, val source: String = "AUTO", val agree: Int? = null, val air: Air? = null)

/** Open-Meteo, no account or key, and MET Norway when picked: the city you typed, else your rough location (fresh if it can, the last one known if not). */
object WeatherSource {
    suspend fun fetch(ctx: Context, s: Settings): Atmos? = withContext(Dispatchers.IO) {
        runCatching {
            val spot = if (s.wxCity.isNotBlank()) parsePlace(get(geocodeUrl(s.wxCity))) else here(ctx)?.let { Triple(it.latitude, it.longitude, nameOf(ctx, it)) }
            val (lat, lon, place) = spot ?: return@runCatching null
            val json = get(forecastUrl(lat, lon, s.wxUnit, s.wxSource))
            parseWeather(json)?.let { if (s.wxSource == WxSource.METNO) runCatching { applyMet(it, get(metUrl(lat, lon)), utcOffset(json), System.currentTimeMillis(), s.wxUnit == WxUnit.F) }.getOrDefault(it) else it }?.let { w ->
                Atmos(w, place, s.wxSource.title, runCatching { agreement(get(panelUrl(lat, lon)), w.cond) }.getOrNull(),
                    if (Readout.AIR in s.slots || s.weatherPageUsed) runCatching { parseAir(get(airUrl(lat, lon))) }.getOrNull() else null)
            }
        }.getOrNull()
    }

    /** The weather at a place by name, for the weather page's other cities; same source and unit as home. */
    suspend fun place(name: String, s: Settings): Atmos? = withContext(Dispatchers.IO) {
        runCatching {
            val (lat, lon, place) = parsePlace(get(geocodeUrl(name))) ?: return@runCatching null
            parseWeather(get(forecastUrl(lat, lon, s.wxUnit, s.wxSource)))?.let { w -> Atmos(w, place, s.wxSource.title, air = runCatching { parseAir(get(airUrl(lat, lon))) }.getOrNull()) }
        }.getOrNull()
    }

    /** What every source says for now at the same spot, for ATMOS to compare them. */
    suspend fun compare(ctx: Context, s: Settings): Map<WxSource, Int> = withContext(Dispatchers.IO) {
        runCatching {
            val spot = if (s.wxCity.isNotBlank()) parsePlace(get(geocodeUrl(s.wxCity))) else here(ctx)?.let { Triple(it.latitude, it.longitude, "") }
            spot?.let { (lat, lon) ->
                val all = runCatching { modelTemps(get(modelsUrl(lat, lon, s.wxUnit))) }.getOrDefault(emptyMap())
                // one model the shared request can't serve empties it for all: ask each missing one on its own
                val missing = WxSource.entries.filter { it !in all && (it.model != null || it == WxSource.BEST) }
                all + coroutineScope {
                    missing.map { src -> async { runCatching { currentTemp(get(modelUrl(lat, lon, s.wxUnit, src.model ?: "best_match"))) }.getOrNull()?.let { src to it } } }.awaitAll().filterNotNull()
                }
            }
        }.getOrNull().orEmpty()
    }

    /** Finds any place by name, with its time zone, for ROLL's world times. */
    suspend fun city(name: String): City? = withContext(Dispatchers.IO) { runCatching { parseCity(get(geocodeUrl(name))) }.getOrNull() }

    private fun get(url: String): String = (URL(url).openConnection() as HttpURLConnection).run {
        connectTimeout = 8000; readTimeout = 8000
        // MET Norway asks every app to say who it is
        setRequestProperty("User-Agent", "SentinelOS/${BuildConfig.VERSION_NAME} github.com/Tachyon-os/sentinel-os")
        try { inputStream.bufferedReader().readText() } finally { disconnect() }
    }

    /** The city [at] is in, from Android's own geocoder; LOCAL when it has no answer. Already off the main thread. */
    @Suppress("DEPRECATION")
    private fun nameOf(ctx: Context, at: Location): String = runCatching {
        Geocoder(ctx).getFromLocation(at.latitude, at.longitude, 1)?.firstOrNull()?.let { placeName(it.locality, it.subAdminArea, it.subLocality, it.adminArea) }
    }.getOrNull() ?: "LOCAL"

    private suspend fun here(ctx: Context): Location? {
        if (ctx.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) return null
        val lm = ctx.getSystemService(LocationManager::class.java)
        val providers = lm.getProviders(true)
        val last = providers.mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }.maxByOrNull { it.time }
        last?.takeIf { System.currentTimeMillis() - it.time < 15 * 60_000 }?.let { return it }
        // no fresh fix and none coming: an older one still beats no weather at all
        val provider = listOf(LocationManager.FUSED_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER).firstOrNull { it in providers } ?: return last
        return withTimeoutOrNull(15_000) {
            suspendCancellableCoroutine<Location?> { cont -> lm.getCurrentLocation(provider, null, ctx.mainExecutor) { cont.resume(it) } }
        } ?: last
    }
}
