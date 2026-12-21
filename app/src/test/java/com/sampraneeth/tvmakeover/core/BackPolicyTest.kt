package com.sampraneeth.tvmakeover.core

import org.junit.Assert.assertEquals
import org.junit.Test

class BackPolicyTest {
    @Test
    fun backOnAnotherPageGoesHome() {
        assertEquals(BackAction.GoHome, BackPolicy.onBack(Page.Apps, homeScrolled = false))
        assertEquals(BackAction.GoHome, BackPolicy.onBack(Page.Settings, homeScrolled = true))
        assertEquals(BackAction.GoHome, BackPolicy.onBack(Page.Search, homeScrolled = false))
    }

    @Test
    fun backOnDetailsReturnsToWhereItCameFrom() {
        assertEquals(BackAction.CloseDetails, BackPolicy.onBack(Page.Details, homeScrolled = false))
    }

    @Test
    fun backOnScrolledHomeScrollsToTop() {
        assertEquals(BackAction.ScrollHomeToTop, BackPolicy.onBack(Page.Home, homeScrolled = true))
    }

    @Test
    fun backOnHomeAtTopStaysPut() {
        assertEquals(BackAction.StayOnHome, BackPolicy.onBack(Page.Home, homeScrolled = false))
    }

    @Test
    fun backNeverExitsTheLauncher() {
        for (page in Page.entries) for (scrolled in listOf(true, false)) {
            val action = BackPolicy.onBack(page, scrolled)
            assert(action != BackAction.Exit) { "Back exited on $page" }
        }
    }
}
