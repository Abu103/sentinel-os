package dev.tachyon.sentinel.system

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat

/** What special access the launcher has right now. */
data class Access(
    val notifications: Boolean = false, val lock: Boolean = false, val calendar: Boolean = false, val phone: Boolean = false, val location: Boolean = false, val microphone: Boolean = false,
    val usage: Boolean = false, val alerts: Boolean = false, val steps: Boolean = false, val contacts: Boolean = false, val bluetooth: Boolean = false,
)

enum class AccessCard { SIGNALS, LOCK }

fun readAccess(ctx: Context) = Access(
    notifications = ctx.packageName in NotificationManagerCompat.getEnabledListenerPackages(ctx),
    lock = LockService.enabled,
    calendar = ctx.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED,
    phone = ctx.checkSelfPermission(Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED,
    location = ctx.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED,
    microphone = ctx.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED,
    usage = usageAllowed(ctx),
    alerts = Alerts.allowed(ctx),
    steps = Steps.allowed(ctx),
    contacts = ctx.checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED,
    bluetooth = bluetoothAllowed(ctx),
)

/** Usage access, which Android grants in its own settings page; the DATA readout needs it. */
fun usageAllowed(ctx: Context) = runCatching {
    ctx.getSystemService(android.app.AppOpsManager::class.java).unsafeCheckOpNoThrow(android.app.AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), ctx.packageName) == android.app.AppOpsManager.MODE_ALLOWED
}.getOrDefault(false)

fun openUsageAccess(ctx: Context) = ctx.open(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))

private fun Context.open(intent: Intent, fallback: Intent? = null) {
    val i = intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { startActivity(i) }.onFailure { fallback?.let { f -> runCatching { startActivity(f.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } } }
}

fun openNotificationAccess(ctx: Context) = ctx.open(
    Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
        .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, ComponentName(ctx, SignalsListener::class.java).flattenToString()),
    Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS),
)

fun openAccessibility(ctx: Context) = ctx.open(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))

/** App info, where Android hides "Allow restricted settings" for apps installed from an APK. */
fun openOwnAppInfo(ctx: Context) = ctx.open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")))
