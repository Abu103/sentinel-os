package dev.tachyon.sentinel.ui.faces

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.Gap

/** BINARY: each digit as a column of bits, read bottom up (1, 2, 4, 8). */
@Composable
fun BinaryFace(c: ClockState, s: Settings) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    // (digit, bit count) per column, grouped as hours, minutes and optional seconds
    val groups = listOfNotNull(c.hh to listOf(2, 4), c.mm to listOf(3, 4), (c.ss to listOf(3, 4)).takeIf { s.secs })
    val cell = if (s.secs) 22.dp else 28.dp
    Box(Modifier.fillMaxSize(), Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Gap.L)) {
            Row(verticalAlignment = Alignment.Bottom) {
                groups.forEachIndexed { g, (digits, widths) ->
                    if (g > 0) Spacer(Modifier.width(Gap.L))
                    val lit = if (g == 2) accent else t.fg
                    Row(horizontalArrangement = Arrangement.spacedBy(Gap.S)) {
                        widths.forEachIndexed { i, w ->
                            Column(verticalArrangement = Arrangement.spacedBy(Gap.S)) {
                                bits(digits[i].digitToInt(), w).forEach { on ->
                                    Box(Modifier.size(cell).then(if (on) Modifier.background(lit) else Modifier.border(1.dp, t.line(.2f))).background(Color.Transparent))
                                }
                            }
                        }
                    }
                }
            }
            HudText(listOfNotNull(c.time, c.ampm.ifEmpty { null }).joinToString(" "), size = 12.sp, color = t.dim, spacing = 0.3.em)
            c.date?.let { HudText(it, size = 11.sp, color = t.dim, spacing = 0.2.em) }
        }
    }
}
