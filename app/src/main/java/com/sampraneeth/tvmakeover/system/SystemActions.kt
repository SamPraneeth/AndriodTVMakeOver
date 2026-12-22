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

    /**
     * Opens a title's page inside its app: the service's own https link, handed
     * only to that app. Returns false if the app doesn't take links, so the
     * caller can open the app instead.
     */
    fun openDeepLink(context: Context, link: String, packageName: String): Boolean {
        if (!link.startsWith("https://")) return false
        val intent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(link)).setPackage(packageName)
        // Netflix's TV app takes its web links with this extra (untested on this TV).
        if (packageName == "com.netflix.ninja") intent.putExtra("source", "30")
        return start(context, intent, quiet = true)
    }

    /**
     * Asks the app to search for [query] (Android's standard search intent).
     * Whether Prime Video's TV app takes it is unconfirmed; when no activity
     * answers, the app just opens.
     */
    fun searchInApp(context: Context, packageName: String, query: String): Boolean {
        val intent = Intent(Intent.ACTION_SEARCH).setPackage(packageName).putExtra(android.app.SearchManager.QUERY, query)
        return start(context, intent, quiet = true) || launchApp(context, packageName)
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
