package com.sampraneeth.tvmakeover.core

import kotlin.random.Random

/**
 * Home's picks on each start and each Refresh, from the saved pool: a full row
 * and a new Tonight's pick every time, with no title back until most of the pool
 * has been shown.
 *
 * Titles never shown come first, then the ones shown longest ago. Within that
 * order the row takes from every language in turn (a language that runs short
 * lets the others fill). Only IMDb 7.5+ with 200+ votes count; if fewer than a
 * row's worth pass, the row fills with the best-scored of the rest so it's never
 * short, and only then with titles that have no score yet.
 *
 * [shown]: title key to when it was last on screen (saved across restarts).
 */
object PickRotation {
    const val ROW = 13

    data class Result(val picks: List<Title>, val usable: Int, val filledBelowRule: Int)

    fun choose(pool: List<Title>, shown: Map<String, Long>, exclude: Set<String>, seed: Int, max: Int = ROW): Result {
        val all = pool.distinctBy { it.key }
        val good = all.filter { Ratings.qualifies(it.scores?.imdb, it.imdbVotes) }
        val chosen = ArrayList<Title>()
        fun fill(from: List<Title>) {
            if (chosen.size >= max) return
            val taken = chosen.map { it.key }.toSet()
            chosen += ordered(from.filter { it.key !in taken }, shown, exclude, seed).take(max - chosen.size)
        }
        fill(good)
        val usableCount = chosen.size
        // Too few pass the rule: the best-scored of the rest, then any title, so the row is full.
        if (chosen.size < max) fill(all.filter { it.scores?.imdb != null }.sortedByDescending { it.scores?.imdb })
        if (chosen.size < max) fill(all)
        // Tonight's pick is the top-rated of the new set; the row follows, top-rated first.
        val sorted = chosen.sortedByDescending { it.scores?.imdb ?: 0.0 }
        return Result(sorted, good.size, (chosen.size - usableCount).coerceAtLeast(0))
    }

    /**
     * Never shown first, then shown longest ago; what's on screen now only when
     * nothing else is left. Languages are taken in turn within each group.
     */
    private fun ordered(list: List<Title>, shown: Map<String, Long>, exclude: Set<String>, seed: Int): List<Title> {
        val rnd = Random(seed)
        val fresh = list.filter { it.key !in shown && it.key !in exclude }.shuffled(rnd)
        val old = list.filter { it.key in shown && it.key !in exclude }.sortedBy { shown[it.key] }
        val onScreen = list.filter { it.key in exclude }.shuffled(rnd)
        return mixLanguages(fresh, rnd) + mixLanguages(old, rnd) + onScreen
    }

    /** Keeps the list's order inside each language, and takes one from each language in turn. */
    private fun mixLanguages(list: List<Title>, rnd: Random): List<Title> {
        val buckets = list.groupBy { it.language }.values.map { ArrayDeque(it) }.shuffled(rnd)
        val out = ArrayList<Title>(list.size)
        while (buckets.any { it.isNotEmpty() }) for (b in buckets) b.removeFirstOrNull()?.let { out += it }
        return out
    }

    /** After a row is shown: when each title was on screen. Only titles still in the pool are kept. */
    fun record(shown: Map<String, Long>, picks: List<Title>, now: Long, poolKeys: Set<String>): Map<String, Long> =
        (shown + picks.associate { it.key to now }).filterKeys { it in poolKeys }

    fun encode(shown: Map<String, Long>): String = shown.entries.joinToString("\n") { "${it.key}|${it.value}" }
    fun decode(text: String?): Map<String, Long> = text.orEmpty().lines().mapNotNull { l ->
        val i = l.lastIndexOf('|')
        if (i <= 0) null else l.substring(i + 1).toLongOrNull()?.let { l.substring(0, i) to it }
    }.toMap()

    fun summaryUsable(pool: List<Title>): Int = pool.count { Ratings.qualifies(it.scores?.imdb, it.imdbVotes) }

    /** For the log: how many titles, how many pass the rule, per language (no titles). */
    fun summary(pool: List<Title>): String {
        val good = pool.filter { Ratings.qualifies(it.scores?.imdb, it.imdbVotes) }
        return "pool ${pool.size}, usable ${good.size} (" + good.groupingBy { it.language }.eachCount().entries.sortedBy { it.key }.joinToString(", ") { "${it.key} ${it.value}" } + ")"
    }
}
