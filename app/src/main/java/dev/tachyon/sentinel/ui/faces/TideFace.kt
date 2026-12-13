package dev.tachyon.sentinel.ui.faces

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.spin
import dev.tachyon.sentinel.ui.theme.LocalDisplayFont
import dev.tachyon.sentinel.ui.theme.LocalMotion
import dev.tachyon.sentinel.ui.theme.LocalTextFont
import dev.tachyon.sentinel.ui.theme.LocalTokens
import kotlin.math.sin

/** TIDE: the minutes fill the face like water, level with the ground as the phone tilts; the time flips colour under it. */
@Composable
fun TideFace(c: ClockState, s: Settings) {
    val t = LocalTokens.current; val motion = LocalMotion.current
    val display = typefaceOf(LocalDisplayFont.current); val text = typefaceOf(LocalTextFont.current)
    val wave by spin(6_000); val tilt by rememberTilt(motion)
    val full = (c.minute + c.second / 60f) / 60f
    Spacer(Modifier.fillMaxSize().drawWithCache {
        val k = size.width / 300f; val inset = 2f * k
        val box = RoundRect(inset, inset, size.width - inset, size.height - inset, CornerRadius(28f * k))
        val tank = Path().apply { addRoundRect(box) }
        val ink = listOfNotNull(
            inkPath(c.time, display, 64f * k, 240f * k, Offset(size.width / 2, 140f * k)),
            c.date?.let { inkPath("$it ${c.ampm}".trim(), text, 7f * k, 180f * k, Offset(size.width / 2, 22f * k)) },
            c.ss.takeIf { s.secs }?.let { inkPath(it, text, 9f * k, 30f * k, Offset(size.width - 28f * k, 276f * k)) },
        )
        val marks = (1 until 12).map { i -> (box.bottom - box.height * i / 12) to (i % 3 == 0) }
        val labels = marks.filter { it.second }.mapIndexed { i, (y, _) -> inkPath("${(i + 1) * 15}", text, 6f * k, 20f * k, Offset(size.width - 30f * k, y)) }
        onDrawBehind {
            drawPath(tank, t.line(.35f), style = Stroke(1.5f * k))
            marks.forEach { (y, long) -> drawLine(t.line(.35f), Offset(size.width - (if (long) 20f else 12f) * k, y), Offset(size.width - 4f * k, y), k) }
            labels.forEach { drawPath(it, t.line(.35f)) }
            // the surface: level with the ground, with two waves running across it
            val level = box.bottom - box.height * full; val phase = Math.toRadians(wave.toDouble())
            val surface = Path().apply {
                moveTo(0f, size.height)
                var x = 0f
                while (x <= size.width) {
                    val swell = if (motion) 4f * sin(x / k * .035 + phase) + 2f * sin(x / k * .09 - phase * 2) else 0.0
                    lineTo(x, (level - (x - size.width / 2) * tilt + swell * k).toFloat()); x += 3f * k
                }
                lineTo(size.width, size.height); close()
            }
            flipUnder(Path.combine(PathOperation.Intersect, surface, tank), t.fg, t.bg) { color -> ink.forEach { drawPath(it, color) } }
        }
    })
}

/** How far the ground's level leans across the screen (rise over run), from the gravity sensor; 0 when motion is off or the phone lies flat. */
@Composable
private fun rememberTilt(enabled: Boolean): State<Float> {
    val tilt = remember { mutableFloatStateOf(0f) }; val ctx = LocalContext.current
    DisposableEffect(enabled) {
        val sensors = ctx.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val gravity = sensors?.getDefaultSensor(Sensor.TYPE_GRAVITY) ?: sensors?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                val (x, y) = e.values
                val lean = if (y > 2f) (-x / y).coerceIn(-.6f, .6f) else 0f
                tilt.floatValue += (lean - tilt.floatValue) * .15f
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        if (enabled && gravity != null) sensors?.registerListener(listener, gravity, SensorManager.SENSOR_DELAY_UI) else tilt.floatValue = 0f
        onDispose { sensors?.unregisterListener(listener) }
    }
    return tilt
}
