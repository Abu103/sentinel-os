package dev.tachyon.sentinel.ui

import dev.tachyon.sentinel.data.patternize
import dev.tachyon.sentinel.data.PhotoPattern
import kotlin.random.Random
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.math.sin
import kotlin.math.cos
import dev.tachyon.sentinel.ui.theme.LocalAccent
import androidx.compose.ui.graphics.Path
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.remember
import android.app.WallpaperManager
import android.content.Context
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.delay
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.toArgb
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import dev.tachyon.sentinel.data.Backdrop
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.Wallpaper
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.Tokens
import dev.tachyon.sentinel.ui.theme.isNight
import dev.tachyon.sentinel.ui.theme.tokensFor
import dev.tachyon.sentinel.ui.theme.effectiveAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import androidx.compose.runtime.State
import dev.tachyon.sentinel.ui.theme.LocalMotion

/**
 * Background color, wallpaper (pattern or image, dimmed and blurred), then the dotted or lined grid.
 * With REACT TO MUSIC on and a song [playing], each wallpaper moves its own part with the music.
 */
@Composable
fun Backdrop(s: Settings, image: File?, version: Int, modifier: Modifier = Modifier, playing: Boolean = false, art: Bitmap? = null) {
    val accent = LocalAccent.current; val look = LocalTokens.current; val t = inked(s, look, accent)
    val bitmap by produceState<ImageBitmap?>(null, image, version, s.wallpaper, s.wpPattern, t, accent) {
        value = if (s.wallpaper == Wallpaper.CUSTOM && image != null) withContext(Dispatchers.IO) { decode(image, s.wpPattern, t.ink.toArgb(), t.bg.toArgb()) } else null
    }
    Box(modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) { drawRect(t.bg) }
        val blurred = if (s.wpBlur > 0) Modifier.fillMaxSize().blur(s.wpBlur.dp) else Modifier.fillMaxSize()
        // ALBUM ART: the cover of what is playing takes over, softened so the home stays readable
        val cover = remember(art) { art?.asImageBitmap() }.takeIf { s.wpArt && playing }
        val shown = cover ?: bitmap
        when {
            shown != null -> Image(shown, null, if (cover != null) Modifier.fillMaxSize().blur(maxOf(s.wpBlur, 24).dp) else blurred, contentScale = ContentScale.Crop)
            // detailed patterns are painted once into a bitmap, not on every frame
            s.wallpaper in PaintedWallpapers -> Spacer(remember(s.wallpaper, t, accent, s.wpBlur, s.wpAccent) { blurred.drawWithCache {
                val bmp = Bitmap.createBitmap(size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
                paintWallpaper(s.wallpaper, android.graphics.Canvas(bmp), bmp.width, bmp.height, t.ink.toArgb(), t.bg.toArgb(), accent.toArgb(), s.wpAccent)
                val image = bmp.asImageBitmap()
                onDrawBehind { drawImage(image) }
            } })
            s.wallpaper != Wallpaper.NONE && s.wallpaper != Wallpaper.CUSTOM -> Canvas(blurred) { pattern(s.wallpaper, t, accent) }
        }
        // REACT TO MUSIC: each wallpaper moves its own part on a layer of its own, so a beat redraws only that layer
        if (s.wpReact && playing && LocalMotion.current && s.wallpaper in ReactiveWallpapers) {
            val (beat, tick) = rememberBeat(true)
            // never blurred: a blur here would run on the whole screen every frame of the music
            Canvas(Modifier.fillMaxSize()) { tick.value; wallpaperMusic(s.wallpaper, beat, t.ink, t.bg, accent, s.wpAccent) }
        }
        Canvas(Modifier.fillMaxSize()) {
            if (cover != null) drawRect(t.bg.copy(alpha = maxOf(s.wpDim, .55f)))
            else if (s.wallpaper != Wallpaper.NONE) drawRect(t.bg.copy(alpha = s.wpDim))
            grid(s.backdrop, look)
        }
    }
}

/** The colors for Android's own home and lock screens: the launcher's palette and accent, but never night mode's red. */
@Composable
fun androidLook(s: Settings): Pair<Tokens, Color> =
    if (isNight(s, java.time.LocalTime.now().hour)) tokensFor(s, light = false) to effectiveAccent(s, light = false) else LocalTokens.current to LocalAccent.current

/** The wallpaper for Android's own home and lock screens, in [look]: the launcher's picture, dim and grid, in its palette. */
fun systemBackdrop(s: Settings, look: Pair<Tokens, Color>, image: File?, width: Int, height: Int, density: Density): Bitmap =
    renderBackdrop(s, look.first, look.second, image, width, height, density)

/**
 * Hands [bmp] to Android as its home or lock wallpaper ([which]). Sent as a JPEG: setBitmap packs a full-screen PNG first,
 * which takes a second or two on a phone.
 */
fun setAndroidWallpaper(ctx: Context, bmp: Bitmap, which: Int) {
    val jpeg = ByteArrayOutputStream().also { bmp.compress(Bitmap.CompressFormat.JPEG, 95, it) }.toByteArray()
    bmp.recycle()
    WallpaperManager.getInstance(ctx).setStream(ByteArrayInputStream(jpeg), null, true, which)
}

/**
 * Puts the launcher's wallpaper on Android's own home screen each time APPLY is tapped (and once after an update), unless LAUNCHER ONLY is picked.
 * Waits a moment after the last change, and never sets the same picture twice, so Android doesn't redo its colors for nothing.
 */
@Composable
fun SyncSystemWallpaper(s: Settings, image: File?) {
    if (!s.wpSystem || s.wallpaper == Wallpaper.NONE) return
    val ctx = LocalContext.current; val density = LocalDensity.current; val look = androidLook(s)
    val m = ctx.resources.displayMetrics
    // only APPLY sends it: changing the accent, dim or grid shows in the launcher at once and on Android's home screen when applied again
    val key = listOf(s.wpApplied, m.widthPixels, m.heightPixels).joinToString("|")
    LaunchedEffect(key) {
        val prefs = ctx.getSharedPreferences("wallpaper", Context.MODE_PRIVATE)
        if (prefs.getString("system", null) == key) return@LaunchedEffect
        delay(300)
        val done = withContext(Dispatchers.Default) {
            runCatching { setAndroidWallpaper(ctx, systemBackdrop(s, look, image, m.widthPixels, m.heightPixels, density), WallpaperManager.FLAG_SYSTEM) }.isSuccess
        }
        if (done) prefs.edit().putString("system", key).apply()
    }
}

/**
 * The wallpaper as one picture of [width] × [height] px, as home draws it (pattern or image, dim, grid), for the lock screen.
 * Blur stays a home-screen effect. Runs off the main thread.
 */
fun renderBackdrop(s: Settings, look: Tokens, accent: Color, image: File?, width: Int, height: Int, density: Density): Bitmap {
    val t = inked(s, look, accent)
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bmp)
    canvas.drawColor(t.bg.toArgb())
    val photo = if (s.wallpaper == Wallpaper.CUSTOM) image?.let { decode(it, s.wpPattern, t.ink.toArgb(), t.bg.toArgb()) } else null
    if (photo != null) {
        // cover the screen, like ContentScale.Crop
        val k = maxOf(width / photo.width.toFloat(), height / photo.height.toFloat())
        val w = photo.width * k; val h = photo.height * k
        canvas.drawBitmap(photo.asAndroidBitmap(), null, android.graphics.RectF((width - w) / 2, (height - h) / 2, (width + w) / 2, (height + h) / 2), android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))
    } else if (s.wallpaper in PaintedWallpapers) paintWallpaper(s.wallpaper, canvas, width, height, t.ink.toArgb(), t.bg.toArgb(), accent.toArgb(), s.wpAccent)
    CanvasDrawScope().draw(density, LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(canvas), Size(width.toFloat(), height.toFloat())) {
        if (photo == null && s.wallpaper !in PaintedWallpapers && s.wallpaper != Wallpaper.NONE) pattern(s.wallpaper, t, accent)
        if (s.wallpaper != Wallpaper.NONE) drawRect(t.bg.copy(alpha = s.wpDim))
        grid(s.backdrop, look)
    }
    return bmp
}

/**
 * With ACCENT on, the wallpapers that have no accent part of their own (all but the four in [TintedWallpapers]) draw in the accent:
 * their ink becomes the accent, so every palette's color reaches them too.
 */
fun inked(s: Settings, t: Tokens, accent: Color) =
    if (s.wpAccent && s.wallpaper !in TintedWallpapers && s.wallpaper != Wallpaper.CUSTOM) t.copy(ink = accent) else t

/** The CUSTOM photo, at most about 1440 px wide, redrawn as [pattern] in [ink] on [bg] when that is on. */
private fun decode(f: File, pattern: PhotoPattern = PhotoPattern.OFF, ink: Int = 0, bg: Int = 0): ImageBitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }.also { BitmapFactory.decodeFile(f.path, it) }
    var sample = 1
    while (bounds.outWidth / (sample * 2) >= 1440) sample *= 2
    val bmp = BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
    if (pattern == PhotoPattern.OFF) return bmp.asImageBitmap()
    val w = bmp.width; val h = bmp.height; val px = IntArray(w * h).also { bmp.getPixels(it, 0, w, 0, 0, w, h) }
    Bitmap.createBitmap(patternize(px, w, h, pattern, ink, bg, cell = (w / 90).coerceAtLeast(4)), w, h, Bitmap.Config.ARGB_8888).asImageBitmap()
}.getOrNull()

private fun DrawScope.pattern(w: Wallpaper, t: Tokens, accent: Color) {
    when (w) {
        Wallpaper.NEBULA -> {
            drawRect(Brush.radialGradient(listOf(t.line(.2f), Color.Transparent), Offset(size.width * .72f, size.height * .28f), size.width * .8f))
            drawRect(Brush.radialGradient(listOf(t.line(.12f), Color.Transparent), Offset(size.width * .18f, size.height * .82f), size.width * .6f))
        }
        Wallpaper.SCAN -> {
            val step = 4.dp.toPx(); var y = 0f
            while (y < size.height) { drawLine(t.line(.07f), Offset(0f, y), Offset(size.width, y), 1.dp.toPx() / 2); y += step }
            drawRect(Brush.linearGradient(listOf(t.line(.14f), Color.Transparent), Offset.Zero, Offset(size.width * .6f, size.height * .6f)))
        }
        Wallpaper.RINGS -> {
            val c = Offset(size.width / 2, size.height * .32f); var r = 39.dp.toPx()
            while (r < size.height) { drawCircle(t.line(.1f), r, c, style = Stroke(1.dp.toPx())); r += 39.dp.toPx() }
        }
        Wallpaper.HEX -> {
            // flat-top honeycomb
            val r = 22.dp.toPx(); val w = r * 1.5f; val h = r * sqrt(3f); val line = Stroke(1.dp.toPx())
            var col = 0
            while (col * w < size.width + r) {
                var y = if (col % 2 == 0) 0f else h / 2
                while (y < size.height + h) {
                    drawPath(Path().apply {
                        for (k in 0..5) { val a = Math.toRadians(60.0 * k); val p = Offset(col * w + r * cos(a).toFloat(), y + r * sin(a).toFloat()); if (k == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }
                        close()
                    }, t.line(.08f), style = line)
                    y += h
                }
                col++
            }
        }
        Wallpaper.STARS -> {
            val rnd = Random(11)
            repeat(260) {
                val big = rnd.nextFloat() < .06f
                drawCircle(t.line(if (big) .5f else .08f + rnd.nextFloat() * .2f), (if (big) 1.6f else .5f + rnd.nextFloat()).dp.toPx(),
                    Offset(rnd.nextFloat() * size.width, rnd.nextFloat() * size.height))
            }
        }
        Wallpaper.AURORA -> {
            // soft bands of the accent, the only wallpaper with color
            drawRect(Brush.radialGradient(listOf(accent.copy(alpha = .28f), Color.Transparent), Offset(size.width * .15f, size.height * .1f), size.width * 1.1f))
            drawRect(Brush.radialGradient(listOf(t.line(.14f), Color.Transparent), Offset(size.width * .95f, size.height * .55f), size.width * .9f))
            drawRect(Brush.radialGradient(listOf(accent.copy(alpha = .12f), Color.Transparent), Offset(size.width * .3f, size.height * .95f), size.width * .8f))
        }
        else -> Unit // NONE, CUSTOM, and the painted ones
    }
}

private fun DrawScope.grid(b: Backdrop, t: Tokens) {
    val step = 20.dp.toPx()
    when (b) {
        Backdrop.DOTS -> {
            val (w, h) = size // inside buildList, `size` would mean the list's size
            val dots = buildList { var y = step / 2; while (y < h) { var x = step / 2; while (x < w) { add(Offset(x, y)); x += step }; y += step } }
            drawPoints(dots, PointMode.Points, t.line(.11f), 1.dp.toPx(), StrokeCap.Round)
        }
        Backdrop.LINES -> {
            var x = 0f; while (x < size.width) { drawLine(t.line(.05f), Offset(x, 0f), Offset(x, size.height), 1f); x += step }
            var y = 0f; while (y < size.height) { drawLine(t.line(.05f), Offset(0f, y), Offset(size.width, y), 1f); y += step }
        }
        Backdrop.OFF -> Unit
    }
}
