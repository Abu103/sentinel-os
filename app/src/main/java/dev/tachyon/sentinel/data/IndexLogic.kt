package dev.tachyon.sentinel.data

const val MAX_DOCK = 5

fun visibleApps(apps: List<AppEntry>, s: Settings, query: String, unlocked: Boolean, uses: Map<String, Int>,
                lasts: Map<String, Long> = emptyMap(), privateOpen: Boolean = false): List<AppEntry> {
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
    return apps.filter { a ->
        val shown = a.key !in s.hidden || (unlocked && (s.listHidden || (q.isNotEmpty() && s.hiddenSearch)))
        // private units stay away until the fingerprint says otherwise; focus keeps only what it allows, favorites always
        shown && (a.key !in s.privateApps || privateOpen) && (!s.focus || a.key in s.focusAllow || a.key in s.favs) &&
            (!s.favFilter || a.key in s.favs) && (s.catFilter == null || a.type(s) == s.catFilter) &&
            (q.isEmpty() || a.label(s).contains(q, ignoreCase = true) || a.name.contains(q, ignoreCase = true))
    }.sortedWith(order)
}

/** An app from the work profile; the INDEX's WORK chip keeps them together. */
val AppEntry.work get() = userId > 0

/** Whether the INDEX still shows anything with focus on and nothing allowed yet (favorites count as allowed). */
fun Settings.focusKeepsSomething(apps: List<AppEntry>) =
    apps.any { it.key in focusAllow || it.key in favs }

/** The four apps launched last, newest first, for the INDEX's recent row; keys that are gone or hidden stay out. */
fun recentKeys(lasts: Map<String, Long>, s: Settings, installed: Set<String>, n: Int = 4): List<String> =
    lasts.entries.filter { it.key in installed && it.key !in s.hidden && it.key !in s.privateApps }
        .sortedByDescending { it.value }.take(n).map { it.key }

/** How many apps the launcher admits to: hidden ones are left out of every count, so nothing hints they exist. */
fun unitCount(apps: List<AppEntry>, s: Settings) = apps.count { it.key !in s.hidden }

fun dockApps(apps: List<AppEntry>, s: Settings): List<AppEntry> {
    val byKey = apps.associateBy { it.key }
    return s.dockKeys.filter { it !in s.hidden }.mapNotNull { byKey[it] }.take(MAX_DOCK)
}

/** Drops references to apps that are no longer installed. */
fun Settings.pruned(existing: Set<String>): Settings = copy(
    favs = favs.filter { it in existing },
    dock = dock?.filter { it in existing },
    customIcons = customIcons.filterKeys { it in existing },
    hidden = hidden.filter { it in existing },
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

/** Swaps [key] with its neighbour in direction [dir]; unchanged at the edges or when absent. */
fun List<String>.move(key: String, dir: Int): List<String> {
    val i = indexOf(key); val j = i + dir
    if (i < 0 || j !in indices) return this
    return toMutableList().apply { this[i] = this[j]; this[j] = key }
}

/** The INDEX as it opens: filters cleared unless the user chose to keep them. Sort is a preference and stays. */
fun Settings.freshIndex() = if (keepFilters) this else copy(catFilter = null, favFilter = false)

/** The TABS/PAGES types this phone has, as chip words; WORK joins them when the profile has apps. */
fun chipsFor(apps: List<AppEntry>, s: Settings, counts: Map<AppCategory, Int>): List<String> =
    AppCategory.entries.filter { (counts[it] ?: 0) > 0 }.map { it.title } + listOfNotNull("WORK".takeIf { apps.any { a -> a.work && a.key !in s.hidden } })

/** Whether an app stays under a picked chip; null keeps everything. */
fun chipKeeps(a: AppEntry, s: Settings, chip: String?): Boolean = when {
    chip == null -> true
    chip == "WORK" -> a.work
    else -> a.type(s).title == chip && !a.work
}

/** The letter an app files under: accents dropped, anything that is not A–Z goes under '#'. */
fun letterOf(label: String): Char =
    java.text.Normalizer.normalize(label.trim().take(1), java.text.Normalizer.Form.NFD).firstOrNull()?.uppercaseChar()?.takeIf { it in 'A'..'Z' } ?: '#'

/** Each letter's first position in the list, for the alphabet strip. */
fun letterIndex(labels: List<String>): Map<Char, Int> = buildMap { labels.forEachIndexed { i, l -> putIfAbsent(letterOf(l), i) } }
