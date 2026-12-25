package dev.tachyon.sentinel.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import dev.tachyon.sentinel.data.AppLook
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
    p("TOKYO NIGHT", surfaces(0xFF1A1B26, 0xFF16161E, 0xFFC0CAF5, 0xFF9AA5CE, 0xFF8A93BC, 0xFFA9B1D6),
        surfaces(0xFFE1E2E7, 0xFFD5D6DB, 0xFF343B58, 0xFF565A6E, 0xFF5F6273, 0xFF4C505E),
        "BLUE" to 0xFF7AA2F7, "MAGENTA" to 0xFFBB9AF7, "CYAN" to 0xFF7DCFFF, "GREEN" to 0xFF9ECE6A, "YELLOW" to 0xFFE0AF68, "RED" to 0xFFF7768E, "ORANGE" to 0xFFFF9E64),
    p("ROSÉ PINE", surfaces(0xFF191724, 0xFF1F1D2E, 0xFFE0DEF4, 0xFF9E9AB8, 0xFF908CAA, 0xFFC8C5DF),
        surfaces(0xFFFAF4ED, 0xFFF2E9E1, 0xFF575279, 0xFF6E6A86, 0xFF716D89, 0xFF5F5A7C),
        "LOVE" to 0xFFEB6F92, "GOLD" to 0xFFF6C177, "ROSE" to 0xFFEBBCBA, "PINE" to 0xFF31748F, "FOAM" to 0xFF9CCFD8, "IRIS" to 0xFFC4A7E7),
    p("SOLARIZED", surfaces(0xFF002B36, 0xFF073642, 0xFFEEE8D5, 0xFF93A1A1, 0xFF8A9A9C, 0xFFC9C6B8),
        surfaces(0xFFFDF6E3, 0xFFEEE8D5, 0xFF073642, 0xFF586E75, 0xFF5F7279, 0xFF2C4A52),
        "YELLOW" to 0xFFB58900, "ORANGE" to 0xFFCB4B16, "RED" to 0xFFDC322F, "MAGENTA" to 0xFFD33682, "VIOLET" to 0xFF6C71C4, "BLUE" to 0xFF268BD2, "CYAN" to 0xFF2AA198, "GREEN" to 0xFF859900),
    p("EVERFOREST", surfaces(0xFF2D353B, 0xFF343F44, 0xFFD3C6AA, 0xFFA3AEA6, 0xFF97A29A, 0xFFC5B9A0),
        surfaces(0xFFFDF6E3, 0xFFF4F0D9, 0xFF4B565C, 0xFF6A767D, 0xFF6F7A80, 0xFF5C6A72),
        "RED" to 0xFFE67E80, "ORANGE" to 0xFFE69875, "YELLOW" to 0xFFDBBC7F, "GREEN" to 0xFFA7C080, "AQUA" to 0xFF83C092, "BLUE" to 0xFF7FBBB3, "PURPLE" to 0xFFD699B6),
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
    p("AMBER", surfaces(0xFF1E2329, 0xFF272C33, 0xFFE7E7E7, 0xFFA4A8AD, 0xFF94989D, 0xFFD0D1D3),
        surfaces(0xFFE7E7E7, 0xFFDADADA, 0xFF1E2329, 0xFF3B4046, 0xFF505459, 0xFF282D33),
        "AMBER" to 0xFFF6A403, "MIST" to 0xFFE7E7E7, "GRAPHITE" to 0xFF3B4046),
    // NEBULA: deep night violet with an aqua spark
    p("NEBULA", surfaces(0xFF0E0A1F, 0xFF191233, 0xFFEFEAFF, 0xFFA69FC2, 0xFF7C7598, 0xFFD3CDEB),
        surfaces(0xFFF4F1FF, 0xFFE9E3FA, 0xFF0E0A1F, 0xFF574F73, 0xFF6E6690, 0xFF2A2340),
        "VIOLET" to 0xFF8B5CF6, "AQUA" to 0xFF3EE6C1),
    // INDIGO: ink-blue night with an electric blue and a coral
    p("INDIGO", surfaces(0xFF0A1026, 0xFF121A3A, 0xFFE9EDFF, 0xFF9AA3C7, 0xFF727B9F, 0xFFCDD3EE),
        surfaces(0xFFEEF1FF, 0xFFE1E6FA, 0xFF0A1026, 0xFF4E5675, 0xFF677091, 0xFF222A48),
        "BLUE" to 0xFF3D6BFF, "CORAL" to 0xFFFF8A5C),
    // open-source editor themes, all MIT; where a theme has no light side of its own, Sentinel's is made from its colors
    p("OXOCARBON", surfaces(0xFF161616, 0xFF262626, 0xFFF2F4F8, 0xFFA2A9B0, 0xFF8D9299, 0xFFDDE1E6),
        surfaces(0xFFFFFFFF, 0xFFF2F2F2, 0xFF161616, 0xFF525252, 0xFF6F6F6F, 0xFF393939),
        "PINK" to 0xFFFF7EB6, "BLUE" to 0xFF78A9FF, "TEAL" to 0xFF08BDBA, "MAGENTA" to 0xFFEE5396, "GREEN" to 0xFF42BE65, "PURPLE" to 0xFFBE95FF, "SKY" to 0xFF82CFFF),
    // the light side is Kanagawa's own LOTUS
    Palette("KANAGAWA", listOf("CARP YELLOW" to 0xFFE6C384, "CRYSTAL BLUE" to 0xFF7E9CD8, "SPRING GREEN" to 0xFF98BB6C, "ONI VIOLET" to 0xFF957FB8, "SAKURA" to 0xFFD27E99, "WAVE RED" to 0xFFE46876, "ORANGE" to 0xFFFFA066),
        surfaces(0xFF1F1F28, 0xFF2A2A37, 0xFFDCD7BA, 0xFFA6A69C, 0xFF938AA9, 0xFFC8C093),
        surfaces(0xFFF2ECBC, 0xFFE7DBA0, 0xFF43436C, 0xFF545464, 0xFF66635A, 0xFF4C4C68),
        lightHex = listOf(0xFF77713F, 0xFF4D699B, 0xFF6F894E, 0xFF624C83, 0xFFB35B79, 0xFFC84053, 0xFFCC6D00)),
    p("MOONFLY", surfaces(0xFF080808, 0xFF1C1C1C, 0xFFC6C6C6, 0xFF9E9E9E, 0xFF949494, 0xFFB2B2B2),
        surfaces(0xFFE4E4E4, 0xFFD6D6D6, 0xFF121212, 0xFF4E4E4E, 0xFF585858, 0xFF323437),
        "SKY" to 0xFF74B2FF, "EMERALD" to 0xFF36C692, "VIOLET" to 0xFFCF87E8, "CRIMSON" to 0xFFFF5189, "YELLOW" to 0xFFE3C78A, "TURQUOISE" to 0xFF79DAC8),
    p("POIMANDRES", surfaces(0xFF1B1E28, 0xFF303340, 0xFFE4F0FB, 0xFFA6ACCD, 0xFF9198BC, 0xFFCAD5E4),
        surfaces(0xFFE4F0FB, 0xFFD3E2F0, 0xFF1B1E28, 0xFF506477, 0xFF5A6C80, 0xFF303340),
        "TEAL" to 0xFF5DE4C7, "PINK" to 0xFFD0679D, "BLUE" to 0xFFADD7FF, "YELLOW" to 0xFFFFFAC2, "SKY" to 0xFF89DDFF, "ROSE" to 0xFFFCC5E9),
    // Ayu's dark and light, each accent with its own twin
    Palette("AYU", listOf("GOLD" to 0xFFE6B450, "ORANGE" to 0xFFFF8F40, "BLUE" to 0xFF59C2FF, "GREEN" to 0xFFAAD94C, "PURPLE" to 0xFFD2A6FF, "CORAL" to 0xFFF07178, "TEAL" to 0xFF95E6CB),
        surfaces(0xFF0D1017, 0xFF141821, 0xFFBFBDB6, 0xFF9AA0A8, 0xFF868D98, 0xFFACABA7),
        surfaces(0xFFF8F9FA, 0xFFEBEEF0, 0xFF454A50, 0xFF5C6166, 0xFF6B7077, 0xFF50555B),
        lightHex = listOf(0xFFF29718, 0xFFFA8532, 0xFF22A4E6, 0xFF86B300, 0xFFA37ACC, 0xFFF07171, 0xFF4CBF99)),
    Palette("VITESSE", listOf("GREEN" to 0xFF4D9375, "BLUE" to 0xFF6872AB, "YELLOW" to 0xFFE6CC77, "RED" to 0xFFCB7676, "ORANGE" to 0xFFD4976C, "CYAN" to 0xFF5DA994, "PINK" to 0xFFDB889A),
        surfaces(0xFF121212, 0xFF1C1C1C, 0xFFDBD7CA, 0xFFA8A598, 0xFF959286, 0xFFC4C0B4),
        surfaces(0xFFFFFFFF, 0xFFF3F3F1, 0xFF393A34, 0xFF5F6058, 0xFF6E6F67, 0xFF4B4C45),
        lightHex = listOf(0xFF1C6B48, 0xFF5A6AA6, 0xFFBDA437, 0xFFAB5959, 0xFFB07D48, 0xFF2E8F82, 0xFFB05A78)),
    p("EVERBLUSH", surfaces(0xFF141B1E, 0xFF232A2D, 0xFFDADADA, 0xFFA5ABAA, 0xFF959C9B, 0xFFB3B9B8),
        surfaces(0xFFDADADA, 0xFFCDCFCE, 0xFF141B1E, 0xFF404749, 0xFF4F5759, 0xFF2D3437),
        "BLUE" to 0xFF67B0E8, "GREEN" to 0xFF8CCF7E, "RED" to 0xFFE57474, "YELLOW" to 0xFFE5C76B, "MAGENTA" to 0xFFC47FD5, "CYAN" to 0xFF6CBFBF),
    // near-black with a green cast and lime to light it; the light side keeps the green, darker so it reads
    Palette("LIMELIGHT", listOf("LIME" to 0xFFB6F25C, "VOLT" to 0xFFD8FF4A, "MOSS" to 0xFF86C94A, "MINT" to 0xFF7EE8B0),
        surfaces(0xFF080C0B, 0xFF111715, 0xFFEEF2EC, 0xFF8B9590, 0xFF77817C, 0xFFC8D0CA),
        surfaces(0xFFEFF3EC, 0xFFF8FAF5, 0xFF0E1411, 0xFF5A6560, 0xFF66716B, 0xFF2E3833),
        lightHex = listOf(0xFF4F8A14, 0xFF6E8F00, 0xFF3F7A1E, 0xFF1E8A5A)),
)

/** The latest palettes: they wear NEW next to SENTINEL until newer ones arrive. */
val FreshPalettes = setOf("OXOCARBON", "KANAGAWA", "MOONFLY", "POIMANDRES", "AYU", "VITESSE", "EVERBLUSH", "LIMELIGHT")

// Abstract Herbs palettes (abstractherbs.com): each keeps its HERB number; twins swap a color that would vanish on one side
private fun herb(n: Int, dark: Tokens, light: Tokens, vararg colors: Triple<String, Long, Pair<Long?, Long?>>) = Palette(
    "HERB $n", colors.map { it.first to it.second }, dark, light,
    darkHex = colors.map { it.third.first ?: it.second }, lightHex = colors.map { it.third.second ?: it.second },
)
private fun c(name: String, hex: Long, dark: Long? = null, light: Long? = null) = Triple(name, hex, dark to light)

private val herbs = listOf(
    herb(2132, surfaces(0xFF0A0D15, 0xFF151822, 0xFFF5F5F5, 0xFFAAA8A6, 0xFF94918E, 0xFFDAD6CF),
        surfaces(0xFFB09069, 0xFFA4845E, 0xFF0A0D15, 0xFF33302C, 0xFF3D3934, 0xFF1D1E24),
        c("TAN", 0xFFB09069, light = 0xFF0A0D15), c("PALE YELLOW", 0xFFFFF7C1), c("GREY", 0xFF616065)),
    herb(2102, surfaces(0xFF000000, 0xFF0D1A18, 0xFFFFFFFF, 0xFFA9BBB9, 0xFF92A6A4, 0xFFD6E2E0),
        surfaces(0xFF8FB4BC, 0xFFA2C2C9, 0xFF000000, 0xFF1F3A38, 0xFF27423F, 0xFF0B1A19),
        c("PALE GREEN", 0xFF61FF6E), c("BLUE", 0xFF4552FF), c("ORANGE", 0xFFFF9E2E), c("TEAL", 0xFF4B8A80), c("CYAN", 0xFF8FB4BC)),
    herb(1668, surfaces(0xFF2F3C80, 0xFF283470, 0xFFFFFFFF, 0xFFC2C8E8, 0xFFAEB5DC, 0xFFE3E6F6),
        surfaces(0xFFFFFFFF, 0xFFF2F3F9, 0xFF1A2150, 0xFF4A5186, 0xFF555C8E, 0xFF2F3C80),
        c("RED", 0xFFFF6364), c("YELLOW", 0xFFFFD161), c("BLUE", 0xFF6481FF), c("CYAN", 0xFF368B9F)),
)

/**
 * Each palette's signature hue (dark side, light side). Hairlines, frames, grids and the grey text lean towards it,
 * so palettes look like themselves instead of the same grey with a different accent.
 */
private val hues = mapOf(
    "OXOCARBON" to (0xFF78A9FF to 0xFF0F62FE), "KANAGAWA" to (0xFF7E9CD8 to 0xFF4D699B), "MOONFLY" to (0xFF74B2FF to 0xFF4D5D8D), "POIMANDRES" to (0xFF5DE4C7 to 0xFF42675A),
    "AYU" to (0xFFE6B450 to 0xFF7E4B01), "VITESSE" to (0xFF4D9375 to 0xFF1C6B48), "EVERBLUSH" to (0xFF67B0E8 to 0xFF2F5F85),
    "CATPPUCCIN · MOCHA" to (0xFFB4BEFE to 0xFF7287FD), "CATPPUCCIN · MACCHIATO" to (0xFFC6A0F6 to 0xFF8839EF),
    "CATPPUCCIN · FRAPPÉ" to (0xFF8CAAEE to 0xFF1E66F5), "CATPPUCCIN · LATTE" to (0xFFCBA6F7 to 0xFF8839EF),
    "DRACULA" to (0xFFBD93F9 to 0xFF644AC9), "NORD" to (0xFF88C0D0 to 0xFF5E81AC),
    "TOKYO NIGHT" to (0xFF7AA2F7 to 0xFF2E7DE9), "ROSÉ PINE" to (0xFFC4A7E7 to 0xFF907AA9), "SOLARIZED" to (0xFF2AA198 to 0xFF2AA198),
    "EVERFOREST" to (0xFFA7C080 to 0xFF8DA101),
    "SATOSHI" to (0xFF0EA5E9 to 0xFF0077CC), "NOT YELLOW" to (0xFFF3CE34 to 0xFF8A6D00), "LOUD" to (0xFFE2241F to 0xFFB81A16),
    "GRAPHIC GARDEN" to (0xFFD0BB9F to 0xFF7A6650), "HOMETEAM" to (0xFFFF8C00 to 0xFFC25000), "AMBER" to (0xFFF6A403 to 0xFF9A6500), "NEBULA" to (0xFF8B5CF6 to 0xFF5B34C9), "INDIGO" to (0xFF3D6BFF to 0xFF2347C4),
    "HERB 2132" to (0xFFB09069 to 0xFF616065),
    "HERB 2102" to (0xFF4B8A80 to 0xFF4B8A80),
    "HERB 1668" to (0xFF6481FF to 0xFF2F3C80),
)

private fun Tokens.tinted(hue: Long) = Color(hue).let { h ->
    copy(ink = h, dim = lerp(dim, h, .3f), mute = lerp(mute, h, .3f), soft = lerp(soft, h, .2f))
}

/** Each palette's own pair of accents, the first and the second; with TWO ACCENTS on, picking one brings the other. */
private val pairs = mapOf(
    "OXOCARBON" to (0xFFFF7EB6 to 0xFF08BDBA), "KANAGAWA" to (0xFFE6C384 to 0xFF7E9CD8), "MOONFLY" to (0xFF74B2FF to 0xFFE3C78A), "POIMANDRES" to (0xFF5DE4C7 to 0xFFD0679D),
    "AYU" to (0xFFE6B450 to 0xFF59C2FF), "VITESSE" to (0xFF4D9375 to 0xFFD4976C), "EVERBLUSH" to (0xFF67B0E8 to 0xFFE5C76B), "LIMELIGHT" to (0xFFB6F25C to 0xFF7EE8B0),
    "SENTINEL" to (SENTINEL_RED to 0xFF3AD6E0), "CATPPUCCIN · MOCHA" to (0xFFCBA6F7 to 0xFFFAB387),
    "DRACULA" to (0xFFBD93F9 to 0xFF50FA7B), "NORD" to (0xFF88C0D0 to 0xFFD08770),
    "TOKYO NIGHT" to (0xFF7AA2F7 to 0xFFFF9E64), "EVERFOREST" to (0xFFA7C080 to 0xFFE69875),
    "CLOUD" to (0xFFBBC0C6 to 0xFF8A9198), "SHADES" to (0xFFE0E4EB to 0xFF667085), "JET STREAM" to (0xFFBBC9C7 to 0xFFDFEAE8), "SATOSHI" to (0xFF0EA5E9 to 0xFF0077CC), "NOT YELLOW" to (0xFFF3CE34 to 0xFFEEEEEE), "LOUD" to (0xFFE2241F to 0xFFF0ECE4), "GRAPHIC GARDEN" to (0xFFD0BB9F to 0xFFF3ECE3), "HOMETEAM" to (0xFFFF5800 to 0xFFFF8C00), "AMBER" to (0xFFF6A403 to 0xFFE7E7E7), "NEBULA" to (0xFF8B5CF6 to 0xFF3EE6C1), "INDIGO" to (0xFF3D6BFF to 0xFFFF8A5C),
)

/** The palettes taken from brand boards Ace picked, as against the classic editor themes. */
val BrandBoards: Set<String> get() = herbs.map { it.name }.toSet()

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

/** Surfaces for [s]: PAPER's warm stock, the themed palette's dark or light side, else Sentinel dark or light. */
fun tokensFor(s: Settings, light: Boolean): Tokens = if (s.look == AppLook.PAPER) PaperTokens else themed(s)?.let { if (light) it.light else it.dark } ?: if (light) LightTokens else DarkTokens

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
