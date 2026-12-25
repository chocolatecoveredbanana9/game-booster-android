package com.gamebooster.app.presentation.screens.performance

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gamebooster.app.domain.model.GamingMode
import com.gamebooster.app.permissions.PermissionManager
import com.gamebooster.app.presentation.components.GamingCard
import com.gamebooster.app.presentation.components.NeonButton
import com.gamebooster.app.presentation.components.PermissionRationaleDialog
import com.gamebooster.app.presentation.components.SectionHeader
import com.gamebooster.app.presentation.components.StatusPill
import com.gamebooster.app.presentation.theme.DarkCardElevated
import com.gamebooster.app.presentation.theme.InfoCyan
import com.gamebooster.app.presentation.theme.NeonGreen
import com.gamebooster.app.presentation.theme.PureBlack
import com.gamebooster.app.presentation.theme.PureWhite
import com.gamebooster.app.presentation.theme.SecondaryGreen
import com.gamebooster.app.presentation.theme.SecondaryText
import com.gamebooster.app.presentation.theme.WarningOrange
import com.gamebooster.app.service.FloatingHudService
import com.gamebooster.app.service.MonitoringService
import com.gamebooster.app.utils.Formatters

@Composable
fun PerformanceScreen(viewModel: PerformanceViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showOverlayDialog by remember { mutableStateOf(false) }

    if (showOverlayDialog) {
        PermissionRationaleDialog(
            title = "Overlay Permission Needed",
            message = "To display the Floating Gaming HUD over other applications, enable 'Display over other apps' for GAME BOOSTER in Android Settings.",
            confirmText = "Open Settings",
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
        item {
            SectionHeader(
                title = "Performance Modes",
                subtitle = "Controls real monitoring cadence, HUD updates & tips"
            )
        }

        // Three interactive animated gaming profiles
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GamingMode.entries.forEach { mode ->
                    val selected = state.settings.activeMode == mode
                    ModeCard(
                        mode = mode,
                        selected = selected,
                        onSelect = { viewModel.selectMode(mode) }
                    )
                }
            }
        }

        // Honest disclosure card
        item {
            GamingCard(accentColor = InfoCyan, contentPadding = PaddingValues(12.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = InfoCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Honest Engineering Notice: Standard Android apps cannot overclock CPU/GPU clocks, force-close other apps, or modify protected kernel governors. Mode changes legitimately adjust telemetry sampling intervals, HUD refresh rates, ping frequency, and actionable recommendations.",
                        color = SecondaryText,
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )
                }
            }
        }

        // Active Recommendations
        item {
            SectionHeader(
                title = "Active Recommendations",
                subtitle = state.settings.activeMode.displayName
            )
            Spacer(Modifier.height(6.dp))
            GamingCard {
                state.settings.activeMode.recommendations.forEach { tip ->
                    Row(
                        modifier = Modifier.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = NeonGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(text = tip, color = PureWhite, fontSize = 12.5.sp)
                    }
                }
            }
        }

        // Floating HUD & Foreground Monitoring Controls
        item {
            SectionHeader(
                title = "Floating HUD & Services",
                subtitle = "Drag, resize, hide, or customize overlay in real time"
            )
            Spacer(Modifier.height(6.dp))
            GamingCard(animatedGlow = state.isHudRunning) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NeonButton(
                        text = if (state.isHudRunning) "Stop HUD" else "Start HUD",
                        icon = Icons.Rounded.Layers,
                        accentColor = if (state.isHudRunning) WarningOrange else NeonGreen,
                        modifier = Modifier.weight(1f),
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
                        text = if (state.isMonitoringServiceRunning) "Stop BG" else "BG Monitor",
                        icon = Icons.Rounded.MonitorHeart,
                        accentColor = if (state.isMonitoringServiceRunning) WarningOrange else SecondaryGreen,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            if (state.isMonitoringServiceRunning) {
                                MonitoringService.stop(context)
                            } else {
                                MonitoringService.start(context)
                            }
                        }
                    )
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Compact HUD Layout", color = PureWhite, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text("Toggle between compact bar & expanded telemetry panel", color = SecondaryText, fontSize = 11.sp)
                    }
                    Switch(
                        checked = state.settings.hudConfig.compactMode,
                        onCheckedChange = { viewModel.updateHudCompact(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = PureBlack,
                            checkedTrackColor = NeonGreen,
                            uncheckedTrackColor = DarkCardElevated
                        )
                    )
                }

                Spacer(Modifier.height(8.dp))
                Text(
                    text = "HUD Transparency: ${(state.settings.hudConfig.alpha * 100).toInt()}%",
                    color = PureWhite,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace
                )
                Slider(
                    value = state.settings.hudConfig.alpha,
                    onValueChange = { viewModel.updateHudAlpha(it) },
                    valueRange = 0.35f..1.0f,
                    colors = SliderDefaults.colors(thumbColor = NeonGreen, activeTrackColor = NeonGreen)
                )

                Text(
                    text = "HUD Size Scale: ${String.format(java.util.Locale.US, "%.2fx", state.settings.hudConfig.scale)}",
                    color = PureWhite,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace
                )
                Slider(
                    value = state.settings.hudConfig.scale,
                    onValueChange = { viewModel.updateHudScale(it) },
                    valueRange = 0.75f..1.5f,
                    colors = SliderDefaults.colors(thumbColor = NeonGreen, activeTrackColor = NeonGreen)
                )
            }
        }
    }
}

@Composable
private fun ModeCard(
    mode: GamingMode,
    selected: Boolean,
    onSelect: () -> Unit
) {
    val accent = when (mode) {
        GamingMode.LOW_POWER -> InfoCyan
        GamingMode.BALANCED -> SecondaryGreen
        GamingMode.PERFORMANCE -> NeonGreen
    }
    val icon = when (mode) {
        GamingMode.LOW_POWER -> Icons.Rounded.BatterySaver
        GamingMode.BALANCED -> Icons.Rounded.Balance
        GamingMode.PERFORMANCE -> Icons.Rounded.Bolt
    }
    val pulseScale = if (selected) {
        val t = rememberInfiniteTransition(label = "mode_pulse")
        val s by t.animateFloat(
            initialValue = 0.92f,
            targetValue = 1.12f,
            animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "s"
        )
        s
    } else 1f

    val bgTint by animateColorAsState(
        if (selected) accent.copy(alpha = 0.14f) else Color.Transparent,
        label = "bg_tint"
    )

    GamingCard(
        animatedGlow = selected,
        accentColor = accent,
        onClick = onSelect
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(bgTint, RoundedCornerShape(10.dp))
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .scale(pulseScale)
                    .background(accent.copy(alpha = if (selected) 0.24f else 0.12f), CircleShape)
                    .border(1.2.dp, accent.copy(alpha = if (selected) 0.9f else 0.35f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = mode.displayName, tint = accent, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = mode.displayName,
                        color = if (selected) accent else PureWhite,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.5.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    if (selected) StatusPill("ACTIVE", accent)
                }
                Spacer(Modifier.height(3.dp))
                Text(mode.description, color = SecondaryText, fontSize = 11.5.sp)
                Spacer(Modifier.height(5.dp))
                Text(
                    text = "Monitor ${Formatters.formatRefreshRate(mode.monitorIntervalMs)} • HUD ${Formatters.formatRefreshRate(mode.hudIntervalMs)} • Ping ${Formatters.formatRefreshRate(mode.pingIntervalMs)}",
                    color = accent.copy(alpha = 0.9f),
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}
