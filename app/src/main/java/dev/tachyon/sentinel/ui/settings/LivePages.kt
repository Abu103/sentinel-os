package dev.tachyon.sentinel.ui.settings

import dev.tachyon.sentinel.data.isAutoBackup
import dev.tachyon.sentinel.data.AutoBackup
import dev.tachyon.sentinel.data.MotionFeel
import dev.tachyon.sentinel.ui.picked
import dev.tachyon.sentinel.ui.onPicked

import dev.tachyon.sentinel.data.HomeSearch
import dev.tachyon.sentinel.data.Action
import dev.tachyon.sentinel.data.TapTo
import dev.tachyon.sentinel.data.FocusLook
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import dev.tachyon.sentinel.data.WeatherLook
import dev.tachyon.sentinel.data.StandbyLook
import dev.tachyon.sentinel.data.AppLook
import dev.tachyon.sentinel.ui.FavMark
import android.view.HapticFeedbackConstants
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.ExperimentalFoundationApi
import android.net.Uri
import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.BuildConfig
import dev.tachyon.sentinel.ui.home.LocalAppIcon
import dev.tachyon.sentinel.ui.home.AppIcon
import dev.tachyon.sentinel.data.visibleApps
import dev.tachyon.sentinel.data.toggleFocusAllow
import dev.tachyon.sentinel.data.AlphaMode
import dev.tachyon.sentinel.data.Sort
import kotlin.math.roundToInt
import dev.tachyon.sentinel.ui.home.WeatherPanel
import dev.tachyon.sentinel.ui.home.WeatherLine
import dev.tachyon.sentinel.system.WeatherSource
import dev.tachyon.sentinel.system.Atmos
import dev.tachyon.sentinel.system.Access
import dev.tachyon.sentinel.data.WxUnit
import dev.tachyon.sentinel.data.WxMode
import dev.tachyon.sentinel.data.WxSource
import dev.tachyon.sentinel.ui.theme.LocalTextFont
import dev.tachyon.sentinel.ui.theme.PaperTokens
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.BasicTextField
import dev.tachyon.sentinel.data.silentAt
import dev.tachyon.sentinel.data.label
import dev.tachyon.sentinel.data.PanelStyle
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.AutoBy
import dev.tachyon.sentinel.data.BarStyle
import dev.tachyon.sentinel.data.BlockLayout
import dev.tachyon.sentinel.data.Face
import dev.tachyon.sentinel.data.MAX_CITIES
import dev.tachyon.sentinel.data.MediaMode
import dev.tachyon.sentinel.data.Night
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.Theme
import dev.tachyon.sentinel.data.UpdateChannel
import dev.tachyon.sentinel.data.WordsStyle
import dev.tachyon.sentinel.data.applyThemeCode
import dev.tachyon.sentinel.data.backupStamp
import dev.tachyon.sentinel.data.daysAgo
import dev.tachyon.sentinel.data.faceScale
import dev.tachyon.sentinel.data.fitScale
import dev.tachyon.sentinel.data.themeCode
import dev.tachyon.sentinel.data.toggleCity
import dev.tachyon.sentinel.system.UpdateCheck
import dev.tachyon.sentinel.ui.launch.Boot
import dev.tachyon.sentinel.ui.launch.NewsTour
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.Hatch
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.LitIcon
import dev.tachyon.sentinel.ui.softPanel
import dev.tachyon.sentinel.data.HomeStyle
import dev.tachyon.sentinel.data.HeaderStyle
import dev.tachyon.sentinel.data.indexNow
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.Lucide
import dev.tachyon.sentinel.system.ShareSetup
import dev.tachyon.sentinel.ui.faces.FacePreview
import dev.tachyon.sentinel.ui.faces.clockState
import dev.tachyon.sentinel.ui.home.Header
import dev.tachyon.sentinel.ui.sheets.ChronoFormat
import dev.tachyon.sentinel.ui.sheets.CitySearch
import dev.tachyon.sentinel.ui.sheets.Update
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalMotion
import dev.tachyon.sentinel.ui.theme.LocalTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

// The settings pages that show what they change: a little phone, a live clock, the header itself, tiles instead of rows.

/** A tile that lifts with a ring when it's the one picked, its name (and a smaller line) under it. */
@Composable
fun LiftTile(name: String, on: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, height: Dp = 112.dp, sub: String? = null, tag: String? = null, art: @Composable BoxScope.() -> Unit) {
    val t = LocalTokens.current; val shape = RoundedCornerShape(16.dp)
    val lift by animateDpAsState(if (on) (-3).dp else 0.dp, label = "lift")
    HudButton(onClick, modifier.semantics { stateDescription = if (on) "Picked" else "" }.then(if (tag != null) Modifier.testTag(tag) else Modifier), label = name) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Gap.S)) {
            Box(Modifier.fillMaxWidth().height(height).offset(y = lift).clip(shape).background(t.line(if (on) .09f else .05f)).border(if (on) 2.dp else 1.dp, if (on) t.fg else t.line(.12f), shape), Alignment.Center, content = art)
            HudText(name, size = 9.sp, color = if (on) t.fg else t.dim, spacing = 0.2.em)
            sub?.let { HudText(it, size = 8.sp, color = t.dim, spacing = 0.14.em) }
        }
    }
}

/** An on/off tile: filled with ink when on, an icon (or none) and its name. */
@Composable
fun SwitchTile(name: String, on: Boolean, modifier: Modifier = Modifier, icon: String? = null, height: Dp = 54.dp, onClick: () -> Unit) {
    val t = LocalTokens.current; val shape = RoundedCornerShape(14.dp)
    val fill by animateColorAsState(if (on) picked() else t.line(.06f), label = "tile")
    val ink = if (on) onPicked() else t.fg
    HudButton(onClick, modifier.height(height).clip(shape).background(fill).semantics { stateDescription = if (on) "On" else "Off" }.testTag("tile_$name"), label = name) {
        Row(Modifier.fillMaxSize().padding(horizontal = 14.dp), Arrangement.spacedBy(Gap.M, if (icon == null) Alignment.CenterHorizontally else Alignment.Start), Alignment.CenterVertically) {
            icon?.let { LineIcon(it, size = 15.dp, color = ink) }
            HudText(name, size = 9.sp, color = ink, spacing = 0.16.em, maxLines = 2)
        }
    }
}

/** A part of a little screen that hides when tapped, leaving a dashed outline with its name. */
@Composable
fun Zone(name: String, on: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val t = LocalTokens.current
    HudButton(onToggle, modifier.fillMaxWidth().semantics { stateDescription = if (on) "Shown" else "Hidden" }.testTag("zone_$name"), label = name) {
        if (on) Box(Modifier.fillMaxWidth()) { content() }
        else Box(Modifier.fillMaxWidth().heightIn(min = 24.dp).dashedEdge(t.line(.4f), 8.dp), Alignment.Center) { HudText("$name · OFF", size = 8.sp, color = t.dim, spacing = 0.24.em) }
    }
}

/** Hold to confirm: the bar fills slowly while held and snaps back if let go early; a quick tap does nothing. */
@Composable
fun HoldButton(text: String, doneText: String, tag: String, onDone: () -> Unit) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val shape = RoundedCornerShape(14.dp)
    val fill = remember { Animatable(0f) }; val scope = rememberCoroutineScope(); val view = LocalView.current
    var done by remember { mutableStateOf(false) }
    LaunchedEffect(done) { if (done) { delay(2500); done = false; fill.snapTo(0f) } }
    val latest by rememberUpdatedState(onDone)
    val finish = { done = true; view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); latest() }
    Box(
        Modifier.fillMaxWidth().height(48.dp).clip(shape).background(accent.copy(alpha = .14f))
            .pointerInput(Unit) {
                detectTapGestures(onPress = {
                    val job = scope.launch { fill.animateTo(1f, tween(1200, easing = LinearEasing)); finish() }
                    tryAwaitRelease()
                    if (!done) { job.cancel(); scope.launch { fill.animateTo(0f, tween(200, easing = FastOutSlowInEasing)) } }
                })
            }
            .semantics { role = Role.Button; onLongClick(text) { finish(); true } }.testTag(tag),
        Alignment.Center,
    ) {
        Box(Modifier.matchParentSize().drawBehind { drawRect(accent, size = Size(size.width * fill.value, size.height)) })
        HudText(if (done) doneText else text, size = 10.sp, color = if (fill.value > .5f) t.bg else accent, spacing = 0.22.em)
    }
}

/** A dashed rounded outline, for parts that are off or slots that are free. */
fun Modifier.dashedEdge(color: Color, radius: Dp) = drawBehind {
    drawRoundRect(color, cornerRadius = CornerRadius(radius.toPx()), style = Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))))
}

/** A switch row with something drawn beside the switch (a demo, a little orbit). */
@Composable
private fun DemoRow(label: String, hint: String, on: Boolean, onChange: (Boolean) -> Unit, demo: @Composable () -> Unit) {
    val t = LocalTokens.current
    HudButton({ onChange(!on) }, Modifier.fillMaxWidth().semantics { stateDescription = if (on) "On" else "Off" }.testTag("toggle_$label"), label = label) {
        SettingRow {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                demo()
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    HudText(label, size = 10.sp, spacing = 0.24.em, maxLines = 2)
                    HudText(hint, size = 9.sp, color = t.dim, spacing = 0.08.em, maxLines = 3)
                }
                HudSwitch(on)
            }
        }
    }
}

/** One loop for the little demos; it stands still when [on] is false or motion is off. */
@Composable
private fun loop(on: Boolean, ms: Int): Float {
    val turn by rememberInfiniteTransition(label = "demo").animateFloat(0f, 1f, infiniteRepeatable(tween(ms, easing = LinearEasing)), label = "t")
    return if (on && LocalMotion.current) turn else 0f
}

// ---------- 01 DISPLAY

@Composable
fun ColumnScope.DisplayPage(s: Settings, onUpdate: Update) {
    val t = LocalTokens.current
    Group("LOOK") {
        SettingRow("HOW HOME, THE INDEX AND SIGNALS ARE DRAWN · SETTINGS STAY THE SAME") {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
                for ((look, name) in listOf(AppLook.SOFT to "1.3 SOFT", AppLook.CLASSIC to "CLASSIC", AppLook.PAPER to "PAPER"))
                    LiftTile(name, s.look == look, { onUpdate { it.copy(look = look) } }, Modifier.weight(1f), tag = "look_${look.name}") { LookArt(look) }
            }
        }
        ToggleRow("FILM GRAIN", s.grain, hint = if (s.grain) "A FINE GRAIN OVER EVERYTHING, LIKE OLD FILM" else "OFF · CLEAN EDGES AND SOLID COLORS") { v -> onUpdate { it.copy(grain = v) } }
    }
    Group("COLORS") {
        SettingRow {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
                for ((theme, name) in listOf(Theme.DARK to "DARK", Theme.LIGHT to "LIGHT", Theme.AUTO to "AUTO"))
                    LiftTile(name, s.theme == theme, { onUpdate { it.copy(theme = theme) } }, Modifier.weight(1f), tag = "theme_$name") { ThemeArt(theme, s.oled) }
            }
        }
        if (s.theme == Theme.AUTO) OptionGroup("AUTO FOLLOWS", choices(s.autoBy, AutoBy.SYSTEM to "ANDROID", AutoBy.SCHEDULE to "LIGHT 07–19") { v -> onUpdate { it.copy(autoBy = v) } }, 2,
            hint = if (s.autoBy == AutoBy.SYSTEM) "FOLLOWS ANDROID'S DARK MODE" else "LIGHT FROM 07:00 TO 19:00, DARK THE REST")
        ToggleRow("OLED BLACK", s.oled, hint = "PURE BLACK BEHIND EVERYTHING ON THE DARK SIDE, WHATEVER THE PALETTE") { v -> onUpdate { it.copy(oled = v) } }
    }
    Group("NIGHT MODE") {
        SettingRow("EASY ON THE EYES IN THE DARK") {
            Row(horizontalArrangement = Arrangement.spacedBy(Gap.M), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF1A0503)), Alignment.Center) { LineIcon(Lucide.MOON, size = 16.dp, color = Color(0xFFFF453A)) }
                RowLabel("DIM RED ON BLACK")
            }
            OptionGrid(choices(s.night, Night.OFF to "OFF", Night.SCHEDULE to "SCHEDULE", Night.ON to "ALWAYS") { v -> onUpdate { it.copy(night = v) } }, 3)
            if (s.night == Night.SCHEDULE) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
                HourChip("FROM", s.nightFrom, Modifier.weight(1f)) { onUpdate { it.copy(nightFrom = if (it.nightFrom >= 23) 20 else it.nightFrom + 1) } }
                HourChip("UNTIL", s.nightTo, Modifier.weight(1f)) { onUpdate { it.copy(nightTo = if (it.nightTo >= 8) 5 else it.nightTo + 1) } }
            }
        }
    }
    Group("MOVEMENT") {
        DemoRow("MOTION", if (s.motion) "SPINS, SWEEPS AND SLIDES" else "EVERYTHING STAYS STILL", s.motion, { v -> onUpdate { it.copy(motion = v) } }) {
            val a = loop(s.motion, 3000) * 360f
            Canvas(Modifier.size(30.dp)) {
                drawCircle(t.line(.4f), style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx()))))
                rotate(a) { drawCircle(t.fg, 3.dp.toPx(), Offset(center.x, 0f)) }
            }
        }
        if (s.motion) OptionGroup("FEEL", choices(s.motionFeel, MotionFeel.SNAPPY to "SNAPPY", MotionFeel.SMOOTH to "SMOOTH", MotionFeel.CALM to "CALM") { v -> onUpdate { it.copy(motionFeel = v) } },
            3, hint = "HOW EVERY SHEET AND PAGE MOVES · SNAPPY IS QUICK AND TIGHT, CALM IS SLOW")
    }
    Group("READING") {
        OptionGroup("TEXT SIZE", choices(s.textSize, 100 to "100%", 115 to "115%", 130 to "130%") { v -> onUpdate { it.copy(textSize = v) } }, 3, hint = "EVERY LABEL, NOT JUST THE CLOCK")
        ToggleRow("HIGH CONTRAST", s.highContrast, hint = "SOLID LINES INSTEAD OF DIM GREYS AND SOFT FILLS") { v -> onUpdate { it.copy(highContrast = v) } }
    }
    LaterDisplay(s, onUpdate)
}

/** A tap moves the hour on by one, round its range. */
@Composable
private fun HourChip(label: String, hour: Int, modifier: Modifier, onClick: () -> Unit) {
    val t = LocalTokens.current
    HudButton(onClick, modifier.height(40.dp).clip(RoundedCornerShape(12.dp)).background(t.line(.08f)), label = "$label $hour:00") {
        Row(Modifier.fillMaxSize().padding(horizontal = 12.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            HudText(label, size = 9.sp, color = t.dim, spacing = 0.2.em); HudText("%02d:00".format(hour), size = 11.sp, spacing = 0.12.em)
        }
    }
}

/** A tiny home in each look: soft tiles with accent dots, lines and corner brackets, or warm paper. */
@Composable
private fun LookArt(look: AppLook) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val c = if (look == AppLook.PAPER) PaperTokens else t
    val soft = look != AppLook.CLASSIC
    Canvas(Modifier.fillMaxSize().padding(14.dp)) {
        if (look == AppLook.PAPER) drawRect(PaperTokens.bg)
        val w = size.width; val u = w / 12; val gap = u * .6f; val tile = (w - 2 * gap) / 3
        drawRoundRect(c.fg, Offset(w * .2f, 0f), Size(w * .6f, u * 2.2f), CornerRadius(u * .5f))
        for (i in 0..2) {
            val x = i * (tile + gap); val y = u * 4f; val h = u * 4.4f
            if (soft) {
                drawRoundRect(c.line(.09f), Offset(x, y), Size(tile, h), CornerRadius(u * 1.2f))
                drawRoundRect(accent.copy(alpha = .8f), Offset(x + u * .7f, y + u * .7f), Size(u * 1.3f, u * 1.3f), CornerRadius(u * .4f))
                drawRoundRect(c.fg, Offset(x + u * .7f, y + h - u * 1.5f), Size(tile * .55f, u * .7f), CornerRadius(u * .3f))
            } else {
                drawLine(c.line(.4f), Offset(x, y), Offset(x + tile, y), 1.dp.toPx())
                drawRoundRect(c.fg, Offset(x, y + u * 1.6f), Size(tile * .6f, u * .9f), CornerRadius(2f))
                drawRoundRect(c.line(.5f), Offset(x, y + u * .6f), Size(tile * .4f, u * .5f), CornerRadius(1f))
            }
        }
        val y = size.height - u * 2.4f
        if (soft) drawRoundRect(c.line(.09f), Offset(0f, y), Size(w, u * 2.4f), CornerRadius(u * 1.2f))
        else { val a = u * 1.2f; val s1 = 1.dp.toPx()
            for ((x0, dx) in listOf(0f to 1f, w to -1f)) for ((y0, dy) in listOf(y to 1f, size.height to -1f)) {
                drawLine(c.fg, Offset(x0, y0), Offset(x0 + dx * a, y0), s1); drawLine(c.fg, Offset(x0, y0), Offset(x0, y0 + dy * a), s1)
            } }
    }
}

/** A tiny FOCUS LOOK: five tiles three to a row, or three long rows. */
@Composable
private fun FocusLookArt(look: FocusLook) {
    val t = LocalTokens.current
    if (look == FocusLook.TILES) Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (n in listOf(3, 2)) Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { repeat(n) { Box(Modifier.size(12.dp).clip(RoundedCornerShape(4.dp)).background(t.line(.3f))) } }
    }
    else Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { repeat(3) { Box(Modifier.size(52.dp, 7.dp).clip(RoundedCornerShape(3.dp)).background(t.line(.3f))) } }
}

/** A tiny weather page in each look: the temperature on a card with the sky at its corner, or a big centred sky. */
@Composable
private fun WeatherLookArt(look: WeatherLook) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    Canvas(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp)) {
        val w = size.width; val h = size.height; val r = CornerRadius(h * .08f)
        if (look == WeatherLook.CARDS) {
            drawRoundRect(t.line(.12f), size = Size(w, h * .58f), cornerRadius = CornerRadius(h * .14f))
            drawRoundRect(t.fg, Offset(w * .08f, h * .2f), Size(w * .34f, h * .24f), r)
            drawCircle(accent, h * .1f, Offset(w * .84f, h * .17f))
            for (i in 0..1) drawRoundRect(t.line(.12f), Offset(i * w * .52f, h * .68f), Size(w * .48f, h * .32f), CornerRadius(h * .1f))
        } else {
            drawCircle(accent, h * .13f, Offset(w / 2, h * .16f))
            drawRoundRect(t.fg, Offset(w * .3f, h * .38f), Size(w * .4f, h * .26f), r)
            drawRoundRect(t.line(.12f), Offset(0f, h * .74f), Size(w, h * .26f), CornerRadius(h * .1f))
        }
    }
}

/** The weather page's other places: chips with ×, and a field that checks a name before adding it. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun WeatherPlaces(s: Settings, onUpdate: Update) {
    val t = LocalTokens.current; val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var note by remember { mutableStateOf<String?>(null) }
    fun add() {
        val name = query.trim().takeIf { it.isNotEmpty() } ?: return
        if (s.wxPlaces.size >= 4) { note = "FULL // 4 MAX · TAKE ONE OFF FIRST"; return }
        note = "LOOKING UP ${name.uppercase()}…"
        scope.launch {
            val found = WeatherSource.city(name)
            note = if (found == null) "NOT FOUND // CHECK THE NAME OR THE CONNECTION" else null
            if (found != null) { onUpdate { it.copy(wxPlaces = (it.wxPlaces + found.name).distinct().take(4)) }; query = "" }
        }
    }
    if (s.wxPlaces.isNotEmpty()) androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        s.wxPlaces.forEach { p ->
            HudButton({ onUpdate { it.copy(wxPlaces = it.wxPlaces - p) } }, Modifier.height(32.dp).clip(RoundedCornerShape(11.dp)).background(t.line(.08f)).testTag("wxPlace_$p"), label = "Take off $p") {
                Row(Modifier.padding(horizontal = 12.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { HudText(p, size = 8.sp, spacing = 0.16.em); LineIcon(Icons.CLOSE, size = 10.dp, stroke = 2f) }
            }
        }
    }
    Row(Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(14.dp)).background(t.line(.06f)), verticalAlignment = Alignment.CenterVertically) {
        BasicTextField(query, { query = it }, Modifier.weight(1f).padding(horizontal = Gap.M).testTag("wxPlaceField"), singleLine = true,
            textStyle = TextStyle(color = t.fg, fontSize = 13.sp, letterSpacing = 0.1.em, fontFamily = LocalTextFont.current), cursorBrush = SolidColor(t.fg),
            keyboardOptions = KeyboardOptions(KeyboardCapitalization.Characters, imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { add() }),
            decorationBox = { field -> Box(contentAlignment = Alignment.CenterStart) { if (query.isEmpty()) HudText("CITY NAME", size = 13.sp, color = t.mute, spacing = 0.1.em); field() } })
        HudButton(::add, Modifier.height(44.dp).background(t.fg)) { HudText("ADD", Modifier.padding(horizontal = Gap.L), color = t.bg, spacing = 0.25.em) }
    }
    note?.let { Caption(it) }
}

/** A tiny sideways screen in each STANDBY look. */
@Composable
private fun StandbyArt(look: StandbyLook) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    Canvas(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp)) {
        val w = size.width; val h = size.height; val r = CornerRadius(h * .08f)
        drawRoundRect(Color.Black, size = size, cornerRadius = CornerRadius(h * .18f))
        when (look) {
            StandbyLook.CLOCK -> { drawRoundRect(t.fg, Offset(w * .22f, h * .3f), Size(w * .56f, h * .28f), r); drawRoundRect(accent, Offset(w * .32f, h * .7f), Size(w * .26f, h * .06f), r) }
            StandbyLook.TILES -> { drawRoundRect(t.fg, Offset(w * .1f, h * .36f), Size(w * .4f, h * .24f), r); for (i in 0..2) drawRoundRect(t.line(.3f), Offset(w * .58f, h * (.14f + i * .26f)), Size(w * .32f, h * .2f), r) }
            StandbyLook.DIAL -> { val c = Offset(w * .28f, h / 2); drawCircle(t.line(.4f), h * .36f, c, style = Stroke(1.5f)); drawLine(t.fg, c, Offset(c.x, c.y - h * .26f), 2.5f); drawLine(t.fg, c, Offset(c.x + h * .18f, c.y + h * .08f), 3f)
                for (i in 0..1) for (j in 0..1) drawRoundRect(t.line(.3f), Offset(w * (.56f + i * .2f), h * (.16f + j * .36f)), Size(w * .16f, h * .3f), r) }
        }
    }
}

/** A tiny phone in a theme: dark, light, or split corner to corner for auto. */
@Composable
private fun ThemeArt(theme: Theme, oled: Boolean) = Canvas(Modifier.fillMaxSize()) {
    val dark = if (oled) Color.Black else Color(0xFF151517); val light = Color(0xFFF2F0E8); val ink = Color(0xFF141414); val paper = Color(0xFFFBFAF2)
    val u = size.width / 10
    when (theme) {
        Theme.DARK -> drawRect(dark)
        Theme.LIGHT -> drawRect(light)
        Theme.AUTO -> { drawRect(light); drawPath(Path().apply { moveTo(size.width, 0f); lineTo(size.width, size.height); lineTo(0f, size.height); close() }, dark) }
    }
    if (theme == Theme.AUTO) {
        drawRoundRect(ink, Offset(u, u * 1.4f), Size(u * 3f, u * .6f), CornerRadius(2f))
        drawRoundRect(paper, Offset(size.width - u * 4.4f, size.height - u * 3f), Size(u * 3.4f, u * .6f), CornerRadius(2f))
    } else {
        val c = if (theme == Theme.LIGHT) ink else paper
        drawRoundRect(c, Offset(u, u * 1.4f), Size(u * 3.2f, u * .6f), CornerRadius(2f))
        drawRoundRect(c, Offset(u, u * 2.6f), Size(u * 5f, u * 1.4f), CornerRadius(3f))
        drawRoundRect(c.copy(alpha = .18f), Offset(u, size.height - u * 2.4f), Size(size.width - 2 * u, u * 1.4f), CornerRadius(u * .7f))
    }
}

// ---------- 03 CHRONO

@Composable
fun ColumnScope.ChronoPage(s: Settings, onUpdate: Update) {
    val t = LocalTokens.current
    val clock by produceState(clockState(LocalDateTime.now(), s), s) {
        while (true) { value = clockState(LocalDateTime.now(), s); delay(1000 - System.currentTimeMillis() % 1000) }
    }
    // your clock as it is now, at its size
    BoxWithConstraints(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(t.line(.055f)).heightIn(min = 180.dp).padding(18.dp).testTag("liveClock"), Alignment.Center) {
        FacePreview(clock, s, fitScale(s.faceScale, maxWidth.value.toInt()))
    }
    Group("FACE") {
        SettingRow("OR HOLD THE CLOCK ON HOME TO SWITCH") {
            LazyRow(Modifier.fillMaxWidth().testTag("faceStrip"), rememberLazyListState(Face.entries.indexOf(s.face).coerceAtLeast(0)), PaddingValues(0.dp), horizontalArrangement = Arrangement.spacedBy(Gap.S)) {
                items(Face.entries) { f ->
                    LiftTile(f.name, f == s.face, { onUpdate { it.copy(face = f) } }, Modifier.width(96.dp), height = 92.dp, tag = "face_${f.name}") {
                        FacePreview(clock, s.copy(face = f), .26f)
                    }
                }
            }
        }
        HudSlider("SIZE · ${s.face.name}", s.faceSizes[s.face] ?: 100, 70..130, 5, "%") { v -> onUpdate { it.copy(faceSizes = it.faceSizes + (it.face to v)) } }
        if (s.face == Face.BLOCK) OptionGroup("BLOCK LAYOUT", choices(s.block, BlockLayout.STACK to "STACKED", BlockLayout.ROW to "IN A ROW") { v -> onUpdate { it.copy(block = v) } }, 2)
        if (s.face == Face.WORDS) OptionGroup("WORDS", choices(s.words, WordsStyle.PHRASE to "PHRASE", WordsStyle.POSTER to "POSTER", WordsStyle.EXACT to "EXACT") { v -> onUpdate { it.copy(words = v) } }, 3)
    }
    Group("FORMAT") { ChronoFormat(s, onUpdate) }
    if (s.face == Face.ROLL) Group("WORLD TIMES") {
        ToggleRow("UNDER THE CLOCK", s.showWorld) { v -> onUpdate { it.copy(showWorld = v) } }
        if (s.showWorld) SettingRow { CityChips(s, onUpdate) }
    }
    LaterChrono(s, onUpdate)
}

/** The places as chips (× takes one off), and ADD CITY opening the search. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CityChips(s: Settings, onUpdate: Update) {
    val t = LocalTokens.current
    var adding by remember { mutableStateOf(false) }
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        s.worldTimes.forEach { c ->
            HudButton({ onUpdate { it.toggleCity(c) } }, Modifier.height(36.dp).clip(RoundedCornerShape(12.dp)).background(t.line(.08f)), label = "Remove ${c.name}") {
                Row(Modifier.padding(horizontal = 12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { HudText(c.name, size = 10.sp, spacing = 0.14.em); LineIcon(Icons.CLOSE, size = 12.dp) }
            }
        }
        if (s.worldTimes.size < MAX_CITIES) HudButton({ adding = !adding }, Modifier.height(36.dp).clip(RoundedCornerShape(12.dp)).border(1.dp, if (adding) LocalAccent.current else t.line(.25f), RoundedCornerShape(12.dp)).testTag("worldTimes"), label = "Add a city") {
            Row(Modifier.padding(horizontal = 12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { LineIcon(Lucide.PLUS, size = 12.dp); HudText("ADD CITY", size = 10.sp, spacing = 0.14.em) }
        }
    }
    if (adding) CitySearch(s, onUpdate)
}

// ---------- 08 HOME

@Composable
fun ColumnScope.HomePage(s: Settings, onUpdate: Update) {
    val t = LocalTokens.current
    val headerOn = s.headerStyle != HeaderStyle.OFF
    if (s.homeStyle != HomeStyle.SENTINEL) Note("THE PARTS BELOW SHAPE THE SENTINEL HOME · ${s.homeStyle.name} KEEPS THE HEADER, THE DOCK AND THE GESTURES")
    // a small home screen: tap a part to hide or show it
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).border(1.dp, t.line(.14f), RoundedCornerShape(22.dp)).padding(14.dp, 12.dp).testTag("miniHome"), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Zone("HEADER", headerOn, { onUpdate { it.copy(headerStyle = if (it.headerStyle == HeaderStyle.OFF) HeaderStyle.FULL else HeaderStyle.OFF) } }) {
            if (s.headerStyle == HeaderStyle.MINIMAL) HudText("UNIT // ${s.unitId}", Modifier.padding(2.dp, 4.dp), size = 8.sp, spacing = 0.2.em)
            else Row(Modifier.fillMaxWidth().padding(2.dp, 4.dp), Arrangement.SpaceBetween) { HudText("UNIT // ${s.unitId}", size = 8.sp, spacing = 0.2.em); HudText("PWR 84%", size = 8.sp, color = t.dim, spacing = 0.2.em) }
        }
        HudText("16:46", Modifier.align(Alignment.CenterHorizontally).padding(vertical = 8.dp), size = 40.sp, display = true, spacing = 0.02.em)
        if (s.media == MediaMode.TAB) Box(Modifier.align(Alignment.CenterHorizontally).clip(RoundedCornerShape(8.dp)).background(t.line(.1f)).padding(8.dp, 3.dp)) { HudText("♪ NIGHTCALL", size = 7.sp, spacing = 0.14.em) }
        Zone("READOUTS", s.showSlots, { onUpdate { it.copy(showSlots = !it.showSlots) } }) {
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), Arrangement.spacedBy(5.dp)) {
                for (v in listOf("24°", "WIFI", "12K")) Box(Modifier.weight(1f).height(30.dp).clip(RoundedCornerShape(8.dp)).background(t.line(.08f)), Alignment.Center) { HudText(v, size = 8.sp, spacing = 0.12.em) }
            }
        }
        Zone("NEXT EVENT", s.nextLine, { onUpdate { it.copy(nextLine = !it.nextLine) } }) {
            Row(Modifier.padding(2.dp, 5.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { LineIcon(Lucide.CALENDAR, size = 10.dp); HudText("18:00 · DENTIST", size = 8.sp, spacing = 0.16.em) }
        }
        Spacer(Modifier.height(Gap.L))
        if (s.media == MediaMode.BAR) Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(t.line(.09f)).padding(8.dp, if (s.barStyle == BarStyle.SLIM) 5.dp else 7.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            if (s.barStyle != BarStyle.SLIM) Box(Modifier.size(if (s.barStyle == BarStyle.COVER) 30.dp else 20.dp).clip(RoundedCornerShape(6.dp)).background(LocalAccent.current))
            HudText("NIGHTCALL · KAVINSKY", Modifier.weight(1f), size = 7.sp, spacing = 0.14.em)
        }
        Zone("DOCK", s.showDock, { onUpdate { it.copy(showDock = !it.showDock) } }) {
            Row(Modifier.fillMaxWidth().padding(4.dp, 6.dp), Arrangement.SpaceBetween) { repeat(5) { Box(Modifier.size(26.dp).clip(RoundedCornerShape(8.dp)).background(t.line(.16f))) } }
        }
        Zone("GESTURE HINT", s.showHint, { onUpdate { it.copy(showHint = !it.showHint) } }) {
            HudText("SWIPE UP · INDEX", Modifier.fillMaxWidth().padding(vertical = 4.dp), size = 7.sp, color = t.dim, spacing = 0.24.em)
        }
    }
    Caption("TAP A PART TO HIDE OR SHOW IT", Modifier.align(Alignment.CenterHorizontally))
    Group("ON SCREEN") {
        SettingRow(if (!s.showDock) "DOCK OFF: THE UNITS HANDLE AND A SWIPE UP STILL OPEN THE INDEX" else "NEXT EVENT COMES FROM YOUR CALENDAR · BRIEFING OPENS ONCE IN THE MORNING") {
            val tiles = listOf(
                Triple("READOUTS", Lucide.GAUGE, s.showSlots) to { st: Settings -> st.copy(showSlots = !st.showSlots) },
                Triple("DOCK", Lucide.DOCK, s.showDock) to { st: Settings -> st.copy(showDock = !st.showDock) },
                Triple("GESTURE HINT", Lucide.HAND, s.showHint) to { st: Settings -> st.copy(showHint = !st.showHint) },
                Triple("NEXT EVENT", Lucide.CALENDAR, s.nextLine) to { st: Settings -> st.copy(nextLine = !st.nextLine) },
                Triple("BRIEFING", Lucide.SUN, s.briefing) to { st: Settings -> st.copy(briefing = !st.briefing) },
                Triple("DAY LINE", Lucide.LIST, s.dayLine) to { st: Settings -> st.copy(dayLine = !st.dayLine) },
            )
            tiles.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
                    pair.forEach { (info, flip) -> SwitchTile(info.first, info.third, Modifier.weight(1f), info.second) { onUpdate(flip) } }
                }
            }
        }
        OptionGroup("HEADER", choices(s.headerStyle, HeaderStyle.FULL to "FULL", HeaderStyle.MINIMAL to "MINIMAL", HeaderStyle.OFF to "OFF") { v -> onUpdate { it.copy(headerStyle = v) } }, 3,
            hint = when (s.headerStyle) {
                HeaderStyle.FULL -> "UNIT, SUBTITLE, SECONDS AND STATUS"
                HeaderStyle.MINIMAL -> "JUST THE UNIT AND STATUS LINE, SMALL"
                HeaderStyle.OFF -> "OFF · THE CLOCK MOVES UP INTO ITS ROOM"
            })
        ToggleRow("QUICK NOTE", s.showNote, hint = when {
            s.showNote -> "A LINE UNDER THE CLOCK · TAP IT TO ADD OR EDIT"
            else -> "OFF · THE NOTE STAYS HIDDEN ON HOME"
        }) { v -> onUpdate { it.copy(showNote = v) } }
    }
    Group("SEARCH BUTTON · BY THE UNITS HANDLE") {
        OptionGroup("SEARCH BUTTON", choices(s.homeSearch, HomeSearch.OFF to "OFF", HomeSearch.BESIDE to "BESIDE", HomeSearch.JOINED to "JOINED") { v -> onUpdate { it.copy(homeSearch = v) } }, 3,
            hint = when (s.homeSearch) { HomeSearch.OFF -> "A SWIPE DOWN STILL OPENS SEARCH, IF THAT'S WHAT IT DOES IN GESTURES"; HomeSearch.BESIDE -> "A ROUND BUTTON NEXT TO THE UNITS HANDLE"; HomeSearch.JOINED -> "ONE PILL: UNITS ON THE LEFT, SEARCH ON THE RIGHT" })
    }
    Group("LAYOUT") {
        ToggleRow("LAYOUT LOCK", s.layoutLock, hint = if (s.layoutLock) "HOME STAYS PUT · NO DOCK SWAPS OR DOCK CHANGES, NO FACE CHANGES FROM HOME"
            else "OFF · HOLD A DOCK APP AND DRAG IT ONTO ANOTHER TO SWAP THEM") { v -> onUpdate { it.copy(layoutLock = v) } }
    }
    Group("TAP TARGETS") {
        OptionGroup("CLOCK", choices(s.clockTap, TapTo.SENTINEL to "MONTH", TapTo.APP to "CLOCK APP", TapTo.NONE to "NOTHING") { v -> onUpdate { it.copy(clockTap = v) } }, 3,
            hint = "A SIDE SWIPE CAN OPEN THE MONTH TOO · IN GESTURES")
        OptionGroup("DATE", choices(s.dateTap, TapTo.SENTINEL to "MONTH", TapTo.APP to "CALENDAR APP", TapTo.NONE to "NOTHING") { v -> onUpdate { it.copy(dateTap = v) } }, 3,
            hint = "THE LINE UNDER THE TIME · ROUND FACES ARE ALL CLOCK")
        OptionGroup("WEATHER", choices(s.wxTap, TapTo.SENTINEL to "WEATHER PAGE", TapTo.PREVIEW to "PREVIEW", TapTo.APP to "WEATHER APP", TapTo.NONE to "NOTHING") { v -> onUpdate { it.copy(wxTap = v) } }, 2,
            hint = "THE WX READOUT · THE WEATHER LINE AND PANEL ALWAYS OPEN THE APP".takeIf { s.wxTap != TapTo.APP })
    }
    Group("MEDIA PLAYER · WHILE MUSIC PLAYS") {
        SettingRow {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
                for ((mode, name) in listOf(MediaMode.OFF to "OFF", MediaMode.BAR to "DOCK BAR", MediaMode.TAB to "CLOCK TAB"))
                    LiftTile(name, s.media == mode, { onUpdate { it.copy(media = mode) } }, Modifier.weight(1f), height = 52.dp) {
                        when (mode) {
                            MediaMode.OFF -> HudText("—", color = t.dim)
                            MediaMode.BAR -> Box(Modifier.align(Alignment.BottomCenter).padding(8.dp).fillMaxWidth().height(9.dp).clip(RoundedCornerShape(3.dp)).background(t.fg))
                            MediaMode.TAB -> Box(Modifier.size(26.dp, 9.dp).clip(RoundedCornerShape(5.dp)).background(t.fg))
                        }
                    }
            }
        }
        if (s.media == MediaMode.BAR) SettingRow {
            RowLabel("BAR STYLE")
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
                for ((style, name) in listOf(BarStyle.CLASSIC to "CLASSIC", BarStyle.COVER to "COVER", BarStyle.SLIM to "SLIM"))
                    LiftTile(name, s.barStyle == style, { onUpdate { it.copy(barStyle = style) } }, Modifier.weight(1f), height = 44.dp) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp).height(if (style == BarStyle.SLIM) 12.dp else if (style == BarStyle.COVER) 26.dp else 20.dp).clip(RoundedCornerShape(6.dp)).background(t.line(.14f)).padding(horizontal = 4.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
                            if (style != BarStyle.SLIM) Box(Modifier.size(if (style == BarStyle.COVER) 18.dp else 12.dp).clip(RoundedCornerShape(3.dp)).background(if (style == BarStyle.COVER) LocalAccent.current else t.fg))
                            Box(Modifier.weight(1f).height(3.dp).clip(CircleShape).background(t.line(.4f)))
                        }
                    }
            }
        }
        if (s.media != MediaMode.OFF) ToggleRow("TAP TO EXPAND", s.mediaExpand, hint = "OPENS THE FULL PLAYER") { v -> onUpdate { it.copy(mediaExpand = v) } }
        if (s.media == MediaMode.TAB) ToggleRow("SWITCH TO MEDIA ON PLAY", s.mediaAuto) { v -> onUpdate { it.copy(mediaAuto = v) } }
    }
    Group("STANDBY · WHILE CHARGING SIDEWAYS") {
        SwitchTile("STANDBY", s.standby, Modifier.fillMaxWidth().testTag("standbyOn"), Lucide.BATTERY_CHARGING) { onUpdate { it.copy(standby = !it.standby) } }
        if (s.standby) {
            SettingRow("STARTS WHEN THE PHONE CHARGES LYING ON ITS SIDE · A TAP WAKES IT") {
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
                    for ((look, name) in listOf(StandbyLook.CLOCK to "CLOCK", StandbyLook.TILES to "+ TILES", StandbyLook.DIAL to "DIAL"))
                        LiftTile(name, s.standbyLook == look, { onUpdate { it.copy(standbyLook = look) } }, Modifier.weight(1f), height = 58.dp, tag = "standby_${look.name}") { StandbyArt(look) }
                }
            }
            SwitchTile("RED AT NIGHT", s.standbyRed, Modifier.fillMaxWidth(), Lucide.MOON) { onUpdate { it.copy(standbyRed = !it.standbyRed) } }
        }
    }
}

// ---------- 16 SYSTEM

@Composable
fun ColumnScope.SystemPage(s: Settings, onUpdate: Update) {
    val t = LocalTokens.current; val view = LocalView.current; val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    Group("FEEL") {
        SettingRow("TAP ONE TO FEEL OR HEAR IT") {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
                FeelTile("HAPTICS", Lucide.PHONE, s.haptics, Modifier.weight(1f)) { onUpdate { it.copy(haptics = !it.haptics) }; if (!s.haptics) view.performHapticFeedback(HapticFeedbackConstants.CONFIRM) }
                FeelTile("UI SOUNDS", Lucide.VISUALIZER, s.sound, Modifier.weight(1f)) { onUpdate { it.copy(sound = !it.sound) } }
            }
        }
    }
    Group("MOMENTS") {
        DemoRow("BOOT SEQUENCE", "THE MARK DRAWS ITSELF WHEN SENTINEL STARTS", s.boot, { v -> onUpdate { it.copy(boot = v) } }) {
            val p = loop(s.boot, 2400)
            MiniPhone { Canvas(Modifier.fillMaxSize()) {
                val path = Path().apply { moveTo(size.width * .27f, size.height * .56f); lineTo(size.width * .5f, size.height * .4f); lineTo(size.width * .73f, size.height * .56f) }
                val len = size.width * .6f; val drawn = if (s.boot && p > 0f) (p / .6f).coerceAtMost(1f) else 1f
                drawPath(path, t.fg, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(len * drawn, len))))
            } }
        }
        DemoRow("POWER LINK", "A LINE ROUND THE EDGE WHEN YOU PLUG IN", s.plugAnim, { v -> onUpdate { it.copy(plugAnim = v) } }) {
            val p = loop(s.plugAnim, 2400)
            MiniPhone { Canvas(Modifier.fillMaxSize()) {
                if (s.plugAnim) drawRoundRect(Color(0xFF58D68D), Offset(2.dp.toPx(), 2.dp.toPx()), Size(size.width - 4.dp.toPx(), size.height - 4.dp.toPx()), CornerRadius(8.dp.toPx()),
                    style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(40.dp.toPx(), 160.dp.toPx()), -p * 200.dp.toPx())))
            } }
        }
        DemoRow("ROTATE", "CLOCK AND DOCK SIDE BY SIDE WHEN TURNED", s.rotate, { v -> onUpdate { it.copy(rotate = v) } }) {
            val turn by rememberInfiniteTransition(label = "rotate").animateFloat(0f, 0f, infiniteRepeatable(keyframes { durationMillis = 3200; 0f at 900; -90f at 1600; -90f at 2600; 0f at 3200 }, RepeatMode.Restart), label = "r")
            val moving = s.rotate && LocalMotion.current
            Box(Modifier.size(52.dp, 72.dp), Alignment.Center) {
                MiniPhone(Modifier.graphicsLayer { rotationZ = if (moving) turn else 0f }) {
                    Box(Modifier.padding(8.dp).fillMaxWidth().height(8.dp).clip(RoundedCornerShape(2.dp)).background(t.fg))
                    Box(Modifier.align(Alignment.BottomCenter).padding(8.dp).fillMaxWidth().height(8.dp).clip(RoundedCornerShape(3.dp)).background(t.line(.3f)))
                }
            }
        }
    }
    Group("BARS") {
        SettingRow("TAP THE TOP OR THE BOTTOM TO SHOW OR HIDE ITS BAR · HIDDEN BARS COME BACK FOR A MOMENT WHEN YOU SWIPE FROM THE EDGE") {
            Column(Modifier.align(Alignment.CenterHorizontally).size(150.dp, 250.dp).clip(RoundedCornerShape(26.dp)).border(1.5.dp, t.line(.3f), RoundedCornerShape(26.dp)).padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Zone("STATUS BAR", !s.hideStatusBar, { onUpdate { it.copy(hideStatusBar = !it.hideStatusBar) } }, Modifier.height(24.dp)) {
                    Row(Modifier.fillMaxSize().padding(horizontal = 10.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) { HudText("16:53", size = 8.sp); HudText("84%", size = 8.sp) }
                }
                Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) { HudText("16:53", size = 28.sp, display = true) }
                Zone("NAV BAR", !s.hideNavBar, { onUpdate { it.copy(hideNavBar = !it.hideNavBar) } }, Modifier.height(24.dp)) {
                    Box(Modifier.fillMaxSize(), Alignment.Center) { Box(Modifier.size(44.dp, 4.dp).clip(CircleShape).background(t.fg)) }
                }
            }
        }
    }
    Group("UPDATES") {
        OptionGroup("UPDATE CHECK", choices(s.updates, UpdateChannel.OFF to "OFF", UpdateChannel.STABLE to "STABLE", UpdateChannel.BETA to "BETAS TOO") { v -> onUpdate { it.copy(updates = v) } }, 3,
            hint = "ON GITHUB, EVERY 15 MINUTES")
        var note by remember { mutableStateOf<String?>(null) }
        val at = remember(note) { UpdateCheck.lastAt(ctx) }
        SettingRow {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    HudText("V${BuildConfig.VERSION_NAME}", size = 11.sp, spacing = 0.1.em)
                    HudText(note ?: if (s.updates == UpdateChannel.OFF) "NOT CHECKING" else if (at == 0L) "NOT CHECKED YET" else "CHECKED ${minutesAgo(at)}", size = 9.sp, color = t.dim, spacing = 0.1.em, maxLines = 2)
                }
                if (s.updates != UpdateChannel.OFF) HudButton({
                    note = "LOOKING ON GITHUB…"
                    scope.launch { UpdateCheck.forget(ctx); val r = UpdateCheck.check(ctx, s.updates, BuildConfig.VERSION_NAME); note = r?.let { "${it.tag} IS OUT · IT SHOWS ON HOME" } ?: "UP TO DATE" }
                }, Modifier.height(36.dp).clip(RoundedCornerShape(12.dp)).background(t.line(.08f)).testTag("checkNow"), label = "Check for updates now") {
                    Row(Modifier.padding(horizontal = 12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { LineIcon(Icons.UPDATE, size = 12.dp); HudText("CHECK NOW", size = 10.sp, spacing = 0.14.em) }
                }
            }
        }
    }
}

private fun minutesAgo(at: Long): String = ((System.currentTimeMillis() - at) / 60000).let { if (it < 1) "JUST NOW" else if (it < 60) "$it MIN AGO" else "${it / 60} H AGO" }

/** A big tile for a feel: icon, name, ON or OFF; it gives a little shake when turned on. */
@Composable
private fun FeelTile(name: String, icon: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val t = LocalTokens.current; val shape = RoundedCornerShape(20.dp)
    val fill by animateColorAsState(if (on) picked() else t.line(.06f), label = "feel")
    val ink = if (on) onPicked() else t.fg
    val shake = remember { Animatable(0f) }
    LaunchedEffect(on) { if (on) { for (x in listOf(-2f, 2f, -1f, 1f, 0f)) shake.animateTo(x, tween(50)) } }
    HudButton(onClick, modifier.height(96.dp).clip(shape).background(fill).semantics { stateDescription = if (on) "On" else "Off" }.testTag("toggle_$name"), label = name) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.graphicsLayer { translationX = shake.value * density }) { LineIcon(icon, size = 20.dp, color = ink) }
            HudText(name, size = 9.sp, color = ink, spacing = 0.2.em)
            HudText(if (on) "ON" else "OFF", size = 8.sp, color = ink.copy(alpha = .6f), spacing = 0.16.em)
        }
    }
}

@Composable
private fun MiniPhone(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val t = LocalTokens.current
    Box(modifier.size(44.dp, 72.dp).clip(RoundedCornerShape(10.dp)).border(1.5.dp, t.line(.35f), RoundedCornerShape(10.dp)), content = content)
}

// ---------- 17 IDENTITY

@Composable
fun ColumnScope.IdentityPage(s: Settings, onUpdate: Update, onClose: () -> Unit) {
    val t = LocalTokens.current
    val start = remember { System.currentTimeMillis() }
    val secs by produceState(0L) { while (true) { value = (System.currentTimeMillis() - start) / 1000; delay(1000) } }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(t.line(.055f)).padding(18.dp, 16.dp).testTag("liveHeader"), verticalArrangement = Arrangement.spacedBy(Gap.M)) {
        Caption("ON YOUR HOME")
        Header(s, { "%02d:%02d:%02d".format(secs / 3600, secs / 60 % 60, secs % 60) })
        if (s.hatch) Hatch(Modifier.width(110.dp))
    }
    Group("THE HEADER") {
        Field("UNIT ID", s.unitId, "unitField", hint = "SHOWN TOP LEFT · ${14 - s.unitId.length} LETTERS LEFT") { v -> onUpdate { it.copy(unitId = v.uppercase().take(14)) } }
        Field("SUBTITLE", s.unitSub, "subField", hint = "UNDER THE UNIT ID · EMPTY HIDES IT · ${20 - s.unitSub.length} LEFT") { v -> onUpdate { it.copy(unitSub = v.uppercase().take(20)) } }
        Field("STATUS WORD", s.statusWord, "statusField", hint = "NEXT TO THE BLINKING SQUARE · ${10 - s.statusWord.length} LEFT") { v -> onUpdate { it.copy(statusWord = v.uppercase().take(10)) } }
        SettingRow {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
                SwitchTile("STATUS", s.headerStatus, Modifier.weight(1f), height = 50.dp) { onUpdate { it.copy(headerStatus = !it.headerStatus) } }
                SwitchTile("COUNTER", s.headerSecs, Modifier.weight(1f), height = 50.dp) { onUpdate { it.copy(headerSecs = !it.headerSecs) } }
                SwitchTile("HATCH BAR", s.hatch, Modifier.weight(1f), height = 50.dp) { onUpdate { it.copy(hatch = !it.hatch) } }
            }
        }
    }
    Group("REPLAY") {
        ReplayRow("THE START-UP", "THE MARK DRAWS ITSELF, YOUR UNIT COMES ONLINE · OVER HOME", Lucide.BOLT, "replayBoot") { Boot.replays.intValue++; onClose() }
        ReplayRow("THE WELCOME TOUR", "CALL SIGN, ACCENT, GESTURES, READOUTS, ACCESS, SUPPORT · IT STARTS ON HOME", Lucide.STAR, "replayTour") { onUpdate { it.copy(toured = false) }; onClose() }
        ReplayRow("WHAT'S NEW IN 1.3", "EACH NEW FEATURE PLAYED ONE BY ONE, WITH A FINGERTIP SHOWING HOW", Lucide.HISTORY, "replayNews") { NewsTour.open.value = true; onClose() }
    }
    Group("CLEAN SLATE") {
        SettingRow("EVERY SETTING GOES BACK TO HOW SENTINEL STARTS · YOUR BACKUPS STAY") {
            HoldButton("HOLD TO RESET EVERYTHING", "RESET · STARTING FRESH", "resetAll") { onUpdate { Settings() } }
        }
    }
}

@Composable
private fun ReplayRow(title: String, hint: String, icon: String, tag: String, onClick: () -> Unit) {
    val t = LocalTokens.current
    HudButton(onClick, Modifier.fillMaxWidth().testTag(tag), label = "Replay ${title.lowercase()}") {
        SettingRow {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(t.line(.09f)), Alignment.Center) { LineIcon(icon, size = 17.dp) }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    HudText(title, size = 10.sp, spacing = 0.22.em); HudText(hint, size = 9.sp, color = t.dim, spacing = 0.08.em, maxLines = 3)
                }
                LineIcon(Icons.PLAY, size = 14.dp)
            }
        }
    }
}

// ---------- 18 BACKUP

@Composable
fun ColumnScope.BackupPage(b: BackupUi, s: Settings, onUpdate: Update) {
    val t = LocalTokens.current
    val stamps = b.files.map { (name, _) -> backupStamp(name) }
    val last = stamps.firstOrNull()
    val today = LocalDate.now()
    // when you last saved comes first
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(t.line(.055f)).padding(20.dp).testTag("backupHero"), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Caption("LAST BACKUP")
        HudText(last?.let { daysAgo(it.second, today) } ?: if (b.folder == null) "NO FOLDER YET" else "NONE YET", size = 28.sp, display = true, spacing = 0.02.em)
        HudText(last?.let { "%02d.%02d.%d · %d IN THE FOLDER".format(it.second.dayOfMonth, it.second.monthValue, it.second.year, b.files.size) } ?: "PICK A FOLDER, THEN EXPORT",
            size = 9.sp, color = t.dim, spacing = 0.14.em)
        Spacer(Modifier.height(Gap.M))
        HudButton(if (b.folder == null) b.pickFolder else b.export, Modifier.face(t, solid = true).testTag("exportBackup"), label = "Export a backup") {
            Row(horizontalArrangement = Arrangement.spacedBy(Gap.S), verticalAlignment = Alignment.CenterVertically) { LineIcon(Lucide.ARCHIVE, size = 14.dp, color = t.bg); HudText("EXPORT NOW", size = 10.sp, color = t.bg, spacing = 0.22.em) }
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), Arrangement.spacedBy(Gap.S), Alignment.CenterVertically) {
            Row(Modifier.weight(1f).height(36.dp).clip(RoundedCornerShape(12.dp)).background(t.line(.08f)).padding(horizontal = 12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                LineIcon(Lucide.ARCHIVE, size = 12.dp); HudText(b.folder ?: "NO FOLDER", size = 10.sp, spacing = 0.14.em)
            }
            HudButton(b.pickFolder, Modifier.height(36.dp).clip(RoundedCornerShape(12.dp)).background(t.line(.08f)), label = "Change the backup folder") {
                HudText(if (b.folder == null) "PICK" else "CHANGE", Modifier.padding(horizontal = 12.dp), size = 10.sp, spacing = 0.14.em)
            }
        }
    }
    Group("AUTO BACKUP") {
        OptionGroup("HOW OFTEN", choices(s.autoBackup, AutoBackup.OFF to "OFF", AutoBackup.DAILY to "DAILY", AutoBackup.WEEKLY to "WEEKLY") { v -> onUpdate { it.copy(autoBackup = v) } }, 3,
            hint = if (b.folder == null) "PICK A FOLDER FIRST · IT SAVES THERE" else "INTO THE FOLDER ABOVE · KEEPS ITS NEWEST 5 · SKIPPED ON LOW BATTERY")
    }
    LoadoutGroup(s, onUpdate)
    if (b.files.isNotEmpty()) Group("IN THE FOLDER") {
        var open by remember { mutableStateOf<Int?>(null) }
        b.files.take(6).forEachIndexed { i, (name, uri) ->
            val stamp = stamps[i]
            HudButton({ open = if (open == i) null else i }, Modifier.fillMaxWidth().testTag("backup_$i"), label = name) {
                SettingRow {
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                        Box(Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(t.line(.09f)), Alignment.Center) { HudText("%02d".format(stamp?.first ?: i + 1), size = 12.sp, display = true) }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            HudText(stamp?.second?.let { "%02d.%02d.%d".format(it.dayOfMonth, it.monthValue, it.year) } ?: name.removeSuffix(".zip"), size = 11.sp, spacing = 0.12.em)
                            HudText((stamp?.let { daysAgo(it.second, today) } ?: "") + (if (isAutoBackup(name)) " · AUTO" else "") + if (i == 0) " · LATEST" else "", size = 9.sp, color = t.dim, spacing = 0.1.em)
                        }
                        LineIcon(if (open == i) Icons.UP else Icons.DOWN, size = 14.dp, color = t.dim)
                    }
                }
            }
            if (open == i) SettingRow("SETTINGS · DOCK · RENAMES · HIDDEN APPS · PICKED ICONS · WALLPAPER · FONT") {
                HoldButton("HOLD TO RESTORE", "RESTORING…", "restore_$i") { b.restore(uri) }
                // deleting can't be undone, so it asks for the same long hold
                HoldButton("HOLD TO DELETE THIS BACKUP", "DELETING…", "delete_$i") { open = null; b.delete(uri) }
            }
        }
    }
    HudButton(b.importFile, Modifier.face(t).testTag("restoreFile"), label = "Restore from a file") { HudText("RESTORE FROM ANOTHER FILE", size = 10.sp, spacing = 0.2.em) }
    Group("YOUR LOOK AS A CODE") { LookCode(s, onUpdate) }
}

/** The look as a code you can see, copy and paste, and a picture of your home to share with it. */
@Composable
private fun LookCode(s: Settings, onUpdate: Update) {
    val t = LocalTokens.current; val clipboard = LocalClipboardManager.current
    var note by remember { mutableStateOf<String?>(null) }
    val code = remember(s) { themeCode(s) }
    SettingRow(note ?: "FACE, COLORS, TYPE AND WALLPAPER · YOUR APPS AND LAYOUT STAY") {
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(t.line(.07f)).padding(14.dp)) { HudText(code, size = 11.sp, spacing = 0.1.em, maxLines = 2) }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
            HudButton({ clipboard.setText(AnnotatedString(code)); note = "COPIED · PASTE IT ANYWHERE TO SHARE YOUR LOOK" },
                Modifier.weight(1f).face(t, solid = true).testTag("copyTheme"), label = "Copy your theme code") { HudText("COPY", size = 10.sp, color = t.bg, spacing = 0.2.em) }
            HudButton({
                val worn = clipboard.getText()?.text?.let { applyThemeCode(s, it) }
                if (worn != null) { onUpdate { worn }; note = "THEME APPLIED · YOUR APPS AND LAYOUT STAY" } else note = "NO THEME CODE ON THE CLIPBOARD · COPY ONE FIRST"
            }, Modifier.weight(1f).face(t).testTag("pasteTheme"), label = "Paste a theme code") { HudText("PASTE", size = 10.sp, spacing = 0.2.em) }
        }
        HudButton({ ShareSetup.wanted.value = true }, Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).border(1.dp, t.line(.18f), RoundedCornerShape(16.dp)).testTag("shareSetup"), label = "Share a picture of your home screen with the theme code") {
            Row(Modifier.fillMaxWidth().padding(12.dp), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                Box(Modifier.size(34.dp, 54.dp).clip(RoundedCornerShape(8.dp)).background(t.bg).border(1.dp, t.line(.25f), RoundedCornerShape(8.dp)), Alignment.Center) { HudText("16:46", size = 8.sp, display = true) }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    HudText("SHARE MY SETUP", size = 10.sp, spacing = 0.22.em); HudText("A PICTURE OF YOUR HOME + THE CODE", size = 9.sp, color = t.dim, spacing = 0.08.em)
                }
                LineIcon(Lucide.SEND, size = 15.dp)
            }
        }
    }
}

// ---------- 15 SIGNALS

@Composable
fun ColumnScope.SignalsPage(s: Settings, apps: List<AppEntry>, onUpdate: Update) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val hour = remember { java.time.LocalTime.now().hour }
    SignalsSample(s, s.silentAt(hour))
    Caption("MADE-UP SIGNALS · THEY FOLLOW EVERY SWITCH BELOW", Modifier.align(Alignment.CenterHorizontally))
    Group("PANEL STYLE") {
        SettingRow("HOW THE PANEL THAT DROPS OVER HOME LAYS THEM OUT") {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
                for (style in PanelStyle.entries)
                    LiftTile(style.name, s.panelStyle == style, { onUpdate { it.copy(panelStyle = style) } }, Modifier.weight(1f), height = 84.dp, tag = "panel_${style.name}") { PanelArt(style) }
            }
        }
    }
    Group("SHOWING THEM") {
        SettingRow {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
                SwitchTile("BADGES", s.badges, Modifier.weight(1f), Lucide.BELL_DOT) { onUpdate { it.copy(badges = !it.badges) } }
                SwitchTile("PREVIEWS", s.previews, Modifier.weight(1f), Lucide.EYE_OFF.takeIf { !s.previews } ?: Lucide.LIST) { onUpdate { it.copy(previews = !it.previews) } }
                SwitchTile("GROUP", s.groupSignals, Modifier.weight(1f), Lucide.GRID) { onUpdate { it.copy(groupSignals = !it.groupSignals) } }
            }
        }
        ToggleRow("NOTIFICATION GLOW", s.glow, hint = if (s.glow) "A BRIEF GLOW ROUND THE SCREEN EDGE WHEN A NEW SIGNAL COMES IN"
            else "OFF · NEW SIGNALS ARRIVE QUIETLY") { v -> onUpdate { it.copy(glow = v) } }
    }
    Group("QUIET") {
        DemoRow("SILENT RUN", "MUTES SENTINEL, HIDES SIGNALS AND BADGES, AND TURNS ON DO NOT DISTURB · ALSO ON A GESTURE (13)", s.silent, { v -> onUpdate { it.copy(silent = v) } }) {
            Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(if (s.silent) accent.copy(alpha = .2f) else t.line(.08f)), Alignment.Center) { LineIcon(Lucide.MOON, size = 16.dp, color = if (s.silent) accent else t.fg) }
        }
        ToggleRow("QUIET HOURS", s.quietHours, hint = "SILENT RUN ON ITS OWN AT NIGHT · NO DO NOT DISTURB") { v -> onUpdate { it.copy(quietHours = v) } }
        if (s.quietHours) SettingRow {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
                HourChip("FROM", s.quietFrom, Modifier.weight(1f)) { onUpdate { it.copy(quietFrom = (it.quietFrom + 1) % 24) } }
                HourChip("UNTIL", s.quietTo, Modifier.weight(1f)) { onUpdate { it.copy(quietTo = (it.quietTo + 1) % 24) } }
            }
        }
    }
    Group("QUIET APPS") { SettingRow("THEY STAY OFF SIGNALS AND LOSE THEIR BADGE") { QuietApps(s, apps, onUpdate) } }
    Group("PEOPLE FIRST") { SettingRow("STARRED PEOPLE STAY ON TOP, EVEN WHEN GROUPED · THE NAME AS IT SHOWS ON THE SIGNAL") { People(s, onUpdate) } }
    LaterSignals(s, onUpdate)
}

/** A few made-up signals with a dock under them, following the switches; silent run or quiet hours dims them. */
@Composable
private fun SignalsSample(s: Settings, quiet: Boolean) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val all = listOf(Triple("CHAT", "ANA", "are we still on for tonight?"), Triple("CHAT", "LEO", "sent a photo"), Triple("MAIL", "GITHUB", "CI passed on v1.3"))
    val sorted = all.sortedBy { it.second !in s.vips }
    val shown = if (!s.groupSignals) sorted else sorted.groupBy { it.first }.map { (app, g) ->
        Triple(app, if (g.size > 1) "$app · ${g.size}" else g[0].second, g.joinToString(" · ") { "${it.second}: ${it.third}" })
    }
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(t.line(.055f)).padding(16.dp).testTag("signalsSample")) {
        Column(Modifier.graphicsLayer { alpha = if (quiet) .15f else 1f }, verticalArrangement = Arrangement.spacedBy(Gap.M)) {
            shown.forEach { (app, who, what) ->
                Row(horizontalArrangement = Arrangement.spacedBy(Gap.M), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(30.dp).clip(RoundedCornerShape(9.dp)).background(t.line(.12f)), Alignment.Center) { HudText(app.take(1), size = 12.sp, display = true) }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { HudText(who, size = 10.sp, spacing = 0.16.em); if (who in s.vips) FavMark(true, size = 11.dp) }
                        HudText(if (s.previews) what else "NEW · OPEN TO READ", size = 9.sp, color = t.dim, spacing = 0.06.em)
                    }
                    HudText("2M", size = 9.sp, color = t.mute)
                }
            }
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(t.line(.07f)).padding(10.dp), Arrangement.SpaceBetween) {
                listOf("C", "M", "P", "S", "B").forEachIndexed { i, l ->
                    Box(Modifier.size(32.dp)) {
                        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)).background(t.line(.14f)), Alignment.Center) { HudText(l, size = 11.sp, display = true) }
                        if (s.badges && i < 2) Box(Modifier.align(Alignment.TopEnd).offset(3.dp, (-3).dp).size(9.dp).clip(CircleShape).background(accent))
                    }
                }
            }
        }
        if (quiet) Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            HudText(if (s.silent) "SILENT RUN" else "QUIET HOURS", size = 16.sp, display = true, spacing = 0.06.em)
            Caption("SIGNALS AND BADGES HIDDEN")
        }
    }
}

/** Each panel style drawn small. */
@Composable
private fun PanelArt(style: PanelStyle) {
    val t = LocalTokens.current
    Canvas(Modifier.size(56.dp, 52.dp)) {
        val c = t.fg.copy(alpha = .8f); val dim = t.line(.25f); val w = size.width
        when (style) {
            PanelStyle.ORIGINAL -> repeat(3) { i -> drawRoundRect(dim, Offset(0f, i * 18.dp.toPx()), Size(w, 14.dp.toPx()), CornerRadius(3.dp.toPx())); drawRect(c, Offset(4.dp.toPx(), i * 18.dp.toPx() + 4.dp.toPx()), Size(6.dp.toPx(), 6.dp.toPx())) }
            PanelStyle.CARDS -> repeat(3) { i -> drawRoundRect(dim, Offset(0f, i * 18.dp.toPx()), Size(w, 14.dp.toPx()), CornerRadius(7.dp.toPx())); drawCircle(c, 3.5.dp.toPx(), Offset(8.dp.toPx(), i * 18.dp.toPx() + 7.dp.toPx())) }
            // a card on top with narrower edges peeking under it, then a second, thinner stack
            PanelStyle.STACKS -> for ((top, n) in listOf(0f to 2, 30.dp.toPx() to 1)) {
                for (k in n downTo 1) drawRoundRect(dim.copy(alpha = dim.alpha * (1f - k * .3f)), Offset(k * 5.dp.toPx(), top + 8.dp.toPx() + k * 4.dp.toPx()), Size(w - k * 10.dp.toPx(), 10.dp.toPx()), CornerRadius(5.dp.toPx()))
                drawRoundRect(dim, Offset(0f, top), Size(w, 16.dp.toPx()), CornerRadius(6.dp.toPx())); drawCircle(c, 3.5.dp.toPx(), Offset(8.dp.toPx(), top + 8.dp.toPx()))
            }
            PanelStyle.TIMELINE -> {
                drawRect(dim, Offset(10.dp.toPx(), 0f), Size(1.5.dp.toPx(), size.height))
                repeat(3) { i -> val y = i * 18.dp.toPx() + 7.dp.toPx(); drawCircle(c, 4.dp.toPx(), Offset(10.75.dp.toPx(), y)); drawRoundRect(dim, Offset(20.dp.toPx(), y - 2.dp.toPx()), Size(w - 20.dp.toPx(), 4.dp.toPx()), CornerRadius(2.dp.toPx())) }
            }
        }
    }
}

/** The apps kept quiet as chips (× lets one back), and a search to add one. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuietApps(s: Settings, apps: List<AppEntry>, onUpdate: Update) {
    val t = LocalTokens.current
    var adding by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val byPkg = remember(apps) { apps.associateBy { it.pkg } }
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        s.quietApps.forEach { pkg ->
            val name = byPkg[pkg]?.label(s) ?: pkg.substringAfterLast('.').uppercase()
            Chip(name, Icons.CLOSE, "Let $name back") { onUpdate { it.copy(quietApps = it.quietApps - pkg) } }
        }
        Chip("ADD APP", Lucide.PLUS, "Keep an app quiet", outlined = true, tag = "addQuietApp") { adding = !adding }
    }
    if (!adding) return
    TextBox(query, "SEARCH APPS", "quietSearch") { query = it }
    if (query.isBlank()) return
    apps.filter { it.pkg !in s.quietApps && it.label(s).contains(query.trim(), ignoreCase = true) }.distinctBy { it.pkg }.sortedBy { it.label(s) }.take(6).forEach { a ->
        HudButton({ onUpdate { it.copy(quietApps = it.quietApps + a.pkg) }; query = ""; adding = false }, Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(12.dp)).background(t.line(.06f)), label = "Quiet ${a.label(s)}") {
            Row(Modifier.fillMaxSize().padding(horizontal = 14.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) { HudText(a.label(s), size = 10.sp, spacing = 0.12.em, raw = true); LineIcon(Lucide.PLUS, size = 14.dp) }
        }
    }
}

/** Starred people as chips (× unstars), and a field to star someone by name. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun People(s: Settings, onUpdate: Update) {
    var name by remember { mutableStateOf("") }
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        s.vips.forEach { p -> Chip(p, Icons.CLOSE, "Unstar $p") { onUpdate { it.copy(vips = it.vips - p) } } }
    }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S), Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { TextBox(name, "A NAME, LIKE ANA", "vipField") { name = it } }
        HudButton({ name.trim().uppercase().takeIf { it.isNotEmpty() }?.let { n -> onUpdate { it.copy(vips = it.vips + n) } }; name = "" },
            Modifier.height(44.dp).clip(RoundedCornerShape(12.dp)).background(LocalTokens.current.fg).testTag("addVip"), label = "Star this person") {
            HudText("STAR", Modifier.padding(horizontal = 14.dp), size = 10.sp, color = LocalTokens.current.bg, spacing = 0.2.em)
        }
    }
}

@Composable
private fun Chip(text: String, icon: String, label: String, outlined: Boolean = false, tag: String? = null, onClick: () -> Unit) {
    val t = LocalTokens.current; val shape = RoundedCornerShape(12.dp)
    HudButton(onClick, Modifier.height(36.dp).clip(shape).then(if (outlined) Modifier.border(1.dp, t.line(.25f), shape) else Modifier.background(t.line(.08f))).then(if (tag != null) Modifier.testTag(tag) else Modifier), label = label) {
        Row(Modifier.padding(horizontal = 12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { HudText(text, size = 10.sp, spacing = 0.14.em); LineIcon(icon, size = 12.dp) }
    }
}

@Composable
private fun TextBox(value: String, hint: String, tag: String, onChange: (String) -> Unit) {
    val t = LocalTokens.current
    BasicTextField(value, onChange, Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(12.dp)).background(t.line(.06f)).testTag(tag), singleLine = true,
        textStyle = TextStyle(color = t.fg, fontSize = 13.sp, letterSpacing = 0.12.em, fontFamily = LocalTextFont.current), cursorBrush = SolidColor(t.fg),
        keyboardOptions = KeyboardOptions(KeyboardCapitalization.Characters),
        decorationBox = { field -> Box(Modifier.fillMaxSize().padding(horizontal = 14.dp), Alignment.CenterStart) { if (value.isEmpty()) HudText(hint, size = 11.sp, color = t.dim, spacing = 0.14.em); field() } })
}

// ---------- 07 ATMOS

/** Where each forecast comes from, for its card. */
private val sourceArea = mapOf(
    WxSource.BEST to "BEST FOR WHERE YOU ARE", WxSource.ECMWF to "EUROPE · GLOBAL", WxSource.GFS to "USA · GLOBAL", WxSource.ICON to "GERMANY · GLOBAL",
    WxSource.METEOFRANCE to "FRANCE · GLOBAL", WxSource.UKMO to "UK · GLOBAL", WxSource.JMA to "JAPAN · GLOBAL", WxSource.GEM to "CANADA · GLOBAL", WxSource.METNO to "NORDICS · YR",
)

@Composable
fun ColumnScope.AtmosPage(s: Settings, onUpdate: Update, access: Access, grants: Grants) {
    val t = LocalTokens.current; val ctx = LocalContext.current
    val atmos by produceState<Atmos?>(null, s.wxSource, s.wxUnit, s.wxCity) { value = WeatherSource.fetch(ctx, s) }
    val temps by produceState(emptyMap<WxSource, Int>(), s.wxUnit, s.wxCity) { value = WeatherSource.compare(ctx, s) }
    val clock by produceState(clockState(LocalDateTime.now(), s), s.h24) { while (true) { value = clockState(LocalDateTime.now(), s); delay(30_000) } }
    // your weather as home will show it
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(t.line(.055f)).padding(18.dp, 16.dp).testTag("liveWeather"), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Gap.M)) {
        HudText(clock.time, size = 40.sp, display = true)
        val a = atmos
        when {
            s.weather == WxMode.OFF -> Caption("NO WEATHER ON HOME")
            a == null -> Caption(if (s.wxCity.isBlank() && !access.location) "NEEDS LOCATION (20) OR A CITY BELOW" else "LOOKING…")
            s.weather == WxMode.LINE -> WeatherLine(a, {})
            else -> WeatherPanel(a, s.wxUnit, {})
        }
    }
    Caption(if (s.weather == WxMode.OFF) "PICK LINE OR PANEL TO SEE IT HERE" else "FROM ${s.wxSource.title} · ${s.wxCity.ifBlank { "FOLLOWING YOUR LOCATION" }.uppercase()}", Modifier.align(Alignment.CenterHorizontally))
    Group("ON HOME") {
        SettingRow {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
                for ((mode, name) in listOf(WxMode.OFF to "OFF", WxMode.LINE to "LINE", WxMode.PANEL to "PANEL"))
                    LiftTile(name, s.weather == mode, { onUpdate { it.copy(weather = mode) } }, Modifier.weight(1f), height = 76.dp, tag = "wx_$name") {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            HudText("16:46", size = 14.sp, display = true)
                            when (mode) {
                                WxMode.OFF -> Spacer(Modifier.height(4.dp))
                                WxMode.LINE -> Box(Modifier.size(48.dp, 4.dp).clip(CircleShape).background(t.fg.copy(alpha = .7f)))
                                WxMode.PANEL -> Box(Modifier.size(58.dp, 24.dp).clip(RoundedCornerShape(7.dp)).background(t.line(.18f)))
                            }
                        }
                    }
            }
        }
        SettingRow {
            RowLabel("UNIT")
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
                val c = atmos?.weather?.temp?.let { if (s.wxUnit == WxUnit.F) ((it - 32) * 5f / 9).roundToInt() else it }
                for ((unit, name) in listOf(WxUnit.C to "°C · KM/H", WxUnit.F to "°F · MPH"))
                    LiftTile(name, s.wxUnit == unit, { onUpdate { it.copy(wxUnit = unit) } }, Modifier.weight(1f), height = 58.dp, tag = "unit_${unit.name}") {
                        HudText(c?.let { if (unit == WxUnit.F) "${(it * 9f / 5 + 32).roundToInt()}°" else "$it°" } ?: if (unit == WxUnit.F) "°F" else "°C", size = 18.sp, display = true)
                    }
            }
        }
    }
    Group("WEATHER PAGE") {
        run {
            SettingRow(if (Action.WEATHER in listOf(s.swipeLeft, s.swipeRight)) "A SIDE SWIPE ON HOME OPENS IT, THE WX READOUT TOO · GESTURES PICKS THE SWIPE" else "NO SWIPE OPENS IT · PICK ONE IN GESTURES") {
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
                    for ((look, name) in listOf(WeatherLook.CARDS to "CARDS", WeatherLook.BIG_SKY to "BIG SKY"))
                        LiftTile(name, s.weatherLook == look, { onUpdate { it.copy(weatherLook = look) } }, Modifier.weight(1f), height = 70.dp, tag = "wxLook_${look.name}") { WeatherLookArt(look) }
                }
            }
            SettingRow("MORE PLACES AFTER HERE · UP TO 4") { WeatherPlaces(s, onUpdate) }
        }
    }
    Group("FORECAST") {
        SettingRow(if (temps.isEmpty() && s.wxCity.isBlank() && !access.location) "NO FORECAST YET · TYPE A CITY BELOW, OR LET SENTINEL USE YOUR LOCATION (19 ACCESS)"
            else "NO FREE SERVICE PUBLISHES ITS ACCURACY · THE PANEL SHOWS HOW MANY OF 4 MAJOR MODELS SEE THE SAME SKY") {
            RowLabel("SOURCE · WHAT EACH ONE SAYS FOR NOW")
            SourceCard(WxSource.BEST, s, temps, Modifier.fillMaxWidth(), onUpdate)
            WxSource.entries.drop(1).chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
                    pair.forEach { SourceCard(it, s, temps, Modifier.weight(1f), onUpdate) }
                    if (pair.size == 1) Box(Modifier.weight(1f))
                }
            }
        }
        Field("CITY", s.wxCity, "cityField", hint = if (s.wxCity.isBlank()) "EMPTY FOLLOWS YOUR LOCATION · REFRESHES WHEN YOU MOVE 2 KM" else "SHOWS ${s.wxCity.uppercase()} WHEREVER YOU ARE") { v -> onUpdate { it.copy(wxCity = v.take(40)) } }
        if (s.wxCity.isNotBlank()) SettingRow {
            Chip("USE MY LOCATION", Lucide.PLACE, "Follow your location", outlined = true, tag = "useLocation") { onUpdate { it.copy(wxCity = "") } }
        }
    }
    Group("ALERTS") {
        ToggleRow("RAIN SOON", s.rainAlert, hint = "A NOTIFICATION BEFORE IT RAINS") { v ->
            if (v && !access.alerts) grants.alerts()
            onUpdate { it.copy(rainAlert = v) }
        }
        if (s.rainAlert) SettingRow {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(t.line(.07f)).padding(12.dp), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                LineIcon(Lucide.RAIN, size = 16.dp)
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    HudText("RAIN IN 20 MIN", size = 10.sp, spacing = 0.2.em)
                    HudText("WHAT IT LOOKS LIKE · LIGHT RAIN UNTIL 18:40", size = 9.sp, color = t.dim, spacing = 0.08.em)
                }
            }
        }
    }
}

/** A forecast source: its name, where it comes from, and what it says for now; a ring on the one in use. */
@Composable
private fun SourceCard(src: WxSource, s: Settings, temps: Map<WxSource, Int>, modifier: Modifier, onUpdate: Update) {
    val t = LocalTokens.current; val on = s.wxSource == src; val shape = RoundedCornerShape(16.dp)
    HudButton({ onUpdate { it.copy(wxSource = src) } }, modifier.height(56.dp).clip(shape).background(t.line(if (on) .1f else .055f)).border(if (on) 2.dp else 0.dp, if (on) t.fg else Color.Transparent, shape).testTag("source_${src.name}"), label = src.title) {
        Row(Modifier.fillMaxSize().padding(horizontal = 12.dp), Arrangement.spacedBy(Gap.S), Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                HudText(src.title, size = 9.sp, spacing = 0.14.em)
                HudText(sourceArea[src].orEmpty(), size = 7.sp, color = t.dim, spacing = 0.1.em)
            }
            HudText(temps[src]?.let { "$it°" } ?: "—", size = 15.sp, display = true)
        }
    }
}

// ---------- 13 INDEX

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColumnScope.IndexPage(s: Settings, apps: List<AppEntry>, onUpdate: Update) {
    val t = LocalTokens.current
    var query by remember { mutableStateOf("") }
    var touching by remember { mutableStateOf(false) }
    val list = remember(apps, s, query) { visibleApps(apps, s, query, true, emptyMap()).take(6) }
    val load = LocalAppIcon.current; val accent = LocalAccent.current
    // a little INDEX that follows every option; type to search it
    Box(Modifier.fillMaxWidth().height(300.dp).clip(RoundedCornerShape(24.dp)).background(t.line(.055f)).testTag("miniIndex")) {
        Column(Modifier.fillMaxSize().padding(start = 14.dp, end = 26.dp, top = 12.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(Gap.S)) {
            val bar = @Composable { TextBox(query, "SEARCH ${apps.size} APPS", "miniSearch") { query = it } }
            if (!s.searchBottom) bar()
            Column(Modifier.weight(1f).clip(RoundedCornerShape(4.dp)), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                var last: Any? = null
                list.forEachIndexed { i, a ->
                    if (s.sort == Sort.TYPE && a.category != last) { last = a.category; HudText(a.category.name, size = 7.sp, color = t.dim, spacing = 0.24.em) }
                    Row(horizontalArrangement = Arrangement.spacedBy(Gap.M), verticalAlignment = Alignment.CenterVertically) {
                        if (s.indexIcons) AppIcon(a.key, s, { load(it, s) }, 26.dp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            HudText(a.label(s), size = 11.sp, spacing = 0.12.em, raw = true)
                            if (s.showPkg) HudText(a.pkg, size = 7.sp, color = t.dim, spacing = 0.02.em)
                        }
                        if (i == 0 && s.enterLaunch && query.isNotBlank()) HudText("ENTER ↵", size = 7.sp, color = accent, spacing = 0.16.em)
                        if (s.sort == Sort.CUSTOM) HudText("≡", size = 12.sp, color = t.dim)
                    }
                }
                if (list.isEmpty()) HudText("NO MATCH", size = 9.sp, color = t.dim, spacing = 0.2.em)
            }
            if (s.searchBottom) bar()
        }
        if (s.alphabet == AlphaMode.ALWAYS || s.alphabet == AlphaMode.TOUCH && touching)
            Column(Modifier.align(Alignment.CenterEnd).padding(end = 8.dp).height(200.dp), Arrangement.SpaceBetween) {
                "ACDMSW".forEach { HudText("$it", size = 7.sp, color = t.dim) }
            }
        if (s.alphabet == AlphaMode.TOUCH) Box(Modifier.align(Alignment.CenterEnd).size(26.dp, 200.dp).pointerInput(Unit) {
            detectTapGestures(onPress = { touching = true; tryAwaitRelease(); delay(800); touching = false })
        })
    }
    Caption(if (s.alphabet == AlphaMode.TOUCH) "TYPE TO SEARCH · TOUCH THE RIGHT EDGE FOR THE STRIP" else "TYPE TO SEARCH · IT FOLLOWS EVERY OPTION BELOW", Modifier.align(Alignment.CenterHorizontally))
    Group("LIST") {
        ToggleRow("HALF-SHEET DRAWER", s.indexAsSheet, hint = if (s.indexAsSheet) "OPENS AS A DRAWER OVER HOME · PULL THE HANDLE DOWN OR TAP OUTSIDE TO CLOSE"
            else "OFF · THE INDEX TAKES THE WHOLE SCREEN") { v -> onUpdate { it.copy(indexAsSheet = v) } }
        ToggleRow("RECENT ROW", s.recentRow, Modifier.testTag("recentRowSwitch"), hint = "THE APPS YOU OPENED LAST, IN ONE ROW AT THE TOP") { v -> onUpdate { it.copy(recentRow = v) } }
        SettingRow("THEIR PACK AND COLOR ARE SET IN ICONS (05) · HOLD AN APP › ICON TO SWAP ONE") {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
                SwitchTile("APP ICONS", s.indexIcons, Modifier.weight(1f), Lucide.GRID, height = 60.dp) { onUpdate { it.copy(indexIcons = !it.indexIcons) } }
                SwitchTile("PACKAGES", s.showPkg, Modifier.weight(1f), Lucide.LIST, height = 60.dp) { onUpdate { it.copy(showPkg = !it.showPkg) } }
            }
        }
        SettingRow(when (s.sort) { Sort.CUSTOM -> "HOLD AN APP IN THE INDEX AND DRAG IT TO ITS PLACE"; Sort.USAGE -> "MOST USED FIRST · NEEDS USAGE ACCESS (20)"; Sort.SMART -> "LATEST LAUNCHES FIRST · THEN MOST USED"; else -> null }) {
            RowLabel("SORT")
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
                for ((sort, name) in listOf(Sort.AZ to "A–Z", Sort.ZA to "Z–A", Sort.USAGE to "USAGE", Sort.SMART to "SMART", Sort.TYPE to "TYPE", Sort.CUSTOM to "CUSTOM"))
                    LiftTile(name, s.sort == sort, { onUpdate { it.copy(sort = sort) } }, Modifier.weight(1f), height = 54.dp, tag = "sort_${sort.name}") { SortArt(sort) }
            }
        }
        SettingRow {
            RowLabel("ALPHABET STRIP")
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
                for ((mode, name) in listOf(AlphaMode.OFF to "OFF", AlphaMode.TOUCH to "ON TOUCH", AlphaMode.ALWAYS to "ALWAYS"))
                    LiftTile(name, s.alphabet == mode, { onUpdate { it.copy(alphabet = mode) } }, Modifier.weight(1f), height = 54.dp, tag = "alpha_${mode.name}") {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { repeat(3) { Box(Modifier.size(28.dp, 4.dp).clip(CircleShape).background(t.line(.25f))) } }
                            when (mode) {
                                AlphaMode.OFF -> Spacer(Modifier.width(5.dp))
                                AlphaMode.TOUCH -> LineIcon(Lucide.HAND, size = 10.dp, color = t.dim)
                                AlphaMode.ALWAYS -> Column { "AMZ".forEach { HudText("$it", size = 6.sp) } }
                            }
                        }
                    }
            }
        }
        // FOCUS SEARCH: hold the strip for only that letter's apps, slide off onto one to open it
        ToggleRow("FOCUS SEARCH", s.focusSearch, hint = when {
            s.alphabet == AlphaMode.OFF -> "NEEDS THE ALPHABET STRIP · TURN IT ON ABOVE"
            s.focusSearch -> "HOLD THE STRIP TO SEE ONLY THAT LETTER'S APPS · SLIDE OFF IT ONTO ONE TO OPEN IT"
            else -> "OFF · THE STRIP SCROLLS THE LIST TO THE LETTER"
        }) { v -> onUpdate { it.copy(focusSearch = v) } }
        if (s.focusSearch) SettingRow {
            RowLabel("FOCUS LOOK")
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
                for ((look, name) in listOf(FocusLook.TILES to "TILES", FocusLook.ROWS to "ROWS"))
                    LiftTile(name, s.focusLook == look, { onUpdate { it.copy(focusLook = look) } }, Modifier.weight(1f), height = 64.dp, tag = "focusLook_${look.name}") { FocusLookArt(look) }
            }
        }
    }
    Group("SEARCH") {
        SettingRow {
            RowLabel("SEARCH BAR")
            Row(Modifier.fillMaxWidth().testTag("searchPlace"), Arrangement.spacedBy(Gap.S)) {
                for ((bottom, name) in listOf(false to "TOP", true to "BOTTOM · THUMB"))
                    LiftTile(name, s.searchBottom == bottom, { onUpdate { it.copy(searchBottom = bottom) } }, Modifier.weight(1f), height = 80.dp) {
                        Box(Modifier.size(40.dp, 62.dp).clip(RoundedCornerShape(9.dp)).border(1.5.dp, t.line(.35f), RoundedCornerShape(9.dp)).padding(6.dp)) {
                            Box(Modifier.align(if (bottom) Alignment.BottomCenter else Alignment.TopCenter).fillMaxWidth().height(7.dp).clip(RoundedCornerShape(3.dp)).background(t.fg))
                        }
                    }
            }
        }
        SettingRow(if (s.keepFilters) "THE LAST FILTERS STAY WHEN YOU COME BACK" else null) {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
                SwitchTile("OPEN KEYBOARD", s.autoFocus, Modifier.weight(1f), height = 60.dp) { onUpdate { it.copy(autoFocus = !it.autoFocus) } }
                SwitchTile("ENTER LAUNCHES 1ST", s.enterLaunch, Modifier.weight(1f), height = 60.dp) { onUpdate { it.copy(enterLaunch = !it.enterLaunch) } }
                SwitchTile("REMEMBER FILTERS", s.keepFilters, Modifier.weight(1f), height = 60.dp) { onUpdate { it.copy(keepFilters = !it.keepFilters) } }
            }
        }
        ToggleRow("AUTO LAUNCH", s.autoLaunch, hint = when {
            s.autoLaunch -> "TYPING A UNIQUE APP NAME OPENS IT AFTER A SHORT PAUSE"
            s.enterLaunch -> "OFF · PRESS GO TO OPEN THE FIRST MATCH"
            else -> "OFF"
        }) { v -> onUpdate { it.copy(autoLaunch = v) } }
    }
    Group("FOCUS MODE") {
        ToggleRow("FOCUS MODE", s.focus, hint = when {
            s.focus && s.focusAllow.isEmpty() -> "PICK THE APPS THE INDEX MAY SHOW BELOW"
            s.focus -> "${s.focusAllow.size} ALLOWED · THE INDEX SHOWS ONLY THESE APPS"
            else -> "OFF · THE INDEX SHOWS EVERY UNIT"
        }) { v -> onUpdate { it.copy(focus = v) } }
        if (s.focus) SettingRow {
            RowLabel("ALLOWED APPS")
            val pick = remember(apps, s.privateApps, s.hidden) { apps.filter { it.key !in s.privateApps && it.key !in s.hidden }.sortedBy { it.label(s) } }
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                pick.forEach { a ->
                    val on = a.key in s.focusAllow
                    HudButton({ onUpdate { it.toggleFocusAllow(a.key) } }, Modifier.height(34.dp).clip(RoundedCornerShape(11.dp)).background(if (on) picked() else t.line(.06f)).testTag("focusApp_${a.key}"), label = a.label(s)) {
                        HudText(a.label(s), Modifier.padding(horizontal = 12.dp), size = 8.sp, color = if (on) onPicked() else t.fg, spacing = 0.12.em, raw = true)
                    }
                }
            }
        }
    }
}

/** Each sort drawn small. */
@Composable
private fun SortArt(sort: Sort) {
    val t = LocalTokens.current
    when (sort) {
        Sort.AZ -> HudText("A→Z", size = 12.sp, display = true)
        Sort.ZA -> HudText("Z→A", size = 12.sp, display = true)
        Sort.USAGE -> Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom) { listOf(18, 12, 8).forEach { Box(Modifier.size(5.dp, it.dp).clip(RoundedCornerShape(2.dp)).background(t.fg)) } }
        Sort.SMART -> HudText("SMART", size = 10.sp, display = true)
        Sort.TYPE -> Column(verticalArrangement = Arrangement.spacedBy(3.dp)) { repeat(2) { Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) { repeat(2) { Box(Modifier.size(8.dp).clip(RoundedCornerShape(2.dp)).background(t.fg.copy(alpha = .8f))) } } } }
        Sort.CUSTOM -> HudText("≡", size = 16.sp)
    }
}

// ---------- 14 HIDDEN UNITS

/** HIDDEN UNITS: a little INDEX on top shows where hidden apps still turn up; hidden apps as tiles to bring back, or hide one from here. */
@Composable
fun ColumnScope.HiddenPage(s: Settings, apps: List<AppEntry>, onUpdate: Update) {
    val t = LocalTokens.current; val load = LocalAppIcon.current
    var query by remember { mutableStateOf("") }
    var adding by remember { mutableStateOf(false) }
    var find by remember { mutableStateOf("") }
    val flip = { key: String -> onUpdate { it.copy(hidden = if (key in it.hidden) it.hidden - key else it.hidden + key) } }
    val list = remember(apps, s, query) { visibleApps(apps, s, query, true, emptyMap(), focus = false).take(6) }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(t.line(.055f)).padding(14.dp, 12.dp).testTag("miniHidden"), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        TextBox(query, "SEARCH ${apps.size} APPS", "hiddenSearch") { query = it }
        list.forEach { a ->
            val hid = a.key in s.hidden
            Row(Modifier.fillMaxWidth().alpha(if (hid) .4f else 1f), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                AppIcon(a.key, s, { load(it, s) }, 26.dp)
                HudText(a.label(s), Modifier.weight(1f), size = 11.sp, spacing = 0.12.em, raw = true)
                if (hid) HudText("HIDDEN", size = 7.sp, color = t.dim, spacing = 0.2.em)
                HudButton({ flip(a.key) }, Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(t.line(if (hid) .14f else .06f)), label = (if (hid) "Unhide " else "Hide ") + a.label(s)) {
                    LineIcon(if (hid) Lucide.EYE_OFF else Lucide.EYE, size = 15.dp)
                }
            }
        }
        if (list.isEmpty()) HudText("NOTHING FOUND", Modifier.padding(vertical = Gap.M), size = 9.sp, color = t.dim, spacing = 0.2.em)
    }
    Caption(when {
        query.isNotBlank() -> if (s.hiddenSearch) "HIDDEN APPS ANSWER A SEARCH" else "SEARCH SKIPS HIDDEN APPS"
        s.listHidden -> "HIDDEN APPS SIT IN THE LIST, DIMMED"
        else -> "HIDDEN APPS STAY OUT OF THE LIST"
    } + " · TAP THE EYE TO HIDE", Modifier.align(Alignment.CenterHorizontally))
    val hidden = remember(apps, s.hidden) { apps.associateBy { it.key }.let { by -> s.hidden.mapNotNull { by[it] } } }
    Group("HIDDEN · ${hidden.size}") {
        SettingRow(if (hidden.isEmpty()) "NOTHING HIDDEN · HOLD AN APP › HIDE, OR TAP + HERE" else "TAP ONE TO BRING IT BACK · OR HOLD AN APP › HIDE") {
            (hidden.map { it as AppEntry? } + null).chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
                    row.forEach { a ->
                        val shape = RoundedCornerShape(16.dp)
                        val mod = Modifier.weight(1f).height(84.dp).clip(shape)
                        if (a == null) HudButton({ adding = !adding }, mod.dashedEdge(t.line(.3f), 16.dp).testTag("hideApp"), label = "Hide an app") {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Gap.S)) { LineIcon(Lucide.PLUS, size = 16.dp); HudText("HIDE AN APP", size = 7.sp, spacing = 0.14.em) }
                        } else HudButton({ flip(a.key) }, mod.background(t.line(.06f)).testTag("unhide_${a.label(s)}"), label = "Unhide ${a.label(s)}") {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Gap.S)) {
                                AppIcon(a.key, s, { load(it, s) }, 34.dp)
                                HudText(a.label(s), size = 7.sp, spacing = 0.12.em, maxLines = 1, raw = true)
                            }
                        }
                    }
                    repeat(3 - row.size) { Box(Modifier.weight(1f)) }
                }
            }
            if (adding) {
                TextBox(find, "SEARCH APPS TO HIDE", "hidePick") { find = it }
                if (find.isNotBlank()) apps.filter { it.key !in s.hidden && it.label(s).contains(find.trim(), ignoreCase = true) }.sortedBy { it.label(s) }.take(6).forEach { a ->
                    HudButton({ flip(a.key); find = ""; adding = false }, Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(12.dp)).background(t.line(.06f)), label = "Hide ${a.label(s)}") {
                        Row(Modifier.fillMaxSize().padding(horizontal = 12.dp), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                            AppIcon(a.key, s, { load(it, s) }, 24.dp)
                            HudText(a.label(s), Modifier.weight(1f), size = 10.sp, spacing = 0.12.em, raw = true)
                            LineIcon(Lucide.EYE_OFF, size = 14.dp)
                        }
                    }
                }
            }
            if (hidden.size > 1) HudButton({ onUpdate { it.copy(hidden = emptyList()) } }, Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(14.dp)).background(t.line(.08f)).testTag("unhideAll"), label = "Unhide all") {
                Row(horizontalArrangement = Arrangement.spacedBy(Gap.S), verticalAlignment = Alignment.CenterVertically) { LineIcon(Lucide.EYE, size = 14.dp); HudText("UNHIDE ALL ${hidden.size}", size = 10.sp, spacing = 0.2.em) }
            }
        }
    }
    Group("FINDING THEM") {
        SettingRow {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
                SwitchTile("FOUND BY SEARCH", s.hiddenSearch, Modifier.weight(1f), Lucide.SEARCH, height = 64.dp) { onUpdate { it.copy(hiddenSearch = !it.hiddenSearch) } }
                SwitchTile("DIMMED IN THE LIST", s.listHidden, Modifier.weight(1f), Lucide.LIST, height = 64.dp) { onUpdate { it.copy(listHidden = !it.listHidden) } }
            }
        }
    }
}

// ---------- 19 ACCESS

/** One permission: what it turns on, that thing drawn small, what it reads and what it never does. */
private class Perm(val name: String, val icon: String, val unlocks: String, val shows: String, val reads: String, val never: String, val on: Boolean, val grant: () -> Unit)

/** ACCESS: how many are on, then each one with the thing it turns on; tap a card for what it reads. */
@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun ColumnScope.AccessPage(access: Access, g: Grants) {
    val t = LocalTokens.current; val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    val groups = listOf(
        "THE BASICS" to listOf(
            Perm("HOME APP", Lucide.HOME, "MAKES SENTINEL YOUR HOME SCREEN", "HOME · SENTINEL", "WHICH APP OPENS ON HOME", "NOTHING ELSE", g.isHome, g.home),
            Perm("NOTIFICATION ACCESS", Lucide.BELL_DOT, "SIGNALS PANEL, COUNTS AND RED DOTS", "SIGNALS · 3 NEW", "WHO SENT WHAT, TO SHOW IT ON HOME", "NEVER SENDS IT ANYWHERE", access.notifications, g.notifications)),
        "READOUTS" to listOf(
            Perm("CALENDAR", Lucide.CALENDAR, "NEXT EVENT IN THE NEXT READOUT", "NEXT · 14:00 STAND-UP", "YOUR UPCOMING EVENTS", "NEVER CHANGES THEM", access.calendar, g.calendar),
            Perm("LOCATION", Lucide.PLACE, "WEATHER FOR WHERE YOU ARE", "ATMOS · 24° HERE", "A ROUGH AREA ONLY", "NOT NEEDED IF YOU TYPE A CITY IN ATMOS", access.location, g.location),
            Perm("MOBILE NETWORK", Lucide.PHONE, "5G / LTE IN THE NET READOUT", "NET · 5G", "THE KIND OF SIGNAL", "WITHOUT IT, MOBILE DATA SHOWS AS MOBILE", access.phone, g.phone),
            Perm("USAGE ACCESS", Lucide.DATA, "MOBILE DATA USED, IN THE DATA READOUT", "DATA · 1.2 GB", "HOW MUCH MOBILE DATA WAS USED", "NOTHING ELSE", access.usage, g.usage),
            Perm("PHYSICAL ACTIVITY", Lucide.STEPS, "THE STEPS READOUT", "STEPS · 6,412", "ANDROID'S STEP COUNTER", "KEPT ON THE PHONE", access.steps, g.steps),
            Perm("BLUETOOTH", Lucide.HEADPHONES, "THE DEVS READOUT", "DEVS · 84%", "WHICH PAIRED DEVICES ARE CONNECTED, AND THEIR BATTERY", "NEVER CONNECTS OR CHANGES THEM", access.bluetooth, g.bluetooth)),
        "EXTRAS" to listOf(
            Perm("SCREEN LOCK", Icons.LOCK, "THE LOCK GESTURE", "GESTURE › LOCK", "ONLY THE REQUEST TO LOCK", "AN ACCESSIBILITY SERVICE THAT READS NOTHING", access.lock, g.lock),
            Perm("MICROPHONE", Lucide.VISUALIZER, "THE LIVE VISUALIZER", "VISUALIZER · LIVE", "THE LEVELS OF THE MUSIC PLAYING", "RECORDS NOTHING", access.microphone, g.microphone),
            Perm("ALERTS", Lucide.BELL, "CHARGE ALERT AND RAIN SOON", "CHARGED TO 80%", "SENTINEL'S OWN QUIET NOTIFICATIONS", "NO ADS, NO NEWS", access.alerts, g.alerts),
            Perm("CONTACTS", Lucide.USER, "PEOPLE IN SEARCH", "SEARCH › PEOPLE", "NAMES AND NUMBERS, ONLY WHILE YOU SEARCH", "NEVER CHANGES OR SENDS THEM", access.contacts, g.contacts)),
    )
    val all = groups.flatMap { it.second }
    var open by remember { mutableStateOf<String?>(null) }
    val seek = remember { all.associate { it.name to BringIntoViewRequester() } }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(t.line(.055f)).padding(16.dp).testTag("accessCount"), verticalArrangement = Arrangement.spacedBy(Gap.M)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Gap.S), verticalAlignment = Alignment.Bottom) {
            HudText("${all.count { it.on }}", size = 50.sp, display = true)
            HudText("OF ${all.size} ON", Modifier.padding(bottom = 8.dp), size = 10.sp, color = t.dim, spacing = 0.2.em)
        }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp)) { all.forEach { Box(Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(3.dp)).background(if (it.on) t.fg else t.line(.12f))) } }
        val off = all.filterNot { it.on }
        if (off.isEmpty()) HudText("EVERYTHING IS ON", size = 9.sp, color = t.dim, spacing = 0.18.em)
        else FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            off.forEach { p -> Chip(p.name, p.icon, "Go to ${p.name}", tag = "need_${p.name}") { open = p.name; scope.launch { delay(60); seek[p.name]?.bringIntoView() } } }
        }
    }
    Caption("SKIP ANY YOU DON'T WANT · TAP A CARD TO SEE WHAT IT READS", Modifier.align(Alignment.CenterHorizontally))
    groups.forEach { (name, list) ->
        Group(name) {
            list.forEach { p ->
                SettingRow(modifier = Modifier.bringIntoViewRequester(seek.getValue(p.name)).testTag("perm_${p.name}")) {
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                        HudButton({ open = if (open == p.name) null else p.name }, Modifier.weight(1f), label = p.name) {
                            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                                Box(Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(if (p.on) t.fg else t.line(.08f)), Alignment.Center) { LineIcon(p.icon, size = 17.dp, color = if (p.on) t.bg else t.fg) }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    HudText(p.name, size = 10.sp, spacing = 0.2.em, maxLines = 2)
                                    HudText(p.unlocks, size = 8.sp, color = t.dim, spacing = 0.08.em, maxLines = 2)
                                }
                            }
                        }
                        if (p.on) Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { LineIcon(Icons.CHECK, size = 12.dp, color = t.dim); HudText("ON", size = 8.sp, color = t.dim, spacing = 0.16.em) }
                        else HudButton(p.grant, Modifier.height(34.dp).clip(RoundedCornerShape(12.dp)).background(t.fg).testTag("grant_${p.name}"), label = "Grant ${p.name}") {
                            HudText("GRANT", Modifier.padding(horizontal = 14.dp), size = 9.sp, color = t.bg, spacing = 0.18.em)
                        }
                    }
                    Row(Modifier.padding(start = 52.dp).height(26.dp).clip(RoundedCornerShape(9.dp)).background(t.line(.07f)).alpha(if (p.on) 1f else .45f).padding(horizontal = 10.dp),
                        Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                        if (p.on) Box(Modifier.size(5.dp).background(LocalAccent.current)) else LineIcon(Icons.LOCK, size = 10.dp)
                        HudText(p.shows, size = 8.sp, spacing = 0.16.em)
                    }
                    if (open == p.name) Column(Modifier.padding(start = 52.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        HudText("READS · ${p.reads}", size = 9.sp, color = t.soft, spacing = 0.1.em, maxLines = 3)
                        HudText("NEVER · ${p.never}", size = 9.sp, color = t.soft, spacing = 0.1.em, maxLines = 3)
                        if (p.on) HudButton({ ctx.startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", ctx.packageName, null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) },
                            Modifier.fillMaxWidth().height(40.dp).clip(RoundedCornerShape(12.dp)).background(t.line(.08f)), label = "Manage ${p.name} in Android") {
                            Row(horizontalArrangement = Arrangement.spacedBy(Gap.S), verticalAlignment = Alignment.CenterVertically) { HudText("MANAGE IN ANDROID", size = 9.sp, spacing = 0.2.em); LineIcon(Lucide.CHEVRON_RIGHT, size = 12.dp) }
                        }
                    }
                }
            }
        }
    }
    Row(Modifier.fillMaxWidth().dashedEdge(t.line(.25f), 16.dp).padding(14.dp), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
        LineIcon(Lucide.SHIELD, size = 16.dp)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            HudText("GREYED OUT IN ANDROID?", size = 10.sp, spacing = 0.2.em)
            HudText("APP INFO › ⋮ › ALLOW RESTRICTED SETTINGS, THEN TRY AGAIN", size = 8.sp, color = t.dim, spacing = 0.08.em, maxLines = 3)
        }
    }
}
