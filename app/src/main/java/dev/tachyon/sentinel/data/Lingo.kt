package dev.tachyon.sentinel.data

import java.time.DayOfWeek
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/** Which language the HUD speaks: the phone's (Portuguese when the phone is), or one picked in SYSTEM › LANGUAGE. */
enum class Language { AUTO, ENGLISH, PORTUGUESE }

fun Language.isPt(phone: Locale = Locale.getDefault()) = this == Language.PORTUGUESE || this == Language.AUTO && phone.language == "pt"

/**
 * Portuguese for the HUD's English text, from i18n/pt-BR.tsv. A line is looked up whole, then part by part around " · ", " // "
 * and " — ", and a part with numbers or a name in it matches a "{}" pattern. Sentinel's own names get names of their own in
 * Portuguese (INDEX is ARSENAL, SIGNALS is SINAIS); anything with small letters in it, like a song, stays as it is.
 */
object Lingo {
    @Volatile var pt = false
    val locale: Locale get() = if (pt) Locale.forLanguageTag("pt-BR") else Locale.ENGLISH

    private val table: Map<String, String> by lazy {
        Lingo::class.java.getResourceAsStream("/i18n/pt-BR.tsv")?.bufferedReader()?.useLines { lines ->
            lines.filter { '\t' in it }.associate { it.substringBefore('\t') to it.substringAfter('\t') }
        }.orEmpty()
    }

    // the longest patterns first, so "{} OF {} TODAY" wins over "{} OF {}"
    private val patterns by lazy {
        table.filterKeys { "{}" in it }.entries.sortedByDescending { it.key.length }.map { (k, v) ->
            Regex(k.split("{}").joinToString("(.+?)") { Regex.escape(it) }) to (v to (k.count { it.isLetter() } >= 5))
        }
    }
    private val seen = ConcurrentHashMap<String, String>()
    private val seps = Regex(" · | // | — |\n")

    fun tr(text: String): String {
        if (!pt || text.isBlank() || text.any { it.isLowerCase() }) return text
        if (seen.size > 4000) seen.clear()
        return seen.getOrPut(text) { table[text] ?: whole(text) }
    }

    /** The pairs every lookup reads, for the tests. */
    internal val entries get() = table

    private fun whole(text: String): String {
        val parts = seps.findAll(text).toList()
        if (parts.isEmpty()) return part(text)
        val out = StringBuilder(); var at = 0
        for (m in parts) { out.append(part(text.substring(at, m.range.first))).append(m.value); at = m.range.last + 1 }
        return out.append(part(text.substring(at))).toString()
    }

    private fun part(p: String): String {
        val core = p.trim().takeIf { it.isNotEmpty() } ?: return p
        val hit = table[core] ?: pattern(core) ?: return p
        return p.replace(core, hit)
    }

    // a pattern made mostly of blanks ("{} TO {}") only takes numbers, so a name with "TO" in it stays as it is
    private fun pattern(p: String): String? {
        for ((re, out) in patterns) {
            val m = re.matchEntire(p) ?: continue
            val values = m.groupValues.drop(1)
            if (!out.second && values.none { v -> v.any { it.isDigit() } }) continue
            // a name in the blank gets its own name too ("APPLY ORBIT" is "APLICAR ÓRBITA"), a city or a number stays
            val gaps = out.first.split("{}")
            return gaps.drop(1).foldIndexed(gaps[0]) { i, acc, gap -> acc + values.getOrElse(i) { "" }.let { table[it] ?: it } + gap }
        }
        return null
    }

    fun day(d: DayOfWeek, full: Boolean = false) = d.getDisplayName(if (full) TextStyle.FULL else TextStyle.SHORT, locale).trimEnd('.').uppercase(locale)
    fun month(m: Month) = m.getDisplayName(TextStyle.SHORT, locale).trimEnd('.').uppercase(locale)
}

fun tr(text: String) = Lingo.tr(text)
