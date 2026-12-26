package dev.tachyon.sentinel.ui.sheets

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.SoftTitle
import dev.tachyon.sentinel.ui.onColor
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTextFont
import dev.tachyon.sentinel.ui.theme.LocalTokens

/** SIGNALS QUICK NOTE: one box over everything, the keyboard up; SAVE pins the note at the top of SIGNALS. */
@Composable
fun NoteComposer(onSave: (String) -> Unit, onCancel: () -> Unit) {
    BackHandler(onBack = onCancel)
    val t = LocalTokens.current; val accent = LocalAccent.current
    var text by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .6f)).clickable(remember { MutableInteractionSource() }, null, onClickLabel = "Cancel the note", onClick = onCancel), Alignment.BottomCenter) {
        Column(Modifier.fillMaxWidth().imePadding().clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(t.panel)
            .clickable(remember { MutableInteractionSource() }, null) {}.navigationBarsPadding().padding(20.dp).testTag("noteComposer"), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            SoftTitle("SIGNALS QUICK NOTE")
            Box(Modifier.fillMaxWidth().heightIn(min = 96.dp).clip(RoundedCornerShape(16.dp)).background(t.bg).padding(14.dp)) {
                if (text.isEmpty()) HudText("WRITE IT DOWN", size = 13.sp, color = t.dim, spacing = 0.1.em)
                BasicTextField(text, { text = it.take(240) }, Modifier.fillMaxWidth().focusRequester(focus).testTag("quickNoteField"),
                    textStyle = TextStyle(color = t.fg, fontSize = 15.sp, fontFamily = LocalTextFont.current, lineHeight = 21.sp), cursorBrush = SolidColor(accent))
            }
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                HudButton(onCancel, Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(t.line(.08f)).padding(vertical = 14.dp), label = "Cancel") {
                    HudText("CANCEL", Modifier.fillMaxWidth(), size = 10.sp, spacing = 0.2.em)
                }
                HudButton({ onSave(text) }, Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(if (text.isBlank()) t.line(.08f) else accent).padding(vertical = 14.dp).testTag("saveNote"), label = "Save the note") {
                    HudText("PIN IN SIGNALS", Modifier.fillMaxWidth(), size = 10.sp, color = if (text.isBlank()) t.dim else onColor(accent), spacing = 0.2.em)
                }
            }
        }
    }
}
