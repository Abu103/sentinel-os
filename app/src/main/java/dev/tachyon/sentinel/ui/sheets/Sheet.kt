package dev.tachyon.sentinel.ui.sheets

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.imePadding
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
import dev.tachyon.sentinel.ui.theme.Gap

/** Bottom sheet over a dim scrim; tapping the scrim or going back closes it. Slides up in 400 ms. */
@Composable
fun Sheet(onClose: () -> Unit, edge: Color = LocalTokens.current.line(.35f), content: @Composable ColumnScope.() -> Unit) {
    val t = LocalTokens.current; val motion = LocalMotion.current
    BackHandler(onBack = onClose)
    val rise = remember { Animatable(if (motion) 1f else 0f) }
    LaunchedEffect(Unit) { rise.animateTo(0f, androidx.compose.animation.core.tween(400, easing = androidx.compose.animation.core.CubicBezierEasing(.2f, .8f, .2f, 1f))) }
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .6f)).clickable(remember { MutableInteractionSource() }, null, onClickLabel = "Close", onClick = onClose))
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().graphicsLayer { translationY = size.height * rise.value }
                .background(t.panel).drawBehind { drawLine(edge, Offset.Zero, Offset(size.width, 0f), 1.dp.toPx()) }
                .pointerInput(Unit) { detectTapGestures { } } // taps inside the sheet must not reach the scrim
                .navigationBarsPadding().imePadding().padding(start = Gap.Page, end = Gap.Page, top = Gap.L, bottom = Gap.Xl),
            verticalArrangement = Arrangement.spacedBy(Gap.L), content = content,
        )
    }
}
