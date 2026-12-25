package com.gamebooster.app.presentation.screens.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NetworkPing
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gamebooster.app.domain.model.GamingMode
import com.gamebooster.app.domain.model.MetricValue
import com.gamebooster.app.permissions.PermissionManager
import com.gamebooster.app.presentation.components.GamingCard
import com.gamebooster.app.presentation.components.MetricGauge
import com.gamebooster.app.presentation.components.NeonButton
import com.gamebooster.app.presentation.components.PermissionRationaleDialog
import com.gamebooster.app.presentation.components.SectionHeader
import com.gamebooster.app.presentation.components.StatusPill
import com.gamebooster.app.presentation.components.TelemetryLineChart
import com.gamebooster.app.presentation.theme.DarkCardElevated
import com.gamebooster.app.presentation.theme.InfoCyan
import com.gamebooster.app.presentation.theme.NeonGreen
import com.gamebooster.app.presentation.theme.PureWhite
import com.gamebooster.app.presentation.theme.RiskRed
import com.gamebooster.app.presentation.theme.SecondaryGreen
import com.gamebooster.app.presentation.theme.SecondaryText
import com.gamebooster.app.presentation.theme.WarningOrange
import com.gamebooster.app.service.FloatingHudService
import com.gamebooster.app.utils.Formatters

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onNavigateToGames: () -> Unit,
    onNavigateToNetwork: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showOverlayDialog by remember { mutableStateOf(false) }

    val metrics = state.metrics

    if (showOverlayDialog) {
        PermissionRationaleDialog(
            title = "Overlay Permission Required",
            message = "GAME BOOSTER needs 'Display over other apps' permission to draw the real-time Floating Gaming HUD on top of games. You can disable or close it at any time.",
            confirmText = "Grant Overlay",
            onConfirm = {
                showOverlayDialog = false
                context.startActivity(PermissionManager.createOverlaySettingsIntent(context))
            },
            onDismiss = { showOverlayDialog = false }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "GAME BOOSTER",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                letterSpacing = 1.8.sp,
                                fontWeight = FontWeight.Black
                            )
                        )
                    }
                    Text(
                        text = "Live Telemetry • Refresh ${Formatters.formatRefreshRate(state.settings.effectiveMonitorIntervalMs)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(
                        text = if (metrics?.isConnected == true) metrics.networkType else "OFFLINE",
                        color = if (metrics?.isConnected == true) NeonGreen else WarningOrange
                    )
                    IconButton(onClick = { viewModel.refreshNow() }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh telemetry", tint = NeonGreen)
                    }
                }
            }
        }

        // Primary Gauges Hero Card
        item {
            GamingCard(animatedGlow = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val ramPct = metrics?.memory?.usedPercent
                    MetricGauge(
                        progress = ramPct?.div(100f),
                        label = "RAM",
                        valueText = ramPct?.let { Formatters.formatPercent(it) } ?: "--",
                        subText = metrics?.let { Formatters.formatBytesGb(it.memory.availableBytes) + " free" },
                        accentColor = if ((ramPct ?: 0f) > 85f) WarningOrange else NeonGreen
                    )

                    val batAvail = metrics?.battery?.percentage as? MetricValue.Available
                    MetricGauge(
                        progress = batAvail?.value?.div(100f),
                        label = "BATTERY",
                        valueText = batAvail?.let { "${it.value}%" } ?: "N/A",
                        subText = if (metrics?.battery?.isCharging == true) "CHARGING" else metrics?.battery?.health,
                        accentColor = if ((batAvail?.value ?: 100) <= 20) RiskRed else SecondaryGreen
                    )

                    val cpuAvail = metrics?.cpu?.usagePercent as? MetricValue.Available
                    MetricGauge(
                        progress = cpuAvail?.value?.div(100f),
                        label = "CPU",
                        valueText = cpuAvail?.let { Formatters.formatPercent(it.value) } ?: "N/A",
                        subText = metrics?.cpu?.let { "${it.coreCount} cores" },
                        accentColor = if (cpuAvail != null) InfoCyan else SecondaryText
                    )
                }

                Spacer(Modifier.height(12.dp))

                // Quick HUD & Game Launch controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NeonButton(
                        text = if (state.isHudRunning) "Stop HUD" else "Launch HUD",
                        icon = Icons.Rounded.Layers,
                        modifier = Modifier.weight(1f),
                        accentColor = if (state.isHudRunning) WarningOrange else NeonGreen,
                        onClick = {
                            if (state.isHudRunning) {
                                viewModel.setHudEnabled(false)
                                FloatingHudService.stop(context)
                            } else if (PermissionManager.hasOverlayPermission(context)) {
                                viewModel.setHudEnabled(true)
                                FloatingHudService.start(context)
                            } else {
                                showOverlayDialog = true
                            }
                        }
                    )
                    NeonButton(
                        text = "My Games",
                        icon = Icons.Rounded.SportsEsports,
                        modifier = Modifier.weight(1f),
                        accentColor = SecondaryGreen,
                        onClick = onNavigateToGames
                    )
                }
            }
        }

        // Quick Gaming Mode Switcher
        item {
            SectionHeader("Active Gaming Mode", "Adjusts telemetry & HUD update intervals")
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GamingMode.entries.forEach { mode ->
                    val selected = state.settings.activeMode == mode
                    val bg by animateColorAsState(
                        if (selected) NeonGreen.copy(alpha = 0.16f) else DarkCardElevated,
                        label = "mode_bg"
                    )
                    val border by animateColorAsState(
                        if (selected) NeonGreen else Color(0xFF233223),
                        label = "mode_border"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(bg)
                            .border(if (selected) 1.4.dp else 1.dp, border, RoundedCornerShape(12.dp))
                            .clickable { viewModel.selectMode(mode) }
                            .padding(vertical = 10.dp, horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = mode.shortLabel,
                                color = if (selected) NeonGreen else PureWhite,
                                fontSize = 10.5.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Text(
                                text = Formatters.formatRefreshRate(mode.monitorIntervalMs),
                                color = SecondaryText,
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }
        }

        // Detailed Real Hardware Stat Cards Grid
        item {
            SectionHeader("Device Telemetry", "Verified public Android APIs only — zero fake values")
            Spacer(Modifier.height(6.dp))
            val tempC = (metrics?.battery?.temperatureCelsius as? MetricValue.Available)?.value
            val devTempC = (metrics?.temperature?.deviceCelsius as? MetricValue.Available)?.value
            val gpuPct = (metrics?.gpu?.usagePercent as? MetricValue.Available)?.value
            val cpuPct = (metrics?.cpu?.usagePercent as? MetricValue.Available)?.value
            val pingMs = (metrics?.latencyMs as? MetricValue.Available)?.value

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.Memory,
                        label = "RAM USAGE",
                        value = metrics?.let { "${Formatters.formatBytesGb(it.memory.usedBytes)} / ${Formatters.formatBytesGb(it.memory.totalBytes)}" } ?: "Reading...",
                        footnote = metrics?.let { "Available: ${Formatters.formatBytesGb(it.memory.availableBytes)}" } ?: "",
                        valueColor = NeonGreen
                    )
                    StatTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.BatteryChargingFull,
                        label = "BATTERY TEMP",
                        value = tempC?.let { Formatters.formatTemperature(it) } ?: "UNAVAILABLE ON THIS DEVICE",
                        footnote = metrics?.battery?.chargingSource ?: "",
                        valueColor = when {
                            tempC == null -> SecondaryText
                            tempC >= 43f -> RiskRed
                            tempC >= 39f -> WarningOrange
                            else -> NeonGreen
                        }
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.Thermostat,
                        label = "DEVICE THERMAL",
                        value = devTempC?.let { Formatters.formatTemperature(it) }
                            ?: (metrics?.temperature?.thermalState?.label ?: "UNAVAILABLE"),
                        footnote = if (devTempC == null) "Numeric °C: UNAVAILABLE ON THIS DEVICE" else "Thermal: ${metrics?.temperature?.thermalState?.label}",
                        valueColor = when (metrics?.temperature?.thermalState?.label) {
                            "SEVERE", "CRITICAL", "EMERGENCY", "SHUTDOWN" -> RiskRed
                            "MODERATE" -> WarningOrange
                            else -> SecondaryGreen
                        }
                    )
                    StatTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.NetworkPing,
                        label = "INTERNET PING",
                        value = pingMs?.let { Formatters.formatLatency(it) }
                            ?: (metrics?.latencyMs as? MetricValue.Unavailable)?.label
                            ?: "MEASURING...",
                        footnote = if (metrics?.isConnected == true) "Tap Network for full test" else "No active internet",
                        valueColor = when {
                            pingMs == null -> SecondaryText
                            pingMs > 120 -> WarningOrange
                            else -> NeonGreen
                        },
                        onClick = onNavigateToNetwork
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.Bolt,
                        label = "CPU UTILIZATION",
                        value = cpuPct?.let { Formatters.formatPercent(it, 1) } ?: "UNAVAILABLE ON THIS DEVICE",
                        footnote = metrics?.cpu?.let {
                            val clk = (it.currentClockMhz as? MetricValue.Available)?.let { c -> " • ${c.value} MHz" } ?: ""
                            "${it.coreCount} cores (${it.architecture})$clk"
                        } ?: "",
                        valueColor = if (cpuPct != null) InfoCyan else SecondaryText
                    )
                    StatTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.Bolt,
                        label = "GPU UTILIZATION",
                        value = gpuPct?.let { Formatters.formatPercent(it, 1) } ?: "UNAVAILABLE ON THIS DEVICE",
                        footnote = if (gpuPct == null) "No public Android GPU API" else "Vendor sysfs node",
                        valueColor = if (gpuPct != null) NeonGreen else SecondaryText
                    )
                }
            }
        }

        // Live Charts Section
        item {
            SectionHeader("Live Graphs", "Real-time sampled history")
            Spacer(Modifier.height(6.dp))
            TelemetryLineChart(
                title = "RAM Utilization History",
                values = state.history.ramUsagePercent,
                unit = "%",
                minRange = 0f,
                maxRange = 100f,
                accentColor = NeonGreen
            )
            Spacer(Modifier.height(8.dp))
            TelemetryLineChart(
                title = "Battery Temperature History",
                values = state.history.batteryTempC,
                unit = "°C",
                minRange = 15f,
                maxRange = 55f,
                accentColor = WarningOrange
            )
            Spacer(Modifier.height(8.dp))
            TelemetryLineChart(
                title = "Network Latency (TCP RTT)",
                values = state.history.latencyMs,
                unit = "ms",
                minRange = 0f,
                accentColor = InfoCyan
            )
        }

        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun StatTile(
    icon: ImageVector,
    label: String,
    value: String,
    footnote: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    GamingCard(
        modifier = modifier,
        contentPadding = PaddingValues(12.dp),
        onClick = onClick
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = value,
            color = valueColor,
            fontSize = if (value.length > 14) 10.sp else 14.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (footnote.isNotBlank()) {
            Spacer(Modifier.height(3.dp))
            Text(
                text = footnote,
                color = SecondaryText,
                fontSize = 9.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
