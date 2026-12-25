package com.gamebooster.app.presentation.screens.games

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gamebooster.app.domain.model.DiscoveredApp
import com.gamebooster.app.domain.model.GameEntry
import com.gamebooster.app.domain.model.GamingMode
import com.gamebooster.app.permissions.PermissionManager
import com.gamebooster.app.presentation.components.GamingCard
import com.gamebooster.app.presentation.components.NeonButton
import com.gamebooster.app.presentation.components.SectionHeader
import com.gamebooster.app.presentation.components.StatusPill
import com.gamebooster.app.presentation.theme.DarkCard
import com.gamebooster.app.presentation.theme.DarkCardElevated
import com.gamebooster.app.presentation.theme.NeonGreen
import com.gamebooster.app.presentation.theme.PureBlack
import com.gamebooster.app.presentation.theme.PureWhite
import com.gamebooster.app.presentation.theme.RiskRed
import com.gamebooster.app.presentation.theme.SecondaryGreen
import com.gamebooster.app.presentation.theme.SecondaryText
import com.gamebooster.app.service.FloatingHudService
import com.gamebooster.app.utils.PackageHelper

@Composable
fun GamesScreen(viewModel: GamesViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showAddDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.scanInstalledApps()
    }

    if (showAddDialog) {
        AddGamesDialog(
            discoveredApps = state.discoveredApps,
            isLoading = state.isDiscovering,
            onlyGames = state.showOnlyDetectedGames,
            searchQuery = state.searchQuery,
            onToggleOnlyGames = { viewModel.setOnlyDetectedGames(it) },
            onSearchChange = { viewModel.setSearchQuery(it) },
            onAdd = { app -> viewModel.addAppToLibrary(app) },
            onDismiss = { showAddDialog = false }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        SectionHeader(
            title = "My Games",
            subtitle = "${state.library.size} games saved • Auto-applies profile on launch",
            trailing = {
                NeonButton(
                    text = "Add",
                    icon = Icons.Rounded.Add,
                    onClick = {
                        viewModel.scanInstalledApps()
                        showAddDialog = true
                    }
                )
            }
        )

        Spacer(Modifier.height(6.dp))

        Text(
            text = "Note: Launching a game from here activates its assigned profile & optional HUD. Android restricts silently intercepting launches started outside GAME BOOSTER.",
            color = SecondaryText,
            fontSize = 10.5.sp
        )

        Spacer(Modifier.height(10.dp))

        if (state.library.isEmpty()) {
            GamingCard(
                modifier = Modifier.fillMaxWidth(),
                animatedGlow = true,
                contentPadding = PaddingValues(24.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Rounded.SportsEsports,
                        contentDescription = null,
                        tint = NeonGreen,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Your Game Library Is Empty",
                        color = PureWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Add installed games (detected via Android's CATEGORY_GAME flag or selected manually) to save custom monitoring profiles and one-tap HUD launches.",
                        color = SecondaryText,
                        fontSize = 12.sp
                    )
                    Spacer(Modifier.height(16.dp))
                    NeonButton(
                        text = "Scan & Add Games",
                        icon = Icons.Rounded.Add,
                        onClick = {
                            viewModel.scanInstalledApps()
                            showAddDialog = true
                        }
                    )
                }
            }

            // Show detected games quick-suggestions if any exist on device
            val detectedNotAdded = state.discoveredApps.filter { it.isDetectedGame && !it.isInLibrary }
            if (detectedNotAdded.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                SectionHeader("Detected Games", "Apps tagged CATEGORY_GAME by Android")
                Spacer(Modifier.height(6.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(detectedNotAdded.take(6), key = { it.packageName }) { app ->
                        DiscoveredAppRow(app = app, onAdd = { viewModel.addAppToLibrary(app) })
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(state.library, key = { it.packageName }) { entry ->
                    GameLibraryCard(
                        entry = entry,
                        onLaunch = {
                            viewModel.prepareLaunch(entry) { shouldStartHud ->
                                if (shouldStartHud && PermissionManager.hasOverlayPermission(context)) {
                                    FloatingHudService.start(context)
                                }
                                PackageHelper.launchApp(context, entry.packageName)
                            }
                        },
                        onChangeMode = { mode -> viewModel.updateGameMode(entry.packageName, mode) },
                        onToggleAutoHud = { enabled -> viewModel.updateGameAutoHud(entry.packageName, enabled) },
                        onRemove = { viewModel.removeFromLibrary(entry.packageName, entry.appName) }
                    )
                }
            }
        }
    }
}

@Composable
private fun GameLibraryCard(
    entry: GameEntry,
    onLaunch: () -> Unit,
    onChangeMode: (GamingMode) -> Unit,
    onToggleAutoHud: (Boolean) -> Unit,
    onRemove: () -> Unit
) {
    val context = LocalContext.current
    val iconBitmap = remember(entry.packageName) {
        PackageHelper.loadAppIconBitmap(context, entry.packageName, 128)
    }
    var menuExpanded by remember { mutableStateOf(false) }

    GamingCard(contentPadding = PaddingValues(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(DarkCardElevated),
                contentAlignment = Alignment.Center
            ) {
                if (iconBitmap != null) {
                    Image(
                        bitmap = iconBitmap,
                        contentDescription = entry.appName,
                        modifier = Modifier.size(46.dp)
                    )
                } else {
                    Icon(Icons.Rounded.SportsEsports, contentDescription = null, tint = NeonGreen)
                }
            }
            IconButton(onClick = onRemove, modifier = Modifier.size(28.dp)) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = "Remove game",
                    tint = SecondaryText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = entry.appName,
            color = PureWhite,
            fontWeight = FontWeight.Bold,
            fontSize = 13.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = if (entry.launchCount > 0) "Launched ${entry.launchCount}x" else "Ready to launch",
            color = SecondaryText,
            fontSize = 10.sp
        )

        Spacer(Modifier.height(8.dp))

        Box {
            StatusPill(
                text = "${entry.assignedMode.shortLabel} ▾",
                color = when (entry.assignedMode) {
                    GamingMode.PERFORMANCE -> NeonGreen
                    GamingMode.BALANCED -> SecondaryGreen
                    GamingMode.LOW_POWER -> Color(0xFF00E5FF)
                },
                modifier = Modifier.clickable { menuExpanded = true }
            )
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                containerColor = DarkCard
            ) {
                GamingMode.entries.forEach { mode ->
                    DropdownMenuItem(
                        text = { Text(mode.displayName, color = PureWhite, fontSize = 12.sp) },
                        onClick = {
                            menuExpanded = false
                            onChangeMode(mode)
                        }
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Auto HUD", color = SecondaryText, fontSize = 10.5.sp)
            Switch(
                checked = entry.autoLaunchHud,
                onCheckedChange = onToggleAutoHud,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = PureBlack,
                    checkedTrackColor = NeonGreen,
                    uncheckedTrackColor = DarkCardElevated
                )
            )
        }

        Spacer(Modifier.height(6.dp))
        NeonButton(
            text = "Play",
            icon = Icons.Rounded.PlayArrow,
            modifier = Modifier.fillMaxWidth(),
            onClick = onLaunch
        )
    }
}

@Composable
private fun AddGamesDialog(
    discoveredApps: List<DiscoveredApp>,
    isLoading: Boolean,
    onlyGames: Boolean,
    searchQuery: String,
    onToggleOnlyGames: (Boolean) -> Unit,
    onSearchChange: (String) -> Unit,
    onAdd: (DiscoveredApp) -> Unit,
    onDismiss: () -> Unit
) {
    val filtered = discoveredApps.filter { app ->
        val matchesFilter = !onlyGames || app.isDetectedGame
        val matchesQuery = searchQuery.isBlank() ||
            app.appName.contains(searchQuery, ignoreCase = true) ||
            app.packageName.contains(searchQuery, ignoreCase = true)
        matchesFilter && matchesQuery
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkCard,
        title = {
            Text("Add Installed Games", color = PureWhite, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search apps...", color = SecondaryText, fontSize = 12.sp) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = NeonGreen) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonGreen,
                        unfocusedBorderColor = Color(0xFF283B28),
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = onlyGames,
                        onClick = { onToggleOnlyGames(true) },
                        label = { Text("Detected Games", fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonGreen.copy(alpha = 0.2f),
                            selectedLabelColor = NeonGreen
                        )
                    )
                    FilterChip(
                        selected = !onlyGames,
                        onClick = { onToggleOnlyGames(false) },
                        label = { Text("All Launchable", fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonGreen.copy(alpha = 0.2f),
                            selectedLabelColor = NeonGreen
                        )
                    )
                }
                Spacer(Modifier.height(8.dp))

                if (isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = NeonGreen)
                    }
                } else if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (onlyGames) "No CATEGORY_GAME apps matched. Switch to 'All Launchable' to add manually." else "No launchable apps found.",
                            color = SecondaryText,
                            fontSize = 12.sp
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filtered, key = { it.packageName }) { app ->
                            DiscoveredAppRow(app = app, onAdd = { onAdd(app) })
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("DONE", color = NeonGreen, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun DiscoveredAppRow(
    app: DiscoveredApp,
    onAdd: () -> Unit
) {
    val context = LocalContext.current
    val icon = remember(app.packageName) {
        PackageHelper.loadAppIconBitmap(context, app.packageName, 96)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(DarkCardElevated)
            .border(1.dp, Color(0xFF223322), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Image(bitmap = icon, contentDescription = app.appName, modifier = Modifier.size(34.dp).clip(RoundedCornerShape(8.dp)))
        } else {
            Icon(Icons.Rounded.SportsEsports, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(32.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(app.appName, color = PureWhite, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = if (app.isDetectedGame) "Game • ${app.packageName}" else app.packageName,
                color = if (app.isDetectedGame) SecondaryGreen else SecondaryText,
                fontSize = 9.5.sp,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (app.isInLibrary) {
            Text("ADDED", color = SecondaryGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
        } else {
            TextButton(onClick = onAdd) {
                Text("ADD", color = NeonGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
