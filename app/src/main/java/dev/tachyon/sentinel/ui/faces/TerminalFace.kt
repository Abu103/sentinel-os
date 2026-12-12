package dev.tachyon.sentinel.ui.faces

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.blink
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.Gap

/** TERMINAL: the time as a console session, with a blinking cursor. */
@Composable
fun TerminalFace(c: ClockState, s: Settings) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val cursor = blink()
    Box(Modifier.fillMaxSize().padding(horizontal = Gap.L), Alignment.CenterStart) {
        Column(verticalArrangement = Arrangement.spacedBy(Gap.S)) {
            HudText("> sentinel --time", size = 12.sp, color = t.dim, spacing = 0.04.em)
            Row(verticalAlignment = Alignment.Bottom) {
                HudText(c.time, size = 54.sp, display = true, spacing = 0.02.em)
                if (s.secs) HudText(":${c.ss}", Modifier.padding(start = Gap.Xs, bottom = Gap.S), size = 18.sp, color = accent)
                if (c.ampm.isNotEmpty()) HudText(" ${c.ampm}", Modifier.padding(bottom = Gap.S), size = 14.sp, color = t.dim)
            }
            c.date?.let { HudText("> date  $it", size = 12.sp, color = t.dim, spacing = 0.04.em) }
            HudText("> day   ${(c.dayFraction * 100).toInt()}% ELAPSED", size = 12.sp, color = t.dim, spacing = 0.04.em)
            Row(verticalAlignment = Alignment.CenterVertically) {
                HudText("> ", size = 12.sp, color = t.dim)
                Box(Modifier.size(9.dp, 15.dp).background(accent.copy(alpha = cursor)))
            }
        }
    }
}
