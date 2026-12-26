package dev.tachyon.sentinel.ui

import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.Lifecycle
import dev.tachyon.sentinel.ui.theme.LocalAccent
import androidx.compose.ui.graphics.toArgb
import dev.tachyon.sentinel.data.themeCode
import dev.tachyon.sentinel.system.ShareSetup
import androidx.compose.runtime.DisposableEffect
import android.view.WindowManager
import dev.tachyon.sentinel.ui.theme.NIGHT_BRIGHTNESS
import dev.tachyon.sentinel.ui.theme.isNight
import androidx.compose.runtime.collectAsState
import dev.tachyon.sentinel.ui.settings.BackupUi
import android.net.Uri
import android.Manifest
import android.app.Activity
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.AppShortcut
import dev.tachyon.sentinel.data.WhatsNew
import dev.tachyon.sentinel.data.needsWeather
import dev.tachyon.sentinel.data.scheduledLook
import dev.tachyon.sentinel.data.updatedText
import dev.tachyon.sentinel.ui.sheets.UpdateCard
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.unit.dp
import dev.tachyon.sentinel.data.Readout
import dev.tachyon.sentinel.data.HeaderStyle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.tachyon.sentinel.HudViewModel
import dev.tachyon.sentinel.LaunchTap
import dev.tachyon.sentinel.Nav
import dev.tachyon.sentinel.View
import dev.tachyon.sentinel.ui.faces.clockState
import dev.tachyon.sentinel.ui.faces.tickerFlow
import dev.tachyon.sentinel.data.label
import dev.tachyon.sentinel.ui.home.HomeScreen
import dev.tachyon.sentinel.ui.index.IndexScreen
import dev.tachyon.sentinel.system.AccessCard
import dev.tachyon.sentinel.system.Sounds
import dev.tachyon.sentinel.system.SilentRun
import dev.tachyon.sentinel.system.UpdateCheck
import dev.tachyon.sentinel.system.Updater
import dev.tachyon.sentinel.system.CrashLog
import dev.tachyon.sentinel.ui.sheets.SupportSheet
import dev.tachyon.sentinel.data.SUPPORT_EVERY
import dev.tachyon.sentinel.data.supportDue
import dev.tachyon.sentinel.system.SignalsListener
import dev.tachyon.sentinel.system.crashHeadline
import dev.tachyon.sentinel.data.crashIssueUrl
import dev.tachyon.sentinel.system.copyText
import dev.tachyon.sentinel.ui.sheets.UpdateSheet
import dev.tachyon.sentinel.data.Release
import dev.tachyon.sentinel.system.Cue
import dev.tachyon.sentinel.ui.launch.Boot
import androidx.compose.runtime.SideEffect
import dev.tachyon.sentinel.ui.launch.BootSequence
import dev.tachyon.sentinel.ui.launch.NewsTour
import dev.tachyon.sentinel.ui.launch.WelcomeTour
import dev.tachyon.sentinel.ui.launch.WhatsNewTour
import dev.tachyon.sentinel.BuildConfig
import dev.tachyon.sentinel.system.cueFor
import android.view.HapticFeedbackConstants
import dev.tachyon.sentinel.system.openAccessibility
import dev.tachyon.sentinel.system.openNotificationAccess
import dev.tachyon.sentinel.system.openOwnAppInfo
import dev.tachyon.sentinel.ui.settings.Grants
import dev.tachyon.sentinel.ui.sheets.AccessSheet
import dev.tachyon.sentinel.ui.sheets.QuickConfig
import dev.tachyon.sentinel.ui.sheets.SignalsPanel
import dev.tachyon.sentinel.ui.sheets.IconPicker
import dev.tachyon.sentinel.ui.sheets.LocalSheetBlur
import dev.tachyon.sentinel.ui.sheets.LocalSheetTally
import dev.tachyon.sentinel.ui.sheets.SheetTally
import dev.tachyon.sentinel.ui.sheets.frostedBehindSheets
import androidx.compose.runtime.CompositionLocalProvider
import dev.tachyon.sentinel.data.WxMode
import dev.tachyon.sentinel.ui.home.PlayerSheet
import dev.tachyon.sentinel.data.AppCategory
import dev.tachyon.sentinel.data.type
import dev.tachyon.sentinel.ui.sheets.UnitMenu
import dev.tachyon.sentinel.ui.settings.SystemConfig
import dev.tachyon.sentinel.ui.theme.HudTheme
import dev.tachyon.sentinel.ui.theme.LocalMotion
import dev.tachyon.sentinel.ui.theme.LocalTokens
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import dev.tachyon.sentinel.data.heard
import dev.tachyon.sentinel.data.silentAt
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.motion
import dev.tachyon.sentinel.ui.theme.Appear
import dev.tachyon.sentinel.ui.theme.artAccentOf
import androidx.compose.animation.fadeIn

@Composable
fun HudApp(vm: HudViewModel, isHome: () -> Boolean, onSetHome: () -> Unit) {
    val state by vm.ui.collectAsStateWithLifecycle()
    // silent run (or quiet hours) keeps every signal off the screen; quiet apps never show
    val clockHour by produceState(java.time.LocalTime.now().hour) { while (true) { delay(60_000 - System.currentTimeMillis() % 60_000); value = java.time.LocalTime.now().hour } }
    val ui = state.let { if (it.settings.silentAt(clockHour)) it.copy(signals = emptyList()) else it.copy(signals = it.signals.heard(it.settings)) }
    val s = ui.settings
    val needsSeconds by androidx.compose.runtime.rememberUpdatedState(s.secs || s.headerStyle == HeaderStyle.FULL || s.face == dev.tachyon.sentinel.data.Face.BLOCK || s.homeStyle != dev.tachyon.sentinel.data.HomeStyle.SENTINEL)
    val now = remember { tickerFlow { needsSeconds } }.collectAsStateWithLifecycle(LocalDateTime.now())
    // only the views that show the time read these, so the rest of the screen does not redraw every second
    val clock = remember(s) { derivedStateOf { clockState(now.value, s) } }
    val hour by remember { derivedStateOf { now.value.hour } }
    // SCHEDULED LOOKS: the palette and wallpaper follow the day and night clock
    val shown = remember(s, hour) { scheduledLook(s, hour) }
    // ALBUM ART ACCENT: the cover picks the accent while a song plays; read once per art and kept
    val artAccent = remember(ui.track?.art, ui.track?.playing, s.accentFromArt) { if (s.accentFromArt && ui.track?.playing == true) artAccentOf(ui.track?.art) else null }

    val view = LocalView.current
    // a sheet opening over the INDEX search closes the keyboard; the window-level call works even after focus moved
    val sheetOpen = ui.nav.iconFor != null || ui.nav.menuKey != null || ui.nav.quick != null || ui.nav.card != null || ui.nav.player
    LaunchedEffect(sheetOpen) {
        val window = (view.context as? Activity)?.window
        if (sheetOpen && window != null) WindowCompat.getInsetsController(window, view).hide(WindowInsetsCompat.Type.ime())
    }

    // re-applied when the view changes: a pull from the top edge makes Android reveal the bars, and they should not stay
    LaunchedEffect(s.hideStatusBar, s.hideNavBar, ui.nav) {
        val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
        val bars = WindowCompat.getInsetsController(window, view)
        fun apply() = bars.run {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (s.hideStatusBar) hide(WindowInsetsCompat.Type.statusBars()) else show(WindowInsetsCompat.Type.statusBars())
            if (s.hideNavBar) hide(WindowInsetsCompat.Type.navigationBars()) else show(WindowInsetsCompat.Type.navigationBars())
        }
        apply(); delay(350); apply()
    }

    val version by vm.mediaVersion.collectAsStateWithLifecycle()
    val customFont = remember(version) { vm.media.font }
    val wallpaper = remember(version) { vm.media.wallpaper }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { it?.let(vm::saveWallpaper) }
    val pickFont = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(vm::saveFont) }

    // the NEXT readout needs calendar access; ask once when it is on screen
    val askCalendar = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.refreshAccess() }
    val ctx = LocalContext.current
    // silent run: Do Not Disturb follows it, with a sound for on and off (not when the app just starts)
    var wasSilent by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(s.silent) {
        if (wasSilent != null && wasSilent != s.silent && s.sound) Sounds.play(if (s.silent) Cue.ON else Cue.OFF)
        wasSilent = s.silent
        if (!SilentRun.apply(ctx, s.silent) && s.silent && SilentRun.askOnce(ctx)) vm.toast("ALLOW DO NOT DISTURB FOR SILENT RUN")
    }
    // a newer version on GitHub: the update sheet pops up the first time it's found each time the app starts, and it stays pinned in SIGNALS
    // a launcher runs for days, so it looks again each time home comes back and every half hour while it stays up;
    // the answer is kept 15 minutes, so coming home often doesn't reach the network each time
    var available by remember { mutableStateOf<Release?>(null) }
    var told by remember { mutableStateOf<String?>(null) }
    var updateOpen by remember { mutableStateOf(false) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(s.updates) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                available = UpdateCheck.check(ctx, s.updates, BuildConfig.VERSION_NAME)
                available?.takeIf { it.tag != told }?.let { told = it.tag; updateOpen = true }
                delay(30 * 60_000L)
            }
        }
    }
    // SUPPORT SENTINEL: the first start schedules it three weeks out; when due it waits for a quiet home, and showing it schedules the next
    var supportOpen by remember { mutableStateOf(false) }
    val quietHome = ui.nav.view == View.HOME && !sheetOpen && !ui.nav.signals && !updateOpen && s.toured
    LaunchedEffect(quietHome, s.supportAt, s.supportNever) {
        val now = System.currentTimeMillis()
        if (s.supportAt == 0L) vm.update { it.copy(supportAt = now + SUPPORT_EVERY) }
        else if (quietHome && supportDue(s, now)) { delay(1500); supportOpen = true; vm.update { it.copy(supportAt = now + SUPPORT_EVERY) } }
    }
    val wantsCalendar = Readout.NEXT in s.slots || s.nextLine || s.dayLine
    LaunchedEffect(wantsCalendar) {
        if (wantsCalendar && !ui.access.calendar) askCalendar.launch(Manifest.permission.READ_CALENDAR)
    }
    // weather by location asks for rough location once it is turned on without a city
    val askLocation = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.refreshAccess() }
    LaunchedEffect(s.needsWeather, s.wxCity.isBlank()) {
        if (s.needsWeather && s.wxCity.isBlank() && !ui.access.location) askLocation.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
    }
    // backups: a folder picked once, and any zip to restore from
    val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { it?.let(vm::setBackupFolder) }
    val pickBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(vm::restoreBackup) }
    val backups by vm.backups.collectAsState()
    LaunchedEffect(ui.nav.view == View.SETTINGS) { if (ui.nav.view == View.SETTINGS && s.backupFolder.isNotEmpty()) vm.listBackups() }
    val askMic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.refreshAccess() }
    val askAlerts = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.refreshAccess() }
    val askSteps = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { if (it) dev.tachyon.sentinel.system.Steps.start(ctx); vm.refreshAccess() }
    val askPhone = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.refreshAccess() }
    val askContacts = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.refreshAccess() }
    val grants = Grants(
        isHome = isHome(), home = onSetHome,
        notifications = { openNotificationAccess(ctx) }, lock = { openAccessibility(ctx) },
        calendar = { askCalendar.launch(Manifest.permission.READ_CALENDAR) },
        phone = { askPhone.launch(Manifest.permission.READ_PHONE_STATE) },
        location = { askLocation.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
        microphone = { askMic.launch(Manifest.permission.RECORD_AUDIO) },
        usage = { dev.tachyon.sentinel.system.openUsageAccess(ctx) },
        alerts = { if (android.os.Build.VERSION.SDK_INT >= 33) askAlerts.launch(Manifest.permission.POST_NOTIFICATIONS) },
        steps = { askSteps.launch(Manifest.permission.ACTIVITY_RECOGNITION) },
        contacts = { askContacts.launch(Manifest.permission.READ_CONTACTS) },
    )

    BackHandler(ui.nav != Nav()) { vm.close() }
    // night mode also turns the screen down while Sentinel is showing; leaving Sentinel gives Android its brightness back
    val night = isNight(s, hour)
    DisposableEffect(night) {
        val w = (ctx as? android.app.Activity)?.window
        w?.attributes = w?.attributes?.apply { screenBrightness = if (night) NIGHT_BRIGHTNESS else WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE }
        onDispose { w?.attributes = w?.attributes?.apply { screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE } }
    }
    HudTheme(shown, hour, customFont, artAccent) {
        // each move between screens has its own sound, and a light tick into and out of the INDEX
        val host = LocalView.current
        // OPEN FROM THE ICON: the last tap's spot, in plain fields so tapping never recomposes the HUD
        val tap = remember { TapSpot() }
        SideEffect { vm.launchTap = { LaunchTap(host, tap.x, tap.y) } }
        // BLURRED SHEETS: sheets count themselves in the tally, and the backdrop frosts while one is open
        val tally = remember { SheetTally() }
        val frosted = s.blurSheets && LocalMotion.current
        // SHARE MY SETUP: back to a clean home, let it settle, then picture it
        val share by ShareSetup.wanted.collectAsState()
        val look = LocalTokens.current; val accent = LocalAccent.current
        LaunchedEffect(share) {
            if (!share) return@LaunchedEffect
            vm.open(View.HOME); delay(900)
            runCatching { ShareSetup.share(host, themeCode(s), BuildConfig.VERSION_NAME, look.ink.toArgb(), look.bg.toArgb(), accent.toArgb()) }
            ShareSetup.wanted.value = false
        }
        var seen by remember { mutableStateOf(ui.nav.view) }
        LaunchedEffect(ui.nav.view) {
            val now = ui.nav.view
            if (now == seen) return@LaunchedEffect
            if (s.sound && !s.silent) cueFor(seen, now)?.let(Sounds::play)
            if (s.haptics && !s.silent && View.INDEX in listOf(now, seen)) host.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
            seen = now
        }
        CompositionLocalProvider(LocalSheetTally provides tally, LocalSheetBlur provides frosted) {
        Box(Modifier.fillMaxSize().pointerInput(Unit) {
            awaitEachGesture {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val down = event.changes.firstOrNull { it.pressed && !it.previousPressed }
                    if (down != null) { tap.x = down.position.x.toInt(); tap.y = down.position.y.toInt() }
                    if (event.changes.none { it.pressed }) break
                }
            }
        }) {
            Backdrop(shown, wallpaper, version, Modifier.frostedBehindSheets(s.blurSheets, tally), playing = ui.track?.playing == true, art = ui.track?.art)
            SyncSystemWallpaper(shown, wallpaper)
            // HOME also stays behind the INDEX while it is a half-sheet drawer, dimmed by the sheet's scrim
            if (ui.nav.view == View.HOME || (ui.nav.view == View.INDEX && s.indexAsSheet)) {
                HomeScreen(ui, clock, vm)
                if (ui.nav.view == View.HOME) SignalGlow(ui.signals, s.glow)
            }
            // FILM GRAIN sits over the backdrop and home (after home so DECK's ground and the other opaque cards cannot cover it);
            // the INDEX and settings paint over it
            if (shown.grain) GrainOverlay()
            // the index and settings fade and rise in, and fade out, instead of popping
            Appear(ui.nav.view.takeIf { it == View.INDEX }) {
                IndexScreen(ui.apps, s, ui.uses, { key: String -> vm.repo.icon(key, s.iconPack, s.customIcons[key]) }, vm::launch, vm::openMenu, vm::update, vm::close,
                    alerts = if (s.badges) dev.tachyon.sentinel.data.alerted(ui.apps, ui.signals) else emptyMap(), onSettings = { vm.open(View.SETTINGS) },
                    unlock = { ok -> dev.tachyon.sentinel.system.unlockPrivate(ctx, ok) }, lasts = ui.lasts)
            }
            Appear(ui.nav.view.takeIf { it == View.SEARCH }) {
                // every unit's own actions, read once as SEARCH opens
                val cuts by produceState(emptyList<Pair<AppEntry, AppShortcut>>(), ui.apps) {
                    value = withContext(Dispatchers.IO) { ui.apps.filter { it.key !in s.privateApps }.flatMap { a -> vm.repo.shortcuts(a.key).map { a to it } } }
                }
                dev.tachyon.sentinel.ui.search.GlobalSearch(ui.apps, s, ui.uses, ui.signals, cuts, { key: String -> vm.repo.icon(key, s.iconPack, s.customIcons[key]) },
                    vm::launch, { key, id -> vm.startShortcut(key, id) }, { vm.openSettings(section = it) }, { vm.openSettings(find = it) }, vm::openSignal, vm::update, vm::close, ui.nav.find)
            }
            Appear(ui.nav.view.takeIf { it == View.SETTINGS }) {
                SystemConfig(
                    s, ui.apps, vm::update, vm::close, startAt = ui.nav.section, startSearch = ui.nav.find,
                    onPickFont = { pickFont.launch(arrayOf("font/ttf", "font/otf", "font/woff", "font/woff2", "application/x-font-ttf", "application/octet-stream")) },
                    onPickWallpaper = { pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, onDeleteWallpaper = vm::deleteWallpaper,
                    customFont = customFont, wallpaperName = remember(version) { vm.media.wallpaperName }, wallpaperFile = wallpaper, access = ui.access, grants = grants,
                    backup = BackupUi(
                        s.backupFolder.takeIf { it.isNotEmpty() }?.let { Uri.parse(it).lastPathSegment?.substringAfterLast(':')?.ifEmpty { "STORAGE" }?.uppercase() },
                        backups, { pickFolder.launch(null) }, vm::exportBackup, vm::restoreBackup,
                        { pickBackup.launch(arrayOf("application/zip", "application/octet-stream")) }, vm::deleteBackup,
                    ),
                )
            }
            val unread by vm.notice.unread.collectAsState()
            var crash by remember { mutableStateOf(CrashLog.read(ctx)) }
            val installing by Updater.state.collectAsState()
            Appear(Unit.takeIf { ui.nav.signals }, enter = fadeIn(motion())) {
                // after a crash its log waits on top, ready to paste into an issue, until it's dismissed
                val update = crash?.let { log ->
                    UpdateCard(BuildConfig.VERSION_NAME, "THE LAST RUN CRASHED", listOf(crashHeadline(log), "OPEN ISSUE FILLS A GITHUB ISSUE WITH THE LOG · IT'S ALSO COPIED"),
                        { copyText(ctx, "Sentinel crash log", log); vm.openUrl(crashIssueUrl(log)) }, { CrashLog.clear(ctx); crash = null }, note = "SEND THE LOG", primary = "OPEN ISSUE", secondary = "DISMISS")
                } ?: if (unread) UpdateCard(vm.notice.version, updatedText(vm.notice.updatedAt, LocalDateTime.now()), WhatsNew, { vm.close(); NewsTour.open.value = true }, vm::markUpdateRead, primary = "SEE WHAT'S NEW")
                else available?.let { r ->
                    UpdateCard(r.tag.removePrefix("v"), "NEW VERSION ON GITHUB", listOf("SEE WHAT'S NEW AND INSTALL IT HERE", "IT INSTALLS OVER THIS ONE AND KEEPS YOUR SETTINGS"),
                        { vm.close(); updateOpen = true }, { UpdateCheck.dismiss(ctx, r.tag); available = null }, note = "AVAILABLE", primary = "SEE UPDATE", secondary = "LATER")
                }
                SignalsPanel(ui.signals, ui.apps, s, { app: AppEntry?, pkg: String -> vm.repo.signalIcon(app?.key, pkg, s.iconPack, app?.let { s.customIcons[it.key] }) },
                    vm::openSignal, vm::clearSignals, vm::close, vm::dismissSignal, update, onPins = { f -> vm.update { it.copy(pins = f(it.pins)) } },
                    onCopyCode = { copyText(ctx, "Login code", it.code, sensitive = true) },
                    onCallBack = { if (!SignalsListener.callBack(it.key)) vm.openSignal(it) },
                    onReply = { sig, text -> SignalsListener.reply(sig.key, text) },
                    onMarkRead = { if (!SignalsListener.markRead(it.key)) vm.toast("THE APP DIDN'T TAKE IT") })
            }
            // sheets slide up on their own; leaving, they fade instead of vanishing
            val sheetIn = fadeIn(motion(120))
            Appear(ui.track.takeIf { ui.nav.player }, sheetIn) { track ->
                PlayerSheet(track, dev.tachyon.sentinel.data.isVideo(track.pkg, track.art?.width ?: 0, track.art?.height ?: 0), vm::media, vm::openPlayer, vm::close, s)
            }
            Appear(Unit.takeIf { supportOpen }, sheetIn) {
                SupportSheet({ supportOpen = false }, { supportOpen = false; vm.update { it.copy(supportNever = true) } })
            }
            Appear(available?.takeIf { updateOpen }, sheetIn) { r ->
                // with an APK on the release it downloads and installs right here; without one it opens the page
                UpdateSheet(r, BuildConfig.VERSION_NAME, installing, {
                    if (r.apk.isBlank()) vm.openUrl(r.url) else if (!Updater.start(ctx, r)) vm.toast("ALLOW SENTINEL TO INSTALL APPS, THEN TAP AGAIN")
                }, { vm.openUrl(r.url) }, { UpdateCheck.dismiss(ctx, r.tag); available = null; updateOpen = false }) { updateOpen = false }
            }
            Appear(ui.nav.card, sheetIn) { card ->
                AccessSheet(card, { if (card == AccessCard.SIGNALS) openNotificationAccess(ctx) else openAccessibility(ctx); vm.showCard(null) }, { openOwnAppInfo(ctx) }, vm::close)
            }
            Appear(ui.nav.quick, sheetIn) { tab -> QuickConfig(tab, s, ui.apps, vm::openQuick, vm::update, { vm.open(View.SETTINGS) }, vm::close) }
            Appear(ui.nav.menuKey?.let { key -> ui.apps.firstOrNull { it.key == key } }, sheetIn) { app ->
                val cuts by produceState(emptyList<AppShortcut>(), app.key) { value = withContext(Dispatchers.IO) { vm.repo.shortcuts(app.key) } }
                UnitMenu(app, s, vm::update, { vm.openInfo(app.key) }, { vm.uninstall(app.key) }, vm::close, { vm.pickIcon(app.key) }, cuts, icon = { key: String -> vm.repo.icon(key, s.iconPack, s.customIcons[key]) }) { vm.startShortcut(app.key, it) }
            }
            Appear(ui.nav.iconFor?.let { key -> ui.apps.firstOrNull { it.key == key } }, sheetIn) { app -> IconPicker(app, s, vm.repo, vm::update) { vm.pickIcon(null) } }
            // STANDBY: charging and lying on its side, on plain home, it takes over as a bedside clock
            val battery by dev.tachyon.sentinel.system.Battery.state.collectAsState()
            val sideways = androidx.compose.ui.platform.LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
            if (ui.nav == Nav() && dev.tachyon.sentinel.ui.home.standbyOn(s, battery?.charging == true, sideways)) {
                val next by produceState<dev.tachyon.sentinel.data.NextEvent?>(null, hour) { value = withContext(Dispatchers.IO) { dev.tachyon.sentinel.system.nextEventInfo(ctx) } }
                val b = battery
                dev.tachyon.sentinel.ui.home.Standby(s, dev.tachyon.sentinel.ui.home.StandbyInfo(
                    next = next?.let { e -> e.title.uppercase() to dev.tachyon.sentinel.data.nextEventText(e, System.currentTimeMillis()) { dev.tachyon.sentinel.system.clockOf(it) } },
                    weather = ui.atmos?.weather?.let { w -> "${w.temp}° ${w.cond}" to "HIGH ${w.hi} · LOW ${w.lo}" },
                    charge = b?.level, chargeLine = b?.let { if (it.level >= 100) "FULL" else it.minutes?.let { m -> "FULL IN ${if (m >= 60) "${m / 60} H ${m % 60} MIN" else "$m MIN"}" } ?: "CHARGING" },
                ))
            }
            ui.nav.toast?.let { text -> LaunchedEffect(text) { delay(2200); vm.toast(null) } }
            Box(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 120.dp)) {
                Appear(ui.nav.toast) { text ->
                    // the 1.3 look: a soft pill with the accent's lit icon; the classic look keeps its brackets
                    if (s.soft) Row(Modifier.padding(horizontal = Gap.Page).softPanel(20.dp).padding(start = 10.dp, end = 18.dp, top = 10.dp, bottom = 10.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                        LitIcon(Lucide.INFO, 28.dp)
                        HudText(text, size = 10.sp, spacing = 0.14.em, maxLines = 2)
                    }
                    else Box(Modifier.background(LocalTokens.current.panel).brackets(LocalTokens.current.fg).padding(Gap.L, Gap.M)) { HudText(text) }
                }
            }
            // the start-up sequence, once per fresh start, over everything; a fresh install then gets the welcome tour on home
            var booting by remember { mutableStateOf(Boot.pending && s.boot) }
            // REPLAY THE START-UP in IDENTITY plays it again over home, whatever BOOT SEQUENCE is set to
            val replay by Boot.replays
            // each tap plays once, so turning the phone afterwards doesn't play it again
            LaunchedEffect(replay) { if (replay > Boot.played) { Boot.played = replay; booting = true } }
            if (!booting && !s.toured && ui.nav == Nav()) WelcomeTour(s, ui.access, grants, vm::update) { vm.update { it.copy(toured = true) } }
            // SEE WHAT'S NEW, or its replay in IDENTITY: each 1.3 feature played on its own, over everything; watched to the end, the notice is read
            var news by NewsTour.open
            if (news && !booting) WhatsNewTour(s, vm::openChangelog) { watched -> news = false; if (watched && unread) vm.markUpdateRead() }
            if (booting) {
                BootSequence(s.unitId, remember { ui.signals.size }, sound = s.sound && !s.silent) { booting = false; Boot.pending = false }
            } else SideEffect { Boot.pending = false }
        }
        }
    }
}

/** Where the last tap landed in the root view, for OPEN FROM THE ICON; plain fields so a tap never recomposes the HUD. */
private class TapSpot { var x: Int? = null; var y: Int? = null }
