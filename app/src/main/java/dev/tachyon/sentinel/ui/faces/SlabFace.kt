package dev.tachyon.sentinel.ui.faces

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.Gap

/** SLAB: four solid blocks with thin slits cut out of them, set across the width, and the day spelled out below. */
@Composable
fun SlabFace(c: ClockState, s: Settings) {
    val t = LocalTokens.current
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Gap.L)) {
        Canvas(Modifier.size(300.dp, 86.dp)) {
            val gap = 5.dp.toPx(); val split = 8.dp.toPx(); val w = (size.width - 3 * gap - split) / 4
            (c.hh + c.mm).forEachIndexed { i, d ->
                val x = i * (w + gap) + if (i >= 2) split else 0f
                val path = Path().apply {
                    fillType = PathFillType.EvenOdd
                    addRect(Rect(Offset(x, 0f), Size(w, size.height)))
                    slabCuts(d).forEach { (l, top, r, b) -> addRect(Rect(x + l * w, top * size.height, x + r * w, b * size.height)) }
                }
                drawPath(path, t.fg)
            }
        }
        if (s.secs) Box(Modifier.size(300.dp, 2.dp).background(t.line(.12f))) {
            Box(Modifier.fillMaxWidth(c.second / 60f).height(2.dp).background(LocalAccent.current))
        }
        if (c.date != null) HudText("${c.dayName}, ${c.dayOfMonth}", size = 14.sp, spacing = 0.45.em, display = true)
        if (c.ampm.isNotEmpty()) HudText(c.ampm, size = 10.sp, color = t.dim, spacing = 0.3.em)
    }
}
