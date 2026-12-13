package dev.tachyon.sentinel.ui.sheets

import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import dev.tachyon.sentinel.data.signalRows
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.layout.height
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.Signal
import dev.tachyon.sentinel.data.label
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.brackets
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.iconFilter
import dev.tachyon.sentinel.ui.theme.LocalMotion
import dev.tachyon.sentinel.ui.theme.LocalTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import dev.tachyon.sentinel.ui.theme.Gap


/** SIGNALS: the notification panel that drops from the top. */
@Composable
fun SignalsPanel(
    signals: List<Signal>, apps: List<AppEntry>, s: Settings, icon: (AppEntry?, String) -> ImageBitmap?,
    onOpen: (Signal) -> Unit, onClear: () -> Unit, onClose: () -> Unit, onDismiss: (Signal) -> Unit = {}, update: UpdateCard? = null,
) {
    val scope = rememberCoroutineScope()
    val t = LocalTokens.current; val accent = LocalAccent.current
    val motion = LocalMotion.current
    val drop = remember { Animatable(if (motion) 1f else 0f) }
    LaunchedEffect(Unit) { drop.animateTo(0f, tween(400, easing = CubicBezierEasing(.2f, .8f, .2f, 1f))) }
    val appFor = remember(apps) { apps.associateBy { it.pkg to it.userId } }
    var open by remember { mutableStateOf(emptySet<String>()) }
    val rows = remember(signals, open, s.groupSignals) { signalRows(signals, open, s.groupSignals) }
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .6f)).clickable(remember { MutableInteractionSource() }, null, onClickLabel = "Close signals", onClick = onClose))
        Column(
            Modifier.fillMaxWidth().graphicsLayer { translationY = -size.height * drop.value }.background(t.panel)
                .pointerInput(Unit) { detectTapGestures { } }
                .drawBehind { drawLine(t.line(.35f), Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx()) }
                .statusBarsPadding().padding(start = Gap.Page, end = Gap.Page, top = Gap.L, bottom = Gap.M),
            verticalArrangement = Arrangement.spacedBy(Gap.M),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
                HudText("SIGNALS", size = 18.sp, display = true, spacing = 0.08.em)
                Caption("${signals.size.toString().padStart(2, '0')} ACTIVE", color = accent)
            }
            update?.let { PinnedUpdate(it) }
            if (signals.isEmpty()) Caption("NO ACTIVE SIGNALS", Modifier.padding(vertical = Gap.L))
            LazyColumn(Modifier.heightIn(max = 460.dp)) {
                items(rows, key = { it.key }) { row ->
                    val sig = row.sig; val head = row.group > 0
                    val dismiss = { if (head) signals.filter { "${it.pkg}/${it.userId}" == row.id }.forEach(onDismiss) else onDismiss(sig) }
                    val app = appFor[sig.pkg to sig.userId]
                    val name = app?.label(s) ?: sig.app.ifBlank { sig.pkg }.uppercase()
                    // swipe sideways past a third of the width to dismiss; a shorter swipe springs back
                    val dx = remember { Animatable(0f) }
                    HudButton({ if (head) open = if (row.id in open) open - row.id else open + row.id else onOpen(sig) }, Modifier.fillMaxWidth().heightIn(min = 56.dp)
                        .padding(start = if (row.inGroup) 28.dp else 0.dp).then(if (head) Modifier.testTag("group_${sig.pkg}") else Modifier)
                        .graphicsLayer { translationX = dx.value; alpha = 1f - (abs(dx.value) / size.width).coerceIn(0f, 1f) }
                        .pointerInput(sig.key) {
                            detectHorizontalDragGestures(
                                onDragEnd = { scope.launch {
                                    if (abs(dx.value) > size.width / 3f) { dx.animateTo(sign(dx.value) * size.width); dismiss() } else dx.animateTo(0f)
                                } },
                                onDragCancel = { scope.launch { dx.animateTo(0f) } },
                            ) { change, d -> change.consume(); scope.launch { dx.snapTo(dx.value + d) } }
                        }
                        .drawBehind { drawLine(t.line(.1f), Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx()) }) {
                        Row(Modifier.fillMaxWidth().padding(vertical = Gap.S), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                            Box(Modifier.size(if (row.inGroup) 32.dp else 40.dp).border(1.dp, if (row.inGroup) t.line(.3f) else accent), Alignment.Center) {
                                // apps without a launcher entry (screenshots, system) still have an icon; both are kept, not reloaded each time
                                val bmp by produceState<ImageBitmap?>(null, app?.key, sig.pkg) { value = withContext(Dispatchers.IO) { icon(app, sig.pkg) } }
                                bmp?.let { Image(it, null, Modifier.size(22.dp), colorFilter = iconFilter(s.iconStyle)) }
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
                                if (!row.inGroup) Row(horizontalArrangement = Arrangement.spacedBy(Gap.S), verticalAlignment = Alignment.CenterVertically) {
                                    HudText(name, size = 12.sp, display = true, spacing = 0.06.em)
                                    if (head) HudText("×${row.group} ${if (row.id in open) "▴" else "▾"}", size = 10.sp, color = accent, spacing = 0.1.em)
                                }
                                HudText(if (s.previews) listOf(sig.title, sig.text).filter { it.isNotBlank() }.joinToString(" — ") else "CONTENT HIDDEN",
                                    size = 11.sp, color = t.dim, spacing = 0.02.em, maxLines = 2)
                            }
                            HudButton(dismiss, Modifier.size(44.dp), label = if (head) "Dismiss all ${row.group} from $name" else "Dismiss $name") { LineIcon(Icons.CLOSE, size = 14.dp, color = t.dim) }
                        }
                    }
                }
            }
            // CLEAR sits at the bottom right, where the thumb already is, beside CLOSE
            Box(Modifier.fillMaxWidth(), Alignment.Center) {
                HudButton(onClose, Modifier.fillMaxWidth().height(48.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Gap.S), verticalAlignment = Alignment.CenterVertically) {
                        LineIcon(Icons.UP, size = 14.dp, color = t.dim); Caption("CLOSE")
                    }
                }
                if (signals.isNotEmpty()) HudButton(onClear, Modifier.align(Alignment.CenterEnd).height(48.dp).brackets(t.fg).testTag("clearSignals")) {
                    HudText("CLEAR", Modifier.padding(horizontal = Gap.L), color = t.soft, spacing = 0.25.em)
                }
            }
        }
    }
}

/** The pinned update at the top of SIGNALS; null when there is nothing unread. */
class UpdateCard(
    val version: String, val updated: String, val lines: List<String>, val onChangelog: () -> Unit, val onRead: () -> Unit,
    val note: String = "PINNED UNTIL YOU MARK IT READ", val primary: String = "FULL CHANGELOG", val secondary: String = "MARK READ",
)

@Composable
private fun PinnedUpdate(u: UpdateCard) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    Column(Modifier.fillMaxWidth().background(t.bg).border(1.dp, accent).padding(Gap.M).testTag("pinnedUpdate"), verticalArrangement = Arrangement.spacedBy(Gap.M)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Gap.M), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).border(1.dp, accent), Alignment.Center) { LineIcon(Icons.UPDATE, size = 20.dp) }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
                HudText("SENTINEL OS · v${u.version}", size = 12.sp, display = true, spacing = 0.06.em)
                HudText("${u.updated} · ${u.note}", size = 11.sp, color = t.dim, spacing = 0.04.em, maxLines = 2)
            }
        }
        // the lines and buttons sit under the title, clear of the icon
        Column(Modifier.padding(start = 52.dp), verticalArrangement = Arrangement.spacedBy(Gap.S)) {
            u.lines.forEach { line ->
                Row(horizontalArrangement = Arrangement.spacedBy(Gap.S)) { HudText("›", size = 11.sp, color = accent); HudText(line, size = 11.sp, color = t.soft, spacing = 0.04.em, maxLines = 2) }
            }
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
                HudButton(u.onChangelog, Modifier.weight(1.4f).height(44.dp).background(t.fg)) { HudText(u.primary, size = 10.sp, color = t.bg, spacing = 0.2.em) }
                HudButton(u.onRead, Modifier.weight(1f).height(44.dp).border(1.dp, t.line(.3f)).testTag("markRead")) { HudText(u.secondary, size = 10.sp, spacing = 0.2.em) }
            }
        }
    }
}
