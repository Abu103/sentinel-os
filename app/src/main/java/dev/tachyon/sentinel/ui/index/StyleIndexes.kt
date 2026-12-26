package dev.tachyon.sentinel.ui.index
import dev.tachyon.sentinel.ui.theme.motion
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.animation.core.animateDpAsState
import kotlin.math.roundToInt
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.onPlaced
import androidx.compose.runtime.mutableStateMapOf
import dev.tachyon.sentinel.ui.theme.fill2
import androidx.compose.ui.graphics.compositeOver
import dev.tachyon.sentinel.ui.RatioColumn
import dev.tachyon.sentinel.ui.OnBlock
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawWithContent
import dev.tachyon.sentinel.data.AlphaMode
import androidx.compose.foundation.lazy.rememberLazyListState
import dev.tachyon.sentinel.ui.softEdge
import dev.tachyon.sentinel.data.hueOf
import dev.tachyon.sentinel.data.IconHue
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.border
import android.graphics.Bitmap
import dev.tachyon.sentinel.ui.softBorder

import dev.tachyon.sentinel.ui.picked
import dev.tachyon.sentinel.ui.onPicked

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.AUTO_LAUNCH_DELAY_MS
import dev.tachyon.sentinel.data.AppCategory
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.DashMode
import dev.tachyon.sentinel.data.IndexStyle
import dev.tachyon.sentinel.data.MAX_DOCK
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.autoLaunchTarget
import dev.tachyon.sentinel.data.dockKeys
import dev.tachyon.sentinel.data.label
import dev.tachyon.sentinel.data.letterOf
import dev.tachyon.sentinel.data.lettersOf
import dev.tachyon.sentinel.data.modeApps
import dev.tachyon.sentinel.data.mostUsed
import dev.tachyon.sentinel.data.toggleDock
import dev.tachyon.sentinel.data.type
import dev.tachyon.sentinel.data.visibleApps
import dev.tachyon.sentinel.ui.Badge
import dev.tachyon.sentinel.ui.Hatch
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.Lucide
import dev.tachyon.sentinel.ui.SoftSquare
import dev.tachyon.sentinel.ui.SoftTitle
import dev.tachyon.sentinel.ui.home.AppIcon
import dev.tachyon.sentinel.ui.home.ModeTiles
import dev.tachyon.sentinel.ui.home.SoftLabel
import dev.tachyon.sentinel.ui.home.deckGround
import dev.tachyon.sentinel.ui.home.modeIcon
import dev.tachyon.sentinel.ui.home.modeName
import dev.tachyon.sentinel.ui.onColor
import dev.tachyon.sentinel.ui.softFill
import dev.tachyon.sentinel.ui.softPanel
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTextFont
import dev.tachyon.sentinel.ui.theme.LocalTokens
import kotlinx.coroutines.delay
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/** What every INDEX style of APPEARANCE (07) works from: the apps the search leaves, the search itself, and what a tap or a hold does. */
class IndexKit(
    val apps: List<AppEntry>, val list: List<AppEntry>, val s: Settings, val uses: Map<String, Int>, val alerts: Map<String, Int>,
    val icon: (String) -> ImageBitmap?, val query: String, val onQuery: (String) -> Unit, val launch: (String) -> Unit, val hold: (String) -> Unit,
    val close: () -> Unit, val settings: () -> Unit, val update: ((Settings) -> Settings) -> Unit, val focus: FocusRequester,
)

/**
 * The INDEX in one of the APPEARANCE styles. Each keeps search (on top, or at the bottom with its filters when SEARCH AT THE BOTTOM is on),
 * a hold for an app's menu, and SYSTEM CONFIG one tap away. [preview] is APPEARANCE's thumbnail: nothing takes focus.
 */
@Composable
fun StyledIndex(
    style: IndexStyle, apps: List<AppEntry>, s: Settings, uses: Map<String, Int>, icon: (String) -> ImageBitmap?, onLaunch: (String) -> Unit,
    onHold: (String) -> Unit, onUpdate: ((Settings) -> Settings) -> Unit, onClose: () -> Unit, alerts: Map<String, Int>, onSettings: () -> Unit, preview: Boolean,
) {
    val t = LocalTokens.current
    var query by rememberSaveable { mutableStateOf("") }
    var armed by remember { mutableStateOf(false) }
    val list = remember(apps, s, query, uses) { visibleApps(apps, s, query, unlocked = true, uses) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (s.autoFocus && !preview) focus.requestFocus() }
    val keyboard = LocalSoftwareKeyboardController.current; val focusManager = LocalFocusManager.current
    fun dismiss() { keyboard?.hide(); focusManager.clearFocus() }
    val launch = { key: String -> armed = false; dismiss(); onLaunch(key) }
    // AUTO LAUNCH: a typed name only one app starts with opens it after a short pause
    LaunchedEffect(armed, s.autoLaunch, query, list) {
        if (!armed || !s.autoLaunch) return@LaunchedEffect
        val target = autoLaunchTarget(list, s, query) ?: return@LaunchedEffect
        delay(AUTO_LAUNCH_DELAY_MS); armed = false; launch(target.key)
    }
    val kit = IndexKit(apps, list, s, uses, alerts, icon, query, { query = it; armed = true }, launch, { dismiss(); onHold(it) }, onClose, onSettings, onUpdate, focus)
    Box(Modifier.fillMaxSize().background(t.bg.copy(alpha = .95f)).testTag("index_${style.name}")) {
        when (style) {
            IndexStyle.CLASSIC -> ClassicIndex(kit)
            IndexStyle.SIGNAL -> SignalIndex(kit)
            IndexStyle.DASH -> DashIndex(kit)
            IndexStyle.DECK -> DeckIndex(kit)
            IndexStyle.COLUMNS -> ColumnsIndex(kit)
            IndexStyle.BRIEF -> BriefIndex(kit)
            IndexStyle.BANDS -> BandsIndex(kit)
            IndexStyle.SENTINEL -> Unit
        }
    }
}

// ---------- the parts the styles share

/** The search field: [deco] is its look, [lead] what sits before the text, [trail] what after it. GO opens the first match. */
@Composable
private fun IndexKit.Field(
    placeholder: String, modifier: Modifier = Modifier, deco: Modifier = Modifier.softPanel(16.dp), height: Dp = 46.dp,
    lead: @Composable () -> Unit = { LineIcon(Lucide.SEARCH, size = 15.dp, color = LocalTokens.current.dim, stroke = 2f) },
    trail: @Composable RowScope.() -> Unit = {},
) {
    val t = LocalTokens.current
    BasicTextField(
        query, onQuery, modifier.fillMaxWidth().height(height).focusRequester(focus).testTag("query"), singleLine = true,
        textStyle = TextStyle(color = t.fg, fontSize = 11.sp, letterSpacing = 0.14.em, fontFamily = LocalTextFont.current),
        cursorBrush = SolidColor(t.fg),
        keyboardOptions = KeyboardOptions(KeyboardCapitalization.Characters, imeAction = ImeAction.Go),
        keyboardActions = KeyboardActions(onGo = { if (s.enterLaunch) list.firstOrNull()?.let { launch(it.key) } }),
        decorationBox = { field ->
            Row(Modifier.fillMaxSize().then(deco).padding(start = 14.dp, end = 8.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                lead()
                Box(Modifier.weight(1f), Alignment.CenterStart) {
                    if (query.isEmpty()) HudText(placeholder, size = 11.sp, color = t.dim, spacing = 0.14.em)
                    field()
                }
                trail()
            }
        },
    )
}

/** The 1.3 HUD line on top of each style. */
@Composable
private fun IndexHud(s: Settings) {
    val t = LocalTokens.current
    if (!s.showHeader) return
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        HudText("UNIT //", size = 7.5.sp, color = t.dim, spacing = 0.22.em, raw = true)
        HudText(s.unitId, size = 7.5.sp, spacing = 0.22.em, raw = true)
        HudText("SEC_INDEX", size = 7.5.sp, color = t.dim, spacing = 0.22.em, raw = true)
        Spacer(Modifier.weight(1f))
        Box(Modifier.size(6.dp).background(LocalAccent.current))
        HudText(s.statusWord, size = 7.5.sp, color = t.dim, spacing = 0.22.em)
    }
}

/** A title with the hatch, a short count, and SYSTEM CONFIG and close at its right. */
@Composable
private fun IndexKit.Title(text: String, sub: String, rawSub: Boolean = false) = SoftTitle(text, Modifier.padding(top = 10.dp, bottom = 12.dp)) {
    HudText(sub, size = 7.5.sp, color = LocalTokens.current.dim, spacing = 0.16.em, raw = rawSub)
    SoftSquare(Icons.GEAR, "System settings", settings, Modifier.testTag("indexSettings"))
    SoftSquare(Icons.CLOSE, "Close the INDEX", close)
}

/**
 * A style's page: the HUD line and its [title], then the list, with the search and the [filters] under the title, or together
 * at the bottom, in thumb reach and right above the keyboard, when SEARCH AT THE BOTTOM is on.
 */
@Composable
private fun IndexKit.Page(title: @Composable ColumnScope.() -> Unit, field: @Composable () -> Unit, filters: (@Composable () -> Unit)? = null, body: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 10.dp)) {
        // the filters slide away with the finger as the list scrolls and come back on the way up, as on SENTINEL's INDEX
        val fold = remember { FilterFold() }
        IndexHud(s)
        title()
        if (!s.searchBottom) Column(Modifier.padding(bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { field(); filters?.let { Box(Modifier.foldAway(fold)) { it() } } }
        // with the bar at the bottom the list fades out above it instead of being cut through its icons
        Column(Modifier.weight(1f).fillMaxWidth().nestedScroll(fold).fadeEdges(bottom = if (s.searchBottom) 24.dp else 0.dp)) { body() }
        if (s.searchBottom) Column(Modifier.imePadding().padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { filters?.let { Box(Modifier.foldAway(fold)) { it() } }; field() }
    }

/** An app as its icon with the name under it. */
@Composable
private fun IndexKit.Cell(a: AppEntry, size: Dp, modifier: Modifier = Modifier, label: Float = 8.5f) {
    val t = LocalTokens.current
    HudButton({ launch(a.key) }, modifier, label = a.label(s), onLongClick = { hold(a.key) }) {
        Column(Modifier.padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box {
                AppIcon(a.key, s, icon, size)
                alerts[a.key]?.let { Badge(it, Modifier.align(Alignment.TopEnd).offset(4.dp, (-4).dp)) }
            }
            // a little room either side, so two long names never run into each other
            HudText(a.label(s), Modifier.padding(horizontal = 4.dp), size = label.sp, color = t.fg, spacing = 0.1.em, raw = true, scroll = false)
        }
    }
}

/** An app as one rounded row: icon, name, waiting signals, and [end]. */
@Composable
private fun IndexKit.Line(a: AppEntry, size: Dp = 40.dp, end: @Composable RowScope.() -> Unit = {}) {
    HudButton({ launch(a.key) }, Modifier.fillMaxWidth().height(size + 14.dp), label = a.label(s), onLongClick = { hold(a.key) }) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            AppIcon(a.key, s, icon, size)
            HudText(a.label(s), Modifier.weight(1f), size = 10.sp, spacing = 0.16.em, raw = true, scroll = false)
            alerts[a.key]?.let { Badge(it) }
            end()
        }
    }
}

/** Apps [columns] across in rows, for a lazy list. */
private fun androidx.compose.foundation.lazy.LazyListScope.grid(kit: IndexKit, apps: List<AppEntry>, columns: Int, size: Dp, label: Float = 8.5f, tag: String = "all") =
    items(apps.chunked(columns), key = { row -> "$tag:${row.first().key}" }) { row ->
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
            row.forEach { with(kit) { Cell(it, size, Modifier.weight(1f), label) } }
            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }

@Composable
private fun NoMatch(kit: IndexKit) = HudText(if (kit.query.isBlank()) "NO UNITS HERE" else "NO MATCH // REFINE QUERY", Modifier.padding(vertical = 24.dp), size = 8.sp, color = LocalAccent.current, spacing = 0.2.em)

// ---------- CLASSIC: NEW UNITS, then every app four across

@Composable
private fun ClassicIndex(kit: IndexKit) {
    val ctx = LocalContext.current
    // apps installed in the last week that aren't in the dock yet
    val fresh by produceState(emptyList<AppEntry>(), kit.apps, kit.s.dock) {
        val week = System.currentTimeMillis() - 7L * 24 * 3_600_000
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            kit.apps.filter { a -> a.key !in kit.s.dockKeys && a.key !in kit.s.hidden && a.key !in kit.s.privateApps &&
                runCatching { ctx.packageManager.getPackageInfo(a.pkg, 0).firstInstallTime > week }.getOrDefault(false) }.take(3)
        }
    }
    kit.Page({ kit.Title("UNITS", "${kit.list.size} APPS") }, { kit.Field("SEARCH") }) {
        LazyColumn(Modifier.fillMaxSize()) {
            if (kit.query.isBlank() && fresh.isNotEmpty()) item(key = "new") { NewUnits(kit, fresh) }
            grid(kit, kit.list, 4, 58.dp)
            if (kit.list.isEmpty()) item { NoMatch(kit) }
        }
    }
}

@Composable
private fun NewUnits(kit: IndexKit, fresh: List<AppEntry>) {
    val t = LocalTokens.current; val full = kit.s.dockKeys.size >= MAX_DOCK
    Column(Modifier.fillMaxWidth().padding(bottom = 12.dp).softPanel(22.dp).padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 6.dp).testTag("newUnits")) {
        SoftLabel("NEW UNITS", Modifier.padding(bottom = 4.dp))
        fresh.forEach { a ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                AppIcon(a.key, kit.s, kit.icon, 40.dp)
                HudText(a.label(kit.s), Modifier.weight(1f), size = 10.sp, spacing = 0.16.em, raw = true, scroll = false)
                HudButton({ kit.update { it.toggleDock(a.key) } }, Modifier.height(30.dp).clip(RoundedCornerShape(11.dp)).background(if (full) t.line(.08f) else t.fg), label = "Add ${a.label(kit.s)} to the dock") {
                    HudText(if (full) "DOCK FULL" else "ADD TO DOCK", Modifier.padding(horizontal = 11.dp), size = 7.5.sp, color = if (full) t.dim else t.bg, spacing = 0.16.em)
                }
            }
        }
    }
}

// ---------- SIGNAL: a letter wheel, then the apps by how much you open them

@Composable
private fun SignalIndex(kit: IndexKit) {
    val t = LocalTokens.current
    var letter by rememberSaveable { mutableStateOf<Char?>(null) }
    val shown = remember(kit.list, letter, kit.uses) { kit.list.filter { letter == null || letterOf(it.label(kit.s)) == letter }.sortedByDescending { kit.uses[it.key] ?: 0 } }
    val top = (kit.uses.values.maxOrNull() ?: 0).coerceAtLeast(1)
    kit.Page({
        kit.Title("INDEX", "BY USE")
        LetterWheel(kit, letter, shown.size) { letter = if (letter == it) null else it }
        Spacer(Modifier.height(10.dp))
    }, { kit.Field("SEARCH") }) {
        LazyColumn(Modifier.fillMaxSize()) {
            items(shown, key = { it.key }) { a ->
                kit.Line(a, 44.dp) {
                    Column(Modifier.width(64.dp), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        HudText("${kit.uses[a.key] ?: 0}×", size = 7.5.sp, color = t.dim, spacing = 0.1.em, raw = true)
                        Box(Modifier.fillMaxWidth().height(3.dp).clip(CircleShape).background(t.line(.1f))) {
                            Box(Modifier.fillMaxWidth(((kit.uses[a.key] ?: 0).toFloat() / top).coerceAtLeast(.04f)).fillMaxHeight().background(LocalAccent.current))
                        }
                    }
                }
            }
            if (shown.isEmpty()) item { NoMatch(kit) }
        }
    }
}

/** The alphabet round a soft card: drag to spin it, tap a letter for only its apps, tap it again for all. */
@Composable
private fun LetterWheel(kit: IndexKit, letter: Char?, count: Int, onPick: (Char) -> Unit) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val has = remember(kit.list) { lettersOf(kit.list, kit.s).toSet() }
    var spin by remember { mutableFloatStateOf(0f) }
    Box(Modifier.fillMaxWidth().softPanel(24.dp).padding(vertical = 8.dp), Alignment.Center) {
        Box(Modifier.size(220.dp).pointerInput(Unit) {
            detectDragGestures { c, _ ->
                val mid = Offset(size.width / 2f, size.height / 2f)
                val a0 = atan2(c.previousPosition.y - mid.y, c.previousPosition.x - mid.x); val a1 = atan2(c.position.y - mid.y, c.position.x - mid.x)
                c.consume(); spin += Math.toDegrees((a1 - a0).toDouble()).toFloat()
            }
        }.testTag("letterWheel"), Alignment.Center) {
            ('A'..'Z').forEachIndexed { i, c ->
                val a = Math.toRadians((i * 360.0 / 26) + spin); val on = c == letter; val live = c in has
                Box(Modifier.offset((sin(a) * 93).dp, (-cos(a) * 93).dp).size(28.dp).clip(RoundedCornerShape(9.dp)).background(if (on) accent else t.bg.copy(alpha = 0f))
                    .then(if (live) Modifier.clickable { onPick(c) } else Modifier), Alignment.Center) {
                    HudText("$c", size = 11.sp, color = if (on) onColor(accent) else if (live) t.fg else t.line(.22f), display = true, spacing = 0.em, raw = true)
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                HudText(letter?.toString() ?: "A–Z", size = 40.sp, display = true, spacing = 0.em, raw = true)
                HudText("$count UNITS", size = 7.5.sp, color = t.dim, spacing = 0.16.em)
            }
        }
    }
}

// ---------- DASH: the modes, their four apps on cards, then everything else

@Composable
private fun DashIndex(kit: IndexKit) {
    val accent = LocalAccent.current
    var mode by rememberSaveable { mutableStateOf(DashMode.WORK) }
    val cards = remember(kit.apps, kit.s, kit.uses, mode) { modeApps(kit.apps, kit.s, kit.uses, mode) }
    var hue by rememberSaveable { mutableStateOf<IconHue?>(null) }
    val hues = rememberHues(kit)
    val counts = remember(hues, kit.list) { kit.list.groupingBy { hues[it.key] ?: IconHue.MONO }.eachCount() }
    val rest = (if (kit.query.isBlank() && hue == null) kit.list.filter { a -> cards.none { it.key == a.key } } else kit.list).filter { hue == null || hues[it.key] == hue }
    val modeLine = if (dev.tachyon.sentinel.ui.theme.LocalPt.current) "MODO ${modeName(mode)}" else "$mode MODE"
    kit.Page({ kit.Title("YOUR APPS", modeLine, rawSub = true) }, { kit.Field("SEARCH UNITS") }, { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { ModeTiles(mode) { mode = it }; HueRow(counts, hue) { hue = it } } }) {
        LazyColumn(Modifier.fillMaxSize()) {
            if (kit.query.isBlank() && hue == null && cards.isNotEmpty()) item(key = "cards") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    cards.chunked(2).forEach { pair ->
                        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                            pair.forEach { a ->
                                HudButton({ kit.launch(a.key) }, Modifier.weight(1f).softPanel(20.dp), label = a.label(kit.s), onLongClick = { kit.hold(a.key) }) {
                                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        AppIcon(a.key, kit.s, kit.icon, 44.dp)
                                        HudText(a.label(kit.s), size = 9.5.sp, spacing = 0.16.em, raw = true, scroll = false)
                                        HudText(kit.alerts[a.key]?.let { "$it NEW" } ?: a.type(kit.s).title.substringBefore(' '), size = 7.sp, color = accent, spacing = 0.16.em)
                                    }
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                    SoftLabel("EVERYTHING ELSE", Modifier.padding(top = 6.dp, bottom = 4.dp))
                }
            }
            items(rest, key = { it.key }) { kit.Line(it) }
            if (rest.isEmpty() && cards.isEmpty()) item { NoMatch(kit) }
        }
    }
}

// ---------- DECK: a dark header card on the lighter ground, its round button and search pill at the bottom

@Composable
private fun DeckIndex(kit: IndexKit) {
    val t = LocalTokens.current
    var most by rememberSaveable { mutableStateOf(false) }
    var hue by rememberSaveable { mutableStateOf<IconHue?>(null) }
    val hues = rememberHues(kit)
    val counts = remember(hues, kit.list) { kit.list.groupingBy { hues[it.key] ?: IconHue.MONO }.eachCount() }
    val pinned = remember(kit.apps, kit.s, kit.uses) { (kit.s.favs.mapNotNull { k -> kit.apps.firstOrNull { it.key == k } } + mostUsed(kit.apps, kit.s, kit.uses, 3)).distinctBy { it.key }.take(3) }
    val shown = remember(kit.list, most, kit.uses, pinned, kit.query, hue, hues) {
        // a color picked shows every app of that color, the pinned ones too
        val rest = if (kit.query.isBlank() && hue == null) kit.list.filter { a -> pinned.none { it.key == a.key } } else kit.list.filter { hue == null || hues[it.key] == hue }
        if (most) rest.sortedByDescending { kit.uses[it.key] ?: 0 } else rest
    }
    val topApp = remember(kit.apps, kit.uses) { mostUsed(kit.apps, kit.s, kit.uses, 1).firstOrNull() }
    Column(Modifier.fillMaxSize().background(deckGround())) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)).background(t.bg).softBorder(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)).statusBarsPadding().padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 18.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                SoftSquare(Icons.LEFT, "Back", kit.close)
                HudText("UNIT // ${kit.s.unitId} · SEC_INDEX", Modifier.weight(1f), size = 9.sp, color = t.dim, spacing = 0.16.em, raw = true)
                SoftSquare(Icons.GEAR, "System settings", kit.settings, Modifier.testTag("indexSettings"))
            }
            Row(Modifier.fillMaxWidth().padding(top = 16.dp), Arrangement.SpaceBetween, Alignment.Bottom) {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    HudText("INDEX", size = 38.sp, display = true, spacing = 0.em)
                    HudText(listOfNotNull("${kit.list.size} UNITS", if (most) "MOST USED FIRST" else "A–Z", hue?.name).joinToString(" · "), size = 9.sp, color = t.dim, spacing = 0.16.em)
                }
                topApp?.let { a ->
                    Column(Modifier.softPanel(16.dp).padding(horizontal = 12.dp, vertical = 9.dp), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        HudText("MOST USED", size = 8.5.sp, color = t.dim, spacing = 0.16.em)
                        HudText("${a.label(kit.s)} · ${kit.uses[a.key] ?: 0}×", size = 10.sp, spacing = 0.14.em, raw = true)
                    }
                }
            }
        }
        // the grid fades out above the bar instead of being cut through its icons
        val fold = remember { FilterFold() }
        LazyColumn(Modifier.weight(1f).fillMaxWidth().nestedScroll(fold).fadeEdges(bottom = 28.dp).padding(horizontal = 14.dp)) {
            if (kit.query.isBlank() && hue == null && pinned.isNotEmpty()) item(key = "pinned") {
                Column {
                    SoftLabel("PINNED", Modifier.padding(top = 14.dp, bottom = 8.dp))
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                        pinned.forEach { a -> Box(Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).background(t.bg).softBorder(RoundedCornerShape(20.dp)).padding(vertical = 8.dp), Alignment.Center) { kit.Cell(a, 52.dp, label = 9f) } }
                        repeat(3 - pinned.size) { Spacer(Modifier.weight(1f)) }
                    }
                    SoftLabel("ALL UNITS", Modifier.padding(top = 14.dp, bottom = 8.dp))
                }
            }
            else item(key = "gap") { Spacer(Modifier.height(14.dp)) }
            grid(kit, shown, 5, 50.dp, 8f)
            if (shown.isEmpty()) item { NoMatch(kit) }
        }
        Column(Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // the order and the colors on one line; it scrolls sideways when the colors run past the edge, fading at the edge it can still go to
            val sideways = rememberScrollState()
            Row(Modifier.fillMaxWidth().foldAway(fold).sidewaysFade(sideways)
                .horizontalScroll(sideways), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                listOf("A–Z" to false, "MOST" to true).forEach { (word, pick) ->
                    val on = most == pick
                    HudButton({ most = pick }, Modifier.height(30.dp).clip(RoundedCornerShape(11.dp)).background(if (on) picked() else t.bg), label = word) {
                        HudText(word, Modifier.padding(horizontal = 12.dp), size = 9.5.sp, color = if (on) onPicked() else t.fg, spacing = 0.16.em)
                    }
                }
                if (counts.isNotEmpty()) Box(Modifier.padding(horizontal = 2.dp).size(1.dp, 18.dp).background(softEdge()))
                IconHue.entries.filter { (counts[it] ?: 0) > 0 }.forEach { h -> Swatch(h, counts[h] ?: 0, hue == h) { hue = if (hue == h) null else h } }
            }
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                HudButton(kit.close, Modifier.size(54.dp).clip(CircleShape).background(t.fg), label = "Home") { LineIcon(Lucide.GRID, size = 20.dp, color = t.bg, stroke = 2f) }
                kit.Field("SEARCH", Modifier.weight(1f), deco = Modifier.clip(RoundedCornerShape(27.dp)).background(t.bg).softBorder(RoundedCornerShape(27.dp)), height = 54.dp)
            }
        }
    }
}

/** A color in the filter: its dot, ringed in the accent while it's on; tap again to show every color. */
@Composable
internal fun Swatch(h: IconHue, count: Int, on: Boolean, onClick: () -> Unit) {
    val ring = if (on) LocalAccent.current else Color.Transparent
    HudButton(onClick, Modifier.size(30.dp).border(2.dp, ring, CircleShape).padding(5.dp).clip(CircleShape).background(Color(h.swatch)).testTag("hue_${h.name}"), label = "${h.name} · $count") {}
}

/** Each app's [IconHue], worked out from its icon off the main thread, again as more icons load. */
@Composable
private fun rememberHues(kit: IndexKit) = rememberHues(kit.apps, kit.icon)

@Composable
internal fun rememberHues(apps: List<AppEntry>, icon: (String) -> ImageBitmap?): Map<String, IconHue> {
    val loaded = apps.count { icon(it.key) != null }
    return produceState(emptyMap(), apps, loaded) {
        value = withContext(Dispatchers.Default) { apps.associate { a -> a.key to (icon(a.key)?.let(::iconHue) ?: IconHue.MONO) } }
    }.value
}

/** The color filter as its own row: a dot per color the apps have, tap one to show only it, again for all. */
@Composable
internal fun HueRow(counts: Map<IconHue, Int>, hue: IconHue?, modifier: Modifier = Modifier, pick: (IconHue?) -> Unit) {
    if (counts.size < 2) return
    val sideways = rememberScrollState()
    Row(modifier.fillMaxWidth().sidewaysFade(sideways).horizontalScroll(sideways),
        Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
        IconHue.entries.filter { (counts[it] ?: 0) > 0 }.forEach { h -> Swatch(h, counts[h] ?: 0, hue == h) { pick(if (hue == h) null else h) } }
    }
}

// a small copy is plenty to tell the main color, and fast
internal fun iconHue(img: ImageBitmap): IconHue = runCatching {
    val bmp = img.asAndroidBitmap().let { if (it.config == Bitmap.Config.HARDWARE) it.copy(Bitmap.Config.ARGB_8888, false) else it }
    val small = Bitmap.createScaledBitmap(bmp, 24, 24, true)
    hueOf(IntArray(24 * 24).also { small.getPixels(it, 0, 24, 0, 0, 24, 24) })
}.getOrDefault(IconHue.MONO)

// ---------- COLUMNS: POSTER's index, the names in two columns

@Composable
private fun ColumnsIndex(kit: IndexKit) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    // a letter heads each run of apps, two columns under it; a run never shares a row with the next letter's
    val groups = remember(kit.list, kit.s.labels) { kit.list.groupBy { letterOf(it.label(kit.s)) } }
    // where each letter's header sits in the list, for the A–Z strip: a header, then its rows of two
    val letters = remember(groups) { var at = 0; groups.mapValues { (_, apps) -> at.also { at += 1 + (apps.size + 1) / 2 } } }
    val listState = rememberLazyListState()
    kit.Page({
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            HudText("UNITS", Modifier.weight(1f), size = 52.sp, display = true, spacing = (-0.03).em)
            SoftSquare(Icons.GEAR, "System settings", kit.settings, Modifier.testTag("indexSettings"))
            SoftSquare(Icons.CLOSE, "Close the INDEX", kit.close)
        }
        Hatch(Modifier.padding(top = 8.dp, bottom = 10.dp).width(60.dp))
    }, {
        val line = t.fg
        kit.Field("SEARCH", deco = Modifier.drawBehind { drawRect(line, Offset(0f, size.height - 1.5.dp.toPx()), androidx.compose.ui.geometry.Size(size.width, 1.5.dp.toPx())) },
            trail = { HudText("${kit.list.size}", size = 7.5.sp, color = t.dim, spacing = 0.1.em, raw = true) })
    }) {
        Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize().padding(end = if (kit.s.alphabet != AlphaMode.OFF) StripWidth else 0.dp), listState) {
            groups.forEach { (letter, apps) ->
                item(key = "letter_$letter") {
                    Row(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 4.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                        HudText("$letter", size = 14.sp, color = accent, display = true, spacing = 0.em, raw = true)
                        Box(Modifier.weight(1f).height(1.dp).background(t.line(.1f)))
                    }
                }
                items(apps.chunked(2), key = { it.first().key }) { pair ->
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
                        pair.forEach { a ->
                            HudButton({ kit.launch(a.key) }, Modifier.weight(1f).height(56.dp), label = a.label(kit.s), onLongClick = { kit.hold(a.key) }) {
                                Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), Arrangement.spacedBy(9.dp), Alignment.CenterVertically) {
                                    Box { AppIcon(a.key, kit.s, kit.icon, 40.dp); kit.alerts[a.key]?.let { Box(Modifier.align(Alignment.TopEnd).size(8.dp).clip(CircleShape).background(accent)) } }
                                    // long names wrap to a second line instead of scrolling
                                    HudText(a.label(kit.s), Modifier.weight(1f), size = 10.5.sp, display = true, spacing = 0.02.em, maxLines = 2, raw = true, style = TextStyle(lineHeight = 13.sp))
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
            if (kit.list.isEmpty()) item { NoMatch(kit) }
        }
        if (kit.s.alphabet != AlphaMode.OFF && kit.list.size > 12) AlphabetBar(letters, listState, kit.s.alphabet)
        }
    }
}

// ---------- BRIEF: one floating panel

@Composable
private fun BriefIndex(kit: IndexKit) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    var kind by rememberSaveable { mutableStateOf<AppCategory?>(null) }
    val kinds = remember(kit.apps, kit.s) { kit.apps.filter { it.key !in kit.s.hidden }.map { it.type(kit.s) }.distinct().sortedBy { it.ordinal } }
    val shown = kit.list.filter { kind == null || it.type(kit.s) == kind }
    val most = if (kit.query.isBlank() && kind == null) mostUsed(kit.apps, kit.s, kit.uses, 4) else emptyList()
    val bar = @Composable {
        kit.Field("SEARCH OR LAUNCH", deco = Modifier.clip(RoundedCornerShape(16.dp)).background(t.bg.copy(alpha = .4f)).softBorder(RoundedCornerShape(16.dp)), lead = { HudText("›", size = 14.sp, color = accent, display = true, raw = true) })
    }
    val fold = remember { FilterFold() }
    // where each chip sits in its row, so the picked one's pill can slide over to the next pick
    val spots = remember { mutableStateMapOf<AppCategory?, Pair<Int, Int>>() }
    val chips = @Composable {
        val sideways = rememberScrollState(); val density = LocalDensity.current; val at = spots[kind]
        val x by animateDpAsState(with(density) { (at?.first ?: 0).toDp() }, motion(320), label = "pill")
        val w by animateDpAsState(with(density) { (at?.second ?: 0).toDp() }, motion(320), label = "pill")
        Box(Modifier.fillMaxWidth().foldAway(fold).sidewaysFade(sideways).horizontalScroll(sideways)) {
            if (at != null) Box(Modifier.offset(x = x).width(w).height(30.dp).clip(RoundedCornerShape(11.dp)).background(picked()))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                (listOf<AppCategory?>(null) + kinds).forEach { k ->
                    val on = kind == k
                    HudButton({ kind = k }, Modifier.height(30.dp).onPlaced { spots[k] = it.positionInParent().x.roundToInt() to it.size.width }
                        .clip(RoundedCornerShape(11.dp)).background(if (on) Color.Transparent else t.bg.copy(alpha = .4f)), label = k?.title ?: "ALL") {
                        HudText(k?.title?.substringBefore(' ') ?: "ALL", Modifier.padding(horizontal = 11.dp), size = 7.5.sp, color = if (on) onPicked() else t.fg, spacing = 0.16.em)
                    }
                }
            }
        }
    }
    Box(Modifier.fillMaxSize().safeDrawingPadding().padding(12.dp)) {
        Column(Modifier.fillMaxSize().clip(RoundedCornerShape(28.dp)).background(softFill()).padding(start = 14.dp, end = 14.dp, top = 18.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    HudText("YOUR UNITS.", size = 14.sp, spacing = 0.12.em)
                    HudText("${shown.size} APPS", size = 14.sp, color = t.dim, spacing = 0.12.em)
                }
                SoftSquare(Icons.GEAR, "System settings", kit.settings, Modifier.testTag("indexSettings"))
                SoftSquare(Icons.CLOSE, "Close the INDEX", kit.close)
            }
            if (!kit.s.searchBottom) Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { bar(); chips() }
            LazyColumn(Modifier.weight(1f).fillMaxWidth().nestedScroll(fold).fadeEdges(bottom = if (kit.s.searchBottom) 24.dp else 0.dp).padding(top = 4.dp)) {
                if (most.isNotEmpty()) {
                    item(key = "mostLabel") { SoftLabel("MOST USED", Modifier.padding(top = 12.dp, bottom = 8.dp)) }
                    grid(kit, most, 4, 58.dp, tag = "most")
                    item(key = "allLabel") { SoftLabel("EVERYTHING", Modifier.padding(top = 6.dp, bottom = 8.dp)) }
                } else item(key = "gap") { Spacer(Modifier.height(10.dp)) }
                grid(kit, shown, 4, 54.dp)
                if (shown.isEmpty()) item { NoMatch(kit) }
            }
            if (kit.s.searchBottom) Column(Modifier.imePadding().padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { chips(); bar() }
            else Spacer(Modifier.height(12.dp))
        }
    }
}

// ---------- BANDS: a flat block for each kind of app, as tall as the number of apps in it

@Composable
private fun BandsIndex(kit: IndexKit) {
    val t = LocalTokens.current
    val groups = remember(kit.list, kit.s) { kit.list.groupBy { it.type(kit.s) }.toList().sortedBy { it.first.ordinal } }
    var open by rememberSaveable { mutableStateOf<AppCategory?>(null) }
    val searching = kit.query.isNotBlank()
    val ground = t.fg.copy(alpha = .07f).compositeOver(t.bg)
    val colors = listOf(LocalAccent.current, t.fg, fill2(), ground)
    val field = @Composable { OnBlock(ground) { Box(Modifier.fillMaxWidth().background(ground)) { kit.Field("SEARCH", deco = Modifier, height = 54.dp) } } }
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        IndexHud(kit.s)
        OnBlock(t.fg) {
            val ink = LocalTokens.current
            Row(Modifier.fillMaxWidth().background(t.fg).padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 8.dp), Arrangement.spacedBy(4.dp), Alignment.Bottom) {
                HudText("INDEX", Modifier.weight(1f), size = 34.sp, display = true, spacing = (-0.02).em)
                HudText("${kit.list.size} UNITS", Modifier.padding(bottom = 16.dp, end = 4.dp), size = 7.5.sp, color = ink.dim, spacing = 0.2.em, raw = true)
                HudButton(kit.settings, Modifier.testTag("indexSettings"), label = "System settings") { LineIcon(Icons.GEAR, size = 18.dp, color = ink.fg, stroke = 2f) }
                HudButton(kit.close, label = "Close the INDEX") { LineIcon(Icons.CLOSE, size = 18.dp, color = ink.fg, stroke = 2f) }
            }
        }
        if (!kit.s.searchBottom) field()
        // searching opens every block with a match; otherwise one opens at a time and the rest fold to a line
        val opened = if (searching) null else open?.takeIf { o -> groups.any { it.first == o } }
        if (groups.isEmpty()) Box(Modifier.fillMaxWidth().weight(1f)) { NoMatch(kit) }
        else RatioColumn(groups.map { it.first }, groups.map { (k, apps) -> if (searching) apps.size.toFloat() else if (opened == null) apps.size / 3f else if (k == opened) 1f else 0f },
            groups.map { (k, _) -> if (searching || k == opened) 92.dp else if (opened == null) 58.dp else 34.dp }, Modifier.fillMaxWidth().weight(1f)) { n, m ->
            val (kind, apps) = groups[n]; val color = colors[n % colors.size]
            val on = searching || kind == opened; val shut = !on && opened != null
            OnBlock(color) {
                Column(m.background(color).testTag("band_${kind.name}")) {
                    HudButton({ if (!searching) open = if (open == kind) null else kind }, Modifier.fillMaxWidth().height(if (shut) 34.dp else 50.dp), label = kind.title) {
                        Row(Modifier.fillMaxSize().padding(horizontal = 16.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                            HudText(kind.title.substringBefore(' '), Modifier.weight(1f), size = if (shut) 11.sp else 22.sp, display = true, spacing = 0.em)
                            if (!on) HudText("${apps.size} · ${apps.take(3).joinToString(" · ") { it.label(kit.s).uppercase() }}", Modifier.weight(1f, fill = false), size = 7.sp,
                                color = LocalTokens.current.dim, spacing = 0.14.em, raw = true, scroll = false)
                        }
                    }
                    if (on) LazyColumn(Modifier.weight(1f).fillMaxWidth().fadeEdges(bottom = 24.dp).padding(horizontal = 16.dp)) { items(apps, key = { it.key }) { NameRow(kit, it) } }
                }
            }
        }
        if (kit.s.searchBottom) Box(Modifier.imePadding()) { field() }
    }
}

/** An app as its name in big type, BANDS' way: a tap opens it, a hold its menu. */
@Composable
private fun NameRow(kit: IndexKit, a: AppEntry) {
    val t = LocalTokens.current
    HudButton({ kit.launch(a.key) }, Modifier.fillMaxWidth(), label = a.label(kit.s), onLongClick = { kit.hold(a.key) }) {
        Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            HudText(a.label(kit.s), Modifier.weight(1f), size = 22.sp, display = true, spacing = 0.em, raw = true, scroll = false)
            kit.alerts[a.key]?.takeIf { it > 0 }?.let { HudText("%02d".format(it), size = 8.sp, color = t.dim, spacing = 0.1.em, raw = true) }
        }
    }
}

/** Fades content out over [start], [end] and [bottom] dp at those edges instead of cutting it off there. */
internal fun Modifier.fadeEdges(start: Dp = 0.dp, end: Dp = 0.dp, bottom: Dp = 0.dp) = if (start == 0.dp && end == 0.dp && bottom == 0.dp) this
else graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }.drawWithContent {
    drawContent()
    val clear = Color.Transparent; val solid = Color.Black
    if (start > 0.dp) drawRect(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(clear, solid), 0f, start.toPx()), blendMode = androidx.compose.ui.graphics.BlendMode.DstIn)
    if (end > 0.dp) drawRect(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(solid, clear), size.width - end.toPx(), size.width), blendMode = androidx.compose.ui.graphics.BlendMode.DstIn)
    if (bottom > 0.dp) drawRect(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(solid, clear), size.height - bottom.toPx(), size.height), blendMode = androidx.compose.ui.graphics.BlendMode.DstIn)
}

/** A row that scrolls sideways fades at each edge it can still scroll to, so nothing looks cut off. */
internal fun Modifier.sidewaysFade(state: androidx.compose.foundation.ScrollState) = fadeEdges(start = if (state.canScrollBackward) 24.dp else 0.dp, end = if (state.canScrollForward) 24.dp else 0.dp)
