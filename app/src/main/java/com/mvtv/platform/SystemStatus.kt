package com.mvtv.platform

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.text.format.Formatter
import android.view.WindowManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged

enum class NetworkState(val title: String) {
    WIFI("Wi-Fi connected"), ETHERNET("Ethernet connected"), OTHER("Connected"), OFFLINE("Not connected")
}

/** Network status from a system callback; registered only while someone is collecting. */
fun networkState(context: Context): Flow<NetworkState> = callbackFlow {
    val manager = context.getSystemService(ConnectivityManager::class.java)
    fun current(): NetworkState = state(manager.getNetworkCapabilities(manager.activeNetwork))
    val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) { trySend(current()) }
        override fun onLost(network: Network) { trySend(current()) }
        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            trySend(state(networkCapabilities))
        }
    }
    trySend(current())
    manager.registerDefaultNetworkCallback(callback)
    awaitClose { manager.unregisterNetworkCallback(callback) }
}.distinctUntilChanged().conflate()

private fun state(capabilities: NetworkCapabilities?): NetworkState = when {
    capabilities == null -> NetworkState.OFFLINE
    capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkState.WIFI
    capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkState.ETHERNET
    else -> NetworkState.OTHER
}

/** Emits once per minute from the system's time tick; no timers or polling. */
fun timeTicks(context: Context): Flow<Long> = callbackFlow {
    val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) { trySend(System.currentTimeMillis()) }
    }
    val filter = IntentFilter().apply {
        addAction(Intent.ACTION_TIME_TICK)
        addAction(Intent.ACTION_TIME_CHANGED)
        addAction(Intent.ACTION_TIMEZONE_CHANGED)
    }
    if (Build.VERSION.SDK_INT >= 33) {
        context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
    } else {
        context.registerReceiver(receiver, filter)
    }
    trySend(System.currentTimeMillis())
    awaitClose { context.unregisterReceiver(receiver) }
}.conflate()

/** Facts for the system dashboard, all from public permission-free APIs. */
fun deviceInfo(context: Context): List<Pair<String, String>> {
    val storage = StatFs(Environment.getDataDirectory().path)
    val resolution = if (Build.VERSION.SDK_INT >= 30) {
        val mode = context.display.mode
        "${mode.physicalWidth} × ${mode.physicalHeight}"
    } else {
        val point = android.graphics.Point()
        @Suppress("DEPRECATION")
        context.getSystemService(WindowManager::class.java).defaultDisplay.getRealSize(point)
        "${point.x} × ${point.y}"
    }
    return listOf(
        "Manufacturer" to Build.MANUFACTURER.replaceFirstChar { it.uppercase() },
        "Model" to Build.MODEL,
        "Android version" to "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
        "Display resolution" to resolution,
        "Free storage" to
            "${Formatter.formatFileSize(context, storage.availableBytes)} of " +
            Formatter.formatFileSize(context, storage.totalBytes),
    )
}
