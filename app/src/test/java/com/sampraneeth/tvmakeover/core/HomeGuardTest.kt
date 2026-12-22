package com.sampraneeth.tvmakeover.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Plays out Home presses against a simple model of the TV and checks which
 * screen is in front at the end. The model is pessimistic: an open of TV
 * Makeover takes 400 ms to show and is lost if Google home shows again first
 * (the case that left Sam's TV on Google home).
 */
class HomeGuardTest {
    private enum class Front { Google, Makeover, App }

    private class Tv {
        val guard = HomeGuard()
        var front = Front.Makeover
        var resumedAt = 0L
        var opens = 0
        private val queue = sortedMapOf<Long, MutableList<() -> Unit>>()
        private var pendingOpen = -1L
        private var recheckAt = -1L
        var now = 1_000L

        fun at(t: Long, f: () -> Unit) { queue.getOrPut(t) { mutableListOf() }.add(f) }

        fun press(t: Long) = at(t + 50) { googleHomeShows() }
        fun openApp(t: Long) = at(t) { front = Front.App }

        fun googleHomeShows() {
            front = Front.Google
            pendingOpen = -1L // an open still on its way is lost
            if (guard.homeShown(now)) open()
            scheduleRecheck()
        }

        private fun scheduleRecheck() {
            val t = now + HomeHelper.RECHECK_MS
            recheckAt = t
            at(t) {
                if (recheckAt == t && guard.recheck(now, front == Front.Makeover, resumedAt)) {
                    open()
                    scheduleRecheck()
                }
            }
        }

        private fun open() {
            opens++
            val t = now + 400
            pendingOpen = t
            at(t) {
                if (pendingOpen == t) {
                    front = Front.Makeover
                    resumedAt = now
                }
            }
        }

        fun run(until: Long) {
            while (queue.isNotEmpty() && queue.firstKey() <= until) {
                val t = queue.firstKey()
                now = t
                queue.remove(t)!!.forEach { it() }
            }
        }
    }

    private fun presses(count: Int, gap: Long): Tv {
        val tv = Tv()
        repeat(count) { tv.press(1_000L + it * gap) }
        tv.run(30_000)
        return tv
    }

    @Test
    fun onePressEndsOnTvMakeover() {
        assertEquals(Front.Makeover, presses(1, 0).front)
    }

    @Test
    fun twoThreeAndFiveFastPressesEndOnTvMakeover() {
        for (count in listOf(2, 3, 5)) {
            for (gap in listOf(120L, 250L, 400L, 700L)) {
                assertEquals("$count presses, $gap ms apart", Front.Makeover, presses(count, gap).front)
            }
        }
    }

    @Test
    fun leavesAnAppOpenedRightAfterHome() {
        val tv = Tv()
        tv.press(1_000)          // Google home at 1050, TV Makeover at 1450
        tv.openApp(1_600)        // the owner opens Netflix from TV Makeover
        tv.run(30_000)
        assertEquals(Front.App, tv.front)
        assertEquals(1, tv.opens)
    }

    @Test
    fun aRecheckActsOnlyOnARecentGoogleHome() {
        val g = HomeGuard()
        assertTrue(g.homeShown(1_000))
        assertFalse("TV Makeover came forward", g.recheck(1_700, launcherResumed = true, launcherResumedAt = 1_400))
        assertFalse("it came forward and was left again", g.recheck(1_700, launcherResumed = false, launcherResumedAt = 1_400))
        assertTrue("it never came forward", g.recheck(1_700, launcherResumed = false, launcherResumedAt = 0))
        assertFalse("too long after Google home showed", g.recheck(1_000 + HomeHelper.RECHECK_WINDOW_MS + 1, false, 0))
    }

    @Test
    fun aFightWithGoogleHomeCannotLoop() {
        // Google home comes straight back every time TV Makeover opens.
        val g = HomeGuard()
        var opens = 0
        var t = 0L
        while (t < HomeHelper.CAP_WINDOW_MS) {
            if (g.homeShown(t)) opens++
            if (g.recheck(t + 50, false, 0)) opens++
            t += 100
        }
        assertTrue("opened $opens times", opens <= HomeHelper.MAX_OPENS)
    }

    @Test
    fun repeatedReportsOfOneScreenOpenOnce() {
        val g = HomeGuard()
        assertTrue(g.homeShown(1_000))
        assertFalse(g.homeShown(1_020))
        assertFalse(g.homeShown(1_100))
    }

    @Test
    fun eachDecisionSaysWhy() {
        val g = HomeGuard()
        assertTrue(g.homeShown(1_000))
        assertEquals("open", g.lastReason)
        assertFalse(g.homeShown(1_100))
        assertEquals("skipped: opened 100 ms ago (repeat)", g.lastReason)
        assertFalse(g.recheck(1_700, launcherResumed = true, launcherResumedAt = 1_400))
        assertEquals("recheck: TV Makeover already came forward", g.lastReason)
        assertFalse(g.recheck(9_000, launcherResumed = false, launcherResumedAt = 0))
        assertEquals("recheck: Google home was seen too long ago", g.lastReason)
    }
}
