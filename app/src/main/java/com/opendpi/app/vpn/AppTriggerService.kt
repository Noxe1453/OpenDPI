package com.opendpi.app.vpn

import android.app.AppOpsManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.VpnService
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.Process
import androidx.core.app.NotificationCompat
import com.opendpi.app.MainActivity
import com.opendpi.app.R
import com.opendpi.app.data.PreferencesRepository
import com.opendpi.app.model.ConnectionStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Lightweight, battery-friendly foreground watcher using UsageStatsManager.
 * Automatically starts OpenDPI when a chosen app (e.g. Roblox or Discord) enters foreground,
 * and optionally stops OpenDPI when leaving chosen apps.
 */
class AppTriggerService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var monitorJob: Job? = null
    private lateinit var repo: PreferencesRepository

    private var lastForegroundPkg: String? = null
    private var startedByTrigger = false
    private var leftTriggerSinceMs = 0L

    override fun onCreate() {
        super.onCreate()
        repo = PreferencesRepository(applicationContext)
        createChannel()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        startForegroundSafe(buildNotification())
        startMonitorLoop()
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        monitorJob?.cancel()
        scope.cancel()
    }

    private fun startMonitorLoop() {
        monitorJob?.cancel()
        monitorJob = scope.launch {
            while (isActive) {
                val settings = repo.getCurrentSettings()
                if (!settings.appTriggerEnabled || settings.appTriggerPackages.isEmpty()) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    break
                }

                if (!hasUsageStatsPermission(applicationContext)) {
                    delay(5000L)
                    continue
                }

                val pm = getSystemService(PowerManager::class.java)
                val interactive = pm?.isInteractive ?: true
                if (!interactive) {
                    delay(15_000L)
                    continue
                }

                val fg = queryForegroundPackage()
                if (fg != null) {
                    lastForegroundPkg = fg
                }
                val currentPkg = lastForegroundPkg
                if (currentPkg != null) {
                    val isTriggerApp = settings.appTriggerPackages.contains(currentPkg)
                    val isIgnoredUi = currentPkg == packageName || currentPkg == "com.android.systemui"
                    val vpnStatus = VpnStateManager.state.value.status

                    if (isTriggerApp) {
                        leftTriggerSinceMs = 0L
                        if (vpnStatus == ConnectionStatus.DISCONNECTED &&
                            VpnService.prepare(applicationContext) == null
                        ) {
                            startedByTrigger = true
                            VpnStateManager.log("Akıllı Tetikleyici: $currentPkg algılandı → OpenDPI başlatılıyor.")
                            OpenDpiVpnService.start(applicationContext)
                        }
                    } else if (!isIgnoredUi && settings.appTriggerAutoStop && startedByTrigger &&
                        vpnStatus == ConnectionStatus.CONNECTED
                    ) {
                        val now = System.currentTimeMillis()
                        if (leftTriggerSinceMs == 0L) {
                            leftTriggerSinceMs = now
                        } else if (now - leftTriggerSinceMs >= AUTO_STOP_GRACE_MS) {
                            startedByTrigger = false
                            leftTriggerSinceMs = 0L
                            VpnStateManager.log("Akıllı Tetikleyici: Seçili uygulamadan çıkıldı → OpenDPI kapatılıyor.")
                            OpenDpiVpnService.stop(applicationContext)
                        }
                    }
                }

                delay(POLL_INTERVAL_MS)
            }
        }
    }

    private fun queryForegroundPackage(): String? {
        val usm = getSystemService(UsageStatsManager::class.java) ?: return null
        val now = System.currentTimeMillis()
        val events = runCatching { usm.queryEvents(now - 6000L, now) }.getOrNull() ?: return null
        val ev = UsageEvents.Event()
        var latestPkg: String? = null
        while (events.hasNextEvent()) {
            events.getNextEvent(ev)
            @Suppress("DEPRECATION")
            val isResumed = ev.eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
                ev.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
            if (isResumed && !ev.packageName.isNullOrBlank()) {
                latestPkg = ev.packageName
            }
        }
        return latestPkg
    }

    private fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "OpenDPI Uygulama Tetikleyici",
            NotificationManager.IMPORTANCE_MIN
        ).apply {
            description = "Seçili oyun/uygulama açılınca OpenDPI'ı otomatik başlatır"
            setShowBadge(false)
        }
        getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val openPi = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_SINGLE_TOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_shield_notification)
            .setContentTitle("OpenDPI Akıllı Tetikleyici")
            .setContentText("Seçili uygulamalar açılınca otomatik bağlanır")
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setContentIntent(openPi)
            .build()
    }

    private fun startForegroundSafe(notification: Notification) {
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

    companion object {
        private const val ACTION_START = "com.opendpi.app.TRIGGER_START"
        private const val ACTION_STOP = "com.opendpi.app.TRIGGER_STOP"
        private const val CHANNEL_ID = "opendpi_trigger_channel"
        private const val NOTIFICATION_ID = 1002
        private const val POLL_INTERVAL_MS = 2500L
        private const val AUTO_STOP_GRACE_MS = 8000L

        fun hasUsageStatsPermission(context: Context): Boolean {
            val appOps = context.getSystemService(AppOpsManager::class.java) ?: return false
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName
                )
            } else {
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName
                )
            }
            return mode == AppOpsManager.MODE_ALLOWED
        }

        fun sync(context: Context, enabled: Boolean, hasPackages: Boolean) {
            val appCtx = context.applicationContext
            if (enabled && hasPackages) {
                val intent = Intent(appCtx, AppTriggerService::class.java).apply { action = ACTION_START }
                runCatching { appCtx.startForegroundService(intent) }
            } else {
                val intent = Intent(appCtx, AppTriggerService::class.java).apply { action = ACTION_STOP }
                runCatching { appCtx.stopService(intent) }
            }
        }
    }
}
