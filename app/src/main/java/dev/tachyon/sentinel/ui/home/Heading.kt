package dev.tachyon.sentinel.ui.home

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import dev.tachyon.sentinel.data.turnToward
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens
import kotlinx.coroutines.awaitCancellation

/** The phone's heading in degrees from the rotation sensor, smoothed; only while home is on screen and [on]. */
@Composable
fun rememberHeading(on: Boolean): State<Float?> {
    val ctx = LocalContext.current; val lifecycle = LocalLifecycleOwner.current.lifecycle
    return produceState<Float?>(null, on) {
        if (!on) return@produceState
        val sensors = ctx.getSystemService(SensorManager::class.java)
        val sensor = sensors.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) ?: return@produceState
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            val matrix = FloatArray(9); val angles = FloatArray(3)
            val listener = object : SensorEventListener {
                override fun onSensorChanged(e: SensorEvent) {
                    SensorManager.getRotationMatrixFromVector(matrix, e.values); SensorManager.getOrientation(matrix, angles)
                    val deg = Math.toDegrees(angles[0].toDouble()).toFloat()
                    value = value?.let { turnToward(it, deg, .2f) } ?: ((deg + 360) % 360)
                }
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            sensors.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
            try { awaitCancellation() } finally { sensors.unregisterListener(listener) }
        }
    }
}

/** A short compass tape, 90° wide: a tick every 10°, longer every 30°, the heading marked in the middle. */
@Composable
fun HeadingTape(heading: State<Float?>, modifier: Modifier = Modifier) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    Canvas(modifier.fillMaxWidth().height(10.dp)) {
        val deg = heading.value ?: return@Canvas
        val perDeg = size.width / 90f; val mid = size.width / 2
        for (d in (deg - 50).toInt() / 10 * 10..(deg + 50).toInt() step 10) {
            val x = mid + (d - deg) * perDeg
            if (x < 0 || x > size.width) continue
            val tall = d % 30 == 0
            drawLine(t.line(if (tall) .6f else .3f), Offset(x, if (tall) 0f else size.height * .45f), Offset(x, size.height), 1.dp.toPx())
        }
        drawLine(accent, Offset(mid, 0f), Offset(mid, size.height), 2.dp.toPx())
    }
}
