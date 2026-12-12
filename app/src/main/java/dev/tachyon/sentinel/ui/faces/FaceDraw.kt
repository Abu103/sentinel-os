package dev.tachyon.sentinel.ui.faces

import androidx.compose.ui.geometry.Offset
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
fun DrawScope.polar(deg: Float, r: Float): Offset {
    val a = Math.toRadians(deg.toDouble())
    return Offset(center.x + (r * u * sin(a)).toFloat(), center.y - (r * u * cos(a)).toFloat())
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
