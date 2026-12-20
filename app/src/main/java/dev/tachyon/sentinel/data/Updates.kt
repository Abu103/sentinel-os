package dev.tachyon.sentinel.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonPrimitive

/** Which releases the update check looks at: none, stable ones, or betas too. */
enum class UpdateChannel { OFF, STABLE, BETA }

/** A release on GitHub: its tag (v1.2.0), its page, and its APK's download link when it has one. */
data class Release(val tag: String, val url: String, val apk: String = "")

/** "1.2.0", "v1.10.0" and "1.2.0-beta.201" as numbers to compare: version, then a final release above its betas, then the beta number. */
private fun versionKey(v: String): List<Int> {
    val main = v.removePrefix("v").substringBefore('-'); val pre = v.substringAfter('-', "")
    val nums = main.split('.').map { it.toIntOrNull() ?: 0 }
    return List(3) { nums.getOrElse(it) { 0 } } + listOf(if (pre.isEmpty()) 1 else 0, pre.substringAfterLast('.').toIntOrNull() ?: 0)
}

fun compareVersions(a: String, b: String): Int = versionKey(a).zip(versionKey(b)).firstOrNull { (x, y) -> x != y }?.let { (x, y) -> x.compareTo(y) } ?: 0

/** The releases in GitHub's answer, one object or a list; drafts and broken entries are left out. */
fun parseReleases(text: String): List<Release> = runCatching {
    val root = Json.parseToJsonElement(text)
    (root as? JsonArray ?: JsonArray(listOf(root))).mapNotNull { e ->
        val o = e as? JsonObject ?: return@mapNotNull null
        if (o["draft"]?.jsonPrimitive?.booleanOrNull == true) return@mapNotNull null
        val tag = o["tag_name"]?.jsonPrimitive?.content ?: return@mapNotNull null
        val apk = (o["assets"] as? JsonArray).orEmpty().mapNotNull { (it as? JsonObject)?.get("browser_download_url")?.jsonPrimitive?.content }.firstOrNull { it.endsWith(".apk") }
        Release(tag, o["html_url"]?.jsonPrimitive?.content ?: "", apk.orEmpty())
    }
}.getOrDefault(emptyList())

/** The newest of [releases] when it is newer than the [current] version, else null. */
fun pickUpdate(releases: List<Release>, current: String): Release? =
    releases.maxWithOrNull { a, b -> compareVersions(a.tag, b.tag) }?.takeIf { compareVersions(it.tag, current) > 0 }

/** How long a check's answer, found or not, is trusted before GitHub is asked again (GitHub allows 60 asks an hour). */
const val UPDATE_EVERY = 15 * 60_000L

/** Whether to ask GitHub again: the last answer is older than [UPDATE_EVERY], or was for another channel. */
fun checkDue(lastAt: Long, now: Long, sameChannel: Boolean) = !sameChannel || now - lastAt !in 0 until UPDATE_EVERY
