package dev.tachyon.sentinel.ui.launch

import dev.tachyon.sentinel.ui.settings.Support
import dev.tachyon.sentinel.ui.settings.SOURCE
import dev.tachyon.sentinel.ui.settings.KOFI
import dev.tachyon.sentinel.ui.settings.COFFEE
import dev.tachyon.sentinel.ui.Lucide
import dev.tachyon.sentinel.R
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateValueAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.VectorConverter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.system.Access
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.settings.Field
import dev.tachyon.sentinel.ui.settings.Grants
import dev.tachyon.sentinel.ui.sheets.Update
import dev.tachyon.sentinel.ui.theme.AccentPresets
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalMotion
import dev.tachyon.sentinel.ui.theme.LocalTokens

/** Parts of home the tour points at report where they are on screen. */
object Spots { val at = mutableStateMapOf<String, Rect>() }

// written only when the place changes, so a relayout (the header's seconds, a moving clock) costs nothing
fun Modifier.spot(name: String) = onGloballyPositioned { c -> c.boundsInRoot().let { if (Spots.at[name] != it) Spots.at[name] = it } }

/** The steps of the welcome tour, each with the parts of home it lights up (none: home stays half visible). */
enum class TourStep(val spots: List<String>) {
    CALL(listOf("unit")), ACCENT(listOf("clock", "readouts")), GESTURES(emptyList()), READOUTS(listOf("readouts")), ACCESS(emptyList()), ONLINE(listOf("unit")), SUPPORT(emptyList());
}

/** The gestures the tour asks for, in order. */
enum class TourGesture(val move: String, val opens: String) { DOWN("PULL DOWN", "SIGNALS"), UP("SWIPE UP", "INDEX"), HOLD("HOLD", "CONFIG") }

/** One box around every named part that has a place yet; null when there is nothing to light. */
fun spotOf(names: List<String>, at: Map<String, Rect>): Rect? = names.mapNotNull(at::get).reduceOrNull { a, b ->
    Rect(minOf(a.left, b.left), minOf(a.top, b.top), maxOf(a.right, b.right), maxOf(a.bottom, b.bottom))
}

/**
 * The welcome tour, once, on a fresh install, over home: call sign, accent, the gestures (done for real),
 * the readouts, access, the unit online, and where to support Sentinel. A card at the bottom leads; a spotlight shows what each step is about.
 * SKIP TOUR ends it on any step; Settings › IDENTITY replays it.
 */
@Composable
fun WelcomeTour(s: Settings, access: Access, grants: Grants, onUpdate: Update, onDone: () -> Unit) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val motion = LocalMotion.current
    var at by rememberSaveable { mutableIntStateOf(0) }
    val step = TourStep.entries[at]
    var done by remember { mutableStateOf(emptySet<TourGesture>()) }
    var peek by remember { mutableStateOf<TourGesture?>(null) }
    LaunchedEffect(peek) { if (peek != null) { kotlinx.coroutines.delay(900); peek = null } }
    val spot = spotOf(step.spots, Spots.at)
    val hole by animateValueAsState(spot ?: Rect(Offset(540f, 600f), 0f), Rect.VectorConverter, tween(if (motion) 420 else 0), label = "spot")
    val soft = step.spots.isEmpty()
    fun did(g: TourGesture) { done = done + g; peek = g }
    Box(Modifier.fillMaxSize().testTag("tour")) {
        // the dim with its spotlight; on the gestures step it listens for the gestures itself, so nothing opens under the tour
        Canvas(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .then(if (step == TourStep.GESTURES) Modifier
                .pointerInput(Unit) {
                    var dy = 0f
                    detectVerticalDragGestures(onDragStart = { dy = 0f }, onDragEnd = {
                        if (dy > 45.dp.toPx()) did(TourGesture.DOWN) else if (dy < -45.dp.toPx()) did(TourGesture.UP)
                    }) { change, d -> change.consume(); dy += d }
                }
                .pointerInput(Unit) { detectTapGestures(onLongPress = { did(TourGesture.HOLD) }) }
            else Modifier.pointerInput(Unit) { detectTapGestures { } })) {
            drawRect(Color.Black.copy(alpha = if (soft) .42f else .74f))
            if (!soft && hole.width > 0f) {
                val r = Rect(hole.left - 10.dp.toPx(), hole.top - 10.dp.toPx(), hole.right + 10.dp.toPx(), hole.bottom + 10.dp.toPx())
                val corner = CornerRadius(16.dp.toPx())
                drawRoundRect(Color.Black, r.topLeft, r.size, corner, blendMode = BlendMode.Clear)
                drawRoundRect(accent.copy(alpha = .7f), r.topLeft, r.size, corner, style = Stroke(1.dp.toPx()))
            }
        }
        if (step == TourStep.GESTURES) {
            if (motion) done.let { d -> TourGesture.entries.firstOrNull { it !in d } }?.let { Ghost(it) }
        }
        val card = RoundedCornerShape(22.dp)
        Column(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().imePadding().padding(10.dp).fillMaxWidth().clip(card).background(t.panel)
            .border(1.dp, t.line(.12f), card).pointerInput(Unit) { detectTapGestures { } }.padding(16.dp).testTag("tourCard")) {
            Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
                TourStep.entries.forEach { Box(Modifier.weight(1f).height(3.dp).clip(RoundedCornerShape(2.dp)).background(if (it.ordinal <= at) accent else t.line(.12f))) }
                HudText("0${at + 1} / 0${TourStep.entries.size}", Modifier.padding(start = Gap.S), size = 8.sp, color = t.dim, spacing = 0.24.em)
            }
            AnimatedContent(step, transitionSpec = { (fadeIn(tween(240)) + slideInHorizontally { it / 24 }) togetherWith fadeOut(tween(120)) }, label = "step") { st ->
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) { StepBody(st, s, access, grants, onUpdate, done) }
            }
            Row(Modifier.fillMaxWidth().padding(top = 16.dp), Arrangement.spacedBy(Gap.S), Alignment.CenterVertically) {
                val small = RoundedCornerShape(10.dp)
                if (at > 0) HudButton({ at-- }, Modifier.size(40.dp).clip(small).border(1.dp, t.line(.18f), small), label = "Back") { LineIcon(Icons.LEFT, size = 14.dp, color = t.dim) }
                if (step != TourStep.SUPPORT) HudButton(onDone, Modifier.height(40.dp).testTag("tourSkip")) { HudText("SKIP TOUR", Modifier.padding(horizontal = Gap.S), size = 8.sp, color = t.dim, spacing = 0.24.em) }
                Box(Modifier.weight(1f))
                HudButton({ if (step == TourStep.SUPPORT) onDone() else at++ }, Modifier.height(40.dp).clip(small).background(t.fg).testTag("tourNext")) {
                    HudText(if (step == TourStep.SUPPORT) "GO HOME" else "NEXT  →", Modifier.padding(horizontal = 18.dp), size = 9.sp, color = t.bg, spacing = 0.24.em)
                }
            }
        }
        // what a gesture opens slides in over everything, the card included, so INDEX rising from the bottom is never hidden
        if (step == TourStep.GESTURES) {
            AnimatedVisibility(peek == TourGesture.DOWN, Modifier.align(Alignment.TopCenter), slideInVertically { -it }, slideOutVertically { -it }) { Peek("SIGNALS", top = true) }
            AnimatedVisibility(peek == TourGesture.UP, Modifier.align(Alignment.BottomCenter), slideInVertically { it }, slideOutVertically { it }) { Peek("INDEX", top = false) }
            AnimatedVisibility(peek == TourGesture.HOLD, Modifier.align(Alignment.Center), fadeIn(), fadeOut()) {
                Canvas(Modifier.size(64.dp)) { drawCircle(accent, size.minDimension / 2 - 2.dp.toPx(), style = Stroke(3.dp.toPx())) }
            }
        }
    }
}

@Composable
private fun StepBody(step: TourStep, s: Settings, access: Access, g: Grants, onUpdate: Update, done: Set<TourGesture>) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    @Composable fun title(text: String) = HudText(text, size = 15.sp, display = true, spacing = 0.06.em, maxLines = 2)
    @Composable fun body(text: String) = HudText(text, size = 11.sp, color = t.soft, spacing = 0.02.em, maxLines = 4)
    val well = RoundedCornerShape(10.dp)
    when (step) {
        TourStep.CALL -> {
            title("WELCOME TO SENTINEL")
            body("YOUR HOME SCREEN, AS A HUD. SEVEN QUICK STEPS, AND YOU CAN SKIP ANY OF THEM.")
            Field("CALL SIGN", s.unitId, "tourCallSign") { v -> onUpdate { it.copy(unitId = v.uppercase().take(14).ifBlank { "USER-01" }) } }
        }
        TourStep.ACCENT -> {
            title("PICK AN ACCENT")
            body("IT LIGHTS ALERTS, THE STAR AND YOUR UNIT. EVERY PALETTE, OLED BLACK AND A SECOND ACCENT WAIT IN SETTINGS.")
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
                AccentPresets.forEach { (name, c) ->
                    val on = s.palette.isEmpty() && s.accent == c
                    HudButton({ onUpdate { it.copy(accent = c, accent2 = null, palette = "") } },
                        Modifier.weight(1f).height(52.dp).clip(well).background(if (on) t.line(.08f) else Color.Transparent).border(1.dp, if (on) t.fg else t.line(.12f), well)
                            .testTag("tourAccent_$name"), label = name) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(Modifier.size(16.dp).clip(RoundedCornerShape(4.dp)).background(Color(c or 0xFF000000)))
                            HudText(name, size = 7.sp, color = if (on) t.fg else t.soft, spacing = 0.14.em)
                        }
                    }
                }
            }
        }
        TourStep.GESTURES -> {
            title("TRY THE GESTURES")
            body("DO THEM ON THE HOME SCREEN ABOVE. THEY ARE ALL YOURS TO CHANGE LATER.")
            TourGesture.entries.forEach { gst ->
                val ok = gst in done
                Row(Modifier.fillMaxWidth().height(38.dp).clip(well).border(1.dp, t.line(.12f), well).padding(horizontal = 12.dp).testTag("tourGesture_${gst.name}" + if (ok) "_done" else ""),
                    Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                    Box(Modifier.size(16.dp).clip(RoundedCornerShape(4.dp)).background(if (ok) accent else Color.Transparent).border(1.dp, if (ok) accent else t.line(.25f), RoundedCornerShape(4.dp)), Alignment.Center) {
                        if (ok) LineIcon(Icons.CHECK, size = 11.dp, color = t.bg, stroke = 2.4f)
                    }
                    HudText(gst.move, Modifier.weight(1f), size = 9.sp, color = if (ok) t.fg else t.soft, spacing = 0.2.em)
                    HudText(gst.opens, size = 9.sp, color = t.dim, spacing = 0.2.em)
                }
            }
        }
        TourStep.READOUTS -> {
            title("READ THE READOUTS")
            body("EACH ONE IS A LIVE NUMBER. TAP ONE ON HOME FOR WHAT'S BEHIND IT, AND PICK WHICH ONES SHOW IN SETTINGS › READOUTS.")
        }
        TourStep.ACCESS -> {
            title("WHAT SENTINEL MAY SEE")
            body("ALLOW WHAT YOU WANT NOW. THE REST WAITS IN ACCESS (20), AND EVERYTHING ELSE WORKS WITHOUT IT.")
            Column {
                listOf(
                    Triple("HOME APP", "MAKES SENTINEL YOUR HOME SCREEN", g.isHome to g.home),
                    Triple("NOTIFICATIONS", "SIGNALS, THE NOTIF COUNT AND BADGES", access.notifications to g.notifications),
                    Triple("CALENDAR", "YOUR NEXT EVENT ON HOME", access.calendar to g.calendar),
                    Triple("LOCATION", "WEATHER WHERE YOU ARE · ROUGH AREA ONLY", access.location to g.location),
                ).forEachIndexed { i, (name, why, grant) ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            HudText(name, size = 9.sp, spacing = 0.2.em)
                            HudText(why, size = 9.sp, color = t.dim, spacing = 0.02.em)
                        }
                        val small = RoundedCornerShape(8.dp)
                        HudButton(grant.second, Modifier.height(32.dp).width(92.dp).clip(small).background(if (grant.first) t.fg else Color.Transparent)
                            .border(1.dp, if (grant.first) t.fg else t.line(.2f), small).testTag("tourAllow_$i"), label = "Allow $name") {
                            HudText(if (grant.first) "ALLOWED" else "ALLOW", size = 8.sp, color = if (grant.first) t.bg else t.fg, spacing = 0.2.em)
                        }
                    }
                    if (i < 3) Box(Modifier.fillMaxWidth().height(1.dp).background(t.line(.07f)))
                }
            }
        }
        TourStep.ONLINE -> {
            HudText("UNIT ${s.unitId}", size = 22.sp, display = true, color = accent, spacing = 0.04.em)
            HudText("ONLINE", size = 22.sp, display = true, spacing = 0.04.em)
            body("YOUR HOME IS READY. ONE LAST THING, AND IT'S UP TO YOU.")
        }
        TourStep.SUPPORT -> {
            val links = LocalUriHandler.current
            title("SUPPORT SENTINEL")
            body("FREE, ALWAYS, AND OPEN SOURCE. A STAR HELPS OTHERS FIND IT; A COFFEE KEEPS IT GOING. NONE OF IT IS NEEDED. REPLAY THIS TOUR FROM SETTINGS › IDENTITY.")
            HudButton({ links.openUri(SOURCE) }, Modifier.fillMaxWidth().height(44.dp).clip(well).background(t.fg).testTag("tourStar"), label = "Star Sentinel on GitHub") {
                Row(horizontalArrangement = Arrangement.spacedBy(Gap.S), verticalAlignment = Alignment.CenterVertically) {
                    LineIcon(Lucide.STAR, size = 16.dp, color = t.bg, stroke = 2f)
                    HudText("STAR IT ON GITHUB ›", size = 10.sp, color = t.bg, spacing = 0.2.em)
                }
            }
            // the same two buttons as the creator card, in their brands' colors
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
                Support(KOFI, "KO-FI", R.drawable.logo_kofi, Color(0xFFFF6433), Color.White, "Support Sentinel on Ko-fi", Modifier.weight(1f).clip(well))
                Support(COFFEE, "COFFEE", R.drawable.logo_bmc, Color(0xFFFFDD00), Color(0xFF0D0C22), "Buy Tachyon a coffee", Modifier.weight(1f).clip(well))
            }
        }
    }
}

/** A see-through fingertip that shows the next gesture still to do, over and over. */
@Composable
private fun Ghost(g: TourGesture) {
    val p by rememberInfiniteTransition("ghost").animateFloat(0f, 1f, infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Restart), "ghost")
    val fg = LocalTokens.current.fg
    Canvas(Modifier.fillMaxSize()) {
        val (from, to) = when (g) { TourGesture.DOWN -> .16f to .42f; TourGesture.UP -> .6f to .32f; TourGesture.HOLD -> .42f to .42f }
        val move = ((p - .25f) / .5f).coerceIn(0f, 1f)
        val y = size.height * (from + (to - from) * move)
        val alpha = when { p < .15f -> p / .15f; p > .75f -> (1f - p) / .25f; else -> 1f }
        val r = 15.dp.toPx() * if (g == TourGesture.HOLD) 1f + .25f * move else 1f
        drawCircle(fg.copy(alpha = .18f * alpha), r, Offset(size.width / 2, y))
        drawCircle(fg.copy(alpha = .67f * alpha), r, Offset(size.width / 2, y), style = Stroke(1.5.dp.toPx()))
    }
}

@Composable
private fun Peek(name: String, top: Boolean) {
    val t = LocalTokens.current
    val shape = if (top) RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp) else RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(t.panel).border(1.dp, t.line(.12f), shape)
        .then(if (top) Modifier.statusBarsPadding() else Modifier.navigationBarsPadding()).padding(horizontal = 20.dp, vertical = 18.dp)) {
        HudText(name, size = 14.sp, display = true, spacing = 0.08.em)
        HudText("THIS IS WHERE IT OPENS", Modifier.padding(top = 8.dp), size = 9.sp, color = t.dim, spacing = 0.26.em)
    }
}
