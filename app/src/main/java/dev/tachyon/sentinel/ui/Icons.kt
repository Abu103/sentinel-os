package dev.tachyon.sentinel.ui

import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.data.UiIcons
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.tachyon.sentinel.ui.theme.LocalTokens

/** Line icons as SVG path data on a 24-unit viewbox (same paths as the mockup). */
object Icons {
    const val SLIDERS = "M3 7h11M18 7h3M3 17h4M11 17h10M16 4v6M9 14v6"
    const val UP = "M5 15l7-7 7 7"
    const val DOWN = "M5 9l7 7 7-7"
    const val LEFT = "M15 5l-7 7 7 7"
    const val RIGHT = "M9 5l7 7-7 7"
    const val CHECK = "M5 12l5 5 9-10"
    const val CLOSE = "M6 6l12 12M18 6L6 18"
    const val UPLOAD = "M12 16V4M7 9l5-5 5 5M4 20h16"
    const val GEAR = "M19.11 9.96 L21.48 10.50 L21.48 13.50 L19.11 14.04 L18.47 15.59 L19.77 17.64 L17.64 19.77 L15.59 18.47 L14.04 19.11 L13.50 21.48 L10.50 21.48 L9.96 19.11 L8.41 18.47 L6.36 19.77 L4.23 17.64 L5.53 15.59 L4.89 14.04 L2.52 13.50 L2.52 10.50 L4.89 9.96 L5.53 8.41 L4.23 6.36 L6.36 4.23 L8.41 5.53 L9.96 4.89 L10.50 2.52 L13.50 2.52 L14.04 4.89 L15.59 5.53 L17.64 4.23 L19.77 6.36 L18.47 8.41Z M12 9a3 3 0 1 0 0 6a3 3 0 1 0 0-6z"
    const val LOCK = "M7.5 11V8a4.5 4.5 0 0 1 9 0v3M5.5 11h13v10h-13z"
    const val UPDATE = "M12 4v11M7 10l5 5 5-5M5 20h16"
    const val PLAY = "M8 5v14l11-7z"
    const val PAUSE = "M7 5h4v14H7zM13 5h4v14h-4z"
    const val PREV = "M6 5v14M19 5L9 12l10 7z"
    const val NEXT = "M18 5v14M5 5l10 7-10 7z"
    const val APP = "M5 5h14v14H5zM9 9h6v6H9z"
}

/** A line icon on a 24-unit grid, drawn in the icon look worn ([LocalIconLook]): today's path, or its Keyline art. */
@Composable
fun LineIcon(path: String, modifier: Modifier = Modifier, size: Dp = 16.dp, color: Color = LocalTokens.current.fg, stroke: Float = 1.5f, fill: Boolean = false) {
    val look = LocalIconLook.current
    val w = stroke * look.weight / 2f
    val art = if (fill) null else look.art(path)
    val parts = remember(path, art, fill) {
        art?.map { it to PathParser().parsePathString(it.d).toPath().apply { fillType = if (it.e) PathFillType.EvenOdd else PathFillType.NonZero } }
            ?: listOf(IconPart(path, if (fill) 1f else 0f, !fill) to PathParser().parsePathString(path).toPath())
    }
    // every line is drawn with round ends and corners, so no icon looks sharper than its neighbours; only Keyline's SHARP squares them
    val square = art != null && look.sharp && !look.style.core
    fun line(width: Float) = if (square) Stroke(width, cap = StrokeCap.Square, join = StrokeJoin.Miter) else Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val line = line(w)
    Canvas(modifier.size(size)) {
        val k = this.size.width / 24f
        scale(k, k, pivot = androidx.compose.ui.geometry.Offset.Zero) {
            for ((part, p) in parts) {
                if (part.f > 0f) drawPath(p, color.copy(alpha = color.alpha * part.f))
                // a set with its own line width (Core) keeps it, still scaled by THIN / REGULAR / BOLD
                if (part.s) drawPath(p, color, style = if (part.w > 0f) line(part.w * look.weight / 2f) else line)
            }
        }
    }
}

/** The favorite mark in the icon style in use: a star, filled when [on], hollow when not. */
@Composable
fun FavMark(on: Boolean, modifier: Modifier = Modifier, size: Dp = 14.dp, color: Color = if (on) LocalAccent.current else LocalTokens.current.line(.4f)) {
    val look = LocalIconLook.current
    if (on && look.style != UiIcons.SENTINEL) CompositionLocalProvider(LocalIconLook provides look.copy(style = if (look.style.core) UiIcons.CORE_SOLID else UiIcons.FILL)) { LineIcon(Lucide.STAR, modifier, size, color, 2f) }
    else LineIcon(Lucide.STAR, modifier, size, color, 2f, fill = on)
}
