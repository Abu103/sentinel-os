package dev.tachyon.sentinel.system

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import dev.tachyon.sentinel.data.CheckCard
import dev.tachyon.sentinel.data.checkup
import java.time.LocalDate

/** Reads the phone for CHECKUP; call it off the main thread. */
fun readCheckup(ctx: Context): List<CheckCard> {
    val sticky = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val cycles = if (Build.VERSION.SDK_INT >= 34) sticky?.getIntExtra(BatteryManager.EXTRA_CYCLE_COUNT, -1)?.takeIf { it >= 0 } else null
    val state = Battery.state.value
    val disk = StatFs(Environment.getDataDirectory().path)
    val patch = runCatching { LocalDate.parse(Build.VERSION.SECURITY_PATCH) }.getOrNull()
    return checkup(state?.health ?: "--", cycles, disk.availableBytes, disk.totalBytes, state?.tempC, Build.VERSION.RELEASE, patch, LocalDate.now())
}
