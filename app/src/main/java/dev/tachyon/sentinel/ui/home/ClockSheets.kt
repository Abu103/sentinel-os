package dev.tachyon.sentinel.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Face
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.monthGrid
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.Hatch
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.faces.ClockState
import dev.tachyon.sentinel.ui.faces.FacePreview
import dev.tachyon.sentinel.ui.sheets.Sheet
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens
import java.time.LocalDate

/** Hold the clock: every face drawn live in a row; a tap wears it. */
@Composable
fun FaceSwitcher(clock: State<ClockState>, s: Settings, onPick: (Face) -> Unit, onClose: () -> Unit) = Sheet(onClose, edge = LocalAccent.current) {
    val t = LocalTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
        HudText("FACES", size = 18.sp, display = true, spacing = 0.06.em)
        Caption("TAP ONE TO WEAR IT · ${Face.entries.size} FACES")
    }
    LazyRow(Modifier.fillMaxWidth().testTag("faceRow"), rememberLazyListState(Face.entries.indexOf(s.face).coerceAtLeast(0)), PaddingValues(horizontal = Gap.Xs), horizontalArrangement = Arrangement.spacedBy(Gap.M)) {
        items(Face.entries) { f ->
            val on = f == s.face
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Gap.S)) {
                HudButton({ onPick(f) }, Modifier.size(132.dp, 150.dp).border(if (on) 2.dp else 1.dp, if (on) t.fg else t.line(.18f)).testTag("face_${f.name}"), label = "${f.name} face") {
                    FacePreview(clock.value, s.copy(face = f), .4f)
                }
                HudText(f.name, size = 10.sp, color = if (on) t.fg else t.dim, spacing = 0.25.em)
            }
        }
    }
}

/** Tap the clock: this month, today marked, dots on days with events, and the way into the clock's settings. */
@Composable
fun MonthPeek(today: LocalDate, eventDays: Set<Int>, onClockSettings: () -> Unit, onClose: () -> Unit) = Sheet(onClose, edge = LocalAccent.current) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    Column(verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
        HudText("${today.month.name} ${today.year}", size = 18.sp, display = true, spacing = 0.06.em)
        Hatch(Modifier.size(70.dp, 5.dp), color = accent)
    }
    Column(Modifier.testTag("monthPeek"), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(Modifier.fillMaxWidth()) { listOf("M", "T", "W", "T", "F", "S", "S").forEach { Caption(it, Modifier.weight(1f).padding(bottom = Gap.Xs), color = t.mute) } }
        monthGrid(today).chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEach { day ->
                    Box(Modifier.weight(1f).aspectRatio(1.15f), Alignment.Center) {
                        if (day != null) {
                            val now = day == today.dayOfMonth
                            if (now) Box(Modifier.size(30.dp).background(accent, CircleShape))
                            HudText("$day", size = 12.sp, color = if (now) t.bg else t.fg, spacing = 0.em)
                            if (day in eventDays) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 3.dp).size(4.dp).background(if (now) t.fg else accent, CircleShape))
                        }
                    }
                }
            }
        }
    }
    if (eventDays.isEmpty()) Caption("EVENT DOTS NEED CALENDAR ACCESS (18)", color = t.mute)
    HudButton(onClockSettings, Modifier.fillMaxWidth().height(44.dp).border(1.dp, t.line(.3f)).testTag("clockSettings")) { HudText("CLOCK SETTINGS ›", size = 10.sp, spacing = 0.2.em) }
}
