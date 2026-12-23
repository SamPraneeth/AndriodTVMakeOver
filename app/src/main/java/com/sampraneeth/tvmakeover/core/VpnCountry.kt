package com.sampraneeth.tvmakeover.core

import org.json.JSONObject
import java.util.Locale

/**
 * The VPN line on Home. Whether a VPN is on comes from Android itself. The
 * country is optional: when the owner turns it on in Settings, the launcher asks
 * country.is (free, no key or account, https) which country the TV's internet
 * address is in. The request carries nothing but the address it comes from.
 */
object VpnCountry {
    const val SERVICE = "country.is"
    const val URL = "https://api.country.is/"

    /** The two-letter country code from country.is's answer, or null. */
    fun parse(json: String?): String? = runCatching {
        val code = JSONObject(json ?: return null).optString("country").trim().uppercase(Locale.US)
        code.takeIf { it.length == 2 && it.all { c -> c in 'A'..'Z' } }
    }.getOrNull()

    /** Countries the launcher calls differently from the plain English name. */
    fun name(code: String): String = when (code) {
        "GB" -> "UK"
        "US" -> "US"
        else -> Locale("", code).getDisplayCountry(Locale.ENGLISH).ifBlank { code }
    }

    fun line(on: Boolean, country: String?, finding: Boolean = false, unknown: Boolean = false): String = when {
        !on -> "VPN off"
        country != null -> "VPN on, ${name(country)}"
        finding -> "VPN on, finding country"
        unknown -> "VPN on, country unknown"
        else -> "VPN on"
    }

    /** One try's result in words, for Settings and the log; never the internet address. */
    fun result(status: Int, body: String?): String = when {
        status == 0 -> "no answer"
        status !in 200..299 -> "HTTP $status"
        parse(body) == null -> "answer not understood"
        else -> "found ${parse(body)}"
    }
}

/**
 * When to ask country.is. After the VPN connects (and Android has checked it,
 * or a few seconds pass), one try, then again after 3, 10, 30 and 60 seconds if
 * it fails. After that, one more each time Home comes back to the front while
 * the country is unknown, at least a minute apart. A check of the same VPN
 * network never cancels a lookup that's running.
 */
object VpnRetry {
    val GAPS_MS = listOf(0L, 3_000L, 10_000L, 30_000L, 60_000L)
    const val RESUME_GAP_MS = 60_000L
    const val VALIDATE_WAIT_MS = 8_000L

    enum class Action { Start, Keep, Cancel, Nothing }

    /** What a check of the network does to the lookup. */
    fun onCheck(vpnOn: Boolean, lookupOn: Boolean, changedNetwork: Boolean, running: Boolean, known: Boolean): Action = when {
        !vpnOn || !lookupOn -> Action.Cancel
        changedNetwork -> Action.Start // a new server: ask again (any old lookup is for the old network)
        running -> Action.Keep
        else -> Action.Nothing
    }

    fun tryOnResume(vpnOn: Boolean, lookupOn: Boolean, known: Boolean, running: Boolean, lastTryAt: Long, now: Long): Boolean =
        vpnOn && lookupOn && !known && !running && now - lastTryAt >= RESUME_GAP_MS

    /**
     * Runs the tries in [gaps] order. [fetch] returns (HTTP status, body), status 0
     * for no answer; [wanted] says whether to go on (false once the VPN is off or
     * the switch is turned off); [sleep] waits. Returns the country, or null.
     */
    inline fun run(gaps: List<Long>, fetch: () -> Pair<Int, String?>, wanted: () -> Boolean, sleep: (Long) -> Unit, onTry: (String) -> Unit): String? {
        for (gap in gaps) {
            if (gap > 0) sleep(gap)
            if (!wanted()) return null
            val (status, body) = fetch()
            onTry(VpnCountry.result(status, body))
            if (status in 200..299) VpnCountry.parse(body)?.let { return it }
        }
        return null
    }
}
