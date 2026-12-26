@file:OptIn(ExperimentalLayoutApi::class)

package dev.tachyon.sentinel.ui.launch

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.VizStyle
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.onColor
import dev.tachyon.sentinel.ui.Lucide
import dev.tachyon.sentinel.ui.home.VizMemo
import dev.tachyon.sentinel.ui.home.drawViz
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalMotion
import dev.tachyon.sentinel.ui.theme.LocalTokens
import kotlin.math.exp
import kotlin.math.sin

/** SEE WHAT'S NEW, or REPLAY in IDENTITY, sets this; the tour plays over everything until it ends. */
object NewsTour { val open = mutableStateOf(false) }

/** The steps of the what's-new tour: a name and one line for the card, and how long the step's demo runs before it plays again. */
enum class NewsStep(val title: String, val line: String, val loop: Int) {
    INTRO("WHAT'S NEW IN 1.3", "EIGHT BIG CHANGES · ABOUT A MINUTE", 13_600),
    LOOK("A SOFTER LOOK", "CLASSIC STAYS IN DISPLAY › LOOK", 5_600),
    WEATHER("WEATHER PAGE", "SWIPE RIGHT ON HOME · CHANGE IT IN GESTURES", 6_200),
    FOCUS("FOCUS SEARCH", "HOLD THE A–Z STRIP · TURN IT ON IN INDEX", 7_600),
    PRIVATE("PRIVATE UNITS", "HOLD AN APP › PRIVATE", 7_000),
    SEARCH("SEARCH EVERYTHING", "APPS, SETTINGS, PEOPLE, MATH, THE WEB", 7_600),
    STACKS("SIGNALS STACKS", "ONE STACK PER APP · TAP TO FAN OUT", 6_400),
    VIZ("THE VISUALIZER, LIVE", "EVERY PLAYER AT ONCE · SIX NEW STYLES", 16_800),
    STANDBY("STANDBY", "SIDEWAYS WHILE IT CHARGES", 8_200),
    OUTRO("THAT'S 1.3", "AND A LOT MORE ON GITHUB", 4_000),
}

/**
 * Each step plays its feature on a small demo screen, with a fingertip doing the gesture, over and over; the card at the bottom
 * only names it. Nothing moves on by itself: NEXT does, with a slow crossfade. With MOTION off each demo shows how it ends.
 * [onEnd] is true when the tour was watched to GO HOME, false when it was skipped or backed out of.
 */
@Composable
fun WhatsNewTour(s: Settings, onNotes: () -> Unit, onEnd: (Boolean) -> Unit) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    var at by rememberSaveable { mutableIntStateOf(0) }
    val step = NewsStep.entries[at]
    val last = step == NewsStep.OUTRO
    BackHandler { if (at > 0) at-- else onEnd(false) }
    Box(Modifier.fillMaxSize().background(t.bg).pointerInput(Unit) { detectTapGestures { } }.testTag("newsTour")) {
        AnimatedContent(step, transitionSpec = { fadeIn(tween(450, 200)) togetherWith fadeOut(tween(350)) }, label = "scene") { st ->
            Box(Modifier.fillMaxSize().statusBarsPadding()) { Scene(st, s.unitId) }
        }
        val card = RoundedCornerShape(22.dp); val small = RoundedCornerShape(10.dp)
        Column(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(10.dp).fillMaxWidth().clip(card).background(t.panel)
            .border(1.dp, t.line(.12f), card).padding(16.dp)) {
            Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
                NewsStep.entries.forEach { Box(Modifier.weight(1f).height(3.dp).clip(RoundedCornerShape(2.dp)).background(if (it.ordinal <= at) accent else t.line(.12f))) }
                HudText("%02d / %02d".format(at + 1, NewsStep.entries.size), Modifier.padding(start = Gap.S), size = 8.sp, color = t.dim, spacing = 0.24.em)
            }
            AnimatedContent(step, transitionSpec = { fadeIn(tween(350, 250)) togetherWith fadeOut(tween(200)) }, label = "words") { st ->
                Column(Modifier.testTag("newsStep_${st.name}"), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (st != NewsStep.INTRO && st != NewsStep.OUTRO) HudText("NEW", Modifier.padding(end = Gap.S).clip(RoundedCornerShape(5.dp)).background(accent).padding(5.dp, 3.dp), size = 7.sp, color = onColor(accent), spacing = 0.22.em)
                        HudText(st.title, size = 16.sp, display = true, spacing = 0.05.em)
                    }
                    HudText(st.line, size = 9.sp, color = t.dim, spacing = 0.2.em, maxLines = 2)
                    if (st == NewsStep.OUTRO) HudButton(onNotes, Modifier.padding(top = 5.dp).fillMaxWidth().height(40.dp).clip(small).background(t.line(.08f)).testTag("newsNotes")) {
                        Row(horizontalArrangement = Arrangement.spacedBy(Gap.S), verticalAlignment = Alignment.CenterVertically) {
                            HudText("FULL NOTES ON GITHUB", size = 9.sp, spacing = 0.22.em); LineIcon(Lucide.ARROW_UP_RIGHT, size = 12.dp)
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 14.dp), Arrangement.spacedBy(Gap.S), Alignment.CenterVertically) {
                if (at > 0) HudButton({ at-- }, Modifier.size(40.dp).clip(small).border(1.dp, t.line(.18f), small).testTag("newsBack"), label = "Back") { LineIcon(Icons.LEFT, size = 14.dp, color = t.dim) }
                if (!last) HudButton({ onEnd(false) }, Modifier.height(40.dp).testTag("newsSkip")) { HudText("SKIP TOUR", Modifier.padding(horizontal = Gap.S), size = 8.sp, color = t.dim, spacing = 0.24.em) }
                Box(Modifier.weight(1f))
                HudButton({ if (last) onEnd(true) else at++ }, Modifier.height(40.dp).clip(small).background(t.fg).testTag("newsNext")) {
                    HudText(if (last) "GO HOME" else "NEXT  →", Modifier.padding(horizontal = 18.dp), size = 9.sp, color = t.bg, spacing = 0.24.em)
                }
            }
        }
    }
}

// ---------- the clock every demo runs on

/** Milliseconds into the step's loop, starting over every [NewsStep.loop]; with MOTION off it stays where the demo ends. */
@Composable
private fun loopTime(step: NewsStep): Int {
    val motion = LocalMotion.current
    var ms by remember { mutableIntStateOf(if (motion) 0 else step.loop - 1) }
    if (motion) LaunchedEffect(step) { val start = withFrameMillis { it }; while (true) withFrameMillis { ms = ((it - start) % step.loop).toInt() } }
    return ms
}

/** 0 before [from], 1 after [from] + [dur], eased in between. */
private fun Int.at(from: Int, dur: Int) = FastOutSlowInEasing.transform(((this - from) / dur.toFloat()).coerceIn(0f, 1f))

private fun mix(a: Float, b: Float, p: Float) = a + (b - a) * p

/** Up over [up], held, back down over [down]: something that appears and goes again within one loop. */
private fun Int.span(up: Int, down: Int, dur: Int = 500) = at(up, dur) - at(down, dur)

@Composable
private fun Scene(step: NewsStep, unit: String) {
    val ms = loopTime(step)
    when (step) {
        NewsStep.INTRO -> Intro(ms)
        NewsStep.LOOK -> Look(ms, unit)
        NewsStep.WEATHER -> WeatherDemo(ms, unit)
        NewsStep.FOCUS -> Focus(ms, unit)
        NewsStep.PRIVATE -> Private(ms, unit)
        NewsStep.SEARCH -> Search(ms)
        NewsStep.STACKS -> Stacks(ms, unit)
        NewsStep.VIZ -> VizDemo(ms, unit)
        NewsStep.STANDBY -> Standby(ms, unit)
        NewsStep.OUTRO -> Outro(ms)
    }
}

// ---------- the pieces the demos are made of

private class Demo(val name: String, val icon: String, val color: Long)

private val Demos = listOf(
    Demo("CALCULATOR", Lucide.EQUAL, 0xFF6B7280), Demo("CALENDAR", Lucide.CALENDAR, 0xFFEF4444), Demo("CAMERA", Lucide.EYE, 0xFF374151),
    Demo("CLOCK", Lucide.CLOCK, 0xFF1F2937), Demo("DRIVE", Lucide.DRIVE, 0xFF0891B2), Demo("FILES", Lucide.FOLDER, 0xFF0EA5E9),
    Demo("GALLERY", Lucide.IMAGE, 0xFFF59E0B), Demo("GAMES", Lucide.SHAPES, 0xFF7C3AED), Demo("MAIL", Lucide.SEND, 0xFF2563EB),
    Demo("MAPS", Lucide.MAP_PIN, 0xFF10B981), Demo("MESSAGES", Lucide.MESSAGE, 0xFF22C55E), Demo("MUSIC", Lucide.VISUALIZER, 0xFFEC4899),
)
private fun demo(name: String) = Demos.first { it.name == name }

@Composable
private fun AppTile(d: Demo, size: Dp = 34.dp, modifier: Modifier = Modifier) =
    Box(modifier.size(size).clip(RoundedCornerShape(size / 3)).background(Color(d.color)), Alignment.Center) { LineIcon(d.icon, size = size * .45f, color = Color.White, stroke = 2f) }

@Composable
private fun Head(unit: String, code: String) {
    val t = LocalTokens.current
    Row(Modifier.fillMaxWidth().padding(22.dp, 14.dp), Arrangement.spacedBy(Gap.S), Alignment.CenterVertically) {
        HudText("UNIT // $unit", size = 8.sp, color = t.dim, spacing = 0.22.em); HudText(code, size = 8.sp, color = t.dim, spacing = 0.22.em)
        Box(Modifier.weight(1f)); HudText("10:38", size = 8.sp, color = t.dim, spacing = 0.22.em)
    }
}

@Composable
private fun Title(text: String, right: @Composable () -> Unit = {}) =
    Row(Modifier.fillMaxWidth().padding(18.dp, 6.dp), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
        HudText(text, Modifier.weight(1f), size = 17.sp, display = true, spacing = 0.05.em); right()
    }

/** A see-through fingertip at ([x], [y]) inside the demo; pressed, it shrinks a little. */
@Composable
private fun Finger(x: Dp, y: Dp, alpha: Float, down: Boolean) {
    if (alpha <= 0f) return
    val fg = LocalTokens.current.fg
    Box(Modifier.offset(x - 18.dp, y - 18.dp).size(36.dp).graphicsLayer { this.alpha = alpha; scaleX = if (down) .82f else 1f; scaleY = scaleX }
        .clip(CircleShape).background(fg.copy(alpha = if (down) .45f else .3f)).border(2.dp, fg.copy(alpha = .55f), CircleShape))
}

@Composable
private fun Toast(text: String, alpha: Float) {
    if (alpha <= 0f) return
    val t = LocalTokens.current
    Box(Modifier.fillMaxWidth().padding(top = 70.dp), Alignment.TopCenter) {
        HudText(text, Modifier.graphicsLayer { this.alpha = alpha; translationY = (1 - alpha) * -16f }.clip(RoundedCornerShape(12.dp)).background(t.fg).padding(14.dp, 9.dp), size = 9.sp, color = t.bg, spacing = 0.2.em)
    }
}

/** Home: the clock, three readouts and the dock. [soft] runs from the classic look (0) to the 1.3 look (1). */
@Composable
private fun MockHome(unit: String, soft: Float = 1f) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    Box(Modifier.fillMaxSize().background(t.bg)) {
        Column {
            Head(unit, "SEC_HOME")
            Middle { HudText("10:38", Modifier.padding(top = 30.dp), size = 64.sp, display = true, spacing = (-0.02).em) }
            Middle { HudText("THU · 24.12", Modifier.padding(top = 6.dp), size = 8.sp, color = t.dim, spacing = 0.2.em) }
            Row(Modifier.padding(18.dp, 18.dp), Arrangement.spacedBy(6.dp)) {
                listOf(Triple(Lucide.BATTERY, "82%", "PWR"), Triple(Lucide.BELL, "4", "NOTIF"), Triple(Lucide.CLOUD_SUN, "24°", "WX")).forEach { (icon, v, c) ->
                    val shape = RoundedCornerShape(lerp(2.dp, 16.dp, soft))
                    Column(Modifier.weight(1f).clip(shape).background(t.line(.055f * soft)).border(1.dp, t.line(mix(.22f, .08f, soft)), shape).padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.size(26.dp).clip(RoundedCornerShape(9.dp)).background(accent.copy(alpha = .22f * soft)), Alignment.Center) { LineIcon(icon, size = 14.dp, color = lerp(t.fg, accent, soft)) }
                        HudText(v, size = 15.sp, display = true); HudText(c, size = 7.sp, color = t.dim, spacing = 0.16.em)
                    }
                }
            }
        }
        val dock = RoundedCornerShape(lerp(2.dp, 22.dp, soft))
        Row(Modifier.align(Alignment.BottomCenter).padding(start = 18.dp, end = 18.dp, bottom = 210.dp).fillMaxWidth().clip(dock).background(t.line(.055f * soft))
            .border(1.dp, t.line(mix(.18f, .08f, soft)), dock).padding(12.dp, 10.dp), Arrangement.SpaceBetween) {
            listOf("MESSAGES", "MAIL", "CAMERA", "MAPS", "MUSIC").forEach { AppTile(demo(it)) }
        }
    }
}

@Composable
private fun Middle(content: @Composable () -> Unit) = Box(Modifier.fillMaxWidth(), Alignment.Center) { content() }

// ---------- the demos

@Composable
private fun Intro(ms: Int) {
    val t = LocalTokens.current
    val names = listOf("A SOFTER LOOK", "A WEATHER PAGE", "FOCUS SEARCH", "PRIVATE UNITS", "SEARCH EVERYTHING", "SIGNALS STACKS", "THE VISUALIZER", "STANDBY")
    val p = ms.at(100, 900)
    val slot = ms / 1700; val inSlot = ms % 1700
    Column(Modifier.fillMaxWidth().padding(top = 150.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        HudText("1.3", Modifier.graphicsLayer { alpha = p; scaleX = .8f + .2f * p; scaleY = scaleX }, size = 120.sp, display = true, spacing = (-0.04).em)
        HudText(names[slot % names.size], Modifier.padding(top = 18.dp).graphicsLayer { alpha = inSlot.at(0, 400) - inSlot.at(1300, 400) }, size = 10.sp, color = t.dim, spacing = 0.24.em)
    }
}

@Composable
private fun Look(ms: Int, unit: String) {
    val p = ms.span(1400, 4200, 900)
    val t = LocalTokens.current; val accent = LocalAccent.current
    MockHome(unit, p)
    Box(Modifier.fillMaxWidth().padding(top = 250.dp), Alignment.TopCenter) {
        HudText(if (p > .5f) "1.3 SOFT" else "CLASSIC", Modifier.clip(RoundedCornerShape(10.dp)).background(lerp(t.line(.1f), accent, p)).padding(12.dp, 6.dp),
            size = 8.sp, color = lerp(t.fg, Color.White, p), spacing = 0.24.em)
    }
}

@Composable
private fun WeatherDemo(ms: Int, unit: String) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val drag = ms.at(1100, 1000)
    val p = drag - ms.at(4400, 1000)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val w = maxWidth
        MockHome(unit)
        Column(Modifier.fillMaxSize().graphicsLayer { translationX = -(1 - p) * w.toPx() }.background(t.bg)) {
            Head(unit, "SEC_WX"); Title("WEATHER")
            Column(Modifier.padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(t.line(.055f)).padding(16.dp)) {
                    Column {
                        HudText("SÃO PAULO", size = 8.sp, color = t.dim, spacing = 0.16.em)
                        HudText("24°", Modifier.padding(top = 10.dp), size = 60.sp, display = true)
                        HudText("PARTLY CLOUDY", size = 9.sp, spacing = 0.3.em)
                    }
                    LineIcon(Lucide.CLOUD_SUN, Modifier.align(Alignment.TopEnd), size = 54.dp, color = accent)
                }
                HudText("RAIN SOON", size = 8.sp, color = t.dim, spacing = 0.28.em)
                Row(Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(20.dp)).background(t.line(.055f)).padding(12.dp), Arrangement.spacedBy(3.dp), Alignment.Bottom) {
                    listOf(0, 0, 10, 40, 80, 70, 50, 20, 0, 0, 0, 0).forEach { v ->
                        Box(Modifier.weight(1f).height(maxOf(3, v * 2 / 5).dp).clip(RoundedCornerShape(3.dp)).background(if (v > 0) accent else t.line(.12f)))
                    }
                }
                HudText("NEXT 7 DAYS", size = 8.sp, color = t.dim, spacing = 0.28.em)
                listOf("TODAY", "FRI", "SAT").forEachIndexed { k, d ->
                    Row(Modifier.height(26.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                        HudText(d, Modifier.width(44.dp), size = 8.sp, spacing = 0.16.em); HudText("${18 - k}°", size = 8.sp, color = t.dim)
                        Box(Modifier.weight(1f).padding(start = (k * 6).dp, end = (k * 10).dp).height(6.dp).clip(RoundedCornerShape(3.dp)).background(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(t.fg, accent))))
                        HudText("${27 - k}°", size = 8.sp)
                    }
                }
            }
        }
        Finger(lerp(30.dp, w - 70.dp, drag), 330.dp, ms.span(700, 2100, 200), down = ms in 1000..2100)
    }
}

@Composable
private fun Focus(ms: Int, unit: String) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val strip = "#ABCDEFGHIJKLMNOPQRSTUVWXYZ"
    val top = 110.dp; val height = 400.dp
    fun y(l: Char) = top + height * ((strip.indexOf(l) + .5f) / strip.length)
    val letter = when { ms < 2350 -> 'C'; ms < 2700 -> 'D'; ms < 3750 -> 'F'; ms < 4100 -> 'G'; else -> 'M' }
    val on = ms.span(1000, 7000, 350)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val sx = maxWidth - 19.dp
        Column {
            Head(unit, "SEC_INDEX"); Title("INDEX") { HudText("114 UNITS", size = 8.sp, color = t.dim, spacing = 0.16.em) }
            Column(Modifier.padding(start = 12.dp, end = 44.dp).graphicsLayer { alpha = 1 - .92f * on }) {
                Demos.forEachIndexed { k, d ->
                    Row(Modifier.padding(6.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                        HudText("%02d".format(k + 1), size = 7.sp, color = t.dim); AppTile(d); HudText(d.name, size = 10.sp, spacing = 0.16.em)
                    }
                }
            }
        }
        // the letter's apps, the way FOCUS SEARCH shows them
        val apps = Demos.filter { it.name.first() == letter }
        Column(Modifier.offset(18.dp, top).padding(end = 84.dp).graphicsLayer { alpha = on }) {
            Row(verticalAlignment = Alignment.Bottom) {
                HudText(letter.toString(), size = 76.sp, display = true)
                HudText("${apps.size} UNITS", Modifier.padding(start = 10.dp, bottom = 10.dp), size = 8.sp, color = t.dim, spacing = 0.16.em)
            }
            FlowRow(Modifier.padding(top = 14.dp), Arrangement.spacedBy(14.dp), Arrangement.spacedBy(14.dp)) {
                apps.forEach { d ->
                    val lit = d.name == "MAIL" && ms in 5600..6500
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AppTile(d, 50.dp, Modifier.graphicsLayer { scaleX = if (lit) 1.12f else 1f; scaleY = scaleX }.then(if (lit) Modifier.border(2.dp, t.fg, RoundedCornerShape(17.dp)) else Modifier))
                        HudText(d.name, size = 7.sp, spacing = 0.12.em)
                    }
                }
            }
        }
        Column(Modifier.offset(sx - 13.dp, top).width(26.dp).height(height).clip(RoundedCornerShape(13.dp)).background(t.line(.09f * on)), Arrangement.SpaceEvenly, Alignment.CenterHorizontally) {
            strip.forEach { l ->
                val hot = on > 0f && l == letter
                HudText(l.toString(), Modifier.graphicsLayer { scaleX = if (hot) 1.8f else 1f; scaleY = scaleX; translationX = if (hot) -8f else 0f }, size = 7.sp, color = if (hot) accent else t.dim, spacing = 0.em)
            }
        }
        // hold C, slide down to F and on to M, then over onto MAIL
        val fy = when { ms < 2000 -> y('C'); ms < 3300 -> lerp(y('C'), y('F'), ms.at(2000, 700)); ms < 4700 -> lerp(y('F'), y('M'), ms.at(3300, 800)); else -> lerp(y('M'), top + 128.dp, ms.at(4700, 900)) }
        val fx = if (ms < 4700) sx else lerp(sx, 43.dp, ms.at(4700, 900))
        Finger(fx, fy, ms.span(700, 6100, 250), down = ms in 700..6100)
        Toast("OPENING MAIL", ms.span(6100, 7100, 250))
    }
}

@Composable
private fun Private(ms: Int, unit: String) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val gone = ms.at(3300, 600)
    val menu = ms.span(1400, 3300, 300)
    Box(Modifier.fillMaxSize()) {
        Column {
            Head(unit, "SEC_INDEX"); Title("INDEX")
            Column(Modifier.padding(horizontal = 18.dp)) {
                listOf(demo("MESSAGES"), demo("MUSIC"), Demo("NOTES", Lucide.TYPE, 0xFF0F766E), Demo("BANK", Lucide.STORE, 0xFFB45309), Demo("PHONE", Lucide.PHONE, 0xFF16A34A)).forEach { d ->
                    val bank = d.name == "BANK"
                    Row(Modifier.fillMaxWidth().height(if (bank) 50.dp * (1 - gone) else 50.dp).graphicsLayer { alpha = if (bank) 1 - gone else 1f }
                        .clip(RoundedCornerShape(16.dp)).background(if (bank && ms in 600..3300) t.line(.08f) else Color.Transparent).padding(horizontal = 6.dp),
                        Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { AppTile(d); HudText(d.name, size = 10.sp, spacing = 0.16.em) }
                }
                val pulse = ms.span(3900, 4300, 200)
                Row(Modifier.padding(top = 14.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(t.line(.055f))
                    .border(1.5.dp, accent.copy(alpha = ms.span(3900, 5600, 300)), RoundedCornerShape(20.dp)).padding(14.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                    Box(Modifier.size(36.dp).graphicsLayer { scaleX = 1 + .25f * pulse; scaleY = scaleX }.clip(RoundedCornerShape(11.dp)).background(accent.copy(alpha = .22f)), Alignment.Center) { LineIcon(Icons.LOCK, size = 16.dp, color = accent) }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        HudText("PRIVATE", size = 10.sp, spacing = 0.2.em)
                        HudText("${if (ms >= 3900) 3 else 2} UNITS · BEHIND YOUR FINGERPRINT", size = 7.sp, color = t.dim, spacing = 0.14.em)
                    }
                    LineIcon(Lucide.FINGERPRINT, size = 20.dp)
                }
            }
        }
        Row(Modifier.offset(60.dp, 290.dp).graphicsLayer { alpha = menu; scaleX = .9f + .1f * menu; scaleY = scaleX }, Arrangement.spacedBy(6.dp)) {
            listOf(Lucide.PIN to "DOCK", Icons.LOCK to "PRIVATE", Lucide.INFO to "INFO").forEach { (icon, name) ->
                val picked = name == "PRIVATE" && ms >= 2900
                Column(Modifier.size(66.dp, 58.dp).clip(RoundedCornerShape(16.dp)).background(if (picked) t.fg else t.panel).border(1.dp, t.line(.12f), RoundedCornerShape(16.dp)),
                    Arrangement.spacedBy(6.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
                    LineIcon(icon, size = 15.dp, color = if (picked) t.bg else t.fg); HudText(name, size = 7.sp, color = if (picked) t.bg else t.fg, spacing = 0.18.em)
                }
            }
        }
        val fy = if (ms < 2100) 355.dp else lerp(355.dp, 319.dp, ms.at(2100, 700))
        val fx = if (ms < 2100) 120.dp else lerp(120.dp, 165.dp, ms.at(2100, 700))
        Finger(fx, fy, ms.span(600, 3300, 200), down = ms in 600..1400 || ms in 2900..3300)
    }
}

@Composable
private fun Search(ms: Int) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val q = "12 × 7 + 6"
    val typed = ((ms - 600) / 140).coerceIn(0, q.length)
    val first = 600 + q.length * 140 + 300
    @Composable fun Rise(from: Int, content: @Composable () -> Unit) {
        val p = ms.at(from, 400)
        if (p > 0f) Box(Modifier.graphicsLayer { alpha = p; translationY = (1 - p) * 24f }) { content() }
    }
    @Composable fun Label(text: String) = HudText(text, Modifier.padding(top = 14.dp, bottom = 8.dp), size = 8.sp, color = t.dim, spacing = 0.28.em)
    Column(Modifier.padding(18.dp, 30.dp)) {
        Row(Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(18.dp)).background(t.line(.055f)).padding(horizontal = 14.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            LineIcon(Lucide.SEARCH, size = 16.dp); HudText(q.take(typed), size = 14.sp, spacing = 0.12.em)
            Box(Modifier.size(2.dp, 18.dp).background(accent.copy(alpha = if (ms / 500 % 2 == 0) 1f else 0f)))
        }
        Rise(first) {
            Column(Modifier.padding(top = 10.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(t.line(.055f)).padding(16.dp)) {
                HudText("MATH", size = 7.sp, color = t.dim, spacing = 0.16.em); HudText("= 90", Modifier.padding(top = 8.dp), size = 40.sp, display = true, color = accent)
            }
        }
        Rise(first + 600) { Column { Label("UNITS"); Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Demos.take(4).forEach { AppTile(it, 40.dp) } } } }
        Rise(first + 1200) { Column { Label("IN SETTINGS"); HudText("CLOCK FACES · 03 CHRONO ›", Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(t.line(.055f)).padding(12.dp), size = 8.sp, spacing = 0.18.em) } }
        Rise(first + 1800) { Column { Label("THE WEB")
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(t.line(.055f)).padding(12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                LineIcon(Lucide.GLOBE, size = 13.dp); HudText("SEARCH \"$q\"", size = 8.sp, spacing = 0.18.em)
            } } }
    }
}

@Composable
private fun Stacks(ms: Int, unit: String) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val open = ms.span(1100, 4100, 700)
    @Composable fun Card(d: Demo, who: String, text: String, behind: Int = 0, modifier: Modifier = Modifier) = Box(modifier.fillMaxWidth().padding(bottom = (behind * 7).dp)) {
        // the cards under the top one peek out below it
        for (k in behind downTo 1) Box(Modifier.align(Alignment.BottomCenter).padding(horizontal = (k * 9).dp).offset(y = (k * 7).dp).fillMaxWidth().height(20.dp)
            .clip(RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)).background(t.line(.06f - k * .02f).compositeOver(t.bg)))
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(t.line(.06f).compositeOver(t.bg)).border(1.dp, t.line(.08f), RoundedCornerShape(20.dp)).padding(12.dp), Arrangement.spacedBy(11.dp)) {
            AppTile(d); Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { HudText(who, size = 9.sp, spacing = 0.14.em); HudText(text, size = 10.sp, color = t.soft, spacing = 0.02.em) }
        }
    }
    Box(Modifier.fillMaxSize()) {
        Column {
            Head(unit, "SEC_SIGNALS")
            Title("SIGNALS") { HudText("9", Modifier.clip(RoundedCornerShape(7.dp)).background(accent).padding(7.dp, 3.dp), size = 9.sp, display = true, color = onColor(accent)) }
            Column(Modifier.padding(horizontal = 18.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Card(demo("MAIL"), "MAIL · 3", "Weekly report is ready to read", behind = if (open > .5f) 0 else 2)
                Column(Modifier.height(132.dp * open).graphicsLayer { alpha = open; clip = true }, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Card(demo("MAIL"), "MAIL", "Your invoice for December"); Card(demo("MAIL"), "MAIL", "Your flight is confirmed")
                }
                Card(Demo("PARCELS", Lucide.ARCHIVE, 0xFFF97316), "PARCELS · 2", "Headphones · out for delivery", behind = 1)
                Card(demo("MESSAGES"), "SAM", "Are we still on for eight?")
                Card(demo("CALENDAR"), "CALENDAR · 2", "Design review in 15 minutes", behind = 1)
            }
        }
        val tap = ms in 800..1100 || ms in 3800..4100
        Finger(200.dp, 150.dp, ms.span(700, 1500, 150) + ms.span(3700, 4400, 150), down = tap)
    }
}

@Composable
private fun VizDemo(ms: Int, unit: String) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val players = listOf("CLASSIC", "IMMERSE", "CONSOLE", "VINYL", "TAPE", "ORBIT", "TILES")
    val styles = listOf(VizStyle.PEAKS, VizStyle.MIRROR, VizStyle.LED, VizStyle.SCOPE, VizStyle.BLOOM, VizStyle.CASCADE)
    val slot = ms / 2400; val glide = (ms % 2400).at(1500, 900)
    // along the rail one player at a time, then back to the first in one glide
    val pos = if (slot < players.lastIndex) slot + glide else players.lastIndex * (1 - glide)
    val style = styles[(if (glide > .5f) slot + 1 else slot) % styles.size]
    val time = ms / 1000f
    val kick = exp(-((time * 2) % 1) * 5)
    val levels = FloatArray(10) { i -> minOf(1f, .12f + kick * (1 - i / 10f) * .9f + .25f * sin(time * 3 + i * 1.7f).let { it * it }) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val w = maxWidth
        Column {
            Head(unit, "SEC_CONFIG")
            Title("VISUALIZER") { HudText("7 PLAYERS · 14 STYLES", size = 7.sp, color = t.dim, spacing = 0.16.em) }
            Box(Modifier.padding(top = 10.dp).fillMaxWidth().height(290.dp)) {
                players.forEachIndexed { k, name ->
                    val d = k - pos; val focus = 1 - minOf(1f, kotlin.math.abs(d))
                    val memo = remember { VizMemo() }
                    Column(Modifier.offset(w / 2 - 70.dp + 152.dp * d, 10.dp).size(140.dp, 270.dp).graphicsLayer { alpha = .5f + .5f * focus; scaleX = .9f + .1f * focus; scaleY = scaleX }
                        .clip(RoundedCornerShape(16.dp)).border((1 + focus).dp, t.line(.18f + .82f * focus), RoundedCornerShape(16.dp)).padding(12.dp)) {
                        val round = name == "VINYL" || name == "ORBIT"
                        Box(Modifier.fillMaxWidth().weight(1f).padding(if (round) 6.dp else 0.dp).clip(if (round) CircleShape else RoundedCornerShape(10.dp)).background(t.line(.1f)))
                        Canvas(Modifier.padding(top = 10.dp).fillMaxWidth().height(40.dp)) { drawViz(style, levels, t.fg, accent, t.line(.1f), memo = memo) }
                        Middle { HudText(name, Modifier.padding(top = 8.dp), size = 7.sp, spacing = 0.22.em) }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 14.dp), Arrangement.Center, Alignment.CenterVertically) {
                HudText("NEW", Modifier.padding(end = Gap.S).clip(RoundedCornerShape(5.dp)).background(accent).padding(5.dp, 3.dp), size = 7.sp, color = onColor(accent), spacing = 0.22.em)
                HudText(style.name, size = 16.sp, display = true, spacing = 0.1.em)
            }
        }
    }
}

@Composable
private fun Standby(ms: Int, unit: String) {
    val accent = LocalAccent.current
    val turn = ms.at(1700, 900)
    val dark = ms.span(2500, 6800, 800)
    val red = ms.at(4600, 1200)
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().graphicsLayer { rotationZ = -90 * turn; scaleX = 1 - .4f * turn; scaleY = scaleX }) { MockHome(unit) }
        Box(Modifier.fillMaxWidth().padding(top = 250.dp).graphicsLayer { alpha = ms.span(700, 1700, 300) }, Alignment.TopCenter) {
            Row(Modifier.clip(RoundedCornerShape(10.dp)).background(accent).padding(12.dp, 6.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                LineIcon(Lucide.BOLT, size = 11.dp, color = onColor(accent)); HudText("CHARGING", size = 8.sp, color = onColor(accent), spacing = 0.24.em)
            }
        }
        // after 22:00 the clock turns red, easy on the eyes in the dark
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = dark }.background(Color.Black), Alignment.Center) {
            val ink = lerp(Color(0xFFFBFAF2), Color(0xFFE5484D), red)
            Column(Modifier.padding(bottom = 160.dp).graphicsLayer { rotationZ = 90f }, horizontalAlignment = Alignment.CenterHorizontally) {
                HudText("10:38", size = 96.sp, display = true, color = ink, spacing = (-0.02).em)
                HudText("CHARGING 64%   ·   24° CLOUDY", size = 8.sp, color = ink.copy(alpha = .6f), spacing = 0.24.em)
            }
        }
    }
}

@Composable
private fun Outro(ms: Int) {
    val t = LocalTokens.current
    val more = listOf("NEW PALETTES", "NEW FACES", "EIGHT READOUTS", "WALLPAPERS", "FONTS", "FOUR PLAYERS", "DAILY BRIEFING", "UPDATES IN THE APP", "QUIET HOURS", "CODE COPY")
    Column(Modifier.fillMaxWidth().padding(24.dp, 140.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        HudText("1.3", Modifier.graphicsLayer { alpha = ms.at(0, 500) }, size = 96.sp, display = true, spacing = (-0.04).em)
        FlowRow(Modifier.padding(top = 20.dp), Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), Arrangement.spacedBy(6.dp)) {
            more.forEachIndexed { k, m ->
                val p = ms.at(300 + k * 160, 400)
                HudText(m, Modifier.graphicsLayer { alpha = p; translationY = (1 - p) * 16f }.clip(RoundedCornerShape(10.dp)).background(t.line(.055f)).padding(11.dp, 8.dp), size = 7.sp, spacing = 0.18.em)
            }
        }
    }
}
