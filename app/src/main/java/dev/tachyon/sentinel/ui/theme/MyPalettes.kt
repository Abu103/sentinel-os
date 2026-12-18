package dev.tachyon.sentinel.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import dev.tachyon.sentinel.data.Colors5
import dev.tachyon.sentinel.data.MyPalette
import dev.tachyon.sentinel.data.key

private fun Long.c() = Color(this or 0xFF000000)
private fun Color.argb() = toArgb().toLong() and 0xFFFFFFFF

/** Five colors as the HUD's surfaces: mute and soft sit between the ones you picked. */
fun Colors5.tokens() = Tokens(bg.c(), panel.c(), text.c(), dim.c(), lerp(dim.c(), bg.c(), .2f), lerp(text.c(), dim.c(), .4f), text.c())

/** A light side made from a dark one: warm paper tinted by the accent, dark text, and the accent deepened until it reads. */
fun lightFrom(d: Colors5): Colors5 {
    val bg = lerp(Color(0xFFF2F1EC), d.accent.c(), .05f)
    var accent = d.accent.c(); var step = 0
    while (contrast(accent, bg) < 3.0 && step++ < 12) accent = lerp(accent, Color.Black, .12f)
    return Colors5(bg.argb(), lerp(bg, Color.Black, .05f).argb(), lerp(Color(0xFF141414), d.bg.c(), .3f).argb(), lerp(Color(0xFF55554F), d.accent.c(), .15f).argb(), accent.argb())
}

/** Which of text, dim text and accent are too faint on the background (text needs 4.5:1, the others 3:1). */
fun lowContrast(c: Colors5): List<String> = listOfNotNull(
    "TEXT".takeIf { contrast(c.text.c(), c.bg.c()) < 4.5 },
    "DIM TEXT".takeIf { contrast(c.dim.c(), c.bg.c()) < 3.0 },
    "ACCENT".takeIf { contrast(c.accent.c(), c.bg.c()) < 3.0 },
)

/** Your palette as one of the HUD's palettes, with its single accent. */
fun MyPalette.palette() = (light ?: lightFrom(dark)).let { l ->
    Palette(key, listOf(name to dark.accent), dark.tokens(), l.tokens(), lightHex = listOf(l.accent))
}
