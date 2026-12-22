package dev.tachyon.sentinel.ui.settings

import dev.tachyon.sentinel.ui.theme.FreshPalettes
import dev.tachyon.sentinel.ui.launch.Boot
import dev.tachyon.sentinel.ui.theme.favorites
import dev.tachyon.sentinel.data.starred
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.produceState
import dev.tachyon.sentinel.ui.LocalIconLook
import dev.tachyon.sentinel.ui.IconPack
import dev.tachyon.sentinel.data.UiIcons
import androidx.compose.foundation.layout.fillMaxHeight
import dev.tachyon.sentinel.ui.theme.paletteFor
import dev.tachyon.sentinel.ui.theme.pairFor
import dev.tachyon.sentinel.ui.theme.LocalAccent2
import dev.tachyon.sentinel.system.ShareSetup
import dev.tachyon.sentinel.ui.home.Viz
import dev.tachyon.sentinel.data.VizColor
import dev.tachyon.sentinel.data.Night
import dev.tachyon.sentinel.data.MyPalette
import dev.tachyon.sentinel.data.key
import dev.tachyon.sentinel.data.UpdateChannel
import dev.tachyon.sentinel.data.fontLabel
import dev.tachyon.sentinel.data.VizGain
import dev.tachyon.sentinel.data.VizSource
import dev.tachyon.sentinel.data.VizStyle
import android.net.Uri
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import dev.tachyon.sentinel.data.themeCode
import dev.tachyon.sentinel.data.applyThemeCode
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
import dev.tachyon.sentinel.data.IconStyle
import dev.tachyon.sentinel.system.IconPacks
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
import dev.tachyon.sentinel.ui.sheets.Update
import dev.tachyon.sentinel.ui.theme.Palette
import dev.tachyon.sentinel.ui.theme.Palettes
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Dp
import dev.tachyon.sentinel.ui.theme.DarkTokens
import dev.tachyon.sentinel.ui.sheets.ChronoFace
import dev.tachyon.sentinel.ui.sheets.ChronoFormat
import dev.tachyon.sentinel.ui.sheets.DockLook
import dev.tachyon.sentinel.ui.sheets.DockApps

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
                    LineIcon(Lucide.SEARCH, size = 15.dp, color = t.dim, stroke = 2f)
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
                Section("03", "CHRONO", "CLOCK FACE AND TIME FORMAT") {
                    Group("ON HOME") { ChronoFace(s, onUpdate) }
                    Group("FORMAT") { ChronoFormat(s, onUpdate) }
                }
            }
            item {
                // the typefaces and the wallpapers have pages of their own, so their rows open those straight away
                Section("04", "TYPEFACE", "IN USE · ${fontLabel(s.font)} · ${fontLabel(s.body)}", onOpen = { fonts = true })
            }
            item { IconsSection(s, onUpdate) }
            item {
                Section("06", "WALLPAPER", "IN USE · ${s.wallpaper.name}", onOpen = { walls = true })
            }
            item {
                Section("07", "ATMOS", "WEATHER ON THE HOME SCREEN · OPEN-METEO") {
                    Group("ON HOME") {
                        OptionGroup("WEATHER", choices(s.weather, WxMode.OFF to "OFF", WxMode.LINE to "LINE", WxMode.PANEL to "PANEL") { v -> onUpdate { it.copy(weather = v) } }, 3)
                        OptionGroup("UNIT", choices(s.wxUnit, WxUnit.C to "°C · KM/H", WxUnit.F to "°F · MPH") { v -> onUpdate { it.copy(wxUnit = v) } }, 2)
                    }
                    Group("FORECAST") {
                        OptionGroup("SOURCE", choices(s.wxSource, *WxSource.entries.map { it to it.title }.toTypedArray()) { v -> onUpdate { it.copy(wxSource = v) } }, 2,
                            hint = "NO FREE SERVICE PUBLISHES ITS ACCURACY · THE PANEL SHOWS AGREEMENT: HOW MANY OF 4 MAJOR MODELS SEE THE SAME SKY")
                        Field("CITY", s.wxCity, "cityField", hint = "EMPTY FOLLOWS YOUR LOCATION") { v -> onUpdate { it.copy(wxCity = v.take(40)) } }
                        ToggleRow("RAIN SOON", s.rainAlert, hint = "A NOTIFICATION BEFORE IT RAINS") { v ->
                            if (v && !access.alerts) grants.alerts()
                            onUpdate { it.copy(rainAlert = v) }
                        }
                    }
                }
            }
            item {
                Section("08", "HOME", "WHAT THE HOME SCREEN SHOWS · SETTINGS SIT AT THE END OF THE INDEX") {
                    Group("ON SCREEN") {
                        ToggleRow("HEADER", s.showHeader) { v -> onUpdate { it.copy(showHeader = v) } }
                        ToggleRow("READOUTS", s.showSlots) { v -> onUpdate { it.copy(showSlots = v) } }
                        ToggleRow("DOCK", s.showDock, hint = "OFF, THE UNITS HANDLE AND A SWIPE UP STILL OPEN THE INDEX".takeIf { !s.showDock }) { v -> onUpdate { it.copy(showDock = v) } }
                        ToggleRow("GESTURE HINT", s.showHint) { v -> onUpdate { it.copy(showHint = v) } }
                    }
                    Group("EXTRAS") {
                        ToggleRow("NEXT EVENT", s.nextLine, hint = "FROM YOUR CALENDAR") { v -> onUpdate { it.copy(nextLine = v) } }
                        ToggleRow("DAILY BRIEFING", s.briefing) { v -> onUpdate { it.copy(briefing = v) } }
                    }
                    Group("MEDIA PLAYER · WHILE MUSIC PLAYS") {
                        OptionGroup("PLAYER", choices(s.media, MediaMode.OFF to "OFF", MediaMode.BAR to "DOCK BAR", MediaMode.TAB to "CLOCK TAB") { v -> onUpdate { it.copy(media = v) } }, 3)
                        if (s.media == MediaMode.BAR) OptionGroup("BAR STYLE", choices(s.barStyle, BarStyle.CLASSIC to "CLASSIC", BarStyle.COVER to "COVER", BarStyle.SLIM to "SLIM") { v -> onUpdate { it.copy(barStyle = v) } }, 3)
                        if (s.media != MediaMode.OFF) ToggleRow("TAP TO EXPAND", s.mediaExpand) { v -> onUpdate { it.copy(mediaExpand = v) } }
                        if (s.media == MediaMode.TAB) ToggleRow("SWITCH TO MEDIA ON PLAY", s.mediaAuto) { v -> onUpdate { it.copy(mediaAuto = v) } }
                    }
                }
            }
            item {
                Section("09", "READOUTS", "THE THREE SLOTS UNDER THE CLOCK") {
                    ReadoutPicker(s, access, grants, onUpdate)
                    Group("LOOK") {
                        ToggleRow("ICONS", s.readoutIcons, hint = "A SMALL BADGE ON EACH READOUT'S LINE · TAP A READOUT ON HOME FOR ITS DETAILS") { v -> onUpdate { it.copy(readoutIcons = v) } }
                    }
                    if (Readout.COUNT in s.slots) Group("COUNTDOWN") {
                        Field("NAME", s.countName, "countName") { v -> onUpdate { st -> st.copy(countName = v.take(16)) } }
                        Field("DATE", s.countDate, "countDate", hint = "YYYY-MM-DD") { v -> onUpdate { st -> st.copy(countDate = v.take(10)) } }
                    }
                    Group("LIMITS") {
                        if (Readout.DATA in s.slots) OptionGroup("DATA · MONTHLY LIMIT", choices(s.dataLimit, 0 to "NONE", 2 to "2 GB", 5 to "5 GB", 10 to "10 GB", 20 to "20 GB", 50 to "50 GB") { v -> onUpdate { it.copy(dataLimit = v) } }, 3,
                            hint = if (access.usage) null else "NEEDS USAGE ACCESS (19) · IT ONLY READS HOW MUCH MOBILE DATA WAS USED")
                        OptionGroup("CHARGE ALERT", choices(s.chargeAlert, 0 to "OFF", 80 to "80%", 85 to "85%", 90 to "90%", 100 to "FULL") { v ->
                            if (v > 0 && !access.alerts) grants.alerts()
                            onUpdate { it.copy(chargeAlert = v) }
                        }, 5, hint = "A QUIET NOTIFICATION WHEN CHARGING REACHES IT")
                    }
                }
            }
            item {
                Section("10", "DOCK", "UP TO $MAX_DOCK APPS · REMOVING ONE KEEPS IT AS A FAVORITE") {
                    Group("LOOK") { DockLook(s, apps, onUpdate) }
                    Group("IN THE DOCK") { DockApps(s, apps, onUpdate) }
                }
            }
            item {
                Section("11", "VISUALIZER", "THE FULL PLAYER'S LOOK AND THE MUSIC'S LEVELS · ON THE BEAT OR THE LIVE SOUND") {
                    Panel {
                        PlayerLookGroup(s, onUpdate)
                        VisualizerGroup(s, onUpdate, access.microphone, grants.microphone)
                    }
                }
            }
            item {
                Section("12", "GESTURES", "WHAT EACH MOVE ON THE HOME SCREEN DOES") {
                    @Composable fun gesture(label: String, current: Action, options: List<Action>, set: (Settings, Action) -> Settings) =
                        OptionGroup(label, options.map { a -> Opt(actions.getValue(a), current == a) { onUpdate { set(it, a) } } }, 3)
                    Group("ONE FINGER") {
                        gesture("SWIPE UP", s.swipeUp, listOf(Action.INDEX, Action.SIGNALS, Action.NONE)) { st, a -> st.copy(swipeUp = a) }
                        gesture("SWIPE DOWN", s.swipeDown, listOf(Action.SIGNALS, Action.INDEX, Action.NONE)) { st, a -> st.copy(swipeDown = a) }
                        gesture("DOUBLE-TAP", s.doubleTap, listOf(Action.SIGNALS, Action.QUICK, Action.NONE)) { st, a -> st.copy(doubleTap = a) }
                        gesture("HOLD", s.hold, listOf(Action.QUICK, Action.FULL, Action.NONE)) { st, a -> st.copy(hold = a) }
                    }
                    Group("TWO FINGERS") {
                        gesture("SWIPE DOWN", s.twoDown, listOf(Action.QUICK, Action.SILENT, Action.LOCK, Action.SIGNALS, Action.NONE)) { st, a -> st.copy(twoDown = a) }
                        gesture("PINCH", s.pinch, listOf(Action.FULL, Action.INDEX, Action.LOCK, Action.SILENT, Action.NONE)) { st, a -> st.copy(pinch = a) }
                    }
                }
            }
            item {
                Section("13", "INDEX", "THE APP LIST AND ITS SEARCH") {
                    Group("LIST") {
                        ToggleRow("APP ICONS", s.indexIcons, hint = "THEIR PACK AND COLOR ARE SET IN ICONS (05) · HOLD AN APP › ICON TO SWAP ONE, IN THE DOCK OR HERE: IT CHANGES IN BOTH") { v -> onUpdate { it.copy(indexIcons = v) } }
                        OptionGroup("SORT", choices(s.sort, Sort.AZ to "A–Z", Sort.ZA to "Z–A", Sort.USAGE to "USAGE", Sort.TYPE to "TYPE", Sort.CUSTOM to "CUSTOM") { v -> onUpdate { it.copy(sort = v) } }, 3)
                        ToggleRow("PACKAGES", s.showPkg) { v -> onUpdate { it.copy(showPkg = v) } }
                        OptionGroup("ALPHABET STRIP", choices(s.alphabet, AlphaMode.OFF to "OFF", AlphaMode.TOUCH to "ON TOUCH", AlphaMode.ALWAYS to "ALWAYS") { v -> onUpdate { it.copy(alphabet = v) } }, 3)
                    }
                    Group("SEARCH") {
                        OptionGroup("SEARCH BAR", choices(s.searchBottom, false to "TOP", true to "BOTTOM · NEAR THE THUMB") { v -> onUpdate { it.copy(searchBottom = v) } }, 2, Modifier.testTag("searchPlace"))
                        ToggleRow("OPEN KEYBOARD", s.autoFocus) { v -> onUpdate { it.copy(autoFocus = v) } }
                        ToggleRow("ENTER LAUNCHES 1ST", s.enterLaunch) { v -> onUpdate { it.copy(enterLaunch = v) } }
                        ToggleRow("REMEMBER FILTERS", s.keepFilters) { v -> onUpdate { it.copy(keepFilters = v) } }
                    }
                }
            }
            item {
                Section("14", "HIDDEN UNITS", "HIDE APPS FROM THE HOLD MENU · ${s.hidden.size} HIDDEN · THEY LEAVE THE INDEX AND THE DOCK") {
                    val byKey = apps.associateBy { it.key }
                    val hidden = s.hidden.mapNotNull { byKey[it] }
                    Group("HIDDEN APPS") {
                        if (hidden.isEmpty()) SettingRow("HOLD AN APP › HIDE") { RowLabel("NOTHING HIDDEN") }
                        else {
                            OptionGroup("TAP TO UNHIDE", hidden.map { a -> Opt(a.label(s), false) { onUpdate { it.copy(hidden = it.hidden - a.key) } } }, 3)
                            SettingRow { OptionGrid(listOf(Opt("UNHIDE ALL", false) { onUpdate { it.copy(hidden = emptyList()) } }), 1) }
                        }
                    }
                    Group("FINDING THEM") {
                        ToggleRow("FOUND BY SEARCH", s.hiddenSearch) { v -> onUpdate { it.copy(hiddenSearch = v) } }
                        OptionGroup("LIST IN INDEX", choices(s.listHidden, true to "DIMMED", false to "NEVER") { v -> onUpdate { it.copy(listHidden = v) } }, 2)
                    }
                }
            }
            item {
                Section("15", "SIGNALS", "NOTIFICATIONS ON HOME AND IN THE INDEX · NEEDS NOTIFICATION ACCESS (19)") {
                    SignalsSample(s)
                    Group("SHOWING THEM") {
                        ToggleRow("BADGES", s.badges, hint = "A DOT ON APPS WITH SOMETHING NEW") { v -> onUpdate { it.copy(badges = v) } }
                        OptionGroup("PREVIEW TEXT", choices(s.previews, true to "SHOW", false to "HIDE") { v -> onUpdate { it.copy(previews = v) } }, 2, hint = "HIDE KEEPS WHAT THEY SAY OFF THE SCREEN")
                        ToggleRow("GROUP BY APP", s.groupSignals, hint = "TAP A GROUP TO OPEN IT") { v -> onUpdate { it.copy(groupSignals = v) } }
                    }
                    Group("QUIET") {
                        ToggleRow("SILENT RUN", s.silent, hint = "MUTES SENTINEL, HIDES SIGNALS AND BADGES, AND TURNS ON DO NOT DISTURB · ALSO ON A GESTURE (12)") { v -> onUpdate { it.copy(silent = v) } }
                    }
                }
            }
            item {
                Section("16", "SYSTEM", "TAP FEEDBACK, START-UP AND SYSTEM BARS") {
                    Group("FEEL") {
                        ToggleRow("HAPTICS", s.haptics) { v -> onUpdate { it.copy(haptics = v) } }
                        ToggleRow("UI SOUNDS", s.sound) { v -> onUpdate { it.copy(sound = v) } }
                        ToggleRow("BOOT SEQUENCE", s.boot, hint = "WHEN SENTINEL STARTS") { v -> onUpdate { it.copy(boot = v) } }
                        ToggleRow("POWER LINK", s.plugAnim, hint = "A LINE ROUND THE EDGE WHEN YOU PLUG IN") { v -> onUpdate { it.copy(plugAnim = v) } }
                        ToggleRow("ROTATE", s.rotate, hint = "CLOCK AND DOCK SIDE BY SIDE WHEN TURNED") { v -> onUpdate { it.copy(rotate = v) } }
                    }
                    Group("BARS") {
                        OptionGroup("STATUS BAR", choices(s.hideStatusBar, false to "SHOW", true to "HIDE") { v -> onUpdate { it.copy(hideStatusBar = v) } }, 2)
                        OptionGroup("NAV BAR", choices(s.hideNavBar, false to "SHOW", true to "HIDE") { v -> onUpdate { it.copy(hideNavBar = v) } }, 2,
                            hint = "HIDDEN BARS COME BACK FOR A MOMENT WHEN YOU SWIPE FROM THE EDGE")
                    }
                    Group("UPDATES") {
                        OptionGroup("UPDATE CHECK", choices(s.updates, UpdateChannel.OFF to "OFF", UpdateChannel.STABLE to "STABLE", UpdateChannel.BETA to "BETAS TOO") { v -> onUpdate { it.copy(updates = v) } }, 3,
                            hint = "ON GITHUB, EVERY 15 MINUTES")
                    }
                }
            }
            item {
                Section("17", "IDENTITY", "THE HEADER: NAME, SUBTITLE, STATUS · REPLAYS AND A CLEAN SLATE") {
                    Group("THE HEADER") {
                        Field("UNIT ID", s.unitId, "unitField", hint = "SHOWN TOP LEFT") { v -> onUpdate { it.copy(unitId = v.uppercase().take(14)) } }
                        Field("SUBTITLE", s.unitSub, "subField", hint = "UNDER THE UNIT ID · EMPTY HIDES IT") { v -> onUpdate { it.copy(unitSub = v.uppercase().take(20)) } }
                        Field("STATUS WORD", s.statusWord, "statusField", hint = "NEXT TO THE BLINKING SQUARE") { v -> onUpdate { it.copy(statusWord = v.uppercase().take(10)) } }
                        ToggleRow("SECONDS COUNTER", s.headerSecs) { v -> onUpdate { it.copy(headerSecs = v) } }
                        ToggleRow("STATUS", s.headerStatus) { v -> onUpdate { it.copy(headerStatus = v) } }
                        ToggleRow("HATCH BAR", s.hatch) { v -> onUpdate { it.copy(hatch = v) } }
                    }
                    Group("REPLAY") {
                        SettingRow("THE HORIZON MARK DRAWING ITSELF AND YOUR UNIT COMING ONLINE · OVER HOME") {
                            HudButton({ Boot.replays.intValue++; onClose() }, Modifier.face(t).testTag("replayBoot")) {
                                HudText("REPLAY THE START-UP", size = 10.sp, spacing = 0.25.em)
                            }
                        }
                        SettingRow("SEVEN STEPS: CALL SIGN, ACCENT, GESTURES, READOUTS, ACCESS, SUPPORT · IT STARTS ON HOME") {
                            HudButton({ onUpdate { it.copy(toured = false) }; onClose() }, Modifier.face(t).testTag("replayTour")) {
                                HudText("REPLAY THE WELCOME TOUR", size = 10.sp, spacing = 0.25.em)
                            }
                        }
                    }
                    Group("CLEAN SLATE") {
                        val accent = LocalAccent.current
                        var armed by remember { mutableStateOf(false) }
                        LaunchedEffect(armed) { if (armed) { delay(3000); armed = false } }
                        SettingRow("EVERY SETTING GOES BACK TO HOW SENTINEL STARTS") {
                            HudButton({ if (armed) onUpdate { Settings() } else armed = true }, Modifier.face(t, edge = accent)) {
                                HudText(if (armed) "TAP AGAIN TO RESET EVERYTHING" else "RESET ALL TO DEFAULTS", size = 10.sp, color = accent, spacing = 0.25.em)
                            }
                        }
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
        Group("COLORS") {
            OptionGroup("THEME", choices(s.theme, Theme.DARK to "DARK", Theme.LIGHT to "LIGHT", Theme.AUTO to "AUTO") { v -> onUpdate { it.copy(theme = v) } }, 3)
            if (s.theme == Theme.AUTO) OptionGroup("AUTO FOLLOWS", choices(s.autoBy, AutoBy.SYSTEM to "SYSTEM", AutoBy.SCHEDULE to "LIGHT 07–19") { v -> onUpdate { it.copy(autoBy = v) } }, 2,
                hint = "SYSTEM FOLLOWS ANDROID'S DARK MODE")
            ToggleRow("OLED BLACK", s.oled, hint = "PURE BLACK BEHIND EVERYTHING ON THE DARK SIDE, WHATEVER THE PALETTE") { v -> onUpdate { it.copy(oled = v) } }
        }
        Group("NIGHT MODE · DIM RED ON BLACK") {
            OptionGroup("WHEN", choices(s.night, Night.OFF to "OFF", Night.SCHEDULE to "SCHEDULE", Night.ON to "ALWAYS") { v -> onUpdate { it.copy(night = v) } }, 3, hint = "EASY ON THE EYES IN THE DARK")
            if (s.night == Night.SCHEDULE) {
                OptionGroup("FROM", choices(s.nightFrom, *(20..23).map { h -> h to "$h:00" }.toTypedArray()) { v -> onUpdate { it.copy(nightFrom = v) } }, 4)
                OptionGroup("UNTIL", choices(s.nightTo, *(5..8).map { h -> h to "0$h:00" }.toTypedArray()) { v -> onUpdate { it.copy(nightTo = v) } }, 4)
            }
        }
        Group("MOVEMENT") {
            ToggleRow("MOTION", s.motion, hint = "SPINS, SWEEPS AND SLIDES · OFF KEEPS EVERYTHING STILL") { v -> onUpdate { it.copy(motion = v) } }
        }
    }

/** The icon pack and color every app icon follows; an icon picked by hand still wins. */
@Composable
private fun AppIcons(s: Settings, onUpdate: Update) {
    val ctx = LocalContext.current
    val packs = remember { IconPacks.installed(ctx) }
    if (packs.isEmpty()) SettingRow("NONE INSTALLED · PACKS MADE FOR NOVA OR LAWNCHAIR WORK HERE") { RowLabel("ICON PACK") }
    else OptionGroup("ICON PACK", (listOf("" to "APP ICONS") + packs).map { (pkg, name) -> Opt(name.uppercase(), s.iconPack == pkg) { onUpdate { it.copy(iconPack = pkg) } } }, 2)
    OptionGroup("ICON COLOR", choices(s.iconStyle, IconStyle.MONO to "MONOCHROME", IconStyle.COLOR to "COLOR", IconStyle.THEMED to "THEMED") { v -> onUpdate { it.copy(iconStyle = v) } }, 3,
        hint = "THEMED FOLLOWS YOUR PALETTE · APPS WITH A MONOCHROME ICON SHOW IT IN YOUR ACCENT".takeIf { s.iconStyle == IconStyle.THEMED })
}

/** ICONS: your apps' icons, the same on every home, INDEX and dock, then the line icons across the HUD with their corners and line. */
@Composable
private fun IconsSection(s: Settings, onUpdate: Update) = Section("05", "ICONS", "YOUR APPS' ICONS AND THE HUD'S OWN · IN USE · ${s.uiIcons.label}") {
    Group("APP ICONS") { AppIcons(s, onUpdate) }
    IconSample()
    Group("STYLE") { SettingRow("KEYLINE ICONS · MIT LICENSED · SENTINEL IS ITS OWN SET") { StyleTiles(s, onUpdate) } }
    Group("SHAPE") {
        OptionGroup("CORNERS", choices(s.iconSharp, false to "ROUNDED", true to "SHARP") { v -> onUpdate { it.copy(iconSharp = v) } }, 2,
            hint = if (s.uiIcons == UiIcons.SENTINEL) "SENTINEL'S ICONS KEEP THEIR OWN CORNERS" else null)
        OptionGroup("LINE", choices(s.iconWeight, 1.5f to "THIN", 2f to "REGULAR", 2.5f to "BOLD") { v -> onUpdate { it.copy(iconWeight = v) } }, 3)
    }
    Group("YOUR OWN") { SettingRow("YOUR OWN ICON SETS ARE ON THE WAY · THEY WILL SIT HERE, NEXT TO KEYLINE") { RowLabel("CUSTOM SETS") } }
}

/** The icons as they look right now: readout badges and a handful from around the HUD. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IconSample() {
    val t = LocalTokens.current
    Column(Modifier.fillMaxWidth().card(t.panel, t.line(.14f), true, true).padding(14.dp, Gap.M).testTag("iconSample"), verticalArrangement = Arrangement.spacedBy(Gap.M)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Gap.S)) {
            listOf(Lucide.BATTERY_CHARGING, Lucide.BELL_DOT, Lucide.ATMOS, Lucide.STEPS).forEach {
                Box(Modifier.size(28.dp).background(t.fg, RoundedCornerShape(6.dp)), Alignment.Center) { LineIcon(it, size = 18.dp, color = t.bg, stroke = 2f) }
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(Gap.M)) {
            sampleIcons.forEach { LineIcon(it, size = 22.dp, stroke = 2f) }
        }
    }
}

private val sampleIcons = listOf(Lucide.DISPLAY, Lucide.PALETTE, Lucide.CLOCK, Lucide.HOME, Lucide.GAUGE, Lucide.DOCK, Lucide.SEARCH, Lucide.FILTER,
    Lucide.CALENDAR, Lucide.COMPASS, Lucide.SUN, Lucide.MOON, Lucide.RAIN, Lucide.WIFI, Lucide.USER, Lucide.SHIELD)

/** One tile per style, each drawing the same icon its own way; Keyline's art is read once for all of them. */
@Composable
private fun StyleTiles(s: Settings, onUpdate: Update) {
    val t = LocalTokens.current; val look = LocalIconLook.current; val ctx = LocalContext.current
    val pack by produceState(look.pack ?: IconPack.loaded) { if (value == null) value = withContext(Dispatchers.IO) { runCatching { IconPack.keyline(ctx) }.getOrNull() } }
    val shape = RoundedCornerShape(6.dp)
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
        UiIcons.entries.forEach { style ->
            val on = s.uiIcons == style
            HudButton({ onUpdate { it.copy(uiIcons = style) } }, Modifier.weight(1f).height(72.dp).clip(shape).background(if (on) t.fg else t.line(.04f)).border(1.dp, t.line(.16f), shape)
                .testTag("icons_${style.name}"), label = "${style.label} icons") {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CompositionLocalProvider(LocalIconLook provides look.copy(style = style, pack = pack)) {
                        LineIcon(Lucide.PALETTE, size = 22.dp, color = if (on) t.bg else t.fg, stroke = 2f)
                    }
                    HudText(style.label, size = 7.sp, color = if (on) t.bg else t.dim, spacing = 0.1.em, maxLines = 1)
                }
            }
        }
    }
}

/** PALETTE: the colors of the whole HUD, built-in or your own, and the accent. */
@Composable
private fun PaletteSection(s: Settings, onUpdate: Update, onEditPalette: (MyPalette, Boolean) -> Unit) =
    Section("02", "PALETTE", "THE COLORS OF THE WHOLE HUD · BUILT-IN OR YOUR OWN") {
        Group("IN USE") {
            InUse(s)
            ToggleRow(MATERIAL_YOU, s.palette == MATERIAL_YOU, hint = "THE HUD TAKES YOUR WALLPAPER'S COLORS, AND CHANGES WITH THEM") { on ->
                onUpdate { it.copy(palette = if (on) MATERIAL_YOU else "") }
            }
            ToggleRow("TWO ACCENTS", s.twoAccents, hint = "THE SECOND COLORS MARKERS AND BARS THAT FILL UP · EACH PALETTE BRINGS ITS OWN PAIR") { v ->
                onUpdate { it.copy(twoAccents = v) }
            }
            if (s.twoAccents) paletteFor(s)?.let { SecondPicker(it, s, onUpdate) }
        }
        // starred ones first, built-in or yours, each kept in its own list too
        Group("FAVORITES · ${favorites(s).size}") {
            val favs = favorites(s)
            if (favs.isEmpty()) SettingRow { Row(horizontalArrangement = Arrangement.spacedBy(Gap.M), verticalAlignment = Alignment.CenterVertically) {
                LineIcon(Lucide.STAR, size = 16.dp, color = LocalTokens.current.dim)
                Note("STAR A PALETTE BELOW TO KEEP IT HERE, AND IN QUICK CONFIG")
            } }
            favs.forEach { f ->
                Palettes.firstOrNull { it.name == f.key }?.let { PaletteRow(it, s, onUpdate, "fav_palette_") }
                    ?: s.myPalettes.firstOrNull { it.key == f.key }?.let { MyRow(it, s, onUpdate, onEditPalette, "fav_my_") }
            }
        }
        Group("YOURS") { MyPaletteList(s, onUpdate, onEditPalette) }
        Group("BUILT-IN · ${Palettes.size}") { Palettes.forEach { PaletteRow(it, s, onUpdate) } }
        Group("CUSTOM ACCENT") { CustomAccent(s, onUpdate) }
    }

/** The palette worn now, drawn in the colors on screen, with the name of its accent. */
@Composable
private fun InUse(s: Settings) {
    val t = LocalTokens.current
    val mine = s.myPalettes.firstOrNull { it.key == s.palette }
    val built = Palettes.firstOrNull { it.name == s.palette } ?: Palettes.first().takeIf { s.palette.isEmpty() }
    val accent = built?.colors?.firstOrNull { it.second == s.accent }?.first ?: "CUSTOM"
    SettingRow("SENTINEL CHANGES ONLY THE ACCENT · THE OTHERS REPAINT THE WHOLE HUD, IN DARK AND LIGHT") {
        Row(horizontalArrangement = Arrangement.spacedBy(Gap.M), verticalAlignment = Alignment.CenterVertically) {
            Tile(t.bg, t.fg, LocalAccent.current, 48.dp, LocalAccent2.current)
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    HudText(mine?.name ?: if (s.palette == MATERIAL_YOU) MATERIAL_YOU else built?.name ?: s.palette, Modifier.weight(1f, fill = false), size = 13.sp, display = true, spacing = 0.04.em)
                    if (mine != null || built != null) SourceTags(built?.name ?: "", custom = mine != null)
                }
                val second = built?.takeIf { s.twoAccents }?.let { p -> (s.accent2 ?: pairFor(p, s.accent)).let { c -> p.colors.firstOrNull { it.second == c }?.first } }
                Note(if (s.palette == MATERIAL_YOU) "FOLLOWS YOUR WALLPAPER COLORS" else if (mine != null) "MADE BY YOU" else "ACCENT · $accent" + (second?.let { " + $it" } ?: ""))
            }
        }
    }
}

/** A palette in small: its background with "Aa" in its text color, and its accent along the foot, split with the [second] one. */
@Composable
internal fun Tile(bg: Color, fg: Color, accent: Color, size: Dp = 36.dp, second: Color? = null) {
    val shape = RoundedCornerShape(5.dp)
    Box(Modifier.size(size).clip(shape).background(bg).border(1.dp, LocalTokens.current.line(.16f), shape), Alignment.Center) {
        HudText("Aa", size = (size.value * .36f).sp, color = fg, display = true, spacing = 0.em)
        Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(size / 8)) {
            Box(Modifier.weight(1f).fillMaxHeight().background(accent))
            second?.let { Box(Modifier.weight(1f).fillMaxHeight().background(it)) }
        }
    }
}

/** With TWO ACCENTS on: the second one, picked from the palette worn; it starts as the palette's own pair. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SecondPicker(p: Palette, s: Settings, onUpdate: Update) {
    val now = s.accent2 ?: pairFor(p, s.accent)
    SettingRow("PICKING A FIRST ACCENT BRINGS ITS PAIR BACK") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RowLabel("SECOND", Modifier.weight(1f))
            Picked(p.colors.firstOrNull { it.second == now }?.first ?: "CUSTOM")
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            p.colors.filter { it.second != s.accent }.forEach { (name, c) -> Swatch(c, c == now, "Second accent $name") { onUpdate { it.copy(accent2 = c) } } }
        }
    }
}

/** A color to tap; the one in use is ringed. */
@Composable
private fun Swatch(c: Long, on: Boolean, label: String, pick: () -> Unit) {
    val t = LocalTokens.current
    HudButton(pick, Modifier.size(30.dp).then(if (on) Modifier.border(2.dp, t.fg, RoundedCornerShape(6.dp)).padding(4.dp) else Modifier)
        .clip(RoundedCornerShape(4.dp)).background(Color(c or 0xFF000000)), label = label) {}
}

/** A row of the palette lists: its hairline on top, and an accent bar down the left when it is the one in use. */
private fun Modifier.listRow(line: Color, mark: Color?) = drawBehind {
    drawRect(line, size = Size(size.width, 1.dp.toPx()))
    mark?.let { drawRect(it, Offset(0f, 10.dp.toPx()), Size(3.dp.toPx(), size.height - 20.dp.toPx())) }
}

/** One built-in palette: a row that folds open on all of its own accents. The one in use starts open. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PaletteRow(p: Palette, s: Settings, onUpdate: Update, tag: String = "palette_") {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val inUse = s.palette == (if (p.dark == null) "" else p.name)
    var open by rememberSaveable(p.name) { mutableStateOf(inUse) }
    val surface = p.dark ?: DarkTokens
    Column(Modifier.fillMaxWidth().listRow(t.line(.08f), accent.takeIf { inUse })) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            HudButton({ open = !open }, Modifier.weight(1f).testTag("$tag${p.name}"), label = "${if (open) "Close" else "Open"} ${p.name}") {
                Row(Modifier.fillMaxWidth().padding(start = 14.dp, top = Gap.M, bottom = Gap.M), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                    val first = if (inUse) s.accent else p.colors.first().second
                    Tile(surface.bg, surface.fg, if (inUse) accent else Color(first), second = if (s.twoAccents) Color(if (inUse) s.accent2 ?: pairFor(p, first) else pairFor(p, first)) else null)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            HudText(p.name, Modifier.weight(1f, fill = false), size = 11.sp, display = true, spacing = 0.04.em); SourceTag("SENTINEL")
                        }
                        // NEW sits down here, so the name keeps its room beside SENTINEL
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            HudText(if (inUse) "IN USE · ${p.colors.firstOrNull { it.second == s.accent }?.first ?: "CUSTOM"}" else "${p.colors.size} ACCENTS · ${if (p.dark == null) "ACCENT ONLY" else "DARK + LIGHT"}",
                                Modifier.weight(1f, fill = false), size = 8.sp, color = t.dim, spacing = 0.14.em)
                            if (p.name in FreshPalettes) SourceTag("NEW")
                        }
                    }
                }
            }
            FavStar(p.name, p.name, s, onUpdate)
            LineIcon(if (open) Icons.UP else Icons.DOWN, Modifier.padding(end = 14.dp), size = 14.dp, color = t.dim)
        }
        // every accent of the palette as a swatch to tap; the one worn is ringed
        if (open) FlowRow(Modifier.padding(start = 62.dp, end = 14.dp, bottom = Gap.M), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            p.colors.forEach { (name, c) -> Swatch(c, inUse && s.accent == c, "${p.name} $name") { onUpdate { pick(it, p, c) } } }
        }
    }
}

/** YOURS: your own palettes, each to use with a tap or change with EDIT, and + NEW PALETTE. */
@Composable
private fun MyPaletteList(s: Settings, onUpdate: Update, onEdit: (MyPalette, Boolean) -> Unit) {
    val t = LocalTokens.current
    s.myPalettes.forEach { p -> MyRow(p, s, onUpdate, onEdit) }
    SettingRow {
        HudButton({ onEdit(NewPalette, true) }, Modifier.face(t).testTag("newPalette"), label = "Make a new palette") { HudText("+ NEW PALETTE", size = 10.sp, spacing = 0.2.em) }
    }
}

/** One of your palettes: tap to wear it, star it, or EDIT it. */
@Composable
private fun MyRow(p: MyPalette, s: Settings, onUpdate: Update, onEdit: (MyPalette, Boolean) -> Unit, tag: String = "my_") {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val inUse = s.palette == p.key
    Row(Modifier.fillMaxWidth().listRow(t.line(.08f), accent.takeIf { inUse }), verticalAlignment = Alignment.CenterVertically) {
        HudButton({ onUpdate { it.copy(palette = p.key, accent = p.dark.accent) } }, Modifier.weight(1f).testTag("$tag${p.name}"), label = "Use ${p.name}") {
            Row(Modifier.fillMaxWidth().padding(start = 14.dp, top = Gap.M, bottom = Gap.M), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                Tile(Color(p.dark.bg), Color(p.dark.text), Color(p.dark.accent))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        HudText(p.name, Modifier.weight(1f, fill = false), size = 11.sp, display = true, spacing = 0.04.em); SourceTags(p.name, custom = true)
                    }
                    HudText(if (inUse) "IN USE · MADE BY YOU" else "MADE BY YOU", size = 8.sp, color = t.dim, spacing = 0.14.em)
                }
            }
        }
        FavStar(p.key, p.name, s, onUpdate)
        HudButton({ onEdit(p, false) }, Modifier.padding(end = 14.dp).height(36.dp).border(1.dp, t.line(.3f), RoundedCornerShape(5.dp)), label = "Edit ${p.name}") {
            HudText("EDIT", Modifier.padding(horizontal = Gap.M), size = 10.sp, spacing = 0.15.em)
        }
    }
}

/** The star on a palette row: it keeps the palette in FAVORITES and in QUICK CONFIG. */
@Composable
private fun FavStar(key: String, name: String, s: Settings, onUpdate: Update) {
    val on = key in s.favPalettes
    HudButton({ onUpdate { it.copy(favPalettes = starred(it.favPalettes, key)) } }, Modifier.size(44.dp).testTag("star_$key"), label = if (on) "Unstar $name" else "Star $name") {
        LineIcon(Lucide.STAR, size = 17.dp, color = if (on) LocalAccent.current else LocalTokens.current.dim, fill = on)
    }
}

@Composable
private fun CustomAccent(s: Settings, onUpdate: Update) {
    val t = LocalTokens.current
    var draft by remember(s.accent) { mutableStateOf("#%06X".format(s.accent and 0xFFFFFF)) }
    var invalid by remember { mutableStateOf(false) }
    val low = contrast(LocalAccent.current, t.bg) < 3.0
    val note = when {
        invalid -> "INVALID // USE #RRGGBB"
        low -> "LOW CONTRAST ON THIS THEME // HARD TO READ"
        else -> "ANY COLOR AS THE ACCENT, ON SENTINEL'S OWN BLACK AND WHITE"
    }
    SettingRow(note) {
        Row(horizontalArrangement = Arrangement.spacedBy(Gap.S), verticalAlignment = Alignment.Bottom) {
            Field("HEX CODE", draft, "hexField", Modifier.weight(1f)) { draft = it.uppercase().take(7); invalid = false }
            OptionButton(Opt("APPLY", true) {
                val c = parseHex(draft)
                if (c == null) invalid = true else onUpdate { it.copy(accent = c, palette = "") }
            }, Modifier.width(84.dp))
        }
    }
}

@Composable
internal fun Field(label: String, value: String, tag: String, modifier: Modifier = Modifier, hint: String? = null, onChange: (String) -> Unit) {
    val t = LocalTokens.current
    // in a settings group the field is a rounded well; on its own it keeps the underline
    val well = LocalSeat.current != Seat.ALONE; val shape = RoundedCornerShape(5.dp)
    // typing edits local text right away; the saved value only replaces it when it changes from elsewhere (e.g. reset)
    var text by remember { mutableStateOf(value) }
    LaunchedEffect(value) { if (!value.equals(text, ignoreCase = true)) text = value }
    SettingRow(hint, modifier, gap = if (well) Gap.S else 2.dp) {
        RowLabel(label)
        BasicTextField(text, { text = it; onChange(it) },
            Modifier.fillMaxWidth().then(if (well) Modifier.height(44.dp).clip(shape).background(t.line(.04f)).border(1.dp, t.line(.16f), shape).padding(horizontal = Gap.M) else Modifier.height(32.dp)).testTag(tag),
            singleLine = true, textStyle = TextStyle(color = t.fg, fontSize = 15.sp, letterSpacing = 0.15.em, fontFamily = LocalTextFont.current),
            cursorBrush = SolidColor(t.fg), keyboardOptions = KeyboardOptions(KeyboardCapitalization.Characters),
            decorationBox = { f ->
                Box(Modifier.fillMaxSize(), Alignment.CenterStart) {
                    f()
                    if (!well) Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(1.dp).background(t.line(.35f)))
                }
            })
    }
}

/** Everything the launcher may ask Android for, in one place, each with its reason. */
data class Grants(
    val isHome: Boolean = true, val home: () -> Unit = {}, val notifications: () -> Unit = {},
    val lock: () -> Unit = {}, val calendar: () -> Unit = {}, val phone: () -> Unit = {}, val location: () -> Unit = {}, val microphone: () -> Unit = {},
    val usage: () -> Unit = {}, val alerts: () -> Unit = {}, val steps: () -> Unit = {},
)

@Composable
private fun AccessSection(access: Access, g: Grants) = Section("19", "ACCESS", "ONLY WHAT SENTINEL NEEDS · EACH ONE UNLOCKS ONE FEATURE") {
    @Composable fun row(name: String, why: String, granted: Boolean, grant: () -> Unit) = SettingRow(why) {
        Row(horizontalArrangement = Arrangement.spacedBy(Gap.S), verticalAlignment = Alignment.CenterVertically) {
            RowLabel(name, Modifier.weight(1f))
            OptionButton(Opt(if (granted) "ACTIVE" else "GRANT", !granted, onClick = grant), Modifier.width(96.dp))
        }
    }
    Group("PERMISSIONS") {
        row("HOME APP", "MAKES SENTINEL YOUR HOME SCREEN", g.isHome, g.home)
        row("NOTIFICATION ACCESS", "SIGNALS PANEL, NOTIF COUNT AND RED DOTS", access.notifications, g.notifications)
        row("SCREEN LOCK", "LOCK GESTURE · ACCESSIBILITY SERVICE THAT READS NOTHING", access.lock, g.lock)
        row("CALENDAR", "NEXT EVENT IN THE NEXT READOUT", access.calendar, g.calendar)
        row("LOCATION", "WEATHER FOR WHERE YOU ARE · ROUGH AREA ONLY · NOT NEEDED IF YOU TYPE A CITY IN ATMOS", access.location, g.location)
        row("MICROPHONE", "LIVE VISUALIZER ONLY · READS THE LEVELS OF THE MUSIC PLAYING, RECORDS NOTHING", access.microphone, g.microphone)
        row("MOBILE NETWORK", "5G / LTE IN THE NET READOUT · WITHOUT IT, MOBILE DATA SHOWS AS MOBILE", access.phone, g.phone)
        row("USAGE ACCESS", "DATA READOUT · HOW MUCH MOBILE DATA WAS USED, NOTHING ELSE", access.usage, g.usage)
        row("ALERTS", "CHARGE ALERT AND RAIN SOON · SENTINEL'S OWN QUIET NOTIFICATIONS", access.alerts, g.alerts)
        row("PHYSICAL ACTIVITY", "STEPS READOUT · ANDROID'S STEP COUNTER, KEPT ON THE PHONE", access.steps, g.steps)
    }
    Note("IF A SWITCH IS GREYED OUT: APP INFO › ⋮ › ALLOW RESTRICTED SETTINGS", color = LocalTokens.current.mute)
}

/** What the BACKUP section shows and does; the activity supplies the folder and file pickers. */
data class BackupUi(
    val folder: String? = null, val files: List<Pair<String, Uri>> = emptyList(),
    val pickFolder: () -> Unit = {}, val export: () -> Unit = {}, val restore: (Uri) -> Unit = {}, val importFile: () -> Unit = {},
)

@Composable
private fun BackupSection(b: BackupUi, s: Settings, onUpdate: Update) = Section("18", "BACKUP", "EXPORT EVERYTHING TO A ZIP · RESTORE IT HERE OR ON ANOTHER PHONE · OR SHARE YOUR LOOK AS A CODE") {
    val t = LocalTokens.current; val accent = LocalAccent.current
    Group("EVERYTHING") {
        SettingRow {
            Row(horizontalArrangement = Arrangement.spacedBy(Gap.S), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) { RowLabel("FOLDER"); Note(b.folder ?: "NONE PICKED YET") }
                OptionButton(Opt(if (b.folder == null) "PICK" else "CHANGE", b.folder == null, onClick = b.pickFolder), Modifier.width(96.dp))
            }
        }
        SettingRow("A BACKUP HOLDS EVERY SETTING, THE DOCK, RENAMES, HIDDEN APPS, PICKED ICONS, YOUR WALLPAPER AND FONT · APPS MATCH BY PACKAGE ON ANOTHER PHONE") {
            HudButton(if (b.folder == null) b.pickFolder else b.export, Modifier.face(t, solid = true), label = "Export a backup") { HudText("EXPORT BACKUP", size = 10.sp, color = t.bg, spacing = 0.25.em) }
            HudButton(b.importFile, Modifier.face(t), label = "Restore from a file") { HudText("RESTORE FROM ANOTHER FILE", size = 10.sp, spacing = 0.2.em) }
        }
        if (b.files.isNotEmpty()) SettingRow {
            RowLabel("IN THE FOLDER · TAP RESTORE TWICE")
            b.files.take(6).forEach { (name, uri) ->
                var armed by remember(name) { mutableStateOf(false) }
                LaunchedEffect(armed) { if (armed) { delay(3000); armed = false } }
                Row(horizontalArrangement = Arrangement.spacedBy(Gap.S), verticalAlignment = Alignment.CenterVertically) {
                    HudText(name.removeSuffix(".zip"), Modifier.weight(1f), size = 11.sp, spacing = 0.08.em)
                    HudButton({ if (armed) b.restore(uri) else armed = true }, Modifier.width(110.dp).height(40.dp).border(1.dp, if (armed) accent else t.line(.3f), RoundedCornerShape(5.dp))) {
                        HudText(if (armed) "SURE?" else "RESTORE", size = 10.sp, color = if (armed) accent else t.fg, spacing = 0.2.em)
                    }
                }
            }
        }
    }
    Group("YOUR LOOK AS A CODE") { ThemeCodeGroup(s, onUpdate) }
}

/** THEME CODE: the look as a short code to copy, and a code from someone else to paste; apps and layout stay as they are. */
@Composable
private fun ThemeCodeGroup(s: Settings, onUpdate: Update) {
    val t = LocalTokens.current; val clipboard = LocalClipboardManager.current
    var note by remember { mutableStateOf<String?>(null) }
    SettingRow(note ?: "FACE, COLORS, TYPE AND WALLPAPER · YOUR APPS AND LAYOUT STAY") {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
            HudButton({ clipboard.setText(AnnotatedString(themeCode(s))); note = "COPIED · PASTE IT ANYWHERE TO SHARE YOUR LOOK" },
                Modifier.weight(1f).face(t, solid = true).testTag("copyTheme"), label = "Copy your theme code") { HudText("COPY CODE", size = 10.sp, color = t.bg, spacing = 0.2.em) }
            HudButton({
                val worn = clipboard.getText()?.text?.let { applyThemeCode(s, it) }
                if (worn != null) { onUpdate { worn }; note = "THEME APPLIED · YOUR APPS AND LAYOUT STAY" } else note = "NO THEME CODE ON THE CLIPBOARD · COPY ONE FIRST"
            }, Modifier.weight(1f).face(t).testTag("pasteTheme"), label = "Paste a theme code") { HudText("PASTE CODE", size = 10.sp, spacing = 0.2.em) }
        }
        HudButton({ ShareSetup.wanted.value = true }, Modifier.fillMaxWidth().height(44.dp).brackets(t.fg).testTag("shareSetup"), label = "Share a picture of your home screen with the theme code") {
            HudText("SHARE MY SETUP · PICTURE + CODE ›", size = 10.sp, spacing = 0.2.em)
        }
    }
}

/** A few made-up signals that follow the switches below, so each one shows what it changes. */
@Composable
private fun SignalsSample(s: Settings) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val all = listOf(Triple("CHAT", "ANA", "are we still on for tonight?"), Triple("CHAT", "LEO", "sent a photo"), Triple("MAIL", "GITHUB", "CI passed on v1.2"))
    val shown = if (!s.groupSignals) all else all.groupBy { it.first }.map { (app, g) ->
        Triple(app, if (g.size > 1) "$app · ${g.size}" else g[0].second, g.joinToString(" · ") { "${it.second}: ${it.third}" })
    }
    Box(Modifier.fillMaxWidth().card(t.panel, t.line(.14f), true, true).padding(14.dp, Gap.M).testTag("signalsSample")) {
        Column(Modifier.alpha(if (s.silent) .2f else 1f), verticalArrangement = Arrangement.spacedBy(Gap.M)) {
            shown.forEach { (app, who, what) ->
                Row(horizontalArrangement = Arrangement.spacedBy(Gap.M), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(30.dp)) {
                        Box(Modifier.fillMaxSize().border(1.dp, t.line(.25f), RoundedCornerShape(5.dp)), Alignment.Center) { HudText(app.take(1), size = 12.sp, display = true) }
                        if (s.badges) Box(Modifier.align(Alignment.TopEnd).offset(3.dp, (-3).dp).size(7.dp).clip(CircleShape).background(accent))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        HudText(who, size = 10.sp, spacing = 0.16.em)
                        HudText(if (s.previews) what else "NEW · OPEN TO READ", size = 9.sp, color = t.dim, spacing = 0.06.em)
                    }
                    HudText("2M", size = 9.sp, color = t.mute)
                }
            }
        }
        if (s.silent) Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            HudText("SILENT RUN", size = 13.sp, display = true, spacing = 0.06.em)
            Caption("SIGNALS AND BADGES HIDDEN")
        }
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
    if (s.media == MediaMode.OFF) Note("THE MEDIA PLAYER IS OFF IN HOME (08) · TURN IT ON TO SEE THIS WHILE MUSIC PLAYS")
    ToggleRow("SHOW", s.viz) { v -> onUpdate { it.copy(viz = v) } }
    if (!s.viz) return
    OptionGroup("STYLE", choices(s.vizStyle, *VizStyle.entries.map { it to it.name }.toTypedArray()) { v -> onUpdate { it.copy(vizStyle = v) } }, 3)
    OptionGroup("SOURCE", choices(s.vizSource, VizSource.BEAT to "BEAT", VizSource.LIVE to "LIVE AUDIO") { v ->
        if (v == VizSource.LIVE && !micGranted) askMic()
        onUpdate { it.copy(vizSource = v) }
    }, 2)
    if (s.vizSource == VizSource.LIVE) HudText(if (micGranted) "LIVE · REACTS TO THE SOUND ITSELF" else "LIVE NEEDS MICROPHONE ACCESS (19) · UNTIL THEN IT FOLLOWS THE BEAT",
        size = 10.sp, color = t.dim, spacing = 0.08.em, maxLines = 2)
    Pair2({ OptionGroup("BARS", choices(s.vizBands, 12 to "12", 24 to "24", 48 to "48") { v -> onUpdate { it.copy(vizBands = v) } }, 3, it) },
        { OptionGroup("SENSITIVITY", choices(s.vizGain, VizGain.LOW to "LOW", VizGain.MID to "MID", VizGain.HIGH to "HIGH") { v -> onUpdate { it.copy(vizGain = v) } }, 3, it) })
    OptionGroup("COLOR", choices(s.vizColor, VizColor.ACCENT to "ACCENT", VizColor.TEXT to "TEXT", VizColor.DUAL to "TEXT + ACCENT PEAKS") { v -> onUpdate { it.copy(vizColor = v) } }, 3)
}
