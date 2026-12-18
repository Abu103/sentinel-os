package dev.tachyon.sentinel.ui.theme

import android.content.Context
import androidx.compose.ui.graphics.Color

/** The palette that takes its colors from the phone's Material You theme (the wallpaper colors). */
const val MATERIAL_YOU = "MATERIAL YOU"

private fun Context.c(id: Int) = Color(getColor(id))

/** Surfaces from the system's dynamic neutrals; lines and frames take the dynamic accent. */
fun dynamicTokens(ctx: Context, light: Boolean): Tokens = with(ctx) {
    if (light) Tokens(c(android.R.color.system_neutral1_10), c(android.R.color.system_neutral1_50), c(android.R.color.system_neutral1_900),
        c(android.R.color.system_neutral2_600), c(android.R.color.system_neutral2_600), c(android.R.color.system_neutral1_700), c(android.R.color.system_accent1_600))
    else Tokens(c(android.R.color.system_neutral1_900), c(android.R.color.system_neutral1_800), c(android.R.color.system_neutral1_50),
        c(android.R.color.system_neutral2_300), c(android.R.color.system_neutral2_400), c(android.R.color.system_neutral1_200), c(android.R.color.system_accent1_200))
}

fun dynamicAccent(ctx: Context, light: Boolean) = ctx.c(if (light) android.R.color.system_accent1_600 else android.R.color.system_accent1_200)

/** Material You's second accent: the wallpaper's tertiary color. */
fun dynamicAccent2(ctx: Context, light: Boolean) = ctx.c(if (light) android.R.color.system_accent3_600 else android.R.color.system_accent3_200)
