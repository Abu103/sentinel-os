package dev.tachyon.sentinel.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import dev.tachyon.sentinel.R
import dev.tachyon.sentinel.data.FontId
import java.io.File

/** CUSTOM only survives when its file is there and loads; otherwise [fallback]. */
fun resolveFont(id: FontId, customFile: File?, isValid: (File) -> Boolean, fallback: FontId): FontId =
    if (id == FontId.CUSTOM && (customFile == null || !isValid(customFile))) fallback else id

fun fontFamily(id: FontId, customFile: File?): FontFamily = when (id) {
    FontId.MICHROMA -> FontFamily(Font(R.font.michroma))
    FontId.ORBITRON -> FontFamily(Font(R.font.orbitron, FontWeight.Medium))
    FontId.CHAKRA -> FontFamily(Font(R.font.chakra_petch_medium, FontWeight.Medium))
    FontId.RAJDHANI -> FontFamily(Font(R.font.rajdhani_semibold, FontWeight.SemiBold))
    FontId.AUDIOWIDE -> FontFamily(Font(R.font.audiowide))
    FontId.OXANIUM -> FontFamily(Font(R.font.oxanium, FontWeight.Medium))
    FontId.GSANS -> FontFamily(Font(R.font.google_sans, FontWeight.Medium))
    FontId.ARCHIVO -> ArchivoBlack
    FontId.SPACE -> FontFamily(Font(R.font.space_mono))
    FontId.VT323 -> FontFamily(Font(R.font.vt323))
    FontId.PLEX -> FontFamily(Font(R.font.ibm_plex_mono))
    FontId.SHARE -> FontFamily(Font(R.font.share_tech_mono))
    FontId.INTER -> FontFamily(Font(R.font.inter, FontWeight.Medium))
    FontId.JET -> FontFamily(Font(R.font.jetbrains_mono))
    FontId.SYSTEM -> FontFamily.Default
    FontId.CUSTOM -> customFile?.let { FontFamily(Font(it)) } ?: FontFamily.Default
}

/** The heavy grotesk that TAPE, TERMINAL and SLAB always use, whatever typeface the rest of the HUD has. */
val ArchivoBlack = FontFamily(Font(R.font.archivo_black))
