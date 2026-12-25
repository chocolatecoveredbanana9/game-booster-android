package com.gamebooster.app.presentation.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.ui.graphics.vector.ImageVector

enum class NavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", "HOME", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    GAMES("games", "GAMES", Icons.Rounded.SportsEsports, Icons.Outlined.SportsEsports),
    PERFORMANCE("performance", "MODES", Icons.Rounded.Speed, Icons.Outlined.Speed),
    NETWORK("network", "NETWORK", Icons.Rounded.NetworkCheck, Icons.Outlined.NetworkCheck),
    SECURITY("security", "SECURITY", Icons.Rounded.Security, Icons.Outlined.Security),
    SETTINGS("settings", "SETTINGS", Icons.Rounded.Settings, Icons.Outlined.Settings)
}
