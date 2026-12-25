package dev.tachyon.sentinel.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.DayPlan
import dev.tachyon.sentinel.data.dayLineText
import dev.tachyon.sentinel.system.clockOf
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens

/** DAY LINE: today as a ruled line under the clock in place of the readouts; a tap opens the briefing. */
@Composable
fun TodayLine(plans: List<DayPlan>?, now: Long, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val text = remember(plans, now) { dayLineText(plans, now, ::clockOf) }
    val rule = t.line(.24f)
    HudButton(onClick, modifier.fillMaxWidth().testTag("dayLine"), label = "Open the briefing") {
        Column(Modifier.fillMaxWidth().padding(vertical = Gap.S), verticalArrangement = Arrangement.spacedBy(Gap.S)) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(rule))
            Row(Modifier.fillMaxWidth().padding(horizontal = Gap.S), Arrangement.spacedBy(Gap.S), Alignment.CenterVertically) {
                Box(Modifier.size(4.dp).background(accent, CircleShape))
                HudText(text, Modifier.weight(1f), size = 10.sp, color = t.soft, spacing = 0.16.em)
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(rule))
        }
    }
}
