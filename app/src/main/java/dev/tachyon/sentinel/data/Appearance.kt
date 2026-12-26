package dev.tachyon.sentinel.data

/**
 * The home's layout, picked in APPEARANCE (07). SENTINEL is the home every switch on the HOME page shapes;
 * the others bring their own layout and keep the header, the dock and the gestures.
 */
enum class HomeStyle { SENTINEL, CLASSIC, SIGNAL, DASH, DECK, POSTER, BRIEF, BANDS }

/** The INDEX's layout. Each home has one made for it, in the same place in the list (POSTER's is COLUMNS). */
enum class IndexStyle { SENTINEL, CLASSIC, SIGNAL, DASH, DECK, COLUMNS, BRIEF, BANDS }

/** The INDEX made for this home. */
val HomeStyle.index get() = IndexStyle.entries[ordinal]

/** DASH's four modes and the kinds of app each one brings to the top. */
enum class DashMode(val kinds: List<AppCategory>) {
    WORK(listOf(AppCategory.WORK, AppCategory.TOOLS)),
    PLAY(listOf(AppCategory.GAMES, AppCategory.MEDIA)),
    FOCUS(listOf(AppCategory.WORK, AppCategory.HEALTH)),
    REST(listOf(AppCategory.MEDIA, AppCategory.PHOTOS, AppCategory.HEALTH)),
}

/** A mode's four apps: those of its kinds, most used first, then by name. */
fun modeApps(apps: List<AppEntry>, s: Settings, uses: Map<String, Int>, mode: DashMode): List<AppEntry> =
    apps.filter { it.type(s) in mode.kinds && it.key !in s.hidden && it.key !in s.privateApps }
        .sortedWith(compareByDescending<AppEntry> { uses[it.key] ?: 0 }.thenBy { it.label(s) }).take(4)

/**
 * The readouts a home shows, each one changed by holding it. SENTINEL's are the three of READOUTS (10); POSTER's
 * table can also show the seconds, saved as null. DASH's are REST's evening rows; BANDS' are blocks as tall as their values.
 */
fun defaultSlots(h: HomeStyle): List<Readout?> = when (h) {
    HomeStyle.CLASSIC -> listOf(Readout.WX, Readout.RAIN)
    HomeStyle.SIGNAL -> listOf(Readout.PWR, Readout.NET, Readout.ALARM)
    HomeStyle.DECK -> listOf(Readout.PWR, Readout.NOTIF, Readout.STEPS, Readout.NEXT, Readout.WX, Readout.SUN)
    HomeStyle.POSTER -> listOf(Readout.PWR, Readout.WX, Readout.NOTIF, Readout.NEXT, Readout.RAIN, null)
    HomeStyle.BRIEF -> listOf(Readout.WX, Readout.NEXT, Readout.PWR)
    HomeStyle.DASH -> listOf(Readout.ALARM, Readout.SUN, Readout.SCREEN)
    HomeStyle.BANDS -> listOf(Readout.DAY, Readout.PWR)
    HomeStyle.SENTINEL -> emptyList()
}

/** What [h]'s readouts show now; a saved list of the wrong length (an older version) falls back to the default. */
fun Settings.slotsOf(h: HomeStyle): List<Readout?> =
    if (h == HomeStyle.SENTINEL) slots else homeSlots[h]?.takeIf { it.size == defaultSlots(h).size } ?: defaultSlots(h)

/** Puts [r] in [h]'s slot [i]; when it already shows elsewhere on that home the two swap. Only POSTER takes the seconds (null). */
fun Settings.pickHomeSlot(h: HomeStyle, i: Int, r: Readout?): Settings = when {
    h == HomeStyle.SENTINEL -> if (r == null) this else copy(slots = pickSlot(slots, i, r))
    r == null && h != HomeStyle.POSTER -> this
    else -> copy(homeSlots = homeSlots + (h to pickSlot(slotsOf(h), i, r)))
}

/** A home's bigger cards, each changed by holding it, like the readouts. ORB is SIGNAL's own and MODE DASH's. */
enum class HomeCard(val title: String) {
    WEATHER("WEATHER"), PLAYER("PLAYER"), DAY("THE DAY"), CHART("HOUR BY HOUR"), SIGNALS("SIGNALS"), TIME("TIME"), ORB("LETTER ORB"), MODE("MODES"),
}

/** The cards each home starts with; CLASSIC has its own widgets, SENTINEL and POSTER none. */
fun defaultCards(h: HomeStyle): List<HomeCard> = when (h) {
    HomeStyle.SIGNAL -> listOf(HomeCard.ORB, HomeCard.CHART)
    HomeStyle.DASH -> listOf(HomeCard.MODE)
    HomeStyle.DECK -> listOf(HomeCard.PLAYER, HomeCard.WEATHER)
    HomeStyle.BRIEF -> listOf(HomeCard.WEATHER, HomeCard.PLAYER)
    HomeStyle.BANDS -> listOf(HomeCard.WEATHER, HomeCard.PLAYER)
    HomeStyle.SENTINEL, HomeStyle.CLASSIC, HomeStyle.POSTER -> emptyList()
}

/** What a card on [h] can be: every shared card, plus the home's own. */
fun cardsFor(h: HomeStyle): List<HomeCard> = HomeCard.entries.filter { it != HomeCard.ORB && it != HomeCard.MODE } +
    listOfNotNull(HomeCard.ORB.takeIf { h == HomeStyle.SIGNAL }, HomeCard.MODE.takeIf { h == HomeStyle.DASH })

/** What [h]'s cards show now; a saved list of the wrong length falls back to the default. */
fun Settings.cardsOf(h: HomeStyle): List<HomeCard> = homeCards[h]?.takeIf { it.size == defaultCards(h).size } ?: defaultCards(h)

/** Puts [c] on [h]'s card [i]; when it already shows elsewhere on that home the two swap. */
fun Settings.pickHomeCard(h: HomeStyle, i: Int, c: HomeCard): Settings =
    if (c !in cardsFor(h) || i !in cardsOf(h).indices) this else copy(homeCards = homeCards + (h to pickSlot(cardsOf(h), i, c)))

/** Whether the home in use shows [c], so its data only loads when something shows it. */
fun Settings.usesCard(c: HomeCard) = c in cardsOf(homeStyle)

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
