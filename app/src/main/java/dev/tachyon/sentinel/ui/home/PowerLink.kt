package dev.tachyon.sentinel.ui.home

import android.view.RoundedCorner
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.Lucide
import dev.tachyon.sentinel.ui.brackets
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens

/** What the LINK tag says after the level: when charging will be done, or FULL. */
fun chargeEta(level: Int, minutes: Long?): String = when {
    level >= 100 -> "FULL"
    minutes == null || minutes <= 0 -> "CHARGING"
    minutes >= 60 -> "FULL IN ${minutes / 60}H ${minutes % 60}M"
    else -> "FULL IN ${minutes}M"
}

/**
 * Plugging in: a line runs up both edges of the screen and meets at the top, then a bright sweep runs once round it.
 * The line keeps clear of the screen's own rounded corners, and the tag (bolt, battery, level and time to full) sits
 * under the header. Home stays in view; gone after 3 s.
 */
@Composable
fun PowerLink(level: Int, minutes: Long?, onDone: () -> Unit) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val view = LocalView.current
    val p = remember { Animatable(0f) }
    val done by rememberUpdatedState(onDone)
    LaunchedEffect(Unit) { p.animateTo(1f, tween(3000, easing = LinearEasing)); done() }
    fun part(a: Float, b: Float) = ((p.value - a) / (b - a)).coerceIn(0f, 1f)
    val corner = remember { view.rootWindowInsets?.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)?.radius?.toFloat() ?: 0f }
    Box(Modifier.fillMaxSize().testTag("powerLink").graphicsLayer { alpha = minOf(part(0f, .04f), 1f - part(.86f, 1f)) }) {
        Canvas(Modifier.fillMaxSize()) {
            // a generous corner and a little more room from the edge, so a phone that reports its corners wrong still never cuts the line
            val inset = 10.dp.toPx(); val r = maxOf(corner - inset, 36.dp.toPx())
            // the left half, from the bottom middle round to the top middle; drawn again mirrored for the right
            val half = Path().apply {
                moveTo(size.width / 2, size.height - inset); lineTo(inset + r, size.height - inset)
                arcTo(Rect(inset, size.height - inset - 2 * r, inset + 2 * r, size.height - inset), 90f, 90f, false)
                lineTo(inset, inset + r); arcTo(Rect(inset, inset, inset + 2 * r, inset + 2 * r), 180f, 90f, false); lineTo(size.width / 2, inset)
            }
            val measure = PathMeasure().apply { setPath(half, false) }; val len = measure.length
            val run = 1f - (1f - part(0f, .38f)).let { it * it * it }
            val drawn = Path().also { measure.getSegment(0f, len * run, it, true) }
            val head = measure.getPosition(len * run)
            // once the two ends meet, a short bright streak runs once from the bottom round to the top
            val sweep = part(.4f, .7f); val streak = Path().also { if (sweep in 0.001f..0.999f) measure.getSegment(len * (sweep - .08f).coerceAtLeast(0f), len * sweep, it, true) }
            val w = 3.5.dp.toPx()
            for (side in listOf(1f, -1f)) scale(side, 1f, Offset(size.width / 2, size.height / 2)) {
                drawPath(drawn, accent.copy(alpha = .22f), style = Stroke(w * 3.4f, cap = StrokeCap.Round))
                drawPath(drawn, accent, style = Stroke(w, cap = StrokeCap.Round))
                drawPath(streak, t.fg.copy(alpha = .9f), style = Stroke(w, cap = StrokeCap.Round))
                if (run < 1f) drawCircle(t.fg, w + 1.2.dp.toPx(), head)
            }
        }
        val tag = part(.36f, .46f)
        // under the header, clear of the status bar and the camera cut-out
        Row(Modifier.align(Alignment.TopCenter).windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout)).padding(top = 76.dp).offset(y = (6 * (1 - tag)).dp)
            .graphicsLayer { alpha = tag }.height(28.dp).background(t.bg).brackets(accent, 7.dp).padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            LineIcon(Lucide.BOLT, size = 12.dp, color = accent, fill = true)
            Battery(level, if (level < 20) accent else t.fg, t.fg)
            HudText("$level%", size = 11.sp, spacing = 0.22.em)
            HudText("· ${chargeEta(level, minutes)}", size = 11.sp, color = t.dim, spacing = 0.22.em)
        }
    }
}

/** A small battery outline filled to [level]. */
@Composable
private fun Battery(level: Int, fill: Color, line: Color) = Canvas(Modifier.size(22.dp, 11.dp)) {
    val s = 1.5.dp.toPx(); val nub = 2.dp.toPx(); val body = Size(size.width - nub - s, size.height - s)
    drawRoundRect(line, Offset(s / 2, s / 2), body, CornerRadius(3.dp.toPx()), style = Stroke(s))
    drawRoundRect(fill, Offset(s * 1.5f, s * 1.5f), Size((body.width - 2 * s) * level.coerceIn(0, 100) / 100f, body.height - 2 * s), CornerRadius(1.dp.toPx()))
    drawRoundRect(line, Offset(size.width - nub, size.height * .3f), Size(nub, size.height * .4f), CornerRadius(1.dp.toPx()))
}
