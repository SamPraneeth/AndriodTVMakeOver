package com.sampraneeth.tvmakeover.core

import org.json.JSONObject
import java.util.Locale

/** A link to a title inside a streaming service, from the Streaming Availability API. */
data class StreamLink(
    val serviceId: String,
    val serviceName: String,
    val type: String,
    val link: String,
    val videoLink: String?,
    val audios: List<String>,
    val subtitles: List<String>,
)

/**
 * Reads the Streaming Availability API (Movie of the Night). It takes TMDB ids
 * ("movie/238", "tv/1396") and returns, per country, each service's deep link
 * and its audio and subtitle languages. The key goes in a header, never the address.
 */
object StreamJson {
    const val BASE = "https://api.movieofthenight.com/v4"

    fun showUrl(kind: Kind, tmdbId: Long): String =
        "$BASE/shows/${if (kind == Kind.Movie) "movie" else "tv"}/$tmdbId?series_granularity=show&output_language=en"

    /** Writes links back in the API's own shape, so [parse] reads the saved copy too. */
    fun encode(links: Map<String, List<StreamLink>>): String = JSONObject().put("streamingOptions", JSONObject().apply {
        links.forEach { (code, list) ->
            put(code.lowercase(Locale.US), org.json.JSONArray().apply {
                list.forEach { l ->
                    put(JSONObject()
                        .put("service", JSONObject().put("id", l.serviceId).put("name", l.serviceName))
                        .put("type", l.type).put("link", l.link).put("videoLink", l.videoLink ?: "")
                        .put("audios", org.json.JSONArray().apply { l.audios.forEach { put(JSONObject().put("language", it)) } })
                        .put("subtitles", org.json.JSONArray().apply { l.subtitles.forEach { put(JSONObject().put("locale", JSONObject().put("language", it))) } }))
                }
            })
        }
    }).toString()

    /** Links by upper-case country code. Only https links are kept. */
    fun parse(json: String): Map<String, List<StreamLink>> = runCatching {
        val opts = JSONObject(json).optJSONObject("streamingOptions") ?: return emptyMap()
        buildMap {
            opts.keys().forEach { code ->
                val arr = opts.optJSONArray(code) ?: return@forEach
                val list = (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    val service = o.optJSONObject("service") ?: return@mapNotNull null
                    val link = o.optString("link").takeIf { it.startsWith("https://") } ?: return@mapNotNull null
                    StreamLink(
                        serviceId = service.optString("id"),
                        serviceName = service.optString("name"),
                        type = o.optString("type"),
                        link = link,
                        videoLink = o.optString("videoLink").takeIf { it.startsWith("https://") },
                        audios = o.optJSONArray("audios").let { a ->
                            if (a == null) emptyList() else (0 until a.length()).mapNotNull { LanguageCodes.name(a.optJSONObject(it)?.optString("language")) }
                        }.distinct(),
                        subtitles = o.optJSONArray("subtitles").let { a ->
                            if (a == null) emptyList() else (0 until a.length()).mapNotNull {
                                LanguageCodes.name(a.optJSONObject(it)?.optJSONObject("locale")?.optString("language"))
                            }
                        }.distinct(),
                    )
                }
                if (list.isNotEmpty()) put(code.uppercase(Locale.US), list)
            }
        }
    }.getOrDefault(emptyMap())
}

object DeepLinks {
    /** TMDB provider ids to the API's service ids. */
    private val serviceIds = mapOf(
        8 to "netflix", 1796 to "netflix",
        9 to "prime", 119 to "prime", 10 to "prime",
        337 to "disney",
        1899 to "hbo", 384 to "hbo",
        15 to "hulu",
        350 to "apple", 2 to "apple",
        531 to "paramount",
        386 to "peacock",
        122 to "hotstar", 2336 to "hotstar",
        232 to "zee5",
        237 to "sonyliv",
        283 to "crunchyroll",
        11 to "mubi",
    )

    fun serviceIdFor(providerId: Int): String? = serviceIds[providerId]

    /**
     * The link for the service that was pressed, in that country: by id, then by name.
     * A service can list one title more than once in a country (Prime Video may have
     * the original and a dub as separate entries). Then the entry with
     * [preferredAudio] wins, so pressing it opens the dubbed one.
     */
    fun find(links: Map<String, List<StreamLink>>, region: String, offer: WatchOffer, preferredAudio: String? = null): StreamLink? {
        val list = links[region.uppercase(Locale.US)].orEmpty()
        val id = serviceIdFor(offer.providerId)
        val name = simple(offer.providerName)
        val matches = list.filter { it.serviceId == id }.ifEmpty {
            list.filter { val n = simple(it.serviceName); n.isNotEmpty() && (n.contains(name) || name.contains(n)) }
        }
        return pick(matches, preferredAudio)
    }

    /** Of one service's entries, the first with [preferredAudio], else the first. */
    fun pick(entries: List<StreamLink>, preferredAudio: String?): StreamLink? =
        entries.firstOrNull { e -> preferredAudio != null && e.audios.any { it.equals(preferredAudio, ignoreCase = true) } } ?: entries.firstOrNull()

    /**
     * True when no service in any country lists [language] audio for a title made
     * in another language. Details then offers to search the service's app for the
     * title plus the language, worded as a search, since a dub may still be there.
     */
    fun needsSearch(links: Map<String, List<StreamLink>>, language: String?, originalLanguage: String?): Boolean =
        language != null && !language.equals(originalLanguage, ignoreCase = true) &&
            links.values.none { ls -> ls.any { l -> l.audios.any { it.equals(language, ignoreCase = true) } } }

    /** Every entry on its own, for the log: "IN prime[subscription] audios=Malayalam subs=English link=…/detail/X". */
    fun logLine(links: Map<String, List<StreamLink>>): String =
        links.entries.joinToString("; ") { (c, ls) ->
            ls.joinToString("; ") { l -> "$c ${l.serviceId}[${l.type}] audios=${l.audios.joinToString("/")} subs=${l.subtitles.take(4).joinToString("/")} link=…${l.link.takeLast(32)}" }
        }

    /** "Audio on Netflix: English, Hindi · Subtitles: English" from what the service lists. */
    fun languageLine(link: StreamLink): String? {
        val parts = listOfNotNull(
            link.audios.takeIf { it.isNotEmpty() }?.let { "Audio on ${link.serviceName}: " + it.take(6).joinToString(", ") },
            link.subtitles.takeIf { it.isNotEmpty() }?.let { "Subtitles: " + it.take(6).joinToString(", ") },
        )
        return parts.takeIf { it.isNotEmpty() }?.joinToString("   ·   ")
    }

    /**
     * Audio across every country and service the API returned, not just one.
     * [preferred] (the owner's language, for example "Telugu") comes first, with
     * where it's offered: "Telugu audio: Prime Video (India)". Then all audio
     * languages, then subtitles. Countries in [countryOrder] first.
     */
    fun audioLines(links: Map<String, List<StreamLink>>, preferred: String?, countryOrder: List<String>, countryName: (String) -> String): List<String> {
        val countries = links.keys.sortedBy { c -> countryOrder.indexOf(c).let { if (it < 0) Int.MAX_VALUE else it } }
        val all = countries.flatMap { c -> links[c].orEmpty().map { c to it } }
        val audios = all.flatMap { it.second.audios }.distinct()
        val subs = all.flatMap { it.second.subtitles }.distinct()
        fun first(list: List<String>) = if (preferred != null && preferred in list) listOf(preferred) + (list - preferred) else list
        val lines = ArrayList<String>()
        if (preferred != null) {
            val where = all.filter { preferred in it.second.audios }
                .map { (c, l) -> "${l.serviceName} (${countryName(c)})" }
                .distinct()
            if (where.isNotEmpty()) lines += "$preferred audio: " + where.take(4).joinToString(", ")
        }
        if (audios.isNotEmpty()) lines += "Audio: " + first(audios).take(8).joinToString(", ")
        if (subs.isNotEmpty()) lines += "Subtitles: " + first(subs).take(6).joinToString(", ")
        return lines
    }

    private fun simple(s: String) = s.lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "").removeSuffix("plus")
}

/** Language names from two- or three-letter codes (ISO 639-1 or 639-2). */
object LanguageCodes {
    private val bibliographic = mapOf("fre" to "fr", "ger" to "de", "chi" to "zh", "dut" to "nl", "cze" to "cs", "gre" to "el", "per" to "fa", "rum" to "ro", "slo" to "sk", "wel" to "cy", "may" to "ms", "bur" to "my", "arm" to "hy", "geo" to "ka", "alb" to "sq", "baq" to "eu", "ice" to "is", "mac" to "mk", "tib" to "bo")
    private val threeToTwo: Map<String, String> by lazy {
        Locale.getISOLanguages().mapNotNull { two -> runCatching { Locale(two).isO3Language to two }.getOrNull() }.toMap() + bibliographic
    }

    fun name(code: String?): String? {
        val raw = code?.trim().orEmpty()
        // Saved copies already hold names ("English").
        if (raw.length > 3 && raw.all { it.isLetter() || it == ' ' }) return raw
        val c = raw.lowercase(Locale.US)
        val two = when (c.length) {
            2 -> c
            3 -> threeToTwo[c] ?: return null
            else -> return null
        }
        return Languages.name(two)
    }
}

/** A monthly request cap, so the free plan's limit is never reached. */
object MonthlyBudget {
    data class Result(val allowed: Boolean, val used: Int)

    fun take(storedMonth: String?, used: Int, month: String, cap: Int): Result {
        val current = if (storedMonth == month) used else 0
        return if (current >= cap) Result(false, current) else Result(true, current + 1)
    }
}
