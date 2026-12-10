package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "wifi_profiles")
data class WifiProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val label: String,
    val ssid: String,
    val password: String,
    val securityType: String = "WPA",
    val isDefault: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

enum class AdbCategory(val displayNameTh: String) {
    DILINK3_SETUP("ตั้งค่า DiLink 3.0"),
    HOTSPOT("เครือข่าย & Hotspot"),
    DEBUGGING("เชื่อมต่อ ADB"),
    SYSTEM("ระบบตัวรถ")
}

@Entity(tableName = "adb_commands")
data class AdbCommandEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val command: String,
    val category: String,
    val description: String,
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
