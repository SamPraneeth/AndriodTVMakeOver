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
    val watched = setOf(GOOGLE_HOME, GOOGLE_SETUP)

    /** Ignore repeats this soon after opening the launcher, so it can never loop. */
    const val COOLDOWN_MS = 1_500L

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
    ): Boolean = turnedOnInLauncher &&
        eventPackage in watched &&
        eventClass != null && eventClass in homeActivities &&
        (lastOpenedAt == 0L || now - lastOpenedAt >= COOLDOWN_MS)

    /** True if the TV's enabled-services setting lists the helper (full or short form). */
    fun isEnabled(enabledServices: String?, packageName: String, serviceClass: String): Boolean {
        val full = "$packageName/$serviceClass"
        val short = "$packageName/${serviceClass.removePrefix(packageName)}"
        return enabledServices.orEmpty().split(':').any { it.equals(full, true) || it.equals(short, true) }
    }
}
