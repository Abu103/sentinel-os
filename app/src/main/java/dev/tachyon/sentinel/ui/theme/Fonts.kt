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
    FontId.GEIST -> res(R.font.geist)
    FontId.MANROPE -> res(R.font.manrope)
    FontId.JAKARTA -> res(R.font.jakarta)
    FontId.FIGTREE -> res(R.font.figtree)
    FontId.ONEST -> res(R.font.onest)
    FontId.INSTRUMENT -> res(R.font.instrument_sans)
    FontId.HANKEN -> res(R.font.hanken)
    FontId.DMSANS -> res(R.font.dm_sans)
    FontId.NUNITO -> res(R.font.nunito)
    FontId.QUICKSAND -> res(R.font.quicksand)
    FontId.COMFORTAA -> res(R.font.comfortaa)
    FontId.VARELA -> res(R.font.varela_round)
    FontId.MPLUS -> res(R.font.mplus_rounded)
    FontId.FREDOKA -> res(R.font.fredoka)
    FontId.DOSIS -> res(R.font.dosis)
    FontId.RUBIK -> res(R.font.rubik)
    FontId.ZENMARU -> res(R.font.zen_maru)
    FontId.GEISTMONO -> res(R.font.geist_mono)
    FontId.MARTIAN -> res(R.font.martian_mono)
    FontId.DMMONO -> res(R.font.dm_mono)
    FontId.FIRA -> res(R.font.fira_code)
    FontId.REDHAT -> res(R.font.red_hat_mono)
    FontId.AZERET -> res(R.font.azeret_mono)
    FontId.KODE -> res(R.font.kode_mono)
    FontId.SOMETYPE -> res(R.font.sometype_mono)
    FontId.MAJOR -> res(R.font.major_mono)
    FontId.DOTO -> res(R.font.doto)
    FontId.SYSTEM -> FontFamily.Default
    FontId.CUSTOM -> customFile?.let { FontFamily(Font(it)) } ?: FontFamily.Default
}

// the 1.3 fonts are one weight each, cut to Latin with accents
private fun res(id: Int) = FontFamily(Font(id))

/** The heavy grotesk that TAPE, TERMINAL and SLAB always use, whatever typeface the rest of the HUD has. */
val ArchivoBlack = FontFamily(Font(R.font.archivo_black))

/** The soft serif a few APPEARANCE clocks (BRIEF's SENTENCE, SERIF and NEXT UP, POSTER's MASTHEAD) are set in. */
val InstrumentSerif = FontFamily(Font(R.font.instrument_serif), Font(R.font.instrument_serif_italic, style = androidx.compose.ui.text.font.FontStyle.Italic))
