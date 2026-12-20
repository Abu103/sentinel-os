package dev.tachyon.sentinel.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.jsonPrimitive

/** Which releases the update check looks at: none, stable ones, or betas too. */
enum class UpdateChannel { OFF, STABLE, BETA }

/** A release on GitHub: its tag (v1.2.0), its page, its APK's link and size, whether it's a beta, its notes and when it came out. */
data class Release(val tag: String, val url: String, val apk: String = "", val size: Long = 0, val beta: Boolean = false, val notes: String = "", val date: String = "")

/** A group of a release's notes: a heading and its lines. */
data class NoteGroup(val title: String, val items: List<String>)

/**
 * A release's notes in groups for the update sheet. A stable release has its own headings; a beta lists commits, so they're
 * grouped by the area before the colon ("Player: four new looks" goes under PLAYER). Install help and commit ids are left out.
 */
fun parseNotes(body: String): List<NoteGroup> {
    val groups = mutableListOf<Pair<String, MutableList<String>>>()
    body.lines().map { it.trim() }.forEach { line ->
        when {
            line.startsWith("#") -> groups += line.trimStart('#').trim() to mutableListOf()
            line.startsWith("- ") && groups.isNotEmpty() -> cleanNote(line.drop(2)).takeIf { it.isNotEmpty() && !it.startsWith("…") }?.let { groups.last().second += it }
        }
    }
    val kept = groups.filter { (title, items) -> items.isNotEmpty() && !title.equals("Install", true) }
    val commits = kept.singleOrNull()?.takeIf { (title) -> title.startsWith("New since", true) || title.startsWith("Recent", true) }
    if (commits != null) return commits.second
        .groupBy({ it.substringBefore(": ", "").ifEmpty { "Other" }.uppercase() }) { it.substringAfter(": ").replaceFirstChar(Char::uppercase) }
        .map { (k, v) -> NoteGroup(k, v) }.sortedBy { it.title == "OTHER" }
    return kept.map { (title, items) -> NoteGroup(title.uppercase(), items) }
}

private val commitId = Regex("""\s*\([0-9a-f]{7}\)$""")
private val link = Regex("""\[([^]]*)]\([^)]*\)""")

// "**Bold:** text (abc1234)" and "[text](link)" as plain text
private fun cleanNote(s: String) = s.replace(commitId, "").replace(link, "$1").replace("**", "").replace("`", "").trim()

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
        val apk = (o["assets"] as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }
            .firstOrNull { it["browser_download_url"]?.jsonPrimitive?.contentOrNull.orEmpty().endsWith(".apk") }
        Release(tag, o["html_url"]?.jsonPrimitive?.content ?: "", apk?.get("browser_download_url")?.jsonPrimitive?.contentOrNull.orEmpty(),
            apk?.get("size")?.jsonPrimitive?.longOrNull ?: 0, o["prerelease"]?.jsonPrimitive?.booleanOrNull == true,
            o["body"]?.jsonPrimitive?.contentOrNull.orEmpty(), o["published_at"]?.jsonPrimitive?.contentOrNull.orEmpty().take(10))
    }
}.getOrDefault(emptyList())

/** The newest of [releases] when it is newer than the [current] version, else null. */
fun pickUpdate(releases: List<Release>, current: String): Release? =
    releases.maxWithOrNull { a, b -> compareVersions(a.tag, b.tag) }?.takeIf { compareVersions(it.tag, current) > 0 }

/** How long a check's answer, found or not, is trusted before GitHub is asked again (GitHub allows 60 asks an hour). */
const val UPDATE_EVERY = 15 * 60_000L

/** Whether to ask GitHub again: the last answer is older than [UPDATE_EVERY], or was for another channel. */
fun checkDue(lastAt: Long, now: Long, sameChannel: Boolean) = !sameChannel || now - lastAt !in 0 until UPDATE_EVERY
