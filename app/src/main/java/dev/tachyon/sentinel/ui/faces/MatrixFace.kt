package dev.tachyon.sentinel.ui.faces

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalMotion
import dev.tachyon.sentinel.ui.theme.LocalTokens
import kotlinx.coroutines.launch

private const val COLS = 48
private const val ROWS = 30

/**
 * MATRIX: a whole board of dots, the time lit in it at double size with a soft glow and the colon in accent.
 * The date runs in small dots along the top, the seconds fill a dot bar at the bottom. On the minute a changing digit
 * rains in column by column while a scan line sweeps down the board once.
 */
@Composable
fun MatrixFace(c: ClockState, s: Settings) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val motion = LocalMotion.current
    val digits = c.hh + c.mm
    val rain = remember { List(4) { Animatable(1f) } }
    val scan = remember { Animatable(1f) }
    var last by remember { mutableStateOf(digits) }
    LaunchedEffect(digits) {
        val was = last; last = digits
        if (!motion || was == digits) return@LaunchedEffect
        launch { scan.snapTo(0f); scan.animateTo(1f, tween(700, easing = LinearEasing)) }
        digits.indices.filter { was.getOrNull(it) != digits[it] }.forEach { i -> launch { rain[i].snapTo(0f); rain[i].animateTo(1f, tween(420, easing = LinearEasing)) } }
    }
    // which dots are lit: small text on top, the four digits, the seconds bar; only rebuilt when what they show changes
    val top = c.date?.let { "${c.dayName.take(3)} ${c.dateShort}" }.orEmpty()
    val small = remember(top, c.ampm) { buildMap<Pair<Int, Int>, Int> {
        var x = 1; for (ch in top) { dots(tinyGlyph(ch), 3) { cx, cy -> put(cx + x to 1 + cy, DIM) }; x += 4 }
        var r = COLS - 1 - c.ampm.length * 4 + 1; for (ch in c.ampm) { dots(tinyGlyph(ch), 3) { cx, cy -> put(r + cx to 1 + cy, LIT) }; r += 4 }
    } }
    Canvas(Modifier.fillMaxWidth().height((300f / COLS * ROWS).dp)) {
        val p = size.width / COLS; val r = p * .38f; val off = p * .2f
        val lit = HashMap<Pair<Int, Int>, Int>(small)
        val starts = intArrayOf(1, 12, 26, 37)
        digits.forEachIndexed { i, d ->
            val shown = rain[i].value
            glyph(d).forEachIndexed { row, bits -> bits.forEachIndexed { col, b ->
                if (b == '1' && col / 5f <= shown) for (a in 0..1) for (e in 0..1) lit[starts[i] + col * 2 + a to 9 + row * 2 + e] = LIT
            } }
        }
        for (row in intArrayOf(13, 18)) for (a in 0..1) for (e in 0..1) lit[23 + a to row + e] = ACCENT
        if (s.secs) for (i in 0 until 30) lit[9 + i to 27] = when { i == c.second / 2 -> ACCENT; i < c.second / 2 -> DIM; else -> OFF }
        val sweep = if (scan.value < 1f) scan.value * ROWS else -9f
        for (row in 0 until ROWS) for (col in 0 until COLS) {
            val at = Offset(col * p + p / 2, row * p + p / 2); val near = (1f - kotlin.math.abs(row - sweep) / 2.2f).coerceAtLeast(0f)
            when (val v = lit[col to row] ?: OFF) {
                OFF -> drawCircle(t.fg.copy(alpha = .07f + near * .1f), r * .5f, at)
                else -> {
                    val color = if (v == ACCENT) accent else t.fg; val a = if (v == DIM) .55f else 1f
                    drawCircle(color.copy(alpha = .16f * a), r + off * 2, at) // the glow
                    drawCircle(color.copy(alpha = (a + near * .3f).coerceAtMost(1f)), r, at)
                }
            }
        }
    }
}

private const val OFF = 0
private const val DIM = 1
private const val LIT = 2
private const val ACCENT = 3

/** Calls [lit] with the column and row of each lit dot in a [width]-wide glyph. */
private inline fun dots(bits: String, width: Int, lit: (Int, Int) -> Unit) = bits.forEachIndexed { i, b -> if (b == '1') lit(i % width, i / width) }
