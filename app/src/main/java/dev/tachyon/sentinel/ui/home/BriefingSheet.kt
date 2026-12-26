package dev.tachyon.sentinel.ui.home

import dev.tachyon.sentinel.ui.theme.Feel
import dev.tachyon.sentinel.data.tr
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.BINGO
import dev.tachyon.sentinel.data.DayPlan
import dev.tachyon.sentinel.data.Readout
import dev.tachyon.sentinel.data.Signal
import dev.tachyon.sentinel.data.Weather
import dev.tachyon.sentinel.data.dayPos
import dev.tachyon.sentinel.data.fuelText
import dev.tachyon.sentinel.data.rainAhead
import dev.tachyon.sentinel.data.rainFrom
import dev.tachyon.sentinel.data.signalApps
import dev.tachyon.sentinel.data.untilText
import dev.tachyon.sentinel.system.clockOf
import dev.tachyon.sentinel.ui.sheets.LocalSheetBlur
import dev.tachyon.sentinel.ui.sheets.SheetOpen
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.Lucide
import dev.tachyon.sentinel.ui.readoutIcon
import dev.tachyon.sentinel.ui.theme.Ease
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalMotion
import dev.tachyon.sentinel.ui.theme.LocalTokens
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.cos
import kotlin.math.sin

// the whole entrance runs on one clock: the sheet rises in its first half, then the tiles settle and the drawings fill
private const val ENTRANCE = 1100f
private val Drawer = CubicBezierEasing(.32f, .72f, 0f, 1f)
private fun part(p: Float, from: Float, length: Float) = Ease.transform(((p * ENTRANCE - from) / length).coerceIn(0f, 1f))

/** Tile [i] fades in and rises a little, 55 ms after the one above it. Read while drawing, so the entrance never recomposes. */
private fun Modifier.settle(shown: Animatable<Float, *>, i: Int) = graphicsLayer {
    val k = part(shown.value, 160f + i * 55f, 450f); alpha = k; translationY = 16.dp.toPx() * (1f - k)
}

/**
 * The daily briefing: one floating sheet over home with the next plan and the day as a line, the rain ahead,
 * a FUEL gauge and what's waiting. PUT AWAY, a pull down, a tap outside or back clears it until tomorrow.
 */
@Composable
fun BriefingSheet(day: LocalDate, unit: String, plans: List<DayPlan>?, weather: Weather?, power: Power?, signals: List<Signal>, onAway: () -> Unit) {
    val t = LocalTokens.current; val motion = LocalMotion.current
    SheetOpen()
    BackHandler(onBack = onAway)
    val base = lerp(t.bg, t.fg, .07f)
    val sheet = if (LocalSheetBlur.current) base.copy(alpha = .86f) else base
    val tile = lerp(t.bg, t.fg, .11f)
    val shown = remember { Animatable(if (motion) 0f else 1f) }
    LaunchedEffect(Unit) { shown.animateTo(1f, tween(ENTRANCE.toInt(), easing = LinearEasing)) }
    // pulled down it follows the finger; past a quarter of its height (or flung) it goes, else it springs back
    var pulled by remember { mutableFloatStateOf(0f) }
    var height by remember { mutableFloatStateOf(1f) }
    val scope = rememberCoroutineScope()
    val release: (Float) -> Unit = { speed ->
        val away = pulled > height / 4 || speed > 1800f
        scope.launch { if (motion) animate(pulled, if (away) height * 1.2f else 0f, animationSpec = tween(Feel.ms(if (away) 220 else 260))) { v, _ -> pulled = v }; if (away) onAway() }
    }
    val now = remember { System.currentTimeMillis() }; val hour = remember { LocalTime.now().let { it.hour + it.minute / 60f } }
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = (Drawer.transform((shown.value * 2f).coerceAtMost(1f)) * (1f - pulled / height)).coerceIn(0f, 1f) }
            .background(Color.Black.copy(alpha = .55f)).clickable(remember { MutableInteractionSource() }, null, onClickLabel = "Put the briefing away", onClick = onAway))
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(10.dp)
                .onSizeChanged { height = it.height.toFloat().coerceAtLeast(1f) }
                .graphicsLayer { translationY = (size.height + 40.dp.toPx()) * (1f - Drawer.transform((shown.value * 2f).coerceAtMost(1f))) + pulled }
                .draggable(rememberDraggableState { d -> pulled = (pulled + d).coerceAtLeast(0f) }, Orientation.Vertical, onDragStopped = { v -> release(v) })
                .clip(RoundedCornerShape(32.dp)).background(sheet).padding(start = Gap.L, end = Gap.L, top = 10.dp, bottom = Gap.L).testTag("briefing"),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(Modifier.align(Alignment.CenterHorizontally).size(38.dp, 4.dp).background(t.fg.copy(alpha = .19f), CircleShape))
            SheetHeader(day, unit, tile, onAway, Modifier.settle(shown, 0))
            NextTile(plans, now, hour, tile, shown, Modifier.settle(shown, 1))
            weather?.let { AtmosTile(it, hour.toInt(), tile, shown, Modifier.settle(shown, 2)) }
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max).settle(shown, 3), Arrangement.spacedBy(10.dp)) {
                power?.let { FuelTile(it, tile, shown, Modifier.weight(1f).fillMaxHeight()) }
                SignalsTile(signals, tile, Modifier.weight(1f).fillMaxHeight())
            }
        }
    }
}

@Composable
private fun SheetHeader(day: LocalDate, unit: String, tile: Color, onAway: () -> Unit, modifier: Modifier) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val hi = when (LocalTime.now().hour) { in 5..11 -> "GOOD MORNING"; in 12..17 -> "GOOD AFTERNOON"; else -> "GOOD EVENING" }
    Row(modifier.fillMaxWidth().padding(top = Gap.Xs), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row {
                HudText("BRIEFING", size = 8.5.sp, color = accent, spacing = 0.3.em)
                HudText(" · ${day.dayOfWeek.name.take(3)} ${day.dayOfMonth.toString().padStart(2, '0')}.${day.monthValue.toString().padStart(2, '0')}", size = 8.5.sp, color = t.dim, spacing = 0.3.em)
            }
            HudText("$hi,\n$unit", size = 16.sp, display = true, spacing = 0.02.em, maxLines = 2)
        }
        HudButton(onAway, Modifier.testTag("briefingAway"), label = "Put the briefing away until tomorrow") {
            Box(Modifier.background(tile, CircleShape).padding(horizontal = 13.dp, vertical = 9.dp)) { HudText("PUT AWAY", size = 8.5.sp, color = t.dim, spacing = 0.24.em) }
        }
    }
}

@Composable
private fun Tile(color: Color, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) =
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(color).padding(horizontal = 14.dp, vertical = 13.dp), content = content)

@Composable
private fun Key(icon: String, text: String) = Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
    LineIcon(icon, size = 12.dp); HudText(text, size = 8.5.sp, color = LocalTokens.current.dim, spacing = 0.28.em)
}

/** The lead tile: the next plan big, how long until it, and the day 06–24 with the morning so far and every plan on it. */
@Composable
private fun NextTile(plans: List<DayPlan>?, now: Long, hour: Float, tile: Color, shown: Animatable<Float, *>, modifier: Modifier) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val list = plans.orEmpty()
    val next = list.indexOfFirst { it.at >= now }.takeIf { it >= 0 }
    val plan = next?.let { list[it] }
    Tile(tile, modifier.testTag("briefingNext")) {
        Key(Lucide.CALENDAR, next?.let { "NEXT · ${it + 1} OF ${list.size} TODAY" } ?: "TODAY")
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HudText(plan?.let { clockOf(it.at) } ?: "FREE", size = 36.sp, display = true, spacing = (-0.01).em)
                HudText(plan?.title?.trim()?.uppercase() ?: tr(if (plans == null) "CALENDAR ACCESS IS OFF" else "NOTHING ELSE PLANNED"), size = 10.5.sp, spacing = 0.2.em, raw = true)
            }
            plan?.let {
                Box(Modifier.padding(bottom = 4.dp).background(accent, RoundedCornerShape(10.dp)).padding(horizontal = 10.dp, vertical = 6.dp)) {
                    HudText(untilText(it.at, now), size = 8.5.sp, color = t.bg, spacing = 0.22.em)
                }
            }
        }
        DayLine(list, next, hour, shown)
    }
}

@Composable
private fun DayLine(plans: List<DayPlan>, next: Int?, hour: Float, shown: Animatable<Float, *>) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 12.dp).height(30.dp)) {
        Canvas(Modifier.fillMaxSize()) {
            val y = 10.dp.toPx(); val w = size.width; val pill = 12.dp.toPx()
            drawLine(t.fg.copy(alpha = .11f), Offset(0f, y), Offset(w, y), 2.dp.toPx(), StrokeCap.Round)
            drawLine(t.fg, Offset(0f, y), Offset(w * dayPos(hour) * part(shown.value, 450f, 800f), y), 2.dp.toPx(), StrokeCap.Round)
            plans.forEachIndexed { i, p ->
                val x0 = w * dayPos(p.from); val x1 = maxOf(w * dayPos(p.to), x0 + pill)
                drawRoundRect(if (i == next) accent else t.fg.copy(alpha = .23f), Offset(x0, y - pill / 2), Size(x1 - x0, pill), CornerRadius(pill / 2))
            }
            val x = w * dayPos(hour)
            drawCircle(t.fg.copy(alpha = .12f), 9.dp.toPx(), Offset(x, y)); drawCircle(t.fg, 5.dp.toPx(), Offset(x, y))
        }
        // each start time under its pill, skipping any that would run into the one before
        var last = -1f
        plans.forEachIndexed { i, p ->
            val x = maxWidth.value * dayPos(p.from)
            if (last < 0f || x - last >= 34f) {
                last = x
                HudText(clockOf(p.at), Modifier.offset(x.dp, 19.dp), size = 8.sp, color = if (i == next) t.fg else t.dim, spacing = 0.04.em)
            }
        }
    }
}

/** Weather now, and the next hours' chance of rain as a curve with its peak marked. */
@Composable
private fun AtmosTile(w: Weather, hour: Int, tile: Color, shown: Animatable<Float, *>, modifier: Modifier) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val rain = remember(w, hour) { rainAhead(w.hourRain, hour) }
    Tile(tile, modifier.testTag("briefingAtmos")) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            LineIcon(readoutIcon(Readout.WX, sky = w.cond), size = 40.dp, stroke = 1.6f)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                HudText("${w.temp}°", size = 26.sp, display = true)
                HudText(listOfNotNull("H${w.hi} · L${w.lo}", rainFrom(w.hourRain, hour)?.let { "RAIN FROM ${it.toString().padStart(2, '0')}:00" }).joinToString(" · "), size = 8.5.sp, color = t.soft, spacing = 0.16.em)
            }
        }
        if (rain.size >= 2) {
            val peak = rain.indices.maxBy { rain[it] }
            BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 14.dp).height(46.dp)) {
                Canvas(Modifier.fillMaxSize()) {
                    val pts = rain.mapIndexed { i, p -> Offset(size.width * i / (rain.size - 1), size.height - p / 100f * (size.height - 6.dp.toPx())) }
                    val line = Path().apply { moveTo(pts[0].x, pts[0].y); for (i in 1 until pts.size) { val m = (pts[i - 1].x + pts[i].x) / 2; cubicTo(m, pts[i - 1].y, m, pts[i].y, pts[i].x, pts[i].y) } }
                    val area = Path().apply { addPath(line); lineTo(size.width, size.height); lineTo(0f, size.height); close() }
                    clipRect(right = size.width * part(shown.value, 400f, 700f)) {
                        drawPath(area, Brush.verticalGradient(listOf(accent.copy(alpha = .45f), accent.copy(alpha = 0f))))
                        drawPath(line, accent, style = Stroke(1.8.dp.toPx()))
                    }
                }
                HudText("${rain[peak]}%", Modifier.offset((maxWidth.value * peak / (rain.size - 1) - 10).coerceAtLeast(0f).dp, (-12).dp), size = 8.sp, color = accent, spacing = 0.14.em)
            }
            Row(Modifier.fillMaxWidth().padding(top = 5.dp), Arrangement.SpaceBetween) {
                (0..4).map { it * (rain.size - 1) / 4 }.distinct().forEach { i ->
                    HudText(if (i == 0) "NOW" else ((hour + i) % 24).toString().padStart(2, '0'), size = 8.sp, color = t.mute, spacing = 0.04.em)
                }
            }
        }
    }
}

/** FUEL as a HUD gauge face: 31 ticks over 270°, lit up to the charge; accent at BINGO. */
@Composable
private fun FuelTile(p: Power, tile: Color, shown: Animatable<Float, *>, modifier: Modifier) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val lit = if (p.level <= BINGO && !p.charging) accent else t.fg
    Tile(tile, modifier.testTag("briefingFuel")) {
        Key(if (p.charging) Lucide.BATTERY_CHARGING else Lucide.BATTERY, "FUEL")
        Box(Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp, bottom = 2.dp).size(84.dp), Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val c = center; val r1 = size.minDimension * .375f; val r2 = size.minDimension * .4625f
                val on = (p.level / 100f * 30 * part(shown.value, 550f, 450f)).toInt()
                for (i in 0..30) {
                    val a = Math.toRadians(135.0 + 270.0 * i / 30).toFloat()
                    drawLine(if (i <= on && p.level > 0) lit else t.fg.copy(alpha = .15f), Offset(c.x + r1 * cos(a), c.y + r1 * sin(a)), Offset(c.x + r2 * cos(a), c.y + r2 * sin(a)), 2.dp.toPx(), StrokeCap.Round)
                }
            }
            Row(verticalAlignment = Alignment.Bottom) { HudText("${p.level}", size = 20.sp, display = true, color = lit); HudText("%", size = 10.sp, color = t.dim) }
        }
        HudText(fuelText(p.minutes, p.charging), Modifier.align(Alignment.CenterHorizontally), size = 8.5.sp, color = t.soft, spacing = 0.16.em)
    }
}

/** What's waiting: the count, and the top apps as discs with their own counts. */
@Composable
private fun SignalsTile(signals: List<Signal>, tile: Color, modifier: Modifier) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val apps = remember(signals) { signalApps(signals) }; val total = apps.sumOf { it.second }
    Tile(tile, modifier.testTag("briefingSignals")) {
        Key(Lucide.BELL, "SIGNALS")
        HudText(total.toString().padStart(2, '0'), Modifier.padding(top = 12.dp), size = 34.sp, display = true, color = if (total > 0) accent else t.fg)
        Box(Modifier.weight(1f))
        Row(Modifier.padding(top = 12.dp), Arrangement.spacedBy(10.dp)) {
            apps.forEachIndexed { i, (app, n) ->
                Box {
                    Box(Modifier.size(26.dp).background(listOf(accent, t.fg, t.dim)[i], CircleShape), Alignment.Center) {
                        HudText(if (app == "+") "+" else app.take(1).uppercase(), size = 9.sp, display = true, color = t.bg)
                    }
                    Box(Modifier.align(Alignment.TopEnd).offset(4.dp, (-4).dp).size(13.dp).background(t.bg, CircleShape), Alignment.Center) {
                        HudText("$n", size = 7.5.sp, spacing = 0.em)
                    }
                }
            }
        }
        HudText(if (total == 0) "ALL CLEAR" else apps.joinToString(", ") { (a, n) -> if (a == "+") "+$n" else a.uppercase() }.replace(", +", " +"),
            Modifier.padding(top = 8.dp), size = 8.5.sp, color = t.soft, spacing = 0.16.em)
    }
}
