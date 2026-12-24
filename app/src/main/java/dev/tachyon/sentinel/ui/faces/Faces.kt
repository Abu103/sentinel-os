package dev.tachyon.sentinel.ui.faces

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.CustomAccessibilityAction
import dev.tachyon.sentinel.data.tapsDate
import dev.tachyon.sentinel.data.fitScale
import dev.tachyon.sentinel.data.faceScale
import androidx.compose.ui.platform.LocalConfiguration
import dev.tachyon.sentinel.data.round
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import dev.tachyon.sentinel.ui.theme.ArchivoBlack
import dev.tachyon.sentinel.ui.theme.LocalDisplayFont
import dev.tachyon.sentinel.ui.theme.LocalTextFont
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.tachyon.sentinel.data.Face
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.theme.LocalScale

/** The 300 dp clock area. Tapping it opens the quick config. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ClockFace(state: ClockState, s: Settings, onClick: () -> Unit, modifier: Modifier = Modifier, onHold: (() -> Unit)? = null, onDate: (() -> Unit)? = null) {
    // home has Gap.Page (24 dp) of padding each side
    val k = fitScale(s.faceScale, (LocalConfiguration.current.screenWidthDp / LocalScale.current).toInt() - 48)
    val tap = onClick
    val taps = if (onDate == null) Modifier.combinedClickable(remember { MutableInteractionSource() }, null, onClickLabel = "Month and clock settings", role = Role.Button,
        onLongClickLabel = "Switch the clock face".takeIf { onHold != null }, onLongClick = onHold, onClick = onClick)
    // with its own date target, a tap under the time goes to the date
    else Modifier.pointerInput(onClick, onHold, onDate, s.face.round) {
        detectTapGestures(onLongPress = onHold?.let { h -> { h() } }) { p -> if (tapsDate(p.y, size.height.toFloat(), s.face.round)) onDate() else onClick() }
    }.semantics {
        role = Role.Button
        onClick("Clock") { tap(); true }
        onHold?.let { h -> onLongClick("Switch the clock face") { h(); true } }
        customActions = listOf(CustomAccessibilityAction("Date") { onDate(); true })
    }
    Box(
        modifier.width(300.dp * k).then(if (s.face.round) Modifier.height(300.dp * k) else Modifier.height(IntrinsicSize.Min)).then(taps),
    ) {
        // the face is a 300 dp drawing scaled as a whole by its size setting; the phone's font-size setting must not grow its digits past the box
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density * k, 1f)) { FaceContent(state, s) }
    }
}

/** A face drawn small at [scale] of its 300 dp size, for the face switcher. */
@Composable
fun FacePreview(state: ClockState, s: Settings, scale: Float, modifier: Modifier = Modifier) =
    Box(modifier.width(300.dp * scale).then(if (s.face.round) Modifier.height(300.dp * scale) else Modifier.height(IntrinsicSize.Min)), contentAlignment = androidx.compose.ui.Alignment.Center) {
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density * scale, 1f)) { FaceContent(state, s) }
    }

@Composable
private fun FaceContent(state: ClockState, s: Settings) {
    // TAPE, TERMINAL and SLAB are plain readouts: they keep one heavy grotesk whatever typeface is picked
    if (s.face == Face.TAPE || s.face == Face.TERMINAL || s.face == Face.SLAB)
        return CompositionLocalProvider(LocalDisplayFont provides ArchivoBlack, LocalTextFont provides ArchivoBlack) { FaceBody(state, s) }
    FaceBody(state, s)
}

@Composable
private fun FaceBody(state: ClockState, s: Settings) {
    when (s.face) {
        Face.ORBIT -> OrbitFace(state, s)
        Face.DIAL -> DialFace(state, s)
        Face.BLOCK -> BlockFace(state, s)
        Face.TAPE -> TapeFace(state, s)
        Face.WORDS -> WordsFace(state, s)
        Face.BINARY -> BinaryFace(state, s)
        Face.SEGMENT -> SegmentFace(state, s)
        Face.TERMINAL -> TerminalFace(state, s)
        Face.MATRIX -> MatrixFace(state, s)
        Face.ROLL -> RollFace(state, s)
        Face.SLAB -> SlabFace(state, s)
        Face.RADAR -> RadarFace(state, s)
        Face.ECLIPSE -> EclipseFace(state, s)
        Face.RELIEF -> ReliefFace(state, s)
        Face.COORD -> CoordFace(state, s)
    }
}
