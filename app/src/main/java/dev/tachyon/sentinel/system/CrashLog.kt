package dev.tachyon.sentinel.system

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import dev.tachyon.sentinel.BuildConfig
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** A crash, written as plain text someone can paste into a GitHub issue. */
fun crashReport(e: Throwable, version: String, device: String, android: String, time: String): String =
    "Sentinel OS $version · $device · Android $android · $time\n\n" + e.stackTraceToString().lines().take(60).joinToString("\n")

/** The line SIGNALS shows for a report: the error itself, without the header. */
fun crashHeadline(report: String): String = report.lines().drop(2).firstOrNull { it.isNotBlank() }.orEmpty().trim()

/** Keeps the last crash on the phone so SIGNALS can offer it on the next start. Nothing leaves the phone unless it's copied. */
object CrashLog {
    private fun file(ctx: Context) = File(ctx.filesDir, "crash.txt")

    fun install(ctx: Context) {
        val app = ctx.applicationContext; val before = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, e ->
            runCatching {
                file(app).writeText(crashReport(e, BuildConfig.VERSION_NAME, "${Build.MANUFACTURER} ${Build.MODEL}", Build.VERSION.RELEASE,
                    LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))))
            }
            before?.uncaughtException(thread, e)
        }
    }

    fun read(ctx: Context): String? = runCatching { file(ctx).takeIf { it.exists() }?.readText() }.getOrNull()?.takeIf { it.isNotBlank() }
    fun clear(ctx: Context) { file(ctx).delete() }
}

/** Puts [text] on the clipboard; [sensitive] keeps it out of the clipboard preview, as for login codes. */
fun copyText(ctx: Context, label: String, text: String, sensitive: Boolean = false) =
    ctx.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(label, text).apply {
        if (sensitive) description.extras = PersistableBundle().apply { putBoolean("android.content.extra.IS_SENSITIVE", true) }
    })
