package com.example.data.local

import kotlinx.coroutines.flow.Flow

class LibraryRepository(
    private val wifiProfileDao: WifiProfileDao,
    private val adbCommandDao: AdbCommandDao
) {
    val wifiProfiles: Flow<List<WifiProfileEntity>> = wifiProfileDao.observeAll()
    val adbCommands: Flow<List<AdbCommandEntity>> = adbCommandDao.observeAll()

    suspend fun saveProfile(profile: WifiProfileEntity) {
        if (profile.id == 0) {
            wifiProfileDao.insert(profile)
        } else {
            wifiProfileDao.update(profile.copy(updatedAt = System.currentTimeMillis()))
        }
    }

    suspend fun deleteProfile(profile: WifiProfileEntity) {
        wifiProfileDao.delete(profile)
    }

    suspend fun saveCommand(command: AdbCommandEntity) {
        if (command.id == 0) {
            adbCommandDao.insert(command)
        } else {
            adbCommandDao.update(command)
        }
    }

    suspend fun togglePinCommand(command: AdbCommandEntity) {
        adbCommandDao.update(command.copy(isPinned = !command.isPinned))
    }

    suspend fun deleteCommand(command: AdbCommandEntity) {
        adbCommandDao.delete(command)
    }
}
