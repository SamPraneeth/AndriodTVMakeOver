package com.sampraneeth.tvmakeover.core

/**
 * Google TV keeps the Home button for its own home apps: they are system apps
 * with a higher priority for Home than any installed app can have, so choosing
 * another home screen doesn't take effect. Launchers on Google TV work round
 * this with a small accessibility service: when Google TV's home screen opens,
 * it opens the launcher instead. These are its rules.
 */
object HomeHelper {
    const val GOOGLE_HOME = "com.google.android.apps.tv.launcherx"
    const val GOOGLE_SETUP = "com.google.android.tungsten.setupwraith"

    /**
     * Only Google TV's home. Its setup app also has recovery and setup screens
     * the owner may need to see, so it is never covered up.
     */
    val watched = setOf(GOOGLE_HOME)

    /** Ignore repeats this soon after opening the launcher, so it can never loop. */
    const val COOLDOWN_MS = 1_500L

    /** After TV Makeover crashes, Home stays on Google TV this long (no crash loop). */
    const val STAND_DOWN_MS = 5L * 60 * 1000

    /**
     * Only Google TV's home screens themselves (the activities that answer Home)
     * count, so its other screens, like voice search results, are left alone.
     */
    fun shouldOpenLauncher(
        eventPackage: String?,
        eventClass: String?,
        homeActivities: Set<String>,
        lastOpenedAt: Long,
        now: Long,
        turnedOnInLauncher: Boolean,
        lastCrashAt: Long = 0L,
        wallNow: Long = 0L,
    ): Boolean = turnedOnInLauncher &&
        !recentlyCrashed(lastCrashAt, wallNow) &&
        eventPackage in watched &&
        eventClass != null && eventClass in homeActivities &&
        (lastOpenedAt == 0L || now - lastOpenedAt >= COOLDOWN_MS)

    /** True within [STAND_DOWN_MS] after a crash. A crash time in the future (clock change) also counts, briefly. */
    fun recentlyCrashed(lastCrashAt: Long, wallNow: Long): Boolean =
        lastCrashAt > 0L && wallNow - lastCrashAt < STAND_DOWN_MS && lastCrashAt - wallNow < STAND_DOWN_MS

    /** True if the TV's enabled-services setting lists the helper (full or short form). */
    fun isEnabled(enabledServices: String?, packageName: String, serviceClass: String): Boolean {
        val full = "$packageName/$serviceClass"
        val short = "$packageName/${serviceClass.removePrefix(packageName)}"
        return enabledServices.orEmpty().split(':').any { it.equals(full, true) || it.equals(short, true) }
    }
}
