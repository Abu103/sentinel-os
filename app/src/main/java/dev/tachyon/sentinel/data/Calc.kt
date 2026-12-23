package dev.tachyon.sentinel.data

import kotlin.math.pow

/**
 * The math search answers: numbers with + − × ÷ ^ %, brackets, and a comma or point for decimals ("12*8+4", "2^10", "15%*80").
 * Null for anything that isn't a sum, so a plain number or a word never shows a math card.
 */
fun calc(text: String): Double? {
    val s = text.replace(" ", "").replace('×', '*').replace('x', '*').replace('X', '*').replace('÷', '/').replace(',', '.')
    if (s.isEmpty() || s.none { it in "+-*/^%" } || s.any { !it.isDigit() && it !in ".+-*/^%()" }) return null
    var i = 0
    fun peek() = s.getOrNull(i)
    lateinit var sum: () -> Double
    fun atom(): Double = when {
        peek() == '-' -> { i++; -atom() }
        peek() == '(' -> { i++; sum().also { if (peek() != ')') error("bracket"); i++ } }
        else -> { val start = i; while (peek()?.let { it.isDigit() || it == '.' } == true) i++; s.substring(start, i).toDouble() }
    }
    fun percent(): Double { var v = atom(); while (peek() == '%') { i++; v /= 100 }; return v }
    fun power(): Double { val b = percent(); return if (peek() == '^') { i++; b.pow(power()) } else b }
    fun product(): Double {
        var v = power()
        while (peek() == '*' || peek() == '/') { val op = s[i++]; val r = power(); v = if (op == '*') v * r else v / r }
        return v
    }
    sum = { var v = product(); while (peek() == '+' || peek() == '-') { val op = s[i++]; val r = product(); v = if (op == '+') v + r else v - r }; v }
    return runCatching { sum().takeIf { i == s.length && it.isFinite() } }.getOrNull()
}

/** The answer as it reads best: no ".0", at most eight decimals, thousands apart. */
fun calcText(v: Double): String =
    if (v == Math.rint(v) && kotlin.math.abs(v) < 1e15) "%,d".format(java.util.Locale.US, v.toLong())
    else "%,.8f".format(java.util.Locale.US, v).trimEnd('0').trimEnd('.')
