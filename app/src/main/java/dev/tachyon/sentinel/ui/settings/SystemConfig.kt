package dev.tachyon.sentinel.ui.settings

import dev.tachyon.sentinel.ui.softPanel
import dev.tachyon.sentinel.ui.LitIcon
import dev.tachyon.sentinel.data.ReadoutStyle
import dev.tachyon.sentinel.ui.picked
import dev.tachyon.sentinel.ui.onPicked

import dev.tachyon.sentinel.data.IconShape
import dev.tachyon.sentinel.ui.FavMark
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
import dev.tachyon.sentinel.data.dockKeys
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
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
import dev.tachyon.sentinel.ui.theme.isTwoPane
import dev.tachyon.sentinel.ui.theme.settingsRailFraction
import dev.tachyon.sentinel.ui.theme.windowWidthDp
import dev.tachyon.sentinel.ui.home.LocalAppIcon
import dev.tachyon.sentinel.ui.home.AppIcon
import androidx.compose.foundation.layout.RowScope
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Path
import androidx.compose.foundation.Canvas
import dev.tachyon.sentinel.ui.theme.Tokens
import dev.tachyon.sentinel.ui.theme.LightTokens
import dev.tachyon.sentinel.ui.theme.BrandBoards
import dev.tachyon.sentinel.ui.theme.secondAccent
import dev.tachyon.sentinel.ui.theme.effectiveAccent
import dev.tachyon.sentinel.ui.theme.tokensFor
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.graphics.luminance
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
import dev.tachyon.sentinel.ui.sheets.DockLook
import dev.tachyon.sentinel.ui.sheets.DockApps
import dev.tachyon.sentinel.data.indexNow

private val actions = mapOf(Action.INDEX to "INDEX", Action.SIGNALS to "SIGNALS", Action.LOCK to "LOCK", Action.QUICK to "QUICK CFG", Action.FULL to "FULL CFG", Action.SILENT to "SILENT RUN", Action.SEARCH to "SEARCH", Action.NOTE to "SIGNALS NOTE", Action.FOCUS to "FOCUS MODE", Action.WEATHER to "WEATHER PAGE", Action.MONTH to "MONTH", Action.AGENDA to "AGENDA", Action.SYSTEM to "SYSTEM", Action.CHECKUP to "CHECKUP", Action.NONE to "NONE")

/** The full SYSTEM CONFIG page: sections 01–21 in four groups, each opening on its own page. */
@Composable
fun SystemConfig(
    s: Settings, apps: List<AppEntry>, onUpdate: Update, onClose: () -> Unit,
    onPickFont: () -> Unit = {}, onPickWallpaper: () -> Unit = {}, onDeleteWallpaper: () -> Unit = {}, customFont: File? = null, wallpaperName: String? = null, wallpaperFile: File? = null, access: Access = Access(), grants: Grants = Grants(), backup: BackupUi = BackupUi(),
    startAt: String? = null, startSearch: String = "", onCheckup: () -> Unit = {}, onFocus: () -> Unit = {},
) {
    val t = LocalTokens.current
    var walls by rememberSaveable { mutableStateOf(false) }
    if (walls) return WallpaperPicker(s, onUpdate, onPickWallpaper, wallpaperFile, wallpaperName, onDeleteWallpaper) { walls = false }
    var fonts by rememberSaveable { mutableStateOf(false) }
    var looks by rememberSaveable { mutableStateOf(startAt == "APPEARANCE") }
    if (looks) return AppearancePage(s, apps, onUpdate) { looks = false }
    var viz by rememberSaveable { mutableStateOf(false) }
    if (viz) return VisualizerPicker(s, onUpdate, access.microphone, grants.microphone) { viz = false }
    if (fonts) return FontPicker(s, onUpdate, onPickFont, customFont) { fonts = false }
    // the palette editor: a palette of yours to change, or a new one
    var editing by remember { mutableStateOf<Pair<MyPalette, Boolean>?>(null) }
    editing?.let { (p, new) -> return PaletteEditor(p, new, onUpdate) { editing = null } }
    // the open section, or null for the list; back closes the section first
    // SEARCH can open a section, or the list already searching
    var open by rememberSaveable { mutableStateOf(startAt?.takeIf { it != "APPEARANCE" }) }
    BackHandler(open != null) { open = null }
    var search by rememberSaveable { mutableStateOf(startSearch) }
    val list = rememberLazyListState(); val page = remember(open) { LazyListState() }
    // Every section of SYSTEM CONFIG: each draws its row in the list or its page when open.
    val sectionItems: LazyListScope.() -> Unit = {
        item { Display(s, onUpdate) }
        item { PaletteSection(s, onUpdate) { p, new -> editing = p to new } }
        item {
            Section("03", "CHRONO", "CLOCK FACE AND TIME FORMAT") { ChronoPage(s, onUpdate) }
        }
        item {
            // the typefaces and the wallpapers have pages of their own, so their rows open those straight away
            Section("04", "TYPEFACE", "IN USE · ${fontLabel(s.font)} · ${fontLabel(s.body)}", onOpen = { fonts = true })
        }
        item { IconsSection(s, apps, onUpdate) }
        item {
            Section("06", "WALLPAPER", "IN USE · ${s.wallpaper.name}", onOpen = { walls = true })
        }
        item {
            // the home and INDEX styles have a page of their own, like the typefaces
            val pt = dev.tachyon.sentinel.ui.theme.LocalPt.current
            Section("07", "APPEARANCE", if (pt) "EM USO · INÍCIO ${s.homeStyle.name} · ARSENAL ${s.indexNow.name}" else "IN USE · ${s.homeStyle.name} HOME · ${s.indexNow.name} INDEX", onOpen = { looks = true })
        }
        item {
            Section("08", "ATMOS", "WEATHER ON THE HOME SCREEN · OPEN-METEO") { AtmosPage(s, onUpdate, access, grants) }
        }
        item {
            Section("09", "HOME", "WHAT THE HOME SCREEN SHOWS · SETTINGS SIT AT THE END OF THE INDEX") { HomePage(s, onUpdate) }
        }
        item {
            Section("10", "READOUTS", "THE THREE SLOTS UNDER THE CLOCK") {
                ReadoutPicker(s, access, grants, onUpdate)
                Group("LOOK") {
                    OptionGroup("SHOW", choices(s.dayLine, false to "READOUTS", true to "DAY LINE") { v -> onUpdate { it.copy(dayLine = v) } }, 2, hint = if (s.dayLine) "TODAY'S EVENTS FROM 06:00 TO MIDNIGHT · TAP ONE" else null)
                    OptionGroup("STYLE", choices(s.readoutStyle, ReadoutStyle.TILES to "TILES", ReadoutStyle.LINES to "LINES", ReadoutStyle.PILLS to "PILLS", ReadoutStyle.RINGS to "RINGS") { v -> onUpdate { it.copy(readoutStyle = v) } },
                        4, hint = "TILES AS BEFORE · LINES ARE QUIET TEXT · PILLS ARE COMPACT · RINGS FILL AS THE VALUE GROWS")
                    ToggleRow("ICONS", s.readoutIcons, hint = "A SMALL BADGE ON EACH READOUT'S LINE · TAP A READOUT ON HOME FOR ITS DETAILS") { v -> onUpdate { it.copy(readoutIcons = v) } }
                }
                if (Readout.COUNT in s.slots) Group("COUNTDOWN") {
                    Field("NAME", s.countName, "countName") { v -> onUpdate { st -> st.copy(countName = v.take(16)) } }
                    Field("DATE", s.countDate, "countDate", hint = "YYYY-MM-DD") { v -> onUpdate { st -> st.copy(countDate = v.take(10)) } }
                }
                Group("LIMITS") {
                    if (Readout.DATA in s.slots) OptionGroup("DATA · MONTHLY LIMIT", choices(s.dataLimit, 0 to "NONE", 2 to "2 GB", 5 to "5 GB", 10 to "10 GB", 20 to "20 GB", 50 to "50 GB") { v -> onUpdate { it.copy(dataLimit = v) } }, 3,
                        hint = if (access.usage) null else "NEEDS USAGE ACCESS (20) · IT ONLY READS HOW MUCH MOBILE DATA WAS USED")
                    OptionGroup("CHARGE ALERT", choices(s.chargeAlert, 0 to "OFF", 80 to "80%", 85 to "85%", 90 to "90%", 100 to "FULL") { v ->
                        if (v > 0 && !access.alerts) grants.alerts()
                        onUpdate { it.copy(chargeAlert = v) }
                    }, 5, hint = "A QUIET NOTIFICATION WHEN CHARGING REACHES IT")
                }
            }
        }
        item {
            Section("11", "DOCK", "UP TO $MAX_DOCK APPS · REMOVING ONE KEEPS IT AS A FAVORITE") {
                Group("IN THE DOCK") { DockApps(s, apps, onUpdate) }
                Group("LOOK") { DockLook(s, apps, onUpdate) }
            }
        }
        item {
            Section("12", "VISUALIZER", "IN USE · ${s.playerLook.name} · ${if (s.viz) s.vizStyle.name else "NO LEVELS"}", onOpen = { viz = true })
        }
        item {
            Section("13", "GESTURES", "WHAT EACH MOVE ON THE HOME SCREEN DOES") {
                Group("ON HOME") {
                    GestureCards(listOf(
                        GestureSpec("SWIPE UP", Move.UP, s.swipeUp, listOf(Action.INDEX, Action.SIGNALS, Action.NONE)) { st, a -> st.copy(swipeUp = a) },
                        GestureSpec("SWIPE DOWN", Move.DOWN, s.swipeDown, listOf(Action.SIGNALS, Action.SEARCH, Action.INDEX, Action.NONE)) { st, a -> st.copy(swipeDown = a) },
                        GestureSpec("SWIPE RIGHT", Move.RIGHT, s.swipeRight, listOf(Action.WEATHER, Action.MONTH, Action.AGENDA, Action.SYSTEM, Action.CHECKUP, Action.NONE)) { st, a -> st.copy(swipeRight = a, swipeLeft = if (a != Action.NONE && st.swipeLeft == a) Action.NONE else st.swipeLeft) },
                        GestureSpec("SWIPE LEFT", Move.LEFT, s.swipeLeft, listOf(Action.MONTH, Action.WEATHER, Action.AGENDA, Action.SYSTEM, Action.CHECKUP, Action.NONE)) { st, a -> st.copy(swipeLeft = a, swipeRight = if (a != Action.NONE && st.swipeRight == a) Action.NONE else st.swipeRight) },
                        GestureSpec("DOUBLE-TAP", Move.DOUBLE_TAP, s.doubleTap, listOf(Action.SIGNALS, Action.QUICK, Action.SEARCH, Action.NOTE, Action.FOCUS, Action.NONE)) { st, a -> st.copy(doubleTap = a) },
                        GestureSpec("HOLD", Move.HOLD, s.hold, listOf(Action.QUICK, Action.FULL, Action.SEARCH, Action.NOTE, Action.FOCUS, Action.NONE)) { st, a -> st.copy(hold = a) },
                        GestureSpec("TWO-FINGER SWIPE DOWN", Move.TWO_DOWN, s.twoDown, listOf(Action.QUICK, Action.SILENT, Action.LOCK, Action.SIGNALS, Action.SEARCH, Action.NOTE, Action.FOCUS, Action.NONE)) { st, a -> st.copy(twoDown = a) },
                        GestureSpec("PINCH", Move.PINCH, s.pinch, listOf(Action.FULL, Action.INDEX, Action.LOCK, Action.SILENT, Action.NONE)) { st, a -> st.copy(pinch = a) },
                    ), actions, onUpdate)
                }
                Group("ON THE DOCK") {
                    GestureCards(listOf(
                        GestureSpec("DOCK SWIPE", Move.LEFT, s.dockSwipe, listOf(Action.NONE, Action.SEARCH, Action.SIGNALS, Action.QUICK, Action.FULL, Action.SILENT)) { st, a -> st.copy(dockSwipe = a) },
                    ), actions, onUpdate)
                }
            }
        }
        item {
            Section("14", "INDEX", "THE APP LIST AND ITS SEARCH") { IndexPage(s, apps, onUpdate) }
        }
        item {
            Section("15", "HIDDEN UNITS", "APPS KEPT OUT OF THE INDEX AND THE DOCK · ${s.hidden.size} HIDDEN") { HiddenPage(s, apps, onUpdate) }
        }
        item {
            Section("16", "SIGNALS", "NOTIFICATIONS ON HOME AND IN THE INDEX · NEEDS NOTIFICATION ACCESS (20)") { SignalsPage(s, apps, onUpdate) }
        }
        item {
            Section("17", "SYSTEM", "TAP FEEDBACK, START-UP AND SYSTEM BARS · CHECKUP · FOCUS MODE") {
                // CHECKUP: a health check for the phone, on a page of its own
                HudButton(onCheckup, Modifier.fillMaxWidth().testTag("openCheckupFromSettings"), label = "Open CHECKUP") {
                    Row(Modifier.fillMaxWidth().softPanel(20.dp).padding(14.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                        LitIcon(Lucide.SHIELD, 30.dp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            HudText("CHECKUP", size = 11.sp, spacing = 0.16.em)
                            HudText("BATTERY, STORAGE, TEMPERATURE AND SYSTEM", size = 8.sp, color = LocalTokens.current.dim, spacing = 0.12.em)
                        }
                        LineIcon(Icons.RIGHT, size = 14.dp, color = LocalTokens.current.dim)
                    }
                }
                // FOCUS MODE: the apps you pick stay open, the rest lock until the timer ends
                HudButton(onFocus, Modifier.fillMaxWidth().testTag("openFocus"), label = "Start FOCUS MODE") {
                    Row(Modifier.fillMaxWidth().softPanel(20.dp).padding(14.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                        LitIcon(Lucide.TIMER, 30.dp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            HudText("FOCUS MODE", size = 11.sp, spacing = 0.16.em)
                            HudText("PICK THE APPS YOU NEED · THE REST LOCK FOR A WHILE", size = 8.sp, color = LocalTokens.current.dim, spacing = 0.12.em)
                        }
                        LineIcon(Icons.RIGHT, size = 14.dp, color = LocalTokens.current.dim)
                    }
                }
                SystemPage(s, onUpdate)
            }
        }
        item {
            Section("18", "IDENTITY", "THE HEADER: NAME, SUBTITLE, STATUS · REPLAYS AND A CLEAN SLATE") { IdentityPage(s, onUpdate, onClose) }
        }
        item { Section("19", "BACKUP", "EXPORT EVERYTHING TO A ZIP · RESTORE IT HERE OR ON ANOTHER PHONE · OR SHARE YOUR LOOK AS A CODE") { BackupPage(backup, s, onUpdate) } }
        item { Section("20", "ACCESS", "ONLY WHAT SENTINEL NEEDS · EACH ONE TURNS ON ONE FEATURE") { AccessPage(access, grants) } }
        item { Section("21", "LANGUAGE", "THE LANGUAGE SENTINEL SPEAKS · AUTO FOLLOWS THE PHONE") { LanguagePage(s, onUpdate) } }
    }
    fun openTitle(title: String) { when (title) { "TYPEFACE" -> fonts = true; "WALLPAPER" -> walls = true; "APPEARANCE" -> looks = true; "VISUALIZER" -> viz = true; else -> open = title } }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // measured before safe drawing padding so the rail breakpoint matches home and the INDEX
        val screenWidthDp = windowWidthDp(maxWidth)
        val wide = isTwoPane(screenWidthDp)
        val keyboard = LocalSoftwareKeyboardController.current
        val well = RoundedCornerShape(6.dp)
        @Composable fun SearchBox() = BasicTextField(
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
        @Composable fun Header() = Row(Modifier.fillMaxWidth().padding(Gap.Page, Gap.L), Arrangement.spacedBy(Gap.L), Alignment.CenterVertically) {
            HudButton(onClose, Modifier.size(44.dp).brackets(t.fg), label = "Back to home") { LineIcon(Icons.LEFT) }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
                HudText("SYSTEM CONFIG", size = 18.sp, display = true, spacing = 0.08.em)
                Caption("BUILD ${dev.tachyon.sentinel.BuildConfig.VERSION_NAME} // CHANGES APPLY LIVE")
            }
        }
        Box(Modifier.fillMaxSize().background(t.bg).safeDrawingPadding().imePadding()) {
        if (wide) {
            val rail = settingsRailFraction(screenWidthDp)
            Row(Modifier.fillMaxSize()) {
                Column(Modifier.weight(rail).fillMaxHeight().testTag("settingsRail")) {
                    Header()
                    SearchBox()
                    CompositionLocalProvider(LocalSettingsSearch provides search, LocalSettingsNav provides SettingsNav(null) { open = it }) {
                        LazyColumn(Modifier.weight(1f), list, PaddingValues(start = Gap.Page, end = Gap.Page, bottom = Gap.Xl)) {
                            if (search.isBlank()) {
                                item { SectionTiles(s, apps, access, grants, backup.files.map { it.first }, columns = 1) { title -> openTitle(title) } }
                                item { CreatorCard() }
                            } else sectionItems.invoke(this)
                        }
                    }
                }
                Box(Modifier.width(1.dp).fillMaxHeight().background(t.line(.14f)))
                Column(Modifier.weight(1f - rail).fillMaxHeight()) {
                    val active = open
                    if (active == null) {
                        Box(Modifier.fillMaxSize(), Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Gap.S)) {
                                HudText("SELECT A SECTION", size = 13.sp, display = true, spacing = 0.14.em)
                                Caption("TAP A TILE ON THE LEFT")
                            }
                        }
                    } else {
                        if (active in livePreviewSections) SettingsLivePreview(s, apps)
                        CompositionLocalProvider(LocalSettingsSearch provides "", LocalSettingsNav provides SettingsNav(active) { open = it }) {
                            LazyColumn(Modifier.weight(1f), page, PaddingValues(start = Gap.Page, end = Gap.Page, bottom = Gap.Xl)) { sectionItems.invoke(this) }
                        }
                    }
                }
            }
        } else Column(Modifier.fillMaxSize()) {
            if (open == null) Header()
            if (open == null) SearchBox()
            if (open in livePreviewSections) SettingsLivePreview(s, apps)
            CompositionLocalProvider(LocalSettingsSearch provides search, LocalSettingsNav provides SettingsNav(open) { open = it }) {
                LazyColumn(Modifier.weight(1f), if (open == null) list else page, PaddingValues(start = Gap.Page, end = Gap.Page, bottom = Gap.Xl)) {
                    if (open == null && search.isBlank()) item {
                        SectionTiles(s, apps, access, grants, backup.files.map { it.first }) { title -> openTitle(title) }
                    }
                    sectionItems.invoke(this)
                    if (open == null) item { CreatorCard() }
                }
            }
        }
        }
    }
}

@Composable
private fun Display(s: Settings, onUpdate: Update) =
    Section("01", "DISPLAY", "THEME, NIGHT MODE AND MOTION") { DisplayPage(s, onUpdate) }

/** ICONS: a little home in your icons on top, with corners and line at its foot; then app icon color as tiles and the HUD's styles as cards. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IconsSection(s: Settings, apps: List<AppEntry>, onUpdate: Update) = Section("05", "ICONS", "YOUR APPS' ICONS AND THE HUD'S OWN · IN USE · ${s.uiIcons.label}") {
    val ctx = LocalContext.current; val load = LocalAppIcon.current
    val keys = remember(apps, s.dockKeys) { (s.dockKeys + apps.map { it.key }).distinct().filter { k -> apps.any { it.key == k } }.take(5) }
    IconsHome(s, keys, onUpdate)
    Caption(listOfNotNull(s.uiIcons.label, (if (s.iconSharp) "SHARP" else "ROUNDED").takeIf { s.uiIcons != UiIcons.SENTINEL && !s.uiIcons.core },
        "${lineName(s.iconWeight)} LINE", "APPS ${iconColorName(s.iconStyle)}").joinToString(" · "), Modifier.align(Alignment.CenterHorizontally))
    Group("APP ICONS") {
        SettingRow("THEMED FOLLOWS YOUR PALETTE · APPS WITH A MONOCHROME ICON SHOW IT IN YOUR ACCENT".takeIf { s.iconStyle == IconStyle.THEMED }) {
            val t = LocalTokens.current
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
                IconStyle.entries.forEach { style ->
                    val on = s.iconStyle == style; val shape = RoundedCornerShape(16.dp)
                    HudButton({ onUpdate { it.copy(iconStyle = style) } }, Modifier.weight(1f).height(78.dp).clip(shape).background(t.line(.06f)).border(if (on) 2.dp else 0.dp, if (on) t.fg else Color.Transparent, shape)
                        .testTag("iconColor_${style.name}"), label = "${iconColorName(style)} app icons") {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { keys.take(3).forEach { AppIcon(it, s.copy(iconStyle = style), { k -> load(k, s.copy(iconStyle = style)) }, 24.dp) } }
                            HudText(iconColorName(style), size = 7.sp, spacing = 0.16.em, maxLines = 1)
                        }
                    }
                }
            }
        }
        if (s.iconStyle == IconStyle.THEMED) SettingRow("THE TILE BEHIND EVERY THEMED ICON · IN THE DOCK, THE INDEX AND SEARCH") {
            RowLabel("THEMED SHAPE")
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
                IconShape.entries.forEach { shape ->
                    LiftTile(shape.name, s.iconShape == shape, { onUpdate { it.copy(iconShape = shape) } }, Modifier.weight(1f), height = 86.dp, tag = "iconShape_${shape.name}") {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { keys.take(2).forEach { AppIcon(it, s.copy(iconShape = shape), { k -> load(k, s) }, 26.dp) } }
                    }
                }
            }
        }
        val packs = remember { IconPacks.installed(ctx) }
        SettingRow(if (packs.isEmpty()) "NONE INSTALLED · PACKS MADE FOR NOVA OR LAWNCHAIR WORK HERE" else "PACKS MADE FOR NOVA OR LAWNCHAIR WORK HERE · AN ICON YOU PICKED BY HAND STILL WINS") {
            RowLabel("ICON PACK")
            if (packs.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                (listOf("" to "APP ICONS") + packs).forEach { (pkg, name) -> Chip(name.uppercase(), s.iconPack == pkg, "pack_$pkg") { onUpdate { it.copy(iconPack = pkg) } } }
            }
        }
    }
    Group("HUD ICONS") {
        SettingRow("KEYLINE ICONS · MIT · STREAMLINE CORE · CC BY 4.0 · SENTINEL IS ITS OWN SET") { StyleCards(s, onUpdate) }
    }
    Group("YOUR OWN") { SettingRow("YOUR OWN ICON SETS ARE ON THE WAY · THEY WILL SIT HERE, NEXT TO KEYLINE") { RowLabel("CUSTOM SETS") } }
}

private fun lineName(w: Float) = when { w < 1.8f -> "THIN"; w > 2.2f -> "BOLD"; else -> "REGULAR" }
private fun iconColorName(style: IconStyle) = when (style) { IconStyle.MONO -> "MONOCHROME"; IconStyle.COLOR -> "COLOR"; IconStyle.THEMED -> "THEMED" }

/** A little home in your icons: readout badges, a row from around the HUD and the dock, with corners and line at its foot. */
@Composable
private fun IconsHome(s: Settings, keys: List<String>, onUpdate: Update) {
    val t = LocalTokens.current; val load = LocalAppIcon.current; val accent = LocalAccent.current
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(t.line(.055f)).padding(14.dp).testTag("iconSample"), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            HudText(s.unitId, size = 8.sp, spacing = 0.2.em, maxLines = 1)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(6.dp).background(accent)); HudText("LIVE", size = 8.sp, spacing = 0.2.em) }
        }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
            for ((icon, label, value) in listOf(Triple(Lucide.BATTERY_CHARGING, "PWR", "82%"), Triple(Lucide.BELL_DOT, "SIG", "3 NEW"), Triple(Lucide.ATMOS, "ATMOS", "24°"), Triple(Lucide.STEPS, "STEPS", "6.4K")))
                Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(t.line(.07f)).padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.size(24.dp).background(t.fg, RoundedCornerShape(7.dp)), Alignment.Center) { LineIcon(icon, size = 15.dp, color = t.bg, stroke = 2f) }
                    HudText(label, Modifier.padding(top = 4.dp), size = 7.sp, color = t.dim, spacing = 0.16.em, maxLines = 1)
                    HudText(value, size = 10.sp, spacing = 0.06.em, maxLines = 1)
                }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), Arrangement.SpaceBetween) { sampleIcons.forEach { LineIcon(it, size = 20.dp, stroke = 2f) } }
        if (keys.isNotEmpty()) Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(t.line(.07f)).padding(9.dp), Arrangement.SpaceBetween) {
            keys.forEach { AppIcon(it, s, { k -> load(k, s) }, 38.dp) }
        }
        // corners and line, right where the icons above change
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
            // SENTINEL keeps its own corners, and Core has no sharp ones
            val own = s.uiIcons == UiIcons.SENTINEL || s.uiIcons.core
            Segments(Modifier.alpha(if (own) .35f else 1f)) {
                listOf(false to "ROUNDED", true to "SHARP").forEach { (sharp, name) ->
                    Segment(s.iconSharp == sharp, Modifier.width(40.dp), "corner_$name", "${name.lowercase().replaceFirstChar { it.uppercase() }} corners", enabled = !own, onClick = { onUpdate { it.copy(iconSharp = sharp) } }) { c ->
                        Canvas(Modifier.size(16.dp)) {
                            val u = size.width / 18f
                            val p = Path().apply { moveTo(3 * u, 16 * u); if (sharp) { lineTo(3 * u, 3 * u); lineTo(16 * u, 3 * u) } else { lineTo(3 * u, 9 * u); quadraticTo(3 * u, 3 * u, 9 * u, 3 * u); lineTo(16 * u, 3 * u) } }
                            drawPath(p, c, style = Stroke(2.4f * u, cap = if (sharp) StrokeCap.Square else StrokeCap.Round))
                        }
                    }
                }
            }
            Segments(Modifier.weight(1f)) {
                listOf(1.5f to "THIN", 2f to "REG", 2.5f to "BOLD").forEach { (w, name) ->
                    Segment(s.iconWeight == w, Modifier.weight(1f), "line_$name", "${lineName(w).lowercase().replaceFirstChar { it.uppercase() }} line", onClick = { onUpdate { it.copy(iconWeight = w) } }) { c ->
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.width(12.dp).height(w.dp).clip(RoundedCornerShape(1.dp)).background(c))
                            HudText(name, size = 8.sp, color = c, spacing = 0.14.em, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

/** A row of small buttons on one track. */
@Composable
private fun Segments(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) =
    Row(modifier.clip(RoundedCornerShape(14.dp)).background(LocalTokens.current.line(.07f)).padding(4.dp), Arrangement.spacedBy(4.dp), content = content)

@Composable
private fun Segment(on: Boolean, modifier: Modifier, tag: String, label: String, enabled: Boolean = true, onClick: () -> Unit, content: @Composable (Color) -> Unit) {
    val t = LocalTokens.current
    HudButton({ if (enabled) onClick() }, modifier.height(34.dp).clip(RoundedCornerShape(10.dp)).background(if (on) picked() else Color.Transparent).testTag(tag), label = label) { content(if (on) onPicked() else t.fg) }
}

private val sampleIcons = listOf(Lucide.PALETTE, Lucide.HOME, Lucide.CALENDAR, Lucide.ATMOS, Lucide.COMPASS, Lucide.GAUGE, Lucide.BELL_DOT, Lucide.SEARCH)

/** SENTINEL across the top, then Keyline's four styles and Streamline Core's three, each card drawing real icons its own way; the art is read once for all. */
@Composable
private fun StyleCards(s: Settings, onUpdate: Update) {
    val t = LocalTokens.current; val look = LocalIconLook.current; val ctx = LocalContext.current
    val pack by produceState(look.pack ?: IconPack.loaded) { if (value == null) value = withContext(Dispatchers.IO) { runCatching { IconPack.keyline(ctx) }.getOrNull() } }
    @Composable fun Card(style: UiIcons, modifier: Modifier, icons: List<String>) {
        val on = s.uiIcons == style; val shape = RoundedCornerShape(18.dp); val ink = if (on) onPicked() else t.fg
        HudButton({ onUpdate { it.copy(uiIcons = style) } }, modifier.clip(shape).background(if (on) picked() else t.line(.06f)).testTag("icons_${style.name}"), label = "${style.label} icons") {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                CompositionLocalProvider(LocalIconLook provides look.copy(style = style, pack = pack, sharp = look.sharp && style != UiIcons.SENTINEL && !style.core)) {
                    Row(Modifier.fillMaxWidth(), if (icons.size > 4) Arrangement.SpaceBetween else Arrangement.spacedBy(12.dp)) { icons.forEach { LineIcon(it, size = 20.dp, color = ink, stroke = 2f) } }
                }
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    HudText(if (style.core) style.label.removePrefix("CORE ") else style.label, size = 9.sp, color = ink, spacing = 0.18.em, maxLines = 1)
                    HudText(when { style == UiIcons.SENTINEL -> "ITS OWN SET"; style.core -> "CORE"; else -> "KEYLINE" }, size = 7.sp, color = ink.copy(alpha = .55f), spacing = 0.12.em, maxLines = 1)
                }
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(Gap.S)) {
        Card(UiIcons.SENTINEL, Modifier.fillMaxWidth(), sampleIcons)
        UiIcons.entries.filter { it != UiIcons.SENTINEL && !it.core }.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) { row.forEach { Card(it, Modifier.weight(1f), sampleIcons.take(4)) } }
        }
        // Streamline Core, three across
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) { UiIcons.entries.filter { it.core }.forEach { Card(it, Modifier.weight(1f), sampleIcons.take(3)) } }
    }
}

/** PALETTE: your home in the palette on top (either side), its accents as swatches, and every palette as a card in its own colors. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PaletteSection(s: Settings, onUpdate: Update, onEditPalette: (MyPalette, Boolean) -> Unit) =
    Section("02", "PALETTE", "THE COLORS OF THE WHOLE HUD · BUILT-IN OR YOUR OWN") {
        val t = LocalTokens.current
        val onLight = t.bg.luminance() > .5f
        var light by remember(onLight) { mutableStateOf(onLight) }
        val p = paletteFor(s)
        // your home in the palette, on the side picked under it
        Box(Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
            val side = tokensFor(s, light)
            PaletteHome(side, effectiveAccent(s, light), secondAccent(s, light) ?: effectiveAccent(s, light))
            HudButton({ light = !light }, Modifier.align(Alignment.BottomEnd).offset((-10).dp, 14.dp).clip(RoundedCornerShape(50)).background(t.fg).testTag("paletteSide"), label = "Show the other side") {
                HudText(if (light) "☀ LIGHT SIDE" else "☾ DARK SIDE", Modifier.padding(12.dp, 7.dp), size = 8.sp, color = t.bg, spacing = 0.16.em)
            }
        }
        val accentName = p?.colors?.firstOrNull { it.second == s.accent }?.first ?: "CUSTOM"
        val secondName = p?.let { pp -> pp.colors.firstOrNull { it.second == (s.accent2 ?: pairFor(pp, s.accent)) }?.first }
        Caption(if (s.palette == MATERIAL_YOU) "THE HUD FOLLOWS YOUR WALLPAPER" else listOfNotNull(s.myPalettes.firstOrNull { it.key == s.palette }?.name ?: p?.name ?: s.palette, accentName, secondName?.takeIf { s.twoAccents }?.let { "+ $it" })
            .joinToString(" · ") + " · TAP THE CHIP FOR THE OTHER SIDE", Modifier.align(Alignment.CenterHorizontally))
        if (p != null && s.palette != MATERIAL_YOU) Group("ACCENT") {
            SettingRow(if (p.dark == null) "SENTINEL CHANGES ONLY THE ACCENT · THE OTHERS REPAINT THE WHOLE HUD, IN DARK AND LIGHT" else null) {
                Dots(p.colors.map { (name, c) -> Triple("${p.name} $name", c, s.accent == c) }) { c -> onUpdate { pick(it, p, c) } }
                if (s.twoAccents) {
                    RowLabel("SECOND · BARS AND MARKERS")
                    val now = s.accent2 ?: pairFor(p, s.accent)
                    Dots(p.colors.filter { it.second != s.accent }.map { (name, c) -> Triple("Second accent $name", c, c == now) }) { c -> onUpdate { it.copy(accent2 = c) } }
                }
            }
        }
        SettingRow {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
                SwitchTile(MATERIAL_YOU, s.palette == MATERIAL_YOU, Modifier.weight(1f), Lucide.IMAGE, height = 64.dp) { onUpdate { it.copy(palette = if (it.palette == MATERIAL_YOU) "" else MATERIAL_YOU) } }
                SwitchTile("TWO ACCENTS", s.twoAccents, Modifier.weight(1f), Lucide.PALETTE, height = 64.dp) { onUpdate { it.copy(twoAccents = !it.twoAccents) } }
            }
        }
        Group("PALETTES · ${Palettes.size}") {
            var filter by rememberSaveable { mutableIntStateOf(0) }
            val shown = Palettes.filter { when (filter) { 1 -> it.name in s.favPalettes; 2 -> it.name !in BrandBoards; 3 -> it.name in BrandBoards; else -> true } }
            SettingRow(if (filter == 1 && shown.isEmpty()) "TAP THE STAR ON A PALETTE TO KEEP IT HERE, AND IN QUICK CONFIG" else "EACH CARD IS DRAWN IN ITS OWN COLORS, ON THE SIDE SHOWN ABOVE · THE STAR KEEPS IT IN FAVORITES AND QUICK CONFIG") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ALL" to Palettes.size, "FAVORITES" to Palettes.count { it.name in s.favPalettes }, "CLASSICS" to Palettes.count { it.name !in BrandBoards }, "BRAND BOARDS" to Palettes.count { it.name in BrandBoards })
                        .forEachIndexed { i, (name, n) -> Chip("$name  $n", filter == i, "palFilter_$i", fav = i == 1) { filter = i } }
                }
                shown.chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
                        row.forEach { PaletteCard(it, s, light, Modifier.weight(1f), onUpdate) }
                        repeat(3 - row.size) { Box(Modifier.weight(1f)) }
                    }
                }
            }
        }
        Group("YOURS") { MyPaletteList(s, onUpdate, onEditPalette) }
        Group("CUSTOM ACCENT") { CustomAccent(s, onUpdate) }
    }

/** A small home in a palette's colors: header, clock, readouts with their bars in the second accent, and the dock. */
@Composable
private fun PaletteHome(side: Tokens, accent: Color, second: Color) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(side.bg).border(1.dp, side.fg.copy(alpha = .12f), RoundedCornerShape(22.dp)).padding(14.dp).testTag("paletteHome"),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            HudText("TACHY-01", size = 8.sp, color = side.fg, spacing = 0.2.em)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(6.dp).background(accent)); HudText("LIVE", size = 8.sp, color = side.fg, spacing = 0.2.em) }
        }
        HudText("16:46", Modifier.align(Alignment.CenterHorizontally), size = 44.sp, color = side.fg, display = true)
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
            for ((label, fill) in listOf("PWR" to .63f, "NET" to .8f, "24°" to .4f)) Column(Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(side.panel).padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                HudText(label, size = 7.sp, color = side.fg.copy(alpha = .7f), spacing = 0.16.em)
                Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(side.fg.copy(alpha = .14f))) { Box(Modifier.fillMaxWidth(fill).fillMaxHeight().background(second)) }
            }
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(side.panel).padding(8.dp), Arrangement.SpaceBetween) {
            repeat(5) { i -> Box(Modifier.size(24.dp).clip(RoundedCornerShape(7.dp)).background(if (i == 2) accent else side.fg.copy(alpha = .16f))) }
        }
    }
}

/** Round swatches; the one in use is ringed. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Dots(colors: List<Triple<String, Long, Boolean>>, pick: (Long) -> Unit) {
    val t = LocalTokens.current
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        colors.forEach { (label, c, on) ->
            HudButton({ pick(c) }, Modifier.size(42.dp).then(if (on) Modifier.border(2.dp, t.fg, CircleShape).padding(5.dp) else Modifier).clip(CircleShape).background(Color(c or 0xFF000000)), label = label) {}
        }
    }
}

/** A palette as a card in its own colors on [light]'s side, its accents as a strip; tap to wear it, ☆ to keep it. */
@Composable
private fun PaletteCard(p: Palette, s: Settings, light: Boolean, modifier: Modifier, onUpdate: Update) {
    val t = LocalTokens.current
    val side = (if (light) p.light else p.dark) ?: if (light) LightTokens else DarkTokens
    val inUse = s.palette == (if (p.dark == null) "" else p.name)
    val shape = RoundedCornerShape(16.dp)
    HudButton({ if (!inUse) onUpdate { pick(it, p, p.colors.first().second) } }, modifier.clip(shape).background(side.bg).border(if (inUse) 2.dp else 1.dp, if (inUse) t.fg else t.line(.14f), shape).testTag("palette_${p.name}"), label = "Wear ${p.name}") {
        Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            HudText("Aa", size = 20.sp, color = side.fg, display = true, spacing = 0.em)
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(3.dp)) { p.colors.take(6).forEach { (_, c) -> Box(Modifier.weight(1f).height(12.dp).clip(RoundedCornerShape(3.dp)).background(Color(c or 0xFF000000))) } }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                HudText(p.name + if (inUse) " · IN USE" else "", Modifier.weight(1f, fill = false), size = 7.sp, color = side.fg, spacing = 0.14.em)
                if (p.name in FreshPalettes) HudText("NEW", Modifier.clip(RoundedCornerShape(4.dp)).background(LocalAccent.current).padding(3.dp, 1.dp), size = 6.sp, color = Color.White, spacing = 0.1.em)
            }
        }
        val on = p.name in s.favPalettes
        HudButton({ onUpdate { it.copy(favPalettes = starred(it.favPalettes, p.name)) } }, Modifier.align(Alignment.TopEnd).size(34.dp).testTag("star_${p.name}"), label = if (on) "Unstar ${p.name}" else "Star ${p.name}") {
            FavMark(on, size = 14.dp, color = if (on) LocalAccent.current else side.fg.copy(alpha = .4f))
        }
    }
}

/** A filter pill. */
@Composable
private fun Chip(text: String, on: Boolean, tag: String, fav: Boolean = false, onClick: () -> Unit) {
    val t = LocalTokens.current
    HudButton(onClick, Modifier.height(34.dp).clip(RoundedCornerShape(12.dp)).background(if (on) picked() else t.line(.08f)).testTag(tag), label = text) {
        Row(Modifier.padding(horizontal = 12.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
            if (fav) FavMark(true, size = 11.dp, color = if (on) onPicked() else LocalAccent.current)
            HudText(text, size = 9.sp, color = if (on) onPicked() else t.fg, spacing = 0.14.em)
        }
    }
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
    val usage: () -> Unit = {}, val alerts: () -> Unit = {}, val steps: () -> Unit = {}, val contacts: () -> Unit = {}, val bluetooth: () -> Unit = {},
)

/** What the BACKUP section shows and does; the activity supplies the folder and file pickers. */
data class BackupUi(
    val folder: String? = null, val files: List<Pair<String, Uri>> = emptyList(),
    val pickFolder: () -> Unit = {}, val export: () -> Unit = {}, val restore: (Uri) -> Unit = {}, val importFile: () -> Unit = {},
    val delete: (Uri) -> Unit = {},
)

