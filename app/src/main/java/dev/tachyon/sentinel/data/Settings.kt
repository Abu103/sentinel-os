package dev.tachyon.sentinel.data

import dev.tachyon.sentinel.ui.theme.Palettes
import dev.tachyon.sentinel.ui.theme.SENTINEL_RED
import dev.tachyon.sentinel.ui.theme.WHITE_ACCENT
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerializationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNames

/** Faces removed in 1.1 load as their closest replacement: ARCS and RADAR as DIAL, MIN and SPLIT as SLAB. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
/** RADAR left in 1.1 (its phones got DIAL) and came back in 1.2 with blips for unread apps. */
enum class Face { ORBIT, @JsonNames("ARCS") DIAL, BLOCK, TAPE, WORDS, BINARY, SEGMENT, TERMINAL, MATRIX, ROLL, @JsonNames("MIN", "SPLIT") SLAB, RADAR, @JsonNames("TIDE") ECLIPSE, RELIEF, COORD }

/** Round faces are drawn in a square; the others are lines of digits or text and only need their own height. */
val Face.round get() = this == Face.ORBIT || this == Face.DIAL || this == Face.RADAR || this == Face.ECLIPSE

/** The chosen face's size, 70 to 130 % of normal; each face remembers its own. */
val Settings.faceScale get() = (faceSizes[face] ?: 100).coerceIn(70, 130) / 100f

/**
 * The face is 300 dp at 100 %. Above that, 130 % reaches the widest the screen allows (never past 130 %), so every step of the
 * slider still grows the face on a phone too narrow for the full 130 %; below 100 % it just shrinks.
 */
fun fitScale(scale: Float, availableDp: Int): Float {
    val widest = minOf(1.3f, availableDp / 300f)
    return if (scale <= 1f || widest <= 1f) minOf(scale, widest) else 1 + (scale - 1) / .3f * (widest - 1)
}
enum class BlockLayout { STACK, ROW }
enum class WordsStyle { PHRASE, POSTER, EXACT }
enum class DateFmt { DMY, ISO, OFF }
enum class Theme { DARK, LIGHT, AUTO }
enum class AutoBy { SYSTEM, SCHEDULE }
enum class Backdrop { DOTS, LINES, OFF }
/** In the order the settings list them; AURORA sits beside NEBULA, its closest relative. */
enum class Wallpaper { NONE, NEBULA, AURORA, SCAN, RINGS, HEX, TOPO, CIRCUIT, STARS, HORIZON, PILLS, STRATA, SLABS, DITHER, MIST, TRACE, LOOP, TILES, TIERS, LANES,
    ARCH, DUNES, BLOCKS, PRISM, CORNERS, DISC, DOT, LINE, CUSTOM }
/** FUEL left in 1.3: a slot that had it shows PWR, whose details say how long is left. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
enum class Readout { @JsonNames("FUEL") PWR, NOTIF, NET, STEPS, WX, STOR, ALARM, NEXT, HDG, SUN, COUNT, DATA, RAIN, UV, AIR, MOON, DAY, TEMP, RAM, SCREEN, DEV }
/** DEV reads the sound gear around the phone: headphones, speakers and watches it can hear. */
enum class DockLabel { BOTH, ICON, NAME }
enum class DockStyle { BRACKETS, RAIL, MINIMAL, TRAY }
/** The header over the clock: everything on it, only the name and status, or gone. */
enum class HeaderStyle { FULL, MINIMAL, OFF }
/** How the readouts under the clock draw: lines as ever, rounded pills, or rings around their values. */
enum class ReadoutStyle { LINES, PILLS, RINGS }
/** The shape of the tile behind a themed icon. */
enum class IconShape { ROUND, SQUIRCLE, SQUARE }
/** The whole HUD's manner: plain as ever, soft corners and calmer lines, or paper like printed stock. */
enum class Look { HUD, SOFT, PAPER }
/** Battery saver look: off, forced on, or on by itself under 20 %. */
enum class Saver { OFF, ON, AUTO }
/** How home arranges itself: the HUD as ever, a classic icon grid, signals first, a gauge dashboard, or a deck of pages. */
enum class HomeStyle { HUD, CLASSIC, SIGNAL, DASH, DECK }
/** The INDEX's layout: sections by type, one page per type, or tabs across the top. */
enum class IndexStyle { SECTIONS, PAGES, TABS }
/** How fast the HUD moves: snappy, smooth as ever, or calm and slow. [k] scales every motion's time. */
enum class Feel(val k: Float) { SNAPPY(.7f), SMOOTH(1f), CALM(1.4f) }
/** The A–Z strip on the INDEX edge: off, shown only while touching or scrolling (like Niagara), or always. */
enum class AlphaMode { OFF, TOUCH, ALWAYS }
enum class IconSize(val dp: Int) { S(32), M(40), L(48), XL(60) }
enum class Action { INDEX, SIGNALS, LOCK, QUICK, FULL, SILENT, NONE }
enum class Sort { AZ, ZA, USAGE, SMART, CUSTOM, TYPE }
/** Night mode: the whole HUD in dim red on black, always or between two hours. */
enum class Night { OFF, SCHEDULE, ON }
/** How a CUSTOM wallpaper photo is drawn: as it is, or redrawn in dots, lines or a dither in the theme's ink. */
enum class PhotoPattern { OFF, DOTS, LINES, DITHER }
/** Typefaces; a saved one that was removed (TEKTUR, QUANTICO, MAJOR in 1.1) loads as the default. */
enum class FontId {
    MICHROMA, ORBITRON, CHAKRA, RAJDHANI, AUDIOWIDE, OXANIUM, GSANS, ARCHIVO, SHARE, INTER, JET, SPACE, VT323, PLEX, SYSTEM, CUSTOM,
    GEIST, MANROPE, JAKARTA, FIGTREE, ONEST, INSTRUMENT, HANKEN, DMSANS,
    NUNITO, QUICKSAND, COMFORTAA, VARELA, MPLUS, FREDOKA, DOSIS, RUBIK, ZENMARU,
    GEISTMONO, MARTIAN, DMMONO, FIRA, REDHAT, AZERET, KODE, SOMETYPE, MAJOR, DOTO,
}

/** Every option of the launcher. App references are [AppEntry.key] strings. */
@Serializable
data class Settings(
    // chrono
    val face: Face = Face.ORBIT,
    val faceSizes: Map<Face, Int> = emptyMap(),
    val block: BlockLayout = BlockLayout.STACK,
    val words: WordsStyle = WordsStyle.PHRASE,
    /** The places ROLL shows under the clock, one to four: quick picks or any city found by name. */
    val worldTimes: List<City> = WorldCities.take(4),
    /** Whether ROLL shows the world times line at all. */
    val showWorld: Boolean = true,
    val h24: Boolean = true,
    val secs: Boolean = false,
    val date: DateFmt = DateFmt.DMY,
    val motion: Boolean = true,
    // look
    val theme: Theme = Theme.DARK,
    val autoBy: AutoBy = AutoBy.SYSTEM,
    val night: Night = Night.OFF,
    val nightFrom: Int = 22,
    val nightTo: Int = 7,
    /** The HUD's manner: plain, SOFT (round corners, calmer lines) or PAPER (printed stock). */
    val look: Look = Look.HUD,
    /** A fine film grain over everything, the way old stock has. */
    val grain: Boolean = false,
    /** A curated type pair (see [typePairs]); "" keeps the two fonts picked by hand. */
    val typePair: String = "",
    /** Pure black behind everything on the dark side, whatever the palette. */
    val oled: Boolean = false,
    /** The battery saver look: pure black, no motion, a dim accent; AUTO turns it on under 20 %. */
    val saver: Saver = Saver.OFF,
    /** Bigger text everywhere, 80 to 130 % of its usual size. */
    val textScale: Int = 100,
    /** HIGH CONTRAST: brighter ink, deeper dims, for sun on the screen or tired eyes. */
    val highContrast: Boolean = false,
    /** Scheduled looks: a palette and wallpaper for the day and for the night, on the night clock. */
    val dayPalette: String = "",
    val nightPalette: String = "",
    val dayWallpaper: Wallpaper = Wallpaper.NONE,
    val nightWallpaper: Wallpaper = Wallpaper.NONE,
    val accent: Long = SENTINEL_RED,
    /** A second accent for markers and bars that fill up; off, everything wears [accent]. Null picks the palette's pair. */
    val twoAccents: Boolean = false,
    val accent2: Long? = null,
    /** The accent taken from the album art while a song plays, instead of the picked one. */
    val accentFromArt: Boolean = false,
    /** The line icons across the HUD: Sentinel's own, or a Keyline style; [iconSharp] squares their corners, [iconWeight] sets the line. */
    val uiIcons: UiIcons = UiIcons.SENTINEL,
    val iconSharp: Boolean = false,
    val iconWeight: Float = 2f,
    val font: FontId = FontId.MICHROMA,
    val body: FontId = FontId.SHARE,
    val backdrop: Backdrop = Backdrop.DOTS,
    val wallpaper: Wallpaper = Wallpaper.NONE,
    val wpDim: Float = 0.4f,
    val wpBlur: Int = 0,
    val wpAccent: Boolean = false,
    // off: the wallpaper shows only in the launcher, and Android's home screen keeps its own
    val wpSystem: Boolean = true,
    /** REACT TO MUSIC: while a song plays, each wallpaper moves its own part (LANES' slot, LOOP's cone, TILES' meter…). */
    val wpReact: Boolean = false,
    val wpArt: Boolean = false,
    val wpPattern: PhotoPattern = PhotoPattern.OFF,
    /** When APPLY was last tapped: Android's home screen takes the wallpaper, with its accent and dim, only then. */
    val wpApplied: Long = 0,
    // home
    val homeStyle: HomeStyle = HomeStyle.HUD,
    /** Swipe between pages: home, weather, agenda and system. The DECK style always has them. */
    val homePages: Boolean = false,
    /** The big clock while the phone charges on its side, bright enough to read across the room. */
    val standby: Boolean = true,
    /** The quick note under the clock, when there is one; editing it opens from its own tap. */
    val showNote: Boolean = true,
    /** LAYOUT LOCK: nothing on home may be moved, renamed, hidden or docked until it is off. */
    val layoutLock: Boolean = false,
    /** Tap targets: the clock opens the clock app and the date opens the calendar, like on other phones. */
    val tapTargets: Boolean = false,
    val slots: List<Readout> = listOf(Readout.PWR, Readout.NOTIF, Readout.NET),
    val showHeader: Boolean = true,
    /** The header's cut: FULL as ever, MINIMAL (name and status only), or OFF. An old install that hid the header wears OFF. */
    val headerStyle: HeaderStyle = HeaderStyle.FULL,
    /** How the readouts draw: their lines, pills, or rings. */
    val readoutStyle: ReadoutStyle = ReadoutStyle.LINES,
    val showHint: Boolean = true,
    val showSlots: Boolean = true,
    /** COUNT: days to [countDate] (yyyy-mm-dd), under the name [countName]. */
    val countName: String = "T-MINUS",
    val countDate: String = "",
    /** DATA: a bar against this many GB of mobile data a month; 0 shows the number alone. */
    val dataLimit: Int = 0,
    /** A quiet notification when charging reaches this %; 0 is off. */
    val chargeAlert: Int = 0,
    /** A notification when rain is about to start, from the weather forecast. */
    val rainAlert: Boolean = false,
    val readoutIcons: Boolean = true,
    val searchBottom: Boolean = false,
    /** A line under the clock with the next calendar event and how long until it starts. */
    val nextLine: Boolean = false,
    /** Once a day, from 05:00: weather, the day's next event, battery and signals in one card. */
    val briefing: Boolean = true,
    val dockLabel: DockLabel = DockLabel.BOTH,
    val unitId: String = "USER-01",
    // identity: the rest of the header
    val unitSub: String = "SEC_HOME RCN.002",
    val statusWord: String = "LIVE",
    val headerSecs: Boolean = true,
    val headerStatus: Boolean = true,
    val hatch: Boolean = true,
    // apps
    val favs: List<String> = emptyList(),
    /** Dock apps in order; null means "your first favorites", as before the dock had its own list. */
    val dock: List<String>? = null,
    /** A horizontal swipe across the dock runs this action; NONE leaves the dock still. */
    val dockSwipe: Action = Action.NONE,
    val labels: Map<String, String> = emptyMap(),
    val categories: Map<String, AppCategory> = emptyMap(),
    val hidden: List<String> = emptyList(),
    val order: List<String> = emptyList(),
    /** Folders in the INDEX, by name, each with its apps in order. */
    val folders: Map<String, List<String>> = emptyMap(),
    // gestures
    val swipeUp: Action = Action.INDEX,
    val swipeDown: Action = Action.SIGNALS,
    val doubleTap: Action = Action.NONE,
    val hold: Action = Action.QUICK,
    val twoDown: Action = Action.NONE,
    val pinch: Action = Action.NONE,
    /** Widgets on CLASSIC and DECK home, in order: Android widget ids managed by Sentinel's own host. */
    val widgetIds: List<Int> = emptyList(),
    // index
    val sort: Sort = Sort.AZ,
    /** The INDEX's layout: sections by type, one page per type, or tabs across the top. */
    val indexStyle: IndexStyle = IndexStyle.SECTIONS,
    /** The INDEX opens as a half-sheet drawer over home instead of its own screen. */
    val indexAsSheet: Boolean = false,
    /** A row of the four apps launched last, at the top of the INDEX. */
    val recentRow: Boolean = true,
    /** PRIVATE UNITS: app keys behind the fingerprint; a locked INDEX leaves them out. */
    val privateApps: List<String> = emptyList(),
    /** FOCUS MODE: the INDEX shows only the allowed units and the favorites until it is off. */
    val focus: Boolean = false,
    val focusAllow: List<String> = emptyList(),
    val favFilter: Boolean = false,
    val catFilter: AppCategory? = null,
    val showPkg: Boolean = true,
    val autoFocus: Boolean = false,
    val enterLaunch: Boolean = true,
    val listHidden: Boolean = false,
    val hiddenSearch: Boolean = true,
    /** Keep TYPE and ★ filters between visits to the INDEX; off resets them each time it opens. */
    val keepFilters: Boolean = false,
    /** Folder the user picked for backups (a document-tree URI); stays with the phone, never restored from a backup. */
    val backupFolder: String = "",
    val alphabet: AlphaMode = AlphaMode.TOUCH,
    /** App icons beside the names in the INDEX, drawn like the dock's. */
    val indexIcons: Boolean = false,
    val dockStyle: DockStyle = DockStyle.BRACKETS,
    val iconSize: IconSize = IconSize.M,
    val iconStyle: IconStyle = IconStyle.MONO,
    /** The shape every app icon is cut to: round, a squircle, or nearly square. */
    val iconShape: IconShape = IconShape.ROUND,
    /** Package of the icon pack in use; empty means each app uses its own icon. */
    val iconPack: String = "",
    /** Icons picked by hand from a pack, per app key, as "pack/drawable". */
    val customIcons: Map<String, String> = emptyMap(),
    // a themed palette (Catppuccin, Nord…) repaints the surfaces; empty keeps the Sentinel black and white
    val palette: String = "",
    /** Starred palettes, newest first: built-in names and your own palettes' keys. */
    val favPalettes: List<String> = emptyList(),
    /** Palettes you made; one is in use when [palette] is its key ("MY · NAME"). */
    val myPalettes: List<MyPalette> = emptyList(),
    // weather
    val weather: WxMode = WxMode.OFF,
    val wxUnit: WxUnit = WxUnit.C,
    val wxCity: String = "",
    /** Cities the weather page keeps at hand, besides the one in use. */
    val wxCities: List<String> = emptyList(),
    val wxSource: WxSource = WxSource.BEST,
    // media player
    val media: MediaMode = MediaMode.BAR,
    val mediaAuto: Boolean = true,
    val mediaExpand: Boolean = true,
    val barStyle: BarStyle = BarStyle.CLASSIC,
    val playerLook: PlayerLook = PlayerLook.CLASSIC,
    // visualizer in the music player
    val viz: Boolean = true,
    val vizStyle: VizStyle = VizStyle.BARS,
    val vizSource: VizSource = VizSource.BEAT,
    val vizBands: Int = 24,
    val vizGain: VizGain = VizGain.MID,
    val vizColor: VizColor = VizColor.ACCENT,
    // signals
    val badges: Boolean = true,
    /** A brief glow along the screen's edge when something new comes in while home shows. */
    val glow: Boolean = true,
    val previews: Boolean = true,
    /** SILENT RUN: no Sentinel sounds, haptics, badges or signals, and Do Not Disturb on, until it is turned off. */
    val silent: Boolean = false,
    val groupSignals: Boolean = true,
    /** Pinned signals, newest first; each a copy that outlives its notification until unpinned. */
    val pins: List<Pin> = emptyList(),
    /** The welcome tour has been seen or skipped. A fresh install starts without it (see [decodeSettings]). */
    val toured: Boolean = true,
    val rotate: Boolean = false,
    val plugAnim: Boolean = true,
    // system
    val haptics: Boolean = true,
    val sound: Boolean = true,
    /** How fast the HUD moves: SNAPPY, SMOOTH as ever, or CALM. */
    val feel: Feel = Feel.SMOOTH,
    /** Sheets over the screen blur whatever is behind them. */
    val blurSheets: Boolean = true,
    /** An app zooms open out of its icon, instead of fading in from the middle. */
    val openFromIcon: Boolean = true,
    /** A backup written to the backup folder by itself once a day, after a settings change. */
    val autoBackup: Boolean = false,
    /** When the last automatic backup was written, on the wall clock; 0 means never. */
    val lastBackup: Long = 0,
    /** A short start-up sequence when Sentinel starts fresh. */
    val boot: Boolean = true,
    /** Looks on GitHub for a newer version: off, stable releases, or betas too. */
    val updates: UpdateChannel = UpdateChannel.STABLE,
    val hideStatusBar: Boolean = false,
    val hideNavBar: Boolean = false,
)

private val json = Json { ignoreUnknownKeys = true; encodeDefaults = false; coerceInputValues = true }

fun encodeSettings(s: Settings): String = json.encodeToString(s)

/** Missing keys take defaults, unknown keys are ignored, broken JSON gives defaults. */
private val renamedAccents = mapOf(0xFFE8E8E8 to WHITE_ACCENT, 0xFFE5322D to SENTINEL_RED)

fun decodeSettings(text: String?): Settings =
    // nothing saved yet is a fresh install: it gets the welcome tour; updates keep their settings and skip it
    if (text == null) Settings(toured = false)
    // the WHITE accent was 0xFFE8E8E8 before 1.1 and RED was 0xFFE5322D before 1.2; each becomes the new one;
    // double-tap no longer locks (1.3), so a double-tap that did opens SIGNALS
    else try { json.decodeFromString<Settings>(text).let { it.copy(accent = renamedAccents[it.accent] ?: it.accent,
        doubleTap = if (it.doubleTap == Action.LOCK) Action.SIGNALS else it.doubleTap,
        slots = if ("\"FUEL\"" in text) it.slots.noTwice() else it.slots).fontsInTheirPlace().movedPalettes().headerCut() } } catch (_: SerializationException) { Settings() } catch (_: IllegalArgumentException) { Settings() }

/** A font kept where it may not go (Major Mono as labels from before 1.1, say) falls back to that slot's default. */
private fun Settings.fontsInTheirPlace(): Settings {
    val slot = { id: FontId -> fontCatalog.firstOrNull { it.id == id }?.slot ?: FontSlot.BOTH }
    return copy(font = if (slot(font) == FontSlot.TEXT) FontId.MICHROMA else font, body = if (slot(body) == FontSlot.CLOCK) FontId.SHARE else body)
}

/** A slot FUEL left behind next to PWR takes the first readout not on home yet. */
private fun List<Readout>.noTwice(): List<Readout> = fold(emptyList()) { done, r -> done + if (r in done) Readout.entries.first { it !in done && it !in this } else r }

/** Palettes cut in 1.3, too close to others, and the one each phone wearing them gets; "" is Sentinel's own. */
private val movedTo = mapOf(
    "ONE DARK" to "TOKYO NIGHT", "HERB 1924" to "NEBULA", "ROSE" to "LOUD", "HERB 2254" to "GRAPHIC GARDEN",
    "NOIR" to "", "VOLT" to "", "HERB 1959" to "", "GRUVBOX" to "", "MOSSY" to "", "HERB 1873" to "",
)

/** Swaps cut palettes for their replacements, worn with the first accent, and moves their stars along. */
fun Settings.movedPalettes(): Settings {
    val favs = favPalettes.map { k -> movedTo[k]?.ifEmpty { "SENTINEL" } ?: k }.distinct()
    val to = movedTo[palette] ?: return copy(favPalettes = favs)
    val accent = if (to.isEmpty()) SENTINEL_RED else Palettes.first { it.name == to }.colors.first().second
    return copy(palette = to, accent = accent, accent2 = null, favPalettes = favs)
}

/** An install from before the header styles hid its header with the switch; that wears OFF now. */
private fun Settings.headerCut(): Settings = if (!showHeader && headerStyle == HeaderStyle.FULL) copy(headerStyle = HeaderStyle.OFF) else this

/** Readouts that come from the forecast, so weather is fetched for them even with ATMOS off. */
private val skyReadouts = setOf(Readout.WX, Readout.RAIN, Readout.UV, Readout.AIR, Readout.SUN)
val Settings.needsWeather get() = weather != WxMode.OFF || slots.any { it in skyReadouts }

/** Starring a starred palette unstars it; a new star goes first. */
fun starred(favs: List<String>, key: String) = if (key in favs) favs - key else listOf(key) + favs
