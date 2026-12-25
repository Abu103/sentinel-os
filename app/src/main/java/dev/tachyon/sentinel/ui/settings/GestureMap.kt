package dev.tachyon.sentinel.ui.settings

import dev.tachyon.sentinel.ui.picked
import dev.tachyon.sentinel.ui.onPicked

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Action
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.Lucide
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalMotion
import dev.tachyon.sentinel.ui.theme.LocalTokens

/** One home gesture: what it's called, how it moves, what it does now, what it can do, and how to save a new choice. */
class GestureSpec(val label: String, val move: Move, val current: Action, val options: List<Action>, val set: (Settings, Action) -> Settings)

/** How a gesture is drawn in its little demo. */
enum class Move { UP, DOWN, LEFT, RIGHT, DOUBLE_TAP, HOLD, TWO_DOWN, PINCH }

/** The action after [current] in [options], round again after the last. */
fun nextAction(current: Action, options: List<Action>): Action = options[(options.indexOf(current) + 1) % options.size]

/**
 * GESTURES as cards: each gesture plays its move in a small phone, with what it opens beside it. Tapping a card opens
 * it in place with its choices as chips; one card is open at a time.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GestureCards(gestures: List<GestureSpec>, names: Map<Action, String>, onUpdate: ((Settings) -> Settings) -> Unit) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    var open by remember { mutableIntStateOf(0) }
    Column(verticalArrangement = Arrangement.spacedBy(Gap.S)) {
        gestures.forEachIndexed { i, g ->
            val lit = i == open; val turn by animateFloatAsState(if (lit) 90f else 0f, label = "chevron")
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(t.fg.copy(alpha = .055f)).padding(Gap.M)) {
                HudButton({ open = if (lit) -1 else i }, Modifier.fillMaxWidth().testTag("gesture$i"), label = "${g.label}: ${names.getValue(g.current)}") {
                    Row(horizontalArrangement = Arrangement.spacedBy(Gap.M), verticalAlignment = Alignment.CenterVertically) {
                        MoveDemo(g.move, Modifier.size(46.dp, 76.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            HudText(g.label, size = 11.sp, spacing = 0.18.em)
                            HudText(names.getValue(g.current), size = 9.sp, color = if (lit) accent else t.dim, spacing = 0.22.em)
                        }
                        LineIcon(Lucide.CHEVRON_RIGHT, Modifier.rotate(turn), size = 16.dp, color = t.dim)
                    }
                }
                AnimatedVisibility(lit, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                    FlowRow(Modifier.fillMaxWidth().padding(start = 58.dp, top = Gap.M), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        g.options.forEach { a ->
                            val on = a == g.current; val chip = RoundedCornerShape(12.dp)
                            HudButton({ onUpdate { g.set(it, a) } }, Modifier.height(36.dp).clip(chip).background(if (on) picked() else t.fg.copy(alpha = .07f), chip).testTag("gesture${i}_$a")) {
                                HudText(names.getValue(a), Modifier.padding(horizontal = 13.dp), size = 9.sp, color = if (on) onPicked() else t.fg, spacing = 0.2.em)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** A little phone playing [move] on a loop: the finger as an accent dot with its trail, taps as rings. Still when MOTION is off. */
@Composable
fun MoveDemo(move: Move, modifier: Modifier = Modifier) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val p = if (LocalMotion.current) rememberInfiniteTransition(label = "move").animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart), label = "p").value else .5f
    Canvas(modifier) {
        drawRoundRect(t.fg.copy(alpha = .22f), Offset(1f, 1f), Size(size.width - 2f, size.height - 2f), CornerRadius(12.dp.toPx()), style = Stroke(1.dp.toPx()))
        val r = 6.dp.toPx(); val c = Offset(size.width / 2, size.height / 2); val dy = size.height * .28f
        // the finger travels in the first half, waits, and fades before the loop starts again
        val run = (p / .55f).coerceIn(0f, 1f).let { 1 - (1 - it) * (1 - it) * (1 - it) }
        val alpha = when { p < .08f -> p / .08f; p < .5f -> 1f; p < .62f -> 1 - (p - .5f) / .12f; else -> 0f }
        fun swipe(from: Offset, to: Offset) {
            drawLine(accent.copy(alpha = .25f), from, to, 2.dp.toPx(), StrokeCap.Round)
            drawCircle(accent.copy(alpha = alpha), r, lerp(from, to, run))
        }
        fun ring(at: Offset, start: Float) { val k = ((p - start) / .5f).coerceIn(0f, 1f); if (k in 0.01f..0.99f) drawCircle(accent.copy(alpha = .9f * (1 - k)), r * (1 + 2 * k), at, style = Stroke(2.dp.toPx())) }
        when (move) {
            Move.UP -> swipe(c + Offset(0f, dy), c - Offset(0f, dy))
            Move.DOWN -> swipe(c - Offset(0f, dy), c + Offset(0f, dy))
            Move.LEFT -> swipe(c + Offset(size.width * .3f, 0f), c - Offset(size.width * .3f, 0f))
            Move.RIGHT -> swipe(c - Offset(size.width * .3f, 0f), c + Offset(size.width * .3f, 0f))
            Move.TWO_DOWN -> listOf(-1, 1).forEach { s -> val x = Offset(s * size.width * .14f, 0f); swipe(c + x - Offset(0f, dy), c + x + Offset(0f, dy)) }
            Move.PINCH -> listOf(-1, 1).forEach { s -> swipe(c + Offset(s * size.width * .3f, s * size.height * .2f), c + Offset(s * size.width * .07f, s * size.height * .05f)) }
            Move.DOUBLE_TAP -> { if (p < .06f || p in .18f..0.26f) drawCircle(accent, r, c); ring(c, 0f); ring(c, .2f) }
            Move.HOLD -> {
                val hold = (p / .7f).coerceIn(0f, 1f)
                if (p < .8f) { drawCircle(accent, r, c); drawArc(accent, -90f, 360f * hold, false, c - Offset(r * 2.4f, r * 2.4f), Size(r * 4.8f, r * 4.8f), style = Stroke(2.dp.toPx(), cap = StrokeCap.Round)) }
            }
        }
    }
}

private fun lerp(a: Offset, b: Offset, k: Float) = Offset(a.x + (b.x - a.x) * k, a.y + (b.y - a.y) * k)
