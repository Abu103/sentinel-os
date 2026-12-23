package dev.tachyon.sentinel.ui

import dev.tachyon.sentinel.data.UiIcons
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class IconLookTest {
    private val pack = IconPack.parse(File("src/main/assets/icons/keyline.json").readText())

    @Test fun everyMappedIconHasAllEightKeylineVersions() {
        for (name in keylineNames.values.toSet()) for (style in UiIcons.entries.filter { it != UiIcons.SENTINEL && !it.core }) for (sharp in listOf(false, true))
            assertTrue(pack.art(name, style, sharp)?.isNotEmpty() == true, "$name ${style.folder} sharp=$sharp")
    }

    @Test fun todayDrawsTheOwnPathAndKeylineSwapsItIn() {
        assertNull(IconLook(UiIcons.SENTINEL, pack = pack).art(Lucide.BELL))
        assertNotNull(IconLook(UiIcons.STROKE, pack = pack).art(Lucide.BELL))
        // an icon Keyline has no counterpart for keeps today's path in every style
        assertNull(IconLook(UiIcons.FILL, pack = pack).art("M0 0h24"))
    }

    @Test fun twoToneLaysASoftFillUnderTheLines() {
        val bell = IconLook(UiIcons.TWO_TONE, pack = pack).art(Lucide.BELL)!!
        assertTrue(bell.any { it.f in 0.1f..0.9f && !it.s })
        assertTrue(bell.any { it.s })
        // solid fill cuts the hands out of the clock face instead of drawing over them
        assertTrue(IconLook(UiIcons.FILL, pack = pack).art(Lucide.CLOCK)!!.any { it.e && it.f == 1f })
        assertEquals(false, IconLook(UiIcons.FILL, pack = pack).art(Lucide.CLOCK)!!.first().s)
    }

    private val core = IconPack.parse(File("src/main/assets/icons/core.json").readText())

    @Test fun coreHasItsThreeStylesWithItsOwnLineAndNoSharpOnes() {
        for (name in core.names) for (style in UiIcons.entries.filter { it.core }) assertTrue(core.art(name, style, false)?.isNotEmpty() == true, "$name ${style.folder}")
        val bell = IconLook(UiIcons.CORE_LINE, sharp = true, pack = core).art(Lucide.BELL)!!
        assertTrue(bell.all { !it.s || it.w > 0f })
        assertEquals("CORE LINE", UiIcons.CORE_LINE.label)
    }
}
