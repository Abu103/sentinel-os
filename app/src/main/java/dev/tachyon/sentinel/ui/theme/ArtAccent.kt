package dev.tachyon.sentinel.ui.theme

import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

/** Covers already read: identity hash of the art to its accent, 0 when the cover stays grey. */
private val artAccents = LruCache<Int, Int>(8)

/** The accent [bitmap] suggests, read once from a 16×16 sample and kept with the art; null when the picked accent stays. */
fun artAccentOf(bitmap: Bitmap?): Color? {
    if (bitmap == null || bitmap.width <= 0 || bitmap.height <= 0) return null
    val key = System.identityHashCode(bitmap)
    artAccents.get(key)?.let { return if (it == 0) null else Color(it) }
    val small = runCatching { Bitmap.createScaledBitmap(bitmap, 16, 16, true) }.getOrNull() ?: bitmap
    val pixels = IntArray(small.width * small.height)
    small.getPixels(pixels, 0, small.width, 0, 0, small.width, small.height)
    if (small !== bitmap) small.recycle()
    val picked = pickArtAccent(pixels)
    artAccents.put(key, picked?.toArgb() ?: 0)
    return picked
}
