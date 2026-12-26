package dev.tachyon.sentinel.data

import java.util.Locale

/** How close a fuzzy match is; lower [ordinal] ranks first: exact, prefix, substring, subsequence, typo. */
enum class FuzzyKind { EXACT, PREFIX, CONTAINS, SUBSEQUENCE, TYPO }

/** A match of a query against a label with its kind and rank cost; lower [cost] is closer. */
data class FuzzyMatch(val kind: FuzzyKind, val cost: Int)

/**
 * Matches [query] anywhere in [label], case-insensitively and trimmed: an exact label, a prefix, a substring
 * anywhere, then a subsequence (two or more characters in order with gaps) or one small typo (one edit, including
 * an adjacent transposition, for queries of three or more characters). Null when nothing matches.
 */
fun fuzzyMatch(query: String, label: String): FuzzyMatch? {
    val q = query.trim().lowercase(Locale.ROOT)
    val l = label.trim().lowercase(Locale.ROOT)
    if (q.isEmpty() || l.isEmpty()) return null
    if (l == q) return FuzzyMatch(FuzzyKind.EXACT, 0)
    if (l.startsWith(q)) return FuzzyMatch(FuzzyKind.PREFIX, 100)
    val at = l.indexOf(q)
    if (at >= 0) return FuzzyMatch(FuzzyKind.CONTAINS, 200 + minOf(at, 50))
    if (q.length >= 2) subsequenceCost(q, l)?.let { return FuzzyMatch(FuzzyKind.SUBSEQUENCE, 300 + minOf(it, 99)) }
    if (q.length >= 3) typoCost(q, l)?.let { return FuzzyMatch(FuzzyKind.TYPO, 400 + minOf(it, 99)) }
    return null
}

/** The cost of the best match on an app's displayed label or its original name, or null when neither matches. */
fun unitMatchCost(query: String, a: AppEntry, s: Settings): Int? =
    listOfNotNull(fuzzyMatch(query, a.label(s)), fuzzyMatch(query, a.name)).minOfOrNull { it.cost }

/** Gaps between the matched characters of [q] as an ordered subsequence of [label], or null when there is none. */
private fun subsequenceCost(q: String, label: String): Int? {
    var qi = 0; var first = -1; var last = -1
    for (i in label.indices) {
        if (qi < q.length && label[i] == q[qi]) {
            if (qi == 0) first = i
            last = i; qi++
        }
    }
    if (qi < q.length || first < 0) return null
    return (last - first + 1) - q.length
}

/** One edit (insert, delete, substitute, or swap two adjacent letters) between [q] and [word], or null. */
private fun typoCost(q: String, label: String): Int? {
    if (oneEdit(q, label)) return 1
    var start = 0; var word = 0
    while (start < label.length) {
        while (start < label.length && label[start].isWhitespace()) start++
        var end = start
        while (end < label.length && !label[end].isWhitespace()) end++
        if (end > start) {
            if (oneEdit(q, label.substring(start, end))) return 1 + word
            word++
        }
        start = end
    }
    return null
}

private fun oneEdit(q: String, l: String): Boolean {
    if (q == l) return false
    val diff = kotlin.math.abs(q.length - l.length)
    if (diff > 1) return false
    if (diff == 0) {
        var i = 0
        while (i < q.length && q[i] == l[i]) i++
        if (i == q.length) return false
        // one substitution
        if (q.substring(i + 1) == l.substring(i + 1)) return true
        // one adjacent transposition
        return i + 1 < q.length && q[i] == l[i + 1] && q[i + 1] == l[i] && q.substring(i + 2) == l.substring(i + 2)
    }
    val shorter = if (q.length < l.length) q else l
    val longer = if (q.length < l.length) l else q
    var i = 0
    while (i < shorter.length && shorter[i] == longer[i]) i++
    return shorter.substring(i) == longer.substring(i + 1)
}

/** GLOBAL SEARCH's UNIT results: private and hidden units rules stay as the INDEX; fuzzy matches rank first, then most used. */
fun searchUnits(apps: List<AppEntry>, s: Settings, query: String, uses: Map<String, Int>): List<AppEntry> {
    val q = query.trim()
    if (q.isEmpty()) return emptyList()
    val shown = apps.filter { it.key !in s.privateApps }
    return visibleApps(shown, s.copy(favFilter = false, catFilter = null), q, unlocked = true, uses)
        .sortedWith(compareBy<AppEntry> { unitMatchCost(q, it, s) ?: Int.MAX_VALUE }.thenByDescending { uses[it.key] ?: 0 })
}
