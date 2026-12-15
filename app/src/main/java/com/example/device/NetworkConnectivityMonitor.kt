package com.example.device

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.net.URI

/**
 * Monitors real-time internet availability across Android 7.0–12+ (API 24+) so A.S.U
 * automatically routes between Gemini Cloud, Local LAN/Hotspot LLM, and OfflineCommandEngine.
 */
class NetworkConnectivityMonitor(context: Context) {

    private val appContext = context.applicationContext
    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val _isOnline = MutableStateFlow(readCurrentOnlineState())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            refresh()
        }

        override fun onLost(network: Network) {
            refresh()
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            refresh()
        }

        override fun onUnavailable() {
            refresh()
        }
    }

    @Volatile
    private var registered = false

    init {
        registerCallback()
    }

    fun refresh(): Boolean {
        val current = readCurrentOnlineState()
        if (_isOnline.value != current) {
            _isOnline.value = current
        }
        return current
    }

    fun isOnlineNow(): Boolean = refresh()

    private fun registerCallback() {
        val cm = connectivityManager ?: return
        if (registered) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                cm.registerDefaultNetworkCallback(networkCallback)
            } else {
                val request = NetworkRequest.Builder()
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    .build()
                cm.registerNetworkCallback(request, networkCallback)
            }
            registered = true
        }
    }

    @Suppress("DEPRECATION")
    private fun readCurrentOnlineState(): Boolean {
        val cm = connectivityManager ?: return false
        return runCatching {
            val activeNetwork = cm.activeNetwork
            if (activeNetwork != null) {
                val caps = cm.getNetworkCapabilities(activeNetwork)
                if (caps != null) {
                    val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    val isValidated = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) ||
                            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
                    } else {
                        true
                    }
                    if (hasInternet && isValidated) return@runCatching true
                }
            }
            val legacyInfo = cm.activeNetworkInfo
            legacyInfo != null && legacyInfo.isConnected
        }.getOrDefault(false)
    }

    fun release() {
        if (!registered) return
        runCatching { connectivityManager?.unregisterNetworkCallback(networkCallback) }
        registered = false
    }

    companion object {
        private val ipv4PrivateRegex = Regex(
            "^(" +
                "127\\.(?:25[0-5]|2[0-4]\\d|[01]?\\d\\d?)\\.(?:25[0-5]|2[0-4]\\d|[01]?\\d\\d?)\\.(?:25[0-5]|2[0-4]\\d|[01]?\\d\\d?)" +
                "|10\\.(?:25[0-5]|2[0-4]\\d|[01]?\\d\\d?)\\.(?:25[0-5]|2[0-4]\\d|[01]?\\d\\d?)\\.(?:25[0-5]|2[0-4]\\d|[01]?\\d\\d?)" +
                "|192\\.168\\.(?:25[0-5]|2[0-4]\\d|[01]?\\d\\d?)\\.(?:25[0-5]|2[0-4]\\d|[01]?\\d\\d?)" +
                "|172\\.(?:1[6-9]|2\\d|3[0-1])\\.(?:25[0-5]|2[0-4]\\d|[01]?\\d\\d?)\\.(?:25[0-5]|2[0-4]\\d|[01]?\\d\\d?)" +
                ")$"
        )

        /**
         * Returns true when [rawUrl] points to a loopback/LAN/hotspot endpoint (Ollama, LM Studio, local PC),
         * allowing Custom LLM usage even when Android reports no public internet access.
         */
        fun isLocalNetworkEndpointUrl(rawUrl: String): Boolean {
            val trimmed = rawUrl.trim()
            if (trimmed.isEmpty()) return false
            val withScheme = if (trimmed.contains("://")) trimmed else "http://$trimmed"
            val host = runCatching { URI(withScheme).host?.lowercase().orEmpty() }.getOrDefault("")
            if (host.isBlank()) return false
            if (host == "localhost" || host == "::1" || host == "[::1]") return true
            if (host.endsWith(".local") || host.endsWith(".lan") || host.endsWith(".home")) return true
            return ipv4PrivateRegex.matches(host)
        }
    }
}
