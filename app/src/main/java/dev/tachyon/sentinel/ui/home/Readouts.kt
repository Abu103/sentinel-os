package dev.tachyon.sentinel.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Readout
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.Gap

@Composable
fun Readouts(slots: List<Readout>, values: Map<Readout, String>, notifAlert: Boolean, modifier: Modifier = Modifier, labels: Map<Readout, String> = emptyMap(), power: Power? = null,
) {
    val line = LocalTokens.current.line(.3f); val accent = LocalAccent.current
    Row(modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.M)) {
        for (r in slots) Column(
            Modifier.weight(1f).drawBehind { drawLine(if (r == Readout.NOTIF && notifAlert) accent else line, Offset.Zero, Offset(size.width, 0f), 1.dp.toPx()) }.padding(top = Gap.S),
            verticalArrangement = Arrangement.spacedBy(Gap.Xs),
        ) {
            if (r == Readout.PWR && power?.charging == true) Caption("CHARGING", color = accent) else Caption(labels[r] ?: r.name)
            HudText(values[r] ?: "--", size = 16.sp, display = true, spacing = 0.em, color = if (r == Readout.NOTIF && notifAlert) accent else LocalTokens.current.fg)
        }
    }
}

/** Battery level and whether it is charging, read live from the battery broadcast. */
data class Power(val level: Int, val charging: Boolean)
