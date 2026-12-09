package com.sonora.music.data.local

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Tracks real-time unmetered Wi-Fi vs metered cellular status via ConnectivityManager
 * so instant pre-buffering runs automatically on Wi-Fi and switches to Data Saver on cellular.
 */
@Singleton
class NetworkMonitor @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val _isUnmeteredWifi = MutableStateFlow(checkIsUnmeteredWifi())
    val isUnmeteredWifi: StateFlow<Boolean> = _isUnmeteredWifi.asStateFlow()

    init {
        registerCallback()
    }

    private fun checkIsUnmeteredWifi(): Boolean {
        val cm = connectivityManager ?: return false
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }

    private fun registerCallback() {
        val cm = connectivityManager ?: return
        runCatching {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.registerNetworkCallback(
                request,
                object : ConnectivityManager.NetworkCallback() {
                    override fun onAvailable(network: Network) {
                        _isUnmeteredWifi.value = checkIsUnmeteredWifi()
                    }

                    override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                        _isUnmeteredWifi.value =
                            networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                                networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
                    }

                    override fun onLost(network: Network) {
                        _isUnmeteredWifi.value = checkIsUnmeteredWifi()
                    }
                },
            )
        }
    }

    fun shouldPrebufferChunks(mode: PlaybackNetworkMode): Boolean = when (mode) {
        PlaybackNetworkMode.AUTO_WIFI -> isUnmeteredWifi.value
        PlaybackNetworkMode.ALWAYS_INSTANT -> true
        PlaybackNetworkMode.DATA_SAVER -> false
    }

    fun shouldUseDataSaverBitrate(mode: PlaybackNetworkMode): Boolean = when (mode) {
        PlaybackNetworkMode.AUTO_WIFI -> !isUnmeteredWifi.value
        PlaybackNetworkMode.ALWAYS_INSTANT -> false
        PlaybackNetworkMode.DATA_SAVER -> true
    }
}
