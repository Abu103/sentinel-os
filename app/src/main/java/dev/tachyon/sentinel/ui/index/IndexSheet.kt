package dev.tachyon.sentinel.ui.index

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.sheets.LocalSheetBlur
import dev.tachyon.sentinel.ui.sheets.SheetOpen

/**
 * The INDEX as a half-sheet drawer over home: a dim scrim, a handle to pull down, and the INDEX content in the lower part
 * of the screen. Tapping the scrim, pulling the handle past a short way or the INDEX's own close button dismisses it.
 */
@Composable
fun IndexSheet(onClose: () -> Unit, content: @Composable () -> Unit) {
    val t = LocalTokens.current
    SheetOpen()
    BackHandler(onBack = onClose)
    var pulled by remember { mutableFloatStateOf(0f) }
    Box(Modifier.fillMaxSize().testTag("indexSheetHost")) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .5f * (1f - (pulled / 500f)).coerceIn(0f, 1f)))
            .clickable(remember { MutableInteractionSource() }, null, onClickLabel = "Close", onClick = onClose).testTag("indexSheetScrim"))
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(.68f)
            .graphicsLayer { translationY = pulled }
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(if (LocalSheetBlur.current) t.bg.copy(alpha = .9f) else t.bg).testTag("indexSheet")) {
            Box(Modifier.fillMaxWidth().height(26.dp).testTag("sheetHandle").pointerInput(Unit) {
                detectVerticalDragGestures(
                    onVerticalDrag = { change, d -> change.consume(); pulled = (pulled + d).coerceAtLeast(0f) },
                    onDragEnd = { if (pulled > 96f) onClose() else pulled = 0f },
                    onDragCancel = { pulled = 0f },
                )
            }, Alignment.Center) {
                Box(Modifier.size(42.dp, 4.dp).clip(CircleShape).background(t.line(.3f)))
            }
            Box(Modifier.fillMaxWidth().weight(1f)) { content() }
        }
    }
}
