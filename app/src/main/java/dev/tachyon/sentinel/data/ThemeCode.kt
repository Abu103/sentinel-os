package dev.tachyon.sentinel.data

import kotlin.math.roundToLong
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.double
import kotlinx.serialization.json.long
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.descriptors.SerialKind
import kotlinx.serialization.descriptors.PrimitiveKind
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
private const val TINY = "SN3-"

// SN2 codes swap these names for one letter each and colors for six hex digits, then pack with a dictionary of common words.
// Both lists are frozen: a name may be added at the end, never moved or removed, or older codes would read wrong.
private val shortNames = listOf(
    "face", "faceSizes", "block", "words", "secs", "theme", "autoBy", "night", "nightFrom", "nightTo", "accent", "palette", "twoAccents",
    "accent2", "oled", "uiIcons", "iconSharp", "iconWeight", "font", "body", "backdrop", "wallpaper", "wpDim", "wpBlur", "wpAccent", "dockStyle",
    "iconStyle", "iconSize", "hatch", "vizStyle", "vizColor", "playerLook", "myPalettes", "name", "dark", "light", "bg", "panel", "text", "dim",
    "look",
    "lookSlots",
)
private val letters = ('a'..'z') + ('A'..'Z')
private val colorNames = setOf("accent", "accent2", "bg", "panel", "text", "dim")
private val dictionary = ("true,false,\"MY · \"STROKE\"TWO_TONE\"DUOTONE\"FILL\"SENTINEL\"THEMED\"COLOR\"MONO\"DARK\"LIGHT\"AUTO\"SCHEDULE\"ON\"" +
    "ORBIT\"DIAL\"BLOCK\"TAPE\"WORDS\"SEGMENT\"ROLL\"SLAB\"MICHROMA\"ORBITRON\"SHARE\"ARCHIVO\"ONEST\"BRACKETS\"PILL\"IMMERSE\"CLASSIC\"").toByteArray()
private val codeJson = Json { ignoreUnknownKeys = true; encodeDefaults = false; coerceInputValues = true }

/** How Sentinel looks, and nothing else: no apps, dock, gestures, city or backups. Scheduled looks travel with their custom palettes; your own image and font stay on your phone. */
private fun Settings.lookOnly() = Settings(
    face = face, faceSizes = faceSizes.filterKeys { it == face }, block = block, words = words, secs = secs, theme = theme, autoBy = autoBy,
    night = night, nightFrom = nightFrom, nightTo = nightTo, accent = accent, palette = palette, twoAccents = twoAccents, accent2 = accent2, oled = oled, uiIcons = uiIcons, iconSharp = iconSharp, iconWeight = iconWeight,
    font = font.takeIf { it != FontId.CUSTOM } ?: FontId.MICHROMA, body = body.takeIf { it != FontId.CUSTOM } ?: FontId.SHARE,
    backdrop = backdrop, wallpaper = wallpaper.takeIf { it != Wallpaper.CUSTOM } ?: Wallpaper.NONE, wpDim = wpDim, wpBlur = wpBlur, wpAccent = wpAccent,
    dockStyle = dockStyle, iconStyle = iconStyle, iconSize = iconSize, hatch = hatch, vizStyle = vizStyle, vizColor = vizColor, playerLook = playerLook, look = look,
    lookSlots = lookSlots.map { it.copy(wallpaper = it.wallpaper.takeIf { w -> w != Wallpaper.CUSTOM } ?: Wallpaper.NONE) },
    myPalettes = myPalettes.filter { it.key == palette || lookSlots.any { slot -> slot.palette == it.key } },
)

/** [s] with the look of [l]: the same fields [lookOnly] keeps, so a code changes only how things look. */
private fun Settings.withLook(l: Settings) = copy(
    face = l.face, faceSizes = faceSizes - l.face + l.faceSizes, block = l.block, words = l.words, secs = l.secs, theme = l.theme, autoBy = l.autoBy,
    night = l.night, nightFrom = l.nightFrom, nightTo = l.nightTo, accent = l.accent, palette = l.palette, twoAccents = l.twoAccents, accent2 = l.accent2, oled = l.oled, uiIcons = l.uiIcons, iconSharp = l.iconSharp, iconWeight = l.iconWeight, font = l.font, body = l.body,
    backdrop = l.backdrop, wallpaper = l.wallpaper, wpDim = l.wpDim, wpBlur = l.wpBlur, wpAccent = l.wpAccent,
    dockStyle = l.dockStyle, iconStyle = l.iconStyle, iconSize = l.iconSize, hatch = l.hatch, vizStyle = l.vizStyle, vizColor = l.vizColor, playerLook = l.playerLook, look = l.look,
    lookSlots = l.lookSlots,
    // a palette of someone else's comes along, in place of yours with the same name
    myPalettes = myPalettes.filter { m -> l.myPalettes.none { it.name == m.name } } + l.myPalettes,
)

/**
 * A short code for the look of [s], to paste on another phone: "SN3-", then a bit for each field in [shortNames] that differs
 * from a fresh Sentinel, then just those values: a choice as its place in its list, a switch as nothing (it can only be the other
 * way), a number as a few bytes, a color as three. Enums in it may only grow at the end; [ThemeCodeTest] holds their order.
 */
fun themeCode(s: Settings): String {
    val look = codeJson.encodeToJsonElement(Settings.serializer(), s.lookOnly()).jsonObject
    val bits = ByteArray((shortNames.size + 7) / 8); val out = ByteArrayOutputStream()
    shortNames.forEachIndexed { i, name -> look[name]?.let { bits[i / 8] = (bits[i / 8].toInt() or (1 shl i % 8)).toByte(); put(out, name, it) } }
    return TINY + Base64.getUrlEncoder().withoutPadding().encodeToString(byteArrayOf(bits.size.toByte()) + bits + out.toByteArray())
}

private val fields = Settings.serializer().descriptor
private val defaults by lazy { Json { encodeDefaults = true }.encodeToJsonElement(Settings.serializer(), Settings()).jsonObject }

private fun ByteArrayOutputStream.varint(n: Long) { var v = n; while ((v and 0x7FL.inv()) != 0L) { write(((v and 0x7F) or 0x80).toInt()); v = v ushr 7 }; write(v.toInt()) }
private fun ByteArrayOutputStream.signed(n: Long) = varint((n shl 1) xor (n shr 63))
private fun ByteArrayOutputStream.text(t: String) = t.toByteArray().let { varint(it.size.toLong()); write(it) }

private fun put(out: ByteArrayOutputStream, name: String, v: JsonElement) {
    val d = fields.getElementDescriptor(fields.getElementIndex(name))
    if (d.isNullable) { out.write(if (v is JsonNull) 0 else 1); if (v is JsonNull) return }
    when {
        name == "faceSizes" -> v.jsonObject.let { m -> out.varint(m.size.toLong()); m.forEach { (k, n) -> out.varint(Face.valueOf(k).ordinal.toLong()); out.varint(n.jsonPrimitive.long) } }
        name == "lookSlots" -> v.jsonArray.let { a ->
            out.varint(a.size.toLong())
            a.forEach { e -> val o = e.jsonObject
                out.varint(o["hour"]?.jsonPrimitive?.long ?: 0L)
                out.text(o["palette"]?.jsonPrimitive?.content.orEmpty())
                out.varint(Theme.valueOf(o["theme"]?.jsonPrimitive?.content ?: "DARK").ordinal.toLong())
                out.varint(Wallpaper.valueOf(o["wallpaper"]?.jsonPrimitive?.content ?: "NONE").ordinal.toLong())
            }
        }
        name in colorNames -> v.jsonPrimitive.long.let { c -> out.write((c shr 16).toInt() and 0xFF); out.write((c shr 8).toInt() and 0xFF); out.write(c.toInt() and 0xFF) }
        d.kind == SerialKind.ENUM -> out.varint(d.getElementIndex(v.jsonPrimitive.content).toLong())
        d.kind == PrimitiveKind.BOOLEAN -> Unit
        d.kind == PrimitiveKind.INT || d.kind == PrimitiveKind.LONG -> out.signed(v.jsonPrimitive.long)
        d.kind == PrimitiveKind.FLOAT || d.kind == PrimitiveKind.DOUBLE -> out.signed((v.jsonPrimitive.double * 100).roundToLong())
        d.kind == PrimitiveKind.STRING -> out.text(v.jsonPrimitive.content)
        else -> out.text(shrink(v).toString())
    }
}

private class Reader(val b: ByteArray) {
    var at = 0
    fun byte() = b[at++].toInt() and 0xFF
    fun varint(): Long { var r = 0L; var shift = 0; while (true) { val x = byte(); r = r or ((x and 0x7F).toLong() shl shift); if (x < 0x80) return r; shift += 7 } }
    fun signed() = varint().let { (it ushr 1) xor -(it and 1) }
    fun text() = varint().toInt().let { n -> String(b, at, n, Charsets.UTF_8).also { at += n } }
}

private fun readTiny(body: String): JsonObject {
    val r = Reader(Base64.getUrlDecoder().decode(body))
    val bits = ByteArray(r.byte()) { r.byte().toByte() }
    return buildJsonObject {
        // fields past the end of this version's list come last, so a code from a newer Sentinel still reads
        shortNames.forEachIndexed { i, name -> if (i / 8 < bits.size && ((bits[i / 8].toInt() shr i % 8) and 1) == 1) put(name, take(r, name)) }
    }
}

private fun take(r: Reader, name: String): JsonElement {
    val d = fields.getElementDescriptor(fields.getElementIndex(name))
    if (d.isNullable && r.byte() == 0) return JsonNull
    return when {
        name == "faceSizes" -> buildJsonObject { repeat(r.varint().toInt()) { put(Face.entries[r.varint().toInt()].name, r.varint()) } }
        name == "lookSlots" -> buildJsonArray { repeat(r.varint().toInt()) {
            val hour = r.varint().toInt(); val palette = r.text()
            val theme = Theme.entries[r.varint().toInt()].name; val wallpaper = Wallpaper.entries[r.varint().toInt()].name
            add(buildJsonObject { put("hour", hour); put("palette", palette); put("theme", theme); put("wallpaper", wallpaper) })
        } }
        name in colorNames -> JsonPrimitive(0xFF000000L or (r.byte().toLong() shl 16) or (r.byte().toLong() shl 8) or r.byte().toLong())
        d.kind == SerialKind.ENUM -> JsonPrimitive(d.getElementName(r.varint().toInt()))
        d.kind == PrimitiveKind.BOOLEAN -> JsonPrimitive(defaults[name]?.jsonPrimitive?.booleanOrNull != true)
        d.kind == PrimitiveKind.INT || d.kind == PrimitiveKind.LONG -> JsonPrimitive(r.signed())
        d.kind == PrimitiveKind.FLOAT || d.kind == PrimitiveKind.DOUBLE -> JsonPrimitive(r.signed() / 100.0)
        d.kind == PrimitiveKind.STRING -> JsonPrimitive(r.text())
        else -> grow(Json.parseToJsonElement(r.text()))
    }
}

/** The SN2 kind of code, still read when pasted. */
internal fun themeCodeV2(s: Settings): String {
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
        clean.startsWith(TINY) -> codeJson.decodeFromJsonElement(Settings.serializer(), readTiny(clean.removePrefix(TINY)))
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
