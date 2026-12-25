package dev.tachyon.sentinel.data

/**
 * The home's layout, picked in APPEARANCE (07). SENTINEL is the home every switch on the HOME page shapes;
 * the others bring their own layout and keep the header, the dock and the gestures.
 */
enum class HomeStyle { SENTINEL, CLASSIC, SIGNAL, DECK, POSTER, BRIEF, BANDS }

/** The INDEX's layout. Each home has one made for it, in the same place in the list (POSTER's is COLUMNS); DASH left on 25 Dec, a phone that had it loads SENTINEL. */
enum class IndexStyle { SENTINEL, CLASSIC, SIGNAL, DECK, COLUMNS, BRIEF, BANDS }

/** The INDEX made for this home. */
val HomeStyle.index get() = if (this == HomeStyle.POSTER) IndexStyle.COLUMNS else IndexStyle.valueOf(name)

/** POSTER, BRIEF and BANDS fill the screen down to the UNITS handle, so they turn the dock off by themselves. */
val HomeStyle.dockless get() = this == HomeStyle.POSTER || this == HomeStyle.BRIEF || this == HomeStyle.BANDS

/** The INDEX in use: the home's own while MATCH THE HOME is on, else the one picked. */
val Settings.indexNow get() = if (matchIndex) homeStyle.index else indexStyle

/** Whether home shows the dock: DOCK is on and the home has room for one. */
val Settings.dockOn get() = showDock && !homeStyle.dockless

fun Settings.pickHome(h: HomeStyle) = copy(homeStyle = h, indexStyle = if (matchIndex) h.index else indexStyle)

/** Picking an INDEX that isn't the home's own turns MATCH THE HOME off; picking the home's own turns it back on. */
fun Settings.pickIndex(i: IndexStyle) = copy(indexStyle = i, matchIndex = i == homeStyle.index)

fun Settings.matchHome(on: Boolean) = copy(matchIndex = on, indexStyle = if (on) homeStyle.index else indexStyle)

/** The apps used most, for MOST USED and the pinned rows: by launches, then by name; never hidden or private ones. */
fun mostUsed(apps: List<AppEntry>, s: Settings, uses: Map<String, Int>, n: Int): List<AppEntry> =
    apps.filter { it.key !in s.hidden && it.key !in s.privateApps }
        .sortedWith(compareByDescending<AppEntry> { uses[it.key] ?: 0 }.thenBy { it.label(s) }).take(n)

/** Apps by their first letter, the letters in order, for COLUMNS' group marks and SIGNAL's letter wheel. */
fun lettersOf(list: List<AppEntry>, s: Settings): List<Char> = list.map { letterOf(it.label(s)) }.distinct().sorted()
