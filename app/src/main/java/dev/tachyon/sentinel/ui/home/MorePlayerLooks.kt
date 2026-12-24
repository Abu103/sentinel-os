package dev.tachyon.sentinel.ui.home

import dev.tachyon.sentinel.data.tr
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.MediaAction
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.Track
import dev.tachyon.sentinel.data.clockText
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.Hatch
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.Lucide
import dev.tachyon.sentinel.ui.brackets
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalMotion
import dev.tachyon.sentinel.ui.theme.LocalTokens
import java.util.Random
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

// fixed colours for the real-world objects: a record is black and a cassette label is paper, whatever the palette
private val Vinyl = Color(0xFF0B0B0C)
private val Shell = Color(0xFF14161A)
private val Paper = Color(0xFFF3F2EC)
private val Ink = Color(0xFF0A0A0A)

/** VINYL: the cover is the label of a record that spins while music plays, a tonearm that follows the song, and a waveform to seek on. */
@Composable
internal fun ColumnScope.VinylPlayer(track: Track, onMedia: (MediaAction) -> Unit, onOpen: () -> Unit, onClose: () -> Unit, preview: Boolean) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val at = rememberElapsed(track); val done = track.progress(at)
    val art = remember(track.art) { track.art?.asImageBitmap() }
    val turn by rememberTurn(track.playing, 3200)
    // the arm swings in across the record as the song goes on and lifts off on pause
    val arm by animateFloatAsState(if (track.playing) 6f + 16f * done else -8f, tween(900), label = "arm")
    LookHeader(track, onClose)
    val plinth = RoundedCornerShape(26.dp)
    Box(Modifier.fillMaxWidth().aspectRatio(1.18f).clip(plinth).background(Brush.verticalGradient(listOf(t.panel, t.bg))).border(1.dp, t.line(.12f), plinth)) {
        Box(Modifier.padding(start = 18.dp, top = 18.dp).fillMaxWidth(.74f).aspectRatio(1f).graphicsLayer { rotationZ = turn }.clip(CircleShape).background(Vinyl).testTag("vinyl")) {
            Canvas(Modifier.fillMaxSize()) {
                var r = size.minDimension / 2 - 2.dp.toPx()
                while (r > size.minDimension * .2f) { drawCircle(Color.White.copy(alpha = .045f), r, style = Stroke(1f)); r -= 3.dp.toPx() }
                // a sheen that turns with the disc
                drawArc(Brush.sweepGradient(listOf(Color.Transparent, Color.White.copy(alpha = .07f), Color.Transparent)), 20f, 50f, true)
                drawArc(Brush.sweepGradient(listOf(Color.Transparent, Color.White.copy(alpha = .05f), Color.Transparent)), 200f, 50f, true)
            }
            Cover(art, Modifier.align(Alignment.Center).fillMaxSize(.38f).clip(CircleShape))
            Box(Modifier.align(Alignment.Center).size(8.dp).background(t.bg, CircleShape).border(2.dp, accent, CircleShape))
        }
        Canvas(Modifier.fillMaxSize()) {
            val pivot = Offset(size.width - 34.dp.toPx(), 32.dp.toPx())
            rotate(arm + 20f, pivot) {
                val end = pivot + Offset(0f, size.height * .6f)
                drawLine(Brush.verticalGradient(listOf(t.dim, t.fg), pivot.y, end.y), pivot, end, 2.dp.toPx())
                drawRoundRect(t.fg, end + Offset(-6.dp.toPx(), -2.dp.toPx()), Size(12.dp.toPx(), 18.dp.toPx()), CornerRadius(3.dp.toPx()))
            }
            drawCircle(t.panel, 7.dp.toPx(), pivot); drawCircle(t.dim, 7.dp.toPx(), pivot, style = Stroke(2.dp.toPx()))
        }
        Row(Modifier.align(Alignment.BottomStart).padding(20.dp, 16.dp), Arrangement.spacedBy(Gap.S), Alignment.CenterVertically) {
            Box(Modifier.size(6.dp).background(if (track.playing) accent else t.mute, CircleShape))
            Caption("33⅓ RPM")
        }
    }
    Title(track)
    Column(verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
        // the seek bar is a waveform, the same for a song every time it plays
        val bars = remember(track.title) { val r = Random(track.title.hashCode().toLong()); FloatArray(56) { .25f + .75f * abs(sin(it * .33f)) * (.5f + .5f * r.nextFloat()) } }
        var drag by remember { mutableStateOf<Float?>(null) }
        val shown = drag ?: done
        Canvas(Modifier.fillMaxWidth().height(30.dp).testTag("seek").scrub(track.seeker(preview)) { drag = it }) {
            val step = size.width / bars.size
            bars.forEachIndexed { i, v ->
                val h = 4.dp.toPx() + (size.height - 6.dp.toPx()) * v
                drawRoundRect(if (i < shown * bars.size) t.fg else t.line(.22f), Offset(i * step + step * .2f, (size.height - h) / 2), Size(step * .6f, h), CornerRadius(step * .3f))
            }
        }
        Times(track, at)
    }
    Transport(track, onMedia)
    PlayerExtras(track, preview)
    OpenApp(track, onOpen)
}

/** TAPE: the song on a cassette label, reels that turn and wind the tape across, a seconds counter and piano keys. */
@Composable
internal fun ColumnScope.TapePlayer(track: Track, onMedia: (MediaAction) -> Unit, onOpen: () -> Unit, onClose: () -> Unit, preview: Boolean) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val at = rememberElapsed(track); val done = track.progress(at)
    val art = remember(track.art) { track.art?.asImageBitmap() }
    val turn by rememberTurn(track.playing, 2000)
    LookHeader(track, onClose)
    val shell = RoundedCornerShape(18.dp)
    Column(Modifier.fillMaxWidth().clip(shell).background(Brush.verticalGradient(listOf(Shell, Color(0xFF0D0E11)))).border(1.dp, Color(0xFF2A2E35), shell).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(Gap.M)) {
        Box(Modifier.fillMaxWidth().height(132.dp).clip(RoundedCornerShape(10.dp)).background(Paper)) {
            Row(Modifier.padding(10.dp), Arrangement.spacedBy(Gap.S), Alignment.CenterVertically) {
                if (art != null) Image(art, "Album art", Modifier.size(30.dp).clip(RoundedCornerShape(4.dp)), contentScale = ContentScale.Crop)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    HudText(track.title.ifBlank { tr("UNKNOWN TRACK") }.uppercase(), size = 13.sp, display = true, color = Ink, spacing = 0.02.em, maxLines = 1, raw = true)
                    if (track.artist.isNotBlank()) HudText(track.artist.uppercase(), size = 8.sp, color = Ink.copy(alpha = .7f), spacing = 0.2.em, maxLines = 1, raw = true)
                }
            }
            Box(Modifier.padding(top = 48.dp).fillMaxWidth().height(6.dp).background(accent))
            Canvas(Modifier.align(Alignment.BottomCenter).padding(start = 36.dp, end = 36.dp, bottom = 10.dp).fillMaxWidth().height(62.dp).clip(RoundedCornerShape(31.dp)).background(Ink)) {
                val r = 21.dp.toPx(); val left = Offset(size.height / 2 + 8.dp.toPx(), size.height / 2); val right = Offset(size.width - left.x, left.y)
                // the tape winds from the left reel onto the right one as the song plays
                val full = size.height * .9f; val empty = r + 2.dp.toPx()
                drawCircle(Color(0xFF34251E), empty + (full - empty) * (1 - done), left)
                drawCircle(Color(0xFF34251E), empty + (full - empty) * done, right)
                for (c in listOf(left, right)) rotate(turn, c) { reel(c, r) }
            }
        }
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                "%03d".format((at / 1000).coerceIn(0, 999)).forEach {
                    Box(Modifier.size(18.dp, 24.dp).background(Color(0xFF050506), RoundedCornerShape(4.dp)).border(1.dp, Color(0xFF2A2E35), RoundedCornerShape(4.dp)), Alignment.Center) {
                        HudText("$it", size = 14.sp, color = Paper, spacing = 0.em)
                    }
                }
            }
            HudText("SIDE A · C60", size = 8.sp, color = Color(0xFF8D929B), spacing = 0.18.em)
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(Gap.Xs)) { Progress(done, track.seeker(preview)); Times(track, at) }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
        Key("REW", Icons.PREV, false) { onMedia(MediaAction.PREV) }
        Key("PLAY", Icons.PLAY, track.playing, lit = true) { if (!track.playing) onMedia(MediaAction.TOGGLE) }
        Key("STOP", STOP, !track.playing) { if (track.playing) onMedia(MediaAction.TOGGLE) }
        Key("FF", Icons.NEXT, false) { onMedia(MediaAction.NEXT) }
    }
    PlayerExtras(track, preview)
    OpenApp(track, onOpen)
}

private const val STOP = "M6 6h12v12H6z"

private fun DrawScope.reel(c: Offset, r: Float) {
    drawCircle(Ink, r, c); drawCircle(Paper, r, c, style = Stroke(2.dp.toPx()))
    for (k in 0 until 6) { val a = k * PI / 3; drawLine(Paper, c + Offset(cos(a).toFloat(), sin(a).toFloat()) * r * .32f, c + Offset(cos(a).toFloat(), sin(a).toFloat()) * r * .78f, 3.dp.toPx(), StrokeCap.Round) }
    drawCircle(Ink, r * .3f, c); drawCircle(Paper, r * .3f, c, style = Stroke(2.dp.toPx()))
}

/** A deck key: it stays pressed down while it's [down]; PLAY lights in the accent. */
@Composable
private fun RowScope.Key(text: String, path: String, down: Boolean, lit: Boolean = false, onClick: () -> Unit) {
    val t = LocalTokens.current; val color = if (down && lit) LocalAccent.current else t.fg
    val sink by animateFloatAsState(if (down) 4f else 0f, tween(100), label = "key")
    val shape = RoundedCornerShape(12.dp, 12.dp, 8.dp, 8.dp)
    HudButton(onClick, Modifier.weight(1f).height(66.dp).testTag("key_$text"), label = text) {
        // a dark base under the key shows as its depth; a pressed key sinks onto it
        Box(Modifier.fillMaxWidth().height(62.dp).align(Alignment.TopCenter).offset(y = 4.dp).background(t.line(.06f), shape))
        Column(Modifier.fillMaxWidth().height(62.dp).align(Alignment.TopCenter).offset(y = sink.dp)
            .clip(shape).background(Brush.verticalGradient(listOf(t.fg.copy(alpha = if (down) .14f else .09f), t.fg.copy(alpha = .04f)))).border(1.dp, t.line(.18f), shape),
            Arrangement.spacedBy(6.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
            LineIcon(path, size = 15.dp, color = color, fill = path == Icons.PLAY || path == STOP)
            HudText(text, size = 8.sp, color = color, spacing = 0.2.em)
        }
    }
}

/** ORBIT: round cover in the middle, the song as a ring to turn for seeking, the visualizer as ticks round the edge. */
@Composable
internal fun ColumnScope.OrbitPlayer(track: Track, onMedia: (MediaAction) -> Unit, onOpen: () -> Unit, onClose: () -> Unit, s: Settings?, preview: Boolean) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val at = rememberElapsed(track)
    val art = remember(track.art) { track.art?.asImageBitmap() }
    var drag by remember { mutableStateOf<Float?>(null) }
    val shown = drag ?: track.progress(at)
    val grow by animateFloatAsState(if (track.playing) 1.03f else 1f, tween(500), label = "grow")
    LookHeader(track, onClose)
    Column(Modifier.align(Alignment.CenterHorizontally), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
        HudText(track.title.ifBlank { tr("UNKNOWN TRACK") }.uppercase(), size = 16.sp, display = true, spacing = 0.02.em, maxLines = 2, raw = true)
        if (track.artist.isNotBlank()) HudText(track.artist.uppercase(), color = t.dim, spacing = 0.15.em, maxLines = 1, raw = true)
    }
    Box(Modifier.align(Alignment.CenterHorizontally).size(272.dp).testTag("seek").turnToSeek(track.seeker(preview)) { drag = it }) {
        val ticks: DrawScope.(FloatArray, Color, Color) -> Unit = { l, base, peak -> drawTicks(l, shown, base, peak, t.line(.25f)) }
        if (s?.viz == true) Viz(s, track.playing, Modifier.fillMaxSize(), preview, bands = 24, draw = ticks)
        else Canvas(Modifier.fillMaxSize()) { ticks(FloatArray(24), t.fg, accent) }
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2 - 32.dp.toPx(); val c = center
            drawCircle(t.line(.15f), r, c, style = Stroke(3.dp.toPx()))
            drawArc(t.fg, -90f, 360f * shown, false, c - Offset(r, r), Size(2 * r, 2 * r), style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
            val a = shown * 2 * PI - PI / 2; val knob = c + Offset(cos(a).toFloat(), sin(a).toFloat()) * r
            drawCircle(t.fg, 9.dp.toPx(), knob); drawCircle(accent, 3.5f.dp.toPx(), knob)
        }
        Cover(art, Modifier.align(Alignment.Center).size(156.dp).graphicsLayer { scaleX = grow; scaleY = grow }.clip(CircleShape))
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            HudText(clockText(if (drag != null) (shown * track.duration).toLong() else at), size = 22.sp, display = true, spacing = 0.04.em)
            if (track.duration > 0) Caption("OF ${clockText(track.duration)}")
        }
    }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.Xl, Alignment.CenterHorizontally), Alignment.CenterVertically) {
        Control(MediaAction.PREV, track.playing, 52.dp, onMedia, round = true)
        Control(MediaAction.TOGGLE, track.playing, 76.dp, onMedia, filled = true, round = true)
        Control(MediaAction.NEXT, track.playing, 52.dp, onMedia, round = true)
    }
    PlayerExtras(track, preview)
    OpenApp(track, onOpen)
}

/** 72 ticks round the ring, as long as the levels: past the playhead in [base], ahead of it faint, the loudest in [peak]. */
private fun DrawScope.drawTicks(l: FloatArray, done: Float, base: Color, peak: Color, ghost: Color) {
    val n = 72; val c = center; val r0 = size.minDimension / 2 - 22.dp.toPx(); val reach = 18.dp.toPx()
    for (i in 0 until n) {
        val v = l[i % l.size]; val a = i * 2 * PI / n - PI / 2; val d = Offset(cos(a).toFloat(), sin(a).toFloat())
        drawLine(when { v > .75f -> peak; i < done * n -> base; else -> ghost }, c + d * r0, c + d * (r0 + 4.dp.toPx() + reach * v), 2.dp.toPx(), StrokeCap.Round)
    }
}

/** Drag round the centre to pick a point of the song, starting at the top; [onDrag] shows it until the finger lifts. */
@Composable
private fun Modifier.turnToSeek(onPick: ((Float) -> Unit)?, onDrag: (Float?) -> Unit): Modifier {
    if (onPick == null) return this
    val pick by rememberUpdatedState(onPick); val show by rememberUpdatedState(onDrag)
    return semantics { setProgress { pick(it.coerceIn(0f, 1f)); true } }.pointerInput(Unit) {
        var last = 0f
        fun at(p: Offset): Float { val a = atan2(p.y - size.height / 2f, p.x - size.width / 2f) + PI.toFloat() / 2; return ((if (a < 0) a + 2 * PI.toFloat() else a) / (2 * PI.toFloat())).coerceIn(0f, 1f) }
        detectDragGestures(onDragStart = { last = at(it); show(last) }, onDragEnd = { show(null); pick(last) }, onDragCancel = { show(null) }) { c, _ -> c.consume(); last = at(c.position); show(last) }
    }
}

/** TILES: big soft tiles; the cover on top, play the biggest, and seek and volume tiles that fill as you drag across. */
@Composable
internal fun ColumnScope.TilesPlayer(track: Track, onMedia: (MediaAction) -> Unit, onOpen: () -> Unit, onClose: () -> Unit, s: Settings?, preview: Boolean) {
    val t = LocalTokens.current
    val at = rememberElapsed(track)
    val art = remember(track.art) { track.art?.asImageBitmap() }
    val tile = RoundedCornerShape(22.dp); val fill = t.fg.copy(alpha = .08f)
    LookHeader(track, onClose)
    Box(Modifier.fillMaxWidth().height(200.dp).clip(tile)) {
        Cover(art, Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(.45f to Color.Transparent, 1f to Color.Black.copy(alpha = .75f))))
        if (s?.viz == true) Viz(s, track.playing, Modifier.padding(16.dp).size(76.dp, 30.dp), preview, bands = 8)
        Column(Modifier.align(Alignment.BottomStart).padding(16.dp), verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
            HudText(track.title.ifBlank { tr("UNKNOWN TRACK") }.uppercase(), size = 21.sp, display = true, color = Paper, spacing = 0.02.em, maxLines = 2, raw = true)
            if (track.artist.isNotBlank()) HudText(track.artist.uppercase(), color = Paper.copy(alpha = .7f), spacing = 0.15.em, maxLines = 1, raw = true)
        }
    }
    Row(Modifier.fillMaxWidth().height(128.dp), Arrangement.spacedBy(10.dp)) {
        val (path, label) = MediaAction.TOGGLE.icon(track.playing)
        HudButton({ onMedia(MediaAction.TOGGLE) }, Modifier.weight(1f).fillMaxHeight().clip(tile).background(t.fg), label = label) {
            LineIcon(path, Modifier.align(Alignment.TopStart).padding(16.dp), size = 34.dp, color = t.bg, fill = true)
            HudText(if (track.playing) "PAUSE" else "PLAY", Modifier.align(Alignment.BottomStart).padding(16.dp), size = 9.sp, color = t.bg, spacing = 0.2.em)
        }
        Column(Modifier.weight(1f).fillMaxHeight().clip(tile).background(t.panel).border(1.dp, t.line(.1f), tile)) {
            for (a in listOf(MediaAction.PREV, MediaAction.NEXT)) {
                if (a == MediaAction.NEXT) Box(Modifier.fillMaxWidth().height(1.dp).background(t.line(.1f)))
                HudButton({ onMedia(a) }, Modifier.weight(1f).fillMaxWidth(), label = a.icon(false).second) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        HudText(if (a == MediaAction.PREV) "PREV" else "NEXT", size = 9.sp, spacing = 0.2.em); LineIcon(a.icon(false).first, size = 18.dp, fill = true)
                    }
                }
            }
        }
    }
    var drag by remember { mutableStateOf<Float?>(null) }
    val shown = drag ?: track.progress(at)
    FillTile(shown, fill, Modifier.fillMaxWidth().testTag("seek").scrub(track.seeker(preview)) { drag = it }) {
        Caption(clockText(if (drag != null) (shown * track.duration).toLong() else at), color = t.fg)
        if (track.duration > 0) Caption(clockText(track.duration))
    }
    UpNext(track)
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
        val (volume, setVolume) = musicVolume(preview)
        FillTile(volume, fill, Modifier.weight(1f).testTag("volume").scrub(setVolume, live = true)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Gap.S), verticalAlignment = Alignment.CenterVertically) {
                LineIcon(VOLUME, size = 14.dp); Caption("VOL ${(volume * 100).toInt()}%", color = t.fg)
            }
        }
        val (sleep, running, step) = sleepTimer(track, preview)
        HudButton(step, Modifier.weight(1f).height(56.dp).clip(tile).background(if (running) t.fg else t.panel).border(1.dp, t.line(.1f), tile).testTag("sleep"), label = SLEEP_LABEL) {
            Row(horizontalArrangement = Arrangement.spacedBy(Gap.S), verticalAlignment = Alignment.CenterVertically) {
                LineIcon(Lucide.MOON, size = 14.dp, color = if (running) t.bg else t.fg); HudText(sleep, size = 9.sp, color = if (running) t.bg else t.fg, spacing = 0.2.em)
            }
        }
    }
    OpenApp(track, onOpen)
}

private const val VOLUME = "M11 5 6 9H2v6h4l5 4zM15.5 8.5a5 5 0 0 1 0 7M19 5a10 10 0 0 1 0 14"

/** A 56 dp tile whose background fills from the left to [value]. */
@Composable
private fun FillTile(value: Float, fill: Color, modifier: Modifier, content: @Composable RowScope.() -> Unit) {
    val t = LocalTokens.current; val tile = RoundedCornerShape(22.dp)
    Box(modifier.height(56.dp).clip(tile).background(t.panel).border(1.dp, t.line(.1f), tile)) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(value.coerceIn(0f, 1f)).background(fill))
        Row(Modifier.fillMaxSize().padding(horizontal = 16.dp), Arrangement.SpaceBetween, Alignment.CenterVertically, content = content)
    }
}

// ---- shared by the four looks ----

@Composable
private fun LookHeader(track: Track, onClose: () -> Unit) {
    val t = LocalTokens.current
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Column(verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
            Caption("${if (track.playing) "NOW PLAYING" else "PAUSED"} // ${track.app.uppercase()}")
            Hatch(Modifier.width(64.dp), color = t.dim)
        }
        HudButton(onClose, Modifier.size(44.dp).brackets(t.fg), label = "Collapse player") { LineIcon(Icons.DOWN, size = 16.dp) }
    }
}

@Composable
private fun Title(track: Track) = Column(verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
    HudText(track.title.ifBlank { tr("UNKNOWN TRACK") }.uppercase(), size = 20.sp, display = true, spacing = 0.02.em, maxLines = 2, raw = true)
    if (track.artist.isNotBlank()) HudText(track.artist.uppercase(), color = LocalTokens.current.dim, spacing = 0.15.em, maxLines = 1, raw = true)
}

@Composable
private fun Times(track: Track, at: Long) = Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
    Caption(clockText(at)); if (track.duration > 0) Caption(clockText(track.duration))
}

@Composable
private fun Transport(track: Track, onMedia: (MediaAction) -> Unit) =
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.L, Alignment.CenterHorizontally), Alignment.CenterVertically) {
        Control(MediaAction.PREV, track.playing, 52.dp, onMedia, round = true)
        Control(MediaAction.TOGGLE, track.playing, 64.dp, onMedia, filled = true, round = true)
        Control(MediaAction.NEXT, track.playing, 52.dp, onMedia, round = true)
    }

@Composable
private fun OpenApp(track: Track, onOpen: () -> Unit) =
    HudButton(onOpen, Modifier.fillMaxWidth().height(44.dp)) { HudText("OPEN ${track.app.uppercase()} →", size = 10.sp, color = LocalTokens.current.soft, spacing = 0.25.em) }

/** The album cover, or soft rings when the song has none. */
@Composable
private fun Cover(art: ImageBitmap?, modifier: Modifier) {
    val t = LocalTokens.current
    if (art != null) Image(art, "Album art", modifier, contentScale = ContentScale.Crop)
    else Canvas(modifier.background(t.panel)) {
        drawCircle(Brush.radialGradient(listOf(t.fg.copy(alpha = .18f), Color.Transparent), center, size.minDimension * .3f), size.minDimension * .3f)
        var r = size.minDimension * .12f
        while (r < size.maxDimension * .7f) { drawCircle(t.fg.copy(alpha = .07f), r, style = Stroke(1.dp.toPx())); r += 10.dp.toPx() }
    }
}

/** An angle that goes round once per [periodMs] while [running], holding where it stopped; still when motion is off. */
@Composable
private fun rememberTurn(running: Boolean, periodMs: Int): State<Float> {
    val angle = remember { mutableFloatStateOf(0f) }
    val go = running && LocalMotion.current
    LaunchedEffect(go) {
        var last = 0L
        if (go) while (true) withFrameNanos { n -> if (last != 0L) angle.floatValue = (angle.floatValue + (n - last) / 1e6f / periodMs * 360f) % 360f; last = n }
    }
    return angle
}
