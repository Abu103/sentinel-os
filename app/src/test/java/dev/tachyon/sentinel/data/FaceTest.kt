package dev.tachyon.sentinel.data

import kotlin.test.Test
import kotlin.test.assertEquals

class FaceTest {
    @Test fun onlyRoundFacesKeepTheSquare() =
        assertEquals(setOf(Face.ORBIT, Face.DIAL, Face.RADAR, Face.ECLIPSE), Face.entries.filter { it.round }.toSet())

    @Test fun rollShowsWorldTimesUntilTurnedOff() {
        assertEquals(true, Settings().showWorld)
        assertEquals(false, decodeSettings("""{"showWorld":false}""").showWorld)
        assertEquals(Face.RELIEF, decodeSettings("""{"face":"RELIEF"}""").face)
    }

    @Test fun eachFaceKeepsItsOwnSize() {
        val s = Settings(face = Face.SEGMENT, faceSizes = mapOf(Face.SEGMENT to 125))
        assertEquals(1.25f, s.faceScale)
        assertEquals(1f, s.copy(face = Face.ORBIT).faceScale)
    }

    @Test fun sizeStaysInRangeAndOnScreen() {
        assertEquals(1.3f, Settings(faceSizes = mapOf(Face.ORBIT to 400)).faceScale)
        assertEquals(.7f, Settings(faceSizes = mapOf(Face.ORBIT to 10)).faceScale)
        assertEquals(1.1f, fitScale(1.3f, 330), .001f)
        assertEquals(1.05f, fitScale(1.15f, 330), .001f) // every step above 100 % still grows it
        assertEquals(1f, fitScale(1f, 330), .001f)
        assertEquals(.8f, fitScale(.8f, 330), .001f)
        assertEquals(1.2f, fitScale(1.2f, 600), .001f) // room to spare: the size asked for
        assertEquals(.9f, fitScale(1f, 270), .001f) // a narrow screen shrinks it to fit
    }

    @Test fun removedFacesLoadAsTheirReplacement() {
        val s = decodeSettings("""{"face":"MIN","faceSizes":{"ARCS":120,"SPLIT":90}}""")
        assertEquals(Face.SLAB, s.face)
        assertEquals(mapOf(Face.DIAL to 120, Face.SLAB to 90), s.faceSizes)
        // RADAR came back in 1.2
        assertEquals(Face.RADAR, decodeSettings("""{"face":"RADAR"}""").face)
        // TIDE was only in the 1.2 beta
        assertEquals(Settings(face = Face.ECLIPSE, faceSizes = mapOf(Face.ECLIPSE to 110)).let { it.face to it.faceSizes }, decodeSettings("""{"face":"TIDE","faceSizes":{"TIDE":110}}""").let { it.face to it.faceSizes })
    }
}
