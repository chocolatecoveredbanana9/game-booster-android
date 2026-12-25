package com.gamebooster.app.presentation.screens.security

import android.Manifest
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gamebooster.app.domain.model.SecurityLevel
import com.gamebooster.app.permissions.PermissionManager
import com.gamebooster.app.presentation.components.GamingCard
import com.gamebooster.app.presentation.components.NeonButton
import com.gamebooster.app.presentation.components.NeonOutlinedButton
import com.gamebooster.app.presentation.components.SectionHeader
import com.gamebooster.app.presentation.components.StatusPill
import com.gamebooster.app.presentation.theme.InfoCyan
import com.gamebooster.app.presentation.theme.NeonGreen
import com.gamebooster.app.presentation.theme.PureWhite
import com.gamebooster.app.presentation.theme.RiskRed
import com.gamebooster.app.presentation.theme.SecondaryText
import com.gamebooster.app.presentation.theme.WarningOrange
import com.gamebooster.app.utils.Formatters

@Composable
fun SecurityScreen(viewModel: SecurityViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val report = state.report

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.runInspection(animate = true)
    }

    val statusColor = when (report?.overallLevel) {
        SecurityLevel.SAFE -> NeonGreen
        SecurityLevel.WARNING -> WarningOrange
        SecurityLevel.HIGH_RISK -> RiskRed
        null -> SecondaryText
    }
    val statusIcon = when (report?.overallLevel) {
        SecurityLevel.SAFE -> Icons.Rounded.Shield
        SecurityLevel.WARNING -> Icons.Rounded.WarningAmber
        SecurityLevel.HIGH_RISK -> Icons.Rounded.ErrorOutline
        null -> Icons.Rounded.Security
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Wi-Fi Security Scanner",
                subtitle = "Passive inspection of current connection metadata only"
            )
        }

        // Hero Security Verdict Card
        item {
            GamingCard(animatedGlow = report != null, accentColor = statusColor) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .background(statusColor.copy(alpha = 0.16f), CircleShape)
                            .border(1.5.dp, statusColor, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (state.isScanning) {
                            CircularProgressIndicator(color = statusColor, modifier = Modifier.size(26.dp), strokeWidth = 2.5.dp)
                        } else {
                            Icon(statusIcon, contentDescription = null, tint = statusColor, modifier = Modifier.size(30.dp))
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        StatusPill(
                            text = when (report?.overallLevel) {
                                SecurityLevel.SAFE -> "GREEN — SAFE"
                                SecurityLevel.WARNING -> "ORANGE — WARNING"
                                SecurityLevel.HIGH_RISK -> "RED — HIGH RISK"
                                null -> "READY"
                            },
                            color = statusColor
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = report?.summary ?: "Tap Inspect to evaluate your active connection.",
                            color = PureWhite,
                            fontSize = 12.5.sp
                        )
                        report?.let {
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "Inspected: ${Formatters.formatTimestamp(it.timestampMs)}",
                                color = SecondaryText,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NeonButton(
                        text = if (state.isScanning) "Scanning..." else "Re-Inspect",
                        icon = Icons.Rounded.Security,
                        enabled = !state.isScanning,
                        accentColor = statusColor,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.runInspection(animate = true) }
                    )
                    NeonOutlinedButton(
                        text = "Share Report",
                        icon = Icons.Rounded.Share,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            report?.let {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "GAME BOOSTER Wi-Fi Security Report")
                                    putExtra(Intent.EXTRA_TEXT, it.toShareableText())
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share Security Report"))
                            }
                        }
                    )
                }

                if (!PermissionManager.hasLocationPermission(context)) {
                    Spacer(Modifier.height(8.dp))
                    NeonOutlinedButton(
                        text = "Allow Location for Wi-Fi SSID & Protocol",
                        icon = Icons.Rounded.LocationOn,
                        accentColor = InfoCyan,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            locationLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    )
                }
            }
        }

        // Individual Checks
        if (report != null) {
            item {
                SectionHeader("Inspection Details", "Why this status was assigned")
            }
            items(report.checks) { item ->
                val c = when (item.level) {
                    SecurityLevel.SAFE -> NeonGreen
                    SecurityLevel.WARNING -> WarningOrange
                    SecurityLevel.HIGH_RISK -> RiskRed
                }
                GamingCard(accentColor = c, contentPadding = PaddingValues(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(item.title, color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        StatusPill(item.level.title, c)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(item.value, color = c, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                    Spacer(Modifier.height(4.dp))
                    Text(item.explanation, color = SecondaryText, fontSize = 11.5.sp)
                }
            }

            // Recommendations
            item {
                SectionHeader("Recommendations")
                Spacer(Modifier.height(6.dp))
                GamingCard {
                    report.recommendations.forEach { rec ->
                        Row(modifier = Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(rec, color = PureWhite, fontSize = 12.sp)
                        }
                    }
                }
            }

            // Honest scope disclaimer
            item {
                GamingCard(accentColor = InfoCyan, contentPadding = PaddingValues(12.dp)) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(Icons.Rounded.Info, contentDescription = null, tint = InfoCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(report.disclaimer, color = SecondaryText, fontSize = 11.sp, lineHeight = 16.sp)
                    }
                }
            }
        }
    }
}
