package dev.tachyon.sentinel.ui.index

import dev.tachyon.sentinel.ui.theme.Feel
import dev.tachyon.sentinel.ui.picked
import dev.tachyon.sentinel.ui.onPicked

import dev.tachyon.sentinel.ui.theme.motion
import dev.tachyon.sentinel.data.underLetter
import androidx.activity.compose.BackHandler
import androidx.compose.ui.geometry.Rect
import androidx.compose.runtime.mutableStateMapOf
import dev.tachyon.sentinel.data.privateUnits
import dev.tachyon.sentinel.ui.softBorder
import dev.tachyon.sentinel.ui.softFill
import androidx.compose.ui.draw.clip
import dev.tachyon.sentinel.ui.SoftSquare
import dev.tachyon.sentinel.ui.SoftTitle
import dev.tachyon.sentinel.ui.LitIcon
import dev.tachyon.sentinel.ui.softPanel
import dev.tachyon.sentinel.ui.soft
import dev.tachyon.sentinel.ui.FavMark
import dev.tachyon.sentinel.data.swipeFav
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.border
import dev.tachyon.sentinel.ui.Lucide
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.animate
import kotlin.math.roundToInt
import dev.tachyon.sentinel.ui.home.warmIcons
import dev.tachyon.sentinel.ui.home.greyed
import dev.tachyon.sentinel.data.focusLocked
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.Icons
import androidx.compose.animation.core.tween
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Velocity
import dev.tachyon.sentinel.ui.theme.Ease

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import dev.tachyon.sentinel.data.AppCategory
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.readableAccent
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.Sort
import dev.tachyon.sentinel.data.label
import dev.tachyon.sentinel.data.type
import dev.tachyon.sentinel.data.move
import dev.tachyon.sentinel.data.visibleApps
import dev.tachyon.sentinel.data.autoLaunchTarget
import dev.tachyon.sentinel.data.AUTO_LAUNCH_DELAY_MS
import dev.tachyon.sentinel.data.AlphaMode
import dev.tachyon.sentinel.data.IndexStyle
import dev.tachyon.sentinel.data.indexNow
import dev.tachyon.sentinel.data.letterIndex
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.brackets
import dev.tachyon.sentinel.ui.settings.Opt
import dev.tachyon.sentinel.ui.settings.OptionButton
import dev.tachyon.sentinel.ui.theme.LocalTextFont
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.indexRailFraction
import dev.tachyon.sentinel.ui.theme.isTwoPane
import dev.tachyon.sentinel.ui.theme.windowWidthDp
import dev.tachyon.sentinel.ui.theme.fold
import dev.tachyon.sentinel.ui.theme.unfold
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.geometry.Offset
import androidx.compose.animation.AnimatedVisibility

@Composable
fun IndexScreen(
    apps: List<AppEntry>, s: Settings, uses: Map<String, Int>, icon: (String) -> ImageBitmap?,
    onLaunch: (String) -> Unit, onHold: (String) -> Unit, onUpdate: ((Settings) -> Settings) -> Unit, onClose: () -> Unit,
    alerts: Map<String, Int> = emptyMap(), onSettings: () -> Unit = {},
    unlock: (() -> Unit) -> Unit = { it() },
    style: IndexStyle = s.indexNow, preview: Boolean = false, lasts: Map<String, Long> = emptyMap(),
) {
    // The root measures the window before any insets or padding so every surface agrees at the breakpoints.
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val screenWidthDp = windowWidthDp(maxWidth)
        val wide = isTwoPane(screenWidthDp)
        // HALF-SHEET DRAWER: on compact screens the INDEX sits in one drawer over home; wide screens keep the full two-pane INDEX
        if (s.indexAsSheet && !preview && !wide) {
            IndexSheet(onClose) { IndexScreen(apps, s.copy(indexAsSheet = false), uses, icon, onLaunch, onHold, onUpdate, onClose, alerts, onSettings, unlock, style, preview, lasts) }
        } else {
            IndexContent(apps, s, uses, icon, onLaunch, onHold, onUpdate, onClose, alerts, onSettings, unlock, style, preview, lasts, screenWidthDp, wide)
        }
    }
}

@Composable
private fun IndexContent(
    apps: List<AppEntry>, s: Settings, uses: Map<String, Int>, icon: (String) -> ImageBitmap?,
    onLaunch: (String) -> Unit, onHold: (String) -> Unit, onUpdate: ((Settings) -> Settings) -> Unit, onClose: () -> Unit,
    alerts: Map<String, Int>, onSettings: () -> Unit, unlock: (() -> Unit) -> Unit,
    style: IndexStyle, preview: Boolean, lasts: Map<String, Long>, screenWidthDp: Float, wide: Boolean,
) {
    // FOCUS MODE: locked apps stay listed, their icons greyed until the session ends
    val focusNow = remember(s.focusUntil) { System.currentTimeMillis() }
    val appIcon: (String) -> ImageBitmap? = { key ->
        icon(key)?.let { if (!preview && focusLocked(s, key, focusNow)) greyed(it) else it }
    }
    // APPEARANCE (07): the other styles draw the INDEX their own way
    if (style != IndexStyle.SENTINEL) return StyledIndex(style, apps, s, uses, lasts, appIcon, onLaunch, onHold, onUpdate, onClose, alerts, onSettings, preview)
    // PRIVATE opens with the fingerprint and closes again whenever the INDEX does
    var unlocked by remember { mutableStateOf(false) }
    val t = LocalTokens.current
    var query by rememberSaveable { mutableStateOf("") }
    // only typing arms auto launch, so a restored or prefilled query never opens an app on its own
    var autoArmed by remember { mutableStateOf(false) }
    // WORK PROFILE TAB: work apps in a tab of their own, with the switch that pauses them
    val all = remember(apps, s, query, uses, lasts) { visibleApps(apps, s, query, unlocked = true, uses, lasts) }
    var work by rememberSaveable { mutableStateOf(false) }
    val hasWork = apps.any { it.userId != 0 }
    val list = remember(all, work, hasWork) { all.filter { !hasWork || (it.userId != 0) == work } }
    val counts = remember(apps, s.hidden, s.categories) {
        apps.filter { it.key !in s.hidden }.groupingBy { it.type(s) }.eachCount()
    }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (s.autoFocus && !preview) focus.requestFocus() }
    val keyboard = LocalSoftwareKeyboardController.current; val focusManager = LocalFocusManager.current
    fun dismiss() { keyboard?.hide(); focusManager.clearFocus() }
    val launch = { key: String -> autoArmed = false; dismiss(); onLaunch(key) }
    val listState = rememberLazyListState()
    // FOCUS SEARCH: the letter on show (null for the whole list), whether the finger is still down, the app it's over, and where each app sits
    val focusState = remember { FocusState() }
    // with icons on, every icon loads once as the INDEX opens, not row by row while scrolling
    LaunchedEffect(s.indexIcons, apps, s.iconPack, s.customIcons) { if (s.indexIcons) warmIcons(list.map { it.key } + apps.map { it.key }, s, icon) }
    LaunchedEffect(listState.isScrollInProgress) { if (listState.isScrollInProgress) dismiss() }
    // AUTO LAUNCH: after a pause (unless off), open the one app the typed query names; never while FOCUS SEARCH is held
    LaunchedEffect(autoArmed, s.autoLaunch, s.autoLaunchPause, query, list) {
        if (!autoArmed || !s.autoLaunch) return@LaunchedEffect
        val target = autoLaunchTarget(list, s, query) ?: return@LaunchedEffect
        if (s.autoLaunchPause) delay(AUTO_LAUNCH_DELAY_MS)
        if (focusState.held) return@LaunchedEffect
        autoArmed = false
        launch(target.key)
    }

    // CUSTOM moves start from the order the user currently sees
    fun move(key: String, dir: Int) = onUpdate { cur ->
        val base = cur.order + apps.map { it.key }.filter { it !in cur.order }.sortedBy { k -> apps.first { it.key == k }.label(cur) }
        cur.copy(order = base.move(key, dir))
    }

    // TYPE and SORT open as a row of choices under the header; picking one closes it
    val sorts = listOf(Sort.AZ to "A–Z", Sort.ZA to "Z–A", Sort.USAGE to "USAGE", Sort.SMART to "SMART", Sort.TYPE to "TYPE", Sort.CUSTOM to "CUSTOM")
    var tab by rememberSaveable { mutableStateOf<String?>(null) }
    val watch = remember { FilterFold() }
    // the search field with SORT and TYPE beside it
    val search = @Composable {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S), Alignment.CenterVertically) {
            BasicTextField(
                query, { query = it; autoArmed = true }, Modifier.weight(1f).height(44.dp).focusRequester(focus).testTag("query"), singleLine = true,
                textStyle = TextStyle(color = t.fg, fontSize = 13.sp, letterSpacing = 0.15.em, fontFamily = LocalTextFont.current),
                cursorBrush = SolidColor(t.fg),
                keyboardOptions = KeyboardOptions(KeyboardCapitalization.Characters, imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { if (s.enterLaunch) list.firstOrNull()?.let { launch(it.key) } ?: dismiss() else dismiss() }),
                decorationBox = { field ->
                    Row(Modifier.fillMaxSize().well(RoundedCornerShape(if (s.soft) 16.dp else 12.dp), s.soft).padding(horizontal = Gap.M), Arrangement.spacedBy(Gap.S), Alignment.CenterVertically) {
                        LineIcon(Lucide.SEARCH, size = 16.dp, color = t.dim, stroke = 2f)
                        Box(Modifier.weight(1f), Alignment.CenterStart) {
                            if (query.isEmpty()) HudText("SEARCH", size = 13.sp, color = t.mute, spacing = 0.15.em)
                            field()
                        }
                    }
                },
            )
            IconTab(Lucide.SORT, "Sort: ${sorts.first { it.first == s.sort }.second}", tab == "SORT" || s.sort != Sort.AZ, Modifier.testTag("sortTab"), s.soft) { tab = if (tab == "SORT") null else "SORT" }
            IconTab(Lucide.FILTER, "Type: ${s.catFilter?.title ?: "all"}", tab == "TYPE" || s.catFilter != null, Modifier.testTag("typeTab"), s.soft) { tab = if (tab == "TYPE") null else "TYPE" }
        }
    }
    // ALL or FAVORITES, what is set, and the open choices; they slide away with the finger as the list scrolls
    val filters: @Composable (Boolean, Boolean) -> Unit = { folded, rail ->
        Column(Modifier.then(if (folded) Modifier.foldAway(watch) else Modifier), verticalArrangement = Arrangement.spacedBy(Gap.S)) {
            if (s.soft) FavTiles(s.favFilter) { fav -> onUpdate { it.copy(favFilter = fav) } }
            else Switch2("ALL UNITS", "FAVORITES", s.favFilter) { fav -> onUpdate { it.copy(favFilter = fav) } }
            if (hasWork) WorkTabs(work, apps.firstOrNull { it.userId != 0 }?.userId ?: 0) { work = it }
            listOfNotNull(s.catFilter?.title, sorts.first { it.first == s.sort }.second.takeIf { s.sort != Sort.AZ }).takeIf { it.isNotEmpty() }?.let { Caption(it.joinToString(" · ")) }
            // categories present on this phone, filled in automatically; tap again to clear
            AnimatedVisibility(tab == "TYPE", enter = unfold(), exit = fold()) {
                val sideways = rememberScrollState()
                Row(Modifier.fillMaxWidth().sidewaysFade(sideways).horizontalScroll(sideways), Arrangement.spacedBy(Gap.Xs)) {
                    OptionButton(Opt("ALL", s.catFilter == null) { onUpdate { it.copy(catFilter = null) }; tab = null })
                    AppCategory.entries.filter { (counts[it] ?: 0) > 0 }.forEach { c ->
                        OptionButton(Opt("${c.title} ${counts[c]}", s.catFilter == c) { onUpdate { it.copy(catFilter = if (it.catFilter == c) null else c) }; tab = null })
                    }
                }
            }
            AnimatedVisibility(tab == "SORT", enter = unfold(), exit = fold()) {
                if (rail) Column(verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
                    sorts.chunked(3).forEach { row ->
                        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.Xs)) {
                            row.forEach { (o, text) -> OptionButton(Opt(text, s.sort == o) { onUpdate { it.copy(sort = o) }; tab = null }, Modifier.weight(1f)) }
                            repeat(3 - row.size) { Box(Modifier.weight(1f)) }
                        }
                    }
                } else Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.Xs)) { sorts.forEach { (o, text) -> OptionButton(Opt(text, s.sort == o) { onUpdate { it.copy(sort = o) }; tab = null }, Modifier.weight(1f)) } }
            }
        }
    }

    Box(Modifier.fillMaxSize().background(t.bg.copy(alpha = .95f)).safeDrawingPadding().imePadding()) {
        @Composable fun IndexHeader() {
            if (s.soft) SoftTitle("INDEX") {
                Caption("${list.size} OF ${apps.size}", Modifier.testTag("indexCount"), color = readableAccent(t.bg))
                SoftSquare(Icons.CLOSE, "Close the INDEX", onClose)
            }
            else Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Gap.S)) {
                    HudText("INDEX", size = 18.sp, display = true, spacing = 0.08.em)
                    Caption("${list.size} OF ${apps.size}", Modifier.padding(bottom = 2.dp).testTag("indexCount"), color = readableAccent(t.bg))
                }
                HudButton(onClose, Modifier.brackets(t.fg)) { HudText("CLOSE", Modifier.padding(horizontal = Gap.L), color = t.soft, spacing = 0.25.em) }
            }
        }
        // folders sit at the top while browsing everything; searching or filtering lists their apps like any other
        val folders = if (query.isBlank() && !s.favFilter && s.catFilter == null) s.folders.mapValues { (_, keys) -> list.filter { it.key in keys } }.filterValues { it.isNotEmpty() } else emptyMap()
        val loose = remember(list, folders) { folders.values.flatten().map { it.key }.toSet().let { inside -> list.filter { it.key !in inside } } }
        val letters = remember(loose, s.labels, folders.size) { letterIndex(loose.map { it.label(s) }).mapValues { it.value + folders.size } }
        val strip = s.alphabet != AlphaMode.OFF && list.size > 12
        val listContent: @Composable BoxScope.() -> Unit = {
            // the list steps back while a letter is on show: faint under a held finger, gone once the letter stays
            LazyColumn(Modifier.fillMaxSize().graphicsLayer { alpha = focusState.fade.value }.padding(start = if (wide) 0.dp else Gap.Page, end = if (s.alphabet != AlphaMode.OFF) StripWidth else if (wide) 0.dp else Gap.Page), listState) {
                val recent = s.recentApps.mapNotNull { k -> apps.firstOrNull { it.key == k } }.take(5)
                if (s.recentRow && query.isBlank() && !s.favFilter && recent.size >= 2 && !work) item(key = "recent") { RecentRow(recent, s, appIcon, launch) { dismiss(); onHold(it) } }
                folders.forEach { (name, inside) ->
                    item(key = "folder_$name") { FolderRow(name, inside, s, alerts, launch, { dismiss(); onHold(it) }, appIcon.takeIf { s.indexIcons }) }
                }
                itemsIndexed(loose, key = { _, a -> a.key }, contentType = { _, _ -> "unit" }) { i, a ->
                    if (s.sort == Sort.TYPE && a.type(s) != loose.getOrNull(i - 1)?.type(s)) Caption("// ${a.type(s).title}", Modifier.padding(top = Gap.L, bottom = Gap.Xs), color = LocalAccent.current)
                    IndexRow(a, i, s, alerts[a.key] ?: 0, launch, { dismiss(); onHold(it) }, if (s.sort == Sort.CUSTOM) ::move else null, appIcon.takeIf { s.indexIcons })
                }
                // PRIVATE waits at the end, behind the fingerprint; the WORK chip keeps it out
                val secret = privateUnits(apps, s)
                if (secret.isNotEmpty() && query.isBlank() && !s.favFilter && s.catFilter == null && !work) item(key = "private") {
                    PrivateCard(secret, unlocked, { unlock { unlocked = true } }, { unlocked = false }) { inside ->
                        inside.forEachIndexed { i, a -> IndexRow(a, i, s, alerts[a.key] ?: 0, launch, { dismiss(); onHold(it) }, null, appIcon.takeIf { s.indexIcons }) }
                    }
                }
                // settings live at the very end of the list, after the last app
                if (query.isBlank() && s.soft) item(key = "settings") {
                    HudButton(onSettings, Modifier.fillMaxWidth().padding(vertical = Gap.L).softPanel().testTag("indexSettings"), label = "System settings") {
                        Row(Modifier.fillMaxWidth().padding(12.dp), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                            LitIcon(Icons.GEAR)
                            HudText("SYSTEM CONFIG", Modifier.weight(1f), size = 10.sp, spacing = 0.18.em)
                            LineIcon(Lucide.CHEVRON_RIGHT, size = 14.dp, color = t.dim, stroke = 2f)
                        }
                    }
                }
                else if (query.isBlank()) item(key = "settings") {
                    HudButton(onSettings, Modifier.fillMaxWidth().padding(vertical = Gap.L).height(56.dp).brackets(t.fg).testTag("indexSettings"), label = "System settings") {
                        Row(Modifier.fillMaxWidth().padding(horizontal = Gap.L), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                            LineIcon(Icons.GEAR, size = 18.dp, stroke = 1.4f)
                            HudText("SYSTEM CONFIG", Modifier.weight(1f), size = 13.sp, display = true, spacing = 0.08.em)
                            HudText("›", color = t.dim)
                        }
                    }
                }
                if (list.isEmpty()) item {
                    HudText(if (s.favFilter && query.isBlank()) "NO FAVORITES // HOLD A UNIT TO ADD" else "NO MATCH // REFINE QUERY",
                        Modifier.padding(vertical = Gap.Xl), color = LocalAccent.current, spacing = 0.2.em)
                }
            }
            if (s.focusSearch) FocusLayer(focusState, list, s, appIcon, launch) { dismiss(); onHold(it) }
            // made once, reading the newest list and launcher when used, so the strip never restarts its gesture
            val latest by rememberUpdatedState(Triple(list, s, launch))
            val hooks = remember(focusState) { focusState.hooks({ latest.first }, { latest.second }) { latest.third(it) } }.takeIf { s.focusSearch }
            if (strip) AlphabetBar(letters, listState, s.alphabet, (folders.size + loose.size).takeIf { query.isBlank() }, hooks)
        }
        if (!wide) Column(Modifier.fillMaxSize().padding(horizontal = Gap.Page, vertical = Gap.M)) {
            IndexHeader()
            if (!s.searchBottom) Column(Modifier.padding(top = Gap.L), verticalArrangement = Arrangement.spacedBy(Gap.S)) { search(); filters(true, false) }
            // the list keeps the same edges in every view, whether or not the strip shows
            Box(Modifier.weight(1f).padding(top = Gap.M).bleed(Gap.Page).nestedScroll(watch).favSwipe(s.favFilter) { fav -> onUpdate { it.copy(favFilter = fav) } }.testTag("indexList")) { listContent.invoke(this) }
            // at the bottom the search sits last, under the thumb and right above the keyboard
            if (s.searchBottom) Column(Modifier.padding(top = Gap.S).imePadding(), verticalArrangement = Arrangement.spacedBy(Gap.S)) { filters(true, false); search() }
        } else Row(Modifier.fillMaxSize().padding(horizontal = Gap.Page, vertical = Gap.M), Arrangement.spacedBy(Gap.L)) {
            val rail = indexRailFraction(screenWidthDp)
            Column(Modifier.weight(rail).fillMaxHeight().verticalScroll(rememberScrollState()).testTag("indexRail")) {
                IndexHeader()
                Column(Modifier.padding(top = Gap.L), verticalArrangement = Arrangement.spacedBy(Gap.S)) { search(); filters(false, true) }
                Caption("TWO COLUMNS", Modifier.padding(top = Gap.L, bottom = Gap.M).testTag("indexRailFoot"), color = t.mute)
            }
            Box(Modifier.weight(1f - rail).fillMaxHeight().padding(top = Gap.S).nestedScroll(watch).favSwipe(s.favFilter) { fav -> onUpdate { it.copy(favFilter = fav) } }.testTag("indexList")) { listContent.invoke(this) }
        }
    }
}

/**
 * The search, its buttons and the switch sit in a tinted field with a hairline edge, so they read on any theme and wallpaper.
 * On pure black (OLED BLACK) the field takes the panel's near-black instead of a grey tint, like the rest of the app.
 */
@Composable
private fun Modifier.well(shape: androidx.compose.ui.graphics.Shape, soft: Boolean = false): Modifier {
    val t = LocalTokens.current
    // 1.3: a soft panel with no edge
    if (soft) return background(softFill(), shape).softBorder(shape)
    return background(if (t.bg == Color.Black) t.panel else t.fg.copy(alpha = .09f), shape).border(1.dp, t.fg.copy(alpha = .22f), shape)
}

/** Swiping the list sideways flips between ALL UNITS and FAVORITES: left for favorites, right for all. The list leans with the finger. */
@Composable
private fun Modifier.favSwipe(fav: Boolean, onFav: (Boolean) -> Unit): Modifier {
    val scope = rememberCoroutineScope(); val lean = remember { Animatable(0f) }
    val now by rememberUpdatedState(fav); val pick by rememberUpdatedState(onFav)
    return graphicsLayer { translationX = lean.value }.pointerInput(Unit) {
        var dx = 0f
        detectHorizontalDragGestures(
            onDragStart = { dx = 0f },
            onDragEnd = { swipeFav(dx / density, now)?.let(pick); scope.launch { lean.animateTo(0f, tween(260, easing = Ease)) } },
            onDragCancel = { scope.launch { lean.animateTo(0f) } },
        ) { c, d -> c.consume(); dx += d; scope.launch { lean.snapTo((dx * .25f).coerceIn(-60f * density, 60f * density)) } }
    }
}

/** A square icon button beside the search; filled while its choices are open or set away from the default. */
@Composable
private fun IconTab(path: String, label: String, on: Boolean, modifier: Modifier, soft: Boolean = false, onClick: () -> Unit) {
    val t = LocalTokens.current; val shape = RoundedCornerShape(if (soft) 14.dp else 12.dp)
    HudButton(onClick, modifier.size(44.dp).then(if (on) Modifier.background(t.fg, shape) else Modifier.well(shape, soft)), label = label) {
        LineIcon(path, size = 18.dp, color = if (on) t.bg else t.fg, stroke = 2f)
    }
}

/** PRIVATE at the end of the INDEX: a locked card that the fingerprint opens into its units, with LOCK to close it again. */
@Composable
private fun PrivateCard(units: List<AppEntry>, open: Boolean, onUnlock: () -> Unit, onLock: () -> Unit, rows: @Composable (List<AppEntry>) -> Unit) {
    val t = LocalTokens.current
    Column(Modifier.fillMaxWidth().padding(top = Gap.L).softPanel(22.dp).testTag("privateUnits"), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        HudButton(if (open) onLock else onUnlock, Modifier.fillMaxWidth(), label = if (open) "Lock private units" else "Unlock private units") {
            Row(Modifier.fillMaxWidth().padding(12.dp), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                LitIcon(if (open) Lucide.LOCK_OPEN else Icons.LOCK)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    HudText("PRIVATE", size = 10.sp, spacing = 0.18.em)
                    HudText(if (open) "LOCKS AGAIN WHEN YOU LEAVE THE INDEX" else "${units.size} UNITS · YOUR FINGERPRINT OPENS IT", size = 7.sp, color = t.dim, spacing = 0.14.em)
                }
                if (open) Box(Modifier.clip(RoundedCornerShape(11.dp)).background(t.fg).padding(horizontal = 11.dp, vertical = 7.dp)) { HudText("LOCK", size = 8.sp, color = t.bg, spacing = 0.16.em) }
                else LineIcon(Lucide.FINGERPRINT, size = 18.dp, stroke = 1.6f)
            }
        }
        if (open) Column(Modifier.padding(start = 6.dp, end = 6.dp, bottom = 6.dp)) { rows(units) }
    }
}

/** 1.3: ALL UNITS and FAVORITES as two soft tiles; the picked one fills in. */
@Composable
private fun FavTiles(fav: Boolean, onPick: (Boolean) -> Unit) {
    val t = LocalTokens.current
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
        for ((text, pick) in listOf("ALL UNITS" to false, "FAVORITES" to true)) {
            val on = fav == pick
            HudButton({ onPick(pick) }, Modifier.weight(1f).height(50.dp).clip(RoundedCornerShape(16.dp)).background(if (on) picked() else softFill()).then(if (on) Modifier else Modifier.softBorder(RoundedCornerShape(16.dp))).testTag(if (pick) "showFavs" else "showAll"), label = text) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                    if (pick) FavMark(on, size = 14.dp, color = if (on) onPicked() else t.fg) else LineIcon(Lucide.GRID, size = 14.dp, color = if (on) onPicked() else t.fg, stroke = 2f)
                    HudText(text, size = 8.sp, color = if (on) onPicked() else t.fg, spacing = 0.16.em)
                }
            }
        }
    }
}

/** Two choices in one track, the picked one under a sliding fill. */
@Composable
private fun Switch2(off: String, on: String, value: Boolean, onPick: (Boolean) -> Unit) {
    val t = LocalTokens.current
    val x by animateFloatAsState(if (value) 1f else 0f, tween(350, easing = Ease), label = "switch")
    Box(Modifier.fillMaxWidth().height(40.dp).well(RoundedCornerShape(12.dp)).padding(3.dp)) {
        Box(Modifier.fillMaxWidth(.5f).fillMaxHeight().layout { m, c -> val p = m.measure(c); layout(p.width, p.height) { p.place((p.width * x).roundToInt(), 0) } }
            .background(picked(), RoundedCornerShape(9.dp)))
        Row(Modifier.fillMaxSize()) {
            for ((text, pick) in listOf(off to false, on to true)) HudButton({ onPick(pick) }, Modifier.weight(1f).fillMaxHeight().testTag(if (pick) "showFavs" else "showAll"), label = text) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (pick) FavMark(true, size = 12.dp, color = if (value) onPicked() else t.fg)
                    HudText(text, size = 10.sp, color = if (value == pick) onPicked() else t.fg, spacing = 0.2.em)
                }
            }
        }
    }
}

/** Widens the content by [edge] on each side, into the page margins, so it can reach the screen edges. */
private fun Modifier.bleed(edge: Dp) = layout { m, c ->
    val extra = (edge * 2).roundToPx()
    val p = m.measure(c.copy(minWidth = c.minWidth + extra, maxWidth = c.maxWidth + extra))
    layout(p.width - extra, p.height) { p.place(-extra / 2, 0) }
}

/** How far the filters have slid away, in pixels, following the list's scroll. */
internal class FilterFold : NestedScrollConnection {
    var full = 0f
    var hidden by mutableFloatStateOf(0f)
    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        // only the finger folds them: a fling goes straight to the list, so a fast flick never stalls while the filters fold
        if (source != NestedScrollSource.UserInput) return Offset.Zero
        val next = (hidden - available.y).coerceIn(0f, full)
        return Offset(0f, hidden - next).also { hidden = next }
    }
    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        if (hidden > 0f && hidden < full) animate(hidden, if (hidden > full / 2) full else 0f, animationSpec = tween(Feel.ms(220), easing = Ease)) { v, _ -> hidden = v }
        return Velocity.Zero
    }
}

/** Lays the filters out as tall as they are still showing, fading as they go; only layout runs while they move. */
internal fun Modifier.foldAway(f: FilterFold) = clipToBounds().layout { m, c ->
    val p = m.measure(c.copy(minHeight = 0, maxHeight = Constraints.Infinity))
    f.full = p.height.toFloat()
    val h = (p.height - f.hidden.roundToInt()).coerceIn(0, p.height)
    layout(p.width, h) { p.placeWithLayer(0, h - p.height) { alpha = if (p.height == 0) 1f else h / p.height.toFloat() } }
}
