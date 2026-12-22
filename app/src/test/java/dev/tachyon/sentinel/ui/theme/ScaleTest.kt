package dev.tachyon.sentinel.ui.theme

import kotlin.test.Test
import kotlin.test.assertEquals

class ScaleTest {
    private fun scale(wDp: Int, hDp: Int, density: Float = 3f) = screenScale((wDp * density).toInt(), (hDp * density).toInt(), density)

    @Test fun theBasePhoneIsDrawnAsDesigned() = assertEquals(1f, scale(370, 840), .001f)

    @Test fun smallPhonesShrinkAndBigOnesGrow() {
        assertEquals(340 / 370f, scale(340, 800), .001f)
        assertEquals(412 / 370f, scale(412, 915), .001f)
    }

    @Test fun theScaleStaysBetweenItsLimits() {
        assertEquals(.85f, scale(300, 640), .001f)
        assertEquals(1.25f, scale(800, 1280), .001f)
    }

    @Test fun shortScreensShrinkToFitTheirHeight() = assertEquals(720 / 792f, scale(392, 720), .001f)

    @Test fun sidewaysTheShortSideCountsAsTheWidth() = assertEquals(scale(392, 872), scale(872, 392), .001f)

    @Test fun densityDoesNotChangeTheScale() = assertEquals(scale(360, 800, 2f), scale(360, 800, 3.5f), .001f)
}
