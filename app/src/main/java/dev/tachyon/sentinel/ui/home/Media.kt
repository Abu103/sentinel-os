package dev.tachyon.sentinel.ui.home

import dev.tachyon.sentinel.data.tr
import dev.tachyon.sentinel.data.round
import dev.tachyon.sentinel.ui.theme.LocalAccent2
import dev.tachyon.sentinel.ui.theme.WHITE_ACCENT

import kotlinx.coroutines.launch
import kotlin.math.sign
import kotlin.math.abs
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.animation.core.Animatable
import android.os.SystemClock
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.MediaAction
import dev.tachyon.sentinel.data.BarStyle
import dev.tachyon.sentinel.data.PlayerLook
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.draw.clip
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.Track
import dev.tachyon.sentinel.data.clockText
import dev.tachyon.sentinel.data.elapsed
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.litTint
import dev.tachyon.sentinel.ui.soft
import dev.tachyon.sentinel.ui.softPanel
import androidx.compose.foundation.shape.RoundedCornerShape
import dev.tachyon.sentinel.ui.Hatch
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.blink
import dev.tachyon.sentinel.ui.brackets
import dev.tachyon.sentinel.ui.sheets.Sheet
import dev.tachyon.sentinel.ui.spin
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalMotion
import dev.tachyon.sentinel.ui.theme.LocalTokens
import kotlinx.coroutines.delay
import dev.tachyon.sentinel.ui.theme.Gap

/** Track position, ticking once a second while it plays. */
@Composable
internal fun rememberElapsed(track: Track): Long {
    val now by produceState(SystemClock.elapsedRealtime(), track) {
        while (track.playing) { value = SystemClock.elapsedRealtime(); delay(1000) }
        value = SystemClock.elapsedRealtime()
    }
    return track.elapsed(now)
}

internal fun Track.progress(at: Long) = if (duration > 0) at.toFloat() / duration else 0f
private fun Track.times(at: Long) = if (duration > 0) "${clockText(at)} / ${clockText(duration)}" else clockText(at)

/** The visualizer when it's on in settings, else the four plain equaliser bars. */
@Composable
private fun Levels(playing: Boolean, s: Settings?, width: Dp, height: Dp, bar: Dp) =
    if (s?.viz == true) Viz(s, playing, Modifier.size(width, height), bands = if (width < 80.dp) 6 else s.vizBands)
    else Eq(playing, bar, height)

/** Four accent bars that bounce while music plays and rest when it pauses. */
@Composable
private fun Eq(playing: Boolean, bar: Dp, height: Dp) {
    val accent = LocalAccent.current
    val live = playing && LocalMotion.current
    val wave = rememberInfiniteTransition("eq")
    Row(Modifier.height(height), Arrangement.spacedBy(Gap.Xs), Alignment.Bottom) {
        listOf(100, 500, 300, 700).forEach { offset ->
            val scale by if (live) wave.animateFloat(.25f, 1f, infiniteRepeatable(tween(450), RepeatMode.Reverse, StartOffset(offset)), "bar")
                else remember { androidx.compose.runtime.mutableFloatStateOf(.25f + offset / 1000f) }
            Box(Modifier.width(bar).fillMaxHeight().graphicsLayer { scaleY = scale; transformOrigin = TransformOrigin(.5f, 1f) }.background(accent))
        }
    }
}

/** The icon and the spoken label of a media button. */
internal fun MediaAction.icon(playing: Boolean) = when (this) {
    MediaAction.PREV -> Icons.PREV to "Previous track"
    MediaAction.NEXT, MediaAction.STOP -> Icons.NEXT to "Next track"
    MediaAction.TOGGLE -> if (playing) Icons.PAUSE to "Pause" else Icons.PLAY to "Play"
}

@Composable
internal fun Control(action: MediaAction, playing: Boolean, size: Dp, onMedia: (MediaAction) -> Unit, filled: Boolean = false, border: Boolean = true, round: Boolean = false, soft: Boolean = false) {
    val t = LocalTokens.current
    val (path, label) = action.icon(playing)
    // soft: the 1.3 square button, a faint tile with rounded corners
    val shape = if (round) CircleShape else if (soft) RoundedCornerShape(13.dp) else RectangleShape
    val look = when { filled -> Modifier.background(t.fg, shape); soft -> Modifier.background(t.line(.07f), shape); border -> Modifier.border(1.dp, t.line(.3f), shape); else -> Modifier }
    HudButton({ onMedia(action) }, Modifier.size(size).clip(shape).then(look), label = label) {
        LineIcon(path, size = size * .36f, color = if (filled) t.bg else t.fg, fill = action == MediaAction.TOGGLE)
    }
}


/** Swiping the bar sideways past a quarter of its width dismisses it; a shorter swipe springs back. */
@Composable
private fun Modifier.swipeAway(onDismiss: () -> Unit): Modifier {
    val scope = rememberCoroutineScope(); val dx = remember { Animatable(0f) }
    val dismiss by rememberUpdatedState(onDismiss)
    return testTag("mediaBar")
        .semantics { customActions = listOf(CustomAccessibilityAction("Dismiss player") { dismiss(); true }) }
        .graphicsLayer { translationX = dx.value; alpha = 1f - (abs(dx.value) / size.width).coerceIn(0f, 1f) }
        .pointerInput(Unit) {
            detectHorizontalDragGestures(
                onDragEnd = { scope.launch { if (abs(dx.value) > size.width / 4f) { dx.animateTo(sign(dx.value) * size.width); dismiss() } else dx.animateTo(0f) } },
                onDragCancel = { scope.launch { dx.animateTo(0f) } },
            ) { change, d -> change.consume(); scope.launch { dx.snapTo(dx.value + d) } }
        }
}

/** DOCK BAR: a slim player above the dock. Tap the track to expand it, swipe it sideways to dismiss it. */
@Composable
fun MediaBar(track: Track, onMedia: (MediaAction) -> Unit, onExpand: () -> Unit, onDismiss: () -> Unit, style: BarStyle = BarStyle.CLASSIC, s: Settings? = null) {
    when (style) {
        BarStyle.COVER -> return CoverBar(track, onMedia, onExpand, onDismiss, s)
        BarStyle.SLIM -> return SlimBar(track, onMedia, onExpand, onDismiss, s)
        BarStyle.CLASSIC -> Unit
    }
    val t = LocalTokens.current
    val at = rememberElapsed(track)
    // the 1.3 look: a soft panel, the levels on an accent-tinted tile, a rounded progress line, play as a solid circle
    if (s?.soft == true) return Row(Modifier.fillMaxWidth().swipeAway(onDismiss).padding(top = Gap.S).softPanel(22.dp).padding(8.dp), Arrangement.spacedBy(Gap.S), Alignment.CenterVertically) {
        HudButton(onExpand, Modifier.weight(1f), label = "Expand player") {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                Box(Modifier.size(48.dp).clip(RoundedCornerShape(15.dp)).background(litTint()).padding(bottom = 13.dp), Alignment.BottomCenter) { Levels(track.playing, s, 30.dp, 22.dp, 4.dp) }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
                    HudText(track.title.ifBlank { tr("UNKNOWN TRACK") }.uppercase(), size = 12.sp, display = true, spacing = 0.06.em, raw = true)
                    HudText(listOf(track.artist.uppercase(), clockText(at)).filter { it.isNotBlank() }.joinToString(" · "), size = 10.sp, color = t.dim, raw = true)
                    Box(Modifier.padding(top = Gap.Xs)) { Progress(track.progress(at), round = true) }
                }
            }
        }
        Control(MediaAction.TOGGLE, track.playing, 44.dp, onMedia, filled = true, round = true)
        Control(MediaAction.NEXT, track.playing, 40.dp, onMedia, soft = true)
    }
    Row(Modifier.fillMaxWidth().swipeAway(onDismiss).padding(top = Gap.S).height(64.dp).brackets(t.line(.35f)).padding(start = Gap.S, end = Gap.Xs), Arrangement.spacedBy(Gap.Xs), Alignment.CenterVertically) {
        HudButton(onExpand, Modifier.weight(1f).height(56.dp), label = "Expand player") {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                Box(Modifier.size(48.dp).border(1.dp, t.edgeOr(t.line(.25f))).padding(bottom = Gap.M), Alignment.BottomCenter) { Levels(track.playing, s, 32.dp, 22.dp, 4.dp) }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
                    HudText(track.title.ifBlank { tr("UNKNOWN TRACK") }.uppercase(), size = 12.sp, display = true, spacing = 0.06.em, raw = true)
                    HudText(listOf(track.artist.uppercase(), clockText(at)).filter { it.isNotBlank() }.joinToString(" · "), size = 10.sp, color = t.dim, raw = true)
                    Progress(track.progress(at))
                }
            }
        }
        Control(MediaAction.TOGGLE, track.playing, 44.dp, onMedia, border = false)
        Control(MediaAction.NEXT, track.playing, 44.dp, onMedia, border = false)
    }
}

/** COVER: the album art up front, the track, a timed progress line and the three controls. */
@Composable
private fun CoverBar(track: Track, onMedia: (MediaAction) -> Unit, onExpand: () -> Unit, onDismiss: () -> Unit, s: Settings?) {
    val t = LocalTokens.current
    val at = rememberElapsed(track)
    val art = remember(track.art) { track.art?.asImageBitmap() }
    val soft = s?.soft == true
    val frame = if (soft) Modifier.softPanel(24.dp).padding(12.dp) else Modifier.brackets(t.line(.35f)).padding(Gap.M)
    Column(Modifier.fillMaxWidth().swipeAway(onDismiss).padding(top = Gap.S).then(frame), verticalArrangement = Arrangement.spacedBy(Gap.S)) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
            HudButton(onExpand, Modifier.weight(1f), label = "Expand player") {
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                    Box(Modifier.size(64.dp).then(if (soft) Modifier.clip(RoundedCornerShape(14.dp)).background(litTint()) else Modifier.border(1.dp, t.edgeOr(t.line(.25f)))), Alignment.Center) {
                        if (art != null) Image(art, "Album art", Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else Levels(track.playing, s, 44.dp, 30.dp, 4.dp)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
                        Caption(if (track.playing) "NOW PLAYING · ${track.app.uppercase()}" else "PAUSED · ${track.app.uppercase()}")
                        HudText(track.title.ifBlank { tr("UNKNOWN TRACK") }.uppercase(), size = 13.sp, display = true, spacing = 0.06.em, raw = true)
                        if (track.artist.isNotBlank()) HudText(track.artist.uppercase(), size = 10.sp, color = t.dim, raw = true)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
            Caption(clockText(at))
            Box(Modifier.weight(1f)) { Progress(track.progress(at), round = soft) }
            Control(MediaAction.PREV, track.playing, 40.dp, onMedia, soft = soft)
            Control(MediaAction.TOGGLE, track.playing, 44.dp, onMedia, filled = true, round = soft)
            Control(MediaAction.NEXT, track.playing, 40.dp, onMedia, soft = soft)
        }
    }
}

/** SLIM: one 44 dp line, the progress drawn along its bottom edge. */
@Composable
private fun SlimBar(track: Track, onMedia: (MediaAction) -> Unit, onExpand: () -> Unit, onDismiss: () -> Unit, s: Settings?) {
    val t = LocalTokens.current; val fill2 = LocalAccent2.current ?: LocalAccent.current
    val progress = track.progress(rememberElapsed(track))
    // the 1.3 look: a soft pill, its progress a rounded line along the inside of its bottom edge
    val soft = s?.soft == true
    Row(Modifier.fillMaxWidth().swipeAway(onDismiss).padding(top = Gap.S).then(if (soft) Modifier.softPanel(22.dp).height(50.dp).padding(start = 14.dp, end = 6.dp) else Modifier.height(44.dp)).drawBehind {
        val y = if (soft) size.height - 3.dp.toPx() else size.height
        val cap = if (soft) StrokeCap.Round else StrokeCap.Butt
        drawLine(t.line(if (soft) .12f else .15f), Offset(0f, y), Offset(size.width, y), 2.dp.toPx(), cap)
        drawLine(fill2, Offset(0f, y), Offset(size.width * progress.coerceIn(0f, 1f), y), 2.dp.toPx(), cap)
    }, Arrangement.spacedBy(Gap.S), Alignment.CenterVertically) {
        HudButton(onExpand, Modifier.weight(1f).height(44.dp), label = "Expand player") {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                Levels(track.playing, s, 28.dp, 14.dp, 3.dp)
                HudText(listOf(track.title.uppercase(), track.artist.uppercase()).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { tr("UNKNOWN TRACK") }, Modifier.weight(1f), size = 11.sp, spacing = 0.08.em, raw = true)
            }
        }
        Control(MediaAction.TOGGLE, track.playing, if (soft) 38.dp else 40.dp, onMedia, border = false, filled = soft, round = soft)
    }
}

/** CLOCK TAB: CHRONO / MEDIA under the face. */
@Composable
fun ClockTabs(media: Boolean, onPick: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    Row(modifier.padding(top = Gap.S), Arrangement.spacedBy(Gap.Xs)) {
        listOf(false to "CHRONO", true to "MEDIA").forEach { (tab, text) ->
            val on = media == tab
            HudButton({ onPick(tab) }, Modifier.height(44.dp).drawBehind { if (on) drawRect(accent, Offset(0f, size.height - 2.dp.toPx()), Size(size.width, 2.dp.toPx())) }) {
                HudText(text, Modifier.padding(horizontal = Gap.L), size = 10.sp, color = if (on) t.fg else t.dim, spacing = 0.25.em)
            }
        }
    }
}

/** The MEDIA face: a progress ring around the track, with its controls. */
@Composable
fun MediaFace(track: Track, onMedia: (MediaAction) -> Unit, onExpand: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier, s: Settings? = null) {
    val t = LocalTokens.current; val fill2 = LocalAccent2.current ?: LocalAccent.current
    val at = rememberElapsed(track)
    val turn by spin(24_000)
    Box(modifier.size(300.dp)) {
        Canvas(Modifier.fillMaxSize()) {
            val k = size.width / 300f
            drawCircle(t.fg.copy(alpha = .15f), 140 * k, style = Stroke(4 * k))
            drawArc(fill2, -90f, 360f * track.progress(at), false, Offset(10 * k, 10 * k), Size(280 * k, 280 * k), style = Stroke(4 * k))
            rotate(if (track.playing) turn else 0f) {
                drawCircle(t.fg.copy(alpha = .4f), 124 * k, style = Stroke(1 * k, pathEffect = PathEffect.dashPathEffect(floatArrayOf(1 * k, 6 * k))))
            }
        }
        Column(Modifier.fillMaxSize().padding(horizontal = 44.dp), Arrangement.spacedBy(Gap.S, Alignment.CenterVertically), Alignment.CenterHorizontally) {
            HudButton(onExpand, label = "Expand player") {
                Column(Modifier.padding(horizontal = Gap.S, vertical = Gap.Xs), Arrangement.spacedBy(Gap.S), Alignment.CenterHorizontally) {
                    Levels(track.playing, s, 120.dp, 28.dp, 3.dp)
                    Caption(if (track.playing) "NOW PLAYING" else "PAUSED")
                    HudText(track.title.ifBlank { tr("UNKNOWN TRACK") }.uppercase(), size = 17.sp, display = true, spacing = 0.06.em, raw = true)
                    if (track.artist.isNotBlank()) HudText(track.artist.uppercase(), color = t.dim, spacing = 0.15.em, raw = true)
                }
            }
            HudText(track.times(at), spacing = 0.15.em)
            Row(Modifier.padding(top = Gap.Xs), Arrangement.spacedBy(Gap.S), Alignment.CenterVertically) {
                Control(MediaAction.PREV, track.playing, 44.dp, onMedia)
                Control(MediaAction.TOGGLE, track.playing, 52.dp, onMedia, filled = true)
                Control(MediaAction.NEXT, track.playing, 44.dp, onMedia)
            }
        }
        HudButton(onDismiss, Modifier.align(Alignment.TopEnd).size(44.dp), label = "Dismiss player") { LineIcon(Icons.CLOSE, size = 16.dp, color = t.dim) }
    }
}

/** The expanded player, in the look picked in settings. */
@Composable
fun PlayerSheet(track: Track, video: Boolean, onMedia: (MediaAction) -> Unit, onOpen: () -> Unit, onClose: () -> Unit, s: Settings? = null) =
    Sheet(onClose, edge = LocalAccent.current) { PlayerBody(track, video, onMedia, onOpen, onClose, s) }

/** What the player shows, inside the sheet or in a settings preview; [preview] plays the demo beat instead of the sound. */
@Composable
fun ColumnScope.PlayerBody(track: Track, video: Boolean, onMedia: (MediaAction) -> Unit, onOpen: () -> Unit, onClose: () -> Unit, s: Settings?, preview: Boolean = false) =
    when (if (video) PlayerLook.CLASSIC else s?.playerLook ?: PlayerLook.CLASSIC) {
        PlayerLook.CLASSIC -> ClassicPlayer(track, video, onMedia, onOpen, onClose, s, preview)
        PlayerLook.IMMERSE -> ImmersePlayer(track, onMedia, onOpen, onClose, s, preview)
        PlayerLook.CONSOLE -> ConsolePlayer(track, onMedia, onOpen, onClose, s, preview)
        PlayerLook.VINYL -> VinylPlayer(track, onMedia, onOpen, onClose, preview)
        PlayerLook.TAPE -> TapePlayer(track, onMedia, onOpen, onClose, preview)
        PlayerLook.ORBIT -> OrbitPlayer(track, onMedia, onOpen, onClose, s, preview)
        PlayerLook.TILES -> TilesPlayer(track, onMedia, onOpen, onClose, s, preview)
    }

/** The original player: album art, or a 16:9 preview for video apps, then the full controls. */
@Composable
private fun ColumnScope.ClassicPlayer(track: Track, video: Boolean, onMedia: (MediaAction) -> Unit, onOpen: () -> Unit, onClose: () -> Unit, s: Settings?, preview: Boolean) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val at = rememberElapsed(track)
    val art = remember(track.art) { track.art?.asImageBitmap() }
    val app = track.app.uppercase()
    val pulse = blink()
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Column(verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
            Caption("${if (track.playing) "NOW PLAYING" else "PAUSED"} // $app")
            Hatch(Modifier.width(70.dp), color = accent)
        }
        HudButton(onClose, Modifier.size(44.dp).brackets(t.fg), label = "Collapse player") { LineIcon(Icons.DOWN, size = 16.dp) }
    }
    if (video) Box(Modifier.fillMaxWidth().aspectRatio(16 / 9f).background(Color.Black).brackets(t.line(.35f))) {
        art?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
        Row(Modifier.padding(Gap.M), Arrangement.spacedBy(Gap.S), Alignment.CenterVertically) {
            Box(Modifier.size(6.dp).graphicsLayer { alpha = if (track.playing) pulse else 1f }.background(accent))
            HudText("VIDEO // $app", size = 10.sp, color = Color(WHITE_ACCENT), spacing = 0.25.em)
        }
        HudText(track.times(at), Modifier.align(Alignment.BottomEnd).padding(Gap.M), size = 10.sp, color = Color(0xFFCFCFCF), spacing = 0.2.em)
        if (!track.playing) LineIcon(Icons.PLAY, Modifier.align(Alignment.Center), size = 40.dp, color = Color(WHITE_ACCENT), fill = true)
    } else Box(Modifier.align(Alignment.CenterHorizontally).size(260.dp).background(t.fg.copy(alpha = .04f)).brackets(t.line(.35f))) {
        if (art != null) Image(art, "Album art", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Column(Modifier.align(Alignment.BottomStart).padding(Gap.L), Arrangement.spacedBy(2.dp)) {
            HudText(track.title.split(" ").filter { it.isNotBlank() }.take(3).joinToString("") { it.take(1) }.uppercase().ifBlank { "--" }, size = 48.sp, display = true, spacing = 0.em, raw = true)
            Caption("${track.artist.uppercase()} // ALBUM ART", color = t.soft)
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
        HudText(track.title.ifBlank { tr("UNKNOWN TRACK") }.uppercase(), size = 18.sp, display = true, spacing = 0.06.em, raw = true)
        if (track.artist.isNotBlank()) HudText(track.artist.uppercase(), color = t.dim, spacing = 0.15.em, raw = true)
    }
    if (s?.viz == true) Viz(s, track.playing, Modifier.fillMaxWidth().height(if (s.vizStyle.round) 80.dp else 72.dp), preview = preview)
    Column(verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
        Progress(track.progress(at), track.seeker(preview))
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            Caption(clockText(at)); if (track.duration > 0) Caption(clockText(track.duration))
        }
    }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.L, Alignment.CenterHorizontally), Alignment.CenterVertically) {
        Control(MediaAction.PREV, track.playing, 52.dp, onMedia)
        Control(MediaAction.TOGGLE, track.playing, 64.dp, onMedia, filled = true)
        Control(MediaAction.NEXT, track.playing, 52.dp, onMedia)
    }
    PlayerExtras(track, preview)
    HudButton(onOpen, Modifier.fillMaxWidth().height(44.dp).drawBehind {
        drawRect(t.line(.3f), style = Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())), cap = StrokeCap.Butt))
    }) { HudText("OPEN $app →", size = 10.sp, color = t.soft, spacing = 0.25.em) }
}

/** Seeking for a real player; previews and streams without a length can't seek. */
internal fun Track.seeker(preview: Boolean): ((Float) -> Unit)? =
    if (preview || duration <= 0) null else { f -> dev.tachyon.sentinel.system.SignalsListener.seek((f * duration).toLong()) }
