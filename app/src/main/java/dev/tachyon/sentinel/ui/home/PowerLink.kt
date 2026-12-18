package dev.tachyon.sentinel.ui.home

import android.view.RoundedCorner
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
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
import dev.tachyon.sentinel.ui.brackets
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens

/**
 * Plugging in: a line runs up both edges of the screen, following the phone's own rounded corners, and meets at the top,
 * where a small LINK tag shows the level. Home stays in view; gone after 2.2 s.
 */
@Composable
fun PowerLink(level: Int, onDone: () -> Unit) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val view = LocalView.current
    val p = remember { Animatable(0f) }
    val done by rememberUpdatedState(onDone)
    LaunchedEffect(Unit) { p.animateTo(1f, tween(2200, easing = LinearEasing)); done() }
    fun part(a: Float, b: Float) = ((p.value - a) / (b - a)).coerceIn(0f, 1f)
    val corner = remember { view.rootWindowInsets?.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)?.radius?.toFloat() ?: 0f }
    Box(Modifier.fillMaxSize().testTag("powerLink").graphicsLayer { alpha = minOf(part(0f, .05f), 1f - part(.82f, 1f)) }) {
        Canvas(Modifier.fillMaxSize()) {
            val inset = 6.dp.toPx(); val r = maxOf(corner - inset, 16.dp.toPx())
            // the left half, from the bottom middle round to the top middle; drawn again mirrored for the right
            val half = Path().apply {
                moveTo(size.width / 2, size.height - inset); lineTo(inset + r, size.height - inset)
                arcTo(Rect(inset, size.height - inset - 2 * r, inset + 2 * r, size.height - inset), 90f, 90f, false)
                lineTo(inset, inset + r); arcTo(Rect(inset, inset, inset + 2 * r, inset + 2 * r), 180f, 90f, false); lineTo(size.width / 2, inset)
            }
            val measure = PathMeasure().apply { setPath(half, false) }
            val run = 1f - (1f - part(0f, .55f)).let { it * it * it }
            val drawn = Path().also { measure.getSegment(0f, measure.length * run, it, true) }
            val head = measure.getPosition(measure.length * run)
            for (side in listOf(1f, -1f)) scale(side, 1f, Offset(size.width / 2, size.height / 2)) {
                drawPath(drawn, accent.copy(alpha = .25f), style = Stroke(8.dp.toPx(), cap = StrokeCap.Round))
                drawPath(drawn, accent, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
                if (run < 1f) drawCircle(t.fg, 2.5.dp.toPx(), head)
            }
        }
        val tag = part(.5f, .62f)
        // below the status bar and the camera cut-out, so a hidden bar never puts the tag on the hole
        Box(Modifier.align(Alignment.TopCenter).windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout)).padding(top = 8.dp).offset(y = (-6 * (1 - tag)).dp)
            .graphicsLayer { alpha = tag }.width(150.dp).height(26.dp).background(t.bg).brackets(accent, 7.dp), Alignment.Center) {
            HudText("LINK · $level%", size = 11.sp, spacing = 0.25.em)
        }
    }
}
