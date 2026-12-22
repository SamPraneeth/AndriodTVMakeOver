package com.sampraneeth.tvmakeover.system

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Keeps the last crash on the TV, so Settings can show it without a Mac.
 * Only the error and where it happened in our code are saved.
 */
object CrashLog {
    @Volatile private var installed = false

    fun install(context: Context) {
        if (installed) return
        installed = true
        val app = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            // Written at once (commit), so the Home button helper sees it after the restart.
            runCatching {
                app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putLong(KEY_AT, System.currentTimeMillis()).commit()
            }
            runCatching {
                val when_ = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
                val ours = error.stackTrace.filter { it.className.startsWith("com.sampraneeth") }.take(6)
                File(app.filesDir, FILE).writeText("$when_\n${error.javaClass.name}: ${error.message.orEmpty().take(200)}\n" + ours.joinToString("\n") { "  at $it" })
            }
            previous?.uncaughtException(thread, error)
        }
    }

    fun last(context: Context): String? = runCatching { File(context.filesDir, FILE).takeIf { it.exists() }?.readText() }.getOrNull()

    fun clear(context: Context) {
        runCatching { File(context.filesDir, FILE).delete() }
    }

    /** When TV Makeover last crashed (wall clock), or 0. */
    fun lastCrashAt(context: Context): Long =
        runCatching { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(KEY_AT, 0L) }.getOrDefault(0L)

    private const val FILE = "last-crash.txt"
    private const val PREFS = "crash"
    private const val KEY_AT = "last_crash_at"
}
