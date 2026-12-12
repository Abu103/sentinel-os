package dev.tachyon.sentinel.system

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.provider.Settings

/**
 * What SILENT RUN does to Do Not Disturb: turning on sets priority-only, but only when DND was fully off, and remembers it did;
 * turning off undoes only what it did itself. Returns the filter to set, or null to leave it, and whether it is now Sentinel's doing.
 */
fun silentFilter(current: Int, on: Boolean, ours: Boolean): Pair<Int?, Boolean> = when {
    on && current == NotificationManager.INTERRUPTION_FILTER_ALL -> NotificationManager.INTERRUPTION_FILTER_PRIORITY to true
    on -> null to ours
    ours -> NotificationManager.INTERRUPTION_FILTER_ALL to false
    else -> null to false
}

object SilentRun {
    /** Applies [on] to Do Not Disturb; false when Sentinel isn't allowed to change it yet. */
    fun apply(ctx: Context, on: Boolean): Boolean {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (!nm.isNotificationPolicyAccessGranted) return false
        val prefs = ctx.getSharedPreferences("silent", Context.MODE_PRIVATE)
        val (filter, ours) = silentFilter(nm.currentInterruptionFilter, on, prefs.getBoolean("ours", false))
        filter?.let(nm::setInterruptionFilter)
        prefs.edit().putBoolean("ours", ours).apply()
        return true
    }

    /** Opens Android's page for Do Not Disturb access, once; true the first time. */
    fun askOnce(ctx: Context): Boolean {
        val prefs = ctx.getSharedPreferences("silent", Context.MODE_PRIVATE)
        if (prefs.getBoolean("asked", false)) return false
        prefs.edit().putBoolean("asked", true).apply()
        runCatching { ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        return true
    }
}
