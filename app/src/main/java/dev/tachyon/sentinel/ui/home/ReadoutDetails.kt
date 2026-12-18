package dev.tachyon.sentinel.ui.home

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Detail
import dev.tachyon.sentinel.data.Pic
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.Hatch
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.sheets.Sheet
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalMotion
import dev.tachyon.sentinel.ui.theme.LocalTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** A readout opened up: the big value with what it means beside it, its picture, then the rest as tiles. */
@Composable
fun ReadoutDetails(d: Detail, onClose: () -> Unit) = Sheet(onClose, edge = LocalTokens.current.fg) {
    val t = LocalTokens.current
    Row(Modifier.fillMaxWidth().testTag("readoutDetails"), Arrangement.SpaceBetween, Alignment.Top) {
        Column(verticalArrangement = Arrangement.spacedBy(Gap.S)) {
            HudText(d.title, size = 20.sp, display = true, spacing = 0.04.em)
            Hatch(Modifier.size(64.dp, 5.dp))
        }
        HudButton(onClose, Modifier.size(44.dp), label = "Close") { LineIcon(Icons.CLOSE, size = 14.dp, color = t.dim) }
    }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.M), Alignment.Bottom) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.Bottom) {
            HudText(d.value, Modifier.testTag("detailValue"), size = when { d.value.length <= 4 -> 56.sp; d.value.length <= 6 -> 42.sp; else -> 32.sp }, display = true, spacing = (-0.01).em)
            if (d.unit.isNotEmpty()) HudText(d.unit, Modifier.padding(start = 6.dp, bottom = 8.dp), size = 12.sp, display = true, spacing = 0.04.em)
        }
        // the lines get at most a third of the row, so the value always keeps room
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(bottom = 6.dp).widthIn(max = 116.dp)) {
            HudText(d.lines.first, size = 10.sp, spacing = 0.12.em, maxLines = 2)
            if (d.lines.second.isNotEmpty()) HudText(d.lines.second, size = 10.sp, color = t.dim, spacing = 0.12.em, maxLines = 2)
        }
    }
    d.pic?.let { pic ->
        Column(verticalArrangement = Arrangement.spacedBy(Gap.S)) {
            if (d.caption.isNotEmpty()) Caption(d.caption)
            Picture(pic)
        }
    }
    d.tiles.chunked(2).forEach { pair ->
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
            pair.forEach { (k, v) ->
                Column(Modifier.weight(1f).background(t.fg.copy(alpha = .07f), RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Caption(k); HudText(v, size = 14.sp, display = true, spacing = 0.02.em)
                }
            }
            if (pair.size == 1) Box(Modifier.weight(1f))
        }
    }
}

/** 0 to 1 as the sheet opens, so lines draw in and bars grow; already 1 with motion off. */
@Composable
private fun rememberReveal(): Float {
    val motion = LocalMotion.current
    val a = remember { Animatable(if (motion) 0f else 1f) }
    LaunchedEffect(Unit) { a.animateTo(1f, tween(900, 150)) }
    return a.value
}

private fun DrawScope.line(points: List<Offset>, color: Color, width: Float, upTo: Float = 1f) {
    if (points.size < 2) return
    val path = Path().apply { points.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) } }
    clipRect(right = size.width * upTo) { drawPath(path, color, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
}

/** Labels spread under a picture, first and last at the edges. */
@Composable
private fun Ticks(vararg labels: String) = Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { labels.forEach { Caption(it) } }

@Composable
private fun Picture(pic: Pic) {
    val t = LocalTokens.current; val hi = LocalAccent.current; val fg = t.fg; val faint = t.fg.copy(alpha = .16f)
    val k = rememberReveal()
    when (pic) {
        is Pic.Cells -> Column(verticalArrangement = Arrangement.spacedBy(Gap.M)) {
            // charging: the charge in the accent and a sweep lighting the cells above it one by one up to full, like the readout on home
            val sweep = if (pic.charging && LocalMotion.current) rememberInfiniteTransition("charge").animateFloat(0f, 1f, infiniteRepeatable(tween(1600, easing = LinearEasing)), "sweep") else null
            Canvas(Modifier.fillMaxWidth().height(14.dp)) {
                val gap = 3.dp.toPx(); val w = (size.width - gap * 19) / 20; val on = (pic.level / 5f).toInt()
                val lit = sweep?.let { on + ((20 - on) * it.value).toInt() } ?: on
                for (i in 0 until 20) drawRoundRect(when {
                    i < on && i < 20 * k -> if (pic.charging) hi else fg
                    i < lit -> hi.copy(alpha = .35f)
                    else -> faint
                }, Offset(i * (w + gap), 0f), Size(w, size.height), CornerRadius(3.dp.toPx()))
            }
            if (pic.trace.size > 1) Canvas(Modifier.fillMaxWidth().height(48.dp)) {
                val lo = pic.trace.min() - .02f; val hiV = pic.trace.max() + .02f
                val pts = pic.trace.mapIndexed { i, v -> Offset(i * size.width / (pic.trace.size - 1), size.height - (v - lo) / (hiV - lo) * size.height) }
                line(pts, fg, 2.dp.toPx(), k); if (k >= 1f) drawCircle(hi, 4.dp.toPx(), pts.last())
            }
        }
        is Pic.Runway -> Column(verticalArrangement = Arrangement.spacedBy(Gap.S)) {
            Canvas(Modifier.fillMaxWidth().height(56.dp)) {
                val y0 = size.height * (1 - pic.level / 100f) * .9f + 4.dp.toPx(); val base = size.height - 2.dp.toPx(); val x0 = size.width * .1f
                drawLine(faint, Offset(0f, base), Offset(size.width, base), 1.5.dp.toPx())
                drawLine(fg.copy(alpha = .6f), Offset(x0, y0), Offset(x0 + (size.width - x0 - 6.dp.toPx()) * k, y0 + (base - y0) * k), 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 6.dp.toPx())))
                drawLine(fg, Offset(0f, y0 - 6.dp.toPx()), Offset(x0, y0), 2.dp.toPx(), StrokeCap.Round)
                drawCircle(hi, 5.dp.toPx(), Offset(x0, y0)); if (k >= 1f) drawCircle(fg, 4.dp.toPx(), Offset(size.width - 6.dp.toPx(), base))
            }
            Ticks("NOW ${pic.nowAt}", pic.emptyAt)
        }
        is Pic.Trace -> Canvas(Modifier.fillMaxWidth().height(90.dp)) {
            if (pic.values.size < 2) return@Canvas
            val pts = pic.values.mapIndexed { i, v -> Offset(i * size.width / (pic.values.size - 1), size.height - v * size.height * .92f) }
            val area = Path().apply { moveTo(0f, size.height); pts.forEach { lineTo(it.x, it.y) }; lineTo(size.width, size.height); close() }
            clipRect(right = size.width * k) { drawPath(area, hi.copy(alpha = .14f)) }
            line(pts, fg, 2.dp.toPx(), k)
            pts.maxByOrNull { -it.y }?.let { if (k >= 1f) drawCircle(hi, 4.dp.toPx(), it) }
        }
        is Pic.Ring -> Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.L), Alignment.CenterVertically) {
            Box(Modifier.size(104.dp), Alignment.Center) {
                Canvas(Modifier.size(104.dp)) {
                    val w = 13.dp.toPx(); val inset = w / 2
                    drawArc(faint, 0f, 360f, false, Offset(inset, inset), Size(size.width - w, size.height - w), style = Stroke(w))
                    drawArc(hi, -90f, 360f * pic.used * k, false, Offset(inset, inset), Size(size.width - w, size.height - w), style = Stroke(w, cap = StrokeCap.Round))
                }
                HudText("${(pic.used * 100).toInt()}%", size = 15.sp, display = true, spacing = 0.em)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Gap.M)) {
                listOf(Triple("USED", pic.usedText, hi), Triple("FREE", pic.freeText, faint)).forEach { (label, v, c) ->
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S), Alignment.CenterVertically) {
                        Box(Modifier.size(11.dp).background(c, RoundedCornerShape(3.dp))); Caption(label, Modifier.weight(1f)); HudText(v, size = 13.sp, display = true, spacing = 0.em)
                    }
                }
            }
        }
        is Pic.Days -> Column(verticalArrangement = Arrangement.spacedBy(Gap.S)) {
            pic.ofLimit?.let { f ->
                Canvas(Modifier.fillMaxWidth().height(6.dp)) {
                    drawRoundRect(faint, cornerRadius = CornerRadius(size.height / 2))
                    drawRoundRect(if (f > .8f) hi else fg, size = Size(size.width * f.coerceIn(0f, 1f) * k, size.height), cornerRadius = CornerRadius(size.height / 2))
                }
            }
            Canvas(Modifier.fillMaxWidth().height(64.dp)) {
                val w = size.width / pic.days; val r = CornerRadius(2.dp.toPx())
                for (i in 0 until pic.days) {
                    val v = pic.values.getOrNull(i)
                    if (v == null) drawRect(faint, Offset(i * w + 1, size.height - 2.dp.toPx()), Size(w - 2, 2.dp.toPx()))
                    else { val h = (v * size.height * k).coerceAtLeast(2.dp.toPx()); drawRoundRect(if (i == pic.values.lastIndex) hi else hi.copy(alpha = .35f), Offset(i * w + 1, size.height - h), Size(w - 2, h), r) }
                }
            }
            Ticks("01", "TODAY", "${pic.days}")
        }
        is Pic.Arc -> Column(verticalArrangement = Arrangement.spacedBy(Gap.S)) {
            Canvas(Modifier.fillMaxWidth().height(92.dp)) {
                val base = size.height - 2.dp.toPx(); val rx = size.width / 2 - 8.dp.toPx(); val ry = size.height - 16.dp.toPx(); val cx = size.width / 2
                drawLine(faint, Offset(0f, base), Offset(size.width, base), 1.5.dp.toPx())
                fun at(f: Float) = (PI * (1 - f)).let { a -> Offset(cx + (cos(a) * rx).toFloat(), base - (sin(a) * ry).toFloat()) }
                val dashes = (0..60).map { at(it / 60f) }
                drawPath(Path().apply { dashes.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) } }, fg.copy(alpha = .3f), style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 5.dp.toPx()))))
                pic.day?.let { d ->
                    val upTo = d * k; line((0..60).map { at(it / 60f * upTo) }, fg, 2.dp.toPx())
                    val sun = at(upTo); drawCircle(Color(0xFFF2C14E).copy(alpha = .25f), 16.dp.toPx(), sun); drawCircle(Color(0xFFF2C14E), 9.dp.toPx(), sun)
                }
            }
            Ticks(pic.rise, pic.set)
        }
        is Pic.Countdown -> Column(verticalArrangement = Arrangement.spacedBy(Gap.S)) {
            Canvas(Modifier.fillMaxWidth().height(34.dp)) {
                val y = size.height / 2
                drawLine(faint, Offset(0f, y), Offset(size.width, y), 1.5.dp.toPx())
                val weeks = 34; for (i in 0..weeks) { val x = i * size.width / weeks; drawLine(fg.copy(alpha = if (i % 4 == 0) .6f else .25f), Offset(x, y - (if (i % 4 == 0) 8 else 4).dp.toPx()), Offset(x, y), 1.dp.toPx()) }
                drawCircle(fg, 5.dp.toPx(), Offset(0f, y)); drawCircle(hi.copy(alpha = .2f), 15.dp.toPx() * k, Offset(size.width - 8.dp.toPx(), y)); drawCircle(hi, 8.dp.toPx(), Offset(size.width - 8.dp.toPx(), y))
            }
            Ticks(*(listOf("TODAY") + pic.months.drop(1).dropLast(1) + pic.end).toTypedArray())
        }
        is Pic.Agenda -> Column(verticalArrangement = Arrangement.spacedBy(Gap.S)) {
            if (pic.plans.isEmpty()) Caption("NO TIMED PLANS TODAY", color = t.mute)
            Canvas(Modifier.fillMaxWidth().height(46.dp)) {
                fun x(h: Float) = ((h - 8f) / 14f).coerceIn(0f, 1f) * size.width
                val y = size.height / 2
                drawLine(faint, Offset(0f, y), Offset(size.width, y), 1.5.dp.toPx())
                pic.plans.forEachIndexed { i, (a, b, _) ->
                    val big = i == pic.next; val h = (if (big) 30 else 18).dp.toPx() * k
                    drawRoundRect(if (big) hi else hi.copy(alpha = .3f), Offset(x(a), y - h / 2), Size((x(b) - x(a)).coerceAtLeast(6.dp.toPx()), h), CornerRadius(5.dp.toPx()))
                }
                drawLine(fg, Offset(x(pic.now), 0f), Offset(x(pic.now), size.height), 2.dp.toPx()); drawCircle(fg, 4.dp.toPx(), Offset(x(pic.now), 2.dp.toPx()))
            }
            Ticks("08", "12", "16", "20")
        }
        is Pic.Day -> Column(verticalArrangement = Arrangement.spacedBy(Gap.S)) {
            Canvas(Modifier.fillMaxWidth().height(96.dp)) {
                val w = size.width / 24; val rainH = size.height * .55f
                pic.rain.forEachIndexed { i, v -> val h = v * rainH * k; drawRoundRect(hi.copy(alpha = if (i == pic.now) .9f else .3f), Offset(i * w + 1.5f, size.height - h), Size(w - 3, h), CornerRadius(2.dp.toPx())) }
                val pts = pic.temps.mapIndexed { i, v -> Offset(i * size.width / 23, size.height * .62f - v * size.height * .56f) }
                line(pts, fg, 2.dp.toPx(), k)
                val x = pic.now * size.width / 23
                drawLine(fg.copy(alpha = .5f), Offset(x, 0f), Offset(x, size.height), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx())))
            }
            Ticks("00", "06", "12", "18", "24")
        }
        is Pic.Bars -> Column(verticalArrangement = Arrangement.spacedBy(Gap.S)) {
            val top = pic.rows.maxOf { it.second }.coerceAtLeast(1)
            pic.rows.forEach { (app, n) ->
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                    HudText(app, Modifier.width(92.dp), size = 10.sp, spacing = 0.12.em)
                    Canvas(Modifier.weight(1f).height(10.dp)) {
                        drawRoundRect(faint, cornerRadius = CornerRadius(size.height / 2))
                        drawRoundRect(hi, size = Size(size.width * n / top * k, size.height), cornerRadius = CornerRadius(size.height / 2))
                    }
                    HudText("$n", Modifier.width(22.dp), size = 13.sp, display = true, spacing = 0.em)
                }
            }
        }
        is Pic.Until -> Column(verticalArrangement = Arrangement.spacedBy(Gap.S)) {
            Canvas(Modifier.fillMaxWidth().height(30.dp)) {
                val y = size.height / 2; val end = size.width - 10.dp.toPx(); val nowH = java.time.LocalTime.now().let { it.hour + it.minute / 60f }
                fun x(h: Float) = (h / pic.hours.coerceAtLeast(.1f)).coerceIn(0f, 1f) * end
                // the night, 23:00 to 06:30, where it falls between now and the alarm
                val nightFrom = ((23f - nowH + 24f) % 24f); val nightTo = ((6.5f - nowH + 24f) % 24f)
                if (nightFrom < pic.hours) drawRoundRect(hi.copy(alpha = .16f), Offset(x(nightFrom), y - 11.dp.toPx()), Size(x(minOf(nightTo.takeIf { it > nightFrom } ?: pic.hours, pic.hours)) - x(nightFrom), 22.dp.toPx()), CornerRadius(5.dp.toPx()))
                drawLine(faint, Offset(0f, y), Offset(size.width, y), 1.5.dp.toPx())
                drawLine(fg, Offset(0f, y), Offset(end * k, y), 3.dp.toPx(), StrokeCap.Round)
                drawCircle(fg, 5.dp.toPx(), Offset(0f, y)); drawCircle(hi.copy(alpha = .2f), 15.dp.toPx(), Offset(end, y)); drawCircle(hi, 8.dp.toPx(), Offset(end, y))
            }
            Ticks("NOW ${pic.nowText}", pic.atText)
        }
        is Pic.Hours -> Column(verticalArrangement = Arrangement.spacedBy(Gap.S)) {
            Canvas(Modifier.fillMaxWidth().height(64.dp)) {
                val w = size.width / 24
                pic.values.forEachIndexed { i, v -> val h = v * size.height * k; if (h > 0) drawRoundRect(hi.copy(alpha = if (i == pic.now) .95f else .35f), Offset(i * w + 1.5f, size.height - h), Size(w - 3, h), CornerRadius(2.dp.toPx())) }
                drawLine(faint, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx())
            }
            Ticks("00", "06", "12", "18", "24")
            Canvas(Modifier.fillMaxWidth().height(8.dp)) {
                drawRoundRect(faint, cornerRadius = CornerRadius(size.height / 2))
                drawRoundRect(hi, size = Size(size.width * pic.goal.coerceIn(0f, 1f) * k, size.height), cornerRadius = CornerRadius(size.height / 2))
            }
        }
        is Pic.Compass -> Canvas(Modifier.fillMaxWidth().height(60.dp)) {
            val c = size.width / 2; val px = size.width / 110f
            var d = ((pic.deg - 55) / 5).toInt() * 5f
            while (d <= pic.deg + 55) {
                val x = c + (d - pic.deg) * px; val k5 = ((d % 360) + 360) % 360; val big = k5 % 45f == 0f
                val fade = 1f - kotlin.math.abs(x - c) / c
                drawLine(fg.copy(alpha = (if (big) .9f else .35f) * fade), Offset(x, if (big) 10.dp.toPx() else 18.dp.toPx()), Offset(x, 30.dp.toPx()), (if (big) 2 else 1).dp.toPx())
                if (k5 % 90f == 0f) drawCircle(fg.copy(alpha = fade), 3.dp.toPx(), Offset(x, 42.dp.toPx()))
                d += 5f
            }
            drawPath(Path().apply { moveTo(c - 7.dp.toPx(), 0f); lineTo(c + 7.dp.toPx(), 0f); lineTo(c, 9.dp.toPx()); close() }, hi)
            drawLine(hi, Offset(c, 8.dp.toPx()), Offset(c, 32.dp.toPx()), 2.5.dp.toPx())
        }
    }
}
