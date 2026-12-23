package dev.tachyon.sentinel.ui.launch

import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.Path
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import dev.tachyon.sentinel.system.Sounds
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.R
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens

/** Only the first start of the app's process boots; coming back to Sentinel later goes straight home. [replays] counts REPLAY THE START-UP taps. */
object Boot { var pending = true; val replays = mutableIntStateOf(0); var played = 0 }

/** The one status line under the name. */
fun bootStatus(signals: Int) = "CORE · SENSORS · SIGNALS ${signals.toString().padStart(2, '0')} · OK"

private const val END = 1820f
/** The whole start-up runs this much slower than the timings below, which keep their proportions. */
private const val PACE = 1.6f
private val InOut = CubicBezierEasing(.65f, 0f, .35f, 1f)
private val Out = CubicBezierEasing(.23f, 1f, .32f, 1f)
private val Land = CubicBezierEasing(.34f, 1.4f, .64f, 1f)

/**
 * The start-up: the HORIZON mark draws itself, the ring round, then the band of light round its own loop, then the star lands;
 * SENTINEL comes in letter by letter, then the status and the unit. It sits a little below the middle and lasts 2.9 s;
 * then it fades to home, as its [sound] settles. A tap skips to the end and fades the sound out.
 */
@Composable
fun BootSequence(unit: String, signals: Int, sound: Boolean = false, onDone: () -> Unit) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val data = stringResource(R.string.horizon_path)
    // the mark is three shapes: the band, the ring's top and the ring's bottom, each drawn on its own
    val (band, ringTop, ringLow) = remember(data) {
        data.split('Z').filter { it.isNotBlank() }.map { PathParser().parsePathString(it + "Z").toPath().apply { fillType = PathFillType.EvenOdd } }
    }
    val time = remember { Animatable(0f) }
    val fade = remember { Animatable(1f) }
    var skip by remember { mutableStateOf(false) }
    var stream by remember { mutableIntStateOf(0) }
    LaunchedEffect(skip) {
        if (skip) { if (stream != 0) launch { Sounds.fadeOut(stream) }; time.snapTo(END) }
        else {
            // the sound is one file timed to the start-up: give it a moment to load on a cold start, then both begin together
            if (sound) { withTimeoutOrNull(400) { while (!Sounds.bootReady) delay(20) }; stream = Sounds.startUp() }
            time.animateTo(END, tween((END * PACE).toInt(), easing = LinearEasing))
        }
        fade.animateTo(0f, tween(340, easing = Out))
        onDone()
    }
    // how far one part has got, from its start for its length, through its curve; read only while drawing, so the 2.9 s never recompose
    fun part(start: Float, length: Float, curve: Easing = Out) = curve.transform(((time.value - start) / length).coerceIn(0f, 1f))
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = fade.value }.background(t.bg).testTag("boot").pointerInput(Unit) { detectTapGestures { skip = true } }) {
        Column(Modifier.align(BiasAlignment(0f, .2f)), horizontalAlignment = Alignment.CenterHorizontally) {
            // the mark settles in from a touch smaller while it fades up, then holds still
            Canvas(Modifier.size(150.dp, 109.dp).graphicsLayer { val g = .94f + .06f * part(0f, 900f); scaleX = g; scaleY = g; alpha = part(0f, 225f) }) {
                val ring = part(80f, 520f, InOut); val round = part(380f, 520f, InOut); val star = part(760f, 300f, Land)
                // the mark's own box on the 108 grid is 88 × 64 from (10, 20)
                withTransform({ scale(size.width / 88f, size.width / 88f, Offset.Zero); translate(-10f, -20f) }) {
                    // the ring goes round clockwise from its lower left; the band runs the other way, from its tip behind the ring
                    if (ring > 0f) clipPath(wedge(155f, 360f * ring)) { drawPath(ringTop, t.fg); drawPath(ringLow, t.fg) }
                    if (round > 0f) clipPath(wedge(180f - 232f * round, 232f * round)) { drawPath(band, t.fg) }
                    drawCircle(accent, 4f * star, Offset(28f, 30f), alpha = star.coerceAtMost(1f))
                }
            }
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                "SENTINEL".forEachIndexed { i, c ->
                    HudText(c.toString(), Modifier.graphicsLayer { val p = part(820f + i * 35f, 300f); alpha = p; translationY = (1f - p) * 8.dp.toPx() },
                        size = 17.sp, display = true, spacing = 0.em)
                }
            }
            Spacer(Modifier.height(18.dp))
            HudText(bootStatus(signals), Modifier.graphicsLayer { alpha = part(1120f, 200f) }, size = 10.sp, color = t.dim, spacing = 0.16.em)
            Spacer(Modifier.height(6.dp))
            HudText("UNIT $unit ONLINE", Modifier.graphicsLayer { val p = part(1280f, 240f); alpha = p; translationY = (1f - p) * 4.dp.toPx() }, size = 10.sp, color = accent, spacing = 0.16.em)
        }
        HudText("TAP TO SKIP", Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 30.dp), size = 8.sp, color = t.line(.3f), spacing = 0.3.em)
    }
}

/** A slice of the circle round the mark's middle, from [start] for [sweep] degrees: what has been drawn so far of a part. */
private fun wedge(start: Float, sweep: Float) = Path().apply {
    moveTo(54f, 54f); arcTo(Rect(Offset(54f, 54f), 72f), start, sweep, false); close()
}
