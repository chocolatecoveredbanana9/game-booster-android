package com.gamebooster.app.presentation.screens.network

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
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gamebooster.app.domain.model.NetworkStability
import com.gamebooster.app.presentation.components.GamingCard
import com.gamebooster.app.presentation.components.NeonButton
import com.gamebooster.app.presentation.components.NeonOutlinedButton
import com.gamebooster.app.presentation.components.SectionHeader
import com.gamebooster.app.presentation.components.StatusPill
import com.gamebooster.app.presentation.theme.DarkCardElevated
import com.gamebooster.app.presentation.theme.InfoCyan
import com.gamebooster.app.presentation.theme.NeonGreen
import com.gamebooster.app.presentation.theme.PureBlack
import com.gamebooster.app.presentation.theme.PureWhite
import com.gamebooster.app.presentation.theme.RiskRed
import com.gamebooster.app.presentation.theme.SecondaryGreen
import com.gamebooster.app.presentation.theme.SecondaryText
import com.gamebooster.app.presentation.theme.WarningOrange
import com.gamebooster.app.utils.Formatters

@Composable
fun NetworkScreen(viewModel: NetworkViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val info = state.info
    val diag = state.latestDiagnostic

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Network Diagnostics",
                subtitle = "Real TCP RTT, jitter, packet loss & HTTPS speed tests",
                trailing = {
                    IconButton(onClick = { viewModel.refreshNetworkInfo() }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh network info", tint = NeonGreen)
                    }
                }
            )
        }

        // Action Bar Card
        item {
            GamingCard(animatedGlow = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NeonButton(
                        text = if (state.isTesting) "Testing..." else "Full Test",
                        icon = Icons.Rounded.Speed,
                        enabled = !state.isTesting && !state.isComparing,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.runDiagnostic(includeSpeedTest = true) }
                    )
                    NeonOutlinedButton(
                        text = if (state.isComparing) "Probing..." else "Compare",
                        icon = Icons.AutoMirrored.Rounded.CompareArrows,
                        modifier = Modifier.weight(1f),
                        onClick = { if (!state.isComparing && !state.isTesting) viewModel.compareServers() }
                    )
                }

                if (state.isTesting || state.isComparing) {
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(color = NeonGreen, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(state.statusNote ?: "Running measurements...", color = NeonGreen, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    }
                } else if (!state.statusNote.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(state.statusNote!!, color = SecondaryText, fontSize = 11.sp)
                }
            }
        }

        // Latest Diagnostic Results
        item {
            val stabilityColor = when (diag?.stability) {
                NetworkStability.EXCELLENT -> NeonGreen
                NetworkStability.GOOD -> SecondaryGreen
                NetworkStability.FAIR -> WarningOrange
                NetworkStability.POOR, NetworkStability.OFFLINE -> RiskRed
                null -> SecondaryText
            }
            GamingCard(accentColor = stabilityColor) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("DIRECTLY MEASURED RESULTS", color = PureWhite, fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    StatusPill(diag?.stability?.label ?: "NOT RUN", stabilityColor)
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MetricCol("PING", diag?.pingMs?.let { Formatters.formatLatency(it) } ?: "--", NeonGreen)
                    MetricCol("JITTER", diag?.jitterMs?.let { Formatters.formatJitter(it) } ?: "--", InfoCyan)
                    MetricCol("LOSS", diag?.let { Formatters.formatPercent(it.packetLossPercent, 0) } ?: "--", if ((diag?.packetLossPercent ?: 0f) > 5f) RiskRed else PureWhite)
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MetricCol("DOWNLOAD", diag?.downloadMbps?.let { Formatters.formatMbps(it) } ?: "--", NeonGreen)
                    MetricCol("UPLOAD", diag?.uploadMbps?.let { Formatters.formatMbps(it) } ?: "--", SecondaryGreen)
                    MetricCol("RANGE", if (diag?.minPingMs != null && diag.maxPingMs != null) "${diag.minPingMs}-${diag.maxPingMs}ms" else "--", SecondaryText)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Speed tests transfer 2 MB down / 512 KB up to speed.cloudflare.com. Ping, jitter & loss are directly measured via TCP 443 socket handshakes.",
                    color = SecondaryText,
                    fontSize = 9.5.sp
                )
            }
        }

        // Active Connection Info
        item {
            SectionHeader("Active Connection", "Metadata reported by Android ConnectivityManager")
            Spacer(Modifier.height(6.dp))
            GamingCard {
                InfoRow("Connection Type", info?.connectionType?.label ?: "Unknown")
                InfoRow("Status", if (info?.isConnected == true) (if (info.isValidated) "Connected & Validated" else "Connected (Unvalidated)") else "Offline")
                InfoRow("DNS Servers", info?.dnsServers?.takeIf { it.isNotEmpty() }?.joinToString(", ") ?: "Unavailable")
                InfoRow("Private DNS (DoT)", if (info?.isPrivateDnsActive == true) "Active ${info.privateDnsServerName?.let { "($it)" } ?: ""}" else "Off / Automatic")
                InfoRow(
                    "Link Bandwidth (EST.)",
                    if (info?.estimatedDownKbps != null && info.estimatedUpKbps != null)
                        "↓ ${Formatters.formatKbpsAsMbps(info.estimatedDownKbps)}  ↑ ${Formatters.formatKbpsAsMbps(info.estimatedUpKbps)}"
                    else "Unavailable"
                )
                info?.wifiDetails?.let { wifi ->
                    InfoRow("Wi-Fi SSID", wifi.ssid ?: if (wifi.isLocationPermissionNeededForSsid) "Location permission required" else "Hidden / Unavailable")
                    InfoRow("Band / Frequency", wifi.frequencyMhz?.let { "${wifi.bandLabel} ($it MHz)" } ?: wifi.bandLabel)
                    InfoRow("Signal Strength", wifi.rssiDbm?.let { "$it dBm" } ?: "Unavailable")
                    InfoRow("PHY Link Speed (EST.)", wifi.linkSpeedMbps?.let { "$it Mbps" } ?: "Unavailable")
                }
                Spacer(Modifier.height(4.dp))
                Text("Note: Link bandwidth & PHY link speed are OS estimates, not measured internet throughput.", color = SecondaryText, fontSize = 9.5.sp)
            }
        }

        // Test Server Selection & Comparison
        item {
            SectionHeader("Test Server Selection", "Diagnostic targets only — does NOT change game servers")
            Spacer(Modifier.height(6.dp))
            GamingCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-select lowest-latency test server", color = PureWhite, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        Text("Applies after running Compare", color = SecondaryText, fontSize = 10.5.sp)
                    }
                    Switch(
                        checked = state.autoSelectServer,
                        onCheckedChange = { viewModel.setAutoSelect(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = PureBlack,
                            checkedTrackColor = NeonGreen,
                            uncheckedTrackColor = DarkCardElevated
                        )
                    )
                }

                Spacer(Modifier.height(8.dp))
                val bestId = state.serverComparison.firstOrNull { it.latencyMs != null }?.server?.id
                val maxLat = (state.serverComparison.mapNotNull { it.latencyMs }.maxOrNull() ?: 100L).coerceAtLeast(10L)

                state.servers.forEach { server ->
                    val selected = server.id == state.selectedServerId
                    val cmp = state.serverComparison.firstOrNull { it.server.id == server.id }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) NeonGreen.copy(alpha = 0.12f) else DarkCardElevated)
                            .border(1.dp, if (selected) NeonGreen else Color(0xFF233223), RoundedCornerShape(10.dp))
                            .clickable { viewModel.selectServer(server.id) }
                            .padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(server.name, color = if (selected) NeonGreen else PureWhite, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                    if (server.id == bestId) StatusPill("BEST", NeonGreen)
                                }
                                Text("${server.host}:${server.port} • ${server.region}", color = SecondaryText, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                            }
                            Text(
                                text = cmp?.latencyMs?.let { "${it} ms" } ?: cmp?.error ?: if (selected) "SELECTED" else "TAP",
                                color = if (cmp?.latencyMs != null) NeonGreen else SecondaryText,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                        if (cmp?.latencyMs != null) {
                            Spacer(Modifier.height(5.dp))
                            val frac = (cmp.latencyMs.toFloat() / maxLat.toFloat()).coerceIn(0.08f, 1f)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .background(Color(0xFF1A261A), RoundedCornerShape(50))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(frac)
                                        .height(4.dp)
                                        .background(if (server.id == bestId) NeonGreen else InfoCyan, RoundedCornerShape(50))
                                )
                            }
                        }
                    }
                }
            }
        }

        // Honest disclaimer
        item {
            GamingCard(accentColor = InfoCyan, contentPadding = PaddingValues(12.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = InfoCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Selecting a diagnostic server changes only where GAME BOOSTER runs its test probes. It does NOT reroute game traffic, change your in-game matchmaking server, or reduce ping caused by your ISP or game host.",
                        color = SecondaryText,
                        fontSize = 11.sp
                    )
                }
            }
        }

        // Recent Diagnostic History
        if (state.recentHistory.isNotEmpty()) {
            item {
                SectionHeader("Recent History", "Saved locally via Room database")
                Spacer(Modifier.height(6.dp))
                GamingCard {
                    state.recentHistory.take(5).forEach { h ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(h.server.name, color = PureWhite, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Text(Formatters.formatTimestamp(h.timestampMs), color = SecondaryText, fontSize = 10.sp)
                            }
                            Text(
                                text = "${h.pingMs?.let { "${it}ms" } ?: "ERR"} • ${h.downloadMbps?.let { Formatters.formatMbps(it) } ?: "--"}",
                                color = NeonGreen,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricCol(label: String, value: String, color: Color) {
    Column {
        Text(label, color = SecondaryText, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
        Spacer(Modifier.height(2.dp))
        Text(value, color = color, fontSize = 15.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = SecondaryText, fontSize = 11.5.sp)
        Spacer(Modifier.width(12.dp))
        Text(value, color = PureWhite, fontSize = 11.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium)
    }
}
