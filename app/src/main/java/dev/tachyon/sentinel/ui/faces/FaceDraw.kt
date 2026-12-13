package dev.tachyon.sentinel.ui.faces

import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import dev.tachyon.sentinel.ui.spin
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.cos
import kotlin.math.sin

/** Faces are drawn on the mockup's 300-unit viewbox; [u] converts units to pixels. */
val DrawScope.u get() = size.width / 300f

fun DrawScope.ring(color: Color, r: Float, width: Float = 1f, dash: FloatArray? = null) =
    drawCircle(color, r * u, center, style = Stroke(width * u, pathEffect = dash?.let { PathEffect.dashPathEffect(it.map { d -> d * u }.toFloatArray()) }))

/** Point at [deg] clockwise from 12 o'clock, [r] units from the centre. */
fun DrawScope.polar(deg: Float, r: Float) = polar(center, deg, r * u)

/** Point at [deg] clockwise from 12 o'clock, [r] pixels from [from]. */
fun polar(from: Offset, deg: Float, r: Float): Offset {
    val a = Math.toRadians(deg.toDouble())
    return Offset(from.x + (r * sin(a)).toFloat(), from.y - (r * cos(a)).toFloat())
}

@Composable
fun typefaceOf(family: FontFamily) = LocalFontFamilyResolver.current.resolve(family).value as Typeface

/**
 * [text] as a path centred on [at], sized so the digits' ink is [height] px tall, or narrower to fit [maxWidth].
 * Every digit shares that one height, so nothing shifts as they change.
 */
fun inkPath(text: String, typeface: Typeface, height: Float, maxWidth: Float, at: Offset): Path {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.typeface = typeface; textSize = 100f }
    val ink = Rect().also { paint.getTextBounds("0123456789", 0, 10, it) }
    paint.textSize = 100f * minOf(height / ink.height().coerceAtLeast(1), maxWidth / paint.measureText(text).coerceAtLeast(1f))
    paint.getTextBounds("0123456789", 0, 10, ink)
    return android.graphics.Path().also { paint.getTextPath(text, 0, text.length, at.x - paint.measureText(text) / 2, at.y - ink.exactCenterY(), it) }.asComposePath()
}

/** Hours over minutes on a square face: two pairs of digits [height] px tall, centred on its top and bottom halves. */
fun stackedTime(c: ClockState, typeface: Typeface, size: Size, height: Float = size.width / 3f) = listOf(
    inkPath(c.hh, typeface, height, size.width * .77f, Offset(size.width / 2, size.height * .255f)),
    inkPath(c.mm, typeface, height, size.width * .77f, Offset(size.width / 2, size.height * .755f)),
)

/** The date and AM/PM as small print along the foot of a square face; null when both are off. */
fun footnote(c: ClockState, typeface: Typeface, size: Size): Path? =
    listOfNotNull(c.date, c.ampm.ifEmpty { null }).joinToString(" · ").ifEmpty { null }
        ?.let { inkPath(it, typeface, size.width * 7f / 300f, size.width * .7f, Offset(size.width / 2, size.height * .967f)) }

/** The wall clock in ms, read in a draw block so it redraws every frame while motion is on; it stays still when motion is off. */
@Composable
fun frameClock(): () -> Long {
    val tick by spin(1_000)
    return { tick.let { System.currentTimeMillis() } }
}

/** [draw] in [ink], then again in [page] over a solid [shape]: the shape flips the colours of whatever it covers. */
inline fun DrawScope.flipUnder(shape: Path, ink: Color, page: Color, draw: DrawScope.(Color) -> Unit) {
    draw(ink)
    clipPath(shape) { drawRect(ink); draw(page) }
}

/** Crosshair: four short lines on the axes between [from] and [to] units. */
fun DrawScope.crossTicks(color: Color, from: Float, to: Float, width: Float = 1f) {
    for (deg in listOf(0f, 90f, 180f, 270f)) drawLine(color, polar(deg, from), polar(deg, to), width * u)
}

/** The CAUTION-style crosshair (150-unit viewbox drawn into any square), used on the launch screen. */
fun DrawScope.crosshair(color: Color, turn: Float) {
    val k = size.width / 150f
    fun pt(deg: Double, r: Float): Offset {
        val a = Math.toRadians(deg)
        return Offset(center.x + (r * k * sin(a)).toFloat(), center.y - (r * k * cos(a)).toFloat())
    }
    drawCircle(color, 2 * k, center)
    rotate(turn) {
        for (deg in 0 until 360 step 90) {
            drawLine(color, pt(deg.toDouble(), 53f), pt(deg.toDouble(), 67f), k)
            drawLine(color, pt(deg + 45.0, 51f), pt(deg + 45.0, 64f), 2 * k)
        }
    }
}
