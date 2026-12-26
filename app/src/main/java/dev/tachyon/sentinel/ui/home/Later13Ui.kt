package dev.tachyon.sentinel.ui.home

import dev.tachyon.sentinel.ui.theme.fill2
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.DayPlan
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.dayPos
import dev.tachyon.sentinel.data.label
import dev.tachyon.sentinel.data.focusSheetKeep
import dev.tachyon.sentinel.data.zoneCity
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.LitIcon
import dev.tachyon.sentinel.ui.Lucide
import dev.tachyon.sentinel.ui.softPanel
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

private fun mins(m: Int) = if (m >= 60) "${m / 60} H ${m % 60} MIN" else "$m MIN"

/** DAY LINE: a block per event from 06:00 to midnight; past ones dim, the next lit, an accent marker for now. A tap shows the block's card. */
@Composable
fun DayLine(plans: List<DayPlan>, modifier: Modifier = Modifier) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val now = LocalTime.now().let { it.hour + it.minute / 60f }
    val next = plans.firstOrNull { it.to > now }
    var picked by remember { mutableStateOf<DayPlan?>(null) }
    Column(modifier.fillMaxWidth().padding(horizontal = Gap.Page).testTag("dayLine"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        (picked ?: next)?.let { p ->
            val line = when {
                p.from <= now && p.to > now -> "NOW · ENDS IN ${mins(((p.to - now) * 60).toInt())}"
                p.from > now -> "NEXT · IN ${mins(((p.from - now) * 60).toInt())}"
                else -> "DONE"
            }
            Row(Modifier.fillMaxWidth().softPanel(14.dp).padding(12.dp, 10.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                HudText(p.title.uppercase(), Modifier.weight(1f), size = 9.sp, spacing = 0.12.em, raw = true)
                HudText(line, size = 7.5.sp, color = accent, spacing = 0.14.em)
            }
        } ?: HudText("NOTHING LEFT TODAY", size = 8.sp, color = t.dim, spacing = 0.16.em)
        BoxWithConstraints(Modifier.fillMaxWidth().height(30.dp)) {
            val w = maxWidth
            Box(Modifier.fillMaxWidth().height(2.dp).align(Alignment.Center).background(t.line(.12f)))
            plans.forEach { p ->
                val x0 = dayPos(p.from); val x1 = dayPos(p.to).coerceAtLeast(x0 + .012f)
                val color = when { p.to <= now -> t.line(.18f); p == next -> fill2(); else -> t.line(.45f) }
                Box(Modifier.offset(w * x0).width(w * (x1 - x0)).height(18.dp).align(Alignment.CenterStart).clip(RoundedCornerShape(5.dp)).background(color)
                    .clickable { picked = if (picked == p) null else p })
            }
            Box(Modifier.offset(w * dayPos(now) - 1.dp).size(2.dp, 30.dp).background(fill2()))
        }
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { listOf("06", "12", "18", "24").forEach { HudText(it, size = 7.sp, color = t.mute, spacing = 0.1.em) } }
    }
}

/** BEDTIME: home winds down, dimmer, with the sleep window on top; touches still reach it underneath. */
@Composable
fun BedtimeVeil(s: Settings) {
    val t = LocalTokens.current
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .38f))) {
        Row(Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 10.dp).softPanel(16.dp).padding(14.dp, 8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            LitIcon(Lucide.MOON, 22.dp)
            HudText("BEDTIME · %02d:00 – %02d:00".format(s.bedFrom, s.bedTo), size = 8.sp, color = t.dim, spacing = 0.16.em)
        }
    }
}

/** TRAVEL MODE: away from home's time zone, home's time sits under the clock as a second one. */
@Composable
fun TravelLine(s: Settings, now: ZonedDateTime, modifier: Modifier = Modifier) {
    val home = runCatching { now.withZoneSameInstant(ZoneId.of(s.homeZone)) }.getOrNull() ?: return
    val gap = (now.offset.totalSeconds - home.offset.totalSeconds) / 3600
    Row(modifier.softPanel(14.dp).padding(12.dp, 8.dp).testTag("travelLine"), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        LitIcon(Lucide.GLOBE, 22.dp)
        HudText("HOME · %s %02d:%02d · %+d H".format(zoneCity(s.homeZone), home.hour, home.minute, -gap), size = 8.sp, spacing = 0.14.em)
    }
}

/** FOCUS MODE's bar while it runs: what's left, and END EARLY, which needs a long press. */
@Composable
fun FocusBar(until: Long, onEnd: () -> Unit, modifier: Modifier = Modifier) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    var left by remember { mutableStateOf(until - System.currentTimeMillis()) }
    LaunchedEffect(until) { while (left > 0) { kotlinx.coroutines.delay(1000); left = until - System.currentTimeMillis() } }
    Row(modifier.softPanel(16.dp).padding(start = 12.dp, end = 4.dp).height(44.dp).testTag("focusBar"), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        LitIcon(Lucide.TIMER, 22.dp, hot = true)
        HudText("FOCUS · %d:%02d LEFT".format(left.coerceAtLeast(0) / 60_000, left.coerceAtLeast(0) / 1000 % 60), size = 8.5.sp, spacing = 0.14.em)
        HudButton({}, Modifier.height(36.dp), label = "Hold to end focus early", onLongClick = onEnd) {
            HudText("HOLD TO END", Modifier.padding(horizontal = 10.dp), size = 7.5.sp, color = accent, spacing = 0.14.em)
        }
    }
}

/** FOCUS MODE: pick the apps you need and how long; everything else locks until the timer ends. */
@Composable
fun FocusSheet(apps: List<AppEntry>, s: Settings, icon: (String) -> ImageBitmap?, onStart: (List<String>, Int) -> Unit, onClose: () -> Unit) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val list = remember(apps, s) { apps.filter { it.key !in s.hidden && it.key !in s.privateApps }.sortedBy { it.label(s) } }
    var keep by remember { mutableStateOf(focusSheetKeep(s).filter { key -> list.any { it.key == key } }.toSet()) }
    var minutes by remember { mutableStateOf(25) }
    dev.tachyon.sentinel.ui.sheets.Sheet(onClose) {
        HudText("FOCUS MODE", size = 14.sp, display = true, spacing = 0.08.em)
        HudText("PICK THE APPS YOU NEED · THE REST LOCK UNTIL IT ENDS", size = 7.5.sp, color = t.dim, spacing = 0.14.em, maxLines = 2)
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), Arrangement.spacedBy(6.dp)) {
            listOf(25, 50, 90).forEach { m ->
                val on = minutes == m
                HudButton({ minutes = m }, Modifier.weight(1f).height(38.dp).clip(RoundedCornerShape(12.dp)).background(if (on) t.fg else t.line(.06f)), label = "$m minutes") {
                    HudText("$m MIN", Modifier.align(Alignment.Center), size = 8.sp, color = if (on) t.bg else t.fg, spacing = 0.14.em)
                }
            }
        }
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 320.dp)) {
            items(list, key = { it.key }) { a ->
                val on = a.key in keep
                HudButton({ keep = if (on) keep - a.key else keep + a.key }, Modifier.fillMaxWidth().testTag("focusPick_${a.key}"), label = a.label(s)) {
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                        AppIcon(a.key, s, icon, 30.dp)
                        HudText(a.label(s), Modifier.weight(1f), size = 9.sp, spacing = 0.12.em, raw = true)
                        Box(Modifier.size(16.dp).clip(RoundedCornerShape(5.dp)).background(if (on) accent else t.line(.14f)))
                    }
                }
            }
        }
        HudButton({ onStart(keep.toList(), minutes) }, Modifier.fillMaxWidth().padding(top = 10.dp).height(48.dp).clip(RoundedCornerShape(16.dp)).background(t.fg).testTag("startFocus"), label = "Start focus") {
            HudText("START · ${keep.size} APPS", Modifier.align(Alignment.Center), size = 9.sp, color = t.bg, spacing = 0.16.em)
        }
    }
}

/** NOTIFICATION GLOW: a soft glow runs round the screen's edge in [color] each time [beat] changes, then fades. */
@Composable
fun EdgeGlow(beat: Any?, color: Color) {
    val glow = remember { Animatable(0f) }
    LaunchedEffect(beat) {
        if (beat == null) return@LaunchedEffect
        glow.snapTo(0f); glow.animateTo(1f, tween(380)); glow.animateTo(0f, tween(1400))
    }
    Box(Modifier.fillMaxSize().drawBehind {
        val a = glow.value
        if (a <= 0f) return@drawBehind
        for (i in 1..6) {
            val w = (i * 5).dp.toPx()
            drawRoundRect(color.copy(alpha = a * .16f / i), Offset(w / 2, w / 2), Size(size.width - w, size.height - w), CornerRadius(36.dp.toPx()), style = Stroke(w))
        }
    })
}

private val greys = HashMap<Int, ImageBitmap>()

/** A locked app's icon in FOCUS MODE: grey and faint, made once per icon. */
fun greyed(img: ImageBitmap): ImageBitmap = greys.getOrPut(System.identityHashCode(img)) {
    runCatching {
        val src = img.asAndroidBitmap().let { if (it.config == Bitmap.Config.HARDWARE) it.copy(Bitmap.Config.ARGB_8888, false) else it }
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        Canvas(out).drawBitmap(src, 0f, 0f, Paint().apply { colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) }); alpha = 110 })
        out.asImageBitmap()
    }.getOrDefault(img)
}
