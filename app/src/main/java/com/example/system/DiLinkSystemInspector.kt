package com.example.system

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.provider.Settings
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.Inet4Address
import java.net.NetworkInterface

enum class InterfaceKind(val labelTh: String) {
    HOTSPOT_AP("Hotspot / SoftAP"),
    WIFI("Wi-Fi (WLAN)"),
    CELLULAR("4G / Cellular SIM"),
    OTHER("เครือข่ายไร้สาย")
}

data class NetworkInterfaceInfo(
    val name: String,
    val ipv4: String,
    val kind: InterfaceKind,
    val isUp: Boolean
)

data class DiLinkSystemSnapshot(
    val isAdbEnabled: Boolean = false,
    val isWirelessAdbFlagEnabled: Boolean = false,
    val isPort5555Listening: Boolean = false,
    val isDeveloperOptionsEnabled: Boolean = false,
    val hasWriteSecureSettings: Boolean = false,
    val activeTransportSummary: String = "พร้อมใช้งาน",
    val interfaces: List<NetworkInterfaceInfo> = emptyList(),
    val primaryAdbIp: String? = null
)

class DiLinkSystemInspector(context: Context) {
    private val appContext = context.applicationContext

    suspend fun inspect(): DiLinkSystemSnapshot = withContext(Dispatchers.IO) {
        val resolver = appContext.contentResolver
        val adbEnabled = readGlobalFlag(resolver, Settings.Global.ADB_ENABLED)
        val wirelessAdbFlag = readGlobalFlag(resolver, "adb_wifi_enabled")
        val devEnabled = readGlobalFlag(resolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED)
        val hasSecureWrite = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.WRITE_SECURE_SETTINGS
        ) == PackageManager.PERMISSION_GRANTED

        val interfaces = scanNetworkInterfaces()
        val transportSummary = readActiveTransportSummary()

        val preferredIp = interfaces.firstOrNull { it.kind == InterfaceKind.HOTSPOT_AP }?.ipv4
            ?: interfaces.firstOrNull { it.kind == InterfaceKind.WIFI }?.ipv4
            ?: interfaces.firstOrNull()?.ipv4

        DiLinkSystemSnapshot(
            isAdbEnabled = adbEnabled,
            isWirelessAdbFlagEnabled = wirelessAdbFlag,
            isPort5555Listening = false,
            isDeveloperOptionsEnabled = devEnabled,
            hasWriteSecureSettings = hasSecureWrite,
            activeTransportSummary = transportSummary,
            interfaces = interfaces,
            primaryAdbIp = preferredIp
        )
    }

    fun toggleAdbDirect(enable: Boolean): Result<Boolean> {
        val hasPerm = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.WRITE_SECURE_SETTINGS
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasPerm) {
            return Result.failure(
                SecurityException("ยังไม่ได้รับสิทธิ์ WRITE_SECURE_SETTINGS")
            )
        }

        return try {
            val value = if (enable) 1 else 0
            Settings.Global.putInt(appContext.contentResolver, Settings.Global.ADB_ENABLED, value)
            runCatching {
                Settings.Global.putInt(appContext.contentResolver, "adb_wifi_enabled", value)
            }
            Result.success(enable)
        } catch (e: SecurityException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun openDeveloperOptions(): Boolean {
        val devIntent = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return launchSafely(devIntent) || launchSafely(
            Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun openSystemHotspotSettings(): Boolean {
        val tetherComponentIntent = Intent().apply {
            component = ComponentName("com.android.settings", "com.android.settings.TetherSettings")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val wirelessSettingsIntent = Intent(Settings.ACTION_WIRELESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val generalSettingsIntent = Intent(Settings.ACTION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return launchSafely(tetherComponentIntent)
            || launchSafely(wirelessSettingsIntent)
            || launchSafely(generalSettingsIntent)
    }

    private fun launchSafely(intent: Intent): Boolean {
        return try {
            appContext.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun readGlobalFlag(resolver: android.content.ContentResolver, key: String): Boolean {
        return try {
            Settings.Global.getInt(resolver, key, 0) == 1
        } catch (_: Exception) {
            false
        }
    }

    private fun readActiveTransportSummary(): String {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return "พร้อมใช้งาน"
        val activeNetwork = cm.activeNetwork ?: return "โหมดออฟไลน์"
        val caps = cm.getNetworkCapabilities(activeNetwork) ?: return "พร้อมใช้งาน"

        val parts = buildList {
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) add("Wi-Fi")
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) add("ซิม 4G/LTE รถ")
        }
        return if (parts.isEmpty()) "เครือข่ายพร้อมใช้งาน" else parts.joinToString(" + ")
    }

    private fun scanNetworkInterfaces(): List<NetworkInterfaceInfo> {
        val result = mutableListOf<NetworkInterfaceInfo>()
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return emptyList()
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (!iface.isUp || iface.isLoopback) continue
                val name = iface.name ?: continue
                if (isEthernetOrUsbInterface(name)) continue

                val addresses = iface.inetAddresses
                while (addresses.hasMoreElements()) {
                    val addr = addresses.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val ip = addr.hostAddress ?: continue
                        val kind = classifyInterface(name)
                        result += NetworkInterfaceInfo(
                            name = name,
                            ipv4 = ip,
                            kind = kind,
                            isUp = iface.isUp
                        )
                    }
                }
            }
        } catch (_: Exception) {
        }
        return result.sortedBy { it.kind.ordinal }
    }

    private fun isEthernetOrUsbInterface(name: String): Boolean {
        val lower = name.lowercase()
        return lower.startsWith("eth") ||
            lower.startsWith("usb") ||
            lower.startsWith("rndis") ||
            lower.startsWith("ncm")
    }

    private fun classifyInterface(name: String): InterfaceKind {
        val lower = name.lowercase()
        return when {
            lower.startsWith("ap") || lower.startsWith("swlan") || lower.contains("softap") ->
                InterfaceKind.HOTSPOT_AP
            lower.startsWith("wlan") || lower.startsWith("wlp") ->
                InterfaceKind.WIFI
            lower.startsWith("rmnet") || lower.startsWith("ccmni") || lower.startsWith("pdp") ->
                InterfaceKind.CELLULAR
            else -> InterfaceKind.OTHER
        }
    }
}
