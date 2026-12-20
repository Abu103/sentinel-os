package dev.tachyon.sentinel.ui.settings

import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import dev.tachyon.sentinel.data.PlayerLook
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.Track
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.home.PlayerBody
import dev.tachyon.sentinel.ui.sheets.Update
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens

/** Player looks new in 1.3, tagged in the picker. */
private val fresh = setOf(PlayerLook.VINYL, PlayerLook.TAPE, PlayerLook.ORBIT, PlayerLook.TILES)

/** PLAYER: the full player in each look, shrunk into phone-shaped cards and playing a demo track; a tap picks one. */
@Composable
fun PlayerLookGroup(s: Settings, onUpdate: Update) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val art = remember(accent) { demoArt(accent.toArgb()) }
    val demo = remember(art) { Track("Low Orbit", "Halcyon 9", art, playing = true, app = "Music", duration = 254_000, position = 83_000, updatedAt = SystemClock.elapsedRealtime()) }
    Column(verticalArrangement = Arrangement.spacedBy(Gap.S)) {
        GroupLabel("PLAYER")
        // three to a row; a short last row keeps the cards the same size
        PlayerLook.entries.chunked(3).forEach { row -> Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
            row.forEach { look ->
                val on = s.playerLook == look; val shape = RoundedCornerShape(12.dp)
                Column(Modifier.weight(1f), Arrangement.spacedBy(Gap.S), Alignment.CenterHorizontally) {
                    BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(360 / 780f).clip(shape).background(t.panel).border(if (on) 2.dp else 1.dp, if (on) t.fg else t.line(.18f), shape)) {
                        val k = maxWidth / 360.dp
                        // the real player at phone size, scaled down to the card
                        Box(Modifier.requiredSize(360.dp, 780.dp).graphicsLayer { scaleX = k; scaleY = k }.clearAndSetSemantics { }) {
                            Column(Modifier.fillMaxSize().padding(start = Gap.Page, end = Gap.Page, top = Gap.L, bottom = Gap.Xl), Arrangement.spacedBy(Gap.L, Alignment.Bottom)) {
                                PlayerBody(demo, false, {}, {}, {}, s.copy(playerLook = look), preview = true)
                            }
                        }
                        HudButton({ onUpdate { it.copy(playerLook = look) } }, Modifier.fillMaxSize().testTag("player_${look.name}"), label = "${look.name} player") { }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(Gap.Xs)) {
                        HudText(look.name, size = 10.sp, color = if (on) t.fg else t.dim, spacing = 0.2.em)
                        if (look in fresh) HudText("NEW", size = 10.sp, color = accent, spacing = 0.2.em)
                    }
                }
            }
            repeat(3 - row.size) { Box(Modifier.weight(1f)) }
        } }
        Note("VIDEO APPS KEEP THE CLASSIC PLAYER")
    }
}

/** Stand-in album art for the previews: soft rings around a glow, in the accent. */
private fun demoArt(accent: Int): Bitmap {
    val n = 360f; val bmp = Bitmap.createBitmap(360, 360, Bitmap.Config.ARGB_8888); val c = android.graphics.Canvas(bmp)
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    p.shader = LinearGradient(0f, 0f, n, n, ColorUtils.blendARGB(accent, Color.Black.toArgb(), .72f), ColorUtils.blendARGB(accent, Color.Black.toArgb(), .93f), Shader.TileMode.CLAMP)
    c.drawRect(0f, 0f, n, n, p); p.shader = null
    p.style = Paint.Style.STROKE; p.strokeWidth = 2f
    for (k in 0 until 5) { p.color = ColorUtils.setAlphaComponent(accent, 30 + k * 18); c.drawCircle(n * .64f, n * .4f, n * (.5f - k * .08f), p) }
    p.style = Paint.Style.FILL
    p.shader = RadialGradient(n * .64f, n * .4f, n * .22f, accent, ColorUtils.setAlphaComponent(accent, 0), Shader.TileMode.CLAMP)
    c.drawCircle(n * .64f, n * .4f, n * .22f, p)
    return bmp
}
