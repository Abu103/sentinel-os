package dev.tachyon.sentinel.ui.settings

import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import dev.tachyon.sentinel.data.MediaMode
import dev.tachyon.sentinel.data.NewVizStyles
import dev.tachyon.sentinel.data.PlayerLook
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.Track
import dev.tachyon.sentinel.data.VizColor
import dev.tachyon.sentinel.data.VizGain
import dev.tachyon.sentinel.data.VizSource
import dev.tachyon.sentinel.data.VizStyle
import dev.tachyon.sentinel.data.round
import dev.tachyon.sentinel.ui.AdaptivePage
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.brackets
import dev.tachyon.sentinel.ui.home.PlayerBody
import dev.tachyon.sentinel.ui.home.Viz
import dev.tachyon.sentinel.ui.sheets.Update
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalMotion
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.motion
import kotlinx.coroutines.launch
import kotlin.math.abs

/** Player looks new in 1.3, tagged in the picker. */
private val fresh = setOf(PlayerLook.VINYL, PlayerLook.TAPE, PlayerLook.ORBIT, PlayerLook.TILES)
private val CardW = 160.dp
private val CardH = 346.dp

/**
 * VISUALIZER as its own page, laid out like WALLPAPER: every player look as a live phone-shaped card on a rail, playing a
 * demo track with your visualizer in it. The middle card grows, a tap picks one, APPLY sets it. The style rail and the
 * options under it change every card at once; the square button pauses the demo.
 */
@Composable
fun VisualizerPicker(s: Settings, onUpdate: Update, micGranted: Boolean, askMic: () -> Unit, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val t = LocalTokens.current; val accent = LocalAccent.current
    val art = remember(accent) { demoArt(accent.toArgb()) }
    var playing by remember { mutableStateOf(true) }
    val demo = remember(art) { Track("Low Orbit", "Halcyon 9", art, playing = true, app = "Music", duration = 254_000, position = 83_000, updatedAt = SystemClock.elapsedRealtime()) }
    val looks = PlayerLook.entries
    var pick by remember { mutableStateOf(s.playerLook) }
    val rail = rememberLazyListState(looks.indexOf(s.playerLook))
    val middle by remember { derivedStateOf {
        val info = rail.layoutInfo; val center = (info.viewportStartOffset + info.viewportEndOffset) / 2
        info.visibleItemsInfo.minByOrNull { abs(it.offset + it.size / 2 - center) }?.index ?: 0
    } }
    val scope = rememberCoroutineScope()
    AdaptivePage(t.bg, paneTag = "visualizerPane") { _ ->
        Row(Modifier.fillMaxWidth().padding(Gap.Page, Gap.L), Arrangement.spacedBy(Gap.L), Alignment.CenterVertically) {
            HudButton(onClose, Modifier.size(44.dp).brackets(t.fg), label = "Back to settings") { LineIcon(Icons.LEFT) }
            Column(verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
                HudText("VISUALIZER", size = 18.sp, display = true, spacing = 0.08.em)
                Caption("${looks.size} PLAYERS · ${VizStyle.entries.size} STYLES · ${s.playerLook.name} IN USE")
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            // a paused demo freezes every player and visualizer on the page, the same way MOTION off does
            CompositionLocalProvider(LocalMotion provides (LocalMotion.current && playing)) {
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val side = (maxWidth - CardW) / 2
                    LazyRow(Modifier.fillMaxWidth().testTag("playerRail"), rail, PaddingValues(horizontal = side, vertical = Gap.M), horizontalArrangement = Arrangement.spacedBy(Gap.M),
                        flingBehavior = rememberSnapFlingBehavior(rail, SnapPosition.Center)) {
                        itemsIndexed(looks) { i, look ->
                            val near = i == middle
                            val scale by animateFloatAsState(if (near) 1f else .9f, motion(), label = "card")
                            Column(Modifier.width(CardW).graphicsLayer { scaleX = scale; scaleY = scale; alpha = if (near) 1f else .55f },
                                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Gap.S)) {
                                // NEW over the 1.3 looks in the accent, like REACTIVE over the wallpapers; CLASSIC is also what video gets
                                Box(Modifier.height(22.dp), Alignment.Center) {
                                    if (look in fresh) Tag("NEW", accent) else if (look == PlayerLook.CLASSIC) Tag("VIDEO APPS TOO", t.dim)
                                }
                                val shape = RoundedCornerShape(16.dp); val on = look == pick
                                Box(Modifier.size(CardW, CardH).clip(shape).background(t.panel).border(if (on) 2.dp else 1.dp, if (on) t.fg else t.line(.18f), shape)) {
                                    val k = CardW / 360.dp
                                    // the real player at phone size, scaled down to the card
                                    Box(Modifier.requiredSize(360.dp, 780.dp).graphicsLayer { scaleX = k; scaleY = k }.clearAndSetSemantics { }) {
                                        Column(Modifier.fillMaxSize().padding(start = Gap.Page, end = Gap.Page, top = Gap.L, bottom = Gap.Xl), Arrangement.spacedBy(Gap.L, Alignment.Bottom)) {
                                            PlayerBody(demo, false, {}, {}, {}, s.copy(playerLook = look), preview = true)
                                        }
                                    }
                                    HudButton({ pick = look; scope.launch { rail.animateScrollToItem(i) } }, Modifier.fillMaxSize().testTag("player_${look.name}"), label = "${look.name} player") { }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(Gap.S)) {
                                    HudText(look.name, size = 11.sp, spacing = 0.25.em)
                                    if (look == s.playerLook) HudText("IN USE", size = 11.sp, color = t.dim, spacing = 0.2.em)
                                }
                            }
                        }
                    }
                }
                // one mark per card, the middle one long
                Row(Modifier.fillMaxWidth().padding(vertical = Gap.S), Arrangement.spacedBy(Gap.Xs, Alignment.CenterHorizontally)) {
                    looks.indices.forEach { i -> Box(Modifier.size(if (i == middle) 12.dp else 4.dp, 4.dp).background(if (i == middle) t.fg else t.line(.25f))) }
                }
                Box(Modifier.fillMaxWidth(), Alignment.Center) {
                    Caption(if (s.viz) "${s.vizStyle.name} · ${if (s.vizSource == VizSource.LIVE) "LIVE AUDIO" else "DEMO BEAT"}" else "VISUALIZER OFF · PLAIN BARS")
                }
                Column(Modifier.padding(horizontal = Gap.Page, vertical = Gap.M), verticalArrangement = Arrangement.spacedBy(Gap.L)) {
                    if (s.media == MediaMode.OFF) Note("THE MEDIA PLAYER IS OFF IN HOME (09) · TURN IT ON TO SEE THIS WHILE MUSIC PLAYS")
                    ToggleRow("SHOW · THE MUSIC MOVES IN THE PLAYER", s.viz) { v -> onUpdate { it.copy(viz = v) } }
                    if (s.viz) StyleRail(s, onUpdate)
                }
            }
            if (s.viz) Column(Modifier.padding(horizontal = Gap.Page, vertical = Gap.M), verticalArrangement = Arrangement.spacedBy(Gap.L)) {
                OptionGroup("SOURCE", choices(s.vizSource, VizSource.BEAT to "BEAT", VizSource.LIVE to "LIVE AUDIO") { v ->
                    if (v == VizSource.LIVE && !micGranted) askMic()
                    onUpdate { it.copy(vizSource = v) }
                }, 2, hint = when {
                    s.vizSource == VizSource.BEAT -> "FOLLOWS THE SONG'S TEMPO · NO MIC NEEDED"
                    micGranted -> "REACTS TO THE SOUND ITSELF"
                    else -> "LIVE NEEDS MICROPHONE ACCESS (20) · UNTIL THEN IT FOLLOWS THE BEAT"
                })
                // like DIM and BLUR on WALLPAPER; the beat has no sensitivity, so it dims
                Pair2({ OptionGroup("BARS", choices(s.vizBands, 12 to "12", 24 to "24", 48 to "48") { v -> onUpdate { it.copy(vizBands = v) } }, 3, it) },
                    { OptionGroup("SENSITIVITY", choices(s.vizGain, VizGain.LOW to "LOW", VizGain.MID to "MID", VizGain.HIGH to "HIGH") { v -> onUpdate { it.copy(vizGain = v) } }, 3,
                        it.alpha(if (s.vizSource == VizSource.LIVE) 1f else .4f)) })
                if (s.vizSource == VizSource.BEAT) Note("SENSITIVITY IS FOR LIVE AUDIO ONLY")
                ColorTiles(s, onUpdate)
            }
        }
        val inUse = pick == s.playerLook
        Row(Modifier.fillMaxWidth().padding(Gap.Page, Gap.M), Arrangement.spacedBy(Gap.S)) {
            HudButton({ onUpdate { it.copy(playerLook = pick) } }, Modifier.weight(1f).height(48.dp)
                .then(if (inUse) Modifier.border(1.dp, t.line(.2f)) else Modifier.background(t.fg)).testTag("vizApply")) {
                HudText(if (inUse) "IN USE · ${pick.name}" else "APPLY ${pick.name}", color = if (inUse) t.soft else t.bg, spacing = 0.2.em)
            }
            HudButton({ playing = !playing }, Modifier.size(48.dp).border(1.dp, t.line(.35f)).testTag("vizPlay"), label = if (playing) "Pause the demo" else "Play the demo") {
                LineIcon(if (playing) Icons.PAUSE else Icons.PLAY, size = 18.dp, fill = true)
            }
        }
    }
}

/** A small outlined label over a card, with a dot, in [color]. */
@Composable
private fun Tag(text: String, color: Color) =
    Row(Modifier.border(1.dp, color, RoundedCornerShape(11.dp)).padding(horizontal = Gap.S, vertical = 3.dp), Arrangement.spacedBy(5.dp), Alignment.CenterVertically) {
        Box(Modifier.size(5.dp).background(color, CircleShape))
        HudText(text, size = 9.sp, color = color, spacing = 0.25.em)
    }

/** STYLE: every style as a small tile drawing itself on the demo beat; a tap picks it. */
@Composable
private fun StyleRail(s: Settings, onUpdate: Update) {
    val accent = LocalAccent.current
    Column(verticalArrangement = Arrangement.spacedBy(Gap.S)) {
        GroupLabel("STYLE")
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).testTag("styleRail"), Arrangement.spacedBy(Gap.S)) {
            VizStyle.entries.forEach { style ->
                LiftTile(style.name, s.vizStyle == style, { onUpdate { it.copy(vizStyle = style) } }, Modifier.width(76.dp), height = 60.dp, tag = "viz_${style.name}") {
                    Viz(s.copy(vizStyle = style), playing = true, Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 12.dp), preview = true, bands = if (style.round) 16 else 9)
                    if (style in NewVizStyles) HudText("NEW", Modifier.align(Alignment.TopEnd).padding(4.dp).background(accent, RoundedCornerShape(4.dp)).padding(horizontal = 3.dp, vertical = 1.dp),
                        size = 6.sp, color = Color.White, spacing = 0.2.em)
                }
            }
        }
    }
}

/** COLOR as swatches: the accent, the text color, or text fading into the accent. */
@Composable
private fun ColorTiles(s: Settings, onUpdate: Update) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    Column(verticalArrangement = Arrangement.spacedBy(Gap.S)) {
        GroupLabel("COLOR")
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
            for ((c, name) in listOf(VizColor.ACCENT to "ACCENT", VizColor.TEXT to "TEXT", VizColor.DUAL to "BOTH")) {
                LiftTile(name, s.vizColor == c, { onUpdate { it.copy(vizColor = c) } }, Modifier.weight(1f), height = 44.dp, tag = "vizColor_${c.name}") {
                    Box(Modifier.fillMaxSize().padding(6.dp).clip(RoundedCornerShape(10.dp)).background(when (c) {
                        VizColor.ACCENT -> Brush.linearGradient(listOf(accent, accent))
                        VizColor.TEXT -> Brush.linearGradient(listOf(t.fg, t.fg))
                        VizColor.DUAL -> Brush.horizontalGradient(listOf(t.fg, accent))
                    }))
                }
            }
        }
    }
}

/** Stand-in album art for the previews: soft rings around a glow, in the accent. */
private fun demoArt(accent: Int): Bitmap {
    val n = 360f; val bmp = Bitmap.createBitmap(360, 360, Bitmap.Config.ARGB_8888); val c = android.graphics.Canvas(bmp)
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    p.shader = LinearGradient(0f, 0f, n, n, ColorUtils.blendARGB(accent, Color.Black.toArgb(), .72f), ColorUtils.blendARGB(accent, Color.Black.toArgb(), .93f), Shader.TileMode.CLAMP)
    c.drawRect(0f, 0f, n, n, p); p.shader = null
    p.style = Paint.Style.STROKE; p.strokeWidth = 2f
    for (k in 0 until 5) { p.color = ColorUtils.setAlphaComponent(accent, 30 + k * 18); c.drawCircle(n * .64f, n * .4f, n * (.5f - k * .08f), p) }
    p.style = Paint.Style.FILL
    p.shader = RadialGradient(n * .64f, n * .4f, n * .22f, accent, ColorUtils.setAlphaComponent(accent, 0), Shader.TileMode.CLAMP)
    c.drawCircle(n * .64f, n * .4f, n * .22f, p)
    return bmp
}
