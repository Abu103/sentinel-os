package dev.tachyon.sentinel.ui.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Action
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens

/** One home gesture: what it's called, what it does now, what it can do, and how to save a new choice. */
class GestureSpec(val label: String, val current: Action, val options: List<Action>, val set: (Settings, Action) -> Settings)

/** The action after [current] in [options], round again after the last. */
fun nextAction(current: Action, options: List<Action>): Action = options[(options.indexOf(current) + 1) % options.size]

/**
 * GESTURES as a map: a phone with every gesture drawn where you make it, and the list under it. Tapping a row lights
 * its gesture on the map; tapping its action steps to the next choice. [gestures] are drawn in this order: swipe up,
 * swipe down, double-tap, hold, two-finger swipe down, pinch.
 */
@Composable
fun GestureMap(gestures: List<GestureSpec>, names: Map<Action, String>, onUpdate: ((Settings) -> Settings) -> Unit) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    var on by remember { mutableIntStateOf(0) }
    val colors = gestures.indices.map { i -> animateColorAsState(if (i == on) accent else t.fg.copy(alpha = .4f), label = "gesture").value }
    Column(verticalArrangement = Arrangement.spacedBy(Gap.S)) {
        Canvas(Modifier.fillMaxWidth().height(232.dp).testTag("gestureMap")) {
            val w = 118.dp.toPx(); val h = 222.dp.toPx(); val o = Offset((size.width - w) / 2, (size.height - h) / 2)
            drawRoundRect(t.fg.copy(alpha = .3f), o, Size(w, h), CornerRadius(22.dp.toPx()), style = Stroke(1.dp.toPx()))
            fun at(x: Float, y: Float) = Offset(o.x + w * x, o.y + h * y)
            val line = 2.dp.toPx()
            fun arrow(c: Color, from: Offset, to: Offset) {
                drawLine(c, from, to, line, StrokeCap.Round)
                val dx = to.x - from.x; val dy = to.y - from.y; val len = kotlin.math.hypot(dx, dy); val ux = dx / len; val uy = dy / len; val s = 7.dp.toPx()
                drawLine(c, to, Offset(to.x - ux * s - uy * s, to.y - uy * s + ux * s), line, StrokeCap.Round)
                drawLine(c, to, Offset(to.x - ux * s + uy * s, to.y - uy * s - ux * s), line, StrokeCap.Round)
            }
            val marks: List<DrawScope.(Color) -> Unit> = listOf(
                { c -> arrow(c, at(.5f, .93f), at(.5f, .73f)) },
                { c -> arrow(c, at(.5f, .07f), at(.5f, .27f)) },
                { c -> drawCircle(c, 5.dp.toPx(), at(.72f, .42f), style = Stroke(line)); drawCircle(c, 11.dp.toPx(), at(.72f, .42f), style = Stroke(1.dp.toPx())) },
                { c -> drawCircle(c, 8.dp.toPx(), at(.3f, .66f)); drawCircle(c, 14.dp.toPx(), at(.3f, .66f), style = Stroke(1.dp.toPx())) },
                { c -> arrow(c, at(.24f, .32f), at(.24f, .48f)); arrow(c, at(.4f, .32f), at(.4f, .48f)) },
                { c -> arrow(c, at(.58f, .56f), at(.66f, .62f)); arrow(c, at(.84f, .78f), at(.76f, .72f)) },
            )
            marks.forEachIndexed { i, draw -> if (i < colors.size) draw(colors[i]) }
        }
        gestures.forEachIndexed { i, g ->
            val lit = i == on; val pill = RoundedCornerShape(10.dp)
            HudButton({ on = i }, Modifier.fillMaxWidth().height(52.dp).testTag("gesture$i")) {
                Row(Modifier.fillMaxWidth().padding(horizontal = Gap.Xs), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                    HudText("0${i + 1}", Modifier.width(20.dp), size = 9.sp, color = if (lit) accent else t.dim)
                    HudText(g.label, Modifier.weight(1f), size = 11.sp, color = if (lit) t.fg else t.soft, spacing = 0.18.em)
                    // the action steps through its choices; tapping it also lights the gesture
                    HudButton({ on = i; onUpdate { g.set(it, nextAction(g.current, g.options)) } }, Modifier.height(34.dp).clip(pill)
                        .then(if (lit) Modifier.background(t.fg) else Modifier.border(1.dp, t.line(.3f), pill)).testTag("gestureAction$i"), label = "${g.label}: ${names.getValue(g.current)}, tap to change") {
                        HudText("${names.getValue(g.current)} ›", Modifier.padding(horizontal = Gap.M), size = 9.sp, color = if (lit) t.bg else t.fg, spacing = 0.2.em)
                    }
                }
            }
        }
    }
}
