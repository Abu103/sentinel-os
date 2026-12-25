package dev.tachyon.sentinel.data

/** The clocks an APPEARANCE home can wear, six drawn in each home's own style. The first of each home is the one it starts with. */
enum class StyleFace(val home: HomeStyle, val title: String, val seconds: Boolean = false) {
    STACKED(HomeStyle.CLASSIC, "STACKED"), ONE_LINE(HomeStyle.CLASSIC, "ONE LINE"), DIAL(HomeStyle.CLASSIC, "DIAL", true),
    GLANCE(HomeStyle.CLASSIC, "GLANCE"), CALENDAR(HomeStyle.CLASSIC, "CALENDAR"), WORD_GRID(HomeStyle.CLASSIC, "WORD GRID"),
    TICKER(HomeStyle.SIGNAL, "TICKER", true), SWEEP(HomeStyle.SIGNAL, "SWEEP", true), CHANNELS(HomeStyle.SIGNAL, "CHANNELS", true),
    BRACKETS(HomeStyle.SIGNAL, "BRACKETS", true), SPECTRUM(HomeStyle.SIGNAL, "SPECTRUM", true), TAPE(HomeStyle.SIGNAL, "TAPE", true),
    GREETING(HomeStyle.DASH, "GREETING"), DAY_RING(HomeStyle.DASH, "DAY RING"), WORK_HOURS(HomeStyle.DASH, "WORK HOURS"),
    UP_NEXT(HomeStyle.DASH, "UP NEXT"), WEEK(HomeStyle.DASH, "WEEK"), TWO_ZONES(HomeStyle.DASH, "TWO ZONES"),
    CARD(HomeStyle.DECK, "CARD"), FLIP(HomeStyle.DECK, "FLIP"), HALVES(HomeStyle.DECK, "HALVES"),
    LAYERED(HomeStyle.DECK, "LAYERED"), TICKET(HomeStyle.DECK, "TICKET", true), LCD(HomeStyle.DECK, "LCD", true),
    STACK(HomeStyle.POSTER, "STACK"), HEADLINE(HomeStyle.POSTER, "HEADLINE"), WORDS(HomeStyle.POSTER, "WORDS"),
    OUTLINE(HomeStyle.POSTER, "OUTLINE"), GRID(HomeStyle.POSTER, "GRID"), MASTHEAD(HomeStyle.POSTER, "MASTHEAD"),
    LINE(HomeStyle.BRIEF, "LINE"), SENTENCE(HomeStyle.BRIEF, "SENTENCE"), DAY_BAR(HomeStyle.BRIEF, "DAY BAR"),
    SUN_ARC(HomeStyle.BRIEF, "SUN ARC"), NEXT_UP(HomeStyle.BRIEF, "NEXT UP"), SERIF(HomeStyle.BRIEF, "SERIF"),
    BAND_STACK(HomeStyle.BANDS, "STACKED"), DAY_FILL(HomeStyle.BANDS, "DAY FILL"), BLOCKS(HomeStyle.BANDS, "BLOCKS"),
    ROWS(HomeStyle.BANDS, "ROWS", true), TIMELINE(HomeStyle.BANDS, "TIMELINE"), ACCENT_BAND(HomeStyle.BANDS, "ACCENT", true),
}

/** [h]'s six faces; SENTINEL has its own fifteen and none here. */
fun facesFor(h: HomeStyle): List<StyleFace> = StyleFace.entries.filter { it.home == h }

/** The face [h] wears now, or null for SENTINEL. */
fun Settings.faceOf(h: HomeStyle): StyleFace? = homeFaces[h]?.takeIf { it.home == h } ?: facesFor(h).firstOrNull()

/** Puts [f] on its own home; each home keeps its pick when you switch away and back. */
fun Settings.pickFace(f: StyleFace): Settings = copy(homeFaces = homeFaces + (f.home to f))

/** How the SENTINEL home draws its readouts row: TILES as before, quiet LINES, compact PILLS, or RINGS that fill as the value grows. */
enum class ReadoutStyle { TILES, LINES, PILLS, RINGS }

/** How full a readout's ring is, from its shown value: percentages as they are, the rest against a sensible top. */
fun ringLevel(r: Readout, value: String): Float {
    val n = Regex("""-?\d+(\.\d+)?""").find(value)?.value?.toFloatOrNull() ?: return 0f
    val top = when {
        value.contains('%') -> 100f
        r == Readout.UV -> 11f
        r == Readout.STEPS -> 10_000f
        r == Readout.NOTIF -> 10f
        r == Readout.TEMP || r == Readout.WX -> 40f
        r == Readout.SCREEN -> 8f
        else -> 100f
    }
    return (n / top).coerceIn(0f, 1f)
}
