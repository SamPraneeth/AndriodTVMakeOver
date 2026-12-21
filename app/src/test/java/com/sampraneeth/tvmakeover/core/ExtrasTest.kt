package com.sampraneeth.tvmakeover.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExtrasTest {
    @Test
    fun statusFollowsWhatTheTvReportsAndTheOwnersYes() {
        assertEquals(ExtraStatus.NotOnThisTv, Extras.status(installed = false, enabled = false, yesRecorded = false))
        assertEquals(ExtraStatus.TurnedOff, Extras.status(installed = true, enabled = false, yesRecorded = false))
        assertEquals(ExtraStatus.TurnedOff, Extras.status(installed = true, enabled = false, yesRecorded = true))
        assertEquals(ExtraStatus.YesRecorded, Extras.status(installed = true, enabled = true, yesRecorded = true))
        assertEquals(ExtraStatus.NeedsYes, Extras.status(installed = true, enabled = true, yesRecorded = false))
    }

    @Test
    fun macCommandUsesDisableUserForTheTvsUser() {
        assertEquals("adb shell pm disable-user --user 0 com.tcl.exhibit", Extras.disableCommand("com.tcl.exhibit"))
    }

    @Test
    fun refusesSomethingThatIsNotAPackageName() {
        assertNull(Extras.disableCommand("com.tcl; rm -rf /"))
        assertNull(Extras.disableCommand("nodots"))
    }

    @Test
    fun extrasListHasNoDuplicatesAndOnlyValidNames() {
        val names = Extras.known.map { it.packageName }
        assertEquals(names.size, names.toSet().size)
        names.forEach { assert(Extras.isValidPackage(it)) { it } }
    }
}
