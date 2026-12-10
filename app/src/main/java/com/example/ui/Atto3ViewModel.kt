package com.example.ui

import android.Manifest
import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.LibraryRepository
import com.example.data.local.WifiProfileEntity
import com.example.system.DiLinkSystemInspector
import com.example.system.DiLinkSystemSnapshot
import com.example.system.HotspotBand
import com.example.system.HotspotController
import com.example.system.HotspotForegroundService
import com.example.system.HotspotUiState
import com.example.system.QrCodeGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class QrPreviewModalState(
    val title: String,
    val subtitle: String,
    val payload: String,
    val ssid: String? = null,
    val password: String? = null,
    val bitmap: Bitmap? = null
)

class Atto3ViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val prefs by lazy {
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    private val database = AppDatabase.getInstance(appContext)
    private val repository = LibraryRepository(
        wifiProfileDao = database.wifiProfileDao(),
        adbCommandDao = database.adbCommandDao()
    )

    val hotspotController = HotspotController.getInstance(appContext)
    val hotspotManager = hotspotController.hotspotManager
    val systemInspector = DiLinkSystemInspector(appContext)

    val hotspotState: StateFlow<HotspotUiState> = hotspotManager.hotspotState
    val selectedBand: StateFlow<HotspotBand> = hotspotController.selectedBand
    val connectedClientCount: StateFlow<Int> = hotspotController.connectedClientCount
    val connectedClientIps: StateFlow<List<String>> = hotspotController.connectedClientIps
    val isClientQuotaReached: StateFlow<Boolean> = hotspotController.isClientQuotaReached
    val autoOffRemainingSeconds: StateFlow<Int> = hotspotController.autoOffRemainingSeconds
    val isServiceRunning: StateFlow<Boolean> = hotspotController.isServiceRunning

    private val _systemSnapshot = MutableStateFlow(DiLinkSystemSnapshot())
    val systemSnapshot: StateFlow<DiLinkSystemSnapshot> = _systemSnapshot.asStateFlow()

    private val _activeHotspotQrBitmap = MutableStateFlow<Bitmap?>(null)
    val activeHotspotQrBitmap: StateFlow<Bitmap?> = _activeHotspotQrBitmap.asStateFlow()

    private val _qrPreviewModal = MutableStateFlow<QrPreviewModalState?>(null)
    val qrPreviewModal: StateFlow<QrPreviewModalState?> = _qrPreviewModal.asStateFlow()

    private val _hasHotspotPermission = MutableStateFlow(hotspotManager.hasRequiredPermissions())
    val hasHotspotPermission: StateFlow<Boolean> = _hasHotspotPermission.asStateFlow()

    private val _showFirstLaunchAdbPopup = MutableStateFlow(false)
    val showFirstLaunchAdbPopup: StateFlow<Boolean> = _showFirstLaunchAdbPopup.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>()
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    val wifiProfiles: StateFlow<List<WifiProfileEntity>> = repository.wifiProfiles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var refreshJob: Job? = null
    private var lastRefreshElapsedMs: Long = 0L

    init {
        refreshSystemStatus(force = true)

        viewModelScope.launch {
            val alreadyShown = withContext(Dispatchers.IO) {
                prefs.getBoolean(KEY_FIRST_LAUNCH_ADB_SHOWN, false)
            }
            if (!alreadyShown) {
                delay(450L)
                _showFirstLaunchAdbPopup.value = true
            }
        }

        viewModelScope.launch {
            hotspotState.collect { state ->
                if (state is HotspotUiState.Active) {
                    val bmp = withContext(Dispatchers.Default) {
                        QrCodeGenerator.generateBitmap(state.qrPayload, 440)
                    }
                    _activeHotspotQrBitmap.value = bmp
                } else if (state is HotspotUiState.Idle) {
                    _activeHotspotQrBitmap.value = null
                }
            }
        }

        viewModelScope.launch {
            hotspotController.clientConnectedEvent.collect { newCount ->
                emitMessage("มีอุปกรณ์เชื่อมต่อ Hotspot แล้ว ($newCount / ${HotspotController.MAX_CONNECTED_CLIENTS} เครื่อง)")
            }
        }

        viewModelScope.launch {
            hotspotController.quotaReachedEvent.collect {
                emitMessage("เชื่อมต่อครบสูงสุด ${HotspotController.MAX_CONNECTED_CLIENTS} เครื่องแล้ว (3/3 เต็มโควตา)")
            }
        }

        viewModelScope.launch {
            hotspotController.autoOffTriggeredEvent.collect {
                emitMessage("ไม่มีอุปกรณ์เชื่อมต่อครบ 20 นาที — ปิด Hotspot อัตโนมัติแล้ว")
            }
        }
    }

    fun requiredRuntimePermissions(): Array<String> {
        val base = hotspotManager.requiredPermissions().toMutableList()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            base += Manifest.permission.POST_NOTIFICATIONS
        }
        return base.distinct().toTypedArray()
    }

    fun refreshSystemStatus(force: Boolean = false) {
        val now = SystemClock.elapsedRealtime()
        if (!force && refreshJob?.isActive == true) return
        if (!force && (now - lastRefreshElapsedMs) < 600L) return

        lastRefreshElapsedMs = now
        _hasHotspotPermission.value = hotspotManager.hasRequiredPermissions()
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            _systemSnapshot.value = systemInspector.inspect()
        }
    }

    fun onPermissionsResult() {
        _hasHotspotPermission.value = hotspotManager.hasRequiredPermissions()
        refreshSystemStatus(force = true)
        if (_hasHotspotPermission.value) {
            startBackgroundHotspotService()
        } else {
            emitMessage("จำเป็นต้องอนุญาตสิทธิ์ Wi-Fi / ตำแหน่ง เพื่อเปิด Hotspot ในตัว")
        }
    }

    fun toggleLocalHotspot() {
        when (hotspotState.value) {
            is HotspotUiState.Active -> {
                stopBackgroundHotspotService()
            }
            is HotspotUiState.Starting -> Unit
            else -> {
                startBackgroundHotspotService()
            }
        }
    }

    private fun startBackgroundHotspotService() {
        runCatching {
            ContextCompat.startForegroundService(
                appContext,
                HotspotForegroundService.startIntent(appContext)
            )
        }.onFailure {
            hotspotManager.startLocalHotspot {
                refreshSystemStatus(force = true)
            }
        }
    }

    private fun stopBackgroundHotspotService() {
        runCatching {
            appContext.startService(HotspotForegroundService.stopIntent(appContext))
        }.onFailure {
            hotspotManager.stopLocalHotspot()
        }
        refreshSystemStatus(force = true)
    }

    fun selectBand(band: HotspotBand) {
        hotspotController.setSelectedBand(band)
        emitMessage("เลือกย่านความถี่ ${band.title} แล้ว")
    }

    fun onAllowAdbFromFirstLaunchPopup() {
        markFirstLaunchAdbHandled()
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                systemInspector.toggleAdbDirect(true)
            }
            result.onSuccess {
                emitMessage("อนุญาตและเปิด ADB Debugging แล้ว")
                refreshSystemStatus(force = true)
            }.onFailure {
                val opened = systemInspector.openDeveloperOptions()
                if (opened) {
                    emitMessage("กรุณากดเปิด USB / ADB Debugging ในหน้าตั้งค่าที่เปิดขึ้น")
                } else {
                    emitMessage("ไม่สามารถเปิดหน้าตั้งค่า ADB อัตโนมัติได้")
                }
            }
        }
    }

    fun onDismissFirstLaunchAdbPopup() {
        markFirstLaunchAdbHandled()
    }

    private fun markFirstLaunchAdbHandled() {
        _showFirstLaunchAdbPopup.value = false
        viewModelScope.launch(Dispatchers.IO) {
            prefs.edit().putBoolean(KEY_FIRST_LAUNCH_ADB_SHOWN, true).apply()
        }
    }

    fun openSystemHotspotSettings() {
        if (!systemInspector.openSystemHotspotSettings()) {
            emitMessage("ไม่สามารถเปิดหน้าตั้งค่า Hotspot ระบบได้")
        }
    }

    fun showWifiProfileQr(profile: WifiProfileEntity) {
        val payload = QrCodeGenerator.buildWifiQrPayload(
            ssid = profile.ssid,
            password = profile.password,
            securityType = profile.securityType
        )
        viewModelScope.launch {
            val bitmap = withContext(Dispatchers.Default) {
                QrCodeGenerator.generateBitmap(payload, 440)
            }
            _qrPreviewModal.value = QrPreviewModalState(
                title = profile.label,
                subtitle = "สแกนเพื่อเชื่อมต่อ Wi-Fi ของ BYD ATTO 3",
                payload = payload,
                ssid = profile.ssid,
                password = profile.password,
                bitmap = bitmap
            )
        }
    }

    fun dismissQrModal() {
        _qrPreviewModal.value = null
    }

    fun saveWifiProfile(
        existing: WifiProfileEntity?,
        label: String,
        ssid: String,
        password: String,
        securityType: String,
        isDefault: Boolean
    ) {
        viewModelScope.launch {
            val entity = WifiProfileEntity(
                id = existing?.id ?: 0,
                label = label.trim(),
                ssid = ssid.trim(),
                password = password,
                securityType = securityType,
                isDefault = isDefault,
                updatedAt = System.currentTimeMillis()
            )
            repository.saveProfile(entity)
            emitMessage("บันทึกโปรไฟล์ Wi-Fi แล้ว")
        }
    }

    fun deleteWifiProfile(profile: WifiProfileEntity) {
        viewModelScope.launch {
            repository.deleteProfile(profile)
            emitMessage("ลบโปรไฟล์ ${profile.label} แล้ว")
        }
    }

    fun notifyCopied(label: String) {
        emitMessage("คัดลอก $label แล้ว")
    }

    private fun emitMessage(message: String) {
        viewModelScope.launch {
            _snackbarEvents.emit(message)
        }
    }

    companion object {
        private const val PREFS_NAME = "atto3_prefs"
        private const val KEY_FIRST_LAUNCH_ADB_SHOWN = "first_launch_adb_shown"
    }
}
