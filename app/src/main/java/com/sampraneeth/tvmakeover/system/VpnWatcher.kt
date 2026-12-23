package com.sampraneeth.tvmakeover.system

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.util.Log
import com.sampraneeth.tvmakeover.core.VpnCountry
import com.sampraneeth.tvmakeover.core.VpnRetry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Whether a VPN is on, and its country when the owner allowed the lookup.
 * [finding]: the lookup is trying now; [unknown]: it tried and gave up for now.
 */
data class VpnState(val on: Boolean, val country: String?, val finding: Boolean = false, val unknown: Boolean = false)

/**
 * Watches the TV's network for a VPN (any VPN app, Surfshark included; Android
 * doesn't say which app). If TV Makeover is left out of the VPN (Surfshark's
 * Bypasser), Android shows no VPN for it, so the line says "VPN off".
 *
 * The country is looked up only when the owner turns it on in Settings: requests
 * to country.is over the VPN network itself, timed as [VpnRetry] says.
 */
object VpnWatcher {
    private const val PREFS = "launcher"
    private const val KEY_LOOKUP = "vpn_country_lookup"
    private const val KEY_LAST_TRY = "vpn_last_try"
    private const val KEY_LAST_RESULT = "vpn_last_result"

    private val _state = MutableStateFlow(VpnState(on = false, country = null))
    val state: StateFlow<VpnState> = _state
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var started = false
    private var lastVpn: Network? = null
    private var lookup: Job? = null
    private var appContext: Context? = null

    fun lookupOn(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_LOOKUP, false)

    fun setLookupOn(context: Context, on: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_LOOKUP, on).apply()
        if (on) {
            lastVpn = null // treat as new, so it asks now
            recheck(context.applicationContext)
        } else {
            synchronized(this) { lookup?.cancel() }
            _state.value = _state.value.copy(country = null, finding = false, unknown = false)
        }
    }

    /** "Last try: 15:20, HTTP 429" for Settings (never the internet address). */
    fun lastTry(context: Context): String? {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val at = p.getLong(KEY_LAST_TRY, 0L).takeIf { it > 0 } ?: return null
        return "Last try: ${SimpleDateFormat("MMM d, HH:mm:ss", Locale.US).format(Date(at))}, ${p.getString(KEY_LAST_RESULT, "")}"
    }

    /** Starts watching once; later calls (Home coming back to the front) look again, and try once more if the country is still unknown. */
    fun start(context: Context) {
        val app = context.applicationContext
        appContext = app
        if (!started) {
            started = true
            runCatching {
                val cm = app.getSystemService(ConnectivityManager::class.java)
                cm.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                    override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) = recheck(app)
                    override fun onLost(network: Network) = recheck(app)
                })
            }
        }
        recheck(app)
        synchronized(this) {
            val s = _state.value
            val lastAt = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(KEY_LAST_TRY, 0L)
            val net = lastVpn
            if (net != null && VpnRetry.tryOnResume(s.on, lookupOn(app), s.country != null, lookup?.isActive == true, lastAt, System.currentTimeMillis())) {
                startLookup(app, net, listOf(0L))
            }
        }
    }

    @Synchronized
    private fun recheck(context: Context) {
        val cm = runCatching { context.getSystemService(ConnectivityManager::class.java) }.getOrNull() ?: return
        val active = runCatching { cm.activeNetwork }.getOrNull()
        val on = active != null && runCatching { cm.getNetworkCapabilities(active)?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true }.getOrDefault(false)
        val changed = on && active != lastVpn
        val action = VpnRetry.onCheck(on, lookupOn(context), changed, lookup?.isActive == true, _state.value.country != null)
        if (!on) {
            lastVpn = null
            lookup?.cancel()
            _state.value = VpnState(on = false, country = null)
            return
        }
        lastVpn = active
        when (action) {
            VpnRetry.Action.Cancel -> {
                lookup?.cancel()
                _state.value = VpnState(on = true, country = null)
            }
            VpnRetry.Action.Start -> {
                _state.value = VpnState(on = true, country = null, finding = true)
                startLookup(context, active!!, VpnRetry.GAPS_MS)
            }
            VpnRetry.Action.Keep, VpnRetry.Action.Nothing -> if (!_state.value.on) _state.value = _state.value.copy(on = true)
        }
    }

    /** Call holding the lock. Waits for Android to check the VPN network (or a few seconds), then asks over that network. */
    private fun startLookup(context: Context, network: Network, gaps: List<Long>) {
        lookup?.cancel()
        _state.value = _state.value.copy(on = true, finding = true, unknown = false)
        lookup = scope.launch {
            val cm = context.getSystemService(ConnectivityManager::class.java)
            val waitUntil = System.currentTimeMillis() + VpnRetry.VALIDATE_WAIT_MS
            while (isActive && System.currentTimeMillis() < waitUntil &&
                runCatching { cm.getNetworkCapabilities(network)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true }.getOrDefault(false).not()
            ) delay(500)
            val job = this
            val country = VpnRetry.run(
                gaps,
                fetch = { fetch(network) },
                wanted = { job.isActive && lastVpn == network && lookupOn(context) },
                sleep = { ms -> runBlocking { delay(ms) } },
                onTry = { result ->
                    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                        .putLong(KEY_LAST_TRY, System.currentTimeMillis()).putString(KEY_LAST_RESULT, result).apply()
                    runCatching { Log.i("TVMakeover", "vpn country: $result") }
                },
            )
            if (!isActive || lastVpn != network) return@launch
            _state.value = if (country != null) VpnState(on = true, country = country) else VpnState(on = true, country = null, unknown = true)
        }
    }

    /** One request to country.is over the VPN network itself. */
    private fun fetch(network: Network): Pair<Int, String?> = runCatching {
        val c = network.openConnection(URL(VpnCountry.URL)) as HttpURLConnection
        c.connectTimeout = 6_000
        c.readTimeout = 6_000
        try {
            val code = c.responseCode
            code to if (code in 200..299) c.inputStream.use { it.readBytes().take(4_096).toByteArray().toString(Charsets.UTF_8) } else null
        } finally {
            c.disconnect()
        }
    }.getOrDefault(0 to null)
}
