package dev.tachyon.sentinel.system

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.View
import androidx.core.content.FileProvider
import androidx.core.view.drawToBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume

/** SHARE MY SETUP: a picture of the home screen on a card with the theme code, handed to the share sheet. */
object ShareSetup {
    /** Set from settings; the app goes home, takes the picture and clears it. */
    val wanted = MutableStateFlow(false)

    suspend fun share(view: View, code: String, version: String, ink: Int, bg: Int, accent: Int) {
        val shot = capture(view) ?: return
        val ctx = view.context
        val file = withContext(Dispatchers.IO) {
            val card = card(shot, code, version, ink, bg, accent)
            File(ctx.cacheDir, "shared").apply { mkdirs() }.resolve("sentinel-setup.png").also { f -> f.outputStream().use { card.compress(Bitmap.CompressFormat.PNG, 100, it) } }
        }
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", file)
        val send = Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, uri)
            .putExtra(Intent.EXTRA_TEXT, "My Sentinel OS setup · theme code:\n$code").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        ctx.startActivity(Intent.createChooser(send, "Share your setup").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /** The window as drawn, blur and all; a plain redraw of the view if the copy fails. */
    private suspend fun capture(view: View): Bitmap? {
        val window = generateSequence(view.context) { (it as? ContextWrapper)?.baseContext }.filterIsInstance<Activity>().firstOrNull()?.window
        if (window != null && view.width > 0) {
            val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            val ok = suspendCancellableCoroutine { c -> PixelCopy.request(window, bmp, { c.resume(it == PixelCopy.SUCCESS) }, Handler(Looper.getMainLooper())) }
            if (ok) return bmp
        }
        return runCatching { view.drawToBitmap() }.getOrNull()
    }

    /** The screenshot framed with brackets, over a strip with the name, version and the start of the theme code. */
    fun card(shot: Bitmap, code: String, version: String, ink: Int, bg: Int, accent: Int): Bitmap {
        val w = 1080; val pad = 72f; val sw = w - 2 * pad; val sh = shot.height * sw / shot.width
        val h = (pad * 2 + sh + 300).toInt()
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(out).apply { drawColor(bg) }
        val shotRect = RectF(pad, pad, pad + sw, pad + sh)
        c.drawBitmap(shot, null, shotRect, Paint(Paint.FILTER_BITMAP_FLAG))
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; strokeWidth = 4f }
        val arm = 44f; val g = 22f
        with(shotRect) {
            listOf(left - g to top - g, right + g to top - g, left - g to bottom + g, right + g to bottom + g).forEach { (x, y) ->
                val dx = if (x < centerX()) arm else -arm; val dy = if (y < centerY()) arm else -arm
                c.drawLine(x, y, x + dx, y, line); c.drawLine(x, y, x, y + dy, line)
            }
        }
        val mono = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        fun text(s: String, x: Float, y: Float, size: Float, color: Int, bold: Boolean = false) =
            c.drawText(s, x, y, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; textSize = size; typeface = if (bold) mono else Typeface.MONOSPACE; letterSpacing = .12f })
        val top = pad + sh + 90
        c.drawRect(pad, top - 40, pad + 120, top - 30, Paint().apply { color = accent })
        text("SENTINEL OS", pad, top + 36, 54f, ink, bold = true)
        text("v$version · github.com/Tachyon-os/sentinel-os", pad, top + 84, 24f, ink and 0x00FFFFFF or 0x99000000.toInt())
        text("THEME CODE", pad, top + 150, 22f, accent)
        text(if (code.length > 44) code.take(43) + "…" else code, pad, top + 190, 26f, ink)
        return out
    }
}
