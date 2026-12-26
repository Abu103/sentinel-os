package dev.tachyon.sentinel.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** FILM GRAIN's tile: strong enough to see on dark and light themes, mixed light and dark, deterministic and subtle. */
class GrainTest {
    @Test fun theTileMixesLightAndDarkSpecks() {
        val px = grainPixels()
        assertEquals(GRAIN_TILE * GRAIN_TILE, px.size)
        val visible = px.filter { it ushr 24 > 0 }
        val light = visible.count { (it and 0xFFFFFF) == 0xFFFFFF }
        val dark = visible.count { (it and 0xFFFFFF) == 0 }
        assertTrue("both light and dark specks", light > px.size / 4 && dark > px.size / 4)
        // covers the backdrop without becoming solid noise
        val share = visible.size.toFloat() / px.size
        assertTrue("density $share", share in .5f..0.9f)
    }

    @Test fun specksAreClearlyVisibleButStillSubtle() {
        val px = grainPixels()
        val alphas = px.map { (it ushr 24) and 0xFF }.filter { it > 0 }
        assertTrue("max alpha ${alphas.max()}", alphas.max() >= 55)
        val avg = px.sumOf { (it ushr 24) and 0xFF }.toDouble() / px.size
        assertTrue("avg alpha $avg", avg in 8.0..40.0)
    }

    @Test fun theTileIsDeterministic() {
        assertTrue(grainPixels().contentEquals(grainPixels()))
    }
}
