package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class NetworkMonitor(context: Context) {
  private val connectivityManager =
    context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

  private val _isOnline = MutableStateFlow(checkCurrentConnectivity())
  val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

  private val callback = object : ConnectivityManager.NetworkCallback() {
    override fun onAvailable(network: Network) {
      _isOnline.value = checkCurrentConnectivity()
    }

    override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
      _isOnline.value = hasUsableInternet(networkCapabilities)
    }

    override fun onLost(network: Network) {
      _isOnline.value = checkCurrentConnectivity()
    }

    override fun onUnavailable() {
      _isOnline.value = false
    }
  }

  init {
    val request = NetworkRequest.Builder()
      .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
      .build()
    try {
      connectivityManager.registerNetworkCallback(request, callback)
    } catch (_: Exception) {
      _isOnline.value = checkCurrentConnectivity()
    }
  }

  fun recheckNow(): Boolean {
    val connected = checkCurrentConnectivity()
    _isOnline.value = connected
    return connected
  }

  fun unregister() {
    try {
      connectivityManager.unregisterNetworkCallback(callback)
    } catch (_: Exception) {
      // Already unregistered
    }
  }

  private fun checkCurrentConnectivity(): Boolean {
    val activeNetwork = connectivityManager.activeNetwork ?: return false
    val capabilities = connectivityManager.getNetworkCapabilities(activeNetwork) ?: return false
    return hasUsableInternet(capabilities)
  }

  private fun hasUsableInternet(capabilities: NetworkCapabilities): Boolean {
    val hasInternet = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    val isValidated = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    val hasTransport = capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
      capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
      capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    return hasInternet && (isValidated || hasTransport)
  }
}
