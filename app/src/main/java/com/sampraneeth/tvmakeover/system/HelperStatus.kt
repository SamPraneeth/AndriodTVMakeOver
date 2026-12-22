package com.sampraneeth.tvmakeover.system

import android.util.Log
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * What the Home button helper is doing, for the log (tag TVMakeoverHome) and
 * the Settings page. The helper runs in TV Makeover's own process, so Settings
 * reads this directly. Diagnostics only: nothing here changes what it does.
 */
object HelperStatus {
    const val TAG = "TVMakeoverHome"

    @Volatile var connected = false
        private set
    @Volatile var connectedAt = 0L
        private set
    @Volatile var homeScreens = emptySet<String>()
        private set
    @Volatile var lastEventAt = 0L
        private set
    @Volatile var lastEvent = ""
        private set
    @Volatile var lastDecisionAt = 0L
        private set
    @Volatile var lastDecision = ""
        private set
    @Volatile var lastOpenError: String? = null
        private set

    fun connected(homes: Set<String>) {
        connected = true
        connectedAt = System.currentTimeMillis()
        homeScreens = homes
        log("connected; Google home screens found: ${if (homes.isEmpty()) "NONE (Home presses can't be seen)" else homes.joinToString()}")
    }

    fun disconnected(why: String) {
        connected = false
        log("disconnected ($why)")
    }

    fun homeScreens(homes: Set<String>) {
        homeScreens = homes
    }

    fun event(pkg: String?, cls: String?, isHome: Boolean) {
        lastEventAt = System.currentTimeMillis()
        lastEvent = "${cls ?: "?"}${if (isHome) "" else " (not a home screen, ignored)"}"
        log("event ${pkg ?: "?"}/${cls ?: "?"} home=$isHome")
    }

    fun decision(text: String) {
        lastDecisionAt = System.currentTimeMillis()
        lastDecision = text
        log(text)
    }

    /** Log only; doesn't replace the last decision shown in Settings. */
    fun note(text: String) = log(text)

    fun openFailed(error: Throwable) {
        lastOpenError = "${error.javaClass.simpleName}: ${error.message}"
        decision("open FAILED: $lastOpenError")
    }

    fun openSucceeded() {
        lastOpenError = null
    }

    fun clock(t: Long): String = if (t <= 0L) "never" else SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(t))

    private fun log(text: String) {
        runCatching { Log.i(TAG, text) }
    }
}
