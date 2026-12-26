package dev.tachyon.sentinel.data

const val MAX_DOCK = 5
/** The fewest typed characters that can open an app on its own. */
const val AUTO_LAUNCH_MIN = 2
/** How long the INDEX waits after the last keystroke before opening a unique match. */
const val AUTO_LAUNCH_DELAY_MS = 400L

fun visibleApps(apps: List<AppEntry>, s: Settings, query: String, unlocked: Boolean, uses: Map<String, Int>,
                lasts: Map<String, Long> = emptyMap()): List<AppEntry> {
    val q = query.trim()
    val byLabel = compareBy<AppEntry> { it.label(s) }
    val order = when (s.sort) {
        Sort.AZ -> byLabel
        Sort.ZA -> byLabel.reversed()
        Sort.USAGE -> compareByDescending<AppEntry> { uses[it.key] ?: 0 }.then(byLabel)
        // smart: the ones you went to last first, then the often-used, then A–Z
        Sort.SMART -> compareByDescending<AppEntry> { lasts[it.key] ?: 0L }.thenByDescending { uses[it.key] ?: 0 }.then(byLabel)
        Sort.TYPE -> compareBy<AppEntry> { it.type(s).ordinal }.then(byLabel)
        Sort.CUSTOM -> compareBy<AppEntry> { s.order.indexOf(it.key).let { i -> if (i < 0) Int.MAX_VALUE else i } }.then(byLabel)
    }
    val shown = apps.filter { a ->
        val visible = a.key !in s.privateApps && (a.key !in s.hidden || (unlocked && (s.listHidden || (q.isNotEmpty() && s.hiddenSearch))))
        visible && (!s.favFilter || a.key in s.favs) && (s.catFilter == null || a.type(s) == s.catFilter)
    }
    if (q.isEmpty()) return shown.sortedWith(order)
    // fuzzy matches rank close before loose, with the active sort breaking ties
    return shown.mapNotNull { a -> unitMatchCost(q, a, s)?.let { a to it } }
        .sortedWith { (a, ca), (b, cb) -> val rank = ca.compareTo(cb); if (rank != 0) rank else order.compare(a, b) }
        .map { it.first }
}

/** A unit from the work profile: another user on the phone, never the personal one. */
val AppEntry.work get() = userId != 0

/** Whether the work profile has a unit the INDEX may show: installed, not hidden and not private. */
fun hasWork(apps: List<AppEntry>, s: Settings) = apps.any { it.work && it.key !in s.hidden && it.key !in s.privateApps }

/** The chips of the INDEX filter row: ALL, plus WORK when a work-profile unit is there to show. */
fun chipsFor(apps: List<AppEntry>, s: Settings): List<String> = if (hasWork(apps, s)) listOf("ALL", "WORK") else listOf("ALL")

/** Whether [a] passes the picked INDEX chip: WORK keeps only the work profile's units; hidden and private units never pass. */
fun chipKeeps(a: AppEntry, chip: String, s: Settings): Boolean =
    a.key !in s.hidden && a.key !in s.privateApps && (chip != "WORK" || a.work)

/**
 * The app a typed query opens by itself: any part of its displayed label, case-insensitively, never a private or
 * hidden one. An exact label match wins and only opens when unique; otherwise a unique substring match wins; if there
 * is none, a unique fuzzy match (subsequence or one small typo) may open. Two matches at the same step stay closed.
 */
fun autoLaunchTarget(apps: List<AppEntry>, s: Settings, query: String): AppEntry? {
    val q = query.trim()
    if (q.length < AUTO_LAUNCH_MIN) return null
    val candidates = apps.filter { it.key !in s.hidden && it.key !in s.privateApps }
        .mapNotNull { a -> fuzzyMatch(q, a.label(s))?.let { a to it.kind } }
    val exact = candidates.filter { it.second == FuzzyKind.EXACT }.map { it.first }
    if (exact.isNotEmpty()) return exact.singleOrNull()
    val inside = candidates.filter { it.second == FuzzyKind.PREFIX || it.second == FuzzyKind.CONTAINS }.map { it.first }
    if (inside.isNotEmpty()) return inside.singleOrNull()
    return candidates.map { it.first }.singleOrNull()
}

/** The four apps launched last, newest first, for the INDEX's recent row; keys that are gone, hidden or private stay out. */
fun recentKeys(lasts: Map<String, Long>, s: Settings, installed: Set<String>, n: Int = 4): List<String> =
    lasts.entries.filter { it.key in installed && it.key !in s.hidden && it.key !in s.privateApps }
        .sortedByDescending { it.value }.take(n).map { it.key }

/** How many apps the launcher admits to: hidden ones are left out of every count, so nothing hints they exist. */
fun unitCount(apps: List<AppEntry>, s: Settings) = apps.count { it.key !in s.hidden && it.key !in s.privateApps }

fun dockApps(apps: List<AppEntry>, s: Settings): List<AppEntry> {
    val byKey = apps.associateBy { it.key }
    return s.dockKeys.filter { it !in s.hidden && it !in s.privateApps }.mapNotNull { byKey[it] }.take(MAX_DOCK)
}

/** Drops references to apps that are no longer installed. */
fun Settings.pruned(existing: Set<String>): Settings = copy(
    favs = favs.filter { it in existing },
    dock = dock?.filter { it in existing },
    customIcons = customIcons.filterKeys { it in existing },
    hidden = hidden.filter { it in existing },
    privateApps = privateApps.filter { it in existing },
    focusApps = focusApps.filter { it in existing },
    order = order.filter { it in existing },
    labels = labels.filterKeys { it in existing },
    categories = categories.filterKeys { it in existing },
)

/** The dock's own list, or the first favorites when none was set yet. */
val Settings.dockKeys: List<String> get() = dock ?: favs

private val Settings.dockFull get() = dockKeys.count { it !in hidden } >= MAX_DOCK

/** Favorites have no limit and never touch the dock (the dock's list is pinned first, so it cannot follow them). */
fun Settings.toggleFav(key: String): Settings = copy(favs = if (key in favs) favs - key else favs + key, dock = dockKeys)

/** Adds to or removes from the dock only; favorites stay as they are. Unchanged when the dock is full. */
fun Settings.toggleDock(key: String): Settings = when {
    key in dockKeys -> copy(dock = dockKeys - key)
    dockFull -> this
    else -> copy(dock = dockKeys + key)
}

fun Settings.moveInDock(key: String, dir: Int) = copy(dock = dockKeys.move(key, dir))

/** Puts [new] in [old]'s slot; [old] leaves the dock but stays a favorite. */
fun Settings.replaceInDock(old: String, new: String) = copy(dock = dockKeys.map { if (it == old) new else it }.distinct())

/** Swaps [key] with its neighbour in direction [dir]; unchanged at the edges or when absent. */
fun List<String>.move(key: String, dir: Int): List<String> {
    val i = indexOf(key); val j = i + dir
    if (i < 0 || j !in indices) return this
    return toMutableList().apply { this[i] = this[j]; this[j] = key }
}

/** The INDEX as it opens: filters cleared unless the user chose to keep them. Sort is a preference and stays. */
fun Settings.freshIndex() = if (keepFilters) this else copy(catFilter = null, favFilter = false)

/** The letter an app files under: accents dropped, anything that is not A–Z goes under '#'. */
fun letterOf(label: String): Char =
    java.text.Normalizer.normalize(label.trim().take(1), java.text.Normalizer.Form.NFD).firstOrNull()?.uppercaseChar()?.takeIf { it in 'A'..'Z' } ?: '#'

/** The units whose name starts with [letter], in list order, for FOCUS SEARCH. */
fun underLetter(list: List<AppEntry>, s: Settings, letter: Char) = list.filter { letterOf(it.label(s)) == letter }

/** Each letter's first position in the list, for the alphabet strip. */
fun letterIndex(labels: List<String>): Map<Char, Int> = buildMap { labels.forEachIndexed { i, l -> putIfAbsent(letterOf(l), i) } }

/** Moves a unit into PRIVATE or back out. */
fun Settings.togglePrivate(key: String) = copy(privateApps = if (key in privateApps) privateApps - key else privateApps + key)

/** The private units, in name order. */
fun privateUnits(apps: List<AppEntry>, s: Settings) = apps.filter { it.key in s.privateApps }.sortedBy { it.label(s) }
