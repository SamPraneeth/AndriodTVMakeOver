package com.sampraneeth.tvmakeover.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MoreRulesTest {
    @Test
    fun typingOnTheTvKeyboard() {
        var q = SearchText.empty
        q = SearchText.type(q, "l"); q = SearchText.type(q, "o")
        q = SearchText.space(q); q = SearchText.space(q)
        assertEquals("lo ", q)
        q = SearchText.backspace(q)
        assertEquals("lo", q)
        assertEquals("", SearchText.clear(q))
        assertEquals("", SearchText.space(""))
        assertEquals("", SearchText.backspace(""))
        assertEquals(SearchText.MAX, SearchText.type("a".repeat(SearchText.MAX), "b").length)
    }

    @Test
    fun searchWaitsForTwoLetters() {
        assertFalse(SearchText.ready(" a "))
        assertTrue(SearchText.ready("ab"))
        assertEquals("long tide", SearchText.normalized("  long   tide "))
    }

    @Test
    fun screenFitScalesTheDesignToTheTvWidth() {
        assertEquals(2f, ScreenFit.density(widthPx = 1920), 0.001f)
        assertEquals(4f, ScreenFit.density(widthPx = 3840), 0.001f)
        assertEquals(1.3333f, ScreenFit.density(widthPx = 1280), 0.001f)
        assertEquals(1.1f, ScreenFit.fontScale(1.3f), 0.001f)
        assertEquals(0.9f, ScreenFit.fontScale(0.9f), 0.001f)
    }

    @Test
    fun focusLiftStaysSmallOnWideTiles() {
        assertEquals(1.06f, FocusLift.scale(widthPx = 100f, growPx = 8f, max = 1.06f), 0.0001f)
        assertEquals(1.04f, FocusLift.scale(widthPx = 400f, growPx = 8f, max = 1.06f), 0.0001f)
        assertEquals(1f, FocusLift.scale(widthPx = 0f, growPx = 8f, max = 1.06f), 0.0001f)
    }

    @Test
    fun providersMapToAppsOnTheTv() {
        assertEquals("com.netflix.ninja", Providers.forId(8)?.packageName)
        assertEquals("N", Providers.forId(8)?.letter)
        assertEquals("com.amazon.amazonvideo.livingroom", Providers.forId(9)?.packageName)
        assertNull(Providers.forId(999_999)?.packageName)
        assertEquals("Z", Providers.letterFor("zee5"))
    }

    @Test
    fun cacheFreshness() {
        assertTrue(CacheRule.fresh(savedAt = 1_000, now = 1_000 + CacheRule.PICKS_MS - 1, ttl = CacheRule.PICKS_MS))
        assertFalse(CacheRule.fresh(savedAt = 1_000, now = 1_000 + CacheRule.PICKS_MS + 1, ttl = CacheRule.PICKS_MS))
        assertFalse(CacheRule.fresh(savedAt = 5_000, now = 1_000, ttl = CacheRule.PICKS_MS))
    }
}
