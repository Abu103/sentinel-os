package dev.tachyon.sentinel.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Readout
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.Hatch
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.sheets.Sheet
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens

/** A readout opened up: its rows of detail, and for NET the speed over the last minute. */
@Composable
fun ReadoutDetails(r: Readout, title: String, rows: List<Pair<String, String>>, spark: List<Float>?, onClose: () -> Unit) = Sheet(onClose, edge = LocalAccent.current) {
    val t = LocalTokens.current
    Row(Modifier.fillMaxWidth().testTag("readoutDetails"), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Column(verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
            HudText(title, size = 18.sp, display = true, spacing = 0.06.em)
            Hatch(Modifier.size(70.dp, 5.dp), color = LocalAccent.current)
        }
        HudButton(onClose, Modifier.size(44.dp), label = "Close") { LineIcon(Icons.CLOSE, size = 14.dp, color = t.dim) }
    }
    spark?.takeIf { it.size > 1 }?.let { Sparkline(it) }
    Column(verticalArrangement = Arrangement.spacedBy(Gap.S)) {
        rows.forEach { (k, v) ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Caption(k, Modifier.weight(1f)); HudText(v, size = 13.sp, spacing = 0.06.em)
            }
        }
        if (rows.isEmpty()) Caption("NOTHING MORE TO SHOW FOR ${r.name}")
    }
}

/** The last minute of a value as a line, scaled to its own highest point. */
@Composable
private fun Sparkline(values: List<Float>) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    Canvas(Modifier.fillMaxWidth().height(64.dp)) {
        val top = values.max().coerceAtLeast(1f); val step = size.width / (values.size - 1)
        drawLine(t.line(.15f), Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx())
        val path = Path().apply { values.forEachIndexed { i, v -> val p = Offset(i * step, size.height - v / top * size.height * .9f); if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) } }
        drawPath(path, accent, style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round))
    }
}
