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
        val on = InputLabels.CONNECTED
        val asleep = InputLabels.STANDBY
        val off = InputLabels.DISCONNECTED
        assertEquals(InputLabel("PlayStation 5", "HDMI 1 · Ready"), InputLabels.label(custom = "PlayStation 5", system = "HDMI 1", state = on))
        assertEquals(InputLabel("HDMI 3", "Off or not connected"), InputLabels.label(custom = null, system = "HDMI 3", state = off))
        assertEquals(InputLabel("HDMI 2", "Ready"), InputLabels.label(custom = " ", system = "HDMI 2", state = on))
        assertEquals(InputLabel("HDMI 2", "Asleep"), InputLabels.label(custom = null, system = "HDMI 2", state = asleep))
        assertEquals(InputLabel("Input", "Ready"), InputLabels.label(custom = null, system = null, state = on))
        // A device Android lists under the port, then the last one seen there.
        assertEquals(InputLabel("PS5", "HDMI 2 · Ready"), InputLabels.label(null, "HDMI 2", on, device = "PS5", remembered = "Old box"))
        assertEquals(InputLabel("PS5", "HDMI 2 · Off or not connected"), InputLabels.label(null, "HDMI 2", off, remembered = "PS5"))
        // AV may always read connected: never "Ready".
        assertEquals(InputLabel("AV", "AV input"), InputLabels.label(null, "AV", on, av = true))
        assertEquals(InputLabel("AV", "Off or not connected"), InputLabels.label(null, "AV", off, av = true))
        val order = listOf("AV" to false, "HDMI 3" to true, "HDMI 1" to true, "HDMI 2" to true).sortedBy { InputLabels.sortKey(it.second, it.first) }.map { it.first }
        assertEquals(listOf("HDMI 1", "HDMI 2", "HDMI 3", "AV"), order)
    }

    @Test
    fun goBackCommandIsTheTestedRollback() {
        assertEquals("./scripts/rollback.sh --apply --home TV-IP", MacCommands.goBackToGoogleHome)
    }
}
