package com.sampraneeth.tvmakeover.core

import kotlin.random.Random

/**
 * Chooses the picks from real titles: only IMDb 7.5 or higher with at least 200
 * votes, a random mix that takes from every language before taking more of one,
 * then sorted top-rated first. A new seed each start gives new picks.
 */
object Picks {
    fun choose(candidates: List<Title>, max: Int, seed: Int): List<Title> {
        val good = candidates
            .filter { Ratings.qualifies(it.scores?.imdb, it.imdbVotes) }
            .distinctBy { it.key }
        val rnd = Random(seed)
        val byLanguage = good.shuffled(rnd).groupBy { it.language }.values.map { it.toMutableList() }.shuffled(rnd)
        val chosen = ArrayList<Title>()
        while (chosen.size < max && byLanguage.any { it.isNotEmpty() }) {
            for (bucket in byLanguage) {
                if (chosen.size >= max) break
                if (bucket.isNotEmpty()) chosen += bucket.removeAt(0)
            }
        }
        return chosen.sortedByDescending { it.scores?.imdb ?: 0.0 }
    }
}
