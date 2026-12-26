package dev.tachyon.sentinel.ui.theme

import androidx.compose.ui.platform.LocalConfiguration
import dev.tachyon.sentinel.data.Lingo
import dev.tachyon.sentinel.data.isPt
import android.graphics.Typeface
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import dev.tachyon.sentinel.data.FontId
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.AppLook
import dev.tachyon.sentinel.data.silentAt
import dev.tachyon.sentinel.data.IconStyle
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.lerp
import androidx.compose.runtime.collectAsState
import java.io.File
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import dev.tachyon.sentinel.ui.LocalIconLook
import dev.tachyon.sentinel.ui.IconPack
import dev.tachyon.sentinel.ui.IconLook
import dev.tachyon.sentinel.data.UiIcons
import dev.tachyon.sentinel.system.Battery
import androidx.compose.runtime.produceState
import androidx.compose.runtime.getValue

val LocalTokens = staticCompositionLocalOf { DarkTokens }
val LocalAccent = staticCompositionLocalOf { Color(SENTINEL_RED) }
/** The second accent, for markers and bars that fill up; null with TWO ACCENTS off, where each spot keeps its usual color. */
val LocalAccent2 = staticCompositionLocalOf<Color?> { null }

/** TWO ACCENTS' rule: markers and things that fill up (ticks, now markers, bars, rings, progress, readout badges) wear the second accent; off, the first. */
@Composable
fun fill2(): Color = LocalAccent2.current ?: LocalAccent.current
val LocalDisplayFont = staticCompositionLocalOf<FontFamily> { FontFamily.Default }
val LocalTextFont = staticCompositionLocalOf<FontFamily> { FontFamily.Monospace }
val LocalMotion = staticCompositionLocalOf { true }
/** READING › HIGH CONTRAST: soft fills drop out and lines go solid. */
val LocalHighContrast = staticCompositionLocalOf { false }
val LocalLight = staticCompositionLocalOf { false }
val LocalNight = staticCompositionLocalOf { false }
/** True when the HUD speaks Portuguese; reading it redraws text when the language changes. */
val LocalPt = staticCompositionLocalOf { false }

private val mono = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
// night: each icon's brightness, drawn in the night red (D9473F), so color icons stop glaring
private val nightRed = ColorFilter.colorMatrix(ColorMatrix(FloatArray(20).also { m ->
    for ((row, k) in listOf(0 to .85f, 1 to .28f, 2 to .25f)) { m[row * 5] = .3f * k; m[row * 5 + 1] = .59f * k; m[row * 5 + 2] = .11f * k }
    m[18] = 1f
}))

/** How app icons are drawn: tinted red at night, gray for MONO, recolored into the palette for THEMED, as they are for COLOR. */
@Composable
fun iconFilter(style: IconStyle): ColorFilter? = when {
    LocalNight.current -> nightRed
    style == IconStyle.MONO -> mono
    style == IconStyle.THEMED -> themedTile().let { ColorFilter.colorMatrix(ColorMatrix(recolor(it, LocalAccent.current))) }
    else -> null
}

/** The tile behind a THEMED icon: the palette's background with a little of the accent. */
@Composable
fun themedTile(): Color = androidx.compose.ui.graphics.lerp(LocalTokens.current.bg, LocalAccent.current, .16f)

/** A color matrix that repaints an icon in two colors by its brightness: dark parts in [dark], light parts in [light]. */
fun recolor(dark: Color, light: Color): FloatArray {
    val c0 = floatArrayOf(dark.red, dark.green, dark.blue); val c1 = floatArrayOf(light.red, light.green, light.blue)
    return FloatArray(20).also { m ->
        for (k in 0..2) { val d = c1[k] - c0[k]; m[k * 5] = .299f * d; m[k * 5 + 1] = .587f * d; m[k * 5 + 2] = .114f * d; m[k * 5 + 4] = c0[k] * 255f }
        m[18] = 1f
    }
}

/** Tap feedback switches: vibration tick and the system click sound. */
data class Feedback(val haptics: Boolean, val sound: Boolean)
val LocalFeedback = staticCompositionLocalOf { Feedback(true, true) }

private fun loads(f: File) = f.exists() && runCatching { Typeface.Builder(f).build() }.getOrNull() != null

@Composable
fun HudTheme(s: Settings, hour: Int, customFont: File?, content: @Composable () -> Unit) = HudTheme(s, hour, customFont, null, content)

@Composable
fun HudTheme(s: Settings, hour: Int, customFont: File?, artAccent: Color?, content: @Composable () -> Unit) {
    val night = isNight(s, hour)
    val paper = !night && s.look == AppLook.PAPER && !s.oled
    val light = paper || (!night && isLight(s, hour, isSystemInDarkTheme()))
    val ctx = LocalContext.current; val you = !paper && s.palette == MATERIAL_YOU
    val display = remember(s.font, customFont) { fontFamily(resolveFont(s.font, customFont, ::loads, FontId.MICHROMA), customFont) }
    val text = remember(s.body, customFont) { fontFamily(resolveFont(s.body, customFont, ::loads, FontId.SHARE), customFont) }
    val pack by produceState<IconPack?>(null, s.uiIcons != UiIcons.SENTINEL) {
        if (s.uiIcons != UiIcons.SENTINEL) value = withContext(Dispatchers.IO) { runCatching { IconPack.keyline(ctx) }.getOrNull() }
    }
    val baseTokens = if (night) NightTokens else if (you) remember(light, ctx) { dynamicTokens(ctx, light) } else tokensFor(s, light)
    // ALBUM ART: the cover picks the accent while a song plays, kept readable on the palette's ground
    val art = if (s.accentFromArt && artAccent != null && !night) readableOnBg(artAccent, baseTokens.bg) else null
    val picked = if (night) Color(NIGHT_RED) else if (you) remember(light, ctx) { dynamicAccent(ctx, light) } else art ?: effectiveAccent(s, light)
    // a dark accent fine on a palette's navy or charcoal can vanish on OLED black
    val accent = if (s.oled && !light && !night) liftOnBlack(picked) else picked
    val pt = s.language.isPt(LocalConfiguration.current.locales[0]).also { Lingo.pt = it }
    Feel.k = s.motionFeel.k
    CompositionLocalProvider(
        LocalPt provides pt,
        LocalIconLook provides IconLook(s.uiIcons, s.iconSharp, s.iconWeight, pack),
        LocalTokens provides (if (night) NightTokens else (if (you) remember(light, ctx) { dynamicTokens(ctx, light) } else tokensFor(s, light)).let { if (s.oled && !light) it.oled(accent) else it }).let { if (s.highContrast) it.contrast() else it },
        LocalHighContrast provides s.highContrast,
        LocalAccent provides accent,
        // the second accent is lifted on OLED black like the first, or a dark one vanishes and only one accent shows
        LocalAccent2 provides (if (night || art != null) null else if (you) remember(light, ctx, s.twoAccents) { if (s.twoAccents) dynamicAccent2(ctx, light) else null } else secondAccent(s, light))?.let { if (s.oled && !light) liftOnBlack(it) else it },
        LocalDisplayFont provides display,
        LocalTextFont provides text,
        LocalMotion provides s.motion,
        LocalLight provides light,
        LocalNight provides night,
        LocalFeedback provides Feedback(s.haptics && !s.silentAt(hour), s.sound && !s.silentAt(hour)),
    ) { AdaptiveScale(content, s.textSize / 100f) }
}
