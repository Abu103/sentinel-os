package dev.tachyon.sentinel

import dev.tachyon.sentinel.data.autoBackupsToDelete
import dev.tachyon.sentinel.data.autoBackupDue
import dev.tachyon.sentinel.data.autoBackupName
import dev.tachyon.sentinel.data.endedFocus
import dev.tachyon.sentinel.data.Lingo
import dev.tachyon.sentinel.system.Cue
import dev.tachyon.sentinel.system.Sounds
import dev.tachyon.sentinel.data.isRaining
import dev.tachyon.sentinel.data.rainSoon
import dev.tachyon.sentinel.system.Battery
import dev.tachyon.sentinel.system.Alerts
import android.app.ActivityOptions
import android.app.Application
import dev.tachyon.sentinel.LastTouch
import android.app.SearchManager
import android.content.Intent
import android.provider.DocumentsContract
import dev.tachyon.sentinel.data.backupName
import dev.tachyon.sentinel.data.decodeSettings
import dev.tachyon.sentinel.data.toClear
import dev.tachyon.sentinel.data.encodeSettings
import dev.tachyon.sentinel.data.nextBackupNumber
import dev.tachyon.sentinel.data.readBackup
import dev.tachyon.sentinel.data.writeBackup
import java.time.LocalDate
import android.app.Notification
import android.os.Build
import android.os.Bundle
import dev.tachyon.sentinel.data.Signal
import dev.tachyon.sentinel.data.relevant
import dev.tachyon.sentinel.system.Access
import dev.tachyon.sentinel.system.AccessCard
import dev.tachyon.sentinel.system.LockService
import dev.tachyon.sentinel.data.MediaAction
import dev.tachyon.sentinel.data.Track
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.tachyon.sentinel.system.SignalsListener
import dev.tachyon.sentinel.system.readAccess
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.withContext
import android.annotation.SuppressLint
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import kotlinx.coroutines.delay
import dev.tachyon.sentinel.data.Readout
import dev.tachyon.sentinel.data.freshIndex
import dev.tachyon.sentinel.data.needsWeather
import dev.tachyon.sentinel.system.Atmos
import dev.tachyon.sentinel.system.WeatherSource
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.tachyon.sentinel.data.Action
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.AppsRepository
import dev.tachyon.sentinel.data.FontId
import dev.tachyon.sentinel.data.MediaFiles
import dev.tachyon.sentinel.data.Wallpaper
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.SettingsStore
import dev.tachyon.sentinel.data.NoteStore
import dev.tachyon.sentinel.data.UsageStore
import dev.tachyon.sentinel.data.weatherApp
import dev.tachyon.sentinel.data.UpdateNotice
import dev.tachyon.sentinel.data.changelogUrl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class View { HOME, INDEX, SETTINGS, SEARCH, CHECKUP }
enum class QuickTab { CHRONO, VIEW, SLOTS, DOCK }

/** Where the user is: the screen plus whatever sheet sits on top of it. */
data class Nav(
    val view: View = View.HOME, val quick: QuickTab? = null, val menuKey: String? = null,
    val toast: String? = null, val signals: Boolean = false, val card: AccessCard? = null, val player: Boolean = false, val iconFor: String? = null,
    /** SEARCH opened with these words, or SYSTEM CONFIG opened at this section or with this search. */
    val find: String = "", val section: String? = null,
)

data class UiState(
    val settings: Settings = Settings(), val apps: List<AppEntry> = emptyList(), val uses: Map<String, Int> = emptyMap(), val nav: Nav = Nav(),
    val signals: List<Signal> = emptyList(), val access: Access = Access(), val track: Track? = null, val atmos: Atmos? = null, val note: String = "",
    val lasts: Map<String, Long> = emptyMap(),
)

private data class Live(
    val settings: Settings, val apps: List<AppEntry>, val uses: Map<String, Int>, val lasts: Map<String, Long>, val note: String,
)

class HudViewModel(app: Application) : AndroidViewModel(app) {
    private val store = SettingsStore(app)
    private val usage = UsageStore(app)
    private val notes = NoteStore(app)
    val repo = AppsRepository(app, store, viewModelScope)
    private val nav = MutableStateFlow(Nav())
    val media = MediaFiles(app.filesDir) { f -> runCatching { Typeface.Builder(f).build() }.getOrNull() != null }
    /** Bumped whenever the wallpaper or font file changes, so the UI reloads them. */
    val mediaVersion = MutableStateFlow(0)

    private val access = MutableStateFlow(readAccess(app))
    // weather asks for a fresh fetch through this; [wxAt] is when the last one ran
    private val wxPoke = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private var wxAt = 0L
    val notice = UpdateNotice(app)
    private val atmos = MutableStateFlow<Atmos?>(null)

    private val live = combine(store.settings, repo.apps, usage.uses, usage.lasts, notes.note) { s, apps, uses, lasts, note -> Live(s, apps, uses, lasts, note) }
    val ui: StateFlow<UiState> = combine(
        live, nav, SignalsListener.signals.map(::relevant), access, combine(SignalsListener.track, atmos, ::Pair),
    ) { d, n, sig, acc, (track, wx) -> UiState(d.settings, d.apps, d.uses, n, sig, acc, track, wx, d.note, d.lasts) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, UiState())

    init {
        autoBackups()
        // TRAVEL MODE: home's time zone is the one the phone first started in
        viewModelScope.launch { if (store.settings.first().homeZone.isEmpty()) update { it.copy(homeZone = java.time.ZoneId.systemDefault().id) } }
        // the first start after an update says so once; the details wait pinned in SIGNALS
        if (notice.takeToast()) viewModelScope.launch { delay(1500); toast("UPDATED // v${notice.version} · SWIPE DOWN FOR WHAT'S NEW") }
        // the charge alert's level follows settings; the battery listener runs for the whole app
        viewModelScope.launch { store.settings.map { it.chargeAlert }.distinctUntilChanged().collect { Battery.alertAt = it } }
        // weather refreshes every 15 minutes while shown, at once when its settings or location access change, when
        // home comes back after 15 minutes, and when you've moved about 2 km
        viewModelScope.launch {
            combine(store.settings, access) { s, a -> s.needsWeather.takeIf { it }?.let { listOf(s.wxUnit, s.wxCity.trim(), a.location, s.wxSource, Readout.AIR in s.slots) } }
                .distinctUntilChanged()
                .collectLatest { key ->
                    if (key == null) { atmos.value = null; return@collectLatest }
                    val moved = LocationListener { wxPoke.tryEmit(Unit) }
                    val listening = store.settings.first().wxCity.isBlank() && listenForMoves(moved)
                    try {
                        while (true) {
                            WeatherSource.fetch(getApplication(), store.settings.first())?.let { atmos.value = it; warnRain(it) }
                            wxAt = System.currentTimeMillis()
                            withTimeoutOrNull(if (atmos.value == null) 60_000L else WX_EVERY) { wxPoke.first() }
                        }
                    } finally { if (listening) getApplication<Application>().getSystemService(LocationManager::class.java).removeUpdates(moved) }
                }
        }
    }

    /** RAIN SOON: one notification per shower, when the forecast sees rain starting in the next three hours. */
    private var rainWarned = 0L
    private suspend fun warnRain(a: Atmos) {
        if (!store.settings.first().rainAlert) return
        val now = System.currentTimeMillis()
        val (mins, chance) = rainSoon(a.weather.rainSlots, now, isRaining(a.weather.cond)) ?: return
        if (now - rainWarned < 3 * 3_600_000L) return
        rainWarned = now
        Alerts.post(getApplication(), Alerts.RAIN, if (mins < 15) "RAIN ANY MINUTE NOW" else "RAIN IN $mins MIN", (if (Lingo.pt) "$chance% de chance · " else "$chance% chance · ") + a.place)
    }

    /** Re-checks special access; called on resume, since the user grants it in system settings. */
    // several permission and binder checks: off the main thread, so coming back home never waits on them
    /** Back on home: weather older than 15 minutes is fetched again. */
    /** A fresh forecast now, from the weather page. */
    fun wxRefresh() { wxPoke.tryEmit(Unit) }
    fun wxResume() { if (System.currentTimeMillis() - wxAt > WX_EVERY) wxPoke.tryEmit(Unit) }

    /** Hears fixes other apps already asked for (no extra battery) and calls [moved] after about 2 km. */
    @SuppressLint("MissingPermission")
    private fun listenForMoves(moved: LocationListener): Boolean {
        val app = getApplication<Application>()
        if (app.checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) != android.content.pm.PackageManager.PERMISSION_GRANTED) return false
        return runCatching { app.getSystemService(LocationManager::class.java).requestLocationUpdates(LocationManager.PASSIVE_PROVIDER, 5 * 60_000L, 2000f, moved, Looper.getMainLooper()); true }.getOrDefault(false)
    }

    fun refreshAccess() { viewModelScope.launch(Dispatchers.Default) { access.value = readAccess(getApplication()) } }
    fun showCard(card: AccessCard?) = nav.update { it.copy(card = card) }

    fun open(view: View) {
        if (view == View.INDEX) ui.value.settings.let { if (it.freshIndex() != it) update { s -> s.freshIndex() } }
        nav.update { Nav(view = view) }
    }
    fun openQuick(tab: QuickTab) = nav.update { it.copy(quick = tab) }
    fun openSearch(words: String = "") = nav.update { Nav(view = View.SEARCH, find = words) }
    fun openSettings(section: String? = null, find: String = "") = nav.update { Nav(view = View.SETTINGS, section = section, find = find) }
    fun openMenu(key: String) = nav.update { it.copy(menuKey = key) }
    fun toast(text: String?) = nav.update { it.copy(toast = text) }

    /** Back: closes the top sheet first, then returns to home. */
    fun close() = nav.update {
        when {
            it.iconFor != null -> it.copy(iconFor = null)
            it.card != null -> it.copy(card = null)
            it.menuKey != null -> it.copy(menuKey = null)
            it.quick != null -> it.copy(quick = null)
            it.signals -> it.copy(signals = false)
            it.player -> it.copy(player = false)
            else -> Nav()
        }
    }

    fun update(change: (Settings) -> Settings) { viewModelScope.launch { store.update(change) } }
    fun saveHomeNote(text: String) { viewModelScope.launch { notes.set(text) } }

    /** Starts the app right away, with its launch sound, and leaves home clean behind it. */
    fun launch(key: String) {
        val s = ui.value.settings
        // FOCUS MODE: the apps left out stay shut until the timer ends
        if (dev.tachyon.sentinel.data.focusLocked(s, key, System.currentTimeMillis())) {
            toast("LOCKED UNTIL ${dev.tachyon.sentinel.system.clockOf(s.focusUntil)} · FOCUS"); return
        }
        // OPEN FROM THE ICON: the app grows out of where it was tapped
        if (s.openFromIcon) repo.launch(key, LastTouch.bounds(), LastTouch.options()) else repo.launch(key)
        update { it.copy(recentApps = (listOf(key) + it.recentApps.filter { k -> k != key }).take(8)) }
        ui.value.settings.let { if (it.sound && !it.silent) Sounds.play(Cue.LAUNCH) }
        viewModelScope.launch { usage.bump(key) }
        nav.update { Nav() }
    }

    /** Opens one of an app's shortcuts from its hold menu, counted as a use of the app. */
    fun startShortcut(key: String, id: String) {
        repo.startShortcut(key, id)
        viewModelScope.launch { usage.bump(key) }
        nav.update { Nav() }
    }

    /** A tap on the weather: opens the weather app, or a web search for the weather if there is none. */
    fun openWeather() {
        weatherApp(ui.value.apps)?.let { return launch(it.key) }
        val search = Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, "weather").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { getApplication<Application>().startActivity(search) }.onFailure { toast("NO WEATHER APP FOUND") }
    }

    fun saveWallpaper(uri: Uri) = viewModelScope.launch(Dispatchers.IO) {
        val app = getApplication<Application>()
        val saved = runCatching { app.contentResolver.openInputStream(uri)?.let { media.saveWallpaper(it, displayName(uri) ?: "image.jpg") } }.getOrNull()
        if (saved == null) return@launch toast("COULD NOT READ THAT IMAGE // TRY ANOTHER")
        store.update { it.copy(wallpaper = Wallpaper.CUSTOM) }
        mediaVersion.update { it + 1 }
    }

    /** Your own image goes; if it was the wallpaper, home goes back to none. */
    fun deleteWallpaper() = viewModelScope.launch(Dispatchers.IO) {
        media.deleteWallpaper()
        store.update { if (it.wallpaper == Wallpaper.CUSTOM) it.copy(wallpaper = Wallpaper.NONE) else it }
        mediaVersion.update { it + 1 }
    }

    fun saveFont(uri: Uri) = viewModelScope.launch(Dispatchers.IO) {
        val saved = runCatching {
            getApplication<Application>().contentResolver.openInputStream(uri)?.let { media.saveFont(it, displayName(uri) ?: "font.ttf") }
        }.getOrNull()
        if (saved == null) return@launch toast("COULD NOT READ THAT FILE // TRY ANOTHER")
        store.update { it.copy(font = FontId.CUSTOM) }
        mediaVersion.update { it + 1 }
    }

    private fun displayName(uri: Uri): String? = runCatching { getApplication<Application>().contentResolver
        .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null } }.getOrNull()

    /** Back from a launched app (or Recents) lands on home, not on a frozen launch screen. */

    override fun onCleared() = repo.close()

    /** Opens the app behind a notification, like tapping it in the shade. */
    fun openSignal(sig: Signal) {
        val intent = SignalsListener.intentFor(sig.key)
        val sent = intent != null && runCatching {
            intent.send(getApplication(), 0, null, null, null, null, startOptions())
        }.isSuccess
        if (!sent) ui.value.apps.firstOrNull { it.pkg == sig.pkg && it.userId == sig.userId }?.let { repo.launch(it.key) }
        if ((SignalsListener.find(sig.key)?.notification?.flags ?: 0) and Notification.FLAG_AUTO_CANCEL != 0) SignalsListener.dismiss(sig.key)
        nav.update { Nav() }
    }

    /** CLEAR leaves pinned signals alone; with nothing pinned it clears in one go. */
    fun clearSignals() {
        val pins = ui.value.settings.pins
        if (pins.isEmpty()) SignalsListener.dismissAll() else toClear(ui.value.signals, pins).forEach { SignalsListener.dismiss(it.key) }
    }
    fun openChangelog() = openUrl(changelogUrl(notice.version))
    fun markUpdateRead() = notice.markRead()

    /** A web page in the browser. */
    fun openUrl(url: String) { runCatching { getApplication<Application>().startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
    /** Dismissing a pinned signal unpins it too; a kept copy only needs unpinning. */
    fun dismissSignal(sig: Signal) {
        if (!sig.gone) SignalsListener.dismiss(sig.key)
        if (ui.value.settings.pins.any { it.key == sig.key }) update { it.copy(pins = it.pins.filter { p -> p.key != sig.key }) }
    }
    fun media(action: MediaAction) { SignalsListener.media(action) }

    /** Backups in the chosen folder, newest first, as (file name, document URI). */
    val backups = MutableStateFlow<List<Pair<String, Uri>>>(emptyList())

    fun setBackupFolder(uri: Uri) {
        val app = getApplication<Application>()
        runCatching { app.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION) }
        update { it.copy(backupFolder = uri.toString()) }
        listBackups(uri.toString())
    }

    fun listBackups(folder: String = ui.value.settings.backupFolder) = viewModelScope.launch(Dispatchers.IO) {
        backups.value = folderFiles(folder).filter { (name, _) -> name.startsWith("Sentinel-") && name.endsWith(".zip") }.sortedByDescending { (name, _) -> nextBackupNumber(listOf(name)) }
    }

    private fun folderFiles(folder: String): List<Pair<String, Uri>> = runCatching {
        val tree = Uri.parse(folder)
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        getApplication<Application>().contentResolver.query(children, arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)?.use { c ->
            buildList { while (c.moveToNext()) add(c.getString(1) to DocumentsContract.buildDocumentUriUsingTree(tree, c.getString(0))) }
        }.orEmpty()
    }.getOrDefault(emptyList())

    /** Deletes one backup from the folder, then lists the folder again. */
    fun deleteBackup(uri: Uri) = viewModelScope.launch(Dispatchers.IO) {
        val gone = runCatching { DocumentsContract.deleteDocument(getApplication<Application>().contentResolver, uri) }.getOrDefault(false)
        toast(if (gone) "BACKUP DELETED" else "COULD NOT DELETE // PICK THE BACKUP FOLDER AGAIN")
        listBackups()
    }

    /** SIGNALS QUICK NOTE's composer, over everything; notes are kept pinned at the top of SIGNALS. */
    val noteOpen = MutableStateFlow(false)
    fun openNote() { noteOpen.value = true }
    fun saveNote(text: String) { text.trim().takeIf { it.isNotEmpty() }?.let { t -> update { it.copy(quickNotes = (listOf(t) + it.quickNotes).take(20)) } }; noteOpen.value = false }
    /** FOCUS MODE's sheet: pick the apps to keep, then how long. */
    val focusOpen = MutableStateFlow(false)
    fun startFocus(keys: List<String>, minutes: Int) {
        update { it.copy(focusApps = keys, focusUntil = System.currentTimeMillis() + minutes * 60_000L) }; focusOpen.value = false
    }
    fun endFocus() = update { it.endedFocus() }

    fun clearNote(i: Int) = update { it.copy(quickNotes = it.quickNotes.filterIndexed { n, _ -> n != i }) }

    /**
     * AUTO BACKUP: checked a minute after start and then every hour; when one is due and the battery isn't low it saves
     * Sentinel-NN-…-auto.zip and deletes the automatic ones past the newest five. Yours are never touched.
     */
    private fun autoBackups() = viewModelScope.launch(Dispatchers.IO) {
        val prefs = getApplication<Application>().getSharedPreferences("backup", 0)
        delay(60_000)
        while (true) {
            val s = store.settings.first(); val b = Battery.state.value
            val lowBattery = b != null && !b.charging && b.level < 20
            if (s.backupFolder.isNotEmpty() && !lowBattery && autoBackupDue(s.autoBackup, prefs.getLong("lastAuto", 0), System.currentTimeMillis())) {
                if (saveBackup(s, auto = true) != null) {
                    prefs.edit().putLong("lastAuto", System.currentTimeMillis()).apply()
                    val files = folderFiles(s.backupFolder)
                    autoBackupsToDelete(files.map { it.first }).forEach { gone -> files.firstOrNull { it.first == gone }?.let { runCatching { DocumentsContract.deleteDocument(getApplication<Application>().contentResolver, it.second) } } }
                    listBackups(s.backupFolder)
                }
            }
            delay(3_600_000)
        }
    }

    /** Writes Sentinel-NN-dd-MM-yyyy.zip into the backup folder: every setting, plus the wallpaper and font files. */
    fun exportBackup() = viewModelScope.launch(Dispatchers.IO) {
        val s = store.settings.first(); val saved = saveBackup(s, auto = false)
        toast(saved?.let { "SAVED // $it" } ?: "COULD NOT SAVE // PICK THE BACKUP FOLDER AGAIN")
        listBackups(s.backupFolder)
    }

    /** The backup file's name once written, or null when the folder can't be written. */
    private fun saveBackup(s: Settings, auto: Boolean): String? {
        val app = getApplication<Application>()
        return runCatching {
            val tree = Uri.parse(s.backupFolder)
            val dir = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
            val number = nextBackupNumber(folderFiles(s.backupFolder).map { it.first })
            val name = if (auto) autoBackupName(number, LocalDate.now()) else backupName(number, LocalDate.now())
            val doc = DocumentsContract.createDocument(app.contentResolver, dir, "application/zip", name) ?: error("no document")
            (app.contentResolver.openOutputStream(doc) ?: error("no stream")).use { out ->
                writeBackup(out, encodeSettings(s), media.wallpaper?.let { (media.wallpaperName ?: it.name) to it }, media.font?.let { (media.fontName ?: it.name) to it })
            }
            name
        }.getOrNull()
    }

    /** Restores settings, wallpaper and font from a backup zip; this phone keeps its own backup folder. */
    fun restoreBackup(uri: Uri) = viewModelScope.launch(Dispatchers.IO) {
        val backup = runCatching { getApplication<Application>().contentResolver.openInputStream(uri)?.use(::readBackup) }.getOrNull()
            ?: return@launch toast("NOT A SENTINEL BACKUP")
        backup.wallpaper?.let { (name, bytes) -> media.saveWallpaper(bytes.inputStream(), name) }
        backup.font?.let { (name, bytes) -> media.saveFont(bytes.inputStream(), name) }
        store.update { now -> decodeSettings(backup.settings).copy(backupFolder = now.backupFolder) }
        mediaVersion.update { it + 1 }
        toast("RESTORED // ${displayName(uri) ?: "BACKUP"}")
    }

    /** Home-screen player state: which clock tab shows, and the track whose player was dismissed. */
    var mediaTab by mutableStateOf(false)
    var dismissed by mutableStateOf<String?>(null)

    fun expandPlayer() = nav.update { it.copy(player = true) }
    fun pickIcon(key: String?) = nav.update { it.copy(iconFor = key, menuKey = null) }
    /** Closing the player stops the music too; Android does not let a launcher force-close another app. */
    fun dismissPlayer(track: Track) { SignalsListener.media(MediaAction.STOP); dismissed = track.id; mediaTab = false }

    /** Opens the app that is playing, at its own player screen when it offers one. */
    fun openPlayer() {
        val intent = SignalsListener.playerIntent()
        val sent = intent != null && runCatching { intent.send(getApplication(), 0, null, null, null, null, startOptions()) }.isSuccess
        if (!sent) ui.value.track?.let { t -> ui.value.apps.firstOrNull { it.pkg == t.pkg }?.let { repo.launch(it.key) } }
        nav.update { Nav() }
    }

    private fun startOptions() = if (Build.VERSION.SDK_INT >= 34) ActivityOptions.makeBasic()
        .setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED).toBundle() else null

    fun openInfo(key: String) = repo.openInfo(key)
    fun uninstall(key: String) = repo.uninstall(key)

    fun act(action: Action) = when (action) {
        Action.INDEX -> open(View.INDEX)
        Action.QUICK -> openQuick(QuickTab.CHRONO)
        Action.FULL -> open(View.SETTINGS)
        // an unread update opens SIGNALS even before notification access, so it can be read
        Action.SIGNALS -> nav.update { if (access.value.notifications || notice.unread.value) it.copy(signals = true) else it.copy(card = AccessCard.SIGNALS) }
        Action.LOCK -> if (LockService.lock()) Unit else showCard(AccessCard.LOCK)
        Action.SILENT -> update { it.copy(silent = !it.silent) }
        Action.SEARCH -> open(View.SEARCH)
        Action.NOTE -> openNote()
        Action.FOCUS -> focusOpen.value = true
        // side pages slide in on home itself
        Action.NONE, Action.WEATHER, Action.MONTH, Action.AGENDA, Action.SYSTEM, Action.CHECKUP -> Unit
    }
}

/** How often weather is fetched while home is in use. */
const val WX_EVERY = 15 * 60_000L
