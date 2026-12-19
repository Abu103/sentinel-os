package dev.tachyon.sentinel.data

/** The groups of the TYPEFACE page, in order. */
enum class FontKind(val title: String) { TECH("TECH"), SANS("SANS"), ROUND("ROUND"), MONO("MONO"), PIXEL("DOTS + PIXELS"), SYSTEM("SYSTEM") }

/** Where a font may go: wide and dotted ones only on the clock, the narrow terminal ones only on labels. */
enum class FontSlot { CLOCK, TEXT, BOTH }

data class FontInfo(val id: FontId, val name: String, val kind: FontKind, val slot: FontSlot = FontSlot.BOTH, val new: Boolean = false)

private fun tech(id: FontId, name: String) = FontInfo(id, name, FontKind.TECH, FontSlot.CLOCK)
private fun added(id: FontId, name: String, kind: FontKind, slot: FontSlot = FontSlot.BOTH) = FontInfo(id, name, kind, slot, new = true)

val fontCatalog = listOf(
    tech(FontId.MICHROMA, "MICHROMA"), tech(FontId.ORBITRON, "ORBITRON"), tech(FontId.CHAKRA, "CHAKRA"),
    tech(FontId.RAJDHANI, "RAJDHANI"), tech(FontId.AUDIOWIDE, "AUDIOWIDE"), tech(FontId.OXANIUM, "OXANIUM"),
    FontInfo(FontId.INTER, "INTER", FontKind.SANS), FontInfo(FontId.GSANS, "GOOGLE SANS", FontKind.SANS),
    added(FontId.GEIST, "GEIST", FontKind.SANS), added(FontId.MANROPE, "MANROPE", FontKind.SANS),
    added(FontId.JAKARTA, "JAKARTA", FontKind.SANS), added(FontId.FIGTREE, "FIGTREE", FontKind.SANS),
    added(FontId.ONEST, "ONEST", FontKind.SANS), added(FontId.INSTRUMENT, "INSTRUMENT", FontKind.SANS),
    added(FontId.HANKEN, "HANKEN", FontKind.SANS), added(FontId.DMSANS, "DM SANS", FontKind.SANS),
    FontInfo(FontId.ARCHIVO, "ARCHIVO BLACK", FontKind.SANS, FontSlot.CLOCK),
    added(FontId.NUNITO, "NUNITO", FontKind.ROUND), added(FontId.QUICKSAND, "QUICKSAND", FontKind.ROUND),
    added(FontId.COMFORTAA, "COMFORTAA", FontKind.ROUND), added(FontId.VARELA, "VARELA ROUND", FontKind.ROUND),
    added(FontId.MPLUS, "M PLUS ROUNDED", FontKind.ROUND), added(FontId.FREDOKA, "FREDOKA", FontKind.ROUND),
    added(FontId.DOSIS, "DOSIS", FontKind.ROUND), added(FontId.RUBIK, "RUBIK", FontKind.ROUND),
    added(FontId.ZENMARU, "ZEN MARU", FontKind.ROUND),
    FontInfo(FontId.SHARE, "SHARE MONO", FontKind.MONO, FontSlot.TEXT), FontInfo(FontId.JET, "JB MONO", FontKind.MONO),
    FontInfo(FontId.SPACE, "SPACE MONO", FontKind.MONO, FontSlot.TEXT), FontInfo(FontId.PLEX, "PLEX MONO", FontKind.MONO),
    added(FontId.GEISTMONO, "GEIST MONO", FontKind.MONO), added(FontId.MARTIAN, "MARTIAN MONO", FontKind.MONO),
    added(FontId.DMMONO, "DM MONO", FontKind.MONO), added(FontId.FIRA, "FIRA CODE", FontKind.MONO),
    added(FontId.REDHAT, "RED HAT MONO", FontKind.MONO), added(FontId.AZERET, "AZERET MONO", FontKind.MONO),
    added(FontId.KODE, "KODE MONO", FontKind.MONO), added(FontId.SOMETYPE, "SOMETYPE MONO", FontKind.MONO),
    added(FontId.MAJOR, "MAJOR MONO", FontKind.MONO, FontSlot.CLOCK),
    FontInfo(FontId.VT323, "VT323", FontKind.PIXEL, FontSlot.TEXT), added(FontId.DOTO, "DOTO", FontKind.PIXEL, FontSlot.CLOCK),
    FontInfo(FontId.SYSTEM, "SYSTEM", FontKind.SYSTEM),
)

/** The fonts for the clock and titles ([clock]) or for labels and readouts, by group, in page order. */
fun fontGroups(clock: Boolean): Map<FontKind, List<FontInfo>> =
    fontCatalog.filter { it.slot == FontSlot.BOTH || it.slot == if (clock) FontSlot.CLOCK else FontSlot.TEXT }.groupBy { it.kind }

fun fontLabel(id: FontId) = fontCatalog.firstOrNull { it.id == id }?.name ?: if (id == FontId.CUSTOM) "YOUR FONT" else id.name
