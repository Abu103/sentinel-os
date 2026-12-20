package dev.tachyon.sentinel.system

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.provider.Settings
import dev.tachyon.sentinel.data.Release
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** Where an in-app update stands. */
sealed interface UpdateState {
    data object Idle : UpdateState
    data class Downloading(val progress: Float) : UpdateState
    data object Installing : UpdateState
    data object Failed : UpdateState
}

/**
 * Downloads a release's APK into the app's cache and hands it to Android's installer. The first time, Android asks to
 * allow installs from Sentinel; after one update Sentinel is its own installer, so later ones go through
 * without a prompt. Android checks the APK is signed like the installed app, so nothing else can slip in this way.
 */
object Updater {
    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state = _state.asStateFlow()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Starts the update, or opens the page that allows installs from Sentinel when that isn't on yet; false means it opened the page. */
    fun start(ctx: Context, release: Release): Boolean {
        val app = ctx.applicationContext
        if (!app.packageManager.canRequestPackageInstalls()) {
            app.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${app.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return false
        }
        if (_state.value is UpdateState.Downloading || _state.value == UpdateState.Installing) return true
        _state.value = UpdateState.Downloading(0f)
        scope.launch {
            runCatching { install(app, download(app, release.apk)) }.onFailure { _state.value = UpdateState.Failed }
        }
        return true
    }

    private fun download(ctx: Context, url: String): File {
        val file = File(ctx.cacheDir, "update.apk")
        // GitHub answers with a redirect to its file host, which HttpURLConnection follows on https
        (URL(url).openConnection() as HttpURLConnection).run {
            connectTimeout = 10_000; readTimeout = 20_000
            try {
                val size = contentLengthLong.takeIf { it > 0 }
                inputStream.use { input -> file.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024); var done = 0L
                    while (true) { val n = input.read(buf); if (n < 0) break; out.write(buf, 0, n); done += n; size?.let { _state.value = UpdateState.Downloading(done.toFloat() / it) } }
                } }
            } finally { disconnect() }
        }
        return file
    }

    private fun install(ctx: Context, apk: File) {
        _state.value = UpdateState.Installing
        val installer = ctx.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(ctx.packageName)
            setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        }
        val id = installer.createSession(params)
        installer.openSession(id).use { session ->
            session.openWrite("sentinel.apk", 0, apk.length()).use { out -> apk.inputStream().use { it.copyTo(out) }; session.fsync(out) }
            val done = PendingIntent.getBroadcast(ctx, id, Intent(ctx, InstallResult::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE)
            session.commit(done.intentSender)
        }
        apk.delete()
    }

    internal fun failed() { _state.value = UpdateState.Failed }
}

/** Android's answer to an install: it may need you to confirm on its screen, or it failed. Success restarts the app. */
class InstallResult : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION") val confirm = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT) ?: return Updater.failed()
                ctx.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            PackageInstaller.STATUS_SUCCESS -> Unit
            else -> Updater.failed()
        }
    }
}
