package dev.tachyon.sentinel.ui.home

import dev.tachyon.sentinel.data.IconShape
import androidx.compose.foundation.shape.CircleShape
import kotlin.math.abs
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import kotlinx.coroutines.delay
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import dev.tachyon.sentinel.ui.Badge

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import android.util.LruCache
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.Action
import dev.tachyon.sentinel.data.DockLabel
import dev.tachyon.sentinel.data.DockStyle
import androidx.compose.foundation.border
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.label
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.brackets
import dev.tachyon.sentinel.ui.soft
import dev.tachyon.sentinel.ui.softEdge
import dev.tachyon.sentinel.ui.softPanel
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.iconFilter
import dev.tachyon.sentinel.ui.theme.themedTile
import dev.tachyon.sentinel.ui.theme.LocalNight
import dev.tachyon.sentinel.data.IconStyle
import androidx.compose.ui.graphics.ColorFilter
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.Gap

/** Loads an app's icon for a look; the activity provides the real one, so settings can draw the dock too. */
val LocalAppIcon = androidx.compose.runtime.staticCompositionLocalOf<(String, Settings) -> ImageBitmap?> { { _, _ -> null } }
/** An app's own monochrome icon, for THEMED; null when it ships none. */
val LocalMonoIcon = androidx.compose.runtime.staticCompositionLocalOf<(String) -> ImageBitmap?> { { null } }

/** The dock as it will look on home, for the DOCK page; taps do nothing. */
@Composable
fun DockPreview(apps: List<AppEntry>, s: Settings, modifier: Modifier = Modifier) {
    val load = LocalAppIcon.current; val t = LocalTokens.current
    if (apps.isEmpty()) return
    Box(modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(t.bg, t.line(.06f))), RoundedCornerShape(18.dp)).padding(14.dp).testTag("dockPreview")) {
        Dock(apps, s, emptyMap(), { load(it, s) }, {}, {})
    }
}

@Composable
fun Dock(apps: List<AppEntry>, s: Settings, alerts: Map<String, Int>, icon: (String) -> ImageBitmap?, onOpen: (String) -> Unit, onHold: (String) -> Unit,
         onSwap: ((String, String) -> Unit)? = null, onSwipe: ((Action) -> Unit)? = null) {
    val t = LocalTokens.current
    if (apps.isEmpty()) return
    // DRAG TO SWAP: a hold lifts the app; dragged onto another and let go, the two trade places; let go where it was, the hold menu opens
    val drag = remember { DockDrag() }
    val centers = remember { HashMap<String, Float>() }
    val line = t.line(.3f)
    val swipes = onSwipe != null && s.dockSwipe != Action.NONE
    // the 1.3 look: the same soft fill and hairline as the readouts; the strip's dividers in that hairline
    val soft = s.soft; val edge = softEdge()
    // BRACKETS: a framed tile per app · RAIL: one strip split by thin lines · MINIMAL: no frames at all · TRAY: one rounded tray behind the apps
    val row = when (s.dockStyle) {
        DockStyle.RAIL -> if (soft) Modifier.softPanel(22.dp).padding(horizontal = 4.dp) else Modifier.border(1.dp, line)
        DockStyle.TRAY -> if (soft) Modifier.softPanel(26.dp).padding(12.dp)
            else RoundedCornerShape(26.dp).let { Modifier.clip(it).background(t.bg.copy(alpha = .6f)).border(1.dp, t.edgeOr(t.line(.08f)), it).padding(12.dp) }
        else -> Modifier
    }
    Row(Modifier.fillMaxWidth().then(row).testTag("dock").then(if (onSwap == null && !swipes) Modifier else Modifier.pointerInput(apps, s.dockSwipe, onSwap != null, swipes) {
        // watches the finger before the apps do, so a lifted app follows it and the tap under it never fires; a sideways pull runs the dock's action
        awaitEachGesture {
            var from: Float? = null
            var startX: Float? = null
            var startT = 0L
            var swiped = false
            while (true) {
                val e = awaitPointerEvent(PointerEventPass.Initial); val c = e.changes.first()
                val x = c.position.x
                if (startX == null) { startX = x; startT = c.uptimeMillis }
                val key = drag.key
                if (key != null) {
                    if (from == null) from = x
                    drag.dx = x - from!!
                    if (abs(drag.dx) > viewConfiguration.touchSlop) drag.moved = true
                    val mid = (centers[key] ?: 0f) + drag.dx
                    drag.over = centers.entries.filter { it.key != key }.minByOrNull { abs(it.value - mid) }?.takeIf { abs(it.value - mid) < size.width / apps.size / 2f }?.key
                    c.consume()
                } else if (swipes) {
                    if (!swiped && abs(x - startX!!) > viewConfiguration.touchSlop) swiped = true
                    if (swiped) c.consume()
                }
                if (!c.pressed) {
                    if (key != null) { val over = drag.over; if (!drag.moved) onHold(key) else if (over != null) onSwap?.invoke(key, over) }
                    else if (swiped) {
                        val dx = (x - startX!!) / density; val speed = dx / ((c.uptimeMillis - startT).coerceAtLeast(1) / 1000f)
                        if (dockSwipeFor(dx, speed)) onSwipe?.invoke(s.dockSwipe)
                    }
                    drag.reset(); break
                }
            }
        }
    }), Arrangement.spacedBy(when (s.dockStyle) { DockStyle.BRACKETS -> Gap.S; DockStyle.TRAY -> 6.dp; else -> 0.dp })) {
        apps.forEachIndexed { i, app ->
        // the cell grows with the icon so bigger icons never touch the frame
        val iconDp = if (s.dockLabel == DockLabel.NAME) 0 else s.iconSize.dp
        val label = if (s.dockLabel == DockLabel.ICON) 0 else 26
        val tall = (iconDp + label + if (s.dockStyle == DockStyle.BRACKETS) 30 else 22).coerceAtLeast(64).dp
        val cell = when (s.dockStyle) {
            DockStyle.BRACKETS -> if (soft) Modifier.height(tall).softPanel(18.dp) else Modifier.height(tall).brackets(t.fg)
            DockStyle.RAIL -> Modifier.height(tall).drawBehind {
                val gap = if (soft) 12.dp.toPx() else 0f
                if (i > 0) drawLine(if (soft) edge else line, Offset(0f, gap), Offset(0f, size.height - gap), 1.dp.toPx())
            }
            DockStyle.MINIMAL -> Modifier.height(tall)
            // like iOS: only the tray behind the apps, nothing round each one; it wraps its icons
            DockStyle.TRAY -> Modifier
        }
        val lifted = drag.key == app.key
        HudButton({ onOpen(app.key) }, Modifier.weight(1f).zIndex(if (lifted) 1f else 0f).onGloballyPositioned { c -> centers[app.key] = c.positionInParent().x + c.size.width / 2f }
            .graphicsLayer { translationX = if (lifted) drag.dx else 0f; scaleX = if (lifted) 1.12f else 1f; scaleY = scaleX }
            .then(if (drag.over == app.key) Modifier.border(2.dp, t.fg, RoundedCornerShape(16.dp)) else Modifier).then(cell).testTag("dock_${app.key}"),
            label = app.label(s), onLongClick = { if (onSwap == null) onHold(app.key) else drag.key = app.key }) {
            // with no icon, the badge sits in the corner of the cell
            if (s.dockLabel == DockLabel.NAME) alerts[app.key]?.let { Badge(it, Modifier.align(Alignment.TopEnd).padding(Gap.Xs)) }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Gap.S)) {
                // the badge sits on the icon's top corner, in front of it
                // the same icon size in every style; the tray only sits behind them
                if (s.dockLabel != DockLabel.NAME) Box {
                    AppIcon(app.key, s, icon, s.iconSize.dp.dp, pin = true)
                    alerts[app.key]?.let { Badge(it, Modifier.align(Alignment.TopEnd).offset(6.dp, (-6).dp)) }
                }
                if (s.dockLabel != DockLabel.ICON) HudText(app.label(s), Modifier.padding(horizontal = Gap.Xs), size = if (s.dockLabel == DockLabel.NAME) 12.sp else 10.sp, spacing = 0.06.em, raw = true)
            }
        }
        }
    }
}

/** Icons already loaded, by app and look: a row scrolled back into view shows its icon at once, with no trip off the main thread. */
// room for a big app list's icons twice over, so a fast scroll through the INDEX never reloads one
private val shown = object : LruCache<String, ImageBitmap>(40 shl 20) { override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4 }
private fun shownKey(key: String, s: Settings) = "${s.iconPack}|${s.customIcons[key]}|$key"

/** Loads [keys]' icons ahead, off the main thread, so a long list scrolls without loading any. */
suspend fun warmIcons(keys: List<String>, s: Settings, icon: (String) -> ImageBitmap?) = withContext(Dispatchers.IO) {
    keys.forEach { k -> if (shown[shownKey(k, s)] == null) icon(k)?.let { shown.put(shownKey(k, s), it) } }
}

/** Dock icons never leave memory, so coming home never waits on them. */
private val pinned = java.util.concurrent.ConcurrentHashMap<String, ImageBitmap>()

/** A dock icon saved as a small PNG, for the first frame after Android restarts the launcher. */
private fun diskFile(ctx: android.content.Context, k: String) = java.io.File(ctx.cacheDir, "dock/${k.hashCode().toUInt()}.png")

/**
 * An app's icon as the dock shows it (icon pack, hand-picked icon, monochrome or color), loaded off the main thread.
 * [pin] keeps it in memory for good and on disk, for the dock.
 */
@Composable
fun AppIcon(key: String, s: Settings, icon: (String) -> ImageBitmap?, size: Dp, modifier: Modifier = Modifier, pin: Boolean = false) {
    val k = shownKey(key, s); val ctx = LocalContext.current
    // keyed so a moved slot or a new icon starts fresh instead of keeping the last bitmap
    val bmp by key(k) { produceState(pinned[k] ?: shown[k], k) {
        if (value != null) return@produceState
        value = withContext(Dispatchers.IO) {
            if (pin) runCatching { android.graphics.BitmapFactory.decodeFile(diskFile(ctx, k).path)?.asImageBitmap() }.getOrNull()?.let { return@withContext it }
            // right after a restart the app list may still be loading: try again for a moment
            var got: ImageBitmap? = null
            for (i in 0 until 8) { got = icon(key); if (got != null) break; delay(150) }
            got?.also { if (pin) runCatching { diskFile(ctx, k).apply { parentFile?.mkdirs() }.outputStream().use { o -> it.asAndroidBitmap().compress(android.graphics.Bitmap.CompressFormat.PNG, 100, o) } } }
        }?.also { shown.put(k, it); if (pin) pinned[k] = it }
    } }
    // THEMED: the app's own monochrome icon in the accent on a tinted tile; apps without one, or icons from a pack, are recolored
    val monoOf = LocalMonoIcon.current
    val themed = s.iconStyle == IconStyle.THEMED && s.iconPack.isEmpty() && s.customIcons[key] == null && !LocalNight.current
    val mono by produceState<ImageBitmap?>(null, key, themed) { value = if (themed) withContext(Dispatchers.IO) { monoOf(key) } else null }
    val m = mono
    val tile = when (s.iconShape) { IconShape.ROUND -> CircleShape; IconShape.SQUIRCLE -> RoundedCornerShape(size * .3f); IconShape.SQUARE -> RoundedCornerShape(size * .18f) }
    if (m != null) Image(m, null, modifier.size(size).clip(tile).background(themedTile()), colorFilter = ColorFilter.tint(LocalAccent.current))
    else bmp?.let { Image(it, null, modifier.size(size).then(if (themed) Modifier.clip(tile) else Modifier), colorFilter = iconFilter(s.iconStyle)) }
}

/** The dock app being dragged, how far, and the app under it; read while drawing, so a drag only redraws the dock. */
private class DockDrag {
    var key by mutableStateOf<String?>(null)
    var dx by mutableFloatStateOf(0f)
    var over by mutableStateOf<String?>(null)
    var moved = false
    fun reset() { key = null; dx = 0f; over = null; moved = false }
}
