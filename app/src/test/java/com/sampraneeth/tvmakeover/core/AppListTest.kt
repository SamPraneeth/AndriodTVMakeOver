package com.sampraneeth.tvmakeover.core

import org.junit.Assert.assertEquals
import org.junit.Test

class AppListTest {
    private val own = "com.sampraneeth.tvmakeover"

    @Test
    fun mergesTvAndPhoneLaunchersWithoutDuplicates() {
        val tv = listOf(AppEntry("com.a", "Alpha", isTvApp = true))
        val phone = listOf(AppEntry("com.a", "Alpha (phone)", isTvApp = false), AppEntry("com.b", "Beta", isTvApp = false))
        val out = AppList.merge(tv, phone, own)
        assertEquals(listOf("com.a", "com.b"), out.map { it.packageName })
        assertEquals("TV entry wins", "Alpha", out[0].label)
    }

    @Test
    fun leavesOutThisLauncherItself() {
        val out = AppList.merge(listOf(AppEntry(own, "TV Makeover", true), AppEntry("com.x", "X", true)), emptyList(), own)
        assertEquals(listOf("com.x"), out.map { it.packageName })
    }

    @Test
    fun sortsFavouritesFirstThenAlphabetically() {
        val tv = listOf(
            AppEntry("z.zebra", "zebra", true),
            AppEntry("com.netflix.ninja", "Netflix", true),
            AppEntry("a.apple", "Apple", true),
            AppEntry("com.google.android.youtube.tv", "YouTube", true),
        )
        val out = AppList.merge(tv, emptyList(), own, favourites = listOf("com.google.android.youtube.tv", "com.netflix.ninja"))
        assertEquals(listOf("YouTube", "Netflix", "Apple", "zebra"), out.map { it.label })
    }

    @Test
    fun blankLabelFallsBackToPackageName() {
        val out = AppList.merge(listOf(AppEntry("com.q", "  ", true)), emptyList(), own)
        assertEquals("com.q", out[0].label)
    }

    @Test
    fun initialIsFirstLetterOfLabel() {
        assertEquals("N", AppEntry("com.netflix.ninja", "netflix", true).initial)
        assertEquals("?", AppEntry("x.y", "", true).initial)
    }
}
