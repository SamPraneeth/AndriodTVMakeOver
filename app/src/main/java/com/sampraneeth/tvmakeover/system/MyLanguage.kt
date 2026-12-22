package com.sampraneeth.tvmakeover.system

import android.content.Context

/**
 * The owner's language for audio: listed first on Details, with the services
 * that have it. Telugu to start, changeable in Settings. Saved on the TV.
 */
object MyLanguage {
    private const val PREFS = "launcher"
    private const val KEY = "my_language"
    val choices = listOf("Telugu", "English", "Hindi", "Malayalam", "Tamil", "Kannada", "Spanish")

    fun get(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)?.takeIf { it in choices } ?: choices.first()

    fun next(context: Context): String {
        val n = choices[(choices.indexOf(get(context)) + 1) % choices.size]
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, n).apply()
        return n
    }
}
