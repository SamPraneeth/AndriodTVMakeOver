package com.sampraneeth.tvmakeover.system

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.media.tv.TvContract
import android.provider.Settings
import android.widget.Toast

/** Opening other apps, TV inputs and Android settings. Nothing here changes a setting. */
object SystemActions {
    /** App-launch helper kept from the first build: TV entry first, then the phone entry. */
    fun launchApp(context: Context, packageName: String, quiet: Boolean = false): Boolean {
        val pm = context.packageManager
        val intent = runCatching {
            pm.getLeanbackLaunchIntentForPackage(packageName) ?: pm.getLaunchIntentForPackage(packageName)
        }.getOrNull()
        return start(context, intent, quiet)
    }

    fun switchInput(context: Context, inputId: String): Boolean =
        start(context, Intent(Intent.ACTION_VIEW, TvContract.buildChannelUriForPassthroughInput(inputId)))

    // Picture and Sound open Android's own pages. Whether TCL's own Picture menu
    // opens instead gets checked on the TV (see docs/launcher-mvp.md).
    fun openPicture(context: Context) = openFirst(context, Settings.ACTION_DISPLAY_SETTINGS, Settings.ACTION_SETTINGS)
    fun openSound(context: Context) = openFirst(context, Settings.ACTION_SOUND_SETTINGS, Settings.ACTION_SETTINGS)
    fun openWifi(context: Context) = openFirst(context, Settings.ACTION_WIFI_SETTINGS, Settings.ACTION_SETTINGS)

    private fun openFirst(context: Context, vararg actions: String): Boolean {
        for (action in actions) if (start(context, Intent(action), quiet = true)) return true
        sorry(context)
        return false
    }

    private fun start(context: Context, intent: Intent?, quiet: Boolean = false): Boolean {
        if (intent == null) {
            if (!quiet) sorry(context)
            return false
        }
        return try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (e: ActivityNotFoundException) {
            if (!quiet) sorry(context)
            false
        } catch (e: SecurityException) {
            if (!quiet) sorry(context)
            false
        }
    }

    private fun sorry(context: Context) {
        Toast.makeText(context, "That isn't available on this TV", Toast.LENGTH_SHORT).show()
    }
}
