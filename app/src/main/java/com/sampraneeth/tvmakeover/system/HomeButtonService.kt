package com.sampraneeth.tvmakeover.system

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import com.sampraneeth.tvmakeover.MainActivity
import com.sampraneeth.tvmakeover.core.HomeGuard
import com.sampraneeth.tvmakeover.core.HomeHelper

/**
 * The Home button helper. Google TV always sends Home to its own home screen,
 * so when that screen opens, this opens TV Makeover instead.
 *
 * It only receives events from Google TV's home app (see
 * res/xml/home_button_service.xml), reads no screen content, and is off until
 * the owner turns it on in the TV's Accessibility settings. TV Makeover's own
 * Settings can pause it, and rollback.sh --home turns it off. If TV Makeover
 * crashes, it stands down for a few minutes so Home stays on Google TV.
 */
class HomeButtonService : AccessibilityService() {
    private var homes: Set<String> = emptySet()
    private val guard = HomeGuard()
    private val main = Handler(Looper.getMainLooper())
    private val recheck = Runnable {
        blockReason()?.let {
            HelperStatus.decision("recheck: not allowed ($it)")
            return@Runnable
        }
        val now = SystemClock.elapsedRealtime()
        val open = guard.recheck(now, LauncherVisibility.resumed, LauncherVisibility.resumedAt)
        HelperStatus.decision(if (open) "recheck: TV Makeover didn't come forward, opening it again" else guard.lastReason)
        if (open) {
            openLauncher()
            // One more look in case this open was dropped too; the guard's 2 s
            // window and open cap stop it there.
            main.postDelayed(recheckRef, HomeHelper.RECHECK_MS)
        }
    }
    private val recheckRef: Runnable get() = recheck

    override fun onServiceConnected() {
        homes = googleHomeActivities()
        HelperStatus.connected(homes)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        if (homes.isEmpty()) {
            homes = googleHomeActivities()
            HelperStatus.homeScreens(homes)
        }
        val pkg = event.packageName?.toString()
        val cls = event.className?.toString()
        val isHome = HomeHelper.isGoogleHome(pkg, cls, homes)
        HelperStatus.event(pkg, cls, isHome)
        if (!isHome) return
        blockReason()?.let {
            HelperStatus.decision("Google home seen, not opening: $it")
            return
        }
        val open = guard.homeShown(SystemClock.elapsedRealtime())
        HelperStatus.decision(if (open) "Google home seen, opening TV Makeover" else "Google home seen, ${guard.lastReason}")
        if (open) openLauncher()
        // Look again shortly: a fast second press, or an open Android dropped,
        // would otherwise leave the TV on Google home.
        main.removeCallbacks(recheck)
        main.postDelayed(recheck, HomeHelper.RECHECK_MS)
        HelperStatus.note("recheck in ${HomeHelper.RECHECK_MS} ms")
    }

    /** Null when the helper may open TV Makeover; otherwise why not (paused, or standing down after a crash). */
    private fun blockReason(): String? {
        if (!isTurnedOn(this)) return "paused in TV Makeover's Settings"
        val crashAt = CrashLog.lastCrashAt(this)
        if (HomeHelper.recentlyCrashed(crashAt, System.currentTimeMillis())) {
            return "TV Makeover crashed at ${HelperStatus.clock(crashAt)}, standing down until ${HelperStatus.clock(crashAt + HomeHelper.STAND_DOWN_MS)}"
        }
        return null
    }

    private fun openLauncher() {
        runCatching {
            startActivity(
                Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_HOME)
                    .setClass(this, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED),
            )
        }.onSuccess { HelperStatus.openSucceeded() }.onFailure { HelperStatus.openFailed(it) }
    }

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        HelperStatus.disconnected("unbound")
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        main.removeCallbacks(recheck)
        HelperStatus.disconnected("destroyed")
        super.onDestroy()
    }

    /** The activities in Google TV's home app that answer Home, enabled or not. */
    private fun googleHomeActivities(): Set<String> = runCatching {
        packageManager.queryIntentActivities(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
            PackageManager.MATCH_DISABLED_COMPONENTS,
        ).map { it.activityInfo }.filter { it.packageName in HomeHelper.watched }.map { it.name }.toSet()
    }.getOrDefault(emptySet())

    companion object {
        private const val PREFS = "launcher"
        private const val KEY_ON = "home_helper_on"

        /** TV Makeover's own pause switch. On by default once the TV's setting is on. */
        fun isTurnedOn(context: Context): Boolean =
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_ON, true)

        fun setTurnedOn(context: Context, on: Boolean) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_ON, on).apply()
        }

        /** Whether the owner has turned the helper on in the TV's Accessibility settings. */
        fun isEnabledOnTv(context: Context): Boolean = runCatching {
            HomeHelper.isEnabled(
                Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES),
                context.packageName,
                HomeButtonService::class.java.name,
            )
        }.getOrDefault(false)

        fun openAccessibilitySettings(context: Context) {
            runCatching {
                context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
    }
}
