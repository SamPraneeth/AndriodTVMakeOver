package com.sampraneeth.tvmakeover.system

import android.os.SystemClock

/**
 * Whether TV Makeover's screen is in front, for the Home button helper in the
 * same app. Set by MainActivity; elapsedRealtime times.
 */
object LauncherVisibility {
    @Volatile var resumed = false
        private set
    @Volatile var resumedAt = 0L
        private set

    fun onResume() {
        resumedAt = SystemClock.elapsedRealtime()
        resumed = true
    }

    fun onPause() {
        resumed = false
    }
}
