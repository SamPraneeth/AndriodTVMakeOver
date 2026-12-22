package com.sampraneeth.tvmakeover.core

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BoxBlurTest {
    private fun argb(a: Int, r: Int, g: Int, b: Int) = (a shl 24) or (r shl 16) or (g shl 8) or b
    private fun red(p: Int) = (p shr 16) and 0xFF

    @Test
    fun radiusZeroLeavesPixelsUnchanged() {
        val px = IntArray(12) { argb(255, it * 10, 0, 0) }
        assertArrayEquals(px, BoxBlur.blur(px, 4, 3, radius = 0, passes = 3))
    }

    @Test
    fun uniformImageStaysUniform() {
        val c = argb(255, 40, 80, 120)
        val out = BoxBlur.blur(IntArray(64) { c }, 8, 8, radius = 3, passes = 3)
        out.forEach { assertEquals(c, it) }
    }

    @Test
    fun brightPixelSpreadsToItsNeighbours() {
        val w = 9
        val h = 9
        val px = IntArray(w * h) { argb(255, 0, 0, 0) }
        px[4 * w + 4] = argb(255, 255, 255, 255)
        val out = BoxBlur.blur(px, w, h, radius = 1, passes = 1)
        assertTrue("centre dims", red(out[4 * w + 4]) in 1..254)
        assertTrue("neighbour lights up", red(out[4 * w + 5]) > 0)
        assertEquals("far corner stays dark", 0, red(out[0]))
    }

    @Test
    fun doesNotChangeTheInputArray() {
        val px = IntArray(16) { argb(255, if (it == 5) 255 else 0, 0, 0) }
        val copy = px.copyOf()
        BoxBlur.blur(px, 4, 4, radius = 1, passes = 2)
        assertArrayEquals(copy, px)
    }

    @Test
    fun keepsOpaqueAlpha() {
        val px = IntArray(25) { argb(255, it * 9, 0, 0) }
        BoxBlur.blur(px, 5, 5, radius = 2, passes = 3).forEach { assertEquals(255, it ushr 24) }
    }
}
