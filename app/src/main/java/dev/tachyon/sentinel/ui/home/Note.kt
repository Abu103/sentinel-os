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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.homeNote
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.SoftSquare
import dev.tachyon.sentinel.ui.sheets.Sheet
import dev.tachyon.sentinel.ui.softEdge
import dev.tachyon.sentinel.ui.softPanel
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTextFont
import dev.tachyon.sentinel.ui.theme.LocalTokens

/** The quick note under the clock; an empty note offers a quiet add prompt. */
@Composable
fun NoteLine(note: String, onEdit: () -> Unit, modifier: Modifier = Modifier) {
    val t = LocalTokens.current
    val text = homeNote(note)
    HudButton(onEdit, modifier.testTag(if (text.isEmpty()) "noteAdd" else "noteLine"), label = if (text.isEmpty()) "Add a note" else "Edit note") {
        if (text.isEmpty()) HudText("+ NOTE", Modifier.padding(horizontal = Gap.S), size = 9.sp, color = t.mute, spacing = 0.2.em)
        else Row(Modifier.padding(horizontal = Gap.S), Arrangement.spacedBy(Gap.S), Alignment.CenterVertically) {
            Box(Modifier.size(3.dp, 14.dp).background(LocalAccent.current, RoundedCornerShape(2.dp)))
            HudText(text, size = 11.sp, spacing = 0.08.em, raw = true)
        }
    }
}

/** Edit sheet for the quick note: one line, saved up to 60 characters. */
@Composable
fun NoteSheet(note: String, onSave: (String) -> Unit, onClear: () -> Unit, onClose: () -> Unit) {
    val t = LocalTokens.current
    var draft by remember(note) { mutableStateOf(homeNote(note)) }
    Sheet(onClose, edge = softEdge()) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                HudText("HOME NOTE", size = 16.sp, display = true, spacing = 0.06.em)
                Caption("ONE LINE UNDER THE CLOCK ON HOME · MAX 60")
            }
            SoftSquare(Icons.CLOSE, "Close", onClose, Modifier.testTag("noteClose"))
        }
        Row(Modifier.fillMaxWidth().height(58.dp).softPanel(16.dp).padding(start = 14.dp, end = 6.dp), Arrangement.spacedBy(Gap.S), Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                HudText("NOTE", size = 7.sp, color = t.dim, spacing = 0.2.em)
                BasicTextField(
                    draft, { draft = it.replace('\n', ' ').take(60) }, Modifier.fillMaxWidth().testTag("noteField"), singleLine = true,
                    textStyle = TextStyle(color = t.fg, fontSize = 15.sp, fontFamily = LocalTextFont.current), cursorBrush = SolidColor(t.fg),
                    decorationBox = { field -> Box(contentAlignment = Alignment.CenterStart) { if (draft.isEmpty()) HudText("TYPE A NOTE", size = 11.sp, color = t.mute); field() } },
                )
            }
        }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
            NoteAction("CLEAR", Modifier.weight(1f).testTag("noteClear")) { onClear(); onClose() }
            NoteAction("SAVE", Modifier.weight(1f).testTag("noteSave"), solid = true) { onSave(draft.trim()); onClose() }
        }
    }
}

@Composable
private fun NoteAction(text: String, modifier: Modifier = Modifier, solid: Boolean = false, onClick: () -> Unit) {
    val t = LocalTokens.current
    HudButton(onClick, modifier.height(44.dp).clip(RoundedCornerShape(12.dp)).background(if (solid) t.fg else t.line(.08f)), label = text) {
        HudText(text, Modifier.padding(horizontal = 14.dp), size = 9.sp, color = if (solid) t.bg else t.fg, spacing = 0.2.em)
    }
}
