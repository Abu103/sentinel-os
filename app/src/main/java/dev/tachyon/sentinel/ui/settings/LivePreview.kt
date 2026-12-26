package dev.tachyon.sentinel.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.Readout
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.GrainOverlay
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.faces.FacePreview
import dev.tachyon.sentinel.ui.faces.clockState
import dev.tachyon.sentinel.ui.home.LocalAppIcon
import dev.tachyon.sentinel.ui.home.Readouts
import dev.tachyon.sentinel.ui.home.StyledHome
import dev.tachyon.sentinel.ui.home.previewKit
import dev.tachyon.sentinel.ui.soft
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalTokens
import java.time.LocalDateTime

/** Sections whose settings change how home looks, so they carry the pinned live preview. APPEARANCE does its own. */
internal val livePreviewSections = setOf("DISPLAY", "PALETTE", "CHRONO", "ICONS", "HOME", "READOUTS", "DOCK")

/**
 * The compact sticky preview on the LOOK settings pages: a tiny live home in the picked look, theme, accent, home
 * style and grain; the selected clock face; and three sample readouts in the selected readout style. It sits outside
 * the list, so it stays put while the page scrolls and redraws only when a setting changes. Nothing inside it is live
 * to taps, and no frame allocates.
 */
@Composable
fun SettingsLivePreview(s: Settings, apps: List<AppEntry>, modifier: Modifier = Modifier) {
    val t = LocalTokens.current
    val load = LocalAppIcon.current
    val icon = remember(s, load) { { key: String -> load(key, s) } }
    val kit = previewKit(s, apps, icon)
    val clock = remember(s.h24, s.secs, s.date) { clockState(LocalDateTime.now(), s) }
    val slots = s.slots.ifEmpty { listOf(Readout.PWR, Readout.NOTIF, Readout.WX) }
    val values = mapOf(Readout.PWR to "82%", Readout.NOTIF to "03", Readout.WX to "24°", Readout.NET to "WIFI", Readout.STEPS to "3,265")
    Column(modifier.fillMaxWidth().background(t.bg).padding(horizontal = Gap.Page, vertical = 6.dp).testTag("livePreview")) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            // live mini home: look, theme, accent, home style, face and film grain
            val homeShape = RoundedCornerShape(7.dp)
            Box(Modifier.size(27.dp, 60.dp).clip(homeShape).background(t.bg).border(1.dp, t.line(.14f), homeShape)
                .testTag("livePreviewHome_${s.homeStyle.name}")) {
                Box(Modifier.fillMaxSize().clearAndSetSemantics { }.layout { m, c ->
                    val w = 360.dp.roundToPx(); val h = 780.dp.roundToPx()
                    val p = m.measure(Constraints.fixed(w, h))
                    layout(c.maxWidth, c.maxHeight) { p.placeWithLayer(0, 0) { scaleX = c.maxWidth / w.toFloat(); scaleY = scaleX; transformOrigin = TransformOrigin(0f, 0f) } }
                }) { StyledHome(kit) }
                if (s.grain) GrainOverlay()
                // the thumbnail is a picture, never a control: taps and drags stop here
                Box(Modifier.matchParentSize().pointerInput(Unit) { detectTapGestures { } })
            }
            // live clock face at a glance
            Box(Modifier.size(34.dp, 60.dp).testTag("livePreviewFace_${s.face.name}"), Alignment.Center) {
                FacePreview(clock, s, .1f)
            }
            // three sample readouts in the picked readout style, drawn at 2x and scaled to half
            Box(Modifier.size(112.dp, 62.dp).clip(RoundedCornerShape(6.dp)).background(t.line(.035f))
                .testTag("livePreviewReadout_${s.readoutStyle.name}")) {
                Box(Modifier.requiredSize(224.dp, 124.dp).clearAndSetSemantics { }
                    .graphicsLayer { scaleX = .5f; scaleY = .5f; transformOrigin = TransformOrigin(0f, 0f) }) {
                    Readouts(slots, values, false, Modifier.fillMaxWidth(), icons = s.readoutIcons, soft = s.soft, style = s.readoutStyle)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                HudText("LIVE PREVIEW", size = 7.sp, color = t.dim, spacing = 0.24.em, raw = true)
                HudText("${s.homeStyle.name} · ${s.theme.name} · ${s.readoutStyle.name}", size = 8.sp, spacing = 0.08.em, maxLines = 2, raw = true)
                HudText("${s.look.name} · ${s.face.name}${if (s.grain) " · GRAIN" else ""}", size = 7.sp, color = t.dim, spacing = 0.04.em, maxLines = 2, raw = true)
            }
        }
        Box(Modifier.padding(top = 6.dp).fillMaxWidth().height(1.dp).background(t.line(.08f)))
    }
}
