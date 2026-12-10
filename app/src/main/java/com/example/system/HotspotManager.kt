package com.example.system

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface HotspotUiState {
    data object Idle : HotspotUiState
    data object Starting : HotspotUiState
    data class Active(
        val ssid: String,
        val passphrase: String,
        val qrPayload: String
    ) : HotspotUiState

    data class Error(val message: String) : HotspotUiState
}

class HotspotManager(context: Context) {
    private val appContext = context.applicationContext
    private val wifiManager = appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager

    private var activeReservation: WifiManager.LocalOnlyHotspotReservation? = null

    private val _hotspotState = MutableStateFlow<HotspotUiState>(HotspotUiState.Idle)
    val hotspotState: StateFlow<HotspotUiState> = _hotspotState.asStateFlow()

    fun requiredPermissions(): Array<String> {
        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                arrayOf(Manifest.permission.NEARBY_WIFI_DEVICES)
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O -> {
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
            }
            else -> emptyArray()
        }
    }

    fun hasRequiredPermissions(): Boolean {
        return requiredPermissions().all { permission ->
            ContextCompat.checkSelfPermission(appContext, permission) == PackageManager.PERMISSION_GRANTED
        }
    }

    @SuppressLint("MissingPermission")
    fun startLocalHotspot(onStartedCallback: (() -> Unit)? = null) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            _hotspotState.value = HotspotUiState.Error(
                "อุปกรณ์นี้ใช้ Android ต่ำกว่า 8.0 ไม่รองรับ Local Hotspot ในตัว"
            )
            return
        }

        val manager = wifiManager
        if (manager == null) {
            _hotspotState.value = HotspotUiState.Error("ไม่พบฮาร์ดแวร์ Wi-Fi บนอุปกรณ์นี้")
            return
        }

        if (!hasRequiredPermissions()) {
            _hotspotState.value = HotspotUiState.Error(
                "กรุณาอนุญาตสิทธิ์ Wi-Fi / ตำแหน่ง ก่อนเปิด Hotspot"
            )
            return
        }

        if (_hotspotState.value is HotspotUiState.Active || _hotspotState.value is HotspotUiState.Starting) {
            return
        }

        _hotspotState.value = HotspotUiState.Starting

        try {
            manager.startLocalOnlyHotspot(
                object : WifiManager.LocalOnlyHotspotCallback() {
                    override fun onStarted(reservation: WifiManager.LocalOnlyHotspotReservation) {
                        activeReservation = reservation
                        val (ssid, passphrase) = extractCredentials(reservation)
                        val qrPayload = QrCodeGenerator.buildWifiQrPayload(
                            ssid = ssid,
                            password = passphrase,
                            securityType = if (passphrase.isBlank()) "NOPASS" else "WPA"
                        )
                        _hotspotState.value = HotspotUiState.Active(
                            ssid = ssid,
                            passphrase = passphrase,
                            qrPayload = qrPayload
                        )
                        onStartedCallback?.invoke()
                    }

                    override fun onStopped() {
                        activeReservation = null
                        if (_hotspotState.value is HotspotUiState.Active ||
                            _hotspotState.value is HotspotUiState.Starting
                        ) {
                            _hotspotState.value = HotspotUiState.Idle
                        }
                    }

                    override fun onFailed(reason: Int) {
                        activeReservation = null
                        val reasonMsg = when (reason) {
                            ERROR_NO_CHANNEL -> "ไม่พบช่องสัญญาณ Wi-Fi ว่าง (กรุณาเปิด Wi-Fi บนรถหรือปิด Hotspot หลักก่อน)"
                            ERROR_TETHERING_DISALLOWED -> "ระบบ DiLink ไม่อนุญาตให้เปิด Hotspot ในโหมดนี้"
                            ERROR_INCOMPATIBLE_MODE -> "ฮาร์ดแวร์ Wi-Fi กำลังใช้งานในโหมดที่ไม่เข้ากัน ลองเปิดจากตั้งค่าระบบ"
                            else -> "ไม่สามารถเริ่ม Hotspot ในตัวได้ (รหัส $reason) กรุณาใช้ปุ่มตั้งค่า Hotspot ระบบหรือสร้าง QR จากโปรไฟล์"
                        }
                        _hotspotState.value = HotspotUiState.Error(reasonMsg)
                    }
                },
                Handler(Looper.getMainLooper())
            )
        } catch (se: SecurityException) {
            _hotspotState.value = HotspotUiState.Error(
                "ขาดสิทธิ์ระบบในการเริ่ม Hotspot: ${se.localizedMessage ?: "Permission denied"}"
            )
        } catch (e: Exception) {
            _hotspotState.value = HotspotUiState.Error(
                "เริ่ม Hotspot ไม่สำเร็จ: ${e.localizedMessage ?: "Unknown error"}"
            )
        }
    }

    fun stopLocalHotspot() {
        try {
            activeReservation?.close()
        } catch (_: Exception) {
        } finally {
            activeReservation = null
            _hotspotState.value = HotspotUiState.Idle
        }
    }

    fun clearError() {
        if (_hotspotState.value is HotspotUiState.Error) {
            _hotspotState.value = HotspotUiState.Idle
        }
    }

    @Suppress("DEPRECATION")
    private fun extractCredentials(
        reservation: WifiManager.LocalOnlyHotspotReservation
    ): Pair<String, String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val config = reservation.softApConfiguration
            val ssid = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                config.wifiSsid?.bytes?.let { String(it, Charsets.UTF_8) }
                    ?.removeSurrounding("\"")
                    ?.takeIf { it.isNotBlank() }
                    ?: config.ssid?.removeSurrounding("\"")
                    ?: "ATTO3_LocalAP"
            } else {
                config.ssid?.removeSurrounding("\"") ?: "ATTO3_LocalAP"
            }
            val pass = config.passphrase ?: ""
            ssid to pass
        } else {
            // Android 8-10 (including BYD DiLink 3.0)
            val wifiConfig = reservation.wifiConfiguration
            val ssid = wifiConfig?.SSID?.removeSurrounding("\"") ?: "ATTO3_LocalAP"
            val pass = wifiConfig?.preSharedKey?.removeSurrounding("\"") ?: ""
            ssid to pass
        }
    }
}
