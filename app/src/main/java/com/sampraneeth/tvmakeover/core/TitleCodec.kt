package com.sampraneeth.tvmakeover.core

import org.json.JSONArray
import org.json.JSONObject

/** Saves titles to the TV's own cache, so picks and scores aren't fetched again every start. */
object TitleCodec {
    fun encode(titles: List<Title>): String = JSONArray().apply { titles.forEach { put(toJson(it)) } }.toString()

    fun decode(json: String): List<Title> = runCatching {
        val arr = JSONArray(json)
        (0 until arr.length()).mapNotNull { fromJson(arr.optJSONObject(it)) }
    }.getOrDefault(emptyList())

    private fun toJson(t: Title) = JSONObject().apply {
        put("id", t.id); put("kind", t.kind.name); put("name", t.name); put("year", t.year ?: JSONObject.NULL)
        put("genres", JSONArray(t.genres)); put("overview", t.overview); put("language", t.language)
        put("poster", t.posterPath ?: JSONObject.NULL); put("backdrop", t.backdropPath ?: JSONObject.NULL)
        put("imdbId", t.imdbId ?: JSONObject.NULL); put("votes", t.imdbVotes); put("runtime", t.runtime ?: JSONObject.NULL)
        t.scores?.let { s ->
            put("imdb", s.imdb ?: JSONObject.NULL); put("rt", s.rottenTomatoes ?: JSONObject.NULL); put("meta", s.metacritic ?: JSONObject.NULL)
        }
        put("offers", JSONObject().apply {
            t.offers.forEach { (code, list) ->
                put(code, JSONArray().apply { list.forEach { o -> put(JSONObject().put("id", o.providerId).put("name", o.providerName).put("offer", o.offer.name).put("logo", o.logoPath ?: JSONObject.NULL)) } })
            }
        })
        put("spoken", JSONArray(t.spokenLanguages))
        if (t.imdbGenres.isNotEmpty()) put("imdbGenres", JSONArray(t.imdbGenres))
    }

    private fun fromJson(o: JSONObject?): Title? = runCatching {
        o ?: return null
        fun s(k: String): String? = if (o.isNull(k)) null else o.optString(k).takeIf { it.isNotEmpty() }
        val hasScores = o.has("imdb") || o.has("rt") || o.has("meta")
        val offersJson = o.optJSONObject("offers")
        val offers = buildMap {
            offersJson?.keys()?.forEach { code ->
                val arr = offersJson.optJSONArray(code) ?: return@forEach
                put(code, (0 until arr.length()).mapNotNull { i ->
                    val x = arr.optJSONObject(i) ?: return@mapNotNull null
                    val offer = runCatching { Offer.valueOf(x.optString("offer")) }.getOrNull() ?: return@mapNotNull null
                    WatchOffer(x.optInt("id"), x.optString("name"), offer, if (x.isNull("logo")) null else x.optString("logo").takeIf { it.isNotEmpty() })
                })
            }
        }
        Title(
            id = o.getLong("id"),
            kind = Kind.valueOf(o.getString("kind")),
            name = o.getString("name"),
            year = if (o.isNull("year")) null else o.optInt("year"),
            genres = o.optJSONArray("genres")?.let { a -> (0 until a.length()).map { a.optString(it) } }.orEmpty(),
            overview = o.optString("overview"),
            language = o.optString("language"),
            posterPath = s("poster"),
            backdropPath = s("backdrop"),
            imdbId = s("imdbId"),
            scores = if (hasScores) Scores(
                if (o.isNull("imdb")) null else o.optDouble("imdb"),
                if (o.isNull("rt")) null else o.optInt("rt"),
                if (o.isNull("meta")) null else o.optInt("meta"),
            ) else null,
            imdbVotes = o.optInt("votes"),
            runtime = s("runtime"),
            offers = offers,
            spokenLanguages = o.optJSONArray("spoken")?.let { a -> (0 until a.length()).map { a.optString(it) } }.orEmpty(),
            imdbGenres = o.optJSONArray("imdbGenres")?.let { a -> (0 until a.length()).map { a.optString(it) } }.orEmpty(),
        )
    }.getOrNull()
}
