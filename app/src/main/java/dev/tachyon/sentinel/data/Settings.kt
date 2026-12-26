package dev.tachyon.sentinel.data

import dev.tachyon.sentinel.ui.theme.Palettes
import dev.tachyon.sentinel.ui.theme.SENTINEL_RED
import dev.tachyon.sentinel.ui.theme.WHITE_ACCENT
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerializationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.JsonNames
import kotlinx.serialization.json.jsonObject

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

/** How the SIGNALS panel lays its signals out. */
enum class PanelStyle { ORIGINAL, CARDS, TIMELINE, STACKS }
/** How home, the INDEX and SIGNALS are drawn: the soft tiles of 1.3, the lines and brackets from before, or warm paper. */
enum class AppLook { SOFT, CLASSIC, PAPER }
/** STANDBY, the bedside clock while charging sideways: one big clock, the clock with tiles, or a dial with tiles. */
enum class StandbyLook { CLOCK, TILES, DIAL }
/** The weather page swiped in from home: the temperature on a card, or a big centred sky first. */
enum class WeatherLook { CARDS, BIG_SKY }
enum class AutoBy { SYSTEM, SCHEDULE }
enum class Backdrop { DOTS, LINES, OFF }
/** In the order the settings list them; AURORA sits beside NEBULA, its closest relative. */
enum class Wallpaper { NONE, NEBULA, AURORA, SCAN, RINGS, HEX, TOPO, CIRCUIT, STARS, HORIZON, PILLS, STRATA, SLABS, DITHER, MIST, TRACE, LOOP, TILES, TIERS, LANES,
    ARCH, DUNES, BLOCKS, PRISM, CORNERS, DISC, DOT, LINE, CUSTOM }
/** FUEL left in 1.3: a slot that had it shows PWR, whose details say how long is left. DEV reads the sound gear around the phone. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
enum class Readout { @JsonNames("FUEL") PWR, NOTIF, NET, STEPS, WX, STOR, ALARM, NEXT, HDG, SUN, COUNT, DATA, RAIN, UV, AIR, MOON, DAY, TEMP, RAM, SCREEN, DEVS }
enum class DockLabel { BOTH, ICON, NAME }
/** What a tap on home's clock, its date or the weather tile opens: Sentinel's own page (the month, the weather page), the phone's app, or nothing; PREVIEW (the weather tile only) is the small card the other readouts open. */
enum class TapTo { SENTINEL, APP, NONE, PREVIEW }
/** A search button on home next to the UNITS handle: none, a round button of its own, or one pill with the handle. */
enum class HomeSearch { OFF, BESIDE, JOINED }
/** The tile behind THEMED icons. */
enum class IconShape { ROUND, SQUIRCLE, SQUARE }
/** The header over the clock: everything on it, only the unit and status line, or gone. */
enum class HeaderStyle { FULL, MINIMAL, OFF }
enum class DockStyle { BRACKETS, RAIL, MINIMAL, TRAY }
/** The A–Z strip on the INDEX edge: off, shown only while touching or scrolling (like Niagara), or always. */
enum class AlphaMode { OFF, TOUCH, ALWAYS }

/** How FOCUS SEARCH lays out the apps under a letter: three to a row, or big rows. */
enum class FocusLook { TILES, ROWS }
/** How big app icons are everywhere: the dock, the INDEX lists and grids, the homes. */
enum class IconSize(val dp: Int) { S(38), M(46), L(52), XL(56) }
/** What a home gesture does. Side pages (WEATHER, MONTH, AGENDA, SYSTEM, CHECKUP) are only for the swipes left and right, which pull them in with the finger. */
enum class Action { INDEX, SIGNALS, LOCK, QUICK, FULL, SILENT, NONE, SEARCH, WEATHER, MONTH, NOTE, FOCUS, AGENDA, SYSTEM, CHECKUP }
enum class Sort { AZ, ZA, USAGE, CUSTOM, TYPE, SMART }
/** How every sheet and page moves: quick and tight, as it was, or slow and calm. */
enum class MotionFeel(val k: Float) { SNAPPY(.7f), SMOOTH(1f), CALM(1.45f) }
/** How often BACKUP runs by itself; OFF leaves it to you. */
enum class AutoBackup(val days: Int) { OFF(0), DAILY(1), WEEKLY(7) }
/** When the battery saver look takes over: never, below 20%, or whenever Android's own saver is on. */
enum class SaverLook { OFF, AT_20, WITH_ANDROID }
/** One SCHEDULED LOOKS slot: from [hour], this palette and side; a wallpaper other than NONE replaces the hand-picked one. */
@kotlinx.serialization.Serializable
data class LookSlot(val hour: Int, val palette: String, val theme: Theme, val wallpaper: Wallpaper = Wallpaper.NONE)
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
    /** DISPLAY › MOTION: how sheets and pages move when motion is on. */
    val motionFeel: MotionFeel = MotionFeel.SMOOTH,
    /** DISPLAY › READING: every label scaled by this percent (100, 115, 130), and solid lines instead of dim greys and soft fills. */
    val textSize: Int = 100,
    val highContrast: Boolean = false,
    // look
    val theme: Theme = Theme.DARK,
    val autoBy: AutoBy = AutoBy.SYSTEM,
    val night: Night = Night.OFF,
    val nightFrom: Int = 22,
    val nightTo: Int = 7,
    val accent: Long = SENTINEL_RED,
    /** A second accent for markers and bars that fill up; off, everything wears [accent]. Null picks the palette's pair. */
    val twoAccents: Boolean = false,
    val accent2: Long? = null,
    /** The accent taken from the album art while a song plays, instead of the picked one. */
    val accentFromArt: Boolean = false,
    /** Pure black behind everything on the dark side, whatever the palette. */
    val oled: Boolean = false,
    /** The line icons across the HUD: Sentinel's own, or a Keyline style; [iconSharp] squares their corners, [iconWeight] sets the line. */
    val uiIcons: UiIcons = UiIcons.SENTINEL,
    val iconSharp: Boolean = false,
    /** The section icons in SYSTEM CONFIG in the accent; off, in the text color. */
    val accentIcons: Boolean = true,
    val iconWeight: Float = 2f,
    val font: FontId = FontId.MICHROMA,
    val body: FontId = FontId.SHARE,
    /** Fonts starred in TYPEFACE, and clock + label pairs saved there, newest first. */
    val fontFavs: Set<FontId> = emptySet(),
    val fontPairs: List<Pair<FontId, FontId>> = emptyList(),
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
    /** HOME NOTE: the line under the clock, when there is one; editing it opens from its own tap. */
    val showNote: Boolean = true,
    val slots: List<Readout> = listOf(Readout.PWR, Readout.NOTIF, Readout.NET),
    /** The header's cut: FULL as before, MINIMAL for the unit and status line only, or OFF. An old showHeader off wears OFF. */
    val headerStyle: HeaderStyle = HeaderStyle.FULL,
    /** The dock on home; off, the UNITS handle and a swipe up still open the INDEX. */
    val showDock: Boolean = true,
    val showHint: Boolean = true,
    val showSlots: Boolean = true,
    /** Widgets on DECK: the next event, power and weather cards under the readout pills. */
    val deckWidgets: Boolean = true,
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
    /** DAY LINE: today as a ruled line under the clock in place of the readouts; a tap opens the briefing. */
    val dayLine: Boolean = false,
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
    val labels: Map<String, String> = emptyMap(),
    val categories: Map<String, AppCategory> = emptyMap(),
    val hidden: List<String> = emptyList(),
    val order: List<String> = emptyList(),
    /** Folders in the INDEX, by name, each with its apps in order. */
    val folders: Map<String, List<String>> = emptyMap(),
    // gestures
    val clockTap: TapTo = TapTo.SENTINEL,
    val dateTap: TapTo = TapTo.APP,
    val wxTap: TapTo = TapTo.SENTINEL,
    /** Nothing on home moves by accident: no dock swaps or dock changes, no face changes from home. */
    val layoutLock: Boolean = false,
    val homeSearch: HomeSearch = HomeSearch.BESIDE,
    val iconShape: IconShape = IconShape.SQUIRCLE,
    /** AUTO speaks Portuguese on a phone set to Portuguese; the names of Sentinel's own parts stay English either way. */
    val language: Language = Language.AUTO,
    val swipeUp: Action = Action.INDEX,
    /** A swipe right pulls this page in from the left edge; a swipe left, [swipeLeft] from the right. */
    val swipeRight: Action = Action.WEATHER,
    val swipeLeft: Action = Action.MONTH,
    val swipeDown: Action = Action.SIGNALS,
    val doubleTap: Action = Action.NONE,
    val hold: Action = Action.QUICK,
    val twoDown: Action = Action.NONE,
    val pinch: Action = Action.NONE,
    /** A horizontal swipe across the dock runs this action; NONE leaves the dock still. */
    val dockSwipe: Action = Action.NONE,
    // index
    val sort: Sort = Sort.AZ,
    val favFilter: Boolean = false,
    val catFilter: AppCategory? = null,
    val showPkg: Boolean = true,
    val autoFocus: Boolean = false,
    val enterLaunch: Boolean = true,
    /** Typing any part of a unique app name opens it. Off by default. */
    val autoLaunch: Boolean = false,
    /** AUTO LAUNCH waits a moment after the last keystroke before opening; off opens the unique match at once. */
    val autoLaunchPause: Boolean = true,
    /** The INDEX opens as a half-sheet drawer over home instead of taking the whole screen. */
    val indexAsSheet: Boolean = false,
    val listHidden: Boolean = false,
    val hiddenSearch: Boolean = true,
    /** Keep TYPE and ★ filters between visits to the INDEX; off resets them each time it opens. */
    val keepFilters: Boolean = false,
    /** Folder the user picked for backups (a document-tree URI); stays with the phone, never restored from a backup. */
    val backupFolder: String = "",
    /** BACKUP runs by itself this often into [backupFolder], keeping the newest 5 of its own. */
    val autoBackup: AutoBackup = AutoBackup.OFF,
    /** SIGNALS QUICK NOTE: short notes pinned at the top of SIGNALS until cleared, newest first. */
    val quickNotes: List<String> = emptyList(),
    /** RECENT ROW: the last apps opened, newest first, shown at the top of the INDEX while [recentRow] is on. */
    val recentApps: List<String> = emptyList(), val recentRow: Boolean = true,
    /** SCHEDULED LOOKS: up to 4 saved looks, each taking over from its hour until the next one. */
    val lookSlots: List<LookSlot> = emptyList(),
    /** BATTERY SAVER LOOK: when the stripped-down look takes over. */
    val saverLook: SaverLook = SaverLook.OFF,
    /** NOTIFICATION GLOW: a soft glow round the screen edge when a signal lands. */
    val glow: Boolean = false,
    /** OPEN FROM THE ICON: apps grow out of where you tapped. */
    val openFromIcon: Boolean = true,
    /** BLURRED SHEETS: sheets blur what's behind them (Android 12 and later) instead of only dimming it. */
    val blurSheets: Boolean = false,
    /** FOCUS MODE: the apps allowed while it runs, and when it ends (0 when off). */
    val focusApps: List<String> = emptyList(),
    val focusUntil: Long = 0,
    /** BEDTIME: from [bedFrom] to [bedTo] home winds down, with SILENT RUN and red at night if picked. */
    val bedtime: Boolean = false, val bedFrom: Int = 23, val bedTo: Int = 7, val bedSilent: Boolean = true, val bedRed: Boolean = false,
    /** TRAVEL MODE: home's time zone, set on first start; away from it, home shows both times. */
    val travel: Boolean = true, val homeZone: String = "",
    /** WEEKLY REPORT: a card about the week on Sunday evening, waiting in SIGNALS. */
    val weeklyReport: Boolean = true,
    val alphabet: AlphaMode = AlphaMode.TOUCH,
    /** FOCUS SEARCH: holding the strip shows only the apps under the letter, instead of scrolling the list to it. */
    val focusSearch: Boolean = false,
    val focusLook: FocusLook = FocusLook.TILES,
    /** App icons beside the names in the INDEX, drawn like the dock's. */
    val indexIcons: Boolean = false,
    val dockStyle: DockStyle = DockStyle.BRACKETS,
    val iconSize: IconSize = IconSize.L,
    val iconStyle: IconStyle = IconStyle.MONO,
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
    val previews: Boolean = true,
    /** SILENT RUN: no Sentinel sounds, haptics, badges or signals, and Do Not Disturb on, until it is turned off. */
    val silent: Boolean = false,
    val groupSignals: Boolean = true,
    val panelStyle: PanelStyle = PanelStyle.ORIGINAL,
    val look: AppLook = AppLook.SOFT,
    /** A fine film grain over the backdrop and home, the way old stock has. */
    val grain: Boolean = false,
    /** APPEARANCE (07): the home's layout, the INDEX's, and whether the INDEX follows the home (see [indexNow]). */
    val homeStyle: HomeStyle = HomeStyle.SENTINEL,
    val indexStyle: IndexStyle = IndexStyle.SENTINEL,
    val matchIndex: Boolean = true,
    /** Each home's own readouts, changed by holding one ([slotsOf]); SENTINEL's stay in [slots]. */
    val homeSlots: Map<HomeStyle, List<Readout?>> = emptyMap(),
    /** What SIGNAL's hourly card shows; hold it to change. */
    val hourChart: HourChart = HourChart.SCREEN,
    /** Each APPEARANCE home's clock face ([faceOf]); a home not in the map wears its first. */
    val homeFaces: Map<HomeStyle, StyleFace> = emptyMap(),
    /** How SENTINEL's readouts row is drawn. */
    val readoutStyle: ReadoutStyle = ReadoutStyle.TILES,
    /** Each home's bigger cards, changed by holding one ([cardsOf]). */
    val homeCards: Map<HomeStyle, List<HomeCard>> = emptyMap(),
    /** CLASSIC's pages, each a list of app keys and widgets ([Tile]); empty until the first edit, then it keeps what you made. */
    val classicPages: List<List<String>> = emptyList(),
    /** Units behind the fingerprint: out of the INDEX, search, the dock and home, in PRIVATE at the end of the INDEX. */
    val privateApps: List<String> = emptyList(),
    val standby: Boolean = true,
    val standbyLook: StandbyLook = StandbyLook.CLOCK,
    /** STANDBY turns dim red from 22:00 to 07:00. */
    val standbyRed: Boolean = true,
    val searchPeople: Boolean = false,
    val searchWeb: Boolean = true,
    val recentSearches: List<String> = emptyList(),
    /** Swiping right on home opens the weather page. */
    val weatherLook: WeatherLook = WeatherLook.CARDS,
    /** More places on the weather page after HERE, by name, at most four. */
    val wxPlaces: List<String> = emptyList(),
    /** QUIET HOURS: SILENT RUN on its own from [quietFrom] until [quietTo] (hours, may wrap past midnight). */
    val quietHours: Boolean = false,
    val quietFrom: Int = 22,
    val quietTo: Int = 7,
    /** Packages kept off SIGNALS and their badges. */
    val quietApps: Set<String> = emptySet(),
    /** People (a signal's title, upper case) whose signals sit on top. */
    val vips: Set<String> = emptySet(),
    /** Pinned signals, newest first; each a copy that outlives its notification until unpinned. */
    val pins: List<Pin> = emptyList(),
    /** The welcome tour has been seen or skipped. A fresh install starts without it (see [decodeSettings]). */
    val toured: Boolean = true,
    /** When the SUPPORT SENTINEL card next shows (epoch ms; 0 until the first start schedules it), and whether it never should. */
    val supportAt: Long = 0,
    val supportNever: Boolean = false,
    val rotate: Boolean = false,
    val plugAnim: Boolean = true,
    // system
    val haptics: Boolean = true,
    val sound: Boolean = true,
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
    else try { json.decodeFromString<Settings>(withoutGone(text)).let { it.copy(accent = renamedAccents[it.accent] ?: it.accent,
        doubleTap = if (it.doubleTap == Action.LOCK) Action.SIGNALS else it.doubleTap,
        // the weather page's own switch (1.3 betas) became the swipe right in GESTURES
        swipeRight = if ("\"weatherPage\":false" in text) Action.NONE else it.swipeRight,
        slots = if ("\"FUEL\"" in text) it.slots.noTwice() else it.slots).fontsInTheirPlace().movedPalettes().headerCut(text).migratedFocus(text).migratedLooks(text) } } catch (_: SerializationException) { Settings() } catch (_: IllegalArgumentException) { Settings() }

private const val LEGACY_FOCUS_MS = 90L * 60_000L
/** 1.3 beta: FOCUS MODE was a persistent switch with an allow list; it now runs as a timed session with [focusApps]. */
private fun Settings.migratedFocus(text: String): Settings {
    if ("\"focus\"" !in text && "\"focusAllow\"" !in text) return this
    val o = runCatching { json.parseToJsonElement(text).jsonObject }.getOrNull() ?: return this
    if (o.containsKey("focusApps") || o.containsKey("focusUntil")) return this
    val allow = (o["focusAllow"] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.takeIf { p -> p.isString }?.content } ?: emptyList()
    val wasOn = (o["focus"] as? JsonPrimitive)?.content == "true"
    return copy(focusApps = allow, focusUntil = if (wasOn && allow.isNotEmpty()) System.currentTimeMillis() + LEGACY_FOCUS_MS else 0)
}

/** 1.3 beta: scheduled looks keyed on the night clock become the hour-based [lookSlots], carrying their wallpaper along. */
private fun Settings.migratedLooks(text: String): Settings {
    if (lookSlots.isNotEmpty()) return this
    if ("\"dayPalette\"" !in text && "\"nightPalette\"" !in text && "\"dayWallpaper\"" !in text && "\"nightWallpaper\"" !in text) return this
    val o = runCatching { json.parseToJsonElement(text).jsonObject }.getOrNull() ?: return this
    fun s(k: String) = (o[k] as? JsonPrimitive)?.takeIf { it.isString }?.content
    fun w(k: String) = s(k)?.let { name -> Wallpaper.entries.firstOrNull { it.name == name } } ?: Wallpaper.NONE
    fun p(name: String) = name.takeIf { it.isNotBlank() }?.let { movedTo[it]?.ifEmpty { "SENTINEL" } ?: it } ?: palette
    val day = s("dayPalette").orEmpty()
    val night = s("nightPalette").orEmpty()
    val dayWall = w("dayWallpaper")
    val nightWall = w("nightWallpaper")
    if (day.isBlank() && night.isBlank() && dayWall == Wallpaper.NONE && nightWall == Wallpaper.NONE) return this
    val daySlot = LookSlot(nightTo, p(day), theme, dayWall)
    val slots = if (nightFrom == nightTo) listOf(daySlot) else listOf(daySlot, LookSlot(nightFrom, p(night), theme, nightWall))
    return copy(lookSlots = slots)
}

/**
 * Homes and clocks that left in 1.3 (DASH, BRIEF's old faces) go from the per-home maps before loading, since a name that no
 * longer exists can't be read and would reset everything.
 */
private val gone = listOf("DASH", "SENTENCE", "DAY_BAR", "SUN_ARC", "NEXT_UP", "SERIF", "GREETING", "DAY_RING", "WORK_HOURS", "UP_NEXT", "WEEK", "TWO_ZONES").map { "\"$it\"" }

private fun withoutGone(text: String): String = if (gone.none { it in text }) text else runCatching {
    val faces = StyleFace.entries.map { it.name }.toSet()
    val o = json.parseToJsonElement(text).jsonObject
    JsonObject(o.mapValues { (k, v) ->
        if (k !in listOf("homeSlots", "homeFaces", "homeCards") || v !is JsonObject) v
        else JsonObject((v - "DASH").filterValues { k != "homeFaces" || (it as? kotlinx.serialization.json.JsonPrimitive)?.content in faces })
    }).toString()
}.getOrDefault(text)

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

private val oldHiddenHeader = Regex("\"showHeader\"\\s*:\\s*false")

/** An install from before the header styles hid its header with showHeader; that wears OFF now. */
private fun Settings.headerCut(text: String): Settings =
    if (headerStyle == HeaderStyle.FULL && "\"headerStyle\"" !in text && oldHiddenHeader.containsMatchIn(text)) copy(headerStyle = HeaderStyle.OFF) else this

/** Readouts that come from the forecast, so weather is fetched for them even with ATMOS off. */
private val skyReadouts = setOf(Readout.WX, Readout.RAIN, Readout.UV, Readout.AIR, Readout.SUN)
val Settings.needsWeather get() = weather != WxMode.OFF || (slots + slotsOf(homeStyle)).any { it in skyReadouts } || usesCard(HomeCard.CHART) && hourChart == HourChart.TEMP

/** Starring a starred palette unstars it; a new star goes first. */
fun starred(favs: List<String>, key: String) = if (key in favs) favs - key else listOf(key) + favs

/** Three weeks: the wait before the first SUPPORT SENTINEL card and between cards. */
const val SUPPORT_EVERY = 21L * 24 * 60 * 60 * 1000

/** Whether the SUPPORT SENTINEL card is due at [now]. */
fun supportDue(s: Settings, now: Long) = !s.supportNever && s.supportAt in 1..now

/** Stars a font, or takes the star off. */
fun Settings.toggleFontFav(id: FontId) = copy(fontFavs = if (id in fontFavs) fontFavs - id else fontFavs + id)

/** Saves the clock and label fonts in use as a pair, first in the list; a pair is kept once. */
fun Settings.savePair() = copy(fontPairs = (listOf(font to body) + fontPairs).distinct())

fun Settings.dropPair(pair: Pair<FontId, FontId>) = copy(fontPairs = fontPairs - pair)
