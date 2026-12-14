package dev.tachyon.sentinel.ui.settings

import dev.tachyon.sentinel.system.ShareSetup
import dev.tachyon.sentinel.ui.home.Viz
import dev.tachyon.sentinel.data.VizColor
import dev.tachyon.sentinel.data.Night
import dev.tachyon.sentinel.data.MyPalette
import dev.tachyon.sentinel.data.key
import androidx.compose.foundation.layout.fillMaxHeight
import dev.tachyon.sentinel.data.UpdateChannel
import dev.tachyon.sentinel.data.VizGain
import dev.tachyon.sentinel.data.VizSource
import dev.tachyon.sentinel.data.VizStyle
import android.net.Uri
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import dev.tachyon.sentinel.data.themeCode
import dev.tachyon.sentinel.data.applyThemeCode
import dev.tachyon.sentinel.ui.theme.dynamicAccent
import dev.tachyon.sentinel.ui.theme.dynamicTokens
import dev.tachyon.sentinel.ui.theme.MATERIAL_YOU
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Action
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.AutoBy
import dev.tachyon.sentinel.data.Backdrop
import dev.tachyon.sentinel.data.DockLabel
import dev.tachyon.sentinel.data.FontId
import dev.tachyon.sentinel.data.MAX_DOCK
import dev.tachyon.sentinel.data.Readout
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.Sort
import dev.tachyon.sentinel.data.Theme
import dev.tachyon.sentinel.data.Wallpaper
import dev.tachyon.sentinel.data.label
import dev.tachyon.sentinel.data.toggleFav
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.brackets
import dev.tachyon.sentinel.ui.sheets.ChronoGroups
import dev.tachyon.sentinel.ui.sheets.DockEditor
import dev.tachyon.sentinel.ui.sheets.Update
import dev.tachyon.sentinel.ui.theme.Palette
import dev.tachyon.sentinel.ui.theme.Palettes
import dev.tachyon.sentinel.ui.theme.paletteOf
import dev.tachyon.sentinel.ui.theme.pick
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTextFont
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.contrast
import dev.tachyon.sentinel.ui.theme.fontFamily
import dev.tachyon.sentinel.ui.theme.parseHex
import kotlinx.coroutines.delay
import dev.tachyon.sentinel.system.Access
import dev.tachyon.sentinel.data.MediaMode
import dev.tachyon.sentinel.data.BarStyle
import dev.tachyon.sentinel.data.AlphaMode
import dev.tachyon.sentinel.data.WxMode
import dev.tachyon.sentinel.data.WxUnit
import dev.tachyon.sentinel.data.WxSource
import java.io.File
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import dev.tachyon.sentinel.ui.Lucide
import dev.tachyon.sentinel.ui.theme.Gap

val displayFonts = listOf(FontId.MICHROMA to "MICHROMA", FontId.ORBITRON to "ORBITRON", FontId.CHAKRA to "CHAKRA", FontId.RAJDHANI to "RAJDHANI", FontId.AUDIOWIDE to "AUDIOWIDE", FontId.OXANIUM to "OXANIUM", FontId.GSANS to "GOOGLE SANS", FontId.ARCHIVO to "ARCHIVO BLACK", FontId.PLEX to "PLEX MONO", FontId.INTER to "INTER", FontId.JET to "JB MONO", FontId.SYSTEM to "SYSTEM")
val textFonts = listOf(FontId.SHARE to "SHARE MONO", FontId.JET to "JB MONO", FontId.SPACE to "SPACE MONO", FontId.PLEX to "PLEX MONO", FontId.VT323 to "VT323", FontId.GSANS to "GOOGLE SANS", FontId.INTER to "INTER", FontId.SYSTEM to "SYSTEM")
private val actions = mapOf(Action.INDEX to "INDEX", Action.SIGNALS to "SIGNALS", Action.LOCK to "LOCK", Action.QUICK to "QUICK CFG", Action.FULL to "FULL CFG", Action.SILENT to "SILENT RUN", Action.NONE to "NONE")

/** The full SYSTEM CONFIG page: sections 01–18 in four groups, each opening on its own page. */
@Composable
fun SystemConfig(
    s: Settings, apps: List<AppEntry>, onUpdate: Update, onClose: () -> Unit,
    onPickFont: () -> Unit = {}, onPickWallpaper: () -> Unit = {}, customFont: File? = null, wallpaperName: String? = null, wallpaperFile: File? = null, access: Access = Access(), grants: Grants = Grants(), backup: BackupUi = BackupUi(),
) {
    val t = LocalTokens.current
    var walls by rememberSaveable { mutableStateOf(false) }
    if (walls) return WallpaperPicker(s, onUpdate, onPickWallpaper, wallpaperFile, wallpaperName) { walls = false }
    var fonts by rememberSaveable { mutableStateOf(false) }
    if (fonts) return FontPicker(s, onUpdate, onPickFont, customFont) { fonts = false }
    // the palette editor: a palette of yours to change, or a new one
    var editing by remember { mutableStateOf<Pair<MyPalette, Boolean>?>(null) }
    editing?.let { (p, new) -> return PaletteEditor(p, new, onUpdate) { editing = null } }
    // the open section, or null for the list; back closes the section first
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    BackHandler(open != null) { open = null }
    var search by rememberSaveable { mutableStateOf("") }
    val list = rememberLazyListState(); val page = remember(open) { LazyListState() }
    Column(Modifier.fillMaxSize().background(t.bg).safeDrawingPadding()) {
        if (open == null) Row(Modifier.fillMaxWidth().padding(Gap.Page, Gap.L), Arrangement.spacedBy(Gap.L), Alignment.CenterVertically) {
            HudButton(onClose, Modifier.size(44.dp).brackets(t.fg), label = "Back to home") { LineIcon(Icons.LEFT) }
            Column(verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
                HudText("SYSTEM CONFIG", size = 18.sp, display = true, spacing = 0.08.em)
                Caption("BUILD ${dev.tachyon.sentinel.BuildConfig.VERSION_NAME} // CHANGES APPLY LIVE")
            }
        }
        val keyboard = LocalSoftwareKeyboardController.current
        val well = RoundedCornerShape(6.dp)
        if (open == null) BasicTextField(
            search, { search = it }, Modifier.fillMaxWidth().padding(horizontal = Gap.Page).height(44.dp).clip(well).background(t.panel).border(1.dp, t.line(.14f), well).testTag("settingsSearch"), singleLine = true,
            textStyle = TextStyle(color = t.fg, fontSize = 14.sp, letterSpacing = 0.15.em, fontFamily = LocalTextFont.current), cursorBrush = SolidColor(t.fg),
            keyboardOptions = KeyboardOptions(KeyboardCapitalization.Characters, imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
            decorationBox = { field ->
                Row(Modifier.fillMaxSize().padding(start = Gap.M), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                    LineIcon(Lucide.SEARCH, size = 15.dp, color = t.dim, stroke = 2f, round = true)
                    Box(Modifier.weight(1f), Alignment.CenterStart) {
                        if (search.isEmpty()) HudText("SEARCH SETTINGS", size = 12.sp, color = t.dim, spacing = 0.2.em)
                        field()
                    }
                    if (search.isNotEmpty()) HudButton({ search = "" }, Modifier.size(44.dp), label = "Clear search") { LineIcon(Icons.CLOSE, size = 14.dp, color = t.dim) }
                }
            },
        )
        CompositionLocalProvider(LocalSettingsSearch provides search, LocalSettingsNav provides SettingsNav(open) { open = it }) {
        LazyColumn(Modifier.weight(1f), if (open == null) list else page, PaddingValues(start = Gap.Page, end = Gap.Page, bottom = Gap.Xl)) {
            item { Display(s, onUpdate) }
            item { PaletteSection(s, onUpdate) { p, new -> editing = p to new } }
            item {
                Section("03", "CHRONO", "CLOCK FACE AND TIME FORMAT") { ChronoGroups(s, onUpdate) }
            }
            item {
                Section("04", "TYPEFACE", "THE TYPE OF THE CLOCK, TITLES, LABELS AND READOUTS · OR YOUR OWN FONT") {
                    // the typefaces get a page of their own, each shown in itself
                    HudButton({ fonts = true }, Modifier.fillMaxWidth().height(56.dp).border(1.dp, t.line(.35f)).testTag("openFonts"), label = "Choose typefaces") {
                        Row(Modifier.fillMaxWidth().padding(horizontal = Gap.L), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
                                Caption("IN USE"); HudText("${fontLabel(s.font)} · ${fontLabel(s.body)}", size = 12.sp, display = true, spacing = 0.08.em)
                            }
                            HudText("CHOOSE ›", size = 10.sp, spacing = 0.25.em)
                        }
                    }
                }
            }
            item {
                Section("05", "WALLPAPER", "BUILT-IN PATTERNS OR YOUR OWN IMAGE, PLUS THE GRID ON TOP") {
                    // the wallpapers get a page of their own, with a preview of each to swipe through
                    HudButton({ walls = true }, Modifier.fillMaxWidth().height(56.dp).border(1.dp, t.line(.35f)).testTag("openWalls"), label = "Choose a wallpaper") {
                        Row(Modifier.fillMaxWidth().padding(horizontal = Gap.L), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Gap.Xs)) { Caption("IN USE"); HudText(s.wallpaper.name, size = 14.sp, display = true, spacing = 0.1.em) }
                            HudText("CHOOSE ›", size = 10.sp, spacing = 0.25.em)
                        }
                    }
                }
            }
            item {
                Section("06", "ATMOS", "WEATHER ON THE HOME SCREEN · OPEN-METEO") {
                    Pair2({ OptionGroup("WEATHER", choices(s.weather, WxMode.OFF to "OFF", WxMode.LINE to "LINE", WxMode.PANEL to "PANEL") { v -> onUpdate { it.copy(weather = v) } }, 3, it) },
                        { OptionGroup("UNIT", choices(s.wxUnit, WxUnit.C to "°C · KM/H", WxUnit.F to "°F · MPH") { v -> onUpdate { it.copy(wxUnit = v) } }, 2, it) })
                    OptionGroup("SOURCE", choices(s.wxSource, *WxSource.entries.map { it to it.title }.toTypedArray()) { v -> onUpdate { it.copy(wxSource = v) } }, 2)
                    HudText("NO FREE SERVICE PUBLISHES ITS ACCURACY · THE PANEL SHOWS AGREEMENT: HOW MANY OF 4 MAJOR MODELS SEE THE SAME SKY", size = 10.sp, color = LocalTokens.current.dim, spacing = 0.08.em, maxLines = 3)
                    Field("CITY · EMPTY FOLLOWS YOUR LOCATION", s.wxCity, "cityField") { v -> onUpdate { it.copy(wxCity = v.take(40)) } }
                    ToggleRow("RAIN SOON · A NOTIFICATION BEFORE IT RAINS", s.rainAlert) { v ->
                        if (v && !access.alerts) grants.alerts()
                        onUpdate { it.copy(rainAlert = v) }
                    }
                }
            }
            item {
                Section("07", "HOME", "WHAT THE HOME SCREEN SHOWS · SETTINGS SIT AT THE END OF THE INDEX") {
                    OptionGroup("MEDIA PLAYER · WHILE MUSIC PLAYS", choices(s.media, MediaMode.OFF to "OFF", MediaMode.BAR to "DOCK BAR", MediaMode.TAB to "CLOCK TAB") { v -> onUpdate { it.copy(media = v) } }, 3)
                    if (s.media == MediaMode.BAR) OptionGroup("BAR STYLE", choices(s.barStyle, BarStyle.CLASSIC to "CLASSIC", BarStyle.COVER to "COVER", BarStyle.SLIM to "SLIM") { v -> onUpdate { it.copy(barStyle = v) } }, 3)
                    if (s.media != MediaMode.OFF) ToggleRow("TAP TO EXPAND", s.mediaExpand) { v -> onUpdate { it.copy(mediaExpand = v) } }
                    if (s.media == MediaMode.TAB) ToggleRow("SWITCH TO MEDIA ON PLAY", s.mediaAuto) { v -> onUpdate { it.copy(mediaAuto = v) } }
                    ToggleRow("HEADER", s.showHeader) { v -> onUpdate { it.copy(showHeader = v) } }
                    ToggleRow("GESTURE HINT", s.showHint) { v -> onUpdate { it.copy(showHint = v) } }
                    ToggleRow("READOUTS", s.showSlots) { v -> onUpdate { it.copy(showSlots = v) } }
                    OptionGroup("DOCK LABELS", choices(s.dockLabel, DockLabel.BOTH to "BOTH", DockLabel.ICON to "ICON", DockLabel.NAME to "NAME") { v -> onUpdate { it.copy(dockLabel = v) } }, 3)
                    ToggleRow("NEXT EVENT · CALENDAR", s.nextLine) { v -> onUpdate { it.copy(nextLine = v) } }
                    ToggleRow("DAILY BRIEFING", s.briefing) { v -> onUpdate { it.copy(briefing = v) } }
                }
            }
            item {
                Section("08", "READOUTS", "THE THREE SLOTS UNDER THE CLOCK") {
                    s.slots.forEachIndexed { i, cur ->
                        OptionGroup("SLOT 0${i + 1}", choices(cur, *Readout.entries.map { it to it.name }.toTypedArray()) { v ->
                            onUpdate { it.copy(slots = it.slots.toMutableList().apply { this[i] = v }) }
                        }, 4)
                    }
                    if (Readout.COUNT in s.slots) Pair2({ Field("COUNT · NAME", s.countName, "countName", it) { v -> onUpdate { st -> st.copy(countName = v.take(16)) } } },
                        { Field("DATE · YYYY-MM-DD", s.countDate, "countDate", it) { v -> onUpdate { st -> st.copy(countDate = v.take(10)) } } })
                    if (Readout.DATA in s.slots) {
                        OptionGroup("DATA · MONTHLY LIMIT", choices(s.dataLimit, 0 to "NONE", 2 to "2 GB", 5 to "5 GB", 10 to "10 GB", 20 to "20 GB", 50 to "50 GB") { v -> onUpdate { it.copy(dataLimit = v) } }, 3)
                        if (!access.usage) Note("DATA NEEDS USAGE ACCESS (18) · IT ONLY READS HOW MUCH MOBILE DATA WAS USED")
                    }
                    OptionGroup("CHARGE ALERT · A QUIET NOTIFICATION WHEN CHARGING REACHES", choices(s.chargeAlert, 0 to "OFF", 80 to "80%", 85 to "85%", 90 to "90%", 100 to "FULL") { v ->
                        if (v > 0 && !access.alerts) grants.alerts()
                        onUpdate { it.copy(chargeAlert = v) }
                    }, 5)
                    ToggleRow("ICONS · A SMALL BADGE ON EACH READOUT'S LINE", s.readoutIcons) { v -> onUpdate { it.copy(readoutIcons = v) } }
                    Note("TAP A READOUT ON HOME FOR ITS DETAILS")
                }
            }
            item {
                Section("09", "DOCK", "UP TO $MAX_DOCK APPS · REMOVING ONE KEEPS IT AS A FAVORITE") { DockEditor(s, apps, onUpdate) }
            }
            item {
                Section("10", "VISUALIZER", "THE FULL PLAYER'S LOOK AND THE MUSIC'S LEVELS · ON THE BEAT OR THE LIVE SOUND") {
                    PlayerLookGroup(s, onUpdate)
                    VisualizerGroup(s, onUpdate, access.microphone, grants.microphone)
                }
            }
            item {
                Section("11", "GESTURES", "WHAT EACH MOVE ON THE HOME SCREEN DOES") {
                    @Composable fun gesture(label: String, current: Action, options: List<Action>, set: (Settings, Action) -> Settings) =
                        OptionGroup(label, options.map { a -> Opt(actions.getValue(a), current == a) { onUpdate { set(it, a) } } }, 3)
                    gesture("SWIPE UP", s.swipeUp, listOf(Action.INDEX, Action.SIGNALS, Action.NONE)) { st, a -> st.copy(swipeUp = a) }
                    gesture("SWIPE DOWN", s.swipeDown, listOf(Action.SIGNALS, Action.INDEX, Action.NONE)) { st, a -> st.copy(swipeDown = a) }
                    gesture("DOUBLE-TAP", s.doubleTap, listOf(Action.LOCK, Action.QUICK, Action.NONE)) { st, a -> st.copy(doubleTap = a) }
                    gesture("HOLD", s.hold, listOf(Action.QUICK, Action.FULL, Action.NONE)) { st, a -> st.copy(hold = a) }
                    gesture("TWO-FINGER SWIPE DOWN", s.twoDown, listOf(Action.QUICK, Action.SILENT, Action.LOCK, Action.SIGNALS, Action.NONE)) { st, a -> st.copy(twoDown = a) }
                    gesture("PINCH", s.pinch, listOf(Action.FULL, Action.INDEX, Action.LOCK, Action.SILENT, Action.NONE)) { st, a -> st.copy(pinch = a) }
                }
            }
            item {
                Section("12", "INDEX", "THE APP LIST AND ITS SEARCH") {
                    Column(verticalArrangement = Arrangement.spacedBy(Gap.S)) {
                        ToggleRow("APP ICONS", s.indexIcons) { v -> onUpdate { it.copy(indexIcons = v) } }
                        OptionGroup("SEARCH BAR", choices(s.searchBottom, false to "TOP", true to "BOTTOM · NEAR THE THUMB") { v -> onUpdate { it.copy(searchBottom = v) } }, 2, Modifier.testTag("searchPlace"))
                        HudText("ICONS FOLLOW THE DOCK: MONOCHROME OR COLOR AND ICON PACK · HOLD AN APP › ICON TO SWAP ONE, IN THE DOCK OR HERE: IT CHANGES IN BOTH", size = 10.sp, color = LocalTokens.current.dim, spacing = 0.08.em, maxLines = 3)
                    }
                    OptionGroup("SORT", choices(s.sort, Sort.AZ to "A–Z", Sort.ZA to "Z–A", Sort.USAGE to "USAGE", Sort.TYPE to "TYPE", Sort.CUSTOM to "CUSTOM") { v -> onUpdate { it.copy(sort = v) } }, 3)
                    ToggleRow("PACKAGES", s.showPkg) { v -> onUpdate { it.copy(showPkg = v) } }
                    ToggleRow("OPEN KEYBOARD", s.autoFocus) { v -> onUpdate { it.copy(autoFocus = v) } }
                    ToggleRow("ENTER LAUNCHES 1ST", s.enterLaunch) { v -> onUpdate { it.copy(enterLaunch = v) } }
                    ToggleRow("REMEMBER FILTERS", s.keepFilters) { v -> onUpdate { it.copy(keepFilters = v) } }
                    OptionGroup("ALPHABET STRIP", choices(s.alphabet, AlphaMode.OFF to "OFF", AlphaMode.TOUCH to "ON TOUCH", AlphaMode.ALWAYS to "ALWAYS") { v -> onUpdate { it.copy(alphabet = v) } }, 3)
                }
            }
            item {
                Section("13", "HIDDEN UNITS", "HIDE APPS FROM THE HOLD MENU · ${s.hidden.size} HIDDEN · THEY LEAVE THE INDEX AND THE DOCK") {
                    val byKey = apps.associateBy { it.key }
                    val hidden = s.hidden.mapNotNull { byKey[it] }
                    if (hidden.isEmpty()) Caption("NOTHING HIDDEN // HOLD AN APP › HIDE")
                    else OptionGroup("TAP TO UNHIDE", hidden.map { a -> Opt(a.label(s), false) { onUpdate { it.copy(hidden = it.hidden - a.key) } } }, 3)
                    ToggleRow("FOUND BY SEARCH", s.hiddenSearch) { v -> onUpdate { it.copy(hiddenSearch = v) } }
                    OptionGroup("LIST IN INDEX", choices(s.listHidden, true to "DIMMED", false to "NEVER") { v -> onUpdate { it.copy(listHidden = v) } }, 2)
                    if (hidden.isNotEmpty()) OptionGrid(listOf(Opt("UNHIDE ALL", false) { onUpdate { it.copy(hidden = emptyList()) } }), 1)
                }
            }
            item {
                Section("14", "SIGNALS", "NOTIFICATIONS ON HOME AND IN THE INDEX · NEEDS NOTIFICATION ACCESS (18)") {
                    ToggleRow("BADGES", s.badges) { v -> onUpdate { it.copy(badges = v) } }
                    OptionGroup("PREVIEW TEXT", choices(s.previews, true to "SHOW", false to "HIDE") { v -> onUpdate { it.copy(previews = v) } }, 2)
                    ToggleRow("GROUP BY APP · TAP A GROUP TO OPEN IT", s.groupSignals) { v -> onUpdate { it.copy(groupSignals = v) } }
                    ToggleRow("SILENT RUN", s.silent) { v -> onUpdate { it.copy(silent = v) } }
                    Note("SILENT RUN MUTES SENTINEL, HIDES SIGNALS AND BADGES, AND TURNS ON DO NOT DISTURB · ALSO ON A GESTURE (09)")
                }
            }
            item {
                Section("15", "SYSTEM", "TAP FEEDBACK, START-UP AND SYSTEM BARS") {
                    ToggleRow("HAPTICS", s.haptics) { v -> onUpdate { it.copy(haptics = v) } }
                    ToggleRow("UI SOUNDS", s.sound) { v -> onUpdate { it.copy(sound = v) } }
                    ToggleRow("BOOT SEQUENCE · WHEN SENTINEL STARTS", s.boot) { v -> onUpdate { it.copy(boot = v) } }
                    ToggleRow("POWER LINK · A LINE ROUND THE EDGE WHEN YOU PLUG IN", s.plugAnim) { v -> onUpdate { it.copy(plugAnim = v) } }
                    ToggleRow("ROTATE · CLOCK AND DOCK SIDE BY SIDE WHEN TURNED", s.rotate) { v -> onUpdate { it.copy(rotate = v) } }
                    OptionGroup("UPDATE CHECK · ON GITHUB, TWICE A DAY", choices(s.updates, UpdateChannel.OFF to "OFF", UpdateChannel.STABLE to "STABLE", UpdateChannel.BETA to "BETAS TOO") { v -> onUpdate { it.copy(updates = v) } }, 3)
                    Pair2({ OptionGroup("STATUS BAR", choices(s.hideStatusBar, false to "SHOW", true to "HIDE") { v -> onUpdate { it.copy(hideStatusBar = v) } }, 2, it) },
                        { OptionGroup("NAV BAR", choices(s.hideNavBar, false to "SHOW", true to "HIDE") { v -> onUpdate { it.copy(hideNavBar = v) } }, 2, it) })
                    Note("HIDDEN BARS COME BACK FOR A MOMENT WHEN YOU SWIPE FROM THE EDGE")
                }
            }
            item {
                Section("16", "IDENTITY", "THE HEADER: NAME, SUBTITLE, STATUS · AND A CLEAN SLATE") {
                    Field("UNIT ID · SHOWN TOP LEFT", s.unitId, "unitField") { v -> onUpdate { it.copy(unitId = v.uppercase().take(14)) } }
                    Field("SUBTITLE · UNDER THE UNIT ID, EMPTY HIDES IT", s.unitSub, "subField") { v -> onUpdate { it.copy(unitSub = v.uppercase().take(20)) } }
                    Field("STATUS WORD · NEXT TO THE BLINKING SQUARE", s.statusWord, "statusField") { v -> onUpdate { it.copy(statusWord = v.uppercase().take(10)) } }
                    ToggleRow("SECONDS COUNTER", s.headerSecs) { v -> onUpdate { it.copy(headerSecs = v) } }
                    ToggleRow("STATUS", s.headerStatus) { v -> onUpdate { it.copy(headerStatus = v) } }
                    ToggleRow("HATCH BAR", s.hatch) { v -> onUpdate { it.copy(hatch = v) } }
                    val accent = LocalAccent.current
                    var armed by remember { mutableStateOf(false) }
                    LaunchedEffect(armed) { if (armed) { delay(3000); armed = false } }
                    HudButton({ if (armed) onUpdate { Settings() } else armed = true }, Modifier.fillMaxWidth().height(44.dp).border(1.dp, accent)) {
                        HudText(if (armed) "TAP AGAIN TO RESET EVERYTHING" else "RESET ALL TO DEFAULTS", size = 10.sp, color = accent, spacing = 0.25.em)
                    }
                }
            }
            item { BackupSection(backup, s, onUpdate) }
            item { AccessSection(access, grants) }
            if (open == null) item { CreatorCard() }
        }
        }
    }
}

@Composable
private fun Display(s: Settings, onUpdate: Update) =
    Section("01", "DISPLAY", "THEME, NIGHT MODE AND MOTION") {
        OptionGroup("THEME", choices(s.theme, Theme.DARK to "DARK", Theme.LIGHT to "LIGHT", Theme.AUTO to "AUTO") { v -> onUpdate { it.copy(theme = v) } }, 3)
        if (s.theme == Theme.AUTO) OptionGroup("AUTO FOLLOWS", choices(s.autoBy, AutoBy.SYSTEM to "SYSTEM", AutoBy.SCHEDULE to "LIGHT 07–19") { v -> onUpdate { it.copy(autoBy = v) } }, 2)
        ToggleRow("MOTION", s.motion) { v -> onUpdate { it.copy(motion = v) } }
        OptionGroup("NIGHT MODE · DIM RED ON BLACK", choices(s.night, Night.OFF to "OFF", Night.SCHEDULE to "SCHEDULE", Night.ON to "ALWAYS") { v -> onUpdate { it.copy(night = v) } }, 3)
        if (s.night == Night.SCHEDULE) Pair2(
            { OptionGroup("FROM", choices(s.nightFrom, *(20..23).map { h -> h to "$h:00" }.toTypedArray()) { v -> onUpdate { it.copy(nightFrom = v) } }, 2, it) },
            { OptionGroup("UNTIL", choices(s.nightTo, *(5..8).map { h -> h to "0$h:00" }.toTypedArray()) { v -> onUpdate { it.copy(nightTo = v) } }, 2, it) },
        )
    }

/** PALETTE: the colors of the whole HUD, built-in or your own, and the accent. */
@Composable
private fun PaletteSection(s: Settings, onUpdate: Update, onEditPalette: (MyPalette, Boolean) -> Unit) =
    Section("02", "PALETTE", "THE COLORS OF THE WHOLE HUD · BUILT-IN OR YOUR OWN") {
        HudText("SENTINEL AND CUSTOM CHANGE THE ACCENT · THE OTHERS REPAINT THE WHOLE HUD, IN DARK AND LIGHT", size = 10.sp, color = LocalTokens.current.dim, spacing = 0.08.em, maxLines = 3)
        YouButton(s, onUpdate)
        Column(verticalArrangement = Arrangement.spacedBy(Gap.S)) {
            GroupLabel("YOURS")
            MyPaletteList(s, onUpdate, onEditPalette)
        }
        Column(verticalArrangement = Arrangement.spacedBy(Gap.S)) {
            GroupLabel("BUILT-IN")
            Palettes.forEach { PaletteList(it, s, onUpdate) }
        }
        CustomAccent(s, onUpdate)
    }

@Composable
private fun CustomAccent(s: Settings, onUpdate: Update) {
    val t = LocalTokens.current
    var draft by remember(s.accent) { mutableStateOf("#%06X".format(s.accent and 0xFFFFFF)) }
    var invalid by remember { mutableStateOf(false) }
    val low = contrast(LocalAccent.current, t.bg) < 3.0
    Column(verticalArrangement = Arrangement.spacedBy(Gap.S)) {
        GroupLabel("CUSTOM ACCENT")
        Row(horizontalArrangement = Arrangement.spacedBy(Gap.S), verticalAlignment = Alignment.Bottom) {
            Box(Modifier.size(44.dp).border(1.dp, t.line(.3f)), Alignment.Center) { Box(Modifier.size(20.dp).background(LocalAccent.current)) }
            Field("HEX CODE", draft, "hexField", Modifier.weight(1f)) { draft = it.uppercase().take(7); invalid = false }
            OptionButton(Opt("APPLY", true) {
                val c = parseHex(draft)
                if (c == null) invalid = true else onUpdate { it.copy(accent = c, palette = "") }
            }, Modifier.width(84.dp))
        }
        when {
            invalid -> Caption("INVALID // USE #RRGGBB")
            low -> Caption("LOW CONTRAST ON THIS THEME // HARD TO READ")
        }
    }
}

@Composable
internal fun Field(label: String, value: String, tag: String, modifier: Modifier = Modifier, onChange: (String) -> Unit) {
    val t = LocalTokens.current
    // typing edits local text right away; the saved value only replaces it when it changes from elsewhere (e.g. reset)
    var text by remember { mutableStateOf(value) }
    LaunchedEffect(value) { if (!value.equals(text, ignoreCase = true)) text = value }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Caption(label)
        BasicTextField(text, { text = it; onChange(it) }, Modifier.fillMaxWidth().height(32.dp).testTag(tag), singleLine = true,
            textStyle = TextStyle(color = t.fg, fontSize = 15.sp, letterSpacing = 0.15.em, fontFamily = LocalTextFont.current),
            cursorBrush = SolidColor(t.fg), keyboardOptions = KeyboardOptions(KeyboardCapitalization.Characters),
            decorationBox = { f -> Box(Modifier.fillMaxSize(), Alignment.CenterStart) { f(); Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(1.dp).background(t.line(.35f))) } })
    }
}


/** Everything the launcher may ask Android for, in one place, each with its reason. */
data class Grants(
    val isHome: Boolean = true, val home: () -> Unit = {}, val notifications: () -> Unit = {},
    val lock: () -> Unit = {}, val calendar: () -> Unit = {}, val phone: () -> Unit = {}, val location: () -> Unit = {}, val microphone: () -> Unit = {},
    val usage: () -> Unit = {}, val alerts: () -> Unit = {}, val steps: () -> Unit = {},
)

@Composable
private fun AccessSection(access: Access, g: Grants) = Section("18", "ACCESS", "ONLY WHAT SENTINEL NEEDS · EACH ONE UNLOCKS ONE FEATURE") {
    @Composable fun row(name: String, why: String, granted: Boolean, grant: () -> Unit) =
        Column(verticalArrangement = Arrangement.spacedBy(Gap.S)) {
            GroupLabel(name)
            Row(horizontalArrangement = Arrangement.spacedBy(Gap.S), verticalAlignment = Alignment.CenterVertically) {
                HudText(why, Modifier.weight(1f), size = 10.sp, color = LocalTokens.current.dim, spacing = 0.08.em, maxLines = 3)
                OptionButton(Opt(if (granted) "ACTIVE" else "GRANT", !granted, onClick = grant), Modifier.width(96.dp))
            }
        }
    row("HOME APP", "MAKES SENTINEL YOUR HOME SCREEN", g.isHome, g.home)
    row("NOTIFICATION ACCESS", "SIGNALS PANEL, NOTIF COUNT AND RED DOTS", access.notifications, g.notifications)
    row("SCREEN LOCK", "DOUBLE-TAP TO LOCK · ACCESSIBILITY SERVICE THAT READS NOTHING", access.lock, g.lock)
    row("CALENDAR", "NEXT EVENT IN THE NEXT READOUT", access.calendar, g.calendar)
    row("LOCATION", "WEATHER FOR WHERE YOU ARE · ROUGH AREA ONLY · NOT NEEDED IF YOU TYPE A CITY IN ATMOS", access.location, g.location)
    row("MICROPHONE", "LIVE VISUALIZER ONLY · READS THE LEVELS OF THE MUSIC PLAYING, RECORDS NOTHING", access.microphone, g.microphone)
    row("MOBILE NETWORK", "5G / LTE IN THE NET READOUT · WITHOUT IT, MOBILE DATA SHOWS AS MOBILE", access.phone, g.phone)
    row("USAGE ACCESS", "DATA READOUT · HOW MUCH MOBILE DATA WAS USED, NOTHING ELSE", access.usage, g.usage)
    row("ALERTS", "CHARGE ALERT AND RAIN SOON · SENTINEL'S OWN QUIET NOTIFICATIONS", access.alerts, g.alerts)
    row("PHYSICAL ACTIVITY", "STEPS READOUT · ANDROID'S STEP COUNTER, KEPT ON THE PHONE", access.steps, g.steps)
    HudText("IF A SWITCH IS GREYED OUT: APP INFO › ⋮ › ALLOW RESTRICTED SETTINGS", size = 10.sp, color = LocalTokens.current.mute, spacing = 0.08.em, maxLines = 2)
}

/** One palette as a collapsing list; the one holding the current accent starts open. A custom accent sits under SENTINEL. */
@Composable
private fun PaletteList(p: Palette, s: Settings, onUpdate: Update) {
    val t = LocalTokens.current
    val custom = p == Palettes.first() && paletteOf(s.accent) == null && s.palette.isEmpty()
    val holds = custom || (p.colors.any { it.second == s.accent } && s.palette == (if (p.dark == null) "" else p.name))
    var open by rememberSaveable(p.name) { mutableStateOf(holds) }
    HudButton({ open = !open }, Modifier.fillMaxWidth().height(40.dp).border(1.dp, if (holds) LocalAccent.current else t.line(.2f)), label = "${if (open) "Close" else "Open"} ${p.name}") {
        Row(Modifier.fillMaxWidth().padding(horizontal = Gap.M), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                HudText(p.name, size = 10.sp, color = if (holds) t.fg else t.soft, spacing = 0.2.em)
                p.dark?.let { Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) { listOf(it.bg, it.panel, it.fg).forEach { c -> Box(Modifier.size(12.dp, 4.dp).background(c).border(0.5.dp, t.line(.3f))) } } }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) { p.colors.take(8).forEach { Box(Modifier.size(8.dp).background(Color(it.second))) } }
            LineIcon(if (open) Icons.UP else Icons.DOWN, size = 14.dp, color = t.dim)
        }
    }
    if (open) OptionGrid(p.colors.map { (name, c) -> Opt(name, s.accent == c && s.palette == (if (p.dark == null) "" else p.name), Color(c)) { onUpdate { pick(it, p, c) } } } +
        if (custom) listOf(Opt("CUSTOM", true, Color(s.accent)) {}) else emptyList(), 3)
}

/** YOURS: your own palettes, each to use with a tap or change with EDIT, and + NEW PALETTE. */
@Composable
private fun MyPaletteList(s: Settings, onUpdate: Update, onEdit: (MyPalette, Boolean) -> Unit) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    s.myPalettes.forEach { p ->
        val inUse = s.palette == p.key
        Row(Modifier.fillMaxWidth().height(48.dp).border(1.dp, if (inUse) accent else t.line(.2f)), verticalAlignment = Alignment.CenterVertically) {
            HudButton({ onUpdate { it.copy(palette = p.key, accent = p.dark.accent) } }, Modifier.weight(1f).fillMaxHeight().testTag("my_${p.name}"), label = "Use ${p.name}") {
                Row(Modifier.fillMaxWidth().padding(horizontal = Gap.M), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                    Row { listOf(p.dark.bg, p.dark.panel, p.dark.text, p.dark.dim, p.dark.accent).forEach { Box(Modifier.size(12.dp, 20.dp).background(Color(it))) } }
                    HudText(p.name, Modifier.weight(1f), size = 10.sp, color = if (inUse) t.fg else t.soft, spacing = 0.12.em)
                    if (inUse) Caption("IN USE", color = accent)
                }
            }
            HudButton({ onEdit(p, false) }, Modifier.width(72.dp).fillMaxHeight(), label = "Edit ${p.name}") { HudText("EDIT ›", size = 10.sp, color = t.dim, spacing = 0.15.em) }
        }
    }
    HudButton({ onEdit(NewPalette, true) }, Modifier.fillMaxWidth().height(44.dp).border(1.dp, t.line(.35f)).testTag("newPalette"), label = "Make a new palette") {
        HudText("+ NEW PALETTE", size = 10.sp, spacing = 0.2.em)
    }
}

/** MATERIAL YOU: the whole HUD takes the phone's wallpaper colors, and changes with them. */
@Composable
private fun YouButton(s: Settings, onUpdate: Update) {
    val t = LocalTokens.current; val ctx = LocalContext.current; val on = s.palette == MATERIAL_YOU
    val preview = remember { listOf(false, true).flatMap { light -> dynamicTokens(ctx, light).let { listOf(it.bg, it.ink) } } + dynamicAccent(ctx, false) }
    HudButton({ onUpdate { it.copy(palette = if (on) "" else MATERIAL_YOU) } }, Modifier.fillMaxWidth().height(44.dp).border(1.dp, if (on) LocalAccent.current else t.line(.2f)),
        label = if (on) "Turn off Material You" else "Use Material You colors") {
        Row(Modifier.fillMaxWidth().padding(horizontal = Gap.M), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                HudText(MATERIAL_YOU, size = 10.sp, color = if (on) t.fg else t.soft, spacing = 0.2.em)
                HudText(if (on) "ON · FOLLOWS YOUR WALLPAPER COLORS" else "FOLLOW YOUR WALLPAPER COLORS", size = 9.sp, color = t.dim, spacing = 0.1.em)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) { preview.forEach { Box(Modifier.size(10.dp).background(it).border(0.5.dp, t.line(.3f))) } }
        }
    }
}

/** What the BACKUP section shows and does; the activity supplies the folder and file pickers. */
data class BackupUi(
    val folder: String? = null, val files: List<Pair<String, Uri>> = emptyList(),
    val pickFolder: () -> Unit = {}, val export: () -> Unit = {}, val restore: (Uri) -> Unit = {}, val importFile: () -> Unit = {},
)

@Composable
private fun BackupSection(b: BackupUi, s: Settings, onUpdate: Update) = Section("17", "BACKUP", "EXPORT EVERYTHING TO A ZIP · RESTORE IT HERE OR ON ANOTHER PHONE · OR SHARE YOUR LOOK AS A CODE") {
    ThemeCodeGroup(s, onUpdate)
    val t = LocalTokens.current; val accent = LocalAccent.current
    Column(verticalArrangement = Arrangement.spacedBy(Gap.S)) {
        GroupLabel("FOLDER")
        Row(horizontalArrangement = Arrangement.spacedBy(Gap.S), verticalAlignment = Alignment.CenterVertically) {
            HudText(b.folder ?: "NONE PICKED YET", Modifier.weight(1f), size = 10.sp, color = t.dim, spacing = 0.08.em)
            OptionButton(Opt(if (b.folder == null) "PICK" else "CHANGE", b.folder == null, onClick = b.pickFolder), Modifier.width(96.dp))
        }
    }
    HudButton(if (b.folder == null) b.pickFolder else b.export, Modifier.fillMaxWidth().height(44.dp).background(t.fg), label = "Export a backup") {
        HudText("EXPORT BACKUP", size = 10.sp, color = t.bg, spacing = 0.25.em)
    }
    if (b.files.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(Gap.S)) {
        GroupLabel("IN THE FOLDER · TAP RESTORE TWICE")
        b.files.take(6).forEach { (name, uri) ->
            var armed by remember(name) { mutableStateOf(false) }
            LaunchedEffect(armed) { if (armed) { delay(3000); armed = false } }
            Row(horizontalArrangement = Arrangement.spacedBy(Gap.S), verticalAlignment = Alignment.CenterVertically) {
                HudText(name.removeSuffix(".zip"), Modifier.weight(1f), size = 11.sp, spacing = 0.08.em)
                HudButton({ if (armed) b.restore(uri) else armed = true }, Modifier.width(110.dp).height(40.dp).border(1.dp, if (armed) accent else t.line(.3f))) {
                    HudText(if (armed) "SURE?" else "RESTORE", size = 10.sp, color = if (armed) accent else t.fg, spacing = 0.2.em)
                }
            }
        }
    }
    HudButton(b.importFile, Modifier.fillMaxWidth().height(44.dp).border(1.dp, t.line(.3f)), label = "Restore from a file") {
        HudText("RESTORE FROM ANOTHER FILE", size = 10.sp, spacing = 0.2.em)
    }
    HudText("A BACKUP HOLDS EVERY SETTING, THE DOCK, RENAMES, HIDDEN APPS, PICKED ICONS, YOUR WALLPAPER AND FONT · APPS MATCH BY PACKAGE ON ANOTHER PHONE",
        size = 10.sp, color = t.dim, spacing = 0.08.em, maxLines = 4)
}

/** THEME CODE: the look as a short code to copy, and a code from someone else to paste; apps and layout stay as they are. */
@Composable
private fun ThemeCodeGroup(s: Settings, onUpdate: Update) {
    val t = LocalTokens.current; val clipboard = LocalClipboardManager.current
    var note by remember { mutableStateOf<String?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(Gap.S)) {
        GroupLabel("THEME CODE · FACE, COLORS, TYPE, WALLPAPER")
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
            HudButton({ clipboard.setText(AnnotatedString(themeCode(s))); note = "COPIED · PASTE IT ANYWHERE TO SHARE YOUR LOOK" },
                Modifier.weight(1f).height(44.dp).background(t.fg).testTag("copyTheme"), label = "Copy your theme code") { HudText("COPY CODE", size = 10.sp, color = t.bg, spacing = 0.2.em) }
            HudButton({
                val worn = clipboard.getText()?.text?.let { applyThemeCode(s, it) }
                if (worn != null) { onUpdate { worn }; note = "THEME APPLIED · YOUR APPS AND LAYOUT STAY" } else note = "NO THEME CODE ON THE CLIPBOARD · COPY ONE FIRST"
            }, Modifier.weight(1f).height(44.dp).border(1.dp, t.line(.3f)).testTag("pasteTheme"), label = "Paste a theme code") { HudText("PASTE CODE", size = 10.sp, spacing = 0.2.em) }
        }
        HudButton({ ShareSetup.wanted.value = true }, Modifier.fillMaxWidth().height(44.dp).brackets(t.fg).testTag("shareSetup"), label = "Share a picture of your home screen with the theme code") {
            HudText("SHARE MY SETUP · PICTURE + CODE ›", size = 10.sp, spacing = 0.2.em)
        }
        note?.let { Note(it) }
    }
}

/** The visualizer's options, with a live preview on a demo beat at the top. */
@Composable
private fun VisualizerGroup(s: Settings, onUpdate: Update, micGranted: Boolean, askMic: () -> Unit) {
    val t = LocalTokens.current
    Box(Modifier.fillMaxWidth().height(120.dp).brackets(t.line(.35f)).padding(horizontal = Gap.L, vertical = Gap.M)) {
        if (s.viz) Viz(s, playing = true, modifier = Modifier.fillMaxSize().padding(bottom = Gap.L), preview = true)
        HudText(if (s.viz) "PREVIEW · DEMO BEAT" else "OFF · THE PLAYER SHOWS ITS PLAIN BARS", Modifier.align(Alignment.BottomStart), size = 9.sp, color = t.dim, spacing = 0.2.em)
    }
    if (s.media == MediaMode.OFF) Note("THE MEDIA PLAYER IS OFF IN HOME (05) · TURN IT ON TO SEE THIS WHILE MUSIC PLAYS")
    ToggleRow("SHOW", s.viz) { v -> onUpdate { it.copy(viz = v) } }
    if (!s.viz) return
    OptionGroup("STYLE", choices(s.vizStyle, *VizStyle.entries.map { it to it.name }.toTypedArray()) { v -> onUpdate { it.copy(vizStyle = v) } }, 3)
    OptionGroup("SOURCE", choices(s.vizSource, VizSource.BEAT to "BEAT", VizSource.LIVE to "LIVE AUDIO") { v ->
        if (v == VizSource.LIVE && !micGranted) askMic()
        onUpdate { it.copy(vizSource = v) }
    }, 2)
    if (s.vizSource == VizSource.LIVE) HudText(if (micGranted) "LIVE · REACTS TO THE SOUND ITSELF" else "LIVE NEEDS MICROPHONE ACCESS (18) · UNTIL THEN IT FOLLOWS THE BEAT",
        size = 10.sp, color = t.dim, spacing = 0.08.em, maxLines = 2)
    Pair2({ OptionGroup("BARS", choices(s.vizBands, 12 to "12", 24 to "24", 48 to "48") { v -> onUpdate { it.copy(vizBands = v) } }, 3, it) },
        { OptionGroup("SENSITIVITY", choices(s.vizGain, VizGain.LOW to "LOW", VizGain.MID to "MID", VizGain.HIGH to "HIGH") { v -> onUpdate { it.copy(vizGain = v) } }, 3, it) })
    OptionGroup("COLOR", choices(s.vizColor, VizColor.ACCENT to "ACCENT", VizColor.TEXT to "TEXT", VizColor.DUAL to "TEXT + ACCENT PEAKS") { v -> onUpdate { it.copy(vizColor = v) } }, 3)
}
