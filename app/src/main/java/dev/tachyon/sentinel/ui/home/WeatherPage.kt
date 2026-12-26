package dev.tachyon.sentinel.ui.home

import dev.tachyon.sentinel.ui.theme.fill2
import dev.tachyon.sentinel.ui.picked
import dev.tachyon.sentinel.ui.onPicked

import dev.tachyon.sentinel.data.Lingo
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Day
import dev.tachyon.sentinel.data.Readout
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.Weather
import dev.tachyon.sentinel.data.WeatherLook
import dev.tachyon.sentinel.data.WxUnit
import dev.tachyon.sentinel.data.compass
import dev.tachyon.sentinel.system.Atmos
import dev.tachyon.sentinel.system.WeatherSource
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.LitIcon
import dev.tachyon.sentinel.ui.Lucide
import dev.tachyon.sentinel.ui.SoftSquare
import dev.tachyon.sentinel.ui.SoftTitle
import dev.tachyon.sentinel.ui.readoutIcon
import dev.tachyon.sentinel.ui.softBorder
import dev.tachyon.sentinel.ui.softFill
import dev.tachyon.sentinel.ui.softPanel
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.roundToInt

/** The sky in a word as its icon. */
private fun skyIcon(cond: String) = readoutIcon(Readout.WX, false, false, cond)

/** RAIN SOON in words, from the next 15-minute slots: when it starts and about how long it lasts. */
fun rainWords(slots: List<Int>): String {
    val wet = slots.indexOfFirst { it >= 50 }
    if (wet < 0) return if (slots.any { it >= 20 }) "A CHANCE OF RAIN, LIGHT" else "NO RAIN IN THE NEXT 3 H"
    val lasts = slots.drop(wet).takeWhile { it >= 50 }.size * 15
    val starts = if (wet == 0) "RAIN NOW" else "RAIN IN ${wet * 15} MIN"
    return "$starts · ABOUT ${if (lasts >= 60) "${lasts / 60} H" else "$lasts MIN"}"
}

/**
 * The weather page, swiped in from home: your places as chips (HERE first), then the sky now as a card (CARDS) or big and centred (BIG SKY),
 * RAIN SOON, today hour by hour (drag across it), the next seven days, and tiles for wind, UV, air, humidity and the sun.
 */
@Composable
fun WeatherPage(here: Atmos?, s: Settings, onClose: () -> Unit, onDetail: (Readout) -> Unit, onRefresh: () -> Unit) {
    val t = LocalTokens.current
    var pick by rememberSaveable { mutableStateOf(0) }
    val names = listOf("HERE") + s.wxPlaces
    val place = names.getOrNull(pick) ?: "HERE"
    val other by produceState<Atmos?>(null, place, s.wxUnit, s.wxSource) { value = if (pick == 0) null else WeatherSource.place(place, s) }
    val atmos = if (pick == 0) here else other
    Column(Modifier.fillMaxSize().background(t.bg).safeDrawingPadding().testTag("weatherPage")) {
        SoftTitle("WEATHER", Modifier.padding(horizontal = Gap.Page, vertical = Gap.M)) {
            SoftSquare(Lucide.REFRESH, "Refresh", onRefresh)
            SoftSquare(Icons.CLOSE, "Back to home", onClose)
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = Gap.Page), Arrangement.spacedBy(6.dp)) {
            names.forEachIndexed { i, n -> Chip(if (i == 0) here?.place?.ifBlank { "HERE" } ?: "HERE" else n, i == pick, if (i == 0) Lucide.NAVIGATION else Lucide.MAP_PIN, "wxPlace_$i") { pick = i } }
        }
        val a = atmos; val w = a?.weather
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Gap.Page, vertical = Gap.M), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (a == null || w == null) {
                Column(Modifier.fillMaxWidth().softPanel(22.dp).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Gap.S)) {
                    LitIcon(Lucide.CLOUD)
                    HudText(if (pick == 0) "NO WEATHER YET · TYPE A CITY IN ATMOS OR ALLOW LOCATION" else "LOOKING UP $place…", size = 8.sp, color = t.dim, spacing = 0.16.em, maxLines = 2)
                }
                return@Column
            }
            val u = if (s.wxUnit == WxUnit.F) "MPH" else "KM/H"
            if (s.weatherLook == WeatherLook.BIG_SKY) BigSky(w) else SkyCard(w, a.place)
            Label("RAIN SOON", if (w.rainSlots.isNotEmpty()) "NEXT 3 H" else null)
            RainSoon(w.rainSlots.map { it.second })
            if (w.hourTemps.size >= 24) { Label("TODAY", null); Hours(w) }
            if (w.days.isNotEmpty()) { Label("NEXT 7 DAYS", null); Week(w.days, w.temp) }
            Label("NOW", null)
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
                Tile("WIND", "${w.wind}", "$u${w.windFrom?.let { " · FROM ${compass(it)}" } ?: ""}", Lucide.WIND) { onDetail(Readout.WX) }
                Tile("UV", w.uv?.let { "$it" } ?: "--", when (w.uv ?: 0) { in 0..2 -> "LOW"; in 3..5 -> "MODERATE"; in 6..7 -> "HIGH"; else -> "VERY HIGH · SHADE AT NOON" }, Lucide.SUN) { onDetail(Readout.UV) }
            }
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
                Tile("AIR", a.air?.aqi?.let { "$it" } ?: "--", a.air?.aqi?.let { if (it <= 50) "GOOD · US AQI" else if (it <= 100) "FAIR · US AQI" else "POOR · US AQI" } ?: "US AQI", Lucide.LEAF) { onDetail(Readout.AIR) }
                Tile("HUMIDITY", w.humidity?.let { "$it%" } ?: "--", w.feels?.let { "FEELS $it°" } ?: "", Lucide.DROPLETS) { onDetail(Readout.WX) }
            }
            if (w.sunrise > 0 && w.sunset > w.sunrise) Sun(w.sunrise, w.sunset)
            HudText("${a.source} · UPDATED EVERY 15 MIN", Modifier.align(Alignment.CenterHorizontally).padding(top = Gap.M), size = 7.sp, color = t.dim, spacing = 0.18.em)
        }
    }
}

@Composable
private fun SkyCard(w: Weather, place: String) {
    val t = LocalTokens.current
    Box(Modifier.fillMaxWidth().softPanel(26.dp).padding(16.dp).testTag("skyCard")) {
        LineIcon(skyIcon(w.cond), Modifier.align(Alignment.TopEnd), size = 60.dp, color = LocalAccent.current, stroke = 1.6f)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            HudText(place.ifBlank { "HERE" }, size = 7.sp, color = t.dim, spacing = 0.2.em)
            HudText("${w.temp}°", Modifier.padding(top = 10.dp), size = 72.sp, display = true, spacing = (-0.02).em)
            HudText(w.cond, size = 10.sp, spacing = 0.3.em)
            HudText("H ${w.hi}° · L ${w.lo}°${w.feels?.let { " · FEELS $it°" } ?: ""}", size = 7.sp, color = t.dim, spacing = 0.18.em)
        }
    }
}

@Composable
private fun BigSky(w: Weather) {
    val t = LocalTokens.current
    Column(Modifier.fillMaxWidth().padding(vertical = Gap.M).testTag("bigSky"), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        LineIcon(skyIcon(w.cond), size = 84.dp, color = LocalAccent.current, stroke = 1.4f)
        HudText("${w.temp}°", size = 92.sp, display = true, spacing = (-0.02).em)
        HudText(w.cond + (w.feels?.let { " · FEELS $it°" } ?: ""), size = 10.sp, spacing = 0.3.em)
        Row(Modifier.padding(top = 6.dp), Arrangement.spacedBy(6.dp)) { Chip("H ${w.hi}°", false, null, null) {}; Chip("L ${w.lo}°", false, null, null) {} }
    }
}

@Composable
private fun RainSoon(slots: List<Int>) {
    val t = LocalTokens.current; val accent = fill2()
    Column(Modifier.fillMaxWidth().softPanel(22.dp).padding(14.dp, 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Gap.M), verticalAlignment = Alignment.CenterVertically) {
            LitIcon(Lucide.UMBRELLA); HudText(rainWords(slots), size = 9.5.sp, spacing = 0.16.em)
        }
        if (slots.isNotEmpty()) {
            Canvas(Modifier.fillMaxWidth().height(34.dp)) {
                val gap = 3.dp.toPx(); val bw = (size.width - gap * (slots.size - 1)) / slots.size
                slots.forEachIndexed { i, v ->
                    val h = (v / 100f * size.height).coerceAtLeast(3.dp.toPx())
                    drawRoundRect(if (v > 0) accent.copy(alpha = .35f + v / 160f) else t.line(.12f), Offset(i * (bw + gap), size.height - h), Size(bw, h), CornerRadius(3.dp.toPx()))
                }
            }
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { listOf("NOW", "+1H", "+2H", "+3H").forEach { HudText(it, size = 7.sp, color = t.dim, spacing = 0.16.em) } }
        }
    }
}

/** Today as a temperature line with rain bars under it; drag or tap to read any hour. */
@Composable
private fun Hours(w: Weather) {
    val t = LocalTokens.current; val accent = fill2(); val panel = softFill()
    var hour by remember { mutableStateOf(LocalTime.now().hour) }
    val rain = w.hourRain.getOrNull(hour) ?: 0
    Column(Modifier.fillMaxWidth().softPanel(22.dp).padding(12.dp, 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        HudText("%02d:00 · %d° · RAIN %d%%".format(hour, w.hourTemps[hour], rain), size = 8.sp, color = t.dim, spacing = 0.16.em)
        fun at(x: Float, width: Float) = ((x / width) * 23).roundToInt().coerceIn(0, 23)
        Canvas(Modifier.fillMaxWidth().height(96.dp).testTag("hours")
            .pointerInput(Unit) { detectTapGestures { hour = at(it.x, size.width.toFloat()) } }
            .pointerInput(Unit) { detectHorizontalDragGestures { c, _ -> c.consume(); hour = at(c.position.x, size.width.toFloat()) } }) {
            val temps = w.hourTemps.take(24); val lo = temps.min(); val hi = temps.max(); val span = (hi - lo).coerceAtLeast(1)
            val bottom = size.height - 14.dp.toPx()
            fun x(i: Int) = i * size.width / 23f
            fun y(v: Int) = 8.dp.toPx() + (bottom - 36.dp.toPx()) * (1 - (v - lo) / span.toFloat())
            w.hourRain.take(24).forEachIndexed { i, r ->
                val h = (r * .26f).dp.toPx().coerceAtLeast(1.5.dp.toPx())
                drawRoundRect(accent.copy(alpha = if (r > 0) .35f + r / 200f else .12f), Offset(x(i) - 3.dp.toPx(), bottom - h), Size(6.dp.toPx(), h), CornerRadius(2.dp.toPx()))
            }
            val line = Path().apply { temps.forEachIndexed { i, v -> if (i == 0) moveTo(x(i), y(v)) else lineTo(x(i), y(v)) } }
            drawPath(line, t.fg, style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawLine(t.fg.copy(alpha = .25f), Offset(x(hour), 4.dp.toPx()), Offset(x(hour), bottom), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 3.dp.toPx())))
            drawCircle(panel, 7.5.dp.toPx(), Offset(x(hour), y(temps[hour])))
            drawCircle(accent, 5.dp.toPx(), Offset(x(hour), y(temps[hour])))
        }
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { listOf("00", "06", "12", "18", "23").forEach { HudText(it, size = 7.sp, color = t.dim, spacing = 0.1.em) } }
    }
}

/** The week: each day's range against the whole week's, today's temperature as a dot. */
@Composable
private fun Week(days: List<Day>, now: Int) {
    val t = LocalTokens.current; val accent = fill2(); val panel = softFill()
    val lo = days.minOf { it.lo }; val hi = days.maxOf { it.hi }; val span = (hi - lo).coerceAtLeast(1).toFloat()
    val today = java.time.LocalDate.now()
    Column(Modifier.fillMaxWidth().softPanel(22.dp).padding(12.dp, 6.dp).testTag("week")) {
        days.take(7).forEachIndexed { i, d ->
            Row(Modifier.fillMaxWidth().height(34.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                HudText(if (i == 0) "TODAY" else Lingo.day(today.plusDays(i.toLong()).dayOfWeek), Modifier.width(38.dp), size = 8.sp, spacing = 0.16.em)
                LineIcon(skyIcon(d.cond), size = 14.dp, color = accent, stroke = 2f)
                HudText(if (d.rain > 0) "${d.rain}%" else "", Modifier.width(30.dp), size = 7.sp, color = if (d.rain >= 50) accent else t.dim, spacing = 0.1.em)
                HudText("${d.lo}°", Modifier.width(26.dp), size = 9.sp, color = t.dim, display = true, spacing = 0.em)
                Canvas(Modifier.weight(1f).height(10.dp)) {
                    val h = 6.dp.toPx(); val y = (size.height - h) / 2
                    drawRoundRect(t.line(.1f), Offset(0f, y), Size(size.width, h), CornerRadius(h / 2))
                    val a = (d.lo - lo) / span * size.width; val b = (d.hi - lo) / span * size.width
                    drawRoundRect(Brush.horizontalGradient(listOf(t.fg, accent), a, b), Offset(a, y), Size((b - a).coerceAtLeast(h), h), CornerRadius(h / 2))
                    if (i == 0) { val c = Offset(((now - lo) / span * size.width).coerceIn(0f, size.width), size.height / 2); drawCircle(panel, 6.5.dp.toPx(), c); drawCircle(t.fg, 4.5.dp.toPx(), c) }
                }
                HudText("${d.hi}°", Modifier.width(26.dp), size = 9.sp, display = true, spacing = 0.em)
            }
        }
    }
}

/** The sun's arc from sunrise to sunset, with where it is now. */
@Composable
private fun Sun(rise: Long, set: Long) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val zone = ZoneId.systemDefault()
    fun hm(ms: Long) = Instant.ofEpochMilli(ms).atZone(zone).toLocalTime().let { "%02d:%02d".format(it.hour, it.minute) }
    val p = ((System.currentTimeMillis() - rise) / (set - rise).toFloat()).coerceIn(0f, 1f)
    Column(Modifier.fillMaxWidth().softPanel(18.dp).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            HudText("SUN", size = 7.sp, color = t.dim, spacing = 0.18.em); HudText("${(set - rise) / 3_600_000} H OF DAYLIGHT", size = 7.sp, color = t.dim, spacing = 0.18.em)
        }
        Canvas(Modifier.fillMaxWidth().height(60.dp)) {
            val base = size.height - 4.dp.toPx(); val top = -size.height * .5f
            val arc = Path().apply { moveTo(0f, base); quadraticTo(size.width / 2, top, size.width, base) }
            drawPath(arc, t.fg.copy(alpha = .25f), style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 4.dp.toPx()))))
            drawLine(t.fg.copy(alpha = .15f), Offset(0f, base), Offset(size.width, base), 1.dp.toPx())
            val q = 1 - p
            drawCircle(accent, 7.dp.toPx(), Offset(2 * q * p * size.width / 2 + p * p * size.width, q * q * base + 2 * q * p * top + p * p * base))
        }
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { LineIcon(Lucide.SUNRISE, size = 13.dp, stroke = 2f); HudText(hm(rise), size = 9.sp, spacing = 0.16.em) }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { HudText(hm(set), size = 9.sp, spacing = 0.16.em); LineIcon(Lucide.SUNSET, size = 13.dp, stroke = 2f) }
        }
    }
}

@Composable
private fun RowScope.Tile(label: String, value: String, line: String, icon: String, onClick: () -> Unit) {
    val t = LocalTokens.current
    HudButton(onClick, Modifier.weight(1f).heightIn(min = 96.dp).softPanel(18.dp), label = "$label details") {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) { HudText(label, size = 7.sp, color = t.dim, spacing = 0.18.em); LitIcon(icon, 26.dp) }
            HudText(value, size = 18.sp, display = true, spacing = 0.01.em)
            HudText(line, size = 7.sp, color = t.dim, spacing = 0.14.em, maxLines = 2)
        }
    }
}

@Composable
private fun Label(text: String, end: String?) {
    val t = LocalTokens.current
    Row(Modifier.fillMaxWidth().padding(top = Gap.M, bottom = 2.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        Box(Modifier.width(3.dp).height(11.dp).clip(RoundedCornerShape(2.dp)).background(LocalAccent.current))
        HudText(text, size = 9.sp, color = t.dim, spacing = 0.28.em)
        Box(Modifier.weight(1f).height(1.dp).background(t.line(.09f)))
        end?.let { HudText(it, size = 7.sp, color = t.dim, spacing = 0.16.em) }
    }
}

@Composable
private fun Chip(text: String, on: Boolean, icon: String?, tag: String?, onClick: () -> Unit) {
    val t = LocalTokens.current; val shape = RoundedCornerShape(11.dp)
    HudButton(onClick, Modifier.height(32.dp).clip(shape).background(if (on) picked() else softFill()).then(if (on) Modifier else Modifier.softBorder(shape))
        .then(if (tag != null) Modifier.testTag(tag) else Modifier), label = text) {
        Row(Modifier.padding(horizontal = 12.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
            icon?.let { LineIcon(it, size = 11.dp, color = if (on) onPicked() else t.fg, stroke = 2f) }
            HudText(text, size = 8.sp, color = if (on) onPicked() else t.fg, spacing = 0.16.em)
        }
    }
}
