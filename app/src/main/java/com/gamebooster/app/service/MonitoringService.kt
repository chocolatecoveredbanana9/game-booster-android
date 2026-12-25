package com.gamebooster.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.gamebooster.app.GameBoosterApp
import com.gamebooster.app.MainActivity
import com.gamebooster.app.R
import com.gamebooster.app.domain.model.MetricValue
import com.gamebooster.app.utils.Formatters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Optional foreground service that keeps live telemetry active during a user-initiated gaming session.
 */
class MonitoringService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private lateinit var app: GameBoosterApp
    private lateinit var nm: NotificationManager

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        app = application as GameBoosterApp
        nm = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.monitoring_notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.monitoring_notification_channel_desc)
            setShowBadge(false)
        }
        nm.createNotificationChannel(channel)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        val notification = buildNotification("Initializing live telemetry...", "BALANCED")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        _isRunning.value = true

        scope.launch {
            combine(
                app.container.settingsRepository.settings,
                app.container.monitoringRepository.latestMetrics
            ) { settings, metrics -> settings to metrics }.collect { (settings, metrics) ->
                app.container.monitoringRepository.startMonitoring(settings.effectiveMonitorIntervalMs)
                app.container.monitoringRepository.updateInterval(settings.effectiveMonitorIntervalMs)
                if (metrics != null) {
                    val ram = Formatters.formatPercent(metrics.memory.usedPercent)
                    val bat = (metrics.battery.percentage as? MetricValue.Available)?.let { "${it.value}%" } ?: "--"
                    val temp = (metrics.battery.temperatureCelsius as? MetricValue.Available)?.let {
                        Formatters.formatTemperature(it.value)
                    } ?: "N/A"
                    val ping = (metrics.latencyMs as? MetricValue.Available)?.let { "${it.value}ms" } ?: "N/A"
                    val text = "RAM $ram • BAT $bat • $temp • Ping $ping"
                    nm.notify(NOTIFICATION_ID, buildNotification(text, settings.activeMode.shortLabel))
                }
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        _isRunning.value = false
        scope.cancel()
        super.onDestroy()
    }

    private fun buildNotification(text: String, modeLabel: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this, 1,
            Intent(this, MonitoringService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_hud)
            .setContentTitle("GAME BOOSTER • $modeLabel")
            .setContentText(text)
            .setOngoing(true)
            .setSilent(true)
            .setColor(Color.parseColor("#39FF14"))
            .setContentIntent(openIntent)
            .addAction(0, "Stop", stopIntent)
            .build()
    }

    companion object {
        const val CHANNEL_ID = "monitoring_session_channel"
        const val NOTIFICATION_ID = 1002
        const val ACTION_START = "com.gamebooster.app.MON_START"
        const val ACTION_STOP = "com.gamebooster.app.MON_STOP"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun start(context: Context) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, MonitoringService::class.java).setAction(ACTION_START)
            )
        }

        fun stop(context: Context) {
            context.startService(
                Intent(context, MonitoringService::class.java).setAction(ACTION_STOP)
            )
        }
    }
}
