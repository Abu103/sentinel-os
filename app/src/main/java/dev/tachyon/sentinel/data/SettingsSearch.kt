package dev.tachyon.sentinel.data

/** Words that carry no meaning in a search like "how do I turn off the sounds". */
private val filler = setOf(
    "a", "an", "the", "to", "of", "for", "on", "in", "at", "my", "me", "i", "it", "its", "is", "are", "and", "or", "how", "do", "does", "can",
    "want", "make", "set", "change", "turn", "get", "show", "with", "when", "where", "what", "which", "be", "not", "no", "please", "where's", "this", "that",
)

/** Lowercase words without accents ("ícones" finds ICONES), with "don't" read as "do not" and punctuation dropped. */
private fun words(text: String) = java.text.Normalizer.normalize(text.lowercase(), java.text.Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").replace('’', '\'').replace("n't", " not").split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }

/** Edits (insert, delete, swap a letter) between two short words, stopping early past [max]. */
private fun distance(a: String, b: String, max: Int): Int {
    if (kotlin.math.abs(a.length - b.length) > max) return max + 1
    var prev = IntArray(b.length + 1) { it }
    for (i in 1..a.length) {
        val cur = IntArray(b.length + 1).also { it[0] = i }
        for (j in 1..b.length) cur[j] = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
        prev = cur
    }
    return prev[b.length]
}

/** One searched word finds a word of the section: the start of it, a plural, or a typo or two in a longer word. */
private fun finds(q: String, w: String): Boolean = w.startsWith(q) || (w.length >= 4 && q.startsWith(w)) ||
    (q.length >= 4 && distance(q, w, if (q.length >= 7) 2 else 1) <= (if (q.length >= 7) 2 else 1))

/**
 * Whether a section matches the search: every meaningful word of [query] finds a word in [text], in any order,
 * so "don't disturb", "dnd" and "quiet mode" all find SILENT RUN. A query of only filler words matches as typed.
 */
fun searchMatches(query: String, text: String): Boolean {
    val have = words(text)
    val want = words(query).filter { it !in filler }
    if (want.isEmpty()) return text.contains(query.trim(), ignoreCase = true)
    return want.all { q -> have.any { w -> finds(q, w) } }
}
