package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WifiProfileDao {
    @Query("SELECT * FROM wifi_profiles ORDER BY isDefault DESC, updatedAt DESC")
    fun observeAll(): Flow<List<WifiProfileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(profile: WifiProfileEntity)

    @Update
    suspend fun update(profile: WifiProfileEntity)

    @Delete
    suspend fun delete(profile: WifiProfileEntity)
}

@Dao
interface AdbCommandDao {
    @Query("SELECT * FROM adb_commands ORDER BY isPinned DESC, createdAt DESC")
    fun observeAll(): Flow<List<AdbCommandEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(command: AdbCommandEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(commands: List<AdbCommandEntity>)

    @Update
    suspend fun update(command: AdbCommandEntity)

    @Delete
    suspend fun delete(command: AdbCommandEntity)
}
