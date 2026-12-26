package dev.tachyon.sentinel.ui.home

import androidx.compose.ui.graphics.graphicsLayer
import dev.tachyon.sentinel.ui.theme.fill2
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.HomeStyle
import dev.tachyon.sentinel.data.Lingo
import dev.tachyon.sentinel.data.StyleFace
import dev.tachyon.sentinel.data.dayPos
import dev.tachyon.sentinel.data.faceOf
import dev.tachyon.sentinel.system.clockOf
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.theme.LocalPt
import dev.tachyon.sentinel.ui.brackets
import dev.tachyon.sentinel.ui.faces.ClockState
import dev.tachyon.sentinel.ui.faces.exactWords
import dev.tachyon.sentinel.ui.faces.wordLines
import dev.tachyon.sentinel.ui.onColor
import dev.tachyon.sentinel.ui.softBorder
import dev.tachyon.sentinel.ui.softPanel
import dev.tachyon.sentinel.ui.theme.InstrumentSerif
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalDisplayFont
import dev.tachyon.sentinel.ui.theme.LocalTextFont
import dev.tachyon.sentinel.ui.theme.LocalTokens
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.temporal.IsoFields
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * The home's clock where it sits: a tap does what the clock tap is set to, a hold opens the face picker.
 * The hold is marked as taken, so a card holding the clock (a BANDS strip) doesn't open its own sheet too.
 */
@Composable
fun ClockSpot(kit: HomeKit, home: HomeStyle, modifier: Modifier = Modifier) {
    val open = LocalSheet.current
    val face = kit.s.faceOf(home) ?: return
    Box(modifier.fillMaxWidth().clickable(remember { MutableInteractionSource() }, null, onClickLabel = "The clock") { kit.tapClock() }
        .holdToEdit { open(HomeSheet.Face(home)) }) { StyleClock(kit, face) }
}

/** Draws [face] at its natural size; only this redraws each second. */
@Composable
fun StyleClock(kit: HomeKit, face: StyleFace, modifier: Modifier = Modifier) {
    val c = kit.clock.value
    Box(modifier.fillMaxWidth()) {
        when (face) {
            StyleFace.STACKED -> Stacked(c)
            StyleFace.ONE_LINE -> OneLine(c)
            StyleFace.DIAL -> Dial(c)
            StyleFace.GLANCE -> Glance(kit, c)
            StyleFace.CALENDAR -> CalendarFace(c)
            StyleFace.WORD_GRID -> WordGrid(c)
            StyleFace.TICKER -> Ticker(c)
            StyleFace.SWEEP -> Sweep(c)
            StyleFace.CHANNELS -> Channels(c)
            StyleFace.BRACKETS -> BracketsFace(c)
            StyleFace.SPECTRUM -> Spectrum(c)
            StyleFace.TAPE -> Tape(c)
            StyleFace.CARD -> CardFace(c)
            StyleFace.FLIP -> Flip(c)
            StyleFace.HALVES -> Halves(c)
            StyleFace.LAYERED -> Layered(c)
            StyleFace.TICKET -> Ticket(kit, c)
            StyleFace.LCD -> Lcd(c)
            StyleFace.STACK -> PosterStack(c)
            StyleFace.HEADLINE -> Headline(c)
            StyleFace.WORDS -> Words(kit, c)
            StyleFace.OUTLINE -> Outline(c)
            StyleFace.GRID -> Grid(c)
            StyleFace.MASTHEAD -> Masthead(kit, c)
            StyleFace.LINE -> LineFace(c)
            StyleFace.DATE_PAGE -> DatePage(c)
            StyleFace.RECEIPT -> Receipt(kit, c)
            StyleFace.TAG -> Tag(c)
            StyleFace.NOTE -> Note(kit, c)
            StyleFace.WATCH -> Watch(c)
            StyleFace.ODOMETER -> Odometer(c)
            StyleFace.BAND_STACK -> BandStack(c)
            StyleFace.DAY_FILL -> DayFill(c)
            StyleFace.BLOCKS -> Blocks(c)
            StyleFace.ROWS -> Rows(c)
            StyleFace.TIMELINE -> Timeline(kit, c)
            StyleFace.ACCENT_BAND -> AccentBand(kit, c)
        }
    }
}

/**
 * Lays [content] out at [design] width (or the room's) and shrinks it, never grows it, to fit the room's height too.
 * The face picker's thumbnails and CLASSIC's clock widget use it.
 */
@Composable
fun Fit(modifier: Modifier = Modifier, design: Dp? = null, content: @Composable () -> Unit) = Layout(content, modifier.clipToBounds()) { ms, c ->
    val w = design?.roundToPx() ?: c.maxWidth
    val p = ms.first().measure(Constraints(minWidth = w, maxWidth = w))
    val k = minOf(1f, c.maxWidth.toFloat() / w, if (c.hasBoundedHeight) c.maxHeight.toFloat() / p.height else 1f)
    val outW = c.maxWidth; val outH = if (c.hasBoundedHeight) c.maxHeight else (p.height * k).roundToInt()
    layout(outW, outH) { p.placeWithLayer((outW - w) / 2, (outH - p.height) / 2) { scaleX = k; scaleY = k } }
}

// ---------- shared type

private fun tight(size: TextUnit) = TextStyle(lineHeight = size * .92f, lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both))

/** Big numbers in the display font, shrunk to fit when the user's font is wider than the room. */
@Composable
private fun Big(text: String, size: TextUnit, modifier: Modifier = Modifier, color: Color = LocalTokens.current.fg, spacing: TextUnit = (-0.02).em, stroke: Boolean = false) =
    BoxWithConstraints(modifier) {
        val font = LocalDisplayFont.current; val measurer = rememberTextMeasurer(); val density = LocalDensity.current
        val sample = text.map { if (it.isDigit()) '8' else it }.joinToString("")
        val wide = remember(font, sample, size) { measurer.measure(sample, TextStyle(fontFamily = font, fontSize = size, letterSpacing = spacing)).size.width.toFloat() }
        val room = if (constraints.hasBoundedWidth) with(density) { maxWidth.toPx() } else Float.MAX_VALUE
        val fit = if (wide > room) size * (room / wide * .97f) else size
        val style = tight(fit).let { if (stroke) it.copy(drawStyle = Stroke(with(density) { 2.dp.toPx() })) else it }
        HudText(text, size = fit, color = color, display = true, spacing = spacing, style = style, raw = true, scroll = false)
    }

/** Console digits in the text font. */
@Composable
private fun Mono(text: String, size: TextUnit, modifier: Modifier = Modifier, color: Color = LocalTokens.current.fg, spacing: TextUnit = 0.02.em) =
    HudText(text, modifier, size = size, color = color, spacing = spacing, style = tight(size), raw = true, scroll = false)

@Composable
private fun Lbl(text: String, modifier: Modifier = Modifier, color: Color = LocalTokens.current.dim, raw: Boolean = false) =
    HudText(text, modifier, size = 7.5.sp, color = color, spacing = 0.2.em, raw = raw, scroll = false)

@Composable
private fun Serif(text: CharSequence, size: TextUnit, modifier: Modifier = Modifier, color: Color = LocalTokens.current.fg, italic: Boolean = false) {
    val style = TextStyle(fontFamily = InstrumentSerif, fontSize = size, fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal, lineHeight = size * 1.02f, color = color)
    if (text is androidx.compose.ui.text.AnnotatedString) Text(text, modifier, style = style) else Text(text.toString(), modifier, style = style)
}

// ---------- shared shapes and helpers

/** A face's panel, as the home's soft cards. */
@Composable
private fun Modifier.ph() = softPanel(20.dp)

/** DECK's dark card on its lighter ground. */
@Composable
private fun Modifier.blk() = RoundedCornerShape(20.dp).let { clip(it).background(LocalTokens.current.bg).softBorder(it) }

/** A well inside a panel, the background color. */
@Composable
private fun Modifier.well(r: Dp = 16.dp) = clip(RoundedCornerShape(r)).background(LocalTokens.current.bg)

@Composable
private fun unlit() = LocalTokens.current.fg.copy(alpha = .13f)

private val ClockState.day3 get() = dayName.take(3).uppercase()
private val ClockState.dateLine get() = date ?: dateShort
private val ClockState.week get() = LocalDate.now().get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)
private fun Int.pad() = toString().padStart(2, '0')

@Composable
private fun Header(left: String, right: String) = Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
    Lbl(left); Lbl(right, color = LocalTokens.current.fg, raw = true)
}

/** A bar that fills [k] of its width in [color]. */
@Composable
private fun Level(k: Float, modifier: Modifier, color: Color = LocalAccent.current, r: Dp = 5.dp) =
    Box(modifier.clip(RoundedCornerShape(r)).background(unlit())) { Box(Modifier.fillMaxHeight().fillMaxWidth(k.coerceIn(0f, 1f)).clip(RoundedCornerShape(r)).background(color)) }

@Composable
private fun Scale(vararg marks: String) = Row(Modifier.fillMaxWidth().padding(top = 7.dp), Arrangement.SpaceBetween) { marks.forEach { Lbl(it, raw = true) } }

private fun nextLine(kit: HomeKit): Pair<String, Long>? = kit.next?.let { it.title.uppercase() to ((it.begin - System.currentTimeMillis()) / 60_000).coerceAtLeast(0) }
private fun span(min: Long) = if (min >= 60) "${min / 60}H ${(min % 60).toInt().pad()}M" else "$min MIN"

// ---------- CLASSIC

@Composable
private fun Stacked(c: ClockState) = Column(Modifier.padding(horizontal = 6.dp, vertical = 8.dp)) {
    Big(c.hh, 96.sp); Big(c.mm, 96.sp, color = LocalAccent.current)
    Lbl(c.dateLine, Modifier.padding(top = 12.dp), raw = true)
}

@Composable
private fun OneLine(c: ClockState) = Row(Modifier.fillMaxWidth().ph().padding(horizontal = 18.dp, vertical = 16.dp), Arrangement.SpaceBetween, Alignment.Bottom) {
    Mono(c.time, 54.sp, spacing = (-0.02).em)
    Column(Modifier.padding(bottom = 4.dp), horizontalAlignment = Alignment.End) { Lbl(c.day3, raw = true); Lbl(c.dateShort, Modifier.padding(top = 3.dp), LocalTokens.current.fg, raw = true) }
}

@Composable
private fun Dial(c: ClockState) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val panel = t.panel; val edge = unlit()
    Row(Modifier.padding(4.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
        Canvas(Modifier.size(170.dp)) {
            val r = size.minDimension / 2; val o = center
            drawCircle(panel, r); drawCircle(edge, r, style = Stroke(1.dp.toPx()))
            for (i in 0 until 12) { val a = i * PI / 6; drawCircle(t.fg.copy(alpha = if (i % 3 == 0) 1f else .45f), (if (i % 3 == 0) 3.5f else 2f) * density, Offset(o.x + sin(a).toFloat() * r * .83f, o.y - cos(a).toFloat() * r * .83f)) }
            fun hand(deg: Float, len: Float, w: Float, col: Color) { val a = deg * PI / 180; drawLine(col, o, Offset(o.x + sin(a).toFloat() * r * len, o.y - cos(a).toFloat() * r * len), w * density, StrokeCap.Round) }
            hand(c.hourDeg, .48f, 7f, t.fg); hand(c.minDeg, .72f, 4.5f, t.fg); hand(c.secDeg, .8f, 2f, accent)
            drawCircle(accent, 5 * density, o)
        }
        Column { Lbl(c.day3, raw = true); Big(c.dayOfMonth.pad(), 30.sp, Modifier.padding(top = 6.dp)); Lbl(c.month.take(3).uppercase(), Modifier.padding(top = 6.dp), raw = true) }
    }
}

@Composable
private fun Glance(kit: HomeKit, c: ClockState) = Column(Modifier.padding(horizontal = 6.dp, vertical = 10.dp)) {
    val n = kit.next
    Mono("${c.day3}, ${c.dateShort.replace('.', '/')} · ${c.time}", 22.sp)
    Row(Modifier.padding(top = 10.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(LocalAccent.current))
        HudText(n?.let { "${it.title.uppercase()} · ${clockOf(it.begin)}" } ?: "NOTHING NEXT TODAY", size = 10.sp, spacing = 0.12.em, raw = n != null)
    }
}

@Composable
private fun CalendarFace(c: ClockState) = Row(Modifier.fillMaxWidth().height(116.dp), Arrangement.spacedBy(6.dp)) {
    val accent = LocalAccent.current; val on = onColor(accent)
    Column(Modifier.width(118.dp).fillMaxHeight().clip(RoundedCornerShape(22.dp)).background(accent).padding(horizontal = 14.dp, vertical = 12.dp), Arrangement.SpaceBetween) {
        Lbl(c.day3, color = on.copy(alpha = .7f), raw = true); Big(c.dayOfMonth.pad(), 60.sp, color = on)
    }
    Column(Modifier.weight(1f).fillMaxHeight().ph().padding(horizontal = 14.dp, vertical = 12.dp), Arrangement.SpaceBetween) {
        Lbl("${c.month.uppercase()} · ${LocalDate.now().year}", raw = true); Big(c.time, 42.sp)
    }
}

private val GRID = listOf("ITLISASTIME", "ACQUARTERDC", "TWENTYFIVEX", "HALFSTENFTO", "PASTERUNINE", "ONESIXTHREE", "FOURFIVETWO", "EIGHTELEVEN", "SEVENTWELVE", "TENSEOCLOCK")
private val WORD_AT = mapOf("IT" to Triple(0, 0, 2), "IS" to Triple(0, 3, 2), "QUARTER" to Triple(1, 2, 7), "TWENTY" to Triple(2, 0, 6), "FIVE_M" to Triple(2, 6, 4),
    "HALF" to Triple(3, 0, 4), "TEN_M" to Triple(3, 5, 3), "TO" to Triple(3, 9, 2), "PAST" to Triple(4, 0, 4), "H9" to Triple(4, 7, 4), "H1" to Triple(5, 0, 3),
    "H6" to Triple(5, 3, 3), "H3" to Triple(5, 6, 5), "H4" to Triple(6, 0, 4), "H5" to Triple(6, 4, 4), "H2" to Triple(6, 8, 3), "H8" to Triple(7, 0, 5),
    "H11" to Triple(7, 5, 6), "H7" to Triple(8, 0, 5), "H12" to Triple(8, 5, 6), "H10" to Triple(9, 0, 3), "OCLOCK" to Triple(9, 5, 6))

/** Which letters of [GRID] spell the time, to the five minutes below it. */
internal fun gridLit(hour24: Int, minute: Int): Set<Int> {
    val m = minute / 5 * 5; val hr = ((hour24 + if (m > 30) 1 else 0) % 12).let { if (it == 0) 12 else it }
    val mins = mapOf(5 to listOf("FIVE_M"), 10 to listOf("TEN_M"), 15 to listOf("QUARTER"), 20 to listOf("TWENTY"), 25 to listOf("TWENTY", "FIVE_M"), 30 to listOf("HALF"))
    val words = listOf("IT", "IS") + if (m == 0) listOf("H$hr", "OCLOCK") else mins.getValue(if (m > 30) 60 - m else m) + listOf(if (m > 30) "TO" else "PAST", "H$hr")
    return words.flatMap { w -> WORD_AT.getValue(w).let { (r, col, n) -> (0 until n).map { r * 11 + col + it } } }.toSet()
}

@Composable
private fun WordGrid(c: ClockState) {
    val t = LocalTokens.current; val lit = remember(c.hour24, c.minute / 5) { gridLit(c.hour24, c.minute) }; val off = unlit(); val font = LocalTextFont.current
    Column(Modifier.fillMaxWidth().ph().padding(horizontal = 14.dp, vertical = 16.dp), Arrangement.spacedBy(3.dp)) {
        GRID.forEachIndexed { r, row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEachIndexed { i, ch -> Text(ch.toString(), Modifier.weight(1f), color = if (r * 11 + i in lit) t.fg else off, fontSize = 15.sp, fontFamily = font, textAlign = TextAlign.Center) }
            }
        }
    }
}

// ---------- SIGNAL

@Composable
private fun Ticker(c: ClockState) = Column(Modifier.fillMaxWidth().ph().padding(16.dp)) {
    val accent = LocalAccent.current; val off = unlit(); val t = LocalTokens.current
    Header("SYS.CLOCK", "T+${c.hour24.pad()}${c.mm}")
    Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 14.dp), Arrangement.Center, Alignment.Bottom) { Mono(c.time, 50.sp); Mono(":${c.ss}", 50.sp, color = t.dim) }
    Row(Modifier.fillMaxWidth().height(14.dp), Arrangement.spacedBy(2.dp), Alignment.Bottom) {
        repeat(60) { i -> Box(Modifier.weight(1f).height(if (i % 5 == 0) 14.dp else 8.dp).background(if (i <= c.second) accent else off)) }
    }
}

@Composable
private fun Sweep(c: ClockState) {
    val accent = fill2(); val off = unlit()
    Box(Modifier.fillMaxWidth().ph().padding(10.dp), Alignment.Center) {
        Canvas(Modifier.size(196.dp)) {
            val r = size.minDimension / 2 * .94f
            for (i in 0 until 60) {
                val a = i / 60.0 * 2 * PI - PI / 2; val len = (if (i % 5 == 0) 12f else 7f) * density
                val dx = cos(a).toFloat(); val dy = sin(a).toFloat()
                drawLine(if (i <= c.second) accent else off, Offset(center.x + dx * r, center.y + dy * r), Offset(center.x + dx * (r - len), center.y + dy * (r - len)), 2.4f * density, StrokeCap.Round)
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) { Mono(c.time, 38.sp); Lbl("SEC ${c.ss}", Modifier.padding(top = 8.dp), raw = true) }
    }
}

@Composable
private fun Channels(c: ClockState) = Column(Modifier.fillMaxWidth().ph().padding(16.dp), Arrangement.spacedBy(12.dp)) {
    Header("CH 01–03", c.dateLine)
    listOf(Triple("HR", c.hh, (c.hour24 + 1) / 24f), Triple("MN", c.mm, (c.minute + 1) / 60f), Triple("SC", c.ss, (c.second + 1) / 60f)).forEach { (code, v, k) ->
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            Lbl(code, Modifier.width(22.dp), LocalTokens.current.fg); Level(k, Modifier.weight(1f).height(10.dp)); Mono(v, 18.sp, Modifier.width(34.dp))
        }
    }
}

@Composable
private fun BracketsFace(c: ClockState) = Column(Modifier.fillMaxWidth().ph().padding(14.dp)) {
    val accent = LocalAccent.current; val off = unlit()
    Header("RDOUT · LOCAL", c.dateLine)
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), Arrangement.spacedBy(8.dp)) {
        listOf("HRS" to c.hh, "MIN" to c.mm).forEach { (code, v) ->
            Box(Modifier.weight(1f).well(6.dp).brackets(accent, 12.dp).padding(top = 10.dp, bottom = 12.dp)) {
                Lbl(code, Modifier.padding(start = 12.dp))
                Mono(v, 60.sp, Modifier.align(Alignment.Center).padding(top = 14.dp))
            }
        }
    }
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        Row(Modifier.weight(1f), Arrangement.spacedBy(3.dp)) { repeat(12) { i -> Box(Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(2.dp)).background(if (i <= c.second / 5) accent else off)) } }
        Mono("${c.ss}S", 13.sp, spacing = 0.12.em)
    }
}

@Composable
private fun Spectrum(c: ClockState) = Column(Modifier.fillMaxWidth().ph().padding(horizontal = 16.dp, vertical = 14.dp)) {
    val accent = LocalAccent.current; val off = unlit(); val t = LocalTokens.current
    Header("SPECTRUM · 60 CH", "CH ${c.ss}")
    Row(Modifier.padding(top = 12.dp, bottom = 14.dp)) { Mono(c.hh, 52.sp); Mono(":", 52.sp, color = accent); Mono(c.mm, 52.sp) }
    Row(Modifier.fillMaxWidth().height(56.dp), Arrangement.spacedBy(2.dp), Alignment.Bottom) {
        repeat(60) { i ->
            val base = .25f + .75f * abs(sin(i * 1.7) * cos(i * .43)).toFloat()
            Box(Modifier.weight(1f).height((10 + base * 46 * if (i == c.second) 1f else .82f).dp).clip(RoundedCornerShape(1.5.dp))
                .background(if (i < c.second) accent else if (i == c.second) t.fg else off))
        }
    }
    Scale("00", "15", "30", "45", "59")
}

@Composable
private fun Tape(c: ClockState) = Column(Modifier.fillMaxWidth().ph().padding(horizontal = 16.dp, vertical = 14.dp)) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val measurer = rememberTextMeasurer(); val font = LocalTextFont.current
    Header("HDG · TIME", "${c.hh}:${c.mm}:${c.ss}")
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) { Mono(c.hh, 56.sp); Lbl("HRS", Modifier.padding(top = 6.dp)) }
        Canvas(Modifier.weight(1f).height(72.dp).well(10.dp)) {
            val px = 14.dp.toPx(); val at = c.minute + c.second / 60f; val mid = size.width / 2
            for (i in -10..70) {
                val x = mid + (i - at) * px; if (x < -20 || x > size.width + 20) continue
                val mm = ((i % 60) + 60) % 60; val big = mm % 5 == 0
                drawLine(t.fg.copy(alpha = if (big) .85f else .35f), Offset(x, 24.dp.toPx()), Offset(x, 24.dp.toPx() + (if (big) 16 else 9).dp.toPx()), (if (big) 2 else 1).dp.toPx())
                if (big) { val txt = measurer.measure(mm.pad(), TextStyle(fontFamily = font, fontSize = 8.sp, color = t.fg)); drawText(txt, topLeft = Offset(x - txt.size.width / 2f, 46.dp.toPx())) }
            }
            drawLine(accent, Offset(mid, 12.dp.toPx()), Offset(mid, size.height - 6.dp.toPx()), 2.dp.toPx())
            val tri = androidx.compose.ui.graphics.Path().apply { moveTo(mid - 6.dp.toPx(), 6.dp.toPx()); lineTo(mid + 6.dp.toPx(), 6.dp.toPx()); lineTo(mid, 15.dp.toPx()); close() }
            drawPath(tri, accent)
            // the tape fades into its well at both ends
            drawRect(androidx.compose.ui.graphics.Brush.horizontalGradient(0f to t.bg, .22f to Color.Transparent, .78f to Color.Transparent, 1f to t.bg))
        }
    }
}

// ---------- DECK

@Composable
private fun CardFace(c: ClockState) = Column(Modifier.fillMaxWidth().blk().padding(horizontal = 20.dp, vertical = 16.dp)) {
    Lbl(c.dateLine, color = LocalTokens.current.fg, raw = true); Big(c.time, 62.sp, Modifier.padding(top = 8.dp))
}

@Composable
private fun Flip(c: ClockState) = Column {
    val accent = LocalAccent.current; val ground = deckGround()
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
        @Composable fun RowScope.Digit(d: Char) = Box(Modifier.weight(1f).aspectRatio(.74f).blk(), Alignment.Center) {
            Big(d.toString(), 56.sp); Box(Modifier.fillMaxWidth().height(2.dp).background(ground))
        }
        Digit(c.hh[0]); Digit(c.hh[1])
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { repeat(2) { Box(Modifier.size(6.dp).clip(CircleShape).background(accent)) } }
        Digit(c.mm[0]); Digit(c.mm[1])
    }
    Lbl(c.dateLine, Modifier.padding(start = 4.dp, top = 8.dp), LocalTokens.current.fg, raw = true)
}

@Composable
private fun Halves(c: ClockState) = Column {
    val accent = LocalAccent.current; val on = onColor(accent)
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
        Column(Modifier.weight(1f).blk().padding(horizontal = 16.dp, vertical = 14.dp)) { Lbl("HOUR"); Big(c.hh, 74.sp, Modifier.padding(top = 6.dp)) }
        Column(Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).background(accent).padding(horizontal = 16.dp, vertical = 14.dp)) { Lbl("MIN", color = on.copy(alpha = .7f)); Big(c.mm, 74.sp, Modifier.padding(top = 6.dp), on) }
    }
    Lbl(c.dateLine, Modifier.padding(start = 4.dp, top = 8.dp), LocalTokens.current.fg, raw = true)
}

@Composable
private fun Layered(c: ClockState) = Box(Modifier.fillMaxWidth().height(168.dp)) {
    val accent = LocalAccent.current; val on = onColor(accent)
    Box(Modifier.align(Alignment.TopEnd).offset(y = 34.dp).fillMaxWidth(.62f).height(130.dp).clip(RoundedCornerShape(22.dp)).background(accent).padding(horizontal = 18.dp, vertical = 10.dp), Alignment.BottomEnd) {
        Big(c.mm, 68.sp, color = on)
    }
    Column(Modifier.fillMaxWidth(.62f).height(130.dp).blk().padding(horizontal = 18.dp, vertical = 14.dp), Arrangement.SpaceBetween) {
        Lbl("${c.day3} ${c.dateShort}", color = LocalTokens.current.fg, raw = true); Big(c.hh, 68.sp)
    }
}

@Composable
private fun Ticket(kit: HomeKit, c: ClockState) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val ground = deckGround(); val stub = 86.dp
    Row(Modifier.fillMaxWidth().height(132.dp).blk().drawBehind {
        // the notches where the stub tears off, cut in the ground's color
        val x = size.width - stub.toPx(); val r = 9.dp.toPx()
        drawCircle(ground, r, Offset(x, 0f)); drawCircle(ground, r, Offset(x, size.height))
    }) {
        Column(Modifier.weight(1f).fillMaxHeight().padding(horizontal = 18.dp, vertical = 16.dp), Arrangement.SpaceBetween) {
            Lbl("LOCAL TIME"); Big(c.time, 54.sp); Lbl("${kit.s.unitId} · SEC ${c.ss}", color = t.fg, raw = true)
        }
        Canvas(Modifier.width(2.dp).fillMaxHeight().padding(vertical = 16.dp)) {
            drawLine(t.fg.copy(alpha = .22f), Offset(size.width / 2, 0f), Offset(size.width / 2, size.height), size.width, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 5.dp.toPx())))
        }
        Column(Modifier.width(stub - 2.dp).fillMaxHeight().padding(vertical = 16.dp), Arrangement.SpaceBetween, Alignment.CenterHorizontally) {
            Lbl(c.day3, raw = true); Big(c.dayOfMonth.pad(), 38.sp, color = accent); Lbl(c.month.take(3).uppercase(), color = t.fg, raw = true)
        }
    }
}

private val SEG = mapOf('0' to "abcdef", '1' to "bc", '2' to "abged", '3' to "abgcd", '4' to "fgbc", '5' to "afgcd", '6' to "afgedc", '7' to "abc", '8' to "abcdefg", '9' to "abcfgd")

@Composable
private fun Segment(d: Char, modifier: Modifier) {
    val accent = LocalAccent.current; val off = unlit(); val on = SEG[d].orEmpty()
    Canvas(modifier) {
        val w = size.width; val h = size.height; val k = w * .16f
        val bars = mapOf('a' to Rect4(k, 0f, w - 2 * k, k), 'g' to Rect4(k, h / 2 - k / 2, w - 2 * k, k), 'd' to Rect4(k, h - k, w - 2 * k, k),
            'f' to Rect4(0f, k, k, h / 2 - k * 1.5f), 'b' to Rect4(w - k, k, k, h / 2 - k * 1.5f), 'e' to Rect4(0f, h / 2 + k / 2, k, h / 2 - k * 1.5f), 'c' to Rect4(w - k, h / 2 + k / 2, k, h / 2 - k * 1.5f))
        bars.forEach { (s, r) -> drawRoundRect(if (s in on) accent else off, Offset(r.x, r.y), Size(r.w, r.h), CornerRadius(k / 2)) }
    }
}

private data class Rect4(val x: Float, val y: Float, val w: Float, val h: Float)

@Composable
private fun Lcd(c: ClockState) = Row(Modifier.fillMaxWidth().blk().padding(horizontal = 16.dp, vertical = 18.dp), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
    val dot = if (c.second % 2 == 0) LocalAccent.current else unlit()
    Segment(c.hh[0], Modifier.size(44.dp, 82.dp)); Segment(c.hh[1], Modifier.size(44.dp, 82.dp))
    Column(Modifier.padding(horizontal = 2.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) { repeat(2) { Box(Modifier.size(8.dp).clip(CircleShape).background(dot)) } }
    Segment(c.mm[0], Modifier.size(44.dp, 82.dp)); Segment(c.mm[1], Modifier.size(44.dp, 82.dp))
}

// ---------- POSTER

/** The size that lets "88" fill [part] of the room's width in the display font, up to [cap]. */
@Composable
private fun fill(room: Dp, part: Float, cap: Float): TextUnit {
    val measurer = rememberTextMeasurer(); val font = LocalDisplayFont.current; val density = LocalDensity.current
    val wide = remember(font) { measurer.measure("88", TextStyle(fontFamily = font, fontSize = 100.sp)).size.width.toFloat() }
    return (100f * with(density) { room.toPx() } * part / wide).coerceAtMost(cap).sp
}

@Composable
private fun PosterStack(c: ClockState) = BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
    val size = fill(maxWidth, .96f, 180f)
    Column { Big(c.hh, size, spacing = (-0.03).em); Big(c.mm, size, color = LocalAccent.current, spacing = (-0.03).em) }
}

@Composable
private fun Headline(c: ClockState) = BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
    val size = fill(maxWidth, .72f, 200f)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Big(c.hh, size, spacing = (-0.05).em)
        Column(Modifier.padding(top = 10.dp)) {
            Big(c.mm, size * .26f, color = LocalAccent.current)
            Lbl(c.day3, Modifier.padding(top = 12.dp), LocalTokens.current.fg, raw = true); Lbl(c.dateShort, Modifier.padding(top = 4.dp), raw = true)
        }
    }
}

@Composable
private fun Words(kit: HomeKit, c: ClockState) = Column(Modifier.padding(horizontal = 4.dp)) {
    val (h, m) = exactWords(c.hour24, c.minute, kit.s.h24, LocalPt.current)
    HudText(h, size = 44.sp, display = true, spacing = (-0.01).em, maxLines = 2, raw = true, style = tight(44.sp))
    HudText(m, Modifier.padding(top = 4.dp), size = 44.sp, color = LocalAccent.current, display = true, spacing = (-0.01).em, maxLines = 2, raw = true, style = tight(44.sp))
}

@Composable
private fun Outline(c: ClockState) = BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
    val size = fill(maxWidth, .92f, 200f)
    Box(Modifier.fillMaxWidth()) {
        Big(c.hh, size, spacing = (-0.04).em, stroke = true)
        Big(c.mm, size * .58f, Modifier.align(Alignment.BottomEnd).offset(y = size.value.dp * .32f), LocalAccent.current)
    }
}

@Composable
private fun Grid(c: ClockState) = Column(Modifier.padding(horizontal = 4.dp)) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val on = onColor(accent); val digits = c.hh + c.mm
    Column(Modifier.fillMaxWidth().border(2.dp, t.fg)) {
        (0..1).forEach { r ->
            Row(Modifier.fillMaxWidth()) {
                (0..1).forEach { col ->
                    val i = r * 2 + col; val last = i == 3
                    Box(Modifier.weight(1f).height(146.dp).background(if (last) accent else Color.Transparent).drawBehind {
                        val w = 2.dp.toPx()
                        if (col == 0) drawLine(t.fg, Offset(size.width - w / 2, 0f), Offset(size.width - w / 2, size.height), w)
                        if (r == 0) drawLine(t.fg, Offset(0f, size.height - w / 2), Offset(size.width, size.height - w / 2), w)
                    }, Alignment.Center) {
                        Lbl(listOf("H1", "H2", "M1", "M2")[i], Modifier.align(Alignment.TopStart).padding(8.dp), if (last) on.copy(alpha = .6f) else t.dim, raw = true)
                        Big(digits[i].toString(), 120.sp, color = if (last) on else t.fg, spacing = (-0.04).em)
                    }
                }
            }
        }
    }
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.SpaceBetween) { Lbl(c.day3, color = t.fg, raw = true); Lbl(c.dateShort, raw = true) }
}

@Composable
private fun Masthead(kit: HomeKit, c: ClockState) = Column(Modifier.padding(horizontal = 4.dp)) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    Box(Modifier.fillMaxWidth().height(4.dp).background(t.fg))
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), Arrangement.SpaceBetween) { Lbl("THE ${kit.s.unitId} TIMES", color = t.fg, raw = true); Lbl(c.dateLine, raw = true) }
    Box(Modifier.fillMaxWidth().height(1.dp).background(t.fg))
    Serif(buildAnnotatedString { append(c.hh); withStyle(SpanStyle(color = accent)) { append(":") }; append(c.mm) }, 116.sp, Modifier.padding(top = 4.dp), italic = true)
    Box(Modifier.fillMaxWidth().padding(top = 2.dp).height(1.dp).background(t.fg))
}

// ---------- BRIEF: the time alone, or as something off a desk

@Composable
private fun LineFace(c: ClockState) = Column {
    Big(c.time, 86.sp); Lbl(c.dateLine, Modifier.padding(top = 10.dp), raw = true)
}

/** The time stacked, beside whatever the face puts next to it. */
@Composable
private fun RowScope.Stacked2(c: ClockState, top: String, size: TextUnit = 52.sp) = Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
    Lbl(top, raw = true); Column { Big(c.hh, size); Big(c.mm, size) }
}

/** A tear-off calendar page: the month on a strip, the day big, the weekday under it. */
@Composable
private fun DatePage(c: ClockState) = Row(Modifier.fillMaxWidth().height(124.dp), Arrangement.spacedBy(14.dp)) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    Column(Modifier.width(88.dp).fillMaxHeight().clip(RoundedCornerShape(14.dp)).background(t.fg), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
        Box(Modifier.fillMaxWidth().background(accent).padding(vertical = 5.dp), Alignment.Center) { Lbl(c.month.uppercase(), color = onColor(accent), raw = true) }
        Big("${c.dayOfMonth}", 46.sp, Modifier.padding(top = 10.dp, bottom = 2.dp), t.bg)
        Lbl(c.dayName.uppercase(), Modifier.padding(bottom = 9.dp), t.bg.copy(alpha = .6f), raw = true)
    }
    Stacked2(c, "WEEK ${c.week} · DAY ${LocalDate.now().dayOfYear}")
}

/** A receipt for the day so far, torn off at the bottom. */
@Composable
private fun Receipt(kit: HomeKit, c: ClockState) = Row(Modifier.fillMaxWidth().height(142.dp), Arrangement.spacedBy(14.dp)) {
    val t = LocalTokens.current
    val torn = remember { androidx.compose.foundation.shape.GenericShape { size, _ ->
        val tooth = size.width / 10f; val deep = tooth / 2
        moveTo(0f, 0f); lineTo(size.width, 0f); lineTo(size.width, size.height - deep)
        var x = size.width; var down = true
        while (x > 0f) { x = (x - tooth / 2).coerceAtLeast(0f); lineTo(x, if (down) size.height else size.height - deep); down = !down }
        close()
    } }
    val plans = kit.plans.orEmpty(); val done = plans.count { it.at < System.currentTimeMillis() }
    Column(Modifier.width(124.dp).fillMaxHeight().clip(torn).background(t.fg).padding(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        @Composable fun Line(k: String, v: String, ink: Color = t.bg) = Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Mono(k, 9.sp, color = ink); Mono(v, 9.sp, color = ink) }
        Line(kit.s.unitId, "#${LocalDate.now().dayOfYear}")
        Box(Modifier.fillMaxWidth().padding(vertical = 3.dp).height(1.dp).background(t.bg.copy(alpha = .25f)))
        Line("DAY GONE", "${(c.dayFraction * 100).toInt()}%"); Line("PLANS", "$done/${plans.size}"); Line("SIGNALS", "${kit.notif}")
        Box(Modifier.fillMaxWidth().padding(vertical = 3.dp).height(1.dp).background(t.bg.copy(alpha = .25f)))
        Line("NEXT", kit.next?.let { clockOf(it.begin) } ?: "--")
    }
    Stacked2(c, "${c.day3} ${c.dateShort}")
}

/** A luggage tag with the time on it. */
@Composable
private fun Tag(c: ClockState) = Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
    val t = LocalTokens.current
    val tag = remember { androidx.compose.foundation.shape.GenericShape { size, _ ->
        val n = size.height * .22f
        moveTo(n, 0f); lineTo(size.width, 0f); lineTo(size.width, size.height); lineTo(n, size.height); lineTo(0f, size.height / 2); close()
    } }
    Box(Modifier.width(30.dp).height(2.dp).background(t.fg.copy(alpha = .25f)))
    Row(Modifier.weight(1f).height(104.dp).clip(tag).background(t.fg).padding(start = 18.dp, end = 16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Box(Modifier.size(12.dp).clip(CircleShape).background(t.bg))
        Big(c.time, 48.sp, Modifier.weight(1f), t.bg)
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Lbl(c.day3, color = t.bg, raw = true); Lbl(c.dateShort, color = t.bg.copy(alpha = .6f), raw = true); Lbl("W${c.week}", color = LocalAccent.current, raw = true)
        }
    }
}

/** A sticky note with your next plan, the time beside it. */
@Composable
private fun Note(kit: HomeKit, c: ClockState) = Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
    val accent = LocalAccent.current; val ink = onColor(accent); val pt = LocalPt.current
    Column(Modifier.size(128.dp, 118.dp).graphicsLayer { rotationZ = -3f }.clip(RoundedCornerShape(3.dp, 3.dp, 14.dp, 3.dp)).background(accent).padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
        Lbl(if (pt) "NÃO ESQUEÇA" else "DON'T FORGET", color = ink.copy(alpha = .7f), raw = true)
        val n = kit.next
        Serif(n?.let { "${it.title.lowercase()}\n${if (pt) "às" else "at"} ${clockOf(it.begin)}" } ?: if (pt) "nada mais\npor hoje" else "nothing else\ntoday", 20.sp, color = ink, italic = true)
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { Big(c.hh, 50.sp); Big(c.mm, 50.sp); Lbl("${c.day3} ${c.dateShort}", raw = true) }
}

/** A round watch face, the minute hand in the accent, and the time in digits beside it. */
@Composable
private fun Watch(c: ClockState) = Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    Canvas(Modifier.size(112.dp)) {
        val r = size.minDimension / 2; val o = center
        drawCircle(t.fg.copy(alpha = .08f), r, o)
        repeat(12) { i ->
            val a = i * 30f * (PI / 180).toFloat(); val big = i % 3 == 0
            val from = r - (if (big) 16.dp else 10.dp).toPx(); val to = r - 6.dp.toPx()
            drawLine(if (big) t.fg else t.fg.copy(alpha = .35f), Offset(o.x + sin(a) * from, o.y - cos(a) * from), Offset(o.x + sin(a) * to, o.y - cos(a) * to), (if (big) 3.dp else 1.5.dp).toPx(), StrokeCap.Round)
        }
        val h = ((c.hour24 % 12) + c.minute / 60f) * 30f * (PI / 180).toFloat(); val m = c.minute * 6f * (PI / 180).toFloat()
        drawLine(t.fg, o, Offset(o.x + sin(h) * r * .48f, o.y - cos(h) * r * .48f), 5.dp.toPx(), StrokeCap.Round)
        drawLine(accent, o, Offset(o.x + sin(m) * r * .74f, o.y - cos(m) * r * .74f), 3.dp.toPx(), StrokeCap.Round)
        drawCircle(t.fg, 4.5.dp.toPx(), o)
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { Big(c.time, 44.sp); Lbl("${c.dayName.uppercase()} · W${c.week}", raw = true) }
}

/** Number wheels, the digits before and after showing faintly above and below. */
@Composable
private fun Odometer(c: ClockState) = Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    val t = LocalTokens.current
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(5.dp), Alignment.CenterVertically) {
        @Composable fun Wheel(d: Char) = Box(Modifier.weight(1f).height(78.dp).clip(RoundedCornerShape(12.dp)).background(t.bg.copy(alpha = .6f)), Alignment.Center) {
            val n = d.digitToInt()
            Big("${(n + 9) % 10}", 44.sp, Modifier.align(Alignment.TopCenter).offset(y = (-30).dp), t.fg.copy(alpha = .12f))
            Big("$d", 44.sp)
            Big("${(n + 1) % 10}", 44.sp, Modifier.align(Alignment.BottomCenter).offset(y = 30.dp), t.fg.copy(alpha = .12f))
        }
        Wheel(c.hh[0]); Wheel(c.hh[1]); Big(":", 40.sp, color = LocalAccent.current); Wheel(c.mm[0]); Wheel(c.mm[1])
    }
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Lbl("${c.day3} ${c.dateShort}", raw = true); Lbl("DAY ${LocalDate.now().dayOfYear} · ${(c.dayFraction * 100).toInt()}%", raw = true) }
}

// ---------- BANDS: flat square blocks in bold colors, like the home's own

/** A flat block of [color], [content] drawn in its ink. */
@Composable
private fun Slab(color: Color, modifier: Modifier = Modifier, content: @Composable ColumnScope.(ink: Color) -> Unit) {
    val ink = onColor(color)
    Column(modifier.fillMaxWidth().background(color).padding(horizontal = 16.dp, vertical = 14.dp)) { content(ink) }
}

@Composable
private fun BandStack(c: ClockState) = Column {
    Lbl("${c.dayName.uppercase()} ${c.dateShort}", raw = true); Big(c.time, 96.sp, Modifier.padding(top = 10.dp))
}

@Composable
private fun DayFill(c: ClockState) {
    val t = LocalTokens.current; val fill = fill2(); val k = c.dayFraction.coerceAtLeast(.02f)
    val block = dev.tachyon.sentinel.ui.sheetColor()
    BoxWithConstraints(Modifier.fillMaxWidth().height(132.dp).background(block)) {
        val full = maxWidth
        @Composable fun Layer(ink: Color) = Box(Modifier.requiredWidth(full).fillMaxHeight().padding(horizontal = 16.dp, vertical = 14.dp)) {
            Lbl("${(c.dayFraction * 100).toInt()}% ${c.dateLine}", color = ink.copy(alpha = .65f), raw = true); Big(c.time, 72.sp, Modifier.align(Alignment.BottomStart), ink)
        }
        Layer(onColor(block))
        // the filled part repeats the text in the fill's ink, so it flips color exactly where the day has reached
        Box(Modifier.fillMaxHeight().fillMaxWidth(k).clipToBounds().background(fill)) { Box(Modifier.wrapContentWidth(Alignment.Start, unbounded = true)) { Layer(onColor(fill)) } }
    }
}

@Composable
private fun Blocks(c: ClockState) = Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
    val t = LocalTokens.current
    Row(Modifier.fillMaxWidth().height(124.dp), Arrangement.spacedBy(3.dp)) {
        Slab(LocalAccent.current, Modifier.weight(1f).fillMaxHeight()) { ink -> Lbl("HOUR", color = ink.copy(alpha = .65f)); Big(c.hh, 76.sp, Modifier.padding(top = 8.dp), ink) }
        Slab(dev.tachyon.sentinel.ui.sheetColor(), Modifier.weight(1f).fillMaxHeight()) { ink -> Lbl("MIN", color = ink.copy(alpha = .65f)); Big(c.mm, 76.sp, Modifier.padding(top = 8.dp), ink) }
    }
    Slab(deckGround(), Modifier.height(44.dp)) { ink -> Row(Modifier.fillMaxSize(), Arrangement.SpaceBetween, Alignment.CenterVertically) { Lbl(c.dateLine, color = ink, raw = true); Lbl(c.day3, color = ink.copy(alpha = .6f), raw = true) } }
}

/** Hours, minutes and seconds as three blocks, each smaller than the last. */
@Composable
private fun Rows(c: ClockState) = Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
    val t = LocalTokens.current
    listOf(Triple(dev.tachyon.sentinel.ui.sheetColor(), "HOUR", c.hh) to 64.sp, Triple(LocalAccent.current, "MINUTE", c.mm) to 42.sp, Triple(fill2(), "SECOND", c.ss) to 22.sp).forEach { (row, size) ->
        val (color, name, v) = row
        Slab(color) { ink -> Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) { Lbl(name, color = ink.copy(alpha = .65f)); Big(v, size, color = ink) } }
    }
}

/** The time over the day as 24 ticks, the hours gone solid and the ones with plans taller. */
@Composable
private fun Timeline(kit: HomeKit, c: ClockState) = Slab(dev.tachyon.sentinel.ui.sheetColor()) { ink ->
    val plans = kit.plans.orEmpty().flatMap { p -> (p.from.toInt()..p.to.toInt().coerceAtMost(23)) }.toSet()
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Bottom) { Big(c.time, 64.sp, Modifier.weight(1f, fill = false), ink); Lbl("${c.day3} ${c.dateShort}", Modifier.padding(bottom = 6.dp), ink.copy(alpha = .6f), raw = true) }
    Row(Modifier.fillMaxWidth().padding(top = 14.dp).height(18.dp), Arrangement.spacedBy(3.dp), Alignment.Bottom) {
        repeat(24) { h -> Box(Modifier.weight(1f).fillMaxHeight(if (h in plans) 1f else if (h % 6 == 0) .7f else .4f).background(ink.copy(alpha = if (h <= c.hour24) 1f else .25f))) }
    }
    Row(Modifier.fillMaxWidth().padding(top = 7.dp), Arrangement.SpaceBetween) { listOf("00", "06", "12", "18", "24").forEach { Lbl(it, color = ink.copy(alpha = .6f), raw = true) } }
}

@Composable
private fun AccentBand(kit: HomeKit, c: ClockState) = Slab(LocalAccent.current) { ink ->
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Lbl(c.dateLine, color = ink.copy(alpha = .65f), raw = true); Lbl("${c.ss}S", color = ink.copy(alpha = .65f), raw = true) }
    Big(c.time, 84.sp, Modifier.padding(top = 10.dp), ink)
    // the minute so far, as a bar that fills with the seconds
    Box(Modifier.padding(top = 12.dp).fillMaxWidth().height(4.dp).background(ink.copy(alpha = .25f))) { Box(Modifier.fillMaxHeight().fillMaxWidth(c.second / 60f).background(ink)) }
}

/** A time zone's name as a city: from the CHRONO cities when it's one of them, else from the zone id. */
fun zoneName(zone: String) = dev.tachyon.sentinel.data.WorldCities.firstOrNull { it.zone == zone }?.name?.uppercase() ?: if (zone == "UTC") "UTC" else dev.tachyon.sentinel.data.zoneCity(zone)
