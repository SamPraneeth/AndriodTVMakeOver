package com.sampraneeth.tvmakeover.core

enum class Page { Home, Search, Apps, Settings, Details }

enum class BackAction { GoHome, CloseDetails, ScrollHomeToTop, StayOnHome, Exit }

/** What Back on the remote does. A home screen never closes itself on Back. */
object BackPolicy {
    fun onBack(page: Page, homeScrolled: Boolean): BackAction = when {
        page == Page.Details -> BackAction.CloseDetails
        page != Page.Home -> BackAction.GoHome
        homeScrolled -> BackAction.ScrollHomeToTop
        else -> BackAction.StayOnHome
    }
}
