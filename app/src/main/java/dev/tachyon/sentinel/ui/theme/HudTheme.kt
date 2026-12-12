package dev.tachyon.sentinel.ui.theme

import android.graphics.Typeface
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import dev.tachyon.sentinel.data.FontId
import dev.tachyon.sentinel.data.Settings
import java.io.File

val LocalTokens = staticCompositionLocalOf { DarkTokens }
val LocalAccent = staticCompositionLocalOf { Color(SENTINEL_RED) }
val LocalDisplayFont = staticCompositionLocalOf<FontFamily> { FontFamily.Default }
val LocalTextFont = staticCompositionLocalOf<FontFamily> { FontFamily.Monospace }
val LocalMotion = staticCompositionLocalOf { true }
val LocalLight = staticCompositionLocalOf { false }

/** Tap feedback switches: vibration tick and the system click sound. */
data class Feedback(val haptics: Boolean, val sound: Boolean)
val LocalFeedback = staticCompositionLocalOf { Feedback(true, true) }

private fun loads(f: File) = f.exists() && runCatching { Typeface.Builder(f).build() }.getOrNull() != null

@Composable
fun HudTheme(s: Settings, hour: Int, customFont: File?, content: @Composable () -> Unit) {
    val night = isNight(s, hour)
    val light = !night && isLight(s, hour, isSystemInDarkTheme())
    val ctx = LocalContext.current; val you = s.palette == MATERIAL_YOU
    val display = remember(s.font, customFont) { fontFamily(resolveFont(s.font, customFont, ::loads, FontId.MICHROMA), customFont) }
    val text = remember(s.body, customFont) { fontFamily(resolveFont(s.body, customFont, ::loads, FontId.SHARE), customFont) }
    CompositionLocalProvider(
        LocalTokens provides if (night) NightTokens else if (you) remember(light, ctx) { dynamicTokens(ctx, light) } else tokensFor(s, light),
        LocalAccent provides if (night) Color(NIGHT_RED) else if (you) remember(light, ctx) { dynamicAccent(ctx, light) } else effectiveAccent(s, light),
        LocalDisplayFont provides display,
        LocalTextFont provides text,
        LocalMotion provides s.motion,
        LocalLight provides light,
        LocalFeedback provides Feedback(s.haptics && !s.silent, s.sound && !s.silent),
        content = content,
    )
}
