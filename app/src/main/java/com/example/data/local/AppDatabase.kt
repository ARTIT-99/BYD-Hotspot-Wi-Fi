package com.example.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [WifiProfileEntity::class, AdbCommandEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun wifiProfileDao(): WifiProfileDao
    abstract fun adbCommandDao(): AdbCommandDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "atto3_link_db"
                )
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            seedInitialProfiles(db)
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private fun seedInitialProfiles(db: SupportSQLiteDatabase) {
            val now = System.currentTimeMillis()
            val primary = ContentValues().apply {
                put("label", "BYD ATTO 3 Hotspot หลัก")
                put("ssid", "BYD_ATTO3_WiFi")
                put("password", "byd888888")
                put("securityType", "WPA")
                put("isDefault", 1)
                put("updatedAt", now)
            }
            val guest = ContentValues().apply {
                put("label", "Hotspot สำหรับผู้โดยสาร")
                put("ssid", "ATTO3_Guest")
                put("password", "atto3guest")
                put("securityType", "WPA")
                put("isDefault", 0)
                put("updatedAt", now - 1000L)
            }
            db.insert("wifi_profiles", SQLiteDatabase.CONFLICT_REPLACE, primary)
            db.insert("wifi_profiles", SQLiteDatabase.CONFLICT_REPLACE, guest)
        }
    }
}
