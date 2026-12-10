package com.example.system

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.net.NetworkInterface

class HotspotController private constructor(context: Context) {
    private val appContext = context.applicationContext
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val prefs by lazy {
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    val hotspotManager = HotspotManager(appContext)

    private val _selectedBand = MutableStateFlow(HotspotBand.BAND_5_GHZ)
    val selectedBand: StateFlow<HotspotBand> = _selectedBand.asStateFlow()

    private val _connectedClientIps = MutableStateFlow<List<String>>(emptyList())
    val connectedClientIps: StateFlow<List<String>> = _connectedClientIps.asStateFlow()

    private val _connectedClientCount = MutableStateFlow(0)
    val connectedClientCount: StateFlow<Int> = _connectedClientCount.asStateFlow()

    private val _isClientQuotaReached = MutableStateFlow(false)
    val isClientQuotaReached: StateFlow<Boolean> = _isClientQuotaReached.asStateFlow()

    private val _autoOffRemainingSeconds = MutableStateFlow(AUTO_OFF_DURATION_SECONDS)
    val autoOffRemainingSeconds: StateFlow<Int> = _autoOffRemainingSeconds.asStateFlow()

    private val _isServiceRunning = MutableStateFlow(false)
    val isServiceRunning: StateFlow<Boolean> = _isServiceRunning.asStateFlow()

    private val _clientConnectedEvent = MutableSharedFlow<Int>(extraBufferCapacity = 4)
    val clientConnectedEvent: SharedFlow<Int> = _clientConnectedEvent.asSharedFlow()

    private val _quotaReachedEvent = MutableSharedFlow<Unit>(extraBufferCapacity = 2)
    val quotaReachedEvent: SharedFlow<Unit> = _quotaReachedEvent.asSharedFlow()

    private val _autoOffTriggeredEvent = MutableSharedFlow<Unit>(extraBufferCapacity = 2)
    val autoOffTriggeredEvent: SharedFlow<Unit> = _autoOffTriggeredEvent.asSharedFlow()

    init {
        ioScope.launch {
            _selectedBand.value = loadSavedBand()
        }
    }

    fun setSelectedBand(band: HotspotBand) {
        _selectedBand.value = band
        ioScope.launch {
            prefs.edit().putString(KEY_SELECTED_BAND, band.name).apply()
        }
    }

    internal fun setServiceRunning(running: Boolean) {
        _isServiceRunning.value = running
    }

    internal fun updateConnectedClients(detectedIps: List<String>) {
        val previousCount = _connectedClientCount.value
        val wasQuotaReached = _isClientQuotaReached.value

        val cappedIps = detectedIps.take(MAX_CONNECTED_CLIENTS)
        val newCount = cappedIps.size
        val nowQuotaReached = detectedIps.size >= MAX_CONNECTED_CLIENTS

        _connectedClientIps.value = cappedIps
        _connectedClientCount.value = newCount
        _isClientQuotaReached.value = nowQuotaReached

        if (newCount > previousCount) {
            _clientConnectedEvent.tryEmit(newCount)
        }
        if (nowQuotaReached && !wasQuotaReached) {
            _quotaReachedEvent.tryEmit(Unit)
        }
    }

    internal fun updateAutoOffRemaining(seconds: Int) {
        _autoOffRemainingSeconds.value = seconds.coerceIn(0, AUTO_OFF_DURATION_SECONDS)
    }

    internal fun resetAutoOffTimer() {
        _autoOffRemainingSeconds.value = AUTO_OFF_DURATION_SECONDS
    }

    internal fun notifyAutoOffTriggered() {
        _autoOffTriggeredEvent.tryEmit(Unit)
    }

    private fun loadSavedBand(): HotspotBand {
        val savedName = prefs.getString(KEY_SELECTED_BAND, HotspotBand.BAND_5_GHZ.name)
        return HotspotBand.entries.firstOrNull { it.name == savedName } ?: HotspotBand.BAND_5_GHZ
    }

    fun scanConnectedClientsFromArp(): List<String> {
        val hotspotIfaces = findHotspotInterfaceNames()
        return try {
            val arpFile = File("/proc/net/arp")
            if (!arpFile.exists() || !arpFile.canRead()) {
                emptyList()
            } else {
                parseConnectedArpClients(arpFile.readLines(), hotspotIfaces)
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun findHotspotInterfaceNames(): Set<String> {
        val names = mutableSetOf<String>()
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return emptySet()
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (!iface.isUp || iface.isLoopback) continue
                val name = iface.name?.lowercase() ?: continue
                if (name.startsWith("ap") || name.startsWith("swlan") || name.contains("softap") ||
                    name.startsWith("wlan")
                ) {
                    names.add(name)
                }
            }
        } catch (_: Exception) {
        }
        return names
    }

    companion object {
        const val MAX_CONNECTED_CLIENTS = 3
        const val AUTO_OFF_DURATION_SECONDS = 20 * 60 // 20 minutes
        private const val PREFS_NAME = "atto3_hotspot_prefs"
        private const val KEY_SELECTED_BAND = "selected_hotspot_band"

        @Volatile
        private var INSTANCE: HotspotController? = null

        fun getInstance(context: Context): HotspotController {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: HotspotController(context).also { INSTANCE = it }
            }
        }

        fun formatCountdown(seconds: Int): String {
            val clamped = seconds.coerceAtLeast(0)
            val mins = clamped / 60
            val secs = clamped % 60
            return "%02d:%02d".format(mins, secs)
        }

        fun parseConnectedArpClients(
            arpLines: List<String>,
            hotspotInterfaceNames: Set<String>
        ): List<String> {
            val clients = linkedSetOf<String>()
            for (line in arpLines.drop(1)) {
                val parts = line.trim().split(Regex("\\s+"))
                if (parts.size < 6) continue
                val ip = parts[0]
                val flags = parts[2]
                val mac = parts[3]
                val device = parts[5].lowercase()

                val isValidFlags = flags != "0x0"
                val isValidMac = mac != "00:00:00:00:00:00" && mac.contains(":")
                val isHotspotDevice = if (hotspotInterfaceNames.isEmpty()) {
                    device.startsWith("ap") || device.startsWith("swlan") || device.contains("softap")
                } else {
                    hotspotInterfaceNames.contains(device)
                }

                if (isValidFlags && isValidMac && isHotspotDevice) {
                    clients.add(ip)
                }
            }
            return clients.toList()
        }
    }
}
