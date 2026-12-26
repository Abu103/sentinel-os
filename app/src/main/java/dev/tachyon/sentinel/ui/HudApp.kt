package dev.tachyon.sentinel.ui

import dev.tachyon.sentinel.data.awayFrom
import dev.tachyon.sentinel.data.inBedtime
import dev.tachyon.sentinel.data.shownAt
import dev.tachyon.sentinel.data.saverActive
import dev.tachyon.sentinel.LastTouch
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.Column
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.draw.blur
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import dev.tachyon.sentinel.ui.theme.Ease
import dev.tachyon.sentinel.ui.theme.Feel
import dev.tachyon.sentinel.ui.index.IndexPull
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
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import dev.tachyon.sentinel.ui.theme.isTwoPane
import dev.tachyon.sentinel.ui.theme.windowWidthDp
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
    // what's on screen is the saved setup with SCHEDULED LOOKS, BEDTIME and the BATTERY SAVER LOOK laid over it; settings edit the saved one
    val battery0 by dev.tachyon.sentinel.system.Battery.state.collectAsState()
    val ctx0 = LocalContext.current
    val androidSaver by produceState(false) { while (true) { value = ctx0.getSystemService(android.os.PowerManager::class.java)?.isPowerSaveMode == true; delay(60_000) } }
    val saving = saverActive(state.settings.saverLook, battery0?.level, battery0?.charging == true, androidSaver)
    val shown = remember(state.settings, clockHour, saving) { state.settings.shownAt(clockHour, saving) }
    // FOCUS MODE: the locked apps' signals wait until it ends
    val focusOn = shown.focusUntil > System.currentTimeMillis()
    LaunchedEffect(shown.focusUntil) { val left = shown.focusUntil - System.currentTimeMillis(); if (left > 0) { delay(left); vm.endFocus() } }
    val ui = state.copy(settings = shown).let { if (it.settings.silentAt(clockHour)) it.copy(signals = emptyList()) else it.copy(signals = it.signals.heard(it.settings)) }
        .let { u -> if (!focusOn) u else u.copy(signals = u.signals.filter { sg -> u.apps.any { it.pkg == sg.pkg && it.key in shown.focusApps } }) }
    val s = ui.settings
    val rawIcon: (String) -> ImageBitmap? = { key: String -> vm.repo.icon(key, s.iconPack, s.customIcons[key]) }
    val iconOf: (String) -> ImageBitmap? = { key: String ->
        rawIcon(key)?.let { if (dev.tachyon.sentinel.data.focusLocked(s, key, System.currentTimeMillis())) dev.tachyon.sentinel.ui.home.greyed(it) else it }
    }
    val needsSeconds by androidx.compose.runtime.rememberUpdatedState(s.secs || s.headerStyle == HeaderStyle.FULL || s.face == dev.tachyon.sentinel.data.Face.BLOCK || s.homeStyle != dev.tachyon.sentinel.data.HomeStyle.SENTINEL)
    val now = remember { tickerFlow { needsSeconds } }.collectAsStateWithLifecycle(LocalDateTime.now())
    // only the views that show the time read these, so the rest of the screen does not redraw every second
    val clock = remember(s) { derivedStateOf { clockState(now.value, s) } }
    val hour by remember { derivedStateOf { now.value.hour } }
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
    val askBluetooth = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.refreshAccess() }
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
        bluetooth = { if (android.os.Build.VERSION.SDK_INT >= 31) askBluetooth.launch(Manifest.permission.BLUETOOTH_CONNECT) },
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
        BoxWithConstraints(Modifier.fillMaxSize().pointerInput(Unit) {
            // OPEN FROM THE ICON: every finger that comes down is noted, so an app can grow out of where it was tapped
            awaitPointerEventScope { while (true) awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.pressed && !it.previousPressed }?.let { LastTouch.x = it.position.x; LastTouch.y = it.position.y } }
        }) {
            val screenWidthDp = windowWidthDp(maxWidth)
            // one INDEX presentation: on compact screens the half-sheet drawer when INDEX AS SHEET is on; wide screens keep the full two-pane INDEX
            val indexSheetMode = s.indexAsSheet && !isTwoPane(screenWidthDp)
            LaunchedEffect(host) { LastTouch.view = java.lang.ref.WeakReference(host) }
            Backdrop(shown, wallpaper, version, Modifier.frostedBehindSheets(s.blurSheets, tally), playing = ui.track?.playing == true, art = ui.track?.art)
            SyncSystemWallpaper(shown, wallpaper)
            // INDEX OPENING: the INDEX is a sheet that follows the finger up from home; home sinks back behind it while it rises
            val indexOpen = ui.nav.view == View.INDEX
            val pulling by remember { derivedStateOf { IndexPull.p.value > 0f } }
            val covered by remember { derivedStateOf { IndexPull.p.value >= 1f } }
            LaunchedEffect(indexOpen) { IndexPull.settle(if (indexOpen) 1f else 0f, if (s.motion) tween(Feel.ms(if (indexOpen) 380 else 260), easing = Ease) else snap()) }
            if (ui.nav.view == View.HOME || (indexOpen || pulling) && !covered && ui.nav.view != View.SETTINGS && ui.nav.view != View.SEARCH) Box(Modifier.fillMaxSize().graphicsLayer {
                val p = IndexPull.p.value; scaleX = 1f - .06f * p; scaleY = 1f - .06f * p; alpha = 1f - .85f * p
            }) {
                HomeScreen(ui, clock, vm)
                if (state.settings.inBedtime(clockHour)) dev.tachyon.sentinel.ui.home.BedtimeVeil(s)
                Column(Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = if (state.settings.inBedtime(clockHour)) 56.dp else 8.dp), Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) {
                    if (focusOn) dev.tachyon.sentinel.ui.home.FocusBar(s.focusUntil, vm::endFocus)
                    val zoned = remember(clockHour) { java.time.ZonedDateTime.now() }
                    if (s.travel && awayFrom(s.homeZone, zoned)) dev.tachyon.sentinel.ui.home.TravelLine(s, zoned)
                }
            }
            // FILM GRAIN sits over the backdrop and home; the INDEX and settings paint over it
            if (shown.grain) GrainOverlay()
            val pullScope = rememberCoroutineScope()
            val closePull = remember {
                object : NestedScrollConnection {
                    var tall = 1f
                    // at the top of the list, a pull down drags the whole INDEX down with the finger
                    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                        if (available.y <= 0f || source != NestedScrollSource.UserInput) return Offset.Zero
                        IndexPull.follow(pullScope, IndexPull.p.value - available.y / tall); return available
                    }
                    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                        if (available.y >= 0f || IndexPull.p.value >= 1f) return Offset.Zero
                        IndexPull.follow(pullScope, IndexPull.p.value - available.y / tall); return available
                    }
                    override suspend fun onPreFling(available: Velocity): Velocity {
                        val p = IndexPull.p.value
                        if (p >= 1f) return Velocity.Zero
                        if (p < .72f || available.y > 1500f) vm.close() else IndexPull.settle(1f, tween(Feel.ms(220)))
                        return available
                    }
                }
            }
            if ((indexOpen || pulling) && !(indexSheetMode && pulling && !indexOpen)) {
                if (indexSheetMode) IndexScreen(ui.apps, s, ui.uses, rawIcon, vm::launch, vm::openMenu, vm::update, vm::close,
                    alerts = if (s.badges) dev.tachyon.sentinel.data.alerted(ui.apps, ui.signals) else emptyMap(), onSettings = { vm.open(View.SETTINGS) },
                    unlock = { ok -> dev.tachyon.sentinel.system.unlockPrivate(ctx, ok) }, lasts = ui.lasts)
                else Box(Modifier.fillMaxSize().onSizeChanged { closePull.tall = it.height.toFloat().coerceAtLeast(1f) }.nestedScroll(closePull).graphicsLayer {
                    val p = IndexPull.p.value
                    translationY = (1f - p) * size.height
                    // round while it rises, square once it's open
                    shape = RoundedCornerShape((28f * ((1f - p) * 6f).coerceAtMost(1f)).dp); clip = true
                }) {
                    IndexScreen(ui.apps, s, ui.uses, rawIcon, vm::launch, vm::openMenu, vm::update, vm::close,
                        alerts = if (s.badges) dev.tachyon.sentinel.data.alerted(ui.apps, ui.signals) else emptyMap(), onSettings = { vm.open(View.SETTINGS) },
                        unlock = { ok -> dev.tachyon.sentinel.system.unlockPrivate(ctx, ok) }, lasts = ui.lasts)
                }
            }
            // the index and settings fade and rise in, and fade out, instead of popping
            Appear(ui.nav.view.takeIf { it == View.CHECKUP }) { CheckupScreen(vm::close) }
            Appear(ui.nav.view.takeIf { it == View.SEARCH }) {
                // every unit's own actions, read once as SEARCH opens
                val cuts by produceState(emptyList<Pair<AppEntry, AppShortcut>>(), ui.apps) {
                    value = withContext(Dispatchers.IO) { ui.apps.filter { it.key !in s.privateApps }.flatMap { a -> vm.repo.shortcuts(a.key).map { a to it } } }
                }
                dev.tachyon.sentinel.ui.search.GlobalSearch(ui.apps, s, ui.uses, ui.signals, cuts, iconOf,
                    vm::launch, { key, id -> vm.startShortcut(key, id) }, { vm.openSettings(section = it) }, { vm.openSettings(find = it) }, vm::openSignal, vm::update, vm::close, ui.nav.find)
            }
            Appear(ui.nav.view.takeIf { it == View.SETTINGS }) {
                SystemConfig(
                    state.settings, ui.apps, vm::update, vm::close, startAt = ui.nav.section, startSearch = ui.nav.find, onCheckup = { vm.open(View.CHECKUP) }, onFocus = { vm.focusOpen.value = true },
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
            // WEEKLY REPORT: Sunday evening's card, pinned in SIGNALS until it's read
            val weeklySeen = remember { ctx.getSharedPreferences("weekly", android.content.Context.MODE_PRIVATE) }
            var weekly by remember { mutableStateOf<dev.tachyon.sentinel.system.WeekReport?>(null) }
            LaunchedEffect(s.weeklyReport, clockHour) {
                weekly = if (!s.weeklyReport) null else withContext(Dispatchers.IO) { dev.tachyon.sentinel.system.weekReport(ctx) }?.takeIf { it.week != weeklySeen.getString("week", null) }
            }
            var crash by remember { mutableStateOf(CrashLog.read(ctx)) }
            val installing by Updater.state.collectAsState()
            Appear(Unit.takeIf { ui.nav.signals }, enter = fadeIn(motion())) {
                // after a crash its log waits on top, ready to paste into an issue, until it's dismissed
                val update = crash?.let { log ->
                    UpdateCard(BuildConfig.VERSION_NAME, "THE LAST RUN CRASHED", listOf(crashHeadline(log), "OPEN ISSUE FILLS A GITHUB ISSUE WITH THE LOG · IT'S ALSO COPIED"),
                        { copyText(ctx, "Sentinel crash log", log); vm.openUrl(crashIssueUrl(log)) }, { CrashLog.clear(ctx); crash = null }, note = "SEND THE LOG", primary = "OPEN ISSUE", secondary = "DISMISS")
                } ?: if (unread) UpdateCard(vm.notice.version, updatedText(vm.notice.updatedAt, LocalDateTime.now()), WhatsNew, { vm.close(); NewsTour.open.value = true }, vm::markUpdateRead, primary = "SEE WHAT'S NEW")
                else weekly?.let { w ->
                    UpdateCard(w.week, "THIS WEEK · ${dev.tachyon.sentinel.system.hoursText(w.total)} ON SCREEN", w.top.map { (pkg, ms) -> "${ui.apps.firstOrNull { it.pkg == pkg }?.name?.uppercase() ?: pkg} · ${dev.tachyon.sentinel.system.hoursText(ms)}" },
                        { vm.close() }, { weeklySeen.edit().putString("week", w.week).apply(); weekly = null }, note = "SUNDAY · WAITS HERE UNTIL READ", primary = "CLOSE", secondary = "MARK READ", title = "WEEKLY REPORT")
                } ?: available?.let { r ->
                    UpdateCard(r.tag.removePrefix("v"), "NEW VERSION ON GITHUB", listOf("SEE WHAT'S NEW AND INSTALL IT HERE", "IT INSTALLS OVER THIS ONE AND KEEPS YOUR SETTINGS"),
                        { vm.close(); updateOpen = true }, { UpdateCheck.dismiss(ctx, r.tag); available = null }, note = "AVAILABLE", primary = "SEE UPDATE", secondary = "LATER")
                }
                SignalsPanel(ui.signals, ui.apps, s, { app: AppEntry?, pkg: String -> vm.repo.signalIcon(app?.key, pkg, s.iconPack, app?.let { s.customIcons[it.key] }) },
                    vm::openSignal, vm::clearSignals, vm::close, vm::dismissSignal, update, onPins = { f -> vm.update { it.copy(pins = f(it.pins)) } },
                    onCopyCode = { copyText(ctx, "Login code", it.code, sensitive = true) },
                    onCallBack = { if (!SignalsListener.callBack(it.key)) vm.openSignal(it) },
                    onReply = { sig, text -> SignalsListener.reply(sig.key, text) },
                    onMarkRead = { if (!SignalsListener.markRead(it.key)) vm.toast("THE APP DIDN'T TAKE IT") },
                    notes = s.quickNotes, onNote = vm::openNote, onClearNote = vm::clearNote)
            }
            // NOTIFICATION GLOW: a new signal sends a glow round the edge, in its app's color; never in SILENT RUN
            if (s.glow && !s.silent) {
                val newest = ui.signals.maxByOrNull { it.time }
                var lastSeen by remember { mutableStateOf(newest?.key) }
                val beat = newest?.key?.takeIf { it != lastSeen }
                LaunchedEffect(beat) { if (beat != null) { delay(1800); lastSeen = beat } }
                val glowColor = newest?.let { sg -> ui.apps.firstOrNull { it.pkg == sg.pkg }?.let { iconOf(it.key) }?.let { dev.tachyon.sentinel.ui.index.iconHue(it) } }
                    ?.takeIf { it != dev.tachyon.sentinel.data.IconHue.MONO }?.let { Color(it.swatch) } ?: accent
                dev.tachyon.sentinel.ui.home.EdgeGlow(beat, glowColor)
            }
            // FOCUS MODE's sheet, from its gesture or SYSTEM CONFIG
            val focusing by vm.focusOpen.collectAsState()
            if (focusing) dev.tachyon.sentinel.ui.home.FocusSheet(ui.apps, s, iconOf, vm::startFocus) { vm.focusOpen.value = false }
            // SIGNALS QUICK NOTE, from a gesture or SIGNALS' pencil, over everything
            val noting by vm.noteOpen.collectAsState()
            if (noting) dev.tachyon.sentinel.ui.sheets.NoteComposer(vm::saveNote) { vm.noteOpen.value = false }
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
                UnitMenu(app, s, vm::update, { vm.openInfo(app.key) }, { vm.uninstall(app.key) }, vm::close, { vm.pickIcon(app.key) }, cuts, icon = iconOf) { vm.startShortcut(app.key, it) }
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

