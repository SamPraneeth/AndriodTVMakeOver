package com.sampraneeth.tvmakeover.core

enum class Page { Home, Apps, Settings }

enum class BackAction { GoHome, ScrollHomeToTop, StayOnHome, Exit }

/** What Back on the remote does. A home screen never closes itself on Back. */
object BackPolicy {
    fun onBack(page: Page, homeScrolled: Boolean): BackAction = when {
        page != Page.Home -> BackAction.GoHome
        homeScrolled -> BackAction.ScrollHomeToTop
        else -> BackAction.StayOnHome
    }
}
