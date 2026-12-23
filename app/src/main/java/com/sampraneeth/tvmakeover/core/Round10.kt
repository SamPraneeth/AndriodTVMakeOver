package com.sampraneeth.tvmakeover.core

import java.util.Locale

/**
 * The main watch button (Details' "Open in", Home's Watch on): which service,
 * in which country. Countries in this order: the VPN's when the VPN is on and
 * its country is known, then the TV's own, then the US, then the rest of the
 * five. Within that, a service that has the owner's language comes first. A
 * title listed only in another country (India, say) still gets a button.
 *
 * VPN on but country unknown: the TV's own country comes first, as with no VPN.
 * Title on no service in the VPN's country: the next country in the order.
 */
object WatchPick {
    data class Choice(val offer: WatchOffer, val country: String)

    fun countryOrder(home: String, vpnOn: Boolean, vpnCountry: String?): List<String> {
        val vpn = vpnCountry?.uppercase(Locale.US)?.let { if (it == "UK") "GB" else it }?.takeIf { vpnOn && it.length == 2 }
        return (listOfNotNull(vpn, home.uppercase(Locale.US), "US") + Regions.shown).distinct()
    }

    /** [canOpen]: the service's app is known (and so can be opened). [hasLanguage]: that service lists the owner's language there. */
    fun ordered(
        offers: Map<String, List<WatchOffer>>,
        countries: List<String>,
        canOpen: (WatchOffer) -> Boolean,
        hasLanguage: (country: String, offer: WatchOffer) -> Boolean,
    ): List<Choice> {
        val all = (countries + offers.keys).distinct().flatMap { c -> offers[c].orEmpty().filter(canOpen).map { Choice(it, c) } }
        val (withLang, rest) = all.partition { hasLanguage(it.country, it.offer) }
        return withLang + rest
    }

    fun choose(
        offers: Map<String, List<WatchOffer>>,
        countries: List<String>,
        canOpen: (WatchOffer) -> Boolean,
        hasLanguage: (country: String, offer: WatchOffer) -> Boolean,
    ): Choice? = ordered(offers, countries, canOpen, hasLanguage).firstOrNull()

    /** Up to [max] different services for Home's Watch on chips, in the same order. */
    fun chips(
        offers: Map<String, List<WatchOffer>>,
        countries: List<String>,
        canOpen: (WatchOffer) -> Boolean,
        hasLanguage: (country: String, offer: WatchOffer) -> Boolean,
        max: Int = 2,
    ): List<Choice> = ordered(offers, countries, canOpen, hasLanguage).distinctBy { it.offer.providerId }.take(max)
}

/**
 * Turning the Home button off takes two presses of OK within [WINDOW_MS], so a
 * stray OK can't switch it off. Turning it on is one press.
 */
object ConfirmToggle {
    const val WINDOW_MS = 4_000L

    data class State(val on: Boolean, val armedAt: Long = 0L) {
        fun armed(now: Long) = on && armedAt > 0 && now - armedAt < WINDOW_MS
    }

    fun press(s: State, now: Long): State = when {
        !s.on -> State(on = true)
        s.armed(now) -> State(on = false)
        else -> s.copy(armedAt = now)
    }
}

/**
 * Editing Home's apps: apps keep their place while editing (a hidden app stays
 * where it is until Done), OK shows or hides only that app, and the arrows move
 * it one place. [saved] is what Home shows: the shown apps in this order.
 */
data class EditSession(val order: List<String>, val shown: Set<String>) {
    val saved: List<String> get() = order.filter { it in shown }

    fun toggle(pkg: String) = copy(shown = if (pkg in shown) shown - pkg else shown + pkg)

    fun move(pkg: String, delta: Int): EditSession {
        val i = order.indexOf(pkg)
        if (i < 0) return this
        val j = (i + delta).coerceIn(0, order.lastIndex)
        if (i == j) return this
        val list = order.toMutableList()
        list.removeAt(i)
        list.add(j, pkg)
        return copy(order = list)
    }

    companion object {
        fun start(installed: List<String>, saved: List<String>?): EditSession {
            val rows = HomeApps.editList(installed, saved)
            return EditSession(rows.map { it.first }, rows.filter { it.second }.map { it.first }.toSet())
        }
    }
}

/** Where the remote can't go from a poster in a grid: past the row's end or below the last row. */
object GridEdges {
    fun rightBlocked(index: Int, count: Int, columns: Int): Boolean = index % columns == columns - 1 || index == count - 1
    fun downBlocked(index: Int, count: Int, columns: Int): Boolean = count == 0 || index / columns == (count - 1) / columns
    fun leftBlocked(index: Int, columns: Int): Boolean = index % columns == 0
}

/** A row remembers the last item focused in it; coming back lands there, or on the first item. */
object RowMemory {
    fun target(last: String?, keys: List<String>): String? = last?.takeIf { it in keys } ?: keys.firstOrNull()
}

/** Plain words when there's nothing to show. */
object Wording {
    const val NO_INTERNET = "No internet"
    const val USED_UP = "Today's lookups are used up. More tomorrow."

    fun search(hasKeys: Boolean, searching: Boolean, ready: Boolean, results: Int, online: Boolean): String = when {
        !hasKeys -> "Searching sample titles. Add your free TMDB and OMDb keys for real ones."
        searching -> "Searching"
        ready && results == 0 && !online -> NO_INTERNET
        ready && results == 0 -> "Nothing found"
        results > 0 -> "Results"
        else -> "Type two letters or more"
    }

    fun samples(online: Boolean) = if (online) "Couldn't reach TMDB just now, so these are samples." else "$NO_INTERNET, so these are samples."
}

/** One short line about each tab, shown while it's highlighted (side menu and Search). */
object TabInfo {
    const val DELAY_MS = 300L
    val side = mapOf(
        "Home" to "Tonight's pick, your apps and what you were watching",
        "Search" to "Find a title by name, genre, year or language",
        "Inputs" to "HDMI and AV: each input and whether it is ready",
        "Apps" to "All your apps, extras and the Play Store",
        "Settings" to "Home button, VPN country, language and more",
    )
    const val BY_NAME = "Type or say a title's name"
    const val BY_GENRE = "Top rated titles in one genre, all time"
    const val BY_YEAR = "Top rated titles from one year, or the last 12 months"
    const val LANGUAGE = "Titles made in, or with audio in, the language you pick"
}

/** The words of the hover line: the facts that a cut-off name or a bare icon leaves out. */
object HoverText {
    /** "Full name (2024) · IMDb 8.1 · Malayalam · The story starts…"; parts with nothing are left out. */
    fun title(t: Title): String = listOfNotNull(
        t.name + (t.year?.let { " ($it)" } ?: ""),
        t.scores?.imdb?.let { "IMDb %.1f".format(java.util.Locale.US, it) },
        Languages.name(t.language),
        t.overview.trim().takeIf { it.isNotEmpty() },
    ).joinToString(" · ")

    /** "Prime Video, US: included, Telugu audio". [hasLanguage] only from saved data. */
    fun chip(serviceName: String, country: String, offer: Offer, language: String?, hasLanguage: Boolean): String =
        "$serviceName, ${VpnCountry.name(country)}: ${offer.label.lowercase(java.util.Locale.US)}" + if (hasLanguage && language != null) ", $language audio" else ""

    fun watchNext(title: String, app: String?, progress: Float?): String =
        listOfNotNull(title, app?.let { "in $it" }, progress?.let { "${(it * 100).toInt()}% watched" }).joinToString(" · ")
}
