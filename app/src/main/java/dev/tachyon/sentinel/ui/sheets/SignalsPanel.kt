package dev.tachyon.sentinel.ui.sheets

import androidx.compose.material3.Text
import dev.tachyon.sentinel.ui.theme.Feel
import dev.tachyon.sentinel.ui.picked
import dev.tachyon.sentinel.ui.onPicked

import dev.tachyon.sentinel.ui.softBorder
import dev.tachyon.sentinel.ui.onColor
import dev.tachyon.sentinel.ui.LitIcon
import dev.tachyon.sentinel.ui.softPanel
import dev.tachyon.sentinel.ui.softFill
import dev.tachyon.sentinel.ui.SoftTitle
import dev.tachyon.sentinel.ui.soft
import dev.tachyon.sentinel.ui.FavMark
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.Pin
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.Signal
import dev.tachyon.sentinel.data.SignalKind
import dev.tachyon.sentinel.data.isOf
import dev.tachyon.sentinel.data.PARCEL_STEPS
import dev.tachyon.sentinel.data.scopedKey
import dev.tachyon.sentinel.data.SignalRow
import dev.tachyon.sentinel.data.agoText
import dev.tachyon.sentinel.data.label
import dev.tachyon.sentinel.data.pinnedFirst
import dev.tachyon.sentinel.data.signalRows
import dev.tachyon.sentinel.data.togglePin
import dev.tachyon.sentinel.data.PanelStyle
import dev.tachyon.sentinel.data.peopleFirst
import dev.tachyon.sentinel.data.person
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.Lucide
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalTextFont
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalMotion
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.iconFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.sign
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.drawWithContent

/** A row of the list: a section label, the update card, or a signal. */
private sealed interface Item { val key: String }
private data class Heading(val text: String) : Item { override val key get() = "label:$text" }
private data object News : Item { override val key = "update" }
private data class Entry(val row: SignalRow, val pinned: Boolean) : Item { override val key get() = row.key }
/** STACKS: over a fanned-out stack, the app's name with FOLD and CLEAR; [section] scopes its list key. */
private data class StackTop(val id: String, val count: Int, val sig: Signal, val section: String = "") : Item {
    override val key get() = scopedKey(section, "stack:$id")
}

/**
 * SIGNALS: the notification panel that drops from the top. Pinned signals sit on top and outlive their notification;
 * the rest fall under LAST HOUR and EARLIER. Swipe right to pin, left to dismiss; pull the panel up to close it.
 */
@Composable
fun SignalsPanel(
    signals: List<Signal>, apps: List<AppEntry>, s: Settings, icon: (AppEntry?, String) -> ImageBitmap?,
    onOpen: (Signal) -> Unit, onClear: () -> Unit, onClose: () -> Unit, onDismiss: (Signal) -> Unit = {}, update: UpdateCard? = null,
    onPins: ((List<Pin>) -> List<Pin>) -> Unit = {}, now: Long = remember { System.currentTimeMillis() },
    onCopyCode: (Signal) -> Unit = {}, onCallBack: (Signal) -> Unit = {}, onReply: (Signal, String) -> Boolean = { _, _ -> false },
    onMarkRead: (Signal) -> Unit = {},
    notes: List<String> = emptyList(), onNote: () -> Unit = {}, onClearNote: (Int) -> Unit = {},
) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val motion = LocalMotion.current
    val scope = rememberCoroutineScope()
    val drop = remember { Animatable(if (motion) 1f else 0f) }
    LaunchedEffect(Unit) { drop.animateTo(0f, tween(Feel.ms(400), easing = CubicBezierEasing(.32f, .72f, 0f, 1f))) }
    // pulled up past a quarter of its height, or flung, it closes; otherwise it settles back
    var pulled by remember { mutableFloatStateOf(0f) }
    var height by remember { mutableFloatStateOf(1f) }
    fun settle(speed: Float) = scope.launch {
        if (pulled > height / 4 || speed < -1800f) onClose() else animate(pulled, 0f, animationSpec = tween(Feel.ms(220))) { v, _ -> pulled = v }
    }
    val appFor = remember(apps) { apps.associateBy { it.pkg to it.userId } }
    // a private unit's signals still come in, but nameless and with the text hidden
    fun hush(sig: Signal) = appFor[sig.pkg to sig.userId]?.key in s.privateApps
    val privatePkgs = remember(apps, s.privateApps) { apps.filter { it.key in s.privateApps }.map { it.pkg }.toSet() }
    val iconOf: (AppEntry?, String) -> ImageBitmap? = { a, p -> if (p in privatePkgs) null else icon(a, p) }
    fun nameOf(sig: Signal) = if (hush(sig)) "PRIVATE UNIT" else appFor[sig.pkg to sig.userId]?.label(s) ?: sig.app.ifBlank { sig.pkg }.uppercase()
    var open by remember { mutableStateOf(emptySet<String>()) }
    var only by remember { mutableStateOf<String?>(null) }
    val fresh = s.panelStyle == PanelStyle.CARDS || s.panelStyle == PanelStyle.TIMELINE
    val stacks = s.panelStyle == PanelStyle.STACKS
    // ORIGINAL in the 1.3 look gets count tiles under its title; tap one to show only that kind
    val tiles = s.soft && !fresh && !stacks
    var picked by remember { mutableStateOf(SignalKind.ALL) }
    val kind = if (tiles) picked else SignalKind.ALL
    val (pinned, rest) = remember(signals, s.pins, s.vips) { pinnedFirst(signals, s.pins).let { (p, r) -> p to peopleFirst(r, s.vips) } }
    val chips = remember(pinned, rest) { (pinned + rest).groupBy { "${it.pkg}/${it.userId}" }.map { (id, g) -> Triple(id, g.first(), g.size) } }
    // an app whose signals all went no longer filters
    val filter = only?.takeIf { id -> chips.any { it.first == id } }
    val items = remember(pinned, rest, open, filter, kind, s.groupSignals, update != null, now, fresh, stacks) {
        fun shown(l: List<Signal>) = l.filter { (filter == null || "${it.pkg}/${it.userId}" == filter) && it.isOf(kind) }
        val all = filter == null && kind == SignalKind.ALL
        // missed calls (and, in the new styles, login codes) wait on top, under the pins
        val (missed, other) = shown(rest).partition { it.missed || (fresh && it.code.isNotEmpty()) }
        // deliveries gather under PARCELS, nearest to the door first
        val (parcels, plain) = other.partition { it.parcel >= 0 }
        val (recent, older) = plain.partition { now - it.time < 3_600_000 }
        // STACKS: every app is one stack, the newest on top; an open stack is its name, then every card
        fun rows(l: List<Signal>, section: String): List<Item> = if (!stacks) signalRows(l, open, s.groupSignals, section).map { Entry(it, false) }
            else l.groupBy { "${it.pkg}/${it.userId}" }.flatMap { (id, g) ->
                when {
                    g.size == 1 -> listOf(Entry(SignalRow(g[0], section = section), false))
                    id in open -> listOf(StackTop(id, g.size, g[0], section)) + g.map { Entry(SignalRow(it, section = section), false) }
                    else -> listOf(Entry(SignalRow(g[0], g.size, section = section), false))
                }
            }
        buildList {
            val top = shown(pinned)
            if (top.isNotEmpty() || (update != null && all)) add(Heading("PINNED"))
            if (update != null && all) add(News)
            top.forEach { add(Entry(SignalRow(it, section = "pinned"), true)) }
            if (missed.isNotEmpty()) { add(Heading(if (fresh) "NOW" else "MISSED")); missed.forEach { add(Entry(SignalRow(it, section = "missed"), false)) } }
            if (parcels.isNotEmpty()) { val coming = parcels.count { it.parcel < 4 }; add(Heading(if (coming == 0) "PARCELS" else if (fresh) "ON THE WAY · $coming" else "PARCELS · $coming ON THE WAY")); parcels.sortedByDescending { it.parcel }.forEach { add(Entry(SignalRow(it, section = "parcels"), false)) } }
            if (recent.isNotEmpty()) { add(Heading("LAST HOUR")); addAll(rows(recent, "recent")) }
            if (older.isNotEmpty()) { add(Heading("EARLIER")); addAll(rows(older, "older")) }
        }
    }
    val corner = if (s.soft) 28.dp else 22.dp
    Box(Modifier.fillMaxSize().imePadding()) {
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = 1f - (pulled / height).coerceIn(0f, 1f) }.background(Color.Black.copy(alpha = .6f))
            .clickable(remember { MutableInteractionSource() }, null, onClickLabel = "Close signals", onClick = onClose))
        Column(
            Modifier.fillMaxWidth().onSizeChanged { height = it.height.toFloat().coerceAtLeast(1f) }
                .graphicsLayer { translationY = -size.height * drop.value - pulled }
                .clip(RoundedCornerShape(bottomStart = corner, bottomEnd = corner)).background(t.panel).drawWithContent {
                    drawContent()
                    // the OLED edge fades out toward the top, where the screen's own rounded corners would cut it;
                    // it follows the panel's own corner, half a line in, so the clip never shaves it
                    if (t.edge.alpha > 0f) {
                        val w = 1.dp.toPx(); val r = CornerRadius(corner.toPx() - w / 2)
                        drawPath(Path().apply { addRoundRect(RoundRect(w / 2, -w, size.width - w / 2, size.height - w / 2, CornerRadius.Zero, CornerRadius.Zero, r, r)) },
                            Brush.verticalGradient(0f to Color.Transparent, .55f to t.edge), style = Stroke(w))
                    }
                }
                .draggable(rememberDraggableState { d -> pulled = (pulled - d).coerceAtLeast(0f) }, Orientation.Vertical, onDragStopped = { v -> settle(v) })
                .testTag("signals").statusBarsPadding().padding(top = Gap.L),
        ) {
            if (fresh) BigCount(signals, s.pins.size)
            else if (s.soft) SoftTitle("SIGNALS", Modifier.padding(horizontal = Gap.Page)) {
                Box(Modifier.heightIn(min = 22.dp).clip(RoundedCornerShape(8.dp)).background(accent).padding(horizontal = 7.dp), Alignment.Center) {
                    HudText("${signals.size}", size = 10.sp, color = onColor(accent), display = true, spacing = 0.em)
                }
                NotePencil(onNote)
            }
            else Column(Modifier.padding(horizontal = Gap.Page), verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
                HudText("SIGNALS", size = 18.sp, display = true, spacing = 0.08.em)
                Caption("${signals.size.toString().padStart(2, '0')} ACTIVE" + if (s.pins.isEmpty()) "" else " · ${s.pins.size.toString().padStart(2, '0')} PINNED", color = accent)
            }
            // SIGNALS QUICK NOTE's pencil sits by the count; the 1.3 title carries it, the other headers get it on a line of their own
            if (fresh || !s.soft) Row(Modifier.fillMaxWidth().padding(horizontal = Gap.Page, vertical = 4.dp), Arrangement.End) { NotePencil(onNote) }
            if (tiles) CountTiles(pinned + rest, picked) { k -> picked = if (k == picked) SignalKind.ALL else k }
            if (chips.size > 1) { if (fresh) AppBubbles(chips, filter, { only = it }, ::nameOf, iconOf, appFor, s) else Chips(chips, filter, { only = it }, ::nameOf, iconOf, appFor, s) }
            else Box(Modifier.height(Gap.M))
            LazyColumn(Modifier.heightIn(max = 470.dp).padding(horizontal = 14.dp)) {
                // quick notes stay pinned on top until cleared
                notes.forEachIndexed { i, note -> item("note_$i") { NoteCard(note, Modifier.animateItem()) { onClearNote(i) } } }
                items(items, key = { it.key }) { item ->
                    when (item) {
                        is Heading -> SectionLabel(item.text)
                        is News -> update?.let { PinnedUpdate(it) }
                        is StackTop -> StackTopRow(nameOf(item.sig), item.count, { open = open - item.id }) { rest.filter { "${it.pkg}/${it.userId}" == item.id }.forEach(onDismiss) }
                        is Entry -> {
                            val row = item.row; val sig = row.sig; val head = row.group > 0
                            // a folded group dismisses its own signals; pinned ones from that app stay
                            val all = if (head) rest.filter { "${it.pkg}/${it.userId}" == row.id } else listOf(sig)
                            val onTap: () -> Unit = { if (head) open = if (row.id in open) open - row.id else open + row.id else if (!sig.gone) onOpen(sig) }
                            val quiet = hush(sig); val ss = if (quiet) s.copy(previews = false) else s; val owner = if (quiet) null else appFor[sig.pkg to sig.userId]
                            if (s.panelStyle == PanelStyle.TIMELINE) TimelineRow(row, nameOf(sig), item.pinned, agoText(now, sig.time), ss, iconOf, owner,
                                expanded = row.id in open, onTap = onTap, onPin = { onPins { togglePin(it, sig) } },
                                onDismiss = { all.forEach(onDismiss) }, modifier = Modifier.animateItem(),
                                onCopy = { onCopyCode(sig) }, onCall = { onCallBack(sig) }, onReply = { onReply(sig, it) }, onMarkRead = { onMarkRead(sig) })
                            else SignalCard(row, nameOf(sig), item.pinned, agoText(now, sig.time), ss, iconOf, owner,
                                expanded = row.id in open, onTap = onTap, stack = stacks,
                                onPin = { onPins { togglePin(it, sig) } },
                                onDismiss = { all.forEach(onDismiss) }, modifier = Modifier.animateItem(),
                                onCopy = { onCopyCode(sig) }, onCall = { onCallBack(sig) }, onReply = { onReply(sig, it) }, onMarkRead = { onMarkRead(sig) })
                        }
                    }
                }
                if (items.isEmpty() && notes.isEmpty()) item("empty") { Caption("NO ACTIVE SIGNALS", Modifier.padding(vertical = Gap.L, horizontal = 4.dp)) }
            }
            // the bottom edge is the handle: pull it up to close; CLEAR sits at its right, where the thumb already is, and leaves pins alone
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = Gap.S), Arrangement.spacedBy(Gap.S), Alignment.CenterVertically) {
                HudButton(onClose, Modifier.weight(1f).height(48.dp).testTag("closeSignals"), label = "Close signals") {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.size(36.dp, 4.dp).background(t.line(.25f), RoundedCornerShape(2.dp)))
                        HudText("PULL UP TO CLOSE", size = 8.sp, color = t.dim, spacing = 0.26.em)
                    }
                }
                if (signals.size > s.pins.count { p -> signals.any { it.key == p.key } }) {
                    val shape = RoundedCornerShape(if (s.soft) 12.dp else 8.dp)
                    HudButton(onClear, Modifier.height(36.dp).clip(shape).then(if (s.soft) Modifier.background(t.fg) else Modifier.border(1.dp, t.edgeOr(t.line(.18f)), shape)).testTag("clearSignals")) {
                        HudText(if (s.pins.isEmpty()) "CLEAR" else "CLEAR · KEEPS PINS", Modifier.padding(horizontal = Gap.M), size = 9.sp, color = if (s.soft) t.bg else t.soft, spacing = 0.2.em)
                    }
                }
            }
        }
    }
}

/** STACKS: an open stack's name and count, FOLD to close it again, CLEAR for every card in it. */
@Composable
private fun StackTopRow(name: String, count: Int, onFold: () -> Unit, onClear: () -> Unit) {
    val t = LocalTokens.current
    Row(Modifier.fillMaxWidth().padding(start = 4.dp, top = Gap.S, bottom = 4.dp).testTag("stackTop"), Arrangement.spacedBy(Gap.S), Alignment.CenterVertically) {
        HudText("$name · $count", Modifier.weight(1f), size = 9.sp, color = t.dim, spacing = 0.24.em)
        HudButton(onFold, Modifier.height(32.dp).testTag("foldStack"), label = "Fold $name") { HudText("FOLD ▴", Modifier.padding(horizontal = Gap.S), size = 8.sp, spacing = 0.2.em) }
        HudButton(onClear, Modifier.height(32.dp), label = "Clear all $count from $name") { HudText("CLEAR ×$count", Modifier.padding(horizontal = Gap.S), size = 8.sp, color = LocalAccent.current, spacing = 0.2.em) }
    }
}

/** One chip per app with how many it has; tapping one shows only that app, tapping it again shows all. */
@Composable
private fun Chips(
    chips: List<Triple<String, Signal, Int>>, only: String?, onPick: (String?) -> Unit, nameOf: (Signal) -> String,
    icon: (AppEntry?, String) -> ImageBitmap?, appFor: Map<Pair<String, Int>, AppEntry>, s: Settings,
) {
    val t = LocalTokens.current
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = Gap.M), Arrangement.spacedBy(6.dp)) {
        @Composable fun chip(id: String?, text: String, count: Int, sig: Signal?) {
            val on = only == id; val shape = RoundedCornerShape(if (s.soft) 11.dp else 8.dp)
            HudButton({ onPick(if (on) null else id) }, Modifier.height(32.dp).clip(shape).background(if (on) picked() else if (s.soft) softFill() else Color.Transparent)
                .then(if (s.soft) (if (on) Modifier else Modifier.softBorder(shape)) else Modifier.border(1.dp, if (on) picked() else t.line(.14f), shape)).testTag("chip_${id ?: "all"}"), label = "Only $text") {
                Row(Modifier.padding(start = if (sig == null) 10.dp else 4.dp, end = 10.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                    if (sig != null) AppTile(sig, appFor[sig.pkg to sig.userId], icon, s, 22.dp)
                    HudText(text, size = 9.sp, color = if (on) onPicked() else t.soft, spacing = 0.16.em)
                    HudText("$count", size = 9.sp, color = (if (on) onPicked() else t.soft).copy(alpha = .6f), spacing = 0.1.em)
                }
            }
        }
        chip(null, "ALL", chips.sumOf { it.third }, null)
        chips.forEach { (id, sig, n) -> chip(id, nameOf(sig), n, sig) }
    }
}

@Composable
private fun SectionLabel(text: String) {
    val t = LocalTokens.current
    Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = Gap.M, bottom = Gap.S), Arrangement.spacedBy(Gap.S), Alignment.CenterVertically) {
        Box(Modifier.size(3.dp, 11.dp).background(LocalAccent.current))
        HudText(text, size = 9.sp, color = t.dim, spacing = 0.28.em)
        Box(Modifier.weight(1f).height(1.dp).background(t.line(.1f)))
    }
}

/** The app's icon in a small rounded tile; apps without a launcher entry (screenshots, system) still have one. */
@Composable
private fun AppTile(sig: Signal, app: AppEntry?, icon: (AppEntry?, String) -> ImageBitmap?, s: Settings, size: androidx.compose.ui.unit.Dp) {
    val t = LocalTokens.current; val shape = RoundedCornerShape(size / 4)
    Box(Modifier.size(size).clip(shape).background(t.line(.04f)).border(1.dp, t.line(.2f), shape), Alignment.Center) {
        val bmp by produceState<ImageBitmap?>(null, app?.key, sig.pkg) { value = withContext(Dispatchers.IO) { icon(app, sig.pkg) } }
        bmp?.let { Image(it, null, Modifier.size(size * .6f), colorFilter = iconFilter(s.iconStyle)) }
    }
}

/**
 * A signal as a card. Swiping sideways shows what letting go will do: right pins (or unpins), left dismisses;
 * past a third of the width it happens, a shorter swipe springs back. A folded group shows its stack behind it.
 */
@Composable
private fun SignalCard(
    row: SignalRow, name: String, pinned: Boolean, ago: String, s: Settings, icon: (AppEntry?, String) -> ImageBitmap?, app: AppEntry?,
    expanded: Boolean, onTap: () -> Unit, onPin: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier,
    onCopy: () -> Unit = {}, onCall: () -> Unit = {}, onReply: (String) -> Boolean = { false }, onMarkRead: () -> Unit = {}, stack: Boolean = false,
) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val scope = rememberCoroutineScope()
    val sig = row.sig; val head = row.group > 0; val kid = row.inGroup
    val fresh = s.panelStyle == PanelStyle.CARDS
    val shape = RoundedCornerShape(if (s.soft) 20.dp else if (fresh) 18.dp else 12.dp)
    val card = if (s.soft) softFill() else t.line(.05f).compositeOver(t.panel)
    val dx = remember { Animatable(0f) }
    var width by remember { mutableFloatStateOf(1f) }
    // the card moves and the reveal fades in the draw phase; only the side of the swipe recomposes, not every frame
    val side by remember { derivedStateOf { sign(dx.value) } }
    fun reach() = (abs(dx.value) / (width / 3)).coerceIn(0f, 1f)
    val dismissLabel = if (head) "Dismiss all ${row.group} from $name" else "Dismiss $name"
    Box(modifier.fillMaxWidth().padding(start = if (kid) 22.dp else 0.dp, bottom = if (head && !expanded) 16.dp else 6.dp)) {
        if (head && !expanded) {
            // the stack: two edges under the card, each a little narrower
            Box(Modifier.matchParentSize().padding(horizontal = 18.dp).offset(y = 10.dp).clip(shape).background(t.line(.025f).compositeOver(t.panel)))
            Box(Modifier.matchParentSize().padding(horizontal = 9.dp).offset(y = 5.dp).clip(shape).background(t.line(.04f).compositeOver(t.panel)).border(1.dp, t.line(.06f), shape))
        }
        // what the swipe will do, under the card
        if (side != 0f) Row(Modifier.matchParentSize().graphicsLayer { alpha = reach() }.clip(shape).background(if (side > 0) accent.copy(alpha = .2f) else t.line(.07f))
            .padding(horizontal = 18.dp), Arrangement.spacedBy(Gap.S), Alignment.CenterVertically) {
            if (side > 0 && !head) {
                LineIcon(if (pinned) Lucide.PIN_OFF else Lucide.PIN, size = 16.dp, color = accent)
                HudText(if (pinned) "UNPIN" else "PIN", size = 9.sp, color = accent, spacing = 0.24.em)
            }
            Box(Modifier.weight(1f))
            if (side < 0) {
                HudText(if (head) "DISMISS ${row.group}" else "DISMISS", size = 9.sp, spacing = 0.24.em)
                LineIcon(Icons.CLOSE, size = 14.dp)
            }
        }
        HudButton(onTap, Modifier.fillMaxWidth().onSizeChanged { width = it.width.toFloat().coerceAtLeast(1f) }
            .graphicsLayer { translationX = dx.value }.clip(shape).background(card)
            .then(if (pinned) Modifier.border(1.dp, accent.copy(alpha = .55f), shape) else if (s.soft) Modifier.softBorder(shape) else Modifier.border(1.dp, t.edgeOr(t.line(.08f)), shape))
            .then(if (head) Modifier.testTag("group_${sig.pkg}") else Modifier.testTag("signal_${sig.key}"))
            .semantics {
                customActions = listOfNotNull(
                    CustomAccessibilityAction(dismissLabel) { onDismiss(); true },
                    if (head) null else CustomAccessibilityAction(if (pinned) "Unpin" else "Pin") { onPin(); true },
                )
            }
            .pointerInput(sig.key, head, pinned) {
                detectHorizontalDragGestures(
                    onDragEnd = { scope.launch {
                        when {
                            dx.value < -width / 3 -> { dx.animateTo(-width * 1.1f, tween(180)); onDismiss() }
                            dx.value > width / 3 && !head -> { dx.animateTo(0f, tween(200)); onPin() }
                            else -> dx.animateTo(0f, tween(200))
                        }
                    } },
                    onDragCancel = { scope.launch { dx.animateTo(0f) } },
                    // a group's head cannot be pinned, so it only gives a little to the right
                ) { change, d -> change.consume(); scope.launch { dx.snapTo(dx.value + if (head && dx.value + d > 0) d / 4 else d) } }
            }) {
            Row(Modifier.fillMaxWidth().padding(start = 11.dp, top = 11.dp, bottom = 11.dp, end = if (head) 11.dp else 0.dp), Arrangement.spacedBy(11.dp), Alignment.Top) {
                AppTile(sig, app, icon, s, if (kid) 26.dp else 34.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    if (!kid) Row(horizontalArrangement = Arrangement.spacedBy(Gap.S), verticalAlignment = Alignment.CenterVertically) {
                        Row(Modifier.weight(1f), Arrangement.spacedBy(Gap.S), Alignment.CenterVertically) {
                            HudText(name, Modifier.weight(1f, fill = false), size = 10.sp, display = true, spacing = 0.08.em)
                            if (sig.person in s.vips) FavMark(true, Modifier.testTag("vipMark"), 11.dp)
                            if (head) HudText("×${row.group} ${if (expanded) "▴" else "▾"}", size = 9.sp, color = accent, spacing = 0.1.em)
                        }
                        HudText(ago, size = 9.sp, color = t.dim, spacing = 0.14.em)
                    }
                    if (fresh && !head && sig.code.isNotEmpty() && s.previews) HudText(sig.code.chunked(3).joinToString(" "), size = 22.sp, display = true, spacing = 0.12.em)
                    else HudText(if (s.previews) listOf(sig.title, sig.text).filter { it.isNotBlank() }.joinToString(" — ") else "CONTENT HIDDEN",
                        size = 11.sp, color = t.soft, spacing = 0.02.em, maxLines = 2)
                    if (sig.gone) HudText("CLEARED BY THE APP · KEPT", size = 8.sp, color = accent, spacing = 0.22.em)
                    else {
                        // a stack's top card is a whole signal: its steps and buttons stay on it
                        if ((!head || stack) && sig.parcel >= 0) ParcelSteps(sig.parcel, s.soft)
                        if ((!head || stack) && (sig.code.isNotEmpty() || sig.missed || sig.replies != null || sig.markRead)) SignalActions(sig, s.previews, onCopy, onCall, onReply, onMarkRead)
                    }
                }
                if (head && stack) HudButton(onDismiss, Modifier.size(40.dp).testTag("clearStack_${sig.pkg}"), label = dismissLabel) { LineIcon(Icons.CLOSE, size = 12.dp, color = t.dim) }
                if (!head) HudButton(onPin, Modifier.size(40.dp), label = if (pinned) "Unpin $name" else "Pin $name") {
                    LineIcon(Lucide.PIN, size = 14.dp, color = if (pinned) accent else t.dim, stroke = if (pinned) 2f else 1.5f)
                }
            }
        }
    }
}

/** The new styles' header: how many signals, big, and what needs you in a few coral chips. */
@Composable
private fun BigCount(signals: List<Signal>, pins: Int) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val notes = listOfNotNull(
        signals.count { it.missed }.takeIf { it > 0 }?.let { "$it MISSED" },
        signals.count { it.code.isNotEmpty() }.takeIf { it > 0 }?.let { "$it CODE" },
        signals.count { it.parcel >= 0 }.takeIf { it > 0 }?.let { "$it PARCEL" },
    )
    Row(Modifier.fillMaxWidth().padding(horizontal = Gap.Page).testTag("bigCount"), Arrangement.spacedBy(Gap.M), Alignment.Bottom) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            HudText(signals.size.toString().padStart(2, '0'), size = 34.sp, display = true)
            HudText("SIGNALS" + if (pins > 0) " · $pins PINNED" else "", size = 10.sp, spacing = 0.24.em)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            notes.forEach { HudText(it, Modifier.clip(RoundedCornerShape(10.dp)).background(accent.copy(alpha = .16f)).padding(10.dp, 5.dp), size = 8.sp, color = accent, spacing = 0.14.em) }
        }
    }
}

/** ORIGINAL's count tiles in the 1.3 look: ALL, MISSED, CODES, PARCELS, each a soft tile with its number. A missed call lights its tile; empty kinds dim. */
@Composable
private fun CountTiles(signals: List<Signal>, picked: SignalKind, onPick: (SignalKind) -> Unit) {
    val t = LocalTokens.current
    val icons = mapOf(SignalKind.ALL to Lucide.INBOX, SignalKind.MISSED to Lucide.PHONE_MISSED, SignalKind.CODES to Lucide.KEY, SignalKind.PARCELS to Lucide.PACKAGE)
    Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = Gap.M).testTag("countTiles"), Arrangement.spacedBy(6.dp)) {
        SignalKind.entries.forEach { k ->
            val n = signals.count { it.isOf(k) }; val on = k == picked
            val shape = RoundedCornerShape(16.dp)
            HudButton({ onPick(k) }, Modifier.weight(1f).graphicsLayer { alpha = if (n == 0 && !on) .45f else 1f }.softPanel(16.dp)
                .then(if (on) Modifier.border(1.5.dp, t.fg, shape) else Modifier).semantics { selected = on }.testTag("count_${k.name}"), label = "Show ${k.name.lowercase()}") {
                Column(Modifier.fillMaxWidth().padding(9.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LitIcon(icons.getValue(k), 24.dp, hot = k == SignalKind.MISSED && n > 0)
                    HudText(n.toString().padStart(2, '0'), size = 18.sp, display = true, spacing = 0.em)
                    HudText(k.name, size = 7.sp, color = t.dim, spacing = 0.14.em)
                }
            }
        }
    }
}

/** The new styles' filter: each app as its round icon with a count; tap one to show only it, again for all. */
@Composable
private fun AppBubbles(
    chips: List<Triple<String, Signal, Int>>, only: String?, onPick: (String?) -> Unit, nameOf: (Signal) -> String,
    icon: (AppEntry?, String) -> ImageBitmap?, appFor: Map<Pair<String, Int>, AppEntry>, s: Settings,
) {
    val t = LocalTokens.current
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = Gap.Page, vertical = Gap.M), Arrangement.spacedBy(10.dp)) {
        chips.forEach { (id, sig, n) ->
            val on = only == id
            HudButton({ onPick(if (on) null else id) }, Modifier.size(46.dp).graphicsLayer { alpha = if (only != null && !on) .35f else 1f; scaleX = if (on) 1.08f else 1f; scaleY = scaleX }
                .testTag("chip_$id"), label = "Only ${nameOf(sig)}") {
                AppTile(sig, appFor[sig.pkg to sig.userId], icon, s, 38.dp)
                HudText("$n", Modifier.align(Alignment.TopEnd).clip(CircleShape).background(t.fg).padding(horizontal = 5.dp), size = 9.sp, color = t.bg, spacing = 0.em)
            }
        }
    }
}

/**
 * TIMELINE: one thin line down the left; each signal hangs off it at its time, its app's icon on the line (ringed when pinned),
 * no box. Swipe right to pin, left to dismiss, like the cards.
 */
@Composable
private fun TimelineRow(
    row: SignalRow, name: String, pinned: Boolean, ago: String, s: Settings, icon: (AppEntry?, String) -> ImageBitmap?, app: AppEntry?,
    expanded: Boolean, onTap: () -> Unit, onPin: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier,
    onCopy: () -> Unit = {}, onCall: () -> Unit = {}, onReply: (String) -> Boolean = { false }, onMarkRead: () -> Unit = {},
) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val scope = rememberCoroutineScope()
    val sig = row.sig; val head = row.group > 0
    val dx = remember { Animatable(0f) }
    var width by remember { mutableFloatStateOf(1f) }
    val line = t.line(.14f)
    Box(modifier.fillMaxWidth().onSizeChanged { width = it.width.toFloat().coerceAtLeast(1f) }
        .drawBehind { drawRect(line, Offset(50.dp.toPx(), 0f), Size(1.5.dp.toPx(), size.height)) }
        .graphicsLayer { translationX = dx.value }
        .then(if (head) Modifier.testTag("group_${sig.pkg}") else Modifier.testTag("signal_${sig.key}"))
        .semantics {
            customActions = listOfNotNull(
                CustomAccessibilityAction(if (head) "Dismiss all ${row.group} from $name" else "Dismiss $name") { onDismiss(); true },
                if (head) null else CustomAccessibilityAction(if (pinned) "Unpin" else "Pin") { onPin(); true },
            )
        }
        .pointerInput(sig.key, head, pinned) {
            detectHorizontalDragGestures(
                onDragEnd = { scope.launch {
                    when {
                        dx.value < -width / 3 -> { dx.animateTo(-width * 1.1f, tween(180)); onDismiss() }
                        dx.value > width / 3 && !head -> { dx.animateTo(0f, tween(200)); onPin() }
                        else -> dx.animateTo(0f, tween(200))
                    }
                } },
                onDragCancel = { scope.launch { dx.animateTo(0f) } },
            ) { change, d -> change.consume(); scope.launch { dx.snapTo(dx.value + d) } }
        }) {
        HudButton(onTap, Modifier.fillMaxWidth(), label = name) {
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), Arrangement.spacedBy(8.dp), Alignment.Top) {
                HudText(ago, Modifier.width(32.dp).padding(top = 5.dp), size = 8.sp, color = t.dim, spacing = 0.06.em)
                Box(Modifier.size(24.dp).clip(CircleShape).background(t.panel).border(if (pinned) 2.dp else 0.dp, if (pinned) accent else Color.Transparent, CircleShape), Alignment.Center) {
                    AppTile(sig, app, icon, s, 20.dp)
                }
                Column(Modifier.weight(1f).padding(end = Gap.S), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Gap.S), verticalAlignment = Alignment.CenterVertically) {
                        HudText(name, Modifier.weight(1f, fill = false), size = 10.sp, display = true, spacing = 0.08.em)
                        if (sig.person in s.vips) FavMark(true, Modifier.testTag("vipMark"), 11.dp)
                        if (head) HudText("×${row.group} ${if (expanded) "▴" else "▾"}", size = 9.sp, color = accent, spacing = 0.1.em)
                        if (sig.missed) HudText("MISSED", size = 8.sp, color = accent, spacing = 0.2.em)
                    }
                    if (!head && sig.code.isNotEmpty() && s.previews) HudText(sig.code.chunked(3).joinToString(" "), size = 20.sp, display = true, spacing = 0.12.em)
                    else HudText(if (s.previews) listOf(sig.title, sig.text).filter { it.isNotBlank() }.joinToString(" — ") else "CONTENT HIDDEN",
                        size = 11.sp, color = t.soft, spacing = 0.02.em, maxLines = 2)
                    if (sig.gone) HudText("CLEARED BY THE APP · KEPT", size = 8.sp, color = accent, spacing = 0.22.em)
                    else {
                        if (!head && sig.parcel >= 0) ParcelSteps(sig.parcel, s.soft)
                        if (!head && (sig.code.isNotEmpty() || sig.missed || sig.replies != null || sig.markRead)) SignalActions(sig, s.previews, onCopy, onCall, onReply, onMarkRead)
                    }
                }
            }
        }
    }
}

/** What a signal lets you do in place: COPY its login code, CALL BACK a missed call, or REPLY with Android's suggestions or your own words. */
@Composable
private fun SignalActions(sig: Signal, previews: Boolean, onCopy: () -> Unit, onCall: () -> Unit, onReply: (String) -> Boolean, onMarkRead: () -> Unit) {
    val t = LocalTokens.current; val small = RoundedCornerShape(8.dp)
    var copied by remember(sig.key) { mutableStateOf(false) }
    var replying by remember(sig.key) { mutableStateOf(false) }
    var draft by remember(sig.key) { mutableStateOf("") }
    fun send(text: String) { if (text.isNotBlank() && onReply(text.trim())) { replying = false; draft = "" } }
    @Composable fun act(text: String, tag: String, filled: Boolean = false, onClick: () -> Unit) =
        HudButton(onClick, Modifier.height(34.dp).clip(small).then(if (filled) Modifier.background(t.fg) else Modifier.border(1.dp, t.line(.3f), small)).testTag(tag)) {
            HudText(text, Modifier.padding(horizontal = Gap.M), size = 9.sp, color = if (filled) t.bg else t.fg, spacing = 0.2.em)
        }
    Column(Modifier.padding(top = 4.dp, end = Gap.S), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            // the code itself only shows when previews are on
            if (sig.code.isNotEmpty()) act(if (copied) "COPIED" else if (previews) "COPY ${sig.code}" else "COPY CODE", "copyCode", filled = true) { onCopy(); copied = true }
            if (sig.missed) act("CALL BACK", "callBack", filled = true, onClick = onCall)
            else if (sig.replies != null) act(if (replying) "CANCEL" else "REPLY", "reply") { replying = !replying }
            if (sig.markRead && !sig.missed && !replying) act("MARK READ", "markRead", onClick = onMarkRead)
        }
        if (replying) {
            if (!sig.replies.isNullOrEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(6.dp)) {
                sig.replies.forEach { r -> act(r.uppercase(), "suggestion") { send(r) } }
            }
            Row(Modifier.fillMaxWidth().height(40.dp).clip(small).border(1.dp, t.line(.3f), small).padding(start = Gap.M), Arrangement.spacedBy(Gap.S), Alignment.CenterVertically) {
                BasicTextField(draft, { draft = it }, Modifier.weight(1f).testTag("replyField"), singleLine = true, cursorBrush = SolidColor(t.fg),
                    textStyle = TextStyle(color = t.fg, fontSize = 13.sp, letterSpacing = 0.04.em, fontFamily = LocalTextFont.current),
                    decorationBox = { field -> Box { if (draft.isEmpty()) HudText("MESSAGE", size = 11.sp, color = t.dim, spacing = 0.2.em); field() } })
                HudButton({ send(draft) }, Modifier.size(40.dp).testTag("sendReply"), label = "Send reply") { LineIcon(Lucide.SEND, size = 15.dp) }
            }
        }
    }
}

/** A delivery's four steps as a bar, with where it is now; a delivered one fills it. */
@Composable
private fun ParcelSteps(step: Int, soft: Boolean = false) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    Column(Modifier.padding(top = 2.dp, end = Gap.S), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        HudText(PARCEL_STEPS[step], size = 9.sp, color = when (step) { 3 -> accent; 4 -> t.dim; else -> t.soft }, spacing = 0.2.em)
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp)) {
            // 1.3: thicker steps in the accent
            repeat(4) { i -> Box(Modifier.weight(1f).height(if (soft) 5.dp else 3.dp).clip(RoundedCornerShape(if (soft) 3.dp else 2.dp)).background(if (i > step) t.line(.15f) else if (soft) accent else t.fg)) }
        }
    }
}

/** The pinned update at the top of SIGNALS; null when there is nothing unread. */
class UpdateCard(
    val version: String, val updated: String, val lines: List<String>, val onChangelog: () -> Unit, val onRead: () -> Unit,
    val note: String = "PINNED UNTIL YOU MARK IT READ", val primary: String = "FULL CHANGELOG", val secondary: String = "MARK READ",
    /** Its own heading in place of the version line (the WEEKLY REPORT uses it). */
    val title: String? = null,
)

@Composable
private fun PinnedUpdate(u: UpdateCard) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val shape = RoundedCornerShape(12.dp); val small = RoundedCornerShape(8.dp)
    Column(Modifier.fillMaxWidth().padding(bottom = 6.dp).clip(shape).background(t.line(.05f).compositeOver(t.panel)).border(1.dp, accent.copy(alpha = .55f), shape)
        .padding(11.dp).testTag("pinnedUpdate"), verticalArrangement = Arrangement.spacedBy(Gap.M)) {
        Row(horizontalArrangement = Arrangement.spacedBy(11.dp), verticalAlignment = Alignment.Top) {
            Box(Modifier.size(34.dp).clip(RoundedCornerShape(8.dp)).border(1.dp, t.line(.2f), RoundedCornerShape(8.dp)), Alignment.Center) { LineIcon(Icons.UPDATE, size = 18.dp) }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                HudText(u.title ?: "SENTINEL OS · v${u.version}", size = 10.sp, display = true, spacing = 0.08.em)
                HudText("${u.updated} · ${u.note}", size = 11.sp, color = t.soft, spacing = 0.02.em, maxLines = 2)
            }
        }
        // the lines and buttons sit under the title, clear of the icon
        Column(Modifier.padding(start = 45.dp), verticalArrangement = Arrangement.spacedBy(Gap.S)) {
            u.lines.forEach { line ->
                Row(horizontalArrangement = Arrangement.spacedBy(Gap.S)) { HudText("›", size = 11.sp, color = accent); HudText(line, size = 10.sp, color = t.soft, spacing = 0.04.em, maxLines = 2) }
            }
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
                HudButton(u.onChangelog, Modifier.weight(1.4f).height(40.dp).clip(small).background(t.fg)) { HudText(u.primary, size = 9.sp, color = t.bg, spacing = 0.2.em) }
                HudButton(u.onRead, Modifier.weight(1f).height(40.dp).clip(small).border(1.dp, t.line(.3f), small).testTag("markRead")) { HudText(u.secondary, size = 9.sp, spacing = 0.2.em) }
            }
        }
    }
}

/** SIGNALS QUICK NOTE's pencil in the SIGNALS header. */
@Composable
private fun NotePencil(onNote: () -> Unit) {
    val t = LocalTokens.current
    HudButton(onNote, Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(t.line(.08f)).testTag("quickNote"), label = "Write a quick note") {
        Box(Modifier.fillMaxSize(), Alignment.Center) { LineIcon(Lucide.PENCIL, size = 14.dp, color = t.fg, stroke = 2f) }
    }
}

/** A quick note pinned at the top of SIGNALS; × clears it. */
@Composable
private fun NoteCard(text: String, modifier: Modifier, onClear: () -> Unit) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    Row(modifier.fillMaxWidth().padding(bottom = 6.dp).clip(RoundedCornerShape(16.dp)).background(t.line(.06f)).padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
        Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        Box(Modifier.size(26.dp).clip(RoundedCornerShape(8.dp)).background(accent), Alignment.Center) { LineIcon(Lucide.PENCIL, size = 12.dp, color = onColor(accent), stroke = 2f) }
        Text(text, Modifier.weight(1f), color = t.fg, fontSize = 12.sp, fontFamily = LocalTextFont.current, lineHeight = 16.sp)
        HudButton(onClear, Modifier.size(32.dp).testTag("clearNote"), label = "Clear this note") { Box(Modifier.fillMaxSize(), Alignment.Center) { LineIcon(Icons.CLOSE, size = 13.dp, color = t.dim, stroke = 2f) } }
    }
}
