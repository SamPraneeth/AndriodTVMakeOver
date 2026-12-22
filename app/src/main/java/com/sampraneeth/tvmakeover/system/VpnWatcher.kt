package com.sampraneeth.tvmakeover.system

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.sampraneeth.tvmakeover.core.VpnCountry
import com.sampraneeth.tvmakeover.data.Http
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** Whether a VPN is on, and its country when the owner allowed the lookup. */
data class VpnState(val on: Boolean, val country: String?)

/**
 * Watches the TV's network for a VPN (any VPN app, Surfshark included; Android
 * doesn't say which app). If TV Makeover is left out of the VPN (Surfshark's
 * Bypasser), Android shows no VPN for it, so the line says "VPN off".
 *
 * The country is looked up only when the owner turns it on in Settings, and
 * only when the VPN connects or changes server: one request to country.is.
 */
object VpnWatcher {
    private const val PREFS = "launcher"
    private const val KEY_LOOKUP = "vpn_country_lookup"

    private val _state = MutableStateFlow(VpnState(on = false, country = null))
    val state: StateFlow<VpnState> = _state
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var started = false
    private var lastVpn: Network? = null
    private var lookup: Job? = null

    fun lookupOn(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_LOOKUP, false)

    fun setLookupOn(context: Context, on: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_LOOKUP, on).apply()
        if (on) recheck(context, forceLookup = true) else _state.value = _state.value.copy(country = null)
    }

    /** Starts watching once; later calls (Home coming back to the front) just look again. */
    fun start(context: Context) {
        val app = context.applicationContext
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
    }

    @Synchronized
    private fun recheck(context: Context, forceLookup: Boolean = false) {
        val cm = runCatching { context.getSystemService(ConnectivityManager::class.java) }.getOrNull() ?: return
        val active = runCatching { cm.activeNetwork }.getOrNull()
        val on = active != null && runCatching { cm.getNetworkCapabilities(active)?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true }.getOrDefault(false)
        if (!on) {
            lastVpn = null
            lookup?.cancel()
            _state.value = VpnState(on = false, country = null)
            return
        }
        val changed = active != lastVpn
        lastVpn = active
        val keep = if (changed) null else _state.value.country
        _state.value = VpnState(on = true, country = keep)
        if ((changed || forceLookup) && lookupOn(context)) {
            lookup?.cancel()
            lookup = scope.launch {
                val country = VpnCountry.parse(Http.text(VpnCountry.URL))
                if (_state.value.on) _state.value = VpnState(on = true, country = country)
            }
        }
    }
}
