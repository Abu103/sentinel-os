package dev.tachyon.sentinel.ui.sheets

import dev.tachyon.sentinel.ui.theme.Feel
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import dev.tachyon.sentinel.ui.theme.LocalMotion
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.softFill
import dev.tachyon.sentinel.ui.theme.Gap

/** Bottom sheet over a dim scrim; tapping the scrim, going back or pulling it down closes it. Slides up in 400 ms. */
@Composable
fun Sheet(onClose: () -> Unit, edge: Color = LocalTokens.current.line(.35f), scroll: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    val t = LocalTokens.current; val motion = LocalMotion.current
    SheetOpen()
    val frosted = LocalSheetBlur.current
    val panel = if (frosted) softFill().copy(alpha = .86f) else t.panel
    BackHandler(onBack = onClose)
    val rise = remember { Animatable(if (motion) 1f else 0f) }
    LaunchedEffect(Unit) { rise.animateTo(0f, androidx.compose.animation.core.tween(Feel.ms(400), easing = androidx.compose.animation.core.CubicBezierEasing(.2f, .8f, .2f, 1f))) }
    // pulled down: the sheet follows the finger; let go past a quarter of it (or flung) and it closes, else it springs back
    var pulled by remember { mutableFloatStateOf(0f) }
    var height by remember { mutableFloatStateOf(1f) }
    val scope = rememberCoroutineScope()
    val settle: (Float) -> Unit = { speed ->
        val close = pulled > height / 4 || speed > 1800f
        scope.launch {
            if (close && !motion) onClose()
            else animate(pulled, if (close) height else 0f, animationSpec = tween(Feel.ms(if (close) 200 else 260))) { v, _ -> pulled = v }
            if (close && motion) onClose()
        }
    }
    // a scrolling list inside hands over the pull once it is at its top
    val nested = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y >= 0f || pulled <= 0f) return Offset.Zero
                val used = maxOf(available.y, -pulled); pulled += used; return Offset(0f, used)
            }
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (available.y <= 0f || source != NestedScrollSource.UserInput) return Offset.Zero
                pulled += available.y; return Offset(0f, available.y)
            }
            override suspend fun onPreFling(available: Velocity): Velocity {
                if (pulled <= 0f) return Velocity.Zero
                settle(available.y); return available
            }
        }
    }
    // the panel sits above the keyboard; the scrim stays behind the whole screen
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .6f * (1f - pulled / height).coerceIn(0f, 1f))).clickable(remember { MutableInteractionSource() }, null, onClickLabel = "Close", onClick = onClose))
        Box(Modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.BottomCenter) {
            Column(
                Modifier.fillMaxWidth().onSizeChanged { height = it.height.toFloat().coerceAtLeast(1f) }
                    .graphicsLayer { translationY = size.height * rise.value + pulled }
                    .nestedScroll(nested)
                    .draggable(rememberDraggableState { d -> pulled = (pulled + d).coerceAtLeast(0f) }, Orientation.Vertical, onDragStopped = { v -> settle(v) })
                    // the drag also keeps taps inside the sheet from reaching the scrim behind it
                    .background(panel).drawBehind { drawLine(edge, Offset.Zero, Offset(size.width, 0f), 1.dp.toPx()) }
                    .navigationBarsPadding().padding(start = Gap.Page, end = Gap.Page, top = Gap.L, bottom = Gap.Xl).testTag("sheet"),
            ) {
                // tall sheets scroll inside the room left above the keyboard; the pull gesture still closes them from the top
                if (scroll) Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Gap.L), content = content)
                else Column(verticalArrangement = Arrangement.spacedBy(Gap.L), content = content)
            }
        }
    }
}
