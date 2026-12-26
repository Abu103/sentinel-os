package dev.tachyon.sentinel.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.tachyon.sentinel.ui.theme.isTwoPane
import dev.tachyon.sentinel.ui.theme.windowWidthDp

/**
 * A dedicated settings page: full screen on phones, and on wide screens a readable column centered at most
 * [maxContentWidth] dp wide. The background and safe drawing padding stay full screen; [paneTag] marks the wide pane.
 */
@Composable
fun AdaptivePage(
    background: Color,
    modifier: Modifier = Modifier,
    maxContentWidth: Dp = 720.dp,
    paneTag: String? = null,
    content: @Composable ColumnScope.(wide: Boolean) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize().background(background)) {
        val wide = isTwoPane(windowWidthDp(maxWidth))
        val pane = if (wide) minOf(maxWidth, maxContentWidth) else maxWidth
        Box(Modifier.fillMaxSize().safeDrawingPadding(), Alignment.TopCenter) {
            Box(Modifier.width(pane).fillMaxHeight().then(if (wide && paneTag != null) Modifier.testTag(paneTag) else Modifier)) {
                Column(Modifier.fillMaxSize().then(modifier)) { content(wide) }
            }
        }
    }
}

/**
 * A full-screen canvas centered at most [maxContentWidth] dp wide on wide screens (full width on phones), for home and
 * index styles that look best at their phone proportions. [wideTag] marks the constrained pane only on wide screens.
 */
@Composable
fun AdaptiveCanvas(
    modifier: Modifier = Modifier,
    maxContentWidth: Dp = 640.dp,
    wideTag: String? = null,
    content: @Composable (wide: Boolean) -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val wide = isTwoPane(windowWidthDp(maxWidth))
        val pane = if (wide) minOf(maxWidth, maxContentWidth) else maxWidth
        Box(Modifier.fillMaxSize(), Alignment.TopCenter) {
            Box(Modifier.width(pane).fillMaxHeight().then(if (wide && wideTag != null) Modifier.testTag(wideTag) else Modifier)) {
                content(wide)
            }
        }
    }
}
