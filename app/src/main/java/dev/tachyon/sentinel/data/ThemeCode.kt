package dev.tachyon.sentinel.data

import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.zip.Deflater
import java.util.zip.Inflater

private const val PREFIX = "SNTL1-"
private val codeJson = Json { ignoreUnknownKeys = true; encodeDefaults = false; coerceInputValues = true }

/** How Sentinel looks, and nothing else: no apps, dock, gestures, city or backups. Your own image and font stay on your phone. */
private fun Settings.lookOnly() = Settings(
    face = face, faceSizes = faceSizes, block = block, words = words, secs = secs, theme = theme, autoBy = autoBy,
    night = night, nightFrom = nightFrom, nightTo = nightTo, accent = accent, palette = palette, twoAccents = twoAccents, accent2 = accent2, oled = oled, uiIcons = uiIcons, iconSharp = iconSharp, iconWeight = iconWeight,
    font = font.takeIf { it != FontId.CUSTOM } ?: FontId.MICHROMA, body = body.takeIf { it != FontId.CUSTOM } ?: FontId.SHARE,
    backdrop = backdrop, wallpaper = wallpaper.takeIf { it != Wallpaper.CUSTOM } ?: Wallpaper.NONE, wpDim = wpDim, wpBlur = wpBlur, wpAccent = wpAccent,
    dockStyle = dockStyle, iconStyle = iconStyle, iconSize = iconSize, hatch = hatch, vizStyle = vizStyle, vizColor = vizColor, playerLook = playerLook,
    myPalettes = myPalettes.filter { it.key == palette },
)

/** [s] with the look of [l]: the same fields [lookOnly] keeps, so a code changes only how things look. */
private fun Settings.withLook(l: Settings) = copy(
    face = l.face, faceSizes = l.faceSizes, block = l.block, words = l.words, secs = l.secs, theme = l.theme, autoBy = l.autoBy,
    night = l.night, nightFrom = l.nightFrom, nightTo = l.nightTo, accent = l.accent, palette = l.palette, twoAccents = l.twoAccents, accent2 = l.accent2, oled = l.oled, uiIcons = l.uiIcons, iconSharp = l.iconSharp, iconWeight = l.iconWeight, font = l.font, body = l.body,
    backdrop = l.backdrop, wallpaper = l.wallpaper, wpDim = l.wpDim, wpBlur = l.wpBlur, wpAccent = l.wpAccent,
    dockStyle = l.dockStyle, iconStyle = l.iconStyle, iconSize = l.iconSize, hatch = l.hatch, vizStyle = l.vizStyle, vizColor = l.vizColor, playerLook = l.playerLook,
    // a palette of someone else's comes along, in place of yours with the same name
    myPalettes = myPalettes.filter { m -> l.myPalettes.none { it.name == m.name } } + l.myPalettes,
)

/** A short code for the look of [s], to paste on another phone: "SNTL1-" and the look, packed. */
fun themeCode(s: Settings): String {
    val bytes = codeJson.encodeToString(Settings.serializer(), s.lookOnly()).toByteArray()
    val packed = ByteArrayOutputStream().also { out ->
        Deflater(Deflater.BEST_COMPRESSION).run { setInput(bytes); finish(); val buf = ByteArray(1024); while (!finished()) out.write(buf, 0, deflate(buf)); end() }
    }.toByteArray()
    return PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(packed)
}

/** [s] wearing the look in [code]; null when it isn't a Sentinel theme code. Spaces and line breaks from pasting are ignored. */
fun applyThemeCode(s: Settings, code: String): Settings? = runCatching {
    val body = code.filterNot(Char::isWhitespace).takeIf { it.startsWith(PREFIX) }?.removePrefix(PREFIX) ?: return null
    val packed = Base64.getUrlDecoder().decode(body)
    val text = ByteArrayOutputStream().also { out ->
        Inflater().run { setInput(packed); val buf = ByteArray(1024); while (!finished()) { val n = inflate(buf); if (n == 0 && (needsInput() || needsDictionary())) break; out.write(buf, 0, n) }; end() }
    }.toString(Charsets.UTF_8)
    s.withLook(codeJson.decodeFromString(Settings.serializer(), text).movedPalettes())
}.getOrNull()
