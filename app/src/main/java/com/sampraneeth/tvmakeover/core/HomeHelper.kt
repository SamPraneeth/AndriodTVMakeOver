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

    /**
     * Google TV can report its home screen more than once for one press, so a
     * second open this soon after the last is skipped. Short, because a skipped
     * press used to leave the TV on Google home (a recheck now follows).
     */
    const val COOLDOWN_MS = 600L

    /** How long after Google home shows to look again, in case TV Makeover didn't come forward. */
    const val RECHECK_MS = 700L

    /** A recheck only acts on a Google home sighting this recent. */
    const val RECHECK_WINDOW_MS = 2_000L

    /** At most this many opens in [CAP_WINDOW_MS], so a fight with Google home can't loop. */
    const val MAX_OPENS = 8
    const val CAP_WINDOW_MS = 10_000L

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
        isGoogleHome(eventPackage, eventClass, homeActivities) &&
        (lastOpenedAt == 0L || now - lastOpenedAt >= COOLDOWN_MS)

    /** True for one of Google TV's home screens (not its search or other screens, not its setup app). */
    fun isGoogleHome(eventPackage: String?, eventClass: String?, homeActivities: Set<String>): Boolean =
        eventPackage in watched && eventClass != null && eventClass in homeActivities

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

/**
 * Decides when to open TV Makeover over Google home, however fast Home is pressed.
 * Times are from a clock that only moves forward (elapsedRealtime). Not thread
 * safe: the service calls it from the main thread only.
 *
 * Each time Google home shows, [homeShown] may open TV Makeover at once; the
 * service then calls [recheck] [HomeHelper.RECHECK_MS] later. The recheck opens
 * TV Makeover again only if Google home was the last thing seen and TV Makeover
 * hasn't come forward since, which covers a press that landed inside the
 * cooldown or an open that Android dropped.
 */
class HomeGuard {
    var lastOpenedAt = 0L
        private set
    var lastHomeAt = 0L
        private set
    private val opens = ArrayDeque<Long>()

    /** Why the last call decided what it did, for the log and Settings. Changes no decision. */
    var lastReason = ""
        private set

    /** Google TV's home screen just showed. True: open TV Makeover now. */
    fun homeShown(now: Long): Boolean {
        lastHomeAt = now
        return tryOpen(now)
    }

    /**
     * A while after Google home showed. [launcherResumed] / [launcherResumedAt]
     * come from TV Makeover's own screen in the same app. If TV Makeover came
     * forward after that sighting (and perhaps the owner then opened another
     * app), nothing happens.
     */
    fun recheck(now: Long, launcherResumed: Boolean, launcherResumedAt: Long): Boolean {
        if (lastHomeAt == 0L || now - lastHomeAt > HomeHelper.RECHECK_WINDOW_MS) {
            lastReason = "recheck: Google home was seen too long ago"
            return false
        }
        if (launcherResumed || launcherResumedAt >= lastHomeAt) {
            lastReason = "recheck: TV Makeover already came forward"
            return false
        }
        return tryOpen(now)
    }

    private fun tryOpen(now: Long): Boolean {
        if (lastOpenedAt != 0L && now - lastOpenedAt < HomeHelper.COOLDOWN_MS) {
            lastReason = "skipped: opened ${now - lastOpenedAt} ms ago (repeat)"
            return false
        }
        while (opens.isNotEmpty() && now - opens.first() >= HomeHelper.CAP_WINDOW_MS) opens.removeFirst()
        if (opens.size >= HomeHelper.MAX_OPENS) {
            lastReason = "skipped: ${HomeHelper.MAX_OPENS} opens in the last 10 s"
            return false
        }
        opens.addLast(now)
        lastOpenedAt = now
        lastReason = "open"
        return true
    }
}
