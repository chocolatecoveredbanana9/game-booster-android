package com.gamebooster.app.presentation.screens.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gamebooster.app.BuildConfig
import com.gamebooster.app.domain.model.AppThemeStyle
import com.gamebooster.app.domain.model.GamingMode
import com.gamebooster.app.domain.model.HudPositionPreset
import com.gamebooster.app.permissions.PermissionManager
import com.gamebooster.app.presentation.components.GamingCard
import com.gamebooster.app.presentation.components.NeonOutlinedButton
import com.gamebooster.app.presentation.components.PermissionRationaleDialog
import com.gamebooster.app.presentation.components.SectionHeader
import com.gamebooster.app.presentation.components.StatusPill
import com.gamebooster.app.presentation.theme.DarkCardElevated
import com.gamebooster.app.presentation.theme.NeonGreen
import com.gamebooster.app.presentation.theme.PureBlack
import com.gamebooster.app.presentation.theme.PureWhite
import com.gamebooster.app.presentation.theme.SecondaryGreen
import com.gamebooster.app.presentation.theme.SecondaryText
import com.gamebooster.app.presentation.theme.WarningOrange
import com.gamebooster.app.service.FloatingHudService
import com.gamebooster.app.utils.Formatters

@Composable
fun SettingsScreen(viewModel: SettingsViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val hud = state.settings.hudConfig

    var permRefreshTick by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) permRefreshTick++
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    val hasOverlay = remember(permRefreshTick) { PermissionManager.hasOverlayPermission(context) }
    val hasNotif = remember(permRefreshTick) { PermissionManager.hasNotificationPermission(context) }
    val hasLocation = remember(permRefreshTick) { PermissionManager.hasLocationPermission(context) }
    val ignoringBattery = remember(permRefreshTick) { PermissionManager.isIgnoringBatteryOptimizations(context) }

    var showOverlayDialog by remember { mutableStateOf(false) }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { permRefreshTick++ }

    if (showOverlayDialog) {
        PermissionRationaleDialog(
            title = "Overlay Permission Required",
            message = "Allow 'Display over other apps' so GAME BOOSTER can show the live Floating Gaming HUD above your games.",
            confirmText = "Open Settings",
            onConfirm = {
                showOverlayDialog = false
                context.startActivity(PermissionManager.createOverlaySettingsIntent(context))
            },
            onDismiss = { showOverlayDialog = false }
        )
    }

    val displayMetrics = context.resources.displayMetrics

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader("Settings", "Persistent preferences stored in DataStore")
        }

        // HUD Configuration
        item {
            GamingCard(animatedGlow = state.isHudRunning) {
                Text("FLOATING GAMING HUD", color = NeonGreen, fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))

                ToggleRow(
                    title = "Enable Floating HUD",
                    subtitle = "Shows live telemetry overlay above other apps",
                    checked = state.isHudRunning || hud.enabled,
                    onCheckedChange = { enable ->
                        if (!enable) {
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

                ToggleRow(
                    title = "Compact HUD Mode",
                    subtitle = "Single-row pill vs expanded metric table",
                    checked = hud.compactMode,
                    onCheckedChange = { viewModel.setHudCompact(it) }
                )

                ToggleRow(
                    title = "Minimize HUD to Mini Pill",
                    subtitle = "Hide stats while keeping quick tap-to-restore badge",
                    checked = hud.hiddenToPill,
                    onCheckedChange = { viewModel.setHudHiddenPill(it) }
                )

                ToggleRow(
                    title = "Auto-Activate HUD on Game Launch",
                    subtitle = "Starts HUD when launching from My Games",
                    checked = state.settings.autoActivateHudOnGameLaunch,
                    onCheckedChange = { viewModel.setAutoActivateHudOnGameLaunch(it) }
                )

                Spacer(Modifier.height(8.dp))
                Text("Transparency: ${(hud.alpha * 100).toInt()}%", color = PureWhite, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                Slider(
                    value = hud.alpha,
                    onValueChange = { viewModel.setHudAlpha(it) },
                    valueRange = 0.35f..1.0f,
                    colors = SliderDefaults.colors(thumbColor = NeonGreen, activeTrackColor = NeonGreen)
                )

                Text("Size Scale: ${String.format(java.util.Locale.US, "%.2fx", hud.scale)}", color = PureWhite, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                Slider(
                    value = hud.scale,
                    onValueChange = { viewModel.setHudScale(it) },
                    valueRange = 0.75f..1.5f,
                    colors = SliderDefaults.colors(thumbColor = NeonGreen, activeTrackColor = NeonGreen)
                )

                Spacer(Modifier.height(4.dp))
                Text("Position Presets (drag overlay directly too)", color = SecondaryText, fontSize = 11.sp)
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HudPositionPreset.entries.forEach { preset ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(DarkCardElevated)
                                .border(1.dp, Color(0xFF283A28), RoundedCornerShape(8.dp))
                                .clickable {
                                    viewModel.applyHudPositionPreset(preset, displayMetrics.widthPixels, displayMetrics.heightPixels)
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = preset.label.replace(" ", "\n"),
                                color = PureWhite,
                                fontSize = 9.5.sp,
                                fontFamily = FontFamily.Monospace,
                                lineHeight = 12.sp
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text("Visible HUD Statistics", color = PureWhite, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                val checks = listOf(
                    Triple("cpu", "CPU Usage (honest N/A if blocked)", hud.showCpu),
                    Triple("gpu", "GPU Usage (honest N/A if blocked)", hud.showGpu),
                    Triple("ram", "RAM Usage %", hud.showRam),
                    Triple("battery", "Battery Percentage", hud.showBattery),
                    Triple("temp", "Battery Temperature (°C)", hud.showTemperature),
                    Triple("ping", "Network Ping (ms)", hud.showPing)
                )
                checks.forEach { (key, label, checked) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.toggleHudMetric(key, !checked) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { viewModel.toggleHudMetric(key, it) },
                            colors = CheckboxDefaults.colors(checkedColor = NeonGreen, checkmarkColor = PureBlack)
                        )
                        Text(label, color = PureWhite, fontSize = 12.sp)
                    }
                }
            }
        }

        // Monitoring & Default Mode
        item {
            GamingCard {
                Text("DEFAULT MODE & MONITORING RATE", color = NeonGreen, fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("Default Gaming Mode", color = PureWhite, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GamingMode.entries.forEach { mode ->
                        val selected = state.settings.defaultMode == mode
                        ChipOption(
                            label = mode.shortLabel,
                            selected = selected,
                            modifier = Modifier.weight(1f),
                            onClick = { viewModel.setDefaultMode(mode) }
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text("Monitoring Refresh Interval", color = PureWhite, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                val rates = listOf(
                    null to "Auto",
                    1000L to "1s",
                    2000L to "2s",
                    5000L to "5s"
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    rates.forEach { (ms, label) ->
                        val selected = state.settings.customRefreshRateMs == ms
                        ChipOption(
                            label = label,
                            selected = selected,
                            modifier = Modifier.weight(1f),
                            onClick = { viewModel.setRefreshRate(ms) }
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "Active rate: ${Formatters.formatRefreshRate(state.settings.effectiveMonitorIntervalMs)}",
                    color = SecondaryText,
                    fontSize = 10.5.sp,
                    fontFamily = FontFamily.Monospace
                )

                Spacer(Modifier.height(8.dp))
                ToggleRow(
                    title = "Notifications Preference",
                    subtitle = "Enable ongoing status updates for active sessions",
                    checked = state.settings.notificationsEnabled,
                    onCheckedChange = { viewModel.setNotificationsEnabled(it) }
                )
            }
        }

        // Theme Settings
        item {
            GamingCard {
                Text("THEME STYLE", color = NeonGreen, fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                AppThemeStyle.entries.forEach { style ->
                    val selected = state.settings.themeStyle == style
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) NeonGreen.copy(alpha = 0.14f) else DarkCardElevated)
                            .border(1.dp, if (selected) NeonGreen else Color(0xFF233223), RoundedCornerShape(10.dp))
                            .clickable { viewModel.setThemeStyle(style) }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(style.label, color = if (selected) NeonGreen else PureWhite, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(style.description, color = SecondaryText, fontSize = 10.5.sp)
                        }
                        if (selected) StatusPill("ACTIVE", NeonGreen)
                    }
                }
            }
        }

        // Permission Management Hub
        item {
            GamingCard {
                Text("PERMISSIONS & BATTERY OPTIMIZATION", color = NeonGreen, fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))

                PermissionRow(
                    title = "Display Over Other Apps",
                    granted = hasOverlay,
                    description = "Required for the Floating Gaming HUD",
                    onClick = { context.startActivity(PermissionManager.createOverlaySettingsIntent(context)) }
                )
                PermissionRow(
                    title = "Notifications",
                    granted = hasNotif,
                    description = "Shows foreground HUD controls",
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotif) {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            context.startActivity(PermissionManager.createNotificationSettingsIntent(context))
                        }
                    }
                )
                PermissionRow(
                    title = "Location (Optional)",
                    granted = hasLocation,
                    description = "Only for reading Wi-Fi SSID/security protocol on Android 10+",
                    onClick = { context.startActivity(PermissionManager.createAppDetailsIntent(context)) }
                )
                PermissionRow(
                    title = "Battery Optimization Exemption",
                    granted = ignoringBattery,
                    description = "Prevents Android from pausing active HUD overlay mid-game",
                    onClick = {
                        val intent = if (!ignoringBattery) {
                            PermissionManager.createBatteryOptimizationIntent(context)
                        } else {
                            PermissionManager.createBatteryOptimizationListIntent()
                        }
                        try {
                            context.startActivity(intent)
                        } catch (_: Exception) {
                            context.startActivity(PermissionManager.createBatteryOptimizationListIntent())
                        }
                    }
                )
            }
        }

        // App Information
        item {
            GamingCard {
                Text("APPLICATION INFORMATION", color = NeonGreen, fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text("GAME BOOSTER v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})", color = PureWhite, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text("Package: ${BuildConfig.APPLICATION_ID}", color = SecondaryText, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                Text("Android API ${Build.VERSION.SDK_INT} (minSdk 26 / targetSdk 35)", color = SecondaryText, fontSize = 11.sp)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Built with Kotlin, Jetpack Compose, Material 3, Room, DataStore & MVVM Clean Architecture. Zero root access, zero hidden APIs, and zero fake statistics.",
                    color = SecondaryText,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = PureWhite, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = SecondaryText, fontSize = 10.5.sp)
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = PureBlack,
                checkedTrackColor = NeonGreen,
                uncheckedTrackColor = DarkCardElevated
            )
        )
    }
}

@Composable
private fun ChipOption(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) NeonGreen.copy(alpha = 0.16f) else DarkCardElevated)
            .border(1.dp, if (selected) NeonGreen else Color(0xFF283A28), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) NeonGreen else PureWhite,
            fontSize = 10.5.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun PermissionRow(
    title: String,
    granted: Boolean,
    description: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(title, color = PureWhite, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                StatusPill(if (granted) "OK" else "NEEDED", if (granted) SecondaryGreen else WarningOrange)
            }
            Text(description, color = SecondaryText, fontSize = 10.5.sp)
        }
        Spacer(Modifier.width(8.dp))
        NeonOutlinedButton(text = if (granted) "Manage" else "Allow", onClick = onClick)
    }
}
