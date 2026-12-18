package dev.tachyon.sentinel.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.key

/**
 * A named set of accent colors, shown as one collapsing list in DISPLAY. Themed palettes also carry dark and light
 * surfaces, and may swap each accent for its twin on the other side ([darkHex] / [lightHex], same order as [colors]).
 */
data class Palette(
    val name: String, val colors: List<Pair<String, Long>>, val dark: Tokens? = null, val light: Tokens? = null,
    val darkHex: List<Long>? = null, val lightHex: List<Long>? = null, val pair: Pair<Long, Long>? = null,
)

private fun surfaces(bg: Long, panel: Long, fg: Long, dim: Long, mute: Long, soft: Long) =
    Tokens(Color(bg), Color(panel), Color(fg), Color(dim), Color(mute), Color(soft), Color(fg))

private fun p(name: String, dark: Tokens, light: Tokens, vararg colors: Pair<String, Long>) = Palette(name, colors.toList(), dark, light)

private val flavorNames = listOf("ROSEWATER", "FLAMINGO", "PINK", "MAUVE", "RED", "MAROON", "PEACH", "YELLOW", "GREEN", "TEAL", "SKY", "SAPPHIRE", "BLUE", "LAVENDER")
private val mocha = listOf(0xFFF5E0DC, 0xFFF2CDCD, 0xFFF5C2E7, 0xFFCBA6F7, 0xFFF38BA8, 0xFFEBA0AC, 0xFFFAB387, 0xFFF9E2AF, 0xFFA6E3A1, 0xFF94E2D5, 0xFF89DCEB, 0xFF74C7EC, 0xFF89B4FA, 0xFFB4BEFE)
private val macchiato = listOf(0xFFF4DBD6, 0xFFF0C6C6, 0xFFF5BDE6, 0xFFC6A0F6, 0xFFED8796, 0xFFEE99A0, 0xFFF5A97F, 0xFFEED49F, 0xFFA6DA95, 0xFF8BD5CA, 0xFF91D7E3, 0xFF7DC4E4, 0xFF8AADF4, 0xFFB7BDF8)
private val frappe = listOf(0xFFF2D5CF, 0xFFEEBEBE, 0xFFF4B8E4, 0xFFCA9EE6, 0xFFE78284, 0xFFEA999C, 0xFFEF9F76, 0xFFE5C890, 0xFFA6D189, 0xFF81C8BE, 0xFF99D1DB, 0xFF85C1DC, 0xFF8CAAEE, 0xFFBABBF1)
private val latte = listOf(0xFFDC8A78, 0xFFDD7878, 0xFFEA76CB, 0xFF8839EF, 0xFFD20F39, 0xFFE64553, 0xFFFE640B, 0xFFDF8E1D, 0xFF40A02B, 0xFF179299, 0xFF04A5E5, 0xFF209FB5, 0xFF1E66F5, 0xFF7287FD)
private val mochaSurfaces = surfaces(0xFF1E1E2E, 0xFF181825, 0xFFCDD6F4, 0xFF9399B2, 0xFF8087A2, 0xFFBAC2DE)
private val latteSurfaces = surfaces(0xFFEFF1F5, 0xFFE6E9EF, 0xFF4C4F69, 0xFF6C6F85, 0xFF6C6F85, 0xFF5C5F77)

// the dark flavors turn into Latte on the light theme, and Latte into Mocha on the dark one
private fun catppuccin(flavor: String, dark: Tokens, hex: List<Long>) =
    Palette("CATPPUCCIN · $flavor", flavorNames.zip(hex), dark, latteSurfaces, lightHex = latte)

private val plain = listOf(
    Palette("SENTINEL", AccentPresets),
    catppuccin("MOCHA", mochaSurfaces, mocha),
    catppuccin("MACCHIATO", surfaces(0xFF24273A, 0xFF1E2030, 0xFFCAD3F5, 0xFF939AB7, 0xFF8890AD, 0xFFB8C0E0), macchiato),
    catppuccin("FRAPPÉ", surfaces(0xFF303446, 0xFF292C3C, 0xFFC6D0F5, 0xFF9AA2C1, 0xFF8F97B6, 0xFFB5BFE2), frappe),
    Palette("CATPPUCCIN · LATTE", flavorNames.zip(latte), mochaSurfaces, latteSurfaces, darkHex = mocha),
    p("DRACULA", surfaces(0xFF282A36, 0xFF21222C, 0xFFF8F8F2, 0xFFA2A7C4, 0xFF959BBA, 0xFFE0E0DA),
        surfaces(0xFFFFFBEB, 0xFFF4EFDA, 0xFF1F1F1F, 0xFF6C664B, 0xFF6F6A55, 0xFF3A3A3A),
        "PURPLE" to 0xFFBD93F9, "PINK" to 0xFFFF79C6, "GREEN" to 0xFF50FA7B, "CYAN" to 0xFF8BE9FD, "ORANGE" to 0xFFFFB86C, "RED" to 0xFFFF5555, "YELLOW" to 0xFFF1FA8C),
    p("NORD", surfaces(0xFF2E3440, 0xFF3B4252, 0xFFECEFF4, 0xFFA3ABBA, 0xFF97A0B0, 0xFFD8DEE9),
        surfaces(0xFFECEFF4, 0xFFE5E9F0, 0xFF2E3440, 0xFF4C566A, 0xFF5B6476, 0xFF3B4252),
        "FROST 1" to 0xFF8FBCBB, "FROST 2" to 0xFF88C0D0, "FROST 3" to 0xFF81A1C1, "FROST 4" to 0xFF5E81AC, "RED" to 0xFFBF616A, "ORANGE" to 0xFFD08770, "YELLOW" to 0xFFEBCB8B, "GREEN" to 0xFFA3BE8C, "PURPLE" to 0xFFB48EAD),
    p("GRUVBOX", surfaces(0xFF282828, 0xFF32302F, 0xFFEBDBB2, 0xFFA89984, 0xFF9D8F7C, 0xFFD5C4A1),
        surfaces(0xFFFBF1C7, 0xFFF2E5BC, 0xFF3C3836, 0xFF665C54, 0xFF6F655C, 0xFF504945),
        "RED" to 0xFFFB4934, "GREEN" to 0xFFB8BB26, "YELLOW" to 0xFFFABD2F, "BLUE" to 0xFF83A598, "PURPLE" to 0xFFD3869B, "AQUA" to 0xFF8EC07C, "ORANGE" to 0xFFFE8019),
    p("TOKYO NIGHT", surfaces(0xFF1A1B26, 0xFF16161E, 0xFFC0CAF5, 0xFF9AA5CE, 0xFF8A93BC, 0xFFA9B1D6),
        surfaces(0xFFE1E2E7, 0xFFD5D6DB, 0xFF343B58, 0xFF565A6E, 0xFF5F6273, 0xFF4C505E),
        "BLUE" to 0xFF7AA2F7, "MAGENTA" to 0xFFBB9AF7, "CYAN" to 0xFF7DCFFF, "GREEN" to 0xFF9ECE6A, "YELLOW" to 0xFFE0AF68, "RED" to 0xFFF7768E, "ORANGE" to 0xFFFF9E64),
    p("ROSÉ PINE", surfaces(0xFF191724, 0xFF1F1D2E, 0xFFE0DEF4, 0xFF9E9AB8, 0xFF908CAA, 0xFFC8C5DF),
        surfaces(0xFFFAF4ED, 0xFFF2E9E1, 0xFF575279, 0xFF6E6A86, 0xFF716D89, 0xFF5F5A7C),
        "LOVE" to 0xFFEB6F92, "GOLD" to 0xFFF6C177, "ROSE" to 0xFFEBBCBA, "PINE" to 0xFF31748F, "FOAM" to 0xFF9CCFD8, "IRIS" to 0xFFC4A7E7),
    p("SOLARIZED", surfaces(0xFF002B36, 0xFF073642, 0xFFEEE8D5, 0xFF93A1A1, 0xFF8A9A9C, 0xFFC9C6B8),
        surfaces(0xFFFDF6E3, 0xFFEEE8D5, 0xFF073642, 0xFF586E75, 0xFF5F7279, 0xFF2C4A52),
        "YELLOW" to 0xFFB58900, "ORANGE" to 0xFFCB4B16, "RED" to 0xFFDC322F, "MAGENTA" to 0xFFD33682, "VIOLET" to 0xFF6C71C4, "BLUE" to 0xFF268BD2, "CYAN" to 0xFF2AA198, "GREEN" to 0xFF859900),
    p("ONE DARK", surfaces(0xFF282C34, 0xFF21252B, 0xFFD7DAE0, 0xFF9BA2AE, 0xFF8E95A2, 0xFFABB2BF),
        surfaces(0xFFFAFAFA, 0xFFF0F0F1, 0xFF383A42, 0xFF696C77, 0xFF6C6E79, 0xFF4F525D),
        "RED" to 0xFFE06C75, "GREEN" to 0xFF98C379, "YELLOW" to 0xFFE5C07B, "BLUE" to 0xFF61AFEF, "MAGENTA" to 0xFFC678DD, "CYAN" to 0xFF56B6C2),
    p("EVERFOREST", surfaces(0xFF2D353B, 0xFF343F44, 0xFFD3C6AA, 0xFFA3AEA6, 0xFF97A29A, 0xFFC5B9A0),
        surfaces(0xFFFDF6E3, 0xFFF4F0D9, 0xFF4B565C, 0xFF6A767D, 0xFF6F7A80, 0xFF5C6A72),
        "RED" to 0xFFE67E80, "ORANGE" to 0xFFE69875, "YELLOW" to 0xFFDBBC7F, "GREEN" to 0xFFA7C080, "AQUA" to 0xFF83C092, "BLUE" to 0xFF7FBBB3, "PURPLE" to 0xFFD699B6),
    // MOSSY, a matcha brand board by kraieva.design: matcha green first, deep green and cream for the surfaces
    Palette("MOSSY", listOf("MATCHA" to 0xFFA9C93E, "STRAW" to 0xFFFF4F6D, "PINK" to 0xFFFFB8C6),
        surfaces(0xFF0F2A12, 0xFF15331A, 0xFFFFF4E6, 0xFFB3BBA6, 0xFF9DA78F, 0xFFE3DFCE),
        surfaces(0xFFFFF4E6, 0xFFF6E8D4, 0xFF0F2A12, 0xFF4E5F45, 0xFF5B6B52, 0xFF26391F),
        lightHex = listOf(0xFF5E7A10, 0xFFD92B4B, 0xFFC2476A)),
    // from brand boards Ace picked; accents too faint on one side step darker or lighter until they read
    p("CLOUD", surfaces(0xFF000000, 0xFF141516, 0xFFF1F1F1, 0xFF8A9198, 0xFF798086, 0xFFCDCFD2),
        surfaces(0xFFF1F1F1, 0xFFE4E6E9, 0xFF000000, 0xFF5E656C, 0xFF70767C, 0xFF212326),
        "GREY CLOUD" to 0xFFBBC0C6, "CONCRETE" to 0xFF8A9198, "SEASHELL" to 0xFFF1F1F1),
    p("SHADES", surfaces(0xFF0A0E15, 0xFF212631, 0xFFFFFFFF, 0xFFBFC6D4, 0xFFA9B0BD, 0xFFE9EBF0),
        surfaces(0xFFFFFFFF, 0xFFF0F1F5, 0xFF0A0E15, 0xFF4E576A, 0xFF636B7C, 0xFF222833),
        "WHITE 80" to 0xFFE0E4EB, "WHITE 60" to 0xFFBFC6D4, "BLACK 60" to 0xFF667085, "BLACK 70" to 0xFF4E576A),
    p("JET STREAM", surfaces(0xFF05090A, 0xFF0E191E, 0xFFDFEAE8, 0xFF9AAAA8, 0xFF889795, 0xFFC7D4D2),
        surfaces(0xFFDFEAE8, 0xFFD0DDDB, 0xFF05090A, 0xFF4A5A5C, 0xFF5C6B6D, 0xFF1D2527),
        "JET STREAM" to 0xFFBBC9C7, "PLATINUM" to 0xFFDFEAE8, "CHINESE BLACK" to 0xFF0E191E),
    p("NOIR", surfaces(0xFF070707, 0xFF1A1A1A, 0xFFFFFFFF, 0xFFA8A8A8, 0xFF959595, 0xFFE1E1E1),
        surfaces(0xFFFFFFFF, 0xFFF0F0F0, 0xFF070707, 0xFF555555, 0xFF696969, 0xFF222222),
        "NÉVOA SUTIL" to 0xFFD3D3D3, "ASFALTO URBANO" to 0xFF333333, "LUZ" to 0xFFFFFFFF),
    p("SATOSHI", surfaces(0xFF041E4E, 0xFF0A2A5E, 0xFFFFFFFF, 0xFFA9B8D3, 0xFF95A6C3, 0xFFE1E6F0),
        surfaces(0xFFF8FAFC, 0xFFEEF2F7, 0xFF0F172A, 0xFF4A5874, 0xFF5F6B84, 0xFF242E44),
        "LIGHT BLUE" to 0xFF0EA5E9, "BLUE" to 0xFF0077CC, "DARK BLUE" to 0xFF004A80),
    p("NOT YELLOW", surfaces(0xFF000000, 0xFF141414, 0xFFF7F7F7, 0xFF9A9A9A, 0xFF888888, 0xFFD6D6D6),
        surfaces(0xFFF7F7F7, 0xFFEEEEEE, 0xFF000000, 0xFF555555, 0xFF686868, 0xFF1E1E1E),
        "NOT YELLOW" to 0xFFF3CE34, "LIGHT GREY" to 0xFFEEEEEE, "GREY" to 0xFF292929),
    p("LOUD", surfaces(0xFF111111, 0xFF1C1C1C, 0xFFF0ECE4, 0xFFA29E97, 0xFF918D87, 0xFFD5D1C9),
        surfaces(0xFFF0ECE4, 0xFFE6E1D7, 0xFF111111, 0xFF55524D, 0xFF68645F, 0xFF292826),
        "RED" to 0xFFE2241F, "PAPER" to 0xFFF0ECE4, "INK" to 0xFF111111),
    p("GRAPHIC GARDEN", surfaces(0xFF2C2C2C, 0xFF363636, 0xFFF3ECE3, 0xFFB5ADA2, 0xFFA59E94, 0xFFDDD6CC),
        surfaces(0xFFF3ECE3, 0xFFE9E0D3, 0xFF2C2C2C, 0xFF5E574F, 0xFF706961, 0xFF3E3B38),
        "SAND" to 0xFFD0BB9F, "CREAM" to 0xFFF3ECE3, "CHARCOAL" to 0xFF2C2C2C),
    p("HOMETEAM", surfaces(0xFF1E1E1D, 0xFF282826, 0xFFE7E7D6, 0xFFAEAC92, 0xFF9D9B84, 0xFFD3D2BE),
        surfaces(0xFFE7E7D6, 0xFFDCDCC8, 0xFF1E1E1D, 0xFF5C5B4C, 0xFF6D6C5D, 0xFF34332D),
        "ORANGE" to 0xFFFF5800, "LIGHT ORANGE" to 0xFFFF6D00, "YELLOW" to 0xFFFF8C00, "SLATE" to 0xFFAEAC92),
    p("ROSE", surfaces(0xFF1A1A1D, 0xFF252528, 0xFFFFFFFF, 0xFFA6A6AB, 0xFF95959A, 0xFFE0E0E2),
        surfaces(0xFFF8F9FB, 0xFFEEF0F4, 0xFF1A1A1D, 0xFF4E4E50, 0xFF626365, 0xFF2C2C2F),
        "SOFT ROSE" to 0xFFC3073F, "RICH ROSE" to 0xFF950740, "RICH BLUE" to 0xFF4E4E50),
    p("AMBER", surfaces(0xFF1E2329, 0xFF272C33, 0xFFE7E7E7, 0xFFA4A8AD, 0xFF94989D, 0xFFD0D1D3),
        surfaces(0xFFE7E7E7, 0xFFDADADA, 0xFF1E2329, 0xFF3B4046, 0xFF505459, 0xFF282D33),
        "AMBER" to 0xFFF6A403, "MIST" to 0xFFE7E7E7, "GRAPHITE" to 0xFF3B4046),
    // VOLT: soft silver, concrete gray, electric lime and pure black; the lime leads
    p("VOLT", surfaces(0xFF000000, 0xFF141414, 0xFFD9D9D9, 0xFFA6A6A6, 0xFF8C8C8C, 0xFFC4C4C4),
        surfaces(0xFFD9D9D9, 0xFFCCCCCC, 0xFF000000, 0xFF4A4A4A, 0xFF5E5E5E, 0xFF262626),
        "ELECTRIC LIME" to 0xFFD1FF00, "SOFT SILVER" to 0xFFD9D9D9, "CONCRETE GRAY" to 0xFFA6A6A6),
    // NEBULA: deep night violet with an aqua spark
    p("NEBULA", surfaces(0xFF0E0A1F, 0xFF191233, 0xFFEFEAFF, 0xFFA69FC2, 0xFF7C7598, 0xFFD3CDEB),
        surfaces(0xFFF4F1FF, 0xFFE9E3FA, 0xFF0E0A1F, 0xFF574F73, 0xFF6E6690, 0xFF2A2340),
        "VIOLET" to 0xFF8B5CF6, "AQUA" to 0xFF3EE6C1),
    // INDIGO: ink-blue night with an electric blue and a coral
    p("INDIGO", surfaces(0xFF0A1026, 0xFF121A3A, 0xFFE9EDFF, 0xFF9AA3C7, 0xFF727B9F, 0xFFCDD3EE),
        surfaces(0xFFEEF1FF, 0xFFE1E6FA, 0xFF0A1026, 0xFF4E5675, 0xFF677091, 0xFF222A48),
        "BLUE" to 0xFF3D6BFF, "CORAL" to 0xFFFF8A5C),
)

/** Palettes new in this release: they wear NEW beside SENTINEL until the next one. */
val FreshPalettes = setOf("NEBULA", "INDIGO")

// Abstract Herbs palettes (abstractherbs.com): each keeps its HERB number; twins swap a color that would vanish on one side
private fun herb(n: Int, dark: Tokens, light: Tokens, vararg colors: Triple<String, Long, Pair<Long?, Long?>>) = Palette(
    "HERB $n", colors.map { it.first to it.second }, dark, light,
    darkHex = colors.map { it.third.first ?: it.second }, lightHex = colors.map { it.third.second ?: it.second },
)
private fun c(name: String, hex: Long, dark: Long? = null, light: Long? = null) = Triple(name, hex, dark to light)

private val herbs = listOf(
    herb(1924, surfaces(0xFF000000, 0xFF140C1C, 0xFFEDE3F2, 0xFFAA98B8, 0xFF9584A3, 0xFFD2C3DC),
        surfaces(0xFFF4EEF7, 0xFFE9DFEF, 0xFF1C1027, 0xFF5A4869, 0xFF66557A, 0xFF39214F),
        c("LILAC", 0xFFD0B5DC, light = 0xFF39214F), c("VIOLET", 0xFF8A65A8)),
    herb(1959, surfaces(0xFF000032, 0xFF0B0B4A, 0xFFF4F4FA, 0xFFA9A9CC, 0xFF9696BE, 0xFFDADAEE),
        surfaces(0xFFFFFFFF, 0xFFF1F1F7, 0xFF000032, 0xFF4A4A72, 0xFF56567C, 0xFF1C1C55),
        c("RED", 0xFFFF113B), c("CRIMSON", 0xFF9E0160), c("INDIGO", 0xFF270B7F), c("WHITE", 0xFFFFFFFF, light = 0xFF000032)),
    herb(2132, surfaces(0xFF0A0D15, 0xFF151822, 0xFFF5F5F5, 0xFFAAA8A6, 0xFF94918E, 0xFFDAD6CF),
        surfaces(0xFFB09069, 0xFFA4845E, 0xFF0A0D15, 0xFF33302C, 0xFF3D3934, 0xFF1D1E24),
        c("TAN", 0xFFB09069, light = 0xFF0A0D15), c("PALE YELLOW", 0xFFFFF7C1), c("GREY", 0xFF616065)),
    herb(2102, surfaces(0xFF000000, 0xFF0D1A18, 0xFFFFFFFF, 0xFFA9BBB9, 0xFF92A6A4, 0xFFD6E2E0),
        surfaces(0xFF8FB4BC, 0xFFA2C2C9, 0xFF000000, 0xFF1F3A38, 0xFF27423F, 0xFF0B1A19),
        c("PALE GREEN", 0xFF61FF6E), c("BLUE", 0xFF4552FF), c("ORANGE", 0xFFFF9E2E), c("TEAL", 0xFF4B8A80), c("CYAN", 0xFF8FB4BC)),
    herb(1873, surfaces(0xFF141513, 0xFF1E201D, 0xFFE9EFEC, 0xFFA1AAA7, 0xFF8A938F, 0xFFCDD4D0),
        surfaces(0xFFF1F5F3, 0xFFE2F3EA, 0xFF171715, 0xFF4F5553, 0xFF5C6360, 0xFF2B2E2C),
        c("MINT", 0xFFADF9D3, light = 0xFF1F7A57), c("SLATE", 0xFF747D7A, dark = 0xFFA1AAA7)),
    herb(2254, surfaces(0xFF3F3F3F, 0xFF363636, 0xFFF5F4E9, 0xFFC7C2B1, 0xFFB8B19E, 0xFFE2DFD2),
        surfaces(0xFFF5F4E9, 0xFFEBE9DB, 0xFF3F3F3F, 0xFF635D50, 0xFF6B6455, 0xFF2E2E2E),
        c("GOLD", 0xFFF1CB6C), c("OCHRE", 0xFF73551E), c("SAND", 0xFFA99B7E), c("RED", 0xFF9A2D1D)),
    herb(1668, surfaces(0xFF2F3C80, 0xFF283470, 0xFFFFFFFF, 0xFFC2C8E8, 0xFFAEB5DC, 0xFFE3E6F6),
        surfaces(0xFFFFFFFF, 0xFFF2F3F9, 0xFF1A2150, 0xFF4A5186, 0xFF555C8E, 0xFF2F3C80),
        c("RED", 0xFFFF6364), c("YELLOW", 0xFFFFD161), c("BLUE", 0xFF6481FF), c("CYAN", 0xFF368B9F)),
)

/**
 * Each palette's signature hue (dark side, light side). Hairlines, frames, grids and the grey text lean towards it,
 * so palettes look like themselves instead of the same grey with a different accent.
 */
private val hues = mapOf(
    "CATPPUCCIN · MOCHA" to (0xFFB4BEFE to 0xFF7287FD), "CATPPUCCIN · MACCHIATO" to (0xFFC6A0F6 to 0xFF8839EF),
    "CATPPUCCIN · FRAPPÉ" to (0xFF8CAAEE to 0xFF1E66F5), "CATPPUCCIN · LATTE" to (0xFFCBA6F7 to 0xFF8839EF),
    "DRACULA" to (0xFFBD93F9 to 0xFF644AC9), "NORD" to (0xFF88C0D0 to 0xFF5E81AC), "GRUVBOX" to (0xFFFABD2F to 0xFFB57614),
    "TOKYO NIGHT" to (0xFF7AA2F7 to 0xFF2E7DE9), "ROSÉ PINE" to (0xFFC4A7E7 to 0xFF907AA9), "SOLARIZED" to (0xFF2AA198 to 0xFF2AA198),
    "ONE DARK" to (0xFF61AFEF to 0xFF4078F2), "EVERFOREST" to (0xFFA7C080 to 0xFF8DA101), "MOSSY" to (0xFFA9C93E to 0xFF5E7A10),
    "SATOSHI" to (0xFF0EA5E9 to 0xFF0077CC), "NOT YELLOW" to (0xFFF3CE34 to 0xFF8A6D00), "LOUD" to (0xFFE2241F to 0xFFB81A16),
    "GRAPHIC GARDEN" to (0xFFD0BB9F to 0xFF7A6650), "HOMETEAM" to (0xFFFF8C00 to 0xFFC25000), "ROSE" to (0xFFC3073F to 0xFF950740), "AMBER" to (0xFFF6A403 to 0xFF9A6500), "VOLT" to (0xFFD1FF00 to 0xFF5F7500), "NEBULA" to (0xFF8B5CF6 to 0xFF5B34C9), "INDIGO" to (0xFF3D6BFF to 0xFF2347C4),
    "HERB 1924" to (0xFF8A65A8 to 0xFF39214F), "HERB 1959" to (0xFF9E0160 to 0xFF270B7F), "HERB 2132" to (0xFFB09069 to 0xFF616065),
    "HERB 2102" to (0xFF4B8A80 to 0xFF4B8A80), "HERB 1873" to (0xFFADF9D3 to 0xFF4F5553),
    "HERB 2254" to (0xFFA99B7E to 0xFF73551E), "HERB 1668" to (0xFF6481FF to 0xFF2F3C80),
)

private fun Tokens.tinted(hue: Long) = Color(hue).let { h ->
    copy(ink = h, dim = lerp(dim, h, .3f), mute = lerp(mute, h, .3f), soft = lerp(soft, h, .2f))
}

/** Each palette's own pair of accents, the first and the second; with TWO ACCENTS on, picking one brings the other. */
private val pairs = mapOf(
    "SENTINEL" to (SENTINEL_RED to 0xFF3AD6E0), "MOSSY" to (0xFFA9C93E to 0xFFFF4F6D), "CATPPUCCIN · MOCHA" to (0xFFCBA6F7 to 0xFFFAB387),
    "DRACULA" to (0xFFBD93F9 to 0xFF50FA7B), "NORD" to (0xFF88C0D0 to 0xFFD08770), "GRUVBOX" to (0xFFFABD2F to 0xFF8EC07C),
    "TOKYO NIGHT" to (0xFF7AA2F7 to 0xFFFF9E64), "EVERFOREST" to (0xFFA7C080 to 0xFFE69875),
    "CLOUD" to (0xFFBBC0C6 to 0xFF8A9198), "SHADES" to (0xFFE0E4EB to 0xFF667085), "JET STREAM" to (0xFFBBC9C7 to 0xFFDFEAE8), "NOIR" to (0xFFD3D3D3 to 0xFF333333), "SATOSHI" to (0xFF0EA5E9 to 0xFF0077CC), "NOT YELLOW" to (0xFFF3CE34 to 0xFFEEEEEE), "LOUD" to (0xFFE2241F to 0xFFF0ECE4), "GRAPHIC GARDEN" to (0xFFD0BB9F to 0xFFF3ECE3), "HOMETEAM" to (0xFFFF5800 to 0xFFFF8C00), "ROSE" to (0xFFC3073F to 0xFF950740), "AMBER" to (0xFFF6A403 to 0xFFE7E7E7), "VOLT" to (0xFFD1FF00 to 0xFFD9D9D9), "NEBULA" to (0xFF8B5CF6 to 0xFF3EE6C1), "INDIGO" to (0xFF3D6BFF to 0xFFFF8A5C),
)

val Palettes = (plain + herbs).map { p ->
    val tinted = hues[p.name]?.let { (dark, light) -> p.copy(dark = p.dark?.tinted(dark), light = p.light?.tinted(light)) } ?: p
    tinted.copy(pair = pairs[p.name])
}

private fun hue(c: Long): Float {
    val r = (c shr 16 and 0xFF) / 255f; val g = (c shr 8 and 0xFF) / 255f; val b = (c and 0xFF) / 255f
    val max = maxOf(r, g, b); val d = max - minOf(r, g, b)
    if (d == 0f) return 0f
    val h = 60 * (when (max) { r -> (g - b) / d % 6; g -> (b - r) / d + 2; else -> (r - g) / d + 4 })
    return if (h < 0) h + 360 else h
}

/** The second accent that goes with [first]: the palette's own pair when [first] is one half of it, else its accent furthest round the color wheel. */
fun pairFor(p: Palette, first: Long): Long {
    p.pair?.let { (a, b) -> if (first == a) return b; if (first == b) return a }
    val h = hue(first)
    return p.colors.map { it.second }.filter { it != first }.maxByOrNull { minOf(Math.abs(hue(it) - h), 360 - Math.abs(hue(it) - h)) } ?: first
}

/** The palette [s] is wearing: a built-in one by name, Sentinel's for no palette; your own and Material You have none here. */
fun paletteFor(s: Settings): Palette? = if (s.palette.isEmpty()) Palettes.first() else Palettes.firstOrNull { it.name == s.palette }

/** The second accent on this side, or null with TWO ACCENTS off: the one picked, else the palette's pair, made readable like the first. */
fun secondAccent(s: Settings, light: Boolean): Color? {
    if (!s.twoAccents) return null
    val c = s.accent2 ?: paletteFor(s)?.let { pairFor(it, s.accent) } ?: s.accent
    return effectiveAccent(s.copy(accent = c), light)
}

/** The palette holding [accent], or null for a custom color. */
fun paletteOf(accent: Long): Palette? = Palettes.firstOrNull { p -> p.colors.any { it.second == accent } }

private fun themed(s: Settings) = s.myPalettes.firstOrNull { it.key == s.palette }?.palette() ?: Palettes.firstOrNull { it.name == s.palette && it.dark != null }

/** Surfaces for [s]: the themed palette's dark or light side, else Sentinel dark or light. */
fun tokensFor(s: Settings, light: Boolean): Tokens = themed(s)?.let { if (light) it.light else it.dark } ?: if (light) LightTokens else DarkTokens

/** A themed palette's accent on the current side: its twin when it has one, pushed darker or lighter until it reads. */
fun paletteAccent(s: Settings, light: Boolean): Color? {
    val p = themed(s) ?: return null
    val i = p.colors.indexOfFirst { it.second == s.accent }
    var c = Color(((if (light) p.lightHex else p.darkHex)?.getOrNull(i) ?: s.accent) or 0xFF000000)
    // too faint on this side: step towards black (light) or white (dark) until it reads
    val bg = tokensFor(s, light).bg; val to = if (light) Color.Black else Color.White
    var step = 0; while (contrast(c, bg) < 3.0 && step++ < 12) c = lerp(c, to, .12f)
    return c
}

/** Choosing a color: a themed palette takes over the surfaces, a Sentinel color goes back to black and white. */
fun pick(s: Settings, p: Palette, color: Long) = s.copy(accent = color, accent2 = null, palette = if (p.dark == null) "" else p.name)

/** A starred palette, built-in or yours: how it looks in small, whether it is worn, and what wearing it does. */
class Fav(val key: String, val name: String, val bg: Color, val fg: Color, val accent: Color, val worn: Boolean, val custom: Boolean, val wear: (Settings) -> Settings)

/** The starred palettes that still exist, in star order; one of yours renamed or deleted drops out. */
fun favorites(s: Settings): List<Fav> = s.favPalettes.mapNotNull { k ->
    Palettes.firstOrNull { it.name == k }?.let { p ->
        val look = p.dark ?: DarkTokens; val first = p.colors.first().second
        Fav(k, p.name, look.bg, look.fg, Color(first or 0xFF000000), s.palette == (if (p.dark == null) "" else p.name), false) { pick(it, p, first) }
    } ?: s.myPalettes.firstOrNull { it.key == k }?.let { m ->
        Fav(k, m.name, Color(m.dark.bg or 0xFF000000), Color(m.dark.text or 0xFF000000), Color(m.dark.accent or 0xFF000000), s.palette == m.key, true) { it.copy(palette = m.key, accent = m.dark.accent) }
    }
}
