package com.sampraneeth.tvmakeover.system

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.SystemClock
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import com.sampraneeth.tvmakeover.MainActivity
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
    private var lastOpenedAt = 0L

    override fun onServiceConnected() {
        homes = googleHomeActivities()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        if (homes.isEmpty()) homes = googleHomeActivities()
        val now = SystemClock.elapsedRealtime()
        val open = HomeHelper.shouldOpenLauncher(
            eventPackage = event.packageName?.toString(),
            eventClass = event.className?.toString(),
            homeActivities = homes,
            lastOpenedAt = lastOpenedAt,
            now = now,
            turnedOnInLauncher = isTurnedOn(this),
            lastCrashAt = CrashLog.lastCrashAt(this),
            wallNow = System.currentTimeMillis(),
        )
        if (!open) return
        lastOpenedAt = now
        runCatching {
            startActivity(
                Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_HOME)
                    .setClass(this, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED),
            )
        }
    }

    override fun onInterrupt() = Unit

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
