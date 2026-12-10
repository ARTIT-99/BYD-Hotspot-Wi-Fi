package com.example.system

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.net.wifi.ScanResult
import android.net.wifi.WifiManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class HotspotBand(
    val title: String,
    val shortBadge: String,
    val descriptionTh: String
) {
    BAND_2_4_GHZ(
        title = "Wi-Fi 2.4 GHz",
        shortBadge = "2.4G",
        descriptionTh = "ส่งสัญญาณได้ไกล ทะลุทะลวงดี รองรับอุปกรณ์ทุกรุ่น"
    ),
    BAND_5_GHZ(
        title = "Wi-Fi 5 GHz",
        shortBadge = "5G",
        descriptionTh = "ความเร็วสูง สัญญาณรบกวนต่ำ เหมาะกับมือถือรุ่นใหม่"
    )
}

data class BandSignalMetrics(
    val band: HotspotBand,
    val rssiDbm: Int? = null,
    val signalPercent: Int = 0,
    val frequencyMhz: Int? = null,
    val strongestSsid: String? = null,
    val nearbyCount: Int = 0,
    val isConnectedOnThisBand: Boolean = false
)

data class DualBandSignalSnapshot(
    val band24: BandSignalMetrics = BandSignalMetrics(band = HotspotBand.BAND_2_4_GHZ),
    val band5: BandSignalMetrics = BandSignalMetrics(band = HotspotBand.BAND_5_GHZ),
    val isWifiEnabled: Boolean = false,
    val hasScanPermission: Boolean = false
)

class WifiBandAnalyzer(context: Context) {
    private val appContext = context.applicationContext
    private val wifiManager = appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager

    @Suppress("DEPRECATION")
    @SuppressLint("MissingPermission")
    suspend fun analyze(triggerActiveScan: Boolean = false): DualBandSignalSnapshot =
        withContext(Dispatchers.IO) {
            val manager = wifiManager ?: return@withContext DualBandSignalSnapshot()
            val wifiEnabled = runCatching { manager.isWifiEnabled }.getOrDefault(false)
            val hasPermission = hasScanPermission()

            var connectedFreq: Int? = null
            var connectedRssi: Int? = null
            var connectedSsid: String? = null

            if (hasPermission && wifiEnabled) {
                runCatching {
                    val info = manager.connectionInfo
                    if (info != null && info.networkId != -1 && info.frequency > 0) {
                        connectedFreq = info.frequency
                        connectedRssi = info.rssi
                        connectedSsid = info.ssid?.removeSurrounding("\"")?.takeIf {
                            it != "<unknown ssid>" && it.isNotBlank()
                        }
                    }
                }
            }

            if (triggerActiveScan && hasPermission && wifiEnabled) {
                runCatching { manager.startScan() }
            }

            val results: List<ScanResult> = if (hasPermission) {
                runCatching { manager.scanResults ?: emptyList() }.getOrDefault(emptyList())
            } else {
                emptyList()
            }

            val band24 = buildMetricsForBand(
                targetBand = HotspotBand.BAND_2_4_GHZ,
                scanResults = results,
                connectedFreq = connectedFreq,
                connectedRssi = connectedRssi,
                connectedSsid = connectedSsid
            )

            val band5 = buildMetricsForBand(
                targetBand = HotspotBand.BAND_5_GHZ,
                scanResults = results,
                connectedFreq = connectedFreq,
                connectedRssi = connectedRssi,
                connectedSsid = connectedSsid
            )

            DualBandSignalSnapshot(
                band24 = band24,
                band5 = band5,
                isWifiEnabled = wifiEnabled,
                hasScanPermission = hasPermission
            )
        }

    private fun hasScanPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.NEARBY_WIFI_DEVICES
            ) == PackageManager.PERMISSION_GRANTED || ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    @Suppress("DEPRECATION")
    private fun buildMetricsForBand(
        targetBand: HotspotBand,
        scanResults: List<ScanResult>,
        connectedFreq: Int?,
        connectedRssi: Int?,
        connectedSsid: String?
    ): BandSignalMetrics {
        val matching = scanResults.filter { classifyBand(it.frequency) == targetBand }
        val connectedOnBand = connectedFreq != null && classifyBand(connectedFreq) == targetBand

        val bestScan = matching.maxByOrNull { it.level }
        val effectiveRssi = when {
            connectedOnBand && connectedRssi != null && connectedRssi in -120..-1 -> connectedRssi
            bestScan != null -> bestScan.level
            else -> null
        }
        val effectiveFreq = when {
            connectedOnBand && connectedFreq != null -> connectedFreq
            bestScan != null -> bestScan.frequency
            else -> null
        }
        val effectiveSsid = when {
            connectedOnBand && !connectedSsid.isNullOrBlank() -> connectedSsid
            bestScan != null -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    bestScan.wifiSsid?.bytes?.let { String(it, Charsets.UTF_8) }
                        ?.removeSurrounding("\"")
                        ?.takeIf { it.isNotBlank() }
                        ?: bestScan.SSID?.takeIf { it.isNotBlank() }
                } else {
                    bestScan.SSID?.takeIf { it.isNotBlank() }
                }
            }
            else -> null
        }

        return BandSignalMetrics(
            band = targetBand,
            rssiDbm = effectiveRssi,
            signalPercent = effectiveRssi?.let { rssiToPercent(it) } ?: 0,
            frequencyMhz = effectiveFreq,
            strongestSsid = effectiveSsid,
            nearbyCount = matching.size,
            isConnectedOnThisBand = connectedOnBand
        )
    }

    companion object {
        fun classifyBand(frequencyMhz: Int): HotspotBand? {
            return when (frequencyMhz) {
                in 2400..2500 -> HotspotBand.BAND_2_4_GHZ
                in 4900..5900 -> HotspotBand.BAND_5_GHZ
                else -> null
            }
        }

        fun rssiToPercent(rssiDbm: Int): Int {
            if (rssiDbm <= -100) return 0
            if (rssiDbm >= -50) return 100
            return ((rssiDbm + 100) * 2).coerceIn(0, 100)
        }
    }
}
