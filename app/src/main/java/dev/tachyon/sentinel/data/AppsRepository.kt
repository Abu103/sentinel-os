package dev.tachyon.sentinel.data

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.Rect
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.os.UserManager
import android.util.LruCache
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.os.Build
import dev.tachyon.sentinel.system.IconPacks
import dev.tachyon.sentinel.data.parseIconRef
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class AppsRepository(private val context: Context, private val settings: SettingsStore, private val scope: CoroutineScope) {
    private val launcher = context.getSystemService(LauncherApps::class.java)
    private val users = context.getSystemService(UserManager::class.java)
    @Volatile private var targets = emptyMap<String, Pair<ComponentName, UserHandle>>()
    private val io = Dispatchers.IO.limitedParallelism(1) // refreshes run one at a time, in order
    // sized by memory, not count: about 100 dock-size icons, so a long app list can't push the heap into long GC pauses
    private val icons = object : LruCache<String, ImageBitmap>(32 shl 20) { override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4 }
    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    val apps: StateFlow<List<AppEntry>> = _apps

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(pkg: String, user: UserHandle) = refresh(prune = true)
        override fun onPackageAdded(pkg: String, user: UserHandle) = refresh()
        override fun onPackageChanged(pkg: String, user: UserHandle) = refresh()
        override fun onPackagesAvailable(pkgs: Array<out String>, user: UserHandle, replacing: Boolean) = refresh()
        override fun onPackagesUnavailable(pkgs: Array<out String>, user: UserHandle, replacing: Boolean) = refresh()
    }

    // the last app list, kept on disk: after Android closes the launcher in the background, home comes back with its dock at once
    private val saved = java.io.File(context.filesDir, "apps.tsv")

    init {
        launcher.registerCallback(callback, Handler(Looper.getMainLooper()))
        scope.launch(io) { if (_apps.value.isEmpty()) runCatching { decodeApps(saved.readText()) }.getOrNull()?.takeIf { it.isNotEmpty() }?.let { if (_apps.value.isEmpty()) _apps.value = it } }
        refresh()
    }

    /** Re-reads the app list. Only a real uninstall prunes settings; apps that are briefly unavailable keep theirs. */
    fun refresh(prune: Boolean = false) {
        scope.launch(io) {
            val found = mutableMapOf<String, Pair<ComponentName, UserHandle>>()
            val list = launcher.profiles.flatMap { user ->
                val id = users.getSerialNumberForUser(user).toInt()
                launcher.getActivityList(null, user).filter { it.componentName.packageName != context.packageName }.map { info ->
                    val c = info.componentName
                    val key = "${c.packageName}/${c.className}#$id"
                    found[key] = c to user
                    AppEntry(key, c.packageName, info.label.toString(), id, categorize(c.packageName, info.label.toString(), info.applicationInfo.category))
                }
            }
            targets = found
            icons.evictAll()
            _apps.value = list
            runCatching { saved.writeText(encodeApps(list)) }
            if (prune) settings.update { it.pruned(found.keys) }
        }
    }

    fun close() = launcher.unregisterCallback(callback)

    private val packs = HashMap<String, IconPacks.Pack?>()

    /** Packs load once, when first asked for. */
    @Synchronized fun packFor(pkg: String): IconPacks.Pack? = if (pkg.isEmpty()) null else packs.getOrPut(pkg) { IconPacks.load(context, pkg) }

    /** One drawable from a pack, for the picker grid. Off the main thread. */
    fun packIcon(pkg: String, name: String): ImageBitmap? = icons["@$pkg/$name"]
        ?: packFor(pkg)?.named(name)?.toBitmap(144, 144)?.asImageBitmap()?.also { icons.put("@$pkg/$name", it) }

    /** The app's icon from [iconPack] when the pack has one for it, else the app's own. Call off the main thread. */
    fun icon(key: String, iconPack: String = "", picked: String? = null): ImageBitmap? = icons["$iconPack|$picked|$key"] ?: targets[key]?.let { (c, user) ->
        val drawable = picked?.let(::parseIconRef)?.let { (pkg, name) -> packFor(pkg)?.named(name) }
            ?: packFor(iconPack)?.icon("${c.packageName}/${c.className}")
            ?: launcher.resolveActivity(Intent().setComponent(c), user)?.getBadgedIcon(0)
        drawable?.toBitmap(ICON_PX, ICON_PX)?.asImageBitmap()?.also { icons.put("$iconPack|$picked|$key", it) }
    }

    private val noMono = java.util.Collections.newSetFromMap(java.util.concurrent.ConcurrentHashMap<String, Boolean>())

    /**
     * The app's own monochrome icon (Android 13 and later), cut like a normal icon with its safe zone filling the tile, for
     * THEMED; null when the app ships none. Call off the main thread.
     */
    fun monoIcon(key: String): ImageBitmap? {
        if (Build.VERSION.SDK_INT < 33) return null
        if (key in noMono) return null
        icons["mono|$key"]?.let { return it }
        val (c, user) = targets[key] ?: return null
        val mono = (launcher.resolveActivity(Intent().setComponent(c), user)?.getIcon(0) as? AdaptiveIconDrawable)?.monochrome
        if (mono == null) { noMono += key; return null }
        // an adaptive layer is 108 dp with the visible 72 in the middle: draw it half again as big so the middle fills the tile
        val o = ICON_PX / 4
        val b = Bitmap.createBitmap(ICON_PX, ICON_PX, Bitmap.Config.ARGB_8888)
        mono.setBounds(-o, -o, ICON_PX + o, ICON_PX + o); mono.draw(Canvas(b))
        return b.asImageBitmap().also { icons.put("mono|$key", it) }
    }

    /** A notification's icon: its app's, or for apps with no launcher entry (screenshots, system) the package's. Kept like the others. */
    fun signalIcon(key: String?, pkg: String, iconPack: String = "", picked: String? = null): ImageBitmap? = key?.let { icon(it, iconPack, picked) }
        ?: icons["#$pkg"] ?: runCatching { context.packageManager.getApplicationIcon(pkg).toBitmap(96, 96).asImageBitmap() }.getOrNull()?.also { icons.put("#$pkg", it) }

    /**
     * The actions an app publishes for its launcher icon (chats, camera modes), its own first, at most five.
     * Only the default launcher may read them, so this is empty until Sentinel is home. Call off the main thread.
     */
    fun shortcuts(key: String): List<AppShortcut> {
        val (c, user) = targets[key] ?: return emptyList()
        val query = LauncherApps.ShortcutQuery().setPackage(c.packageName).setActivity(c)
            .setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or LauncherApps.ShortcutQuery.FLAG_MATCH_CACHED)
        val found = runCatching { if (launcher.hasShortcutHostPermission()) launcher.getShortcuts(query, user).orEmpty() else emptyList() }.getOrDefault(emptyList())
        return found.filter { it.isEnabled }.sortedWith(compareBy({ !it.isDeclaredInManifest }, { it.rank }))
            .mapNotNull { info -> (info.shortLabel ?: info.longLabel)?.toString()?.takeIf { it.isNotBlank() }?.let { AppShortcut(info.id, it.uppercase()) } }.take(5)
    }

    fun startShortcut(key: String, id: String) {
        val (c, user) = targets[key] ?: return
        runCatching { launcher.startShortcut(c.packageName, id, null, null, user) }
    }

    fun launch(key: String, bounds: Rect? = null, options: Bundle? = null) {
        val (c, user) = targets[key] ?: return
        try { launcher.startMainActivity(c, user, bounds, options) } catch (_: ActivityNotFoundException) { refresh() } catch (_: SecurityException) { refresh() }
    }

    fun openInfo(key: String) {
        val (c, user) = targets[key] ?: return
        runCatching { launcher.startAppDetailsActivity(c, user, null, null) }
    }

    fun uninstall(key: String) {
        val (c, user) = targets[key] ?: return
        runCatching {
            context.startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:${c.packageName}"))
                .putExtra(Intent.EXTRA_USER, user).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}

/** One action from an app's shortcut list, as the hold menu shows it. */
data class AppShortcut(val id: String, val label: String)

/** The biggest icon is the XL dock at 60 dp: 180 px covers it at 3x. */
private const val ICON_PX = 180
