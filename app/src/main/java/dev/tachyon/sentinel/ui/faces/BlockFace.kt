package dev.tachyon.sentinel.ui.faces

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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.BlockLayout
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.Gap
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.runtime.remember
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.unit.DpSize
import dev.tachyon.sentinel.ui.theme.LocalTextFont
import android.graphics.Rect
import android.graphics.Typeface
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import dev.tachyon.sentinel.ui.theme.LocalDisplayFont
import dev.tachyon.sentinel.data.DateFmt
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.platform.LocalDensity

/** BLOCK: hours solid, minutes as an outline that fills from the bottom as the minute passes. Stacked, or in a row. */
@Composable
fun BlockFace(c: ClockState, s: Settings) {
    // the fill runs whether or not the seconds are shown
    val fill = c.second / 60f
    val date: @Composable () -> Unit = {
        Row(horizontalArrangement = Arrangement.spacedBy(Gap.L)) {
            c.date?.let { HudText(it, size = 12.sp, spacing = 0.2.em) }
            // D.M.Y already starts with the day
            if (s.date == DateFmt.ISO) HudText(c.dayName.take(3), size = 12.sp, color = LocalTokens.current.dim, spacing = 0.2.em)
        }
    }
    // the digits sit as one group in the middle of the face, the rail right beside them; wide typefaces get smaller digits
    val stacked = fitDigits("88", 128.sp, 220.dp); val inRow = fitDigits("8888", 80.sp, 276.dp)
    if (s.block == BlockLayout.ROW) Box(Modifier.fillMaxWidth(), Alignment.Center) {
        Column(Modifier.width(IntrinsicSize.Max), verticalArrangement = Arrangement.spacedBy(Gap.M)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Caption("CHRONO //"); HudText(c.ampm.ifEmpty { "24H" }, size = 10.sp, display = true) }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Gap.S)) {
                Digits(c.hh, inRow)
                Column(verticalArrangement = Arrangement.spacedBy(Gap.M)) { repeat(2) { Box(Modifier.size(7.dp).background(LocalAccent.current)) } }
                Digits(c.mm, inRow, fill = fill)
            }
            if (s.secs) Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Gap.S)) { Rail(c.second, vertical = false); Seconds(c) }
            if (c.date != null) date()
        }
    } else Box(Modifier.fillMaxWidth(), Alignment.Center) {
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Gap.L)) {
            Column {
                Caption("CHRONO //")
                Digits(c.hh, stacked, Modifier.padding(top = Gap.L))
                Digits(c.mm, stacked, Modifier.padding(top = Gap.M), fill)
                if (c.date != null) Box(Modifier.padding(top = Gap.L)) { date() }
            }
            Column(Modifier.fillMaxHeight(), Arrangement.SpaceBetween, Alignment.End) {
                HudText(c.ampm.ifEmpty { "24H" }, size = 10.sp, display = true)
                if (s.secs) { Rail(c.second, vertical = true); Seconds(c) }
            }
        }
    }
}

/** The largest size up to [max] at which [sample] in the display typeface fits [width]. */
@Composable
private fun fitDigits(sample: String, max: TextUnit, width: Dp): TextUnit {
    val measurer = rememberTextMeasurer(); val font = LocalDisplayFont.current
    val w = measurer.measure(sample, TextStyle(fontFamily = font, fontSize = max, letterSpacing = 0.em)).size.width.coerceAtLeast(1)
    return with(LocalDensity.current) { (max.value * minOf(1f, width.toPx() / w)).sp }
}

/** Digits drawn as one shape exactly as tall as their ink: solid, or with [fill] an outline that fills from the foot up. */
@Composable
private fun Digits(text: String, fontSize: TextUnit, modifier: Modifier = Modifier, fill: Float? = null) {
    val density = LocalDensity.current; val color = LocalTokens.current.fg
    val typeface = LocalFontFamilyResolver.current.resolve(LocalDisplayFont.current).value as Typeface
    val g = with(density) { remember(text, typeface, fontSize.toPx()) { Glyphs(text, typeface, fontSize.toPx(), 1.5.dp.toPx()) } }
    Canvas(modifier.size(with(density) { DpSize(g.width.toDp(), g.height.toDp()) })) {
        if (fill == null) drawPath(g.shape, color)
        else { drawPath(g.ring, color); clipRect(top = size.height * (1f - fill)) { drawPath(g.shape, color) } }
    }
}

/** [text] as one path, overlaps merged, with an outline [line] thick drawn inside it; as tall as the ink all ten digits share. */
private class Glyphs(text: String, typeface: Typeface, px: Float, line: Float) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.typeface = typeface; textSize = px }
    // every digit, so the height doesn't change from one minute to the next
    private val ink = Rect().also { paint.getTextBounds("0123456789", 0, 10, it) }
    val width = paint.measureText(text); val height = ink.height().toFloat()
    // glyphs built from overlapping strokes (the 4's bar over its stem) merge, so the outline has no lines inside
    private val merged = AndroidPath().apply { op(AndroidPath().also { paint.getTextPath(text, 0, text.length, 0f, -ink.top.toFloat(), it) }, AndroidPath.Op.UNION) }
    val shape = merged.asComposePath()
    val ring = AndroidPath().also { Paint().apply { style = Paint.Style.STROKE; strokeWidth = line * 2 }.getFillPath(merged, it); it.op(merged, AndroidPath.Op.INTERSECT) }.asComposePath()
}

/** 30 ticks, one per two seconds; every fifth is long. */
@Composable
private fun Rail(second: Int, vertical: Boolean) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val tick: @Composable (Int) -> Unit = { i ->
        val long = i % 5 == 0; val color = if (i < second / 2) accent else t.line(.15f)
        Box(if (vertical) Modifier.width(if (long) 14.dp else 8.dp).height(2.dp).background(color) else Modifier.height(if (long) 14.dp else 8.dp).width(2.dp).background(color))
    }
    if (vertical) Column(Modifier.width(14.dp), Arrangement.spacedBy(Gap.Xs), Alignment.End) { repeat(30) { tick(it) } }
    else Row(Modifier.height(14.dp), Arrangement.spacedBy(Gap.Xs), Alignment.Bottom) { repeat(30) { tick(it) } }
}

/** The seconds in a slot as wide as the widest pair, so the face never shifts as they tick. */
@Composable
private fun Seconds(c: ClockState) {
    val measurer = rememberTextMeasurer(); val style = TextStyle(fontFamily = LocalTextFont.current, fontSize = 12.sp, letterSpacing = 0.12.em)
    val slot = with(LocalDensity.current) { (0..9).maxOf { measurer.measure("$it$it", style).size.width }.toDp() }
    Box(Modifier.width(slot), Alignment.CenterEnd) { HudText(c.ss, size = 12.sp, color = LocalAccent.current) }
}
