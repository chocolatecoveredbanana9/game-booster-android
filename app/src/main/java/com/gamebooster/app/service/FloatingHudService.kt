package com.gamebooster.app.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.gamebooster.app.GameBoosterApp
import com.gamebooster.app.MainActivity
import com.gamebooster.app.R
import com.gamebooster.app.domain.model.AppSettings
import com.gamebooster.app.domain.model.HudConfig
import com.gamebooster.app.domain.model.MetricValue
import com.gamebooster.app.domain.model.SystemMetrics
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
import kotlin.math.abs

/**
 * Genuine lightweight floating gaming HUD rendered via WindowManager SYSTEM_ALERT_WINDOW.
 * Supports drag repositioning, transparency, scale resizing, compact/expanded modes,
 * hide-to-pill toggle, and customizable metric rows persisted in DataStore.
 */
class FloatingHudService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var windowManager: WindowManager
    private lateinit var app: GameBoosterApp

    private var rootView: LinearLayout? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var currentHudConfig: HudConfig = HudConfig()

    private var headerTitle: TextView? = null
    private var btnToggleExpand: TextView? = null
    private var btnHide: TextView? = null
    private var btnClose: TextView? = null
    private var metricsContainer: LinearLayout? = null
    private var modeLabel: TextView? = null
    private var isDragging = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        app = application as GameBoosterApp
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                serviceScope.launch {
                    app.container.settingsRepository.updateHudConfig { it.copy(enabled = false) }
                }
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_TOGGLE_HIDE -> {
                serviceScope.launch {
                    app.container.settingsRepository.updateHudConfig { it.copy(hiddenToPill = !it.hiddenToPill) }
                }
                return START_STICKY
            }
            ACTION_TOGGLE_COMPACT -> {
                serviceScope.launch {
                    app.container.settingsRepository.updateHudConfig { it.copy(compactMode = !it.compactMode, hiddenToPill = false) }
                }
                return START_STICKY
            }
        }

        if (!Settings.canDrawOverlays(this)) {
            _isRunning.value = false
            serviceScope.launch {
                app.container.settingsRepository.updateHudConfig { it.copy(enabled = false) }
            }
            stopSelf()
            return START_NOT_STICKY
        }

        startForegroundSafely()
        _isRunning.value = true

        if (rootView == null) {
            createOverlayView()
            observeTelemetryAndConfig()
        }

        return START_STICKY
    }

    override fun onDestroy() {
        _isRunning.value = false
        removeOverlayView()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startForegroundSafely() {
        val notification = buildNotification()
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

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.hud_notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.hud_notification_channel_desc)
            setShowBadge(false)
        }
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this, 1,
            Intent(this, FloatingHudService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val hideIntent = PendingIntent.getService(
            this, 2,
            Intent(this, FloatingHudService::class.java).setAction(ACTION_TOGGLE_HIDE),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val expandIntent = PendingIntent.getService(
            this, 3,
            Intent(this, FloatingHudService::class.java).setAction(ACTION_TOGGLE_COMPACT),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_hud)
            .setContentTitle("GAME BOOSTER HUD Active")
            .setContentText("Live overlay running • Tap controls to hide, expand, or stop")
            .setOngoing(true)
            .setSilent(true)
            .setColor(Color.parseColor("#39FF14"))
            .setContentIntent(openIntent)
            .addAction(0, "Hide/Show", hideIntent)
            .addAction(0, "Size", expandIntent)
            .addAction(0, "Stop", stopIntent)
            .build()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun createOverlayView() {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createCardDrawable()
            setPadding(dp(10), dp(7), dp(10), dp(7))
            elevation = dp(8).toFloat()
        }

        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val title = TextView(this).apply {
            text = "⚡ GB"
            setTextColor(Color.parseColor("#39FF14"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.MONOSPACE
            setPadding(0, 0, dp(8), 0)
        }
        headerTitle = title

        val modeTxt = TextView(this).apply {
            text = "BAL"
            setTextColor(Color.parseColor("#A0A0A0"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 9f)
            typeface = Typeface.MONOSPACE
            setPadding(0, 0, dp(6), 0)
        }
        modeLabel = modeTxt

        val toggleExpand = makeActionChip("⤢") {
            serviceScope.launch {
                app.container.settingsRepository.updateHudConfig {
                    if (it.hiddenToPill) it.copy(hiddenToPill = false)
                    else it.copy(compactMode = !it.compactMode)
                }
            }
        }
        btnToggleExpand = toggleExpand

        val hideBtn = makeActionChip("—") {
            serviceScope.launch {
                app.container.settingsRepository.updateHudConfig { it.copy(hiddenToPill = !it.hiddenToPill) }
            }
        }
        btnHide = hideBtn

        val closeBtn = makeActionChip("✕", color = "#FF5252") {
            serviceScope.launch {
                app.container.settingsRepository.updateHudConfig { it.copy(enabled = false) }
            }
            stopSelf()
        }
        btnClose = closeBtn

        headerRow.addView(title)
        headerRow.addView(modeTxt)
        headerRow.addView(toggleExpand)
        headerRow.addView(hideBtn)
        headerRow.addView(closeBtn)

        val metricsBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(4), 0, 0)
        }
        metricsContainer = metricsBox

        container.addView(headerRow)
        container.addView(metricsBox)

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = currentHudConfig.positionX
            y = currentHudConfig.positionY
        }

        // Smooth drag handling to reposition overlay anywhere on screen
        var startX = 0
        var startY = 0
        var touchStartX = 0f
        var touchStartY = 0f

        container.setOnTouchListener { _, event ->
            val lp = layoutParams ?: return@setOnTouchListener false
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = lp.x
                    startY = lp.y
                    touchStartX = event.rawX
                    touchStartY = event.rawY
                    isDragging = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchStartX).toInt()
                    val dy = (event.rawY - touchStartY).toInt()
                    if (abs(dx) > 6 || abs(dy) > 6) {
                        isDragging = true
                        lp.x = (startX + dx).coerceAtLeast(0)
                        lp.y = (startY + dy).coerceAtLeast(0)
                        try {
                            windowManager.updateViewLayout(container, lp)
                        } catch (_: Exception) {
                        }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!isDragging && currentHudConfig.hiddenToPill) {
                        serviceScope.launch {
                            app.container.settingsRepository.updateHudConfig { it.copy(hiddenToPill = false) }
                        }
                    } else if (isDragging) {
                        val savedX = lp.x
                        val savedY = lp.y
                        serviceScope.launch {
                            app.container.settingsRepository.updateHudConfig {
                                it.copy(positionX = savedX, positionY = savedY)
                            }
                        }
                    }
                    true
                }
                else -> false
            }
        }

        try {
            windowManager.addView(container, params)
            rootView = container
            layoutParams = params
        } catch (_: Exception) {
            stopSelf()
        }
    }

    private fun observeTelemetryAndConfig() {
        app.container.monitoringRepository.startMonitoring(app.container.monitoringRepository.latestMetrics.value?.let { 2000L } ?: 2000L)

        serviceScope.launch {
            combine(
                app.container.settingsRepository.settings,
                app.container.monitoringRepository.latestMetrics
            ) { settings, metrics ->
                settings to metrics
            }.collect { (settings, metrics) ->
                if (!settings.hudConfig.enabled) {
                    stopSelf()
                    return@collect
                }
                applyHudUpdate(settings, metrics)
            }
        }
    }

    private fun applyHudUpdate(settings: AppSettings, metrics: SystemMetrics?) {
        val cfg = settings.hudConfig
        currentHudConfig = cfg
        val root = rootView ?: return
        val lp = layoutParams ?: return

        root.alpha = cfg.alpha.coerceIn(0.35f, 1.0f)
        root.scaleX = cfg.scale.coerceIn(0.75f, 1.5f)
        root.scaleY = cfg.scale.coerceIn(0.75f, 1.5f)
        root.pivotX = 0f
        root.pivotY = 0f

        if (!isDragging && (lp.x != cfg.positionX || lp.y != cfg.positionY)) {
            lp.x = cfg.positionX
            lp.y = cfg.positionY
            try {
                windowManager.updateViewLayout(root, lp)
            } catch (_: Exception) {
            }
        }

        modeLabel?.text = settings.activeMode.shortLabel.take(4)

        val metricsBox = metricsContainer ?: return
        metricsBox.removeAllViews()

        if (cfg.hiddenToPill) {
            headerTitle?.text = "⚡ HUD"
            modeLabel?.visibility = View.GONE
            btnToggleExpand?.visibility = View.GONE
            btnHide?.visibility = View.GONE
            btnClose?.visibility = View.GONE
            metricsBox.visibility = View.GONE
            return
        }

        headerTitle?.text = if (cfg.compactMode) "⚡" else "⚡ GAME BOOSTER"
        modeLabel?.visibility = View.VISIBLE
        btnToggleExpand?.visibility = View.VISIBLE
        btnHide?.visibility = View.VISIBLE
        btnClose?.visibility = View.VISIBLE
        btnToggleExpand?.text = if (cfg.compactMode) "⤢" else "⤡"
        metricsBox.visibility = View.VISIBLE

        val items = buildMetricPairs(cfg, metrics)
        if (items.isEmpty()) {
            metricsBox.addView(makeMetricLine("HUD", "No metrics enabled", "#A0A0A0"))
            return
        }

        if (cfg.compactMode) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            items.forEachIndexed { idx, pair ->
                val text = TextView(this).apply {
                    this.text = "${pair.first}:${pair.second}"
                    setTextColor(Color.parseColor(pair.third))
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
                    typeface = Typeface.MONOSPACE
                    if (idx < items.lastIndex) setPadding(0, 0, dp(8), 0)
                }
                row.addView(text)
            }
            metricsBox.addView(row)
        } else {
            items.forEach { (label, value, colorHex) ->
                metricsBox.addView(makeMetricLine(label, value, colorHex))
            }
            metrics?.let {
                val thermal = it.temperature.thermalState.label
                metricsBox.addView(
                    makeMetricLine(
                        "THERMAL",
                        thermal,
                        if (thermal == "NORMAL" || thermal == "LIGHT") "#00C853" else "#FF9800"
                    )
                )
            }
        }
    }

    private fun buildMetricPairs(cfg: HudConfig, m: SystemMetrics?): List<Triple<String, String, String>> {
        val list = mutableListOf<Triple<String, String, String>>()
        val compact = cfg.compactMode
        if (cfg.showCpu) {
            val v = when (val cpu = m?.cpu?.usagePercent) {
                is MetricValue.Available -> Formatters.formatPercent(cpu.value)
                else -> if (compact) "N/A" else "UNAVAILABLE"
            }
            list += Triple("CPU", v, if (v == "N/A" || v == "UNAVAILABLE") "#A0A0A0" else "#39FF14")
        }
        if (cfg.showGpu) {
            val v = when (val gpu = m?.gpu?.usagePercent) {
                is MetricValue.Available -> Formatters.formatPercent(gpu.value)
                else -> if (compact) "N/A" else "UNAVAILABLE"
            }
            list += Triple("GPU", v, if (v == "N/A" || v == "UNAVAILABLE") "#A0A0A0" else "#39FF14")
        }
        if (cfg.showRam) {
            val v = m?.let { Formatters.formatPercent(it.memory.usedPercent) } ?: "--"
            list += Triple("RAM", v, "#FFFFFF")
        }
        if (cfg.showBattery) {
            val v = (m?.battery?.percentage as? MetricValue.Available)?.let { "${it.value}%" } ?: "--"
            list += Triple("BAT", v, "#00C853")
        }
        if (cfg.showTemperature) {
            val tempC = (m?.battery?.temperatureCelsius as? MetricValue.Available)?.value
            val v = tempC?.let { Formatters.formatTemperature(it) } ?: "N/A"
            val col = when {
                tempC == null -> "#A0A0A0"
                tempC >= 43f -> "#FF3B30"
                tempC >= 39f -> "#FF9800"
                else -> "#39FF14"
            }
            list += Triple("TMP", v, col)
        }
        if (cfg.showPing) {
            val ping = (m?.latencyMs as? MetricValue.Available)?.value
            val v = ping?.let { "${it}ms" } ?: if (m?.isConnected == false) "OFF" else "N/A"
            val col = when {
                ping == null -> "#A0A0A0"
                ping > 120 -> "#FF9800"
                else -> "#39FF14"
            }
            list += Triple("PING", v, col)
        }
        return list
    }

    private fun makeActionChip(label: String, color: String = "#FFFFFF", onClick: () -> Unit): TextView {
        return TextView(this).apply {
            text = label
            setTextColor(Color.parseColor(color))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            setPadding(dp(5), dp(1), dp(5), dp(1))
            setOnClickListener { onClick() }
        }
    }

    private fun makeMetricLine(label: String, value: String, valueColor: String): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(2), 0, dp(1))
            addView(TextView(context).apply {
                text = label
                setTextColor(Color.parseColor("#A0A0A0"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
                typeface = Typeface.MONOSPACE
                layoutParams = LinearLayout.LayoutParams(dp(58), LinearLayout.LayoutParams.WRAP_CONTENT)
            })
            addView(TextView(context).apply {
                text = value
                setTextColor(Color.parseColor(valueColor))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
                typeface = Typeface.MONOSPACE
            })
        }
    }

    private fun createCardDrawable(): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = dp(12).toFloat()
        setColor(Color.parseColor("#E60B0E0B"))
        setStroke(dp(1).coerceAtLeast(2), Color.parseColor("#39FF14"))
    }

    private fun removeOverlayView() {
        rootView?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {
            }
        }
        rootView = null
        layoutParams = null
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics).toInt()

    companion object {
        const val CHANNEL_ID = "floating_hud_channel"
        const val NOTIFICATION_ID = 1001
        const val ACTION_START = "com.gamebooster.app.HUD_START"
        const val ACTION_STOP = "com.gamebooster.app.HUD_STOP"
        const val ACTION_TOGGLE_HIDE = "com.gamebooster.app.HUD_TOGGLE_HIDE"
        const val ACTION_TOGGLE_COMPACT = "com.gamebooster.app.HUD_TOGGLE_COMPACT"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun start(context: Context) {
            val intent = Intent(context, FloatingHudService::class.java).setAction(ACTION_START)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, FloatingHudService::class.java).setAction(ACTION_STOP)
            context.startService(intent)
        }
    }
}
