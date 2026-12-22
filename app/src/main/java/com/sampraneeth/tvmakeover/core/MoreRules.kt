package com.sampraneeth.tvmakeover.core

/** Text typed with the on-screen keyboard. */
object SearchText {
    const val MAX = 60
    const val empty = ""

    fun type(q: String, s: String): String = (q + s).take(MAX)
    fun space(q: String): String = if (q.isEmpty() || q.endsWith(" ")) q else type(q, " ")
    fun backspace(q: String): String = q.dropLast(1)
    fun clear(@Suppress("UNUSED_PARAMETER") q: String): String = ""
    fun normalized(q: String): String = q.trim().replace(Regex("\\s+"), " ")
    fun ready(q: String): Boolean = normalized(q).length >= 2

    /** Spoken words as typed text: lower case, one space between words, no ending full stop, at most [MAX] letters. */
    fun fromSpeech(words: String): String =
        normalized(words).lowercase(java.util.Locale.ROOT).trimEnd('.', '?', '!').take(MAX)
}

/**
 * The design is 960 x 540 dp. Scaling density to the TV's real width keeps every
 * screen inside the picture whatever display size the TV reports.
 */
object ScreenFit {
    const val DESIGN_WIDTH_DP = 960f
    const val MAX_FONT_SCALE = 1.1f

    fun density(widthPx: Int): Float = if (widthPx <= 0) 2f else widthPx / DESIGN_WIDTH_DP
    fun fontScale(system: Float): Float = system.coerceIn(0.85f, MAX_FONT_SCALE)
}

/** Focus lift as a few dp of growth, so wide tiles don't grow into their neighbours. */
object FocusLift {
    fun scale(widthPx: Float, growPx: Float, max: Float): Float =
        if (widthPx <= 0f) 1f else minOf(max, 1f + 2f * growPx / widthPx)
}

object CacheRule {
    const val PICKS_MS = 6L * 60 * 60 * 1000
    const val DETAILS_MS = 3L * 24 * 60 * 60 * 1000

    fun fresh(savedAt: Long, now: Long, ttl: Long): Boolean = now >= savedAt && now - savedAt < ttl
}
