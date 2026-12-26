package dev.tachyon.sentinel.ui.settings

import androidx.compose.ui.graphics.Color
import dev.tachyon.sentinel.ui.AdaptivePage
import dev.tachyon.sentinel.ui.Lucide
import dev.tachyon.sentinel.data.PhotoPattern
import android.app.WallpaperManager
import androidx.activity.compose.BackHandler
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import dev.tachyon.sentinel.ui.TintedWallpapers
import dev.tachyon.sentinel.ui.setAndroidWallpaper
import dev.tachyon.sentinel.ui.systemBackdrop
import dev.tachyon.sentinel.ui.androidLook
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import dev.tachyon.sentinel.ui.ReactiveWallpapers
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Backdrop
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.Wallpaper
import dev.tachyon.sentinel.ui.Backdrop as BackdropView
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.brackets
import dev.tachyon.sentinel.ui.sheets.Update
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.motion
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.abs

/** Wallpapers new in 1.2, tagged in the picker. */
private val fresh = dev.tachyon.sentinel.ui.NewWallpapers
private val CardW = 160.dp
private val CardH = 346.dp

/**
 * WALLPAPER as its own page: phone-shaped previews with the clock and dock on top, swiped sideways like a phone's wallpaper
 * picker. The middle one grows, a tap picks one, APPLY sets it. DIM, BLUR and BACKDROP change every preview live.
 */
@Composable
fun WallpaperPicker(s: Settings, onUpdate: Update, onUpload: () -> Unit, image: File?, imageName: String?, onDelete: () -> Unit = {}, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val t = LocalTokens.current; val accent = LocalAccent.current
    // the upload card first, then every pattern, then your own image once there is one
    val walls = remember(imageName) { listOf<Wallpaper?>(null) + Wallpaper.entries.filter { it != Wallpaper.CUSTOM || imageName != null } }
    var pick by remember { mutableStateOf(s.wallpaper) }
    val rail = rememberLazyListState(walls.indexOf(s.wallpaper).coerceAtLeast(0))
    val middle by remember { derivedStateOf {
        val info = rail.layoutInfo; val center = (info.viewportStartOffset + info.viewportEndOffset) / 2
        info.visibleItemsInfo.minByOrNull { abs(it.offset + it.size / 2 - center) }?.index ?: 0
    } }
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current; val density = LocalDensity.current
    var lockNote by remember { mutableStateOf<String?>(null) }
    // your own image goes on a second tap, so one stray tap never loses it; moving along the rail forgets the first
    var sure by remember { mutableStateOf(false) }
    LaunchedEffect(middle) { sure = false }
    LaunchedEffect(imageName) { if (imageName == null && pick == Wallpaper.CUSTOM) pick = s.wallpaper.takeIf { it != Wallpaper.CUSTOM } ?: Wallpaper.NONE }
    val look = androidLook(s)
    fun applyToLock() {
        val w = pick; val m = ctx.resources.displayMetrics
        lockNote = "SETTING THE LOCK SCREEN…"
        scope.launch {
            val done = withContext(Dispatchers.Default) {
                runCatching { setAndroidWallpaper(ctx, systemBackdrop(s.copy(wallpaper = w), look, image, m.widthPixels, m.heightPixels, density), WallpaperManager.FLAG_LOCK) }.isSuccess
            }
            lockNote = if (done) "ON THE LOCK SCREEN // ${w.name}" else "COULD NOT SET THE LOCK SCREEN"
        }
    }
    AdaptivePage(t.bg, paneTag = "wallpaperPane") { _ ->
        Row(Modifier.fillMaxWidth().padding(Gap.Page, Gap.L), Arrangement.spacedBy(Gap.L), Alignment.CenterVertically) {
            HudButton(onClose, Modifier.size(44.dp).brackets(t.fg), label = "Back to settings") { LineIcon(Icons.LEFT) }
            Column(verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
                HudText("WALLPAPER", size = 18.sp, display = true, spacing = 0.08.em)
                Caption("${Wallpaper.entries.size - 1} PATTERNS · ${s.wallpaper.name} IN USE")
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val side = (maxWidth - CardW) / 2
                LazyRow(Modifier.fillMaxWidth().testTag("wallRail"), rail, PaddingValues(horizontal = side, vertical = Gap.M), horizontalArrangement = Arrangement.spacedBy(Gap.M),
                    flingBehavior = rememberSnapFlingBehavior(rail, SnapPosition.Center)) {
                    itemsIndexed(walls) { i, w ->
                        val near = i == middle
                        val scale by animateFloatAsState(if (near) 1f else .9f, motion(), label = "card")
                        Column(Modifier.width(CardW).graphicsLayer { scaleX = scale; scaleY = scale; alpha = if (near) 1f else .55f },
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Gap.S)) {
                            val shape = RoundedCornerShape(16.dp)
                            // REACTIVE sits above every wallpaper that moves with the music, in the accent
                            Box(Modifier.height(22.dp), Alignment.Center) {
                                if (w in ReactiveWallpapers) Row(Modifier.border(1.dp, accent, RoundedCornerShape(11.dp)).padding(horizontal = Gap.S, vertical = 3.dp).testTag("reactive"),
                                    Arrangement.spacedBy(5.dp), Alignment.CenterVertically) {
                                    Box(Modifier.size(5.dp).background(accent, CircleShape))
                                    HudText("REACTIVE", size = 9.sp, color = accent, spacing = 0.25.em)
                                }
                            }
                            HudButton({
                                if (w == null) onUpload() else pick = w
                                scope.launch { rail.animateScrollToItem(i) }
                            }, Modifier.size(CardW, CardH).clip(shape).border(if (w != null && w == pick) 2.dp else 1.dp, if (w != null && w == pick) t.fg else t.line(.18f), shape).testTag("wall_${w?.name ?: "UPLOAD"}"),
                                label = w?.name ?: "Upload your image") {
                                if (w == null) Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Gap.S)) {
                                    LineIcon(Icons.UPLOAD, size = 22.dp, color = t.dim); Caption("YOUR IMAGE")
                                } else {
                                    BackdropView(s.copy(wallpaper = w), image, 0)
                                    MiniHome(s)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(Gap.S), verticalAlignment = Alignment.CenterVertically) {
                                HudText(w?.name ?: "UPLOAD", size = 11.sp, spacing = 0.25.em)
                                if (w in fresh) HudText("NEW", size = 11.sp, color = accent, spacing = 0.2.em)
                                if (w == Wallpaper.CUSTOM) HudButton({ if (sure) { sure = false; onDelete() } else sure = true },
                                    Modifier.height(32.dp).clip(RoundedCornerShape(10.dp)).background(if (sure) accent else t.line(.08f)).testTag("wallDelete"), label = "Delete your image") {
                                    Row(Modifier.padding(horizontal = 10.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                                        LineIcon(Lucide.TRASH, size = 13.dp, color = if (sure) Color.White else t.dim)
                                        if (sure) HudText("TAP AGAIN", size = 8.sp, color = Color.White, spacing = 0.2.em)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            // one mark per card, the middle one long
            Row(Modifier.fillMaxWidth().padding(vertical = Gap.S), Arrangement.spacedBy(Gap.Xs, Alignment.CenterHorizontally)) {
                walls.indices.forEach { i -> Box(Modifier.size(if (i == middle) 12.dp else 4.dp, 4.dp).background(if (i == middle) t.fg else t.line(.25f))) }
            }
            Column(Modifier.padding(horizontal = Gap.Page, vertical = Gap.M), verticalArrangement = Arrangement.spacedBy(Gap.L)) {
                Pair2({ OptionGroup("DIM", choices(s.wpDim, 0f to "0%", .4f to "40%", .7f to "70%") { v -> onUpdate { it.copy(wpDim = v) } }, 3, it) },
                    { OptionGroup("BLUR", choices(s.wpBlur, 0 to "OFF", 4 to "SOFT", 12 to "HEAVY") { v -> onUpdate { it.copy(wpBlur = v) } }, 3, it) })
                if (pick == Wallpaper.CUSTOM) OptionGroup("PHOTO AS · REDRAWN IN YOUR INK", choices(s.wpPattern, PhotoPattern.OFF to "PHOTO", PhotoPattern.DOTS to "DOTS",
                    PhotoPattern.LINES to "LINES", PhotoPattern.DITHER to "DITHER") { v -> onUpdate { it.copy(wpPattern = v) } }, 4, Modifier.testTag("photoPattern"))
                if (pick != Wallpaper.NONE && pick != Wallpaper.CUSTOM)
                    ToggleRow("ACCENT · ${pick.name}", s.wpAccent, hint = if (pick in TintedWallpapers) "ONE PART IN THE ACCENT" else "DRAWN IN THE ACCENT") { v -> onUpdate { it.copy(wpAccent = v) } }
                ToggleRow("REACT TO MUSIC · THE NEW WALLPAPERS MOVE WITH IT", s.wpReact) { v -> onUpdate { it.copy(wpReact = v) } }
                ToggleRow("ALBUM ART · THE SONG'S COVER WHILE IT PLAYS", s.wpArt) { v -> onUpdate { it.copy(wpArt = v) } }
                OptionGroup("ANDROID HOME SCREEN", choices(s.wpSystem, true to "SAME WALLPAPER", false to "LAUNCHER ONLY") { v -> onUpdate { it.copy(wpSystem = v) } }, 2,
                    Modifier.testTag("wallSystem"))
                OptionGroup("BACKDROP · OVER THE WALLPAPER", choices(s.backdrop, Backdrop.DOTS to "DOTS", Backdrop.LINES to "LINES", Backdrop.OFF to "OFF") { v -> onUpdate { it.copy(backdrop = v) } }, 3)
            }
        }
        val inUse = pick == s.wallpaper
        lockNote?.let { Note(it, Modifier.padding(horizontal = Gap.Page)) }
        Row(Modifier.fillMaxWidth().padding(Gap.Page, Gap.M), Arrangement.spacedBy(Gap.S)) {
            HudButton({ onUpdate { it.copy(wallpaper = pick, wpApplied = System.currentTimeMillis()) } }, Modifier.weight(1f).height(48.dp)
                .then(if (inUse) Modifier.border(1.dp, t.line(.2f)) else Modifier.background(t.fg)).testTag("wallApply")) {
                HudText(if (inUse) "IN USE · APPLY AGAIN" else "APPLY ${pick.name}", color = if (inUse) t.soft else t.bg, spacing = 0.2.em)
            }
            // the same picture, with its dim and grid, on the lock screen too
            HudButton(::applyToLock, Modifier.size(48.dp).border(1.dp, t.line(.35f)).testTag("wallLock"), label = "Apply to the lock screen") { LineIcon(Icons.LOCK, size = 18.dp) }
        }
    }
    // a new image lands as CUSTOM: pick it too, so APPLY doesn't undo it
    LaunchedEffect(s.wallpaper) { if (s.wallpaper == Wallpaper.CUSTOM) pick = Wallpaper.CUSTOM }
}

/** A small home screen drawn over each preview, so a pattern is judged with the clock and dock on it. */
@Composable
private fun MiniHome(s: Settings) {
    val t = LocalTokens.current
    Column(Modifier.fillMaxSize().padding(start = Gap.M, end = Gap.M, top = 20.dp, bottom = Gap.M)) {
        HudText("UNIT // ${s.unitId}", size = 6.sp, display = true, spacing = 0.08.em)
        Box(Modifier.fillMaxWidth().padding(top = 48.dp), Alignment.Center) { HudText("19:28", size = 30.sp, display = true, spacing = 0.em) }
        Box(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.Xs)) {
            repeat(5) { Box(Modifier.weight(1f).height(26.dp).background(t.bg.copy(alpha = .5f)).border(1.dp, t.line(.22f))) }
        }
    }
}
