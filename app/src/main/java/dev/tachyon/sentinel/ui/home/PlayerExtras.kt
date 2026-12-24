package dev.tachyon.sentinel.ui.home

import androidx.compose.runtime.DisposableEffect
import android.os.Looper
import android.os.Handler
import android.database.ContentObserver
import android.media.AudioManager
import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Track
import dev.tachyon.sentinel.data.clockText
import dev.tachyon.sentinel.data.elapsed
import dev.tachyon.sentinel.data.sleepAt
import dev.tachyon.sentinel.system.SleepTimer
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens
import kotlinx.coroutines.delay

/** Tap or drag across to pick a point from 0 to 1. [live] reports while dragging; otherwise only where the finger lifts. */
@Composable
fun Modifier.scrub(onPick: ((Float) -> Unit)?, live: Boolean = false, onDrag: (Float?) -> Unit = {}): Modifier {
    if (onPick == null) return this
    val pick by rememberUpdatedState(onPick); val drag by rememberUpdatedState(onDrag)
    return semantics { setProgress { pick(it.coerceIn(0f, 1f)); true } }
        .pointerInput(live) { detectTapGestures { pick((it.x / size.width).coerceIn(0f, 1f)) } }
        .pointerInput(live) {
            var last = 0f
            detectHorizontalDragGestures(onDragEnd = { drag(null); if (!live) pick(last) }, onDragCancel = { drag(null) }) { c, _ ->
                c.consume(); last = (c.position.x / size.width).coerceIn(0f, 1f); drag(last); if (live) pick(last)
            }
        }
}

/** A thin bar; with [onSeek] it grows a finger-sized touch area and can be dragged to a new point. */
@Composable
internal fun Progress(value: Float, onSeek: ((Float) -> Unit)? = null, tag: String = "seek", live: Boolean = false, round: Boolean = false) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    var drag by remember { mutableStateOf<Float?>(null) }
    val shown = (drag ?: value).coerceIn(0f, 1f)
    val touch = if (onSeek == null) Modifier else Modifier.height(28.dp).testTag(tag)
        .semantics { progressBarRangeInfo = ProgressBarRangeInfo(shown, 0f..1f) }.scrub(onSeek, live) { drag = it }
    Box(Modifier.fillMaxWidth().then(touch), contentAlignment = Alignment.Center) {
        val shape = if (round) androidx.compose.foundation.shape.RoundedCornerShape(2.dp) else androidx.compose.ui.graphics.RectangleShape
        Box(Modifier.fillMaxWidth().height(if (drag != null || round) 4.dp else 2.dp).clip(shape).background(t.line(if (round) .12f else .15f))) {
            Box(Modifier.fillMaxWidth(shown).fillMaxHeight().clip(shape).background(accent))
        }
    }
}

/** The song after this one, the music volume and the sleep timer, under every player look. */
@Composable
internal fun PlayerExtras(track: Track, preview: Boolean) {
    val t = LocalTokens.current
    UpNext(track)
    val (volume, setVolume) = musicVolume(preview)
    val (label, running, step) = sleepTimer(track, preview)
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
        Caption("VOL")
        Box(Modifier.weight(1f).semantics { contentDescription = "Music volume" }) { Progress(volume, setVolume, "volume", live = true) }
        HudButton(step, Modifier.height(32.dp).border(1.dp, if (running) LocalAccent.current else t.line(.3f)).padding(horizontal = Gap.M).testTag("sleep"), label = SLEEP_LABEL) {
            HudText(label, size = 9.sp, color = if (running) t.fg else t.soft, spacing = 0.2.em)
        }
    }
}

internal const val SLEEP_LABEL = "Sleep timer: off, 15, 30 or 60 minutes, or the end of the song"

@Composable
internal fun UpNext(track: Track) {
    if (track.next.isNotBlank()) HudText("UP NEXT · ${track.next.uppercase()}", Modifier.testTag("upNext"), size = 10.sp, color = LocalTokens.current.soft, spacing = 0.3.em, maxLines = 1)
}

/** The music volume from 0 to 1, following the hardware keys, and a setter that moves it (only on a real player). */
@Composable
internal fun musicVolume(preview: Boolean): Pair<Float, (Float) -> Unit> {
    val ctx = LocalContext.current
    val live = !preview && !LocalInspectionMode.current
    val audio = remember { if (live) ctx.getSystemService(AudioManager::class.java) else null }
    val max = audio?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 15
    var volume by remember { mutableFloatStateOf(audio?.let { it.getStreamVolume(AudioManager.STREAM_MUSIC) / max.toFloat() } ?: .6f) }
    // the hardware keys change it too; Android notes every volume change in its system settings
    if (audio != null) DisposableEffect(Unit) {
        val watch = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(self: Boolean) { volume = audio.getStreamVolume(AudioManager.STREAM_MUSIC) / max.toFloat() }
        }
        ctx.contentResolver.registerContentObserver(android.provider.Settings.System.CONTENT_URI, true, watch)
        onDispose { ctx.contentResolver.unregisterContentObserver(watch) }
    }
    return volume to { v -> volume = v; audio?.setStreamVolume(AudioManager.STREAM_MUSIC, (v * max).toInt(), 0) }
}

/** The sleep timer's label, whether it runs, and a tap that steps it on: off, 15, 30, 60 minutes or the song's end. */
@Composable
internal fun sleepTimer(track: Track, preview: Boolean): Triple<String, Boolean, () -> Unit> {
    val live = !preview && !LocalInspectionMode.current
    val end by SleepTimer.end.collectAsState()
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    if (end != null) LaunchedEffect(end) { while (true) { now = System.currentTimeMillis(); delay(1000) } }
    val label = end?.let { "SLEEP ${clockText((it - now).coerceAtLeast(0))}" } ?: "SLEEP"
    return Triple(label, end != null) {
        if (live) {
            val pick = SleepTimer.choices[(SleepTimer.choices.indexOf(SleepTimer.choice) + 1) % SleepTimer.choices.size]
            val left = track.duration.takeIf { it > 0 }?.let { it - track.elapsed(SystemClock.elapsedRealtime()) }
            SleepTimer.set(pick, sleepAt(pick, System.currentTimeMillis(), left))
        }
    }
}
