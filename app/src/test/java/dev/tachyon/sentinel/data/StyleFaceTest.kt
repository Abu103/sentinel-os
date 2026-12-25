package dev.tachyon.sentinel.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StyleFaceTest {
    @Test fun everyHomeButSentinelHasSixFacesOfItsOwn() {
        HomeStyle.entries.filter { it != HomeStyle.SENTINEL }.forEach { h ->
            assertEquals(6, facesFor(h).size, "$h")
            assertTrue(facesFor(h).all { it.home == h })
        }
        assertTrue(facesFor(HomeStyle.SENTINEL).isEmpty())
    }

    @Test fun aHomeStartsOnItsFirstFaceAndKeepsItsPick() {
        val s = Settings()
        assertEquals(StyleFace.CARD, s.faceOf(HomeStyle.DECK))
        assertEquals(StyleFace.STACK, s.faceOf(HomeStyle.POSTER))
        assertNull(s.faceOf(HomeStyle.SENTINEL))
        val picked = s.pickFace(StyleFace.TICKET).pickFace(StyleFace.SWEEP)
        assertEquals(StyleFace.TICKET, picked.faceOf(HomeStyle.DECK))
        assertEquals(StyleFace.SWEEP, picked.faceOf(HomeStyle.SIGNAL))
        // a face saved under the wrong home (an edited code) falls back to that home's first
        assertEquals(StyleFace.LINE, Settings(homeFaces = mapOf(HomeStyle.BRIEF to StyleFace.LCD)).faceOf(HomeStyle.BRIEF))
    }

    @Test fun ringsFillFromTheShownValue() {
        assertEquals(.84f, ringLevel(Readout.PWR, "84%"), .001f)
        assertEquals(.5f, ringLevel(Readout.STEPS, "5000"), .001f)
        assertEquals(0f, ringLevel(Readout.NEXT, "--"))
        assertEquals(1f, ringLevel(Readout.NOTIF, "24"))
    }
}
