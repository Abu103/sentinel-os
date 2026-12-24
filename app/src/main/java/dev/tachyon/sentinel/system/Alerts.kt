package dev.tachyon.sentinel.system

import dev.tachyon.sentinel.data.Lingo
import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import dev.tachyon.sentinel.MainActivity
import dev.tachyon.sentinel.R

/** Sentinel's own quiet notifications: the charge alert and rain soon. */
object Alerts {
    const val CHARGE = 1
    const val RAIN = 2
    private const val CHANNEL = "alerts"

    fun allowed(ctx: Context) = Build.VERSION.SDK_INT < 33 || ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun post(ctx: Context, id: Int, title: String, text: String) {
        if (!allowed(ctx)) return
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, if (Lingo.pt) "Alertas do Sentinel" else "Sentinel alerts", NotificationManager.IMPORTANCE_DEFAULT).apply { description = if (Lingo.pt) "Alerta de carga e chuva em breve" else "Charge alert and rain soon" })
        val open = PendingIntent.getActivity(ctx, id, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE)
        runCatching {
            nm.notify(id, android.app.Notification.Builder(ctx, CHANNEL).setSmallIcon(R.drawable.ic_alert).setContentTitle(Lingo.tr(title)).setContentText(text)
                .setContentIntent(open).setAutoCancel(true).build())
        }
    }
}
