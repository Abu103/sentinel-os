package dev.tachyon.sentinel.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Language
import dev.tachyon.sentinel.data.Lingo
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.isPt
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.LitIcon
import dev.tachyon.sentinel.ui.Lucide
import dev.tachyon.sentinel.ui.onColor
import dev.tachyon.sentinel.ui.sheets.Update
import dev.tachyon.sentinel.ui.softPanel
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalPt
import dev.tachyon.sentinel.ui.theme.LocalTokens
import java.time.LocalDateTime

/** A language Sentinel speaks: its own name big, its English name under it. A new one is a line here and a table in i18n/. */
internal class Lang(val pick: Language, val code: String, val name: String, val english: String)
internal val langs = listOf(Lang(Language.ENGLISH, "EN", "ENGLISH", "ENGLISH"), Lang(Language.PORTUGUESE, "PT", "PORTUGUÊS", "PORTUGUESE · BRAZIL"))

// ---------- 20 LANGUAGE

@Composable
fun ColumnScope.LanguagePage(s: Settings, onUpdate: Update) {
    val phone = langs.first { it.pick == if (Language.AUTO.isPt(LocalConfiguration.current.locales[0])) Language.PORTUGUESE else Language.ENGLISH }
    Note("THE LANGUAGE SENTINEL SPEAKS · ITS OWN NAMES, LIKE UNITS, INDEX AND SIGNALS, STAY IN ENGLISH")
    Column(verticalArrangement = Arrangement.spacedBy(Gap.S)) {
        Choice(Language.AUTO, "AUTO", "FOLLOWS THE PHONE · ${phone.name}", s, onUpdate) { LineIcon(Lucide.PHONE, size = 18.dp, color = it) }
        langs.forEach { l -> Choice(l.pick, l.name, l.english, s, onUpdate) { HudText(l.code, size = 12.sp, color = it, spacing = 0.02.em, display = true, raw = true) } }
    }
    Group("HOW HOME READS") { Peek() }
    Note("MORE LANGUAGES ARE ON THE WAY")
}

@Composable
private fun Choice(pick: Language, name: String, sub: String, s: Settings, onUpdate: Update, mark: @Composable (androidx.compose.ui.graphics.Color) -> Unit) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val on = s.language == pick; val shape = RoundedCornerShape(20.dp)
    val lit = if (on) Modifier.background(accent.copy(alpha = .11f), shape).border(1.dp, accent.copy(alpha = .45f), shape) else Modifier.softPanel(20.dp)
    HudButton({ onUpdate { it.copy(language = pick) } }, Modifier.fillMaxWidth().clip(shape).then(lit).semantics { selected = on }.testTag("lang_${pick.name}"), label = name) {
        Row(Modifier.fillMaxWidth().padding(12.dp), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
            val ink = if (on) onColor(accent) else t.fg
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).then(if (on) Modifier.background(accent) else Modifier.softPanel(14.dp)), Alignment.Center) { mark(ink) }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                HudText(name, size = 15.sp, display = true, spacing = 0.01.em, raw = true)
                HudText(sub, size = 8.sp, color = t.dim, spacing = 0.14.em)
            }
            Box(Modifier.size(22.dp).clip(RoundedCornerShape(8.dp)).then(if (on) Modifier.background(accent) else Modifier.softPanel(8.dp)), Alignment.Center) {
                if (on) LineIcon(Icons.CHECK, size = 13.dp, color = onColor(accent), stroke = 2f)
            }
        }
    }
}

/** Home's clock line and two readouts in the language in use, so a pick shows at once what it changes. */
@Composable
private fun Peek() {
    val t = LocalTokens.current; val now = LocalDateTime.now()
    Column(Modifier.fillMaxWidth().softPanel(22.dp).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HudText(if (LocalPt.current) "PT-BR" else "EN", size = 7.sp, color = t.dim, spacing = 0.2.em, raw = true)
        HudText("%02d:%02d".format(now.hour, now.minute), size = 40.sp, display = true, spacing = 0.em)
        HudText("${Lingo.day(now.dayOfWeek)} · ${now.dayOfMonth} ${Lingo.month(now.month)}", size = 8.sp, color = t.dim, spacing = 0.22.em, raw = true)
        val greet = when (now.hour) { in 5..11 -> "GOOD MORNING"; in 12..17 -> "GOOD AFTERNOON"; else -> "GOOD EVENING" }
        listOf(Lucide.ATMOS to "RAIN IN 12 MIN", Lucide.SUN to greet).forEach { (icon, line) ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { LitIcon(icon, 24.dp); HudText(line, size = 8.5.sp, spacing = 0.18.em) }
        }
    }
}
