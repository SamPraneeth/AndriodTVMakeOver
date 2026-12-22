package com.sampraneeth.tvmakeover.core

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeHelperTest {
    private val homes = setOf("com.google.android.apps.tv.launcherx.home.HomeActivity", "com.google.android.tungsten.setupwraith.RecoveryActivity")

    private fun go(pkg: String?, cls: String?, last: Long = 0, now: Long = 10_000, on: Boolean = true) =
        HomeHelper.shouldOpenLauncher(pkg, cls, homes, last, now, on)

    @Test
    fun opensTheLauncherWhenGoogleTvHomeShows() {
        assertTrue(go(HomeHelper.GOOGLE_HOME, "com.google.android.apps.tv.launcherx.home.HomeActivity"))
        assertTrue(go(HomeHelper.GOOGLE_SETUP, "com.google.android.tungsten.setupwraith.RecoveryActivity"))
    }

    @Test
    fun leavesGoogleTvsOtherScreensAlone() {
        assertFalse(go(HomeHelper.GOOGLE_HOME, "com.google.android.apps.tv.launcherx.search.SearchActivity"))
        assertFalse(go(HomeHelper.GOOGLE_HOME, null))
    }

    @Test
    fun ignoresOtherApps() {
        assertFalse(go("com.netflix.ninja", "com.google.android.apps.tv.launcherx.home.HomeActivity"))
        assertFalse(go(null, null))
    }

    @Test
    fun neverLoopsAndCanBePaused() {
        assertFalse(go(HomeHelper.GOOGLE_HOME, homes.first(), last = 9_000, now = 10_000))
        assertTrue(go(HomeHelper.GOOGLE_HOME, homes.first(), last = 8_000, now = 10_000))
        assertFalse(go(HomeHelper.GOOGLE_HOME, homes.first(), on = false))
    }

    @Test
    fun readsTheEnabledServicesSetting() {
        val pkg = "com.sampraneeth.tvmakeover"
        val cls = "com.sampraneeth.tvmakeover.system.HomeButtonService"
        assertTrue(HomeHelper.isEnabled("a.b/.C:com.sampraneeth.tvmakeover/.system.HomeButtonService", pkg, cls))
        assertTrue(HomeHelper.isEnabled("com.sampraneeth.tvmakeover/com.sampraneeth.tvmakeover.system.HomeButtonService", pkg, cls))
        assertFalse(HomeHelper.isEnabled("a.b/.C", pkg, cls))
        assertFalse(HomeHelper.isEnabled(null, pkg, cls))
    }
}
