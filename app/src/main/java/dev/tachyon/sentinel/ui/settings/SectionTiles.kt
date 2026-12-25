package dev.tachyon.sentinel.ui.settings

import android.view.HapticFeedbackConstants
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.ExperimentalFoundationApi
import android.net.Uri
import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.BuildConfig
import dev.tachyon.sentinel.ui.home.LocalAppIcon
import dev.tachyon.sentinel.ui.home.AppIcon
import dev.tachyon.sentinel.data.visibleApps
import dev.tachyon.sentinel.data.AlphaMode
import dev.tachyon.sentinel.data.Sort
import kotlin.math.roundToInt
import dev.tachyon.sentinel.ui.home.WeatherPanel
import dev.tachyon.sentinel.ui.home.WeatherLine
import dev.tachyon.sentinel.system.WeatherSource
import dev.tachyon.sentinel.system.Atmos
import dev.tachyon.sentinel.system.Access
import dev.tachyon.sentinel.data.WxUnit
import dev.tachyon.sentinel.data.WxMode
import dev.tachyon.sentinel.data.WxSource
import dev.tachyon.sentinel.data.AppLook
import dev.tachyon.sentinel.ui.theme.LocalTextFont
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.BasicTextField
import dev.tachyon.sentinel.data.silentAt
import dev.tachyon.sentinel.data.label
import dev.tachyon.sentinel.data.PanelStyle
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.AutoBy
import dev.tachyon.sentinel.data.BarStyle
import dev.tachyon.sentinel.data.BlockLayout
import dev.tachyon.sentinel.data.Face
import dev.tachyon.sentinel.data.MAX_CITIES
import dev.tachyon.sentinel.data.MediaMode
import dev.tachyon.sentinel.data.Night
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.Theme
import dev.tachyon.sentinel.data.UpdateChannel
import dev.tachyon.sentinel.data.WordsStyle
import dev.tachyon.sentinel.data.applyThemeCode
import dev.tachyon.sentinel.data.backupStamp
import dev.tachyon.sentinel.data.daysAgo
import dev.tachyon.sentinel.data.faceScale
import dev.tachyon.sentinel.data.fitScale
import dev.tachyon.sentinel.data.themeCode
import dev.tachyon.sentinel.data.toggleCity
import dev.tachyon.sentinel.system.UpdateCheck
import dev.tachyon.sentinel.ui.launch.Boot
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.Hatch
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.Lucide
import dev.tachyon.sentinel.system.ShareSetup
import dev.tachyon.sentinel.ui.faces.FacePreview
import dev.tachyon.sentinel.ui.faces.clockState
import dev.tachyon.sentinel.ui.home.Header
import dev.tachyon.sentinel.ui.sheets.ChronoFormat
import dev.tachyon.sentinel.ui.sheets.CitySearch
import dev.tachyon.sentinel.ui.sheets.Update
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.readableAccent
import dev.tachyon.sentinel.ui.LitIcon
import dev.tachyon.sentinel.ui.theme.LocalMotion
import dev.tachyon.sentinel.ui.theme.LocalTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import dev.tachyon.sentinel.data.dockKeys
import dev.tachyon.sentinel.ui.theme.LocalDisplayFont
import java.time.LocalTime

/** The short line under each section's name on its tile. */
internal val tileLines = mapOf(
    "DISPLAY" to "THEME, NIGHT MODE AND MOTION", "PALETTE" to "THE COLORS OF THE WHOLE HUD", "CHRONO" to "CLOCK FACE AND TIME FORMAT", "TYPEFACE" to "THE TWO FONTS OF THE HUD",
    "ICONS" to "YOUR APPS' ICONS AND THE HUD'S", "WALLPAPER" to "BEHIND THE HOME", "APPEARANCE" to "THE HOME AND INDEX STYLES", "ATMOS" to "WEATHER ON THE HOME SCREEN", "HOME" to "WHAT THE HOME SCREEN SHOWS",
    "READOUTS" to "THE THREE SLOTS UNDER THE CLOCK", "DOCK" to "THE APPS AT THE BOTTOM", "VISUALIZER" to "THE PLAYER AND ITS BARS", "GESTURES" to "SWIPES, TAPS AND HOLDS",
    "INDEX" to "THE LIST OF EVERY APP", "HIDDEN UNITS" to "APPS KEPT OUT OF SIGHT", "SIGNALS" to "THE NOTIFICATION PANEL", "SYSTEM" to "SOUNDS, HAPTICS AND UPDATES",
    "IDENTITY" to "YOUR UNIT AND THE START-UP", "BACKUP" to "SAVE AND RESTORE EVERYTHING", "ACCESS" to "ONLY WHAT SENTINEL NEEDS",
    "LANGUAGE" to "THE LANGUAGE SENTINEL SPEAKS",
)

/**
 * The list of sections as tiles, two across per group: each section's icon in the accent (or the text color), what it is set to right now
 * at the top right, then its number, name and a short line. The settings search still lists the matching sections as rows.
 */
@Composable
fun SectionTiles(s: Settings, apps: List<AppEntry>, access: Access, grants: Grants, backups: List<String>, onOpen: (String) -> Unit) {
    val numbers = remember { sectionGroups.values.flatten().withIndex().associate { (i, title) -> title to (i + 1).toString().padStart(2, '0') } }
    Column(verticalArrangement = Arrangement.spacedBy(Gap.S)) {
        sectionGroups.forEach { (group, titles) ->
            Spacer(Modifier.height(Gap.S)); GroupLabel(group)
            titles.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
                    pair.forEach { title -> SectionTile(numbers.getValue(title), title, s, Modifier.weight(1f), { onOpen(title) }) { LiveValue(title, s, apps, access, grants, backups) } }
                    if (pair.size == 1) Box(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun SectionTile(num: String, title: String, s: Settings, modifier: Modifier, onOpen: () -> Unit, value: @Composable () -> Unit) {
    val t = LocalTokens.current; val ink = if (s.accentIcons) LocalAccent.current else t.fg; val shape = RoundedCornerShape(18.dp)
    HudButton(onOpen, modifier.height(118.dp).clip(shape).background(t.panel).border(1.dp, t.line(.12f), shape).testTag("section_$title"), label = "Open $title") {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                sectionIcons[title]?.let { LitIcon(it, 40.dp) }
                Spacer(Modifier.weight(1f))
                Box(Modifier.padding(start = Gap.S), Alignment.TopEnd) { value() }
            }
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                HudText(num, size = 8.sp, color = readableAccent(t.panel))
                HudText(title, size = 11.sp, display = true, spacing = 0.05.em, maxLines = 1)
            }
            HudText(tileLines[title].orEmpty(), Modifier.padding(top = 4.dp), size = 7.sp, color = t.dim, spacing = 0.12.em, maxLines = 2)
        }
    }
}

/** What a section is set to right now, drawn small: swatches, the time, "Aa" in the display font, the dock's apps, a count. */
@Composable
private fun LiveValue(title: String, s: Settings, apps: List<AppEntry>, access: Access, g: Grants, backups: List<String>) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val ink = if (s.accentIcons) accent else t.fg
    // a count reads in the accent, any other word stays quiet
    @Composable fun Word(text: String) = HudText(text, size = 8.sp, color = if (text.firstOrNull()?.isDigit() == true) readableAccent(t.panel) else t.dim, spacing = 0.14.em, maxLines = 1)
    when (title) {
        "DISPLAY" -> Word(when (s.look) { AppLook.PAPER -> "PAPER · ${s.theme.name}"; AppLook.SOFT -> s.theme.name; AppLook.CLASSIC -> "${s.theme.name} · CLASSIC" })
        "PALETTE" -> Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(accent, t.fg, t.dim).forEach { Box(Modifier.size(10.dp).clip(CircleShape).background(it).border(1.dp, t.line(.2f), CircleShape)) }
        }
        "CHRONO" -> {
            val now by produceState(LocalTime.now()) { while (true) { value = LocalTime.now(); delay(15_000) } }
            HudText("%02d:%02d".format(now.hour, now.minute), size = 13.sp, display = true, spacing = 0.04.em)
        }
        "TYPEFACE" -> HudText("Aa", size = 19.sp, display = true, spacing = 0.em)
        "ICONS" -> Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { LineIcon(Lucide.SHAPES, size = 14.dp, color = ink, stroke = 2f); LineIcon(Lucide.PALETTE, size = 14.dp, color = ink, stroke = 2f) }
        "WALLPAPER" -> Word(s.wallpaper.name.replace('_', ' '))
        "ATMOS" -> Word("°${s.wxUnit.name}")
        "APPEARANCE" -> Word(s.homeStyle.name)
        "READOUTS" -> Word(s.slots.joinToString(" ") { it.name })
        "DOCK" -> {
            val load = LocalAppIcon.current
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) { s.dockKeys.filter { k -> apps.any { it.key == k } }.take(3).forEach { AppIcon(it, s, { k -> load(k, s) }, 16.dp) } }
        }
        "VISUALIZER" -> Row(Modifier.height(14.dp), Arrangement.spacedBy(2.dp), Alignment.Bottom) {
            listOf(6, 11, 8, 14, 5, 9).forEach { Box(Modifier.width(3.dp).height(it.dp).clip(RoundedCornerShape(1.dp)).background(ink)) }
        }
        "INDEX" -> Word(when (s.sort) { Sort.AZ -> "A–Z"; Sort.ZA -> "Z–A"; else -> s.sort.name })
        "HIDDEN UNITS" -> Word(if (s.hidden.isEmpty()) "NONE" else "${s.hidden.size} HIDDEN")
        "SIGNALS" -> Word(s.panelStyle.name)
        "SYSTEM" -> Word(dev.tachyon.sentinel.BuildConfig.VERSION_NAME.substringAfterLast('-').replace("beta", "β"))
        "IDENTITY" -> Word(s.unitId)
        "BACKUP" -> Word(backups.mapNotNull { backupStamp(it)?.second }.maxOrNull()?.let { daysAgo(it, LocalDate.now()) } ?: "NONE YET")
        "LANGUAGE" -> Word(if (s.language == dev.tachyon.sentinel.data.Language.AUTO) "AUTO" else langs.first { it.pick == s.language }.code)
        "ACCESS" -> Word("${listOf(g.isHome, access.notifications, access.calendar, access.location, access.phone, access.usage, access.steps, access.lock, access.microphone, access.alerts, access.contacts).count { it }} / 11")
    }
}
