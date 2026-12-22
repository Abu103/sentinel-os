package dev.tachyon.sentinel.data

import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow

/**
 * Search everything: the INDEX's query answers a plain sum, finds people, and hands the rest to the web.
 * The sums are evaluated here so they test on any machine; contacts and the web open from the screens.
 */

/** One row above the app results: a sum's answer, a contact, or the hand-off to the web. */
sealed class Hit {
    data class Sum(val query: String, val answer: String) : Hit()
    data class Person(val name: String, val detail: String) : Hit()
    data class Web(val query: String) : Hit()
}

/** A person the launcher may dial or message; [detail] is the number or the address shown under the name. */
data class Contact(val name: String, val detail: String)

/** The contacts whose name holds [q], ones that start with it first, at most [n]. */
fun contactsMatching(all: List<Contact>, q: String, n: Int = 5): List<Contact> {
    val t = q.trim()
    if (t.isEmpty()) return emptyList()
    return all.filter { it.name.contains(t, true) }
        .sortedWith(compareByDescending<Contact> { it.name.startsWith(t, true) }.thenBy { it.name }).take(n)
}

/** A sum is made of digits, decimals and + - * / % ^ with parentheses and spaces; anything else is a search. */
private val sumShape = Regex("""[\d.+\-*/%^()\s]+""")

/** Evaluates a plain sum: "+ - * / % ^", parentheses, unary minus and decimals. Null when [q] is not one. */
fun evalMath(q: String): Double? {
    val t = q.trim()
    if (t.isEmpty() || !sumShape.matches(t) || !t.any { it.isDigit() } || !t.any { it in "+-*/%^" }) return null
    val values = ArrayDeque<Double>(); val ops = ArrayDeque<Char>()
    val prec = mapOf('u' to 4, '^' to 3, '*' to 2, '/' to 2, '%' to 2, '+' to 1, '-' to 1)
    val right = setOf('^')
    var bad = false
    // folds one operator off the stack into the values; false when the sum has nothing to fold, or divides by zero
    fun apply(op: Char) {
        if (op == 'u') {
            val v = values.removeLastOrNull(); if (v == null) { bad = true; return }
            values.addLast(-v); return
        }
        val b = values.removeLastOrNull() ?: run { bad = true; return }
        val a = values.removeLastOrNull() ?: run { bad = true; return }
        val r = when (op) {
            '+' -> a + b; '-' -> a - b; '*' -> a * b
            '/' -> if (b == 0.0) { bad = true; return } else a / b
            '%' -> if (b == 0.0) { bad = true; return } else a % b
            else -> a.pow(b)
        }
        values.addLast(r)
    }
    // drains every operator that must go before [op] does
    fun drain(op: Char) { while (!bad && ops.isNotEmpty() && ops.last() != '(' &&
        (prec[ops.last()]!! > prec[op]!! || (prec[ops.last()] == prec[op] && op !in right))) apply(ops.removeLast()) }

    var i = 0; var wantValue = true
    while (i < t.length && !bad) {
        val c = t[i]
        when {
            c.isWhitespace() -> {}
            c.isDigit() || c == '.' -> {
                val end = t.indexOfFirst(i) { !it.isDigit() && it != '.' }.let { if (it < 0) t.length else it }
                val v = t.substring(i, end).toDoubleOrNull() ?: return null
                values.addLast(v); i = end - 1; wantValue = false
            }
            c == '(' -> { ops.addLast(c); wantValue = true }
            c == ')' -> {
                while (!bad && ops.isNotEmpty() && ops.last() != '(') apply(ops.removeLast())
                if (ops.isEmpty()) bad = true else ops.removeLast()
                wantValue = false
            }
            else -> when {
                wantValue && c == '-' -> ops.addLast('u') // a minus where a value belongs is a sign
                wantValue -> bad = true // an operator where a value belongs is not a sum
                else -> { drain(c); ops.addLast(c); wantValue = true }
            }
        }
        i++
    }
    while (!bad && ops.isNotEmpty()) { if (ops.last() == '(') bad = true else apply(ops.removeLast()) }
    if (bad || wantValue) return null
    return values.singleOrNull()
}

private inline fun String.indexOfFirst(from: Int, test: (Char) -> Boolean): Int {
    for (j in from until length) if (test(this[j])) return j
    return -1
}

/** The sum's answer to show: "= 36", or null when [q] is not a sum the HUD can answer. */
fun mathAnswer(q: String): String? = evalMath(q)?.takeIf { it.isFinite() }?.let { r ->
    "= " + if (r == r.toLong().toDouble() && abs(r) < 1e15) r.toLong().toString()
    else String.format(Locale.ROOT, "%.6g", r).trimEnd('0').trimEnd('.')
}
