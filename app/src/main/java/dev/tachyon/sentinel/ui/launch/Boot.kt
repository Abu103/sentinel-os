package dev.tachyon.sentinel.ui.launch

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens
import kotlinx.coroutines.delay

/** Only the first start of the app's process boots; coming back to Sentinel later goes straight home. */
object Boot { var pending = true }

/** The lines of the start-up sequence, the last one naming the unit. */
fun bootLines(version: String, signals: Int, unit: String) = listOf(
    "SENTINEL OS $version",
    "CORE ............ OK",
    "SENSORS ......... OK",
    "SIGNALS ......... ${signals.toString().padStart(2, '0')}",
    "UNIT $unit ONLINE",
)

/** A short start-up sequence: the lines appear one by one, hold a moment, then the cover fades to home. A tap skips it. */
@Composable
fun BootSequence(lines: List<String>, onDone: () -> Unit) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    var shown by remember { mutableIntStateOf(0) }
    val fade = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        while (shown < lines.size) { delay(170); shown++ }
        delay(380)
        fade.animateTo(0f, tween(260))
        onDone()
    }
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = fade.value }.background(t.bg).testTag("boot").pointerInput(Unit) { detectTapGestures { onDone() } }, Alignment.CenterStart) {
        Column(Modifier.padding(horizontal = Gap.Xxl), verticalArrangement = Arrangement.spacedBy(Gap.S)) {
            lines.take(shown).forEachIndexed { i, line ->
                HudText(line, size = 12.sp, spacing = 0.15.em, color = if (i == lines.lastIndex) accent else if (i == 0) t.fg else t.dim)
            }
        }
    }
}
