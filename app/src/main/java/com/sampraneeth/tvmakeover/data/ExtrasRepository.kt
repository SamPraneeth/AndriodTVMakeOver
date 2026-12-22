package com.sampraneeth.tvmakeover.data

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import com.sampraneeth.tvmakeover.core.Extra
import com.sampraneeth.tvmakeover.core.ExtraStatus
import com.sampraneeth.tvmakeover.core.Extras

data class ExtraRow(val extra: Extra, val status: ExtraStatus)

/**
 * Reads whether each known extra is on. It never changes anything on the TV.
 * "Your yes" is only a note kept on the TV; turning an extra off is run from the Mac.
 */
class ExtrasRepository(context: Context) {
    private val pm = context.packageManager
    private val prefs = context.getSharedPreferences("extras_yes", Context.MODE_PRIVATE)

    fun load(): List<ExtraRow> = Extras.known.mapNotNull { extra ->
        val info = runCatching {
            pm.getApplicationInfo(extra.packageName, PackageManager.MATCH_DISABLED_COMPONENTS or PackageManager.MATCH_UNINSTALLED_PACKAGES)
        }.getOrNull()
        val installed = info != null
        val enabled = info != null && info.enabled && (info.flags and ApplicationInfo.FLAG_INSTALLED) != 0
        val status = Extras.status(installed, enabled, prefs.getBoolean(extra.packageName, false))
        if (status == ExtraStatus.NotOnThisTv) null else ExtraRow(extra, status)
    }

    fun setYes(packageName: String, yes: Boolean) {
        prefs.edit().putBoolean(packageName, yes).apply()
    }
}
