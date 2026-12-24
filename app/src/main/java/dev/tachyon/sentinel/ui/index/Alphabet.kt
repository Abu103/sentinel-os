package dev.tachyon.sentinel.ui.index

import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.draw.drawBehind
import androidx.compose.runtime.derivedStateOf
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.animation.core.Animatable
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.Icons

import dev.tachyon.sentinel.ui.theme.motion
import kotlin.math.pow
import kotlin.math.exp
import androidx.compose.ui.layout.onSizeChanged
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.AlphaMode
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalFeedback
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.Gap
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

// '*' stands for the gear at the foot of the strip, which jumps to the settings row at the end of the list
private const val GEAR = '*'
private val alphabet = "#ABCDEFGHIJKLMNOPQRSTUVWXYZ*".toList()

/** One frame of the glide: a quarter of the way to item [goal], measured with the rows on screen; false once there (or stuck at an end). */
private fun androidx.compose.foundation.gestures.ScrollScope.easeToward(list: LazyListState, goal: Int): Boolean {
    val rows = list.layoutInfo.visibleItemsInfo
    val distance = rows.firstOrNull { it.index == goal }?.offset?.toFloat()
        ?: if (rows.isEmpty()) return false else (goal - list.firstVisibleItemIndex) * rows.sumOf { it.size }.toFloat() / rows.size - list.firstVisibleItemScrollOffset
    if (kotlin.math.abs(distance) < 1f) return false
    // far letters: one jump to a screen short of the goal, then glide the last screen; gliding the whole way builds a new screen
    // of rows every frame and stutters on a long list
    val screen = list.layoutInfo.viewportSize.height.toFloat()
    if (kotlin.math.abs(distance) > screen * 2) return kotlin.math.abs(scrollBy(distance - kotlin.math.sign(distance) * screen)) > .1f
    val step = distance * .25f
    return kotlin.math.abs(scrollBy(if (kotlin.math.abs(step) < 1f) distance else step)) > .1f
}

/**
 * FOCUS SEARCH: the strip reports instead of scrolling. [onLetter] as the finger lands on a letter, [onPoint] with the finger's
 * place on screen once it slides off the strip toward the apps (null when it comes back), [onLift] when it lets go (its place, or null on the strip).
 */
class FocusHooks(val onLetter: (Char) -> Unit, val onPoint: (Offset?) -> Unit, val onLift: (Offset?) -> Unit)

/** How much of each list edge the strip takes. */
val StripWidth = 28.dp

/**
 * The A–Z strip on the list's right edge; the left edge takes the finger too. Slide along either to jump: the letters near the finger bow out
 * toward it in a wave, like Niagara, and the letter under it shows large beside the wave. In TOUCH mode it stays invisible (but still touchable) until you touch it or scroll, then fades out.
 */
@Composable
fun BoxScope.AlphabetBar(letters: Map<Char, Int>, list: LazyListState, mode: AlphaMode, settings: Int? = null, focus: FocusHooks? = null) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val view = LocalView.current; val haptics = LocalFeedback.current.haptics
    val scope = rememberCoroutineScope()
    var touching by remember { mutableStateOf(false) }
    var current by remember { mutableStateOf<Char?>(null) }
    var fingerY by remember { mutableFloatStateOf(0f) }
    var lingering by remember { mutableStateOf(false) }
    // the list glides to each letter instead of jumping: one glide eases a little closer to the newest letter every frame,
    // so sliding along the strip moves the list smoothly however far apart the letters are
    var glide by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var goal by remember { mutableStateOf<Int?>(null) }
    val motion = dev.tachyon.sentinel.ui.theme.LocalMotion.current
    val active = touching || list.isScrollInProgress
    LaunchedEffect(active) { if (active) lingering = true else { delay(900); lingering = false } }
    val shown by animateFloatAsState(if (mode == AlphaMode.ALWAYS || active || lingering) 1f else 0f, tween(250), label = "alphabet")
    // the wave swells while the finger is down and settles back after; it stays where the finger left it as it fades
    val wave by animateFloatAsState(if (touching) 1f else 0f, motion(260), label = "wave")
    var stripHeight by remember { mutableFloatStateOf(1f) }
    // the ring marks the letter under the finger, else the letter of the first app showing, so the strip always says where you are
    val first by remember { derivedStateOf { list.firstVisibleItemIndex } }
    val marked = current ?: if (settings != null && first >= settings) GEAR else letters.entries.filter { it.value <= first }.maxByOrNull { it.value }?.key

    // a letter with no app jumps to the next one that has some, else the last before it
    fun target(c: Char): Int? = if (c == GEAR) settings else alphabet.dropLast(1).indexOf(c).let { i -> (alphabet.dropLast(1).drop(i) + alphabet.dropLast(1).take(i).reversed()).firstNotNullOfOrNull { letters[it] } }
    fun pick(y: Float, height: Int) {
        fingerY = y
        val c = alphabet[(y / height * alphabet.size).toInt().coerceIn(0, alphabet.lastIndex)]
        if (c == current) return
        current = c
        if (haptics) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        if (focus != null) { if (c != GEAR) focus.onLetter(c); return }
        target(c)?.let { i ->
            if (!motion) { glide?.cancel(); glide = scope.launch { list.scrollToItem(i) }; return }
            goal = i
            // the glide ends once it arrives (so the screen can rest under a still finger); the next letter starts a new one
            if (glide?.isActive != true) glide = scope.launch { list.scroll { while (true) { val g = goal ?: break; if (!easeToward(list, g)) break; withFrameNanos { } } } }
        }
    }

    // both edges take the finger, so either thumb works; the letters always draw on the right
    fun drag(at: Array<LayoutCoordinates?>) = Modifier.onGloballyPositioned { at[0] = it }.pointerInput(letters, focus != null) {
        awaitEachGesture {
            val down = awaitFirstDown(); down.consume()
            // FOCUS SEARCH waits to see what the finger does: the strips sit on the screen's edges, where Android's back swipe starts.
            // A finger that holds still, slides along the letters or taps is for the strip; one that swipes in sideways first is
            // Back, and the strip leaves it alone
            var armed = focus == null
            if (armed) { touching = true; pick(down.position.y, size.height) }
            // then only a finger well off the strip is heading for the apps; the letter holds and its place is passed on.
            // A wobble sideways while sliding never holds the letter, and coming back near the strip lets it follow again
            var away = false; var last = down.position
            fun onScreen(p: Offset) = at[0]?.takeIf { it.isAttached }?.localToRoot(p)
            fun arm(y: Float) { armed = true; touching = true; pick(y, size.height) }
            val leave = 56.dp.toPx(); val back = 32.dp.toPx(); val wait = 150L
            while (true) {
                val event = if (armed) awaitPointerEvent() else withTimeoutOrNull(wait) { awaitPointerEvent() }
                if (event == null) { arm(last.y); continue } // held still: it's for the letters
                val change = event.changes.firstOrNull() ?: break
                if (!change.pressed) {
                    // a quick tap shows its letter and keeps it
                    if (!armed && kotlin.math.abs(change.position.x - down.position.x) < 12.dp.toPx()) arm(down.position.y)
                    break
                }
                change.consume()
                val p = change.position; last = p
                if (focus == null) { pick(p.y, size.height); continue }
                if (!armed) {
                    val d = p - down.position
                    if (kotlin.math.abs(d.y) > 8.dp.toPx() && kotlin.math.abs(d.y) > kotlin.math.abs(d.x)) arm(p.y) else continue
                }
                val out = when { p.x < 0 -> -p.x; p.x > size.width -> p.x - size.width; else -> 0f }
                away = out > if (away) back else leave
                if (away) focus.onPoint(onScreen(p)) else { focus.onPoint(null); pick(p.y, size.height) }
            }
            if (armed) focus?.onLift(if (away) onScreen(last) else null)
            touching = false; current = null
        }
    }
    val left = remember { arrayOfNulls<LayoutCoordinates>(1) }; val right = remember { arrayOfNulls<LayoutCoordinates>(1) }
    Box(Modifier.align(Alignment.CenterStart).fillMaxHeight().width(Gap.Page).testTag("alphabetLeft").then(drag(left)))
    Column(
        Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(StripWidth).testTag("alphabet").onSizeChanged { stripHeight = it.height.toFloat() }
            .graphicsLayer { alpha = shown }.then(drag(right)),
        Arrangement.SpaceEvenly, Alignment.CenterHorizontally,
    ) {
        alphabet.forEachIndexed { i, c ->
            val bow = Modifier.graphicsLayer {
                // a bell curve around the finger: the nearest letters move furthest out and grow, the far ones stay put
                val dy = (i + .5f) / alphabet.size * stripHeight - fingerY
                val pull = exp(-(dy / 56.dp.toPx()).pow(2)) * wave
                translationX = -pull * 40.dp.toPx(); scaleX = 1 + pull * .7f; scaleY = scaleX
            }
            val color = when { c == marked -> accent; c in letters || (c == GEAR && settings != null) -> t.soft; else -> t.line(.25f) }
            // drawn behind, not laid out, so the strip keeps its spacing on short screens
            val ring = if (c == marked) Modifier.testTag("alphabetMark_$c").drawBehind { drawCircle(accent, 9.dp.toPx(), style = Stroke(1.5.dp.toPx())) } else Modifier
            if (c == GEAR) LineIcon(Icons.GEAR, bow.then(ring).testTag("alphabetGear"), size = 12.dp, color = color)
            // two lines allowed so the letter skips HudText's marquee: the strip redraws often while the list scrolls
            else HudText(c.toString(), bow.then(ring), size = 10.sp, spacing = 0.em, color = color, maxLines = 2)
        }
    }
    // FOCUS SEARCH shows the letter big on its own panel, so the disc stays away
    current?.takeIf { focus == null }?.let { c ->
        val half = with(LocalDensity.current) { 32.dp.toPx() }
        // a solid disc with an accent ring keeps the letter readable over whatever row it lands on; it pops in with the letter
        val pop = remember { Animatable(.7f) }; val spec: AnimationSpec<Float> = motion(180)
        LaunchedEffect(Unit) { pop.animateTo(1f, spec) }
        Box(Modifier.align(Alignment.TopEnd).padding(end = 88.dp).offset { IntOffset(0, (fingerY - half).roundToInt()) }
            .size(64.dp).graphicsLayer { scaleX = pop.value; scaleY = pop.value }.shadow(12.dp, CircleShape)
            .background(t.bg, CircleShape).border(2.dp, accent, CircleShape).testTag("alphabetBig"), Alignment.Center) {
            if (c == GEAR) LineIcon(Icons.GEAR, size = 34.dp, color = accent) else HudText(c.toString(), size = 34.sp, display = true, spacing = 0.em, color = accent)
        }
    }
}
