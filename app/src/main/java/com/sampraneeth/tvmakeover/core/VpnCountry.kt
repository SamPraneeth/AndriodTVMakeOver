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

    fun line(on: Boolean, country: String?): String = when {
        !on -> "VPN off"
        country == null -> "VPN on"
        else -> "VPN on, ${name(country)}"
    }
}
