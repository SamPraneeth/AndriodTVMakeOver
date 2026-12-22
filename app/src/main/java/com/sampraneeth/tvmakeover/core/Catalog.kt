package com.sampraneeth.tvmakeover.core

import org.json.JSONArray
import org.json.JSONObject

enum class Kind { Movie, Series }

enum class Offer(val label: String) { Included("Included"), Free("Free"), Rent("Rent"), Buy("Buy") }

/** A service that has the title. [logoPath] is TMDB's official logo for it (a TMDB image path). */
data class WatchOffer(val providerId: Int, val providerName: String, val offer: Offer, val logoPath: String? = null)

/** A real movie or series, from TMDB, with scores from OMDb once looked up. */
data class Title(
    val id: Long,
    val kind: Kind,
    val name: String,
    val year: Int?,
    val genres: List<String>,
    val overview: String,
    val language: String,
    val posterPath: String?,
    val backdropPath: String?,
    val imdbId: String? = null,
    val scores: Scores? = null,
    val imdbVotes: Int = 0,
    val runtime: String? = null,
    /** Where to watch, by country code (TMDB uses GB for the UK). */
    val offers: Map<String, List<WatchOffer>> = emptyMap(),
    /** Languages spoken in it, in English (from TMDB). Not a list of dubs or subtitles. */
    val spokenLanguages: List<String> = emptyList(),
) {
    val key: String get() = "${kind.name}:$id"
    val kindLabel: String get() = if (kind == Kind.Movie) "Movie" else "Series"
}

data class TitleDetails(
    val runtime: String?,
    val imdbId: String?,
    val offers: Map<String, List<WatchOffer>>,
    val spokenLanguages: List<String> = emptyList(),
)

object Genres {
    private val names = mapOf(
        28 to "Action", 12 to "Adventure", 16 to "Animation", 35 to "Comedy", 80 to "Crime", 99 to "Documentary",
        18 to "Drama", 10751 to "Family", 14 to "Fantasy", 36 to "History", 27 to "Horror", 10402 to "Music",
        9648 to "Mystery", 10749 to "Romance", 878 to "Sci-fi", 53 to "Thriller", 10752 to "War", 37 to "Western",
        10759 to "Action", 10762 to "Kids", 10763 to "News", 10764 to "Reality", 10765 to "Sci-fi", 10766 to "Soap",
        10767 to "Talk", 10768 to "War",
    )

    fun name(id: Int): String? = names[id]

    /** Build plan genres: thriller, mystery, sci-fi, drama, comedy, animation. */
    val movieIds = listOf(53, 9648, 878, 18, 35, 16)

    /** Series have no thriller genre on TMDB; crime stands in for it. */
    val seriesIds = listOf(9648, 10765, 18, 35, 16, 80)
}

/** Reads TMDB answers. Anything unexpected gives an empty result, never a crash. */
object TmdbJson {
    fun results(json: String, defaultKind: Kind): List<Title> = runCatching {
        val arr = JSONObject(json).optJSONArray("results") ?: return emptyList()
        (0 until arr.length()).mapNotNull { i -> title(arr.optJSONObject(i), defaultKind) }
    }.getOrDefault(emptyList())

    private fun title(o: JSONObject?, defaultKind: Kind): Title? {
        if (o == null) return null
        val kind = when (o.optString("media_type")) {
            "movie" -> Kind.Movie
            "tv" -> Kind.Series
            "" -> defaultKind
            else -> return null
        }
        val id = o.optLong("id", -1)
        val name = o.str(if (kind == Kind.Movie) "title" else "name") ?: return null
        if (id < 0) return null
        val date = o.str(if (kind == Kind.Movie) "release_date" else "first_air_date")
        return Title(
            id = id,
            kind = kind,
            name = name,
            year = date?.take(4)?.toIntOrNull(),
            genres = o.optJSONArray("genre_ids").ints().mapNotNull { Genres.name(it) }.distinct(),
            overview = o.str("overview").orEmpty(),
            language = o.str("original_language").orEmpty(),
            posterPath = o.str("poster_path"),
            backdropPath = o.str("backdrop_path"),
        )
    }

    /** [keepRegions]: countries to keep where-to-watch for (null keeps all). */
    fun details(json: String, kind: Kind, keepRegions: Set<String>? = null): TitleDetails = runCatching {
        val o = JSONObject(json)
        val runtime = if (kind == Kind.Movie) {
            o.optInt("runtime", 0).takeIf { it > 0 }?.let { m -> if (m >= 60) "${m / 60}h ${m % 60}m" else "${m}m" }
        } else {
            o.optInt("number_of_seasons", 0).takeIf { it > 0 }?.let { n -> if (n == 1) "1 season" else "$n seasons" }
        }
        val imdb = o.str("imdb_id") ?: o.optJSONObject("external_ids")?.str("imdb_id")
        val regions = o.optJSONObject("watch/providers")?.optJSONObject("results")
        val offers = buildMap {
            regions?.keys()?.forEach { code ->
                if (keepRegions != null && code !in keepRegions) return@forEach
                val r = regions.optJSONObject(code) ?: return@forEach
                val seen = HashSet<Int>()
                val list = buildList {
                    for ((field, offer) in listOf("flatrate" to Offer.Included, "free" to Offer.Free, "ads" to Offer.Free, "rent" to Offer.Rent, "buy" to Offer.Buy)) {
                        val arr = r.optJSONArray(field) ?: continue
                        for (i in 0 until arr.length()) {
                            val p = arr.optJSONObject(i) ?: continue
                            val pid = p.optInt("provider_id", -1)
                            val pname = p.str("provider_name") ?: continue
                            if (pid >= 0 && seen.add(pid)) add(WatchOffer(pid, pname, offer, p.str("logo_path")))
                        }
                    }
                }
                put(code, list)
            }
        }
        val spoken = o.optJSONArray("spoken_languages")?.let { arr ->
            (0 until arr.length()).mapNotNull { i ->
                val l = arr.optJSONObject(i) ?: return@mapNotNull null
                l.str("english_name") ?: Languages.name(l.optString("iso_639_1"))
            }
        }.orEmpty().distinct()
        TitleDetails(runtime, imdb?.takeIf { CatalogUrls.isImdbId(it) }, offers, spoken)
    }.getOrDefault(TitleDetails(null, null, emptyMap()))

    private fun JSONObject.str(name: String): String? =
        if (isNull(name)) null else optString(name, "").trim().takeIf { it.isNotEmpty() && it != "null" }

    private fun JSONArray?.ints(): List<Int> = if (this == null) emptyList() else (0 until length()).map { optInt(it) }
}

data class OmdbResult(val scores: Scores, val imdbVotes: Int)

object OmdbJson {
    fun parse(json: String): OmdbResult? = runCatching {
        val o = JSONObject(json)
        if (!o.optString("Response").equals("True", ignoreCase = true)) return null
        val imdb = o.optString("imdbRating").toDoubleOrNull()
        val votes = o.optString("imdbVotes").replace(",", "").toIntOrNull() ?: 0
        val meta = o.optString("Metascore").toIntOrNull()
        var rt: Int? = null
        val ratings = o.optJSONArray("Ratings")
        if (ratings != null) for (i in 0 until ratings.length()) {
            val r = ratings.optJSONObject(i) ?: continue
            if (r.optString("Source") == "Rotten Tomatoes") rt = r.optString("Value").removeSuffix("%").toIntOrNull()
        }
        OmdbResult(Scores(imdb, rt, meta), votes)
    }.getOrNull()
}

object Languages {
    /** English name for an ISO 639-1 code, or null when unknown. */
    fun name(code: String?): String? {
        val c = code?.trim()?.lowercase().orEmpty()
        if (c.length !in 2..3) return null
        val n = java.util.Locale.forLanguageTag(c).getDisplayLanguage(java.util.Locale.ENGLISH)
        return n.takeIf { it.isNotBlank() && !it.equals(c, ignoreCase = true) }
    }

    fun originalLine(t: Title): String? = name(t.language)?.let { "Original language: $it" }

    /**
     * TMDB lists the languages spoken in a title, not which dubs or subtitles a
     * service offers, so the line says exactly that.
     */
    fun spokenLine(t: Title): String? = t.spokenLanguages.takeIf { it.isNotEmpty() }?.let { "Spoken in it: " + it.take(5).joinToString(", ") }
}

data class RegionRow(val code: String, val name: String, val offers: List<WatchOffer>)

/** Where to watch is shown for India, the US and the UK. A country with no data is left out. */
object Regions {
    val shown = listOf("IN", "US", "GB")
    private val names = mapOf("IN" to "India", "US" to "United States", "GB" to "United Kingdom")

    fun rows(offers: Map<String, List<WatchOffer>>): List<RegionRow> =
        shown.mapNotNull { code -> offers[code]?.takeIf { it.isNotEmpty() }?.let { RegionRow(code, names.getValue(code), it) } }
}
