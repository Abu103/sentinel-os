package dev.tachyon.sentinel.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.zip.Deflater
import java.util.zip.Inflater

private const val PREFIX = "SNTL1-"
private const val SHORT = "SN2-"

// SN2 codes swap these names for one letter each and colors for six hex digits, then pack with a dictionary of common words.
// Both lists are frozen: a name may be added at the end, never moved or removed, or older codes would read wrong.
private val shortNames = listOf(
    "face", "faceSizes", "block", "words", "secs", "theme", "autoBy", "night", "nightFrom", "nightTo", "accent", "palette", "twoAccents",
    "accent2", "oled", "uiIcons", "iconSharp", "iconWeight", "font", "body", "backdrop", "wallpaper", "wpDim", "wpBlur", "wpAccent", "dockStyle",
    "iconStyle", "iconSize", "hatch", "vizStyle", "vizColor", "playerLook", "myPalettes", "name", "dark", "light", "bg", "panel", "text", "dim",
    "look",
)
private val letters = ('a'..'z') + ('A'..'Z')
private val colorNames = setOf("accent", "accent2", "bg", "panel", "text", "dim")
private val dictionary = ("true,false,\"MY · \"STROKE\"TWO_TONE\"DUOTONE\"FILL\"SENTINEL\"THEMED\"COLOR\"MONO\"DARK\"LIGHT\"AUTO\"SCHEDULE\"ON\"" +
    "ORBIT\"DIAL\"BLOCK\"TAPE\"WORDS\"SEGMENT\"ROLL\"SLAB\"MICHROMA\"ORBITRON\"SHARE\"ARCHIVO\"ONEST\"BRACKETS\"PILL\"IMMERSE\"CLASSIC\"").toByteArray()
private val codeJson = Json { ignoreUnknownKeys = true; encodeDefaults = false; coerceInputValues = true }

/** How Sentinel looks, and nothing else: no apps, dock, gestures, city or backups. Your own image and font stay on your phone. */
private fun Settings.lookOnly() = Settings(
    face = face, faceSizes = faceSizes, block = block, words = words, secs = secs, theme = theme, autoBy = autoBy,
    night = night, nightFrom = nightFrom, nightTo = nightTo, accent = accent, palette = palette, twoAccents = twoAccents, accent2 = accent2, oled = oled, uiIcons = uiIcons, iconSharp = iconSharp, iconWeight = iconWeight,
    font = font.takeIf { it != FontId.CUSTOM } ?: FontId.MICHROMA, body = body.takeIf { it != FontId.CUSTOM } ?: FontId.SHARE,
    backdrop = backdrop, wallpaper = wallpaper.takeIf { it != Wallpaper.CUSTOM } ?: Wallpaper.NONE, wpDim = wpDim, wpBlur = wpBlur, wpAccent = wpAccent,
    dockStyle = dockStyle, iconStyle = iconStyle, iconSize = iconSize, hatch = hatch, vizStyle = vizStyle, vizColor = vizColor, playerLook = playerLook, look = look,
    myPalettes = myPalettes.filter { it.key == palette },
)

/** [s] with the look of [l]: the same fields [lookOnly] keeps, so a code changes only how things look. */
private fun Settings.withLook(l: Settings) = copy(
    face = l.face, faceSizes = l.faceSizes, block = l.block, words = l.words, secs = l.secs, theme = l.theme, autoBy = l.autoBy,
    night = l.night, nightFrom = l.nightFrom, nightTo = l.nightTo, accent = l.accent, palette = l.palette, twoAccents = l.twoAccents, accent2 = l.accent2, oled = l.oled, uiIcons = l.uiIcons, iconSharp = l.iconSharp, iconWeight = l.iconWeight, font = l.font, body = l.body,
    backdrop = l.backdrop, wallpaper = l.wallpaper, wpDim = l.wpDim, wpBlur = l.wpBlur, wpAccent = l.wpAccent,
    dockStyle = l.dockStyle, iconStyle = l.iconStyle, iconSize = l.iconSize, hatch = l.hatch, vizStyle = l.vizStyle, vizColor = l.vizColor, playerLook = l.playerLook, look = l.look,
    // a palette of someone else's comes along, in place of yours with the same name
    myPalettes = myPalettes.filter { m -> l.myPalettes.none { it.name == m.name } } + l.myPalettes,
)

/** A short code for the look of [s], to paste on another phone: "SN2-" and only what differs from a fresh Sentinel, packed. */
fun themeCode(s: Settings): String {
    val json = shrink(codeJson.encodeToJsonElement(Settings.serializer(), s.lookOnly())).toString().toByteArray()
    val packed = ByteArrayOutputStream().also { out ->
        Deflater(Deflater.BEST_COMPRESSION, true).run { setDictionary(dictionary); setInput(json); finish(); val buf = ByteArray(1024); while (!finished()) out.write(buf, 0, deflate(buf)); end() }
    }.toByteArray()
    return SHORT + Base64.getUrlEncoder().withoutPadding().encodeToString(packed)
}

/** The first, longer kind of code, still read when pasted. */
internal fun themeCodeV1(s: Settings): String {
    val bytes = codeJson.encodeToString(Settings.serializer(), s.lookOnly()).toByteArray()
    val packed = ByteArrayOutputStream().also { out ->
        Deflater(Deflater.BEST_COMPRESSION).run { setInput(bytes); finish(); val buf = ByteArray(1024); while (!finished()) out.write(buf, 0, deflate(buf)); end() }
    }.toByteArray()
    return PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(packed)
}

/** Names to one letter, ARGB colors to six hex digits. */
private fun shrink(e: JsonElement, key: String? = null): JsonElement = when (e) {
    is JsonObject -> JsonObject(e.entries.associate { (k, v) -> (shortNames.indexOf(k).takeIf { it >= 0 }?.let { letters[it].toString() } ?: k) to shrink(v, k) })
    is JsonArray -> JsonArray(e.map { shrink(it) })
    is JsonPrimitive -> e.longOrNull?.takeIf { key in colorNames && it ushr 24 == 0xFFL }?.let { JsonPrimitive("%06x".format(it and 0xFFFFFF)) } ?: e
}

/** The other way round from [shrink]. */
private fun grow(e: JsonElement, key: String? = null): JsonElement = when (e) {
    is JsonObject -> JsonObject(e.entries.associate { (k, v) -> val name = if (k.length == 1) shortNames.getOrNull(letters.indexOf(k[0])) ?: k else k; name to grow(v, name) })
    is JsonArray -> JsonArray(e.map { grow(it) })
    is JsonPrimitive -> if (key in colorNames && e.isString && e.content.length == 6) JsonPrimitive(0xFF000000L or e.content.toLong(16)) else e
}

/** [s] wearing the look in [code]; null when it isn't a Sentinel theme code. Spaces and line breaks from pasting are ignored. */
fun applyThemeCode(s: Settings, code: String): Settings? = runCatching {
    val clean = code.filterNot(Char::isWhitespace)
    val look = when {
        clean.startsWith(SHORT) -> codeJson.decodeFromJsonElement(Settings.serializer(), grow(Json.parseToJsonElement(inflate(clean.removePrefix(SHORT), true))))
        clean.startsWith(PREFIX) -> codeJson.decodeFromString(Settings.serializer(), inflate(clean.removePrefix(PREFIX), false))
        else -> return null
    }
    s.withLook(look.movedPalettes())
}.getOrNull()

private fun inflate(body: String, short: Boolean): String {
    val packed = Base64.getUrlDecoder().decode(body)
    return ByteArrayOutputStream().also { out ->
        Inflater(short).run {
            setInput(packed); if (short) setDictionary(dictionary)
            val buf = ByteArray(1024)
            while (!finished()) { val n = inflate(buf); if (n == 0 && (needsInput() || needsDictionary())) break; out.write(buf, 0, n) }
            end()
        }
    }.toString(Charsets.UTF_8)
}
