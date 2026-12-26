package dev.tachyon.sentinel.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import dev.tachyon.sentinel.data.AutoBy
import dev.tachyon.sentinel.data.Night
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.Theme

/** Surface colors; [ink] is drawn with alpha for hairlines, grids and fills. */
data class Tokens(val bg: Color, val panel: Color, val fg: Color, val dim: Color, val mute: Color, val soft: Color, val ink: Color, val edge: Color = Color.Transparent) {
    fun line(alpha: Float) = ink.copy(alpha = alpha)
    /** The outline of a surface: the OLED [edge] when there is one, else [usual]. */
    fun edgeOr(usual: Color) = if (edge.alpha > 0f) edge else usual
}

// text and lines in the same warm off-white as the WHITE accent
val DarkTokens = Tokens(Color(0xFF050505), Color(0xFF0A0A0A), Color(WHITE_ACCENT), Color(0xFF9A9A9A), Color(0xFF8F8F8F), Color(0xFFCFCFCF), Color(WHITE_ACCENT))
val LightTokens = Tokens(Color(0xFFECEBE6), Color(0xFFE2E1DB), Color(0xFF111111), Color(0xFF5A5A57), Color(0xFF62625F), Color(0xFF2E2E2C), Color(0xFF111111))

// PAPER: warm stock with dark ink, the soft 1.3 corners and the picked accent
val PaperTokens = Tokens(Color(0xFFF3EDE1), Color(0xFFE9E1D1), Color(0xFF1B1813), Color(0xFF514A3D), Color(0xFF5C5446), Color(0xFF2C2820), Color(0xFF1B1813))

// night mode: dim red on black, easy on dark-adapted eyes, like a cockpit at night
val NightTokens = Tokens(Color(0xFF000000), Color(0xFF0B0202), Color(0xFFD9473F), Color(0xFFB83A33), Color(0xFFA3332D), Color(0xFFC23A33), Color(0xFFD9473F))
const val NIGHT_RED = 0xFFF04E45
/** Screen brightness (0 to 1) while night mode is on and Sentinel is showing. */
const val NIGHT_BRIGHTNESS = .12f

/** Whether night mode is on at [hour]: always, never, or from nightFrom up to nightTo, across midnight if needed. */
fun isNight(s: Settings, hour: Int): Boolean = when (s.night) {
    Night.OFF -> false
    Night.ON -> true
    Night.SCHEDULE -> if (s.nightFrom > s.nightTo) hour >= s.nightFrom || hour < s.nightTo else hour in s.nightFrom until s.nightTo
}

/** The SENTINEL palette's white: a warm off-white. */
const val WHITE_ACCENT = 0xFFFBFAF2
/** The SENTINEL palette's red, and the default accent. */
const val SENTINEL_RED = 0xFFFF5A60

val AccentPresets = listOf("RED" to SENTINEL_RED, "WHITE" to WHITE_ACCENT, "AMBER" to 0xFFFFB020, "CYAN" to 0xFF3AD6E0, "LIME" to 0xFF9BE15D)

fun isLight(s: Settings, hour: Int, systemDark: Boolean): Boolean = when (s.theme) {
    Theme.DARK -> false
    Theme.LIGHT -> true
    Theme.AUTO -> if (s.autoBy == AutoBy.SCHEDULE) hour in 7..18 else !systemDark
}

/** A white accent would vanish on the light theme, so it turns near-black there. */
fun effectiveAccent(s: Settings, light: Boolean): Color = paletteAccent(s, light) ?:
    if (light && s.accent == WHITE_ACCENT) Color(0xFF111111) else Color(s.accent or 0xFF000000)

/**
 * OLED black: the background goes pure black, and every palette lands where JET STREAM always did: panels a hair off black
 * in the palette's own tone, and outlines a quiet mix of the [accent] and the text, so a loud accent doesn't ring every card.
 * Both are set by contrast, not by a fixed share, so a palette with a light or colorful panel ends up as calm as a dark one.
 */
fun Tokens.oled(accent: Color): Tokens {
    // pure black, with the palette still showing: lines and soft fills lean to the accent, panels stand clear of the black,
    // and dim text stays readable on it
    val tint = lerp(ink, accent, .3f)
    return copy(bg = Color.Black, panel = Color.Black.stepTo(lerp(panel, accent, .25f), 1.25), ink = tint, dim = dim.readableOnBlack(), mute = mute.readableOnBlack(),
        edge = Color.Black.stepTo(lerp(accent, fg, .5f), 1.56))
}

/** Lifted towards white until it reads as text on black (4.5:1). */
private fun Color.readableOnBlack(): Color { var out = this; var i = 0; while (contrast(out, Color.Black) < 4.5 && i++ < 20) out = lerp(out, Color.White, .08f); return out }

/** An accent that reads on pure black: lifted towards white until it does. */
fun liftOnBlack(c: Color): Color { var out = c; var i = 0; while (contrast(out, Color.Black) < 3.0 && i++ < 20) out = lerp(out, Color.White, .1f); return out }

/** HIGH CONTRAST: dims move toward the text color, ink takes the text color and edges become clearer; bg stays. */
fun Tokens.highContrast(): Tokens = copy(
    dim = lerp(dim, fg, .55f), mute = lerp(mute, fg, .6f), soft = lerp(soft, fg, .35f),
    ink = fg, edge = fg.copy(alpha = .55f),
)

/** This color moved towards [c], as little as it takes to stand [ratio] apart from where it started. */
private fun Color.stepTo(c: Color, ratio: Double): Color {
    var f = 0f; var out = this
    while (f < 1f && contrast(out, this) < ratio) { f += .005f; out = lerp(this, c, f) }
    return out
}

/** WCAG contrast ratio, 1.0–21.0. */
fun contrast(a: Color, b: Color): Double {
    val (hi, lo) = listOf(a.luminance(), b.luminance()).sortedDescending()
    return (hi + 0.05) / (lo + 0.05)
}

/** "#7b5cff" / "7B5CFF" → 0xFF7B5CFF, anything else → null. */
fun parseHex(text: String): Long? =
    text.trim().removePrefix("#").takeIf { it.length == 6 && it.all { c -> c.isDigit() || c.uppercaseChar() in 'A'..'F' } }?.toLong(16)?.or(0xFF000000)

/** HIGH CONTRAST: the dim greys pulled most of the way to the text color, and every outline a solid line of it. */
fun Tokens.contrast() = copy(dim = androidx.compose.ui.graphics.lerp(dim, fg, .6f), mute = androidx.compose.ui.graphics.lerp(mute, fg, .6f), soft = fg, edge = fg.copy(alpha = .55f))
