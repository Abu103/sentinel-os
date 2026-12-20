package dev.tachyon.sentinel.ui

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.graphics.ColorUtils
import dev.tachyon.sentinel.data.Wallpaper
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** The 1.3 set: still pictures with depth, one part of each moving with the music. */
val NewWallpapers = setOf(Wallpaper.ARCH, Wallpaper.DUNES, Wallpaper.BLOCKS, Wallpaper.PRISM, Wallpaper.CORNERS, Wallpaper.DISC, Wallpaper.DOT, Wallpaper.LINE)

/** Wallpapers with too much detail to draw every frame: painted once into a bitmap, then shown as an image. */
val PaintedWallpapers = setOf(Wallpaper.TOPO, Wallpaper.CIRCUIT, Wallpaper.HORIZON, Wallpaper.PILLS, Wallpaper.STRATA, Wallpaper.SLABS, Wallpaper.DITHER, Wallpaper.MIST, Wallpaper.TRACE,
    Wallpaper.LOOP, Wallpaper.TILES, Wallpaper.TIERS, Wallpaper.LANES) + NewWallpapers


/** Wallpapers with a part that can take the accent color. */
val TintedWallpapers = setOf(Wallpaper.LOOP, Wallpaper.TILES, Wallpaper.TIERS, Wallpaper.LANES) + NewWallpapers

private const val W = 360f
private const val H = 780f

/**
 * Paints [w] on [c], laid out on a 360 × 780 frame scaled to cover the screen; [fg] draws, [bg] is the ground.
 * With [tint], the wallpapers in [TintedWallpapers] paint one part in [accent].
 */
fun paintWallpaper(w: Wallpaper, c: Canvas, width: Int, height: Int, fg: Int, bg: Int, accent: Int, tint: Boolean = false) {
    val k = max(width / W, height / H)
    c.save(); c.translate((width - W * k) / 2, (height - H * k) / 2); c.scale(k, k)
    Painter(c, fg, bg, accent, tint).apply {
        when (w) {
            Wallpaper.TOPO -> topo()
            Wallpaper.CIRCUIT -> board()
            Wallpaper.HORIZON -> horizon()
            Wallpaper.PILLS -> pills()
            Wallpaper.STRATA -> strata()
            Wallpaper.SLABS -> slabs()
            Wallpaper.DITHER -> dither()
            Wallpaper.MIST -> mist()
            Wallpaper.TRACE -> trace()
            Wallpaper.LOOP -> loop()
            Wallpaper.TILES -> tiles()
            Wallpaper.TIERS -> tiers()
            Wallpaper.LANES -> lanes()
            Wallpaper.ARCH -> arch()
            Wallpaper.DUNES -> dunes()
            Wallpaper.BLOCKS -> blocks()
            Wallpaper.PRISM -> prism()
            Wallpaper.CORNERS -> corners()
            Wallpaper.DISC -> disc()
            Wallpaper.DOT -> dot()
            Wallpaper.LINE -> fineLine()
            else -> Unit
        }
    }
    c.restore()
}


private class Painter(val c: Canvas, val fg: Int, val bg: Int, val accent: Int, val tint: Boolean) {
    fun mix(t: Float, to: Int = fg) = ColorUtils.blendARGB(bg, to, t)
    fun ink(a: Float) = ColorUtils.setAlphaComponent(fg, (a * 255).toInt().coerceIn(0, 255))
    fun stroke(a: Float, width: Float = 1.3f) = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; color = ink(a); strokeWidth = width; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
    fun line(a: Float, w: Float, vararg p: Float) = c.drawPath(Path().apply { moveTo(p[0], p[1]); for (i in 2 until p.size step 2) lineTo(p[i], p[i + 1]) }, stroke(a, w))
    fun text(t: String, x: Float, y: Float, a: Float = .26f, size: Float = 7f) =
        c.drawText(t, x, y, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink(a); textSize = size; typeface = Typeface.MONOSPACE })

    /** Contour lines traced from a height map of three hills, every fourth one bolder. */
    fun topo() {
        val hills = listOf(Triple(.22f, .26f, 150f), Triple(.82f, .58f, 170f), Triple(.35f, .9f, 130f))
        fun f(x: Float, y: Float) = hills.sumOf { (hx, hy, r) -> exp(-((x - hx * W).pow(2) + (y - hy * H).pow(2)) / (2 * r * r)).toDouble() }.toFloat() +
            .08f * sin(x / 47 + y / 61) + .06f * cos(x / 33 - y / 52)
        val step = 6f; val cols = (W / step).toInt() + 2; val rows = (H / step).toInt() + 2
        val v = Array(rows) { j -> FloatArray(cols) { i -> f(i * step, j * step) } }
        for (l in 1..12) {
            val t = l / 13f * 1.1f; val path = Path()
            for (j in 0 until rows - 1) for (i in 0 until cols - 1) {
                // marching squares: where the level crosses each cell edge
                val a = v[j][i]; val b = v[j][i + 1]; val cc = v[j + 1][i + 1]; val d = v[j + 1][i]; val x = i * step; val y = j * step
                val pts = ArrayList<Float>(4)
                fun edge(p: Float, q: Float, x1: Float, y1: Float, x2: Float, y2: Float) {
                    if ((p < t) != (q < t)) { val k = (t - p) / (q - p); pts += x1 + (x2 - x1) * k; pts += y1 + (y2 - y1) * k }
                }
                edge(a, b, x, y, x + step, y); edge(b, cc, x + step, y, x + step, y + step); edge(d, cc, x, y + step, x + step, y + step); edge(a, d, x, y, x, y + step)
                var n = 0
                while (n + 3 < pts.size) { path.moveTo(pts[n], pts[n + 1]); path.lineTo(pts[n + 2], pts[n + 3]); n += 4 }
            }
            c.drawPath(path, stroke(if (l % 4 == 0) .22f else .11f, if (l % 4 == 0) 2f else 1.5f))
        }
    }

    /** A motherboard drawing: CPU, bus, memory, chips, parts, test points, rulers, labels. The top stays quiet. */
    fun board() {
        val r = Seeded(7)
        fun via(x: Float, y: Float, a: Float = .24f) = c.drawCircle(x, y, 2.4f, stroke(a, 1f))
        fun chip(x: Float, y: Float, w: Float, h: Float, legs: Int, four: Boolean, name: String, part: String) {
            c.drawRect(x, y, x + w, y + h, fill(ink(.035f))); c.drawRect(x, y, x + w, y + h, stroke(.24f, 1.2f))
            val leg = stroke(.18f, 1.4f)
            for (k in 0 until legs) {
                val px = x + (k + .5f) * w / legs; c.drawLine(px, y, px, y - 5, leg); c.drawLine(px, y + h, px, y + h + 5, leg)
                if (four) { val py = y + (k + .5f) * h / legs; c.drawLine(x, py, x - 5, py, leg); c.drawLine(x + w, py, x + w + 5, py, leg) }
            }
            c.drawCircle(x + 6, y + 6, 1.8f, fill(ink(.3f)))
            text(name, x + 4, y + h - 6, .34f, 8f); text(part, x + 4, y + h - 15, .2f, 6f)
        }
        val tick = stroke(.16f, 1f)
        for (y in 0 until H.toInt() step 10) c.drawLine(0f, y.toFloat(), if (y % 50 != 0) 4f else 9f, y.toFloat(), tick)
        for (x in 0 until W.toInt() step 10) c.drawLine(x.toFloat(), H, x.toFloat(), H - if (x % 50 != 0) 4 else 9, tick)
        listOf(100, 200, 300).forEach { text("%03d".format(it), it - 7f, H - 12, .2f, 6f) }
        text("SENTINEL-MB // REV 1.1", 18f, 118f, .22f, 8f); text("S/N 0xA7F3-2026-1211", 18f, 130f, .16f, 7f)
        var bx = 250f
        repeat(34) { val w = if (r.next() > .6f) 2f else 1f; c.drawRect(bx, 108f, bx + w, 126f, fill(ink(.18f))); bx += w + 1 + if (r.next() > .7f) 1 else 0 }
        line(.07f, 1.3f, 0f, 150f, 120f, 150f, 150f, 180f, 360f, 180f); line(.07f, 1.3f, 0f, 158f, 116f, 158f, 146f, 188f, 360f, 188f)
        // CPU: heat spreader, ball grid, label
        val cx = 186f; val cy = 456f; val cs = 112f
        c.drawRect(cx, cy, cx + cs, cy + cs, fill(ink(.04f))); c.drawRect(cx, cy, cx + cs, cy + cs, stroke(.3f, 1.4f))
        c.drawRect(cx + 12, cy + 12, cx + cs - 12, cy + cs - 12, stroke(.18f, 1.4f))
        for (i in 0 until 10) for (j in 0 until 10) if (i < 2 || i > 7 || j < 2 || j > 7) c.drawCircle(cx + 15 + i * 9.2f, cy + 15 + j * 9.2f, 1.3f, fill(ink(.2f)))
        text("SNTL", cx + 36, cy + 52, .4f, 11f); text("X1-CORE", cx + 33, cy + 64, .26f, 7f); text("8C/16T 3.4G", cx + 29, cy + 74, .18f, 6f)
        // a 12-line bus into the top of the CPU, from a connector
        c.drawRect(cx + 6, 300f, cx + cs - 6, 312f, stroke(.24f, 1.4f))
        for (k in 0 until 12) { val x = cx + 12 + k * 8.4f; line(.15f, 1.2f, x, 312f, x, cy); c.drawRect(x - 1.5f, 303f, x + 1.5f, 309f, fill(ink(.24f))) }
        text("J1 · PCIE x16", cx + 8, 296f, .24f, 7f)
        // memory slots on the left, their traces bending into the CPU
        for (k in 0 until 4) {
            val x = 20f + k * 16; c.drawRect(x, 330f, x + 10, 510f, stroke(.2f, 1f))
            var y = 336f; while (y < 506) { c.drawRect(x + 3, y, x + 7, y + 2, fill(ink(.12f))); y += 6 }
            text("DIMM$k", x - 1, 524f + (k % 2) * 9, .2f, 6f)
        }
        for (k in 0 until 8) { val y = cy + 10 + k * 12; line(.14f, 1.2f, cx, y, 120f + k * 3, y, 96f + k * 3, y + 24, 86f, y + 24); via(86f, y + 24, .2f) }
        chip(268f, 340f, 62f, 62f, 7, true, "U3", "LPC-9024")
        chip(250f, 620f, 86f, 30f, 10, false, "U9", "FLASH 32M")
        for (k in 0 until 6) { val y = cy + 18 + k * 12; line(.14f, 1.2f, cx + cs, y, 252f + k * 4, y, 252f + k * 4, 610f) }
        for (k in 0 until 5) { val x = 280f + k * 8; line(.12f, 1.3f, x, 407f, x, 440f, x - 22, 462f, x - 22, 470f) }
        chip(36f, 600f, 56f, 56f, 6, true, "U7", "PMIC")
        c.drawRoundRect(RectF(120f, 610f, 150f, 624f), 7f, 7f, stroke(.24f, 1.2f)); text("Y1 25MHZ", 118f, 636f, .22f, 6f)
        for (k in 0 until 7) { c.drawRect(120f + k * 12, 652f, 127f + k * 12, 666f, stroke(.22f, 1.2f)); text("R${10 + k}", 118f + k * 12, 676f, .14f, 5f) }
        for (k in 0 until 6) { c.drawCircle(196f + k * 13, 660f, 4.5f, stroke(.22f, 1.2f)); c.drawLine(194f + k * 13, 656f, 194f + k * 13, 664f, stroke(.22f, 1.2f)) }
        listOf(Triple(110f, 590f, "TP1"), Triple(176f, 590f, "TP2"), Triple(318f, 560f, "TP3")).forEach { (x, y, t) ->
            c.drawCircle(x, y, 4f, stroke(.3f, 1f)); c.drawCircle(x, y, 1.5f, fill(ink(.3f))); text(t, x + 7, y + 3, .2f, 6f)
        }
        repeat(60) { via(14 + r.next() * (W - 28), 290 + r.next() * (H - 330), .12f + r.next() * .1f) }
        text("0x0000 BOOT", 18f, 712f, .2f); text("0x8000 KERN", 18f, 722f, .16f); text("0xFFFF HUD", 18f, 732f, .12f)
        text("● PWR  ○ ACT  ○ LNK", 230f, 712f, .22f)
    }

    /** A grid floor running to the horizon, with a sun sliced by it in the accent. */
    fun horizon() {
        val hy = H * .56f
        for (k in -18..18) line(.12f, 1f, W / 2 + k * 6, hy, W / 2 + k * 70, H)
        for (k in 1 until 16) { val y = hy + (H - hy) * (k / 15f).pow(2.1f); line(.04f + .1f * k / 15, 1f, 0f, y, W, y) }
        line(.22f, 1f, 0f, hy, W, hy)
        val r = 70f
        c.save(); c.clipRect(0f, 0f, W, hy)
        for (k in 0 until 9) {
            val y = hy - r + k * (r / 8); val half = sqrt(max(0f, r * r - (y - hy).pow(2)))
            c.drawLine(W / 2 - half, y, W / 2 + half, y, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ColorUtils.setAlphaComponent(accent, ((.35f - k * .025f) * 255).toInt()); strokeWidth = 1.5f + k * .4f
            })
        }
        c.restore()
    }

    /** Flat shapes: two light pills, two dark discs, a bundle of three rails. */
    fun pills() {
        c.drawCircle(W + 20, H * .28f, 120f, fill(ink(.08f))); c.drawCircle(-10f, H * .9f, 140f, fill(ink(.08f)))
        listOf(250f, 262f, 274f).forEach { line(.22f, 1.5f, it, 0f, it, H) }
        c.drawRoundRect(RectF(-60f, -60f, 180f, 500f), 120f, 120f, fill(ink(.16f)))
        c.drawRoundRect(RectF(160f, H * .62f, 420f, H * .62f + 190), 95f, 95f, fill(ink(.16f)))
    }

    /** Diagonal bands, each a shade lighter toward the bottom. */
    fun strata() = listOf(0f, .05f, .1f, .15f).forEachIndexed { k, a ->
        val y = 120f + k * 200
        c.drawPath(Path().apply { moveTo(0f, y + 170); lineTo(W, y); lineTo(W, H); lineTo(0f, H); close() }, fill(ink(a)))
    }

    /** Three rounded plates stacked at an angle, lit from the side, with soft shadows. */
    fun slabs() {
        fun plate(x: Float, y: Float, w: Float, h: Float, light: Float, dark: Float) {
            c.save(); c.translate(x, y); c.rotate(-24f)
            c.drawRoundRect(RectF(-w / 2 + 14, -h / 2 + 26, w / 2 + 14, h / 2 + 26), 26f, 26f,
                fill(ColorUtils.setAlphaComponent(0, 150)).apply { maskFilter = BlurMaskFilter(18f, BlurMaskFilter.Blur.NORMAL) })
            c.drawRoundRect(RectF(-w / 2, -h / 2 + 10, w / 2, h / 2 + 10), 26f, 26f, fill(ColorUtils.blendARGB(bg, fg, dark)))
            c.drawRoundRect(RectF(-w / 2, -h / 2, w / 2, h / 2), 26f, 26f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(-w / 2, -h / 2, w / 2, h / 2, ColorUtils.blendARGB(bg, fg, light * .35f), ColorUtils.blendARGB(bg, fg, light), Shader.TileMode.CLAMP)
            })
            c.restore()
        }
        plate(150f, 660f, 420f, 300f, .16f, .05f)
        plate(260f, 470f, 420f, 260f, .6f, .24f)
        plate(120f, 170f, 440f, 300f, .23f, .07f)
    }

    /** A dot-matrix globe, ordered-dithered and lit from the top left, with its dotted orbit. */
    fun dither() {
        val step = 5f; val cx = 210f; val cy = 520f; val radius = 150f
        val bayer = arrayOf(intArrayOf(0, 8, 2, 10), intArrayOf(12, 4, 14, 6), intArrayOf(3, 11, 1, 9), intArrayOf(15, 7, 13, 5))
        var y = cy - radius
        while (y < cy + radius) {
            var x = cx - radius
            while (x < cx + radius) {
                val dx = (x - cx) / radius; val dy = (y - cy) / radius; val d = dx * dx + dy * dy
                if (d <= 1) {
                    val light = max(0f, -.5f * dx - .6f * dy + .62f * sqrt(1 - d))
                    if (light > bayer[(y / step).toInt() and 3][(x / step).toInt() and 3] / 16f) c.drawRect(x, y, x + 2, y + 2, fill(ink(.2f + .3f * light)))
                }
                x += step
            }
            y += step
        }
        var a = 0f
        while (a < 6.283f) {
            val x = cx + cos(a) * 200; val oy = cy + sin(a) * 48 - cos(a) * 30
            if (sin(a) > -.2f || hypot(x - cx, oy - cy) > radius) c.drawRect(x, oy, x + 2, oy + 2, fill(ink(.3f)))
            a += .05f
        }
    }

    /** Soft blurred light drifting in the dark, with fine grain. */
    fun mist() {
        listOf(floatArrayOf(90f, 260f, 130f, .22f), floatArrayOf(320f, 520f, 150f, .18f), floatArrayOf(60f, 640f, 120f, .16f), floatArrayOf(250f, 60f, 100f, .1f)).forEach { (x, y, r, a) ->
            c.save(); c.rotate(17f, x, y)
            c.drawOval(RectF(x - r * .7f, y - r * 1.6f, x + r * .7f, y + r * 1.6f), fill(ink(a * .75f)).apply { maskFilter = BlurMaskFilter(40f, BlurMaskFilter.Blur.NORMAL) })
            c.restore()
        }
        grain(.05f)
    }

    /** Parallel diagonal traces that jog sideways at the same spot, over grain. */
    fun trace() {
        grain(.06f)
        for (k in -6 until 14) { val x0 = k * 70f; val t = max(0f, 245 - x0); line(.17f, 1.5f, x0, 0f, x0 + t, t, x0 + t + 20, t, x0 + 20 + H, H) }
    }

    /** A thick band coiling round a dark disc, with a ring hanging off the top. */
    fun loop() {
        val cx = W / 2; val cy = 442f
        c.drawPath(Path().apply { fillType = Path.FillType.EVEN_ODD; addCircle(cx, -23f, 180f, Path.Direction.CW); addCircle(cx, -23f, 105f, Path.Direction.CW) },
            fill(if (tint) mix(.7f, accent) else mix(.55f)))
        c.drawArc(RectF(cx - 230, cy - 230, cx + 230, cy + 230), 226f, 235f, false, fill(mix(.8f)).apply {
            style = Paint.Style.STROKE; strokeWidth = 93f; strokeCap = Paint.Cap.ROUND; setShadowLayer(12f, 0f, 0f, 0xAA000000.toInt())
        })
        c.drawCircle(cx, cy, 183f, fill(bg))
        c.drawCircle(cx, cy, 176f, fill(mix(.1f)).apply { setShadowLayer(7f, 0f, 0f, 0x99000000.toInt()) })
        c.drawCircle(cx, cy, 100f, fill(bg))
    }

    /** Rounded tiles, some joined in pairs, each a slightly different shade, lighter in a few patches. */
    fun tiles() {
        val s = 22f; val cols = (W / s).toInt() + 2; val rows = (H / s).toInt() + 2
        val r = Seeded(7); val taken = HashSet<Int>()
        val patches = listOf(Triple(.35f, .3f, .22f), Triple(.75f, .5f, .18f), Triple(.5f, .45f, .15f))
        fun light(x: Float, y: Float) = patches.sumOf { (px, py, pr) -> exp(-((x / W - px).pow(2) + (y / H - py).pow(2)) / (2 * pr * pr)).toDouble() }.toFloat() * .5f + (1 - y / H) * .3f
        val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1.2f; color = ColorUtils.blendARGB(bg, 0xFF000000.toInt(), .55f) }
        for (j in 0 until rows) for (i in 0 until cols) {
            if (i + j * cols in taken) continue
            val k = r.next(); var w = 1; var h = 1
            if (k < .12f && i + 1 + j * cols !in taken) w = 2 else if (k < .22f) h = 2
            for (a in 0 until w) for (b in 0 until h) taken += i + a + (j + b) * cols
            val x = i * s - 6; val y = j * s - 4; val box = RectF(x + 1, y + 1, x + w * s - 1, y + h * s - 1)
            val glow = tint && r.next() < .025f
            c.drawRoundRect(box, 6f, 6f, fill(if (glow) mix(.55f, accent) else mix(minOf(.17f, .02f + .08f * light(x, y) + .04f * r.next()))))
            c.drawRoundRect(box, 6f, 6f, edge)
        }
    }

    /** Rounded steps rising from the bottom, each a shade lighter. */
    fun tiers() {
        val to = if (tint) accent else fg
        for (k in 0 until 9) {
            val step = Path().apply { addRoundRect(RectF(-2f, 330f + k * 52, W + 2, H + 60), floatArrayOf(60f, 60f, 60f, 60f, 0f, 0f, 0f, 0f), Path.Direction.CW) }
            c.drawPath(step, fill(mix(.12f + .73f * k / 8, to)).apply { setShadowLayer(5f, 0f, -2f, 0x66000000) })
        }
    }

    /** Fine stadium outlines nested round a slot in the middle. */
    fun lanes() {
        val cx = W / 2; val top = 231f; val bottom = 551f
        fun stadium(r: Float, paint: Paint) = c.drawRoundRect(RectF(cx - r, top - r, cx + r, bottom + r), r, r, paint)
        for (k in 46 downTo 1) { val r = 6f + k * 9; stadium(r, fill(bg)); stadium(r - 2, fill(mix(.07f - k * .0004f))) }
        stadium(6f, fill(bg))
        if (tint) stadium(4.5f, fill(mix(.8f, accent)).apply { setShadowLayer(9f, 0f, 0f, accent) })
    }

    private fun shadow(p: Paint, blur: Float, dx: Float, dy: Float, alpha: Float = .6f, color: Int = 0xFF000000.toInt()) =
        p.apply { setShadowLayer(blur / 2, dx, dy, ColorUtils.setAlphaComponent(color, (alpha * 255).toInt())) }
    private fun archPath(r: Float) = Path().apply { moveTo(Arch.CX - r, H + 20); lineTo(Arch.CX - r, Arch.CY); arcTo(RectF(Arch.CX - r, Arch.CY - r, Arch.CX + r, Arch.CY + r), 180f, 180f); lineTo(Arch.CX + r, H + 20) }

    /** Seven arches rising from the bottom, dark outside and light inside, each lifting off the next; the inner one in the accent. */
    fun arch() {
        for (k in 0 until Arch.N) {
            val r = Arch.radius(k); val inner = k == Arch.N - 1 && tint
            val p = fill(if (inner) mix(.75f, accent) else mix(.06f + .44f * k / (Arch.N - 1))).apply { style = Paint.Style.STROKE; strokeWidth = Arch.WIDTH }
            if (inner) shadow(p, 10f, 0f, 0f, .25f, accent) else shadow(p, 18f, 0f, 6f, .55f)
            c.drawPath(archPath(r), p)
            c.drawArc(RectF(Arch.CX - r - 8.5f, Arch.CY - r - 8.5f, Arch.CX + r + 8.5f, Arch.CY + r + 8.5f), 180f, 180f, false, stroke(.05f + .05f * k / Arch.N, 1f))
        }
    }

    /** Layered dunes fading into haze with a low sun behind them. */
    fun dunes() {
        c.drawRect(0f, 0f, W, H, Paint().apply { shader = LinearGradient(0f, 0f, 0f, H, intArrayOf(mix(.02f), mix(.12f), bg), floatArrayOf(0f, .55f, 1f), Shader.TileMode.CLAMP) })
        val sun = if (tint) accent else fg
        c.drawCircle(Dunes.SUN_X, Dunes.SUN_Y, Dunes.SUN_R * 2.6f, Paint().apply { shader = android.graphics.RadialGradient(Dunes.SUN_X, Dunes.SUN_Y, Dunes.SUN_R * 2.6f,
            intArrayOf(ColorUtils.setAlphaComponent(sun, 56), ColorUtils.setAlphaComponent(sun, 0)), floatArrayOf(.23f, 1f), Shader.TileMode.CLAMP) })
        c.drawCircle(Dunes.SUN_X, Dunes.SUN_Y, Dunes.SUN_R, fill(if (tint) mix(.85f, accent) else mix(.7f)))
        for (k in 0 until Dunes.LAYERS) duneLayer(k) { x -> Dunes.top(k, x, 0f, 0f) }
    }

    private fun duneLayer(k: Int, top: (Float) -> Float) {
        val path = Path().apply { moveTo(-5f, H + 5); var x = -5f; while (x <= W + 5) { lineTo(x, top(x)); x += 5 }; lineTo(W + 5, H + 5); close() }
        val near = k / 6f; val b = Dunes.base(k)
        c.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = LinearGradient(0f, b - 40, 0f, b + 90, mix(.3f - near * .26f), mix(.14f - near * .13f), Shader.TileMode.CLAMP) })
        c.drawPath(path, stroke(.08f, 1f))
    }

    /** A small city of blocks seen from above at an angle, three shades per block; a few tops in the accent. */
    fun blocks() {
        c.drawRect(0f, 0f, W, H, Paint().apply { shader = android.graphics.RadialGradient(W / 2, H * .62f, 420f, ink(.07f), ink(0f), Shader.TileMode.CLAMP) })
        val s = Blocks.SIDE
        for (b in Blocks.city) {
            val x = Blocks.OX + (b.i - b.j) * s; val y = Blocks.OY + (b.i + b.j) * s * .5f; val h = b.height
            c.drawPath(Path().apply { moveTo(x - s, y); lineTo(x, y + s / 2); lineTo(x, y + s / 2 - h); lineTo(x - s, y - h); close() }, fill(mix(.2f)))
            c.drawPath(Path().apply { moveTo(x + s, y); lineTo(x, y + s / 2); lineTo(x, y + s / 2 - h); lineTo(x + s, y - h); close() }, fill(mix(.1f)))
            val top = Path().apply { moveTo(x, y - s / 2 - h); lineTo(x + s, y - h); lineTo(x, y + s / 2 - h); lineTo(x - s, y - h); close() }
            c.drawPath(top, fill(if (b.hot && tint) mix(.8f, accent) else mix(.42f)))
            c.drawPath(top, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1f; color = ColorUtils.setAlphaComponent(bg, 89) })
        }
    }

    /** A glass prism catching a beam from above and fanning it into eight bands. */
    fun prism() {
        val (fx, fy) = Prism.beamFrom.let { it[0] to it[1] }; val (tx, ty) = Prism.beamTo.let { it[0] to it[1] }
        c.drawLine(fx, fy, tx, ty, Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = 14f; shader = LinearGradient(0f, 0f, 0f, ty, ink(0f), ink(.12f), Shader.TileMode.CLAMP) })
        c.drawLine(fx, fy, tx, ty, stroke(.55f, 2f))
        for (i in 0 until 8) c.drawPath(prismBand(i), fill(ColorUtils.setAlphaComponent(prismColor(i), 41)))
        prismGlass()
    }

    fun prismColor(i: Int) = if (tint) ColorUtils.blendARGB(accent, fg, i / 9f) else ColorUtils.blendARGB(fg, bg, i * .06f)
    private fun prismBand(i: Int) = Path().apply {
        val (a0, a1) = Prism.band(i); val (ox, oy) = Prism.out[0] to Prism.out[1]
        moveTo(ox, oy); lineTo(ox + kotlin.math.cos(a0) * 900, oy + sin(a0) * 900); lineTo(ox + kotlin.math.cos(a1) * 900, oy + sin(a1) * 900); close()
    }
    private fun prismGlass() {
        val (t, l, r) = Triple(Prism.top, Prism.left, Prism.right)
        val glass = Path().apply { moveTo(t[0], t[1]); lineTo(l[0], l[1]); lineTo(r[0], r[1]); close() }
        c.drawPath(glass, fill(mix(.05f)))
        c.drawPath(glass, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = LinearGradient(l[0], t[1], r[0], r[1], intArrayOf(ink(.2f), ink(.05f), ink(.14f)), null, Shader.TileMode.CLAMP) })
        c.drawPath(glass, stroke(.6f, 1.5f))
        c.drawLine(t[0], t[1] + 16, l[0] + 22, l[1] - 8, stroke(.18f, 1f))
    }

    /** A Bauhaus grid of quarter circles, circles and squares in stepped greys, each lifted by its shadow. */
    fun corners() {
        val s = Corners.SIDE
        for (sh in Corners.grid) {
            val p = shadow(fill(if (sh.accent && tint) mix(.7f, accent) else mix(sh.tone)), 14f, 0f, 5f)
            when {
                sh.kind < .7f -> { val (cx, cy, start) = Corners.quarter(sh); c.drawArc(RectF(cx - s + 4, cy - s + 4, cx + s - 4, cy + s - 4), start, 90f, true, p) }
                sh.kind < .85f -> c.drawCircle(sh.x + s / 2, sh.y + s / 2, s / 2 - 8, p)
                else -> c.drawRect(sh.x + 8, sh.y + 8, sh.x + s - 8, sh.y + s - 8, p)
            }
        }
    }

    /** One large soft disc leaning in from the right edge, a thin accent arc on its rim. */
    fun disc() {
        c.drawCircle(Disc.CX, Disc.CY, Disc.R, shadow(Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(Disc.CX - Disc.R, Disc.CY - Disc.R, Disc.CX, Disc.CY + Disc.R, mix(.16f), mix(.03f), Shader.TileMode.CLAMP) }, 40f, -18f, 0f, .7f))
        discArc(.54f)
    }
    fun discArc(sweep: Float) {
        val r = Disc.R + 14; val deg = Math.toDegrees(sweep.toDouble()).toFloat()
        c.drawArc(RectF(Disc.CX - r, Disc.CY - r, Disc.CX + r, Disc.CY + r), Math.toDegrees(Disc.MID.toDouble()).toFloat() - deg / 2, deg, false,
            fill(if (tint) accent else mix(.8f)).apply { style = Paint.Style.STROKE; strokeWidth = 3f; strokeCap = Paint.Cap.ROUND })
    }

    /** One small accent dot low on the screen and three faint rings. */
    fun dot() {
        Dot.rings.forEachIndexed { i, r -> c.drawCircle(Dot.CX, Dot.CY, r, stroke(.1f - i * .025f, 1f)) }
        val dot = if (tint) accent else mix(.85f)
        c.drawCircle(Dot.CX, Dot.CY, 7f, shadow(fill(dot), 16f, 0f, 0f, 1f, dot))
    }

    /** A single fine line across the screen with light falling below it and a short accent segment. */
    fun fineLine() {
        val y = FineLine.Y
        c.drawRect(0f, y, W, y + 220, Paint().apply { shader = LinearGradient(0f, y, 0f, y + 220, ink(.07f), ink(0f), Shader.TileMode.CLAMP) })
        c.drawLine(0f, y, W, y, stroke(.55f, 1.5f))
        val seg = if (tint) accent else fg
        c.drawLine(W / 2 - 30, y, W / 2 + 30, y, shadow(fill(seg).apply { strokeWidth = 2.5f; strokeCap = Paint.Cap.ROUND }, 10f, 0f, 0f, 1f, seg))
    }

    /** Film grain: a tile of random specks of the drawing color, repeated over the frame. */
    fun grain(a: Float) {
        val r = Seeded(9); val size = 256
        val tile = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        tile.setPixels(IntArray(size * size) { val v = r.next(); if (r.next() < .5f) ColorUtils.setAlphaComponent(fg, (a * 255 * v * 2).toInt().coerceAtMost(255)) else 0 }, 0, size, 0, 0, size, size)
        c.save(); c.scale(.5f, .5f)
        c.drawRect(0f, 0f, W * 2, H * 2, Paint().apply { shader = BitmapShader(tile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT) })
        c.restore()
    }
}
