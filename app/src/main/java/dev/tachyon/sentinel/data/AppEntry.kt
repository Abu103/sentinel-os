package dev.tachyon.sentinel.data

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames
import android.content.pm.ApplicationInfo

/** App types, named like Samsung's rooms. [JsonNames] keep settings saved with the old names loading. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
enum class AppCategory(val title: String) {
    @JsonNames("NEWS") SOCIAL("SOCIAL & NEWS"),
    @JsonNames("AUDIO", "VIDEO") MEDIA("MUSIC & VIDEO"),
    @JsonNames("IMAGE") PHOTOS("PHOTOS"),
    GAMES("GAMES"),
    @JsonNames("MAPS") TRAVEL("TRAVEL & MAPS"),
    WORK("PRODUCTIVITY"),
    MONEY("MONEY & SHOPPING"),
    HEALTH("HEALTH & FITNESS"),
    @JsonNames("OTHER") TOOLS("TOOLS & MORE"),
}

/** One launchable activity. [key] is "package/activity#user" so work-profile copies stay distinct. */
data class AppEntry(val key: String, val pkg: String, val name: String, val userId: Int, val category: AppCategory = AppCategory.TOOLS)

private val videoWords = listOf("youtube", "netflix", "primevideo", "video", "twitch", "disney", "hbo", "max.", "player", "f1tv", "globoplay", "crunchyroll")

/** Video players get a 16:9 preview in the expanded player instead of a square cover; music apps (YouTube Music and its mods) never do. */
fun isVideoApp(pkg: String) = pkg.lowercase().let { p -> "music" !in p && videoWords.any { it in p } }

/** What's playing is a video when its cover is wide; with no cover, the app decides. One app can play both, like YouTube Music's MVs. */
fun isVideo(pkg: String, artWidth: Int, artHeight: Int) = if (artWidth > 0 && artHeight > 0) artWidth > artHeight * 1.2f else isVideoApp(pkg)

private val hints = listOf(
    AppCategory.MEDIA to listOf("music", "spotify", "deezer", "soundcloud", "podcast", "radio", "audio", "tidal", "shazam") + videoWords,
    AppCategory.SOCIAL to listOf("whatsapp", "instagram", "telegram", "discord", "twitter", "facebook", "messag", "snapchat", "tiktok", "reddit", "threads", "news", "flipboard", "linkedin"),
    AppCategory.PHOTOS to listOf("camera", "gallery", "photo", "lightroom", "snapseed", "picsart"),
    AppCategory.MONEY to listOf("bank", "bradesco", "itau", "nubank", "santander", "caixa", "bb.", "picpay", "mercadopago", "mercadolivre", "pay", "wallet", "invest",
        "shop", "store", "amazon", "aliexpress", "shopee", "temu", "shein", "ifood", "magalu"),
    AppCategory.HEALTH to listOf("health", "fit", "strava", "workout", "gym", "sleep", "diet", "run", "nike", "garmin", "wear"),
    AppCategory.TRAVEL to listOf("maps", "waze", "uber", "99app", "transit", "airbnb", "booking", "trip", "flight", "latam", "azul", "gol."),
    AppCategory.WORK to listOf("docs", "drive", "sheets", "slides", "office", "calendar", "mail", "notes", "notion", "figma", "github", "slack", "teams", "zoom", "keep"),
)

/** The app's declared category when it has one, otherwise a guess from its package and name. */
fun categorize(pkg: String, name: String, declared: Int): AppCategory = when (declared) {
    ApplicationInfo.CATEGORY_GAME -> AppCategory.GAMES
    ApplicationInfo.CATEGORY_AUDIO, ApplicationInfo.CATEGORY_VIDEO -> AppCategory.MEDIA
    ApplicationInfo.CATEGORY_IMAGE -> AppCategory.PHOTOS
    ApplicationInfo.CATEGORY_SOCIAL, ApplicationInfo.CATEGORY_NEWS -> AppCategory.SOCIAL
    ApplicationInfo.CATEGORY_MAPS -> AppCategory.TRAVEL
    ApplicationInfo.CATEGORY_PRODUCTIVITY -> AppCategory.WORK
    else -> "$pkg ${name.replace(" ", "")}".lowercase().let { text -> hints.firstOrNull { (_, words) -> words.any { it in text } }?.first ?: AppCategory.TOOLS }
}

/** Labels: A–Z, 0–9 and spaces, uppercase, at most 12 characters. */
fun cleanLabel(raw: String) = raw.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' || it == ' ' }.take(12)

/** A blank label removes the custom one, so the app name shows again. */
fun Settings.withLabel(key: String, draft: String): Settings =
    copy(labels = cleanLabel(draft).trim().let { if (it.isEmpty()) labels - key else labels + (key to it) })

/** The type the user picked for this app, else the automatic one. */
fun AppEntry.type(s: Settings): AppCategory = s.categories[key] ?: category

fun AppEntry.label(s: Settings): String = s.labels[key]?.takeIf { it.isNotBlank() } ?: name.uppercase()

private val weatherPkgs = listOf(
    "com.sec.android.daemonapp", "com.google.android.apps.weather", "com.miui.weather2", "com.oplus.weather", "com.coloros.weather2",
    "com.oneplus.weather", "com.huawei.android.totemweather", "org.breezyweather", "com.accuweather.android", "com.weather.Weather",
)

/** The app a tap on the weather opens: a known weather app first, then any app named like one. */
fun weatherApp(apps: List<AppEntry>): AppEntry? =
    weatherPkgs.firstNotNullOfOrNull { p -> apps.firstOrNull { it.pkg == p } }
        ?: apps.firstOrNull { a -> a.name.lowercase().let { "weather" in it || "clima" in it } }

/** The app list as lines of tab-separated fields, to keep on disk between starts. */
fun encodeApps(list: List<AppEntry>) = list.joinToString("\n") { listOf(it.key, it.pkg, it.name.replace('\t', ' ').replace('\n', ' '), it.userId, it.category.name).joinToString("\t") }

fun decodeApps(text: String): List<AppEntry> = text.lines().mapNotNull { line ->
    line.split('\t').takeIf { it.size == 5 }?.let { (k, p, n, u, c) -> AppEntry(k, p, n, u.toIntOrNull() ?: return@let null, runCatching { AppCategory.valueOf(c) }.getOrDefault(AppCategory.TOOLS)) }
}
