package dev.tachyon.sentinel.system

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import dev.tachyon.sentinel.data.StepLog
import dev.tachyon.sentinel.data.read
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDateTime

/** The STEPS readout: Android's step counter, batched so it wakes the phone about once a minute, kept per hour for today. */
object Steps {
    private val _log = MutableStateFlow<StepLog?>(null)
    val log: StateFlow<StepLog?> = _log
    private var started = false

    fun allowed(ctx: Context) = ctx.checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED

    fun start(ctx: Context) {
        if (started || !allowed(ctx)) return
        val app = ctx.applicationContext; val sensors = app.getSystemService(SensorManager::class.java)
        val counter = sensors.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) ?: return
        started = true
        val prefs = app.getSharedPreferences("steps", Context.MODE_PRIVATE)
        _log.value = StepLog.decode(prefs.getString("log", null))
        sensors.registerListener(object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                val now = LocalDateTime.now()
                val next = (_log.value ?: StepLog()).read(e.values[0].toLong(), now.toLocalDate().toString(), now.hour)
                _log.value = next; prefs.edit().putString("log", next.encode()).apply()
            }
            override fun onAccuracyChanged(s: Sensor?, a: Int) = Unit
        }, counter, SensorManager.SENSOR_DELAY_NORMAL, 60_000_000)
    }
}
