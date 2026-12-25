package dev.tachyon.sentinel.system

import dev.tachyon.sentinel.data.Lingo
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import dev.tachyon.sentinel.data.drainRate
import dev.tachyon.sentinel.data.HourLog
import dev.tachyon.sentinel.data.minutesLeft
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** The battery as the readouts see it: level, charging, minutes left (or until full), and the details sheet's extras. */
data class BatteryState(
    val level: Int, val charging: Boolean, val minutes: Long? = null,
    val tempC: Float? = null, val volts: Float? = null, val health: String = "--",
)

/** Listens to the battery for the whole app: the readouts, the time-left estimate and the charge alert. */
object Battery {
    private val _state = MutableStateFlow<BatteryState?>(null)
    val state: StateFlow<BatteryState?> = _state
    /** Charging past this % posts the charge alert once; 0 is off. Set from settings. */
    @Volatile var alertAt = 0
    private val log = ArrayDeque<Pair<Long, Int>>()
    /** The levels seen in the last three hours on battery, oldest first; empty while charging. */
    val levels get() = log.map { it.second }
    private var alerted = false
    private var started = false
    /** The level last seen in each hour of today, for SIGNAL's hourly card; kept so a restart doesn't lose the morning. */
    private var hours = HourLog()
    private var saved: android.content.SharedPreferences? = null
    fun powerHours(): List<Int> = hours.today(java.time.LocalDate.now().toString())

    fun start(ctx: Context) {
        if (started) return
        started = true
        val app = ctx.applicationContext
        saved = app.getSharedPreferences("power", Context.MODE_PRIVATE).also { hours = HourLog.decode(it.getString("log", null)) }
        val receiver = object : BroadcastReceiver() { override fun onReceive(c: Context, i: Intent) = read(app, i) }
        app.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))?.let { read(app, it) }
    }

    private fun read(ctx: Context, i: Intent) {
        val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) * 100 / i.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        if (level < 0) return
        val status = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL && i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
        val now = System.currentTimeMillis()
        hours.put(java.time.LocalDate.now().toString(), java.time.LocalTime.now().hour, level).takeIf { it != hours }?.let { hours = it; saved?.edit()?.putString("log", it.encode())?.apply() }
        // the estimate learns from the last three hours unplugged; plugging in starts it over
        if (charging) log.clear() else if (log.lastOrNull()?.second != level) { log.addLast(now to level); while (log.size > 2 && now - log.first().first > 3 * 3_600_000L) log.removeFirst() }
        val minutes = if (charging) ctx.getSystemService(BatteryManager::class.java).computeChargeTimeRemaining().takeIf { it > 0 }?.let { it / 60_000 }
            else drainRate(log.toList())?.let { minutesLeft(level, it) }
        _state.value = BatteryState(
            level, charging, minutes,
            i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE).takeIf { it != Int.MIN_VALUE }?.let { it / 10f },
            i.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1).takeIf { it > 0 }?.let { it / 1000f },
            healthName(i.getIntExtra(BatteryManager.EXTRA_HEALTH, -1)),
        )
        if (!charging || level < alertAt - 1) alerted = false
        if (charging && alertAt > 0 && level >= alertAt && !alerted) {
            alerted = true
            Alerts.post(ctx, Alerts.CHARGE, "CHARGED TO $level%", if (Lingo.pt) "Pode desconectar agora para manter a bateria saudável." else "You can unplug now to keep the battery healthy.")
        }
    }

    private fun healthName(h: Int) = when (h) {
        BatteryManager.BATTERY_HEALTH_GOOD -> "GOOD"; BatteryManager.BATTERY_HEALTH_OVERHEAT -> "HOT"; BatteryManager.BATTERY_HEALTH_DEAD -> "WORN OUT"
        BatteryManager.BATTERY_HEALTH_COLD -> "COLD"; BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "OVER VOLTAGE"; else -> "--"
    }
}
