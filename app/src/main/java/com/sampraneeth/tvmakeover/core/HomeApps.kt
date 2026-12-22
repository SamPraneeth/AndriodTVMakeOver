package com.sampraneeth.tvmakeover.core

/**
 * Which apps show in Home's "Your apps" row, and in what order. Until the owner
 * edits the row, it shows the first apps of the full list, as before. After an
 * edit, the saved order is kept; uninstalled apps drop out quietly, and newly
 * installed ones stay in All apps until added.
 */
object HomeApps {
    const val DEFAULT_COUNT = 12
    const val PLAY_STORE = "com.android.vending"

    fun shown(installed: List<String>, saved: List<String>?): List<String> =
        saved?.filter { it in installed }?.distinct() ?: installed.take(DEFAULT_COUNT)

    /** For the edit row: the shown apps in order (true), then the rest (false). */
    fun editList(installed: List<String>, saved: List<String>?): List<Pair<String, Boolean>> {
        val on = shown(installed, saved)
        return on.map { it to true } + installed.filter { it !in on }.map { it to false }
    }

    /** Show or hide one app. A newly shown app goes to the end of the row. */
    fun toggle(installed: List<String>, saved: List<String>?, pkg: String): List<String> {
        val on = shown(installed, saved)
        return if (pkg in on) on - pkg else on + pkg
    }

    /** Move a shown app one place left (-1) or right (+1). Hidden apps don't move. */
    fun move(installed: List<String>, saved: List<String>?, pkg: String, delta: Int): List<String> {
        val on = shown(installed, saved).toMutableList()
        val i = on.indexOf(pkg)
        if (i < 0) return on
        val j = (i + delta).coerceIn(0, on.lastIndex)
        if (i == j) return on
        on.removeAt(i)
        on.add(j, pkg)
        return on
    }

    fun encode(list: List<String>): String = list.joinToString(",")

    fun decode(text: String?): List<String>? = text?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }
}
