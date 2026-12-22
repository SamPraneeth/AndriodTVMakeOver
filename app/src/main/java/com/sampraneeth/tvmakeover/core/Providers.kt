package com.sampraneeth.tvmakeover.core

/**
 * Streaming services by TMDB provider id, with the TV app each one opens.
 * The letter is our own placeholder badge, not the service's logo.
 */
data class ProviderApp(val name: String, val letter: String, val packageName: String?)

object Providers {
    private val known = mapOf(
        8 to ProviderApp("Netflix", "N", "com.netflix.ninja"),
        1796 to ProviderApp("Netflix", "N", "com.netflix.ninja"),
        9 to ProviderApp("Prime Video", "P", "com.amazon.amazonvideo.livingroom"),
        119 to ProviderApp("Prime Video", "P", "com.amazon.amazonvideo.livingroom"),
        10 to ProviderApp("Amazon Video", "A", "com.amazon.amazonvideo.livingroom"),
        122 to ProviderApp("JioHotstar", "H", "in.startv.hotstar"),
        2336 to ProviderApp("JioHotstar", "H", "in.startv.hotstar"),
        337 to ProviderApp("Disney+", "D", "com.disney.disneyplus"),
        15 to ProviderApp("Hulu", "H", "com.hulu.livingroomplus"),
        1899 to ProviderApp("Max", "M", "com.wbd.stream"),
        350 to ProviderApp("Apple TV+", "A", "com.apple.atve.androidtv.appletv"),
        2 to ProviderApp("Apple TV", "A", "com.apple.atve.androidtv.appletv"),
        3 to ProviderApp("Google Play", "G", null),
        192 to ProviderApp("YouTube", "Y", "com.google.android.youtube.tv"),
        531 to ProviderApp("Paramount+", "P", "com.cbs.ott"),
        386 to ProviderApp("Peacock", "P", "com.peacocktv.peacockandroid"),
        232 to ProviderApp("ZEE5", "Z", "com.graymatrix.did"),
        237 to ProviderApp("SonyLIV", "S", "com.sonyliv"),
        309 to ProviderApp("Sun NXT", "S", "com.suntv.sunnxt"),
        283 to ProviderApp("Crunchyroll", "C", "com.crunchyroll.crunchyroid"),
    )

    fun forId(id: Int): ProviderApp? = known[id]

    fun letterFor(name: String): String = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"

    fun app(offer: WatchOffer): ProviderApp = forId(offer.providerId) ?: ProviderApp(offer.providerName, letterFor(offer.providerName), null)
}
