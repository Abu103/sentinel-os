package dev.tachyon.sentinel.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class VisualizerTest {
    @Test fun beatModeRestsWhenPausedAndMovesWhenPlaying() {
        assertTrue(beatLevels(1.0, 16, playing = false).all { it == .06f })
        val a = beatLevels(1.0, 16, true); val b = beatLevels(1.2, 16, true)
        assertTrue(a.all { it in 0f..1f }); assertTrue(!a.contentEquals(b))
        assertTrue(beatLevels(0.0, 16, true)[0] > beatLevels(0.0, 16, true)[15]) // the kick lives in the lows
    }

    @Test fun silenceIsFlatAndAToneLightsItsBand() {
        assertTrue(fftToBands(ByteArray(1024), 32).all { it == 0f })
        val tone = ByteArray(1024).also { it[2 * 20] = 120; it[2 * 20 + 1] = 0 } // bin 20
        val bands = fftToBands(tone, 32)
        assertEquals(bands.indices.maxBy { bands[it] }, bands.indexOfFirst { it > 0f })
        assertTrue(bands.max() > .9f)
    }

    // some phones hand the visualizer zeros (offloaded or protected playback), which must not count as music
    @Test fun zerosAndNoiseAreSilentButMusicIsNot() {
        assertTrue(isSilent(fftToBands(ByteArray(1024), 24)))
        assertTrue(isSilent(fftToBands(ByteArray(1024) { 1 }, 24)))
        assertTrue(!isSilent(fftToBands(ByteArray(1024).also { it[40] = 60 }, 24)))
    }

    @Test fun calmStylesEaseAndRoundOnesGetRoom() {
        assertEquals(listOf(VizStyle.CAPSULES, VizStyle.CURVE, VizStyle.HOP, VizStyle.LEVEL, VizStyle.BLOOM), VizStyle.entries.filter { it.calm })
        assertEquals(listOf(VizStyle.RING, VizStyle.PULSE, VizStyle.BLOOM), VizStyle.entries.filter { it.round })
        assertEquals(VizStyle.entries.drop(8).toSet(), NewVizStyles)
    }

    @Test fun mirrorIsBackAndTheRemovedOnesStillLoadBars() {
        assertEquals(VizStyle.MIRROR, decodeSettings("""{"vizStyle":"MIRROR"}""").vizStyle)
        assertEquals(VizStyle.BARS, decodeSettings("""{"vizStyle":"WAVE"}""").vizStyle)
    }

    @Test fun groupsAverageEvenlyAndLiftQuietSound() {
        val g = groupLevels(floatArrayOf(.1f, .1f, .6f, .6f, 1f, 1f), 3)
        assertEquals(listOf(0f, lift(.6f), 1f), g.toList())
        assertEquals(0f, lift(.12f)); assertEquals(1f, lift(.9f))
        assertEquals(4, groupLevels(FloatArray(3) { .5f }, 4).size) // more groups than bands still fills every one
        assertTrue(groupLevels(FloatArray(3) { .5f }, 4).all { it == lift(.5f) })
    }

    @Test fun smoothingRisesFastAndFallsSlowly() {
        assertEquals(.6f, smooth(floatArrayOf(0f), floatArrayOf(1f))[0], 1e-4f)
        assertEquals(.85f, smooth(floatArrayOf(1f), floatArrayOf(0f))[0], 1e-4f)
    }

    @Test fun visualizerDefaults() {
        val s = Settings()
        assertEquals(true, s.viz); assertEquals(VizStyle.BARS, s.vizStyle); assertEquals(VizSource.BEAT, s.vizSource)
        assertEquals(24, s.vizBands); assertEquals(VizGain.MID, s.vizGain); assertEquals(VizColor.ACCENT, s.vizColor)
    }

    // the player draws every frame: the levels go into arrays it keeps, never new ones
    @Test fun framesReuseTheirArrays() {
        val out = FloatArray(16)
        assertTrue(beatLevels(1.0, 16, true, out) === out)
        assertTrue(fftToBands(ByteArray(1024), 16, out = out) === out)
        assertTrue(smooth(out, FloatArray(16) { .5f }, out = out) === out)
        assertTrue(beatLevels(1.0, 16, true, FloatArray(16)).contentEquals(beatLevels(1.0, 16, true)))
    }
}
