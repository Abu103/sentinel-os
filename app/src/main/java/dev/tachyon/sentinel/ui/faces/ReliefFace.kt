package dev.tachyon.sentinel.ui.faces

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalMotion
import dev.tachyon.sentinel.ui.theme.LocalTokens
import kotlinx.coroutines.launch

// on a grid where a digit is 6 wide and 10 high: blocks of 2, a 2-wide colon, 1.1 between, and depth back to the lower left
private const val DIGIT = 6f
private const val COLON = 2f
private const val GAP = 1.1f
private const val DEPTH = .7f
private const val WIDTH = 4 * DIGIT + COLON + 4 * GAP + DEPTH

/**
 * RELIEF: hollow digits built from 3×5 blocks, pushed back into hatched depth in the accent, lit from the top right.
 * A digit that changes sinks into its depth like a pressed key and comes back up. Seconds run along a rail below.
 */
@Composable
fun ReliefFace(c: ClockState, s: Settings) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val motion = LocalMotion.current
    val digits = c.hh + c.mm
    val presses = remember { List(4) { Animatable(0f) } }
    var last by remember { mutableStateOf(digits) }
    LaunchedEffect(digits) {
        val was = last; last = digits
        if (motion) digits.indices.filter { was.getOrNull(it) != digits[it] }.forEach { i ->
            launch { presses[i].snapTo(0f); presses[i].animateTo(1f, tween(380, easing = LinearEasing)); presses[i].snapTo(0f) }
        }
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Gap.M)) {
        Canvas(Modifier.size(300.dp, (300f / WIDTH * (10 + DEPTH)).dp).drawWithCache {
            val u = size.width / WIDTH; val d = DEPTH * u
            // the blocks of each slot (digit, digit, colon, digit, digit), and each slot as one shape with no seams between blocks
            var x = d
            val blockRects = (digits.take(2) + ":" + digits.drop(2)).map { ch ->
                blocksOf(ch).map { (bx, by) -> Rect(x + bx * u, by * u, x + (bx + 2) * u, (by + 2) * u) }.also { x += ((if (ch == ':') COLON else DIGIT) + GAP) * u }
            }
            val slots = blockRects.map { rects -> rects.fold(Path()) { p, r -> Path.combine(PathOperation.Union, p, Path().apply { addRect(r) }) } }
            val top = Stroke(2.4f / 14f * u); val back = Stroke(1.4f / 14f * u)
            val pitch = 5f / 14f * u; val line = 2.2f / 14f * u
            onDrawBehind {
                slots.forEachIndexed { i, face ->
                    // the colon never presses; digits 0,1 are slots 0,1 and digits 2,3 are slots 3,4
                    val p = if (i == 2) 0f else presses[if (i < 2) i else i - 1].value
                    val k = if (p > 0f) pressDepth(p) else 0f
                    val depth = d * (1 - k); val sink = d * k
                    translate(-sink, sink) {
                        if (depth > .5f) {
                            // the depth: every block swept back to the lower left, minus the hollow face in front of it
                            val swept = Path().apply { blockRects[i].forEach { r -> moveTo(r.left, r.top); lineTo(r.right, r.top); lineTo(r.right, r.bottom); lineTo(r.right - depth, r.bottom + depth); lineTo(r.left - depth, r.bottom + depth); lineTo(r.left - depth, r.top + depth); close() } }
                            clipPath(swept) {
                                clipPath(face, ClipOp.Difference) {
                                    val b = swept.getBounds()
                                    var x = b.left - b.height
                                    while (x < b.right + b.height) { drawLine(accent, Offset(x, b.top), Offset(x - b.height, b.bottom), line, StrokeCap.Butt); x += pitch * 1.414f }
                                    translate(-depth, depth) { drawPath(face, accent, style = back) }
                                }
                            }
                        }
                        drawPath(face, t.fg, style = top)
                    }
                }
            }
        }) {}
        if (s.secs) Canvas(Modifier.size(300.dp, 14.dp)) {
            val y = 4.dp.toPx()
            drawLine(t.fg.copy(alpha = .18f), Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
            for (i in 0..59) {
                val x = 2.dp.toPx() + i * (size.width - 4.dp.toPx()) / 59; val now = i == c.second
                drawLine(if (now) accent else t.fg.copy(alpha = if (i < c.second) .9f else .22f), Offset(x, if (now) 0f else y),
                    Offset(x, if (now || i % 15 == 0) size.height else 9.dp.toPx()), (if (now) 2.4f else 1.3f).dp.toPx())
            }
        }
        if (c.date != null || c.ampm.isNotEmpty() || s.secs) Row(Modifier.width(300.dp), verticalAlignment = Alignment.CenterVertically) {
            HudText(c.date?.let { "${c.dayName.take(3)} · ${c.dayOfMonth} ${c.month}" } ?: "", size = 10.sp, color = t.dim, spacing = 0.3.em)
            Spacer(Modifier.weight(1f))
            HudText(listOfNotNull(c.ampm.ifEmpty { null }, if (s.secs) "SEC ${c.ss}" else null).joinToString(" · "), size = 10.sp, spacing = 0.3.em)
        }
    }
}

/** The top-left corners, in grid units, of the blocks a character is built from. */
private fun blocksOf(ch: Char): List<Pair<Float, Float>> =
    if (ch == ':') listOf(0f to 2.4f, 0f to 6f)
    else blockGlyph(ch).withIndex().filter { it.value == '1' }.map { (i, _) -> (i % 3) * 2f to (i / 3) * 2f }
