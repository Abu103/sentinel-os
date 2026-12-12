package dev.tachyon.sentinel.data

import android.content.Context
import dev.tachyon.sentinel.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** What the update notice lists for this version; the release page has the rest. */
val WhatsNew = listOf(
    "SETTINGS NOW SIT AT THE END OF THE INDEX",
    "NEW FACES, HERB PALETTES AND WALLPAPERS",
    "APP ICONS IN THE INDEX · SHORTCUTS IN THE HOLD MENU",
    "NEW APP ICON, TYPEFACES AND SMALL ANIMATIONS",
)

/** The release page for [version]; builds that were never released open the list of releases. */
fun changelogUrl(version: String) = "https://github.com/Tachyon-os/sentinel-os/releases" + if (version.first().isDigit()) "/tag/v$version" else ""

/** "UPDATED TODAY 11:28", or with the date when it was another day. */
fun updatedText(at: LocalDateTime, now: LocalDateTime): String =
    "UPDATED " + at.format(DateTimeFormatter.ofPattern(if (at.toLocalDate() == now.toLocalDate()) "'TODAY' HH:mm" else "d MMM HH:mm", Locale.ENGLISH)).uppercase(Locale.ROOT)

/**
 * After an update the new version shows once as a toast, then stays pinned at the top of SIGNALS until marked read.
 * A fresh install starts read. Kept apart from the settings, so a reset or a restored backup doesn't bring it back.
 */
class UpdateNotice(context: Context) {
    private val prefs = context.getSharedPreferences("notice", Context.MODE_PRIVATE)
    private val info = runCatching { context.packageManager.getPackageInfo(context.packageName, 0) }.getOrNull()
    val version: String = BuildConfig.VERSION_NAME
    val updatedAt: LocalDateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(info?.lastUpdateTime ?: 0), ZoneId.systemDefault())

    init {
        if (info != null && info.firstInstallTime == info.lastUpdateTime && prefs.getString("read", null) == null)
            prefs.edit().putString("read", version).putString("toasted", version).apply()
    }

    val unread = MutableStateFlow(prefs.getString("read", null) != version)

    /** True the first time it is asked after an update, so the toast shows once. */
    fun takeToast(): Boolean = (unread.value && prefs.getString("toasted", null) != version).also { if (it) prefs.edit().putString("toasted", version).apply() }

    fun markRead() { prefs.edit().putString("read", version).apply(); unread.value = false }
}
