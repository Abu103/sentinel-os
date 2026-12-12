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

/** MATRIX: dot-matrix digits, unlit dots faintly showing like an old display board. */
@Composable
fun MatrixFace(c: ClockState, s: Settings) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    Box(Modifier.fillMaxSize(), Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Gap.L)) {
            Canvas(Modifier.size(272.dp, 84.dp)) {
                val dot = size.height / 7f; val r = dot * .36f
                val starts = listOf(0f, 6f, 13.5f, 19.5f).map { it * dot } // HH : MM in dot columns
                (c.hh + c.mm).forEachIndexed { i, d ->
                    glyph(d).forEachIndexed { row, bits -> bits.forEachIndexed { col, b ->
                        drawCircle(if (b == '1') t.fg else t.fg.copy(alpha = .08f), r, Offset(starts[i] + col * dot + dot / 2, row * dot + dot / 2))
                    } }
                }
                listOf(2, 4).forEach { row -> drawCircle(accent, r, Offset(12.25f * dot, row * dot + dot / 2)) }
            }
            if (c.ampm.isNotEmpty() || s.secs || c.date != null) Row(horizontalArrangement = Arrangement.spacedBy(Gap.M), verticalAlignment = Alignment.CenterVertically) {
                if (c.ampm.isNotEmpty()) HudText(c.ampm, size = 12.sp, spacing = 0.2.em)
                if (s.secs) HudText(c.ss, size = 14.sp, color = accent)
                c.date?.let { HudText(it, size = 11.sp, color = t.dim, spacing = 0.2.em) }
            }
        }
    }
}
