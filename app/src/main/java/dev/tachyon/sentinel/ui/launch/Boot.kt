package dev.tachyon.sentinel.ui.launch

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.clipRect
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
import dev.tachyon.sentinel.system.Sounds
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalMotion
import dev.tachyon.sentinel.ui.theme.LocalTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** Only the first start of the app's process boots; coming back to Sentinel later goes straight home. [replays] counts REPLAY THE START-UP taps. */
object Boot { var pending = true; val replays = mutableIntStateOf(0); var played = 0 }

/** The one status line under the name. */
fun bootStatus(signals: Int) = "CORE · SENSORS · SIGNALS ${signals.toString().padStart(2, '0')} · OK"

/** The animation before the hand-over to home, and the fade after it; together about 2.1 s. */
const val BOOT_MS = 1850
const val BOOT_FADE_MS = 300

/** How far through the start-up [ms] is, from 0 to 1. */
fun bootProgress(ms: Int): Float = (ms.toFloat() / BOOT_MS).coerceIn(0f, 1f)

/** The whole start-up before home is the only thing on screen, in ms. */
fun bootTotalMs(): Int = BOOT_MS + BOOT_FADE_MS

private val InOut = CubicBezierEasing(.65f, 0f, .35f, 1f)
private val Out = CubicBezierEasing(.23f, 1f, .32f, 1f)
private val Land = CubicBezierEasing(.34f, 1.4f, .64f, 1f)

/**
 * The start-up: a thin accent line sweeps out, the mark reveals itself under it, then SENTINEL settles as one word with the
 * status and the unit beneath. It lasts about 2.1 s, then fades to home as its [sound] settles. A tap skips to the end and
 * fades the sound out; with MOTION off the screen snaps to the end and hands over at once.
 */
@Composable
fun BootSequence(unit: String, signals: Int, sound: Boolean = false, onDone: () -> Unit) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val motion = LocalMotion.current
    val data = stringResource(R.string.horizon_path)
    // the mark is three shapes: the band, the ring's top and the ring's bottom, each drawn on its own
    val (band, ringTop, ringLow) = remember(data) {
        data.split('Z').filter { it.isNotBlank() }.map { PathParser().parsePathString(it + "Z").toPath().apply { fillType = PathFillType.EvenOdd } }
    }
    val time = remember { Animatable(if (motion) 0f else BOOT_MS.toFloat()) }
    val fade = remember { Animatable(if (motion) 1f else 0f) }
    var skip by remember { mutableStateOf(false) }
    var stream by remember { mutableIntStateOf(0) }
    LaunchedEffect(skip, motion) {
        if (!motion) { fade.snapTo(0f); time.snapTo(BOOT_MS.toFloat()); onDone(); return@LaunchedEffect }
        if (skip) { if (stream != 0) launch { Sounds.fadeOut(stream) }; time.snapTo(BOOT_MS.toFloat()) }
        else {
            // the sound is one file timed to the start-up: give it a moment to load on a cold start, then both begin together
            if (sound) { withTimeoutOrNull(400) { while (!Sounds.bootReady) delay(20) }; stream = Sounds.startUp() }
            time.animateTo(BOOT_MS.toFloat(), tween(BOOT_MS, easing = LinearEasing))
        }
        fade.animateTo(0f, tween(BOOT_FADE_MS, easing = Out))
        onDone()
    }
    // how far one part has got, from its start for its length, through its curve; read only while drawing, so the 2.1 s never recompose
    fun part(start: Float, length: Float, curve: Easing = Out) = curve.transform(((time.value - start) / length).coerceIn(0f, 1f))
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = fade.value }.background(t.bg).testTag("boot").pointerInput(Unit) { detectTapGestures { skip = true } }) {
        Column(Modifier.align(BiasAlignment(0f, -.08f)), horizontalAlignment = Alignment.CenterHorizontally) {
            // a thin accent line sweeps out from the middle above the mark
            Canvas(Modifier.size(172.dp, 12.dp)) {
                val p = part(0f, 520f, InOut); val half = size.width / 2f * p
                if (p > 0f) drawLine(accent, Offset(size.width / 2f - half, size.height / 2f), Offset(size.width / 2f + half, size.height / 2f), 1.5.dp.toPx(), cap = StrokeCap.Round)
            }
            Spacer(Modifier.height(18.dp))
            // the mark reveals left to right while settling a touch larger; the accent point lands last
            Canvas(Modifier.size(118.dp, 86.dp).graphicsLayer { val p = part(140f, 780f, InOut); val g = .96f + .04f * p; scaleX = g; scaleY = g }) {
                val markP = part(140f, 780f, InOut)
                withTransform({ scale(size.width / 88f, size.width / 88f, Offset.Zero); translate(-10f, -20f) }) {
                    clipRect(right = 108f * markP) {
                        drawPath(ringTop, t.fg); drawPath(ringLow, t.fg); drawPath(band, t.fg)
                    }
                    val star = part(880f, 240f, Land).coerceAtMost(1f)
                    if (star > 0f) drawCircle(accent, 4f * star, Offset(28f, 30f), alpha = star)
                }
            }
            Spacer(Modifier.height(18.dp))
            HudText("SENTINEL", Modifier.graphicsLayer { val p = part(760f, 520f); alpha = p; translationY = (1f - p) * 6.dp.toPx() },
                size = 17.sp, display = true, spacing = 0.22.em)
            Spacer(Modifier.height(16.dp))
            HudText(bootStatus(signals), Modifier.graphicsLayer { alpha = part(1140f, 420f) }, size = 9.sp, color = t.dim, spacing = 0.16.em)
            Spacer(Modifier.height(5.dp))
            HudText("UNIT $unit ONLINE", Modifier.graphicsLayer { val p = part(1380f, 440f); alpha = p; translationY = (1f - p) * 4.dp.toPx() }, size = 9.sp, color = accent, spacing = 0.18.em)
        }
        HudText("TAP TO SKIP", Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 30.dp), size = 8.sp, color = t.line(.3f), spacing = 0.3.em)
    }
}
