package dev.tachyon.sentinel.data

import kotlinx.serialization.Serializable

/** The five colors a palette of your own sets: background, panel, text, dim text and accent. */
@Serializable
data class Colors5(val bg: Long, val panel: Long, val text: Long, val dim: Long, val accent: Long)

/** A palette you made: its dark side, and a light side made from it unless you edit one by hand. */
@Serializable
data class MyPalette(val name: String, val dark: Colors5, val light: Colors5? = null)

/** Your palettes are named apart from the built-in ones in the palette setting. */
const val MY = "MY · "

/** The palette name the setting stores for [p]. */
val MyPalette.key get() = MY + name

/** [list] with [p] saved in place of the palette it was ([was]), else added; its name made unique among the others. Returns the list and the saved palette. */
fun savePalette(list: List<MyPalette>, p: MyPalette, was: String?): Pair<List<MyPalette>, MyPalette> {
    val base = p.name.trim().uppercase().take(16).ifEmpty { "MY PALETTE" }
    val taken = list.map { it.name }.filter { it != was }.toSet()
    val saved = p.copy(name = generateSequence(1) { it + 1 }.map { if (it == 1) base else "$base $it" }.first { it !in taken })
    return (if (was != null && list.any { it.name == was }) list.map { if (it.name == was) saved else it } else list + saved) to saved
}
