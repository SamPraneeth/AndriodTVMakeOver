package com.sampraneeth.tvmakeover.core

import org.junit.Assert.assertEquals
import org.junit.Test

class SmallRulesTest {
    @Test
    fun greetingFollowsTheHour() {
        assertEquals("Good morning", Greeting.forHour(5))
        assertEquals("Good morning", Greeting.forHour(11))
        assertEquals("Good afternoon", Greeting.forHour(12))
        assertEquals("Good afternoon", Greeting.forHour(16))
        assertEquals("Good evening", Greeting.forHour(17))
        assertEquals("Good evening", Greeting.forHour(23))
        assertEquals("Good evening", Greeting.forHour(2))
    }

    @Test
    fun memoryPercentIsUsedOverTotal() {
        assertEquals(48, Memory.percentUsed(totalBytes = 100, availableBytes = 52))
        assertEquals(0, Memory.percentUsed(totalBytes = 0, availableBytes = 0))
        assertEquals(100, Memory.percentUsed(totalBytes = 10, availableBytes = -5))
    }

    @Test
    fun inputTilePrefersTheNameSetOnTheTv() {
        assertEquals(InputLabel("PlayStation 5", "HDMI 1"), InputLabels.label(custom = "PlayStation 5", system = "HDMI 1", connected = true))
        assertEquals(InputLabel("HDMI 3", "Nothing plugged in"), InputLabels.label(custom = null, system = "HDMI 3", connected = false))
        assertEquals(InputLabel("HDMI 2", "Ready"), InputLabels.label(custom = " ", system = "HDMI 2", connected = true))
        assertEquals(InputLabel("Input", "Ready"), InputLabels.label(custom = null, system = null, connected = true))
    }

    @Test
    fun goBackCommandIsTheTestedRollback() {
        assertEquals("./scripts/rollback.sh --apply --home TV-IP", MacCommands.goBackToGoogleHome)
    }
}
