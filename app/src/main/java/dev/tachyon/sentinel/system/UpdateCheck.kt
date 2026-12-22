package dev.tachyon.sentinel.system

import android.content.Context
import dev.tachyon.sentinel.data.Release
import dev.tachyon.sentinel.data.UpdateChannel
import dev.tachyon.sentinel.data.checkDue
import dev.tachyon.sentinel.data.compareVersions
import dev.tachyon.sentinel.data.parseReleases
import dev.tachyon.sentinel.data.pickUpdate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

/** Looks for a newer Sentinel on GitHub at most every 15 minutes; a version you dismissed stays quiet until a newer one comes. */
object UpdateCheck {
    private const val API = "https://api.github.com/repos/Tachyon-os/sentinel-os/releases"

    suspend fun check(ctx: Context, channel: UpdateChannel, current: String): Release? = withContext(Dispatchers.IO) {
        if (channel == UpdateChannel.OFF) return@withContext null
        val prefs = ctx.getSharedPreferences("updates", Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val fresh = !checkDue(prefs.getLong("at", 0), now, prefs.getString("channel", null) == channel.name)
        val found = if (fresh) prefs.getString("tag", null)?.let {
            Release(it, prefs.getString("url", null).orEmpty(), prefs.getString("apk", null).orEmpty(), prefs.getLong("size", 0), prefs.getBoolean("beta", false),
                prefs.getString("notes", null).orEmpty(), prefs.getString("date", null).orEmpty())
        }
        else runCatching { pickUpdate(parseReleases(get(if (channel == UpdateChannel.STABLE) "$API/latest" else "$API?per_page=10")), current) }
            .onSuccess { r -> prefs.edit().putLong("at", now).putString("channel", channel.name).putString("tag", r?.tag).putString("url", r?.url).putString("apk", r?.apk)
                .putLong("size", r?.size ?: 0).putBoolean("beta", r?.beta == true).putString("notes", r?.notes).putString("date", r?.date).apply() }
            .getOrNull()
        found?.takeIf { compareVersions(it.tag, current) > 0 && it.tag != prefs.getString("dismissed", null) }
    }

    /** When it last looked on GitHub (0 if never). */
    fun lastAt(ctx: Context): Long = ctx.getSharedPreferences("updates", Context.MODE_PRIVATE).getLong("at", 0)

    /** Makes the next [check] look on GitHub again instead of reusing the last answer. */
    fun forget(ctx: Context) = ctx.getSharedPreferences("updates", Context.MODE_PRIVATE).edit().putLong("at", 0).apply()

    fun dismiss(ctx: Context, tag: String) = ctx.getSharedPreferences("updates", Context.MODE_PRIVATE).edit().putString("dismissed", tag).apply()

    private fun get(url: String): String = (URL(url).openConnection() as HttpURLConnection).run {
        connectTimeout = 8000; readTimeout = 8000
        setRequestProperty("Accept", "application/vnd.github+json")
        try { inputStream.bufferedReader().readText() } finally { disconnect() }
    }
}
