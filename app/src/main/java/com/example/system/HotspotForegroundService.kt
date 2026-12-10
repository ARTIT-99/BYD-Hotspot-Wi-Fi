package com.example.system

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class HotspotForegroundService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var controller: HotspotController
    private lateinit var notificationManager: NotificationManager

    private var monitorJob: Job? = null
    private var stateObserverJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        controller = HotspotController.getInstance(applicationContext)
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        ensureNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_HOTSPOT -> {
                stopHotspotAndService()
                return START_NOT_STICKY
            }
            else -> {
                promoteToForeground()
                controller.setServiceRunning(true)
                controller.resetAutoOffTimer()
                controller.hotspotManager.clearError()
                controller.hotspotManager.startLocalHotspot {
                    updateSilentNotification()
                }
                startObservingHotspotState()
                startInactivityMonitorLoop()
                return START_STICKY
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        monitorJob?.cancel()
        stateObserverJob?.cancel()
        controller.setServiceRunning(false)
        controller.updateConnectedClients(emptyList())
        controller.resetAutoOffTimer()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startObservingHotspotState() {
        stateObserverJob?.cancel()
        stateObserverJob = serviceScope.launch {
            controller.hotspotManager.hotspotState.collect { state ->
                when (state) {
                    is HotspotUiState.Active -> updateSilentNotification()
                    is HotspotUiState.Error, is HotspotUiState.Idle -> {
                        if (state is HotspotUiState.Error) {
                            stopForegroundCleanly()
                        }
                    }
                    is HotspotUiState.Starting -> Unit
                }
            }
        }
    }

    private fun startInactivityMonitorLoop() {
        monitorJob?.cancel()
        monitorJob = serviceScope.launch(Dispatchers.IO) {
            var remainingSeconds = HotspotController.AUTO_OFF_DURATION_SECONDS
            var tickCounter = 0

            while (isActive) {
                delay(1000L)
                tickCounter++

                val currentState = controller.hotspotManager.hotspotState.value
                if (currentState !is HotspotUiState.Active && currentState !is HotspotUiState.Starting) {
                    continue
                }

                // Poll connected clients every 3 seconds
                if (tickCounter % 3 == 1) {
                    val previousCount = controller.connectedClientCount.value
                    val clients = controller.scanConnectedClientsFromArp()
                    controller.updateConnectedClients(clients)
                    if (clients.size != previousCount) {
                        updateSilentNotification()
                    }
                }

                val connectedCount = controller.connectedClientCount.value
                if (connectedCount > 0) {
                    if (remainingSeconds != HotspotController.AUTO_OFF_DURATION_SECONDS) {
                        remainingSeconds = HotspotController.AUTO_OFF_DURATION_SECONDS
                        controller.updateAutoOffRemaining(remainingSeconds)
                        updateSilentNotification()
                    }
                } else {
                    remainingSeconds = (remainingSeconds - 1).coerceAtLeast(0)
                    controller.updateAutoOffRemaining(remainingSeconds)

                    // Refresh silent notification every 15s or every second in the final minute
                    if (remainingSeconds <= 60 || remainingSeconds % 15 == 0) {
                        updateSilentNotification()
                    }

                    if (remainingSeconds <= 0) {
                        controller.notifyAutoOffTriggered()
                        serviceScope.launch(Dispatchers.Main.immediate) {
                            stopHotspotAndService()
                        }
                        break
                    }
                }
            }
        }
    }

    private fun stopHotspotAndService() {
        monitorJob?.cancel()
        stateObserverJob?.cancel()
        controller.hotspotManager.stopLocalHotspot()
        stopForegroundCleanly()
    }

    private fun stopForegroundCleanly() {
        controller.setServiceRunning(false)
        controller.updateConnectedClients(emptyList())
        controller.resetAutoOffTimer()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
    }

    private fun promoteToForeground() {
        val notification = buildSilentNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateSilentNotification() {
        notificationManager.notify(NOTIFICATION_ID, buildSilentNotification())
    }

    private fun buildSilentNotification(): Notification {
        val band = controller.selectedBand.value
        val count = controller.connectedClientCount.value
        val remaining = controller.autoOffRemainingSeconds.value
        val hotspotState = controller.hotspotManager.hotspotState.value

        val title = when (hotspotState) {
            is HotspotUiState.Active -> "ATTO3 Hotspot เปิดอยู่ (${band.shortBadge}) • ${hotspotState.ssid}"
            else -> "กำลังเริ่ม ATTO3 Hotspot (${band.shortBadge})"
        }

        val maxClients = HotspotController.MAX_CONNECTED_CLIENTS
        val contentText = when {
            count >= maxClients ->
                "เชื่อมต่อครบ $count / $maxClients เครื่อง (เต็มโควตาแล้ว)"
            count > 0 ->
                "เชื่อมต่ออยู่ $count / $maxClients เครื่อง • แชร์สัญญาณต่อเนื่อง"
            else ->
                "เชื่อมต่อ 0 / $maxClients เครื่อง • ปิดอัตโนมัติใน ${HotspotController.formatCountdown(remaining)}"
        }

        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, HotspotForegroundService::class.java).apply {
                action = ACTION_STOP_HOTSPOT
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_hotspot_notify)
            .setContentTitle(title)
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setNumber(count)
            .addAction(
                R.drawable.ic_hotspot_notify,
                getString(R.string.hotspot_action_stop),
                stopIntent
            )
            .build()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.hotspot_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.hotspot_channel_desc)
                setSound(null, null)
                enableVibration(false)
                setShowBadge(true)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    companion object {
        private const val CHANNEL_ID = "atto3_hotspot_silent_channel"
        private const val NOTIFICATION_ID = 3003
        const val ACTION_START_HOTSPOT = "com.example.action.START_HOTSPOT"
        const val ACTION_STOP_HOTSPOT = "com.example.action.STOP_HOTSPOT"

        fun startIntent(context: Context): Intent =
            Intent(context, HotspotForegroundService::class.java).apply {
                action = ACTION_START_HOTSPOT
            }

        fun stopIntent(context: Context): Intent =
            Intent(context, HotspotForegroundService::class.java).apply {
                action = ACTION_STOP_HOTSPOT
            }
    }
}
