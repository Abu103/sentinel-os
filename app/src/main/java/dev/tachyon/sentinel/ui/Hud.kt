package dev.tachyon.sentinel.ui

import dev.tachyon.sentinel.ui.theme.LocalAccent
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.MarqueeSpacing
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.runtime.getValue
import android.view.HapticFeedbackConstants
import android.view.SoundEffectConstants
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalView
import dev.tachyon.sentinel.ui.theme.LocalFeedback
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.ui.theme.LocalDisplayFont
import dev.tachyon.sentinel.ui.theme.LocalMotion
import dev.tachyon.sentinel.ui.theme.LocalTextFont
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.LocalPt
import dev.tachyon.sentinel.data.tr
import dev.tachyon.sentinel.ui.theme.motion
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.animateColorAsState

/**
 * Single-line HUD text: mono body font by default, the display font with [display]. A single line too long for its
 * space rolls like a billboard (25 dp/s, after a second on screen); with motion off it ends in "…" instead.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HudText(
    text: String, modifier: Modifier = Modifier, size: TextUnit = 11.sp, color: Color = LocalTokens.current.fg,
    spacing: TextUnit = 0.12.em, display: Boolean = false, style: TextStyle = TextStyle.Default, maxLines: Int = 1, raw: Boolean = false,
    scroll: Boolean = true,
) {
    // [raw] text is the user's own (an app, a song, a person) and never gets translated
    val shown = if (raw || !LocalPt.current) text else tr(text)
    // long text scrolls twice and then rests: a marquee that never stops keeps the whole screen drawing every frame
    // [scroll] off: a label in a tight grid ends in … instead, so a row of names stays still and readable
    val roll = maxLines == 1 && scroll && LocalMotion.current
    Text(
        shown, if (roll) modifier.basicMarquee(iterations = 2, initialDelayMillis = 1000, repeatDelayMillis = 1000, spacing = MarqueeSpacing(32.dp), velocity = 25.dp) else modifier,
        color = color, fontSize = size, letterSpacing = spacing, maxLines = maxLines, overflow = if (roll) TextOverflow.Clip else TextOverflow.Ellipsis,
        fontFamily = if (display) LocalDisplayFont.current else LocalTextFont.current, style = style, softWrap = maxLines > 1,
    )
}

/** Small dim caption, e.g. "LOCAL TIME". */
@Composable
fun Caption(text: String, modifier: Modifier = Modifier, color: Color = LocalTokens.current.dim) =
    HudText(text, modifier, size = 10.sp, color = color, spacing = 0.3.em)

/** Endless rotation in degrees; frozen at 0 when motion is off. */
@Composable
fun spin(periodMs: Int, reverse: Boolean = false): State<Float> {
    if (!LocalMotion.current) return remember { mutableFloatStateOf(0f) }
    return rememberInfiniteTransition("spin").animateFloat(
        0f, if (reverse) -360f else 360f, infiniteRepeatable(tween(periodMs, easing = LinearEasing), RepeatMode.Restart), "spin",
    )
}

/** Diagonal hatch strip, the mockup's "////////" bar. */
@Composable
fun Hatch(modifier: Modifier = Modifier, color: Color = LocalAccent.current, height: Dp = 5.dp) =
    Canvas(modifier.height(height).clipToBounds()) {
        val gap = 5.dp.toPx(); var x = -size.height
        while (x < size.width) { drawLine(color, Offset(x, size.height), Offset(x + size.height, 0f), 2.dp.toPx() / 1.4f); x += gap }
    }

/** The mockup's corner brackets: 9 dp L-marks at each corner. */
fun Modifier.brackets(color: Color, arm: Dp = 9.dp): Modifier = drawBehind {
    val a = arm.toPx(); val w = 1.dp.toPx(); val r = size.width; val b = size.height
    for ((x, y, dx, dy) in listOf(listOf(0f, 0f, 1f, 1f), listOf(r, 0f, -1f, 1f), listOf(0f, b, 1f, -1f), listOf(r, b, -1f, -1f))) {
        drawRect(color, Offset(if (dx > 0) x else x - a, if (dy > 0) y else y - w), androidx.compose.ui.geometry.Size(a, w))
        drawRect(color, Offset(if (dx > 0) x else x - w, if (dy > 0) y else y - a), androidx.compose.ui.geometry.Size(w, a))
    }
}

@OptIn(ExperimentalFoundationApi::class)
/** Square HUD button: no ripple, a faint fill while pressed, ≥ 44 dp. */
@Composable
fun HudButton(
    onClick: () -> Unit, modifier: Modifier = Modifier, label: String? = null, onLongClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val buzz = rememberFeedback()
    // a press dims and dips what the button shows; its touch area never shows, so a roomy hitbox stays invisible
    val dim by animateFloatAsState(if (pressed) .55f else 1f, motion(120), label = "press")
    val scale by animateFloatAsState(if (pressed) .97f else 1f, motion(120), label = "press")
    Box(
        modifier.defaultMinSize(44.dp, 44.dp).graphicsLayer { scaleX = scale; scaleY = scale; alpha = dim }
            .combinedClickable(source, null, onClickLabel = label, role = Role.Button,
                onLongClick = onLongClick?.let { hold -> { buzz(true); hold() } }, onClick = { buzz(false); onClick() })
            .semantics { if (label != null) contentDescription = label },
        Alignment.Center, content = content,
    )
}

/** Returns a function that gives tap (false) or hold (true) feedback, per the user's switches. */
@Composable
fun rememberFeedback(): (Boolean) -> Unit {
    val view = LocalView.current; val f = LocalFeedback.current
    return remember(view, f) {
        { long ->
            if (f.haptics) view.performHapticFeedback(if (long) HapticFeedbackConstants.LONG_PRESS else HapticFeedbackConstants.CONTEXT_CLICK)
            if (f.sound) dev.tachyon.sentinel.system.Sounds.tap(long)
        }
    }
}

/** Blinking value for the LIVE square; steady when motion is off. */
@Composable
fun blink(): Float {
    if (!LocalMotion.current) return 1f
    val a by rememberInfiniteTransition("blink").animateFloat(
        1f, .15f, infiniteRepeatable(keyframes { durationMillis = 1000; 1f at 0; 1f at 499; .15f at 500; .15f at 999 }), "blink",
    )
    return a
}

/** How many signals an app has waiting: a small accent circle with the count, "99" at most. */
@Composable
fun Badge(count: Int, modifier: Modifier = Modifier) {
    val accent = LocalAccent.current
    // dark digits on a light accent, light ones on a dark accent
    val ink = if (accent.luminance() > .5f) Color(0xFF050505) else Color.White
    Box(modifier.defaultMinSize(16.dp, 16.dp).background(accent, CircleShape).padding(horizontal = 4.dp).testTag("badge"), Alignment.Center) {
        Text(minOf(count, 99).toString(), color = ink, fontSize = 9.sp, fontFamily = LocalTextFont.current, lineHeight = 9.sp, maxLines = 1)
    }
}
